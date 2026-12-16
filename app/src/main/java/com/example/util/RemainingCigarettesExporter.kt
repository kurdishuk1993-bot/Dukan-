package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RemainingCigarettesExporter {
    private const val WIDTH_PX = 1600
    private const val SCALE = 3f // crisp high-res PNG for WhatsApp/Telegram/Gallery

    private fun dp(v: Float): Float = v * SCALE
    private fun sp(v: Float): Float = v * SCALE

    suspend fun saveToGallery(
        context: Context,
        activeMonth: MonthSpec,
        rows: List<ComputedCigaretteRow>,
    ): Result<Export4KResult> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            bitmap = renderBitmap(context, activeMonth, rows)
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "jagera_mawa_${activeMonth.englishAbbr}_$ts.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HisabatiDukan")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("نەتوانرا وێنەکە پاشەکەوت بکرێت")
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("هەڵە لە دروستکردنی PNG")
                    }
                } ?: error("نەتوانرا فایلی وێنەکە بنووسرێت")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success(
                    Export4KResult(
                        widthPx = bitmap.width,
                        heightPx = bitmap.height,
                        savedToGallery = true,
                        displayPath = "Pictures/HisabatiDukan/$fileName",
                    )
                )
            } else {
                val dir = File(context.cacheDir, "reports_share").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Result.success(
                    Export4KResult(
                        widthPx = bitmap.width,
                        heightPx = bitmap.height,
                        savedToGallery = false,
                        displayPath = file.name,
                        fileForShare = file,
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap?.recycle()
        }
    }

    suspend fun createShareFile(
        context: Context,
        activeMonth: MonthSpec,
        rows: List<ComputedCigaretteRow>,
    ): Result<File> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            bitmap = renderBitmap(context, activeMonth, rows)
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val dir = File(context.cacheDir, "reports_share").apply { mkdirs() }
            val file = File(dir, "jagera_mawa_${activeMonth.englishAbbr}_$ts.png")
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("هەڵە لە دروستکردنی وێنە")
                }
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap?.recycle()
        }
    }

    fun shareImage(context: Context, file: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "ناردنی لیستی جگەرە ماوەکان").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    private fun renderBitmap(
        context: Context,
        activeMonth: MonthSpec,
        rows: List<ComputedCigaretteRow>,
    ): Bitmap {
        val regular = runCatching {
            ResourcesCompat.getFont(context, R.font.vazirmatn)
        }.getOrNull() ?: Typeface.DEFAULT
        val bold = Typeface.create(regular, Typeface.BOLD)

        val pad = dp(24f)
        val rowH = dp(38f)
        val headerH = dp(92f)
        val colHeaderH = dp(34f)
        val footerH = dp(48f)
        val listRows = if (rows.isEmpty()) 1 else rows.size
        val totalH = (pad * 2 + headerH + colHeaderH + listRows * rowH + footerH + dp(20f)).toInt()

        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, totalH.toFloat(),
                0xFF0A1630.toInt(), 0xFF102046.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, WIDTH_PX.toFloat(), totalH.toFloat(), bgPaint)

        // Header card
        var y = pad
        val headerRect = RectF(pad, y, WIDTH_PX - pad, y + headerH)
        canvas.drawRoundRect(
            headerRect,
            dp(16f),
            dp(16f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    headerRect.left, headerRect.top, headerRect.right, headerRect.bottom,
                    0xFF065F46.toInt(), 0xFF0F2942.toInt(),
                    Shader.TileMode.CLAMP,
                )
            },
        )
        canvas.drawRoundRect(
            headerRect,
            dp(16f),
            dp(16f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(1.5f)
                color = 0x5534D399
            },
        )

        val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
        drawRtlText(
            canvas,
            "لیستی جگەرە ماوەکان (${activeMonth.shortLabel})",
            bold,
            sp(22f),
            0xFFFFFFFF.toInt(),
            pad + dp(18f),
            y + dp(18f),
            WIDTH_PX - pad * 2 - dp(36f),
            Layout.Alignment.ALIGN_NORMAL,
        )
        val totalRem = rows.sumOf { it.item.rem }
        drawRtlText(
            canvas,
            "$dateStr  •  ${rows.size} جۆر  •  کۆی ماوە: ${formatNumber(totalRem)}",
            regular,
            sp(14f),
            0xFFA7F3D0.toInt(),
            pad + dp(18f),
            y + dp(52f),
            WIDTH_PX - pad * 2 - dp(36f),
            Layout.Alignment.ALIGN_NORMAL,
        )
        y += headerH + dp(12f)

        // Table container
        val tableTop = y
        val tableH = colHeaderH + listRows * rowH + footerH
        val tableRect = RectF(pad, tableTop, WIDTH_PX - pad, tableTop + tableH)
        canvas.drawRoundRect(
            tableRect,
            dp(14f),
            dp(14f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F1D3A.toInt() },
        )

        // Column header band
        canvas.drawRect(
            pad, y, WIDTH_PX - pad, y + colHeaderH,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E3A5F.toInt() },
        )

        // Column X bounds (RTL: # on right, Name in middle, Remaining on left)
        val innerW = WIDTH_PX - pad * 2
        val numW = dp(64f)
        val remW = dp(130f)
        val nameW = innerW - numW - remW
        val remLeft = pad + dp(12f)
        val nameLeft = pad + remW
        val numLeft = pad + remW + nameW

        drawRtlText(canvas, "#", bold, sp(14f), 0xFFFDE68A.toInt(), numLeft, y + dp(7f), numW - dp(8f), Layout.Alignment.ALIGN_CENTER)
        drawRtlText(canvas, "ناوی جگەرە", bold, sp(14f), 0xFFFFFFFF.toInt(), nameLeft, y + dp(7f), nameW - dp(12f), Layout.Alignment.ALIGN_NORMAL)
        drawRtlText(canvas, "ماوە", bold, sp(14f), 0xFF6EE7B7.toInt(), remLeft, y + dp(7f), remW - dp(16f), Layout.Alignment.ALIGN_CENTER)
        y += colHeaderH

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x22FFFFFF
            strokeWidth = dp(1f)
        }

        if (rows.isEmpty()) {
            drawRtlText(
                canvas,
                "هیچ جگەرەیەکی ماوە تۆمار نەکراوە",
                regular,
                sp(15f),
                0xFFCBD5E1.toInt(),
                pad + dp(16f),
                y + dp(9f),
                innerW - dp(32f),
                Layout.Alignment.ALIGN_CENTER,
            )
            y += rowH
        } else {
            rows.forEachIndexed { idx, row ->
                if (idx % 2 == 1) {
                    canvas.drawRect(
                        pad, y, WIDTH_PX - pad, y + rowH,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x10FFFFFF },
                    )
                }
                val itemName = row.item.name.ifBlank { "جگەرە #${row.item.sortOrder}" }
                drawRtlText(canvas, "${idx + 1}", bold, sp(14f), 0xFFCBD5E1.toInt(), numLeft, y + dp(9f), numW - dp(8f), Layout.Alignment.ALIGN_CENTER)
                drawRtlText(canvas, itemName, bold, sp(15f), 0xFFFFFFFF.toInt(), nameLeft, y + dp(8f), nameW - dp(12f), Layout.Alignment.ALIGN_NORMAL)
                drawRtlText(canvas, formatNumber(row.item.rem), bold, sp(16f), 0xFF6EE7B7.toInt(), remLeft, y + dp(8f), remW - dp(16f), Layout.Alignment.ALIGN_CENTER)
                canvas.drawLine(pad, y + rowH, WIDTH_PX - pad, y + rowH, linePaint)
                y += rowH
            }
        }

        // Footer total
        canvas.drawRect(
            pad, y, WIDTH_PX - pad, y + footerH,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF064E3B.toInt() },
        )
        drawRtlText(
            canvas,
            "کۆی گشتی ماوە:",
            bold,
            sp(16f),
            0xFFFDE68A.toInt(),
            nameLeft,
            y + dp(12f),
            nameW + numW - dp(12f),
            Layout.Alignment.ALIGN_NORMAL,
        )
        drawRtlText(
            canvas,
            formatNumber(totalRem),
            bold,
            sp(18f),
            0xFF6EE7B7.toInt(),
            remLeft,
            y + dp(11f),
            remW - dp(16f),
            Layout.Alignment.ALIGN_CENTER,
        )

        // Outer border
        canvas.drawRoundRect(
            tableRect,
            dp(14f),
            dp(14f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(1f)
                color = 0x33FFFFFF
            },
        )

        return bitmap
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        typeface: Typeface,
        sizePx: Float,
        color: Int,
        x: Float,
        y: Float,
        widthPx: Float,
        alignment: Layout.Alignment,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = sizePx
            this.color = color
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.toInt().coerceAtLeast(10))
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
