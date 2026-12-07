package com.casaceram.workspace.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// ── Engine 1: Caisse Showrooms & Deferred Pickup Zero-Double-Count ──────────

object CaisseEngine {
  fun buildDaySummary(
    dateKey: String,
    storeId: String?,
    allBons: List<BonAchat>,
    allAdjustments: List<CaisseAdjustment>
  ): DayCaisseSummary {
    val key = dateKey.take(10)
    val storeFilteredBons = if (storeId == null) allBons else allBons.filter { it.storeId == storeId }
    val storeFilteredAdjs = if (storeId == null) allAdjustments else allAdjustments.filter { it.storeId == storeId }

    // Counted STRICTLY on bonDate — never on pickupDate!
    val bonsCountedToday = storeFilteredBons
      .filter { it.bonDate.take(10) == key }
      .sortedByDescending { it.createdAt }

    // Picked up today from an earlier (or different) bonDate -> shown highlighted, 0 DA counted today
    val deferredPickupsToday = storeFilteredBons
      .filter { it.pickupDate.take(10) == key && it.bonDate.take(10) != key }
      .sortedByDescending { it.createdAt }

    val adjustmentsToday = storeFilteredAdjs
      .filter { it.dateKey.take(10) == key }
      .sortedByDescending { it.createdAt }

    val bonsTotal = round2(bonsCountedToday.sumOf { it.amount })
    val additionsTotal = round2(
      adjustmentsToday.filter { it.direction == AdjustmentDirection.ADD }.sumOf { it.amount }
    )
    val subtractionsTotal = round2(
      adjustmentsToday.filter { it.direction == AdjustmentDirection.SUBTRACT }.sumOf { it.amount }
    )
    val netCaisse = round2(bonsTotal + additionsTotal - subtractionsTotal)

    val visibleUnique = (bonsCountedToday + deferredPickupsToday).distinctBy { it.id }
    val incompleteCount = visibleUnique.count { it.hasDeliveryIssue }

    return DayCaisseSummary(
      dateKey = key,
      storeId = storeId,
      bonsCountedToday = bonsCountedToday,
      deferredPickupsToday = deferredPickupsToday,
      adjustmentsToday = adjustmentsToday,
      bonsTotal = bonsTotal,
      additionsTotal = additionsTotal,
      subtractionsTotal = subtractionsTotal,
      netCaisse = netCaisse,
      incompleteCount = incompleteCount
    )
  }

  fun buildPeriodReport(
    period: ReportPeriod,
    anchorDateKey: String,
    storeId: String?,
    stores: List<StoreInfo>,
    allBons: List<BonAchat>,
    allAdjustments: List<CaisseAdjustment>
  ): PeriodCaisseReport {
    val (startKey, endKey) = when (period) {
      ReportPeriod.DAY -> anchorDateKey.take(10) to anchorDateKey.take(10)
      ReportPeriod.WEEK -> DateKeyUtils.weekRange(anchorDateKey)
      ReportPeriod.MONTH -> DateKeyUtils.monthRange(anchorDateKey)
    }

    val bonsInPeriod = allBons
      .filter { (storeId == null || it.storeId == storeId) && DateKeyUtils.isWithinRange(it.bonDate, startKey, endKey) }
      .sortedWith(compareByDescending<BonAchat> { it.bonDate }.thenByDescending { it.createdAt })

    val adjsInPeriod = allAdjustments
      .filter { (storeId == null || it.storeId == storeId) && DateKeyUtils.isWithinRange(it.dateKey, startKey, endKey) }
      .sortedWith(compareByDescending<CaisseAdjustment> { it.dateKey }.thenByDescending { it.createdAt })

    val bonsTotal = round2(bonsInPeriod.sumOf { it.amount })
    val additionsTotal = round2(
      adjsInPeriod.filter { it.direction == AdjustmentDirection.ADD }.sumOf { it.amount }
    )
    val subtractionsTotal = round2(
      adjsInPeriod.filter { it.direction == AdjustmentDirection.SUBTRACT }.sumOf { it.amount }
    )
    val netCaisse = round2(bonsTotal + additionsTotal - subtractionsTotal)

    val targetStores = if (storeId == null) stores else stores.filter { it.id == storeId }
    val breakdown = targetStores.map { store ->
      val sBons = bonsInPeriod.filter { it.storeId == store.id }
      val sAdjs = adjsInPeriod.filter { it.storeId == store.id }
      val sBonsTotal = round2(sBons.sumOf { it.amount })
      val sAdjsNet = round2(sAdjs.sumOf { it.signedAmount })
      StoreBreakdown(
        store = store,
        bonsCount = sBons.size,
        bonsTotal = sBonsTotal,
        adjustmentsNet = sAdjsNet,
        netCaisse = round2(sBonsTotal + sAdjsNet),
        incompleteCount = sBons.count { it.hasDeliveryIssue }
      )
    }

    val storeName = if (storeId == null) {
      "Tous les Showrooms"
    } else {
      stores.firstOrNull { it.id == storeId }?.name ?: "Showroom"
    }

    return PeriodCaisseReport(
      period = period,
      startKey = startKey,
      endKey = endKey,
      storeId = storeId,
      storeName = storeName,
      bons = bonsInPeriod,
      adjustments = adjsInPeriod,
      bonsTotal = bonsTotal,
      additionsTotal = additionsTotal,
      subtractionsTotal = subtractionsTotal,
      netCaisse = netCaisse,
      incompleteBonsCount = bonsInPeriod.count { it.hasDeliveryIssue },
      deferredBonsCount = bonsInPeriod.count { it.isDeferredPickup },
      perStore = breakdown
    )
  }
}

