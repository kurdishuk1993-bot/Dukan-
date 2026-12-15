package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.SmokingRooms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseBurgundyDark
import com.example.util.formatNumber
import java.util.Locale

@Composable
fun MonthlyRevenueBreakdownCard(
    activeMonth: MonthSpec,
    cigarettes: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    modifier: Modifier = Modifier,
) {
    // Total purchase cost of ALL brought cigarette stock in the active month.
    val totalCigPurchaseAll = remember(cigarettes) {
        cigarettes.sumOf { it.totalBrought * it.item.cost }
    }
    val remainingCigCost = remember(cigarettes) {
        cigarettes.sumOf { it.remainingCostValue }
    }

    val totalMonthSales = summary.totalCombinedSales
    val totalMonthInflow = summary.initialCash + summary.totalCombinedSales + summary.totalAdditions
    val cigSales = summary.totalCigSales
    val otherSales = summary.otherSales

    val hasSales = totalMonthSales > 0.0
    val isCigOverTotal = cigSales > totalMonthSales && totalMonthSales > 0.0

    val cigRatioTarget = remember(cigSales, totalMonthSales) {
        if (totalMonthSales > 0.0) {
            (cigSales / totalMonthSales).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val otherRatioTarget = remember(otherSales, totalMonthSales, cigRatioTarget) {
        if (totalMonthSales > 0.0) {
            (1f - cigRatioTarget).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val animatedCigRatio by animateFloatAsState(
        targetValue = cigRatioTarget,
        animationSpec = tween(durationMillis = 550),
        label = "cig_share_ratio",
    )
    val animatedOtherRatio by animateFloatAsState(
        targetValue = otherRatioTarget,
        animationSpec = tween(durationMillis = 550),
        label = "other_share_ratio",
    )

    val cigPercentText = if (totalMonthSales > 0.0) {
        String.format(Locale.US, "%.1f%%", (cigSales / totalMonthSales) * 100.0)
    } else {
        "0%"
    }
    val otherPercentText = if (totalMonthSales > 0.0) {
        String.format(Locale.US, "%.1f%%", (otherSales / totalMonthSales) * 100.0)
    } else {
        "0%"
    }

    Surface(
        color = NavyDeep,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.28f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_revenue_breakdown_card"),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid, NavyRoyal)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Card Header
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
                        color = AmberGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DonutLarge,
                            contentDescription = "دابەشبوونی پارەی مانگ",
                            tint = AmberGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "شیکاری کڕین و فرۆشی ${activeMonth.shortLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "کڕینی جگەرە • فرۆشی ناو دوکان • بەشی جگەرە و شتەکانی تر",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBFDBFE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Hero Total Month Money Banner
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.42f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breakdown_total_month_card"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "کۆی گشتی پارەی مانگەکە (فرۆش)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFDE68A),
                            )
                        }
                        Surface(
                            color = EmeraldBright.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "کاش + کارت",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6EE7B7),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = formatNumber(totalMonthSales),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )

                    Text(
                        text = "کۆی هەموو پارەی ناو دەست (لەگەڵ قاسەی سەرەتا و زیادکردن): ${formatNumber(totalMonthInflow)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFBFDBFE),
                    )
                }
            }

            // Two-Column Primary Totals: Cigarette Purchases vs In-Shop Sales
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BreakdownStatTile(
                    icon = Icons.Rounded.SmokingRooms,
                    iconTint = Color(0xFFFDA4AF),
                    bgColor = RoseBurgundyDark.copy(alpha = 0.65f),
                    borderColor = Color(0xFFFDA4AF).copy(alpha = 0.35f),
                    title = "کۆی گشتی کڕینی جگەرە",
                    value = formatNumber(totalCigPurchaseAll),
                    valueColor = Color.White,
                    footnote = if (remainingCigCost > 0.0) {
                        "فرۆشراو: ${formatNumber(summary.totalCigCost)} • ماوە: ${formatNumber(remainingCigCost)}"
                    } else {
                        "تێچووی جگەرەی فرۆشراو: ${formatNumber(summary.totalCigCost)}"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("breakdown_cig_purchase_tile"),
                )

                BreakdownStatTile(
                    icon = Icons.Rounded.Storefront,
                    iconTint = Color(0xFF6EE7B7),
                    bgColor = EmeraldDark.copy(alpha = 0.65f),
                    borderColor = EmeraldBright.copy(alpha = 0.38f),
                    title = "فرۆشتنی ناو دوکان",
                    value = formatNumber(totalMonthSales),
                    valueColor = Color(0xFF6EE7B7),
                    footnote = "کاش: ${formatNumber(summary.totalCashSales)} • کارت: ${formatNumber(summary.totalCardSales)}",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("breakdown_shop_sales_tile"),
                )
            }

            // Split Section: How much is Cigarettes vs Other Items
            Surface(
                color = Color(0xFF0A1630).copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breakdown_split_section"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "ئەو پارەیە چەندێکی هی جگەرەیە و چەندێکی هی شتەکانی ترە؟",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Donut Ring Chart
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(116.dp),
                        ) {
                            Canvas(modifier = Modifier.size(116.dp)) {
                                val strokePx = 18.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                val topLeft = Offset(inset, inset)

                                // Base track
                                drawArc(
                                    color = Color.White.copy(alpha = 0.1f),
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

                                    // Other sales arc (Emerald)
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

                                    // Cigarette sales arc (Amber Gold)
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
                                    color = AmberGold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "جگەرە",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDBEAFE),
                                )
                            }
                        }

                        // Legend Breakdown Rows
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SplitLegendRow(
                                dotColor = AmberGold,
                                icon = Icons.Rounded.SmokingRooms,
                                label = "پارەی فرۆشی جگەرە",
                                amount = formatNumber(cigSales),
                                percent = cigPercentText,
                                subText = "قازانجی سافی جگەرە: ${formatNumber(summary.cigProfit)}",
                                subColor = Color(0xFFFDE68A),
                                testTag = "breakdown_cig_sales_row",
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            SplitLegendRow(
                                dotColor = if (otherSales < 0.0) RoseAlert else EmeraldBright,
                                icon = Icons.Rounded.ShoppingBag,
                                label = "فرۆشی شتەکانی تر",
                                amount = formatNumber(otherSales),
                                percent = otherPercentText,
                                subText = "کۆی فرۆش − فرۆشی جگەرە",
                                subColor = if (otherSales < 0.0) Color(0xFFFDA4AF) else Color(0xFF6EE7B7),
                                testTag = "breakdown_other_sales_row",
                            )
                        }
                    }

                    // Horizontal Split Progress Bar
                    if (hasSales) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.12f)),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                    if (animatedCigRatio > 0.005f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(animatedCigRatio.coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(
                                                    Brush.horizontalGradient(listOf(AmberDeep, AmberGold))
                                                ),
                                        )
                                    }
                                    if (animatedOtherRatio > 0.005f) {
                                        Box(
                                            modifier = Modifier
                                                .weight(animatedOtherRatio.coerceAtLeast(0.01f))
                                                .fillMaxHeight()
                                                .background(
                                                    Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldBright))
                                                ),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "جگەرە: $cigPercentText",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberGold,
                                )
                                Text(
                                    text = "شتەکانی تر: $otherPercentText",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (otherSales < 0.0) Color(0xFFFDA4AF) else Color(0xFF6EE7B7),
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = IndigoAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SmokeFree,
                                    contentDescription = null,
                                    tint = Color(0xFFBFDBFE),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "هێشتا فرۆش بۆ ${activeMonth.shortLabel} تۆمارنەکراوە",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDBEAFE),
                                )
                            }
                        }
                    }

                    if (isCigOverTotal) {
                        Surface(
                            color = RoseAlert.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFDA4AF).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "تێبینی: کۆی فرۆشی جگەرە (${formatNumber(cigSales)}) زیاترە لە فرۆشی تۆمارکراوی ڕۆژانەی ناو دوکان (${formatNumber(totalMonthSales)}). دڵنیابەرەوە لە نووسینی فرۆشی ڕۆژانە یان ماوەی جگەرە.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFE4E6),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownStatTile(
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    borderColor: Color,
    title: String,
    value: String,
    valueColor: Color,
    footnote: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = footnote,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SplitLegendRow(
    dotColor: Color,
    icon: ImageVector,
    label: String,
    amount: String,
    percent: String,
    subText: String,
    subColor: Color,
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
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = dotColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp),
            ) {
                Text(
                    text = percent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = dotColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = dotColor,
        )
        Text(
            text = subText,
            style = MaterialTheme.typography.labelSmall,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
