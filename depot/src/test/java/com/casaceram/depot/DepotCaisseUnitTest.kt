package com.casaceram.depot

import com.casaceram.depot.data.AdjustmentCategory
import com.casaceram.depot.data.AdjustmentDirection
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.CaisseAdjustment
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.DepotCaisseEngine
import com.casaceram.depot.data.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DepotCaisseUnitTest {

    private val stores = DepotCaisseEngine.DEFAULT_STORES
    private val ihabId = stores[0].id
    private val zohirId = stores[1].id

    @Test
    fun deferredPickup_appearsOnBothDays_countedStrictlyOnBonDateOnly() {
        val bons = listOf(
            // Bought yesterday (2026-12-05) at Ihab Showroom, picked up today (2026-12-06)
            BonAchat(
                id = "b_yesterday",
                storeId = ihabId,
                montant = 45000.0,
                bonDate = "2026-12-05",
                pickupDate = "2026-12-06",
                reference = "IH-101",
                deliveryStatus = DeliveryStatus.COMPLETE
            ),
            // Bought 20 days ago (2026-11-16) at Zohir Showroom, picked up today (2026-12-06) with missing item note
            BonAchat(
                id = "b_month_old",
                storeId = zohirId,
                montant = 80000.0,
                bonDate = "2026-11-16",
                pickupDate = "2026-12-06",
                reference = "ZH-022",
                deliveryStatus = DeliveryStatus.PARTIAL,
                note = "Manque 3 cartons plinthe"
            ),
            // Bought today (2026-12-06) at Ihab Showroom, picked up today
            BonAchat(
                id = "b_today",
                storeId = ihabId,
                montant = 30000.0,
                bonDate = "2026-12-06",
                pickupDate = "2026-12-06",
                reference = "IH-105",
                deliveryStatus = DeliveryStatus.COMPLETE
            )
        )

        // Yesterday (2026-12-05): counts 45 000 DA for Ihab
        val yesterdaySummary = DepotCaisseEngine.computeDaySummary("2026-12-05", stores, bons, emptyList())
        assertEquals(45000.0, yesterdaySummary.totalBons, 0.01)
        assertEquals(45000.0, yesterdaySummary.caisseNette, 0.01)
        assertEquals(1, yesterdaySummary.bonsOfDay.size)
        assertEquals(0, yesterdaySummary.deferredPickupsOnDay.size)

        // Today (2026-12-06): counts ONLY today's 30 000 DA, while BOTH deferred pickups appear highlighted!
        val todaySummary = DepotCaisseEngine.computeDaySummary("2026-12-06", stores, bons, emptyList())
        assertEquals(30000.0, todaySummary.totalBons, 0.01)
        assertEquals(30000.0, todaySummary.caisseNette, 0.01)
        assertEquals(1, todaySummary.bonsOfDay.size)
        assertEquals(2, todaySummary.deferredPickupsOnDay.size)
        assertTrue(todaySummary.deferredPickupsOnDay.any { it.id == "b_yesterday" })
        assertTrue(todaySummary.deferredPickupsOnDay.any { it.id == "b_month_old" })

        // Week report (2026-11-30 to 2026-12-06): counts b_yesterday (45k) + b_today (30k) = 75k ONCE ONLY;
        // b_month_old (Nov 16) is NOT counted in this week, and appears in deferredPickupsInPeriod!
        val weekReport = DepotCaisseEngine.computePeriodReport(
            period = ReportPeriod.WEEK,
            anchorDate = "2026-12-06",
            stores = stores,
            allBons = bons,
            allAdjustments = emptyList()
        )
        assertEquals(75000.0, weekReport.totalBons, 0.01)
        assertEquals(75000.0, weekReport.caisseNette, 0.01)
        assertEquals(2, weekReport.bonsCount)
        assertEquals(1, weekReport.deferredPickupsInPeriod.size)
        assertEquals("b_month_old", weekReport.deferredPickupsInPeriod.first().id)
    }

    @Test
    fun caisseAdjustments_addChangeStoreSale_andRemoveRefund_perStoreSeparately() {
        val bons = listOf(
            BonAchat("b1", ihabId, 100000.0, "2026-12-06", "2026-12-06", deliveryStatus = DeliveryStatus.COMPLETE),
            BonAchat("b2", zohirId, 60000.0, "2026-12-06", "2026-12-06", deliveryStatus = DeliveryStatus.PARTIAL, note = "Manque 2 sacs colle")
        )
        val adjustments = listOf(
            // Give change / store sale for Ihab (+8 000)
            CaisseAdjustment("a1", ihabId, "2026-12-06", AdjustmentDirection.ADD, AdjustmentCategory.MONNAIE, 5000.0, "Monnaie donnée matin"),
            CaisseAdjustment("a2", ihabId, "2026-12-06", AdjustmentDirection.ADD, AdjustmentCategory.VENTE_MAGASIN, 3000.0, "Vente colle sur place"),
            // Refund client for Zohir (-12 000)
            CaisseAdjustment("a3", zohirId, "2026-12-06", AdjustmentDirection.REMOVE, AdjustmentCategory.REMBOURSEMENT, 12000.0, "Remboursement 4 cartons")
        )

        val allDay = DepotCaisseEngine.computeDaySummary("2026-12-06", stores, bons, adjustments, storeFilterId = null)
        assertEquals(160000.0, allDay.totalBons, 0.01)
        assertEquals(8000.0, allDay.totalAdditions, 0.01)
        assertEquals(12000.0, allDay.totalRemovals, 0.01)
        assertEquals(156000.0, allDay.caisseNette, 0.01)
        assertEquals(1, allDay.completeCount)
        assertEquals(1, allDay.incompleteCount)

        // Separate showroom calculations
        val ihabSum = allDay.storeSummaries.first { it.store.id == ihabId }
        val zohirSum = allDay.storeSummaries.first { it.store.id == zohirId }
        assertEquals(108000.0, ihabSum.caisseNette, 0.01)
        assertEquals(48000.0, zohirSum.caisseNette, 0.01)

        // Delivery completeness check in report
        val dayReport = DepotCaisseEngine.computePeriodReport(ReportPeriod.DAY, "2026-12-06", stores, bons, adjustments)
        assertFalse(dayReport.allDeliveredComplete)
        assertEquals(1, dayReport.incompleteBonsCount)
    }

    @Test
    fun backupJson_roundTrip_preservesStoresBonsNotesAndAdjustments() {
        val bons = listOf(
            BonAchat(
                id = "b_rt",
                storeId = ihabId,
                montant = 52500.0,
                bonDate = "2026-12-04",
                pickupDate = "2026-12-06",
                reference = "B-88",
                clientName = "Karim",
                deliveryStatus = DeliveryStatus.PARTIAL,
                note = "Reste 1 carton",
                photoPath = "/files/bon_achat_photos/test.jpg"
            )
        )
        val adjustments = listOf(
            CaisseAdjustment("a_rt", zohirId, "2026-12-06", AdjustmentDirection.REMOVE, AdjustmentCategory.CORRECTION_MINUS, 2500.0, "Correction erreur")
        )

        val json = DepotCaisseEngine.exportBackupJson(stores, bons, adjustments)
        val (parsedStores, parsedBons, parsedAdj) = DepotCaisseEngine.parseBackupJson(json)

        assertEquals(2, parsedStores.size)
        assertEquals("Ihab Showroom", parsedStores[0].name)
        assertEquals("Zohir Showroom", parsedStores[1].name)
        assertEquals(1, parsedBons.size)
        assertEquals("2026-12-04", parsedBons[0].bonDate)
        assertEquals("2026-12-06", parsedBons[0].pickupDate)
        assertEquals("Reste 1 carton", parsedBons[0].note)
        assertEquals("/files/bon_achat_photos/test.jpg", parsedBons[0].photoPath)
        assertEquals(1, parsedAdj.size)
        assertEquals(2500.0, parsedAdj[0].montant, 0.01)
        assertEquals(AdjustmentDirection.REMOVE, parsedAdj[0].direction)
    }
}
