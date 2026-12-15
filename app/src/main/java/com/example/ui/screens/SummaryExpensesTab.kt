package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.DonutLarge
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.components.CigaretteSalesRankingCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseBurgundy
import com.example.util.formatEditableNumber
import com.example.util.formatNumber
import com.example.util.parseDecimalInput
import kotlinx.coroutines.delay

@Composable
fun SummaryExpensesTab(
    activeMonth: MonthSpec,
    expenses: List<FixedExpense>,
    cigarettes: List<ComputedCigaretteRow>,
    summary: MonthlyAuditSummary,
    onSaveExpense: (FixedExpense) -> Unit,
    onOpenAnalytics: () -> Unit = {},
) {
    var editingExpense by remember { mutableStateOf<FixedExpense?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Prominent shortcut to dedicated شیکاری tab
            item {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAnalytics)
                        .testTag("open_analytics_shortcut_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                color = AmberGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DonutLarge,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "شیکاری کڕینی جگەرە و فرۆش",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "بەشی تایبەتی «شیکاری» بکەرەوە بۆ بینینی ڕێژەی جگەرە و شتەکانی تر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBFDBFE),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = "کردنەوەی بەشی شیکاری",
                            tint = AmberGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Fixed Deductions Section
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "خشتەی لێبڕینی جێگیر و خەرجییەکان",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = activeMonth.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoseAlert,
                            )
                        }

                        expenses.forEachIndexed { idx, exp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingExpense = exp }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("expense_row_${exp.sortOrder}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = exp.type,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = formatNumber(exp.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoseAlert,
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoseBurgundy)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "کۆی لێبڕینی جێگیر:",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = formatNumber(summary.totalFixedDeductions),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFECDD3),
                            )
                        }
                    }
                }
            }

            // 12-Row Monthly Audit Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "پوختەی حساباتی کۆتایی ${activeMonth.shortLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = "حساباتی کاش",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        AuditRow("١. پارەی کاشی پێشوو (باڵانسی سەرەتا)", formatNumber(summary.initialCash))
                        AuditRow("٢. کۆی فرۆشی کاش لە ${activeMonth.shortLabel}", formatNumber(summary.totalCashSales), EmeraldDeep)
                        AuditRow("٣. کۆی فرۆشی کارت لە ${activeMonth.shortLabel}", formatNumber(summary.totalCardSales), IndigoAccent)
                        AuditRow(
                            "٤. کۆی گشتی پارەی فرۆشراوی مانگ (کاش + کارت)",
                            formatNumber(summary.totalCombinedSales),
                            EmeraldDeep,
                            highlight = true,
                        )
                        AuditRow("٥. کۆی پارەی فرۆشراوی جگەرە (نرخی دوکان)", formatNumber(summary.totalCigSales))
                        AuditRow("٦. کۆی نرخی ئەسڵی جگەرەی فرۆشراو (تێچوو)", formatNumber(summary.totalCigCost), RoseAlert)
                        AuditRow(
                            "٧. قازانجی سافی جگەرە",
                            formatNumber(summary.cigProfit),
                            EmeraldDeep,
                            highlight = true,
                        )
                        AuditRow("٨. کۆی پارەی فرۆشی کاڵاکانی تر (کۆی فرۆش - جگەرە)", formatNumber(summary.otherSales))
                        AuditRow("٩. زیادکردنی دەرەکی بۆ قاسە", formatNumber(summary.totalAdditions), EmeraldDeep)
                        AuditRow("١٠. کۆی لێبڕینی جێگیر و خەرجییەکانی مانگ", formatNumber(summary.totalFixedDeductions), RoseAlert)
                        AuditRow("١١. کۆی لێبڕینی ڕۆژانە (ستوونی لێبڕین)", formatNumber(summary.totalDailyDeductions), RoseAlert)

                        // Row 12: Net Cash Remaining
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0F172A))
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "١٢. کۆی پارەی گشتی ماوە (تەنها کاش، دوای لێبڕینەکان)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AmberGold,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "دوای لێبڕینی جێگیر (${formatNumber(summary.totalFixedDeductions)}): ${formatNumber(summary.afterFixedCash)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7),
                                )
                            }
                            Text(
                                text = formatNumber(summary.netRemainingCash),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF34D399),
                            )
                        }
                    }
                }
            }

            // Ranked Cigarette Sales Chart for the active month
            item {
                CigaretteSalesRankingCard(
                    cigarettes = cigarettes,
                    activeMonth = activeMonth,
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
                    Text(text = "دەستکاری خەرجی جێگیر", fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "خودکارانە پاشەکەوت دەبێت ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = typeText,
                        onValueChange = { typeText = it },
                        label = { Text("جۆری خەرجی") },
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
private fun AuditRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
    highlight: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (highlight) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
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
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
