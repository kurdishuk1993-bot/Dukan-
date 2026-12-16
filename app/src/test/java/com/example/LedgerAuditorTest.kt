package com.example

import com.example.data.model.AuditSeverity
import com.example.data.model.InitialExcelSeed
import com.example.data.model.LedgerAuditor
import com.example.data.model.LedgerCalculator
import com.example.data.model.YearMonths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerAuditorTest {
    @Test
    fun decemberSeedFlagsRealMissingCostsAndCigOverSales() {
        val month = YearMonths.byLedgerId(InitialExcelSeed.LEDGER_ID)
        val config = InitialExcelSeed.createConfigForMonth(month)
        val days = InitialExcelSeed.createDaysForMonth(month)
        val cigs = InitialExcelSeed.createCigarettesForMonth(month)
        val batches = InitialExcelSeed.createBatchesForMonth(month).groupBy { it.cigaretteId }
        val expenses = InitialExcelSeed.createExpensesForMonth(month)

        val series = LedgerCalculator.computeDailySeries(config.initialCash, days)
        val computedCigs = LedgerCalculator.computeCigarettes(cigs, batches)
        val summary = LedgerCalculator.computeMonthlySummary(
            initialCash = config.initialCash,
            dailySeries = series,
            cigarettes = computedCigs,
            expenses = expenses,
        )

        val report = LedgerAuditor.audit(month, config, series, computedCigs, expenses, summary)
        assertEquals(AuditSeverity.ERROR, report.overallStatus)
        assertTrue(report.checks.any { it.id == "cig_missing_cost" && it.severity == AuditSeverity.ERROR })
        assertTrue(report.checks.any { it.id == "cig_vs_shop_sales" && it.severity == AuditSeverity.ERROR })
        assertTrue(report.checks.any { it.id == "cash_drawer_math" && it.severity == AuditSeverity.PASS })
        assertTrue(report.checks.any { it.id == "month_cash_balance" && it.severity == AuditSeverity.WARNING })
        // Errors must appear before warnings and passes
        assertEquals(AuditSeverity.ERROR, report.checks.first().severity)
    }

    @Test
    fun cleanMonthProducesZeroErrorsAndZeroWarnings() {
        val month = YearMonths.ALL.first()
        val config = InitialExcelSeed.createBlankConfigForMonth(month).copy(initialCash = 1000.0)
        val days = InitialExcelSeed.createBlankDaysForMonth(month).map {
            if (it.dayOrder == 1) it.copy(cash = 5000.0, card = 2000.0, ded1 = 500.0, rec1 = "کرێی کار") else it
        }
        val cigs = InitialExcelSeed.createBlankCigarettesForMonth(month).map {
            if (it.sortOrder == 1) it.copy(name = "Test", cost = 50.0, sell = 70.0, q1 = 20.0, rem = 10.0) else it
        }
        val expenses = InitialExcelSeed.createBlankExpensesForMonth(month).map {
            if (it.sortOrder == 1) it.copy(amount = 1000.0) else it
        }

        val series = LedgerCalculator.computeDailySeries(config.initialCash, days)
        val computedCigs = LedgerCalculator.computeCigarettes(cigs, emptyMap())
        val summary = LedgerCalculator.computeMonthlySummary(
            initialCash = config.initialCash,
            dailySeries = series,
            cigarettes = computedCigs,
            expenses = expenses,
        )

        val report = LedgerAuditor.audit(month, config, series, computedCigs, expenses, summary)
        assertEquals(AuditSeverity.PASS, report.overallStatus)
        assertEquals(0, report.errorCount)
        assertEquals(0, report.warningCount)
    }
}
