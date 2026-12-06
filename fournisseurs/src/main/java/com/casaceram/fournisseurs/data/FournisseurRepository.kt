package com.casaceram.fournisseurs.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.casaceram.fournisseurs.util.SupplierDocuments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class BackupImportSummary(
    val suppliersImported: Int,
    val movementsImported: Int
)

/**
 * Pure ledger math & backup JSON serializer/deserializer so every invariant is unit-testable on JVM.
 */
object FournisseurLedgerEngine {

    fun applyVersement(supplier: Supplier, amount: Double): Pair<Double, Supplier> {
        val ancien = supplier.soldeDette
        val nextDebt = round2(ancien - amount).let { if (abs(it) < 0.01) 0.0 else it }
        return ancien to supplier.copy(soldeDette = nextDebt)
    }

    fun applyChargement(supplier: Supplier, amount: Double, paidNow: Double): Pair<Double, Supplier> {
        val safePaid = paidNow.coerceAtLeast(0.0)
        val ancien = supplier.soldeDette
        val nextDebt = round2(ancien + amount - safePaid).let { if (abs(it) < 0.01) 0.0 else it }
        return ancien to supplier.copy(
            soldeDette = nextDebt,
            totalAchats = round2(supplier.totalAchats + amount)
        )
    }

    /**
     * Removes a single movement and adjusts the supplier's balance & totalAchats accurately
     * while preserving any opening balance prior to the ledger.
     */
    fun applyMovementRemoval(supplier: Supplier, removed: SupplierMovement): Supplier {
        val deltaDebt = if (removed.type == "versement") removed.montant else -removed.montant
        val nextDebt = round2(supplier.soldeDette + deltaDebt).let { if (abs(it) < 0.01) 0.0 else it }
        val nextAchats = if (removed.type != "versement") {
            round2((supplier.totalAchats - removed.montant).coerceAtLeast(0.0))
        } else {
            supplier.totalAchats
        }
        return supplier.copy(soldeDette = nextDebt, totalAchats = nextAchats)
    }

    fun serializeBackupJson(
        suppliers: List<Supplier>,
        movements: List<SupplierMovement>,
        companyName: String
    ): String {
        val root = JSONObject()
        root.put("format", "casaceram_fournisseurs_private_v1")
        root.put("exportedAt", nowIso())
        root.put("companyName", companyName)

        val supArr = JSONArray()
        suppliers.forEach { s ->
            supArr.put(JSONObject().apply {
                put("id", s.id)
                put("nom", s.nom)
                put("contact", s.contact)
                put("tel", s.tel)
                put("contact2", s.contact2)
                put("tel2", s.tel2)
                put("contact3", s.contact3)
                put("tel3", s.tel3)
                put("adresse", s.adresse)
                put("usineRepresentee", s.usineRepresentee)
                put("soldeDette", s.soldeDette)
                put("totalAchats", s.totalAchats)
            })
        }
        root.put("suppliers", supArr)

        val movArr = JSONArray()
        movements.forEach { m ->
            movArr.put(JSONObject().apply {
                put("id", m.id)
                put("supplierId", m.supplierId)
                put("date", m.date)
                put("type", m.type)
                put("montant", m.montant)
                put("motif", m.motif)
                put("pieceJointeRef", m.pieceJointeRef ?: "")
                put("photoPath", m.photoPath ?: "")
                put("auteur", m.auteur)
            })
        }
        root.put("supplierMovements", movArr)
        return root.toString(2)
    }

