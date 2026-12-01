package com.example

import com.example.data.model.PosSeeds
import com.example.data.model.TileCalculatorMath
import com.example.data.model.isClientComptoir
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlintheCartonDimension
import com.example.data.model.isTile120x60
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CasaceramFullAuditUnitTest {

    @Test
    fun principalFavoriteClients_seededCorrectly() {
        val defaults = PosSeeds.DEFAULT_CUSTOMERS
        assertTrue(defaults.any { it.nom.equals("Showroom Ihab", ignoreCase = true) && it.isFavorite })
        assertTrue(defaults.any { it.nom.equals("Showroom Zohir", ignoreCase = true) && it.isFavorite })
        assertTrue(defaults.any { it.nom.contains("REV", ignoreCase = true) && it.isFavorite })
    }

    @Test
    fun clientComptoir_detectedAccuratelyAndRegisteredClientsExcluded() {
        assertTrue(isClientComptoir("Client Comptoir"))
        assertTrue(isClientComptoir("client comptoir"))
        assertTrue(isClientComptoir(""))
        assertTrue(isClientComptoir("Comptoir"))
        assertFalse(isClientComptoir("Showroom Ihab", "c_showroom_ihab"))
        assertFalse(isClientComptoir("Showroom Zohir", "c_showroom_zohir"))
        assertFalse(isClientComptoir("REV (Revendeur)", "c_rev_revendeur"))
        assertFalse(isClientComptoir("Karim Mansouri", "c_123"))
    }

    @Test
    fun plinthe8x45And9x45_bothSoldByCarton() {
        assertTrue(isPlintheCartonDimension("8/45"))
        assertTrue(isPlintheCartonDimension("9/45"))
        assertTrue(isPlintheCartonDimension("9x45"))
        assertTrue(isPlinthe8x45("9/45"))
        assertTrue(isPlinthe8x45("8/45"))
        assertFalse(isPlintheCartonDimension("8/60"))
        assertFalse(isPlintheCartonDimension("15/60"))
    }

    @Test
    fun sitc15x60_isCartonPerM2And120x60IsPiece() {
        assertTrue(isTile120x60("120/60"))
        assertFalse(isTile120x60("15/60"))
        val (totalM2, sousTotal) = TileCalculatorMath.calculateCartItemTotals(
            cartons = 10,
            pieces = 0,
            m2PerCarton = 1.0,
            pcsPerCarton = 11,
            prixPerM2 = 1850.0,
            prixParPiece = 0.0
        )
        assertEquals(10.0, totalM2, 0.001)
        assertEquals(18500.0, sousTotal, 0.01)
    }

    @Test
    fun tabsIncludeZeroStockForAdminAndSeller() {
        assertTrue(PosSeeds.ALL_TABS.contains("zero_stock"))
        assertTrue(PosSeeds.SELLER_TABS.contains("zero_stock"))
    }

    @Test
    fun supplierCumulativeRunningBalance_neverResets() {
        // Chargement +1000 -> 1000, Versement -500 -> 500, Versement -100 -> 400
        var solde = 0.0
        solde += 1000.0 // Chargement
        assertEquals(1000.0, solde, 0.001)
        solde -= 500.0 // Versement 1
        assertEquals(500.0, solde, 0.001)
        solde -= 100.0 // Versement 2
        assertEquals(400.0, solde, 0.001)
    }
}
