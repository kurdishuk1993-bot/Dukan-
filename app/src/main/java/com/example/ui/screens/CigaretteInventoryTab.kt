package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.example.data.model.CigaretteBatch
import com.example.data.model.CigaretteItem
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.data.model.YearMonths
import com.example.ui.components.CigaretteSalesRankingCard
import com.example.ui.components.RemainingCigarettesShareCard
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.util.formatNumber

private enum class InventoryViewMode {
    CARDS,
    TABLE,
    CHART,
    REMAINING,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CigaretteInventoryTab(
    activeMonth: MonthSpec,
    items: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    onSelectMonth: (MonthSpec) -> Unit,
    onSaveCigaretteWithBatches: (CigaretteItem, List<CigaretteBatch>) -> Unit,
    onAddBroughtBatch: (CigaretteItem, String, Double, String) -> Unit,
    onAddNewCigarette: (String, Double, Double, Double, String, String) -> Unit,
    onCarryOverToNextMonth: () -> Unit = {},
) {
    var searchQuery by remember { mutableStateOf("") }
    var onlyNonEmpty by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(InventoryViewMode.CARDS) }
    var editingRow by remember { mutableStateOf<ComputedCigaretteRow?>(null) }
    var quickAddRow by remember { mutableStateOf<ComputedCigaretteRow?>(null) }
    var showAddNewDialog by remember { mutableStateOf(false) }
    var monthMenuExpanded by remember { mutableStateOf(false) }

    val recordedCount = remember(items) {
        items.count { it.item.name.isNotBlank() || it.totalBrought > 0.0 || it.item.sell > 0.0 }
    }
    val totalBatchCount = remember(items) { items.sumOf { it.batches.size } }
    val totalBroughtAll = remember(items) { items.sumOf { it.totalBrought } }
    val totalSoldAll = remember(items) { items.sumOf { it.sold } }
    val totalRemainingAll = remember(items) { items.sumOf { it.item.rem } }
    val remainingItemCount = remember(items) { items.count { it.item.rem > 0.0 } }
    val nextMonth = remember(activeMonth) { YearMonths.nextMonth(activeMonth) }
    val totalRemainingSellVal = remember(items) { items.sumOf { it.remainingSellValue } }
    val topSeller = remember(items) {
        items.filter { it.sold > 0.0 }.maxByOrNull { it.sold }
    }

