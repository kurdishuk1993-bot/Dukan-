package com.example.data.model

import java.util.Locale
import kotlin.math.max

data class MonthSpec(
    val monthNumber: Int,
    val ledgerId: String,
    val shortLabel: String,
    val kurdishName: String,
    val englishAbbr: String,
    val dayCount: Int,
) {
    val displayTitle: String
        get() = shortLabel
}

object YearMonths {
    val ALL: List<MonthSpec> = listOf(
        MonthSpec(1, "month_01", "January", "January", "Jan", 31),
        MonthSpec(2, "month_02", "February", "February", "Feb", 28),
        MonthSpec(3, "month_03", "March", "March", "Mar", 31),
        MonthSpec(4, "month_04", "April", "April", "Apr", 30),
        MonthSpec(5, "month_05", "May", "May", "May", 31),
        MonthSpec(6, "month_06", "June", "June", "Jun", 30),
        MonthSpec(7, "month_07", "July", "July", "Jul", 31),
        MonthSpec(8, "month_08", "August", "August", "Aug", 31),
        MonthSpec(9, "month_09", "September", "September", "Sep", 30),
        MonthSpec(10, "month_10", "October", "October", "Oct", 31),
        MonthSpec(11, "month_11", "November", "November", "Nov", 30),
        MonthSpec(12, InitialExcelSeed.LEDGER_ID, "December", "December", "Dec", 31),
    )

    fun byLedgerId(ledgerId: String): MonthSpec =
        ALL.firstOrNull { it.ledgerId == ledgerId } ?: ALL.last()

    fun nextMonth(month: MonthSpec): MonthSpec {
        val nextNum = if (month.monthNumber == 12) 1 else month.monthNumber + 1
        return ALL.firstOrNull { it.monthNumber == nextNum } ?: ALL.first()
    }

    fun previousMonth(month: MonthSpec): MonthSpec {
        val prevNum = if (month.monthNumber == 1) 12 else month.monthNumber - 1
        return ALL.firstOrNull { it.monthNumber == prevNum } ?: ALL.last()
    }
}

data class LedgerConfig(
    val id: String = InitialExcelSeed.LEDGER_ID,
    val userId: String = "local",
    val initialCash: Double = 5760.0,
    val selectedDay: String = "07-Dec",
    val dayFilterMode: String = "all31",
)

data class DayRecord(
    val id: String = "",
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val day: String = "",
    val dayOrder: Int = 1,
    val cash: Double = 0.0,
    val card: Double = 0.0,
    val ded1: Double = 0.0,
    val rec1: String = "",
    val ded2: Double = 0.0,
    val rec2: String = "",
    val ded3: Double = 0.0,
    val rec3: String = "",
    val addition: Double = 0.0,
    val notes: String = "",
)

data class CigaretteBatch(
    val id: String = "",
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val cigaretteId: String = "",
    val sortOrder: Int = 1,
    val label: String = "",
    val quantity: Double = 0.0,
    val note: String = "",
)

data class CigaretteItem(
    val id: String = "",
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val sortOrder: Int = 1,
    val name: String = "",
    val q1: Double = 0.0,
    val q2: Double = 0.0,
    val rem: Double = 0.0,
    val cost: Double = 0.0,
    val sell: Double = 0.0,
)

data class FixedExpense(
    val id: String = "",
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val sortOrder: Int = 1,
    val type: String = "",
    val amount: Double = 0.0,
)

data class ComputedDayRow(
    val record: DayRecord,
    val combinedSales: Double,
    val totalDeduction: Double,
    val remainingCash: Double,
    val isRecorded: Boolean,
)

data class ComputedCigaretteRow(
    val item: CigaretteItem,
    val batches: List<CigaretteBatch>,
    val totalBrought: Double,
    val sold: Double,
    val totalCost: Double,
    val totalRevenue: Double,
    val netProfit: Double,
    val unitProfit: Double,
    val profitMarginPercent: Double,
    val remainingCostValue: Double,
    val remainingSellValue: Double,
    val isOverRemaining: Boolean,
)

