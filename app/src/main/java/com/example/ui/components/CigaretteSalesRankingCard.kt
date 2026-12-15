package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyRoyal
import com.example.util.formatNumber

private enum class RankingMetric(val label: String) {
    SOLD_QTY("دانە"),
    REVENUE("داهات"),
    PROFIT("قازانج"),
}

@Composable
fun CigaretteSalesRankingCard(
    cigarettes: List<ComputedCigaretteRow>,
    activeMonth: MonthSpec,
    modifier: Modifier = Modifier,
    onItemClick: ((ComputedCigaretteRow) -> Unit)? = null,
) {
    var selectedMetric by remember { mutableStateOf(RankingMetric.SOLD_QTY) }

    val rankedRows = remember(cigarettes, selectedMetric) {
        cigarettes
            .filter { it.item.name.isNotBlank() || it.totalBrought > 0.0 || it.sold > 0.0 }
            .sortedWith(
                compareByDescending<ComputedCigaretteRow> { row ->
                    when (selectedMetric) {
                        RankingMetric.SOLD_QTY -> row.sold
                        RankingMetric.REVENUE -> row.totalRevenue
                        RankingMetric.PROFIT -> row.netProfit
                    }
                }.thenByDescending { it.sold }
                    .thenByDescending { it.totalRevenue }
                    .thenBy { it.item.sortOrder }
            )
    }

    val maxMetricValue = remember(rankedRows, selectedMetric) {
        rankedRows.maxOfOrNull { row ->
            when (selectedMetric) {
                RankingMetric.SOLD_QTY -> row.sold
                RankingMetric.REVENUE -> row.totalRevenue
                RankingMetric.PROFIT -> row.netProfit
            }
        }?.coerceAtLeast(1.0) ?: 1.0
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cigarette_ranking_chart_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Compact Header + Metric Toggle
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
                    Icon(
                        imageVector = Icons.Rounded.Leaderboard,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "ڕیزبەندی فرۆش (${activeMonth.shortLabel})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RankingMetric.entries.forEach { metric ->
                        val active = selectedMetric == metric
                        Surface(
                            color = if (active) NavyRoyal else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedMetric = metric },
                        ) {
                            Text(
                                text = metric.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (rankedRows.isEmpty()) {
                Text(
                    text = "هیچ جگەرەیەک بۆ ${activeMonth.shortLabel} تۆمارنەکراوە",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rankedRows.forEachIndexed { index, row ->
                        val rank = index + 1
                        val rawValue = when (selectedMetric) {
                            RankingMetric.SOLD_QTY -> row.sold
                            RankingMetric.REVENUE -> row.totalRevenue
                            RankingMetric.PROFIT -> row.netProfit
                        }
                        val fraction = if (rawValue > 0.0 && maxMetricValue > 0.0) {
                            (rawValue / maxMetricValue).toFloat().coerceIn(0.03f, 1f)
                        } else {
                            0f
                        }
                        val animatedFraction by animateFloatAsState(
                            targetValue = fraction,
                            animationSpec = tween(durationMillis = 300),
                            label = "rank_bar_$rank",
                        )

                        val barColors = when (rank) {
                            1 -> listOf(AmberDeep, AmberGold)
                            2 -> listOf(EmeraldDeep, EmeraldBright)
                            3 -> listOf(NavyRoyal, IndigoAccent)
                            else -> listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                            )
                        }
                        val rankBadgeBg = when (rank) {
                            1 -> AmberDeep
                            2 -> EmeraldDeep
                            3 -> IndigoAccent
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val rankBadgeFg = if (rank <= 3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(21.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (onItemClick != null) Modifier.clickable { onItemClick(row) }
                                    else Modifier
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Rank badge
                            Surface(
                                color = rankBadgeBg,
                                shape = RoundedCornerShape(5.dp),
                                modifier = Modifier.width(24.dp),
                            ) {
                                Text(
                                    text = "$rank",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = rankBadgeFg,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 1.dp),
                                )
                            }

                            // Cigarette Name
                            Text(
                                text = row.item.name.ifBlank { "#${row.item.sortOrder}" },
                                fontSize = 11.sp,
                                fontWeight = if (rank <= 3) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(106.dp),
                            )

                            // Proportional Horizontal Bar
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            ) {
                                if (animatedFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(barColors)),
                                    )
                                }
                            }

                            // Exact Value
                            Text(
                                text = formatNumber(rawValue),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (rawValue > 0.0) barColors.first() else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                modifier = Modifier.width(48.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
