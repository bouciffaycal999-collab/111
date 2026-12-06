package com.casaceram.clients.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.casaceram.clients.util.ClientPrintAndPhotos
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

data class ClientBackupImportSummary(
    val clientsImported: Int,
    val movementsImported: Int
)

/**
 * Pure client credit & advance ledger math + lossless JSON backup engine.
 */
object ClientLedgerEngine {

    /**
     * Client gives money (payment toward credit or advance before taking tiles).
     * Decreases soldeCredit (can become negative = Advance in client's favor).
     */
    fun applyVersement(client: CreditClient, amount: Double): Pair<Double, CreditClient> {
        val ancien = client.soldeCredit
        val next = round2(ancien - amount).let { if (abs(it) < 0.01) 0.0 else it }
        return ancien to client.copy(soldeCredit = next)
    }

    /**
     * Client takes tiles/marchandise on a Bon (adds to credit or deducts from their existing advance).
     * Optional paidNow if client paid part of this Bon immediately.
     */
    fun applyBonMarchandise(client: CreditClient, amount: Double, paidNow: Double): Pair<Double, CreditClient> {
        val safePaid = paidNow.coerceAtLeast(0.0)
        val ancien = client.soldeCredit
        val next = round2(ancien + amount - safePaid).let { if (abs(it) < 0.01) 0.0 else it }
        return ancien to client.copy(
            soldeCredit = next,
            totalMarchandise = round2(client.totalMarchandise + amount)
        )
    }

    fun applyMovementRemoval(client: CreditClient, removed: ClientMovement): CreditClient {
        val delta = if (removed.type == "versement") removed.montant else -removed.montant
        val nextSolde = round2(client.soldeCredit + delta).let { if (abs(it) < 0.01) 0.0 else it }
        val nextMerch = if (removed.type != "versement") {
            round2((client.totalMarchandise - removed.montant).coerceAtLeast(0.0))
        } else {
            client.totalMarchandise
        }
        return client.copy(soldeCredit = nextSolde, totalMarchandise = nextMerch)
    }

    fun serializeBackupJson(
        clients: List<CreditClient>,
        movements: List<ClientMovement>,
        companyName: String
    ): String {
        val root = JSONObject()
        root.put("format", "casaceram_clients_credit_private_v1")
        root.put("exportedAt", nowIso())
        root.put("companyName", companyName)

        val cliArr = JSONArray()
        clients.forEach { c ->
            cliArr.put(JSONObject().apply {
                put("id", c.id)
                put("nom", c.nom)
                put("chantier", c.chantier)
                put("contact", c.contact)
                put("tel", c.tel)
                put("contact2", c.contact2)
                put("tel2", c.tel2)
                put("contact3", c.contact3)
                put("tel3", c.tel3)
                put("soldeCredit", c.soldeCredit)
                put("totalMarchandise", c.totalMarchandise)
            })
        }
        root.put("clients", cliArr)

        val movArr = JSONArray()
        movements.forEach { m ->
            movArr.put(JSONObject().apply {
                put("id", m.id)
                put("clientId", m.clientId)
                put("date", m.date)
                put("type", m.type)
                put("montant", m.montant)
                put("motif", m.motif)
                put("bonRef", m.bonRef ?: "")
                put("photoPath", m.photoPath ?: "")
                put("auteur", m.auteur)
            })
        }
        root.put("clientMovements", movArr)
        return root.toString(2)
    }

