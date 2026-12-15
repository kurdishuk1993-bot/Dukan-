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
import com.example.data.model.ComputedDayRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Export4KResult(
    val widthPx: Int,
    val heightPx: Int,
    val savedToGallery: Boolean,
    val displayPath: String,
    val fileForShare: File? = null,
)

object ReportExporter {
    /**
     * Portrait 4K UHD width (2160px = 4x scale of a 540dp card).
     * Lossless ARGB_8888 PNG ensures razor-sharp Kurdish text and numbers at any zoom level.
     */
    const val REPORT_4K_WIDTH_PX = 2160
    private const val SCALE = 4f // 1dp -> 4px
    private const val MIN_PORTRAIT_HEIGHT_PX = 2160

    private fun dp(value: Float): Float = value * SCALE

    private fun sp(value: Float): Float = value * SCALE

    private fun color(hex: Long): Int = hex.toInt()

    suspend fun saveReportToGallery4K(
        context: Context,
        activeMonth: MonthSpec,
        selectedDayRow: ComputedDayRow,
        allDays: List<ComputedDayRow>,
        expenses: List<FixedExpense>,
        summary: MonthlyAuditSummary,
    ): Result<Export4KResult> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            bitmap = renderReportBitmap4K(
                context = context,
                activeMonth = activeMonth,
                selectedDayRow = selectedDayRow,
                allDays = allDays,
                expenses = expenses,
                summary = summary,
            )
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeDay = selectedDayRow.record.day.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "hisabati_4K_${safeDay}_$timestamp.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/HisabatiDukan",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("نەتوانرا شوێنی پاشەکەوت لە گەلەری دروست بکرێت")
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("نەتوانرا وێنەی 4K پاشەکەوت بکرێت")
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
                val cacheFile = File(context.cacheDir, fileName)
                FileOutputStream(cacheFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Result.success(
                    Export4KResult(
                        widthPx = bitmap.width,
                        heightPx = bitmap.height,
                        savedToGallery = false,
                        displayPath = fileName,
                        fileForShare = cacheFile,
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            bitmap?.recycle()
        }
    }

    suspend fun createShareableReport4K(
        context: Context,
        activeMonth: MonthSpec,
        selectedDayRow: ComputedDayRow,
        allDays: List<ComputedDayRow>,
        expenses: List<FixedExpense>,
        summary: MonthlyAuditSummary,
    ): Result<Export4KResult> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            bitmap = renderReportBitmap4K(
                context = context,
                activeMonth = activeMonth,
                selectedDayRow = selectedDayRow,
                allDays = allDays,
                expenses = expenses,
                summary = summary,
            )
            val safeDay = selectedDayRow.record.day.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(context.cacheDir, "hisabati_4K_$safeDay.png")
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("نەتوانرا فایلی وێنەی 4K دروست بکرێت")
                }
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
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            bitmap?.recycle()
        }
    }

    fun launchShareIntent(context: Context, file: File, title: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "هاوبەشکردنی ڕاپۆرتی 4K")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderReportBitmap4K(
        context: Context,
        activeMonth: MonthSpec,
        selectedDayRow: ComputedDayRow,
        allDays: List<ComputedDayRow>,
        expenses: List<FixedExpense>,
        summary: MonthlyAuditSummary,
    ): Bitmap {
        val baseFont = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val boldFont = Typeface.create(baseFont, Typeface.BOLD)

        val r = selectedDayRow.record
        val todayDeductions = listOfNotNull(
            if (r.ded1 > 0.0 || r.rec1.isNotBlank()) r.rec1.ifBlank { "کەسی ١" } to r.ded1 else null,
            if (r.ded2 > 0.0 || r.rec2.isNotBlank()) r.rec2.ifBlank { "کەسی ٢" } to r.ded2 else null,
            if (r.ded3 > 0.0 || r.rec3.isNotBlank()) r.rec3.ifBlank { "کەسی ٣" } to r.ded3 else null,
        )
        val monthlyDailyDeductions = allDays.filter { row ->
            row.totalDeduction > 0.0 ||
                row.record.rec1.isNotBlank() ||
                row.record.rec2.isNotBlank() ||
                row.record.rec3.isNotBlank()
        }
        val activeExpenses = expenses.filter { it.amount > 0.0 }

        val contentWidth = (REPORT_4K_WIDTH_PX - dp(48f)).toInt()
        val pad = dp(24f)

        val titlePaint = makeTextPaint(boldFont, sp(22f), color(0xFFFFFFFF))
        val subtitlePaint = makeTextPaint(boldFont, sp(14f), color(0xFFFBBF24))
        val badgePaint = makeTextPaint(boldFont, sp(11f), color(0xFF0A192F))
        val labelPaint = makeTextPaint(boldFont, sp(12f), color(0xFFBFDBFE))
        val valuePaint = makeTextPaint(boldFont, sp(24f), color(0xFFFFFFFF))
        val sectionTitlePaint = makeTextPaint(boldFont, sp(14f), color(0xFFFFE4E6))
        val bodyPaint = makeTextPaint(baseFont, sp(12.5f), color(0xFFFFFFFF))
        val bodyBoldPaint = makeTextPaint(boldFont, sp(12.5f), color(0xFFFFFFFF))
        val roseValuePaint = makeTextPaint(boldFont, sp(12.5f), color(0xFFFECDD3))
        val amberPaint = makeTextPaint(boldFont, sp(12.5f), color(0xFFFBBF24))
        val emeraldPaint = makeTextPaint(boldFont, sp(13f), color(0xFF6EE7B7))
        val footerPaint = makeTextPaint(baseFont, sp(10.5f), color(0xFF93C5FD))

        // First pass: measure total height accurately.
        val drawCommands = mutableListOf<(Canvas) -> Unit>()
        var y = pad

        // Header
        val titleLayout = buildRtlLayout("حساباتی دوکان - ${activeMonth.displayTitle}", titlePaint, contentWidth - dp(90f).toInt())
        val subLayout = buildRtlLayout("پوختەی ڕۆژی ${r.day}", subtitlePaint, contentWidth - dp(90f).toInt())
        val headerY = y
        val badgeW = dp(76f)
        val badgeH = dp(28f)
        drawCommands += { c ->
            // 4K badge on left (RTL end)
            val badgeRect = RectF(pad, headerY + dp(4f), pad + badgeW, headerY + dp(4f) + badgeH)
            c.drawRoundRect(badgeRect, dp(10f), dp(10f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = color(0xFFFBBF24)
            })
            val badgeLayout = buildCenterLayout("4K UHD", badgePaint, badgeW.toInt())
            c.save()
            c.translate(badgeRect.left, badgeRect.top + (badgeH - badgeLayout.height) / 2f)
            badgeLayout.draw(c)
            c.restore()

            c.save()
            c.translate(pad + badgeW + dp(14f), headerY)
            titleLayout.draw(c)
            c.restore()

            c.save()
            c.translate(pad + badgeW + dp(14f), headerY + titleLayout.height + dp(2f))
            subLayout.draw(c)
            c.restore()
        }
        y += maxOf(titleLayout.height + subLayout.height + dp(4f), badgeH + dp(8f)) + dp(18f)

        // KPI Row 1: Cash & Card
        val halfGap = dp(10f)
        val halfW = (contentWidth - halfGap) / 2f
        val kpiCardH = dp(78f)
        val row1Y = y
        drawCommands += { c ->
            drawKpiBox(
                canvas = c,
                rect = RectF(pad + halfW + halfGap, row1Y, pad + contentWidth, row1Y + kpiCardH),
                bgColor = color(0xCC064E3B),
                borderColor = color(0x666EE7B7),
                label = "فرۆشی کاش (${r.day})",
                value = formatNumber(r.cash),
                labelPaint = makeTextPaint(boldFont, sp(11.5f), color(0xFFA7F3D0)),
                valuePaint = valuePaint,
            )
            drawKpiBox(
                canvas = c,
                rect = RectF(pad, row1Y, pad + halfW, row1Y + kpiCardH),
                bgColor = color(0xCC1E3A8A),
                borderColor = color(0x6693C5FD),
                label = "فرۆشی کارت (${r.day})",
                value = formatNumber(r.card),
                labelPaint = labelPaint,
                valuePaint = valuePaint,
            )
        }
        y += kpiCardH + dp(10f)

        // KPI Row 2: Combined Sales Hero
        val combinedH = dp(82f)
        val row2Y = y
        drawCommands += { c ->
            drawKpiBox(
                canvas = c,
                rect = RectF(pad, row2Y, pad + contentWidth, row2Y + combinedH),
                bgColor = color(0xCC1D4ED8),
                borderColor = color(0x99FBBF24),
                label = "کۆی فرۆشی ڕۆژ (کاش + کارت)",
                value = formatNumber(selectedDayRow.combinedSales),
                labelPaint = makeTextPaint(boldFont, sp(12f), color(0xFFFDE68A)),
                valuePaint = makeTextPaint(boldFont, sp(28f), color(0xFFFFFFFF)),
            )
        }
        y += combinedH + dp(10f)

        // KPI Row 3: Today's Deduction & Net Remaining Cash
        val row3Y = y
        drawCommands += { c ->
            drawKpiBox(
                canvas = c,
                rect = RectF(pad + halfW + halfGap, row3Y, pad + contentWidth, row3Y + kpiCardH),
                bgColor = color(0xCC881337),
                borderColor = color(0x66FDA4AF),
                label = "لێبڕینی ڕۆژ (${r.day})",
                value = formatNumber(selectedDayRow.totalDeduction),
                labelPaint = makeTextPaint(boldFont, sp(11.5f), color(0xFFFECDD3)),
                valuePaint = valuePaint,
            )
            drawKpiBox(
                canvas = c,
                rect = RectF(pad, row3Y, pad + halfW, row3Y + kpiCardH),
                bgColor = color(0xCC0F172A),
                borderColor = color(0x6638BDF8),
                label = "پارەی ماوە لە قاسە",
                value = formatNumber(summary.netRemainingCash),
                labelPaint = makeTextPaint(boldFont, sp(11.5f), color(0xFFBAE6FD)),
                valuePaint = makeTextPaint(boldFont, sp(22f), color(0xFF6EE7B7)),
            )
        }
        y += kpiCardH + dp(16f)

        // Deductions Details Section
        val cardPad = dp(16f)
        val innerW = (contentWidth - cardPad * 2f).toInt()
        val sectionStartY = y
        var sy = sectionStartY + cardPad

        val sectionCmds = mutableListOf<(Canvas) -> Unit>()

        // Today deductions header
        val dedHeaderText = "تەفاسیلی لێبڕینەکانی ${r.day}"
        val dedTotalText = "کۆ: ${formatNumber(selectedDayRow.totalDeduction)}"
        val dedHeaderH = dp(24f)
        val dedHeaderY = sy
        sectionCmds += { c ->
            drawSplitRow(c, pad + cardPad, dedHeaderY, innerW.toFloat(), dedHeaderText, dedTotalText, sectionTitlePaint, roseValuePaint)
        }
        sy += dedHeaderH + dp(8f)

        if (todayDeductions.isEmpty()) {
            val emptyLayout = buildRtlLayout("هیچ لێبڕینێک بۆ ئەم ڕۆژە تۆمارنەکراوە", bodyPaint, innerW)
            val ey = sy
            sectionCmds += { c ->
                c.save()
                c.translate(pad + cardPad, ey)
                emptyLayout.draw(c)
                c.restore()
            }
            sy += emptyLayout.height + dp(6f)
        } else {
            todayDeductions.forEach { (person, amount) ->
                val ry = sy
                sectionCmds += { c ->
                    drawSplitRow(c, pad + cardPad, ry, innerW.toFloat(), "• $person", formatNumber(amount), bodyBoldPaint, roseValuePaint)
                }
                sy += dp(22f)
            }
        }

        if (monthlyDailyDeductions.isNotEmpty()) {
            sy += dp(6f)
            val div1Y = sy
            sectionCmds += { c ->
                c.drawLine(
                    pad + cardPad,
                    div1Y,
                    pad + contentWidth - cardPad,
                    div1Y,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = color(0x40FDA4AF)
                        strokeWidth = dp(1f)
                    },
                )
            }
            sy += dp(10f)
            val mHeaderY = sy
            sectionCmds += { c ->
                drawSplitRow(c, pad + cardPad, mHeaderY, innerW.toFloat(), "لێبڕینە تۆمارکراوەکانی مانگ", "کۆ: ${formatNumber(summary.totalDailyDeductions)}", amberPaint, roseValuePaint)
            }
            sy += dp(24f)

            monthlyDailyDeductions.forEach { dayRow ->
                val rec = dayRow.record
                val peopleSummary = listOfNotNull(
                    if (rec.ded1 > 0.0 || rec.rec1.isNotBlank()) "${rec.rec1.ifBlank { "١" }}: ${formatNumber(rec.ded1)}" else null,
                    if (rec.ded2 > 0.0 || rec.rec2.isNotBlank()) "${rec.rec2.ifBlank { "٢" }}: ${formatNumber(rec.ded2)}" else null,
                    if (rec.ded3 > 0.0 || rec.rec3.isNotBlank()) "${rec.rec3.ifBlank { "٣" }}: ${formatNumber(rec.ded3)}" else null,
                ).joinToString(" ، ")
                val leftText = "${rec.day} (${peopleSummary.ifBlank { "-" }})"
                val rowLayout = buildRtlLayout(leftText, bodyPaint, (innerW * 0.72f).toInt())
                val ry = sy
                val amtStr = formatNumber(dayRow.totalDeduction)
                sectionCmds += { c ->
                    c.save()
                    c.translate(pad + cardPad + innerW * 0.28f, ry)
                    rowLayout.draw(c)
                    c.restore()
                    val amtPaint = TextPaint(bodyBoldPaint).apply { textAlign = Paint.Align.LEFT }
                    c.drawText(amtStr, pad + cardPad, ry + sp(12.5f), amtPaint)
                }
                sy += maxOf(rowLayout.height.toFloat(), dp(19f)) + dp(5f)
            }
        }

        if (activeExpenses.isNotEmpty()) {
            sy += dp(6f)
            val div2Y = sy
            sectionCmds += { c ->
                c.drawLine(
                    pad + cardPad,
                    div2Y,
                    pad + contentWidth - cardPad,
                    div2Y,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = color(0x40FDA4AF)
                        strokeWidth = dp(1f)
                    },
                )
            }
            sy += dp(10f)
            val eHeaderY = sy
            sectionCmds += { c ->
                drawSplitRow(c, pad + cardPad, eHeaderY, innerW.toFloat(), "خەرجی و لێبڕینی جێگیر", "کۆ: ${formatNumber(summary.totalFixedDeductions)}", sectionTitlePaint, roseValuePaint)
            }
            sy += dp(24f)

            val expensesLine = activeExpenses.joinToString("   •   ") { "${it.type}: ${formatNumber(it.amount)}" }
            val expLayout = buildRtlLayout(expensesLine, bodyBoldPaint, innerW)
            val ey = sy
            sectionCmds += { c ->
                c.save()
                c.translate(pad + cardPad, ey)
                expLayout.draw(c)
                c.restore()
            }
            sy += expLayout.height + dp(10f)

            val afterFixedLayout = buildRtlLayout(
                "کاشی ماوە دوای لێبڕینی جێگیر: ${formatNumber(summary.afterFixedCash)}",
                emeraldPaint,
                innerW,
            )
            val afy = sy
            sectionCmds += { c ->
                c.save()
                c.translate(pad + cardPad, afy)
                afterFixedLayout.draw(c)
                c.restore()
            }
            sy += afterFixedLayout.height + dp(4f)
        }

        val sectionEndY = sy + cardPad
        drawCommands += { c ->
            val rect = RectF(pad, sectionStartY, pad + contentWidth, sectionEndY)
            c.drawRoundRect(rect, dp(18f), dp(18f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = color(0xAA4C0519)
            })
            c.drawRoundRect(rect, dp(18f), dp(18f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(1.2f)
                color = color(0x55FDA4AF)
            })
            sectionCmds.forEach { it(c) }
        }
        y = sectionEndY + dp(14f)

        // Notes Card
        if (r.notes.isNotBlank()) {
            val noteLayout = buildRtlLayout("تێبینی: ${r.notes}", makeTextPaint(boldFont, sp(12.5f), color(0xFFDBEAFE)), innerW)
            val noteStartY = y
            val noteEndY = noteStartY + noteLayout.height + cardPad * 1.6f
            drawCommands += { c ->
                val rect = RectF(pad, noteStartY, pad + contentWidth, noteEndY)
                c.drawRoundRect(rect, dp(14f), dp(14f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = color(0xCC0D1C3D)
                })
                c.drawRoundRect(rect, dp(14f), dp(14f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = dp(1.2f)
                    color = color(0x4460A5FA)
                })
                c.save()
                c.translate(pad + cardPad, noteStartY + cardPad * 0.8f)
                noteLayout.draw(c)
                c.restore()
            }
            y = noteEndY + dp(14f)
        }

        // Footer watermark
        val generatedAt = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).format(Date())
        val footerText = "دیقەی وێنە: 4K Ultra-HD PNG  •  کاتی دروستکردن: $generatedAt"
        val footerLayout = buildCenterLayout(footerText, footerPaint, contentWidth)
        val totalHeight = maxOf((y + footerLayout.height + pad).toInt(), MIN_PORTRAIT_HEIGHT_PX)
        val footerY = totalHeight - pad - footerLayout.height

        drawCommands += { c ->
            c.save()
            c.translate(pad, footerY)
            footerLayout.draw(c)
            c.restore()
        }

        val bitmap = Bitmap.createBitmap(REPORT_4K_WIDTH_PX, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep Navy gradient background matching the app theme
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                totalHeight.toFloat(),
                intArrayOf(
                    color(0xFF0A192F),
                    color(0xFF0F2B5B),
                    color(0xFF1A3A7A),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, REPORT_4K_WIDTH_PX.toFloat(), totalHeight.toFloat(), bgPaint)

        // Subtle outer border frame
        canvas.drawRoundRect(
            RectF(dp(8f), dp(8f), REPORT_4K_WIDTH_PX - dp(8f), totalHeight - dp(8f)),
            dp(22f),
            dp(22f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(1.5f)
                color = color(0x4460A5FA)
            },
        )

        drawCommands.forEach { it(canvas) }
        return bitmap
    }

    private fun drawKpiBox(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        borderColor: Int,
        label: String,
        value: String,
        labelPaint: TextPaint,
        valuePaint: TextPaint,
    ) {
        canvas.drawRoundRect(rect, dp(14f), dp(14f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
        })
        canvas.drawRoundRect(rect, dp(14f), dp(14f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(1.2f)
            color = borderColor
        })
        val innerW = (rect.width() - dp(24f)).toInt()
        val lLayout = buildRtlLayout(label, labelPaint, innerW)
        val vLayout = buildRtlLayout(value, valuePaint, innerW)
        val totalH = lLayout.height + vLayout.height + dp(2f)
        val topY = rect.top + (rect.height() - totalH) / 2f
        canvas.save()
        canvas.translate(rect.left + dp(12f), topY)
        lLayout.draw(canvas)
        canvas.restore()
        canvas.save()
        canvas.translate(rect.left + dp(12f), topY + lLayout.height + dp(2f))
        vLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawSplitRow(
        canvas: Canvas,
        startX: Float,
        topY: Float,
        width: Float,
        rtlLabel: String,
        ltrAmount: String,
        labelPaint: TextPaint,
        amountPaint: TextPaint,
    ) {
        val rightPaint = TextPaint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val leftPaint = TextPaint(amountPaint).apply { textAlign = Paint.Align.LEFT }
        val baseline = topY + labelPaint.textSize
        canvas.drawText(rtlLabel, startX + width, baseline, rightPaint)
        canvas.drawText(ltrAmount, startX, baseline, leftPaint)
    }

    private fun makeTextPaint(typeface: Typeface, textSizePx: Float, colorInt: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            this.color = colorInt
            this.isDither = true
        }
    }

    private fun buildRtlLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        val safeWidth = width.coerceAtLeast(1)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(dp(2f), 1.05f)
            .setIncludePad(false)
            .build()
    }

    private fun buildCenterLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        val safeWidth = width.coerceAtLeast(1)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build()
    }
}
