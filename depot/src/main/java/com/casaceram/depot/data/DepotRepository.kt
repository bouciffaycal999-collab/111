package com.casaceram.depot.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.casaceram.depot.util.DepotPhotosAndPrint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

/**
 * Pure deterministic engine for daily, weekly, and monthly Showroom Caisse accounting.
 *
 * CRITICAL RULE (NO DOUBLE COUNTING):
 * - Every Bon d'achat is accounted strictly on its `bonDate` (purchase date at the showroom).
 * - If the client picks up merchandise later (`pickupDate != bonDate`), the Bon ALSO appears
 *   highlighted on `pickupDate`, but contributes 0 DA to `pickupDate`'s caisse total.
 * - Across multi-day periods (Week/Month), every Bon is summed strictly by `bonDate in start..end`
 *   so it is counted AT MOST ONCE.
 */
object DepotCaisseEngine {

    val DEFAULT_STORES = listOf(
        StoreInfo(
            id = "store_ihab",
            name = "Ihab Showroom",
            managerName = "Ihab",
            colorHex = "#F59E0B",
            sortOrder = 0
        ),
        StoreInfo(
            id = "store_zohir",
            name = "Zohir Showroom",
            managerName = "Zohir",
            colorHex = "#38BDF8",
            sortOrder = 1
        )
    )

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("casaceram_depot_pin_v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun computeDaySummary(
        dateKey: String,
        stores: List<StoreInfo>,
        allBons: List<BonAchat>,
        allAdjustments: List<CaisseAdjustment>,
        storeFilterId: String? = null
    ): DayCaisseSummary {
        val scopedBonsOfDay = allBons
            .filter { it.bonDate == dateKey && (storeFilterId == null || it.storeId == storeFilterId) }
            .sortedByDescending { it.createdAt }

        // Deferred pickups: physically picked up on `dateKey`, but bought on an EARLIER/DIFFERENT `bonDate`.
        // Displayed highlighted on `dateKey` for warehouse visibility, NEVER counted in `dateKey`'s caisse!
        val scopedDeferredPickups = allBons
            .filter { it.pickupDate == dateKey && it.bonDate != dateKey && (storeFilterId == null || it.storeId == storeFilterId) }
            .sortedByDescending { it.createdAt }

        val scopedAdjustments = allAdjustments
            .filter { it.entryDate == dateKey && (storeFilterId == null || it.storeId == storeFilterId) }
            .sortedByDescending { it.createdAt }

        val totalBons = round2(scopedBonsOfDay.sumOf { it.montant })
        val totalAdd = round2(scopedAdjustments.filter { it.isAdd }.sumOf { it.montant })
        val totalRem = round2(scopedAdjustments.filter { !it.isAdd }.sumOf { it.montant })
        val caisseNette = round2(totalBons + totalAdd - totalRem)

        val storeSummaries = stores.map { store ->
            val sBons = allBons.filter { it.storeId == store.id && it.bonDate == dateKey }
            val sDeferred = allBons.filter { it.storeId == store.id && it.pickupDate == dateKey && it.bonDate != dateKey }
            val sAdj = allAdjustments.filter { it.storeId == store.id && it.entryDate == dateKey }
            val sTotalBons = round2(sBons.sumOf { it.montant })
            val sAdd = round2(sAdj.filter { it.isAdd }.sumOf { it.montant })
            val sRem = round2(sAdj.filter { !it.isAdd }.sumOf { it.montant })
            StoreCaisseSummary(
                store = store,
                totalBons = sTotalBons,
                bonsCount = sBons.size,
                totalAdditions = sAdd,
                totalRemovals = sRem,
                caisseNette = round2(sTotalBons + sAdd - sRem),
                deferredPickupsCount = sDeferred.size,
                incompleteBonsCount = sBons.count { it.isIncomplete() }
            )
        }

        return DayCaisseSummary(
            dateKey = dateKey,
            storeFilterId = storeFilterId,
            bonsOfDay = scopedBonsOfDay,
            deferredPickupsOnDay = scopedDeferredPickups,
            adjustmentsOfDay = scopedAdjustments,
            totalBons = totalBons,
            totalAdditions = totalAdd,
            totalRemovals = totalRem,
            caisseNette = caisseNette,
            completeCount = scopedBonsOfDay.count { !it.isIncomplete() },
            incompleteCount = scopedBonsOfDay.count { it.isIncomplete() },
            storeSummaries = storeSummaries
        )
    }

