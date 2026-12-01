// Casaceram POS
package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppSettings
import com.example.data.model.CaisseMovement
import com.example.data.model.CartItem
import com.example.data.model.CatalogIndex
import com.example.data.model.Customer
import com.example.data.model.CustomerMovement
import com.example.data.model.DailyCaisseCount
import com.example.data.model.DepotNotification
import com.example.data.model.EffectivePermissions
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.FreeLineItem
import com.example.data.model.HeldCart
import com.example.data.model.InventoryAuditSummary
import com.example.data.model.Invoice
import com.example.data.model.InvoiceClient
import com.example.data.model.PosSeeds
import com.example.data.model.RolePolicy
import com.example.data.model.StaffUser
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierArrivalLine
import com.example.data.model.SupplierMovement
import com.example.data.model.SupplierOperationReceipt
import com.example.data.model.TileCalculatorMath
import com.example.data.model.TileProduct
import com.example.data.model.VersementReceipt
import com.example.data.model.buildCatalogIndex
import com.example.data.model.computeTopFavoriteProducts
import com.example.data.model.formatDa
import com.example.data.model.isPriceBelowFloor
import com.example.data.model.resolveFloorUnitPrice
import com.example.data.remote.CloudSyncUiState
import com.example.data.repository.PosRepository
import com.example.util.ClosingMergeResult
import com.example.util.DailyArchivePdfManager
import com.example.util.DailyClosingReportEngine
import com.example.util.FullBackupEngine
import com.example.util.LanSyncEndpointInfo
import com.example.util.LocalLanSyncServer
import com.example.util.SaleSystemNotifier
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

data class LanSyncUiState(
    val isRunning: Boolean = false,
    val port: Int = LocalLanSyncServer.DEFAULT_PORT,
    val pairingCode: String = "",
    val endpoints: List<LanSyncEndpointInfo> = emptyList(),
    val lastPeerSyncText: String? = null,
    val errorMessage: String? = null
)

data class CalculatorTarget(
    val product: TileProduct? = null,
    val editingCartItem: CartItem? = null,
    val isOneTimeProduct: Boolean = false
)

data class PosUiState(
    val isLoading: Boolean = true,
    val products: List<TileProduct> = emptyList(),
    val catalogIndex: CatalogIndex = CatalogIndex.EMPTY,
    val invoices: List<Invoice> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val supplierMovements: List<SupplierMovement> = emptyList(),
    val caisseMovements: List<CaisseMovement> = emptyList(),
    val dailyCaisseCounts: List<DailyCaisseCount> = emptyList(),
    val users: List<StaffUser> = emptyList(),
    val rolePolicies: List<RolePolicy> = PosSeeds.DEFAULT_ROLE_POLICIES,
    val notifications: List<DepotNotification> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    val freeLines: List<FreeLineItem> = emptyList(),
    val heldCarts: List<HeldCart> = emptyList(),
    val lastVersementReceipt: VersementReceipt? = null,
    val lastSupplierReceipt: SupplierOperationReceipt? = null,
    val storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    val settings: AppSettings = PosSeeds.DEFAULT_SETTINGS,
    val currentUser: StaffUser? = null,
    val isLocked: Boolean = false,
    val pinError: String? = null,
    val activeTab: String = "pos",
    val calculatorTarget: CalculatorTarget? = null,
    val previewInvoice: Invoice? = null,
    val showNotificationsSheet: Boolean = false,
    val editingInvoice: Invoice? = null,
    val statusMessage: String? = null,
    val firebaseUserEmail: String? = null,
    val isCloudSynced: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isNetworkAvailable: Boolean = true,
    val pendingCloudWrites: Int = 0,
    val cloudSyncError: String? = null,
    val autoEmailPdf: Boolean = false,
    val autoWhatsappPhoto: Boolean = true,
    val depotWatchEnabled: Boolean = false,
    val isPreviewSellerModified: Boolean = false,
    val importedCategoryMap: Map<String, String> = emptyMap(),
    val returnDeductionDa: Double = 0.0,
    val totalInvoiceCount: Int = 0,
    val invoiceSqlSearchResults: List<Invoice>? = null,
    val topFavoriteProducts: List<TileProduct> = emptyList(),
    val lastBackupTimestampMs: Long = 0L,
    val factoryDimPackaging: Map<String, FactoryDimPackaging> = emptyMap(),
    val zeroStockIds: Set<String> = emptySet(),
    val customerMovements: List<CustomerMovement> = emptyList()
) {
    val isBackupOverdue: Boolean
        get() = totalInvoiceCount > 0 && (
            lastBackupTimestampMs <= 0L ||
                (System.currentTimeMillis() - lastBackupTimestampMs) > 3L * 24 * 3600 * 1000L
        )
    val effectivePermissions: EffectivePermissions
        get() = PosSeeds.resolveEffectivePermissions(currentUser, rolePolicies)
    val unreadNotificationsCount: Int get() = notifications.count { !it.read }
    val cartTotalBrut: Double
        get() = cart.sumOf { it.sousTotal } + freeLines.sumOf { it.sousTotal }
    val cartTotalM2: Double
        get() = cart.sumOf { it.m2Total }
    val cartTotalCartons: Int
        get() = cart.sumOf { it.cartons }
    val caisseSolde: Double
        get() = caisseMovements.sumOf { if (it.type == "entree") it.montant else -it.montant }
}

