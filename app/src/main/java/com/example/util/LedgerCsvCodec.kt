package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.DayRecord
import com.example.data.model.MonthSpec
import com.example.data.model.YearMonths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.abs

data class ParsedLedgerCsv(
    val month: MonthSpec,
    val days: List<DayRecord>,
    val inferredInitialCash: Double?,
    val recordedDayCount: Int,
)

data class CsvImportResult(
    val month: MonthSpec,
    val importedRowCount: Int,
    val recordedDayCount: Int,
    val inferredInitialCash: Double?,
)

object LedgerCsvCodec {

    private data class ColumnMap(
        val day: Int = 0,
        val cash: Int = 1,
        val card: Int = 2,
        val combined: Int = 3,
        val ded1: Int = 4,
        val rec1: Int = 5,
        val ded2: Int = 6,
        val rec2: Int = 7,
        val ded3: Int = 8,
        val rec3: Int = 9,
        val totalDed: Int = 10,
        val addition: Int = 11,
        val remainingCash: Int = 12,
        val notes: Int = 13,
    )

    private val MONTH_ABBR_REGEX = Regex("^(\\d{1,2})[-/\\s]+([A-Za-z]{3,})$")
    private val NUMERIC_DATE_REGEX = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$")
    private val DAY_NUMBER_REGEX = Regex("^(\\d{1,2})$")