    fun computePeriodReport(
        period: ReportPeriod,
        anchorDate: String,
        stores: List<StoreInfo>,
        allBons: List<BonAchat>,
        allAdjustments: List<CaisseAdjustment>,
        storeFilterId: String? = null
    ): PeriodCaisseReport {
        val (startDate, endDate, title) = when (period) {
            ReportPeriod.DAY -> Triple(
                anchorDate,
                anchorDate,
                "Caisse Journalière — ${DateKeyUtils.formatFrShort(anchorDate)}"
            )
            ReportPeriod.WEEK -> {
                val (s, e) = DateKeyUtils.weekRange(anchorDate)
                Triple(
                    s,
                    e,
                    "Caisse Semaine — ${DateKeyUtils.formatFrShort(s)} au ${DateKeyUtils.formatFrShort(e)}"
                )
            }
            ReportPeriod.MONTH -> {
                val (s, e) = DateKeyUtils.monthRange(anchorDate)
                Triple(
                    s,
                    e,
                    "Caisse Mois — ${DateKeyUtils.formatFrMonth(anchorDate)}"
                )
            }
        }

        val storeFilterName = if (storeFilterId == null) {
            "Tous les magasins"
        } else {
            stores.firstOrNull { it.id == storeFilterId }?.name ?: "Magasin"
        }

        // STRICT accounting by bonDate in [startDate, endDate] — zero double counting!
        val bonsInPeriod = allBons.filter { bon ->
            bon.bonDate >= startDate && bon.bonDate <= endDate &&
                (storeFilterId == null || bon.storeId == storeFilterId)
        }.sortedWith(compareByDescending<BonAchat> { it.bonDate }.thenByDescending { it.createdAt })

        // Deferred pickups physically collected during this period whose bonDate was OUTSIDE this period (or earlier for DAY).
        val deferredPickupsInPeriod = allBons.filter { bon ->
            val pickedUpHere = bon.pickupDate >= startDate && bon.pickupDate <= endDate
            val accountedOutside = bon.bonDate < startDate || bon.bonDate > endDate
            pickedUpHere && accountedOutside &&
                (storeFilterId == null || bon.storeId == storeFilterId)
        }.sortedByDescending { it.pickupDate }

        val adjustmentsInPeriod = allAdjustments.filter { adj ->
            adj.entryDate >= startDate && adj.entryDate <= endDate &&
                (storeFilterId == null || adj.storeId == storeFilterId)
        }.sortedWith(compareByDescending<CaisseAdjustment> { it.entryDate }.thenByDescending { it.createdAt })

        val totalBons = round2(bonsInPeriod.sumOf { it.montant })
        val totalAdd = round2(adjustmentsInPeriod.filter { it.isAdd }.sumOf { it.montant })
        val totalRem = round2(adjustmentsInPeriod.filter { !it.isAdd }.sumOf { it.montant })
        val caisseNette = round2(totalBons + totalAdd - totalRem)

        val storeSummaries = stores
            .filter { storeFilterId == null || it.id == storeFilterId }
            .map { store ->
                val sBons = bonsInPeriod.filter { it.storeId == store.id }
                val sDeferred = deferredPickupsInPeriod.filter { it.storeId == store.id }
                val sAdj = adjustmentsInPeriod.filter { it.storeId == store.id }
                val sTotalBons = round2(sBons.sumOf { it.montant })
                val sAdd = round2(sAdj.filter { it.isAdd }.sumOf { it.montant })
                val sRem = round2(sAdj.filter { !it.isAdd }.sumOf { it.montant })
                StoreCaisseSummary(
                    store = store,
                    totalBons = sTotalBons,
                    bonsCount = sBons.size,
                    totalAdditions = sAdd,
                    totalRemovals = sRem,
                    caisseNette = round2(sTotalBons + sAdd - sRem),
                    deferredPickupsCount = sDeferred.size,
                    incompleteBonsCount = sBons.count { it.isIncomplete() }
                )
            }

        val activeDates = (bonsInPeriod.map { it.bonDate } + adjustmentsInPeriod.map { it.entryDate })
            .distinct()
            .sortedDescending()

        val dailyBreakdown = activeDates.map { day ->
            val dBons = bonsInPeriod.filter { it.bonDate == day }
            val dAdj = adjustmentsInPeriod.filter { it.entryDate == day }
            val dTotBons = round2(dBons.sumOf { it.montant })
            val dAdd = round2(dAdj.filter { it.isAdd }.sumOf { it.montant })
            val dRem = round2(dAdj.filter { !it.isAdd }.sumOf { it.montant })
            DayBreakdownRow(
                dateKey = day,
                bonsCount = dBons.size,
                totalBons = dTotBons,
                totalAdditions = dAdd,
                totalRemovals = dRem,
                caisseNette = round2(dTotBons + dAdd - dRem),
                incompleteCount = dBons.count { it.isIncomplete() }
            )
        }

        val incompleteBons = bonsInPeriod.filter { it.isIncomplete() }

        return PeriodCaisseReport(
            period = period,
            startDate = startDate,
            endDate = endDate,
            title = title,
            storeFilterId = storeFilterId,
            storeFilterName = storeFilterName,
            totalBons = totalBons,
            bonsCount = bonsInPeriod.size,
            totalAdditions = totalAdd,
            totalRemovals = totalRem,
            caisseNette = caisseNette,
            completeBonsCount = bonsInPeriod.size - incompleteBons.size,
            incompleteBonsCount = incompleteBons.size,
            bonsInPeriod = bonsInPeriod,
            deferredPickupsInPeriod = deferredPickupsInPeriod,
            adjustmentsInPeriod = adjustmentsInPeriod,
            incompleteBons = incompleteBons,
            storeSummaries = storeSummaries,
            dailyBreakdown = dailyBreakdown
        )
    }

