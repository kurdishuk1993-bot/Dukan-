package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ComputedDayRow
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.data.model.YearMonths
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BlueBannerMid
import com.example.ui.theme.BlueBannerStart
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoDark
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseBurgundy
import com.example.ui.theme.RoseBurgundyDark
import com.example.util.formatNumber

@Composable
fun HeroKpiHeader(
    activeMonth: MonthSpec,
    selectedDayRow: ComputedDayRow,
    allDays: List<ComputedDayRow>,
    summary: MonthlyAuditSummary,
    isDarkTheme: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectMonth: (MonthSpec) -> Unit,
    onSelectDay: (String) -> Unit,
    onImportCsv: () -> Unit,
    onSaveCsvToDevice: () -> Unit,
    onExportCsv: () -> Unit,
    onRequestReset: () -> Unit,
    onRequestClearYear: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenScreenshotMode: () -> Unit,
    intruderCount: Int,
    unseenIntruderCount: Int,
    onOpenIntruderLog: () -> Unit,
    recycleBinCount: Int,
    onOpenRecycleBin: () -> Unit,
    onLockApp: () -> Unit,
    onChangePin: () -> Unit,
) {
    var showDatePickerList by remember { mutableStateOf(false) }
    var showSecurityMenu by remember { mutableStateOf(false) }
    var showCsvMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyMid, NavyRoyal)
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar: Full-width Title + Active Day Cash/Card, with Theme & Expand controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "حساباتی دوکان",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${selectedDayRow.record.day} • کاش: ${formatNumber(selectedDayRow.record.cash)} • کارت: ${formatNumber(selectedDayRow.record.card)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFBFDBFE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HeaderIconAction(
                        icon = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "گۆڕینی ڕوکار",
                        tint = Color.White,
                        testTag = "theme_toggle_button",
                        onClick = onToggleTheme,
                    )
                    HeaderIconAction(
                        icon = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "کردنەوە و داخستنی کارتەکان",
                        tint = Color.White,
                        testTag = "toggle_hero_button",
                        onClick = onToggleExpanded,
                    )
                }
            }

            // Quick Actions Toolbar: Screenshot, CSV, Security/PIN, Reset Month, Clear All Year
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeaderIconAction(
                        icon = Icons.Rounded.CameraAlt,
                        contentDescription = "دۆخی سکرینشۆت",
                        tint = AmberGold,
                        testTag = "screenshot_mode_button",
                        onClick = onOpenScreenshotMode,
                    )
                    Box {
                        HeaderIconAction(
                            icon = Icons.Rounded.Description,
                            contentDescription = "CSV: هاوردە و پاشەکەوت",
                            tint = Color(0xFF6EE7B7),
                            testTag = "export_csv_button",
                            onClick = { showCsvMenu = true },
                        )
                        DropdownMenu(
                            expanded = showCsvMenu,
                            onDismissRequest = { showCsvMenu = false },
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.FileUpload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                text = {
                                    Text(
                                        text = "هاوردەکردنی CSV (زیادکردنی داتا)",
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                onClick = {
                                    showCsvMenu = false
                                    onImportCsv()
                                },
                                modifier = Modifier.testTag("import_csv_menu_item"),
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                    )
                                },
                                text = {
                                    Text(
                                        text = "پاشەکەوتکردنی CSV لە مۆبایل",
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                onClick = {
                                    showCsvMenu = false
                                    onSaveCsvToDevice()
                                },
                                modifier = Modifier.testTag("save_csv_menu_item"),
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                    )
                                },
                                text = {
                                    Text(
                                        text = "هاوبەشکردنی CSV",
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                onClick = {
                                    showCsvMenu = false
                                    onExportCsv()
                                },
                                modifier = Modifier.testTag("share_csv_menu_item"),
                            )
                        }
                    }
                    Box {
                        HeaderIconAction(
                            icon = Icons.Rounded.Lock,
                            contentDescription = "قوفڵ و گۆڕینی PIN",
                            tint = if (unseenIntruderCount > 0) Color(0xFFFDA4AF) else Color(0xFF93C5FD),
                            testTag = "security_menu_button",
                            onClick = { showSecurityMenu = true },
                        )
                        if (unseenIntruderCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444)),
                            )
                        }
                        DropdownMenu(
                            expanded = showSecurityMenu,
                            onDismissRequest = { showSecurityMenu = false },
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraFront,
                                        contentDescription = null,
                                        tint = if (unseenIntruderCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                text = {
                                    Text(
                                        text = "وێنەی هەوڵە هەڵەکان ($intruderCount)",
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                onClick = {
                                    showSecurityMenu = false
                                    onOpenIntruderLog()
                                },
                                modifier = Modifier.testTag("intruder_log_menu_item"),
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                    )
                                },
                                text = { Text("قوفڵکردنی بەرنامە", fontWeight = FontWeight.Bold) },
                                onClick = {
                                    showSecurityMenu = false
                                    onLockApp()
                                },
                                modifier = Modifier.testTag("lock_app_menu_item"),
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                    )
                                },
                                text = { Text("گۆڕینی کۆدی ٤ ژمارەیی", fontWeight = FontWeight.Bold) },
                                onClick = {
                                    showSecurityMenu = false
                                    onChangePin()
                                },
                                modifier = Modifier.testTag("change_pin_menu_item"),
                            )
                        }
                    }
                    HeaderIconAction(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = "گەڕانەوە بۆ داتای ئەسڵی مانگ",
                        tint = Color(0xFFFDE68A),
                        testTag = "reset_data_button",
                        onClick = onRequestReset,
                    )
                    HeaderIconAction(
                        icon = Icons.Rounded.DeleteSweep,
                        contentDescription = "سڕینەوەی هەموو داتای ساڵ بۆ ساڵی نوێ",
                        tint = Color(0xFFFDA4AF),
                        containerColor = Color(0xFFFB7185).copy(alpha = 0.22f),
                        borderColor = Color(0xFFFDA4AF).copy(alpha = 0.45f),
                        testTag = "clear_year_data_button",
                        onClick = onRequestClearYear,
                    )
                    Box {
                        HeaderIconAction(
                            icon = Icons.Rounded.RestoreFromTrash,
                            contentDescription = "سەلەی خۆڵ (گەڕاندنەوەی داتا سڕاوەکان)",
                            tint = if (recycleBinCount > 0) Color(0xFF6EE7B7) else Color(0xFFCBD5E1),
                            containerColor = if (recycleBinCount > 0) {
                                Color(0xFF10B981).copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.11f)
                            },
                            borderColor = if (recycleBinCount > 0) {
                                Color(0xFF6EE7B7).copy(alpha = 0.45f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                            testTag = "recycle_bin_button",
                            onClick = onOpenRecycleBin,
                        )
                        if (recycleBinCount > 0) {
                            Surface(
                                color = Color(0xFF10B981),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                ) {
                                    Text(
                                        text = if (recycleBinCount > 9) "9+" else "$recycleBinCount",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Single prominent combined Month + Day selector button
            Surface(
                color = Color(0xFF182C58).copy(alpha = 0.96f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.4.dp, AmberGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showDatePickerList = true }
                    .testTag("month_day_unified_selector"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "هەڵبژاردنی مانگ و ڕۆژ",
                            tint = AmberGold,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "${activeMonth.shortLabel}  •  ${selectedDayRow.record.day}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Expandable 5 KPI Cards
            AnimatedVisibility(visible = isExpanded) {
                KpiCardsBlock(
                    selectedDayRow = selectedDayRow,
                    netRemainingCash = summary.netRemainingCash,
                    compactMode = true,
                )
            }
        }
    }

    if (showDatePickerList) {
        UnifiedMonthDayPickerDialog(
            activeMonth = activeMonth,
            selectedDay = selectedDayRow.record.day,
            allDays = allDays,
            onSelectMonth = onSelectMonth,
            onSelectDay = { day ->
                onSelectDay(day)
                showDatePickerList = false
            },
            onDismiss = { showDatePickerList = false },
        )
    }
}

@Composable
private fun UnifiedMonthDayPickerDialog(
    activeMonth: MonthSpec,
    selectedDay: String,
    allDays: List<ComputedDayRow>,
    onSelectMonth: (MonthSpec) -> Unit,
    onSelectDay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .testTag("unified_month_day_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyRoyal)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "هەڵبژاردنی مانگ و ڕۆژ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "${activeMonth.shortLabel} • $selectedDay",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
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

                // Single scrollable list containing Months first, then Days
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        Text(
                            text = "مانگەکان (Months)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    items(
                        items = YearMonths.ALL,
                        key = { it.ledgerId },
                    ) { month ->
                        val isSelected = month.ledgerId == activeMonth.ledgerId
                        Surface(
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMonth(month) }
                                .testTag("month_option_${month.monthNumber}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${month.monthNumber}. ${month.shortLabel}",
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "هەڵبژێردراو",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(
                            text = "ڕۆژەکانی ${activeMonth.shortLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    items(
                        items = allDays,
                        key = { it.record.id.ifBlank { it.record.day } },
                    ) { row ->
                        val isDaySelected = row.record.day == selectedDay
                        Surface(
                            color = if (isDaySelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isDaySelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectDay(row.record.day) }
                                .testTag("day_option_${row.record.day}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = row.record.day,
                                    fontSize = 15.sp,
                                    fontWeight = if (isDaySelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isDaySelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (row.isRecorded) {
                                        Text(
                                            text = "فرۆش: ${formatNumber(row.combinedSales)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldDeep,
                                        )
                                    }
                                    if (isDaySelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "هەڵبژێردراو",
                                            tint = EmeraldDeep,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("داخستن", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun KpiCardsBlock(
    selectedDayRow: ComputedDayRow,
    netRemainingCash: Double,
    compactMode: Boolean = false,
) {
    val valueSize = if (compactMode) 24.sp else 32.sp
    val verticalPad = if (compactMode) 10.dp else 14.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Row 1: Today's Cash & Today's Card side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GradientKpiCard(
                title = "کاشی ئەمڕۆ (${selectedDayRow.record.day})",
                value = formatNumber(selectedDayRow.record.cash),
                gradientColors = listOf(EmeraldDeep, EmeraldDark),
                borderColor = Color(0xFF6EE7B7).copy(alpha = 0.45f),
                titleColor = Color(0xFFD1FAE5),
                valueColor = Color.White,
                valueFontSize = valueSize,
                verticalPadding = verticalPad,
                modifier = Modifier.weight(1f),
            )
            GradientKpiCard(
                title = "کارتی ئەمڕۆ (${selectedDayRow.record.day})",
                value = formatNumber(selectedDayRow.record.card),
                gradientColors = listOf(IndigoAccent, IndigoDark),
                borderColor = Color(0xFFA5B4FC).copy(alpha = 0.45f),
                titleColor = Color(0xFFE0E7FF),
                valueColor = Color.White,
                valueFontSize = valueSize,
                verticalPadding = verticalPad,
                modifier = Modifier.weight(1f),
            )
        }

        // Row 2: Combined Today's Cash + Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.45f)),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(BlueBannerStart, BlueBannerMid, BlueBannerStart)
                    )
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = verticalPad),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "کۆی فرۆشی ئەمڕۆ (${selectedDayRow.record.day}) (کاش + کارت)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFDBEAFE),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatNumber(selectedDayRow.combinedSales),
                    fontSize = valueSize,
                    fontWeight = FontWeight.Black,
                    color = AmberGold,
                )
            }
        }

        // Row 3: Remaining Cash & Today's Deduction
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GradientKpiCard(
                title = "کۆی پارەی کاش ماوە",
                value = formatNumber(netRemainingCash),
                gradientColors = listOf(ForestGreen, ForestGreenDark),
                borderColor = Color(0xFF4ADE80).copy(alpha = 0.4f),
                titleColor = Color(0xFFD1FAE5),
                valueColor = Color.White,
                valueFontSize = valueSize,
                verticalPadding = verticalPad,
                modifier = Modifier.weight(1f),
            )
            GradientKpiCard(
                title = "لێبڕینی ئەمڕۆ (${selectedDayRow.record.day})",
                value = formatNumber(selectedDayRow.totalDeduction),
                gradientColors = listOf(RoseBurgundy, RoseBurgundyDark),
                borderColor = Color(0xFFFDA4AF).copy(alpha = 0.35f),
                titleColor = Color(0xFFFFE4E6),
                valueColor = Color.White,
                valueFontSize = valueSize,
                verticalPadding = verticalPad,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun GradientKpiCard(
    title: String,
    value: String,
    gradientColors: List<Color>,
    borderColor: Color,
    titleColor: Color,
    valueColor: Color,
    valueFontSize: androidx.compose.ui.unit.TextUnit,
    verticalPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        color = Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(gradientColors)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = valueFontSize,
                fontWeight = FontWeight.Black,
                color = valueColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    containerColor: Color = Color.White.copy(alpha = 0.11f),
    borderColor: Color = Color.White.copy(alpha = 0.14f),
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
