package com.casaceram.depot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.DepotCaisseEngine
import com.casaceram.depot.data.PrintFormat
import com.casaceram.depot.data.ReportPeriod
import com.casaceram.depot.data.StoreInfo
import com.casaceram.depot.ui.DepotViewModel
import com.casaceram.depot.ui.components.AddAdjustmentDialog
import com.casaceram.depot.ui.components.AddEditBonDialog
import com.casaceram.depot.ui.components.BonDetailDialog
import com.casaceram.depot.ui.components.BonPhotoZoomViewer
import com.casaceram.depot.ui.components.StoreEditorDialog
import com.casaceram.depot.ui.screens.ArchiveBonsScreen
import com.casaceram.depot.ui.screens.CaisseDailyScreen
import com.casaceram.depot.ui.screens.DepotPinLockScreen
import com.casaceram.depot.ui.screens.ReportsPrintScreen
import com.casaceram.depot.ui.screens.StoresAndSettingsScreen
import com.casaceram.depot.ui.theme.DepotAmber
import com.casaceram.depot.ui.theme.DepotAmberSoft
import com.casaceram.depot.ui.theme.DepotBorder
import com.casaceram.depot.ui.theme.DepotCaisseTheme
import com.casaceram.depot.ui.theme.DepotCanvas
import com.casaceram.depot.ui.theme.DepotSurface
import com.casaceram.depot.ui.theme.DepotTextMuted
import com.casaceram.depot.ui.theme.DepotTextPrimary
import com.casaceram.depot.util.DepotPhotosAndPrint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DepotCaisseTheme {
                DepotCaisseApp()
            }
        }
    }
}

