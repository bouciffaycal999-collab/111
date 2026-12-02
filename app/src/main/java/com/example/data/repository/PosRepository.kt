// Casaceram POS
package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AppKvEntity
import com.example.data.local.PosJsonMapper
import com.example.data.local.PosJsonMapper.toEntity
import com.example.data.local.PosJsonMapper.toModel
import com.example.data.model.AppSettings
import com.example.data.model.CaisseMovement
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.CustomerMovement
import com.example.data.model.DailyCaisseCount
import com.example.data.model.DepotNotification
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.FreeLineItem
import com.example.data.model.HeldCart
import com.example.data.model.InventoryAuditSummary
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.RolePolicy
import com.example.data.model.StaffUser
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierArrivalLine
import com.example.data.model.SupplierArrivalResult
import com.example.data.model.SupplierMovement
import com.example.data.model.TileProduct
import com.example.data.model.VersementReceipt
import com.example.data.model.factoryDimRuleKey
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatM2
import com.example.data.model.isTile60x60
import com.example.data.remote.CloudPosSyncManager
import com.example.util.DailyArchivePdfManager
import com.example.util.FullBackupPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import android.os.Build
import java.security.SecureRandom
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToLong

data class LanSyncMergeSummary(
    val updatedProducts: Int = 0,
    val addedProducts: Int = 0,
    val deletedProducts: Int = 0,
    val addedCustomers: Int = 0,
    val updatedCustomers: Int = 0,
    val addedInvoices: Int = 0,
    val addedCaisse: Int = 0
) {
    val totalChanges: Int
        get() = updatedProducts + addedProducts + deletedProducts + addedCustomers + updatedCustomers + addedInvoices + addedCaisse
}

data class SaleCommitResult(
    val invoice: Invoice,
    val caisseMovement: CaisseMovement?,
    val updatedCustomer: Customer?,
    val notification: DepotNotification,
    val updatedProductStocks: Map<String, Int>,
    val extraNotifications: List<DepotNotification> = emptyList(),
    val stockDeltas: Map<String, Int> = emptyMap()
)

data class DeleteInvoiceCommitResult(
    val restoredProductStocks: Map<String, Int>,
    val restoredStockDeltas: Map<String, Int>,
    val updatedCustomer: Customer?,
    val notification: DepotNotification?
)

class PosRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val dao = db.posDao()
    private val syncRevisionCounter = AtomicLong(1L)
    val currentSyncRevision: Long get() = syncRevisionCounter.get()
    private val cloudPushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val cloudSync: CloudPosSyncManager = CloudPosSyncManager(
        context = context,
        dao = dao,
        onPackagingRuleSynced = { key, pkg ->
            val parts = key.split("|")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                rememberFactoryDimPackagingLocalOnly(parts[0], parts[1], pkg.m2Carton, pkg.pcsPerCarton, pkg.unitsPerPalette)
            }
        },
        onStoreInfoSynced = { info ->
            val current = getStoreInfoSnapshot()
            val merged = current.copy(
                nom = info.nom.ifBlank { current.nom },
                adresse = info.adresse.ifBlank { current.adresse },
                tel = info.tel.ifBlank { current.tel },
                tel2 = info.tel2.ifBlank { current.tel2 },
                slogan = info.slogan.ifBlank { current.slogan }
            )
            dao.putKv(AppKvEntity(KV_STORE_INFO, PosJsonMapper.storeInfoToJson(merged)))
        }
    )

    private fun pushCloudAsync(block: suspend () -> Unit) {
        cloudPushScope.launch {
            runCatching { block() }
        }
    }

    fun bumpSyncRevision(): Long = syncRevisionCounter.incrementAndGet()

    companion object {
        private const val KV_CART = "active_cart"
        private const val KV_FREE_LINES = "free_lines"
        private const val KV_STORE_INFO = "store_info"
        private const val KV_SETTINGS = "app_settings"
        private const val KV_CURRENT_USER_ID = "current_user_id"
        private const val KV_AUTO_EMAIL_PDF = "auto_email_pdf"
        private const val KV_AUTO_WA_PHOTO = "auto_whatsapp_photo"
        private const val KV_PENDING_OFFLINE_SYNC = "pending_offline_sync"
        private const val KV_PIN_MIGRATED_5697 = "pin_migrated_5697"
        private const val KV_EMPTY_CATALOG_RESET_V4 = "empty_catalog_reset_v4"
        private const val KV_CATALOG_SEED_PATCH_V5 = "catalog_seed_patch_v5"
        private const val KV_CATALOG_SEED_PATCH_V6 = "catalog_seed_patch_v6"
        private const val KV_CATALOG_SEED_PATCH_V8 = "catalog_seed_patch_v8"
        private const val KV_CATALOG_DEDUP_CASACERAM_V9 = "catalog_dedup_casaceram_v9"
        private const val KV_CATALOG_CLEANUP_V10 = "catalog_cleanup_palettes_motifs_v10"
        private const val KV_CLEAN_SLATE_V11 = "clean_slate_reset_v11"
        private const val KV_CLEAN_SLATE_V12 = "clean_slate_reset_v12"
        private const val KV_CATALOG_RESTORE_V11 = "catalog_restore_archive_v11"
        private const val KV_FACTORY_DIM_COLISAGE = "factory_dim_colisage_v1"
        private const val KV_IMPORTED_CLOTURE_CATEGORIES = "imported_cloture_categories"
        private const val KV_HELD_CARTS = "held_carts_v1"
        private const val KV_INVOICE_SEQ_COUNTER = "invoice_seq_counter_v1"
        private const val KV_LAST_BACKUP_TS = "last_backup_ts_v1"
        private const val KV_LAN_PAIRING_CODE = "lan_sync_pairing_code_v1"
        private const val KV_LAN_PRODUCT_TS = "lan_sync_product_ts_v1"
        private const val KV_LAN_CUSTOMER_TS = "lan_sync_customer_ts_v1"
        private const val KV_LAN_SUPPLIER_TS = "lan_sync_supplier_ts_v1"
        private const val KV_LAN_DELETED_PRODUCTS = "lan_sync_deleted_products_v1"
        private const val KV_LAN_DELETED_CUSTOMERS = "lan_sync_deleted_customers_v1"
        private const val KV_LAN_DELETED_SUPPLIERS = "lan_sync_deleted_suppliers_v1"
        private const val KV_LAN_APPLIED_STOCK_INVOICES = "lan_sync_applied_stock_invoices_v1"
        private const val KV_LAN_REVERTED_STOCK_INVOICES = "lan_sync_reverted_stock_invoices_v1"
        private const val KV_LAN_APPLIED_STOCK_EVENTS = "lan_sync_applied_stock_events_v1"
        private const val KV_ZERO_STOCK_IDS = "zero_stock_product_ids_v1"
        private const val KV_SEED_PRINCIPAL_CLIENTS_V1 = "seed_principal_clients_v1"
        private const val KV_CUSTOMER_MOVEMENTS = "customer_movements_v1"
    }

    val productsFlow: Flow<List<TileProduct>> =
        dao.observeProducts().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val invoicesFlow: Flow<List<Invoice>> =
        dao.observeInvoices().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    fun observeRecentInvoices(limit: Int): Flow<List<Invoice>> =
        dao.observeRecentInvoices(limit.coerceAtLeast(20)).map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val invoicesCountFlow: Flow<Int> =
        dao.observeInvoicesCount().distinctUntilChanged()

    suspend fun searchInvoicesSql(query: String, limit: Int = 200): List<Invoice> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val firstToken = clean.split(Regex("\\s+")).firstOrNull()?.trim().orEmpty()
        if (firstToken.isBlank()) return@withContext emptyList()
        dao.searchInvoicesSql("%$firstToken%", limit.coerceIn(20, 500)).map { it.toModel() }
    }

    val customersFlow: Flow<List<Customer>> =
        dao.observeCustomers().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val suppliersFlow: Flow<List<Supplier>> =
        dao.observeSuppliers().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val supplierMovementsFlow: Flow<List<SupplierMovement>> =
        dao.observeSupplierMovements().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val caisseFlow: Flow<List<CaisseMovement>> =
        dao.observeCaisseMovements().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val dailyCaisseCountsFlow: Flow<List<DailyCaisseCount>> =
        dao.observeDailyCaisseCounts().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val usersFlow: Flow<List<StaffUser>> =
        dao.observeUsers().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val rolePoliciesFlow: Flow<List<RolePolicy>> =
        dao.observeRolePolicies().map { list ->
            list.map { it.toModel() }.sortedBy { policy ->
                when (policy.roleId) {
                    "admin" -> 0
                    "gerant" -> 1
                    else -> 2
                }
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val notificationsFlow: Flow<List<DepotNotification>> =
        dao.observeNotifications().map { list -> list.map { it.toModel() } }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val cartFlow: Flow<List<CartItem>> =
        dao.observeKv(KV_CART).map { kv ->
            kv?.let { PosJsonMapper.jsonToCartItems(it.jsonValue) } ?: emptyList()
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val freeLinesFlow: Flow<List<FreeLineItem>> =
        dao.observeKv(KV_FREE_LINES).map { kv ->
            kv?.let { PosJsonMapper.jsonToFreeLines(it.jsonValue) } ?: emptyList()
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val heldCartsFlow: Flow<List<HeldCart>> =
        dao.observeKv(KV_HELD_CARTS).map { kv ->
            kv?.let { PosJsonMapper.jsonToHeldCarts(it.jsonValue) } ?: emptyList()
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val storeInfoFlow: Flow<StoreInfo> =
        dao.observeKv(KV_STORE_INFO).map { kv ->
            kv?.let { PosJsonMapper.jsonToStoreInfo(it.jsonValue, PosSeeds.DEFAULT_STORE_INFO) }
                ?: PosSeeds.DEFAULT_STORE_INFO
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val settingsFlow: Flow<AppSettings> =
        dao.observeKv(KV_SETTINGS).map { kv ->
            kv?.let { PosJsonMapper.jsonToSettings(it.jsonValue, PosSeeds.DEFAULT_SETTINGS) }
                ?: PosSeeds.DEFAULT_SETTINGS
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val currentUserIdFlow: Flow<String?> =
        dao.observeKv(KV_CURRENT_USER_ID).map { it?.jsonValue }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val autoEmailPdfFlow: Flow<Boolean> =
        dao.observeKv(KV_AUTO_EMAIL_PDF).map { it?.jsonValue == "true" }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val autoWhatsappPhotoFlow: Flow<Boolean> =
        dao.observeKv(KV_AUTO_WA_PHOTO).map { it?.jsonValue != "false" }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val lastBackupTimestampFlow: Flow<Long> =
        dao.observeKv(KV_LAST_BACKUP_TS).map { it?.jsonValue?.toLongOrNull() ?: 0L }
            .flowOn(Dispatchers.Default).distinctUntilChanged()

    val zeroStockIdsFlow: Flow<Set<String>> =
        dao.observeKv(KV_ZERO_STOCK_IDS).map { kv ->
            parseStringSetJson(kv?.jsonValue)
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    suspend fun getZeroStockIdsSnapshot(): Set<String> = withContext(Dispatchers.IO) {
        parseStringSetJson(dao.getKv(KV_ZERO_STOCK_IDS)?.jsonValue)
    }

    suspend fun toggleZeroStockProduct(productId: String): Boolean = withContext(Dispatchers.IO) {
        val clean = productId.trim()
        if (clean.isBlank()) return@withContext false
        val current = getZeroStockIdsSnapshot().toMutableSet()
        val added = if (clean in current) {
            current.remove(clean)
            false
        } else {
            current.add(clean)
            true
        }
        saveZeroStockIds(current)
        bumpSyncRevision()
        added
    }

    suspend fun clearZeroStockProducts() = withContext(Dispatchers.IO) {
        saveZeroStockIds(emptySet())
        bumpSyncRevision()
    }

    private suspend fun saveZeroStockIds(ids: Set<String>) {
        val arr = JSONArray()
        ids.filter { it.isNotBlank() }.sorted().forEach { arr.put(it) }
        dao.putKv(AppKvEntity(KV_ZERO_STOCK_IDS, arr.toString()))
    }

    val customerMovementsFlow: Flow<List<CustomerMovement>> =
        dao.observeKv(KV_CUSTOMER_MOVEMENTS).map { kv ->
            CustomerMovement.listFromJson(kv?.jsonValue)
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    suspend fun getCustomerMovementsSnapshot(): List<CustomerMovement> = withContext(Dispatchers.IO) {
        CustomerMovement.listFromJson(dao.getKv(KV_CUSTOMER_MOVEMENTS)?.jsonValue)
    }

    private suspend fun appendCustomerMovement(mov: CustomerMovement) {
        val current = CustomerMovement.listFromJson(dao.getKv(KV_CUSTOMER_MOVEMENTS)?.jsonValue).toMutableList()
        current.add(0, mov)
        dao.putKv(AppKvEntity(KV_CUSTOMER_MOVEMENTS, CustomerMovement.listToJson(current)))
    }

    private fun parseStringSetJson(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    suspend fun recordBackupTimestamp(timestampMs: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_LAST_BACKUP_TS, timestampMs.toString()))
    }

    val importedCategoryMapFlow: Flow<Map<String, String>> =
        dao.observeKv(KV_IMPORTED_CLOTURE_CATEGORIES).map { kv ->
            val obj = kv?.jsonValue?.let { runCatching { JSONObject(it) }.getOrNull() }
            buildMap {
                if (obj != null) {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k)
                        if (v.isNotBlank()) put(k, v)
                    }
                }
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val factoryDimPackagingFlow: Flow<Map<String, FactoryDimPackaging>> =
        dao.observeKv(KV_FACTORY_DIM_COLISAGE).map { kv ->
            parseFactoryDimPackagingJson(kv?.jsonValue)
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    private fun parseFactoryDimPackagingJson(raw: String?): Map<String, FactoryDimPackaging> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = obj.optJSONObject(k) ?: continue
                val dimFromKey = k.substringAfter('|', "")
                val rawM2 = item.optDouble("m2Carton", 0.0)
                val m2 = if (isTile60x60(dimFromKey)) 1.44 else rawM2
                if (k.isNotBlank() && m2 > 0.0) {
                    put(
                        k,
                        FactoryDimPackaging(
                            m2Carton = m2,
                            pcsPerCarton = item.optInt("pcsPerCarton", item.optInt("pcs", 0)),
                            unitsPerPalette = item.optInt("unitsPerPalette", 0),
                            fromUserMemory = true
                        )
                    )
                }
            }
        }
    }

    suspend fun rememberFactoryDimPackaging(
        usine: String,
        dimension: String,
        m2Carton: Double,
        pcs: Int = 0,
        unitsPerPalette: Int = 0
    ) = withContext(Dispatchers.IO) {
        val cleanUsine = usine.trim()
        val cleanDim = formatDimensionSlash(dimension)
        if (cleanUsine.isBlank() || cleanDim.isBlank()) return@withContext
        val effectiveM2 = if (isTile60x60(cleanDim)) 1.44 else m2Carton
        if (effectiveM2 <= 0.0) return@withContext

        val current = parseFactoryDimPackagingJson(dao.getKv(KV_FACTORY_DIM_COLISAGE)?.jsonValue).toMutableMap()
        val key = factoryDimRuleKey(cleanUsine, cleanDim)
        if (key.isBlank()) return@withContext
        val prev = current[key]
        val next = FactoryDimPackaging(
            m2Carton = effectiveM2,
            pcsPerCarton = if (pcs > 0) pcs else (prev?.pcsPerCarton ?: 0),
            unitsPerPalette = if (unitsPerPalette > 0) unitsPerPalette else (prev?.unitsPerPalette ?: 0),
            fromUserMemory = true
        )
        current[key] = next
        val root = JSONObject()
        current.forEach { (k, rule) ->
            root.put(
                k,
                JSONObject().apply {
                    put("m2Carton", rule.m2Carton)
                    put("pcsPerCarton", rule.pcsPerCarton)
                    put("unitsPerPalette", rule.unitsPerPalette)
                }
            )
        }
        dao.putKv(AppKvEntity(KV_FACTORY_DIM_COLISAGE, root.toString()))
        pushCloudAsync {
            cloudSync.pushFactoryPackaging(key, cleanUsine, cleanDim, effectiveM2, next.pcsPerCarton, next.unitsPerPalette)
        }
    }

    private suspend fun rememberFactoryDimPackagingLocalOnly(
        usine: String,
        dimension: String,
        m2Carton: Double,
        pcs: Int = 0,
        unitsPerPalette: Int = 0
    ) {
        val cleanUsine = usine.trim()
        val cleanDim = formatDimensionSlash(dimension)
        if (cleanUsine.isBlank() || cleanDim.isBlank()) return
        val effectiveM2 = if (isTile60x60(cleanDim)) 1.44 else m2Carton
        if (effectiveM2 <= 0.0) return
        val current = parseFactoryDimPackagingJson(dao.getKv(KV_FACTORY_DIM_COLISAGE)?.jsonValue).toMutableMap()
        val key = factoryDimRuleKey(cleanUsine, cleanDim)
        if (key.isBlank()) return
        val prev = current[key]
        current[key] = FactoryDimPackaging(
            m2Carton = effectiveM2,
            pcsPerCarton = if (pcs > 0) pcs else (prev?.pcsPerCarton ?: 0),
            unitsPerPalette = if (unitsPerPalette > 0) unitsPerPalette else (prev?.unitsPerPalette ?: 0),
            fromUserMemory = true
        )
        val root = JSONObject()
        current.forEach { (k, rule) ->
            root.put(
                k,
                JSONObject().apply {
                    put("m2Carton", rule.m2Carton)
                    put("pcsPerCarton", rule.pcsPerCarton)
                    put("unitsPerPalette", rule.unitsPerPalette)
                }
            )
        }
        dao.putKv(AppKvEntity(KV_FACTORY_DIM_COLISAGE, root.toString()))
    }

    private fun loadConsolidatedArchiveCatalogV11(): List<TileProduct> {
        return runCatching {
            val raw = context.assets.open("catalog_seed_v11.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(raw)
            val list = ArrayList<TileProduct>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                list.add(
                    TileProduct(
                        id = id,
                        name = name,
                        usine = o.optString("usine", ""),
                        dimension = o.optString("dimension", "60/60"),
                        m2Carton = o.optDouble("m2Carton", 1.44).coerceAtLeast(0.01),
                        pcs = o.optInt("pcs", 4).coerceAtLeast(1),
                        prix = o.optDouble("prix", 0.0).coerceAtLeast(0.0),
                        prixAchat = o.optDouble("prixAchat", 0.0).coerceAtLeast(0.0),
                        stock = o.optInt("stock", 0).coerceAtLeast(0),
                        color = o.optString("color", "#94A3B8").ifBlank { "#94A3B8" },
                        colorName = o.optString("colorName", ""),
                        image = o.optString("image", ""),
                        finition = o.optString("finition", "Brillant"),
                        choix = o.optString("choix", "1er Choix"),
                        categorie = o.optString("categorie", "sol"),
                        description = o.optString("description", ""),
                        pricingUnit = if (o.optString("pricingUnit") == "piece") "piece" else "carton",
                        prixPiece = o.optDouble("prixPiece", 0.0).coerceAtLeast(0.0),
                        prixGros = o.optDouble("prixGros", 0.0).coerceAtLeast(0.0),
                        unitsPerPalette = o.optInt("unitsPerPalette", 0).coerceAtLeast(0),
                        hasDuoTone = o.optBoolean("hasDuoTone", false),
                        tone1Name = o.optString("tone1Name", ""),
                        tone1Hex = o.optString("tone1Hex", ""),
                        tone2Name = o.optString("tone2Name", ""),
                        tone2Hex = o.optString("tone2Hex", "")
                    )
                )
            }
            list
        }.getOrElse { emptyList() }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getKv(KV_CLEAN_SLATE_V12) == null) {
            // One-time clean slate V12: remove ALL existing articles cleanly so Phone & PC start from 0 articles
            db.withTransaction {
                dao.clearProducts()
                dao.putKv(AppKvEntity(KV_CART, "[]"))
                dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
                dao.putKv(AppKvEntity(KV_LAN_PRODUCT_TS, "{}"))
                dao.putKv(AppKvEntity(KV_LAN_DELETED_PRODUCTS, "{}"))
                dao.putKv(AppKvEntity(KV_LAN_APPLIED_STOCK_EVENTS, "[]"))
                if (dao.getKv(KV_CLEAN_SLATE_V11) == null) {
                    dao.clearCustomers()
                    dao.clearSuppliers()
                }
                dao.putKv(AppKvEntity(KV_EMPTY_CATALOG_RESET_V4, "1"))
                dao.putKv(AppKvEntity(KV_CATALOG_SEED_PATCH_V5, "1"))
                dao.putKv(AppKvEntity(KV_CATALOG_SEED_PATCH_V6, "1"))
                dao.putKv(AppKvEntity(KV_CATALOG_SEED_PATCH_V8, "1"))
                dao.putKv(AppKvEntity(KV_CATALOG_DEDUP_CASACERAM_V9, "1"))
                dao.putKv(AppKvEntity(KV_CATALOG_CLEANUP_V10, "1"))
                dao.putKv(AppKvEntity(KV_CLEAN_SLATE_V11, "1"))
                dao.putKv(AppKvEntity(KV_CLEAN_SLATE_V12, "1"))
            }
        }
        if (dao.getKv(KV_CATALOG_RESTORE_V11) == null) {
            val archiveProducts = loadConsolidatedArchiveCatalogV11()
            if (archiveProducts.isNotEmpty()) {
                db.withTransaction {
                    val nowTs = System.currentTimeMillis()
                    dao.insertProducts(archiveProducts.map { it.toEntity() })
                    val tsObj = JSONObject(dao.getKv(KV_LAN_PRODUCT_TS)?.jsonValue ?: "{}")
                    archiveProducts.forEach { p -> tsObj.put(p.id, nowTs) }
                    dao.putKv(AppKvEntity(KV_LAN_PRODUCT_TS, tsObj.toString()))
                    dao.putKv(AppKvEntity(KV_CATALOG_RESTORE_V11, "1"))
                }
            } else {
                dao.putKv(AppKvEntity(KV_CATALOG_RESTORE_V11, "1"))
            }
        }
        val existingUsers = dao.getUsersSnapshot()
        if (existingUsers.isEmpty()) {
            dao.insertUsers(PosSeeds.DEFAULT_USERS.map { it.toEntity() })
            dao.putKv(AppKvEntity(KV_PIN_MIGRATED_5697, "1"))
        } else {
            val allowedIds = setOf("u_vendeur", "u_kader")
            existingUsers.filter { it.id !in allowedIds }.forEach { legacy ->
                dao.deleteUserById(legacy.id)
            }
            val defaultSeller = PosSeeds.DEFAULT_USERS.first { it.id == "u_vendeur" }
            dao.upsertUser(defaultSeller.toEntity())
            val existingAdmin = existingUsers.find { it.id == "u_kader" }
            val defaultAdmin = PosSeeds.DEFAULT_USERS.first { it.id == "u_kader" }
            val alreadyMigratedPin5697 = dao.getKv(KV_PIN_MIGRATED_5697) != null
            if (existingAdmin == null) {
                dao.upsertUser(defaultAdmin.toEntity())
            } else {
                val cleanExistingPin = existingAdmin.pin.trim()
                val shouldMigratePin = !alreadyMigratedPin5697 &&
                    (cleanExistingPin.isBlank() || cleanExistingPin == "1234" || cleanExistingPin == "0408")
                val resolvedPin = when {
                    shouldMigratePin -> "5697"
                    cleanExistingPin.isBlank() -> "5697"
                    else -> cleanExistingPin
                }
                dao.upsertUser(
                    defaultAdmin.copy(
                        pin = resolvedPin,
                        phone = existingAdmin.phone.ifBlank { defaultAdmin.phone }
                    ).toEntity()
                )
            }
            if (!alreadyMigratedPin5697) {
                dao.putKv(AppKvEntity(KV_PIN_MIGRATED_5697, "1"))
            }
        }
        val existingPolicies = dao.getRolePoliciesSnapshot().map { it.toModel() }
        if (existingPolicies.size != PosSeeds.DEFAULT_ROLE_POLICIES.size ||
            existingPolicies.toSet() != PosSeeds.DEFAULT_ROLE_POLICIES.toSet()
        ) {
            dao.clearRolePolicies()
            dao.insertRolePolicies(PosSeeds.DEFAULT_ROLE_POLICIES.map { it.toEntity() })
        }
        // Clean-slate start: never seed artificial customers or suppliers
        // Start fresh installs cleanly at 0 DA in Caisse (never inject fake opening cash)
        val existingStoreKv = dao.getKv(KV_STORE_INFO)
        if (existingStoreKv == null) {
            dao.putKv(AppKvEntity(KV_STORE_INFO, PosJsonMapper.storeInfoToJson(PosSeeds.DEFAULT_STORE_INFO)))
        } else {
            val loadedStore = PosJsonMapper.jsonToStoreInfo(existingStoreKv.jsonValue, PosSeeds.DEFAULT_STORE_INFO)
            val hasArabicAddress = loadedStore.adresse.contains("المنطقة الصناعية")
            val isLegacyBrand = loadedStore.nom.trim().equals("CERAMICA", ignoreCase = true) ||
                loadedStore.nom.trim().equals("CERALUX", ignoreCase = true) ||
                loadedStore.nom.isBlank()
            val isLegacyDepotUrl = loadedStore.depotLocationUrl.isBlank() ||
                loadedStore.depotLocationUrl.contains("35.0617,-1.4336")
            val isBlankWaQr = loadedStore.whatsappQrPhone.isBlank()
            val needsBrandUpgrade = isLegacyBrand ||
                isLegacyDepotUrl ||
                isBlankWaQr ||
                loadedStore.nomArabe.isNotBlank() ||
                hasArabicAddress ||
                loadedStore.rc.isNotBlank() ||
                loadedStore.nif.isNotBlank() ||
                loadedStore.tel2.isBlank() ||
                loadedStore.tel2.trim() == loadedStore.tel.trim()
            if (needsBrandUpgrade) {
                val cleanAddr = loadedStore.adresse.replace("المنطقة الصناعية", "").trim().ifBlank { "ZONE INDUSTRIELLE REMCHI" }
                val cleanTel2 = when {
                    loadedStore.tel2.isBlank() || loadedStore.tel2.trim() == loadedStore.tel.trim() -> "0674369056"
                    else -> loadedStore.tel2
                }
                val upgradedStore = loadedStore.copy(
                    nom = if (isLegacyBrand) "CASACERAM" else loadedStore.nom,
                    nomArabe = "",
                    adresse = cleanAddr,
                    tel2 = cleanTel2,
                    rc = "",
                    nif = "",
                    nis = "",
                    ai = "",
                    whatsappQrPhone = if (isBlankWaQr) PosSeeds.DEFAULT_STORE_INFO.whatsappQrPhone else loadedStore.whatsappQrPhone,
                    depotLocationUrl = if (isLegacyDepotUrl) PosSeeds.DEFAULT_DEPOT_LOCATION_URL else loadedStore.depotLocationUrl
                )
                dao.putKv(AppKvEntity(KV_STORE_INFO, PosJsonMapper.storeInfoToJson(upgradedStore)))
            }
        }
        if (dao.getKv(KV_SETTINGS) == null) {
            dao.putKv(AppKvEntity(KV_SETTINGS, PosJsonMapper.settingsToJson(PosSeeds.DEFAULT_SETTINGS)))
        }
        if (dao.getKv(KV_CURRENT_USER_ID) == null) {
            dao.putKv(AppKvEntity(KV_CURRENT_USER_ID, "u_kader"))
        }
    }

    // Cloud Snapshot & Sync Helpers
    suspend fun getProductsSnapshot(): List<TileProduct> = withContext(Dispatchers.IO) {
        dao.getProductsSnapshot().map { it.toModel() }
    }
    suspend fun getUsersSnapshot(): List<StaffUser> = withContext(Dispatchers.IO) {
        dao.getUsersSnapshot().map { it.toModel() }
    }
    suspend fun getRolePoliciesSnapshot(): List<RolePolicy> = withContext(Dispatchers.IO) {
        dao.getRolePoliciesSnapshot().map { it.toModel() }
    }
    suspend fun getCustomersSnapshot(): List<Customer> = withContext(Dispatchers.IO) {
        dao.getCustomersSnapshot().map { it.toModel() }
    }
    suspend fun getSuppliersSnapshot(): List<Supplier> = withContext(Dispatchers.IO) {
        dao.getSuppliersSnapshot().map { it.toModel() }
    }
    suspend fun getCaisseSnapshot(): List<CaisseMovement> = withContext(Dispatchers.IO) {
        dao.getCaisseSnapshot().map { it.toModel() }
    }
    suspend fun getInvoicesSnapshot(): List<Invoice> = withContext(Dispatchers.IO) {
        dao.getInvoicesSnapshot().map { it.toModel() }
    }
    suspend fun getSupplierMovementsSnapshot(): List<SupplierMovement> = withContext(Dispatchers.IO) {
        dao.getSupplierMovementsSnapshot().map { it.toModel() }
    }
    suspend fun getDailyCaisseCountsSnapshot(): List<DailyCaisseCount> = withContext(Dispatchers.IO) {
        dao.getDailyCaisseCountsSnapshot().map { it.toModel() }
    }
    suspend fun getNotificationsSnapshot(): List<DepotNotification> = withContext(Dispatchers.IO) {
        dao.getNotificationsSnapshot().map { it.toModel() }
    }
    suspend fun getStoreInfoSnapshot(): StoreInfo = withContext(Dispatchers.IO) {
        dao.getKv(KV_STORE_INFO)?.let {
            PosJsonMapper.jsonToStoreInfo(it.jsonValue, PosSeeds.DEFAULT_STORE_INFO)
        } ?: PosSeeds.DEFAULT_STORE_INFO
    }
    suspend fun getSettingsSnapshot(): AppSettings = withContext(Dispatchers.IO) {
        dao.getKv(KV_SETTINGS)?.let {
            PosJsonMapper.jsonToSettings(it.jsonValue, PosSeeds.DEFAULT_SETTINGS)
        } ?: PosSeeds.DEFAULT_SETTINGS
    }

    suspend fun getUnreadNotificationIds(): List<String> = withContext(Dispatchers.IO) {
        dao.getNotificationsSnapshot().filter { !it.read }.map { it.id }
    }

    suspend fun replaceProductsFromCloud(items: List<TileProduct>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getProductsSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearProducts()
            dao.insertProducts(next)
        }
    }

    suspend fun replaceInvoicesFromCloud(items: List<Invoice>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getInvoicesSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearInvoices()
            dao.insertInvoices(next)
        }
    }

    suspend fun replaceCustomersFromCloud(items: List<Customer>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getCustomersSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearCustomers()
            dao.insertCustomers(next)
        }
    }

    suspend fun replaceSuppliersFromCloud(items: List<Supplier>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getSuppliersSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearSuppliers()
            dao.insertSuppliers(next)
        }
    }

    suspend fun replaceSupplierMovementsFromCloud(items: List<SupplierMovement>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getSupplierMovementsSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearSupplierMovements()
            dao.insertSupplierMovements(next)
        }
    }

    suspend fun replaceCaisseFromCloud(items: List<CaisseMovement>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getCaisseSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearCaisse()
            dao.insertCaisseMovements(next)
        }
    }

    suspend fun replaceDailyCaisseCountsFromCloud(items: List<DailyCaisseCount>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getDailyCaisseCountsSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearDailyCaisseCounts()
            dao.insertDailyCaisseCounts(next)
        }
    }

    suspend fun replaceUsersFromCloud(items: List<StaffUser>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getUsersSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearUsers()
            dao.insertUsers(next)
        }
    }

    suspend fun replaceRolePoliciesFromCloud(items: List<RolePolicy>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getRolePoliciesSnapshot()
        if (existing.size == next.size && existing.associateBy { it.roleId } == next.associateBy { it.roleId }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearRolePolicies()
            dao.insertRolePolicies(next)
        }
    }

    suspend fun replaceNotificationsFromCloud(items: List<DepotNotification>) = withContext(Dispatchers.IO) {
        val next = items.map { it.toEntity() }
        val existing = dao.getNotificationsSnapshot()
        if (existing.size == next.size && existing.associateBy { it.id } == next.associateBy { it.id }) {
            return@withContext
        }
        db.withTransaction {
            dao.clearNotifications()
            dao.insertNotifications(next)
        }
    }

    suspend fun clearActiveCatalogOnly() = withContext(Dispatchers.IO) {
        val stamp = nowIso()
        val existingIds = dao.getProductsSnapshot().map { it.id }
        db.withTransaction {
            dao.clearProducts()
            dao.putKv(AppKvEntity(KV_EMPTY_CATALOG_RESET_V4, "1"))
            dao.putKv(AppKvEntity(KV_CLEAN_SLATE_V12, "1"))
            dao.putKv(AppKvEntity(KV_LAN_PRODUCT_TS, "{}"))
        }
        val delMap = loadDeletedProductMap()
        existingIds.forEach { delMap[it] = stamp }
        saveDeletedProductMap(delMap)
        bumpSyncRevision()
    }

    suspend fun importCatalogProducts(items: List<TileProduct>, replaceAll: Boolean) = withContext(Dispatchers.IO) {
        fun productKey(p: TileProduct): String {
            val dim = com.example.data.model.formatDimensionSlash(p.dimension).lowercase(Locale.ROOT)
            return listOf(
                p.name.trim().lowercase(Locale.ROOT),
                dim,
                p.usine.trim().lowercase(Locale.ROOT),
                p.finition.trim().lowercase(Locale.ROOT),
                p.choix.trim().lowercase(Locale.ROOT),
                p.pricingUnit.trim().lowercase(Locale.ROOT)
            ).joinToString("|")
        }
        db.withTransaction {
            val existing = dao.getProductsSnapshot().map { it.toModel() }
            val existingByKey = existing.associateBy { productKey(it) }
            if (replaceAll) {
                val merged = items.map { item ->
                    val match = existingByKey[productKey(item)]
                    if (item.image.isBlank() && match != null && match.image.isNotBlank()) {
                        item.copy(image = match.image)
                    } else item
                }
                dao.clearProducts()
                if (merged.isNotEmpty()) {
                    dao.insertProducts(merged.map { it.toEntity() })
                }
            } else {
                val merged = items.map { item ->
                    val match = existingByKey[productKey(item)]
                    if (match != null) {
                        item.copy(
                            id = match.id,
                            image = item.image.ifBlank { match.image }
                        )
                    } else item
                }
                if (merged.isNotEmpty()) {
                    dao.insertProducts(merged.map { it.toEntity() })
                }
            }
            dao.putKv(AppKvEntity(KV_EMPTY_CATALOG_RESET_V4, "1"))
        }
        // One-time seed of the 3 registered principal favorite clients:
        // Showroom Ihab, Showroom Zohir, and REV (Revendeur).
        // (Client Comptoir is always walk-in and never saved as a customer record.)
        if (dao.getKv(KV_SEED_PRINCIPAL_CLIENTS_V1) == null) {
            val existingCustomers = dao.getCustomersSnapshot()
            val existingNormNames = existingCustomers.map { it.nom.trim().lowercase(Locale.ROOT) }.toSet()
            PosSeeds.PRINCIPAL_FAVORITE_CUSTOMERS.forEach { principal ->
                val norm = principal.nom.trim().lowercase(Locale.ROOT)
                val byId = existingCustomers.find { it.id == principal.id }
                if (byId == null && norm !in existingNormNames) {
                    dao.upsertCustomer(principal.toEntity())
                } else if (byId != null && !byId.isFavorite) {
                    dao.upsertCustomer(byId.copy(isFavorite = true))
                }
            }
            dao.putKv(AppKvEntity(KV_SEED_PRINCIPAL_CLIENTS_V1, "1"))
        }
    }

    // Cart & Free Lines
    suspend fun getCartSnapshot(): List<CartItem> = withContext(Dispatchers.IO) {
        dao.getKv(KV_CART)?.let { PosJsonMapper.jsonToCartItems(it.jsonValue) } ?: emptyList()
    }

    suspend fun saveCart(items: List<CartItem>) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_CART, PosJsonMapper.cartItemsToJson(items)))
    }

    suspend fun saveFreeLines(lines: List<FreeLineItem>) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_FREE_LINES, PosJsonMapper.freeLinesToJson(lines)))
    }

    suspend fun clearCartAndFreeLines() = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.putKv(AppKvEntity(KV_CART, "[]"))
            dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
        }
    }

    suspend fun getHeldCartsSnapshot(): List<HeldCart> = withContext(Dispatchers.IO) {
        dao.getKv(KV_HELD_CARTS)?.let { PosJsonMapper.jsonToHeldCarts(it.jsonValue) } ?: emptyList()
    }

    suspend fun saveHeldCarts(carts: List<HeldCart>) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_HELD_CARTS, PosJsonMapper.heldCartsToJson(carts)))
    }

    suspend fun nextInvoiceReference(prefix: String, sellerName: String): String = withContext(Dispatchers.IO) {
        val dateCode = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val sellerTag = sellerName
            .uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(2)
            .ifBlank { "V1" }
        var seq = 1
        db.withTransaction {
            val saved = dao.getKv(KV_INVOICE_SEQ_COUNTER)?.jsonValue?.toIntOrNull() ?: 0
            val existingCount = dao.countInvoices()
            seq = maxOf(saved, existingCount) + 1
            dao.putKv(AppKvEntity(KV_INVOICE_SEQ_COUNTER, seq.toString()))
        }
        "$prefix-$dateCode-$sellerTag-${seq.toString().padStart(3, '0')}"
    }

    // Products
    suspend fun adjustProductStock(productId: String, delta: Int): Int? = withContext(Dispatchers.IO) {
        dao.adjustProductStock(productId, delta)
        markProductsTouchedLocked(listOf(productId))
        bumpSyncRevision()
        val updated = dao.getProductsSnapshot().find { it.id == productId }?.toModel()
        if (updated != null) pushCloudAsync { cloudSync.pushProduct(updated) }
        updated?.stock
    }

    suspend fun setProductStock(productId: String, stock: Int): Int = withContext(Dispatchers.IO) {
        val safeStock = stock.coerceAtLeast(0)
        dao.setProductStock(productId, safeStock)
        markProductsTouchedLocked(listOf(productId))
        bumpSyncRevision()
        val updated = dao.getProductsSnapshot().find { it.id == productId }?.toModel()
        if (updated != null) pushCloudAsync { cloudSync.pushProduct(updated) }
        safeStock
    }

    suspend fun upsertProduct(product: TileProduct) = withContext(Dispatchers.IO) {
        dao.upsertProduct(product.toEntity())
        markProductsTouchedLocked(listOf(product.id))
        bumpSyncRevision()
        pushCloudAsync { cloudSync.pushProduct(product) }
    }

    suspend fun updateProductPhoto(productId: String, imagePath: String): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getProductsSnapshot().find { it.id == productId } ?: return@withContext false
        val updated = current.copy(image = imagePath.trim())
        dao.upsertProduct(updated)
        markProductsTouchedLocked(listOf(productId))
        bumpSyncRevision()
        pushCloudAsync { cloudSync.pushProduct(updated.toModel()) }
        true
    }

    suspend fun deleteProduct(productId: String) = withContext(Dispatchers.IO) {
        dao.deleteProductById(productId)
        markProductDeletedLocked(productId)
        bumpSyncRevision()
        pushCloudAsync { cloudSync.deleteProduct(productId) }
    }

    // Invoices
    suspend fun saveNewInvoice(invoice: Invoice): SaleCommitResult = withContext(Dispatchers.IO) {
        var createdCaisse: CaisseMovement? = null
        var updatedCustomer: Customer? = null
        val updatedStocks = mutableMapOf<String, Int>()
        val extraNotifications = mutableListOf<DepotNotification>()
        lateinit var createdNotification: DepotNotification

        val stockDeltas = mutableMapOf<String, Int>()
        val touchedProductsForCloud = mutableListOf<TileProduct>()
        db.withTransaction {
            dao.upsertInvoice(invoice.toEntity())
            // Deduct sold stock for catalog items so Phone <-> PC stock stays live-synchronized
            if (invoice.isRealSale) {
                val prodMap = dao.getProductsSnapshot().associateBy { it.id }.toMutableMap()
                invoice.articles.forEach { line ->
                    if (line.productId.isBlank() || line.productId.startsWith("onetime_")) return@forEach
                    val existing = prodMap[line.productId] ?: return@forEach
                    val qtyDeduct = if (existing.pricingUnit == "piece" || line.isSoldByPiece) {
                        if (line.pieces > 0) line.pieces else line.cartons
                    } else {
                        itemStockCartons(line)
                    }
                    if (qtyDeduct > 0) {
                        val nextStock = (existing.stock - qtyDeduct).coerceAtLeast(0)
                        val updatedEnt = existing.copy(stock = nextStock)
                        dao.upsertProduct(updatedEnt)
                        prodMap[line.productId] = updatedEnt
                        updatedStocks[line.productId] = nextStock
                        stockDeltas[line.productId] = -qtyDeduct
                    }
                }
                updatedStocks.keys.forEach { pid ->
                    prodMap[pid]?.toModel()?.let { touchedProductsForCloud += it }
                }
            }
            if (invoice.montantPaye > 0) {
                val caisse = CaisseMovement(
                    id = "caisse_${System.currentTimeMillis()}_${shortId()}",
                    date = nowIso(),
                    type = "entree",
                    motif = "Vente #${invoice.reference} (${invoice.magasin}) - ${invoice.client.nom}",
                    montant = invoice.montantPaye,
                    auteur = invoice.vendeur,
                    referenceFacture = invoice.reference
                )
                dao.insertCaisseMovement(caisse.toEntity())
                createdCaisse = caisse
            }
            val clientId = invoice.client.id
            if (!clientId.isNullOrBlank() && !com.example.data.model.isClientComptoir(invoice.client.nom, clientId)) {
                val existing = dao.getCustomersSnapshot().find { it.id == clientId }
                if (existing != null && !com.example.data.model.isClientComptoir(existing.nom, existing.id)) {
                    val unpaid = (invoice.totalNet - invoice.montantPaye).coerceAtLeast(0.0)
                    val nextCustEntity = existing.copy(
                        dette = existing.dette + unpaid,
                        totalAchats = existing.totalAchats + invoice.totalNet
                    )
                    dao.upsertCustomer(nextCustEntity)
                    updatedCustomer = nextCustEntity.toModel()
                }
            }
            val m2Total = invoice.articles.sumOf { it.m2Total }
            val cartonsTotal = invoice.articles.sumOf { it.cartons }
            val summary = invoice.articles.joinToString(", ") {
                val isPlintheCrt = com.example.data.model.isPlintheCartonDimension(it.dimension)
                val isExactM2 = !it.isSoldByPiece && !isPlintheCrt && it.cartons == 0 && it.pieces == 0 && it.m2Total > 0.0
                when {
                    it.isSoldByPiece && it.cartons == 0 -> "${it.pieces}p ${it.name}"
                    isExactM2 -> "${formatM2(it.m2Total)}m² ${it.name}"
                    isPlintheCrt || it.m2Total <= 0.0 -> "${it.cartons} ctn ${it.name}"
                    else -> {
                        val pcsTag = if (it.pieces > 0) "+${it.pieces}p" else ""
                        "${it.cartons} ctn$pcsTag ${it.name} (${formatM2(it.m2Total)}m²)"
                    }
                }
            }.ifBlank {
                invoice.lignesLibres.joinToString(", ") { "${it.quantite} ${it.unite} ${it.designation}" }
            }.take(980)
            val notif = DepotNotification(
                id = "notif_${System.currentTimeMillis()}_${shortId()}",
                invoiceId = sanitizeRuleId(invoice.id, "inv_${shortId()}"),
                reference = "[VENTE] ${invoice.reference}".take(60),
                date = nowIso(),
                vendeur = invoice.vendeur.take(80),
                magasin = invoice.magasin.take(80),
                client = invoice.client.nom.take(120),
                clientTel = invoice.client.tel.take(40),
                totalNet = invoice.totalNet.coerceAtLeast(0.0),
                m2Total = m2Total.coerceAtLeast(0.0),
                cartonsTotal = cartonsTotal.coerceAtLeast(0),
                articlesSummary = summary,
                read = false
            )
            dao.insertNotification(notif.toEntity())
            createdNotification = notif
            dao.putKv(AppKvEntity(KV_CART, "[]"))
            dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
        }
        if (invoice.isRealSale) {
            markInvoiceStockAppliedLocked(invoice.id)
        }
        if (touchedProductsForCloud.isNotEmpty()) {
            markProductsTouchedLocked(touchedProductsForCloud.map { it.id })
        }
        updatedCustomer?.let { markCustomersTouchedLocked(listOf(it.id)) }
        bumpSyncRevision()
        pushCloudAsync {
            val storeInfo = getStoreInfoSnapshot()
            DailyArchivePdfManager.archiveInvoicePdf(context, invoice, storeInfo)
            DailyArchivePdfManager.generateDailyEtatDesSoldesPdf(
                context = context,
                storeInfo = storeInfo,
                invoices = getInvoicesSnapshot(),
                customers = getCustomersSnapshot(),
                suppliers = getSuppliersSnapshot(),
                caisseMovements = getCaisseSnapshot()
            )
        }
        SaleCommitResult(
            invoice = invoice,
            caisseMovement = createdCaisse,
            updatedCustomer = updatedCustomer,
            notification = createdNotification,
            updatedProductStocks = updatedStocks,
            extraNotifications = extraNotifications,
            stockDeltas = stockDeltas
        )
    }

    suspend fun updateExistingInvoice(
        previousInvoice: Invoice,
        updatedInvoice: Invoice,
        editorName: String
    ): SaleCommitResult = withContext(Dispatchers.IO) {
        var caisseDiff: CaisseMovement? = null
        var updatedCustomer: Customer? = null
        val updatedStocks = mutableMapOf<String, Int>()
        val extraNotifications = mutableListOf<DepotNotification>()
        lateinit var modifNotification: DepotNotification

        val stockDeltas = mutableMapOf<String, Int>()
        db.withTransaction {
            if (previousInvoice.isDevis && updatedInvoice.isDevis) {
                dao.upsertInvoice(updatedInvoice.toEntity())
                modifNotification = DepotNotification(
                    id = "notif_${System.currentTimeMillis()}_${shortId()}",
                    invoiceId = sanitizeRuleId(updatedInvoice.id, "dev_${shortId()}"),
                    reference = "[DEVIS] ${updatedInvoice.reference}".take(60),
                    date = nowIso(),
                    vendeur = editorName.take(80),
                    magasin = updatedInvoice.magasin.take(80),
                    client = updatedInvoice.client.nom.take(120),
                    clientTel = updatedInvoice.client.tel.take(40),
                    totalNet = updatedInvoice.totalNet.coerceAtLeast(0.0),
                    m2Total = updatedInvoice.articles.sumOf { it.m2Total }.coerceAtLeast(0.0),
                    cartonsTotal = updatedInvoice.articles.sumOf { it.cartons }.coerceAtLeast(0),
                    articlesSummary = "Devis #${updatedInvoice.reference} mis à jour par $editorName".take(980),
                    read = false
                )
                dao.insertNotification(modifNotification.toEntity())
                dao.putKv(AppKvEntity(KV_CART, "[]"))
                dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
                return@withTransaction
            }

            // Inventory quantities are not tracked in Casaceram showroom mode — skip stock mutation on invoice edits.

            val prevPaid = if (previousInvoice.isDevis) 0.0 else previousInvoice.montantPaye
            val nextPaid = if (updatedInvoice.isDevis) 0.0 else updatedInvoice.montantPaye
            val payDelta = nextPaid - prevPaid
            if (kotlin.math.abs(payDelta) >= 1.0) {
                val mov = CaisseMovement(
                    id = "caisse_${System.currentTimeMillis()}_${shortId()}",
                    date = nowIso(),
                    type = if (payDelta > 0) "entree" else "sortie",
                    motif = "Ajustement facture #${updatedInvoice.reference} par $editorName",
                    montant = kotlin.math.abs(payDelta),
                    auteur = editorName,
                    referenceFacture = updatedInvoice.reference
                )
                dao.insertCaisseMovement(mov.toEntity())
                caisseDiff = mov
            }

            // Reconcile customer debt & totalAchats even when the invoice is reassigned to a different client
            // (NEVER persist or carry over debt for Client Comptoir!)
            val prevCustId = if (previousInvoice.isDevis || com.example.data.model.isClientComptoir(previousInvoice.client.nom, previousInvoice.client.id)) null else previousInvoice.client.id
            val nextCustId = if (updatedInvoice.isDevis || com.example.data.model.isClientComptoir(updatedInvoice.client.nom, updatedInvoice.client.id)) null else updatedInvoice.client.id
            val prevUnpaid = if (previousInvoice.isDevis) 0.0 else (previousInvoice.totalNet - previousInvoice.montantPaye).coerceAtLeast(0.0)
            val nextUnpaid = if (updatedInvoice.isDevis) 0.0 else (updatedInvoice.totalNet - updatedInvoice.montantPaye).coerceAtLeast(0.0)

            if (!prevCustId.isNullOrBlank() && prevCustId == nextCustId) {
                val existing = dao.getCustomersSnapshot().find { it.id == prevCustId }
                if (existing != null) {
                    val nextCust = existing.copy(
                        dette = (existing.dette + (nextUnpaid - prevUnpaid)).coerceAtLeast(0.0),
                        totalAchats = (existing.totalAchats + (updatedInvoice.totalNet - previousInvoice.totalNet)).coerceAtLeast(0.0)
                    )
                    dao.upsertCustomer(nextCust)
                    updatedCustomer = nextCust.toModel()
                }
            } else {
                if (!prevCustId.isNullOrBlank()) {
                    val prevCust = dao.getCustomersSnapshot().find { it.id == prevCustId }
                    if (prevCust != null) {
                        val reverted = prevCust.copy(
                            dette = (prevCust.dette - prevUnpaid).coerceAtLeast(0.0),
                            totalAchats = (prevCust.totalAchats - previousInvoice.totalNet).coerceAtLeast(0.0)
                        )
                        dao.upsertCustomer(reverted)
                    }
                }
                if (!nextCustId.isNullOrBlank()) {
                    val nextCustExisting = dao.getCustomersSnapshot().find { it.id == nextCustId }
                    if (nextCustExisting != null) {
                        val applied = nextCustExisting.copy(
                            dette = (nextCustExisting.dette + nextUnpaid).coerceAtLeast(0.0),
                            totalAchats = (nextCustExisting.totalAchats + updatedInvoice.totalNet).coerceAtLeast(0.0)
                        )
                        dao.upsertCustomer(applied)
                        updatedCustomer = applied.toModel()
                    }
                }
            }

            dao.upsertInvoice(updatedInvoice.toEntity())
            val m2Total = updatedInvoice.articles.sumOf { it.m2Total }
            val cartonsTotal = updatedInvoice.articles.sumOf { it.cartons }
            val itemsStr = updatedInvoice.articles.joinToString(", ") {
                val isPlintheCrt = com.example.data.model.isPlintheCartonDimension(it.dimension)
                val isExactM2 = !it.isSoldByPiece && !isPlintheCrt && it.cartons == 0 && it.pieces == 0 && it.m2Total > 0.0
                when {
                    it.isSoldByPiece && it.cartons == 0 -> "${it.pieces}p ${it.name}"
                    isExactM2 -> "${formatM2(it.m2Total)}m² ${it.name}"
                    isPlintheCrt || it.m2Total <= 0.0 -> "${it.cartons} ctn ${it.name}"
                    else -> {
                        val pcsTag = if (it.pieces > 0) "+${it.pieces}p" else ""
                        "${it.cartons} ctn$pcsTag ${it.name}"
                    }
                }
            }.ifBlank { "Lignes diverses" }
            val diffNote = "Modifiée par $editorName (Ancien: ${previousInvoice.totalNet.toInt()} DA -> Nouveau: ${updatedInvoice.totalNet.toInt()} DA) • $itemsStr"

            modifNotification = DepotNotification(
                id = "notif_${System.currentTimeMillis()}_${shortId()}",
                invoiceId = sanitizeRuleId(updatedInvoice.id, "inv_${shortId()}"),
                reference = "[MODIF] ${updatedInvoice.reference}".take(60),
                date = nowIso(),
                vendeur = editorName.take(80),
                magasin = updatedInvoice.magasin.take(80),
                client = updatedInvoice.client.nom.take(120),
                clientTel = updatedInvoice.client.tel.take(40),
                totalNet = updatedInvoice.totalNet.coerceAtLeast(0.0),
                m2Total = m2Total.coerceAtLeast(0.0),
                cartonsTotal = cartonsTotal.coerceAtLeast(0),
                articlesSummary = diffNote.take(980),
                read = false
            )
            dao.insertNotification(modifNotification.toEntity())
            dao.putKv(AppKvEntity(KV_CART, "[]"))
            dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
        }

        updatedCustomer?.let { markCustomersTouchedLocked(listOf(it.id)) }
        bumpSyncRevision()
        pushCloudAsync {
            cloudSync.pushInvoice(updatedInvoice)
            caisseDiff?.let { cloudSync.pushCaisseMovement(it) }
            updatedCustomer?.let { cloudSync.pushCustomer(it) }
            val storeInfo = getStoreInfoSnapshot()
            DailyArchivePdfManager.archiveInvoicePdf(context, updatedInvoice, storeInfo)
            DailyArchivePdfManager.generateDailyEtatDesSoldesPdf(
                context = context,
                storeInfo = storeInfo,
                invoices = getInvoicesSnapshot(),
                customers = getCustomersSnapshot(),
                suppliers = getSuppliersSnapshot(),
                caisseMovements = getCaisseSnapshot()
            )
        }
        SaleCommitResult(
            invoice = updatedInvoice,
            caisseMovement = caisseDiff,
            updatedCustomer = updatedCustomer,
            notification = modifNotification,
            updatedProductStocks = updatedStocks,
            extraNotifications = extraNotifications,
            stockDeltas = stockDeltas
        )
    }

    suspend fun deleteInvoiceWithReconcile(
        invoiceId: String,
        actorName: String
    ): DeleteInvoiceCommitResult = withContext(Dispatchers.IO) {
        val restoredStocks = mutableMapOf<String, Int>()
        val restoredDeltas = mutableMapOf<String, Int>()
        var updatedCustomer: Customer? = null
        var notif: DepotNotification? = null

        val restoredProductsForCloud = mutableListOf<TileProduct>()
        var createdReverseCaisse: CaisseMovement? = null
        db.withTransaction {
            val inv = dao.getInvoiceById(invoiceId)?.toModel()
            if (inv != null) {
                if (!inv.isDevis && !inv.isCancelled) {
                    if (inv.isRealSale) {
                        val prodMap = dao.getProductsSnapshot().associateBy { it.id }.toMutableMap()
                        inv.articles.forEach { line ->
                            if (line.productId.isBlank() || line.productId.startsWith("onetime_")) return@forEach
                            val existing = prodMap[line.productId] ?: return@forEach
                            val qtyRestore = if (existing.pricingUnit == "piece" || line.isSoldByPiece) {
                                if (line.pieces > 0) line.pieces else line.cartons
                            } else {
                                itemStockCartons(line)
                            }
                            if (qtyRestore > 0) {
                                val nextStock = (existing.stock + qtyRestore).coerceAtLeast(0)
                                val updatedEnt = existing.copy(stock = nextStock)
                                dao.upsertProduct(updatedEnt)
                                prodMap[line.productId] = updatedEnt
                                restoredStocks[line.productId] = nextStock
                                restoredDeltas[line.productId] = qtyRestore
                            }
                        }
                        restoredStocks.keys.forEach { pid ->
                            prodMap[pid]?.toModel()?.let { restoredProductsForCloud += it }
                        }
                    }
                    // Reverse paid cash in Caisse so cash drawer stays 100% accurate
                    if (inv.montantPaye > 0.01) {
                        val reverseMov = CaisseMovement(
                            id = "caisse_rev_${System.currentTimeMillis()}_${shortId()}",
                            date = nowIso(),
                            type = if (inv.isAvoir) "entree" else "sortie",
                            motif = "Annulation #${inv.reference} (${inv.client.nom}) par $actorName",
                            montant = inv.montantPaye,
                            auteur = actorName,
                            referenceFacture = inv.reference
                        )
                        dao.insertCaisseMovement(reverseMov.toEntity())
                        createdReverseCaisse = reverseMov
                    }
                    val custId = inv.client.id
                    if (!custId.isNullOrBlank() && !com.example.data.model.isClientComptoir(inv.client.nom, custId)) {
                        val cust = dao.getCustomersSnapshot().find { it.id == custId }
                        if (cust != null) {
                            val unpaid = (inv.totalNet - inv.montantPaye).coerceAtLeast(0.0)
                            val nextCust = if (inv.isAvoir) {
                                cust.copy(dette = (cust.dette + unpaid).coerceAtLeast(0.0))
                            } else {
                                cust.copy(
                                    dette = (cust.dette - unpaid).coerceAtLeast(0.0),
                                    totalAchats = (cust.totalAchats - inv.totalNet).coerceAtLeast(0.0)
                                )
                            }
                            dao.upsertCustomer(nextCust)
                            updatedCustomer = nextCust.toModel()
                        }
                    }
                }
                val created = DepotNotification(
                    id = "notif_${System.currentTimeMillis()}_${shortId()}",
                    invoiceId = sanitizeRuleId(inv.id, "del_${shortId()}"),
                    reference = "[SUPPR] ${inv.reference}".take(60),
                    date = nowIso(),
                    vendeur = actorName.take(80),
                    magasin = inv.magasin.take(80),
                    client = inv.client.nom.take(120),
                    clientTel = inv.client.tel.take(40),
                    totalNet = inv.totalNet.coerceAtLeast(0.0),
                    m2Total = inv.articles.sumOf { it.m2Total }.coerceAtLeast(0.0),
                    cartonsTotal = inv.articles.sumOf { it.cartons }.coerceAtLeast(0),
                    articlesSummary = if (inv.isDevis) {
                        "Devis #${inv.reference} supprimé par $actorName"
                    } else {
                        "Facture #${inv.reference} supprimée par $actorName (Stock & Caisse restitués)"
                    }.take(980),
                    read = false
                )
                dao.insertNotification(created.toEntity())
                notif = created
            }
            dao.deleteInvoiceById(invoiceId)
        }
        markInvoiceStockRevertedLocked(invoiceId)
        if (restoredProductsForCloud.isNotEmpty()) markProductsTouchedLocked(restoredProductsForCloud.map { it.id })
        updatedCustomer?.let { markCustomersTouchedLocked(listOf(it.id)) }
        bumpSyncRevision()
        DeleteInvoiceCommitResult(
            restoredProductStocks = restoredStocks,
            restoredStockDeltas = restoredDeltas,
            updatedCustomer = updatedCustomer,
            notification = notif
        )
    }

    suspend fun cancelInvoiceWithReconcile(
        invoiceId: String,
        actorName: String
    ): Boolean = withContext(Dispatchers.IO) {
        var didCancel = false
        val restoredProductIds = mutableListOf<String>()
        var updatedCustomerId: String? = null
        db.withTransaction {
            val inv = dao.getInvoiceById(invoiceId)?.toModel() ?: return@withTransaction
            if (inv.isCancelled) return@withTransaction
            if (!inv.isDevis) {
                if (inv.isRealSale) {
                    val prodMap = dao.getProductsSnapshot().associateBy { it.id }.toMutableMap()
                    inv.articles.forEach { line ->
                        if (line.productId.isBlank() || line.productId.startsWith("onetime_")) return@forEach
                        val existing = prodMap[line.productId] ?: return@forEach
                        val qtyRestore = if (existing.pricingUnit == "piece" || line.isSoldByPiece) {
                            if (line.pieces > 0) line.pieces else line.cartons
                        } else {
                            itemStockCartons(line)
                        }
                        if (qtyRestore > 0) {
                            val nextStock = (existing.stock + qtyRestore).coerceAtLeast(0)
                            val updatedEnt = existing.copy(stock = nextStock)
                            dao.upsertProduct(updatedEnt)
                            prodMap[line.productId] = updatedEnt
                            restoredProductIds += line.productId
                        }
                    }
                }
                if (inv.montantPaye > 0.01) {
                    val reverseMov = CaisseMovement(
                        id = "caisse_ann_${System.currentTimeMillis()}_${shortId()}",
                        date = nowIso(),
                        type = if (inv.isAvoir) "entree" else "sortie",
                        motif = "Annulation facture #${inv.reference} (${inv.client.nom}) par $actorName",
                        montant = inv.montantPaye,
                        auteur = actorName,
                        referenceFacture = inv.reference
                    )
                    dao.insertCaisseMovement(reverseMov.toEntity())
                }
                val custId = inv.client.id
                if (!custId.isNullOrBlank() && !com.example.data.model.isClientComptoir(inv.client.nom, custId)) {
                    val cust = dao.getCustomersSnapshot().find { it.id == custId }
                    if (cust != null) {
                        val unpaid = (inv.totalNet - inv.montantPaye).coerceAtLeast(0.0)
                        val nextCust = if (inv.isAvoir) {
                            cust.copy(dette = (cust.dette + unpaid).coerceAtLeast(0.0))
                        } else {
                            cust.copy(
                                dette = (cust.dette - unpaid).coerceAtLeast(0.0),
                                totalAchats = (cust.totalAchats - inv.totalNet).coerceAtLeast(0.0)
                            )
                        }
                        dao.upsertCustomer(nextCust)
                        updatedCustomerId = nextCust.id
                    }
                }
            }
            val cancelTag = "[ANNULÉE par $actorName le ${nowIso().take(10)}]"
            val cancelledInv = inv.copy(
                statut = "Annulée",
                montantPaye = 0.0,
                resteAPayer = 0.0,
                notes = if (inv.notes.isBlank()) cancelTag else "$cancelTag ${inv.notes}"
            )
            dao.upsertInvoice(cancelledInv.toEntity())
            val notif = DepotNotification(
                id = "notif_${System.currentTimeMillis()}_${shortId()}",
                invoiceId = sanitizeRuleId(inv.id, "ann_${shortId()}"),
                reference = "[ANNULÉE] ${inv.reference}".take(60),
                date = nowIso(),
                vendeur = actorName.take(80),
                magasin = inv.magasin.take(80),
                client = inv.client.nom.take(120),
                clientTel = inv.client.tel.take(40),
                totalNet = inv.totalNet.coerceAtLeast(0.0),
                m2Total = inv.articles.sumOf { it.m2Total }.coerceAtLeast(0.0),
                cartonsTotal = inv.articles.sumOf { it.cartons }.coerceAtLeast(0),
                articlesSummary = "Facture #${inv.reference} annulée par $actorName (Stock & Caisse restitués)".take(980),
                read = false
            )
            dao.insertNotification(notif.toEntity())
            didCancel = true
        }
        if (didCancel) {
            markInvoiceStockRevertedLocked(invoiceId)
            if (restoredProductIds.isNotEmpty()) markProductsTouchedLocked(restoredProductIds.distinct())
            updatedCustomerId?.let { markCustomersTouchedLocked(listOf(it)) }
            bumpSyncRevision()
        }
        didCancel
    }

    suspend fun saveDevis(devis: Invoice): Invoice = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.upsertInvoice(devis.toEntity())
            dao.putKv(AppKvEntity(KV_CART, "[]"))
            dao.putKv(AppKvEntity(KV_FREE_LINES, "[]"))
        }
        bumpSyncRevision()
        pushCloudAsync { cloudSync.pushInvoice(devis) }
        devis
    }

    suspend fun convertDevisToInvoice(
        devisId: String,
        newReference: String,
        modePaiement: String,
        montantPaye: Double,
        actorName: String
    ): SaleCommitResult? = withContext(Dispatchers.IO) {
        val devis = dao.getInvoiceById(devisId)?.toModel() ?: return@withContext null
        val cleanPaye = when {
            modePaiement == "Crédit" -> 0.0
            kotlin.math.abs(devis.totalNet - montantPaye) < 1.0 && montantPaye >= kotlin.math.floor(devis.totalNet) -> devis.totalNet
            else -> montantPaye.coerceIn(0.0, devis.totalNet)
        }
        val reste = ((devis.totalNet - cleanPaye).coerceAtLeast(0.0) * 100.0).toLong() / 100.0
        val statut = when {
            reste <= 0.01 -> "Payé"
            cleanPaye > 0.0 -> "Partiel"
            else -> "Crédit"
        }
        val converted = devis.copy(
            id = "inv_${System.currentTimeMillis()}_${shortId()}",
            reference = newReference,
            date = nowIso(),
            vendeur = devis.vendeur.ifBlank { actorName },
            modePaiement = modePaiement,
            montantPaye = cleanPaye,
            resteAPayer = reste,
            statut = statut,
            notes = listOf(devis.notes.trim(), "Converti depuis ${devis.reference}").filter { it.isNotBlank() }.joinToString(" • ")
        )
        val result = saveNewInvoice(converted)
        dao.deleteInvoiceById(devisId)
        result
    }

    suspend fun recordInvoiceReturn(
        invoiceId: String,
        returnedCartonsByItemId: Map<String, Int>,
        refundMode: String, // "Espèces" | "Crédit"
        actorName: String,
        avoirReference: String
    ): Invoice? = withContext(Dispatchers.IO) {
        val original = dao.getInvoiceById(invoiceId)?.toModel() ?: return@withContext null
        if (!original.isRealSale) return@withContext null
        val returnedItems = mutableListOf<CartItem>()
        var refundTotal = 0.0
        val updatedOriginalItems = original.articles.map { item ->
            val req = (returnedCartonsByItemId[item.id] ?: 0).coerceIn(0, item.returnableCartons)
            if (req <= 0) {
                item
            } else {
                val isPlintheCrt = com.example.data.model.isPlintheCartonDimension(item.dimension)
                val lineM2 = if (isPlintheCrt || item.isSoldByPiece) 0.0 else ((req * item.m2Carton) * 100.0).toLong() / 100.0
                val lineAmount = if (isPlintheCrt) {
                    ((req * item.prixUnitaire) * 100.0).toLong() / 100.0
                } else {
                    ((lineM2 * item.prixUnitaire) * 100.0).toLong() / 100.0
                }
                refundTotal += lineAmount
                returnedItems += item.copy(
                    id = "ret_${item.id}_${shortId()}",
                    cartons = req,
                    pieces = 0,
                    m2Total = lineM2,
                    sousTotal = lineAmount,
                    deliveredCartons = req,
                    returnedCartons = 0
                )
                item.copy(returnedCartons = item.returnedCartons + req)
            }
        }
        if (returnedItems.isEmpty() || refundTotal <= 0.0) return@withContext null
        val cleanRefund = (refundTotal * 100.0).toLong() / 100.0
        val cashRefund = if (refundMode == "Espèces") cleanRefund else 0.0
        val creditDeduct = if (refundMode == "Crédit") cleanRefund else 0.0

        val avoirInvoice = Invoice(
            id = "avr_${System.currentTimeMillis()}_${shortId()}",
            reference = avoirReference,
            date = nowIso(),
            vendeur = actorName,
            vendeurTel = original.vendeurTel,
            magasin = original.magasin,
            client = original.client,
            articles = returnedItems,
            lignesLibres = emptyList(),
            totalBrut = cleanRefund,
            remise = 0.0,
            totalNet = cleanRefund,
            montantPaye = cashRefund,
            resteAPayer = creditDeduct,
            modePaiement = if (refundMode == "Espèces") "Remboursement Espèces" else "Avoir sur Crédit",
            statut = "Avoir",
            notes = "Retour sur facture #${original.reference}",
            destination = original.destination
        )

        db.withTransaction {
            // 1. Update original invoice with returned counts
            dao.upsertInvoice(original.copy(articles = updatedOriginalItems).toEntity())
            // 2. Save Avoir document
            dao.upsertInvoice(avoirInvoice.toEntity())
            // 3. Restock returned cartons
            returnedItems.forEach { retItem ->
                if (!retItem.productId.startsWith("onetime_") && retItem.cartons > 0) {
                    dao.adjustProductStock(retItem.productId, retItem.cartons)
                }
            }
            // 4. Refund Caisse or deduct from Client debt
            if (cashRefund > 0.0) {
                val mov = CaisseMovement(
                    id = "caisse_avr_${System.currentTimeMillis()}_${shortId()}",
                    date = nowIso(),
                    type = "sortie",
                    motif = "Retour / Avoir #${avoirReference} (Facture #${original.reference}) - ${original.client.nom}",
                    montant = cashRefund,
                    auteur = actorName,
                    referenceFacture = avoirReference
                )
                dao.insertCaisseMovement(mov.toEntity())
            }
            val custId = original.client.id
            if (creditDeduct > 0.0 && !custId.isNullOrBlank()) {
                val cust = dao.getCustomersSnapshot().find { it.id == custId }
                if (cust != null) {
                    dao.upsertCustomer(cust.copy(dette = (cust.dette - creditDeduct).coerceAtLeast(0.0)))
                }
            }
            // 5. Notify Admin
            val notif = DepotNotification(
                id = "notif_avr_${System.currentTimeMillis()}_${shortId()}",
                invoiceId = sanitizeRuleId(avoirInvoice.id, "avr_${shortId()}"),
                reference = "[AVOIR] $avoirReference".take(60),
                date = nowIso(),
                vendeur = actorName.take(80),
                magasin = original.magasin.take(80),
                client = original.client.nom.take(120),
                clientTel = original.client.tel.take(40),
                totalNet = cleanRefund,
                m2Total = returnedItems.sumOf { it.m2Total },
                cartonsTotal = returnedItems.sumOf { it.cartons },
                articlesSummary = "Retour ${returnedItems.sumOf { it.cartons }} crt sur #${original.reference} (${avoirInvoice.modePaiement})".take(980),
                read = false
            )
            dao.insertNotification(notif.toEntity())
        }
        avoirInvoice
    }

    suspend fun updateInvoiceDelivery(
        invoiceId: String,
        deliveredByItemId: Map<String, Int>
    ): Invoice? = withContext(Dispatchers.IO) {
        val inv = dao.getInvoiceById(invoiceId)?.toModel() ?: return@withContext null
        val updatedArticles = inv.articles.map { item ->
            val nextDelivered = deliveredByItemId[item.id]
            if (nextDelivered != null) {
                item.copy(deliveredCartons = nextDelivered.coerceIn(0, item.returnableCartons))
            } else {
                item
            }
        }
        val updated = inv.copy(articles = updatedArticles)
        dao.upsertInvoice(updated.toEntity())
        updated
    }

    suspend fun recordStockNotification(
        product: TileProduct,
        detail: String,
        actorName: String,
        site: String,
        isAlert: Boolean = false
    ): DepotNotification = withContext(Dispatchers.IO) {
        val tag = if (isAlert || product.stock <= 5) "[ALERTE]" else "[STOCK]"
        val notif = DepotNotification(
            id = "notif_${System.currentTimeMillis()}_${shortId()}",
            invoiceId = sanitizeRuleId(product.id, "prod_${shortId()}"),
            reference = "$tag ${product.name}".take(60),
            date = nowIso(),
            vendeur = actorName.take(80),
            magasin = site.take(80),
            client = "${product.usine} • ${product.dimension}".take(120),
            clientTel = "",
            totalNet = product.prix.coerceAtLeast(0.0),
            m2Total = (product.stock.coerceAtLeast(0) * product.m2Carton).coerceAtLeast(0.0),
            cartonsTotal = product.stock.coerceAtLeast(0),
            articlesSummary = detail.take(980),
            read = false
        )
        dao.insertNotification(notif.toEntity())
        notif
    }

    suspend fun recordDepotDispoRequest(
        product: TileProduct,
        actorName: String,
        site: String
    ): DepotNotification = withContext(Dispatchers.IO) {
        val notif = DepotNotification(
            id = "notif_${System.currentTimeMillis()}_${shortId()}",
            invoiceId = sanitizeRuleId(product.id, "dispo_${shortId()}"),
            reference = "[DISPO] ${product.name}".take(60),
            date = nowIso(),
            vendeur = actorName.take(80),
            magasin = site.take(80),
            client = "Demande Dispo Dépôt • ${product.usine}".take(120),
            clientTel = "",
            totalNet = product.prix.coerceAtLeast(0.0),
            m2Total = 0.0,
            cartonsTotal = 0,
            articlesSummary = "Vérification disponibilité demandée par $actorName ($site) pour ${product.name} (${product.dimension} • ${product.finition} • ${product.usine})".take(980),
            read = false
        )
        dao.insertNotification(notif.toEntity())
        notif
    }

    private fun buildLowStockAlert(
        product: TileProduct,
        actor: String,
        site: String
    ): DepotNotification {
        val statusText = if (product.stock <= 0) "RUPTURE DE STOCK (${product.stock} ctn)" else "STOCK CRITIQUE (${product.stock} ctn restants)"
        return DepotNotification(
            id = "notif_${System.currentTimeMillis()}_${shortId()}",
            invoiceId = sanitizeRuleId(product.id, "alert_${shortId()}"),
            reference = "[ALERTE] ${product.name}".take(60),
            date = nowIso(),
            vendeur = actor.take(80),
            magasin = site.take(80),
            client = "${product.usine} • ${product.dimension}".take(120),
            clientTel = "",
            totalNet = product.prix.coerceAtLeast(0.0),
            m2Total = (product.stock.coerceAtLeast(0) * product.m2Carton).coerceAtLeast(0.0),
            cartonsTotal = product.stock.coerceAtLeast(0),
            articlesSummary = "$statusText — ${product.name} (${product.usine})".take(980),
            read = false
        )
    }

    private fun itemStockCartons(item: CartItem): Int {
        if (item.cartons > 0) return item.cartons
        if (item.pieces > 0) {
            return kotlin.math.ceil(item.pieces.toDouble() / item.pcs.coerceAtLeast(1)).toInt().coerceAtLeast(1)
        }
        return 0
    }

    suspend fun markInvoiceWhatsappSent(invoiceId: String) = withContext(Dispatchers.IO) {
        dao.markInvoiceWhatsappSent(invoiceId)
    }

    suspend fun updateInvoiceHidePrices(invoiceId: String, hide: Boolean) = withContext(Dispatchers.IO) {
        dao.updateInvoiceHidePrices(invoiceId, hide)
    }

    suspend fun updateInvoiceHideDetails(invoiceId: String, hide: Boolean) = withContext(Dispatchers.IO) {
        dao.updateInvoiceHideDetails(invoiceId, hide)
    }

    suspend fun importClosingInvoices(
        newInvoices: List<Invoice>,
        categoryMap: Map<String, String>
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            newInvoices.forEach { inv ->
                dao.upsertInvoice(inv.toEntity())
            }
            if (categoryMap.isNotEmpty()) {
                val existingObj = dao.getKv(KV_IMPORTED_CLOTURE_CATEGORIES)?.jsonValue
                    ?.let { runCatching { JSONObject(it) }.getOrNull() }
                    ?: JSONObject()
                categoryMap.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) {
                        existingObj.put(k, v)
                    }
                }
                dao.putKv(AppKvEntity(KV_IMPORTED_CLOTURE_CATEGORIES, existingObj.toString()))
            }
        }
    }

    private fun sanitizeRuleId(raw: String, fallback: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return clean.ifBlank { fallback }
    }

    // Notifications
    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead()
    }

    // Customers
    suspend fun upsertCustomer(customer: Customer) = withContext(Dispatchers.IO) {
        dao.upsertCustomer(customer.toEntity())
        markCustomersTouchedLocked(listOf(customer.id))
        bumpSyncRevision()
    }

    suspend fun deleteCustomer(customerId: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomerById(customerId)
        markCustomerDeletedLocked(customerId)
        bumpSyncRevision()
    }

    suspend fun payCustomerDebt(
        customerId: String,
        amount: Double,
        author: String,
        note: String = ""
    ): Pair<Customer, CaisseMovement>? {
        val result = payCustomerDebtWithReceipt(customerId, amount, author, note) ?: return null
        return result.first to result.second
    }

    suspend fun payCustomerDebtWithReceipt(
        customerId: String,
        amount: Double,
        author: String,
        note: String = ""
    ): Triple<Customer, CaisseMovement, VersementReceipt>? = withContext(Dispatchers.IO) {
        if (amount <= 0) return@withContext null
        var updatedCust: Customer? = null
        var caisseMov: CaisseMovement? = null
        var receipt: VersementReceipt? = null
        var custMov: CustomerMovement? = null
        val cleanNote = note.trim()
        db.withTransaction {
            val cust = dao.getCustomersSnapshot().find { it.id == customerId } ?: return@withTransaction
            val ancienSolde = cust.dette
            val nextDette = ((ancienSolde - amount) * 100.0).roundToLong() / 100.0
            val nextCust = cust.copy(dette = nextDette)
            dao.upsertCustomer(nextCust)

            // FIFO-settle oldest unpaid invoices for this customer
            var remaining = amount
            val settledRefs = mutableListOf<String>()
            val unpaidInvoices = dao.getInvoicesSnapshot()
                .map { it.toModel() }
                .filter { inv ->
                    inv.isRealSale && inv.resteAPayer > 0.01 && (
                        inv.client.id == customerId ||
                            (inv.client.id.isNullOrBlank() && inv.client.nom.equals(cust.nom, ignoreCase = true))
                        )
                }
                .sortedBy { it.date }
            for (inv in unpaidInvoices) {
                if (remaining <= 0.01) break
                val applied = minOf(remaining, inv.resteAPayer)
                val newPaid = ((inv.montantPaye + applied) * 100.0).toLong() / 100.0
                val newReste = ((inv.totalNet - newPaid).coerceAtLeast(0.0) * 100.0).toLong() / 100.0
                val newStatut = if (newReste <= 0.01) "Payé" else "Partiel"
                dao.upsertInvoice(
                    inv.copy(
                        montantPaye = newPaid,
                        resteAPayer = newReste,
                        statut = newStatut
                    ).toEntity()
                )
                settledRefs += inv.reference
                remaining -= applied
            }

            val refSummary = if (settledRefs.isNotEmpty()) " (${settledRefs.joinToString(", ")})" else ""
            val noteSuffix = if (cleanNote.isNotBlank()) " — $cleanNote" else ""
            val nowStr = nowIso()
            val mov = CaisseMovement(
                id = "caisse_${System.currentTimeMillis()}_${shortId()}",
                date = nowStr,
                type = "entree",
                motif = "Versement crédit client - ${cust.nom}$refSummary$noteSuffix",
                montant = amount,
                auteur = author,
                referenceFacture = settledRefs.firstOrNull()
            )
            dao.insertCaisseMovement(mov.toEntity())
            updatedCust = nextCust.toModel()
            caisseMov = mov
            custMov = CustomerMovement(
                id = "cmov_${System.currentTimeMillis()}_${shortId()}",
                customerId = cust.id,
                date = nowStr,
                type = "versement",
                montant = amount,
                ancienSolde = ancienSolde,
                nouveauSolde = nextDette,
                motif = cleanNote.ifBlank { "Versement client$refSummary" },
                auteur = author
            )
            receipt = VersementReceipt(
                id = "vers_${System.currentTimeMillis()}_${shortId()}",
                customerId = cust.id,
                customerName = cust.nom,
                customerTel = cust.tel,
                date = nowStr,
                montant = amount,
                ancienSolde = ancienSolde,
                nouveauSolde = nextDette,
                settledInvoiceRefs = settledRefs,
                auteur = author,
                operationType = "versement",
                motif = cleanNote
            )
        }
        val c = updatedCust
        val m = caisseMov
        val r = receipt
        val cm = custMov
        if (cm != null) {
            appendCustomerMovement(cm)
        }
        if (c != null) {
            markCustomersTouchedLocked(listOf(c.id))
            bumpSyncRevision()
        }
        if (c != null && m != null && r != null) {
            pushCloudAsync {
                cloudSync.pushCustomer(c)
                cloudSync.pushCaisseMovement(m)
                val storeInfo = getStoreInfoSnapshot()
                DailyArchivePdfManager.archiveVersementPdf(context, r, storeInfo)
                DailyArchivePdfManager.generateDailyEtatDesSoldesPdf(
                    context = context,
                    storeInfo = storeInfo,
                    invoices = getInvoicesSnapshot(),
                    customers = getCustomersSnapshot(),
                    suppliers = getSuppliersSnapshot(),
                    caisseMovements = getCaisseSnapshot()
                )
            }
            Triple(c, m, r)
        } else null
    }

    suspend fun addCustomerDebtWithReceipt(
        customerId: String,
        amount: Double,
        author: String,
        note: String = ""
    ): Pair<Customer, VersementReceipt>? = withContext(Dispatchers.IO) {
        if (amount <= 0) return@withContext null
        var updatedCust: Customer? = null
        var receipt: VersementReceipt? = null
        var custMov: CustomerMovement? = null
        val cleanNote = note.trim()
        val nowStr = nowIso()
        db.withTransaction {
            val cust = dao.getCustomersSnapshot().find { it.id == customerId } ?: return@withTransaction
            val ancienSolde = cust.dette
            val nextDette = ((ancienSolde + amount) * 100.0).roundToLong() / 100.0
            val nextCust = cust.copy(dette = nextDette)
            dao.upsertCustomer(nextCust)
            updatedCust = nextCust.toModel()
            custMov = CustomerMovement(
                id = "cmov_${System.currentTimeMillis()}_${shortId()}",
                customerId = cust.id,
                date = nowStr,
                type = "dette",
                montant = amount,
                ancienSolde = ancienSolde,
                nouveauSolde = nextDette,
                motif = cleanNote.ifBlank { "Ajout dette / crédit client" },
                auteur = author
            )
            receipt = VersementReceipt(
                id = "dette_${System.currentTimeMillis()}_${shortId()}",
                customerId = cust.id,
                customerName = cust.nom,
                customerTel = cust.tel,
                date = nowStr,
                montant = amount,
                ancienSolde = ancienSolde,
                nouveauSolde = nextDette,
                settledInvoiceRefs = emptyList(),
                auteur = author,
                operationType = "dette",
                motif = cleanNote
            )
        }
        val c = updatedCust
        val r = receipt
        val cm = custMov
        if (cm != null) {
            appendCustomerMovement(cm)
        }
        if (c != null) {
            markCustomersTouchedLocked(listOf(c.id))
            bumpSyncRevision()
        }
        if (c != null && r != null) c to r else null
    }

    suspend fun generateDailyEtatDesSoldesPdfNow(): java.io.File? = withContext(Dispatchers.IO) {
        DailyArchivePdfManager.generateDailyEtatDesSoldesPdf(
            context = context,
            storeInfo = getStoreInfoSnapshot(),
            invoices = getInvoicesSnapshot(),
            customers = getCustomersSnapshot(),
            suppliers = getSuppliersSnapshot(),
            caisseMovements = getCaisseSnapshot()
        )
    }

    suspend fun buildFullBackupPayload(): FullBackupPayload = withContext(Dispatchers.IO) {
        FullBackupPayload(
            exportedAt = nowIso(),
            storeInfo = getStoreInfoSnapshot(),
            settings = getSettingsSnapshot(),
            products = getProductsSnapshot(),
            invoices = getInvoicesSnapshot(),
            customers = getCustomersSnapshot(),
            suppliers = getSuppliersSnapshot(),
            supplierMovements = getSupplierMovementsSnapshot(),
            caisseMovements = getCaisseSnapshot(),
            dailyCaisseCounts = getDailyCaisseCountsSnapshot(),
            heldCarts = getHeldCartsSnapshot()
        )
    }

    suspend fun restoreFullBackup(payload: FullBackupPayload) = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.clearProducts()
            if (payload.products.isNotEmpty()) dao.insertProducts(payload.products.map { it.toEntity() })
            dao.clearInvoices()
            if (payload.invoices.isNotEmpty()) dao.insertInvoices(payload.invoices.map { it.toEntity() })
            dao.clearCustomers()
            if (payload.customers.isNotEmpty()) dao.insertCustomers(payload.customers.map { it.toEntity() })
            dao.clearSuppliers()
            if (payload.suppliers.isNotEmpty()) dao.insertSuppliers(payload.suppliers.map { it.toEntity() })
            dao.clearSupplierMovements()
            if (payload.supplierMovements.isNotEmpty()) dao.insertSupplierMovements(payload.supplierMovements.map { it.toEntity() })
            dao.clearCaisse()
            if (payload.caisseMovements.isNotEmpty()) dao.insertCaisseMovements(payload.caisseMovements.map { it.toEntity() })
            dao.clearDailyCaisseCounts()
            if (payload.dailyCaisseCounts.isNotEmpty()) dao.insertDailyCaisseCounts(payload.dailyCaisseCounts.map { it.toEntity() })
            dao.putKv(AppKvEntity(KV_STORE_INFO, PosJsonMapper.storeInfoToJson(payload.storeInfo)))
            dao.putKv(AppKvEntity(KV_SETTINGS, PosJsonMapper.settingsToJson(payload.settings)))
            dao.putKv(AppKvEntity(KV_HELD_CARTS, PosJsonMapper.heldCartsToJson(payload.heldCarts)))
            dao.putKv(AppKvEntity(KV_EMPTY_CATALOG_RESET_V4, "1"))
        }
    }

    // Suppliers
    suspend fun upsertSupplier(supplier: Supplier) = withContext(Dispatchers.IO) {
        dao.upsertSupplier(supplier.toEntity())
        markSuppliersTouchedLocked(listOf(supplier.id))
        bumpSyncRevision()
    }

    suspend fun deleteSupplier(supplierId: String) = withContext(Dispatchers.IO) {
        dao.deleteSupplierById(supplierId)
        markSupplierDeletedLocked(supplierId)
        bumpSyncRevision()
    }

    suspend fun generateCumulativeSuppliersPdfNow(filterSupplierId: String? = null): java.io.File? = withContext(Dispatchers.IO) {
        com.example.ui.components.SupplierStatementGenerator.generateCumulativeSuppliersPdf(
            context = context,
            storeInfo = getStoreInfoSnapshot(),
            suppliers = getSuppliersSnapshot(),
            movements = getSupplierMovementsSnapshot(),
            filterSupplierId = filterSupplierId
        )
    }

    suspend fun recordSupplierVersement(
        supplierId: String,
        amount: Double,
        motif: String,
        ref: String?,
        author: String
    ): com.example.data.model.SupplierOperationReceipt? = withContext(Dispatchers.IO) {
        if (amount <= 0) return@withContext null
        var updatedSup: Supplier? = null
        var supMov: SupplierMovement? = null
        var ancienSolde = 0.0
        var nouveauSolde = 0.0
        db.withTransaction {
            val sup = dao.getSuppliersSnapshot().find { it.id == supplierId } ?: return@withTransaction
            ancienSolde = sup.soldeDette
            nouveauSolde = kotlin.math.round((sup.soldeDette - amount) * 100.0) / 100.0
            val nextSup = sup.copy(soldeDette = nouveauSolde)
            dao.upsertSupplier(nextSup)
            // Supplier funds are 100% independent of daily Caisse (no CaisseMovement sortie created).
            val mov = SupplierMovement(
                id = "sup_mov_${System.currentTimeMillis()}_${shortId()}",
                supplierId = supplierId,
                date = nowIso(),
                type = "versement",
                montant = amount,
                motif = motif.trim().ifBlank { "Versement fournisseur" },
                pieceJointeRef = ref?.takeIf { it.isNotBlank() },
                auteur = author
            )
            dao.insertSupplierMovement(mov.toEntity())
            updatedSup = nextSup.toModel()
            supMov = mov
        }
        val s = updatedSup ?: return@withContext null
        val sm = supMov ?: return@withContext null
        markSuppliersTouchedLocked(listOf(s.id))
        bumpSyncRevision()

        val storeInfo = getStoreInfoSnapshot()
        val allSuppliers = getSuppliersSnapshot()
        val allMoves = getSupplierMovementsSnapshot()
        val pdfFile = com.example.ui.components.SupplierStatementGenerator.generateCumulativeSuppliersPdf(
            context = context,
            storeInfo = storeInfo,
            suppliers = allSuppliers,
            movements = allMoves
        )
        val baseReceipt = com.example.data.model.SupplierOperationReceipt(
            id = sm.id,
            supplierId = s.id,
            supplierName = s.nom,
            usine = s.usineRepresentee,
            date = sm.date,
            type = "versement",
            montant = amount,
            paidNow = 0.0,
            note = sm.motif,
            blRef = sm.pieceJointeRef,
            ancienSolde = ancienSolde,
            nouveauSolde = nouveauSolde,
            auteur = author,
            cumulativePdfPath = pdfFile?.absolutePath
        )
        val pngFile = com.example.ui.components.SupplierStatementGenerator.generateSupplierMovementReceiptPng(
            context = context,
            storeInfo = storeInfo,
            receipt = baseReceipt
        )
        baseReceipt.copy(receiptPngPath = pngFile?.absolutePath)
    }

    suspend fun recordSupplierInvoice(
        supplierId: String,
        amount: Double,
        motif: String,
        ref: String?,
        author: String,
        paidNow: Double = 0.0
    ): com.example.data.model.SupplierOperationReceipt? = withContext(Dispatchers.IO) {
        if (amount <= 0) return@withContext null
        val safePaid = paidNow.coerceAtLeast(0.0)
        var updatedSup: Supplier? = null
        var supMov: SupplierMovement? = null
        var ancienSolde = 0.0
        var nouveauSolde = 0.0
        val cleanNote = motif.trim().ifBlank { "Chargement Marchandise" }
        db.withTransaction {
            val sup = dao.getSuppliersSnapshot().find { it.id == supplierId } ?: return@withTransaction
            ancienSolde = sup.soldeDette
            nouveauSolde = kotlin.math.round((sup.soldeDette + amount - safePaid) * 100.0) / 100.0
            val nextSup = sup.copy(
                soldeDette = nouveauSolde,
                totalAchats = sup.totalAchats + amount
            )
            dao.upsertSupplier(nextSup)
            // Supplier funds are 100% independent of daily Caisse (no CaisseMovement created).
            val mov = SupplierMovement(
                id = "sup_mov_${System.currentTimeMillis()}_${shortId()}",
                supplierId = supplierId,
                date = nowIso(),
                type = "achat",
                montant = amount,
                motif = cleanNote,
                pieceJointeRef = ref?.takeIf { it.isNotBlank() },
                auteur = author
            )
            dao.insertSupplierMovement(mov.toEntity())
            if (safePaid > 0.0) {
                val payMov = SupplierMovement(
                    id = "sup_mov_${System.currentTimeMillis()}_p_${shortId()}",
                    supplierId = supplierId,
                    date = nowIso(),
                    type = "versement",
                    montant = safePaid,
                    motif = "Versement sur chargement ($cleanNote)",
                    pieceJointeRef = ref?.takeIf { it.isNotBlank() },
                    auteur = author
                )
                dao.insertSupplierMovement(payMov.toEntity())
            }
            updatedSup = nextSup.toModel()
            supMov = mov
        }
        val s = updatedSup ?: return@withContext null
        val sm = supMov ?: return@withContext null
        markSuppliersTouchedLocked(listOf(s.id))
        bumpSyncRevision()

        val storeInfo = getStoreInfoSnapshot()
        val allSuppliers = getSuppliersSnapshot()
        val allMoves = getSupplierMovementsSnapshot()
        val pdfFile = com.example.ui.components.SupplierStatementGenerator.generateCumulativeSuppliersPdf(
            context = context,
            storeInfo = storeInfo,
            suppliers = allSuppliers,
            movements = allMoves
        )
        val baseReceipt = com.example.data.model.SupplierOperationReceipt(
            id = sm.id,
            supplierId = s.id,
            supplierName = s.nom,
            usine = s.usineRepresentee,
            date = sm.date,
            type = "chargement",
            montant = amount,
            paidNow = safePaid,
            note = cleanNote,
            blRef = sm.pieceJointeRef,
            ancienSolde = ancienSolde,
            nouveauSolde = nouveauSolde,
            auteur = author,
            cumulativePdfPath = pdfFile?.absolutePath
        )
        val pngFile = com.example.ui.components.SupplierStatementGenerator.generateSupplierMovementReceiptPng(
            context = context,
            storeInfo = storeInfo,
            receipt = baseReceipt
        )
        baseReceipt.copy(receiptPngPath = pngFile?.absolutePath)
    }

    /**
     * Atomic "Bon d'Entrée / Arrivage Usine":
     * 1. Adds received cartons to each product's stock (+ optional prixAchat & bain/calibre update)
     * 2. Updates supplier totalAchats and soldeDette (+ totalCost - paidNow)
     * 3. Records SupplierMovement (achat + optional versement) and Caisse sortie (when paidNow > 0)
     */
    suspend fun recordSupplierArrivage(
        supplierId: String,
        lines: List<SupplierArrivalLine>,
        paidNow: Double,
        blRef: String?,
        note: String,
        author: String
    ): SupplierArrivalResult? = withContext(Dispatchers.IO) {
        val validLines = lines.filter { it.cartons > 0 }
        if (validLines.isEmpty()) return@withContext null
        val totalCartons = validLines.sumOf { it.cartons }
        val totalCost = round2(validLines.sumOf { it.lineCostDa })
        val safePaid = paidNow.coerceAtLeast(0.0)
        var result: SupplierArrivalResult? = null

        db.withTransaction {
            val sup = dao.getSuppliersSnapshot().find { it.id == supplierId } ?: return@withTransaction
            val productsMap = dao.getProductsSnapshot().associateBy { it.id }
            var updatedCount = 0
            validLines.forEach { line ->
                val prod = productsMap[line.productId] ?: return@forEach
                val nextStock = (prod.stock + line.cartons).coerceAtLeast(0)
                val nextPrixAchat = if (line.prixAchatUnit > 0.0) line.prixAchatUnit else prod.prixAchat
                val nextBain = line.bain.trim().ifBlank { prod.bain }
                val nextCalibre = line.calibre.trim().ifBlank { prod.calibre }
                dao.upsertProduct(
                    prod.copy(
                        stock = nextStock,
                        prixAchat = nextPrixAchat,
                        bain = nextBain,
                        calibre = nextCalibre
                    )
                )
                updatedCount += 1
            }

            val nextSolde = round2(sup.soldeDette + totalCost - safePaid)
            val nextSup = sup.copy(
                soldeDette = nextSolde,
                totalAchats = round2(sup.totalAchats + totalCost)
            )
            dao.upsertSupplier(nextSup)

            val summaryLines = validLines.take(3).joinToString(", ") { "${it.productName} (+${it.cartons} crt)" } +
                if (validLines.size > 3) " +${validLines.size - 3} autres" else ""
            val baseMotif = note.trim().ifBlank { "Arrivage Usine ($totalCartons crt) : $summaryLines" }
            val balanceTag = when {
                nextSolde < -0.01 -> "Solde: +${kotlin.math.abs(nextSolde).toInt()} DA (Pour vous)"
                nextSolde > 0.01 -> "Reste dû: ${nextSolde.toInt()} DA"
                else -> "Soldé (0 DA)"
            }
            val fullMotif = if (safePaid > 0.0) {
                "$baseMotif • Coût ${totalCost.toInt()} DA • Payé ${safePaid.toInt()} DA • $balanceTag"
            } else {
                "$baseMotif • Coût ${totalCost.toInt()} DA • $balanceTag"
            }
            val achatMov = SupplierMovement(
                id = "sup_arr_${System.currentTimeMillis()}_${shortId()}",
                supplierId = supplierId,
                date = nowIso(),
                type = "achat",
                montant = totalCost,
                motif = fullMotif,
                pieceJointeRef = blRef?.takeIf { it.isNotBlank() },
                auteur = author
            )
            dao.insertSupplierMovement(achatMov.toEntity())

            if (safePaid > 0.0) {
                val payMov = SupplierMovement(
                    id = "sup_arr_p_${System.currentTimeMillis()}_${shortId()}",
                    supplierId = supplierId,
                    date = nowIso(),
                    type = "versement",
                    montant = safePaid,
                    motif = "Paiement espèces sur arrivage ($totalCartons crt) • $balanceTag",
                    pieceJointeRef = blRef?.takeIf { it.isNotBlank() },
                    auteur = author
                )
                dao.insertSupplierMovement(payMov.toEntity())
                val cMov = CaisseMovement(
                    id = "caisse_arr_${System.currentTimeMillis()}_${shortId()}",
                    date = nowIso(),
                    type = "sortie",
                    motif = "Arrivage ${sup.nom} ($totalCartons crt)${blRef?.takeIf { it.isNotBlank() }?.let { " • BL $it" } ?: ""}",
                    montant = safePaid,
                    auteur = author,
                    referenceFacture = blRef?.takeIf { it.isNotBlank() }
                )
                dao.insertCaisseMovement(cMov.toEntity())
            }

            result = SupplierArrivalResult(
                supplier = nextSup.toModel(),
                movement = achatMov,
                totalCartonsAdded = totalCartons,
                totalCostDa = totalCost,
                paidNowDa = safePaid,
                updatedProductCount = updatedCount
            )
        }
        result
    }

    /**
     * Atomic "Inventaire Rapide": applies physical carton counts to multiple products in one transaction.
     */
    suspend fun applyQuickInventoryCounts(
        countedStocks: Map<String, Int>
    ): InventoryAuditSummary = withContext(Dispatchers.IO) {
        if (countedStocks.isEmpty()) return@withContext InventoryAuditSummary(0, 0, 0.0)
        var adjusted = 0
        var netDelta = 0
        var netValue = 0.0
        val touchedIds = mutableListOf<String>()
        db.withTransaction {
            val all = dao.getProductsSnapshot().associateBy { it.id }
            countedStocks.forEach { (prodId, newCount) ->
                val entity = all[prodId] ?: return@forEach
                val safeCount = newCount.coerceAtLeast(0)
                val delta = safeCount - entity.stock
                if (delta != 0) {
                    dao.upsertProduct(entity.copy(stock = safeCount))
                    touchedIds.add(prodId)
                    adjusted += 1
                    netDelta += delta
                    val unitCost = if (entity.prixAchat > 0.0) entity.prixAchat else entity.prix
                    netValue += delta * entity.m2Carton.coerceAtLeast(1.0) * unitCost
                }
            }
        }
        if (touchedIds.isNotEmpty()) {
            markProductsTouchedLocked(touchedIds)
            bumpSyncRevision()
            val refreshed = dao.getProductsSnapshot().filter { it.id in touchedIds }.map { it.toModel() }
            pushCloudAsync { refreshed.forEach { cloudSync.pushProduct(it) } }
        }
        InventoryAuditSummary(
            adjustedProducts = adjusted,
            netCartonDelta = netDelta,
            netValueDeltaDa = round2(netValue)
        )
    }

    // Caisse
    suspend fun addCaisseMovement(movement: CaisseMovement) = withContext(Dispatchers.IO) {
        dao.insertCaisseMovement(movement.toEntity())
        bumpSyncRevision()
        pushCloudAsync { cloudSync.pushCaisseMovement(movement) }
    }

    suspend fun saveDailyCaisseCount(count: DailyCaisseCount) = withContext(Dispatchers.IO) {
        dao.insertDailyCaisseCount(count.toEntity())
        bumpSyncRevision()
        pushCloudAsync { cloudSync.pushDailyCaisseCount(count) }
    }

    // Users & Session
    suspend fun setCurrentUserId(userId: String?) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_CURRENT_USER_ID, userId ?: ""))
    }

    suspend fun upsertUser(user: StaffUser) = withContext(Dispatchers.IO) {
        dao.upsertUser(user.toEntity())
    }

    suspend fun deleteUser(userId: String) = withContext(Dispatchers.IO) {
        dao.deleteUserById(userId)
    }

    suspend fun upsertRolePolicy(policy: RolePolicy) = withContext(Dispatchers.IO) {
        dao.upsertRolePolicy(policy.toEntity())
    }

    // Store Info & Settings
    suspend fun saveStoreInfo(info: StoreInfo) = withContext(Dispatchers.IO) {
        val json = PosJsonMapper.storeInfoToJson(info)
        if (dao.getKv(KV_STORE_INFO)?.jsonValue != json) {
            dao.putKv(AppKvEntity(KV_STORE_INFO, json))
            pushCloudAsync { cloudSync.pushStoreInfo(info) }
        }
    }

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        val json = PosJsonMapper.settingsToJson(settings)
        if (dao.getKv(KV_SETTINGS)?.jsonValue != json) {
            dao.putKv(AppKvEntity(KV_SETTINGS, json))
        }
    }

    suspend fun setAutoEmailPdf(enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_AUTO_EMAIL_PDF, if (enabled) "true" else "false"))
    }

    suspend fun setAutoWhatsappPhoto(enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.putKv(AppKvEntity(KV_AUTO_WA_PHOTO, if (enabled) "true" else "false"))
    }

    suspend fun hasPendingOfflineSync(): Boolean = withContext(Dispatchers.IO) {
        dao.getKv(KV_PENDING_OFFLINE_SYNC)?.jsonValue == "true"
    }

    suspend fun setPendingOfflineSync(pending: Boolean) = withContext(Dispatchers.IO) {
        val nextVal = if (pending) "true" else "false"
        if (dao.getKv(KV_PENDING_OFFLINE_SYNC)?.jsonValue != nextVal) {
            dao.putKv(AppKvEntity(KV_PENDING_OFFLINE_SYNC, nextVal))
        }
    }

    // Backup Export / Import JSON
    suspend fun exportAllDataJson(): String = withContext(Dispatchers.IO) {
        val storeInfo = dao.getKv(KV_STORE_INFO)?.let {
            PosJsonMapper.jsonToStoreInfo(it.jsonValue, PosSeeds.DEFAULT_STORE_INFO)
        } ?: PosSeeds.DEFAULT_STORE_INFO
        val settings = dao.getKv(KV_SETTINGS)?.let {
            PosJsonMapper.jsonToSettings(it.jsonValue, PosSeeds.DEFAULT_SETTINGS)
        } ?: PosSeeds.DEFAULT_SETTINGS

        val productsArr = JSONArray().apply {
            dao.getProductsSnapshot().map { it.toModel() }.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("usine", p.usine)
                    put("dimension", p.dimension)
                    put("m2_carton", p.m2Carton)
                    put("pcs", p.pcs)
                    put("prix", p.prix)
                    put("prixAchat", p.prixAchat)
                    put("stock", p.stock)
                    put("color", p.color)
                    put("colorName", p.colorName)
                    put("image", p.image)
                    put("finition", p.finition)
                    put("choix", p.choix)
                    put("categorie", p.categorie)
                    put("description", p.description)
                    put("pricingUnit", p.pricingUnit)
                    put("prixPiece", p.prixPiece)
                })
            }
        }

        val invoicesArr = JSONArray().apply {
            dao.getInvoicesSnapshot().forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id)
                    put("reference", inv.reference)
                    put("date", inv.date)
                    put("vendeur", inv.vendeur)
                    put("vendeurTel", inv.vendeurTel)
                    put("magasin", inv.magasin)
                    put("client", JSONObject(inv.clientJson))
                    put("articles", JSONArray(inv.articlesJson))
                    put("lignesLibres", JSONArray(inv.lignesLibresJson))
                    put("totalBrut", inv.totalBrut)
                    put("remise", inv.remise)
                    put("totalNet", inv.totalNet)
                    put("montantPaye", inv.montantPaye)
                    put("resteAPayer", inv.resteAPayer)
                    put("modePaiement", inv.modePaiement)
                    put("statut", inv.statut)
                    put("notes", inv.notes)
                    put("hidePrices", inv.hidePrices)
                    put("hideDetails", inv.hideDetails)
                    put("whatsappSentBeforePrint", inv.whatsappSentBeforePrint)
                })
            }
        }

        val customersArr = JSONArray().apply {
            dao.getCustomersSnapshot().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("nom", c.nom)
                    put("tel", c.tel)
                    put("adresse", c.adresse)
                    put("dette", c.dette)
                    put("totalAchats", c.totalAchats)
                })
            }
        }

        val suppliersArr = JSONArray().apply {
            dao.getSuppliersSnapshot().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("nom", s.nom)
                    put("contact", s.contact)
                    put("tel", s.tel)
                    put("adresse", s.adresse)
                    put("usineRepresentee", s.usineRepresentee)
                    put("soldeDette", s.soldeDette)
                    put("totalAchats", s.totalAchats)
                })
            }
        }

        val caisseArr = JSONArray().apply {
            dao.getCaisseSnapshot().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("date", m.date)
                    put("type", m.type)
                    put("motif", m.motif)
                    put("montant", m.montant)
                    put("auteur", m.auteur)
                    put("referenceFacture", m.referenceFacture ?: JSONObject.NULL)
                })
            }
        }

        val usersArr = JSONArray().apply {
            dao.getUsersSnapshot().forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("role", u.role)
                    put("pin", u.pin)
                    put("magasin", u.magasin)
                    put("allowedTabs", JSONArray(u.allowedTabsJson))
                    put("canEditInvoices", u.canEditInvoices)
                    put("canDeleteInvoices", u.canDeleteInvoices)
                    put("canModifyStock", u.canModifyStock)
                    put("canViewSuppliers", u.canViewSuppliers)
                    put("canViewCaisse", u.canViewCaisse)
                    put("canManageUsers", u.canManageUsers)
                    put("active", u.active)
                    put("phone", u.phone)
                    put("canViewPrixAchat", u.canViewPrixAchat)
                    put("canModifyPrices", u.canModifyPrices)
                })
            }
        }

        val rolePoliciesArr = JSONArray().apply {
            dao.getRolePoliciesSnapshot().forEach { rp ->
                put(JSONObject().apply {
                    put("roleId", rp.roleId)
                    put("displayName", rp.displayName)
                    put("description", rp.description)
                    put("canViewPrixAchat", rp.canViewPrixAchat)
                    put("canModifyPrices", rp.canModifyPrices)
                    put("canModifyStock", rp.canModifyStock)
                    put("canEditInvoices", rp.canEditInvoices)
                    put("canDeleteInvoices", rp.canDeleteInvoices)
                    put("canViewSuppliers", rp.canViewSuppliers)
                    put("canViewCaisse", rp.canViewCaisse)
                    put("canManageUsers", rp.canManageUsers)
                    put("allowedTabs", JSONArray(rp.allowedTabsJson))
                })
            }
        }

        JSONObject().apply {
            put("exportDate", nowIso())
            put("storeInfo", JSONObject(PosJsonMapper.storeInfoToJson(storeInfo)))
            put("settings", JSONObject(PosJsonMapper.settingsToJson(settings)))
            put("products", productsArr)
            put("invoices", invoicesArr)
            put("customers", customersArr)
            put("suppliers", suppliersArr)
            put("caisse", caisseArr)
            put("users", usersArr)
            put("rolePolicies", rolePoliciesArr)
        }.toString(2)
    }

    suspend fun importAllDataJson(jsonString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            db.withTransaction {
                root.optJSONObject("storeInfo")?.let {
                    dao.putKv(AppKvEntity(KV_STORE_INFO, it.toString()))
                }
                root.optJSONObject("settings")?.let {
                    dao.putKv(AppKvEntity(KV_SETTINGS, it.toString()))
                }
                root.optJSONArray("products")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                TileProduct(
                                    id = o.optString("id"),
                                    name = o.optString("name"),
                                    usine = o.optString("usine"),
                                    dimension = o.optString("dimension"),
                                    m2Carton = o.optDouble("m2_carton", o.optDouble("m2Carton", 1.0)),
                                    pcs = o.optInt("pcs", 1),
                                    prix = o.optDouble("prix", 0.0),
                                    prixAchat = o.optDouble("prixAchat", 0.0),
                                    stock = o.optInt("stock", 0),
                                    color = o.optString("color", "#94a3b8"),
                                    colorName = o.optString("colorName", ""),
                                    image = o.optString("image", ""),
                                    finition = o.optString("finition", "brillant"),
                                    choix = o.optString("choix", "1er Choix"),
                                    categorie = o.optString("categorie", "sol"),
                                    description = o.optString("description", ""),
                                    pricingUnit = o.optString("pricingUnit", "carton").ifBlank { "carton" },
                                    prixPiece = o.optDouble("prixPiece", 0.0)
                                ).toEntity()
                            )
                        }
                    }
                    if (list.isNotEmpty()) {
                        dao.clearProducts()
                        dao.insertProducts(list)
                    }
                }
                root.optJSONArray("customers")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                Customer(
                                    id = o.optString("id"),
                                    nom = o.optString("nom"),
                                    tel = o.optString("tel"),
                                    adresse = o.optString("adresse"),
                                    dette = o.optDouble("dette", 0.0),
                                    totalAchats = o.optDouble("totalAchats", 0.0)
                                ).toEntity()
                            )
                        }
                    }
                    dao.clearCustomers()
                    dao.insertCustomers(list)
                }
                root.optJSONArray("suppliers")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                Supplier(
                                    id = o.optString("id"),
                                    nom = o.optString("nom"),
                                    contact = o.optString("contact"),
                                    tel = o.optString("tel"),
                                    adresse = o.optString("adresse"),
                                    usineRepresentee = o.optString("usineRepresentee"),
                                    soldeDette = o.optDouble("soldeDette", 0.0),
                                    totalAchats = o.optDouble("totalAchats", 0.0)
                                ).toEntity()
                            )
                        }
                    }
                    dao.clearSuppliers()
                    dao.insertSuppliers(list)
                }
                root.optJSONArray("caisse")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(
                                CaisseMovement(
                                    id = o.optString("id"),
                                    date = o.optString("date"),
                                    type = o.optString("type"),
                                    motif = o.optString("motif"),
                                    montant = o.optDouble("montant", 0.0),
                                    auteur = o.optString("auteur"),
                                    referenceFacture = if (o.isNull("referenceFacture")) null else o.optString("referenceFacture")
                                ).toEntity()
                            )
                        }
                    }
                    dao.clearCaisse()
                    dao.insertCaisseMovements(list)
                }
                root.optJSONArray("invoices")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val clientObj = o.optJSONObject("client") ?: JSONObject()
                            val articlesArr = o.optJSONArray("articles") ?: JSONArray()
                            val freeArr = o.optJSONArray("lignesLibres") ?: JSONArray()
                            val client = PosJsonMapper.jsonToClient(clientObj.toString())
                            val articles = PosJsonMapper.jsonToCartItems(articlesArr.toString())
                            val free = PosJsonMapper.jsonToFreeLines(freeArr.toString())
                            add(
                                Invoice(
                                    id = o.optString("id"),
                                    reference = o.optString("reference"),
                                    date = o.optString("date"),
                                    vendeur = o.optString("vendeur"),
                                    magasin = o.optString("magasin", "Depot Remchi"),
                                    client = client,
                                    articles = articles,
                                    lignesLibres = free,
                                    totalBrut = o.optDouble("totalBrut", 0.0),
                                    remise = o.optDouble("remise", 0.0),
                                    totalNet = o.optDouble("totalNet", 0.0),
                                    montantPaye = o.optDouble("montantPaye", 0.0),
                                    resteAPayer = o.optDouble("resteAPayer", 0.0),
                                    modePaiement = o.optString("modePaiement", "Espèces"),
                                    statut = o.optString("statut", "Payé"),
                                    notes = o.optString("notes", ""),
                                    vendeurTel = o.optString("vendeurTel", ""),
                                    hidePrices = o.optBoolean("hidePrices", false),
                                    hideDetails = o.optBoolean("hideDetails", false),
                                    whatsappSentBeforePrint = o.optBoolean("whatsappSentBeforePrint", false)
                                ).toEntity()
                            )
                        }
                    }
                    dao.clearInvoices()
                    dao.insertInvoices(list)
                }
                root.optJSONArray("users")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val tabsArr = o.optJSONArray("allowedTabs") ?: JSONArray()
                            val tabs = List(tabsArr.length()) { tabsArr.optString(it) }.filter { it.isNotBlank() }
                            val role = o.optString("role", "vendeur")
                            val isPrivileged = role == "admin" || role == "gerant"
                            add(
                                StaffUser(
                                    id = o.optString("id"),
                                    name = o.optString("name"),
                                    role = role,
                                    pin = o.optString("pin", "0000"),
                                    magasin = o.optString("magasin", "Depot Remchi"),
                                    allowedTabs = tabs,
                                    canEditInvoices = o.optBoolean("canEditInvoices", false),
                                    canDeleteInvoices = o.optBoolean("canDeleteInvoices", false),
                                    canModifyStock = o.optBoolean("canModifyStock", false),
                                    canViewSuppliers = o.optBoolean("canViewSuppliers", false),
                                    canViewCaisse = o.optBoolean("canViewCaisse", false),
                                    canManageUsers = o.optBoolean("canManageUsers", false),
                                    active = o.optBoolean("active", true),
                                    phone = o.optString("phone", ""),
                                    canViewPrixAchat = o.optBoolean("canViewPrixAchat", isPrivileged),
                                    canModifyPrices = o.optBoolean("canModifyPrices", isPrivileged)
                                ).toEntity()
                            )
                        }
                    }
                    if (list.isNotEmpty()) {
                        dao.clearUsers()
                        dao.insertUsers(list)
                    }
                }
                root.optJSONArray("rolePolicies")?.let { arr ->
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val tabsArr = o.optJSONArray("allowedTabs") ?: JSONArray()
                            val tabs = List(tabsArr.length()) { tabsArr.optString(it) }.filter { it.isNotBlank() }
                            add(
                                RolePolicy(
                                    roleId = o.optString("roleId", "vendeur"),
                                    displayName = o.optString("displayName"),
                                    description = o.optString("description"),
                                    canViewPrixAchat = o.optBoolean("canViewPrixAchat", false),
                                    canModifyPrices = o.optBoolean("canModifyPrices", false),
                                    canModifyStock = o.optBoolean("canModifyStock", false),
                                    canEditInvoices = o.optBoolean("canEditInvoices", true),
                                    canDeleteInvoices = o.optBoolean("canDeleteInvoices", false),
                                    canViewSuppliers = o.optBoolean("canViewSuppliers", false),
                                    canViewCaisse = o.optBoolean("canViewCaisse", false),
                                    canManageUsers = o.optBoolean("canManageUsers", false),
                                    allowedTabs = tabs
                                ).toEntity()
                            )
                        }
                    }
                    if (list.isNotEmpty()) {
                        dao.clearRolePolicies()
                        dao.insertRolePolicies(list)
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    // --- Local Hotspot / Wi-Fi LAN Sync ---

    suspend fun getOrCreateLanPairingCode(): String = withContext(Dispatchers.IO) {
        val existing = dao.getKv(KV_LAN_PAIRING_CODE)?.jsonValue?.trim().orEmpty()
        if (existing.length == 4 && existing.all { it.isDigit() }) {
            return@withContext existing
        }
        regenerateLanPairingCode()
    }

    suspend fun regenerateLanPairingCode(): String = withContext(Dispatchers.IO) {
        val code = (1000 + SecureRandom().nextInt(9000)).toString()
        dao.putKv(AppKvEntity(KV_LAN_PAIRING_CODE, code))
        code
    }

    private suspend fun loadProductTimestampMap(): MutableMap<String, String> {
        val raw = dao.getKv(KV_LAN_PRODUCT_TS)?.jsonValue.orEmpty()
        val map = mutableMapOf<String, String>()
        if (raw.isNotBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (v.isNotBlank()) map[k] = v
                }
            }
        }
        return map
    }

    private suspend fun saveProductTimestampMap(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        dao.putKv(AppKvEntity(KV_LAN_PRODUCT_TS, obj.toString()))
    }

    private suspend fun loadKvStringMap(kvKey: String): MutableMap<String, String> {
        val raw = dao.getKv(kvKey)?.jsonValue ?: return mutableMapOf()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return mutableMapOf()
        val map = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k, "").trim()
            if (k.isNotBlank() && v.isNotBlank()) map[k] = v
        }
        return map
    }

    private suspend fun saveKvStringMap(kvKey: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        dao.putKv(AppKvEntity(kvKey, obj.toString()))
    }

    private suspend fun loadKvStringSet(kvKey: String): MutableSet<String> {
        val raw = dao.getKv(kvKey)?.jsonValue ?: return mutableSetOf()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return mutableSetOf()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotBlank()) set.add(s)
        }
        return set
    }

    private suspend fun saveKvStringSet(kvKey: String, set: Set<String>) {
        val trimmed = if (set.size > 4000) set.toList().takeLast(3500) else set.toList()
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        dao.putKv(AppKvEntity(kvKey, arr.toString()))
    }

    private suspend fun loadCustomerTimestampMap(): MutableMap<String, String> = loadKvStringMap(KV_LAN_CUSTOMER_TS)
    private suspend fun saveCustomerTimestampMap(map: Map<String, String>) = saveKvStringMap(KV_LAN_CUSTOMER_TS, map)
    private suspend fun loadSupplierTimestampMap(): MutableMap<String, String> = loadKvStringMap(KV_LAN_SUPPLIER_TS)
    private suspend fun saveSupplierTimestampMap(map: Map<String, String>) = saveKvStringMap(KV_LAN_SUPPLIER_TS, map)
    private suspend fun loadDeletedProductMap(): MutableMap<String, String> = loadKvStringMap(KV_LAN_DELETED_PRODUCTS)
    private suspend fun saveDeletedProductMap(map: Map<String, String>) = saveKvStringMap(KV_LAN_DELETED_PRODUCTS, map)
    private suspend fun loadDeletedCustomerMap(): MutableMap<String, String> = loadKvStringMap(KV_LAN_DELETED_CUSTOMERS)
    private suspend fun saveDeletedCustomerMap(map: Map<String, String>) = saveKvStringMap(KV_LAN_DELETED_CUSTOMERS, map)
    private suspend fun loadDeletedSupplierMap(): MutableMap<String, String> = loadKvStringMap(KV_LAN_DELETED_SUPPLIERS)
    private suspend fun saveDeletedSupplierMap(map: Map<String, String>) = saveKvStringMap(KV_LAN_DELETED_SUPPLIERS, map)
    private suspend fun loadAppliedStockInvoiceIds(): MutableSet<String> = loadKvStringSet(KV_LAN_APPLIED_STOCK_INVOICES)
    private suspend fun saveAppliedStockInvoiceIds(set: Set<String>) = saveKvStringSet(KV_LAN_APPLIED_STOCK_INVOICES, set)
    private suspend fun loadRevertedStockInvoiceIds(): MutableSet<String> = loadKvStringSet(KV_LAN_REVERTED_STOCK_INVOICES)
    private suspend fun saveRevertedStockInvoiceIds(set: Set<String>) = saveKvStringSet(KV_LAN_REVERTED_STOCK_INVOICES, set)
    private suspend fun loadAppliedStockEventIds(): MutableSet<String> = loadKvStringSet(KV_LAN_APPLIED_STOCK_EVENTS)
    private suspend fun saveAppliedStockEventIds(set: Set<String>) = saveKvStringSet(KV_LAN_APPLIED_STOCK_EVENTS, set)

    private suspend fun markInvoiceStockAppliedLocked(invoiceId: String) {
        if (invoiceId.isBlank()) return
        val set = loadAppliedStockInvoiceIds()
        if (set.add(invoiceId)) saveAppliedStockInvoiceIds(set)
    }

    private suspend fun markInvoiceStockRevertedLocked(invoiceId: String) {
        if (invoiceId.isBlank()) return
        val set = loadRevertedStockInvoiceIds()
        if (set.add(invoiceId)) saveRevertedStockInvoiceIds(set)
    }

    private suspend fun markProductsTouchedLocked(ids: Collection<String>, isoStamp: String = nowIso()) {
        if (ids.isEmpty()) return
        val map = loadProductTimestampMap()
        val delMap = loadDeletedProductMap()
        var delChanged = false
        ids.forEach { id ->
            if (id.isNotBlank()) {
                map[id] = isoStamp
                if (delMap.remove(id) != null) delChanged = true
            }
        }
        saveProductTimestampMap(map)
        if (delChanged) saveDeletedProductMap(delMap)
    }

    private suspend fun markProductDeletedLocked(id: String, isoStamp: String = nowIso()) {
        if (id.isBlank()) return
        val delMap = loadDeletedProductMap()
        delMap[id] = isoStamp
        saveDeletedProductMap(delMap)
        val tsMap = loadProductTimestampMap()
        if (tsMap.remove(id) != null) saveProductTimestampMap(tsMap)
    }

    private suspend fun markCustomersTouchedLocked(ids: Collection<String>, isoStamp: String = nowIso()) {
        if (ids.isEmpty()) return
        val map = loadCustomerTimestampMap()
        val delMap = loadDeletedCustomerMap()
        var delChanged = false
        ids.forEach { id ->
            if (id.isNotBlank()) {
                map[id] = isoStamp
                if (delMap.remove(id) != null) delChanged = true
            }
        }
        saveCustomerTimestampMap(map)
        if (delChanged) saveDeletedCustomerMap(delMap)
    }

    private suspend fun markCustomerDeletedLocked(id: String, isoStamp: String = nowIso()) {
        if (id.isBlank()) return
        val delMap = loadDeletedCustomerMap()
        delMap[id] = isoStamp
        saveDeletedCustomerMap(delMap)
        val tsMap = loadCustomerTimestampMap()
        if (tsMap.remove(id) != null) saveCustomerTimestampMap(tsMap)
    }

    private suspend fun markSuppliersTouchedLocked(ids: Collection<String>, isoStamp: String = nowIso()) {
        if (ids.isEmpty()) return
        val map = loadSupplierTimestampMap()
        val delMap = loadDeletedSupplierMap()
        var delChanged = false
        ids.forEach { id ->
            if (id.isNotBlank()) {
                map[id] = isoStamp
                if (delMap.remove(id) != null) delChanged = true
            }
        }
        saveSupplierTimestampMap(map)
        if (delChanged) saveDeletedSupplierMap(delMap)
    }

    private suspend fun markSupplierDeletedLocked(id: String, isoStamp: String = nowIso()) {
        if (id.isBlank()) return
        val delMap = loadDeletedSupplierMap()
        delMap[id] = isoStamp
        saveDeletedSupplierMap(delMap)
        val tsMap = loadSupplierTimestampMap()
        if (tsMap.remove(id) != null) saveSupplierTimestampMap(tsMap)
    }

    private fun parseIsoToEpochMs(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val patterns = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pat in patterns) {
            runCatching {
                val sdf = SimpleDateFormat(pat, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val dt = sdf.parse(raw)
                if (dt != null) return dt.time
            }
        }
        return 0L
    }

    private fun normalizeSyncToken(raw: String): String {
        return Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('×', 'x')
            .replace('/', 'x')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun normalizeMatchKey(name: String, dimension: String): String {
        return "${normalizeSyncToken(name)}|${normalizeSyncToken(dimension)}"
    }

    private fun normalizeCanonicalProductKey(
        name: String,
        dimension: String,
        usine: String,
        colorName: String,
        finition: String
    ): String {
        return listOf(
            normalizeSyncToken(name),
            normalizeSyncToken(dimension),
            normalizeSyncToken(usine),
            normalizeSyncToken(colorName),
            normalizeSyncToken(finition)
        ).joinToString("|")
    }

    private fun computeLineStockQty(articleObj: JSONObject, existingPricingUnit: String): Int {
        val lineUnit = articleObj.optString("pricingUnit", "").trim().lowercase(Locale.ROOT)
        val dim = articleObj.optString("dimension", "")
        val isPlintheCrt = com.example.data.model.isPlintheCartonDimension(dim)
        val isPiece = !isPlintheCrt && (existingPricingUnit.equals("piece", ignoreCase = true) || lineUnit == "piece")
        val cartons = articleObj.optInt("cartons", 0).coerceAtLeast(0)
        val pieces = articleObj.optInt("pieces", 0).coerceAtLeast(0)
        return if (isPiece) {
            if (pieces > 0) pieces else cartons
        } else {
            if (cartons > 0) cartons else {
                val m2Total = articleObj.optDouble("m2Total", 0.0)
                val m2Crt = articleObj.optDouble("m2Carton", articleObj.optDouble("m2_carton", 1.0)).coerceAtLeast(0.01)
                if (m2Total > 0.0) kotlin.math.ceil(m2Total / m2Crt - 1e-6).toInt().coerceAtLeast(0) else 0
            }
        }
    }

    suspend fun exportLanSyncJson(): String = withContext(Dispatchers.IO) {
        val tsMap = loadProductTimestampMap()
        val custTsMap = loadCustomerTimestampMap()
        val supTsMap = loadSupplierTimestampMap()
        val deletedMap = loadDeletedProductMap()
        val deletedCustMap = loadDeletedCustomerMap()
        val deletedSupMap = loadDeletedSupplierMap()
        val appliedInvIds = loadAppliedStockInvoiceIds()
        val productsArr = JSONArray().apply {
            dao.getProductsSnapshot().map { it.toModel() }.forEach { p ->
                val stamp = tsMap[p.id]
                val safeImage = if (p.image.length <= 180_000) p.image else ""
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("usine", p.usine)
                    put("dimension", p.dimension)
                    put("m2Carton", p.m2Carton)
                    put("m2_carton", p.m2Carton)
                    put("pcs", p.pcs)
                    put("prix", p.prix)
                    put("prixAchat", p.prixAchat)
                    put("stock", p.stock)
                    put("color", p.color)
                    put("colorName", p.colorName)
                    put("image", safeImage)
                    put("finition", p.finition)
                    put("choix", p.choix)
                    put("categorie", p.categorie)
                    put("description", p.description)
                    put("pricingUnit", p.pricingUnit)
                    put("prixPiece", p.prixPiece)
                    put("unitsPerPalette", p.unitsPerPalette)
                    put("hasDuoTone", p.hasDuoTone)
                    put("tone1Name", p.tone1Name)
                    put("tone1Hex", p.tone1Hex)
                    put("tone2Name", p.tone2Name)
                    put("tone2Hex", p.tone2Hex)
                    if (!stamp.isNullOrBlank()) {
                        put("updatedAt", stamp)
                        put("stockUpdatedAt", stamp)
                    }
                })
            }
        }

        val deletedObj = JSONObject().apply { deletedMap.forEach { (k, v) -> put(k, v) } }
        val deletedCustObj = JSONObject().apply { deletedCustMap.forEach { (k, v) -> put(k, v) } }
        val deletedSupObj = JSONObject().apply { deletedSupMap.forEach { (k, v) -> put(k, v) } }

        val customersArr = JSONArray().apply {
            dao.getCustomersSnapshot().forEach { c ->
                val cStamp = custTsMap[c.id]
                put(JSONObject().apply {
                    put("id", c.id)
                    put("nom", c.nom)
                    put("tel", c.tel)
                    put("adresse", c.adresse)
                    put("dette", c.dette)
                    put("totalAchats", c.totalAchats)
                    put("isFavorite", c.isFavorite)
                    if (!cStamp.isNullOrBlank()) put("updatedAt", cStamp)
                })
            }
        }

        val suppliersArr = JSONArray().apply {
            dao.getSuppliersSnapshot().forEach { s ->
                val sStamp = supTsMap[s.id]
                put(JSONObject().apply {
                    put("id", s.id)
                    put("nom", s.nom)
                    put("contact", s.contact)
                    put("tel", s.tel)
                    put("adresse", s.adresse)
                    put("usineRepresentee", s.usineRepresentee)
                    put("soldeDette", s.soldeDette)
                    put("totalAchats", s.totalAchats)
                    if (!sStamp.isNullOrBlank()) put("updatedAt", sStamp)
                })
            }
        }

        val supplierMovementsArr = JSONArray().apply {
            dao.getSupplierMovementsSnapshot().take(500).forEach { sm ->
                put(JSONObject().apply {
                    put("id", sm.id)
                    put("supplierId", sm.supplierId)
                    put("date", sm.date)
                    put("type", sm.type)
                    put("montant", sm.montant)
                    put("motif", sm.motif)
                    put("pieceJointeRef", sm.pieceJointeRef ?: JSONObject.NULL)
                    put("auteur", sm.auteur)
                })
            }
        }

        val invoicesArr = JSONArray().apply {
            dao.getInvoicesSnapshot().take(500).forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id)
                    put("reference", inv.reference)
                    put("date", inv.date)
                    put("vendeur", inv.vendeur)
                    put("vendeurTel", inv.vendeurTel)
                    put("magasin", inv.magasin)
                    put("client", runCatching { JSONObject(inv.clientJson) }.getOrElse { JSONObject() })
                    put("articles", runCatching { JSONArray(inv.articlesJson) }.getOrElse { JSONArray() })
                    put("lignesLibres", runCatching { JSONArray(inv.lignesLibresJson) }.getOrElse { JSONArray() })
                    put("totalBrut", inv.totalBrut)
                    put("remise", inv.remise)
                    put("totalNet", inv.totalNet)
                    put("montantPaye", inv.montantPaye)
                    put("resteAPayer", inv.resteAPayer)
                    put("modePaiement", inv.modePaiement)
                    put("statut", inv.statut)
                    put("notes", inv.notes)
                    put("hidePrices", inv.hidePrices)
                    put("hideDetails", inv.hideDetails)
                    put("whatsappSentBeforePrint", inv.whatsappSentBeforePrint)
                })
            }
        }

        val caisseArr = JSONArray().apply {
            dao.getCaisseSnapshot().take(500).forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("date", m.date)
                    put("type", m.type)
                    put("motif", m.motif)
                    put("montant", m.montant)
                    put("auteur", m.auteur)
                    put("referenceFacture", m.referenceFacture ?: JSONObject.NULL)
                })
            }
        }

        val dailyCountsArr = JSONArray().apply {
            dao.getDailyCaisseCountsSnapshot().take(120).forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("date", d.date)
                    put("magasin", d.magasin)
                    put("auteur", d.auteur)
                    put("fondOuverture", d.fondOuverture)
                    put("ventesEspecesJour", d.ventesEspecesJour)
                    put("entreesDiversJour", d.entreesDiversJour)
                    put("sortiesJour", d.sortiesJour)
                    put("theorique", d.theorique)
                    put("compteReel", d.compteReel)
                    put("ecart", d.ecart)
                    put("notes", d.notes)
                })
            }
        }

        val packagingObj = runCatching {
            JSONObject(dao.getKv(KV_FACTORY_DIM_COLISAGE)?.jsonValue ?: "{}")
        }.getOrElse { JSONObject() }

        val store = getStoreInfoSnapshot()
        val storeObj = JSONObject().apply {
            put("nom", store.nom)
            put("adresse", store.adresse)
            put("tel", store.tel)
            put("tel2", store.tel2)
            put("slogan", store.slogan)
            put("whatsappQrPhone", store.whatsappQrPhone)
        }

        val appliedArr = JSONArray().apply { appliedInvIds.forEach { put(it) } }
        val zeroStockArr = JSONArray().apply { getZeroStockIdsSnapshot().forEach { put(it) } }

        JSONObject().apply {
            put("ok", true)
            put("app", "casaceram-pos")
            put("rev", currentSyncRevision)
            put("serverNowMs", System.currentTimeMillis())
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
            put("updatedAt", nowIso())
            put("products", productsArr)
            put("deletedProductIds", deletedObj)
            put("customers", customersArr)
            put("deletedCustomerIds", deletedCustObj)
            put("suppliers", suppliersArr)
            put("deletedSupplierIds", deletedSupObj)
            put("supplierMovements", supplierMovementsArr)
            put("invoices", invoicesArr)
            put("caisseMovements", caisseArr)
            put("dailyCaisseCounts", dailyCountsArr)
            put("packagingRules", packagingObj)
            put("storeInfo", storeObj)
            put("appliedStockInvoiceIds", appliedArr)
            put("zeroStockProductIds", zeroStockArr)
        }.toString()
    }

    suspend fun mergeLanSyncJson(rawJson: String): LanSyncMergeSummary = withContext(Dispatchers.IO) {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return@withContext LanSyncMergeSummary()
        var updatedProducts = 0
        var addedProducts = 0
        var deletedProducts = 0
        var addedCustomers = 0
        var updatedCustomers = 0
        var addedInvoices = 0
        var addedCaisse = 0

        val serverNowMs = System.currentTimeMillis()
        val clientNowMs = root.optLong("clientNowMs", 0L)
        val clockOffsetMs = if (clientNowMs > 0L) (serverNowMs - clientNowMs) else 0L
        val nowStamp = nowIso()

        val dirtyProductIds = mutableSetOf<String>()
        root.optJSONArray("dirtyProductIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotBlank()) dirtyProductIds.add(id)
            }
        }
        val dirtyCustomerIds = mutableSetOf<String>()
        root.optJSONArray("dirtyCustomerIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotBlank()) dirtyCustomerIds.add(id)
            }
        }
        val dirtySupplierIds = mutableSetOf<String>()
        root.optJSONArray("dirtySupplierIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotBlank()) dirtySupplierIds.add(id)
            }
        }

        val tsMap = loadProductTimestampMap()
        val custTsMap = loadCustomerTimestampMap()
        val supTsMap = loadSupplierTimestampMap()
        val deletedMap = loadDeletedProductMap()
        val deletedCustMap = loadDeletedCustomerMap()
        val deletedSupMap = loadDeletedSupplierMap()
        val appliedStockInvIds = loadAppliedStockInvoiceIds()
        val revertedStockInvIds = loadRevertedStockInvoiceIds()
        val appliedStockEvents = loadAppliedStockEventIds()
        var appliedInvChanged = false
        var revertedInvChanged = false
        var appliedEventChanged = false
        var supChanged = false

        val existingProducts = dao.getProductsSnapshot()
        val byId = existingProducts.associateBy { it.id }.toMutableMap()
        val byCanonical = existingProducts.associateBy {
            normalizeCanonicalProductKey(it.name, it.dimension, it.usine, it.colorName, it.finition)
        }.toMutableMap()
        val byLooseKey = existingProducts.associateBy { normalizeMatchKey(it.name, it.dimension) }.toMutableMap()
        // Maps incoming PC productId -> canonical Phone productId when deduplicated by key
        val incomingToLocalProdId = mutableMapOf<String, String>()

        db.withTransaction {
            // 1. Apply remote product deletions if newer than local edits
            root.optJSONObject("deletedProductIds")?.let { delObj ->
                val keys = delObj.keys()
                while (keys.hasNext()) {
                    val delId = keys.next().trim()
                    if (delId.isBlank()) continue
                    val rawDelTs = parseIsoToEpochMs(delObj.optString(delId, ""))
                    val adjDelTs = if (rawDelTs > 0L) rawDelTs + clockOffsetMs else serverNowMs
                    val localTsMs = parseIsoToEpochMs(tsMap[delId])
                    if (localTsMs == 0L || adjDelTs >= localTsMs) {
                        val existing = byId.remove(delId)
                        if (existing != null) {
                            byCanonical.remove(normalizeCanonicalProductKey(existing.name, existing.dimension, existing.usine, existing.colorName, existing.finition))
                            byLooseKey.remove(normalizeMatchKey(existing.name, existing.dimension))
                            dao.deleteProductById(delId)
                            deletedProducts += 1
                        }
                        tsMap.remove(delId)
                        deletedMap[delId] = nowStamp
                    }
                }
            }

            // 2. Merge product metadata (ZERO duplicate creation via canonical key; NEVER overwrite stock blindly on concurrent sales!)
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val incomingId = o.optString("id").trim()
                    val incomingName = o.optString("name").trim()
                    if (incomingId.isBlank() || incomingName.isBlank()) continue
                    val incomingDim = o.optString("dimension").trim()
                    val incomingUsine = o.optString("usine", "").trim()
                    val incomingColorName = o.optString("colorName", "").trim()
                    val incomingFinition = o.optString("finition", "").trim()
                    val rawRemoteTsMs = maxOf(
                        parseIsoToEpochMs(o.optString("stockUpdatedAt")),
                        parseIsoToEpochMs(o.optString("updatedAt"))
                    )
                    val adjustedRemoteTsMs = if (rawRemoteTsMs > 0L) rawRemoteTsMs + clockOffsetMs else 0L
                    val isExplicitDirty = dirtyProductIds.contains(incomingId)

                    val canonKey = normalizeCanonicalProductKey(incomingName, incomingDim, incomingUsine, incomingColorName, incomingFinition)
                    val existing = byId[incomingId] ?: byCanonical[canonKey]
                    val incomingStock = o.optInt("stock", existing?.stock ?: 0).coerceAtLeast(0)
                    val incomingM2 = when {
                        o.has("m2Carton") && !o.isNull("m2Carton") -> o.optDouble("m2Carton", existing?.m2Carton ?: 1.0)
                        o.has("m2_carton") && !o.isNull("m2_carton") -> o.optDouble("m2_carton", existing?.m2Carton ?: 1.0)
                        else -> existing?.m2Carton ?: 1.0
                    }.coerceAtLeast(0.01)

                    if (existing != null) {
                        incomingToLocalProdId[incomingId] = existing.id
                        val localTsMs = parseIsoToEpochMs(tsMap[existing.id])
                        val incomingIsNewer = isExplicitDirty ||
                            (adjustedRemoteTsMs > 0L && (localTsMs == 0L || adjustedRemoteTsMs > localTsMs))
                        if (incomingIsNewer) {
                            val nextPrix = if (o.has("prix") && !o.isNull("prix")) o.optDouble("prix", existing.prix).coerceAtLeast(0.0) else existing.prix
                            val nextPrixAchat = if (o.has("prixAchat") && !o.isNull("prixAchat")) o.optDouble("prixAchat", existing.prixAchat).coerceAtLeast(0.0) else existing.prixAchat
                            val nextPrixPiece = if (o.has("prixPiece") && !o.isNull("prixPiece")) o.optDouble("prixPiece", existing.prixPiece).coerceAtLeast(0.0) else existing.prixPiece
                            val nextUsine = if (o.has("usine") && !o.isNull("usine")) incomingUsine else existing.usine
                            val nextDim = incomingDim.ifBlank { existing.dimension }
                            val nextPcs = if (o.has("pcs") && !o.isNull("pcs")) o.optInt("pcs", existing.pcs).coerceAtLeast(1) else existing.pcs
                            val nextColor = o.optString("color", "").trim().ifBlank { existing.color }
                            val nextColorName = if (o.has("colorName") && !o.isNull("colorName")) incomingColorName else existing.colorName
                            val nextFinition = if (o.has("finition") && !o.isNull("finition")) incomingFinition else existing.finition
                            val nextChoix = if (o.has("choix") && !o.isNull("choix")) o.optString("choix", existing.choix).trim() else existing.choix
                            val nextCat = o.optString("categorie", "").trim().ifBlank { existing.categorie }
                            val nextDesc = if (o.has("description") && !o.isNull("description")) o.optString("description", existing.description) else existing.description
                            val nextUnit = o.optString("pricingUnit", "").trim().ifBlank { existing.pricingUnit }
                            val nextImage = o.optString("image", "").trim().takeIf { it.isNotBlank() && it.length <= 180_000 } ?: existing.image
                            val nextPal = if (o.has("unitsPerPalette") && !o.isNull("unitsPerPalette")) {
                                o.optInt("unitsPerPalette", existing.unitsPerPalette).coerceAtLeast(0)
                            } else existing.unitsPerPalette

                            // Preserve authoritative stock here — stock deltas come exclusively from
                            // idempotent stockAdjustments (step 2b) and idempotent invoices (step 4)!
                            val updated = existing.copy(
                                name = incomingName,
                                usine = nextUsine,
                                dimension = nextDim,
                                m2Carton = incomingM2,
                                pcs = nextPcs,
                                prix = nextPrix,
                                prixAchat = nextPrixAchat,
                                prixPiece = nextPrixPiece,
                                pricingUnit = nextUnit,
                                color = nextColor,
                                colorName = nextColorName,
                                finition = nextFinition,
                                choix = nextChoix,
                                categorie = nextCat,
                                description = nextDesc,
                                image = nextImage,
                                unitsPerPalette = nextPal,
                                hasDuoTone = if (o.has("hasDuoTone")) o.optBoolean("hasDuoTone", existing.hasDuoTone) else existing.hasDuoTone,
                                tone1Name = if (o.has("tone1Name")) o.optString("tone1Name", existing.tone1Name) else existing.tone1Name,
                                tone1Hex = if (o.has("tone1Hex")) o.optString("tone1Hex", existing.tone1Hex) else existing.tone1Hex,
                                tone2Name = if (o.has("tone2Name")) o.optString("tone2Name", existing.tone2Name) else existing.tone2Name,
                                tone2Hex = if (o.has("tone2Hex")) o.optString("tone2Hex", existing.tone2Hex) else existing.tone2Hex
                            )
                            if (updated != existing) {
                                dao.upsertProduct(updated)
                                byId[existing.id] = updated
                                byCanonical[normalizeCanonicalProductKey(updated.name, updated.dimension, updated.usine, updated.colorName, updated.finition)] = updated
                                byLooseKey[normalizeMatchKey(updated.name, updated.dimension)] = updated
                                updatedProducts += 1
                            }
                            tsMap[existing.id] = nowStamp
                            deletedMap.remove(existing.id)
                        }
                    } else {
                        val delTsMs = parseIsoToEpochMs(deletedMap[incomingId])
                        val blockedByLocalDelete = delTsMs > 0L && !isExplicitDirty && adjustedRemoteTsMs <= delTsMs
                        if (!blockedByLocalDelete && (isExplicitDirty || adjustedRemoteTsMs > 0L)) {
                            val newProdModel = com.example.data.model.applyDepotPackagingRules(
                                TileProduct(
                                    id = incomingId,
                                    name = incomingName,
                                    usine = incomingUsine,
                                    dimension = incomingDim.ifBlank { "60/60" },
                                    m2Carton = incomingM2,
                                    pcs = o.optInt("pcs", 1).coerceAtLeast(1),
                                    prix = o.optDouble("prix", 0.0).coerceAtLeast(0.0),
                                    prixAchat = o.optDouble("prixAchat", 0.0).coerceAtLeast(0.0),
                                    stock = incomingStock,
                                    color = o.optString("color", "#94a3b8").ifBlank { "#94a3b8" },
                                    colorName = incomingColorName.ifBlank { "Gris" },
                                    image = o.optString("image", "").trim().takeIf { it.length <= 180_000 } ?: "",
                                    finition = incomingFinition,
                                    choix = o.optString("choix", "1er Choix"),
                                    categorie = o.optString("categorie", "sol").ifBlank { "sol" },
                                    description = o.optString("description", ""),
                                    pricingUnit = o.optString("pricingUnit", "carton").ifBlank { "carton" },
                                    prixPiece = o.optDouble("prixPiece", 0.0).coerceAtLeast(0.0),
                                    unitsPerPalette = o.optInt("unitsPerPalette", 0).coerceAtLeast(0),
                                    hasDuoTone = o.optBoolean("hasDuoTone", false),
                                    tone1Name = o.optString("tone1Name", ""),
                                    tone1Hex = o.optString("tone1Hex", ""),
                                    tone2Name = o.optString("tone2Name", ""),
                                    tone2Hex = o.optString("tone2Hex", "")
                                )
                            )
                            val newProd = newProdModel.toEntity()
                            dao.upsertProduct(newProd)
                            byId[newProd.id] = newProd
                            byCanonical[normalizeCanonicalProductKey(newProd.name, newProd.dimension, newProd.usine, newProd.colorName, newProd.finition)] = newProd
                            byLooseKey[normalizeMatchKey(newProd.name, newProd.dimension)] = newProd
                            incomingToLocalProdId[incomingId] = newProd.id
                            tsMap[newProd.id] = nowStamp
                            deletedMap.remove(newProd.id)
                            addedProducts += 1
                        }
                    }
                }
            }

            // 2b. Apply idempotent PC manual stock adjustments (Inventaire / Palette / +− buttons) ONCE per eventId
            root.optJSONArray("stockAdjustments")?.let { adjArr ->
                for (i in 0 until adjArr.length()) {
                    val ev = adjArr.optJSONObject(i) ?: continue
                    val evId = ev.optString("eventId").trim()
                    val rawPid = ev.optString("productId").trim()
                    if (evId.isBlank() || rawPid.isBlank() || evId in appliedStockEvents) continue
                    val targetId = incomingToLocalProdId[rawPid] ?: rawPid
                    val target = byId[targetId] ?: continue
                    val mode = ev.optString("mode", "delta").trim().lowercase(Locale.ROOT)
                    val value = ev.optInt("value", 0)
                    val nextStock = when (mode) {
                        "set" -> value.coerceAtLeast(0)
                        else -> (target.stock + value).coerceAtLeast(0)
                    }
                    if (nextStock != target.stock) {
                        val updated = target.copy(stock = nextStock)
                        dao.upsertProduct(updated)
                        byId[target.id] = updated
                        byCanonical[normalizeCanonicalProductKey(updated.name, updated.dimension, updated.usine, updated.colorName, updated.finition)] = updated
                        byLooseKey[normalizeMatchKey(updated.name, updated.dimension)] = updated
                        tsMap[target.id] = nowStamp
                        updatedProducts += 1
                    }
                    appliedStockEvents.add(evId)
                    appliedEventChanged = true
                }
            }

            // 3. Merge Customers (deletions + new + updates + dedup by nom+tel)
            val existingCustList = dao.getCustomersSnapshot()
            val existingCustMap = existingCustList.associateBy { it.id }.toMutableMap()
            val existingCustByKey = existingCustList.associateBy {
                "${normalizeSyncToken(it.nom)}|${it.tel.filter { ch -> ch.isDigit() }}"
            }.toMutableMap()
            root.optJSONObject("deletedCustomerIds")?.let { delObj ->
                val keys = delObj.keys()
                while (keys.hasNext()) {
                    val delId = keys.next().trim()
                    if (delId.isBlank()) continue
                    val rawDelTs = parseIsoToEpochMs(delObj.optString(delId, ""))
                    val adjDelTs = if (rawDelTs > 0L) rawDelTs + clockOffsetMs else serverNowMs
                    val localTs = parseIsoToEpochMs(custTsMap[delId])
                    if (localTs == 0L || adjDelTs >= localTs) {
                        val removed = existingCustMap.remove(delId)
                        if (removed != null) {
                            existingCustByKey.remove("${normalizeSyncToken(removed.nom)}|${removed.tel.filter { ch -> ch.isDigit() }}")
                            dao.deleteCustomerById(delId)
                            updatedCustomers += 1
                        }
                        custTsMap.remove(delId)
                        deletedCustMap[delId] = nowStamp
                    }
                }
            }
            root.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cid = o.optString("id").trim()
                    val cnom = o.optString("nom").trim()
                    if (cid.isBlank() || cnom.isBlank()) continue
                    val ctel = o.optString("tel", "")
                    val cKey = "${normalizeSyncToken(cnom)}|${ctel.filter { ch -> ch.isDigit() }}"
                    val rawCustTs = parseIsoToEpochMs(o.optString("updatedAt"))
                    val adjCustTs = if (rawCustTs > 0L) rawCustTs + clockOffsetMs else 0L
                    val isDirtyCust = dirtyCustomerIds.contains(cid)
                    val existing = existingCustMap[cid] ?: existingCustByKey[cKey]
                    if (existing == null) {
                        val delTs = parseIsoToEpochMs(deletedCustMap[cid])
                        if (delTs == 0L || isDirtyCust || adjCustTs > delTs) {
                            val ent = Customer(
                                id = cid,
                                nom = cnom,
                                tel = ctel,
                                adresse = o.optString("adresse", ""),
                                dette = o.optDouble("dette", 0.0).coerceAtLeast(0.0),
                                totalAchats = o.optDouble("totalAchats", 0.0).coerceAtLeast(0.0),
                                isFavorite = o.optBoolean("isFavorite", false)
                            ).toEntity()
                            dao.upsertCustomer(ent)
                            existingCustMap[cid] = ent
                            existingCustByKey[cKey] = ent
                            custTsMap[cid] = nowStamp
                            deletedCustMap.remove(cid)
                            addedCustomers += 1
                        }
                    } else {
                        val localCustTs = parseIsoToEpochMs(custTsMap[existing.id])
                        if (isDirtyCust || (adjCustTs > 0L && (localCustTs == 0L || adjCustTs > localCustTs))) {
                            val updatedCust = existing.copy(
                                nom = cnom,
                                tel = ctel.ifBlank { existing.tel },
                                adresse = o.optString("adresse", existing.adresse),
                                dette = if (o.has("dette") && !o.isNull("dette")) o.optDouble("dette", existing.dette).coerceAtLeast(0.0) else existing.dette,
                                totalAchats = if (o.has("totalAchats") && !o.isNull("totalAchats")) o.optDouble("totalAchats", existing.totalAchats).coerceAtLeast(0.0) else existing.totalAchats,
                                isFavorite = if (o.has("isFavorite")) o.optBoolean("isFavorite", existing.isFavorite) else existing.isFavorite
                            )
                            if (updatedCust != existing) {
                                dao.upsertCustomer(updatedCust)
                                existingCustMap[existing.id] = updatedCust
                                existingCustByKey[cKey] = updatedCust
                                updatedCustomers += 1
                            }
                            custTsMap[existing.id] = nowStamp
                        }
                    }
                }
            }

            // 3b. Merge Suppliers (deletions + new + updates) & Supplier Movements
            val existingSupMap = dao.getSuppliersSnapshot().associateBy { it.id }.toMutableMap()
            root.optJSONObject("deletedSupplierIds")?.let { delObj ->
                val keys = delObj.keys()
                while (keys.hasNext()) {
                    val delId = keys.next().trim()
                    if (delId.isBlank()) continue
                    val rawDelTs = parseIsoToEpochMs(delObj.optString(delId, ""))
                    val adjDelTs = if (rawDelTs > 0L) rawDelTs + clockOffsetMs else serverNowMs
                    val localTs = parseIsoToEpochMs(supTsMap[delId])
                    if (localTs == 0L || adjDelTs >= localTs) {
                        if (existingSupMap.remove(delId) != null) {
                            dao.deleteSupplierById(delId)
                            supChanged = true
                        }
                        supTsMap.remove(delId)
                        deletedSupMap[delId] = nowStamp
                    }
                }
            }
            root.optJSONArray("suppliers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val sid = o.optString("id").trim()
                    val snom = o.optString("nom").trim()
                    if (sid.isBlank() || snom.isBlank()) continue
                    val rawSupTs = parseIsoToEpochMs(o.optString("updatedAt"))
                    val adjSupTs = if (rawSupTs > 0L) rawSupTs + clockOffsetMs else 0L
                    val isDirtySup = dirtySupplierIds.contains(sid)
                    val existing = existingSupMap[sid]
                    if (existing == null) {
                        val delTs = parseIsoToEpochMs(deletedSupMap[sid])
                        if (delTs == 0L || isDirtySup || adjSupTs > delTs) {
                            val ent = Supplier(
                                id = sid,
                                nom = snom,
                                contact = o.optString("contact", ""),
                                tel = o.optString("tel", ""),
                                adresse = o.optString("adresse", ""),
                                usineRepresentee = o.optString("usineRepresentee", ""),
                                soldeDette = o.optDouble("soldeDette", 0.0),
                                totalAchats = o.optDouble("totalAchats", 0.0)
                            ).toEntity()
                            dao.upsertSupplier(ent)
                            existingSupMap[sid] = ent
                            supTsMap[sid] = nowStamp
                            deletedSupMap.remove(sid)
                            supChanged = true
                        }
                    } else {
                        val localSupTs = parseIsoToEpochMs(supTsMap[sid])
                        if (isDirtySup || (adjSupTs > 0L && (localSupTs == 0L || adjSupTs > localSupTs))) {
                            val updatedSup = existing.copy(
                                nom = snom,
                                contact = o.optString("contact", existing.contact),
                                tel = o.optString("tel", existing.tel),
                                adresse = o.optString("adresse", existing.adresse),
                                usineRepresentee = o.optString("usineRepresentee", existing.usineRepresentee),
                                soldeDette = if (o.has("soldeDette") && !o.isNull("soldeDette")) o.optDouble("soldeDette", existing.soldeDette) else existing.soldeDette,
                                totalAchats = if (o.has("totalAchats") && !o.isNull("totalAchats")) o.optDouble("totalAchats", existing.totalAchats) else existing.totalAchats
                            )
                            if (updatedSup != existing) {
                                dao.upsertSupplier(updatedSup)
                                existingSupMap[sid] = updatedSup
                                supChanged = true
                            }
                            supTsMap[sid] = nowStamp
                        }
                    }
                }
            }
            root.optJSONArray("supplierMovements")?.let { arr ->
                val existingSupMovIds = dao.getSupplierMovementsSnapshot().map { it.id }.toHashSet()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val smId = o.optString("id").trim()
                    val supId = o.optString("supplierId").trim()
                    if (smId.isBlank() || supId.isBlank() || existingSupMovIds.contains(smId)) continue
                    dao.insertSupplierMovement(
                        SupplierMovement(
                            id = smId,
                            supplierId = supId,
                            date = o.optString("date", nowStamp),
                            type = o.optString("type", "versement"),
                            montant = o.optDouble("montant", 0.0).coerceAtLeast(0.0),
                            motif = o.optString("motif", ""),
                            pieceJointeRef = if (o.isNull("pieceJointeRef")) null else o.optString("pieceJointeRef").takeIf { it.isNotBlank() },
                            auteur = o.optString("auteur", "PC")
                        ).toEntity()
                    )
                    existingSupMovIds.add(smId)
                    supChanged = true
                }
            }

            // 4. Merge Invoices (dedup by ID AND reference) + EXACT-ONCE stock deduction for new PC sales!
            root.optJSONArray("invoices")?.let { arr ->
                val existingInvoices = dao.getInvoicesSnapshot()
                val existingInvMap = existingInvoices.associateBy { it.id }.toMutableMap()
                val existingByRef = existingInvoices.associateBy { it.reference.trim().uppercase(Locale.ROOT) }.toMutableMap()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val invId = o.optString("id").trim()
                    val ref = o.optString("reference").trim()
                    if (invId.isBlank() || ref.isBlank()) continue
                    val refKey = ref.uppercase(Locale.ROOT)
                    val existing = existingInvMap[invId] ?: existingByRef[refKey]
                    val targetInvId = existing?.id ?: invId
                    val clientObj = o.optJSONObject("client") ?: JSONObject().put("nom", "Client Comptoir")
                    val articlesArr = o.optJSONArray("articles") ?: JSONArray()
                    val freeArr = o.optJSONArray("lignesLibres") ?: JSONArray()
                    val nextStatut = o.optString("statut", existing?.statut ?: "Payé")
                    val nextInv = com.example.data.local.InvoiceEntity(
                        id = targetInvId,
                        reference = ref,
                        date = o.optString("date", existing?.date ?: nowStamp),
                        vendeur = o.optString("vendeur", existing?.vendeur ?: "Kader"),
                        magasin = o.optString("magasin", existing?.magasin ?: "Depot"),
                        clientJson = clientObj.toString(),
                        articlesJson = articlesArr.toString(),
                        lignesLibresJson = freeArr.toString(),
                        totalBrut = o.optDouble("totalBrut", existing?.totalBrut ?: 0.0).coerceAtLeast(0.0),
                        remise = o.optDouble("remise", existing?.remise ?: 0.0).coerceAtLeast(0.0),
                        totalNet = o.optDouble("totalNet", existing?.totalNet ?: 0.0).coerceAtLeast(0.0),
                        montantPaye = o.optDouble("montantPaye", existing?.montantPaye ?: 0.0).coerceAtLeast(0.0),
                        resteAPayer = o.optDouble("resteAPayer", existing?.resteAPayer ?: 0.0).coerceAtLeast(0.0),
                        modePaiement = o.optString("modePaiement", existing?.modePaiement ?: "Espèces"),
                        statut = nextStatut,
                        notes = o.optString("notes", existing?.notes ?: ""),
                        vendeurTel = o.optString("vendeurTel", existing?.vendeurTel ?: ""),
                        hidePrices = o.optBoolean("hidePrices", existing?.hidePrices ?: false),
                        hideDetails = o.optBoolean("hideDetails", existing?.hideDetails ?: false),
                        whatsappSentBeforePrint = o.optBoolean("whatsappSentBeforePrint", existing?.whatsappSentBeforePrint ?: false)
                    )
                    val isDevis = nextStatut.equals("Devis", ignoreCase = true) || ref.startsWith("DEV", ignoreCase = true)
                    val isAvoir = nextStatut.equals("Avoir", ignoreCase = true) || ref.startsWith("AVR", ignoreCase = true)
                    val isCancelled = nextStatut.equals("Annulée", ignoreCase = true) || nextStatut.equals("Annulee", ignoreCase = true)
                    val isRealSale = !isDevis && !isAvoir && !isCancelled

                    if (existing == null) {
                        dao.upsertInvoice(nextInv)
                        existingInvMap[targetInvId] = nextInv
                        existingByRef[refKey] = nextInv
                        addedInvoices += 1

                        // Deduct stock ONCE for this brand-new PC sale (NEVER double-deduct!)
                        if (isRealSale && targetInvId !in appliedStockInvIds && invId !in appliedStockInvIds) {
                            for (ai in 0 until articlesArr.length()) {
                                val lineObj = articlesArr.optJSONObject(ai) ?: continue
                                val rawPid = lineObj.optString("productId").trim()
                                if (rawPid.isBlank() || rawPid.startsWith("onetime_")) continue
                                val resolvedPid = incomingToLocalProdId[rawPid] ?: rawPid
                                val prod = byId[resolvedPid]
                                    ?: byLooseKey[normalizeMatchKey(lineObj.optString("name", ""), lineObj.optString("dimension", ""))]
                                    ?: continue
                                val qtyDeduct = computeLineStockQty(lineObj, prod.pricingUnit)
                                if (qtyDeduct > 0) {
                                    val nextStock = (prod.stock - qtyDeduct).coerceAtLeast(0)
                                    val updatedProd = prod.copy(stock = nextStock)
                                    dao.upsertProduct(updatedProd)
                                    byId[prod.id] = updatedProd
                                    byCanonical[normalizeCanonicalProductKey(updatedProd.name, updatedProd.dimension, updatedProd.usine, updatedProd.colorName, updatedProd.finition)] = updatedProd
                                    byLooseKey[normalizeMatchKey(updatedProd.name, updatedProd.dimension)] = updatedProd
                                    tsMap[prod.id] = nowStamp
                                    updatedProducts += 1
                                }
                            }
                            appliedStockInvIds.add(targetInvId)
                            appliedStockInvIds.add(invId)
                            appliedInvChanged = true
                        }
                    } else {
                        val wasCancelled = existing.statut.equals("Annulée", ignoreCase = true) || existing.statut.equals("Annulee", ignoreCase = true)
                        val paymentOrStatusChanged =
                            kotlin.math.abs(nextInv.montantPaye - existing.montantPaye) > 0.01 ||
                                kotlin.math.abs(nextInv.resteAPayer - existing.resteAPayer) > 0.01 ||
                                kotlin.math.abs(nextInv.totalNet - existing.totalNet) > 0.01 ||
                                nextInv.statut != existing.statut ||
                                nextInv.modePaiement != existing.modePaiement
                        if (paymentOrStatusChanged) {
                            dao.upsertInvoice(nextInv)
                            existingInvMap[targetInvId] = nextInv
                            existingByRef[refKey] = nextInv
                            addedInvoices += 1
                            // If a previously applied real sale was cancelled on PC, restore stock ONCE!
                            if (isCancelled && !wasCancelled && targetInvId !in revertedStockInvIds) {
                                for (ai in 0 until articlesArr.length()) {
                                    val lineObj = articlesArr.optJSONObject(ai) ?: continue
                                    val rawPid = lineObj.optString("productId").trim()
                                    if (rawPid.isBlank() || rawPid.startsWith("onetime_")) continue
                                    val resolvedPid = incomingToLocalProdId[rawPid] ?: rawPid
                                    val prod = byId[resolvedPid]
                                        ?: byLooseKey[normalizeMatchKey(lineObj.optString("name", ""), lineObj.optString("dimension", ""))]
                                        ?: continue
                                    val qtyRestore = computeLineStockQty(lineObj, prod.pricingUnit)
                                    if (qtyRestore > 0) {
                                        val updatedProd = prod.copy(stock = (prod.stock + qtyRestore).coerceAtLeast(0))
                                        dao.upsertProduct(updatedProd)
                                        byId[prod.id] = updatedProd
                                        tsMap[prod.id] = nowStamp
                                        updatedProducts += 1
                                    }
                                }
                                revertedStockInvIds.add(targetInvId)
                                revertedInvChanged = true
                            }
                        }
                    }
                }
            }

            // 5. Merge Caisse Movements
            root.optJSONArray("caisseMovements")?.let { arr ->
                val existingCaisseIds = dao.getCaisseSnapshot().map { it.id }.toHashSet()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val mid = o.optString("id").trim()
                    if (mid.isBlank() || existingCaisseIds.contains(mid)) continue
                    val mov = CaisseMovement(
                        id = mid,
                        date = o.optString("date", nowStamp),
                        type = o.optString("type", "entree"),
                        motif = o.optString("motif", "Mouvement PC"),
                        montant = o.optDouble("montant", 0.0).coerceAtLeast(0.0),
                        auteur = o.optString("auteur", "Kader"),
                        referenceFacture = if (o.isNull("referenceFacture")) null else o.optString("referenceFacture").takeIf { it.isNotBlank() }
                    )
                    dao.insertCaisseMovement(mov.toEntity())
                    existingCaisseIds.add(mid)
                    addedCaisse += 1
                }
            }

            // 6. Merge Daily Caisse Counts
            root.optJSONArray("dailyCaisseCounts")?.let { arr ->
                val existingIds = dao.getDailyCaisseCountsSnapshot().map { it.id }.toHashSet()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val did = o.optString("id").trim()
                    if (did.isBlank() || existingIds.contains(did)) continue
                    dao.insertDailyCaisseCount(
                        DailyCaisseCount(
                            id = did,
                            date = o.optString("date", nowStamp),
                            magasin = o.optString("magasin", "Depot"),
                            auteur = o.optString("auteur", "Kader"),
                            fondOuverture = o.optDouble("fondOuverture", 0.0),
                            ventesEspecesJour = o.optDouble("ventesEspecesJour", 0.0),
                            entreesDiversJour = o.optDouble("entreesDiversJour", 0.0),
                            sortiesJour = o.optDouble("sortiesJour", 0.0),
                            theorique = o.optDouble("theorique", 0.0),
                            compteReel = o.optDouble("compteReel", 0.0),
                            ecart = o.optDouble("ecart", 0.0),
                            notes = o.optString("notes", "")
                        ).toEntity()
                    )
                    existingIds.add(did)
                    addedCaisse += 1
                }
            }

            // 7. Merge Factory+Dimension Packaging Rules
            root.optJSONObject("packagingRules")?.let { pkgObj ->
                val keys = pkgObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = pkgObj.optJSONObject(k) ?: continue
                    val parts = k.split("|")
                    if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        val m2 = item.optDouble("m2Carton", item.optDouble("m2", 0.0))
                        val pcs = item.optInt("pcsPerCarton", item.optInt("pcs", 0))
                        val pal = item.optInt("unitsPerPalette", item.optInt("pal", 0))
                        if (m2 > 0.0) {
                            rememberFactoryDimPackagingLocalOnly(parts[0], parts[1], m2, pcs, pal)
                        }
                    }
                }
            }

            // 8. Merge StoreInfo if explicitly edited on PC
            if (root.optBoolean("storeInfoDirty", false)) {
                root.optJSONObject("storeInfo")?.let { sObj ->
                    val current = getStoreInfoSnapshot()
                    val merged = current.copy(
                        nom = sObj.optString("nom", "").ifBlank { current.nom },
                        adresse = sObj.optString("adresse", "").ifBlank { current.adresse },
                        tel = sObj.optString("tel", "").ifBlank { current.tel },
                        tel2 = sObj.optString("tel2", "").ifBlank { current.tel2 },
                        slogan = sObj.optString("slogan", "").ifBlank { current.slogan }
                    )
                    dao.putKv(AppKvEntity(KV_STORE_INFO, PosJsonMapper.storeInfoToJson(merged)))
                }
            }

            // 9. Merge informational Zero-Stock list (purely informational, union of valid IDs)
            root.optJSONArray("zeroStockProductIds")?.let { arr ->
                val localZero = parseStringSetJson(dao.getKv(KV_ZERO_STOCK_IDS)?.jsonValue).toMutableSet()
                val beforeSize = localZero.size
                for (i in 0 until arr.length()) {
                    val rawId = arr.optString(i).trim()
                    if (rawId.isBlank()) continue
                    val resolvedId = incomingToLocalProdId[rawId] ?: rawId
                    if (byId.containsKey(resolvedId)) {
                        localZero.add(resolvedId)
                    }
                }
                if (localZero.size != beforeSize) {
                    val out = JSONArray()
                    localZero.sorted().forEach { out.put(it) }
                    dao.putKv(AppKvEntity(KV_ZERO_STOCK_IDS, out.toString()))
                }
            }
        }

        if (updatedProducts > 0 || addedProducts > 0 || deletedProducts > 0) {
            saveProductTimestampMap(tsMap)
            saveDeletedProductMap(deletedMap)
        }
        if (addedCustomers > 0 || updatedCustomers > 0) {
            saveCustomerTimestampMap(custTsMap)
            saveDeletedCustomerMap(deletedCustMap)
        }
        if (supChanged) {
            saveSupplierTimestampMap(supTsMap)
            saveDeletedSupplierMap(deletedSupMap)
        }
        if (appliedInvChanged) saveAppliedStockInvoiceIds(appliedStockInvIds)
        if (revertedInvChanged) saveRevertedStockInvoiceIds(revertedStockInvIds)
        if (appliedEventChanged) saveAppliedStockEventIds(appliedStockEvents)

        val summary = LanSyncMergeSummary(
            updatedProducts = updatedProducts,
            addedProducts = addedProducts,
            deletedProducts = deletedProducts,
            addedCustomers = addedCustomers,
            updatedCustomers = updatedCustomers,
            addedInvoices = addedInvoices,
            addedCaisse = addedCaisse
        )
        if (summary.totalChanges > 0 || supChanged) {
            bumpSyncRevision()
        }
        summary
    }

    private fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun shortId(): String = UUID.randomUUID().toString().take(6)

    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0
}
