package com.casaceram.depot.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.CaisseAdjustment
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DayCaisseSummary
import com.casaceram.depot.data.DepotCaisseEngine
import com.casaceram.depot.data.DepotRepository
import com.casaceram.depot.data.DepotSettings
import com.casaceram.depot.data.PeriodCaisseReport
import com.casaceram.depot.data.ReportPeriod
import com.casaceram.depot.data.StoreInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DepotUiState(
    val stores: List<StoreInfo> = DepotCaisseEngine.DEFAULT_STORES,
    val allBons: List<BonAchat> = emptyList(),
    val allAdjustments: List<CaisseAdjustment> = emptyList(),
    val settings: DepotSettings = DepotSettings(),
    val selectedDate: String = DateKeyUtils.todayKey(),
    val selectedStoreId: String? = null, // null = Tous les magasins
    val reportPeriod: ReportPeriod = ReportPeriod.DAY,
    val reportAnchorDate: String = DateKeyUtils.todayKey(),
    val reportStoreId: String? = null,
    val daySummary: DayCaisseSummary = DepotCaisseEngine.computeDaySummary(
        dateKey = DateKeyUtils.todayKey(),
        stores = DepotCaisseEngine.DEFAULT_STORES,
        allBons = emptyList(),
        allAdjustments = emptyList()
    ),
    val periodReport: PeriodCaisseReport = DepotCaisseEngine.computePeriodReport(
        period = ReportPeriod.DAY,
        anchorDate = DateKeyUtils.todayKey(),
        stores = DepotCaisseEngine.DEFAULT_STORES,
        allBons = emptyList(),
        allAdjustments = emptyList()
    ),
    val totalIncompleteAcrossAllDays: Int = 0
)

class DepotViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DepotRepository(application.applicationContext)

    private val _selectedDate = MutableStateFlow(DateKeyUtils.todayKey())
    private val _selectedStoreId = MutableStateFlow<String?>(null)
    private val _reportPeriod = MutableStateFlow(ReportPeriod.DAY)
    private val _reportAnchorDate = MutableStateFlow(DateKeyUtils.todayKey())
    private val _reportStoreId = MutableStateFlow<String?>(null)

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeededStores()
        }
    }

    private val selectionFlow = combine(
        _selectedDate,
        _selectedStoreId,
        _reportPeriod,
        _reportAnchorDate,
        _reportStoreId
    ) { d, sId, period, anchor, rStore ->
        SelectionTuple(d, sId, period, anchor, rStore)
    }

    val uiState: StateFlow<DepotUiState> = combine(
        repo.storesFlow,
        repo.bonsFlow,
        repo.adjustmentsFlow,
        repo.settingsFlow,
        selectionFlow
    ) { stores, bons, adjustments, settings, sel ->
        val safeStores = stores.ifEmpty { DepotCaisseEngine.DEFAULT_STORES }
        val validStoreFilter = sel.storeId?.takeIf { id -> safeStores.any { it.id == id } }
        val validReportStore = sel.reportStoreId?.takeIf { id -> safeStores.any { it.id == id } }

        val daySummary = DepotCaisseEngine.computeDaySummary(
            dateKey = sel.date,
            stores = safeStores,
            allBons = bons,
            allAdjustments = adjustments,
            storeFilterId = validStoreFilter
        )
        val periodReport = DepotCaisseEngine.computePeriodReport(
            period = sel.period,
            anchorDate = sel.reportAnchor,
            stores = safeStores,
            allBons = bons,
            allAdjustments = adjustments,
            storeFilterId = validReportStore
        )
        DepotUiState(
            stores = safeStores,
            allBons = bons,
            allAdjustments = adjustments,
            settings = settings,
            selectedDate = sel.date,
            selectedStoreId = validStoreFilter,
            reportPeriod = sel.period,
            reportAnchorDate = sel.reportAnchor,
            reportStoreId = validReportStore,
            daySummary = daySummary,
            periodReport = periodReport,
            totalIncompleteAcrossAllDays = bons.count { it.isIncomplete() }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DepotUiState()
    )

    fun consumeSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    fun selectDate(dateKey: String) {
        _selectedDate.value = dateKey
    }

    fun stepSelectedDate(deltaDays: Int) {
        _selectedDate.value = DateKeyUtils.offsetDays(_selectedDate.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDate.value = DateKeyUtils.todayKey()
    }

    fun selectStoreFilter(storeId: String?) {
        _selectedStoreId.value = storeId
    }

    fun selectReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    fun selectReportAnchorDate(dateKey: String) {
        _reportAnchorDate.value = dateKey
    }

    fun stepReportPeriod(delta: Int) {
        _reportAnchorDate.value = when (_reportPeriod.value) {
            ReportPeriod.DAY -> DateKeyUtils.offsetDays(_reportAnchorDate.value, delta)
            ReportPeriod.WEEK -> DateKeyUtils.offsetDays(_reportAnchorDate.value, delta * 7)
            ReportPeriod.MONTH -> DateKeyUtils.offsetMonths(_reportAnchorDate.value, delta)
        }
    }

    fun selectReportStore(storeId: String?) {
        _reportStoreId.value = storeId
    }

    fun saveBon(
        existingId: String?,
        storeId: String,
        montant: Double,
        bonDate: String,
        pickupDate: String,
        reference: String,
        clientName: String,
        deliveryStatus: String,
        note: String,
        newPhotoUri: Uri?,
        keepExistingPhotoPath: String?,
        removeExistingPhoto: Boolean = false
    ) {
        viewModelScope.launch {
            val saved = repo.saveBon(
                existingId = existingId,
                storeId = storeId,
                montant = montant,
                bonDate = bonDate,
                pickupDate = pickupDate,
                reference = reference,
                clientName = clientName,
                deliveryStatus = deliveryStatus,
                note = note,
                newPhotoUri = newPhotoUri,
                keepExistingPhotoPath = keepExistingPhotoPath,
                removeExistingPhoto = removeExistingPhoto
            )
            if (saved != null) {
                val msg = if (saved.isDeferredPickup()) {
                    "Bon enregistré — compté le ${DateKeyUtils.formatFrShort(saved.bonDate)}, affiché en surbrillance le ${DateKeyUtils.formatFrShort(saved.pickupDate)}"
                } else {
                    "Bon d'achat archivé (${DateKeyUtils.formatFrShort(saved.bonDate)})"
                }
                _snackbar.value = msg
            }
        }
    }

    fun updateBonDeliveryAndNote(
        bonId: String,
        deliveryStatus: String,
        note: String,
        pickupDate: String? = null
    ) {
        viewModelScope.launch {
            repo.updateBonDeliveryAndNote(bonId, deliveryStatus, note, pickupDate)
            _snackbar.value = "Bon mis à jour"
        }
    }

    fun deleteBon(bonId: String) {
        viewModelScope.launch {
            repo.deleteBon(bonId)
            _snackbar.value = "Bon supprimé"
        }
    }

    fun saveAdjustment(
        existingId: String?,
        storeId: String,
        entryDate: String,
        direction: String,
        category: String,
        montant: Double,
        note: String
    ) {
        viewModelScope.launch {
            val saved = repo.saveAdjustment(existingId, storeId, entryDate, direction, category, montant, note)
            if (saved != null) {
                _snackbar.value = if (saved.isAdd) "Ajout caisse enregistré" else "Retrait / remboursement enregistré"
            }
        }
    }

    fun deleteAdjustment(id: String) {
        viewModelScope.launch {
            repo.deleteAdjustment(id)
            _snackbar.value = "Ajustement supprimé"
        }
    }

    fun saveStore(id: String?, name: String, managerName: String, colorHex: String) {
        viewModelScope.launch {
            repo.saveStore(id, name, managerName, colorHex)
            _snackbar.value = if (id == null) "Magasin ajouté : $name" else "Magasin mis à jour : $name"
        }
    }

    fun deleteStore(storeId: String) {
        viewModelScope.launch {
            val deleted = repo.deleteStore(storeId)
            _snackbar.value = if (deleted) {
                "Magasin supprimé"
            } else {
                "Impossible de supprimer un magasin contenant des bons ou écritures"
            }
        }
    }

    fun setDepotName(name: String) {
        viewModelScope.launch {
            repo.setDepotName(name)
            _snackbar.value = "Nom du dépôt enregistré"
        }
    }

    fun setPin(pin: String?) {
        viewModelScope.launch {
            repo.setPin(pin)
            if (pin.isNullOrBlank()) {
                _unlocked.value = true
                _snackbar.value = "Code PIN désactivé"
            } else {
                _unlocked.value = true
                _snackbar.value = "Code PIN activé"
            }
        }
    }

    fun verifyPin(pin: String): Boolean {
        val ok = DepotCaisseEngine.hashPin(pin) == uiState.value.settings.pinHash
        if (ok) _unlocked.value = true
        return ok
    }

    fun lockNow() {
        if (uiState.value.settings.pinEnabled) {
            _unlocked.value = false
        }
    }

    suspend fun exportBackupJson(): String = repo.buildBackupJson()

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            try {
                val (s, b, a) = repo.importBackupJson(jsonText)
                _snackbar.value = "Sauvegarde restaurée : $s magasins, $b bons, $a ajustements"
            } catch (_: Exception) {
                _snackbar.value = "Fichier de sauvegarde invalide"
            }
        }
    }

    private data class SelectionTuple(
        val date: String,
        val storeId: String?,
        val period: ReportPeriod,
        val reportAnchor: String,
        val reportStoreId: String?
    )
}
