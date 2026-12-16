package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CigaretteBatch
import com.example.data.model.CigaretteItem
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.ComputedDayRow
import com.example.data.model.DayRecord
import com.example.data.model.FixedExpense
import com.example.data.model.InitialExcelSeed
import com.example.data.model.LedgerCalculator
import com.example.data.model.LedgerConfig
import com.example.data.model.MonthSpec
import com.example.data.model.MonthlyAuditSummary
import com.example.data.model.RecycleBinSummary
import com.example.data.model.YearMonths
import com.example.data.model.YearlyMonthSalesPoint
import com.example.data.repository.ShopLedgerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LedgerUiState {
    data object Loading : LedgerUiState
    data class Ready(
        val activeMonth: MonthSpec,
        val config: LedgerConfig,
        val dailySeries: List<ComputedDayRow>,
        val selectedDayRow: ComputedDayRow,
        val cigarettes: List<ComputedCigaretteRow>,
        val expenses: List<FixedExpense>,
        val summary: MonthlyAuditSummary,
    ) : LedgerUiState

    data class Error(val message: String) : LedgerUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShopLedgerViewModel(
    private val repository: ShopLedgerRepository,
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureInitialized()
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "هەڵە لە ئامادەکردنی داتاکان"
                }
        }
    }

    val uiState: StateFlow<LedgerUiState> = repository.observeActiveLedgerId()
        .flatMapLatest { activeLedgerId ->
            val month = YearMonths.byLedgerId(activeLedgerId)
            combine(
                repository.observeLedgerConfig(month.ledgerId),
                repository.observeDays(month.ledgerId),
                repository.observeCigarettes(month.ledgerId),
                repository.observeCigaretteBatches(month.ledgerId),
                repository.observeExpenses(month.ledgerId),
            ) { config, days, cigs, batchesMap, exps ->
                val safeConfig = config ?: InitialExcelSeed.createConfigForMonth(month)
                val safeDays = if (days.isNotEmpty()) days else InitialExcelSeed.createDaysForMonth(month)
                val usingSeedCigs = cigs.isEmpty()
                val safeCigs = if (!usingSeedCigs) cigs else InitialExcelSeed.createCigarettesForMonth(month)
                val safeBatches = if (!usingSeedCigs) {
                    batchesMap
                } else {
                    InitialExcelSeed.createBatchesForMonth(month).groupBy { it.cigaretteId }
                }
                val safeExps = if (exps.isNotEmpty()) exps else InitialExcelSeed.createExpensesForMonth(month)

                val series = LedgerCalculator.computeDailySeries(safeConfig.initialCash, safeDays)
                val computedCigs = LedgerCalculator.computeCigarettes(safeCigs, safeBatches)
                val summary = LedgerCalculator.computeMonthlySummary(
                    initialCash = safeConfig.initialCash,
                    dailySeries = series,
                    cigarettes = computedCigs,
                    expenses = safeExps,
                )
                val activeDay = series.firstOrNull { it.record.day == safeConfig.selectedDay }
                    ?: series.firstOrNull()
                    ?: ComputedDayRow(
                        record = DayRecord(ledgerId = month.ledgerId, day = safeConfig.selectedDay, dayOrder = 1),
                        combinedSales = 0.0,
                        totalDeduction = 0.0,
                        remainingCash = safeConfig.initialCash,
                        isRecorded = false,
                    )

                LedgerUiState.Ready(
                    activeMonth = month,
                    config = safeConfig,
                    dailySeries = series,
                    selectedDayRow = activeDay,
                    cigarettes = computedCigs,
                    expenses = safeExps,
                    summary = summary,
                ) as LedgerUiState
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local ledger", error)
            emit(LedgerUiState.Error(error.localizedMessage ?: "نەتوانرا داتاکان بهێنرێن"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LedgerUiState.Loading,
        )

    val recycleBinEntries: StateFlow<List<RecycleBinSummary>> = repository.observeRecycleBinEntries()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing recycle bin", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val yearlySales: StateFlow<List<YearlyMonthSalesPoint>> = repository.observeYearlySalesBreakdown()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing yearly sales", error)
            emit(YearMonths.ALL.map { YearlyMonthSalesPoint(it, 0.0, 0.0) })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = YearMonths.ALL.map { YearlyMonthSalesPoint(it, 0.0, 0.0) },
        )

    private fun currentLedgerId(): String {
        val state = uiState.value
        return if (state is LedgerUiState.Ready) state.activeMonth.ledgerId else InitialExcelSeed.LEDGER_ID
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(message: String) {
        _statusMessage.value = message
    }

    fun selectMonth(month: MonthSpec) {
        viewModelScope.launch {
            repository.selectMonth(month.ledgerId)
                .onFailure { _statusMessage.value = "هەڵە لە گۆڕینی مانگ" }
        }
    }

    fun updateInitialCash(amount: Double) {
        val ledgerId = currentLedgerId()
        viewModelScope.launch {
            repository.updateInitialCash(ledgerId, amount)
                .onFailure { _statusMessage.value = "هەڵە لە نوێکردنەوەی باڵانسی سەرەتا" }
        }
    }

    fun selectDay(dayLabel: String) {
        val ledgerId = currentLedgerId()
        viewModelScope.launch {
            repository.updateSelectedDay(ledgerId, dayLabel)
                .onFailure { _statusMessage.value = "هەڵە لە گۆڕینی ڕۆژ" }
        }
    }

    fun setDayFilterMode(mode: String) {
        val ledgerId = currentLedgerId()
        viewModelScope.launch {
            repository.updateDayFilterMode(ledgerId, mode)
                .onFailure { _statusMessage.value = "هەڵە لە گۆڕینی فلتەر" }
        }
    }

    fun saveDayRecord(day: DayRecord, showToast: Boolean = false) {
        val ledgerId = day.ledgerId.ifBlank { currentLedgerId() }
        viewModelScope.launch {
            repository.updateDayRecord(day)
                .onSuccess {
                    repository.updateSelectedDay(ledgerId, day.day)
                    if (showToast) _statusMessage.value = "داتای ${day.day} پاشەکەوت کرا"
                }
                .onFailure { _statusMessage.value = "هەڵە لە پاشەکەوتکردنی ڕۆژ" }
        }
    }

    fun saveCigaretteWithBatches(
        item: CigaretteItem,
        batches: List<CigaretteBatch>,
        showToast: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.saveCigaretteWithBatches(item, batches)
                .onSuccess { if (showToast) _statusMessage.value = "جەردی جگەرە نوێکرایەوە" }
                .onFailure { _statusMessage.value = "هەڵە لە پاشەکەوتکردنی جگەرە" }
        }
    }

    fun addBroughtBatch(
        item: CigaretteItem,
        label: String,
        quantity: Double,
        note: String,
    ) {
        viewModelScope.launch {
            repository.addBroughtBatchToCigarette(item, label, quantity, note)
                .onSuccess { _statusMessage.value = "بڕی هێنراوی نوێ زیادکرا" }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "هەڵە لە زیادکردنی هێنراو"
                }
        }
    }

    fun addNewCigaretteRow(
        name: String,
        cost: Double,
        sell: Double,
        initialBatchQty: Double,
        initialBatchLabel: String,
        initialBatchNote: String,
    ) {
        val ledgerId = currentLedgerId()
        viewModelScope.launch {
            repository.addNewCigaretteRow(
                ledgerId = ledgerId,
                name = name,
                cost = cost,
                sell = sell,
                initialBatchQty = initialBatchQty,
                initialBatchLabel = initialBatchLabel,
                initialBatchNote = initialBatchNote,
            )
                .onSuccess { _statusMessage.value = "جگەرەی نوێ زیادکرا" }
                .onFailure { _statusMessage.value = "هەڵە لە زیادکردنی کاڵای نوێ" }
        }
    }

    fun carryOverRemainingCigarettes() {
        val ledgerId = currentLedgerId()
        val sourceMonth = YearMonths.byLedgerId(ledgerId)
        val nextMonth = YearMonths.nextMonth(sourceMonth)
        viewModelScope.launch {
            repository.carryOverAllRemainingCigarettes(ledgerId)
                .onSuccess { count ->
                    _statusMessage.value = if (count > 0) {
                        "$count جۆر جگەرەی ماوە گواسترایەوە بۆ ${nextMonth.shortLabel}"
                    } else {
                        "هیچ جگەرەیەکی ماوە نییە بۆ گواستنەوە"
                    }
                }
                .onFailure {
                    _statusMessage.value = "هەڵە لە گواستنەوەی ماوەی جگەرە"
                }
        }
    }

    fun saveFixedExpense(expense: FixedExpense, showToast: Boolean = false) {
        viewModelScope.launch {
            repository.updateFixedExpense(expense)
                .onSuccess { if (showToast) _statusMessage.value = "خەرجی جێگیر نوێکرایەوە" }
                .onFailure { _statusMessage.value = "هەڵە لە پاشەکەوتکردنی خەرجی" }
        }
    }

    fun importLedgerFromCsv(rawCsv: String) {
        if (_isBusy.value) return
        val fallbackLedgerId = currentLedgerId()
        viewModelScope.launch {
            _isBusy.value = true
            repository.importLedgerFromCsv(rawCsv = rawCsv, fallbackLedgerId = fallbackLedgerId)
                .onSuccess { res ->
                    _statusMessage.value =
                        "${res.recordedDayCount} ڕۆژی تۆمارکراوی ${res.month.shortLabel} لە CSV پاشەکەوت کران"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "هەڵە لە خوێندنەوەی فایلی CSV"
                }
            _isBusy.value = false
        }
    }

    fun resetCurrentMonthData() {
        if (_isBusy.value) return
        val ledgerId = currentLedgerId()
        viewModelScope.launch {
            _isBusy.value = true
            repository.resetMonthToInitialData(ledgerId)
                .onSuccess {
                    val month = YearMonths.byLedgerId(ledgerId)
                    _statusMessage.value = if (month.ledgerId == InitialExcelSeed.LEDGER_ID) {
                        "داتاکان گەڕانەوە بۆ داتای ئەسڵی (کۆپی پاشەکەوت لە سەلەی خۆڵدایە)"
                    } else {
                        "داتاکانی ${month.shortLabel} سفرکرانەوە (کۆپییەکەی لە سەلەی خۆڵدایە)"
                    }
                }
                .onFailure { _statusMessage.value = "هەڵە لە گەڕاندنەوەی داتاکان" }
            _isBusy.value = false
        }
    }

    fun clearAllYearDataForNewYear() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.clearAllMonthsForNewYear()
                .onSuccess {
                    _statusMessage.value = "هەموو داتاکانی ساڵ سڕانەوە و کۆپییەکەی لە سەلەی خۆڵدا هەڵگیرا"
                }
                .onFailure {
                    _statusMessage.value = "هەڵە لە سڕینەوەی داتاکانی ساڵ"
                }
            _isBusy.value = false
        }
    }

    fun restoreFromRecycleBin(entryId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.restoreFromRecycleBin(entryId)
                .onSuccess { restoredTitle ->
                    _statusMessage.value = "$restoredTitle بە سەرکەوتوویی گەڕێندرایەوە"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "هەڵە لە گەڕاندنەوەی داتا"
                }
            _isBusy.value = false
        }
    }

    fun deleteRecycleBinEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteRecycleBinEntry(entryId)
                .onFailure { _statusMessage.value = "هەڵە لە سڕینەوەی پاشەکەوت" }
        }
    }

    fun emptyRecycleBin() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.emptyRecycleBin()
                .onSuccess { _statusMessage.value = "سەلەی خۆڵ بەتاڵ کرایەوە" }
                .onFailure { _statusMessage.value = "هەڵە لە بەتاڵکردنی سەلەی خۆڵ" }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "ShopLedgerVM"
    }
}