data class MonthlyAuditSummary(
    val initialCash: Double,
    val totalCashSales: Double,
    val totalCardSales: Double,
    val totalCombinedSales: Double,
    val totalCigSales: Double,
    val totalCigCost: Double,
    val cigProfit: Double,
    val otherSales: Double,
    val totalAdditions: Double,
    val totalFixedDeductions: Double,
    val totalDailyDeductions: Double,
    val netRemainingCash: Double,
    val afterFixedCash: Double,
) {
    /** This month's cash flow excluding previous/opening cash balance. */
    val monthCashBeforeFixed: Double
        get() = totalCashSales + totalAdditions - totalDailyDeductions

    /** This month's net cash after daily and fixed deductions, excluding opening balance. */
    val monthCashAfterFixed: Double
        get() = monthCashBeforeFixed - totalFixedDeductions

    /** This month's total inflow excluding previous/opening cash balance. */
    val monthTotalInflow: Double
        get() = totalCombinedSales + totalAdditions
}

data class YearlyMonthSalesPoint(
    val month: MonthSpec,
    val cashSales: Double,
    val cardSales: Double,
) {
    val totalSales: Double
        get() = cashSales + cardSales
}

data class RecycleBinSummary(
    val id: String,
    val scopeType: String,
    val title: String,
    val summary: String,
    val activeLedgerId: String,
    val deletedAtMillis: Long,
)

object InitialExcelSeed {
    const val LEDGER_ID = "december_v7"
    const val INITIAL_CASH = 5760.0
    const val INITIAL_SELECTED_DAY = "15-Dec"
    const val INITIAL_FILTER_MODE = "all31"

    private val initialDaysByLabel = mapOf(
        "01-Dec" to DayRecord(id = "01-Dec", day = "01-Dec", dayOrder = 1, cash = 2220.0, card = 1415.0),
        "02-Dec" to DayRecord(id = "02-Dec", day = "02-Dec", dayOrder = 2, cash = 1400.0, card = 1222.0, ded1 = 9300.0, rec1 = "هێژا", notes = "هێژا بردیەوە بۆ مال"),
        "03-Dec" to DayRecord(id = "03-Dec", day = "03-Dec", dayOrder = 3, cash = 2010.0, card = 1282.0),
        "04-Dec" to DayRecord(id = "04-Dec", day = "04-Dec", dayOrder = 4, cash = 2280.0, card = 1359.0),
        "05-Dec" to DayRecord(id = "05-Dec", day = "05-Dec", dayOrder = 5, cash = 3220.0, card = 1579.0),
        "06-Dec" to DayRecord(id = "06-Dec", day = "06-Dec", dayOrder = 6, cash = 2020.0, card = 1300.0),
        "07-Dec" to DayRecord(
            id = "07-Dec",
            day = "07-Dec",
            dayOrder = 7,
            cash = 1820.0,
            card = 1588.0,
            ded1 = 1370.0,
            rec1 = "فەرە هیچی لامان نەماوە",
            ded2 = 9000.0,
            rec2 = "بۆ کاجەمال",
            ded3 = 840.0,
            rec3 = "پارەی ڕۆژانەی ئەو کورە",
            notes = "بۆ فەرە هیچی لامان نەماوە",
        ),
        "08-Dec" to DayRecord(id = "08-Dec", day = "08-Dec", dayOrder = 8, cash = 2030.0, card = 993.0, ded1 = 20.0, rec1 = "بۆ کارتی کامێراکە"),
        "09-Dec" to DayRecord(
            id = "09-Dec",
            day = "09-Dec",
            dayOrder = 9,
            cash = 1890.0,
            card = 1302.0,
            ded1 = 570.0,
            rec1 = "بۆ بوکەر هیژا کردی",
            ded2 = 2030.0,
            rec2 = "هێژا هێنایەوە بۆ ماڵ",
        ),
        "10-Dec" to DayRecord(id = "10-Dec", day = "10-Dec", dayOrder = 10, cash = 2010.0, card = 1413.0),
        "11-Dec" to DayRecord(id = "11-Dec", day = "11-Dec", dayOrder = 11, cash = 2430.0, card = 1213.0),
        "12-Dec" to DayRecord(id = "12-Dec", day = "12-Dec", dayOrder = 12, cash = 2920.0, card = 1349.0),
        "13-Dec" to DayRecord(id = "13-Dec", day = "13-Dec", dayOrder = 13, cash = 2050.0, card = 1326.0, ded1 = 400.0, rec1 = "بۆ ئەمبەلیڤی عادی ٢٠ پارچە بە ٢٠"),
        "14-Dec" to DayRecord(id = "14-Dec", day = "14-Dec", dayOrder = 14, cash = 1420.0, card = 1324.0, ded1 = 840.0, rec1 = "پارەی حەفتەیەکی ئەو کورە"),
        "15-Dec" to DayRecord(id = "15-Dec", day = "15-Dec", dayOrder = 15, cash = 1820.0, card = 1495.0, ded1 = 6600.0, rec1 = "بۆ فەرە ٢٠ ڕۆزمەنی بۆ هێناین دوڕۆ پێشتر"),
    )