    val filtered = remember(items, searchQuery, onlyNonEmpty) {
        items.filter { row ->
            val matchesQuery = searchQuery.isBlank() ||
                row.item.name.contains(searchQuery, ignoreCase = true) ||
                row.item.sortOrder.toString() == searchQuery.trim() ||
                row.batches.any {
                    it.label.contains(searchQuery, ignoreCase = true) ||
                        it.note.contains(searchQuery, ignoreCase = true)
                }
            val matchesNonEmpty = !onlyNonEmpty ||
                row.item.name.isNotBlank() ||
                row.totalBrought > 0.0 ||
                row.item.sell > 0.0
            matchesQuery && matchesNonEmpty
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
            val isCompactHeader = viewMode == InventoryViewMode.CHART || viewMode == InventoryViewMode.REMAINING
            // Summary Header Card (compact in CHART/REMAINING modes so entire view fits on one screen)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = if (isCompactHeader) 8.dp else 14.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeader) 4.dp else 10.dp),
                    ) {
                        if (!isCompactHeader) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Inventory2,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                    )
                                    Column {
                                        Text(
                                            text = "جەردی جگەرە (${activeMonth.shortLabel})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        Text(
                                            text = "$recordedCount کاڵا • $totalBatchCount بارە هێنراوی سەربەخۆ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = { showAddNewDialog = true },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NavyRoyal.copy(alpha = 0.12f),
                                        contentColor = NavyRoyal,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("add_new_cigarette_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("کاڵای نوێ", fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            // 12-Month Selector for Independent Monthly Cigarette Inventory
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = NavyRoyal.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NavyRoyal.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { monthMenuExpanded = true }
                                        .testTag("cig_month_selector_dropdown"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = "هەڵبژاردنی مانگی جەرد",
                                                tint = NavyRoyal,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "مانگی جەرد: ${activeMonth.shortLabel}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = NavyRoyal,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = NavyRoyal,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                CigaretteMonthDropdownMenu(
                                    expanded = monthMenuExpanded,
                                    activeMonth = activeMonth,
                                    onDismissRequest = { monthMenuExpanded = false },
                                    onSelectMonth = { month ->
                                        monthMenuExpanded = false
                                        onSelectMonth(month)
                                    },
                                )
                            }

                            // Automatic + one-tap remaining stock carryover to next month
                            FilledTonalButton(
                                onClick = onCarryOverToNextMonth,
                                enabled = remainingItemCount > 0,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = EmeraldDeep.copy(alpha = 0.12f),
                                    contentColor = EmeraldDeep,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("carry_over_cigarettes_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DriveFileMove,
                                    contentDescription = "گواستنەوەی ماوەی جگەرە",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (remainingItemCount > 0) {
                                        "گواستنەوەی ماوە ($remainingItemCount جۆر) بۆ ${nextMonth.shortLabel}"
                                    } else {
                                        "ماوەی جگەرە خۆکار دەچێتە ${nextMonth.shortLabel}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InvMetricBox("کۆی تێچوو", formatNumber(summary.totalCigCost), RoseAlert, Modifier.weight(1f))
                                InvMetricBox("کۆی داهات", formatNumber(summary.totalCigSales), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                InvMetricBox("قازانجی سافی", formatNumber(summary.cigProfit), EmeraldDeep, Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                InvMiniChip("کۆی هێنراو", formatNumber(totalBroughtAll), Modifier.weight(1f))
                                InvMiniChip("کۆی فرۆشراو", formatNumber(totalSoldAll), Modifier.weight(1f))
                                InvMiniChip("کۆی ماوە", formatNumber(totalRemainingAll), Modifier.weight(1f))
                                InvMiniChip("بەهای ماوە", formatNumber(totalRemainingSellVal), Modifier.weight(1f))
                            }

                            if (topSeller != null) {
                                Surface(
                                    color = AmberGold.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AmberDeep.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewMode = InventoryViewMode.CHART }
                                        .testTag("open_cig_ranking_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEvents,
                                                contentDescription = null,
                                                tint = AmberDeep,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = "پڕفرۆشترین: ${topSeller.item.name.ifBlank { "#${topSeller.item.sortOrder}" }} (${formatNumber(topSeller.sold)} دانە)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = "بینینی گرافیک ▾",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Black,
                                            color = AmberDeep,
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("گەڕان بە ناو، ژمارە، یان ناونیشانی هێنراو...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cigarette_search_input"),
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!isCompactHeader) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = !onlyNonEmpty,
                                        onClick = { onlyNonEmpty = false },
                                        label = { Text("هەموو (${items.size})") },
                                    )
                                    FilterChip(
                                        selected = onlyNonEmpty,
                                        onClick = { onlyNonEmpty = true },
                                        label = { Text("تۆمارکراو ($recordedCount)") },
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                    Surface(
                                        color = NavyRoyal.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { monthMenuExpanded = true }
                                            .testTag("cig_chart_month_selector_dropdown"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = activeMonth.shortLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = NavyRoyal,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = "گۆڕینی مانگ",
                                                tint = NavyRoyal,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    CigaretteMonthDropdownMenu(
                                        expanded = monthMenuExpanded,
                                        activeMonth = activeMonth,
                                        onDismissRequest = { monthMenuExpanded = false },
                                        onSelectMonth = { month ->
                                            monthMenuExpanded = false
                                            onSelectMonth(month)
                                        },
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                FilterChip(
                                    selected = viewMode == InventoryViewMode.CARDS,
                                    onClick = { viewMode = InventoryViewMode.CARDS },
                                    label = { Text("کارت") },
                                    leadingIcon = { Icon(Icons.Rounded.ViewAgenda, null, Modifier.size(16.dp)) },
                                )
                                FilterChip(
                                    selected = viewMode == InventoryViewMode.TABLE,
                                    onClick = { viewMode = InventoryViewMode.TABLE },
                                    label = { Text("خشتە") },
                                    leadingIcon = { Icon(Icons.Rounded.TableChart, null, Modifier.size(16.dp)) },
                                )
                                FilterChip(
                                    selected = viewMode == InventoryViewMode.CHART,
                                    onClick = { viewMode = InventoryViewMode.CHART },
                                    label = { Text("گرافیک") },
                                    leadingIcon = { Icon(Icons.Rounded.Leaderboard, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("cigarette_chart_tab_chip"),
                                )
                                FilterChip(
                                    selected = viewMode == InventoryViewMode.REMAINING,
                                    onClick = { viewMode = InventoryViewMode.REMAINING },
                                    label = { Text("ماوە") },
                                    leadingIcon = { Icon(Icons.Rounded.FactCheck, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("cigarette_remaining_tab_chip"),
                                )
                            }
                        }
                    }
                }
            }

            when (viewMode) {
                InventoryViewMode.REMAINING -> {
                    item {
                        RemainingCigarettesShareCard(
                            activeMonth = activeMonth,
                            cigarettes = items,
                            onItemClick = { editingRow = it },
                        )
                    }
                }
                InventoryViewMode.CHART -> {
                    item {
                        CigaretteSalesRankingCard(
                            cigarettes = items,
                            activeMonth = activeMonth,
                            onItemClick = { editingRow = it },
                        )
                    }
                }
                InventoryViewMode.TABLE -> {
                    item {
                        InventoryExcelTable(
                            rows = filtered,
                            summary = summary,
                            onRowClick = { editingRow = it },
                        )
                    }
                }
                InventoryViewMode.CARDS -> {
                    items(
                        items = filtered,
                        key = { it.item.id.ifBlank { "row_${it.item.sortOrder}" } },
                    ) { row ->
                        CigaretteCardItem(
                            row = row,
                            onOpenEdit = { editingRow = row },
                            onOpenQuickAdd = { quickAddRow = row },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (editingRow != null) {
        val current = editingRow!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingRow = null },
            sheetState = sheetState,
        ) {
            CigaretteEditSheetContent(
                row = current,
                onDismiss = { editingRow = null },
                onSave = { updatedItem, updatedBatches ->
                    onSaveCigaretteWithBatches(updatedItem, updatedBatches)
                },
            )
        }
    }

    if (quickAddRow != null) {
        val current = quickAddRow!!
        QuickAddBatchDialog(
            row = current,
            onDismiss = { quickAddRow = null },
            onConfirm = { label, quantity, note ->
                onAddBroughtBatch(current.item, label, quantity, note)
                quickAddRow = null
            },
        )
    }

    if (showAddNewDialog) {
        val nextSortOrder = (items.maxOfOrNull { it.item.sortOrder } ?: 0) + 1
        AddNewCigaretteDialog(
            nextSortOrder = nextSortOrder,
            onDismiss = { showAddNewDialog = false },
            onConfirm = { name, cost, sell, initialQty, initialLabel, initialNote ->
                onAddNewCigarette(name, cost, sell, initialQty, initialLabel, initialNote)
                showAddNewDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CigaretteCardItem(
    row: ComputedCigaretteRow,
    onOpenEdit: () -> Unit,
    onOpenQuickAdd: () -> Unit,
) {
    val item = row.item
    val isFilled = item.name.isNotBlank() || row.totalBrought > 0.0 || row.batches.isNotEmpty()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (row.isOverRemaining) RoseAlert.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenEdit)
            .testTag("cig_card_${item.sortOrder}"),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "${item.sortOrder}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = item.name.ifBlank { "ڕیزی بەتاڵ #${item.sortOrder} (پەنجە بنێ بۆ زیادکردن)" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isFilled) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isFilled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = EmeraldDeep.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenQuickAdd)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_add_batch_${item.sortOrder}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "زیادکردنی هێنراو",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "هێنراو",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                            )
                        }
                    }

                    Text(
                        text = formatNumber(row.netProfit),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = EmeraldDeep,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "دەستکاری کاڵا",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (row.isOverRemaining) {
                Surface(
                    color = RoseAlert.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = RoseAlert,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "ئاگاداری: ماوە (${formatNumber(item.rem)}) لە کۆی هێنراو (${formatNumber(row.totalBrought)}) زیاترە!",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoseAlert,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (row.batches.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    row.batches.forEachIndexed { idx, batch ->
                        val noteSuffix = if (batch.note.isNotBlank()) " (${batch.note})" else ""
                        Surface(
                            color = NavyRoyal.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "#${idx + 1}: ${formatNumber(batch.quantity)}$noteSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NavyRoyal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (isFilled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InvMiniChip("هێنراو", formatNumber(row.totalBrought), Modifier.weight(1f))
                    InvMiniChip("ماوە", formatNumber(item.rem), Modifier.weight(1f))
                    InvMiniChip("فرۆشراو", formatNumber(row.sold), Modifier.weight(1f))
                    InvMiniChip("داهات", formatNumber(row.totalRevenue), Modifier.weight(1f))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "تێچوو: ${formatNumber(row.totalCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoseAlert,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "قازانج/١: ${formatNumber(row.unitProfit)} (${formatNumber(row.profitMarginPercent)}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "بەهای ماوە: ${formatNumber(row.remainingSellValue)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun InvMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = color.copy(alpha = 0.09f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = color)
        }
    }
}

@Composable
private fun InvMiniChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InventoryExcelTable(
    rows: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    onRowClick: (ComputedCigaretteRow) -> Unit,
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
                TableCell("ژ", 44.dp, bold = true)
                TableCell("ناوی کاڵا", 140.dp, bold = true)
                TableCell("بارەکان", 68.dp, bold = true)
                TableCell("کۆی هێنراو", 88.dp, bold = true)
                TableCell("ماوە", 74.dp, bold = true)
                TableCell("فرۆشراو", 82.dp, bold = true, color = EmeraldDeep)
                TableCell("کڕین (١)", 76.dp, bold = true)
                TableCell("فرۆشتن (١)", 82.dp, bold = true)
                TableCell("قازانج (١)", 80.dp, bold = true, color = EmeraldDeep)
                TableCell("کۆی تێچوو", 92.dp, bold = true, color = RoseAlert)
                TableCell("کۆی داهات", 96.dp, bold = true, color = MaterialTheme.colorScheme.primary)
                TableCell("قازانجی سافی", 104.dp, bold = true, color = EmeraldDeep)
            }

            rows.forEach { row ->
                val item = row.item
                Row(
                    modifier = Modifier
                        .clickable { onRowClick(row) }
                        .border(0.5.dp, borderCol),
                ) {
                    TableCell("${item.sortOrder}", 44.dp, bold = true)
                    TableCell(item.name.ifBlank { "-" }, 140.dp, bold = item.name.isNotBlank())
                    TableCell("${row.batches.size}", 68.dp)
                    TableCell(formatNumber(row.totalBrought), 88.dp, bold = true)
                    TableCell(formatNumber(item.rem), 74.dp)
                    TableCell(formatNumber(row.sold), 82.dp, bold = true, color = EmeraldDeep)
                    TableCell(formatNumber(item.cost), 76.dp)
                    TableCell(formatNumber(item.sell), 82.dp)
                    TableCell(formatNumber(row.unitProfit), 80.dp, color = EmeraldDeep)
                    TableCell(formatNumber(row.totalCost), 92.dp, color = RoseAlert)
                    TableCell(formatNumber(row.totalRevenue), 96.dp, color = MaterialTheme.colorScheme.primary)
                    TableCell(formatNumber(row.netProfit), 104.dp, bold = true, color = EmeraldDeep)
                }
            }

            Row(
                modifier = Modifier
                    .background(Color(0xFF0F172A))
                    .border(0.5.dp, borderCol),
            ) {
                TableCell("کۆ", 44.dp, bold = true, color = Color.White)
                TableCell("گشتی", 140.dp, bold = true, color = Color.White)
                TableCell("${rows.sumOf { it.batches.size }}", 68.dp, bold = true, color = Color.White)
                TableCell(formatNumber(rows.sumOf { it.totalBrought }), 88.dp, bold = true, color = Color(0xFFFCD34D))
                TableCell(formatNumber(rows.sumOf { it.item.rem }), 74.dp, bold = true, color = Color.White)
                TableCell(formatNumber(rows.sumOf { it.sold }), 82.dp, bold = true, color = Color(0xFFFCD34D))
                TableCell("-", 76.dp, color = Color.LightGray)
                TableCell("-", 82.dp, color = Color.LightGray)
                TableCell("-", 80.dp, color = Color.LightGray)
                TableCell(formatNumber(summary.totalCigCost), 92.dp, bold = true, color = Color(0xFFFDA4AF))
                TableCell(formatNumber(summary.totalCigSales), 96.dp, bold = true, color = Color(0xFF7DD3FC))
                TableCell(formatNumber(summary.cigProfit), 104.dp, bold = true, color = Color(0xFF34D399))
            }
        }
    }
}

@Composable
private fun CigaretteMonthDropdownMenu(
    expanded: Boolean,
    activeMonth: MonthSpec,
    onDismissRequest: () -> Unit,
    onSelectMonth: (MonthSpec) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.heightIn(max = 360.dp),
    ) {
        YearMonths.ALL.forEach { month ->
            val isSelected = month.ledgerId == activeMonth.ledgerId
            DropdownMenuItem(
                text = {
                    Text(
                        text = "${month.monthNumber}. ${month.shortLabel}",
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isSelected) NavyRoyal else MaterialTheme.colorScheme.onSurface,
                    )
                },
                trailingIcon = {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "هەڵبژێردراوە",
                            tint = NavyRoyal,
                        )
                    }
                },
                onClick = { onSelectMonth(month) },
                modifier = Modifier.testTag("cig_month_option_${month.monthNumber}"),
            )
        }
    }
}