// ── Engine 2: Client Credit & Advance Running Ledger ────────────────────────

object ClientLedgerEngine {
  fun computeRunningLedger(
    currentSolde: Double,
    movements: List<ClientMovement>
  ): List<ClientMovementWithBalance> {
    if (movements.isEmpty()) return emptyList()
    val sortedAsc = movements.sortedBy { it.createdAt }
    val totalDelta = sortedAsc.sumOf { it.netSoldeDelta }
    var running = round2(currentSolde - totalDelta)
    val ascRows = sortedAsc.map { m ->
      val before = running
      val after = round2(before + m.netSoldeDelta)
      running = after
      ClientMovementWithBalance(m, before, after)
    }
    return ascRows.reversed()
  }

  fun applyMovement(currentSolde: Double, currentTotalMarchandise: Double, movement: ClientMovement): Pair<Double, Double> {
    val newSolde = round2(currentSolde + movement.netSoldeDelta)
    val newTotal = if (movement.type == "marchandise") {
      round2(currentTotalMarchandise + movement.amount)
    } else {
      currentTotalMarchandise
    }
    return newSolde to newTotal
  }

  fun revertMovement(currentSolde: Double, currentTotalMarchandise: Double, movement: ClientMovement): Pair<Double, Double> {
    val newSolde = round2(currentSolde - movement.netSoldeDelta)
    val newTotal = if (movement.type == "marchandise") {
      round2((currentTotalMarchandise - movement.amount).coerceAtLeast(0.0))
    } else {
      currentTotalMarchandise
    }
    return newSolde to newTotal
  }
}

// ── Engine 3: Supplier Factory & Chargement Running Ledger ──────────────────

object SupplierLedgerEngine {
  fun computeRunningLedger(
    currentDette: Double,
    movements: List<SupplierMovement>
  ): List<SupplierMovementWithBalance> {
    if (movements.isEmpty()) return emptyList()
    val sortedAsc = movements.sortedBy { it.createdAt }
    val totalDelta = sortedAsc.sumOf { it.netDetteDelta }
    var running = round2(currentDette - totalDelta)
    val ascRows = sortedAsc.map { m ->
      val before = running
      val after = round2(before + m.netDetteDelta)
      running = after
      SupplierMovementWithBalance(m, before, after)
    }
    return ascRows.reversed()
  }

  fun applyMovement(currentDette: Double, currentTotalAchats: Double, movement: SupplierMovement): Pair<Double, Double> {
    val newDette = round2(currentDette + movement.netDetteDelta)
    val newAchats = if (movement.type == "chargement") {
      round2(currentTotalAchats + movement.amount)
    } else {
      currentTotalAchats
    }
    return newDette to newAchats
  }

  fun revertMovement(currentDette: Double, currentTotalAchats: Double, movement: SupplierMovement): Pair<Double, Double> {
    val newDette = round2(currentDette - movement.netDetteDelta)
    val newAchats = if (movement.type == "chargement") {
      round2((currentTotalAchats - movement.amount).coerceAtLeast(0.0))
    } else {
      currentTotalAchats
    }
    return newDette to newAchats
  }
}

// ── Engine 4: Unified Workspace JSON Backup & Smart Legacy Import ───────────

data class ParsedWorkspaceBackup(
  val stores: List<StoreInfo>,
  val bons: List<BonAchat>,
  val adjustments: List<CaisseAdjustment>,
  val clients: List<CreditClient>,
  val clientMovements: List<ClientMovement>,
  val suppliers: List<Supplier>,
  val supplierMovements: List<SupplierMovement>,
  val deliveryNotes: List<DeliveryNote> = emptyList()
)