    suspend fun readCsvFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("نەتوانرا فایلی CSV بکرێتەوە")
                val bytes = input.use { stream ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(chunk)
                        if (read <= 0) break
                        total += read
                        require(total <= MAX_CSV_BYTES) { "قەبارەی فایلەکە زۆر گەورەیە" }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                }
                val text = bytes.toString(Charsets.UTF_8)
                Result.success(text)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        csvContent: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: context.contentResolver.openOutputStream(uri)
                ?: error("نەتوانرا فایلی CSV پاشەکەوت بکرێت")
            output.use { stream ->
                val bytes = csvContent.toByteArray(Charsets.UTF_8)
                stream.write(bytes)
                stream.flush()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseLedgerCsv(
        rawCsv: String,
        fallbackMonth: MonthSpec,
    ): Result<ParsedLedgerCsv> = runCatching {
        val cleaned = rawCsv
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()
        require(cleaned.isNotBlank()) { "فایلی CSV بەتاڵە" }

        val allRecords = parseRfc4180Records(cleaned)
            .filter { row -> row.any { it.trim().isNotEmpty() } }
        require(allRecords.isNotEmpty()) { "هیچ داتایەک لە فایلەکەدا نەدۆزرایەوە" }

        val firstRow = allRecords.first()
        val hasHeader = looksLikeHeader(firstRow)
        val columnMap = if (hasHeader) buildColumnMap(firstRow) else ColumnMap()
        val dataRows = if (hasHeader) allRecords.drop(1) else allRecords
        require(dataRows.isNotEmpty()) { "تەنیا ناونیشانی ستوونەکان هەیە، هیچ ڕۆژێک نییە" }

        val detectedMonth = detectMonth(dataRows, columnMap) ?: fallbackMonth

        var day1RemainingCash: Double? = null
        var day1Cash = 0.0
        var day1Ded = 0.0
        var day1Addition = 0.0
        val parsedDaysByOrder = linkedMapOf<Int, DayRecord>()

        dataRows.forEachIndexed { rowIdx, cols ->
            val rawDay = cols.getOrNull(columnMap.day)?.trim().orEmpty()
            if (isSummaryRowLabel(rawDay)) return@forEachIndexed

            val dayOrder = extractDayNumber(rawDay, rowIdx + 1)
            if (dayOrder !in 1..detectedMonth.dayCount) return@forEachIndexed

            val cash = parseCsvNumber(cols.getOrNull(columnMap.cash))
            val card = parseCsvNumber(cols.getOrNull(columnMap.card))
            val ded1 = parseCsvNumber(cols.getOrNull(columnMap.ded1))
            val rec1 = cols.getOrNull(columnMap.rec1)?.trim().orEmpty()
            val ded2 = parseCsvNumber(cols.getOrNull(columnMap.ded2))
            val rec2 = cols.getOrNull(columnMap.rec2)?.trim().orEmpty()
            val ded3 = parseCsvNumber(cols.getOrNull(columnMap.ded3))
            val rec3 = cols.getOrNull(columnMap.rec3)?.trim().orEmpty()
            val addition = parseCsvNumber(cols.getOrNull(columnMap.addition))
            val notes = cols.getOrNull(columnMap.notes)?.trim().orEmpty()

            if (dayOrder == 1) {
                val rawRem = cols.getOrNull(columnMap.remainingCash)?.trim().orEmpty()
                if (rawRem.isNotEmpty()) {
                    val parsedRem = parseCsvNumberOrNull(rawRem)
                    if (parsedRem != null) {
                        day1RemainingCash = parsedRem
                        day1Cash = cash
                        day1Ded = ded1 + ded2 + ded3
                        day1Addition = addition
                    }
                }
            }

            val dayLabel = String.format(Locale.US, "%02d-%s", dayOrder, detectedMonth.englishAbbr)
            val id = String.format(Locale.US, "%s_day_%02d", detectedMonth.ledgerId, dayOrder)

            parsedDaysByOrder[dayOrder] = DayRecord(
                id = id,
                ledgerId = detectedMonth.ledgerId,
                day = dayLabel,
                dayOrder = dayOrder,
                cash = cash,
                card = card,
                ded1 = ded1,
                rec1 = rec1,
                ded2 = ded2,
                rec2 = rec2,
                ded3 = ded3,
                rec3 = rec3,
                addition = addition,
                notes = notes,
            )
        }

        val parsedDays = parsedDaysByOrder.values.sortedBy { it.dayOrder }
        require(parsedDays.isNotEmpty()) { "هیچ ڕۆژێکی دروست لە فایلی CSV نەدۆزرایەوە" }

        val recordedCount = parsedDays.count { r ->
            r.cash != 0.0 ||
                r.card != 0.0 ||
                r.ded1 != 0.0 ||
                r.ded2 != 0.0 ||
                r.ded3 != 0.0 ||
                r.addition != 0.0 ||
                r.rec1.isNotBlank() ||
                r.rec2.isNotBlank() ||
                r.rec3.isNotBlank() ||
                r.notes.isNotBlank()
        }

        val inferredInitialCash = day1RemainingCash?.let { rem1 ->
            val computed = rem1 - day1Cash + day1Ded - day1Addition
            if (computed.isFinite() && abs(computed) <= 1_000_000_000.0) computed else null
        }

        ParsedLedgerCsv(
            month = detectedMonth,
            days = parsedDays,
            inferredInitialCash = inferredInitialCash,
            recordedDayCount = recordedCount,
        )
    }

    internal fun parseRfc4180Records(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        records.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            records.add(currentRow.toList())
        }
        return records
    }

    private fun looksLikeHeader(row: List<String>): Boolean {
        val joined = row.joinToString(" ").lowercase(Locale.US)
        return joined.contains("بەروار") ||
            joined.contains("کاش") ||
            joined.contains("کارت") ||
            joined.contains("فرۆش") ||
            joined.contains("date") ||
            joined.contains("day") ||
            joined.contains("cash") ||
            joined.contains("card")
    }