    /**
     * Parses BOTH native Clients Crédit backups AND Casaceram 1.1 customer backup JSONs.
     */
    fun parseBackupJson(rawJson: String): Pair<List<CreditClient>, List<ClientMovement>> {
        val root = JSONObject(rawJson)
        val container = if (root.has("clients") || root.has("customers")) root
        else root.optJSONObject("data") ?: root.optJSONObject("payload") ?: root

        val cliArr = container.optJSONArray("clients")
            ?: container.optJSONArray("customers")
            ?: JSONArray()
        val clients = mutableListOf<CreditClient>()
        for (i in 0 until cliArr.length()) {
            val o = cliArr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim().ifBlank { "c_${UUID.randomUUID().toString().take(8)}" }
            val nom = o.optString("nom").trim()
            if (nom.isBlank()) continue
            val solde = if (o.has("soldeCredit")) o.optDouble("soldeCredit", 0.0) else o.optDouble("soldeDette", 0.0)
            val tot = if (o.has("totalMarchandise")) o.optDouble("totalMarchandise", 0.0) else o.optDouble("totalAchats", 0.0)
            clients += CreditClient(
                id = id,
                nom = nom,
                chantier = o.optString("chantier", o.optString("adresse", "")).trim(),
                contact = o.optString("contact", "").trim(),
                tel = o.optString("tel", "").trim(),
                contact2 = o.optString("contact2", "").trim(),
                tel2 = o.optString("tel2", "").trim(),
                contact3 = o.optString("contact3", "").trim(),
                tel3 = o.optString("tel3", "").trim(),
                soldeCredit = round2(solde),
                totalMarchandise = round2(tot)
            )
        }

        val movArr = container.optJSONArray("clientMovements")
            ?: container.optJSONArray("customerMovements")
            ?: JSONArray()
        val movements = mutableListOf<ClientMovement>()
        for (i in 0 until movArr.length()) {
            val o = movArr.optJSONObject(i) ?: continue
            val cid = o.optString("clientId").trim().ifBlank { o.optString("customerId").trim() }
            if (cid.isBlank()) continue
            val amt = round2(o.optDouble("montant", 0.0))
            if (amt <= 0.0) continue
            val rawType = o.optString("type", "bon").trim().lowercase(Locale.ROOT)
            val normType = if (rawType == "versement" || rawType == "avance") "versement" else "bon"
            movements += ClientMovement(
                id = o.optString("id").trim().ifBlank { "cm_${UUID.randomUUID().toString().take(8)}" },
                clientId = cid,
                date = o.optString("date").trim().ifBlank { nowIso() },
                type = normType,
                montant = amt,
                motif = o.optString("motif", if (normType == "versement") "Versement / Avance" else "Bon Marchandise").trim(),
                bonRef = o.optString("bonRef", o.optString("pieceJointeRef", "")).trim().takeIf { it.isNotBlank() },
                photoPath = o.optString("photoPath", "").trim().takeIf { it.isNotBlank() },
                auteur = o.optString("auteur", "Gérant").trim().ifBlank { "Gérant" }
            )
        }
        return clients to movements
    }
}

class ClientCreditRepository(private val context: Context) {
    private val db = ClientCreditDatabase.getInstance(context)
    private val dao = db.dao()
    private val prefs = context.getSharedPreferences("clients_credit_private_prefs", Context.MODE_PRIVATE)

    val clientsFlow: Flow<List<CreditClient>> =
        dao.observeClients().map { list -> list.map { it.toModel() } }

    val movementsFlow: Flow<List<ClientMovement>> =
        dao.observeMovements().map { list -> list.map { it.toModel() } }

    private val _settings = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<ClientAppSettings> = _settings.asStateFlow()

    private fun loadSettings(): ClientAppSettings = ClientAppSettings(
        companyName = prefs.getString("company_name", "CASACERAM") ?: "CASACERAM",
        companyPhone = prefs.getString("company_phone", "") ?: "",
        companyAddress = prefs.getString("company_address", "") ?: "",
        paperFormat = ReceiptPaperFormat.fromKey(prefs.getString("paper_format", ReceiptPaperFormat.TICKET_80MM.key)),
        pinEnabled = prefs.getBoolean("pin_enabled", false),
        pinHash = prefs.getString("pin_hash", "") ?: ""
    )

    fun updateSettings(next: ClientAppSettings) {
        prefs.edit()
            .putString("company_name", next.companyName.trim().ifBlank { "CASACERAM" })
            .putString("company_phone", next.companyPhone.trim())
            .putString("company_address", next.companyAddress.trim())
            .putString("paper_format", next.paperFormat.key)
            .putBoolean("pin_enabled", next.pinEnabled)
            .putString("pin_hash", next.pinHash)
            .apply()
        _settings.value = loadSettings()
    }

