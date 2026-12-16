package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.FixedExpense
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDeep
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
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    var editingExpense by remember { mutableStateOf<FixedExpense?>(null) }

    val netProfit = summary.totalCombinedSales - summary.totalCigCost - summary.totalFixedDeductions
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
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. One Simple Monthly Result Card
            item {
                Surface(
                    color = NavyDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("net_profit_after_fixed_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "پوختەی ${activeMonth.shortLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AmberGold,
                        )

                        SimpleDarkRow(
                            label = "کۆی فرۆش (کاش + کارت)",
                            value = formatNumber(summary.totalCombinedSales),
                            valueColor = Color.White,
                        )
                        SimpleDarkRow(
                            label = "تێچووی جگەرە",
                            value = "− ${formatNumber(summary.totalCigCost)}",
                            valueColor = Color(0xFFFDE68A),
                        )
                        SimpleDarkRow(
                            label = "خەرجییە جێگیرەکان",
                            value = "− ${formatNumber(summary.totalFixedDeductions)}",
                            valueColor = Color(0xFFFDA4AF),
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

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
                                text = formatNumber(netProfit),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = if (netProfit < 0.0) Color(0xFFFDA4AF) else Color(0xFF34D399),
                            )
                        }

                        Text(
                            text = "کاش: ${formatNumber(summary.totalCashSales)}  •  کارت: ${formatNumber(summary.totalCardSales)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFBFDBFE),
                        )
                    }
                }
            }

            // 2. Simple Fixed Expenses List (Tap to edit)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "خەرجییە جێگیرەکان",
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

            // 3. Simple Cash Drawer Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("simple_cash_drawer_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "کاشی ئەم مانگە",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )

                        SimpleLightRow("کاشی فرۆشراو", "+ ${formatNumber(summary.totalCashSales)}", accentEmerald)
                        if (summary.totalAdditions != 0.0) {
                            SimpleLightRow("زیادکردن", "+ ${formatNumber(summary.totalAdditions)}", accentEmerald)
                        }
                        SimpleLightRow("لێبڕینی ڕۆژانە", "− ${formatNumber(summary.totalDailyDeductions)}", accentRose)
                        SimpleLightRow("خەرجییە جێگیرەکان", "− ${formatNumber(summary.totalFixedDeductions)}", accentRose)

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "کاشی ماوە",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = formatNumber(summary.monthCashAfterFixed),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (summary.monthCashAfterFixed < 0.0) accentRose else accentEmerald,
                            )
                        }

                        if (summary.initialCash != 0.0) {
                            Text(
                                text = "پارەی سەرەتای مانگ (تێکەڵ نەکراوە): ${formatNumber(summary.initialCash)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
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
private fun SimpleDarkRow(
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
private fun SimpleLightRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor,
        )
    }
}