object WorkspaceBackupEngine {
  fun exportJson(
    settings: WorkspaceSettings,
    stores: List<StoreInfo>,
    bons: List<BonAchat>,
    adjustments: List<CaisseAdjustment>,
    clients: List<CreditClient>,
    clientMovements: List<ClientMovement>,
    suppliers: List<Supplier>,
    supplierMovements: List<SupplierMovement>,
    deliveryNotes: List<DeliveryNote> = emptyList()
  ): String {
    val root = JSONObject()
    root.put("app", "Workspace")
    root.put("schemaVersion", 2)
    root.put("exportedAt", nowIso())

    val profile = JSONObject()
    profile.put("companyName", settings.companyName)
    profile.put("companyPhone", settings.companyPhone)
    profile.put("companyAddress", settings.companyAddress)
    profile.put("ownerWhatsAppPhone", settings.ownerWhatsAppPhone)
    profile.put("clientPaperFormat", settings.clientPaperFormat.code)
    root.put("settings", profile)

    root.put("stores", JSONArray().apply {
      stores.forEach { s ->
        put(JSONObject().apply {
          put("id", s.id)
          put("name", s.name)
          put("managerOrNote", s.managerOrNote)
          put("colorTag", s.colorTag)
          put("createdAt", s.createdAt)
        })
      }
    })

    root.put("bonsAchat", JSONArray().apply {
      bons.forEach { b ->
        put(JSONObject().apply {
          put("id", b.id)
          put("storeId", b.storeId)
          put("amount", b.amount)
          put("bonDate", b.bonDate)
          put("pickupDate", b.pickupDate)
          put("bonRef", b.bonRef)
          put("clientName", b.clientName)
          put("deliveryStatus", b.deliveryStatus)
          put("note", b.note)
          put("photoPath", b.photoPath)
          put("createdAt", b.createdAt)
          put("updatedAt", b.updatedAt)
        })
      }
    })

    root.put("adjustments", JSONArray().apply {
      adjustments.forEach { a ->
        put(JSONObject().apply {
          put("id", a.id)
          put("storeId", a.storeId)
          put("dateKey", a.dateKey)
          put("direction", a.direction)
          put("amount", a.amount)
          put("reason", a.reason)
          put("note", a.note)
          put("createdAt", a.createdAt)
        })
      }
    })

    root.put("clients", JSONArray().apply {
      clients.forEach { c ->
        put(JSONObject().apply {
          put("id", c.id)
          put("nom", c.nom)
          put("chantierOuProjet", c.chantierOuProjet)
          put("telephone", c.telephone)
          put("telephoneLabel", c.telephoneLabel)
          put("telephone2", c.telephone2)
          put("telephone2Label", c.telephone2Label)
          put("telephone3", c.telephone3)
          put("telephone3Label", c.telephone3Label)
          put("adresse", c.adresse)
          put("notes", c.notes)
          put("soldeCredit", c.soldeCredit)
          put("totalMarchandise", c.totalMarchandise)
          put("lastMovementAt", c.lastMovementAt)
          put("createdAt", c.createdAt)
        })
      }
    })

    root.put("clientMovements", JSONArray().apply {
      clientMovements.forEach { m ->
        put(JSONObject().apply {
          put("id", m.id)
          put("clientId", m.clientId)
          put("type", m.type)
          put("amount", m.amount)
          put("paidNow", m.paidNow)
          put("bonRef", m.bonRef)
          put("note", m.note)
          put("photoPath", m.photoPath)
          put("createdAt", m.createdAt)
        })
      }
    })

    root.put("suppliers", JSONArray().apply {
      suppliers.forEach { s ->
        put(JSONObject().apply {
          put("id", s.id)
          put("nom", s.nom)
          put("usineRepresentee", s.usineRepresentee)
          put("telephone", s.telephone)
          put("telephoneLabel", s.telephoneLabel)
          put("telephone2", s.telephone2)
          put("telephone2Label", s.telephone2Label)
          put("telephone3", s.telephone3)
          put("telephone3Label", s.telephone3Label)
          put("adresse", s.adresse)
          put("notes", s.notes)
          put("soldeDette", s.soldeDette)
          put("totalAchats", s.totalAchats)
          put("lastMovementAt", s.lastMovementAt)
          put("createdAt", s.createdAt)
        })
      }
    })

    root.put("supplierMovements", JSONArray().apply {
      supplierMovements.forEach { m ->
        put(JSONObject().apply {
          put("id", m.id)
          put("supplierId", m.supplierId)
          put("type", m.type)
          put("amount", m.amount)
          put("paidNow", m.paidNow)
          put("reference", m.reference)
          put("note", m.note)
          put("photoPath", m.photoPath)
          put("createdAt", m.createdAt)
        })
      }
    })

    root.put("deliveryNotes", JSONArray().apply {
      deliveryNotes.forEach { n ->
        put(JSONObject().apply {
          put("id", n.id)
          put("clientName", n.clientName)
          put("phone", n.phone)
          put("address", n.address)
          put("remainingItems", n.remainingItems)
          put("note", n.note)
          put("isDelivered", n.isDelivered)
          put("createdAt", n.createdAt)
          put("deliveredAt", n.deliveredAt)
        })
      }
    })

    return root.toString(2)
  }

