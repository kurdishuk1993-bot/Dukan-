package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ComputedDayRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseBurgundyDark
import com.example.util.ReportExporter
import com.example.util.formatNumber
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenshotPreviewDialog(
    activeMonth: com.example.data.model.MonthSpec,
    selectedDayRow: ComputedDayRow,
    allDays: List<ComputedDayRow>,
    expenses: List<FixedExpense>,
    summary: MonthlyAuditSummary,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val r = selectedDayRow.record
    val todayDeductions = remember(r) {
        listOfNotNull(
            if (r.ded1 > 0.0 || r.rec1.isNotBlank()) r.rec1.ifBlank { "کەسی ١" } to r.ded1 else null,
            if (r.ded2 > 0.0 || r.rec2.isNotBlank()) r.rec2.ifBlank { "کەسی ٢" } to r.ded2 else null,
            if (r.ded3 > 0.0 || r.rec3.isNotBlank()) r.rec3.ifBlank { "کەسی ٣" } to r.ded3 else null,
        )
    }

    val monthlyDailyDeductions = remember(allDays) {
        allDays.filter { row ->
            row.totalDeduction > 0.0 ||
                row.record.rec1.isNotBlank() ||
                row.record.rec2.isNotBlank() ||
                row.record.rec3.isNotBlank()
        }
    }

    val activeExpenses = remember(expenses) {
        expenses.filter { it.amount > 0.0 }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = NavyDeep,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.35f)),
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("screenshot_preview_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid, NavyRoyal)))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "حساباتی دوکان - ${activeMonth.displayTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                color = AmberGold,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("badge_4k_uhd"),
                            ) {
                                Text(
                                    text = "4K",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = NavyDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "پوختەی ڕۆژی ${r.day} • دیقەی 4K Ultra-HD",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberGold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "داخستن",
                            tint = Color.White,
                        )
                    }
                }

                KpiCardsBlock(
                    selectedDayRow = selectedDayRow,
                    netRemainingCash = summary.netRemainingCash,
                    compactMode = true,
                )

                // Deduction Details Card
                Surface(
                    color = RoseBurgundyDark.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDA4AF).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screenshot_deductions_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "تەفاسیلی لێبڕینەکانی ${r.day}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE4E6),
                            )
                            Surface(
                                color = Color(0xFFFDA4AF).copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "کۆ: ${formatNumber(selectedDayRow.totalDeduction)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFECDD3),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        if (todayDeductions.isEmpty()) {
                            Text(
                                text = "هیچ لێبڕینێک بۆ ئەم ڕۆژە تۆمارنەکراوە",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFECDD3).copy(alpha = 0.8f),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                todayDeductions.forEach { (person, amount) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "• $person",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = formatNumber(amount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFFECDD3),
                                        )
                                    }
                                }
                            }
                        }

                        if (monthlyDailyDeductions.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFFDA4AF).copy(alpha = 0.22f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "لێبڕینە تۆمارکراوەکانی مانگ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AmberGold,
                                )
                                Text(
                                    text = "کۆ: ${formatNumber(summary.totalDailyDeductions)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFECDD3),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                monthlyDailyDeductions.forEach { dayRow ->
                                    val rec = dayRow.record
                                    val peopleSummary = listOfNotNull(
                                        if (rec.ded1 > 0.0 || rec.rec1.isNotBlank()) "${rec.rec1.ifBlank { "١" }}: ${formatNumber(rec.ded1)}" else null,
                                        if (rec.ded2 > 0.0 || rec.rec2.isNotBlank()) "${rec.rec2.ifBlank { "٢" }}: ${formatNumber(rec.ded2)}" else null,
                                        if (rec.ded3 > 0.0 || rec.rec3.isNotBlank()) "${rec.rec3.ifBlank { "٣" }}: ${formatNumber(rec.ded3)}" else null,
                                    ).joinToString(" ، ")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${rec.day} (${peopleSummary.ifBlank { "-" }})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFE4E6),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = formatNumber(dayRow.totalDeduction),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        if (activeExpenses.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFFDA4AF).copy(alpha = 0.22f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "خەرجی و لێبڕینی جێگیر",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFE4E6),
                                )
                                Text(
                                    text = "کۆ: ${formatNumber(summary.totalFixedDeductions)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFECDD3),
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                activeExpenses.forEach { exp ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Text(
                                            text = "${exp.type}: ${formatNumber(exp.amount)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "کاشی ماوە دوای لێبڕینی جێگیر: ${formatNumber(summary.afterFixedCash)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF6EE7B7),
                            )
                        }
                    }
                }

                if (r.notes.isNotBlank()) {
                    Surface(
                        color = Color(0xFF0D1C3D).copy(alpha = 0.8f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "تێبینی: ${r.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFDBEAFE),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // 4K Export Status Banner
                exportStatus?.let { (success, message) ->
                    Surface(
                        color = if (success) EmeraldDeep.copy(alpha = 0.28f) else RoseAlert.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (success) Color(0xFF6EE7B7).copy(alpha = 0.45f) else Color(0xFFFDA4AF).copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_4k_status_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (success) Icons.Rounded.CheckCircle else Icons.Rounded.HighQuality,
                                contentDescription = null,
                                tint = if (success) Color(0xFF6EE7B7) else Color(0xFFFDA4AF),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }

                // 4K UHD Save & Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            exportStatus = null
                            scope.launch {
                                val res = ReportExporter.saveReportToGallery4K(
                                    context = context,
                                    activeMonth = activeMonth,
                                    selectedDayRow = selectedDayRow,
                                    allDays = allDays,
                                    expenses = expenses,
                                    summary = summary,
                                )
                                res.onSuccess { info ->
                                    if (info.savedToGallery) {
                                        exportStatus = true to "بە دیقەی 4K پاشەکەوت کرا (${info.widthPx} × ${info.heightPx} px)"
                                    } else {
                                        val shareFile = info.fileForShare
                                        if (shareFile != null) {
                                            ReportExporter.launchShareIntent(
                                                context = context,
                                                file = shareFile,
                                                title = "ڕاپۆرتی 4K - ${r.day}",
                                            )
                                        }
                                        exportStatus = true to "وێنەی 4K ئامادەکرا (${info.widthPx} × ${info.heightPx} px)"
                                    }
                                }.onFailure { err ->
                                    exportStatus = false to (err.localizedMessage ?: "هەڵە لە دروستکردنی وێنەی 4K")
                                }
                                isExporting = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_4k_report_button"),
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = NavyDeep,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "پاشەکەوت 4K",
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        enabled = !isExporting,
                        onClick = {
                            isExporting = true
                            exportStatus = null
                            scope.launch {
                                val res = ReportExporter.createShareableReport4K(
                                    context = context,
                                    activeMonth = activeMonth,
                                    selectedDayRow = selectedDayRow,
                                    allDays = allDays,
                                    expenses = expenses,
                                    summary = summary,
                                )
                                res.onSuccess { info ->
                                    val file = info.fileForShare
                                    val launched = file != null && ReportExporter.launchShareIntent(
                                        context = context,
                                        file = file,
                                        title = "ڕاپۆرتی 4K - ${r.day}",
                                    )
                                    exportStatus = if (launched) {
                                        true to "ئامادەکرا بۆ هاوبەشکردن (${info.widthPx} × ${info.heightPx} px)"
                                    } else {
                                        false to "هەڵە لە کردنەوەی هاوبەشکردن"
                                    }
                                }.onFailure { err ->
                                    exportStatus = false to (err.localizedMessage ?: "هەڵە لە دروستکردنی وێنەی 4K")
                                }
                                isExporting = false
                            }
                        },
                        border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_4k_report_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "هاوبەشکردن 4K",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