@Composable
private fun DepotCaisseApp(vm: DepotViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbar.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHost.showSnackbar(it)
            vm.consumeSnackbar()
        }
    }

    if (state.settings.pinEnabled && !unlocked) {
        DepotPinLockScreen(
            depotName = state.settings.depotName,
            onVerifyPin = { vm.verifyPin(it) }
        )
        return
    }

    var currentTab by remember { mutableIntStateOf(0) }
    var showAddBonDialog by remember { mutableStateOf(false) }
    var editingBon by remember { mutableStateOf<BonAchat?>(null) }
    var inspectingBon by remember { mutableStateOf<BonAchat?>(null) }
    var showAddAdjustmentDialog by remember { mutableStateOf(false) }
    var viewingPhotoBon by remember { mutableStateOf<BonAchat?>(null) }
    var showStoreEditor by remember { mutableStateOf(false) }
    var editingStore by remember { mutableStateOf<StoreInfo?>(null) }

    BackHandler(enabled = currentTab != 0) {
        currentTab = 0
    }

    // SAF Backup Export / Import
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = vm.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    vm.showMessage("Sauvegarde exportée avec succès")
                } catch (_: Exception) {
                    vm.showMessage("Erreur lors de l'exportation")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    if (!text.isNullOrBlank()) {
                        vm.importBackupJson(text)
                    }
                } catch (_: Exception) {
                    vm.showMessage("Impossible de lire le fichier de sauvegarde")
                }
            }
        }
    }

    val defaultStoreId = state.selectedStoreId ?: state.stores.firstOrNull()?.id ?: DepotCaisseEngine.DEFAULT_STORES.first().id

    Scaffold(
        containerColor = DepotCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            Surface(
                color = DepotSurface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = state.settings.depotName,
                            color = DepotTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = when (currentTab) {
                                0 -> "Caisse journalière & Bons d'achat"
                                1 -> "Archives & suivi des manquants"
                                2 -> "Bilans Jour / Semaine / Mois & Impression"
                                else -> "Showrooms, Sécurité & Sauvegarde"
                            },
                            color = DepotTextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    if (state.settings.pinEnabled) {
                        IconButton(
                            onClick = { vm.lockNow() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Verrouiller", tint = DepotAmber)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = DepotSurface,
                contentColor = DepotTextPrimary,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = "Caisse") },
                    label = { Text("Caisse", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = depotNavColors(),
                    modifier = Modifier.testTag("nav_caisse")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (state.totalIncompleteAcrossAllDays > 0) {
                                    Badge(containerColor = DepotAmber, contentColor = Color(0xFF1B1510)) {
                                        Text("${state.totalIncompleteAcrossAllDays}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.FolderCopy, contentDescription = "Archives")
                        }
                    },
                    label = { Text("Archives", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = depotNavColors(),
                    modifier = Modifier.testTag("nav_archives")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = {
                        vm.selectReportAnchorDate(state.selectedDate)
                        currentTab = 2
                    },
                    icon = { Icon(Icons.Rounded.Assessment, contentDescription = "Bilans") },
                    label = { Text("Bilans", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = depotNavColors(),
                    modifier = Modifier.testTag("nav_bilans")
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Rounded.Storefront, contentDescription = "Magasins") },
                    label = { Text("Magasins", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = depotNavColors(),
                    modifier = Modifier.testTag("nav_magasins")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DepotCanvas)
        ) {
            when (currentTab) {
                0 -> CaisseDailyScreen(
                    state = state,
                    onStepDate = { vm.stepSelectedDate(it) },
                    onPickDate = { vm.selectDate(it) },
                    onJumpToday = { vm.jumpToToday() },
                    onSelectStore = { vm.selectStoreFilter(it) },
                    onOpenAddBon = {
                        editingBon = null
                        showAddBonDialog = true
                    },
                    onOpenAddAdjustment = { showAddAdjustmentDialog = true },
                    onClickBon = { inspectingBon = it },
                    onOpenPhoto = { viewingPhotoBon = it },
                    onDeleteAdjustment = { vm.deleteAdjustment(it.id) },
                    onPrintTodayA4 = {
                        val dayReport = DepotCaisseEngine.computePeriodReport(
                            period = ReportPeriod.DAY,
                            anchorDate = state.selectedDate,
                            stores = state.stores,
                            allBons = state.allBons,
                            allAdjustments = state.allAdjustments,
                            storeFilterId = state.selectedStoreId
                        )
                        val ok = DepotPhotosAndPrint.printCaisseReport(
                            context, state.settings.depotName, dayReport, state.stores, PrintFormat.A4
                        )
                        if (!ok) vm.showMessage("Service d'impression indisponible")
                    },
                    onPrintTodayThermal = {
                        val dayReport = DepotCaisseEngine.computePeriodReport(
                            period = ReportPeriod.DAY,
                            anchorDate = state.selectedDate,
                            stores = state.stores,
                            allBons = state.allBons,
                            allAdjustments = state.allAdjustments,
                            storeFilterId = state.selectedStoreId
                        )
                        val ok = DepotPhotosAndPrint.printCaisseReport(
                            context, state.settings.depotName, dayReport, state.stores, PrintFormat.THERMAL_80MM
                        )
                        if (!ok) vm.showMessage("Service d'impression indisponible")
                    }
                )
                1 -> ArchiveBonsScreen(
                    state = state,
                    onClickBon = { inspectingBon = it },
                    onOpenPhoto = { viewingPhotoBon = it }
                )
                2 -> ReportsPrintScreen(
                    state = state,
                    onSelectPeriod = { vm.selectReportPeriod(it) },
                    onStepPeriod = { vm.stepReportPeriod(it) },
                    onSelectReportStore = { vm.selectReportStore(it) },
                    onQuickMarkBonComplete = { bon ->
                        vm.updateBonDeliveryAndNote(bon.id, DeliveryStatus.COMPLETE, bon.note)
                    },
                    onPrintReport = { format ->
                        val ok = DepotPhotosAndPrint.printCaisseReport(
                            context,
                            state.settings.depotName,
                            state.periodReport,
                            state.stores,
                            format
                        )
                        if (!ok) vm.showMessage("Service d'impression indisponible")
                    }
                )
                else -> StoresAndSettingsScreen(
                    state = state,
                    onAddStore = {
                        editingStore = null
                        showStoreEditor = true
                    },
                    onEditStore = {
                        editingStore = it
                        showStoreEditor = true
                    },
                    onDeleteStore = { vm.deleteStore(it.id) },
                    onSaveDepotName = { vm.setDepotName(it) },
                    onSetPin = { vm.setPin(it) },
                    onExportBackup = {
                        exportLauncher.launch("depot_caisse_backup_${DateKeyUtils.todayKey()}.json")
                    },
                    onImportBackup = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                )
            }
        }
    }

    // Dialogs
    if (showAddBonDialog) {
        AddEditBonDialog(
            stores = state.stores,
            defaultStoreId = editingBon?.storeId ?: defaultStoreId,
            defaultDate = editingBon?.bonDate ?: state.selectedDate,
            editingBon = editingBon,
            onDismiss = {
                showAddBonDialog = false
                editingBon = null
            },
            onError = { vm.showMessage(it) },
            onSave = { id, storeId, montant, bonDate, pickupDate, ref, client, status, note, photoUri, keepPhoto, removePhoto ->
                vm.saveBon(id, storeId, montant, bonDate, pickupDate, ref, client, status, note, photoUri, keepPhoto, removePhoto)
            }
        )
    }

    if (showAddAdjustmentDialog) {
        AddAdjustmentDialog(
            stores = state.stores,
            defaultStoreId = defaultStoreId,
            defaultDate = state.selectedDate,
            onDismiss = { showAddAdjustmentDialog = false },
            onError = { vm.showMessage(it) },
            onSave = { storeId, date, dir, cat, amount, note ->
                vm.saveAdjustment(null, storeId, date, dir, cat, amount, note)
            }
        )
    }

    inspectingBon?.let { bon ->
        val store = state.stores.firstOrNull { it.id == bon.storeId }
        BonDetailDialog(
            bon = bon,
            store = store,
            viewedDate = if (currentTab == 0) state.selectedDate else null,
            onDismiss = { inspectingBon = null },
            onEditFull = {
                inspectingBon = null
                editingBon = bon
                showAddBonDialog = true
            },
            onQuickUpdateStatus = { newStatus, newNote ->
                vm.updateBonDeliveryAndNote(bon.id, newStatus, newNote)
            },
            onJumpToBonDate = { targetDate ->
                vm.selectDate(targetDate)
                currentTab = 0
            },
            onOpenPhoto = {
                viewingPhotoBon = bon
            },
            onDelete = { vm.deleteBon(bon.id) }
        )
    }

    viewingPhotoBon?.let { bon ->
        val path = bon.photoPath
        if (!path.isNullOrBlank()) {
            val stName = state.stores.firstOrNull { it.id == bon.storeId }?.name ?: "Bon d'achat"
            BonPhotoZoomViewer(
                photoPath = path,
                title = "$stName • ${DateKeyUtils.formatFrShort(bon.bonDate)}",
                subtitle = buildString {
                    if (bon.reference.isNotBlank()) append("N° ${bon.reference} • ")
                    if (bon.clientName.isNotBlank()) append("${bon.clientName} • ")
                    append(DeliveryStatus.label(bon.deliveryStatus))
                },
                onDismiss = { viewingPhotoBon = null }
            )
        }
    }

    if (showStoreEditor) {
        StoreEditorDialog(
            editingStore = editingStore,
            onDismiss = {
                showStoreEditor = false
                editingStore = null
            },
            onSave = { id, name, manager, color ->
                vm.saveStore(id, name, manager, color)
            }
        )
    }
}

@Composable
private fun depotNavColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Color(0xFF1B1510),
    selectedTextColor = DepotAmber,
    indicatorColor = DepotAmber,
    unselectedIconColor = DepotTextMuted,
    unselectedTextColor = DepotTextMuted
)