    fun enablePin(pin4: String) {
        updateSettings(_settings.value.copy(pinEnabled = true, pinHash = hashClientPin(pin4)))
    }

    fun disablePin() {
        updateSettings(_settings.value.copy(pinEnabled = false, pinHash = ""))
    }

    fun verifyPin(pin4: String): Boolean {
        val current = _settings.value
        if (!current.pinEnabled || current.pinHash.isBlank()) return true
        return hashClientPin(pin4) == current.pinHash
    }

    suspend fun upsertClient(client: CreditClient) = withContext(Dispatchers.IO) {
        dao.upsertClient(client.toEntity())
    }

    suspend fun deleteClient(clientId: String) = withContext(Dispatchers.IO) {
        val photosToDelete = mutableListOf<String>()
        db.withTransaction {
            dao.getMovementsForClient(clientId).forEach { m ->
                m.photoPath?.takeIf { it.isNotBlank() }?.let { photosToDelete += it }
            }
            dao.deleteMovementsByClient(clientId)
            dao.deleteClientById(clientId)
        }
        photosToDelete.forEach { cleanupOwnedPhoto(it) }
    }

    suspend fun recordVersement(
        clientId: String,
        amount: Double,
        motif: String,
        bonRef: String?,
        photoUri: Uri? = null
    ): ClientOperationSummary? = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext null
        val savedPhotoPath = photoUri?.let { ClientPrintAndPhotos.persistBonPhoto(context, it) }
        var updatedClient: CreditClient? = null
        var createdMov: ClientMovement? = null
        var ancienSolde = 0.0

        db.withTransaction {
            val current = dao.getClientById(clientId)?.toModel() ?: return@withTransaction
            val (prev, nextClient) = ClientLedgerEngine.applyVersement(current, amount)
            ancienSolde = prev
            dao.upsertClient(nextClient.toEntity())

            val mov = ClientMovement(
                id = "cli_mov_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
                clientId = clientId,
                date = nowIso(),
                type = "versement",
                montant = round2(amount),
                motif = motif.trim().ifBlank { "Versement / Avance client" },
                bonRef = bonRef?.trim()?.takeIf { it.isNotBlank() },
                photoPath = savedPhotoPath,
                auteur = "Gérant"
            )
            dao.upsertMovement(mov.toEntity())
            updatedClient = nextClient
            createdMov = mov
        }