    fun create31Days(): List<DayRecord> = (1..31).map { dayNum ->
        val label = String.format(Locale.US, "%02d-Dec", dayNum)
        initialDaysByLabel[label] ?: DayRecord(id = label, ledgerId = LEDGER_ID, day = label, dayOrder = dayNum)
    }

    fun createDaysForMonth(month: MonthSpec): List<DayRecord> =
        if (month.ledgerId == LEDGER_ID) create31Days() else createBlankDaysForMonth(month)

    fun createBlankDaysForMonth(month: MonthSpec): List<DayRecord> =
        (1..month.dayCount).map { dayNum ->
            val label = String.format(Locale.US, "%02d-%s", dayNum, month.englishAbbr)
            val id = if (month.ledgerId == LEDGER_ID) label else "${month.ledgerId}_$label"
            DayRecord(
                id = id,
                ledgerId = month.ledgerId,
                day = label,
                dayOrder = dayNum,
            )
        }

    private val initialCigarettes = listOf(
        CigaretteItem(id = "cig_01", sortOrder = 1, name = "مالیبۆڕۆی گۆڵد", q1 = 9.6, q2 = 35.0, rem = 0.0, cost = 60.0, sell = 85.0),
        CigaretteItem(id = "cig_02", sortOrder = 2, name = "L.m", q1 = 13.6, q2 = 30.0, rem = 0.0, cost = 0.0, sell = 0.0),
        CigaretteItem(id = "cig_03", sortOrder = 3, name = "دانهیل", q1 = 182.6, q2 = 0.0, rem = 0.0, cost = 60.0, sell = 80.0),
        CigaretteItem(id = "cig_04", sortOrder = 4, name = "مالیبۆڕۆی تەچ", q1 = 0.0, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 70.0),
        CigaretteItem(id = "cig_05", sortOrder = 5, name = "پەرلەمان", q1 = 23.1, q2 = 30.0, rem = 0.0, cost = 0.0, sell = 70.0),
        CigaretteItem(id = "cig_06", sortOrder = 6, name = "پلاتینۆم نۆرمال", q1 = 0.0, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 60.0),
        CigaretteItem(id = "cig_07", sortOrder = 7, name = "پلاتینۆم سلیم", q1 = 100.0, q2 = 1.0, rem = 0.0, cost = 0.0, sell = 55.0),
        CigaretteItem(id = "cig_08", sortOrder = 8, name = "ئەمبەلیفی ئەسلی", q1 = 15.5, q2 = 20.0, rem = 0.0, cost = 0.0, sell = 200.0),
        CigaretteItem(id = "cig_09", sortOrder = 9, name = "گۆڵدن ڤیرجینیا", q1 = 29.2, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 200.0),
        CigaretteItem(id = "cig_10", sortOrder = 10, name = "مالیبۆڕۆی عادی", q1 = 12.4, q2 = 70.0, rem = 0.0, cost = 0.0, sell = 45.0),
        CigaretteItem(id = "cig_11", sortOrder = 11, name = "بینسن گۆڵد", q1 = 12.8, q2 = 30.0, rem = 0.0, cost = 0.0, sell = 45.0),
        CigaretteItem(id = "cig_12", sortOrder = 12, name = "لامبە", q1 = 6.3, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 50.0),
        CigaretteItem(id = "cig_13", sortOrder = 13, name = "ریچمەن", q1 = 7.8, q2 = 20.0, rem = 0.0, cost = 0.0, sell = 45.0),
        CigaretteItem(id = "cig_14", sortOrder = 14, name = "مانچستەر", q1 = 11.8, q2 = 15.0, rem = 0.0, cost = 0.0, sell = 45.0),
        CigaretteItem(id = "cig_15", sortOrder = 15, name = "رۆزمەن", q1 = 0.0, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 45.0),
        CigaretteItem(id = "cig_16", sortOrder = 16, name = "ئیسی", q1 = 18.2, q2 = 15.0, rem = 0.0, cost = 0.0, sell = 55.0),
        CigaretteItem(id = "cig_17", sortOrder = 17, name = "ئەمبەلیفی عادی", q1 = 22.0, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 70.0),
        CigaretteItem(id = "cig_18", sortOrder = 18, name = "super king", q1 = 6.8, q2 = 10.0, rem = 0.0, cost = 0.0, sell = 50.0),
        CigaretteItem(id = "cig_19", sortOrder = 19, name = "top gun", q1 = 87.1, q2 = 0.0, rem = 0.0, cost = 0.0, sell = 55.0),
    )

