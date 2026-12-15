package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.components.CigaretteSalesRankingCard
import com.example.ui.components.MonthlyRevenueBreakdownCard
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.util.formatNumber

@Composable
fun AnalyticsTab(
    activeMonth: MonthSpec,
    cigarettes: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    val totalCigPurchaseAll = remember(cigarettes) {
        cigarettes.sumOf { it.totalBrought * it.item.cost }
    }
    val remainingCigCost = remember(cigarettes) {
        cigarettes.sumOf { it.remainingCostValue }
    }
    val totalMonthInflow = summary.initialCash + summary.totalCombinedSales + summary.totalAdditions

    val accentBlue = if (isDarkTheme) Color(0xFF93C5FD) else NavyRoyal
    val accentEmerald = if (isDarkTheme) Color(0xFF34D399) else EmeraldDeep
    val accentAmber = if (isDarkTheme) AmberGold else AmberDeep
    val accentRose = if (isDarkTheme) Color(0xFFFDA4AF) else RoseAlert

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_tab_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Main visual breakdown: Cigarette purchases, in-shop sales, total month money, and % split
            item {
                MonthlyRevenueBreakdownCard(
                    activeMonth = activeMonth,
                    cigarettes = cigarettes,
                    summary = summary,
                )
            }

            // Clear line-by-line summary of the exact numbers requested
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_formula_card"),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isDarkTheme) Color.White.copy(alpha = 0.08f)
                                    else NavyRoyal.copy(alpha = 0.08f)
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "پوختەی ژمارەیی (${activeMonth.shortLabel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "جگەرە و شتەکانی تر",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue,
                            )
                        }

                        AnalyticsSummaryRow(
                            label = "کۆی گشتی کڕینی جگەرە (هەموو هێنراو)",
                            value = formatNumber(totalCigPurchaseAll),
                            valueColor = accentRose,
                        )
                        AnalyticsSummaryRow(
                            label = "تێچووی جگەرەی فرۆشراو",
                            value = formatNumber(summary.totalCigCost),
                            valueColor = accentRose,
                        )
                        if (remainingCigCost > 0.0) {
                            AnalyticsSummaryRow(
                                label = "بەهای جگەرەی ماوە لە دوکان (بە نرخی کڕین)",
                                value = formatNumber(remainingCigCost),
                            )
                        }
                        AnalyticsSummaryRow(
                            label = "فرۆشتنی ناو دوکان (کاش + کارت)",
                            value = formatNumber(summary.totalCombinedSales),
                            valueColor = accentEmerald,
                            highlight = true,
                        )
                        AnalyticsSummaryRow(
                            label = "کۆی گشتی پارەی مانگەکە (لەگەڵ قاسەی سەرەتا و زیادکردن)",
                            value = formatNumber(totalMonthInflow),
                            valueColor = accentBlue,
                        )
                        AnalyticsSummaryRow(
                            label = "پارەی فرۆشی جگەرە (لەو بڕە)",
                            value = formatNumber(summary.totalCigSales),
                            valueColor = accentAmber,
                            highlight = true,
                        )
                        AnalyticsSummaryRow(
                            label = "قازانجی سافی جگەرە",
                            value = formatNumber(summary.cigProfit),
                            valueColor = if (isDarkTheme) EmeraldBright else EmeraldDeep,
                        )
                        AnalyticsSummaryRow(
                            label = "پارەی فرۆشی شتەکانی تر (لەو بڕە)",
                            value = formatNumber(summary.otherSales),
                            valueColor = if (summary.otherSales < 0.0) accentRose else accentEmerald,
                            highlight = true,
                            showDivider = false,
                        )
                    }
                }
            }

            // Cigarette ranking chart right alongside analytics
            item {
                CigaretteSalesRankingCard(
                    cigarettes = cigarettes,
                    activeMonth = activeMonth,
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AnalyticsSummaryRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
    highlight: Boolean = false,
    showDivider: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (highlight) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
                else Color.Transparent
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor,
        )
    }
    if (showDivider) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
