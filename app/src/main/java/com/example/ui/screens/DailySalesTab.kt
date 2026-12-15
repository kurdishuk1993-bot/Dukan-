package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedDayRow
import com.example.data.model.DayRecord
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.util.formatEditableNumber
import com.example.util.formatNumber
import com.example.util.parseDecimalInput
import kotlinx.coroutines.delay

@Composable
fun DailySalesTab(
    activeMonth: MonthSpec,
    dailySeries: List<ComputedDayRow>,
    summary: MonthlyAuditSummary,
    onSaveDayRecord: (DayRecord) -> Unit,
) {
    var isMatrixMode by remember { mutableStateOf(false) }
    var editingSaleDay by remember { mutableStateOf<DayRecord?>(null) }

    val firstDayLabel = dailySeries.firstOrNull()?.record?.day ?: "01-${activeMonth.englishAbbr}"
    val lastDayLabel = dailySeries.lastOrNull()?.record?.day ?: "${activeMonth.dayCount}-${activeMonth.englishAbbr}"

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header Summary Card (without active-days sales chart)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "فرۆشی ڕۆژانە (کاش و کارت)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "$firstDayLabel تا $lastDayLabel • ${activeMonth.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !isMatrixMode,
                                    onClick = { isMatrixMode = false },
                                    label = { Text("لیست") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ViewAgenda, null, Modifier.size(16.dp))
                                    },
                                )
                                FilterChip(
                                    selected = isMatrixMode,
                                    onClick = { isMatrixMode = true },
                                    label = { Text("خشتە") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.TableChart, null, Modifier.size(16.dp))
                                    },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SalesSummaryPill("کۆی کاش", formatNumber(summary.totalCashSales), EmeraldDeep, Modifier.weight(1f))
                            SalesSummaryPill("کۆی کارت", formatNumber(summary.totalCardSales), IndigoAccent, Modifier.weight(1f))
                            SalesSummaryPill("کۆی گشتی", formatNumber(summary.totalCombinedSales), AmberDeep, Modifier.weight(1f))
                        }
                    }
                }
            }

            if (isMatrixMode) {
                item {
                    SalesExcelMatrixTable(
                        dailySeries = dailySeries,
                        summary = summary,
                        onEditDay = { editingSaleDay = it },
                    )
                }
            } else {
                items(
                    items = dailySeries,
                    key = { it.record.id.ifBlank { it.record.day } },
                ) { row ->
                    val r = row.record
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { editingSaleDay = r }
                            .testTag("sales_day_card_${r.day}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = r.day,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.width(62.dp),
                                )
                                Column {
                                    Text(
                                        text = "کاش: ${formatNumber(r.cash)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "کارت: ${formatNumber(r.card)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IndigoAccent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = formatNumber(row.combinedSales),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "دەستکاری فرۆش",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (editingSaleDay != null) {
        val current = editingSaleDay!!
        var lastSavedRecord by remember(current.id) { mutableStateOf(current) }
        var cashText by remember(current.id) { mutableStateOf(formatEditableNumber(current.cash)) }
        var cardText by remember(current.id) { mutableStateOf(formatEditableNumber(current.card)) }

        val updatedRecord = current.copy(
            cash = parseDecimalInput(cashText).coerceAtLeast(0.0),
            card = parseDecimalInput(cardText).coerceAtLeast(0.0),
        )

        LaunchedEffect(cashText, cardText) {
            delay(300L)
            if (updatedRecord != lastSavedRecord) {
                lastSavedRecord = updatedRecord
                onSaveDayRecord(updatedRecord)
            }
        }

        val closeAndFlush = {
            if (updatedRecord != lastSavedRecord) {
                lastSavedRecord = updatedRecord
                onSaveDayRecord(updatedRecord)
            }
            editingSaleDay = null
        }

        AlertDialog(
            onDismissRequest = closeAndFlush,
            title = {
                Column {
                    Text(
                        text = "فرۆشی ڕۆژی ${current.day}",
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "خودکارانە پاشەکەوت دەبێت ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cashText,
                        onValueChange = { cashText = it },
                        label = { Text("فرۆشی کاش") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = cardText,
                        onValueChange = { cardText = it },
                        label = { Text("فرۆشی کارت") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = closeAndFlush) {
                    Text("تەواو")
                }
            },
        )
    }
}

@Composable
private fun SalesSummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = accent.copy(alpha = 0.1f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = accent,
            )
        }
    }
}

@Composable
private fun SalesExcelMatrixTable(
    dailySeries: List<ComputedDayRow>,
    summary: MonthlyAuditSummary,
    onEditDay: (DayRecord) -> Unit,
) {
    val hScroll = rememberScrollState()
    val borderCol = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("جۆری فرۆش", 110.dp, bold = true)
                dailySeries.forEach { TableCell(it.record.day, 72.dp, bold = true) }
                TableCell("کۆی مانگ", 104.dp, bold = true)
            }

            // Cash row
            Row(modifier = Modifier.border(0.5.dp, borderCol)) {
                TableCell("کاش", 110.dp, bold = true, color = EmeraldDeep)
                dailySeries.forEach { row ->
                    Box(modifier = Modifier.clickable { onEditDay(row.record) }) {
                        TableCell(formatNumber(row.record.cash), 72.dp, bold = row.record.cash > 0, color = EmeraldDeep)
                    }
                }
                TableCell(formatNumber(summary.totalCashSales), 104.dp, bold = true, color = EmeraldDeep)
            }

            // Card row
            Row(modifier = Modifier.border(0.5.dp, borderCol)) {
                TableCell("کارت", 110.dp, bold = true, color = IndigoAccent)
                dailySeries.forEach { row ->
                    Box(modifier = Modifier.clickable { onEditDay(row.record) }) {
                        TableCell(formatNumber(row.record.card), 72.dp, bold = row.record.card > 0, color = IndigoAccent)
                    }
                }
                TableCell(formatNumber(summary.totalCardSales), 104.dp, bold = true, color = IndigoAccent)
            }

            // Combined row
            Row(
                modifier = Modifier
                    .background(AmberDeep.copy(alpha = 0.16f))
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("کاش و کارت", 110.dp, bold = true)
                dailySeries.forEach { row ->
                    TableCell(formatNumber(row.combinedSales), 72.dp, bold = true)
                }
                TableCell(formatNumber(summary.totalCombinedSales), 104.dp, bold = true)
            }
        }
    }
}