    fun create50Cigarettes(): List<CigaretteItem> = (1..50).map { idx ->
        initialCigarettes.getOrNull(idx - 1) ?: CigaretteItem(
            id = String.format(Locale.US, "cig_%02d", idx),
            ledgerId = LEDGER_ID,
            sortOrder = idx,
        )
    }

    fun createCigarettesForMonth(month: MonthSpec): List<CigaretteItem> =
        if (month.ledgerId == LEDGER_ID) create50Cigarettes() else createBlankCigarettesForMonth(month)

    fun createBlankCigarettesForMonth(month: MonthSpec): List<CigaretteItem> = (1..50).map { idx ->
        val template = initialCigarettes.getOrNull(idx - 1)
        val id = if (month.ledgerId == LEDGER_ID) {
            String.format(Locale.US, "cig_%02d", idx)
        } else {
            String.format(Locale.US, "%s_cig_%02d", month.ledgerId, idx)
        }
        CigaretteItem(
            id = id,
            ledgerId = month.ledgerId,
            sortOrder = idx,
            name = template?.name ?: "",
            cost = template?.cost ?: 0.0,
            sell = template?.sell ?: 0.0,
        )
    }

    fun createInitialCigaretteBatches(): List<CigaretteBatch> = buildList {
        initialCigarettes.forEach { cig ->
            if (cig.q1 > 0.0) {
                add(
                    CigaretteBatch(
                        id = "${cig.id}_b1",
                        ledgerId = LEDGER_ID,
                        cigaretteId = cig.id,
                        sortOrder = 1,
                        label = "هێنراو ١",
                        quantity = cig.q1,
                    )
                )
            }
            if (cig.q2 > 0.0) {
                add(
                    CigaretteBatch(
                        id = "${cig.id}_b2",
                        ledgerId = LEDGER_ID,
                        cigaretteId = cig.id,
                        sortOrder = 2,
                        label = "هێنراو ٢",
                        quantity = cig.q2,
                    )
                )
            }
        }
    }

    fun createBatchesForMonth(month: MonthSpec): List<CigaretteBatch> =
        if (month.ledgerId == LEDGER_ID) createInitialCigaretteBatches() else emptyList()

    fun createFixedExpenses(): List<FixedExpense> = listOf(
        FixedExpense(id = "exp_01", ledgerId = LEDGER_ID, sortOrder = 1, type = "مووچەی کارمەند", amount = 0.0),
        FixedExpense(id = "exp_02", ledgerId = LEDGER_ID, sortOrder = 2, type = "کرێی دوکان", amount = 3200.0),
        FixedExpense(id = "exp_03", ledgerId = LEDGER_ID, sortOrder = 3, type = "کارەبا", amount = 500.0),
        FixedExpense(id = "exp_04", ledgerId = LEDGER_ID, sortOrder = 4, type = "ئینتەرنێت", amount = 20.0),
        FixedExpense(id = "exp_05", ledgerId = LEDGER_ID, sortOrder = 5, type = "لێبڕینەکانی تر (زیادە)", amount = 0.0),
    )

    fun createExpensesForMonth(month: MonthSpec): List<FixedExpense> =
        if (month.ledgerId == LEDGER_ID) createFixedExpenses() else createBlankExpensesForMonth(month)

    fun createBlankExpensesForMonth(month: MonthSpec): List<FixedExpense> =
        createFixedExpenses().map { exp ->
            exp.copy(
                id = if (month.ledgerId == LEDGER_ID) exp.id else "${month.ledgerId}_${exp.id}",
                ledgerId = month.ledgerId,
                amount = 0.0,
            )
        }

    fun createConfigForMonth(month: MonthSpec): LedgerConfig =
        if (month.ledgerId == LEDGER_ID) {
            LedgerConfig(
                id = LEDGER_ID,
                userId = "local",
                initialCash = INITIAL_CASH,
                selectedDay = INITIAL_SELECTED_DAY,
                dayFilterMode = INITIAL_FILTER_MODE,
            )
        } else {
            createBlankConfigForMonth(month)
        }

