package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.AppStateEntity
import com.example.data.local.CigaretteBatchEntity
import com.example.data.local.CigaretteItemEntity
import com.example.data.local.DayRecordEntity
import com.example.data.local.FixedExpenseEntity
import com.example.data.local.LedgerConfigEntity
import com.example.data.local.LedgerSnapshotCodec
import com.example.data.local.LedgerSnapshotPayload
import com.example.data.local.RecycleBinEntryEntity
import com.example.data.local.ShopLedgerDao
import com.example.data.local.ShopLedgerDatabase
import com.example.data.model.CigaretteBatch
import com.example.data.model.CigaretteItem
import com.example.data.model.DayRecord
import com.example.data.model.FixedExpense
import com.example.data.model.InitialExcelSeed
import com.example.data.model.LedgerConfig
import com.example.data.model.MonthSpec
import com.example.data.model.RecycleBinSummary
import com.example.data.model.YearMonths
import com.example.data.model.YearlyMonthSalesPoint
import com.example.util.CsvImportResult
import com.example.util.LedgerCsvCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class ShopLedgerRepository(
    private val dao: ShopLedgerDao,
    private val prefs: SharedPreferences? = null,
) {
    constructor(context: Context) : this(
        dao = ShopLedgerDatabase.getInstance(context).shopLedgerDao(),
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    fun observeActiveLedgerId(): Flow<String> =
        dao.observeActiveLedgerId().map { it ?: InitialExcelSeed.LEDGER_ID }

    fun observeLedgerConfig(ledgerId: String): Flow<LedgerConfig?> =
        dao.observeConfig(ledgerId).map { it?.toDomain() }

    fun observeDays(ledgerId: String): Flow<List<DayRecord>> =
        dao.observeDays(ledgerId).map { list -> list.map { it.toDomain() } }

    fun observeCigarettes(ledgerId: String): Flow<List<CigaretteItem>> =
        dao.observeCigarettes(ledgerId).map { list -> list.map { it.toDomain() } }

    fun observeCigaretteBatches(ledgerId: String): Flow<Map<String, List<CigaretteBatch>>> =
        dao.observeCigaretteBatches(ledgerId).map { list ->
            list.map { it.toDomain() }.groupBy { it.cigaretteId }
        }

    fun observeExpenses(ledgerId: String): Flow<List<FixedExpense>> =
        dao.observeExpenses(ledgerId).map { list -> list.map { it.toDomain() } }

    fun observeRecycleBinEntries(): Flow<List<RecycleBinSummary>> =
        dao.observeRecycleBinEntries()

    fun observeYearlySalesBreakdown(): Flow<List<YearlyMonthSalesPoint>> =
        dao.observeMonthlySalesTotals().map { rows ->
            val byLedgerId = rows.associateBy { it.ledgerId }
            YearMonths.ALL.map { month ->
                val agg = byLedgerId[month.ledgerId]
                YearlyMonthSalesPoint(
                    month = month,
                    cashSales = agg?.cashTotal ?: 0.0,
                    cardSales = agg?.cardTotal ?: 0.0,
                )
            }
        }

    suspend fun ensureInitialized(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val activeId = dao.getActiveLedgerIdOnce() ?: InitialExcelSeed.LEDGER_ID.also {
                dao.upsertAppState(AppStateEntity(activeLedgerId = it))
            }
            val activeMonth = YearMonths.byLedgerId(activeId)
            if (dao.getConfigOnce(activeMonth.ledgerId) == null) {
                seedMonthDatabase(month = activeMonth, clearExisting = false)
            }
            applyDecemberCsvImportOnce()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun applyDecemberCsvImportOnce() {
        val sp = prefs ?: return
        if (sp.getBoolean(KEY_IMPORTED_DEC_CSV_V7_6, false)) return

        val decMonth = YearMonths.byLedgerId(InitialExcelSeed.LEDGER_ID)
        val existingConfig = dao.getConfigOnce(decMonth.ledgerId)
        if (existingConfig != null) {
            // Backup current December snapshot before updating its daily rows from the user's CSV.
            archiveMonthSnapshotToRecycleBin(decMonth)
        }

        val updatedDays = InitialExcelSeed.create31Days().map { DayRecordEntity.fromDomain(it) }
        if (existingConfig == null) {
            seedMonthDatabase(month = decMonth, clearExisting = false)
        } else {
            dao.upsertDays(updatedDays)
            dao.updateInitialCash(InitialExcelSeed.INITIAL_CASH, decMonth.ledgerId)
            dao.updateSelectedDay(InitialExcelSeed.INITIAL_SELECTED_DAY, decMonth.ledgerId)
        }
        sp.edit().putBoolean(KEY_IMPORTED_DEC_CSV_V7_6, true).apply()
    }

    suspend fun selectMonth(ledgerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val month = YearMonths.byLedgerId(ledgerId)
            if (dao.getConfigOnce(month.ledgerId) == null) {
                seedMonthDatabase(month = month, clearExisting = false)
            }
            val prevMonth = YearMonths.previousMonth(month)
            if (dao.getConfigOnce(prevMonth.ledgerId) != null) {
                carryOverAllRemainingCigarettesInternal(prevMonth)
            }
            dao.upsertAppState(AppStateEntity(activeLedgerId = month.ledgerId))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importLedgerFromCsv(
        rawCsv: String,
        fallbackLedgerId: String,
    ): Result<CsvImportResult> = withContext(Dispatchers.IO) {
        try {
            val fallbackMonth = YearMonths.byLedgerId(fallbackLedgerId)
            val parsed = LedgerCsvCodec.parseLedgerCsv(rawCsv, fallbackMonth).getOrElse { err ->
                return@withContext Result.failure(err)
            }
            val targetMonth = parsed.month
            val existingConfig = dao.getConfigOnce(targetMonth.ledgerId)
            if (existingConfig != null) {
                archiveMonthSnapshotToRecycleBin(targetMonth)
            } else {
                seedMonthDatabase(month = targetMonth, clearExisting = false)
            }

            val existingByOrder = dao.getDaysForLedgerOnce(targetMonth.ledgerId)
                .map { it.toDomain() }
                .associateBy { it.dayOrder }
                .toMutableMap()

            parsed.days.forEach { day ->
                existingByOrder[day.dayOrder] = day
            }
            val mergedDays = existingByOrder.values
                .sortedBy { it.dayOrder }
                .map { DayRecordEntity.fromDomain(it) }
            dao.upsertDays(mergedDays)

            if (parsed.inferredInitialCash != null) {
                dao.updateInitialCash(
                    initialCash = parsed.inferredInitialCash.coerceIn(-100_000_000.0, 1_000_000_000.0),
                    ledgerId = targetMonth.ledgerId,
                )
            }

            val latestRecorded = parsed.days.lastOrNull { r ->
                r.cash != 0.0 ||
                    r.card != 0.0 ||
                    r.ded1 != 0.0 ||
                    r.ded2 != 0.0 ||
                    r.ded3 != 0.0 ||
                    r.addition != 0.0 ||
                    r.rec1.isNotBlank() ||
                    r.rec2.isNotBlank() ||
                    r.rec3.isNotBlank() ||
                    r.notes.isNotBlank()
            } ?: parsed.days.first()

            dao.updateSelectedDay(latestRecorded.day, targetMonth.ledgerId)
            dao.upsertAppState(AppStateEntity(activeLedgerId = targetMonth.ledgerId))

            Result.success(
                CsvImportResult(
                    month = targetMonth,
                    importedRowCount = parsed.days.size,
                    recordedDayCount = parsed.recordedDayCount,
                    inferredInitialCash = parsed.inferredInitialCash,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetMonthToInitialData(ledgerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val month = YearMonths.byLedgerId(ledgerId)
            archiveMonthSnapshotToRecycleBin(month)
            seedMonthDatabase(month = month, clearExisting = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllMonthsForNewYear(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            archiveAllYearSnapshotToRecycleBin()
            val allMonths = YearMonths.ALL
            val configs = allMonths.map { LedgerConfigEntity.fromDomain(InitialExcelSeed.createBlankConfigForMonth(it)) }
            val days = allMonths.flatMap { month ->
                InitialExcelSeed.createBlankDaysForMonth(month).map { DayRecordEntity.fromDomain(it) }
            }
            val cigarettes = allMonths.flatMap { month ->
                InitialExcelSeed.createBlankCigarettesForMonth(month).map { CigaretteItemEntity.fromDomain(it) }
            }
            val expenses = allMonths.flatMap { month ->
                InitialExcelSeed.createBlankExpensesForMonth(month).map { FixedExpenseEntity.fromDomain(it) }
            }
            dao.clearAndResetAllMonths(
                configs = configs,
                days = days,
                cigarettes = cigarettes,
                expenses = expenses,
                activeLedgerId = allMonths.first().ledgerId,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromRecycleBin(entryId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val entry = dao.getRecycleBinEntryById(entryId)
                ?: return@withContext Result.failure(IllegalStateException("داتا لە سەلەی خۆڵدا نەدۆزرایەوە"))
            val payload = LedgerSnapshotCodec.decode(entry.payloadJson)
            if (entry.scopeType == SCOPE_ALL_YEAR) {
                dao.restoreAllYearSnapshot(
                    entryId = entry.id,
                    configs = payload.configs,
                    days = payload.days,
                    cigarettes = payload.cigarettes,
                    batches = payload.batches,
                    expenses = payload.expenses,
                    activeLedgerId = payload.activeLedgerId,
                )
            } else {
                dao.restoreMonthSnapshot(
                    entryId = entry.id,
                    ledgerId = entry.activeLedgerId,
                    config = payload.configs.firstOrNull(),
                    days = payload.days,
                    cigarettes = payload.cigarettes,
                    batches = payload.batches,
                    expenses = payload.expenses,
                )
            }
            Result.success(entry.title)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRecycleBinEntry(entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deleteRecycleBinEntryById(entryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun emptyRecycleBin(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.clearRecycleBin()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun archiveAllYearSnapshotToRecycleBin() {
        val configs = dao.getAllConfigsOnce()
        val days = dao.getAllDaysOnce()
        val cigs = dao.getAllCigarettesOnce()
        val batches = dao.getAllBatchesOnce()
        val expenses = dao.getAllExpensesOnce()
        if (configs.isEmpty() && days.isEmpty()) return

        val activeId = dao.getActiveLedgerIdOnce() ?: InitialExcelSeed.LEDGER_ID
        val payload = LedgerSnapshotPayload(
            activeLedgerId = activeId,
            configs = configs,
            days = days,
            cigarettes = cigs,
            batches = batches,
            expenses = expenses,
        )
        dao.insertRecycleBinEntry(
            RecycleBinEntryEntity(
                id = "rb_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                scopeType = SCOPE_ALL_YEAR,
                title = "داتای تەواوی ساڵ (١٢ مانگ)",
                summary = LedgerSnapshotCodec.buildSummaryText(payload),
                activeLedgerId = activeId,
                deletedAtMillis = System.currentTimeMillis(),
                payloadJson = LedgerSnapshotCodec.encode(payload),
            )
        )
        dao.pruneRecycleBinExcess(MAX_RECYCLE_BIN_ENTRIES)
    }

    private suspend fun archiveMonthSnapshotToRecycleBin(month: MonthSpec) {
        val config = dao.getConfigOnce(month.ledgerId)
        val days = dao.getDaysForLedgerOnce(month.ledgerId)
        val cigs = dao.getCigarettesForLedgerOnce(month.ledgerId)
        val batches = dao.getBatchesForLedgerOnce(month.ledgerId)
        val expenses = dao.getExpensesForLedgerOnce(month.ledgerId)
        if (config == null && days.isEmpty()) return

        val payload = LedgerSnapshotPayload(
            activeLedgerId = month.ledgerId,
            configs = listOfNotNull(config),
            days = days,
            cigarettes = cigs,
            batches = batches,
            expenses = expenses,
        )
        dao.insertRecycleBinEntry(
            RecycleBinEntryEntity(
                id = "rb_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                scopeType = SCOPE_MONTH,
                title = "داتای مانگی ${month.shortLabel}",
                summary = LedgerSnapshotCodec.buildSummaryText(payload),
                activeLedgerId = month.ledgerId,
                deletedAtMillis = System.currentTimeMillis(),
                payloadJson = LedgerSnapshotCodec.encode(payload),
            )
        )
        dao.pruneRecycleBinExcess(MAX_RECYCLE_BIN_ENTRIES)
    }

    private suspend fun seedMonthDatabase(month: MonthSpec, clearExisting: Boolean) {
        dao.seedOrResetMonth(
            ledgerId = month.ledgerId,
            config = LedgerConfigEntity.fromDomain(InitialExcelSeed.createConfigForMonth(month)),
            days = InitialExcelSeed.createDaysForMonth(month).map { DayRecordEntity.fromDomain(it) },
            cigarettes = InitialExcelSeed.createCigarettesForMonth(month).map { CigaretteItemEntity.fromDomain(it) },
            batches = InitialExcelSeed.createBatchesForMonth(month).map { CigaretteBatchEntity.fromDomain(it) },
            expenses = InitialExcelSeed.createExpensesForMonth(month).map { FixedExpenseEntity.fromDomain(it) },
            clearExisting = clearExisting,
        )
    }

    suspend fun updateInitialCash(ledgerId: String, initialCash: Double): Result<Unit> = try {
        val clamped = initialCash.coerceIn(-100_000_000.0, 1_000_000_000.0)
        dao.updateInitialCash(clamped, ledgerId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateSelectedDay(ledgerId: String, day: String): Result<Unit> = try {
        require(day.length in 3..16) { "Invalid day label" }
        dao.updateSelectedDay(day, ledgerId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateDayFilterMode(ledgerId: String, mode: String): Result<Unit> = try {
        require(mode == "all31" || mode == "recorded") { "Invalid dayFilterMode" }
        dao.updateDayFilterMode(mode, ledgerId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateDayRecord(day: DayRecord): Result<Unit> = try {
        dao.upsertDay(DayRecordEntity.fromDomain(day))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveCigaretteWithBatches(
        item: CigaretteItem,
        batches: List<CigaretteBatch>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val ledgerId = item.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID }
            val safeItemId = item.id.ifBlank {
                String.format(Locale.US, "%s_cig_%02d", ledgerId, item.sortOrder)
            }
            var nextManualOrder = 1
            val normalizedBatches = batches.map { batch ->
                val isCarryover = batch.id.endsWith(CARRYOVER_SUFFIX)
                val order = if (isCarryover) 0 else nextManualOrder++
                batch.copy(
                    id = batch.id.ifBlank { "${safeItemId}_b_${UUID.randomUUID().toString().take(8)}" },
                    ledgerId = ledgerId,
                    cigaretteId = safeItemId,
                    sortOrder = order,
                    label = batch.label.trim().ifBlank { "هێنراو $order" },
                )
            }
            val q1 = normalizedBatches.getOrNull(0)?.quantity ?: 0.0
            val q2 = normalizedBatches.drop(1).sumOf { it.quantity }
            val updatedItem = item.copy(
                id = safeItemId,
                ledgerId = ledgerId,
                q1 = q1,
                q2 = q2,
            )
            dao.saveCigaretteWithBatches(
                item = CigaretteItemEntity.fromDomain(updatedItem),
                batches = normalizedBatches.map { CigaretteBatchEntity.fromDomain(it) },
            )
            syncCarryOverItemToNextMonth(updatedItem)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun carryOverAllRemainingCigarettes(sourceLedgerId: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val sourceMonth = YearMonths.byLedgerId(sourceLedgerId)
            val count = carryOverAllRemainingCigarettesInternal(sourceMonth)
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun carryOverAllRemainingCigarettesInternal(sourceMonth: MonthSpec): Int {
        val sourceItems = dao.getCigarettesForLedgerOnce(sourceMonth.ledgerId).map { it.toDomain() }
        if (sourceItems.isEmpty()) return 0
        var carriedCount = 0
        val nextMonth = YearMonths.nextMonth(sourceMonth)
        val hasAnyRemaining = sourceItems.any { it.rem > 0.0 }
        val nextMonthExists = dao.getConfigOnce(nextMonth.ledgerId) != null
        if (!hasAnyRemaining && !nextMonthExists) return 0

        if (!nextMonthExists) {
            seedMonthDatabase(month = nextMonth, clearExisting = false)
        }
        val targetItems = dao.getCigarettesForLedgerOnce(nextMonth.ledgerId).map { it.toDomain() }.toMutableList()
        for (source in sourceItems) {
            val didCarry = applyCarryOverForSingleItem(sourceMonth, nextMonth, source, targetItems)
            if (didCarry) carriedCount++
        }
        return carriedCount
    }

    private suspend fun syncCarryOverItemToNextMonth(sourceItem: CigaretteItem) {
        val sourceMonth = YearMonths.byLedgerId(sourceItem.ledgerId)
        val nextMonth = YearMonths.nextMonth(sourceMonth)
        val nextMonthExists = dao.getConfigOnce(nextMonth.ledgerId) != null
        if (sourceItem.rem <= 0.0 && !nextMonthExists) return

        if (!nextMonthExists) {
            seedMonthDatabase(month = nextMonth, clearExisting = false)
        }
        val targetItems = dao.getCigarettesForLedgerOnce(nextMonth.ledgerId).map { it.toDomain() }.toMutableList()
        applyCarryOverForSingleItem(sourceMonth, nextMonth, sourceItem, targetItems)
    }

    private suspend fun applyCarryOverForSingleItem(
        sourceMonth: MonthSpec,
        nextMonth: MonthSpec,
        sourceItem: CigaretteItem,
        targetItems: MutableList<CigaretteItem>,
    ): Boolean {
        val normalizedSourceName = sourceItem.name.trim().lowercase(Locale.US)
        val existingTarget = targetItems.firstOrNull { it.sortOrder == sourceItem.sortOrder }
            ?: if (normalizedSourceName.isNotBlank()) {
                targetItems.firstOrNull { it.name.trim().lowercase(Locale.US) == normalizedSourceName }
            } else null

        val targetId = existingTarget?.id
            ?: String.format(Locale.US, "%s_cig_%02d", nextMonth.ledgerId, sourceItem.sortOrder)
        val carryoverBatchId = "${targetId}${CARRYOVER_SUFFIX}"

        val existingBatches = if (existingTarget != null) {
            dao.getBatchesForCigaretteOnce(targetId).map { it.toDomain() }
        } else {
            emptyList()
        }
        val hadCarryover = existingBatches.any { it.id == carryoverBatchId }
        val manualBatches = existingBatches
            .filter { it.id != carryoverBatchId }
            .sortedBy { it.sortOrder }
            .mapIndexed { idx, batch -> batch.copy(sortOrder = idx + 1) }

        if (sourceItem.rem <= 0.0 && !hadCarryover) {
            return false
        }

        val targetItemBase = existingTarget ?: CigaretteItem(
            id = targetId,
            ledgerId = nextMonth.ledgerId,
            sortOrder = sourceItem.sortOrder,
            name = sourceItem.name,
            cost = sourceItem.cost,
            sell = sourceItem.sell,
        )

        val mergedBatches = if (sourceItem.rem > 0.0) {
            val carryoverBatch = CigaretteBatch(
                id = carryoverBatchId,
                ledgerId = nextMonth.ledgerId,
                cigaretteId = targetId,
                sortOrder = 0,
                label = "ماوەی ${sourceMonth.shortLabel}",
                quantity = sourceItem.rem,
                note = "گواستراوەتەوە لە ${sourceMonth.shortLabel}",
            )
            listOf(carryoverBatch) + manualBatches
        } else {
            manualBatches
        }

        val q1 = mergedBatches.getOrNull(0)?.quantity ?: 0.0
        val q2 = mergedBatches.drop(1).sumOf { it.quantity }
        val updatedTarget = targetItemBase.copy(
            name = targetItemBase.name.ifBlank { sourceItem.name },
            cost = if (targetItemBase.cost > 0.0) targetItemBase.cost else sourceItem.cost,
            sell = if (targetItemBase.sell > 0.0) targetItemBase.sell else sourceItem.sell,
            q1 = q1,
            q2 = q2,
        )
        dao.saveCigaretteWithBatches(
            item = CigaretteItemEntity.fromDomain(updatedTarget),
            batches = mergedBatches.map { CigaretteBatchEntity.fromDomain(it) },
        )
        if (existingTarget == null) {
            targetItems.add(updatedTarget)
        }
        return sourceItem.rem > 0.0
    }

    suspend fun addBroughtBatchToCigarette(
        item: CigaretteItem,
        label: String,
        quantity: Double,
        note: String,
    ): Result<Unit> = try {
        require(quantity > 0.0) { "بڕ دەبێت لە سفر زیاتر بێت" }
        val ledgerId = item.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID }
        val safeItemId = item.id.ifBlank {
            String.format(Locale.US, "%s_cig_%02d", ledgerId, item.sortOrder)
        }
        val existing = dao.getBatchesForCigaretteOnce(safeItemId).map { it.toDomain() }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val newBatch = CigaretteBatch(
            id = "${safeItemId}_b_${UUID.randomUUID().toString().take(8)}",
            ledgerId = ledgerId,
            cigaretteId = safeItemId,
            sortOrder = nextOrder,
            label = label.trim().ifBlank { "هێنراو $nextOrder" },
            quantity = quantity.coerceIn(0.0, 1_000_000.0),
            note = note.trim().take(120),
        )
        saveCigaretteWithBatches(item, existing + newBatch)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addNewCigaretteRow(
        ledgerId: String,
        name: String,
        cost: Double,
        sell: Double,
        initialBatchQty: Double,
        initialBatchLabel: String,
        initialBatchNote: String,
    ): Result<Unit> = try {
        val safeLedgerId = ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID }
        val nextOrder = dao.getMaxCigaretteSortOrder(safeLedgerId) + 1
        val id = String.format(Locale.US, "%s_cig_%02d", safeLedgerId, nextOrder)
        val item = CigaretteItem(
            id = id,
            ledgerId = safeLedgerId,
            sortOrder = nextOrder,
            name = name.trim().take(120),
            cost = cost.coerceAtLeast(0.0),
            sell = sell.coerceAtLeast(0.0),
        )
        val batches = if (initialBatchQty > 0.0) {
            listOf(
                CigaretteBatch(
                    id = "${id}_b1",
                    ledgerId = safeLedgerId,
                    cigaretteId = id,
                    sortOrder = 1,
                    label = initialBatchLabel.trim().ifBlank { "هێنراو ١" },
                    quantity = initialBatchQty,
                    note = initialBatchNote.trim(),
                )
            )
        } else emptyList()
        saveCigaretteWithBatches(item, batches)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateFixedExpense(expense: FixedExpense): Result<Unit> = try {
        dao.upsertExpense(FixedExpenseEntity.fromDomain(expense))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        const val PREFS_NAME = "hisabati_prefs"
        const val KEY_IMPORTED_DEC_CSV_V7_6 = "imported_dec_csv_v7_6"
        const val CARRYOVER_SUFFIX = "_carryover"
        const val SCOPE_ALL_YEAR = "ALL_YEAR"
        const val SCOPE_MONTH = "MONTH"
        const val MAX_RECYCLE_BIN_ENTRIES = 10
    }
}
