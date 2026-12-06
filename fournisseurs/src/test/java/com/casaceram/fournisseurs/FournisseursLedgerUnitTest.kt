package com.casaceram.fournisseurs

import com.casaceram.fournisseurs.data.FournisseurLedgerEngine
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.computeRunningLedger
import com.casaceram.fournisseurs.data.hashPrivatePin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FournisseursLedgerUnitTest {

    @Test
    fun continuousRunningBalance_tracksOpeningDebtChargementAndVersementWithoutReset() {
        val sup0 = Supplier(
            id = "f1",
            nom = "Usine Nova",
            usineRepresentee = "NOVA",
            soldeDette = 50_000.0, // opening balance
            totalAchats = 50_000.0
        )
        val (prev1, sup1) = FournisseurLedgerEngine.applyChargement(sup0, amount = 100_000.0, paidNow = 20_000.0)
        assertEquals(50_000.0, prev1, 0.01)
        assertEquals(130_000.0, sup1.soldeDette, 0.01)
        assertEquals(150_000.0, sup1.totalAchats, 0.01)

        val (prev2, sup2) = FournisseurLedgerEngine.applyVersement(sup1, amount = 150_000.0)
        assertEquals(130_000.0, prev2, 0.01)
        assertEquals(-20_000.0, sup2.soldeDette, 0.01) // 20 000 DA advance

        val moves = listOf(
            SupplierMovement("m1", "f1", "2026-12-01T10:00:00", "achat", 100_000.0, "Arrivage 1"),
            SupplierMovement("m2", "f1", "2026-12-01T10:00:01", "versement", 20_000.0, "Payé sur place"),
            SupplierMovement("m3", "f1", "2026-12-02T14:00:00", "versement", 150_000.0, "Versement solde")
        )
        val ledger = computeRunningLedger(sup2, moves)
        assertEquals(3, ledger.size)
        assertEquals(150_000.0, ledger[0].balanceAfter, 0.01)
        assertEquals(130_000.0, ledger[1].balanceAfter, 0.01)
        assertEquals(-20_000.0, ledger[2].balanceAfter, 0.01)
    }

    @Test
    fun deleteMovement_recalculatesBalanceAndTotalAchatsCleanly() {
        val sup = Supplier(id = "f2", nom = "Bati Ceram", soldeDette = 80_000.0, totalAchats = 120_000.0)
        val mvAchat = SupplierMovement("m10", "f2", "2026-12-05T09:00:00", "achat", 30_000.0, "Erreur saisie")
        val afterRemoveAchat = FournisseurLedgerEngine.applyMovementRemoval(sup, mvAchat)
        assertEquals(50_000.0, afterRemoveAchat.soldeDette, 0.01)
        assertEquals(90_000.0, afterRemoveAchat.totalAchats, 0.01)

        val mvVers = SupplierMovement("m11", "f2", "2026-12-05T10:00:00", "versement", 10_000.0, "Annulé")
        val afterRemoveVers = FournisseurLedgerEngine.applyMovementRemoval(afterRemoveAchat, mvVers)
        assertEquals(60_000.0, afterRemoveVers.soldeDette, 0.01)
        assertEquals(90_000.0, afterRemoveVers.totalAchats, 0.01)
    }

    @Test
    fun backupExportAndCasaceramImport_preservesAllSuppliersAndMovements() {
        val suppliers = listOf(
            Supplier("f_1", "BCRAM Usine", "Karim", "0550112233", "", "BCRAM", 240_000.0, 500_000.0)
        )
        val moves = listOf(
            SupplierMovement("sm_1", "f_1", "2026-12-06T08:30:00", "versement", 60_000.0, "Virement", "BL-99", "Gérant")
        )
        val json = FournisseurLedgerEngine.serializeBackupJson(suppliers, moves, "CASACERAM")
        val (parsedSups, parsedMoves) = FournisseurLedgerEngine.parseBackupJson(json)
        assertEquals(1, parsedSups.size)
        assertEquals("BCRAM Usine", parsedSups[0].nom)
        assertEquals(240_000.0, parsedSups[0].soldeDette, 0.01)
        assertEquals(1, parsedMoves.size)
        assertEquals("BL-99", parsedMoves[0].pieceJointeRef)

        // Also verify importing a Casaceram 1.1 nested backup payload
        val casaceramPayload = """
            {
              "version": 1,
              "data": {
                "suppliers": [
                  {"id":"f_99","nom":"FCM Maleh","usineRepresentee":"FCM","tel":"0661001122","soldeDette":75000,"totalAchats":150000}
                ],
                "supplierMovements": [
                  {"id":"m_99","supplierId":"f_99","date":"2026-12-04T11:00:00","type":"achat","montant":75000,"motif":"Camion 60/60"}
                ]
              }
            }
        """.trimIndent()
        val (cSups, cMoves) = FournisseurLedgerEngine.parseBackupJson(casaceramPayload)
        assertEquals(1, cSups.size)
        assertEquals("FCM Maleh", cSups[0].nom)
        assertEquals(1, cMoves.size)
        assertEquals("achat", cMoves[0].type)
    }

    @Test
    fun pinHashing_isDeterministicAndDistinct() {
        val h1 = hashPrivatePin("1234")
        val h2 = hashPrivatePin("1234")
        val h3 = hashPrivatePin("4321")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)
    }
}