    fun createBlankConfigForMonth(month: MonthSpec): LedgerConfig =
        LedgerConfig(
            id = month.ledgerId,
            userId = "local",
            initialCash = 0.0,
            selectedDay = String.format(Locale.US, "01-%s", month.englishAbbr),
            dayFilterMode = INITIAL_FILTER_MODE,
        )
}

object LedgerCalculator {
    fun computeDailySeries(initialCash: Double, days: List<DayRecord>): List<ComputedDayRow> {
        var runningCash = initialCash
        return days.sortedBy { it.dayOrder }.map { r ->
            val totalDed = r.ded1 + r.ded2 + r.ded3
            val combined = r.cash + r.card
            runningCash = runningCash + r.cash + r.addition - totalDed
            val recorded = r.cash != 0.0 ||
                r.card != 0.0 ||
                totalDed != 0.0 ||
                r.addition != 0.0 ||
                r.rec1.isNotBlank() ||
                r.rec2.isNotBlank() ||
                r.rec3.isNotBlank() ||
                r.notes.isNotBlank()
            ComputedDayRow(
                record = r,
                combinedSales = combined,
                totalDeduction = totalDed,
                remainingCash = runningCash,
                isRecorded = recorded,
            )
        }
    }

    fun computeCigaretteRow(
        item: CigaretteItem,
        batches: List<CigaretteBatch>,
    ): ComputedCigaretteRow {
        val sortedBatches = batches.sortedBy { it.sortOrder }
        val brought = if (sortedBatches.isNotEmpty()) {
            sortedBatches.sumOf { it.quantity }
        } else {
            item.q1 + item.q2
        }
        val sold = max(0.0, brought - item.rem)
        val cost = sold * item.cost
        val rev = sold * item.sell
        val unitProfit = item.sell - item.cost
        val marginPercent = if (item.sell > 0.0) ((item.sell - item.cost) / item.sell) * 100.0 else 0.0
        return ComputedCigaretteRow(
            item = item,
            batches = sortedBatches,
            totalBrought = brought,
            sold = sold,
            totalCost = cost,
            totalRevenue = rev,
            netProfit = rev - cost,
            unitProfit = unitProfit,
            profitMarginPercent = marginPercent,
            remainingCostValue = item.rem * item.cost,
            remainingSellValue = item.rem * item.sell,
            isOverRemaining = item.rem > brought,
        )
    }

    fun computeCigarettes(
        items: List<CigaretteItem>,
        batchesByCigaretteId: Map<String, List<CigaretteBatch>> = emptyMap(),
    ): List<ComputedCigaretteRow> =
        items.sortedBy { it.sortOrder }.map { item ->
            val batches = batchesByCigaretteId[item.id] ?: emptyList()
            computeCigaretteRow(item, batches)
        }

    fun computeMonthlySummary(
        initialCash: Double,
        dailySeries: List<ComputedDayRow>,
        cigarettes: List<ComputedCigaretteRow>,
        expenses: List<FixedExpense>,
    ): MonthlyAuditSummary {
        val totalCashSales = dailySeries.sumOf { it.record.cash }
        val totalCardSales = dailySeries.sumOf { it.record.card }
        val totalCombinedSales = totalCashSales + totalCardSales
        val totalAdditions = dailySeries.sumOf { it.record.addition }
        val totalDailyDeductions = dailySeries.sumOf { it.totalDeduction }
        val totalFixedDeductions = expenses.sumOf { it.amount }
        val totalCigCost = cigarettes.sumOf { it.totalCost }
        val totalCigSales = cigarettes.sumOf { it.totalRevenue }
        val cigProfit = totalCigSales - totalCigCost
        val otherSales = totalCombinedSales - totalCigSales
        val netRemainingCash = initialCash + totalCashSales + totalAdditions - totalDailyDeductions
        val afterFixedCash = netRemainingCash - totalFixedDeductions

        return MonthlyAuditSummary(
            initialCash = initialCash,
            totalCashSales = totalCashSales,
            totalCardSales = totalCardSales,
            totalCombinedSales = totalCombinedSales,
            totalCigSales = totalCigSales,
            totalCigCost = totalCigCost,
            cigProfit = cigProfit,
            otherSales = otherSales,
            totalAdditions = totalAdditions,
            totalFixedDeductions = totalFixedDeductions,
            totalDailyDeductions = totalDailyDeductions,
            netRemainingCash = netRemainingCash,
            afterFixedCash = afterFixedCash,
        )
    }
}