private data class LocalNavState(
    val isReady: Boolean = false,
    val isLocked: Boolean = false,
    val pinError: String? = null,
    val activeTab: String = "pos",
    val calculatorTarget: CalculatorTarget? = null,
    val previewInvoice: Invoice? = null,
    val showNotificationsSheet: Boolean = false,
    val editingInvoice: Invoice? = null,
    val statusMessage: String? = null,
    val isCloudSynced: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val pendingCloudWrites: Int = 0,
    val cloudSyncError: String? = null,
    val depotWatchEnabled: Boolean = false,
    val activeUserIdOverride: String? = null,
    val isPreviewSellerModified: Boolean = false,
    val lastVersementReceipt: VersementReceipt? = null,
    val lastSupplierReceipt: SupplierOperationReceipt? = null,
    val returnDeductionDa: Double = 0.0,
    val invoiceSqlSearchResults: List<Invoice>? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PosViewModel(
    private val repository: PosRepository,
    private val isNetworkConnectedFlow: Flow<Boolean> = flowOf(true),
    private val appContext: Context? = null
) : ViewModel() {

    private val navState = MutableStateFlow(LocalNavState())
    private val networkOnlineState = MutableStateFlow(true)
    private val invoiceLimitFlow = MutableStateFlow(120)
    private val cartMutex = Mutex()
    private var invoiceSearchJob: Job? = null

    private val _lanSyncState = MutableStateFlow(LanSyncUiState())
    val lanSyncState: StateFlow<LanSyncUiState> = _lanSyncState.asStateFlow()

    data class PosToast(
        val id: Long,
        val text: String,
        val durationMs: Long,
        val isError: Boolean
    )

    private val _toastEvent = MutableStateFlow<PosToast?>(null)
    val toastEvent: StateFlow<PosToast?> = _toastEvent.asStateFlow()

    val cloudSyncState: StateFlow<CloudSyncUiState> = repository.cloudSync.state

    fun startCloudSync(user: FirebaseUser) {
        repository.cloudSync.startForUser(user)
    }

    fun stopCloudSync() {
        repository.cloudSync.stop()
    }

    private val lanSyncServer = LocalLanSyncServer(
        repository = repository,
        onPeerSynced = { summary ->
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
            val prodChanges = summary.updatedProducts + summary.addedProducts + summary.deletedProducts
            val custChanges = summary.addedCustomers + summary.updatedCustomers
            val detail = if (summary.totalChanges > 0) {
                "PC synchronisé à $timeStr ($prodChanges art., $custChanges cli., ${summary.addedInvoices} fact.)"
            } else {
                "PC connecté & à jour à $timeStr"
            }
            _lanSyncState.update { it.copy(lastPeerSyncText = detail, errorMessage = null) }
        },
        onError = { msg ->
            _lanSyncState.update { it.copy(isRunning = false, errorMessage = msg) }
        },
        context = appContext
    )

    init {
        viewModelScope.launch {
            isNetworkConnectedFlow.distinctUntilChanged().collect { online ->
                networkOnlineState.value = online
            }
        }
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.setCurrentUserId("u_kader")
            val code = repository.getOrCreateLanPairingCode()
            val started = lanSyncServer.start()
            val eps = LocalLanSyncServer.getDeviceLanEndpoints(lanSyncServer.port)
            _lanSyncState.update {
                it.copy(
                    isRunning = started,
                    pairingCode = code,
                    endpoints = eps
                )
            }
            navState.update {
                it.copy(
                    isReady = true,
                    isLocked = false,
                    activeTab = "pos",
                    activeUserIdOverride = "u_kader"
                )
            }
        }
    }

    fun setLanSyncEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (enabled) {
                val code = repository.getOrCreateLanPairingCode()
                val ok = lanSyncServer.start()
                val eps = LocalLanSyncServer.getDeviceLanEndpoints(lanSyncServer.port)
                _lanSyncState.update {
                    it.copy(
                        isRunning = ok,
                        pairingCode = code,
                        endpoints = eps,
                        errorMessage = if (ok) null else it.errorMessage
                    )
                }
            } else {
                lanSyncServer.stop()
                _lanSyncState.update { it.copy(isRunning = false, errorMessage = null) }
            }
        }
    }

    fun refreshLanSyncEndpoints() {
        viewModelScope.launch(Dispatchers.IO) {
            val eps = LocalLanSyncServer.getDeviceLanEndpoints(lanSyncServer.port)
            _lanSyncState.update { it.copy(endpoints = eps) }
        }
    }

    fun regenerateLanPairingCode() {
        viewModelScope.launch(Dispatchers.IO) {
            val newCode = repository.regenerateLanPairingCode()
            _lanSyncState.update { it.copy(pairingCode = newCode) }
        }
    }

    override fun onCleared() {
        lanSyncServer.stop()
        repository.cloudSync.stop()
        super.onCleared()
    }

    fun loadMoreInvoices() {
        invoiceLimitFlow.update { (it + 100).coerceAtMost(5000) }
    }

    fun searchInvoicesSql(query: String) {
        invoiceSearchJob?.cancel()
        val clean = query.trim()
        if (clean.isBlank()) {
            navState.update { it.copy(invoiceSqlSearchResults = null) }
            return
        }
        invoiceSearchJob = viewModelScope.launch {
            val hits = repository.searchInvoicesSql(clean, limit = 250)
            navState.update { it.copy(invoiceSqlSearchResults = hits) }
        }
    }

    fun recordBackupDone() {
        viewModelScope.launch {
            repository.recordBackupTimestamp()
        }
    }

    suspend fun buildFullBackupFile(context: Context): File {
        val payload = repository.buildFullBackupPayload()
        val file = FullBackupEngine.writeBackupFile(context, payload)
        repository.recordBackupTimestamp()
        return file
    }

    private val indexedProductsFlow = repository.productsFlow
        .map { products ->
            val deduped = com.example.data.model.deduplicateCatalogProducts(products)
            deduped to buildCatalogIndex(deduped)
        }
        .flowOn(Dispatchers.Default)

    private val paginatedInvoicesFlow = invoiceLimitFlow
        .flatMapLatest { limit -> repository.observeRecentInvoices(limit) }
        .map { it.distinctBy { inv -> inv.id } }

    private val coreDataFlow = combine(
        indexedProductsFlow,
        paginatedInvoicesFlow,
        repository.customersFlow.map { it.distinctBy { c -> c.id } },
        repository.suppliersFlow.map { it.distinctBy { s -> s.id } },
        repository.supplierMovementsFlow.map { it.distinctBy { sm -> sm.id } }
    ) { (products, catalogIndex), invoices, customers, suppliers, supMoves ->
        val favorites = computeTopFavoriteProducts(products, invoices, limit = 12)
        CoreBundle(products, catalogIndex, invoices, customers, suppliers, supMoves, favorites)
    }.flowOn(Dispatchers.Default)

    private val opsDataFlow = combine(
        repository.caisseFlow,
        repository.dailyCaisseCountsFlow,
        repository.usersFlow,
        repository.notificationsFlow,
        repository.currentUserIdFlow
    ) { caisse, dailyCounts, users, notifications, currentUserId ->
        OpsBundle(caisse, dailyCounts, users, notifications, currentUserId)
    }

    private val autoDispatchFlagsFlow = combine(
        repository.autoEmailPdfFlow,
        repository.autoWhatsappPhotoFlow,
        repository.invoicesCountFlow,
        repository.lastBackupTimestampFlow,
        repository.factoryDimPackagingFlow
    ) { autoEmailPdf, autoWhatsappPhoto, totalInvoices, lastBackupTs, factoryDimPackaging ->
        MetaFlagsBundle(autoEmailPdf, autoWhatsappPhoto, totalInvoices, lastBackupTs, factoryDimPackaging)
    }

    private val sessionDataFlow = combine(
        repository.cartFlow,
        repository.freeLinesFlow,
        repository.storeInfoFlow,
        repository.settingsFlow,
        autoDispatchFlagsFlow
    ) { cart, freeLines, storeInfo, settings, meta ->
        SessionBundle(
            cart,
            freeLines,
            storeInfo,
            settings,
            meta.autoEmailPdf,
            meta.autoWhatsappPhoto,
            meta.totalInvoices,
            meta.lastBackupTs,
            meta.factoryDimPackaging
        )
    }

    private val auxFlagsFlow = combine(
        repository.importedCategoryMapFlow,
        repository.zeroStockIdsFlow,
        repository.customerMovementsFlow
    ) { importedCategoryMap, zeroStockIds, customerMovements ->
        Triple(importedCategoryMap, zeroStockIds, customerMovements)
    }

    private val statusAndNavFlow = combine(
        repository.rolePoliciesFlow,
        navState,
        networkOnlineState,
        auxFlagsFlow,
        repository.heldCartsFlow
    ) { rolePolicies, nav, isNetworkAvailable, (importedCategoryMap, zeroStockIds, customerMovements), heldCarts ->
        StatusNavBundle(rolePolicies, nav, isNetworkAvailable, importedCategoryMap, heldCarts, zeroStockIds, customerMovements)
    }

    val uiState: StateFlow<PosUiState> = combine(
        coreDataFlow,
        opsDataFlow,
        sessionDataFlow,
        statusAndNavFlow,
        repository.cloudSync.state
    ) { core, ops, session, statusBundle, cloudState ->
        val rolePolicies = statusBundle.rolePolicies
        val nav = statusBundle.nav
        val isNetworkAvailable = statusBundle.isNetworkAvailable
        val importedCategoryMap = statusBundle.importedCategoryMap
        val resolvedPolicies = rolePolicies.ifEmpty { PosSeeds.DEFAULT_ROLE_POLICIES }
        val effectiveUserId = nav.activeUserIdOverride ?: ops.currentUserId ?: "u_kader"
        val matchedUser = ops.users.find { it.id == "u_kader" && it.active }
            ?: ops.users.find { it.id == effectiveUserId && it.active }
            ?: PosSeeds.DEFAULT_USERS.first { it.id == "u_kader" }
        val resolvedPerms = PosSeeds.resolveEffectivePermissions(matchedUser, resolvedPolicies)
        val resolvedTab = if (matchedUser != null && !resolvedPerms.allowedTabs.contains(nav.activeTab)) {
            resolvedPerms.allowedTabs.firstOrNull() ?: "pos"
        } else {
            nav.activeTab
        }
        val liveCalcTarget = nav.calculatorTarget?.let { target ->
            val targetProd = target.product
            if (targetProd != null && !target.isOneTimeProduct) {
                val refreshed = core.products.find { it.id == targetProd.id }
                if (refreshed != null && refreshed != targetProd) target.copy(product = refreshed) else target
            } else target
        }
        PosUiState(
            isLoading = !nav.isReady,
            products = core.products,
            catalogIndex = core.catalogIndex,
            invoices = core.invoices,
            customers = core.customers,
            suppliers = core.suppliers,
            supplierMovements = core.supMoves,
            caisseMovements = ops.caisse,
            dailyCaisseCounts = ops.dailyCounts,
            users = ops.users,
            rolePolicies = resolvedPolicies,
            notifications = ops.notifications,
            cart = session.cart,
            freeLines = session.freeLines,
            heldCarts = statusBundle.heldCarts,
            lastVersementReceipt = nav.lastVersementReceipt,
            lastSupplierReceipt = nav.lastSupplierReceipt,
            storeInfo = session.storeInfo,
            settings = session.settings,
            currentUser = matchedUser,
            isLocked = nav.isLocked,
            pinError = nav.pinError,
            activeTab = resolvedTab,
            calculatorTarget = liveCalcTarget,
            previewInvoice = nav.previewInvoice,
            showNotificationsSheet = nav.showNotificationsSheet,
            editingInvoice = nav.editingInvoice,
            statusMessage = nav.statusMessage,
            firebaseUserEmail = cloudState.userEmail,
            isCloudSynced = cloudState.isConnected,
            isSyncingCloud = cloudState.isSyncing,
            isNetworkAvailable = isNetworkAvailable,
            pendingCloudWrites = 0,
            cloudSyncError = cloudState.errorMessage,
            autoEmailPdf = false,
            autoWhatsappPhoto = session.autoWhatsappPhoto,
            depotWatchEnabled = false,
            isPreviewSellerModified = nav.isPreviewSellerModified,
            importedCategoryMap = importedCategoryMap,
            returnDeductionDa = nav.returnDeductionDa,
            totalInvoiceCount = maxOf(session.totalInvoices, core.invoices.size),
            invoiceSqlSearchResults = nav.invoiceSqlSearchResults,
            topFavoriteProducts = core.favorites,
            lastBackupTimestampMs = session.lastBackupTs,
            factoryDimPackaging = session.factoryDimPackaging,
            zeroStockIds = statusBundle.zeroStockIds,
            customerMovements = statusBundle.customerMovements
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PosUiState(isLocked = false)
        )

    fun attemptUnlock(user: StaffUser, enteredPin: String) {
        val state = uiState.value
        val canonicalUser = state.users.find { it.id == user.id && it.active } ?: user
        val cleanEnteredPin = enteredPin.trim()
        val expectedPin = canonicalUser.pin.trim()
        val noPinRequired = canonicalUser.role != "admin" || expectedPin.isBlank()
        if (noPinRequired || cleanEnteredPin == expectedPin) {
            val perms = PosSeeds.resolveEffectivePermissions(canonicalUser, state.rolePolicies)
            val firstTab = if (perms.allowedTabs.contains("pos")) "pos" else perms.allowedTabs.firstOrNull() ?: "pos"
            navState.update {
                it.copy(
                    isLocked = false,
                    pinError = null,
                    activeTab = firstTab,
                    activeUserIdOverride = canonicalUser.id
                )
            }
            viewModelScope.launch {
                repository.setCurrentUserId(canonicalUser.id)
            }
        } else {
            navState.update { it.copy(pinError = "Code PIN incorrect pour ${canonicalUser.name}") }
        }
    }

    fun switchToSellerMode() {
        // Single admin mode active until seller rules are configured
        showMessage("Mode Administrateur (Accès complet)")
    }

    fun changeAdminPin(newPin: String): Boolean {
        val clean = newPin.filter { it.isDigit() }
        if (uiState.value.currentUser?.role != "admin") {
            showMessage("Seul l'Administrateur peut modifier ce code PIN")
            return false
        }
        if (clean.length != 4) {
            showMessage("Le code PIN doit contenir exactement 4 chiffres")
            return false
        }
        viewModelScope.launch {
            val liveAdmin = repository.getUsersSnapshot()
                .find { it.id == "u_kader" || it.role == "admin" }
                ?: PosSeeds.DEFAULT_USERS.first { it.role == "admin" }
            repository.upsertUser(liveAdmin.copy(pin = clean))
            showMessage("Nouveau code PIN Administrateur ($clean) enregistré")
        }
        return true
    }

    fun lockSession() {
        // No PIN lock required in single-admin mode
        navState.value = navState.value.copy(isLocked = false, pinError = null)
    }

    fun clearPinError() {
        if (navState.value.pinError != null) {
            navState.value = navState.value.copy(pinError = null)
        }
    }

    fun selectTab(tab: String) {
        val perms = uiState.value.effectivePermissions
        if (tab !in perms.allowedTabs) {
            showMessage("Accès non autorisé à ce module")
            return
        }
        navState.value = navState.value.copy(activeTab = tab)
    }

    fun openStandaloneCalculator() {
        navState.value = navState.value.copy(calculatorTarget = CalculatorTarget())
    }

    fun openOneTimeProductCalculator() {
        navState.value = navState.value.copy(
            calculatorTarget = CalculatorTarget(isOneTimeProduct = true)
        )
    }

    fun openProductCalculator(product: TileProduct) {
        navState.value = navState.value.copy(calculatorTarget = CalculatorTarget(product = product))
    }

    fun openCartItemCalculator(item: CartItem) {
        val isOneTime = item.productId.startsWith("onetime_")
        val product = uiState.value.products.find { it.id == item.productId } ?: TileProduct(
            id = item.productId,
            name = item.name,
            usine = item.usine,
            dimension = item.dimension,
            m2Carton = item.m2Carton,
            pcs = item.pcs,
            prix = item.prixUnitaire,
            prixAchat = item.prixAchat,
            stock = 0,
            color = item.color,
            colorName = item.colorName,
            image = item.image,
            pricingUnit = item.pricingUnit,
            prixPiece = item.prixPiece
        )
        navState.value = navState.value.copy(
            calculatorTarget = CalculatorTarget(
                product = product,
                editingCartItem = item,
                isOneTimeProduct = isOneTime
            )
        )
    }

    fun closeCalculator() {
        navState.value = navState.value.copy(calculatorTarget = null)
    }

    fun openInvoicePreview(invoice: Invoice) {
        navState.value = navState.value.copy(
            previewInvoice = invoice,
            isPreviewSellerModified = false
        )
    }

    fun closeInvoicePreview() {
        navState.value = navState.value.copy(
            previewInvoice = null,
            isPreviewSellerModified = false
        )
    }

    fun markInvoiceWhatsappSent(invoiceId: String) {
        viewModelScope.launch {
            repository.markInvoiceWhatsappSent(invoiceId)
            navState.value.previewInvoice?.let { current ->
                if (current.id == invoiceId && !current.whatsappSentBeforePrint) {
                    navState.value = navState.value.copy(
                        previewInvoice = current.copy(whatsappSentBeforePrint = true)
                    )
                }
            }
        }
    }

    fun setInvoiceHidePrices(invoiceId: String, hide: Boolean) {
        if (!uiState.value.effectivePermissions.canHideInvoicePrices) {
            showMessage("Option masquage prix réservée à l'Admin")
            return
        }
        viewModelScope.launch {
            repository.updateInvoiceHidePrices(invoiceId, hide)
            navState.value.previewInvoice?.let { current ->
                if (current.id == invoiceId && current.hidePrices != hide) {
                    navState.value = navState.value.copy(
                        previewInvoice = current.copy(hidePrices = hide)
                    )
                }
            }
        }
    }

    fun setInvoiceHideDetails(invoiceId: String, hide: Boolean) {
        if (!uiState.value.effectivePermissions.canHideInvoicePrices) {
            showMessage("Mode simplifié réservé à l'Admin")
            return
        }
        viewModelScope.launch {
            repository.updateInvoiceHideDetails(invoiceId, hide)
            navState.value.previewInvoice?.let { current ->
                if (current.id == invoiceId && current.hideDetails != hide) {
                    navState.value = navState.value.copy(
                        previewInvoice = current.copy(hideDetails = hide)
                    )
                }
            }
        }
    }

    fun openNotificationsSheet() {
        navState.value = navState.value.copy(showNotificationsSheet = true)
    }

    fun openInvoiceById(invoiceId: String) {
        if (invoiceId.isBlank()) {
            openNotificationsSheet()
            return
        }
        val match = uiState.value.invoices.find { it.id == invoiceId }
        if (match != null) {
            navState.update {
                it.copy(
                    showNotificationsSheet = false,
                    previewInvoice = match
                )
            }
        } else {
            navState.update { it.copy(showNotificationsSheet = true) }
        }
    }

    fun setDepotWatchEnabled(enabled: Boolean) {
        val ctx = appContext
        if (ctx != null) {
            SaleSystemNotifier.setDepotWatchEnabled(ctx, enabled)
        }
        navState.update {
            it.copy(
                depotWatchEnabled = enabled,
                statusMessage = if (enabled) {
                    "Alertes locales activées"
                } else {
                    "Alertes locales désactivées"
                }
            )
        }
    }

    fun sendTestSystemNotification() {
        val ctx = appContext
        if (ctx == null) {
            showMessage("Contexte Android indisponible pour le test notification.")
            return
        }
        val sent = SaleSystemNotifier.sendTestAdminNotification(ctx)
        if (sent) {
            showMessage("Notification test envoyée dans la barre Android")
        } else {
            showMessage("Autorisez les notifications Android dans Réglages pour recevoir les alertes hors-app.")
        }
    }

    fun closeNotificationsSheet() {
        navState.value = navState.value.copy(showNotificationsSheet = false)
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun clearStatusMessage() {
        if (navState.value.statusMessage != null) {
            navState.value = navState.value.copy(statusMessage = null)
        }
    }

    fun clearToast(toastId: Long? = null) {
        if (toastId == null || _toastEvent.value?.id == toastId) {
            _toastEvent.value = null
        }
    }

    fun showMessage(msg: String, durationMs: Long? = null) {
        val clean = msg.trim()
        if (clean.isBlank()) return
        val lower = clean.lowercase()
        val isError = lower.startsWith("erreur") ||
            lower.contains("impossible") ||
            lower.contains("invalide") ||
            lower.contains("non autorisé") ||
            lower.contains("incorrect")
        val isFastCart = lower.contains("ajouté au panier") ||
            lower.contains("panier (") ||
            lower.contains("+1 crt") ||
            lower.contains("+1 pc") ||
            clean.startsWith("🛒")
        val resolvedMs = durationMs ?: when {
            isError -> 3000L
            isFastCart -> 800L
            else -> 1600L
        }
        _toastEvent.value = PosToast(
            id = System.nanoTime(),
            text = clean,
            durationMs = resolvedMs,
            isError = isError
        )
    }

    // Cart Operations
    fun addGuidedCartProduct(
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        prixPiece: Double = 0.0
    ) {
        confirmCalculatorToCart(
            product = product,
            cartons = cartons,
            pieces = pieces,
            m2Total = m2Total,
            prixPerM2 = prixPerM2,
            bain = "",
            calibre = "",
            editingItemId = null,
            prixPiece = prixPiece
        )
    }

    fun addSurfacePackToCart(
        items: List<CartItem>,
        packSummary: String
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            cartMutex.withLock {
                val currentCart = repository.getCartSnapshot().toMutableList()
                items.forEach { item ->
                    currentCart.add(item.copy(id = "line_${UUID.randomUUID().toString().take(8)}"))
                }
                repository.saveCart(currentCart)
            }
            navState.update {
                it.copy(
                    activeTab = "pos",
                    statusMessage = packSummary
                )
            }
        }
    }

    /**
     * Atomically adds paired Faience Clair + Foncé cartons (and optional matching motifs) to the cart in one tap.
     */
    fun addDuoToneCartItems(
        primaryProduct: TileProduct,
        primaryCartons: Int,
        primaryLoosePieces: Int,
        companionProduct: TileProduct,
        companionCartons: Int,
        prixPerM2: Double,
        prixPiece: Double,
        extraMotifs: List<Pair<TileProduct, Int>> = emptyList()
    ) {
        viewModelScope.launch {
            cartMutex.withLock {
                val currentCart = repository.getCartSnapshot().toMutableList()

                fun appendTileLine(prod: TileProduct, cartons: Int, loosePcs: Int, unitPrixM2: Double) {
                    if (cartons <= 0 && loosePcs <= 0) return
                    val m2Ctn = prod.m2Carton.coerceAtLeast(0.01)
                    val pcsPerCtn = prod.pcs.coerceAtLeast(1)
                    val effPrixPiece = if (loosePcs > 0) {
                        if (prixPiece > 0.0) prixPiece
                        else if (prod.prixPiece > 0.0) prod.prixPiece
                        else kotlin.math.round(unitPrixM2 * (m2Ctn / pcsPerCtn))
                    } else 0.0
                    val (cleanM2, calcTotal) = TileCalculatorMath.calculateCartItemTotals(
                        cartons = cartons,
                        pieces = loosePcs,
                        m2PerCarton = m2Ctn,
                        pcsPerCarton = pcsPerCtn,
                        prixPerM2 = unitPrixM2,
                        prixParPiece = effPrixPiece
                    )
                    currentCart.add(
                        CartItem(
                            id = "line_${UUID.randomUUID().toString().take(8)}",
                            productId = prod.id,
                            name = prod.name,
                            usine = prod.usine,
                            dimension = prod.dimension,
                            m2Carton = m2Ctn,
                            pcs = pcsPerCtn,
                            prixUnitaire = unitPrixM2,
                            prixAchat = prod.prixAchat,
                            cartons = cartons,
                            pieces = loosePcs,
                            m2Total = cleanM2,
                            sousTotal = calcTotal,
                            bain = "",
                            calibre = "",
                            color = prod.color,
                            colorName = prod.colorName,
                            image = prod.image,
                            pricingUnit = "carton",
                            prixPiece = effPrixPiece
                        )
                    )
                }

                appendTileLine(primaryProduct, primaryCartons, primaryLoosePieces, prixPerM2)
                if (companionCartons > 0) {
                    val compPrix = if (prixPerM2 > 0.0) prixPerM2 else companionProduct.prix
                    appendTileLine(companionProduct, companionCartons, 0, compPrix)
                }
                extraMotifs.forEach { (motifProd, qtyPcs) ->
                    if (qtyPcs > 0) {
                        val unitRate = if (motifProd.prixPiece > 0.0) motifProd.prixPiece else motifProd.prix
                        currentCart.add(
                            CartItem(
                                id = "line_${UUID.randomUUID().toString().take(8)}",
                                productId = motifProd.id,
                                name = motifProd.name,
                                usine = motifProd.usine,
                                dimension = motifProd.dimension,
                                m2Carton = motifProd.m2Carton.coerceAtLeast(0.01),
                                pcs = motifProd.pcs.coerceAtLeast(1),
                                prixUnitaire = unitRate,
                                prixAchat = motifProd.prixAchat,
                                cartons = 0,
                                pieces = qtyPcs,
                                m2Total = 0.0,
                                sousTotal = round2(qtyPcs * unitRate),
                                bain = "",
                                calibre = "",
                                color = motifProd.color,
                                colorName = motifProd.colorName,
                                image = motifProd.image,
                                pricingUnit = "piece",
                                prixPiece = unitRate
                            )
                        )
                    }
                }
                repository.saveCart(currentCart)
            }
            val summary = buildString {
                if (primaryCartons > 0 && companionCartons > 0) {
                    append("Duo ajouté : $primaryCartons crt + $companionCartons crt")
                } else if (primaryCartons > 0) {
                    append("${primaryProduct.name} : $primaryCartons crt ajouté")
                } else {
                    append("${companionProduct.name} : $companionCartons crt ajouté")
                }
                val motifTotal = extraMotifs.sumOf { it.second }
                if (motifTotal > 0) append(" + $motifTotal motif(s)")
            }
            navState.update {
                it.copy(
                    calculatorTarget = null,
                    statusMessage = summary
                )
            }
        }
    }

    fun confirmCalculatorToCart(
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        bain: String,
        calibre: String,
        editingItemId: String?,
        prixPiece: Double = 0.0
    ) {
        val state = uiState.value
        val perms = state.effectivePermissions
        val isOneTime = product.id.startsWith("onetime_")
        val catalogProduct = if (!isOneTime) state.products.find { it.id == product.id } else null
        val effectivePrixPerM2 = if (!perms.canModifyPrices && catalogProduct != null) {
            catalogProduct.prix
        } else {
            prixPerM2
        }
        val effectivePrixPiece = if (!perms.canModifyPrices && catalogProduct != null) {
            if (pieces > 0) {
                if (catalogProduct.prixPiece > 0.0) catalogProduct.prixPiece
                else kotlin.math.round(catalogProduct.prix * (catalogProduct.m2Carton / catalogProduct.pcs.coerceAtLeast(1)))
            } else 0.0
        } else {
            prixPiece
        }
        val effectiveM2Carton = if (!perms.canModifyStock && catalogProduct != null) {
            catalogProduct.m2Carton.coerceAtLeast(0.01)
        } else {
            product.m2Carton.coerceAtLeast(0.01)
        }
        val effectivePcs = if (!perms.canModifyStock && catalogProduct != null) {
            catalogProduct.pcs.coerceAtLeast(1)
        } else {
            product.pcs.coerceAtLeast(1)
        }
        viewModelScope.launch {
            cartMutex.withLock {
                val is8x45 = com.example.data.model.isPlintheCartonDimension(product.dimension)
                val isExactOneTimeM2 = isOneTime && product.pricingUnit != "piece" && cartons == 0 && pieces == 0 && m2Total > 0.0
                val isPieceOnlyLine = product.pricingUnit == "piece" && cartons == 0
                val finalCartons = if (isExactOneTimeM2 || isPieceOnlyLine) 0 else cartons.coerceAtLeast(0)
                val finalPieces = when {
                    is8x45 -> 0
                    isExactOneTimeM2 -> 0
                    finalCartons > 0 -> pieces.coerceIn(0, 5)
                    else -> pieces.coerceAtLeast(0)
                }
                val currentCart = repository.getCartSnapshot().toMutableList()
            val (cleanM2, calcTotal) = when {
                is8x45 -> 0.0 to round2(finalCartons * effectivePrixPerM2)
                isExactOneTimeM2 -> {
                    val exactM2 = round2(m2Total)
                    exactM2 to round2(exactM2 * effectivePrixPerM2)
                }
                isPieceOnlyLine -> {
                    val pRate = if (effectivePrixPiece > 0.0) effectivePrixPiece else effectivePrixPerM2
                    val m2Eq = if (com.example.data.model.isPieceEligibleTileDimension(product.dimension) || effectivePcs <= 1) 0.0
                    else TileCalculatorMath.calculateFromPiecesOnly(finalPieces, effectiveM2Carton, effectivePcs, pRate, effectivePrixPerM2).deliveredM2
                    m2Eq to round2(finalPieces * pRate)
                }
                else -> {
                    val (cM2, cTot) = TileCalculatorMath.calculateCartItemTotals(
                        cartons = finalCartons,
                        pieces = finalPieces,
                        m2PerCarton = effectiveM2Carton,
                        pcsPerCarton = effectivePcs,
                        prixPerM2 = effectivePrixPerM2,
                        prixParPiece = effectivePrixPiece
                    )
                    val rM2 = if (cM2 > 0) cM2 else round2(m2Total)
                    rM2 to cTot
                }
            }
            if (editingItemId != null) {
                val idx = currentCart.indexOfFirst { it.id == editingItemId }
                if (idx >= 0) {
                    currentCart[idx] = currentCart[idx].copy(
                        name = product.name,
                        usine = product.usine,
                        dimension = product.dimension,
                        m2Carton = effectiveM2Carton,
                        pcs = effectivePcs,
                        cartons = finalCartons,
                        pieces = finalPieces,
                        m2Total = cleanM2,
                        prixUnitaire = effectivePrixPerM2,
                        prixPiece = effectivePrixPiece,
                        sousTotal = calcTotal,
                        bain = bain.ifBlank { catalogProduct?.bain ?: product.bain },
                        calibre = calibre.ifBlank { catalogProduct?.calibre ?: product.calibre },
                        pricingUnit = product.pricingUnit,
                        choix = currentCart[idx].choix
                    )
                }
            } else {
                val initialChoix = if (product.choix.contains("2", ignoreCase = true) ||
                    product.choix.equals("CC", ignoreCase = true)
                ) "CC" else ""
                currentCart.add(
                    CartItem(
                        id = "line_${UUID.randomUUID().toString().take(8)}",
                        productId = product.id,
                        name = product.name,
                        usine = product.usine,
                        dimension = product.dimension,
                        m2Carton = effectiveM2Carton,
                        pcs = effectivePcs,
                        prixUnitaire = effectivePrixPerM2,
                        prixAchat = product.prixAchat,
                        cartons = finalCartons,
                        pieces = finalPieces,
                        m2Total = cleanM2,
                        sousTotal = calcTotal,
                        bain = bain.ifBlank { catalogProduct?.bain ?: product.bain },
                        calibre = calibre.ifBlank { catalogProduct?.calibre ?: product.calibre },
                        color = product.color,
                        colorName = product.colorName,
                        image = product.image,
                        prixPiece = effectivePrixPiece,
                        pricingUnit = product.pricingUnit,
                        choix = initialChoix
                    )
                )
            }
            repository.saveCart(currentCart)
            navState.value = navState.value.copy(calculatorTarget = null)
            }
        }
    }

    /**
     * Quick-adds a product directly into the cart (used by Drag-and-Drop to Cart and "+1" quick button).
     * Never blocks when stock == 0; merges into an existing matching cart line or appends 1 carton / 1 piece
     * so the user can drop multiple products first and adjust quantities/calculation inside the cart.
     */
    fun quickAddProductToCart(product: TileProduct) {
        viewModelScope.launch {
            cartMutex.withLock {
                val isPlintheCrt = com.example.data.model.isPlintheCartonDimension(product.dimension)
                val isPieceMode = !isPlintheCrt && (
                    product.isSoldByPiece ||
                        com.example.data.model.isTile120x60(product.dimension)
                    )
                val m2Crt = product.m2Carton.coerceAtLeast(0.01)
                val pcsCrt = product.pcs.coerceAtLeast(1)
                val unitPrice = when {
                    isPlintheCrt -> if (product.prix > 0.0) product.prix else 800.0
                    isPieceMode -> if (product.prixPiece > 0.0) product.prixPiece else product.prix
                    else -> product.prix
                }.coerceAtLeast(0.0)
                val currentCart = repository.getCartSnapshot().toMutableList()
                val existingIdx = currentCart.indexOfFirst {
                    it.productId == product.id &&
                        ((isPieceMode && it.isSoldByPiece && it.cartons == 0) || (!isPieceMode && !it.isSoldByPiece))
                }
                if (existingIdx >= 0) {
                    val prev = currentCart[existingIdx]
                    if (isPlintheCrt) {
                        val nextCrt = prev.cartons + 1
                        currentCart[existingIdx] = prev.copy(
                            cartons = nextCrt,
                            pieces = 0,
                            m2Total = 0.0,
                            sousTotal = round2(nextCrt * prev.prixUnitaire)
                        )
                    } else if (isPieceMode) {
                        val nextPcs = prev.pieces + 1
                        val pRate = if (prev.prixPiece > 0.0) prev.prixPiece else prev.prixUnitaire
                        val m2Eq = if (com.example.data.model.isPieceEligibleTileDimension(prev.dimension) || prev.pcs <= 1) 0.0
                        else TileCalculatorMath.calculateFromPiecesOnly(
                            pieces = nextPcs,
                            m2PerCarton = prev.m2Carton,
                            pcsPerCarton = prev.pcs.coerceAtLeast(1),
                            prixParPiece = pRate,
                            prixPerM2 = prev.prixUnitaire
                        ).deliveredM2
                        currentCart[existingIdx] = prev.copy(
                            pieces = nextPcs,
                            m2Total = m2Eq,
                            sousTotal = round2(nextPcs * pRate)
                        )
                    } else {
                        val nextCrt = prev.cartons + 1
                        val (nextM2, nextTot) = TileCalculatorMath.calculateCartItemTotals(
                            cartons = nextCrt,
                            pieces = prev.pieces,
                            m2PerCarton = prev.m2Carton.coerceAtLeast(0.01),
                            pcsPerCarton = prev.pcs.coerceAtLeast(1),
                            prixPerM2 = prev.prixUnitaire,
                            prixParPiece = prev.prixPiece
                        )
                        currentCart[existingIdx] = prev.copy(
                            cartons = nextCrt,
                            m2Total = nextM2,
                            sousTotal = nextTot
                        )
                    }
                } else {
                    val initialChoix = if (product.choix.contains("2", ignoreCase = true) ||
                        product.choix.equals("CC", ignoreCase = true)
                    ) "CC" else ""
                    val cartons = if (isPieceMode) 0 else 1
                    val pieces = if (isPieceMode) 1 else 0
                    val (cleanM2, calcTotal) = when {
                        isPlintheCrt -> 0.0 to round2(unitPrice)
                        isPieceMode -> {
                            val m2Eq = if (com.example.data.model.isPieceEligibleTileDimension(product.dimension) || pcsCrt <= 1) 0.0
                            else TileCalculatorMath.calculateFromPiecesOnly(1, m2Crt, pcsCrt, unitPrice, product.prix).deliveredM2
                            m2Eq to round2(unitPrice)
                        }
                        else -> TileCalculatorMath.calculateCartItemTotals(
                            cartons = 1,
                            pieces = 0,
                            m2PerCarton = m2Crt,
                            pcsPerCarton = pcsCrt,
                            prixPerM2 = unitPrice,
                            prixParPiece = product.prixPiece
                        )
                    }
                    currentCart.add(
                        CartItem(
                            id = "line_${UUID.randomUUID().toString().take(8)}",
                            productId = product.id,
                            name = product.name,
                            usine = product.usine,
                            dimension = product.dimension,
                            m2Carton = m2Crt,
                            pcs = pcsCrt,
                            prixUnitaire = if (isPieceMode) product.prix else unitPrice,
                            prixAchat = product.prixAchat,
                            cartons = cartons,
                            pieces = pieces,
                            m2Total = cleanM2,
                            sousTotal = calcTotal,
                            bain = product.bain,
                            calibre = product.calibre,
                            color = product.color,
                            colorName = product.colorName,
                            image = product.image,
                            prixPiece = if (isPieceMode) unitPrice else product.prixPiece,
                            pricingUnit = if (isPlintheCrt) "carton" else if (isPieceMode) "piece" else "carton",
                            choix = initialChoix
                        )
                    )
                }
                repository.saveCart(currentCart)
                val unitTag = if (isPieceMode) "+1 pc" else "+1 crt"
                showMessage("Ajouté au panier ($unitTag) : ${product.name}")
            }
        }
    }

    fun toggleZeroStockProduct(productId: String, productName: String = "") {
        viewModelScope.launch {
            val added = repository.toggleZeroStockProduct(productId)
            val label = productName.ifBlank { "Article" }
            showMessage(
                if (added) "$label ajouté à la liste Articles Zéro (info équipe)"
                else "$label retiré de la liste Articles Zéro"
            )
        }
    }

    fun clearZeroStockList() {
        viewModelScope.launch {
            repository.clearZeroStockProducts()
            showMessage("Liste Articles Zéro vidée")
        }
    }

    fun toggleCartItemCc(itemId: String) {
        val productsById = uiState.value.products.associateBy { it.id }
        viewModelScope.launch {
            cartMutex.withLock {
                val updatedCart = repository.getCartSnapshot().map { item ->
                    if (item.id != itemId) item
                    else {
                        val catalogProd = productsById[item.productId]
                        val currentDesignation = com.example.data.model.formatCartItemDesignation(item, catalogProd)
                        val isCurrentlyCc = item.isCc ||
                            (!item.choix.equals("1er Choix", ignoreCase = true) &&
                                currentDesignation.contains(Regex("""(?:^|\s|•)CC(?:\s|$)""")))
                        item.copy(choix = if (isCurrentlyCc) "1er Choix" else "CC")
                    }
                }
                repository.saveCart(updatedCart)
            }
        }
    }

    fun updateCartItemMeters(
        itemId: String,
        desiredMeters: Double
    ) {
        if (!desiredMeters.isFinite() || desiredMeters <= 0.0) return
        viewModelScope.launch {
            cartMutex.withLock {
                val updatedCart = repository.getCartSnapshot().map { item ->
                    if (item.id != itemId) item
                    else {
                        val isOneTime = item.productId.startsWith("onetime_")
                        val is8x45 = com.example.data.model.isPlintheCartonDimension(item.dimension)
                        val isExactOneTimeM2 = isOneTime && !item.isSoldByPiece && !is8x45 &&
                            item.cartons == 0 && item.pieces == 0 && item.m2Total > 0.0
                        if (isExactOneTimeM2) {
                            val cleanM2 = round2(desiredMeters)
                            item.copy(
                                m2Total = cleanM2,
                                sousTotal = round2(cleanM2 * item.prixUnitaire)
                            )
                        } else {
                            val m2Ctn = item.m2Carton.coerceAtLeast(0.01)
                            val nextCartons = kotlin.math.ceil((desiredMeters / m2Ctn) - 1e-9)
                                .toInt()
                                .coerceAtLeast(1)
                            val (nextM2, nextTotal) = TileCalculatorMath.calculateCartItemTotals(
                                cartons = nextCartons,
                                pieces = item.pieces.coerceIn(0, 5),
                                m2PerCarton = m2Ctn,
                                pcsPerCarton = item.pcs.coerceAtLeast(1),
                                prixPerM2 = item.prixUnitaire,
                                prixParPiece = item.prixPiece
                            )
                            item.copy(
                                cartons = nextCartons,
                                m2Total = nextM2,
                                sousTotal = nextTotal
                            )
                        }
                    }
                }
                repository.saveCart(updatedCart)
            }
        }
    }

    fun updateCartItemDirect(
        itemId: String,
        name: String,
        cartons: Int,
        pieces: Int,
        m2Carton: Double,
        pcs: Int,
        prixUnitaire: Double,
        prixPiece: Double = 0.0,
        pricingUnit: String? = null
    ) {
        val state = uiState.value
        val perms = state.effectivePermissions
        val productsById = state.products.associateBy { it.id }
        viewModelScope.launch {
            cartMutex.withLock {
                val safeM2Carton = m2Carton.coerceAtLeast(0.01)
                val safePcs = pcs.coerceAtLeast(1)
                val cleanCartons = cartons.coerceAtLeast(0)
                val cleanPieces = pieces.coerceAtLeast(0)
                val cleanPrix = prixUnitaire.coerceAtLeast(0.0)
                val cleanPrixPiece = prixPiece.coerceAtLeast(0.0)
                val currentCart = repository.getCartSnapshot().mapNotNull { item ->
                if (item.id != itemId) item
                else {
                    val is8x45 = com.example.data.model.isPlintheCartonDimension(item.dimension)
                    val isOneTime = item.productId.startsWith("onetime_")
                    val catalogProduct = if (!isOneTime) productsById[item.productId] else null
                    val effectiveM2Carton = if (!perms.canModifyStock && !isOneTime) {
                        (catalogProduct?.m2Carton ?: item.m2Carton).coerceAtLeast(0.01)
                    } else {
                        safeM2Carton
                    }
                    val effectivePcs = if (!perms.canModifyStock && !isOneTime) {
                        (catalogProduct?.pcs ?: item.pcs).coerceAtLeast(1)
                    } else {
                        safePcs
                    }
                    val nextUnit = if (is8x45) "carton" else (pricingUnit ?: item.pricingUnit)
                    val isExactOneTimeM2 = isOneTime && nextUnit != "piece" && cleanCartons == 0 && cleanPieces == 0 && item.m2Total > 0.0
                    val clampedPieces = when {
                        is8x45 -> 0
                        isExactOneTimeM2 -> 0
                        cleanCartons > 0 -> cleanPieces.coerceIn(0, 5)
                        else -> cleanPieces
                    }
                    if (!isExactOneTimeM2 && cleanCartons == 0 && clampedPieces == 0) null
                    else {
                        val finalPrix = if (!perms.canModifyPrices && !isOneTime) item.prixUnitaire else cleanPrix
                        val finalPrixPiece = if (!perms.canModifyPrices && !isOneTime) item.prixPiece else cleanPrixPiece
                        val (nextM2, nextTotal) = when {
                            is8x45 -> 0.0 to round2(cleanCartons * finalPrix)
                            isExactOneTimeM2 -> item.m2Total to round2(item.m2Total * finalPrix)
                            nextUnit == "piece" && cleanCartons == 0 -> {
                                val pRate = if (finalPrixPiece > 0.0) finalPrixPiece else finalPrix
                                val m2Eq = if (com.example.data.model.isPieceEligibleTileDimension(item.dimension) || effectivePcs <= 1) 0.0
                                else TileCalculatorMath.calculateFromPiecesOnly(
                                    pieces = clampedPieces,
                                    m2PerCarton = effectiveM2Carton,
                                    pcsPerCarton = effectivePcs,
                                    prixParPiece = pRate,
                                    prixPerM2 = finalPrix
                                ).deliveredM2
                                m2Eq to round2(clampedPieces * pRate)
                            }
                            else -> TileCalculatorMath.calculateCartItemTotals(
                                cartons = cleanCartons,
                                pieces = clampedPieces,
                                m2PerCarton = effectiveM2Carton,
                                pcsPerCarton = effectivePcs,
                                prixPerM2 = finalPrix,
                                prixParPiece = finalPrixPiece
                            )
                        }
                        item.copy(
                            name = name.ifBlank { item.name },
                            m2Carton = effectiveM2Carton,
                            pcs = effectivePcs,
                            cartons = cleanCartons,
                            pieces = clampedPieces,
                            m2Total = nextM2,
                            prixUnitaire = finalPrix,
                            prixPiece = finalPrixPiece,
                            pricingUnit = nextUnit,
                            sousTotal = nextTotal
                        )
                    }
                }
            }
            repository.saveCart(currentCart)
            }
        }
    }

    fun adjustCartItemCartons(itemId: String, delta: Int) {
        viewModelScope.launch {
            cartMutex.withLock {
                val currentCart = repository.getCartSnapshot().mapNotNull { item ->
                    if (item.id != itemId) item
                    else if (com.example.data.model.isPlintheCartonDimension(item.dimension)) {
                        val nextCartons = (item.cartons + delta).coerceAtLeast(0)
                        if (nextCartons == 0) null
                        else item.copy(
                            cartons = nextCartons,
                            pieces = 0,
                            m2Total = 0.0,
                            sousTotal = round2(nextCartons * item.prixUnitaire)
                        )
                    } else if (item.productId.startsWith("onetime_") && !item.isSoldByPiece && item.cartons == 0 && item.m2Total > 0.0) {
                        val nextM2 = round2((item.m2Total + delta).coerceAtLeast(0.0))
                        if (nextM2 <= 0.0) null
                        else item.copy(
                            m2Total = nextM2,
                            sousTotal = round2(nextM2 * item.prixUnitaire)
                        )
                    } else if (item.isSoldByPiece && item.cartons == 0) {
                        val nextPieces = (item.pieces + delta).coerceAtLeast(0)
                        if (nextPieces == 0) null
                        else {
                            val pRate = if (item.prixPiece > 0.0) item.prixPiece else item.prixUnitaire
                            val m2Eq = if (com.example.data.model.isTile120x60(item.dimension) || item.pcs <= 1) 0.0
                            else TileCalculatorMath.calculateFromPiecesOnly(
                                pieces = nextPieces,
                                m2PerCarton = item.m2Carton,
                                pcsPerCarton = item.pcs,
                                prixParPiece = pRate,
                                prixPerM2 = item.prixUnitaire
                            ).deliveredM2
                            item.copy(
                                pieces = nextPieces,
                                m2Total = m2Eq,
                                sousTotal = round2(nextPieces * pRate)
                            )
                        }
                    } else {
                        val nextCartons = (item.cartons + delta).coerceAtLeast(0)
                        if (nextCartons == 0 && item.pieces == 0) null
                        else {
                            val pieceRate = if (item.prixPiece > 0.0) item.prixPiece
                            else round2(item.prixUnitaire * (item.m2Carton / item.pcs.coerceAtLeast(1)))
                            val (nextM2, nextTotal) = TileCalculatorMath.calculateCartItemTotals(
                                cartons = nextCartons,
                                pieces = item.pieces,
                                m2PerCarton = item.m2Carton,
                                pcsPerCarton = item.pcs,
                                prixPerM2 = item.prixUnitaire,
                                prixParPiece = pieceRate
                            )
                            item.copy(
                                cartons = nextCartons,
                                m2Total = nextM2,
                                sousTotal = nextTotal
                            )
                        }
                    }
                }
                repository.saveCart(currentCart)
            }
        }
    }

    fun adjustCartItemLoosePieces(itemId: String, delta: Int) {
        viewModelScope.launch {
            cartMutex.withLock {
                val baseCart = repository.getCartSnapshot()
                var changed = false
                val currentCart = baseCart.map { item ->
                    if (item.id != itemId) item
                    else if (item.isSoldByPiece || com.example.data.model.isPlintheCartonDimension(item.dimension) || item.cartons <= 0) item
                    else {
                        val nextPieces = (item.pieces + delta).coerceIn(0, 5)
                        if (nextPieces == item.pieces) item
                        else {
                            changed = true
                            val pieceRate = if (item.prixPiece > 0.0) item.prixPiece
                            else round2(item.prixUnitaire * (item.m2Carton / item.pcs.coerceAtLeast(1)))
                            val (nextM2, nextTotal) = TileCalculatorMath.calculateCartItemTotals(
                                cartons = item.cartons,
                                pieces = nextPieces,
                                m2PerCarton = item.m2Carton,
                                pcsPerCarton = item.pcs.coerceAtLeast(1),
                                prixPerM2 = item.prixUnitaire,
                                prixParPiece = pieceRate
                            )
                            item.copy(
                                pieces = nextPieces,
                                prixPiece = pieceRate,
                                m2Total = nextM2,
                                sousTotal = nextTotal
                            )
                        }
                    }
                }
                if (changed) repository.saveCart(currentCart)
            }
        }
    }

    fun removeCartItem(itemId: String) {
        viewModelScope.launch {
            cartMutex.withLock {
                val nextCart = repository.getCartSnapshot().filterNot { it.id == itemId }
                repository.saveCart(nextCart)
            }
        }
    }

    fun addFreeLine(line: FreeLineItem) {
        viewModelScope.launch {
            repository.saveFreeLines(uiState.value.freeLines + line)
            navState.value = navState.value.copy(calculatorTarget = null)
        }
    }

    fun updateFreeLine(updatedLine: FreeLineItem) {
        viewModelScope.launch {
            val cleanQty = updatedLine.quantite.coerceAtLeast(0.0)
            val cleanPrix = updatedLine.prixUnitaire.coerceAtLeast(0.0)
            val nextLines = uiState.value.freeLines.map { existing ->
                if (existing.id == updatedLine.id) {
                    updatedLine.copy(
                        quantite = cleanQty,
                        prixUnitaire = cleanPrix,
                        sousTotal = round2(cleanQty * cleanPrix)
                    )
                } else {
                    existing
                }
            }
            repository.saveFreeLines(nextLines)
        }
    }

    fun adjustFreeLineQuantity(lineId: String, delta: Double) {
        viewModelScope.launch {
            val nextLines = uiState.value.freeLines.mapNotNull { line ->
                if (line.id != lineId) line
                else {
                    val nextQty = round2((line.quantite + delta).coerceAtLeast(0.0))
                    if (nextQty <= 0.0) null
                    else line.copy(
                        quantite = nextQty,
                        sousTotal = round2(nextQty * line.prixUnitaire)
                    )
                }
            }
            repository.saveFreeLines(nextLines)
        }
    }

    fun removeFreeLine(lineId: String) {
        viewModelScope.launch {
            repository.saveFreeLines(uiState.value.freeLines.filterNot { it.id == lineId })
        }
    }

    fun setReturnDeductionDa(amount: Double) {
        navState.update { it.copy(returnDeductionDa = amount.coerceAtLeast(0.0)) }
    }

    fun clearCart() {
        viewModelScope.launch {
            cartMutex.withLock {
                repository.clearCartAndFreeLines()
                navState.update { it.copy(editingInvoice = null, returnDeductionDa = 0.0) }
            }
        }
    }

    fun verifyAdminPin(enteredPin: String): Boolean {
        val admin = uiState.value.users.find { it.role == "admin" && it.active }
        val expected = admin?.pin?.trim().orEmpty().ifBlank { "5697" }
        return enteredPin.trim() == expected
    }

    // Held Carts ("Mettre en attente")
    fun holdCurrentCart(label: String = "") {
        val state = uiState.value
        if (state.cart.isEmpty() && state.freeLines.isEmpty()) {
            showMessage("Le panier actuel est vide")
            return
        }
        viewModelScope.launch {
            cartMutex.withLock {
                val existing = repository.getHeldCartsSnapshot()
                val autoLabel = label.trim().ifBlank { "Client en attente #${existing.size + 1}" }
                val held = HeldCart(
                    id = "held_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                    label = autoLabel,
                    createdAt = nowIso(),
                    items = repository.getCartSnapshot(),
                    freeLines = state.freeLines
                )
                repository.saveHeldCarts(listOf(held) + existing)
                repository.clearCartAndFreeLines()
                navState.update { it.copy(editingInvoice = null) }
                showMessage("Panier mis en attente : $autoLabel")
            }
        }
    }

    fun resumeHeldCart(heldId: String) {
        viewModelScope.launch {
            cartMutex.withLock {
                val all = repository.getHeldCartsSnapshot()
                val target = all.find { it.id == heldId } ?: return@withLock
                val currentItems = repository.getCartSnapshot()
                val currentFree = uiState.value.freeLines
                var remaining = all.filterNot { it.id == heldId }
                // If current cart has items, auto-park it so nothing is lost!
                if (currentItems.isNotEmpty() || currentFree.isNotEmpty()) {
                    val swapped = HeldCart(
                        id = "held_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                        label = "Panier précédent",
                        createdAt = nowIso(),
                        items = currentItems,
                        freeLines = currentFree
                    )
                    remaining = listOf(swapped) + remaining
                }
                repository.saveHeldCarts(remaining)
                repository.saveCart(target.items)
                repository.saveFreeLines(target.freeLines)
                navState.update { it.copy(activeTab = "pos", editingInvoice = null) }
                showMessage("Panier repris : ${target.label}")
            }
        }
    }

    fun deleteHeldCart(heldId: String) {
        viewModelScope.launch {
            cartMutex.withLock {
                val remaining = repository.getHeldCartsSnapshot().filterNot { it.id == heldId }
                repository.saveHeldCarts(remaining)
                showMessage("Panier en attente supprimé")
            }
        }
    }

    // Checkout, Devis & Invoices
    fun finalizeSale(
        client: InvoiceClient,
        remise: Double,
        montantPaye: Double,
        modePaiement: String,
        notes: String,
        destination: String = "",
        isDevis: Boolean = false,
        deferredDepotDelivery: Boolean = false,
        deductionRetour: Double = uiState.value.returnDeductionDa
    ) {
        val state = uiState.value
        val baseArticles = state.cart
        val freeLines = state.freeLines
        if (baseArticles.isEmpty() && freeLines.isEmpty()) return

        val articles = if (deferredDepotDelivery && !isDevis) {
            baseArticles.map { it.copy(deliveredCartons = 0) }
        } else {
            baseArticles
        }

        val perms = state.effectivePermissions
        val editing = state.editingInvoice
        val totalBrut = round2(articles.sumOf { it.sousTotal } + freeLines.sumOf { it.sousTotal })
        val requestedRemise = if (perms.canModifyPrices) remise else (editing?.remise ?: 0.0)
        val cleanRemise = requestedRemise.coerceIn(0.0, totalBrut)
        val cleanDeductionRetour = round2(deductionRetour.coerceIn(0.0, (totalBrut - cleanRemise).coerceAtLeast(0.0)))
        val totalNet = round2((totalBrut - cleanRemise - cleanDeductionRetour).coerceAtLeast(0.0))
        val isCreditMode = modePaiement.equals("Crédit", ignoreCase = true) ||
            modePaiement.equals("Credit", ignoreCase = true) ||
            modePaiement.equals("À Terme", ignoreCase = true) ||
            modePaiement.equals("A Terme", ignoreCase = true)
        val cleanPaye = when {
            isDevis -> 0.0
            isCreditMode -> 0.0
            kotlin.math.abs(totalNet - montantPaye) < 1.0 && montantPaye >= kotlin.math.floor(totalNet) && montantPaye > 0.01 -> totalNet
            else -> montantPaye.coerceIn(0.0, totalNet)
        }
        val reste = if (isDevis) totalNet else round2((totalNet - cleanPaye).coerceAtLeast(0.0))
        val statut = when {
            isDevis -> "Devis"
            isCreditMode && totalNet > 0.01 -> "Crédit"
            reste <= 0.01 -> "Payé"
            cleanPaye > 0.01 -> "Partiel"
            else -> "Crédit"
        }
        val resolvedModePaiement = when {
            isDevis -> "Devis"
            isCreditMode || statut == "Crédit" -> "Crédit"
            else -> modePaiement
        }
        val sellerName = state.settings.deviceSellerName.trim().ifBlank { state.currentUser?.name ?: "Vendeur" }
        val sellerPhone = state.settings.deviceSellerPhone.trim().ifBlank { state.currentUser?.phone ?: "" }
        val invoiceMagasin = if (state.settings.activeStore != PosSeeds.DEFAULT_SETTINGS.activeStore) {
            state.settings.activeStore
        } else {
            state.currentUser?.magasin?.takeIf { it.isNotBlank() } ?: state.settings.activeStore
        }
        val isSellerRole = state.currentUser?.role != "admin"
        val cleanDest = destination.trim()
        // Client Comptoir is NEVER linked to a persistent customer record so the next walk-in starts at 0 DA
        val effectiveClient = if (com.example.data.model.isClientComptoir(client.nom, client.id)) {
            client.copy(id = null, nom = "Client Comptoir")
        } else {
            client
        }

        viewModelScope.launch {
            cartMutex.withLock {
                val actorName = state.currentUser?.name ?: sellerName
                val invoice = if (editing != null) {
                    editing.copy(
                        vendeur = editing.vendeur.ifBlank { sellerName },
                        vendeurTel = editing.vendeurTel.ifBlank { sellerPhone },
                        client = effectiveClient,
                        articles = articles,
                        lignesLibres = freeLines,
                        totalBrut = totalBrut,
                        remise = cleanRemise,
                        totalNet = totalNet,
                        montantPaye = cleanPaye,
                        resteAPayer = reste,
                        modePaiement = resolvedModePaiement,
                        statut = statut,
                        notes = notes,
                        destination = cleanDest,
                        deductionRetour = cleanDeductionRetour,
                        whatsappSentBeforePrint = if (isSellerRole) false else editing.whatsappSentBeforePrint
                    )
                } else {
                    val refPrefix = if (isDevis) "DEV" else "CAS"
                    val ref = repository.nextInvoiceReference(refPrefix, sellerName)
                    Invoice(
                        id = "${if (isDevis) "dev" else "inv"}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                        reference = ref,
                        date = nowIso(),
                        vendeur = sellerName,
                        magasin = invoiceMagasin,
                        client = effectiveClient,
                        articles = articles,
                        lignesLibres = freeLines,
                        totalBrut = totalBrut,
                        remise = cleanRemise,
                        totalNet = totalNet,
                        montantPaye = cleanPaye,
                        resteAPayer = reste,
                        modePaiement = resolvedModePaiement,
                        statut = statut,
                        notes = notes,
                        vendeurTel = sellerPhone,
                        hidePrices = false,
                        hideDetails = false,
                        whatsappSentBeforePrint = false,
                        destination = cleanDest,
                        deductionRetour = cleanDeductionRetour
                    )
                }

                if (isDevis && editing == null) {
                    repository.saveDevis(invoice)
                    repository.clearCartAndFreeLines()
                    navState.update {
                        it.copy(
                            editingInvoice = null,
                            returnDeductionDa = 0.0,
                            previewInvoice = invoice,
                            isPreviewSellerModified = false,
                            statusMessage = "Devis #${invoice.reference} enregistré (panier vidé)"
                        )
                    }
                    return@withLock
                }

                val commit = if (editing != null) {
                    repository.updateExistingInvoice(editing, invoice, actorName)
                } else {
                    repository.saveNewInvoice(invoice)
                }
                repository.clearCartAndFreeLines()
                val createdIds = listOf(commit.notification.id) + commit.extraNotifications.map { it.id }
                appContext?.let { SaleSystemNotifier.recordLocalNotificationIds(it, createdIds) }
                navState.update {
                    it.copy(
                        editingInvoice = null,
                        returnDeductionDa = 0.0,
                        previewInvoice = invoice,
                        isPreviewSellerModified = editing != null && isSellerRole,
                        statusMessage = when {
                            editing != null && isSellerRole ->
                                "Facture #${invoice.reference} modifiée — Envoyez la copie à l'Admin (0676754124)"
                            editing != null ->
                                "Facture #${invoice.reference} modifiée (${invoice.statut})"
                            else ->
                                "Facture #${invoice.reference} enregistrée (${invoice.statut})"
                        }
                    )
                }
            }
        }
    }

    fun convertDevisToInvoice(
        devisId: String,
        modePaiement: String = "Espèces",
        montantPaye: Double? = null
    ) {
        val state = uiState.value
        val devis = state.invoices.find { it.id == devisId } ?: return
        val sellerName = state.settings.deviceSellerName.trim().ifBlank { state.currentUser?.name ?: "Vendeur" }
        val payAmt = montantPaye ?: if (modePaiement == "Crédit") 0.0 else devis.totalNet
        viewModelScope.launch {
            val newRef = repository.nextInvoiceReference("CAS", sellerName)
            val commit = repository.convertDevisToInvoice(
                devisId = devisId,
                newReference = newRef,
                modePaiement = modePaiement,
                montantPaye = payAmt,
                actorName = sellerName
            )
            if (commit != null) {
                navState.update {
                    it.copy(
                        previewInvoice = commit.invoice,
                        isPreviewSellerModified = false,
                        statusMessage = "Devis converti en Facture #${commit.invoice.reference}"
                    )
                }
            }
        }
    }

    fun recordInvoiceReturn(
        invoiceId: String,
        returnedCartonsByItemId: Map<String, Int>,
        refundMode: String
    ) {
        val state = uiState.value
        val actor = state.settings.deviceSellerName.trim().ifBlank { state.currentUser?.name ?: "Admin" }
        viewModelScope.launch {
            val avoirRef = repository.nextInvoiceReference("AVR", actor)
            val avoir = repository.recordInvoiceReturn(
                invoiceId = invoiceId,
                returnedCartonsByItemId = returnedCartonsByItemId,
                refundMode = refundMode,
                actorName = actor,
                avoirReference = avoirRef
            )
            if (avoir != null) {
                navState.update {
                    it.copy(
                        previewInvoice = avoir,
                        isPreviewSellerModified = false,
                        statusMessage = "Avoir #${avoir.reference} créé & stock restitué"
                    )
                }
            } else {
                showMessage("Sélectionnez au moins 1 carton à retourner")
            }
        }
    }

    fun updateInvoiceDelivery(
        invoiceId: String,
        deliveredByItemId: Map<String, Int>
    ) {
        viewModelScope.launch {
            val updated = repository.updateInvoiceDelivery(invoiceId, deliveredByItemId)
            if (updated != null) {
                val pending = updated.totalPendingDeliveryCartons
                showMessage(
                    if (pending == 0) "Enlèvement Dépôt complet (#${updated.reference})"
                    else "Enlèvement enregistré — reste $pending crt au dépôt"
                )
            }
        }
    }

    fun startEditingInvoice(invoice: Invoice) {
        if (!uiState.value.effectivePermissions.canEditInvoices) {
            showMessage("Modification facture non autorisée")
            return
        }
        viewModelScope.launch {
            repository.saveCart(invoice.articles)
            repository.saveFreeLines(invoice.lignesLibres)
            navState.value = navState.value.copy(
                editingInvoice = invoice,
                returnDeductionDa = invoice.deductionRetour,
                activeTab = "pos",
                statusMessage = "Modification de #${invoice.reference}"
            )
        }
    }

    fun deleteInvoice(invoiceId: String) {
        if (!uiState.value.effectivePermissions.canDeleteInvoices) {
            showMessage("Suppression facture refusée : permission requise")
            return
        }
        val actor = uiState.value.currentUser?.name ?: "Admin"
        viewModelScope.launch {
            repository.deleteInvoiceWithReconcile(invoiceId, actor)
            showMessage("Facture supprimée & caisse réconciliée")
        }
    }

    fun cancelInvoice(invoiceId: String) {
        if (!uiState.value.effectivePermissions.canDeleteInvoices && !uiState.value.effectivePermissions.canEditInvoices) {
            showMessage("Annulation facture refusée : permission requise")
            return
        }
        val actor = uiState.value.currentUser?.name ?: "Admin"
        viewModelScope.launch {
            val ok = repository.cancelInvoiceWithReconcile(invoiceId, actor)
            showMessage(if (ok) "Facture annulée (stock, caisse et solde restitués)" else "Facture déjà annulée")
        }
    }

    // Stock & Dispo Dépôt
    fun requestDepotAvailability(product: TileProduct) {
        val state = uiState.value
        val actor = state.currentUser?.name ?: "Vendeur"
        val site = state.settings.activeStore
        viewModelScope.launch {
            repository.recordDepotDispoRequest(product, actor, site)
            showMessage("Dispo Dépôt enregistrée (${product.name})")
        }
    }

    fun adjustStock(productId: String, delta: Int) {
        val target = uiState.value.products.find { it.id == productId }
        viewModelScope.launch {
            val next = repository.adjustProductStock(productId, delta)
            if (next != null) {
                val unit = if (target?.isSoldByPiece == true) "pc" else "crt"
                showMessage("Stock Dépôt : $next $unit (synchro PC prête)")
            }
        }
    }

    fun setStock(productId: String, stock: Int) {
        val safeStock = stock.coerceAtLeast(0)
        val target = uiState.value.products.find { it.id == productId }
        viewModelScope.launch {
            repository.setProductStock(productId, safeStock)
            val unit = if (target?.isSoldByPiece == true) "pc" else "crt"
            showMessage("Stock Dépôt enregistré : $safeStock $unit (synchro PC prête)")
        }
    }

    fun deleteProduct(productId: String) {
        val state = uiState.value
        if (!state.effectivePermissions.canModifyStock) {
            showMessage("Suppression d'article réservée à l'Administrateur")
            return
        }
        val target = state.products.find { it.id == productId }
        viewModelScope.launch {
            repository.deleteProduct(productId)
            showMessage("Article supprimé : ${target?.name ?: productId}")
        }
    }

    fun saveProduct(
        product: TileProduct,
        autoCreateMatchingPlinthe: Boolean = false,
        matchingPlinthePrice: Double = 0.0,
        autoCreateMotifs: Boolean = false,
        autoCreateFrise: Boolean = false,
        matchingPlintheDim: String = "",
        checkedMotifKinds: List<String> = emptyList()
    ) {
        val state = uiState.value
        val perms = state.effectivePermissions
        val existingProd = state.products.find { it.id == product.id }
        val existed = existingProd != null
        val normalizedProduct = com.example.data.model.applyDepotPackagingRules(product)
        val enforcedM2 = if (com.example.data.model.isTile60x60(normalizedProduct.dimension)) 1.44 else normalizedProduct.m2Carton
        val baseProduct = normalizedProduct.copy(m2Carton = enforcedM2)
        val cleanProduct = if (!perms.canViewPrixAchat) {
            baseProduct.copy(prixAchat = existingProd?.prixAchat ?: 0.0)
        } else {
            baseProduct
        }
        viewModelScope.launch {
            repository.upsertProduct(cleanProduct)
            if (cleanProduct.usine.isNotBlank() && cleanProduct.dimension.isNotBlank() && !cleanProduct.isSoldByPiece) {
                repository.rememberFactoryDimPackaging(
                    usine = cleanProduct.usine,
                    dimension = cleanProduct.dimension,
                    m2Carton = cleanProduct.m2Carton,
                    pcs = cleanProduct.pcs,
                    unitsPerPalette = cleanProduct.unitsPerPalette
                )
            }
            var createdExtrasMsg = ""
            var createdPlintheProduct: TileProduct? = null
            if (!existed && autoCreateMatchingPlinthe) {
                val is60 = com.example.data.model.isTile60x60(cleanProduct.dimension)
                val is45 = com.example.data.model.isTile45x45(cleanProduct.dimension)
                val is33 = com.example.data.model.normalizeDimensionKey(cleanProduct.dimension) == "33/33"
                val isAlreadyPlinthe = cleanProduct.categorie.equals("plinthe", ignoreCase = true) ||
                    com.example.data.model.isPlintheDimension(cleanProduct.dimension)
                val resolvedPlintheDim = when {
                    matchingPlintheDim.trim() in com.example.data.model.PLINTHE_ALLOWED_DIMENSIONS -> matchingPlintheDim.trim()
                    is60 -> "8/60"
                    is45 -> "8/45"
                    is33 -> "8/33"
                    else -> ""
                }
                if (resolvedPlintheDim.isNotBlank() && !isAlreadyPlinthe) {
                    // Plinthe strictly takes ONLY the model name — NEVER factory (usine) or finish (finition)
                    // Plinthe 8/45 & 9/45 are sold by carton (default 800 DA, 20 pcs/crt); 8/60 & 8/33 by piece
                    val isPlintheCarton = com.example.data.model.isPlintheCartonDimension(resolvedPlintheDim)
                    val cleanModelName = com.example.data.model.extractMatchingPlintheName(
                        cleanProduct.name,
                        cleanProduct.dimension,
                        cleanProduct.usine
                    ).ifBlank { cleanProduct.name.trim() }
                    val existingPlinthe = state.products.find { existing ->
                        com.example.data.model.normalizeDimensionKey(existing.dimension) == com.example.data.model.normalizeDimensionKey(resolvedPlintheDim) &&
                            com.example.data.model.extractMatchingPlintheName(existing.name, existing.dimension, existing.usine)
                                .equals(cleanModelName, ignoreCase = true)
                    }
                    if (existingPlinthe == null) {
                        val finalPlinthePrice = matchingPlinthePrice.coerceAtLeast(0.0).let {
                            if (it <= 0.0 && isPlintheCarton) 800.0 else it
                        }
                        val plintheProduct = TileProduct(
                            id = "plinthe_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                            name = cleanModelName,
                            usine = "",
                            dimension = resolvedPlintheDim,
                            m2Carton = 1.0,
                            pcs = if (isPlintheCarton) 20 else 1,
                            prix = finalPlinthePrice,
                            prixAchat = 0.0,
                            stock = 0,
                            color = cleanProduct.color,
                            colorName = cleanProduct.colorName,
                            image = cleanProduct.image,
                            finition = "",
                            choix = cleanProduct.choix,
                            categorie = "plinthe",
                            description = "Plinthe $resolvedPlintheDim $cleanModelName",
                            pricingUnit = if (isPlintheCarton) "carton" else "piece",
                            prixPiece = if (isPlintheCarton) 0.0 else finalPlinthePrice
                        )
                        repository.upsertProduct(plintheProduct)
                        createdPlintheProduct = plintheProduct
                        createdExtrasMsg += " + Plinthe $resolvedPlintheDim ($cleanModelName)"
                    }
                }
            }
            val effectiveMotifKinds = when {
                checkedMotifKinds.isNotEmpty() -> checkedMotifKinds
                autoCreateMotifs -> listOf("Cuisine", "Douche")
                else -> emptyList()
            }
            if (!existed && effectiveMotifKinds.isNotEmpty() && com.example.data.model.isMotifEligibleDimension(cleanProduct.dimension)) {
                val baseList = state.products + listOfNotNull(createdPlintheProduct) + cleanProduct
                com.example.data.model.buildCheckedMotifProducts(cleanProduct, effectiveMotifKinds, baseList).also { motifs ->
                    motifs.forEach { motif -> repository.upsertProduct(motif) }
                    if (motifs.isNotEmpty()) {
                        createdExtrasMsg += " + ${motifs.size} Motif(s)"
                    }
                }
            }

            if (!existed && autoCreateFrise && com.example.data.model.isTile120x60(cleanProduct.dimension)) {
                val baseList = state.products + cleanProduct
                com.example.data.model.buildFriseFor120x60(cleanProduct, baseList)?.also { frise ->
                    repository.upsertProduct(frise)
                    createdExtrasMsg += " + Frise 10/60 (${frise.name})"
                }
            }

            showMessage(
                if (existed) "Fiche produit mise à jour"
                else if (createdExtrasMsg.isNotEmpty()) "Produit ajouté$createdExtrasMsg"
                else "Nouveau produit ajouté au catalogue"
            )
        }
    }

    fun updateProductPhoto(productId: String, imagePath: String) {
        val perms = uiState.value.effectivePermissions
        if (!perms.canModifyStock && !perms.canAddProducts) {
            showMessage("Modification photo non autorisée")
            return
        }
        viewModelScope.launch {
            val updated = repository.updateProductPhoto(productId, imagePath)
            showMessage(if (updated) "Photo du produit enregistrée" else "Article introuvable")
        }
    }

    // Customers
    fun saveCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.upsertCustomer(customer)
            showMessage("Client enregistré")
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId)
            showMessage("Client supprimé")
        }
    }

    fun toggleCustomerFavorite(customerId: String) {
        val target = uiState.value.customers.find { it.id == customerId } ?: return
        viewModelScope.launch {
            repository.upsertCustomer(target.copy(isFavorite = !target.isFavorite))
            showMessage(
                if (!target.isFavorite) "${target.nom} ajouté aux favoris panier"
                else "${target.nom} retiré des favoris"
            )
        }
    }

    fun generateDailyEtatDesSoldesPdf(onReady: (File?) -> Unit = {}) {
        viewModelScope.launch {
            val file = repository.generateDailyEtatDesSoldesPdfNow()
            if (file != null) {
                showMessage("PDF État des Soldes archivé : ${file.name}")
            }
            onReady(file)
        }
    }

    fun payCustomerDebt(customerId: String, amount: Double, note: String = "") {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        viewModelScope.launch {
            val res = repository.payCustomerDebtWithReceipt(customerId, amount, author, note)
            if (res != null) {
                val (cust, _, receipt) = res
                navState.update {
                    it.copy(
                        lastVersementReceipt = receipt,
                        statusMessage = "Versement encaissé — Reçu prêt pour ${cust.nom}"
                    )
                }
            }
        }
    }

    fun addCustomerDebt(customerId: String, amount: Double, note: String = "") {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        viewModelScope.launch {
            val res = repository.addCustomerDebtWithReceipt(customerId, amount, author, note)
            if (res != null) {
                val (cust, receipt) = res
                navState.update {
                    it.copy(
                        lastVersementReceipt = receipt,
                        statusMessage = "Dette ajoutée pour ${cust.nom} (Nouveau solde : ${formatDa(cust.dette)})"
                    )
                }
            }
        }
    }

    fun dismissVersementReceipt() {
        navState.update { it.copy(lastVersementReceipt = null) }
    }

    fun exportAndShareFullBackup(context: Context, onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            val payload = repository.buildFullBackupPayload()
            val file = FullBackupEngine.writeBackupFile(context, payload)
            repository.recordBackupTimestamp()
            FullBackupEngine.shareBackupFile(context, file)
            val msg = "Sauvegarde exportée (${payload.products.size} art., ${payload.invoices.size} fact., ${payload.customers.size} clients)"
            showMessage(msg)
            onResult(msg)
        }
    }

    fun restoreFullBackupJson(rawJson: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        val parsed = FullBackupEngine.parse(rawJson)
        if (parsed == null) {
            val err = "Fichier de sauvegarde Casaceram invalide"
            showMessage(err)
            onDone(false, err)
            return
        }
        viewModelScope.launch {
            repository.restoreFullBackup(parsed)
            val ok = "Base restaurée : ${parsed.products.size} art., ${parsed.invoices.size} fact., ${parsed.customers.size} clients"
            showMessage(ok)
            onDone(true, ok)
        }
    }

    // Suppliers
    fun saveSupplier(supplier: Supplier) {
        viewModelScope.launch {
            repository.upsertSupplier(supplier)
            showMessage("Fournisseur enregistré")
        }
    }

    fun deleteSupplier(supplierId: String) {
        viewModelScope.launch {
            repository.deleteSupplier(supplierId)
            showMessage("Fournisseur supprimé")
        }
    }

    fun recordSupplierVersement(supplierId: String, amount: Double, motif: String, ref: String?) {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        viewModelScope.launch {
            val receipt = repository.recordSupplierVersement(supplierId, amount, motif, ref, author)
            if (receipt != null) {
                navState.update {
                    it.copy(
                        lastSupplierReceipt = receipt,
                        statusMessage = "Versement fournisseur enregistré (indépendant caisse) • PDF & Photo prêts"
                    )
                }
            }
        }
    }

    fun recordSupplierInvoice(supplierId: String, amount: Double, motif: String, ref: String?, paidNow: Double = 0.0) {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        viewModelScope.launch {
            val receipt = repository.recordSupplierInvoice(supplierId, amount, motif, ref, author, paidNow)
            if (receipt != null) {
                navState.update {
                    it.copy(
                        lastSupplierReceipt = receipt,
                        statusMessage = "Chargement fournisseur enregistré (indépendant caisse) • PDF & Photo prêts"
                    )
                }
            }
        }
    }

    fun dismissSupplierReceipt() {
        navState.update { it.copy(lastSupplierReceipt = null) }
    }

    fun generateCumulativeSuppliersPdf(filterSupplierId: String? = null, onReady: (File?) -> Unit = {}) {
        viewModelScope.launch {
            val file = repository.generateCumulativeSuppliersPdfNow(filterSupplierId)
            if (file != null) {
                showMessage("PDF Suivi Fournisseurs enregistré : ${file.name}")
            }
            onReady(file)
        }
    }

    fun recordSupplierArrivage(
        supplierId: String,
        lines: List<SupplierArrivalLine>,
        paidNow: Double,
        blRef: String?,
        note: String
    ) {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        viewModelScope.launch {
            val res = repository.recordSupplierArrivage(
                supplierId = supplierId,
                lines = lines,
                paidNow = paidNow,
                blRef = blRef,
                note = note,
                author = author
            )
            if (res != null) {
                showMessage("Arrivage validé : +${res.totalCartonsAdded} crt (${res.updatedProductCount} art.) • ${com.example.data.model.formatDa(res.totalCostDa)}")
            }
        }
    }

    fun applyQuickInventoryCounts(countedStocks: Map<String, Int>) {
        viewModelScope.launch {
            val summary = repository.applyQuickInventoryCounts(countedStocks)
            if (summary.adjustedProducts == 0) {
                showMessage("Inventaire terminé : aucun écart détecté")
            } else {
                val sign = if (summary.netCartonDelta > 0) "+" else ""
                showMessage("Inventaire appliqué : ${summary.adjustedProducts} art. ajusté(s) (${sign}${summary.netCartonDelta} crt) • Synchro PC prête")
            }
        }
    }

    // Caisse
    fun addCaisseMovement(type: String, motif: String, montant: Double) {
        val author = uiState.value.currentUser?.name ?: "Gérant"
        val mov = CaisseMovement(
            id = "caisse_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            date = nowIso(),
            type = type,
            motif = motif,
            montant = montant,
            auteur = author
        )
        viewModelScope.launch {
            repository.addCaisseMovement(mov)
            showMessage(if (type == "entree") "Entrée de caisse ajoutée" else "Dépense / Sortie enregistrée")
        }
    }

    fun saveDailyCaisseCount(
        fondOuverture: Double,
        ventesEspecesJour: Double,
        entreesDiversJour: Double,
        sortiesJour: Double,
        theorique: Double,
        compteReel: Double,
        notes: String
    ) {
        val state = uiState.value
        val count = DailyCaisseCount(
            id = "count_${System.currentTimeMillis()}",
            date = nowIso(),
            magasin = state.settings.activeStore,
            auteur = state.currentUser?.name ?: "Gérant",
            fondOuverture = fondOuverture,
            ventesEspecesJour = ventesEspecesJour,
            entreesDiversJour = entreesDiversJour,
            sortiesJour = sortiesJour,
            theorique = theorique,
            compteReel = compteReel,
            ecart = round2(compteReel - theorique),
            notes = notes
        )
        viewModelScope.launch {
            repository.saveDailyCaisseCount(count)
            showMessage("Pointage caisse fin de journée sauvegardé")
        }
    }

    // Users & Role Policies
    fun saveUser(user: StaffUser) {
        if (!uiState.value.effectivePermissions.canManageUsers) {
            showMessage("Gestion des comptes réservée à l'Admin")
            return
        }
        val normalizedRole = if (user.role in PosSeeds.VALID_ROLES) user.role else "vendeur"
        val cleanUser = if (normalizedRole == "admin") {
            user.copy(
                role = "admin",
                allowedTabs = PosSeeds.ALL_TABS,
                canEditInvoices = true,
                canDeleteInvoices = true,
                canModifyStock = true,
                canViewSuppliers = true,
                canViewCaisse = true,
                canManageUsers = true,
                canViewPrixAchat = true,
                canModifyPrices = true
            )
        } else {
            user.copy(role = normalizedRole)
        }
        viewModelScope.launch {
            repository.upsertUser(cleanUser)
            showMessage("Profil ${cleanUser.name} enregistré")
        }
    }

    fun deleteUser(userId: String) {
        if (!uiState.value.effectivePermissions.canManageUsers) {
            showMessage("Suppression de profil réservée à l'Admin")
            return
        }
        viewModelScope.launch {
            repository.deleteUser(userId)
            showMessage("Profil supprimé")
        }
    }

    fun saveRolePolicy(policy: RolePolicy) {
        if (!uiState.value.effectivePermissions.canManageUsers) {
            showMessage("Configuration des rôles réservée à l'Admin")
            return
        }
        val roleId = if (policy.roleId in PosSeeds.VALID_ROLES) policy.roleId else return
        val sanitized = if (roleId == "admin") {
            PosSeeds.defaultPolicyForRole("admin")
        } else {
            val cleanTabs = (policy.allowedTabs.filter { it in PosSeeds.ALL_TABS } + listOf("pos")).distinct()
            policy.copy(roleId = roleId, allowedTabs = cleanTabs)
        }
        viewModelScope.launch {
            repository.upsertRolePolicy(sanitized)
            showMessage("Permissions rôle « ${sanitized.displayName} » enregistrées")
        }
    }

    fun saveStoreInfo(info: StoreInfo) {
        viewModelScope.launch {
            repository.saveStoreInfo(info)
            showMessage("Coordonnées magasin sauvegardées")
        }
    }

    fun saveSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    fun setAutoEmailPdf(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoEmailPdf(false)
        }
    }

    fun setAutoWhatsappPhoto(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoWhatsappPhoto(enabled)
            showMessage(
                if (enabled) "Envoi Photo WhatsApp Bureau auto activé" else "Envoi Photo WhatsApp Bureau auto désactivé"
            )
        }
    }

    fun clearActiveCatalog() {
        if (!uiState.value.effectivePermissions.canModifyStock) {
            showMessage("Vidage catalogue réservé à l'Admin")
            return
        }
        viewModelScope.launch {
            repository.clearActiveCatalogOnly()
            showMessage("Catalogue actif vidé (Factures & Clients conservés)")
        }
    }

    fun importSpreadsheetCatalog(products: List<TileProduct>, replaceAll: Boolean) {
        val perms = uiState.value.effectivePermissions
        if (!perms.canModifyStock && !perms.canAddProducts) {
            showMessage("Import Excel non autorisé pour ce profil")
            return
        }
        if (products.isEmpty()) {
            showMessage("Aucun article valide trouvé dans le fichier")
            return
        }
        viewModelScope.launch {
            repository.importCatalogProducts(products, replaceAll)
            showMessage("${products.size} article(s) importé(s) (${if (replaceAll) "Catalogue remplacé" else "Ajoutés au catalogue"})")
        }
    }

    fun exportAllDataJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportAllDataJson()
            repository.recordBackupTimestamp()
            onResult(json)
        }
    }

    fun importAllDataJson(json: String) {
        viewModelScope.launch {
            val ok = repository.importAllDataJson(json)
            showMessage(if (ok) "Sauvegarde restaurée avec succès" else "Erreur : fichier JSON invalide")
        }
    }

    fun importClosingReports(
        rawJsonList: List<String>,
        onResult: (ClosingMergeResult, List<String>) -> Unit = { _, _ -> }
    ) {
        if (uiState.value.currentUser?.role != "admin") {
            showMessage("Import des clôtures réservé à l'Administrateur")
            return
        }
        val parsed = rawJsonList.mapNotNull { DailyClosingReportEngine.parseClosingReportJson(it) }
        if (parsed.isEmpty()) {
            showMessage("Aucun fichier de clôture valide (.json) reconnu")
            return
        }
        viewModelScope.launch {
            val existing = repository.getInvoicesSnapshot()
            val merged = DailyClosingReportEngine.mergeClosingReports(existing, parsed)
            repository.importClosingInvoices(merged.newInvoicesOnly, merged.mergedCategoryMap)
            val dates = parsed.map { it.date }.distinct()
            val msg = buildString {
                append("Import clôture : ${merged.newInvoicesOnly.size} facture(s) ajoutée(s)")
                if (merged.duplicateSkippedCount > 0) append(" (${merged.duplicateSkippedCount} doublon(s) ignoré(s))")
            }
            showMessage(msg)
            onResult(merged, dates)
        }
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private data class CoreBundle(
        val products: List<TileProduct>,
        val catalogIndex: CatalogIndex,
        val invoices: List<Invoice>,
        val customers: List<Customer>,
        val suppliers: List<Supplier>,
        val supMoves: List<SupplierMovement>,
        val favorites: List<TileProduct>
    )

    private data class OpsBundle(
        val caisse: List<CaisseMovement>,
        val dailyCounts: List<DailyCaisseCount>,
        val users: List<StaffUser>,
        val notifications: List<DepotNotification>,
        val currentUserId: String?
    )

    private data class MetaFlagsBundle(
        val autoEmailPdf: Boolean,
        val autoWhatsappPhoto: Boolean,
        val totalInvoices: Int,
        val lastBackupTs: Long,
        val factoryDimPackaging: Map<String, FactoryDimPackaging>
    )

    private data class SessionBundle(
        val cart: List<CartItem>,
        val freeLines: List<FreeLineItem>,
        val storeInfo: StoreInfo,
        val settings: AppSettings,
        val autoEmailPdf: Boolean,
        val autoWhatsappPhoto: Boolean,
        val totalInvoices: Int,
        val lastBackupTs: Long,
        val factoryDimPackaging: Map<String, FactoryDimPackaging>
    )

    private data class StatusNavBundle(
        val rolePolicies: List<RolePolicy>,
        val nav: LocalNavState,
        val isNetworkAvailable: Boolean,
        val importedCategoryMap: Map<String, String>,
        val heldCarts: List<HeldCart>,
        val zeroStockIds: Set<String>,
        val customerMovements: List<CustomerMovement>
    )

    private companion object {
        const val TAG = "PosVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