  /**
   * Parses unified Workspace backups AND legacy standalone backups from
   * Dépôt Caisse, Clients Crédit, Fournisseurs, or Casaceram 1.1.
   */
  fun parseJson(raw: String): ParsedWorkspaceBackup {
    val root = JSONObject(raw)

    // 1. Stores / Bons / Adjustments
    val stores = mutableListOf<StoreInfo>()
    val storesArr = root.optJSONArray("stores")
    if (storesArr != null) {
      for (i in 0 until storesArr.length()) {
        val o = storesArr.optJSONObject(i) ?: continue
        val name = o.optString("name").trim()
        if (name.isBlank()) continue
        stores += StoreInfo(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          name = name,
          managerOrNote = o.optString("managerOrNote"),
          colorTag = o.optString("colorTag", "terracotta"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    val bons = mutableListOf<BonAchat>()
    val bonsArr = root.optJSONArray("bonsAchat") ?: root.optJSONArray("bons")
    if (bonsArr != null) {
      for (i in 0 until bonsArr.length()) {
        val o = bonsArr.optJSONObject(i) ?: continue
        val sid = o.optString("storeId")
        val amt = o.optDouble("amount", 0.0)
        if (sid.isBlank() || amt <= 0.0) continue
        val bonDate = o.optString("bonDate").ifBlank { DateKeyUtils.todayKey() }
        bons += BonAchat(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          storeId = sid,
          amount = round2(amt),
          bonDate = bonDate,
          pickupDate = o.optString("pickupDate").ifBlank { bonDate },
          bonRef = o.optString("bonRef"),
          clientName = o.optString("clientName"),
          deliveryStatus = o.optString("deliveryStatus", DeliveryStatus.COMPLETE),
          note = o.optString("note"),
          photoPath = o.optString("photoPath"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() },
          updatedAt = o.optString("updatedAt").ifBlank { nowIso() }
        )
      }
    }

    val adjustments = mutableListOf<CaisseAdjustment>()
    val adjArr = root.optJSONArray("adjustments") ?: root.optJSONArray("caisseAdjustments")
    if (adjArr != null) {
      for (i in 0 until adjArr.length()) {
        val o = adjArr.optJSONObject(i) ?: continue
        val sid = o.optString("storeId")
        val amt = o.optDouble("amount", 0.0)
        if (sid.isBlank() || amt <= 0.0) continue
        adjustments += CaisseAdjustment(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          storeId = sid,
          dateKey = o.optString("dateKey").ifBlank { DateKeyUtils.todayKey() },
          direction = o.optString("direction", AdjustmentDirection.ADD),
          amount = round2(amt),
          reason = o.optString("reason", AdjustmentReason.OTHER),
          note = o.optString("note"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    // 2. Clients & Client Movements
    val clients = mutableListOf<CreditClient>()
    val clientsArr = root.optJSONArray("clients") ?: root.optJSONArray("creditClients")
    if (clientsArr != null) {
      for (i in 0 until clientsArr.length()) {
        val o = clientsArr.optJSONObject(i) ?: continue
        val nom = o.optString("nom").trim()
        if (nom.isBlank()) continue
        clients += CreditClient(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          nom = nom,
          chantierOuProjet = o.optString("chantierOuProjet"),
          telephone = o.optString("telephone"),
          telephoneLabel = o.optString("telephoneLabel"),
          telephone2 = o.optString("telephone2"),
          telephone2Label = o.optString("telephone2Label"),
          telephone3 = o.optString("telephone3"),
          telephone3Label = o.optString("telephone3Label"),
          adresse = o.optString("adresse"),
          notes = o.optString("notes"),
          soldeCredit = round2(o.optDouble("soldeCredit", 0.0)),
          totalMarchandise = round2(o.optDouble("totalMarchandise", 0.0)),
          lastMovementAt = o.optString("lastMovementAt"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    val clientMovements = mutableListOf<ClientMovement>()
    val clientMovArr = root.optJSONArray("clientMovements")
      ?: if (clients.isNotEmpty() && root.optJSONArray("suppliers") == null) root.optJSONArray("movements") else null
    if (clientMovArr != null) {
      for (i in 0 until clientMovArr.length()) {
        val o = clientMovArr.optJSONObject(i) ?: continue
        val cid = o.optString("clientId")
        val amt = o.optDouble("amount", 0.0)
        if (cid.isBlank() || amt <= 0.0) continue
        clientMovements += ClientMovement(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          clientId = cid,
          type = o.optString("type", "marchandise"),
          amount = round2(amt),
          paidNow = round2(o.optDouble("paidNow", 0.0)),
          bonRef = o.optString("bonRef"),
          note = o.optString("note"),
          photoPath = o.optString("photoPath"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    // 3. Suppliers & Supplier Movements (supports single-name nom OR usineRepresentee)
    val suppliers = mutableListOf<Supplier>()
    val suppliersArr = root.optJSONArray("suppliers") ?: root.optJSONArray("fournisseurs")
    if (suppliersArr != null) {
      for (i in 0 until suppliersArr.length()) {
        val o = suppliersArr.optJSONObject(i) ?: continue
        val nom = o.optString("nom").trim()
        val usine = o.optString("usineRepresentee").trim()
        if (nom.isBlank() && usine.isBlank()) continue
        suppliers += Supplier(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          nom = nom.ifBlank { usine },
          usineRepresentee = usine,
          telephone = o.optString("telephone"),
          telephoneLabel = o.optString("telephoneLabel"),
          telephone2 = o.optString("telephone2"),
          telephone2Label = o.optString("telephone2Label"),
          telephone3 = o.optString("telephone3"),
          telephone3Label = o.optString("telephone3Label"),
          adresse = o.optString("adresse"),
          notes = o.optString("notes"),
          soldeDette = round2(o.optDouble("soldeDette", 0.0)),
          totalAchats = round2(o.optDouble("totalAchats", 0.0)),
          lastMovementAt = o.optString("lastMovementAt"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    val supplierMovements = mutableListOf<SupplierMovement>()
    val supMovArr = root.optJSONArray("supplierMovements")
      ?: root.optJSONArray("fournisseurMovements")
      ?: if (suppliers.isNotEmpty() && clients.isEmpty()) root.optJSONArray("movements") else null
    if (supMovArr != null) {
      for (i in 0 until supMovArr.length()) {
        val o = supMovArr.optJSONObject(i) ?: continue
        val sid = o.optString("supplierId").ifBlank { o.optString("fournisseurId") }
        val amt = o.optDouble("amount", 0.0)
        if (sid.isBlank() || amt <= 0.0) continue
        supplierMovements += SupplierMovement(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          supplierId = sid,
          type = o.optString("type", "chargement"),
          amount = round2(amt),
          paidNow = round2(o.optDouble("paidNow", 0.0)),
          reference = o.optString("reference").ifBlank { o.optString("blRef") },
          note = o.optString("note"),
          photoPath = o.optString("photoPath"),
          createdAt = o.optString("createdAt").ifBlank { nowIso() }
        )
      }
    }

    // 4. Delivery Notes (Reste à Livrer)
    val deliveryNotes = mutableListOf<DeliveryNote>()
    val dnArr = root.optJSONArray("deliveryNotes")
    if (dnArr != null) {
      for (i in 0 until dnArr.length()) {
        val o = dnArr.optJSONObject(i) ?: continue
        val cname = o.optString("clientName").trim()
        val items = o.optString("remainingItems").trim()
        if (cname.isBlank() && items.isBlank()) continue
        deliveryNotes += DeliveryNote(
          id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
          clientName = cname.ifBlank { "Client" },
          phone = o.optString("phone"),
          address = o.optString("address"),
          remainingItems = items,
          note = o.optString("note"),
          isDelivered = o.optBoolean("isDelivered", false),
          createdAt = o.optString("createdAt").ifBlank { nowIso() },
          deliveredAt = o.optString("deliveredAt")
        )
      }
    }

    return ParsedWorkspaceBackup(
      stores = stores,
      bons = bons,
      adjustments = adjustments,
      clients = clients,
      clientMovements = clientMovements,
      suppliers = suppliers,
      supplierMovements = supplierMovements,
      deliveryNotes = deliveryNotes
    )
  }
}