    /**
     * Parses BOTH native Fournisseurs backups AND full Casaceram 1.1 / PC backup JSON files!
     * Supports root keys: `suppliers` + `supplierMovements` (or nested `data.suppliers`).
     */
    fun parseBackupJson(rawJson: String): Pair<List<Supplier>, List<SupplierMovement>> {
        val root = JSONObject(rawJson)
        val container = if (root.has("suppliers")) root
        else root.optJSONObject("data") ?: root.optJSONObject("payload") ?: root

        val supArr = container.optJSONArray("suppliers") ?: JSONArray()
        val suppliers = mutableListOf<Supplier>()
        for (i in 0 until supArr.length()) {
            val o = supArr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim().ifBlank { "f_${UUID.randomUUID().toString().take(8)}" }
            val factory = o.optString("usineRepresentee", "").trim()
            val nom = o.optString("nom").trim().ifBlank { factory }
            if (nom.isBlank()) continue
            suppliers += Supplier(
                id = id,
                nom = nom,
                contact = o.optString("contact", "").trim(),
                tel = o.optString("tel", "").trim(),
                contact2 = o.optString("contact2", "").trim(),
                tel2 = o.optString("tel2", "").trim(),
                contact3 = o.optString("contact3", "").trim(),
                tel3 = o.optString("tel3", "").trim(),
                adresse = o.optString("adresse", "").trim(),
                usineRepresentee = factory.ifBlank { nom },
                soldeDette = round2(o.optDouble("soldeDette", 0.0)),
                totalAchats = round2(o.optDouble("totalAchats", 0.0))
            )
        }

        val movArr = container.optJSONArray("supplierMovements")
            ?: container.optJSONArray("movements")
            ?: JSONArray()
        val movements = mutableListOf<SupplierMovement>()
        for (i in 0 until movArr.length()) {
            val o = movArr.optJSONObject(i) ?: continue
            val supplierId = o.optString("supplierId").trim()
            if (supplierId.isBlank()) continue
            val amount = round2(o.optDouble("montant", 0.0))
            if (amount <= 0.0) continue
            val rawType = o.optString("type", "achat").trim().lowercase(Locale.ROOT)
            val normType = if (rawType == "versement") "versement" else "achat"
            movements += SupplierMovement(
                id = o.optString("id").trim().ifBlank { "sm_${UUID.randomUUID().toString().take(8)}" },
                supplierId = supplierId,
                date = o.optString("date").trim().ifBlank { nowIso() },
                type = normType,
                montant = amount,
                motif = o.optString("motif", if (normType == "versement") "Versement" else "Chargement").trim(),
                pieceJointeRef = o.optString("pieceJointeRef", "").trim().takeIf { it.isNotBlank() },
                photoPath = o.optString("photoPath", "").trim().takeIf { it.isNotBlank() },
                auteur = o.optString("auteur", "Gérant").trim().ifBlank { "Gérant" }
            )
        }
        return suppliers to movements
    }
}

class FournisseurRepository(private val context: Context) {
    private val db = FournisseurDatabase.getInstance(context)
    private val dao = db.dao()
    private val prefs = context.getSharedPreferences("fournisseurs_private_prefs", Context.MODE_PRIVATE)

    val suppliersFlow: Flow<List<Supplier>> =
        dao.observeSuppliers().map { list -> list.map { it.toModel() } }

    val movementsFlow: Flow<List<SupplierMovement>> =
        dao.observeMovements().map { list -> list.map { it.toModel() } }

    private val _settings = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<PrivateAppSettings> = _settings.asStateFlow()

    private fun loadSettings(): PrivateAppSettings = PrivateAppSettings(
        companyName = prefs.getString("company_name", "CASACERAM") ?: "CASACERAM",
        ownerWhatsAppPhone = prefs.getString("owner_wa_phone", "0676754124") ?: "0676754124",
        pinEnabled = prefs.getBoolean("pin_enabled", false),
        pinHash = prefs.getString("pin_hash", "") ?: "",
        autoShareWhatsAppPng = prefs.getBoolean("auto_wa_png", true)
    )

    fun updateSettings(next: PrivateAppSettings) {
        prefs.edit()
            .putString("company_name", next.companyName.trim().ifBlank { "CASACERAM" })
            .putString("owner_wa_phone", next.ownerWhatsAppPhone.trim())
            .putBoolean("pin_enabled", next.pinEnabled)
            .putString("pin_hash", next.pinHash)
            .putBoolean("auto_wa_png", next.autoShareWhatsAppPng)
            .apply()
        _settings.value = loadSettings()
    }

    fun enablePin(pin4: String) {
        val current = _settings.value
        updateSettings(current.copy(pinEnabled = true, pinHash = hashPrivatePin(pin4)))
    }

    fun disablePin() {
        val current = _settings.value
        updateSettings(current.copy(pinEnabled = false, pinHash = ""))
    }

    fun verifyPin(pin4: String): Boolean {
        val current = _settings.value
        if (!current.pinEnabled || current.pinHash.isBlank()) return true
        return hashPrivatePin(pin4) == current.pinHash
    }

    suspend fun upsertSupplier(supplier: Supplier) = withContext(Dispatchers.IO) {
        dao.upsertSupplier(supplier.toEntity())
    }

