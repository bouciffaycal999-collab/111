package com.casaceram.workspace

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.casaceram.workspace.data.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkspaceSuiteUnitTest {

  @Test
  fun appNameResource_isWorkspace() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Workspace", ctx.getString(R.string.app_name))
  }

  @Test
  fun caisseDeferredPickup_appearsOnBothDays_andNeverDoubleCounts() {
    val ihab = StoreInfo("ihab", "Ihab Showroom")
    val zohir = StoreInfo("zohir", "Zohir Showroom")
    val stores = listOf(ihab, zohir)

    val bons = listOf(
      // Bought yesterday, picked up today -> counts ONLY yesterday!
      BonAchat(
        id = "b1", storeId = "ihab", amount = 45000.0,
        bonDate = "2026-12-05", pickupDate = "2026-12-06",
        bonRef = "BON-101", clientName = "Karim",
        deliveryStatus = DeliveryStatus.PARTIAL, note = "Manque 2 cartons plinthes"
      ),
      // Bought today, picked up today
      BonAchat(
        id = "b2", storeId = "zohir", amount = 30000.0,
        bonDate = "2026-12-06", pickupDate = "2026-12-06",
        bonRef = "BON-102", clientName = "Samir",
        deliveryStatus = DeliveryStatus.COMPLETE
      )
    )
    val adjs = listOf(
      CaisseAdjustment("a1", "ihab", "2026-12-05", AdjustmentDirection.ADD, 5000.0, AdjustmentReason.STORE_SALE),
      CaisseAdjustment("a2", "zohir", "2026-12-06", AdjustmentDirection.SUBTRACT, 2000.0, AdjustmentReason.CLIENT_REFUND, "Retour 1 carton")
    )

    // Yesterday summary: b1 (45,000) + a1 (+5,000) = 50,000
    val yest = CaisseEngine.buildDaySummary("2026-12-05", null, bons, adjs)
    assertEquals(1, yest.bonsCountedToday.size)
    assertEquals(0, yest.deferredPickupsToday.size)
    assertEquals(45000.0, yest.bonsTotal, 0.001)
    assertEquals(50000.0, yest.netCaisse, 0.001)
    assertEquals(1, yest.incompleteCount)

    // Today summary: b2 (30,000) - a2 (2,000) = 28,000, while b1 appears in deferredPickupsToday with 0 DA counted!
    val today = CaisseEngine.buildDaySummary("2026-12-06", null, bons, adjs)
    assertEquals(1, today.bonsCountedToday.size)
    assertEquals(1, today.deferredPickupsToday.size)
    assertEquals("b1", today.deferredPickupsToday.first().id)
    assertEquals(30000.0, today.bonsTotal, 0.001)
    assertEquals(28000.0, today.netCaisse, 0.001)

    // Weekly report covering both days: total bons = 45,000 + 30,000 = 75,000 (NOT 120,000!)
    val weekReport = CaisseEngine.buildPeriodReport(ReportPeriod.WEEK, "2026-12-06", null, stores, bons, adjs)
    assertEquals(75000.0, weekReport.bonsTotal, 0.001)
    assertEquals(78000.0, weekReport.netCaisse, 0.001)
    assertFalse(weekReport.allItemsDelivered)
    assertEquals(1, weekReport.incompleteBonsCount)
    assertEquals(2, weekReport.perStore.size)
  }

  @Test
  fun clientLedger_advanceThenBonThenPartialPaymentAndRevert() {
    val m1 = ClientMovement("m1", "c1", "versement", amount = 50000.0, createdAt = "2026-12-01T10:00:00")
    val m2 = ClientMovement("m2", "c1", "marchandise", amount = 80000.0, paidNow = 10000.0, bonRef = "B-12", createdAt = "2026-12-02T11:00:00")

    val (s1, t1) = ClientLedgerEngine.applyMovement(0.0, 0.0, m1)
    assertEquals(-50000.0, s1, 0.001) // Client has 50,000 DA advance
    assertEquals(0.0, t1, 0.001)

    val (s2, t2) = ClientLedgerEngine.applyMovement(s1, t1, m2)
    assertEquals(20000.0, s2, 0.001) // -50k + (80k - 10k) = +20k credit owed
    assertEquals(80000.0, t2, 0.001)

    val ledger = ClientLedgerEngine.computeRunningLedger(s2, listOf(m1, m2))
    assertEquals(2, ledger.size)
    assertEquals(20000.0, ledger[0].balanceAfter, 0.001) // newest first
    assertEquals(-50000.0, ledger[0].balanceBefore, 0.001)
    assertEquals(-50000.0, ledger[1].balanceAfter, 0.001)

    // Reverting m2 returns exactly to -50,000 advance & 0 marchandise
    val (sRev, tRev) = ClientLedgerEngine.revertMovement(s2, t2, m2)
    assertEquals(-50000.0, sRev, 0.001)
    assertEquals(0.0, tRev, 0.001)
  }

  @Test
  fun supplierLedger_factoryThreePhonesAndRunningBalance() {
    val sup = Supplier(
      id = "s1", nom = "Ahmed", usineRepresentee = "Ceram Decor",
      telephone = "0550111111", telephoneLabel = "Patron",
      telephone2 = "0661222222", telephone2Label = "Commercial",
      telephone3 = "0770333333", telephone3Label = "Chauffeur"
    )
    assertEquals(3, sup.allPhones.size)
    assertEquals("Ceram Decor", sup.usineRepresentee)

    val ch = SupplierMovement("sm1", "s1", "chargement", amount = 250000.0, paidNow = 50000.0, reference = "BL-44", createdAt = "2026-12-03T09:00:00")
    val vs = SupplierMovement("sm2", "s1", "versement", amount = 120000.0, createdAt = "2026-12-04T14:00:00")

    val (d1, a1) = SupplierLedgerEngine.applyMovement(0.0, 0.0, ch)
    assertEquals(200000.0, d1, 0.001)
    assertEquals(250000.0, a1, 0.001)

    val (d2, a2) = SupplierLedgerEngine.applyMovement(d1, a1, vs)
    assertEquals(80000.0, d2, 0.001)
    assertEquals(250000.0, a2, 0.001)

    val ledger = SupplierLedgerEngine.computeRunningLedger(d2, listOf(ch, vs))
    assertEquals(80000.0, ledger.first().balanceAfter, 0.001)
    assertEquals(200000.0, ledger.first().balanceBefore, 0.001)
  }

  @Test
  fun unifiedBackupExportAndLegacyImport_roundTripCorrectly() {
    val stores = listOf(StoreInfo("st1", "Ihab Showroom"))
    val bons = listOf(BonAchat("b1", "st1", 12500.0, "2026-12-06", "2026-12-06", "REF-1"))
    val adjs = listOf(CaisseAdjustment("a1", "st1", "2026-12-06", AdjustmentDirection.ADD, 1500.0, AdjustmentReason.CHANGE_GIVEN))
    val clients = listOf(CreditClient("c1", "Youssef", soldeCredit = 30000.0, totalMarchandise = 30000.0))
    val clientMovs = listOf(ClientMovement("cm1", "c1", "marchandise", 30000.0))
    val suppliers = listOf(Supplier("s1", "Nabil", usineRepresentee = "Nova Ceram", soldeDette = 100000.0))
    val supplierMovs = listOf(SupplierMovement("sm1", "s1", "chargement", 100000.0))

    val json = WorkspaceBackupEngine.exportJson(
      WorkspaceSettings(companyName = "Casaceram Test"),
      stores, bons, adjs, clients, clientMovs, suppliers, supplierMovs
    )
    val parsed = WorkspaceBackupEngine.parseJson(json)
    assertEquals(1, parsed.stores.size)
    assertEquals(1, parsed.bons.size)
    assertEquals(1, parsed.adjustments.size)
    assertEquals(1, parsed.clients.size)
    assertEquals(1, parsed.clientMovements.size)
    assertEquals(1, parsed.suppliers.size)
    assertEquals(1, parsed.supplierMovements.size)

    // Verify legacy Fournisseurs single-app JSON format imports cleanly
    val legacyFournisseursJson = """
      {
        "fournisseurs": [{"id": "f1", "nom": "Legacy Usine", "usineRepresentee": "El Djazair", "soldeDette": 75000}],
        "movements": [{"id": "fm1", "fournisseurId": "f1", "type": "chargement", "amount": 75000, "blRef": "BL-9"}]
      }
    """.trimIndent()
    val legacyParsed = WorkspaceBackupEngine.parseJson(legacyFournisseursJson)
    assertEquals(1, legacyParsed.suppliers.size)
    assertEquals("El Djazair", legacyParsed.suppliers.first().usineRepresentee)
    assertEquals(1, legacyParsed.supplierMovements.size)
    assertEquals("BL-9", legacyParsed.supplierMovements.first().reference)
  }

  @Test
  fun repositoryEndToEnd_seedsShowroomsAndPersistsAllThreeDomains() = runTest {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(ctx, WorkspaceDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = WorkspaceRepository(ctx, db)
      repo.ensureDefaultStoresSeeded()

      val stores = db.dao().getAllStores()
      assertEquals(2, stores.size)
      assertTrue(stores.any { it.name == "Ihab Showroom" })
      assertTrue(stores.any { it.name == "Zohir Showroom" })

      // PIN flow
      assertFalse(repo.isPinEnabled())
      repo.setPin("2580")
      assertTrue(repo.isPinEnabled())
      assertTrue(repo.verifyPin("2580"))
      assertFalse(repo.verifyPin("0000"))

      // Client flow
      val cli = repo.upsertClient(null, "Mourad", "Villa Hydra", "0550000001", "Mobile", "", "", "", "", "", "", 0.0)
      val op = repo.recordClientMovement(cli.id, "marchandise", 40000.0, 10000.0, "BC-1", "Carrelage 60x60", "")
      assertEquals(30000.0, op.newSolde, 0.001)
      repo.deleteClientMovement(op.movement.id)
      assertEquals(0.0, db.dao().getClientById(cli.id)!!.soldeCredit, 0.001)

      // Supplier with ONLY factory name (no contact name required!)
      val factoryOnly = repo.upsertSupplier(null, "", "Ceram Nova", "0660000001", "Usine", "", "", "", "", "", "", 0.0)
      assertEquals("Ceram Nova", factoryOnly.displayTitle)
      assertEquals("", factoryOnly.displaySubtitle)
      val sop = repo.recordSupplierMovement(factoryOnly.id, "chargement", 180000.0, 0.0, "F-77", "Palettes 45x45", "")
      assertEquals(180000.0, sop.newDette, 0.001)

      // Reste à Livrer (DeliveryNote) tile check-off -> archive -> restore -> backup round-trip
      val dn = repo.upsertDeliveryNote(
        null, "Rachid Benali", "0551223344", "Cité 5 Juillet, Oran",
        "4 cartons 60x60 Gris + 10 plinthes", "Vient samedi matin"
      )
      assertFalse(dn.isDelivered)
      assertEquals("", dn.deliveredAt)

      repo.setDeliveryNoteSettled(dn.id, true)
      val settled = db.dao().getDeliveryNoteById(dn.id)!!
      assertTrue(settled.isDelivered)
      assertTrue(settled.deliveredAt.isNotBlank())

      val (backupJson, stats) = repo.exportUnifiedBackupJson()
      assertEquals(1, stats.deliveryNotesCount)
      val parsedBackup = WorkspaceBackupEngine.parseJson(backupJson)
      assertEquals(1, parsedBackup.deliveryNotes.size)
      assertTrue(parsedBackup.deliveryNotes.first().isDelivered)
      assertEquals("Rachid Benali", parsedBackup.deliveryNotes.first().clientName)

      repo.setDeliveryNoteSettled(dn.id, false)
      assertFalse(db.dao().getDeliveryNoteById(dn.id)!!.isDelivered)
    } finally {
      db.close()
    }
  }
}
