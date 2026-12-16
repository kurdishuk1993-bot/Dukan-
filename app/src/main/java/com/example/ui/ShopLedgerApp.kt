package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.ShopLedgerDatabase
import com.example.data.model.LedgerAuditor
import com.example.data.repository.ShopLedgerRepository
import com.example.ui.components.HeroKpiHeader
import com.example.ui.components.IntruderLogDialog
import com.example.ui.components.PinLockScreen
import com.example.ui.components.PinScreenMode
import com.example.ui.components.RecycleBinDialog
import com.example.ui.components.ScreenshotPreviewDialog
import com.example.ui.screens.AnalyticsTab
import com.example.ui.screens.AuditTab
import com.example.ui.screens.CigaretteInventoryTab
import com.example.ui.screens.DailyLedgerTab
import com.example.ui.screens.DailySalesTab
import com.example.ui.screens.SummaryExpensesTab
import com.example.ui.theme.AmberGold
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.ShopLedgerTheme
import com.example.util.LedgerCsvCodec
import com.example.util.PinManager
import com.example.util.buildLedgerCsv
import com.example.util.shareCsvExport
import kotlinx.coroutines.launch

private enum class LedgerTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
) {
    DAILY("حسابات", Icons.Rounded.AccountBalanceWallet, "tab_daily"),
    SALES("فرۆش", Icons.AutoMirrored.Rounded.TrendingUp, "tab_sales"),
    INVENTORY("جگەرە", Icons.Rounded.Inventory2, "tab_inventory"),
    ANALYTICS("شیکاری", Icons.Rounded.DonutLarge, "tab_analytics"),
    SUMMARY("پوختە", Icons.Rounded.Assessment, "tab_summary"),
    AUDIT("وردبینی", Icons.Rounded.VerifiedUser, "tab_audit"),
}

