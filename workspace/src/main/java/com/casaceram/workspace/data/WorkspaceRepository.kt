package com.casaceram.workspace.data

import android.content.Context
import androidx.room.withTransaction
import com.casaceram.workspace.util.WorkspacePhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class WorkspaceRepository(
  private val context: Context,
  private val db: WorkspaceDatabase = WorkspaceDatabase.get(context)
) {
  private val dao = db.dao()

  companion object {
    const val STORE_IHAB_ID = "store_ihab_showroom"
    const val STORE_ZOHIR_ID = "store_zohir_showroom"

    private const val META_COMPANY_NAME = "company_name"
    private const val META_COMPANY_PHONE = "company_phone"
    private const val META_COMPANY_ADDRESS = "company_address"
    private const val META_OWNER_WHATSAPP = "owner_whatsapp"
    private const val META_CLIENT_PAPER = "client_paper_format"
    private const val META_PIN_HASH = "pin_hash"
    private const val META_LAST_BACKUP = "last_backup_at"
    private const val META_STORES_SEEDED = "stores_seeded_v1"
  }

  val storesFlow: Flow<List<StoreInfo>> = dao.observeStores().map { list -> list.map { it.toModel() } }
  val bonsFlow: Flow<List<BonAchat>> = dao.observeAllBons().map { list -> list.map { it.toModel() } }
  val adjustmentsFlow: Flow<List<CaisseAdjustment>> = dao.observeAllAdjustments().map { list -> list.map { it.toModel() } }
  val clientsFlow: Flow<List<CreditClient>> = dao.observeClients().map { list -> list.map { it.toModel() } }
  val clientMovementsFlow: Flow<List<ClientMovement>> = dao.observeAllClientMovements().map { list -> list.map { it.toModel() } }
  val suppliersFlow: Flow<List<Supplier>> = dao.observeSuppliers().map { list -> list.map { it.toModel() } }
  val supplierMovementsFlow: Flow<List<SupplierMovement>> = dao.observeAllSupplierMovements().map { list -> list.map { it.toModel() } }
  val deliveryNotesFlow: Flow<List<DeliveryNote>> = dao.observeDeliveryNotes().map { list -> list.map { it.toModel() } }

  val settingsFlow: Flow<WorkspaceSettings> = dao.observeAllMeta().map { rows ->
    val map = rows.associate { it.key to it.value }
    WorkspaceSettings(
      companyName = map[META_COMPANY_NAME]?.takeIf { it.isNotBlank() } ?: "Casaceram Dépôt",
      companyPhone = map[META_COMPANY_PHONE].orEmpty(),
      companyAddress = map[META_COMPANY_ADDRESS].orEmpty(),
      ownerWhatsAppPhone = map[META_OWNER_WHATSAPP].orEmpty(),
      clientPaperFormat = ReceiptPaperFormat.fromCode(map[META_CLIENT_PAPER]),
      pinEnabled = !map[META_PIN_HASH].isNullOrBlank(),
      lastBackupAt = map[META_LAST_BACKUP].orEmpty()
    )
  }

  suspend fun ensureDefaultStoresSeeded() = withContext(Dispatchers.IO) {
    val alreadySeeded = dao.getMeta(META_STORES_SEEDED) == "1"
    val existing = dao.getAllStores()
    if (!alreadySeeded && existing.isEmpty()) {
      val ts = nowIso()
      db.withTransaction {
        dao.upsertStore(
          StoreEntity(
            id = STORE_IHAB_ID,
            name = "Ihab Showroom",
            managerOrNote = "Showroom principal",
            colorTag = "terracotta",
            createdAt = ts
          )
        )
        dao.upsertStore(
          StoreEntity(
            id = STORE_ZOHIR_ID,
            name = "Zohir Showroom",
            managerOrNote = "Showroom secondaire",
            colorTag = "teal",
            createdAt = ts + "_2"
          )
        )
        dao.putMeta(WorkspaceMetaEntity(META_STORES_SEEDED, "1"))
      }
    }
  }

  // ── PIN & Settings ────────────────────────────────────────────────────────

  suspend fun isPinEnabled(): Boolean = withContext(Dispatchers.IO) {
    !dao.getMeta(META_PIN_HASH).isNullOrBlank()
  }

  suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
    val saved = dao.getMeta(META_PIN_HASH)
    if (saved.isNullOrBlank()) true else saved == hashWorkspacePin(pin)
  }

  suspend fun setPin(pin: String) = withContext(Dispatchers.IO) {
    dao.putMeta(WorkspaceMetaEntity(META_PIN_HASH, hashWorkspacePin(pin)))
  }

  suspend fun clearPin() = withContext(Dispatchers.IO) {
    dao.deleteMeta(META_PIN_HASH)
  }

  suspend fun saveSettings(
    companyName: String,
    companyPhone: String,
    companyAddress: String,
    ownerWhatsAppPhone: String,
    clientPaperFormat: ReceiptPaperFormat
  ) = withContext(Dispatchers.IO) {
    db.withTransaction {
      dao.putMeta(WorkspaceMetaEntity(META_COMPANY_NAME, companyName.trim().ifBlank { "Casaceram Dépôt" }))
      dao.putMeta(WorkspaceMetaEntity(META_COMPANY_PHONE, companyPhone.trim()))
      dao.putMeta(WorkspaceMetaEntity(META_COMPANY_ADDRESS, companyAddress.trim()))
      dao.putMeta(WorkspaceMetaEntity(META_OWNER_WHATSAPP, ownerWhatsAppPhone.trim()))
      dao.putMeta(WorkspaceMetaEntity(META_CLIENT_PAPER, clientPaperFormat.code))
    }
  }

  // ── Domain 1: Showrooms & Caisse CRUD ─────────────────────────────────────

  suspend fun upsertStore(existingId: String?, name: String, managerOrNote: String, colorTag: String): StoreInfo =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      require(cleanName.isNotBlank()) { "Nom du showroom requis." }
      val current = existingId?.let { id -> dao.getAllStores().firstOrNull { it.id == id } }
      val entity = StoreEntity(
        id = current?.id ?: "store_${UUID.randomUUID().toString().take(8)}",
        name = cleanName,
        managerOrNote = managerOrNote.trim(),
        colorTag = colorTag.ifBlank { "terracotta" },
        createdAt = current?.createdAt ?: nowIso()
      )
      dao.upsertStore(entity)
      entity.toModel()
    }

  suspend fun deleteStore(storeId: String) = withContext(Dispatchers.IO) {
    val photos = dao.getBonPhotosForStore(storeId)
    dao.deleteStoreById(storeId)
    photos.forEach { WorkspacePhotoStore.deleteOwnedPhoto(context, it) }
  }

  suspend fun upsertBonAchat(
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
  ): BonAchat = withContext(Dispatchers.IO) {
    require(storeId.isNotBlank()) { "Showroom requis." }
    require(amount > 0.0) { "Montant invalide." }
    val existing = existingId?.let { dao.getBonById(it) }
    val oldPhoto = existing?.photoPath.orEmpty()
    val now = nowIso()
    val entity = BonAchatEntity(
      id = existing?.id ?: "bon_${UUID.randomUUID().toString().take(10)}",
      storeId = storeId,
      amount = round2(amount),
      bonDate = bonDate.take(10),
      pickupDate = pickupDate.take(10),
      bonRef = bonRef.trim(),
      clientName = clientName.trim(),
      deliveryStatus = deliveryStatus,
      note = note.trim(),
      photoPath = photoPath.trim(),
      createdAt = existing?.createdAt ?: now,
      updatedAt = now
    )
    dao.upsertBon(entity)
    if (oldPhoto.isNotBlank() && oldPhoto != entity.photoPath) {
      WorkspacePhotoStore.deleteOwnedPhoto(context, oldPhoto)
    }
    entity.toModel()
  }

  suspend fun markBonDeliveredComplete(bonId: String, pickupDateKey: String = DateKeyUtils.todayKey()) =
    withContext(Dispatchers.IO) {
      val existing = dao.getBonById(bonId) ?: return@withContext
      dao.upsertBon(
        existing.copy(
          deliveryStatus = DeliveryStatus.COMPLETE,
          pickupDate = pickupDateKey.take(10),
          updatedAt = nowIso()
        )
      )
    }

  suspend fun deleteBonAchat(bonId: String) = withContext(Dispatchers.IO) {
    val existing = dao.getBonById(bonId) ?: return@withContext
    dao.deleteBonById(bonId)
    if (existing.photoPath.isNotBlank()) {
      WorkspacePhotoStore.deleteOwnedPhoto(context, existing.photoPath)
    }
  }

  suspend fun addCaisseAdjustment(
    storeId: String,
    dateKey: String,
    direction: String,
    amount: Double,
    reason: String,
    note: String
  ): CaisseAdjustment = withContext(Dispatchers.IO) {
    require(storeId.isNotBlank()) { "Showroom requis." }
    require(amount > 0.0) { "Montant invalide." }
    val entity = CaisseAdjustmentEntity(
      id = "adj_${UUID.randomUUID().toString().take(10)}",
      storeId = storeId,
      dateKey = dateKey.take(10),
      direction = direction,
      amount = round2(amount),
      reason = reason.trim().ifBlank { AdjustmentReason.OTHER },
      note = note.trim(),
      createdAt = nowIso()
    )
    dao.upsertAdjustment(entity)
    entity.toModel()
  }

  suspend fun deleteCaisseAdjustment(adjId: String) = withContext(Dispatchers.IO) {
    dao.deleteAdjustmentById(adjId)
  }

  // ── Domain 2: Clients Crédit CRUD ─────────────────────────────────────────

  suspend fun upsertClient(
    existingId: String?,
    nom: String,
    chantierOuProjet: String,
    telephone: String,
    telephoneLabel: String,
    telephone2: String,
    telephone2Label: String,
    telephone3: String,
    telephone3Label: String,
    adresse: String,
    notes: String,
    initialSolde: Double? = null
  ): CreditClient = withContext(Dispatchers.IO) {
    val cleanNom = nom.trim()
    require(cleanNom.isNotBlank()) { "Nom du client requis." }
    val existing = existingId?.let { dao.getClientById(it) }
    val entity = CreditClientEntity(
      id = existing?.id ?: "cli_${UUID.randomUUID().toString().take(10)}",
      nom = cleanNom,
      chantierOuProjet = chantierOuProjet.trim(),
      telephone = telephone.trim(),
      telephoneLabel = telephoneLabel.trim(),
      telephone2 = telephone2.trim(),
      telephone2Label = telephone2Label.trim(),
      telephone3 = telephone3.trim(),
      telephone3Label = telephone3Label.trim(),
      adresse = adresse.trim(),
      notes = notes.trim(),
      soldeCredit = existing?.soldeCredit ?: round2(initialSolde ?: 0.0),
      totalMarchandise = existing?.totalMarchandise ?: 0.0,
      lastMovementAt = existing?.lastMovementAt ?: "",
      createdAt = existing?.createdAt ?: nowIso()
    )
    dao.upsertClient(entity)
    entity.toModel()
  }

  suspend fun deleteClient(clientId: String) = withContext(Dispatchers.IO) {
    val photos = dao.getClientMovementsFor(clientId).mapNotNull { it.photoPath.takeIf { p -> p.isNotBlank() } }
    dao.deleteClientById(clientId)
    photos.forEach { WorkspacePhotoStore.deleteOwnedPhoto(context, it) }
  }

  suspend fun recordClientMovement(
    clientId: String,
    type: String,
    amount: Double,
    paidNow: Double,
    bonRef: String,
    note: String,
    photoPath: String
  ): ClientOperationSummary = withContext(Dispatchers.IO) {
    require(amount > 0.0) { "Montant invalide." }
    val safePaidNow = if (type == "marchandise") round2(paidNow.coerceIn(0.0, amount)) else 0.0
    db.withTransaction {
      val clientEntity = dao.getClientById(clientId) ?: error("Client introuvable.")
      val prevSolde = round2(clientEntity.soldeCredit)
      val now = nowIso()
      val movement = ClientMovement(
        id = "cmv_${UUID.randomUUID().toString().take(10)}",
        clientId = clientId,
        type = type,
        amount = round2(amount),
        paidNow = safePaidNow,
        bonRef = bonRef.trim(),
        note = note.trim(),
        photoPath = photoPath.trim(),
        createdAt = now
      )
      val (newSolde, newTotal) = ClientLedgerEngine.applyMovement(prevSolde, clientEntity.totalMarchandise, movement)
      val updatedClient = clientEntity.copy(
        soldeCredit = newSolde,
        totalMarchandise = newTotal,
        lastMovementAt = now
      )
      dao.upsertClientMovement(movement.toEntity())
      dao.upsertClient(updatedClient)
      return@withTransaction ClientOperationSummary(
        client = updatedClient.toModel(),
        movement = movement,
        previousSolde = prevSolde,
        newSolde = newSolde
      )
    }
  }

  suspend fun deleteClientMovement(movementId: String) = withContext(Dispatchers.IO) {
    val deletedPhoto = db.withTransaction {
      val mv = dao.getClientMovementById(movementId) ?: return@withTransaction ""
      val client = dao.getClientById(mv.clientId)
      dao.deleteClientMovementById(movementId)
      if (client != null) {
        val (newSolde, newTotal) = ClientLedgerEngine.revertMovement(
          client.soldeCredit,
          client.totalMarchandise,
          mv.toModel()
        )
        val remainingLast = dao.getClientMovementsFor(client.id).lastOrNull()?.createdAt.orEmpty()
        dao.upsertClient(
          client.copy(
            soldeCredit = newSolde,
            totalMarchandise = newTotal,
            lastMovementAt = remainingLast
          )
        )
      }
      return@withTransaction mv.photoPath
    }
    if (deletedPhoto.isNotBlank()) WorkspacePhotoStore.deleteOwnedPhoto(context, deletedPhoto)
  }

  // ── Domain 3: Fournisseurs CRUD ───────────────────────────────────────────

  suspend fun upsertSupplier(
    existingId: String?,
    nom: String,
    usineRepresentee: String,
    telephone: String,
    telephoneLabel: String,
    telephone2: String,
    telephone2Label: String,
    telephone3: String,
    telephone3Label: String,
    adresse: String,
    notes: String,
    initialDette: Double? = null
  ): Supplier = withContext(Dispatchers.IO) {
    val cleanNom = nom.trim()
    val cleanUsine = usineRepresentee.trim()
    require(cleanNom.isNotBlank() || cleanUsine.isNotBlank()) { "Indiquez le nom du fournisseur ou de l'usine." }
    val existing = existingId?.let { dao.getSupplierById(it) }
    val entity = SupplierEntity(
      id = existing?.id ?: "sup_${UUID.randomUUID().toString().take(10)}",
      nom = cleanNom.ifBlank { cleanUsine },
      usineRepresentee = if (cleanNom.isBlank()) "" else cleanUsine,
      telephone = telephone.trim(),
      telephoneLabel = telephoneLabel.trim(),
      telephone2 = telephone2.trim(),
      telephone2Label = telephone2Label.trim(),
      telephone3 = telephone3.trim(),
      telephone3Label = telephone3Label.trim(),
      adresse = adresse.trim(),
      notes = notes.trim(),
      soldeDette = existing?.soldeDette ?: round2(initialDette ?: 0.0),
      totalAchats = existing?.totalAchats ?: 0.0,
      lastMovementAt = existing?.lastMovementAt ?: "",
      createdAt = existing?.createdAt ?: nowIso()
    )
    dao.upsertSupplier(entity)
    entity.toModel()
  }

  suspend fun deleteSupplier(supplierId: String) = withContext(Dispatchers.IO) {
    val photos = dao.getSupplierMovementsFor(supplierId).mapNotNull { it.photoPath.takeIf { p -> p.isNotBlank() } }
    dao.deleteSupplierById(supplierId)
    photos.forEach { WorkspacePhotoStore.deleteOwnedPhoto(context, it) }
  }

  suspend fun recordSupplierMovement(
    supplierId: String,
    type: String,
    amount: Double,
    paidNow: Double,
    reference: String,
    note: String,
    photoPath: String
  ): SupplierOperationReceipt = withContext(Dispatchers.IO) {
    require(amount > 0.0) { "Montant invalide." }
    val safePaidNow = if (type == "chargement") round2(paidNow.coerceIn(0.0, amount)) else 0.0
    db.withTransaction {
      val supEntity = dao.getSupplierById(supplierId) ?: error("Fournisseur introuvable.")
      val prevDette = round2(supEntity.soldeDette)
      val now = nowIso()
      val movement = SupplierMovement(
        id = "smv_${UUID.randomUUID().toString().take(10)}",
        supplierId = supplierId,
        type = type,
        amount = round2(amount),
        paidNow = safePaidNow,
        reference = reference.trim(),
        note = note.trim(),
        photoPath = photoPath.trim(),
        createdAt = now
      )
      val (newDette, newAchats) = SupplierLedgerEngine.applyMovement(prevDette, supEntity.totalAchats, movement)
      val updated = supEntity.copy(
        soldeDette = newDette,
        totalAchats = newAchats,
        lastMovementAt = now
      )
      dao.upsertSupplierMovement(movement.toEntity())
      dao.upsertSupplier(updated)
      return@withTransaction SupplierOperationReceipt(
        supplier = updated.toModel(),
        movement = movement,
        previousDette = prevDette,
        newDette = newDette
      )
    }
  }

  suspend fun deleteSupplierMovement(movementId: String) = withContext(Dispatchers.IO) {
    val deletedPhoto = db.withTransaction {
      val mv = dao.getSupplierMovementById(movementId) ?: return@withTransaction ""
      val sup = dao.getSupplierById(mv.supplierId)
      dao.deleteSupplierMovementById(movementId)
      if (sup != null) {
        val (newDette, newAchats) = SupplierLedgerEngine.revertMovement(
          sup.soldeDette,
          sup.totalAchats,
          mv.toModel()
        )
        val remainingLast = dao.getSupplierMovementsFor(sup.id).lastOrNull()?.createdAt.orEmpty()
        dao.upsertSupplier(
          sup.copy(
            soldeDette = newDette,
            totalAchats = newAchats,
            lastMovementAt = remainingLast
          )
        )
      }
      return@withTransaction mv.photoPath
    }
    if (deletedPhoto.isNotBlank()) WorkspacePhotoStore.deleteOwnedPhoto(context, deletedPhoto)
  }

  // ── Domain 4: Reste à Livrer (Carreaux Clients) ───────────────────────────

  suspend fun upsertDeliveryNote(
    existingId: String?,
    clientName: String,
    phone: String,
    address: String,
    remainingItems: String,
    note: String
  ): DeliveryNote = withContext(Dispatchers.IO) {
    val cleanName = clientName.trim()
    val cleanItems = remainingItems.trim()
    require(cleanName.isNotBlank()) { "Nom du client requis." }
    require(cleanItems.isNotBlank()) { "Indiquez les articles restant à livrer." }
    val existing = existingId?.let { dao.getDeliveryNoteById(it) }
    val entity = DeliveryNoteEntity(
      id = existing?.id ?: "dn_${UUID.randomUUID().toString().take(10)}",
      clientName = cleanName,
      phone = phone.trim(),
      address = address.trim(),
      remainingItems = cleanItems,
      note = note.trim(),
      isDelivered = existing?.isDelivered ?: false,
      createdAt = existing?.createdAt ?: nowIso(),
      deliveredAt = existing?.deliveredAt ?: ""
    )
    dao.upsertDeliveryNote(entity)
    entity.toModel()
  }

  suspend fun setDeliveryNoteSettled(noteId: String, delivered: Boolean) = withContext(Dispatchers.IO) {
    val existing = dao.getDeliveryNoteById(noteId) ?: return@withContext
    dao.upsertDeliveryNote(
      existing.copy(
        isDelivered = delivered,
        deliveredAt = if (delivered) nowIso() else ""
      )
    )
  }

  suspend fun deleteDeliveryNote(noteId: String) = withContext(Dispatchers.IO) {
    dao.deleteDeliveryNoteById(noteId)
  }

  // ── Unified Backup Export & Smart Import ──────────────────────────────────

  suspend fun exportUnifiedBackupJson(): Pair<String, BackupStats> = withContext(Dispatchers.IO) {
    val stores = dao.getAllStores().map { it.toModel() }
    val bons = dao.getAllBons().map { it.toModel() }
    val adjustments = dao.getAllAdjustments().map { it.toModel() }
    val clients = dao.getAllClients().map { it.toModel() }
    val clientMovs = dao.getAllClientMovements().map { it.toModel() }
    val suppliers = dao.getAllSuppliers().map { it.toModel() }
    val supplierMovs = dao.getAllSupplierMovements().map { it.toModel() }
    val deliveryNotes = dao.getAllDeliveryNotes().map { it.toModel() }

    val settings = WorkspaceSettings(
      companyName = dao.getMeta(META_COMPANY_NAME) ?: "Casaceram Dépôt",
      companyPhone = dao.getMeta(META_COMPANY_PHONE).orEmpty(),
      companyAddress = dao.getMeta(META_COMPANY_ADDRESS).orEmpty(),
      ownerWhatsAppPhone = dao.getMeta(META_OWNER_WHATSAPP).orEmpty(),
      clientPaperFormat = ReceiptPaperFormat.fromCode(dao.getMeta(META_CLIENT_PAPER)),
      pinEnabled = !dao.getMeta(META_PIN_HASH).isNullOrBlank(),
      lastBackupAt = nowIso()
    )

    val json = WorkspaceBackupEngine.exportJson(
      settings, stores, bons, adjustments, clients, clientMovs, suppliers, supplierMovs, deliveryNotes
    )
    dao.putMeta(WorkspaceMetaEntity(META_LAST_BACKUP, settings.lastBackupAt))
    val stats = BackupStats(
      storesCount = stores.size,
      bonsCount = bons.size,
      adjustmentsCount = adjustments.size,
      clientsCount = clients.size,
      clientMovementsCount = clientMovs.size,
      suppliersCount = suppliers.size,
      supplierMovementsCount = supplierMovs.size,
      deliveryNotesCount = deliveryNotes.size
    )
    json to stats
  }

  suspend fun importBackupJson(rawJson: String): BackupStats = withContext(Dispatchers.IO) {
    val parsed = WorkspaceBackupEngine.parseJson(rawJson)
    db.withTransaction {
      val storeIds = dao.getAllStores().map { it.id }.toMutableSet()
      parsed.stores.forEach { s ->
        dao.upsertStore(s.toEntity())
        storeIds += s.id
      }
      parsed.bons.forEach { b ->
        if (b.storeId in storeIds) dao.upsertBon(b.toEntity())
      }
      parsed.adjustments.forEach { a ->
        if (a.storeId in storeIds) dao.upsertAdjustment(a.toEntity())
      }

      val clientIds = dao.getAllClients().map { it.id }.toMutableSet()
      parsed.clients.forEach { c ->
        dao.upsertClient(c.toEntity())
        clientIds += c.id
      }
      parsed.clientMovements.forEach { m ->
        if (m.clientId in clientIds) dao.upsertClientMovement(m.toEntity())
      }

      val supplierIds = dao.getAllSuppliers().map { it.id }.toMutableSet()
      parsed.suppliers.forEach { s ->
        dao.upsertSupplier(s.toEntity())
        supplierIds += s.id
      }
      parsed.supplierMovements.forEach { m ->
        if (m.supplierId in supplierIds) dao.upsertSupplierMovement(m.toEntity())
      }

      parsed.deliveryNotes.forEach { dn ->
        dao.upsertDeliveryNote(dn.toEntity())
      }
    }
    BackupStats(
      storesCount = parsed.stores.size,
      bonsCount = parsed.bons.size,
      adjustmentsCount = parsed.adjustments.size,
      clientsCount = parsed.clients.size,
      clientMovementsCount = parsed.clientMovements.size,
      suppliersCount = parsed.suppliers.size,
      supplierMovementsCount = parsed.supplierMovements.size,
      deliveryNotesCount = parsed.deliveryNotes.size
    )
  }
}
