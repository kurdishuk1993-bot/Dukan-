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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedDayRow
import com.example.data.model.DayRecord
import com.example.data.model.LedgerConfig
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.util.formatEditableNumber
import com.example.util.formatNumber
import com.example.util.parseDecimalInput
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLedgerTab(
    activeMonth: MonthSpec,
    config: LedgerConfig,
    dailySeries: List<ComputedDayRow>,
    selectedDayRow: ComputedDayRow,
    summary: MonthlyAuditSummary,
    onUpdateInitialCash: (Double) -> Unit,
    onSetFilterMode: (String) -> Unit,
    onSelectDay: (String) -> Unit,
    onSaveDayRecord: (DayRecord) -> Unit,
) {
    var editingDay by remember { mutableStateOf<DayRecord?>(null) }
    var isTableView by remember { mutableStateOf(false) }

    var initialCashText by remember(config.id, config.initialCash) {
        mutableStateOf(formatEditableNumber(config.initialCash))
    }

    LaunchedEffect(config.id, initialCashText) {
        val parsed = parseDecimalInput(initialCashText)
        if (kotlin.math.abs(parsed - config.initialCash) > 0.0001) {
            delay(350L)
            onUpdateInitialCash(parsed)
        }
    }

    val firstDayLabel = dailySeries.firstOrNull()?.record?.day ?: "01-${activeMonth.englishAbbr}"
    val lastDayLabel = dailySeries.lastOrNull()?.record?.day ?: "${activeMonth.dayCount}-${activeMonth.englishAbbr}"

    val visibleDays = remember(dailySeries, config.dayFilterMode) {
        if (config.dayFilterMode == "recorded") {
            dailySeries.filter { it.isRecorded }
        } else {
            dailySeries
        }
    }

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
            // Initial Cash Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "باڵانسی کاشی پێشوو (${activeMonth.shortLabel})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "سەرمایەی پێش $firstDayLabel • خودکارانە خەزن دەبێت",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = initialCashText,
                            onValueChange = { initialCashText = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .width(116.dp)
                                .testTag("initial_cash_input"),
                        )
                        IconButton(
                            onClick = { onUpdateInitialCash(parseDecimalInput(initialCashText)) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("save_initial_cash_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = "پاشەکەوتکردنی باڵانسی سەرەتا",
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }

            // Filter Mode + View Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allActive = config.dayFilterMode == "all31"
                        Surface(
                            color = if (allActive) NavyRoyal else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (allActive) NavyRoyal else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetFilterMode("all31") }
                                .testTag("filter_all_31_days"),
                        ) {
                            Text(
                                text = "هەموو ${dailySeries.size} ڕۆژەکە",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (allActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            )
                        }

                        val recActive = config.dayFilterMode == "recorded"
                        Surface(
                            color = if (recActive) NavyRoyal else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (recActive) NavyRoyal else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetFilterMode("recorded") }
                                .testTag("filter_recorded_days"),
                        ) {
                            Text(
                                text = "تەنها تۆمارکراوەکان",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (recActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (config.dayFilterMode == "all31") {
                                "پیشاندانی ${dailySeries.size} ڕۆژ ($firstDayLabel تا $lastDayLabel)"
                            } else {
                                "پیشاندانی ${visibleDays.size} ڕۆژی تۆمارکراو"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !isTableView,
                                onClick = { isTableView = false },
                                label = { Text("کارت") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewAgenda,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                            FilterChip(
                                selected = isTableView,
                                onClick = { isTableView = true },
                                label = { Text("خشتە") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.TableChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // Selected Day 3-Person Deduction Quick Strip
            item {
                SelectedDayThreeDeductionsCard(
                    selectedDayRow = selectedDayRow,
                    onEditSelectedDay = { editingDay = selectedDayRow.record },
                )
            }

            if (isTableView) {
                item {
                    DailyExcelTable(
                        initialCash = config.initialCash,
                        selectedDay = config.selectedDay,
                        rows = visibleDays,
                        summary = summary,
                        onRowClick = { row ->
                            onSelectDay(row.record.day)
                            editingDay = row.record
                        },
                    )
                }
            } else {
                // Starting Balance Row Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "باڵانسی پێشوو",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "پارەی کاشی سەرەتای مانگ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                )
                            }
                            Text(
                                text = formatNumber(config.initialCash),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                items(
                    items = visibleDays,
                    key = { it.record.day },
                ) { row ->
                    DailyLedgerDayCard(
                        row = row,
                        isSelected = row.record.day == config.selectedDay,
                        onSelectForScreenshot = { onSelectDay(row.record.day) },
                        onEdit = { editingDay = row.record },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (editingDay != null) {
        val current = editingDay!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingDay = null },
            sheetState = sheetState,
        ) {
            DayEditSheetContent(
                dayRecord = current,
                isSelectedDay = current.day == config.selectedDay,
                onSetAsSelectedDay = { onSelectDay(current.day) },
                onDismiss = { editingDay = null },
                onSave = { updated -> onSaveDayRecord(updated) },
            )
        }
    }
}

@Composable
private fun SelectedDayThreeDeductionsCard(
    selectedDayRow: ComputedDayRow,
    onEditSelectedDay: () -> Unit,
) {
    val r = selectedDayRow.record
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEditSelectedDay)
            .testTag("three_deduction_quick_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "لێبڕینەکانی ${r.day} بۆ ٣ کەس",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "کۆ: ${formatNumber(selectedDayRow.totalDeduction)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeductionSlotPill(
                    index = 1,
                    amount = r.ded1,
                    recipient = r.rec1,
                    modifier = Modifier.weight(1f),
                )
                DeductionSlotPill(
                    index = 2,
                    amount = r.ded2,
                    recipient = r.rec2,
                    modifier = Modifier.weight(1f),
                )
                DeductionSlotPill(
                    index = 3,
                    amount = r.ded3,
                    recipient = r.rec3,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DeductionSlotPill(
    index: Int,
    amount: Double,
    recipient: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = recipient.ifBlank { "کەسی $index" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatNumber(amount),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = if (amount > 0) RoseAlert else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            )
        }
    }
}

@Composable
private fun DailyLedgerDayCard(
    row: ComputedDayRow,
    isSelected: Boolean,
    onSelectForScreenshot: () -> Unit,
    onEdit: () -> Unit,
) {
    val r = row.record
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEdit)
            .testTag("day_card_${r.day}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = r.day,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (isSelected) {
                        Surface(
                            color = NavyRoyal,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "دیاریکراو",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSelectForScreenshot),
                        ) {
                            Text(
                                text = "هەڵبژاردن",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ماوە (کاش)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatNumber(row.remainingCash),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = EmeraldDeep,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "دەستکاری",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricMiniChip(
                    label = "کاش",
                    value = formatNumber(r.cash),
                    valueColor = EmeraldDeep,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniChip(
                    label = "کارت",
                    value = formatNumber(r.card),
                    valueColor = IndigoAccent,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniChip(
                    label = "لێبڕین",
                    value = formatNumber(row.totalDeduction),
                    valueColor = RoseAlert,
                    modifier = Modifier.weight(1f),
                )
                MetricMiniChip(
                    label = "زیادکردن",
                    value = formatNumber(r.addition),
                    valueColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            if (row.totalDeduction > 0 || r.rec1.isNotBlank() || r.rec2.isNotBlank() || r.rec3.isNotBlank()) {
                val persons = listOfNotNull(
                    if (r.ded1 > 0 || r.rec1.isNotBlank()) "${r.rec1.ifBlank { "١" }}: ${formatNumber(r.ded1)}" else null,
                    if (r.ded2 > 0 || r.rec2.isNotBlank()) "${r.rec2.ifBlank { "٢" }}: ${formatNumber(r.ded2)}" else null,
                    if (r.ded3 > 0 || r.rec3.isNotBlank()) "${r.rec3.ifBlank { "٣" }}: ${formatNumber(r.ded3)}" else null,
                ).joinToString(" • ")
                if (persons.isNotBlank()) {
                    Text(
                        text = persons,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseAlert,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (r.notes.isNotBlank()) {
                Text(
                    text = "تێبینی: ${r.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MetricMiniChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DailyExcelTable(
    initialCash: Double,
    selectedDay: String,
    rows: List<ComputedDayRow>,
    summary: MonthlyAuditSummary,
    onRowClick: (ComputedDayRow) -> Unit,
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
            // Header
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("بەروار", 96.dp, bold = true)
                TableCell("کاش", 92.dp, bold = true, color = EmeraldDeep)
                TableCell("کارت", 92.dp, bold = true, color = IndigoAccent)
                TableCell("لێبڕینی ١", 84.dp, bold = true, color = RoseAlert)
                TableCell("ناوی کەس ١", 104.dp, bold = true)
                TableCell("لێبڕینی ٢", 84.dp, bold = true, color = RoseAlert)
                TableCell("ناوی کەس ٢", 104.dp, bold = true)
                TableCell("لێبڕینی ٣", 84.dp, bold = true, color = RoseAlert)
                TableCell("ناوی کەس ٣", 104.dp, bold = true)
                TableCell("کۆی لێبڕین", 96.dp, bold = true, color = RoseAlert)
                TableCell("زیادکردن", 86.dp, bold = true, color = EmeraldDeep)
                TableCell("کۆی پارەی ماوە", 118.dp, bold = true, color = EmeraldDeep)
                TableCell("تێبینی", 170.dp, bold = true)
            }

            // Previous balance row
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("باڵانسی پێشوو", 96.dp, bold = true)
                TableCell(formatNumber(initialCash), 92.dp, bold = true, color = EmeraldDeep)
                TableCell("-", 92.dp)
                TableCell("0", 84.dp)
                TableCell("-", 104.dp)
                TableCell("0", 84.dp)
                TableCell("-", 104.dp)
                TableCell("0", 84.dp)
                TableCell("-", 104.dp)
                TableCell("0", 96.dp, bold = true)
                TableCell("0", 86.dp)
                TableCell(formatNumber(initialCash), 118.dp, bold = true, color = EmeraldDeep)
                TableCell("پارەی کاشی سەرەتای مانگ", 170.dp)
            }

            rows.forEach { row ->
                val r = row.record
                val isSelected = r.day == selectedDay
                Row(
                    modifier = Modifier
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .clickable { onRowClick(row) }
                        .border(0.5.dp, borderCol),
                ) {
                    TableCell(r.day, 96.dp, bold = true)
                    TableCell(formatNumber(r.cash), 92.dp, bold = r.cash > 0, color = EmeraldDeep)
                    TableCell(formatNumber(r.card), 92.dp, color = IndigoAccent)
                    TableCell(formatNumber(r.ded1), 84.dp, color = if (r.ded1 > 0) RoseAlert else Color.Unspecified)
                    TableCell(r.rec1.ifBlank { "-" }, 104.dp)
                    TableCell(formatNumber(r.ded2), 84.dp, color = if (r.ded2 > 0) RoseAlert else Color.Unspecified)
                    TableCell(r.rec2.ifBlank { "-" }, 104.dp)
                    TableCell(formatNumber(r.ded3), 84.dp, color = if (r.ded3 > 0) RoseAlert else Color.Unspecified)
                    TableCell(r.rec3.ifBlank { "-" }, 104.dp)
                    TableCell(formatNumber(row.totalDeduction), 96.dp, bold = true, color = RoseAlert)
                    TableCell(formatNumber(r.addition), 86.dp, color = EmeraldDeep)
                    TableCell(formatNumber(row.remainingCash), 118.dp, bold = true)
                    TableCell(r.notes.ifBlank { "-" }, 170.dp)
                }
            }

            // Footer Totals
            Row(
                modifier = Modifier
                    .background(Color(0xFF0F172A))
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("گشتی", 96.dp, bold = true, color = Color.White)
                TableCell(formatNumber(summary.totalCashSales), 92.dp, bold = true, color = Color(0xFF34D399))
                TableCell(formatNumber(summary.totalCardSales), 92.dp, bold = true, color = Color(0xFFA5B4FC))
                TableCell(formatNumber(rows.sumOf { it.record.ded1 }), 84.dp, bold = true, color = Color(0xFFFDA4AF))
                TableCell("-", 104.dp, color = Color.LightGray)
                TableCell(formatNumber(rows.sumOf { it.record.ded2 }), 84.dp, bold = true, color = Color(0xFFFDA4AF))
                TableCell("-", 104.dp, color = Color.LightGray)
                TableCell(formatNumber(rows.sumOf { it.record.ded3 }), 84.dp, bold = true, color = Color(0xFFFDA4AF))
                TableCell("-", 104.dp, color = Color.LightGray)
                TableCell(formatNumber(summary.totalDailyDeductions), 96.dp, bold = true, color = Color(0xFFFB7185))
                TableCell(formatNumber(summary.totalAdditions), 86.dp, bold = true, color = Color(0xFF6EE7B7))
                TableCell(formatNumber(summary.netRemainingCash), 118.dp, bold = true, color = Color(0xFF34D399))
                TableCell("ماوەی کۆتایی: ${formatNumber(summary.netRemainingCash)}", 170.dp, color = Color(0xFFCBD5E1))
            }
        }
    }
}

@Composable
internal fun TableCell(
    text: String,
    width: Dp,
    bold: Boolean = false,
    color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
        color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp, vertical = 10.dp),
    )
}

@Composable
private fun DayEditSheetContent(
    dayRecord: DayRecord,
    isSelectedDay: Boolean,
    onSetAsSelectedDay: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (DayRecord) -> Unit,
) {
    var cash by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.cash)) }
    var card by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.card)) }
    var ded1 by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.ded1)) }
    var rec1 by remember(dayRecord.id) { mutableStateOf(dayRecord.rec1) }
    var ded2 by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.ded2)) }
    var rec2 by remember(dayRecord.id) { mutableStateOf(dayRecord.rec2) }
    var ded3 by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.ded3)) }
    var rec3 by remember(dayRecord.id) { mutableStateOf(dayRecord.rec3) }
    var addition by remember(dayRecord.id) { mutableStateOf(formatEditableNumber(dayRecord.addition)) }
    var notes by remember(dayRecord.id) { mutableStateOf(dayRecord.notes) }

    val updatedRecord = dayRecord.copy(
        cash = parseDecimalInput(cash).coerceAtLeast(0.0),
        card = parseDecimalInput(card).coerceAtLeast(0.0),
        ded1 = parseDecimalInput(ded1).coerceAtLeast(0.0),
        rec1 = rec1.trim(),
        ded2 = parseDecimalInput(ded2).coerceAtLeast(0.0),
        rec2 = rec2.trim(),
        ded3 = parseDecimalInput(ded3).coerceAtLeast(0.0),
        rec3 = rec3.trim(),
        addition = parseDecimalInput(addition).coerceAtLeast(0.0),
        notes = notes.trim(),
    )

    LaunchedEffect(
        dayRecord.id,
        cash,
        card,
        ded1,
        rec1,
        ded2,
        rec2,
        ded3,
        rec3,
        addition,
        notes,
    ) {
        delay(350L)
        if (updatedRecord != dayRecord) {
            onSave(updatedRecord)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "دەستکاری ڕۆژی ${dayRecord.day}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "خودکارانە پاشەکەوت دەبێت ✓",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (!isSelectedDay) {
                OutlinedButton(onClick = onSetAsSelectedDay) {
                    Text("دیاریکردن بۆ سکرینشۆت")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = cash,
                onValueChange = { cash = it },
                label = { Text("فرۆشی کاش") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = card,
                onValueChange = { card = it },
                label = { Text("فرۆشی کارت") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider()
        Text(
            text = "لێبڕینەکان (تا ٣ کەس)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = RoseAlert,
        )

        DeductionInputRow(1, ded1, { ded1 = it }, rec1, { rec1 = it })
        DeductionInputRow(2, ded2, { ded2 = it }, rec2, { rec2 = it })
        DeductionInputRow(3, ded3, { ded3 = it }, rec3, { rec3 = it })

        HorizontalDivider()

        OutlinedTextField(
            value = addition,
            onValueChange = { addition = it },
            label = { Text("زیادکردن بۆ قاسە") },
            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("تێبینی") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    onSave(updatedRecord)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyRoyal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_day_sheet_button"),
            ) {
                Text("تەواو و داخستن", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun DeductionInputRow(
    slot: Int,
    amount: String,
    onAmountChange: (String) -> Unit,
    recipient: String,
    onRecipientChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = amount,
            onValueChange = onAmountChange,
            label = { Text("لێبڕینی $slot") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(0.9f),
        )
        OutlinedTextField(
            value = recipient,
            onValueChange = onRecipientChange,
            label = { Text("ناوی کەس $slot") },
            singleLine = true,
            modifier = Modifier.weight(1.2f),
        )
    }
}
