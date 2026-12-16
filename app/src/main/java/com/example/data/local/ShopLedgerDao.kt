package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.InitialExcelSeed
import com.example.data.model.RecycleBinSummary
import kotlinx.coroutines.flow.Flow

data class MonthlySalesAggregate(
    val ledgerId: String,
    val cashTotal: Double,
    val cardTotal: Double,
)

@Dao
interface ShopLedgerDao {
    @Query(
        "SELECT ledgerId, COALESCE(SUM(cash), 0.0) AS cashTotal, COALESCE(SUM(card), 0.0) AS cardTotal " +
            "FROM day_records GROUP BY ledgerId"
    )
    fun observeMonthlySalesTotals(): Flow<List<MonthlySalesAggregate>>

    @Query("SELECT activeLedgerId FROM app_state WHERE id = 1 LIMIT 1")
    fun observeActiveLedgerId(): Flow<String?>

    @Query("SELECT activeLedgerId FROM app_state WHERE id = 1 LIMIT 1")
    suspend fun getActiveLedgerIdOnce(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppState(state: AppStateEntity)

    @Query("SELECT * FROM ledger_config WHERE id = :ledgerId LIMIT 1")
    fun observeConfig(ledgerId: String = InitialExcelSeed.LEDGER_ID): Flow<LedgerConfigEntity?>

    @Query("SELECT * FROM ledger_config WHERE id = :ledgerId LIMIT 1")
    suspend fun getConfigOnce(ledgerId: String = InitialExcelSeed.LEDGER_ID): LedgerConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: LedgerConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfigs(configs: List<LedgerConfigEntity>)

    @Query("UPDATE ledger_config SET initialCash = :initialCash WHERE id = :ledgerId")
    suspend fun updateInitialCash(initialCash: Double, ledgerId: String)

    @Query("UPDATE ledger_config SET selectedDay = :selectedDay WHERE id = :ledgerId")
    suspend fun updateSelectedDay(selectedDay: String, ledgerId: String)

    @Query("UPDATE ledger_config SET dayFilterMode = :mode WHERE id = :ledgerId")
    suspend fun updateDayFilterMode(mode: String, ledgerId: String)

    @Query("SELECT * FROM day_records WHERE ledgerId = :ledgerId ORDER BY dayOrder ASC")
    fun observeDays(ledgerId: String): Flow<List<DayRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: DayRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(days: List<DayRecordEntity>)

    @Query("SELECT * FROM cigarettes WHERE ledgerId = :ledgerId ORDER BY sortOrder ASC")
    fun observeCigarettes(ledgerId: String): Flow<List<CigaretteItemEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM cigarettes WHERE ledgerId = :ledgerId")
    suspend fun getMaxCigaretteSortOrder(ledgerId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCigarette(item: CigaretteItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCigarettes(items: List<CigaretteItemEntity>)

    @Query("SELECT * FROM cigarette_batches WHERE ledgerId = :ledgerId ORDER BY cigaretteId ASC, sortOrder ASC")
    fun observeCigaretteBatches(ledgerId: String): Flow<List<CigaretteBatchEntity>>

    @Query("SELECT * FROM cigarette_batches WHERE cigaretteId = :cigaretteId ORDER BY sortOrder ASC")
    suspend fun getBatchesForCigaretteOnce(cigaretteId: String): List<CigaretteBatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCigaretteBatches(batches: List<CigaretteBatchEntity>)

    @Query("DELETE FROM cigarette_batches WHERE cigaretteId = :cigaretteId")
    suspend fun deleteBatchesForCigarette(cigaretteId: String)

    @Transaction
    suspend fun saveCigaretteWithBatches(
        item: CigaretteItemEntity,
        batches: List<CigaretteBatchEntity>,
    ) {
        upsertCigarette(item)
        deleteBatchesForCigarette(item.id)
        if (batches.isNotEmpty()) {
            upsertCigaretteBatches(batches)
        }
    }

    @Query("SELECT * FROM fixed_expenses WHERE ledgerId = :ledgerId ORDER BY sortOrder ASC")
    fun observeExpenses(ledgerId: String): Flow<List<FixedExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: FixedExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<FixedExpenseEntity>)

    @Query("DELETE FROM day_records WHERE ledgerId = :ledgerId")
    suspend fun clearDaysForLedger(ledgerId: String)

    @Query("DELETE FROM cigarettes WHERE ledgerId = :ledgerId")
    suspend fun clearCigarettesForLedger(ledgerId: String)

    @Query("DELETE FROM cigarette_batches WHERE ledgerId = :ledgerId")
    suspend fun clearCigaretteBatchesForLedger(ledgerId: String)

    @Query("DELETE FROM fixed_expenses WHERE ledgerId = :ledgerId")
    suspend fun clearExpensesForLedger(ledgerId: String)

    @Query("DELETE FROM ledger_config")
    suspend fun clearAllConfigs()

    @Query("DELETE FROM day_records")
    suspend fun clearAllDays()

    @Query("DELETE FROM cigarettes")
    suspend fun clearAllCigarettes()

    @Query("DELETE FROM cigarette_batches")
    suspend fun clearAllCigaretteBatches()

    @Query("DELETE FROM fixed_expenses")
    suspend fun clearAllExpenses()

    @Transaction
    suspend fun seedOrResetMonth(
        ledgerId: String,
        config: LedgerConfigEntity,
        days: List<DayRecordEntity>,
        cigarettes: List<CigaretteItemEntity>,
        batches: List<CigaretteBatchEntity>,
        expenses: List<FixedExpenseEntity>,
        clearExisting: Boolean,
    ) {
        if (clearExisting) {
            clearDaysForLedger(ledgerId)
            clearCigarettesForLedger(ledgerId)
            clearCigaretteBatchesForLedger(ledgerId)
            clearExpensesForLedger(ledgerId)
        }
        upsertConfig(config)
        upsertDays(days)
        upsertCigarettes(cigarettes)
        if (batches.isNotEmpty()) {
            upsertCigaretteBatches(batches)
        }
        upsertExpenses(expenses)
    }

    @Transaction
    suspend fun clearAndResetAllMonths(
        configs: List<LedgerConfigEntity>,
        days: List<DayRecordEntity>,
        cigarettes: List<CigaretteItemEntity>,
        expenses: List<FixedExpenseEntity>,
        activeLedgerId: String,
    ) {
        clearAllConfigs()
        clearAllDays()
        clearAllCigarettes()
        clearAllCigaretteBatches()
        clearAllExpenses()
        upsertConfigs(configs)
        upsertDays(days)
        upsertCigarettes(cigarettes)
        upsertExpenses(expenses)
        upsertAppState(AppStateEntity(activeLedgerId = activeLedgerId))
    }

    // --- Recycle Bin & Snapshots ---

    @Query("SELECT * FROM ledger_config")
    suspend fun getAllConfigsOnce(): List<LedgerConfigEntity>

    @Query("SELECT * FROM day_records")
    suspend fun getAllDaysOnce(): List<DayRecordEntity>

    @Query("SELECT * FROM cigarettes")
    suspend fun getAllCigarettesOnce(): List<CigaretteItemEntity>

    @Query("SELECT * FROM cigarette_batches")
    suspend fun getAllBatchesOnce(): List<CigaretteBatchEntity>

    @Query("SELECT * FROM fixed_expenses")
    suspend fun getAllExpensesOnce(): List<FixedExpenseEntity>

    @Query("SELECT * FROM day_records WHERE ledgerId = :ledgerId ORDER BY dayOrder ASC")
    suspend fun getDaysForLedgerOnce(ledgerId: String): List<DayRecordEntity>

    @Query("SELECT * FROM cigarettes WHERE ledgerId = :ledgerId ORDER BY sortOrder ASC")
    suspend fun getCigarettesForLedgerOnce(ledgerId: String): List<CigaretteItemEntity>

    @Query("SELECT * FROM cigarette_batches WHERE ledgerId = :ledgerId ORDER BY cigaretteId ASC, sortOrder ASC")
    suspend fun getBatchesForLedgerOnce(ledgerId: String): List<CigaretteBatchEntity>

    @Query("SELECT * FROM fixed_expenses WHERE ledgerId = :ledgerId ORDER BY sortOrder ASC")
    suspend fun getExpensesForLedgerOnce(ledgerId: String): List<FixedExpenseEntity>

    @Query(
        "SELECT id, scopeType, title, summary, activeLedgerId, deletedAtMillis " +
            "FROM recycle_bin ORDER BY deletedAtMillis DESC"
    )
    fun observeRecycleBinEntries(): Flow<List<RecycleBinSummary>>

    @Query("SELECT * FROM recycle_bin WHERE id = :id LIMIT 1")
    suspend fun getRecycleBinEntryById(id: String): RecycleBinEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecycleBinEntry(entry: RecycleBinEntryEntity)

    @Query("DELETE FROM recycle_bin WHERE id = :id")
    suspend fun deleteRecycleBinEntryById(id: String)

    @Query("DELETE FROM recycle_bin")
    suspend fun clearRecycleBin()

    @Query(
        "DELETE FROM recycle_bin WHERE id NOT IN " +
            "(SELECT id FROM recycle_bin ORDER BY deletedAtMillis DESC LIMIT :keepCount)"
    )
    suspend fun pruneRecycleBinExcess(keepCount: Int = 10)

    @Transaction
    suspend fun restoreAllYearSnapshot(
        entryId: String,
        configs: List<LedgerConfigEntity>,
        days: List<DayRecordEntity>,
        cigarettes: List<CigaretteItemEntity>,
        batches: List<CigaretteBatchEntity>,
        expenses: List<FixedExpenseEntity>,
        activeLedgerId: String,
    ) {
        clearAllConfigs()
        clearAllDays()
        clearAllCigarettes()
        clearAllCigaretteBatches()
        clearAllExpenses()
        if (configs.isNotEmpty()) upsertConfigs(configs)
        if (days.isNotEmpty()) upsertDays(days)
        if (cigarettes.isNotEmpty()) upsertCigarettes(cigarettes)
        if (batches.isNotEmpty()) upsertCigaretteBatches(batches)
        if (expenses.isNotEmpty()) upsertExpenses(expenses)
        upsertAppState(AppStateEntity(activeLedgerId = activeLedgerId))
        deleteRecycleBinEntryById(entryId)
    }

    @Transaction
    suspend fun restoreMonthSnapshot(
        entryId: String,
        ledgerId: String,
        config: LedgerConfigEntity?,
        days: List<DayRecordEntity>,
        cigarettes: List<CigaretteItemEntity>,
        batches: List<CigaretteBatchEntity>,
        expenses: List<FixedExpenseEntity>,
    ) {
        clearDaysForLedger(ledgerId)
        clearCigarettesForLedger(ledgerId)
        clearCigaretteBatchesForLedger(ledgerId)
        clearExpensesForLedger(ledgerId)
        if (config != null) upsertConfig(config)
        if (days.isNotEmpty()) upsertDays(days)
        if (cigarettes.isNotEmpty()) upsertCigarettes(cigarettes)
        if (batches.isNotEmpty()) upsertCigaretteBatches(batches)
        if (expenses.isNotEmpty()) upsertExpenses(expenses)
        upsertAppState(AppStateEntity(activeLedgerId = ledgerId))
        deleteRecycleBinEntryById(entryId)
    }
}