    private fun buildColumnMap(headerRow: List<String>): ColumnMap {
        var map = ColumnMap()
        val lower = headerRow.map { it.trim().lowercase(Locale.US) }

        fun findIdx(vararg keywords: String): Int? =
            lower.indexOfFirst { cell -> keywords.any { cell.contains(it) } }.takeIf { it >= 0 }

        findIdx("بەروار", "date", "day")?.let { map = map.copy(day = it) }
        findIdx("فرۆشی کاش", "cash")?.let { map = map.copy(cash = it) }
        findIdx("فرۆشی کارت", "card")?.let { map = map.copy(card = it) }
        findIdx("کۆی فرۆش", "combined")?.let { map = map.copy(combined = it) }
        findIdx("لێبڕینی ١", "لێبڕینی 1", "ded1", "ded 1")?.let { map = map.copy(ded1 = it) }
        findIdx("ناوی کەس ١", "ناوی کەس 1", "rec1", "rec 1")?.let { map = map.copy(rec1 = it) }
        findIdx("لێبڕینی ٢", "لێبڕینی 2", "ded2", "ded 2")?.let { map = map.copy(ded2 = it) }
        findIdx("ناوی کەس ٢", "ناوی کەس 2", "rec2", "rec 2")?.let { map = map.copy(rec2 = it) }
        findIdx("لێبڕینی ٣", "لێبڕینی 3", "ded3", "ded 3")?.let { map = map.copy(ded3 = it) }
        findIdx("ناوی کەس ٣", "ناوی کەس 3", "rec3", "rec 3")?.let { map = map.copy(rec3 = it) }
        findIdx("کۆی لێبڕین", "total ded")?.let { map = map.copy(totalDed = it) }
        findIdx("زیادکردن", "addition")?.let { map = map.copy(addition = it) }
        findIdx("ماوە", "remaining")?.let { map = map.copy(remainingCash = it) }
        findIdx("تێبینی", "note")?.let { map = map.copy(notes = it) }
        return map
    }

    private fun detectMonth(rows: List<List<String>>, columnMap: ColumnMap): MonthSpec? {
        for (cols in rows) {
            val rawDay = cols.getOrNull(columnMap.day)?.trim().orEmpty()
            val abbrMatch = MONTH_ABBR_REGEX.matchEntire(normalizeDigits(rawDay))
            if (abbrMatch != null) {
                val token = abbrMatch.groupValues[2].lowercase(Locale.US).take(3)
                val found = YearMonths.ALL.firstOrNull {
                    it.englishAbbr.lowercase(Locale.US) == token
                }
                if (found != null) return found
            }
            val numericMatch = NUMERIC_DATE_REGEX.matchEntire(normalizeDigits(rawDay))
            if (numericMatch != null) {
                val monthNum = numericMatch.groupValues[2].toIntOrNull()
                val found = YearMonths.ALL.firstOrNull { it.monthNumber == monthNum }
                if (found != null) return found
            }
        }
        return null
    }

    private fun extractDayNumber(rawDay: String, fallbackOrder: Int): Int {
        val normalized = normalizeDigits(rawDay.trim())
        MONTH_ABBR_REGEX.matchEntire(normalized)?.let {
            return it.groupValues[1].toIntOrNull() ?: fallbackOrder
        }
        NUMERIC_DATE_REGEX.matchEntire(normalized)?.let {
            return it.groupValues[3].toIntOrNull() ?: fallbackOrder
        }
        DAY_NUMBER_REGEX.matchEntire(normalized)?.let {
            return it.groupValues[1].toIntOrNull() ?: fallbackOrder
        }
        val leadingDigits = normalized.takeWhile { it.isDigit() }.toIntOrNull()
        return leadingDigits ?: fallbackOrder
    }

    private fun isSummaryRowLabel(rawDay: String): Boolean {
        val t = rawDay.trim().lowercase(Locale.US)
        return t.isEmpty() ||
            t == "کۆ" ||
            t.startsWith("کۆی") ||
            t == "گشتی" ||
            t == "total" ||
            t == "sum"
    }

    private fun parseCsvNumber(raw: String?): Double = parseCsvNumberOrNull(raw) ?: 0.0

    private fun parseCsvNumberOrNull(raw: String?): Double? {
        if (raw == null) return null
        val normalized = normalizeDigits(raw.trim())
            .replace(",", "")
            .replace(" ", "")
        if (normalized.isEmpty()) return null
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private const val MAX_CSV_BYTES = 5 * 1024 * 1024
}