        val c = updatedClient ?: return@withContext null
        val m = createdMov ?: return@withContext null
        ClientOperationSummary(
            id = m.id,
            clientId = c.id,
            clientName = c.nom,
            chantier = c.chantier,
            clientPhone = c.primaryPhone(),
            date = m.date,
            type = "versement",
            montant = m.montant,
            paidNow = 0.0,
            note = m.motif,
            bonRef = m.bonRef,
            photoPath = m.photoPath,
            ancienSolde = ancienSolde,
            nouveauSolde = c.soldeCredit,
            auteur = m.auteur
        )
    }

    suspend fun recordBonMarchandise(
        clientId: String,
        amount: Double,
        motif: String,
        bonRef: String?,
        paidNow: Double = 0.0,
        photoUri: Uri? = null
    ): ClientOperationSummary? = withContext(Dispatchers.IO) {
        if (amount <= 0.0) return@withContext null
        val safePaid = round2(paidNow.coerceAtLeast(0.0))
        val cleanNote = motif.trim().ifBlank { "Bon marchandise (Carrelage)" }
        val savedPhotoPath = photoUri?.let { ClientPrintAndPhotos.persistBonPhoto(context, it) }
        var updatedClient: CreditClient? = null
        var createdMov: ClientMovement? = null
        var ancienSolde = 0.0

        db.withTransaction {
            val current = dao.getClientById(clientId)?.toModel() ?: return@withTransaction
            val (prev, nextClient) = ClientLedgerEngine.applyBonMarchandise(current, amount, safePaid)
            ancienSolde = prev
            dao.upsertClient(nextClient.toEntity())

            val now = nowIso()
            val bonMov = ClientMovement(
                id = "cli_mov_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
                clientId = clientId,
                date = now,
                type = "bon",
                montant = round2(amount),
                motif = cleanNote,
                bonRef = bonRef?.trim()?.takeIf { it.isNotBlank() },
                photoPath = savedPhotoPath,
                auteur = "Gérant"
            )
            dao.upsertMovement(bonMov.toEntity())

            if (safePaid > 0.0) {
                val payMov = ClientMovement(
                    id = "cli_mov_${System.currentTimeMillis()}_p_${UUID.randomUUID().toString().take(4)}",
                    clientId = clientId,
                    date = now,
                    type = "versement",
                    montant = safePaid,
                    motif = "Payé sur place ($cleanNote)",
                    bonRef = bonRef?.trim()?.takeIf { it.isNotBlank() },
                    photoPath = null,
                    auteur = "Gérant"
                )
                dao.upsertMovement(payMov.toEntity())
            }

            updatedClient = nextClient
            createdMov = bonMov
        }

        val c = updatedClient ?: return@withContext null
        val m = createdMov ?: return@withContext null
        ClientOperationSummary(
            id = m.id,
            clientId = c.id,
            clientName = c.nom,
            chantier = c.chantier,
            clientPhone = c.primaryPhone(),
            date = m.date,
            type = "bon",
            montant = m.montant,
            paidNow = safePaid,
            note = m.motif,
            bonRef = m.bonRef,
            photoPath = m.photoPath,
            ancienSolde = ancienSolde,
            nouveauSolde = c.soldeCredit,
            auteur = m.auteur
        )
    }

    suspend fun deleteMovement(movementId: String) = withContext(Dispatchers.IO) {
        var deletedPhoto: String? = null
        db.withTransaction {
            val mv = dao.getMovementById(movementId)?.toModel() ?: return@withTransaction
            deletedPhoto = mv.photoPath
            val cli = dao.getClientById(mv.clientId)?.toModel()
            dao.deleteMovementById(movementId)
            if (cli != null) {
                val recalculated = ClientLedgerEngine.applyMovementRemoval(cli, mv)
                dao.upsertClient(recalculated.toEntity())
            }
        }
        deletedPhoto?.let { cleanupOwnedPhoto(it) }
    }

    suspend fun exportBackupFile(): File = withContext(Dispatchers.IO) {
        val clients = dao.getClientsSnapshot().map { it.toModel() }
        val movements = dao.getMovementsSnapshot().map { it.toModel() }
        val json = ClientLedgerEngine.serializeBackupJson(clients, movements, _settings.value.companyName)
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        val file = File(ClientPrintAndPhotos.backupsDir(context), "ClientsCredit_Backup_$stamp.json")
        file.writeText(json, Charsets.UTF_8)
        ClientPrintAndPhotos.saveToPublicDownloads(context, file, "application/json")
        file
    }

    suspend fun importBackupJson(rawJson: String, replaceAll: Boolean): ClientBackupImportSummary = withContext(Dispatchers.IO) {
        val (clients, movements) = ClientLedgerEngine.parseBackupJson(rawJson)
        db.withTransaction {
            if (replaceAll) {
                dao.clearMovements()
                dao.clearClients()
            }
            if (clients.isNotEmpty()) dao.upsertClients(clients.map { it.toEntity() })
            if (movements.isNotEmpty()) dao.upsertMovements(movements.map { it.toEntity() })
        }
        ClientBackupImportSummary(clientsImported = clients.size, movementsImported = movements.size)
    }

    private fun cleanupOwnedPhoto(path: String) {
        runCatching {
            val f = File(path)
            val dir = ClientPrintAndPhotos.bonPhotosDir(context)
            if (f.exists() && f.canonicalPath.startsWith(dir.canonicalPath)) {
                f.delete()
            }
        }
    }
}
