package com.example.util

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class IntruderCaptureEntry(
    val id: String,
    val fileName: String,
    val timestampMillis: Long,
    val attemptedPin: String,
)

class PinManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun savePin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "PIN must be exactly 4 digits"
        }
        val salt = getOrCreateSalt()
        val hash = sha256Hex("$salt:$pin")
        prefs.edit().putString(KEY_PIN_HASH, hash).apply()
    }

    fun verifyPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val savedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val candidateHash = sha256Hex("$salt:$pin")
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8),
        )
    }

    fun isCameraCaptureEnabled(): Boolean =
        prefs.getBoolean(KEY_CAMERA_CAPTURE_ENABLED, true)

    fun setCameraCaptureEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAMERA_CAPTURE_ENABLED, enabled).apply()
    }

    fun getIntruderPhotosDir(): File =
        File(appContext.filesDir, INTRUDER_DIR).apply {
            if (!exists()) mkdirs()
        }

    fun createIntruderPhotoFile(): File {
        val dir = getIntruderPhotosDir()
        return File(dir, "intruder_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
    }

    fun getIntruderPhotoFile(fileName: String): File =
        File(getIntruderPhotosDir(), fileName)

    fun getIntruderCaptures(): List<IntruderCaptureEntry> {
        val raw = prefs.getString(KEY_INTRUDER_LOG, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val fileName = obj.optString("fileName")
                    val ts = obj.optLong("timestampMillis", 0L)
                    val pin = obj.optString("attemptedPin", "****")
                    if (id.isNotBlank() && fileName.isNotBlank() && getIntruderPhotoFile(fileName).exists()) {
                        add(
                            IntruderCaptureEntry(
                                id = id,
                                fileName = fileName,
                                timestampMillis = ts,
                                attemptedPin = pin,
                            )
                        )
                    }
                }
            }.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    fun addIntruderCapture(
        fileName: String,
        attemptedPin: String,
    ) {
        val current = getIntruderCaptures().toMutableList()
        val entry = IntruderCaptureEntry(
            id = UUID.randomUUID().toString().take(12),
            fileName = fileName,
            timestampMillis = System.currentTimeMillis(),
            attemptedPin = attemptedPin.take(4),
        )
        current.add(0, entry)

        // Keep newest 30 captures and prune older files
        val kept = current.take(MAX_STORED_CAPTURES)
        current.drop(MAX_STORED_CAPTURES).forEach { pruned ->
            runCatching { getIntruderPhotoFile(pruned.fileName).delete() }
        }

        saveIntruderList(kept)
        val unseen = prefs.getInt(KEY_UNSEEN_INTRUDER_COUNT, 0) + 1
        prefs.edit().putInt(KEY_UNSEEN_INTRUDER_COUNT, unseen).apply()
    }

    fun deleteIntruderCapture(id: String) {
        val current = getIntruderCaptures()
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { getIntruderPhotoFile(target.fileName).delete() }
        }
        saveIntruderList(current.filterNot { it.id == id })
    }

    fun clearAllIntruderCaptures() {
        getIntruderCaptures().forEach { entry ->
            runCatching { getIntruderPhotoFile(entry.fileName).delete() }
        }
        prefs.edit()
            .remove(KEY_INTRUDER_LOG)
            .putInt(KEY_UNSEEN_INTRUDER_COUNT, 0)
            .apply()
    }

    fun getUnseenIntruderCount(): Int =
        prefs.getInt(KEY_UNSEEN_INTRUDER_COUNT, 0).coerceAtLeast(0)

    fun markIntruderCapturesSeen() {
        prefs.edit().putInt(KEY_UNSEEN_INTRUDER_COUNT, 0).apply()
    }

    private fun saveIntruderList(entries: List<IntruderCaptureEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("fileName", entry.fileName)
                put("timestampMillis", entry.timestampMillis)
                put("attemptedPin", entry.attemptedPin)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_INTRUDER_LOG, array.toString()).apply()
    }

    private fun getOrCreateSalt(): String {
        val existing = prefs.getString(KEY_PIN_SALT, null)
        if (!existing.isNullOrBlank()) return existing
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val generated = bytes.joinToString("") { "%02x".format(it) }
        prefs.edit().putString(KEY_PIN_SALT, generated).apply()
        return generated
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val PREFS_NAME = "hisabati_security_prefs"
        const val KEY_PIN_HASH = "pin_hash_v1"
        const val KEY_PIN_SALT = "pin_salt_v1"
        const val KEY_CAMERA_CAPTURE_ENABLED = "camera_capture_enabled_v1"
        const val KEY_INTRUDER_LOG = "intruder_log_v1"
        const val KEY_UNSEEN_INTRUDER_COUNT = "unseen_intruder_count_v1"
        const val INTRUDER_DIR = "intruder_photos"
        const val MAX_STORED_CAPTURES = 30
    }
}
