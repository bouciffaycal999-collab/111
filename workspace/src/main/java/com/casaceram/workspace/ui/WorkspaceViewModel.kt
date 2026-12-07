package com.casaceram.workspace.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.casaceram.workspace.data.*
import com.casaceram.workspace.util.WorkspaceSystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WorkspaceTab(val label: String) {
  CAISSE("Caisse"),
  CLIENTS("Clients"),
  FOURNISSEURS("Fournisseurs"),
  LIVRER("Livrer"),
  REGLAGES("Réglages")
}

enum class CaisseSubView(val label: String) {
  JOUR("Caisse Jour"),
  ARCHIVES("Archives"),
  RAPPORTS("Rapports")
}

enum class ClientFilter(val label: String) { ALL("Tous"), CREDIT("Crédit dû"), ADVANCE("Avance"), SETTLED("Soldé") }
enum class ClientSort(val label: String) { CREDIT_DESC("Crédit ↓"), NAME_ASC("Nom A→Z"), RECENT("Récent") }

enum class SupplierFilter(val label: String) { ALL("Tous"), DEBT("En dette"), ADVANCE("Avance"), SETTLED("Soldé") }
enum class SupplierSort(val label: String) { DEBT_DESC("Dette ↓"), NAME_ASC("Nom A→Z"), RECENT("Récent") }

data class WorkspaceUiState(
  val activeTab: WorkspaceTab = WorkspaceTab.CAISSE,
  val isLocked: Boolean = false,
  val pinChecked: Boolean = false,
  val pinError: String? = null,
  val settings: WorkspaceSettings = WorkspaceSettings(),

  // Caisse
  val stores: List<StoreInfo> = emptyList(),
  val bons: List<BonAchat> = emptyList(),
  val adjustments: List<CaisseAdjustment> = emptyList(),
  val caisseSubView: CaisseSubView = CaisseSubView.JOUR,
  val selectedDateKey: String = DateKeyUtils.todayKey(),
  val selectedStoreId: String? = null, // null = Tous
  val archiveSearch: String = "",
  val archiveOnlyIncomplete: Boolean = false,
  val archiveOnlyDeferred: Boolean = false,
  val reportPeriod: ReportPeriod = ReportPeriod.DAY,

  // Clients
  val clients: List<CreditClient> = emptyList(),
  val clientMovements: List<ClientMovement> = emptyList(),
  val selectedClientId: String? = null,
  val clientSearch: String = "",
  val clientFilter: ClientFilter = ClientFilter.ALL,
  val clientSort: ClientSort = ClientSort.CREDIT_DESC,
  val pendingClientReceipt: ClientOperationSummary? = null,

  // Fournisseurs
  val suppliers: List<Supplier> = emptyList(),
  val supplierMovements: List<SupplierMovement> = emptyList(),
  val selectedSupplierId: String? = null,
  val supplierSearch: String = "",
  val supplierFilter: SupplierFilter = SupplierFilter.ALL,
  val supplierSort: SupplierSort = SupplierSort.DEBT_DESC,
  val pendingSupplierReceipt: SupplierOperationReceipt? = null,

  // Reste à Livrer (Carreaux Notes)
  val deliveryNotes: List<DeliveryNote> = emptyList(),
  val deliveryShowArchive: Boolean = false,
  val deliverySearch: String = "",

  val toastMessage: String? = null
) {
  val storesById: Map<String, StoreInfo> get() = stores.associateBy { it.id }

  val daySummary: DayCaisseSummary
    get() = CaisseEngine.buildDaySummary(selectedDateKey, selectedStoreId, bons, adjustments)

  val periodReport: PeriodCaisseReport
    get() = CaisseEngine.buildPeriodReport(reportPeriod, selectedDateKey, selectedStoreId, stores, bons, adjustments)

  val selectedClient: CreditClient?
    get() = selectedClientId?.let { id -> clients.firstOrNull { it.id == id } }

  val selectedClientLedger: List<ClientMovementWithBalance>
    get() {
      val cli = selectedClient ?: return emptyList()
      return ClientLedgerEngine.computeRunningLedger(
        cli.soldeCredit,
        clientMovements.filter { it.clientId == cli.id }
      )
    }

  val selectedSupplier: Supplier?
    get() = selectedSupplierId?.let { id -> suppliers.firstOrNull { it.id == id } }

  val selectedSupplierLedger: List<SupplierMovementWithBalance>
    get() {
      val sup = selectedSupplier ?: return emptyList()
      return SupplierLedgerEngine.computeRunningLedger(
        sup.soldeDette,
        supplierMovements.filter { it.supplierId == sup.id }
      )
    }
}

class WorkspaceViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = WorkspaceRepository(application)

  private val _ui = MutableStateFlow(WorkspaceUiState())
  val uiState: StateFlow<WorkspaceUiState> = _ui.asStateFlow()

  init {
    viewModelScope.launch {
      repo.ensureDefaultStoresSeeded()
      val pinOn = repo.isPinEnabled()
      _ui.update { it.copy(isLocked = pinOn, pinChecked = true) }
    }

    viewModelScope.launch {
      repo.storesFlow.collect { stores -> _ui.update { it.copy(stores = stores) } }
    }
    viewModelScope.launch {
      repo.bonsFlow.collect { bons -> _ui.update { it.copy(bons = bons) } }
    }
    viewModelScope.launch {
      repo.adjustmentsFlow.collect { adjs -> _ui.update { it.copy(adjustments = adjs) } }
    }
    viewModelScope.launch {
      repo.clientsFlow.collect { clients -> _ui.update { it.copy(clients = clients) } }
    }
    viewModelScope.launch {
      repo.clientMovementsFlow.collect { movs -> _ui.update { it.copy(clientMovements = movs) } }
    }
    viewModelScope.launch {
      repo.suppliersFlow.collect { sups -> _ui.update { it.copy(suppliers = sups) } }
    }
    viewModelScope.launch {
      repo.supplierMovementsFlow.collect { movs -> _ui.update { it.copy(supplierMovements = movs) } }
    }
    viewModelScope.launch {
      repo.deliveryNotesFlow.collect { notes -> _ui.update { it.copy(deliveryNotes = notes) } }
    }
    viewModelScope.launch {
      repo.settingsFlow.collect { settings -> _ui.update { it.copy(settings = settings) } }
    }
  }

  // ── Navigation & Toast ────────────────────────────────────────────────────

  fun selectTab(tab: WorkspaceTab) {
    _ui.update { it.copy(activeTab = tab) }
  }

  fun showToast(msg: String) {
    _ui.update { it.copy(toastMessage = msg) }
  }

  fun clearToast() {
    _ui.update { it.copy(toastMessage = null) }
  }

  // ── PIN Vault ─────────────────────────────────────────────────────────────

  fun unlockWithPin(pin: String) {
    viewModelScope.launch {
      if (repo.verifyPin(pin)) {
        _ui.update { it.copy(isLocked = false, pinError = null) }
      } else {
        _ui.update { it.copy(pinError = "Code PIN incorrect") }
      }
    }
  }

  fun lockNow() {
    if (_ui.value.settings.pinEnabled) {
      _ui.update { it.copy(isLocked = true, pinError = null) }
    }
  }

  fun setPin(newPin: String) {
    if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
      showToast("Le code PIN doit contenir 4 chiffres.")
      return
    }
    viewModelScope.launch {
      repo.setPin(newPin)
      showToast("Code PIN activé.")
    }
  }

  fun disablePin() {
    viewModelScope.launch {
      repo.clearPin()
      _ui.update { it.copy(isLocked = false, pinError = null) }
      showToast("Verrouillage PIN désactivé.")
    }
  }

  // ── Caisse Actions ────────────────────────────────────────────────────────

  fun setCaisseSubView(view: CaisseSubView) = _ui.update { it.copy(caisseSubView = view) }
  fun setSelectedDate(dateKey: String) = _ui.update { it.copy(selectedDateKey = dateKey.take(10)) }
  fun shiftSelectedDate(delta: Int) = _ui.update {
    it.copy(selectedDateKey = DateKeyUtils.shiftDays(it.selectedDateKey, delta))
  }
  fun setSelectedStore(storeId: String?) = _ui.update { it.copy(selectedStoreId = storeId) }
  fun setArchiveSearch(q: String) = _ui.update { it.copy(archiveSearch = q) }
  fun toggleArchiveOnlyIncomplete() = _ui.update { it.copy(archiveOnlyIncomplete = !it.archiveOnlyIncomplete) }
  fun toggleArchiveOnlyDeferred() = _ui.update { it.copy(archiveOnlyDeferred = !it.archiveOnlyDeferred) }
  fun setReportPeriod(period: ReportPeriod) = _ui.update { it.copy(reportPeriod = period) }

  fun saveStore(existingId: String?, name: String, managerOrNote: String, colorTag: String) {
    viewModelScope.launch {
      runCatching { repo.upsertStore(existingId, name, managerOrNote, colorTag) }
        .onSuccess { showToast(if (existingId == null) "Showroom « ${it.name} » ajouté." else "Showroom mis à jour.") }
        .onFailure { showToast(it.message ?: "Erreur showroom.") }
    }
  }

  fun deleteStore(storeId: String) {
    viewModelScope.launch {
      runCatching { repo.deleteStore(storeId) }
        .onSuccess {
          _ui.update { st -> if (st.selectedStoreId == storeId) st.copy(selectedStoreId = null) else st }
          showToast("Showroom supprimé.")
        }
        .onFailure { showToast(it.message ?: "Erreur de suppression.") }
    }
  }

  fun saveBonAchat(
    existingId: String?,
    storeId: String,
    amount: Double,
    bonDate: String,
    pickupDate: String,
    bonRef: String,
    clientName: String,
    deliveryStatus: String,
    note: String,
    photoPath: String
  ) {
    viewModelScope.launch {
      runCatching {
        repo.upsertBonAchat(
          existingId, storeId, amount, bonDate, pickupDate, bonRef, clientName, deliveryStatus, note, photoPath
        )
      }.onSuccess {
        val msg = if (existingId == null) {
          if (it.isDeferredPickup) "Bon enregistré sur ${DateKeyUtils.formatFrenchShort(it.bonDate)} (retrait ${DateKeyUtils.formatFrenchShort(it.pickupDate)})."
          else "Bon d'achat enregistré (${formatDa(it.amount)})."
        } else {
          "Bon d'achat mis à jour."
        }
        showToast(msg)
      }.onFailure { showToast(it.message ?: "Erreur d'enregistrement.") }
    }
  }

  fun markBonComplete(bonId: String) {
    viewModelScope.launch {
      repo.markBonDeliveredComplete(bonId, DateKeyUtils.todayKey())
      showToast("Bon marqué livré complet ✓")
    }
  }

  fun deleteBon(bonId: String) {
    viewModelScope.launch {
      repo.deleteBonAchat(bonId)
      showToast("Bon d'achat supprimé.")
    }
  }

  fun addAdjustment(storeId: String, dateKey: String, direction: String, amount: Double, reason: String, note: String) {
    viewModelScope.launch {
      runCatching { repo.addCaisseAdjustment(storeId, dateKey, direction, amount, reason, note) }
        .onSuccess {
          val sign = if (direction == AdjustmentDirection.ADD) "+" else "-"
          showToast("Ajustement enregistré ($sign${formatDa(amount)}).")
        }
        .onFailure { showToast(it.message ?: "Erreur d'ajustement.") }
    }
  }

  fun deleteAdjustment(adjId: String) {
    viewModelScope.launch {
      repo.deleteCaisseAdjustment(adjId)
      showToast("Ajustement supprimé.")
    }
  }

  // ── Clients Actions ───────────────────────────────────────────────────────

  fun selectClient(clientId: String?) = _ui.update { it.copy(selectedClientId = clientId) }
  fun setClientSearch(q: String) = _ui.update { it.copy(clientSearch = q) }
  fun setClientFilter(f: ClientFilter) = _ui.update { it.copy(clientFilter = f) }
  fun setClientSort(s: ClientSort) = _ui.update { it.copy(clientSort = s) }
  fun dismissClientReceipt() = _ui.update { it.copy(pendingClientReceipt = null) }

  fun saveClient(
    existingId: String?,
    nom: String,
    chantier: String,
    phone1: String,
    label1: String,
    phone2: String,
    label2: String,
    phone3: String,
    label3: String,
    adresse: String,
    notes: String,
    initialSolde: Double?
  ) {
    viewModelScope.launch {
      runCatching {
        repo.upsertClient(existingId, nom, chantier, phone1, label1, phone2, label2, phone3, label3, adresse, notes, initialSolde)
      }.onSuccess {
        showToast(if (existingId == null) "Client « ${it.nom} » créé." else "Fiche client mise à jour.")
      }.onFailure { showToast(it.message ?: "Erreur client.") }
    }
  }

  fun deleteClient(clientId: String) {
    viewModelScope.launch {
      repo.deleteClient(clientId)
      _ui.update { it.copy(selectedClientId = if (it.selectedClientId == clientId) null else it.selectedClientId) }
      showToast("Client supprimé.")
    }
  }

  fun recordClientOperation(
    clientId: String,
    type: String,
    amount: Double,
    paidNow: Double,
    bonRef: String,
    note: String,
    photoPath: String
  ) {
    viewModelScope.launch {
      runCatching {
        repo.recordClientMovement(clientId, type, amount, paidNow, bonRef, note, photoPath)
      }.onSuccess { summary ->
        _ui.update { it.copy(pendingClientReceipt = summary) }
      }.onFailure { showToast(it.message ?: "Erreur opération client.") }
    }
  }

  fun deleteClientMovement(movementId: String) {
    viewModelScope.launch {
      repo.deleteClientMovement(movementId)
      showToast("Mouvement supprimé et solde recalculé.")
    }
  }

  // ── Fournisseurs Actions ──────────────────────────────────────────────────

  fun selectSupplier(supplierId: String?) = _ui.update { it.copy(selectedSupplierId = supplierId) }
  fun setSupplierSearch(q: String) = _ui.update { it.copy(supplierSearch = q) }
  fun setSupplierFilter(f: SupplierFilter) = _ui.update { it.copy(supplierFilter = f) }
  fun setSupplierSort(s: SupplierSort) = _ui.update { it.copy(supplierSort = s) }
  fun dismissSupplierReceipt() = _ui.update { it.copy(pendingSupplierReceipt = null) }

  fun saveSupplier(
    existingId: String?,
    nom: String,
    usine: String,
    phone1: String,
    label1: String,
    phone2: String,
    label2: String,
    phone3: String,
    label3: String,
    adresse: String,
    notes: String,
    initialDette: Double?
  ) {
    viewModelScope.launch {
      runCatching {
        repo.upsertSupplier(existingId, nom, usine, phone1, label1, phone2, label2, phone3, label3, adresse, notes, initialDette)
      }.onSuccess {
        showToast(if (existingId == null) "Fournisseur « ${it.nom} » créé." else "Fiche fournisseur mise à jour.")
      }.onFailure { showToast(it.message ?: "Erreur fournisseur.") }
    }
  }

  fun deleteSupplier(supplierId: String) {
    viewModelScope.launch {
      repo.deleteSupplier(supplierId)
      _ui.update { it.copy(selectedSupplierId = if (it.selectedSupplierId == supplierId) null else it.selectedSupplierId) }
      showToast("Fournisseur supprimé.")
    }
  }

  fun recordSupplierOperation(
    supplierId: String,
    type: String,
    amount: Double,
    paidNow: Double,
    reference: String,
    note: String,
    photoPath: String
  ) {
    viewModelScope.launch {
      runCatching {
        repo.recordSupplierMovement(supplierId, type, amount, paidNow, reference, note, photoPath)
      }.onSuccess { receipt ->
        _ui.update { it.copy(pendingSupplierReceipt = receipt) }
      }.onFailure { showToast(it.message ?: "Erreur opération fournisseur.") }
    }
  }

  fun deleteSupplierMovement(movementId: String) {
    viewModelScope.launch {
      repo.deleteSupplierMovement(movementId)
      showToast("Mouvement supprimé et solde recalculé.")
    }
  }

  // ── Reste à Livrer (Carreaux Notes) Actions ───────────────────────────────

  fun setDeliveryShowArchive(showArchive: Boolean) = _ui.update { it.copy(deliveryShowArchive = showArchive) }
  fun setDeliverySearch(q: String) = _ui.update { it.copy(deliverySearch = q) }

  fun saveDeliveryNote(
    existingId: String?,
    clientName: String,
    phone: String,
    address: String,
    remainingItems: String,
    note: String
  ) {
    viewModelScope.launch {
      runCatching {
        repo.upsertDeliveryNote(existingId, clientName, phone, address, remainingItems, note)
      }.onSuccess {
        showToast(if (existingId == null) "Carreau ajouté pour ${it.clientName}." else "Carreau mis à jour.")
      }.onFailure { showToast(it.message ?: "Erreur d'enregistrement.") }
    }
  }

  fun setDeliveryNoteSettled(noteId: String, delivered: Boolean) {
    viewModelScope.launch {
      repo.setDeliveryNoteSettled(noteId, delivered)
      showToast(if (delivered) "Réglé et déplacé vers les archives ✓" else "Remis dans « À livrer ».")
    }
  }

  fun deleteDeliveryNote(noteId: String) {
    viewModelScope.launch {
      repo.deleteDeliveryNote(noteId)
      showToast("Note supprimée.")
    }
  }

  // ── Settings & Backup ─────────────────────────────────────────────────────

  fun saveSettings(
    companyName: String,
    companyPhone: String,
    companyAddress: String,
    ownerWhatsAppPhone: String,
    paperFormat: ReceiptPaperFormat
  ) {
    viewModelScope.launch {
      repo.saveSettings(companyName, companyPhone, companyAddress, ownerWhatsAppPhone, paperFormat)
      showToast("Paramètres enregistrés.")
    }
  }

  fun exportBackup() {
    viewModelScope.launch {
      runCatching {
        val (json, stats) = repo.exportUnifiedBackupJson()
        val (file, _) = withContext(Dispatchers.IO) {
          WorkspaceSystemActions.saveAndShareBackupJson(getApplication(), json)
        }
        file to stats
      }.onSuccess { (file, stats) ->
        showToast(
          "Sauvegarde exportée (${file.name}) : ${stats.bonsCount} bons, ${stats.clientsCount} clients, ${stats.suppliersCount} fournisseurs, ${stats.deliveryNotesCount} notes."
        )
      }.onFailure {
        showToast("Erreur export sauvegarde : ${it.message}")
      }
    }
  }

  fun importBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        val raw = withContext(Dispatchers.IO) {
          getApplication<Application>().contentResolver.openInputStream(uri)
            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("Impossible de lire le fichier.")
        }
        repo.importBackupJson(raw)
      }.onSuccess { stats ->
        showToast(
          "Import réussi : ${stats.bonsCount} bons, ${stats.clientsCount} clients, ${stats.suppliersCount} fournisseurs, ${stats.deliveryNotesCount} notes."
        )
      }.onFailure {
        showToast("Fichier JSON invalide : ${it.message}")
      }
    }
  }
}
