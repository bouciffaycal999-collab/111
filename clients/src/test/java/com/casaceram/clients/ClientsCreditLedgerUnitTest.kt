package com.casaceram.clients

import com.casaceram.clients.data.ClientLedgerEngine
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.data.computeClientRunningLedger
import com.casaceram.clients.data.formatClientBalance
import com.casaceram.clients.data.hashClientPin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ClientsCreditLedgerUnitTest {

    @Test
    fun advanceThenBons_deductsFromAdvanceThenSwitchesToCreditAccurately() {
        // Client starts at 0, gives 200 000 DA advance
        val c0 = CreditClient(id = "c1", nom = "Ahmed Promoteur", chantier = "Chantier Oran")
        val (prev1, c1) = ClientLedgerEngine.applyVersement(c0, 200_000.0)
        assertEquals(0.0, prev1, 0.01)
        assertEquals(-200_000.0, c1.soldeCredit, 0.01) // 200 000 DA advance

        // Client takes tiles worth 135 000 DA (deducted from advance => 65 000 DA advance left)
        val (prev2, c2) = ClientLedgerEngine.applyBonMarchandise(c1, amount = 135_000.0, paidNow = 0.0)
        assertEquals(-200_000.0, prev2, 0.01)
        assertEquals(-65_000.0, c2.soldeCredit, 0.01)
        assertEquals(135_000.0, c2.totalMarchandise, 0.01)

        // Client takes another bon worth 100 000 DA and pays 10 000 DA on spot => now owes 25 000 DA credit
        val (prev3, c3) = ClientLedgerEngine.applyBonMarchandise(c2, amount = 100_000.0, paidNow = 10_000.0)
        assertEquals(-65_000.0, prev3, 0.01)
        assertEquals(25_000.0, c3.soldeCredit, 0.01)
        assertEquals(235_000.0, c3.totalMarchandise, 0.01)

        val moves = listOf(
            ClientMovement("m1", "c1", "2026-12-01T09:00:00", "versement", 200_000.0, "Avance carrelage"),
            ClientMovement("m2", "c1", "2026-12-02T11:00:00", "bon", 135_000.0, "Bon 60/60", "BON-101", "/tmp/bon101.jpg"),
            ClientMovement("m3", "c1", "2026-12-03T15:00:00", "bon", 100_000.0, "Bon faïence", "BON-102", "/tmp/bon102.jpg"),
            ClientMovement("m4", "c1", "2026-12-03T15:00:01", "versement", 10_000.0, "Payé sur place")
        )
        val ledger = computeClientRunningLedger(c3, moves)
        assertEquals(4, ledger.size)
        assertEquals(-200_000.0, ledger[0].balanceAfter, 0.01)
        assertEquals(-65_000.0, ledger[1].balanceAfter, 0.01)
        assertEquals(35_000.0, ledger[2].balanceAfter, 0.01)
        assertEquals(25_000.0, ledger[3].balanceAfter, 0.01)
    }

    @Test
    fun deleteMovement_recalculatesCreditAndTotalMarchandise() {
        val cli = CreditClient(id = "c2", nom = "Karim", soldeCredit = 80_000.0, totalMarchandise = 150_000.0)
        val removedBon = ClientMovement("m5", "c2", "2026-12-05T10:00:00", "bon", 30_000.0, "Erreur")
        val afterBonDel = ClientLedgerEngine.applyMovementRemoval(cli, removedBon)
        assertEquals(50_000.0, afterBonDel.soldeCredit, 0.01)
        assertEquals(120_000.0, afterBonDel.totalMarchandise, 0.01)

        val removedVers = ClientMovement("m6", "c2", "2026-12-05T11:00:00", "versement", 20_000.0, "Annulé")
        val afterVersDel = ClientLedgerEngine.applyMovementRemoval(afterBonDel, removedVers)
        assertEquals(70_000.0, afterVersDel.soldeCredit, 0.01)
        assertEquals(120_000.0, afterVersDel.totalMarchandise, 0.01)
    }

    @Test
    fun backupRoundTripAndCasaceramCustomerImport_preservesPhonesAndBonPhotos() {
        val cli = CreditClient(
            id = "c_9",
            nom = "Yacine BTP",
            chantier = "Villa Bir El Djir",
            contact = "Yacine",
            tel = "0550101010",
            contact2 = "Chef Chantier",
            tel2 = "0661202020",
            soldeCredit = 45_000.0,
            totalMarchandise = 145_000.0
        )
        val mov = ClientMovement(
            id = "cm_9",
            clientId = "c_9",
            date = "2026-12-06T11:30:00",
            type = "bon",
            montant = 45_000.0,
            motif = "Carrelage 120/60",
            bonRef = "B-88",
            photoPath = "/files/bon_photos/Bon_88.jpg"
        )
        val json = ClientLedgerEngine.serializeBackupJson(listOf(cli), listOf(mov), "CASACERAM")
        val (parsedCli, parsedMov) = ClientLedgerEngine.parseBackupJson(json)
        assertEquals(1, parsedCli.size)
        assertEquals(2, parsedCli[0].allPhones().size)
        assertEquals("Villa Bir El Djir", parsedCli[0].chantier)
        assertEquals(1, parsedMov.size)
        assertEquals("B-88", parsedMov[0].bonRef)
        assertEquals("/files/bon_photos/Bon_88.jpg", parsedMov[0].photoPath)

        assertEquals(true, formatClientBalance(45_000.0).contains("Crédit"))
        assertEquals(true, formatClientBalance(-20_000.0).contains("Avance"))
        assertEquals("0 DA (Soldé)", formatClientBalance(0.0))

        val p1 = hashClientPin("2580")
        assertEquals(p1, hashClientPin("2580"))
        assertNotEquals(p1, hashClientPin("0000"))
    }
}
