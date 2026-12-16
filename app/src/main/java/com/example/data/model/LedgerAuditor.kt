package com.example.data.model

import com.example.util.formatNumber
import kotlin.math.abs

enum class AuditSeverity {
    ERROR,
    WARNING,
    PASS,
}

data class AuditCheckResult(
    val id: String,
    val title: String,
    val detail: String,
    val severity: AuditSeverity,
    val metricValue: String? = null,
)

data class AuditReport(
    val checks: List<AuditCheckResult>,
    val errorCount: Int,
    val warningCount: Int,
    val passCount: Int,
) {
    val overallStatus: AuditSeverity
        get() = when {
            errorCount > 0 -> AuditSeverity.ERROR
            warningCount > 0 -> AuditSeverity.WARNING
            else -> AuditSeverity.PASS
        }
}

/**
 * Deterministic, read-only accounting auditor.
 * Users cannot override, hide, or silence checks — the only way to resolve
 * an issue is to fix the underlying record in the ledger.
 */
object LedgerAuditor {

    private const val EPS = 0.01

    fun audit(
        activeMonth: MonthSpec,
        config: LedgerConfig,
        dailySeries: List<ComputedDayRow>,
        cigarettes: List<ComputedCigaretteRow>,
        expenses: List<FixedExpense>,
        summary: MonthlyAuditSummary,
    ): AuditReport {
        val results = mutableListOf<AuditCheckResult>()

        // 1. Independent Cash Drawer Reconciliation
        val rawCash = dailySeries.sumOf { it.record.cash }
        val rawAdd = dailySeries.sumOf { it.record.addition }
        val rawDed = dailySeries.sumOf { it.record.ded1 + it.record.ded2 + it.record.ded3 }
        val expectedDrawerEnd = config.initialCash + rawCash + rawAdd - rawDed
        val negativeDrawerDays = dailySeries.filter { it.remainingCash < -EPS }
        if (abs(expectedDrawerEnd - summary.netRemainingCash) > EPS) {
            results += AuditCheckResult(
                id = "cash_drawer_math",
                title = "هاوکێشەی قاسەی کاش هەڵەی تێدایە",
                detail = "ئەنجامی ژمێردراو (${formatNumber(expectedDrawerEnd)}) یەکسان نییە بە (${formatNumber(summary.netRemainingCash)}).",
                severity = AuditSeverity.ERROR,
                metricValue = formatNumber(expectedDrawerEnd - summary.netRemainingCash),
            )
        } else if (negativeDrawerDays.isNotEmpty()) {
            val daysText = negativeDrawerDays.take(4).joinToString("، ") { it.record.day }
            results += AuditCheckResult(
                id = "cash_drawer_negative",
                title = "قاسەی کاش بووەتە نەرێنی",
                detail = "لەم ڕۆژانەدا لێبڕین زیاتر بووە لە پارەی ناو قاسە: $daysText.",
                severity = AuditSeverity.ERROR,
                metricValue = "${negativeDrawerDays.size} ڕۆژ",
            )
        } else {
            results += AuditCheckResult(
                id = "cash_drawer_math",
                title = "هاوکێشەی قاسەی کاش ڕاستە",
                detail = "هەموو حسابی ڕۆژانە و ماوەی قاسەی ${activeMonth.shortLabel} هاوتان.",
                severity = AuditSeverity.PASS,
                metricValue = formatNumber(summary.netRemainingCash),
            )
        }

        // 2. Combined Sales Math & Negative Input Guard
        val badSalesRows = dailySeries.filter { row ->
            val r = row.record
            abs(row.combinedSales - (r.cash + r.card)) > EPS ||
                r.cash < 0.0 || r.card < 0.0 || r.addition < 0.0 ||
                r.ded1 < 0.0 || r.ded2 < 0.0 || r.ded3 < 0.0
        }
        val expectedCombined = rawCash + dailySeries.sumOf { it.record.card }
        if (badSalesRows.isNotEmpty() || abs(expectedCombined - summary.totalCombinedSales) > EPS) {
            val daysText = badSalesRows.take(4).joinToString("، ") { it.record.day }
            results += AuditCheckResult(
                id = "sales_math",
                title = "هەڵە لە کۆکردنەوەی فرۆش یان ژمارەی نەرێنی",
                detail = if (daysText.isNotBlank()) "پشکنین بۆ ئەم ڕۆژانە بکە: $daysText."
                else "کۆی فرۆش (${formatNumber(summary.totalCombinedSales)}) یەکسان نییە بە کاش + کارت (${formatNumber(expectedCombined)}).",
                severity = AuditSeverity.ERROR,
            )
        } else {
            results += AuditCheckResult(
                id = "sales_math",
                title = "کۆکردنەوەی فرۆش (کاش + کارت) ڕاستە",
                detail = "هیچ ژمارەیەکی نەرێنی یان هەڵەی کۆکردنەوە نییە.",
                severity = AuditSeverity.PASS,
                metricValue = formatNumber(summary.totalCombinedSales),
            )
        }

        // 3. Recorded Day Missing Either Cash or Card
        val partialSalesDays = dailySeries.filter { row ->
            val r = row.record
            (r.cash > 0.0 && r.card == 0.0) || (r.card > 0.0 && r.cash == 0.0)
        }
        if (partialSalesDays.isNotEmpty()) {
            val daysText = partialSalesDays.take(4).joinToString("، ") { it.record.day }
            results += AuditCheckResult(
                id = "missing_card_or_cash",
                title = "ڕۆژ هەیە تەنیا کاش یان تەنیا کارت تۆمارکراوە",
                detail = "دڵنیابە هیچ بڕێکت لەبیر نەکردووە لە: $daysText.",
                severity = AuditSeverity.WARNING,
                metricValue = "${partialSalesDays.size} ڕۆژ",
            )
        }

        // 4. Deductions Missing Reason / Recipient Name
        val missingReasonDays = dailySeries.filter { row ->
            val r = row.record
            (r.ded1 > 0.0 && r.rec1.isBlank()) ||
                (r.ded2 > 0.0 && r.rec2.isBlank()) ||
                (r.ded3 > 0.0 && r.rec3.isBlank())
        }
        if (missingReasonDays.isNotEmpty()) {
            val daysText = missingReasonDays.take(4).joinToString("، ") { it.record.day }
            results += AuditCheckResult(
                id = "deduction_missing_reason",
                title = "لێبڕینی بێ ناو یان هۆکار هەیە",
                detail = "لەم ڕۆژانەدا پارە دەرچووە بەڵام ناو/هۆکار نەنووسراوە: $daysText.",
                severity = AuditSeverity.WARNING,
                metricValue = "${missingReasonDays.size} ڕۆژ",
            )
        } else if (rawDed > 0.0) {
            results += AuditCheckResult(
                id = "deduction_missing_reason",
                title = "هەموو لێبڕینەکان ناو و هۆکاریان هەیە",
                detail = "کۆی لێبڕینی ڕۆژانە: ${formatNumber(rawDed)}.",
                severity = AuditSeverity.PASS,
            )
        }

        // 5. Duplicate Day Sales Check
        val duplicatePairs = dailySeries
            .filter { it.record.cash > 0.0 && it.record.card > 0.0 }
            .groupBy { Pair(it.record.cash, it.record.card) }
            .filterValues { it.size > 1 }
        if (duplicatePairs.isNotEmpty()) {
            val sample = duplicatePairs.values.first().joinToString(" و ") { it.record.day }
            results += AuditCheckResult(
                id = "duplicate_day_sales",
                title = "دوو ڕۆژ هەمان بڕی کاش و کارتیان هەیە",
                detail = "دڵنیابە دووبارە نەنووسراونەتەوە ($sample).",
                severity = AuditSeverity.WARNING,
                metricValue = "${duplicatePairs.size} جووت",
            )
        }

        // 6. Standalone Month Cash Check (excluding opening balance)
        val monthCash = summary.monthCashAfterFixed
        if (summary.totalCombinedSales > 0.0) {
            if (monthCash < 0.0) {
                results += AuditCheckResult(
                    id = "month_cash_balance",
                    title = "کاشی ئەم مانگە (بێ سەرەتا) کورتهێنانی هەیە",
                    detail = "لێبڕین و خەرجییەکان زیاترن لە فرۆشی کاشی ئەم مانگە.",
                    severity = AuditSeverity.WARNING,
                    metricValue = formatNumber(monthCash),
                )
            } else {
                results += AuditCheckResult(
                    id = "month_cash_balance",
                    title = "کاشی ئەم مانگە (بێ سەرەتا) ئەرێنییە",
                    detail = "دوای دەرکردنی لێبڕینی ڕۆژانە و خەرجییە جێگیرەکان ماوە هەیە.",
                    severity = AuditSeverity.PASS,
                    metricValue = formatNumber(monthCash),
                )
            }
        }

        // 7. Cigarette Sales vs Total Shop Sales
        if (summary.totalCombinedSales > 0.0 && summary.totalCigSales > summary.totalCombinedSales + EPS) {
            val diff = summary.totalCigSales - summary.totalCombinedSales
            results += AuditCheckResult(
                id = "cig_vs_shop_sales",
                title = "فرۆشی جگەرە زیاترە لە فرۆشی گشتی دوکان",
                detail = "فرۆشی جگەرە (${formatNumber(summary.totalCigSales)}) زیاترە لە کۆی فرۆشی دوکان (${formatNumber(summary.totalCombinedSales)})؛ ماوەی جگەرە یان فرۆشی ڕۆژانە بپشکنە.",
                severity = AuditSeverity.ERROR,
                metricValue = "+${formatNumber(diff)}",
            )
        } else if (summary.totalCigSales > 0.0 && summary.totalCombinedSales > 0.0) {
            results += AuditCheckResult(
                id = "cig_vs_shop_sales",
                title = "هاوتایی فرۆشی جگەرە و دوکان ڕاستە",
                detail = "فرۆشی جگەرە لە ناو کۆی فرۆشی دوکاندایە و جیاوازیی نائاسایی نییە.",
                severity = AuditSeverity.PASS,
                metricValue = formatNumber(summary.otherSales),
            )
        }

        // 8. Cigarettes Missing Purchase Cost
        val missingCostCigs = cigarettes.filter { (it.totalBrought > 0.0 || it.sold > 0.0) && it.item.cost <= 0.0 }
        if (missingCostCigs.isNotEmpty()) {
            val preview = missingCostCigs.take(4).joinToString("، ") { it.item.name.ifBlank { "#${it.item.sortOrder}" } }
            val extra = if (missingCostCigs.size > 4) " و ${missingCostCigs.size - 4} جۆری تر" else ""
            results += AuditCheckResult(
                id = "cig_missing_cost",
                title = "نرخی کڕینی بەشێک لە جگەرەکان سفرە",
                detail = "بەهۆی ئەمەوە قازانجی سافی ورد نییە: $preview$extra.",
                severity = AuditSeverity.ERROR,
                metricValue = "${missingCostCigs.size} جۆر",
            )
        } else if (cigarettes.any { it.totalBrought > 0.0 }) {
            results += AuditCheckResult(
                id = "cig_missing_cost",
                title = "نرخی کڕینی هەموو جگەرەکان تۆمارکراوە",
                detail = "تێچووی جگەرە بە دروستی هەژمار کراوە.",
                severity = AuditSeverity.PASS,
            )
        }

        // 9. Cigarettes Missing Sell Price
        val missingSellCigs = cigarettes.filter { it.totalBrought > 0.0 && it.item.sell <= 0.0 }
        if (missingSellCigs.isNotEmpty()) {
            val preview = missingSellCigs.take(4).joinToString("، ") { it.item.name.ifBlank { "#${it.item.sortOrder}" } }
            results += AuditCheckResult(
                id = "cig_missing_sell",
                title = "نرخی فرۆشتنی هەندێک جگەرە سفرە",
                detail = "تکایە نرخی فرۆشتن دابنێ بۆ: $preview.",
                severity = AuditSeverity.WARNING,
                metricValue = "${missingSellCigs.size} جۆر",
            )
        }

        // 10. Cigarettes Sold Below Cost
        val lossCigs = cigarettes.filter { it.item.cost > 0.0 && it.item.sell > 0.0 && it.item.sell < it.item.cost }
        if (lossCigs.isNotEmpty()) {
            val preview = lossCigs.take(4).joinToString("، ") { it.item.name.ifBlank { "#${it.item.sortOrder}" } }
            results += AuditCheckResult(
                id = "cig_sell_below_cost",
                title = "نرخی فرۆشتن لە نرخی کڕین کەمترە",
                detail = "لەم جۆرانەدا زیان تۆمارکراوە: $preview.",
                severity = AuditSeverity.ERROR,
                metricValue = "${lossCigs.size} جۆر",
            )
        }

        // 11. Remaining > Brought
        val overRemCigs = cigarettes.filter { it.isOverRemaining }
        if (overRemCigs.isNotEmpty()) {
            val preview = overRemCigs.take(4).joinToString("، ") { it.item.name.ifBlank { "#${it.item.sortOrder}" } }
            results += AuditCheckResult(
                id = "cig_over_remaining",
                title = "ماوەی جگەرە لە بڕی هێنراو زیاترە",
                detail = "هەڵەی ژمارەیی لەم جۆرانەدا هەیە: $preview.",
                severity = AuditSeverity.ERROR,
                metricValue = "${overRemCigs.size} جۆر",
            )
        }

        // 12. All Cigarettes Have Zero Remaining
        val soldCigCount = cigarettes.count { it.sold > 0.0 }
        if (soldCigCount >= 3 && cigarettes.all { it.item.rem <= 0.0 }) {
            results += AuditCheckResult(
                id = "cig_all_rem_zero",
                title = "ماوەی هەموو جگەرەکان سفرە",
                detail = "ئەگەر جەردی کۆتایی مانگت کردووە، بڕی ماوە بنووسە تا فرۆشی جگەرە زیادتر لە ڕاستی دەرنەکەوێت.",
                severity = AuditSeverity.WARNING,
                metricValue = "$soldCigCount جۆر",
            )
        }

        // 13. Fixed Expenses Check
        val activeExpCount = expenses.count { it.amount > 0.0 }
        if (summary.totalCombinedSales > 0.0 && summary.totalFixedDeductions <= 0.0) {
            results += AuditCheckResult(
                id = "fixed_expenses",
                title = "هیچ خەرجییەکی جێگیر تۆمار نەکراوە",
                detail = "ئەگەر کرێ یان کارەبا هەیە، لە بەشی «پوختە» زیادی بکە.",
                severity = AuditSeverity.WARNING,
                metricValue = "0",
            )
        } else {
            results += AuditCheckResult(
                id = "fixed_expenses",
                title = "خەرجییە جێگیرەکان تۆمارکراون",
                detail = "$activeExpCount جۆر خەرجیی جێگیر چالاکن.",
                severity = AuditSeverity.PASS,
                metricValue = formatNumber(summary.totalFixedDeductions),
            )
        }

        // 14. Net Profit Check
        val netProfit = summary.totalCombinedSales - summary.totalCigCost - summary.totalFixedDeductions
        if (summary.totalCombinedSales > 0.0 || summary.totalFixedDeductions > 0.0) {
            results += AuditCheckResult(
                id = "net_month_profit",
                title = if (netProfit >= 0.0) "ئەنجامی کۆتایی مانگ ئەرێنییە" else "ئەنجامی کۆتایی مانگ زیانە",
                detail = "فرۆش (${formatNumber(summary.totalCombinedSales)}) − تێچووی جگەرە (${formatNumber(summary.totalCigCost)}) − جێگیر (${formatNumber(summary.totalFixedDeductions)}).",
                severity = if (netProfit >= 0.0) AuditSeverity.PASS else AuditSeverity.ERROR,
                metricValue = formatNumber(netProfit),
            )
        }

        // Order strictly: ERROR -> WARNING -> PASS
        val ordered = results.sortedBy {
            when (it.severity) {
                AuditSeverity.ERROR -> 0
                AuditSeverity.WARNING -> 1
                AuditSeverity.PASS -> 2
            }
        }
        return AuditReport(
            checks = ordered,
            errorCount = ordered.count { it.severity == AuditSeverity.ERROR },
            warningCount = ordered.count { it.severity == AuditSeverity.WARNING },
            passCount = ordered.count { it.severity == AuditSeverity.PASS },
        )
    }
}
