package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoseAlert
import com.example.util.formatNumber
import java.util.Locale

@Composable
fun AnalyticsTab(
    activeMonth: MonthSpec,
    @Suppress("UNUSED_PARAMETER") cigarettes: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    @Suppress("UNUSED_PARAMETER") expenses: List<FixedExpense> = emptyList(),
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    val totalSales = summary.totalCombinedSales
    val netAfterCigAndFixed = totalSales - summary.totalCigCost - summary.totalFixedDeductions
    val cigSales = summary.totalCigSales
    val otherSales = summary.otherSales

    val hasSales = totalSales > 0.0
    val isCigOverTotal = cigSales > totalSales && hasSales

    val cigRatioTarget = remember(cigSales, totalSales) {
        if (totalSales > 0.0) (cigSales / totalSales).toFloat().coerceIn(0f, 1f) else 0f
    }
    val otherRatioTarget = remember(cigRatioTarget, totalSales) {
        if (totalSales > 0.0) (1f - cigRatioTarget).coerceIn(0f, 1f) else 0f
    }

    val animatedCigRatio by animateFloatAsState(
        targetValue = cigRatioTarget,
        animationSpec = tween(durationMillis = 500),
        label = "analytics_cig_ratio",
    )
    val animatedOtherRatio by animateFloatAsState(
        targetValue = otherRatioTarget,
        animationSpec = tween(durationMillis = 500),
        label = "analytics_other_ratio",
    )

    val cigPercentText = if (hasSales) {
        String.format(Locale.US, "%.1f%%", (cigSales / totalSales) * 100.0)
    } else "0%"
    val otherPercentText = if (hasSales) {
        String.format(Locale.US, "%.1f%%", (otherSales / totalSales) * 100.0)
    } else "0%"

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
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Section 1: Total monthly sales − cigarette cost − fixed expenses
            item {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("net_profit_after_fixed_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldDeep, NavyDeep)))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "شیکاری فرۆشی ${activeMonth.shortLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )

                        SimpleDarkCalcRow(
                            label = "کۆی فرۆشی مانگ (کاش + کارت)",
                            value = formatNumber(totalSales),
                            valueColor = Color.White,
                        )
                        Text(
                            text = "کاش: ${formatNumber(summary.totalCashSales)}  •  کارت: ${formatNumber(summary.totalCardSales)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBFDBFE),
                        )

                        SimpleDarkCalcRow(
                            label = "تێچووی جگەرە",
                            value = "− ${formatNumber(summary.totalCigCost)}",
                            valueColor = Color(0xFFFDE68A),
                        )
                        SimpleDarkCalcRow(
                            label = "خەرجییە جێگیرەکان",
                            value = "− ${formatNumber(summary.totalFixedDeductions)}",
                            valueColor = Color(0xFFFDA4AF),
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ماوەی سافی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = formatNumber(netAfterCigAndFixed),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = if (netAfterCigAndFixed < 0.0) Color(0xFFFDA4AF) else Color(0xFF6EE7B7),
                            )
                        }
                    }
                }
            }

            // Section 2: How much of that month's money is cigarettes vs other items
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_split_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "جگەرە و شتەکانی تر",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = formatNumber(totalSales),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = accentEmerald,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Donut Ring
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(116.dp),
                            ) {
                                Canvas(modifier = Modifier.size(116.dp)) {
                                    val strokePx = 18.dp.toPx()
                                    val inset = strokePx / 2f
                                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                    val topLeft = Offset(inset, inset)

                                    drawArc(
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.1f)
                                        else Color.Black.copy(alpha = 0.08f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokePx),
                                    )

                                    if (hasSales) {
                                        val cigSweep = 360f * animatedCigRatio
                                        val otherSweep = 360f * animatedOtherRatio
                                        if (otherSweep > 0.5f) {
                                            drawArc(
                                                color = EmeraldBright,
                                                startAngle = -90f + cigSweep,
                                                sweepAngle = otherSweep,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                            )
                                        }
                                        if (cigSweep > 0.5f) {
                                            drawArc(
                                                color = AmberGold,
                                                startAngle = -90f,
                                                sweepAngle = cigSweep,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (hasSales) cigPercentText else "0%",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = accentAmber,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "جگەرە",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            // Legend
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SplitRow(
                                    dotColor = accentAmber,
                                    title = "پارەی جگەرە",
                                    amount = formatNumber(cigSales),
                                    percent = cigPercentText,
                                    subtitle = "قازانجی جگەرە: ${formatNumber(summary.cigProfit)}",
                                    testTag = "analytics_cig_share_row",
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SplitRow(
                                    dotColor = if (otherSales < 0.0) accentRose else accentEmerald,
                                    title = "شتەکانی تر",
                                    amount = formatNumber(otherSales),
                                    percent = otherPercentText,
                                    subtitle = "کۆی فرۆش − جگەرە",
                                    testTag = "analytics_other_share_row",
                                )
                            }
                        }

                        // Simple horizontal split bar
                        if (hasSales) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isDarkTheme) Color.White.copy(alpha = 0.1f)
                                        else Color.Black.copy(alpha = 0.08f)
                                    ),
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (animatedCigRatio > 0.005f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(animatedCigRatio.coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(AmberGold),
                                        )
                                    }
                                    if (animatedOtherRatio > 0.005f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(animatedOtherRatio.coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(EmeraldBright),
                                        )
                                    }
                                }
                            }
                        }

                        if (isCigOverTotal) {
                            Surface(
                                color = accentRose.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "تێبینی: فرۆشی جگەرە (${formatNumber(cigSales)}) زیاترە لە کۆی فرۆشی تۆمارکراو (${formatNumber(totalSales)}).",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentRose,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SimpleDarkCalcRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8F0),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun SplitRow(
    dotColor: Color,
    title: String,
    amount: String,
    percent: String,
    subtitle: String,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(2.dp),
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
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = percent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                color = dotColor,
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = dotColor,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