    suspend fun deleteSupplier(supplierId: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.deleteMovementsBySupplier(supplierId)
            dao.deleteSupplierById(supplierId)
        }
    }

    suspend fun recordVersement(
        supplierId: String,
        amount: Double,
        motif: String,
        blRef: String?
    ): SupplierOperationReceipt? = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext null
        var updatedSup: Supplier? = null
        var mov: SupplierMovement? = null
        var ancienSolde = 0.0

        db.withTransaction {
            val current = dao.getSupplierById(supplierId)?.toModel() ?: return@withTransaction
            val (prev, nextSup) = FournisseurLedgerEngine.applyVersement(current, amount)
            ancienSolde = prev
            dao.upsertSupplier(nextSup.toEntity())
            val created = SupplierMovement(
                id = "sup_mov_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
                supplierId = supplierId,
                date = nowIso(),
                type = "versement",
                montant = round2(amount),
                motif = motif.trim().ifBlank { "Versement fournisseur" },
                pieceJointeRef = blRef?.trim()?.takeIf { it.isNotBlank() },
                auteur = "Gérant"
            )
            dao.upsertMovement(created.toEntity())
            updatedSup = nextSup
            mov = created
        }

        val sup = updatedSup ?: return@withContext null
        val m = mov ?: return@withContext null
        buildReceiptAndFiles(
            supplier = sup,
            movement = m,
            type = "versement",
            montant = m.montant,
            paidNow = 0.0,
            ancienSolde = ancienSolde
        )
    }

    suspend fun recordChargement(
        supplierId: String,
        amount: Double,
        motif: String,
        blRef: String?,
        paidNow: Double = 0.0,
        photoUri: Uri? = null
    ): SupplierOperationReceipt? = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext null
        val safePaid = round2(paidNow.coerceAtLeast(0.0))
        val cleanNote = motif.trim().ifBlank { "Chargement marchandise" }
        val savedPhotoPath = photoUri?.let { SupplierDocuments.persistChargementPhoto(context, it) }
        var updatedSup: Supplier? = null
        var mov: SupplierMovement? = null
        var ancienSolde = 0.0

        db.withTransaction {
            val current = dao.getSupplierById(supplierId)?.toModel() ?: return@withTransaction
            val (prev, nextSup) = FournisseurLedgerEngine.applyChargement(current, amount, safePaid)
            ancienSolde = prev
            dao.upsertSupplier(nextSup.toEntity())

            val now = nowIso()
            val achatMov = SupplierMovement(
                id = "sup_mov_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
                supplierId = supplierId,
                date = now,
                type = "achat",
                montant = round2(amount),
                motif = cleanNote,
                pieceJointeRef = blRef?.trim()?.takeIf { it.isNotBlank() },
                photoPath = savedPhotoPath,
                auteur = "Gérant"
            )
            dao.upsertMovement(achatMov.toEntity())

            if (safePaid > 0.0) {
                val payMov = SupplierMovement(
                    id = "sup_mov_${System.currentTimeMillis()}_p_${UUID.randomUUID().toString().take(4)}",
                    supplierId = supplierId,
                    date = now,
                    type = "versement",
                    montant = safePaid,
                    motif = "Versement sur chargement ($cleanNote)",
                    pieceJointeRef = blRef?.trim()?.takeIf { it.isNotBlank() },
                    auteur = "Gérant"
                )
                dao.upsertMovement(payMov.toEntity())
            }
            updatedSup = nextSup
            mov = achatMov
        }

        val sup = updatedSup ?: return@withContext null
        val m = mov ?: return@withContext null
        buildReceiptAndFiles(
            supplier = sup,
            movement = m,
            type = "chargement",
            montant = m.montant,
            paidNow = safePaid,
            ancienSolde = ancienSolde
        )
    }

    suspend fun deleteMovement(movementId: String) = withContext(Dispatchers.IO) {
        var deletedPhotoPath: String? = null
        db.withTransaction {
            val mv = dao.getMovementById(movementId)?.toModel() ?: return@withTransaction
            deletedPhotoPath = mv.photoPath
            val sup = dao.getSupplierById(mv.supplierId)?.toModel()
            dao.deleteMovementById(movementId)
            if (sup != null) {
                val recalculated = FournisseurLedgerEngine.applyMovementRemoval(sup, mv)
                dao.upsertSupplier(recalculated.toEntity())
            }
        }
        deletedPhotoPath?.let { path ->
            runCatching {
                val f = File(path)
                val photosDir = SupplierDocuments.chargementPhotosDir(context)
                if (f.exists() && f.canonicalPath.startsWith(photosDir.canonicalPath)) {
                    f.delete()
                }
            }
        }
    }

    suspend fun generateCumulativePdf(filterSupplierId: String? = null): File? = withContext(Dispatchers.IO) {
        SupplierDocuments.generateCumulativePdf(
            context = context,
            settings = _settings.value,
            suppliers = dao.getSuppliersSnapshot().map { it.toModel() },
            movements = dao.getMovementsSnapshot().map { it.toModel() },
            filterSupplierId = filterSupplierId
        )
    }

    suspend fun regenerateReceiptPngForMovement(
        supplier: Supplier,
        movement: SupplierMovement,
        balanceAfter: Double
    ): SupplierOperationReceipt = withContext(Dispatchers.IO) {
        val isVers = movement.type == "versement"
        val ancien = round2(if (isVers) balanceAfter + movement.montant else balanceAfter - movement.montant)
        val base = SupplierOperationReceipt(
            id = movement.id,
            supplierId = supplier.id,
            supplierName = supplier.displayTitle(),
            usine = supplier.usineRepresentee,
            supplierTel = supplier.primaryPhone(),
            supplierPhones = supplier.allPhones(),
            date = movement.date,
            type = if (isVers) "versement" else "chargement",
            montant = movement.montant,
            paidNow = 0.0,
            note = movement.motif,
            blRef = movement.pieceJointeRef,
            facturePhotoPath = movement.photoPath,
            ancienSolde = ancien,
            nouveauSolde = balanceAfter,
            auteur = movement.auteur
        )
        val png = SupplierDocuments.generateMovementReceiptPng(context, _settings.value, base)
        base.copy(receiptPngPath = png?.absolutePath)
    }

    suspend fun exportBackupFile(): File = withContext(Dispatchers.IO) {
        val suppliers = dao.getSuppliersSnapshot().map { it.toModel() }
        val movements = dao.getMovementsSnapshot().map { it.toModel() }
        val json = FournisseurLedgerEngine.serializeBackupJson(
            suppliers = suppliers,
            movements = movements,
            companyName = _settings.value.companyName
        )
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        val file = File(SupplierDocuments.backupsDir(context), "Fournisseurs_Backup_$stamp.json")
        file.writeText(json, Charsets.UTF_8)
        SupplierDocuments.saveToPublicDownloads(context, file, "application/json")
        file
    }

    suspend fun importBackupJson(rawJson: String, replaceAll: Boolean): BackupImportSummary = withContext(Dispatchers.IO) {
        val (suppliers, movements) = FournisseurLedgerEngine.parseBackupJson(rawJson)
        db.withTransaction {
            if (replaceAll) {
                dao.clearMovements()
                dao.clearSuppliers()
            }
            if (suppliers.isNotEmpty()) dao.upsertSuppliers(suppliers.map { it.toEntity() })
            if (movements.isNotEmpty()) dao.upsertMovements(movements.map { it.toEntity() })
        }
        BackupImportSummary(suppliersImported = suppliers.size, movementsImported = movements.size)
    }

    private suspend fun buildReceiptAndFiles(
        supplier: Supplier,
        movement: SupplierMovement,
        type: String,
        montant: Double,
        paidNow: Double,
        ancienSolde: Double
    ): SupplierOperationReceipt {
        val settings = _settings.value
        val allSuppliers = dao.getSuppliersSnapshot().map { it.toModel() }
        val allMoves = dao.getMovementsSnapshot().map { it.toModel() }
        val pdfFile = SupplierDocuments.generateCumulativePdf(
            context = context,
            settings = settings,
            suppliers = allSuppliers,
            movements = allMoves
        )
        val base = SupplierOperationReceipt(
            id = movement.id,
            supplierId = supplier.id,
            supplierName = supplier.displayTitle(),
            usine = supplier.usineRepresentee,
            supplierTel = supplier.primaryPhone(),
            supplierPhones = supplier.allPhones(),
            date = movement.date,
            type = type,
            montant = montant,
            paidNow = paidNow,
            note = movement.motif,
            blRef = movement.pieceJointeRef,
            facturePhotoPath = movement.photoPath,
            ancienSolde = ancienSolde,
            nouveauSolde = supplier.soldeDette,
            auteur = movement.auteur,
            cumulativePdfPath = pdfFile?.absolutePath
        )
        val pngFile = SupplierDocuments.generateMovementReceiptPng(context, settings, base)
        return base.copy(receiptPngPath = pngFile?.absolutePath)
    }
}
