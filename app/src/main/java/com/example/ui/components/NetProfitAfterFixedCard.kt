package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SmokingRooms
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoseAlert
import com.example.util.formatNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetProfitAfterFixedCard(
    activeMonth: MonthSpec,
    expenses: List<FixedExpense>,
    summary: MonthlyAuditSummary,
    modifier: Modifier = Modifier,
) {
    val totalDeductionsCombined = summary.totalCigCost + summary.totalFixedDeductions
    val netAfterCigAndFixed = summary.totalCombinedSales - totalDeductionsCombined
    val combinedAfterFixedOnly = summary.totalCombinedSales - summary.totalFixedDeductions
    val remainingCashPlusCardAfterFixed = summary.monthCashAfterFixed + summary.totalCardSales
    val cigProfitAfterFixed = summary.cigProfit - summary.totalFixedDeductions
    val activeExpenses = remember(expenses) { expenses.filter { it.amount > 0.0 } }

    val heroResultColor = if (netAfterCigAndFixed < 0.0) Color(0xFFFDA4AF) else Color(0xFF6EE7B7)

    Surface(
        color = NavyDeep,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.42f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("net_profit_after_fixed_card"),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldDeep, NavyDeep)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = AmberGold.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = "کۆی گشتی قازانج دوای تێچووی جگەرە و خەرجییە جێگیرەکان",
                            tint = AmberGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "کۆی گشتی قازانجی سافی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${activeMonth.shortLabel} • (کاش + کارت) − تێچووی جگەرە − جێگیر",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 2x2 Visual Equation Grid: Cash + Card − Cigarette Cost − Fixed Expenses
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EquationPill(
                        icon = Icons.Rounded.Payments,
                        label = "کاش",
                        value = formatNumber(summary.totalCashSales),
                        accent = Color(0xFF6EE7B7),
                        bgColor = Color.Black.copy(alpha = 0.24f),
                        modifier = Modifier.weight(1f),
                    )
                    EquationPill(
                        icon = Icons.Rounded.CreditCard,
                        label = "+ کارت",
                        value = formatNumber(summary.totalCardSales),
                        accent = Color(0xFF93C5FD),
                        bgColor = Color.Black.copy(alpha = 0.24f),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EquationPill(
                        icon = Icons.Rounded.SmokingRooms,
                        label = "− تێچووی جگەرە",
                        value = formatNumber(summary.totalCigCost),
                        accent = AmberGold,
                        bgColor = Color(0xFF78350F).copy(alpha = 0.34f),
                        modifier = Modifier.weight(1f),
                    )
                    EquationPill(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = "− خەرجیی جێگیر",
                        value = formatNumber(summary.totalFixedDeductions),
                        accent = Color(0xFFFDA4AF),
                        bgColor = RoseAlert.copy(alpha = 0.28f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Hero Result Box: (Cash + Card) - Cigarette Cost - Fixed Deductions
            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("net_profit_combined_after_fixed_box"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "فرۆشی مانگ − تێچووی جگەرە − خەرجیی جێگیر",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberGold,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = heroResultColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "سافی",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = heroResultColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = formatNumber(netAfterCigAndFixed),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = heroResultColor,
                    )

                    Text(
                        text = "${formatNumber(summary.totalCombinedSales)} − ${formatNumber(summary.totalCigCost)} − ${formatNumber(summary.totalFixedDeductions)} = ${formatNumber(netAfterCigAndFixed)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            // Active fixed expenses chips for full transparency
            if (activeExpenses.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeExpenses.forEach { exp ->
                        Surface(
                            color = RoseAlert.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFDA4AF).copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "− ${exp.type}: ${formatNumber(exp.amount)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFE4E6),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Clear Detail Rows
            Surface(
                color = Color(0xFF0A1630).copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    NetBreakdownRow(
                        label = "کۆی فرۆشی مانگ (کاش + کارت)",
                        value = formatNumber(summary.totalCombinedSales),
                        valueColor = Color(0xFF6EE7B7),
                        testTag = "net_combined_sales_row",
                    )
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 7.dp),
                    )
                    NetBreakdownRow(
                        label = "کۆی لێبڕین (تێچووی جگەرە + جێگیر)",
                        value = "−${formatNumber(totalDeductionsCombined)}",
                        valueColor = Color(0xFFFDA4AF),
                        testTag = "net_total_deductions_row",
                    )
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 7.dp),
                    )
                    NetBreakdownRow(
                        label = "فرۆش دوای تەنها خەرجیی جێگیر",
                        value = formatNumber(combinedAfterFixedOnly),
                        valueColor = if (combinedAfterFixedOnly < 0.0) Color(0xFFFDA4AF) else Color(0xFF93C5FD),
                        testTag = "net_cash_after_fixed_row",
                    )
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 7.dp),
                    )
                    NetBreakdownRow(
                        label = "کاشی ماوەی مانگ + کارت (بێ باڵانسی سەرەتا)",
                        value = formatNumber(remainingCashPlusCardAfterFixed),
                        valueColor = if (remainingCashPlusCardAfterFixed < 0.0) Color(0xFFFDA4AF) else Color(0xFF93C5FD),
                        icon = Icons.Rounded.AccountBalance,
                        testTag = "net_drawer_plus_card_after_fixed_row",
                    )
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 7.dp),
                    )
                    NetBreakdownRow(
                        label = "قازانجی سافی جگەرە − لێبڕینی جێگیر",
                        value = formatNumber(cigProfitAfterFixed),
                        valueColor = if (cigProfitAfterFixed < 0.0) Color(0xFFFDA4AF) else AmberGold,
                        testTag = "net_cig_profit_after_fixed_row",
                    )
                }
            }
        }
    }
}

@Composable
private fun EquationPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NetBreakdownRow(
    label: String,
    value: String,
    valueColor: Color,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = valueColor,
        )
    }
}
