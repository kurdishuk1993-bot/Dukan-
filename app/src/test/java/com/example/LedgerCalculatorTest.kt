package com.example

import com.example.data.model.InitialExcelSeed
import com.example.data.model.LedgerCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerCalculatorTest {
    @Test
    fun initialExcelSeedMatchesExactCalculations() {
        val days = InitialExcelSeed.create31Days()
        val cigarettes = InitialExcelSeed.create50Cigarettes()
        val batchesMap = InitialExcelSeed.createInitialCigaretteBatches().groupBy { it.cigaretteId }
        val expenses = InitialExcelSeed.createFixedExpenses()

        assertEquals(31, days.size)
        assertEquals(50, cigarettes.size)
        assertEquals(5, expenses.size)

        val series = LedgerCalculator.computeDailySeries(InitialExcelSeed.INITIAL_CASH, days)
        val computedCigs = LedgerCalculator.computeCigarettes(cigarettes, batchesMap)
        val summary = LedgerCalculator.computeMonthlySummary(
            initialCash = InitialExcelSeed.INITIAL_CASH,
            dailySeries = series,
            cigarettes = computedCigs,
            expenses = expenses,
        )

        assertEquals(5760.0, summary.initialCash, 0.001)
        assertEquals(31540.0, summary.totalCashSales, 0.001)
        assertEquals(20160.0, summary.totalCardSales, 0.001)
        assertEquals(51700.0, summary.totalCombinedSales, 0.001)
        assertEquals(58013.5, summary.totalCigSales, 0.001)
        assertEquals(13632.0, summary.totalCigCost, 0.001)
        assertEquals(44381.5, summary.cigProfit, 0.001)
        assertEquals(-6313.5, summary.otherSales, 0.001)
        assertEquals(0.0, summary.totalAdditions, 0.001)
        assertEquals(3720.0, summary.totalFixedDeductions, 0.001)
        assertEquals(30970.0, summary.totalDailyDeductions, 0.001)
        assertEquals(6330.0, summary.netRemainingCash, 0.001)
        assertEquals(2610.0, summary.afterFixedCash, 0.001)
        assertEquals(570.0, summary.monthCashBeforeFixed, 0.001)
        assertEquals(-3150.0, summary.monthCashAfterFixed, 0.001)

        val dec07 = series.first { it.record.day == "07-Dec" }
        assertEquals(1820.0, dec07.record.cash, 0.001)
        assertEquals(1588.0, dec07.record.card, 0.001)
        assertEquals(3408.0, dec07.combinedSales, 0.001)
        assertEquals(11210.0, dec07.totalDeduction, 0.001)
        assertEquals(220.0, dec07.remainingCash, 0.001)

        val dec14 = series.first { it.record.day == "14-Dec" }
        assertEquals(1420.0, dec14.record.cash, 0.001)
        assertEquals(1324.0, dec14.record.card, 0.001)
        assertEquals(840.0, dec14.totalDeduction, 0.001)
        assertEquals(11110.0, dec14.remainingCash, 0.001)

        val dec15 = series.first { it.record.day == "15-Dec" }
        assertEquals(1820.0, dec15.record.cash, 0.001)
        assertEquals(1495.0, dec15.record.card, 0.001)
        assertEquals(3315.0, dec15.combinedSales, 0.001)
        assertEquals(6600.0, dec15.totalDeduction, 0.001)
        assertEquals(6330.0, dec15.remainingCash, 0.001)
    }

    @Test
    fun unlimitedDynamicBatchesComputeDetailedInventoryMetrics() {
        val item = com.example.data.model.CigaretteItem(
            id = "cig_01",
            sortOrder = 1,
            name = "مالیبۆڕۆی گۆڵد",
            rem = 12.0,
            cost = 60.0,
            sell = 80.0,
        )
        val batches = listOf(
            com.example.data.model.CigaretteBatch(id = "b1", cigaretteId = "cig_01", sortOrder = 1, label = "هێنراو ١", quantity = 10.0),
            com.example.data.model.CigaretteBatch(id = "b2", cigaretteId = "cig_01", sortOrder = 2, label = "هێنراو ٢", quantity = 15.0),
            com.example.data.model.CigaretteBatch(id = "b3", cigaretteId = "cig_01", sortOrder = 3, label = "وەجبەی ٣", quantity = 20.0),
            com.example.data.model.CigaretteBatch(id = "b4", cigaretteId = "cig_01", sortOrder = 4, label = "وەجبەی ٤", quantity = 5.0),
        )

        val row = LedgerCalculator.computeCigaretteRow(item, batches)

        assertEquals(50.0, row.totalBrought, 0.001)
        assertEquals(38.0, row.sold, 0.001)
        assertEquals(2280.0, row.totalCost, 0.001)
        assertEquals(3040.0, row.totalRevenue, 0.001)
        assertEquals(760.0, row.netProfit, 0.001)
        assertEquals(20.0, row.unitProfit, 0.001)
        assertEquals(25.0, row.profitMarginPercent, 0.001)
        assertEquals(720.0, row.remainingCostValue, 0.001)
        assertEquals(960.0, row.remainingSellValue, 0.001)
        assertEquals(false, row.isOverRemaining)

        val overRow = LedgerCalculator.computeCigaretteRow(item.copy(rem = 60.0), batches)
        assertEquals(true, overRow.isOverRemaining)
        assertEquals(0.0, overRow.sold, 0.001)
    }

    @Test
    fun twelveMonthsSeedAndRankingOrder() {
        val months = com.example.data.model.YearMonths.ALL
        assertEquals(12, months.size)
        assertEquals(12, months.map { it.ledgerId }.toSet().size)

        val jan = months.first { it.monthNumber == 1 }
        val feb = months.first { it.monthNumber == 2 }
        assertEquals(31, InitialExcelSeed.createDaysForMonth(jan).size)
        assertEquals(28, InitialExcelSeed.createDaysForMonth(feb).size)
        assertEquals(50, InitialExcelSeed.createCigarettesForMonth(jan).size)
        assertEquals(0, InitialExcelSeed.createBatchesForMonth(jan).size)

        val dec = months.last()
        val decCigs = LedgerCalculator.computeCigarettes(
            InitialExcelSeed.createCigarettesForMonth(dec),
            InitialExcelSeed.createBatchesForMonth(dec).groupBy { it.cigaretteId },
        )
        val ranked = decCigs.sortedByDescending { it.sold }
        assertEquals("دانهیل", ranked.first().item.name)
        assertEquals(182.6, ranked.first().sold, 0.001)
    }

    @Test
    fun blankNewYearMonthsZeroAllFinancialData() {
        com.example.data.model.YearMonths.ALL.forEach { month ->
            val config = InitialExcelSeed.createBlankConfigForMonth(month)
            val days = InitialExcelSeed.createBlankDaysForMonth(month)
            val cigs = InitialExcelSeed.createBlankCigarettesForMonth(month)
            val expenses = InitialExcelSeed.createBlankExpensesForMonth(month)

            val series = LedgerCalculator.computeDailySeries(config.initialCash, days)
            val computedCigs = LedgerCalculator.computeCigarettes(cigs, emptyMap())
            val summary = LedgerCalculator.computeMonthlySummary(
                initialCash = config.initialCash,
                dailySeries = series,
                cigarettes = computedCigs,
                expenses = expenses,
            )

            assertEquals(0.0, summary.initialCash, 0.001)
            assertEquals(0.0, summary.totalCombinedSales, 0.001)
            assertEquals(0.0, summary.totalDailyDeductions, 0.001)
            assertEquals(0.0, summary.totalFixedDeductions, 0.001)
            assertEquals(0.0, summary.totalCigSales, 0.001)
            assertEquals(0.0, summary.cigProfit, 0.001)
            assertEquals(0.0, summary.netRemainingCash, 0.001)
        }
    }
}