    fun exportBackupJson(
        stores: List<StoreInfo>,
        bons: List<BonAchat>,
        adjustments: List<CaisseAdjustment>
    ): String {
        val root = JSONObject()
        root.put("format", "casaceram_depot_caisse_v1")
        root.put("exportedAt", DateKeyUtils.todayKey())

        val sArr = JSONArray()
        stores.forEach { s ->
            sArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("managerName", s.managerName)
                put("colorHex", s.colorHex)
                put("sortOrder", s.sortOrder)
            })
        }
        root.put("stores", sArr)

        val bArr = JSONArray()
        bons.forEach { b ->
            bArr.put(JSONObject().apply {
                put("id", b.id)
                put("storeId", b.storeId)
                put("montant", b.montant)
                put("bonDate", b.bonDate)
                put("pickupDate", b.pickupDate)
                put("reference", b.reference)
                put("clientName", b.clientName)
                put("deliveryStatus", b.deliveryStatus)
                put("note", b.note)
                put("photoPath", b.photoPath ?: JSONObject.NULL)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bons", bArr)

        val aArr = JSONArray()
        adjustments.forEach { a ->
            aArr.put(JSONObject().apply {
                put("id", a.id)
                put("storeId", a.storeId)
                put("entryDate", a.entryDate)
                put("direction", a.direction)
                put("category", a.category)
                put("montant", a.montant)
                put("note", a.note)
                put("createdAt", a.createdAt)
            })
        }
        root.put("adjustments", aArr)

        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): Triple<List<StoreInfo>, List<BonAchat>, List<CaisseAdjustment>> {
        val root = JSONObject(jsonText)
        val stores = mutableListOf<StoreInfo>()
        val sArr = root.optJSONArray("stores")
        if (sArr != null) {
            for (i in 0 until sArr.length()) {
                val o = sArr.getJSONObject(i)
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isNotBlank() && name.isNotBlank()) {
                    stores.add(
                        StoreInfo(
                            id = id,
                            name = name,
                            managerName = o.optString("managerName"),
                            colorHex = o.optString("colorHex", "#F59E0B"),
                            sortOrder = o.optInt("sortOrder", i)
                        )
                    )
                }
            }
        }

        val bons = mutableListOf<BonAchat>()
        val bArr = root.optJSONArray("bons")
        if (bArr != null) {
            for (i in 0 until bArr.length()) {
                val o = bArr.getJSONObject(i)
                val id = o.optString("id").ifBlank { "bon_${System.currentTimeMillis()}_$i" }
                val storeId = o.optString("storeId").ifBlank { DEFAULT_STORES.first().id }
                val bonDate = o.optString("bonDate").ifBlank { DateKeyUtils.todayKey() }
                val pickupDate = o.optString("pickupDate").ifBlank { bonDate }
                val rawPhoto = if (o.isNull("photoPath")) null else o.optString("photoPath").takeIf { it.isNotBlank() }
                bons.add(
                    BonAchat(
                        id = id,
                        storeId = storeId,
                        montant = round2(o.optDouble("montant", 0.0)),
                        bonDate = bonDate,
                        pickupDate = pickupDate,
                        reference = o.optString("reference"),
                        clientName = o.optString("clientName"),
                        deliveryStatus = o.optString("deliveryStatus", DeliveryStatus.COMPLETE),
                        note = o.optString("note"),
                        photoPath = rawPhoto,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val adjustments = mutableListOf<CaisseAdjustment>()
        val aArr = root.optJSONArray("adjustments")
        if (aArr != null) {
            for (i in 0 until aArr.length()) {
                val o = aArr.getJSONObject(i)
                val id = o.optString("id").ifBlank { "adj_${System.currentTimeMillis()}_$i" }
                adjustments.add(
                    CaisseAdjustment(
                        id = id,
                        storeId = o.optString("storeId").ifBlank { DEFAULT_STORES.first().id },
                        entryDate = o.optString("entryDate").ifBlank { DateKeyUtils.todayKey() },
                        direction = o.optString("direction", AdjustmentDirection.ADD),
                        category = o.optString("category", AdjustmentCategory.AUTRE),
                        montant = round2(o.optDouble("montant", 0.0)),
                        note = o.optString("note"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return Triple(stores.ifEmpty { DEFAULT_STORES }, bons, adjustments)
    }
}

class DepotRepository(private val context: Context) {
    private val db = DepotDatabase.getInstance(context)
    private val dao = db.depotDao()

    val storesFlow: Flow<List<StoreInfo>> = dao.observeStores().map { list ->
        list.map { it.toModel() }
    }

    val bonsFlow: Flow<List<BonAchat>> = dao.observeAllBons().map { list ->
        list.map { it.toModel() }
    }

    val adjustmentsFlow: Flow<List<CaisseAdjustment>> = dao.observeAllAdjustments().map { list ->
        list.map { it.toModel() }
    }

    val settingsFlow: Flow<DepotSettings> = dao.observeMeta().map { rows ->
        val map = rows.associate { it.key to it.value }
        DepotSettings(
            pinEnabled = map["pin_enabled"] == "true",
            pinHash = map["pin_hash"] ?: "",
            depotName = map["depot_name"]?.takeIf { it.isNotBlank() } ?: "Dépôt Casaceram"
        )
    }

    suspend fun ensureSeededStores() = withContext(Dispatchers.IO) {
        if (dao.getAllStoresOnce().isEmpty()) {
            dao.upsertStores(DepotCaisseEngine.DEFAULT_STORES.map { it.toEntity() })
        }
    }

    suspend fun saveStore(
        id: String?,
        name: String,
        managerName: String,
        colorHex: String
    ) = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return@withContext
        val existing = dao.getAllStoresOnce()
        val finalId = id ?: "store_${UUID.randomUUID().toString().take(8)}"
        val sortOrder = existing.firstOrNull { it.id == finalId }?.sortOrder ?: existing.size
        dao.upsertStore(
            StoreInfo(
                id = finalId,
                name = cleanName,
                managerName = managerName.trim(),
                colorHex = colorHex,
                sortOrder = sortOrder
            ).toEntity()
        )
    }

    suspend fun deleteStore(storeId: String): Boolean = withContext(Dispatchers.IO) {
        val allBons = dao.getAllBonsOnce()
        val allAdj = dao.getAllAdjustmentsOnce()
        if (allBons.any { it.storeId == storeId } || allAdj.any { it.storeId == storeId }) {
            return@withContext false
        }
        dao.deleteStore(storeId)
        true
    }

    suspend fun saveBon(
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
    ): BonAchat? = withContext(Dispatchers.IO) {
        if (montant <= 0.0) return@withContext null
        val oldBon = existingId?.let { dao.getBonById(it)?.toModel() }

        val finalPhotoPath: String? = when {
            newPhotoUri != null -> {
                oldBon?.photoPath?.let { DepotPhotosAndPrint.deletePhotoIfExists(it) }
                DepotPhotosAndPrint.persistBonPhoto(context, newPhotoUri)
            }
            removeExistingPhoto -> {
                oldBon?.photoPath?.let { DepotPhotosAndPrint.deletePhotoIfExists(it) }
                null
            }
            else -> keepExistingPhotoPath ?: oldBon?.photoPath
        }

        val bon = BonAchat(
            id = existingId ?: "bon_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
            storeId = storeId,
            montant = round2(montant),
            bonDate = bonDate,
            pickupDate = pickupDate.ifBlank { bonDate },
            reference = reference.trim(),
            clientName = clientName.trim(),
            deliveryStatus = deliveryStatus,
            note = note.trim(),
            photoPath = finalPhotoPath,
            createdAt = oldBon?.createdAt ?: System.currentTimeMillis()
        )
        dao.upsertBon(bon.toEntity())
        bon
    }

    suspend fun updateBonDeliveryAndNote(
        bonId: String,
        deliveryStatus: String,
        note: String,
        pickupDate: String? = null
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getBonById(bonId)?.toModel() ?: return@withContext
        val updated = existing.copy(
            deliveryStatus = deliveryStatus,
            note = note.trim(),
            pickupDate = pickupDate ?: existing.pickupDate
        )
        dao.upsertBon(updated.toEntity())
    }

    suspend fun deleteBon(bonId: String) = withContext(Dispatchers.IO) {
        val existing = dao.getBonById(bonId)?.toModel()
        dao.deleteBon(bonId)
        existing?.photoPath?.let { DepotPhotosAndPrint.deletePhotoIfExists(it) }
    }

    suspend fun saveAdjustment(
        existingId: String?,
        storeId: String,
        entryDate: String,
        direction: String,
        category: String,
        montant: Double,
        note: String
    ): CaisseAdjustment? = withContext(Dispatchers.IO) {
        if (montant <= 0.0) return@withContext null
        val adj = CaisseAdjustment(
            id = existingId ?: "adj_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
            storeId = storeId,
            entryDate = entryDate,
            direction = direction,
            category = category,
            montant = round2(montant),
            note = note.trim(),
            createdAt = System.currentTimeMillis()
        )
        dao.upsertAdjustment(adj.toEntity())
        adj
    }

    suspend fun deleteAdjustment(id: String) = withContext(Dispatchers.IO) {
        dao.deleteAdjustment(id)
    }

    suspend fun setPin(pin: String?) = withContext(Dispatchers.IO) {
        if (pin.isNullOrBlank()) {
            dao.setMeta(DepotMetaEntity("pin_enabled", "false"))
            dao.setMeta(DepotMetaEntity("pin_hash", ""))
        } else {
            dao.setMeta(DepotMetaEntity("pin_enabled", "true"))
            dao.setMeta(DepotMetaEntity("pin_hash", DepotCaisseEngine.hashPin(pin)))
        }
    }

    suspend fun setDepotName(name: String) = withContext(Dispatchers.IO) {
        dao.setMeta(DepotMetaEntity("depot_name", name.trim().ifBlank { "Dépôt Casaceram" }))
    }

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        val stores = dao.getAllStoresOnce().map { it.toModel() }
        val bons = dao.getAllBonsOnce().map { it.toModel() }
        val adj = dao.getAllAdjustmentsOnce().map { it.toModel() }
        DepotCaisseEngine.exportBackupJson(stores, bons, adj)
    }

    suspend fun importBackupJson(jsonText: String): Triple<Int, Int, Int> = withContext(Dispatchers.IO) {
        val (stores, bons, adj) = DepotCaisseEngine.parseBackupJson(jsonText)
        db.withTransaction {
            dao.upsertStores(stores.map { it.toEntity() })
            dao.upsertBons(bons.map { it.toEntity() })
            dao.upsertAdjustments(adj.map { it.toEntity() })
        }
        Triple(stores.size, bons.size, adj.size)
    }
}
