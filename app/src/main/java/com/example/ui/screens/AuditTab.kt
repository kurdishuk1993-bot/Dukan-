package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AuditCheckResult
import com.example.data.model.AuditReport
import com.example.data.model.AuditSeverity
import com.example.data.model.MonthSpec
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseBurgundy
import com.example.ui.theme.RoseBurgundyDark

/**
 * Strictly read-only automatic audit screen.
 * Contains zero edit, dismiss, ignore, or override controls.
 */
@Composable
fun AuditTab(
    activeMonth: MonthSpec,
    report: AuditReport,
    onClose: (() -> Unit)? = null,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    if (onClose != null) {
        BackHandler(onBack = onClose)
    }

    val (verdictTitle, verdictSubtitle, verdictGradient, verdictAccent) = when (report.overallStatus) {
        AuditSeverity.ERROR -> Quad(
            "هەڵە لە حساباتەکەتدا هەیە",
            "تەنیا بە چاککردنی داتا ئەسڵییەکان ئەنجامەکە دەگۆڕێت",
            listOf(RoseBurgundy, RoseBurgundyDark, NavyDeep),
            Color(0xFFFDA4AF),
        )
        AuditSeverity.WARNING -> Quad(
            "پێویستی بە چاوخشاندنە",
            "هەڵەی گەورە نییە بەڵام چەند خاڵێک هەیە بپشکنرێت",
            listOf(Color(0xFF92400E), Color(0xFF451A03), NavyDeep),
            AmberGold,
        )
        AuditSeverity.PASS -> Quad(
            "حساباتەکەت ڕاستە",
            "هەموو پشکنینە خۆکارەکانی ${activeMonth.shortLabel} دروستن",
            listOf(EmeraldDark, EmeraldDeep, NavyDeep),
            Color(0xFF6EE7B7),
        )
    }

    val passColor = if (isDarkTheme) Color(0xFF34D399) else EmeraldDeep
    val warnColor = if (isDarkTheme) AmberGold else AmberDeep
    val errColor = if (isDarkTheme) Color(0xFFFDA4AF) else RoseAlert

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("audit_tab_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar with Back and Read-Only Lock Badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (onClose != null) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("audit_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "گەڕانەوە",
                                )
                            }
                        }
                        Text(
                            text = "وردبینی خودکار (${activeMonth.shortLabel})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "قفڵکراوە",
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "قفڵکراوە",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            // Verdict Banner Card
            item {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, verdictAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_verdict_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.verticalGradient(verdictGradient))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = when (report.overallStatus) {
                                    AuditSeverity.ERROR -> Icons.Rounded.Error
                                    AuditSeverity.WARNING -> Icons.Rounded.WarningAmber
                                    AuditSeverity.PASS -> Icons.Rounded.CheckCircle
                                },
                                contentDescription = verdictTitle,
                                tint = verdictAccent,
                                modifier = Modifier.size(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = verdictTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                                Text(
                                    text = verdictSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AuditCountPill("هەڵە", report.errorCount, Color(0xFFFDA4AF), Modifier.weight(1f))
                            AuditCountPill("ئاگاداری", report.warningCount, AmberGold, Modifier.weight(1f))
                            AuditCountPill("ڕاست", report.passCount, Color(0xFF6EE7B7), Modifier.weight(1f))
                        }
                    }
                }
            }

            // Locked Auto-Audit Checks List (ERROR -> WARNING -> PASS)
            items(report.checks, key = { it.id }) { check ->
                val accent = when (check.severity) {
                    AuditSeverity.ERROR -> errColor
                    AuditSeverity.WARNING -> warnColor
                    AuditSeverity.PASS -> passColor
                }
                AuditCheckCard(check = check, accent = accent)
            }

            // Read-only disclaimer footer
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "ئەم بەشە بە تەواوی خودکارە و دەسەڵاتی شاردنەوە یان دەستکاریکردنی ئەنجامەکانی نییە.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AuditCountPill(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.28f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun AuditCheckCard(
    check: AuditCheckResult,
    accent: Color,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (check.severity == AuditSeverity.ERROR) 1.5.dp else 1.dp,
            color = if (check.severity == AuditSeverity.PASS) MaterialTheme.colorScheme.outlineVariant
            else accent.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_check_${check.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = when (check.severity) {
                    AuditSeverity.ERROR -> Icons.Rounded.Error
                    AuditSeverity.WARNING -> Icons.Rounded.WarningAmber
                    AuditSeverity.PASS -> Icons.Rounded.CheckCircle
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = check.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!check.metricValue.isNullOrBlank()) {
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = check.metricValue,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
