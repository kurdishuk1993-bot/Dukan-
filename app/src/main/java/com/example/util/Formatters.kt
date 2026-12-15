package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ComputedDayRow
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val usSymbols = DecimalFormatSymbols(Locale.US)

private val displayNumberFormatter = object : ThreadLocal<DecimalFormat>() {
    override fun initialValue(): DecimalFormat = DecimalFormat("#,##0.##", usSymbols)
}

private val editableNumberFormatter = object : ThreadLocal<DecimalFormat>() {
    override fun initialValue(): DecimalFormat = DecimalFormat("0.##", usSymbols)
}

fun formatNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "0"
    val normalized = if (kotlin.math.abs(value) < 1e-9) 0.0 else value
    return displayNumberFormatter.get()!!.format(normalized)
}

fun formatEditableNumber(value: Double): String {
    if (value == 0.0) return ""
    val normalized = if (kotlin.math.abs(value) < 1e-9) 0.0 else value
    return editableNumberFormatter.get()!!.format(normalized)
}

fun parseDecimalInput(raw: String): Double {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return 0.0
    return cleaned.toDoubleOrNull() ?: 0.0
}

fun buildLedgerCsv(series: List<ComputedDayRow>): String {
    val sb = StringBuilder()
    sb.append('\uFEFF')
    sb.append("بەروار,فرۆشی کاش,فرۆشی کارت,کۆی فرۆش (کاش و کارت),لێبڕینی ١,ناوی کەس ١,لێبڕینی ٢,ناوی کەس ٢,لێبڕینی ٣,ناوی کەس ٣,کۆی لێبڕینی ڕۆژ,زیادکردن,کۆی پارەی ماوە (کاش),تێبینی\n")
    series.forEach { row ->
        val r = row.record
        val safeRec1 = r.rec1.replace("\"", "\"\"")
        val safeRec2 = r.rec2.replace("\"", "\"\"")
        val safeRec3 = r.rec3.replace("\"", "\"\"")
        val safeNotes = r.notes.replace("\"", "\"\"")
        sb.append("\"${r.day}\",${r.cash},${r.card},${row.combinedSales},${r.ded1},\"$safeRec1\",${r.ded2},\"$safeRec2\",${r.ded3},\"$safeRec3\",${row.totalDeduction},${r.addition},${row.remainingCash},\"$safeNotes\"\n")
    }
    return sb.toString()
}

fun shareCsvExport(
    context: Context,
    csvContent: String,
    monthNumber: Int = 12,
    monthLabel: String = "مانگی ١٢",
): Boolean {
    return try {
        val file = File(context.cacheDir, "hisabati_mangi_${monthNumber}.csv")
        file.writeText(csvContent, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "حساباتی دوکان - $monthLabel")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "هەناردەکردنی فایلی CSV")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }
}