@Composable
fun ShopLedgerApp() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("hisabati_prefs", Context.MODE_PRIVATE)
    }
    val pinManager = remember(context) { PinManager(context) }
    var hasPin by remember { mutableStateOf(pinManager.hasPin()) }
    var cameraCaptureEnabled by remember { mutableStateOf(pinManager.isCameraCaptureEnabled()) }
    var intruderRefreshTick by remember { mutableIntStateOf(0) }
    var isUnlocked by rememberSaveable { mutableStateOf(false) }
    var isChangingPin by rememberSaveable { mutableStateOf(false) }

    val systemDark = isSystemInDarkTheme()
    var darkTheme by rememberSaveable {
        mutableStateOf(
            if (prefs.contains("dark_mode")) prefs.getBoolean("dark_mode", false) else systemDark
        )
    }

    val toggleTheme: () -> Unit = {
        val next = !darkTheme
        darkTheme = next
        prefs.edit().putBoolean("dark_mode", next).apply()
    }

    BackHandler(enabled = isChangingPin) {
        isChangingPin = false
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ShopLedgerTheme(darkTheme = darkTheme) {
            when {
                !hasPin -> {
                    PinLockScreen(
                        mode = PinScreenMode.SETUP,
                        cameraCaptureEnabled = cameraCaptureEnabled,
                        onSetCameraCaptureEnabled = { enabled ->
                            cameraCaptureEnabled = enabled
                            pinManager.setCameraCaptureEnabled(enabled)
                        },
                        onCreateIntruderPhotoFile = pinManager::createIntruderPhotoFile,
                        onIntruderPhotoCaptured = { fileName, attemptedPin ->
                            pinManager.addIntruderCapture(fileName, attemptedPin)
                            intruderRefreshTick += 1
                        },
                        onVerifyCurrentPin = { true },
                        onSaveNewPin = { newPin ->
                            pinManager.savePin(newPin)
                            hasPin = true
                        },
                        onUnlockSuccess = { isUnlocked = true },
                    )
                }

                !isUnlocked -> {
                    PinLockScreen(
                        mode = PinScreenMode.UNLOCK,
                        cameraCaptureEnabled = cameraCaptureEnabled,
                        onSetCameraCaptureEnabled = { enabled ->
                            cameraCaptureEnabled = enabled
                            pinManager.setCameraCaptureEnabled(enabled)
                        },
                        onCreateIntruderPhotoFile = pinManager::createIntruderPhotoFile,
                        onIntruderPhotoCaptured = { fileName, attemptedPin ->
                            pinManager.addIntruderCapture(fileName, attemptedPin)
                            intruderRefreshTick += 1
                        },
                        onVerifyCurrentPin = pinManager::verifyPin,
                        onSaveNewPin = {},
                        onUnlockSuccess = { isUnlocked = true },
                    )
                }

                isChangingPin -> {
                    PinLockScreen(
                        mode = PinScreenMode.CHANGE,
                        cameraCaptureEnabled = cameraCaptureEnabled,
                        onSetCameraCaptureEnabled = { enabled ->
                            cameraCaptureEnabled = enabled
                            pinManager.setCameraCaptureEnabled(enabled)
                        },
                        onCreateIntruderPhotoFile = pinManager::createIntruderPhotoFile,
                        onIntruderPhotoCaptured = { fileName, attemptedPin ->
                            pinManager.addIntruderCapture(fileName, attemptedPin)
                            intruderRefreshTick += 1
                        },
                        onVerifyCurrentPin = pinManager::verifyPin,
                        onSaveNewPin = { newPin ->
                            pinManager.savePin(newPin)
                            hasPin = true
                        },
                        onUnlockSuccess = { isChangingPin = false },
                        onCancel = { isChangingPin = false },
                    )
                }

                else -> {
                    MainLedgerRoot(
                        pinManager = pinManager,
                        intruderRefreshTick = intruderRefreshTick,
                        onIntruderLogChanged = {
                            cameraCaptureEnabled = pinManager.isCameraCaptureEnabled()
                            intruderRefreshTick += 1
                        },
                        isDarkTheme = darkTheme,
                        onToggleTheme = toggleTheme,
                        onLockApp = { isUnlocked = false },
                        onChangePin = { isChangingPin = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun MainLedgerRoot(
    pinManager: PinManager,
    intruderRefreshTick: Int,
    onIntruderLogChanged: () -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLockApp: () -> Unit,
    onChangePin: () -> Unit,
) {
    val context = LocalContext.current

    val viewModel: ShopLedgerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = ShopLedgerDatabase.getInstance(app).shopLedgerDao()
                val appPrefs = app.getSharedPreferences("hisabati_prefs", Context.MODE_PRIVATE)
                ShopLedgerViewModel(ShopLedgerRepository(dao, appPrefs))
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val recycleBinEntries by viewModel.recycleBinEntries.collectAsStateWithLifecycle()
    val yearlySales by viewModel.yearlySales.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    var currentTab by rememberSaveable { mutableStateOf(LedgerTab.DAILY) }
    var heroExpanded by rememberSaveable { mutableStateOf(true) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearYearDialog by remember { mutableStateOf(false) }
    var showRecycleBinDialog by remember { mutableStateOf(false) }
    var showScreenshotDialog by remember { mutableStateOf(false) }
    var showIntruderLogDialog by remember { mutableStateOf(false) }
    var pendingCsvToSave by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            LedgerCsvCodec.readCsvFromUri(context, uri)
                .onSuccess { rawCsv ->
                    viewModel.importLedgerFromCsv(rawCsv)
                }
                .onFailure { err ->
                    viewModel.showStatus(err.localizedMessage ?: "نەتوانرا فایلی CSV بخوێندرێتەوە")
                }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val content = pendingCsvToSave
        pendingCsvToSave = null
        if (uri == null || content == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            LedgerCsvCodec.writeCsvToUri(context, uri, content)
                .onSuccess {
                    viewModel.showStatus("فایلی CSV بە سەرکەوتوویی لە مۆبایلەکەت پاشەکەوت کرا")
                }
                .onFailure { err ->
                    viewModel.showStatus(err.localizedMessage ?: "هەڵە لە پاشەکەوتکردنی فایلی CSV")
                }
        }
    }

    val intruderCount = remember(intruderRefreshTick) {
        pinManager.getIntruderCaptures().size
    }
    val unseenIntruderCount = remember(intruderRefreshTick) {
        pinManager.getUnseenIntruderCount()
    }

    LaunchedEffect(unseenIntruderCount) {
        if (unseenIntruderCount > 0) {
            val res = snackbarHostState.showSnackbar(
                message = "$unseenIntruderCount هەوڵی هەڵە بە وێنەوە تۆمارکراوە!",
                actionLabel = "بینین",
                duration = SnackbarDuration.Long,
            )
            if (res == SnackbarResult.ActionPerformed) {
                pinManager.markIntruderCapturesSeen()
                onIntruderLogChanged()
                showIntruderLogDialog = true
            }
        }
    }

    BackHandler(enabled = currentTab != LedgerTab.DAILY) {
        currentTab = LedgerTab.DAILY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val liveAuditReport = remember(uiState) {
            (uiState as? LedgerUiState.Ready)?.let { state ->
                LedgerAuditor.audit(
                    activeMonth = state.activeMonth,
                    config = state.config,
                    dailySeries = state.dailySeries,
                    cigarettes = state.cigarettes,
                    expenses = state.expenses,
                    summary = state.summary,
                )
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        LedgerTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == LedgerTab.AUDIT && liveAuditReport != null && (liveAuditReport.errorCount > 0 || liveAuditReport.warningCount > 0)) {
                                        val isErr = liveAuditReport.errorCount > 0
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = if (isErr) RoseAlert else AmberGold,
                                                    contentColor = if (isErr) Color.White else Color.Black,
                                                ) {
                                                    Text(
                                                        text = (if (isErr) liveAuditReport.errorCount else liveAuditReport.warningCount).toString(),
                                                        fontWeight = FontWeight.Black,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (currentTab == tab) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LedgerTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == LedgerTab.AUDIT && liveAuditReport != null && (liveAuditReport.errorCount > 0 || liveAuditReport.warningCount > 0)) {
                                        val isErr = liveAuditReport.errorCount > 0
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = if (isErr) RoseAlert else AmberGold,
                                                    contentColor = if (isErr) Color.White else Color.Black,
                                                ) {
                                                    Text(
                                                        text = (if (isErr) liveAuditReport.errorCount else liveAuditReport.warningCount).toString(),
                                                        fontWeight = FontWeight.Black,
                                                    )
                                                }
                                            },
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                when (val state = uiState) {
                    is LedgerUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "ئامادەکردنی حساباتی دوکان...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    is LedgerUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "کێشەیەک لە هێنانی داتاکان ڕوویدا",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoseAlert,
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(onClick = { viewModel.resetCurrentMonthData() }) {
                                    Text("دووبارە هەوڵبدە")
                                }
                            }
                        }
                    }

                    is LedgerUiState.Ready -> {
                        val auditReport = liveAuditReport ?: LedgerAuditor.audit(
                            activeMonth = state.activeMonth,
                            config = state.config,
                            dailySeries = state.dailySeries,
                            cigarettes = state.cigarettes,
                            expenses = state.expenses,
                            summary = state.summary,
                        )

                        Column(modifier = Modifier.fillMaxSize()) {
                            HeroKpiHeader(
                                activeMonth = state.activeMonth,
                                selectedDayRow = state.selectedDayRow,
                                allDays = state.dailySeries,
                                summary = state.summary,
                                isDarkTheme = isDarkTheme,
                                isExpanded = if (currentTab == LedgerTab.ANALYTICS || currentTab == LedgerTab.AUDIT) false else heroExpanded,
                                onToggleExpanded = { heroExpanded = !heroExpanded },
                                onSelectMonth = viewModel::selectMonth,
                                onSelectDay = viewModel::selectDay,
                                onImportCsv = {
                                    importCsvLauncher.launch(arrayOf("*/*"))
                                },
                                onSaveCsvToDevice = {
                                    val csv = buildLedgerCsv(state.dailySeries)
                                    pendingCsvToSave = csv
                                    saveCsvLauncher.launch("hisabati_mangi_${state.activeMonth.monthNumber}.csv")
                                },
                                onExportCsv = {
                                    val csv = buildLedgerCsv(state.dailySeries)
                                    val ok = shareCsvExport(
                                        context = context,
                                        csvContent = csv,
                                        monthNumber = state.activeMonth.monthNumber,
                                        monthLabel = state.activeMonth.shortLabel,
                                    )
                                    viewModel.showStatus(
                                        if (ok) "فایلی CSV ئامادەکرا بۆ هاوبەشکردن"
                                        else "هەڵە لە دروستکردنی فایلی CSV"
                                    )
                                },
                                onRequestReset = { showResetDialog = true },
                                onRequestClearYear = { showClearYearDialog = true },
                                onToggleTheme = onToggleTheme,
                                onOpenScreenshotMode = { showScreenshotDialog = true },
                                intruderCount = intruderCount,
                                unseenIntruderCount = unseenIntruderCount,
                                onOpenIntruderLog = {
                                    pinManager.markIntruderCapturesSeen()
                                    onIntruderLogChanged()
                                    showIntruderLogDialog = true
                                },
                                recycleBinCount = recycleBinEntries.size,
                                onOpenRecycleBin = { showRecycleBinDialog = true },
                                onLockApp = onLockApp,
                                onChangePin = onChangePin,
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                Crossfade(
                                    targetState = currentTab,
                                    label = "ledger_tabs",
                                ) { tab ->
                                    when (tab) {
                                        LedgerTab.DAILY -> DailyLedgerTab(
                                            activeMonth = state.activeMonth,
                                            config = state.config,
                                            dailySeries = state.dailySeries,
                                            selectedDayRow = state.selectedDayRow,
                                            summary = state.summary,
                                            onUpdateInitialCash = viewModel::updateInitialCash,
                                            onSetFilterMode = viewModel::setDayFilterMode,
                                            onSelectDay = viewModel::selectDay,
                                            onSaveDayRecord = { day -> viewModel.saveDayRecord(day, showToast = false) },
                                        )

                                        LedgerTab.SALES -> DailySalesTab(
                                            activeMonth = state.activeMonth,
                                            dailySeries = state.dailySeries,
                                            summary = state.summary,
                                            onSaveDayRecord = { day -> viewModel.saveDayRecord(day, showToast = false) },
                                        )

                                        LedgerTab.INVENTORY -> CigaretteInventoryTab(
                                            activeMonth = state.activeMonth,
                                            items = state.cigarettes,
                                            summary = state.summary,
                                            onSelectMonth = viewModel::selectMonth,
                                            onSaveCigaretteWithBatches = { item, batches ->
                                                viewModel.saveCigaretteWithBatches(item, batches, showToast = false)
                                            },
                                            onAddBroughtBatch = viewModel::addBroughtBatch,
                                            onAddNewCigarette = viewModel::addNewCigaretteRow,
                                            onCarryOverToNextMonth = viewModel::carryOverRemainingCigarettes,
                                        )

                                        LedgerTab.ANALYTICS -> AnalyticsTab(
                                            activeMonth = state.activeMonth,
                                            cigarettes = state.cigarettes,
                                            summary = state.summary,
                                            expenses = state.expenses,
                                            isDarkTheme = isDarkTheme,
                                        )

                                        LedgerTab.SUMMARY -> SummaryExpensesTab(
                                            activeMonth = state.activeMonth,
                                            expenses = state.expenses,
                                            cigarettes = state.cigarettes,
                                            summary = state.summary,
                                            onSaveExpense = { exp -> viewModel.saveFixedExpense(exp, showToast = false) },
                                            onOpenAnalytics = { currentTab = LedgerTab.ANALYTICS },
                                            yearlySales = yearlySales,
                                            isDarkTheme = isDarkTheme,
                                        )

                                        LedgerTab.AUDIT -> AuditTab(
                                            activeMonth = state.activeMonth,
                                            report = auditReport,
                                            isDarkTheme = isDarkTheme,
                                        )
                                    }
                                }
                            }
                        }

                        if (showScreenshotDialog) {
                            ScreenshotPreviewDialog(
                                activeMonth = state.activeMonth,
                                selectedDayRow = state.selectedDayRow,
                                allDays = state.dailySeries,
                                expenses = state.expenses,
                                summary = state.summary,
                                onDismiss = { showScreenshotDialog = false },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showIntruderLogDialog) {
        IntruderLogDialog(
            pinManager = pinManager,
            onCameraStateChanged = onIntruderLogChanged,
            onDismiss = { showIntruderLogDialog = false },
        )
    }

    if (showResetDialog) {
        val currentMonthLabel = (uiState as? LedgerUiState.Ready)?.activeMonth?.shortLabel ?: "ئەم مانگە"
        AlertDialog(
            onDismissRequest = { if (!isBusy) showResetDialog = false },
            title = {
                Text(
                    text = "سفرکردنەوەی داتاکانی $currentMonthLabel",
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Text("ئایا دڵنیایت دەتەوێت داتاکانی $currentMonthLabel بگەڕێنیتەوە بۆ دۆخی سەرەتایی؟ مانگەکانی تر دەستکاری ناکرێن.")
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert),
                    onClick = {
                        viewModel.resetCurrentMonthData()
                        showResetDialog = false
                    },
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(16.dp))
                    else Text("بەڵێ، بیگەڕێنەوە")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { showResetDialog = false },
                ) {
                    Text("نەخێر")
                }
            },
        )
    }

    if (showClearYearDialog) {
        var confirmedDeleteAll by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isBusy) showClearYearDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = RoseAlert,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = "سڕینەوەی هەموو داتای ساڵ (ساڵی نوێ)",
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "ئاگاداربە! هەموو داتاکانی هەر ١٢ مانگەکە (January تا December) پێکەوە دەسڕدرێنەوە و سفر دەبن، بۆ ئەوەی لە سەرەتاوە داتای ساڵی نوێ بنووسیت:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "• فرۆشی ڕۆژانە، کاش، کارت و قاسە\n• لێبڕینەکان و خەرجی جێگیر\n• هەموو بارە هێنراوەکان و فرۆشی جەردی جگەرە\n\nتێبینی: کۆپییەکی هەموو داتاکان خۆکارانە لە «سەلەی خۆڵ» هەڵدەگیرێت بۆ ئەوەی هەرکات بتەوێت بیگەڕێنیتەوە.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        color = RoseAlert.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isBusy) {
                                confirmedDeleteAll = !confirmedDeleteAll
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = confirmedDeleteAll,
                                onCheckedChange = { if (!isBusy) confirmedDeleteAll = it },
                                modifier = Modifier.testTag("clear_year_confirm_checkbox"),
                            )
                            Text(
                                text = "دڵنیام دەمەوێت هەموو داتاکانی ساڵ بسڕمەوە",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = RoseAlert,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmedDeleteAll && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert),
                    onClick = {
                        viewModel.clearAllYearDataForNewYear()
                        showClearYearDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_year_button"),
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(16.dp))
                    else Text("سڕینەوەی هەمووی")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBusy,
                    onClick = { showClearYearDialog = false },
                ) {
                    Text("پاشگەزبوونەوە")
                }
            },
        )
    }

    if (showRecycleBinDialog) {
        RecycleBinDialog(
            entries = recycleBinEntries,
            isBusy = isBusy,
            onRestore = { entryId ->
                viewModel.restoreFromRecycleBin(entryId)
                showRecycleBinDialog = false
            },
            onDeleteEntry = viewModel::deleteRecycleBinEntry,
            onEmptyAll = viewModel::emptyRecycleBin,
            onDismiss = { showRecycleBinDialog = false },
        )
    }
}
