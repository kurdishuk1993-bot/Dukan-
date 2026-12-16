package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.data.model.YearMonths
import com.example.data.model.YearlyMonthSalesPoint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoseAlert
import com.example.util.formatEditableNumber
import com.example.util.formatNumber
import com.example.util.parseDecimalInput
import kotlinx.coroutines.delay

@Composable
fun SummaryExpensesTab(
    activeMonth: MonthSpec,
    expenses: List<FixedExpense>,
    @Suppress("UNUSED_PARAMETER") cigarettes: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    onSaveExpense: (FixedExpense) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenAnalytics: () -> Unit = {},
    yearlySales: List<YearlyMonthSalesPoint> = YearMonths.ALL.map { YearlyMonthSalesPoint(it, 0.0, 0.0) },
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    var editingExpense by remember { mutableStateOf<FixedExpense?>(null) }

    val accentEmerald = if (isDarkTheme) Color(0xFF34D399) else EmeraldDeep
    val accentRose = if (isDarkTheme) Color(0xFFFDA4AF) else RoseAlert

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("summary_expenses_tab_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Editable Fixed Expenses List ONLY
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fixed_expenses_card"),
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "خەرجییە جێگیرەکان (${activeMonth.shortLabel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = formatNumber(summary.totalFixedDeductions),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = accentRose,
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        expenses.forEachIndexed { idx, exp ->
                            val isActive = exp.amount > 0.0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingExpense = exp }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("expense_row_${exp.sortOrder}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = exp.type,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = formatNumber(exp.amount),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isActive) accentRose
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "دەستکاری خەرجی",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (idx < expenses.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            // 2. 12-Month Cash & Card Sales Graph
            item {
                YearlySalesBarChartCard(
                    activeMonth = activeMonth,
                    points = yearlySales,
                    isDarkTheme = isDarkTheme,
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (editingExpense != null) {
        val exp = editingExpense!!
        var typeText by remember(exp.id) { mutableStateOf(exp.type) }
        var amountText by remember(exp.id) { mutableStateOf(formatEditableNumber(exp.amount)) }

        val updatedExpense = exp.copy(
            type = typeText.trim().ifBlank { exp.type },
            amount = parseDecimalInput(amountText).coerceAtLeast(0.0),
        )

        LaunchedEffect(typeText, amountText) {
            delay(300L)
            if (updatedExpense != exp) {
                onSaveExpense(updatedExpense)
            }
        }

        val closeAndFlush = {
            onSaveExpense(updatedExpense)
            editingExpense = null
        }

        AlertDialog(
            onDismissRequest = closeAndFlush,
            title = {
                Column {
                    Text(text = "دەستکاری خەرجی", fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "خۆکار پاشەکەوت دەبێت ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = typeText,
                        onValueChange = { typeText = it },
                        label = { Text("ناو") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("بڕی پارە") },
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
private fun YearlySalesBarChartCard(
    activeMonth: MonthSpec,
    points: List<YearlyMonthSalesPoint>,
    isDarkTheme: Boolean,
) {
    val safePoints = remember(points) {
        if (points.size == 12) points else YearMonths.ALL.map { m ->
            points.firstOrNull { it.month.ledgerId == m.ledgerId } ?: YearlyMonthSalesPoint(m, 0.0, 0.0)
        }
    }

    var selectedMonthNum by remember(activeMonth.monthNumber) { mutableIntStateOf(activeMonth.monthNumber) }
    val selectedPoint = safePoints.firstOrNull { it.month.monthNumber == selectedMonthNum } ?: safePoints.last()

    val yearCashTotal = remember(safePoints) { safePoints.sumOf { it.cashSales } }
    val yearCardTotal = remember(safePoints) { safePoints.sumOf { it.cardSales } }
    val yearCombinedTotal = yearCashTotal + yearCardTotal
    val maxTotal = remember(safePoints) { safePoints.maxOfOrNull { it.totalSales }?.coerceAtLeast(1.0) ?: 1.0 }

    val cashColor = if (isDarkTheme) EmeraldBright else EmeraldDeep
    val cardColor = if (isDarkTheme) Color(0xFF60A5FA) else IndigoAccent
    val gridColor = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        color = NavyDeep,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yearly_sales_chart_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "فرۆشی ١٢ مانگەکە",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Text(
                        text = "داگرە لەسەر هەر مانگێک بۆ بینینی وردەکاری",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFBFDBFE),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChartLegendDot(color = EmeraldBright, label = "کاش")
                    ChartLegendDot(color = Color(0xFF60A5FA), label = "کارت")
                }
            }

            // Selected Month Detail Pill
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.38f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yearly_chart_selected_detail"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = selectedPoint.month.shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = AmberGold,
                        )
                        Text(
                            text = "کاش: ${formatNumber(selectedPoint.cashSales)}  •  کارت: ${formatNumber(selectedPoint.cardSales)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                        )
                    }
                    Text(
                        text = formatNumber(selectedPoint.totalSales),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                }
            }

            // 12-Month Stacked Bar Chart (LTR order: Jan -> Dec)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                    ) {
                        // Subtle horizontal grid lines
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val levels = listOf(0.25f, 0.5f, 0.75f, 1.0f)
                            levels.forEach { level ->
                                val y = size.height * (1f - level)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.14f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (level == 1f) null else dash,
                                )
                            }
                            drawLine(
                                color = Color.White.copy(alpha = 0.28f),
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            safePoints.forEach { pt ->
                                val isSelected = pt.month.monthNumber == selectedMonthNum
                                val cashRatioTarget = (pt.cashSales / maxTotal).toFloat().coerceIn(0f, 1f)
                                val cardRatioTarget = (pt.cardSales / maxTotal).toFloat().coerceIn(0f, 1f)

                                val animCash by animateFloatAsState(
                                    targetValue = cashRatioTarget,
                                    animationSpec = tween(durationMillis = 480),
                                    label = "cash_${pt.month.monthNumber}",
                                )
                                val animCard by animateFloatAsState(
                                    targetValue = cardRatioTarget,
                                    animationSpec = tween(durationMillis = 480),
                                    label = "card_${pt.month.monthNumber}",
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                                        .clickable { selectedMonthNum = pt.month.monthNumber }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                        .testTag("chart_bar_m${pt.month.monthNumber}"),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val barW = (size.width * 0.68f).coerceAtLeast(6.dp.toPx())
                                        val left = (size.width - barW) / 2f
                                        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                                        val cashH = size.height * animCash
                                        val cardH = size.height * animCard

                                        if (cashH > 1f) {
                                            drawRoundRect(
                                                color = EmeraldBright.copy(alpha = if (isSelected) 1f else 0.85f),
                                                topLeft = Offset(left, size.height - cashH),
                                                size = Size(barW, cashH),
                                                cornerRadius = if (cardH > 1f) CornerRadius.Zero else corner,
                                            )
                                        }
                                        if (cardH > 1f) {
                                            drawRoundRect(
                                                color = Color(0xFF60A5FA).copy(alpha = if (isSelected) 1f else 0.85f),
                                                topLeft = Offset(left, (size.height - cashH - cardH).coerceAtLeast(0f)),
                                                size = Size(barW, cardH),
                                                cornerRadius = corner,
                                            )
                                        }
                                        if (cashH <= 1f && cardH <= 1f) {
                                            // Tiny baseline dot for empty months
                                            drawRoundRect(
                                                color = gridColor.copy(alpha = 0.35f),
                                                topLeft = Offset(left, size.height - 3.dp.toPx()),
                                                size = Size(barW, 3.dp.toPx()),
                                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Month numbers / labels row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        safePoints.forEach { pt ->
                            val isSelected = pt.month.monthNumber == selectedMonthNum
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedMonthNum = pt.month.monthNumber }
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${pt.month.monthNumber}",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                    color = if (isSelected) AmberGold else Color(0xFFCBD5E1),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Yearly Totals Strip
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                YearTotalChip("کۆی کاش", formatNumber(yearCashTotal), cashColor.takeIf { isDarkTheme } ?: EmeraldBright, Modifier.weight(1f))
                YearTotalChip("کۆی کارت", formatNumber(yearCardTotal), cardColor.takeIf { isDarkTheme } ?: Color(0xFF60A5FA), Modifier.weight(1f))
                YearTotalChip("کۆی ساڵ", formatNumber(yearCombinedTotal), AmberGold, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}

@Composable
private fun YearTotalChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCBD5E1),
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
