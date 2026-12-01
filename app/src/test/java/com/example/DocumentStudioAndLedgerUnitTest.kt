package com.example

import com.example.data.model.AppSettings
import com.example.data.model.CustomerMovement
import com.example.data.model.InvoiceTemplateConfig
import com.example.data.model.TicketTemplateConfig
import com.example.data.model.VersementReceipt
import com.example.ui.components.InvoicePdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentStudioAndLedgerUnitTest {

    @Test
    fun invoiceTemplateConfig_normalizesOutOfRangeValuesAndFormats() {
        val raw = InvoiceTemplateConfig(
            paperFormat = "a5",
            orientation = "LANDSCAPE",
            fontFamily = "invalid-font",
            fontScale = 3.5f,
            accentColorHex = "not-a-color",
            logoPlacement = "unknown",
            logoSizeDp = 250,
            logoOffsetX = 999,
            logoOffsetY = -999,
            logoRotation = 400,
            numberLabel = "   ",
            numberPlacement = "side",
            numberStyle = "fancy",
            numberRotation = -500,
            headerAlign = "justify",
            headerRotation = 90,
            watermarkRotation = -200
        )
        val norm = raw.normalized()
        assertEquals("A5", norm.paperFormat)
        assertEquals("landscape", norm.orientation)
        assertEquals("sans", norm.fontFamily)
        assertEquals(1.25f, norm.fontScale, 0.0001f)
        assertEquals("#111827", norm.accentColorHex)
        assertEquals("left", norm.logoPlacement)
        assertEquals(96, norm.logoSizeDp)
        assertEquals(60, norm.logoOffsetX)
        assertEquals(-30, norm.logoOffsetY)
        assertEquals(180, norm.logoRotation)
        assertEquals("FACTURE", norm.numberLabel)
        assertEquals("right", norm.numberPlacement)
        assertEquals("boxed", norm.numberStyle)
        assertEquals(-180, norm.numberRotation)
        assertEquals("left", norm.headerAlign)
        assertEquals(45, norm.headerRotation)
        assertEquals(-90, norm.watermarkRotation)
    }

    @Test
    fun ticketTemplateConfig_normalizesWidthStyleAndRotation() {
        val raw = TicketTemplateConfig(
            paperWidthMm = 58,
            stylePreset = "unknown",
            fontFamily = "serif",
            fontScale = 0.2f,
            logoSizeDp = 120,
            logoRotation = -360
        )
        val norm = raw.normalized()
        assertEquals(58, norm.paperWidthMm)
        assertEquals("elegance", norm.stylePreset)
        assertEquals("serif", norm.fontFamily)
        assertEquals(0.85f, norm.fontScale, 0.0001f)
        assertEquals(76, norm.logoSizeDp)
        assertEquals(-180, norm.logoRotation)
    }

    @Test
    fun invoicePdfGenerator_resolvesAllPageDimensionsAccurately() {
        assertEquals(595 to 842, InvoicePdfGenerator.resolvePageDimensions("AUTO", InvoiceTemplateConfig(paperFormat = "A4", orientation = "portrait")))
        assertEquals(842 to 595, InvoicePdfGenerator.resolvePageDimensions("AUTO", InvoiceTemplateConfig(paperFormat = "A4", orientation = "landscape")))
        assertEquals(420 to 595, InvoicePdfGenerator.resolvePageDimensions("AUTO", InvoiceTemplateConfig(paperFormat = "A5", orientation = "portrait")))
        assertEquals(595 to 420, InvoicePdfGenerator.resolvePageDimensions("AUTO", InvoiceTemplateConfig(paperFormat = "A5", orientation = "landscape")))
    }

    @Test
    fun customerLedger_tracksContinuousRunningBalanceAcrossVersementAndDette() {
        var solde = 10000.0
        val m1 = CustomerMovement(
            id = "m1",
            customerId = "c1",
            date = "2026-12-01 10:00",
            type = "versement",
            montant = 4000.0,
            ancienSolde = solde,
            nouveauSolde = solde - 4000.0,
            motif = "Acompte espèces"
        )
        solde = m1.nouveauSolde
        assertEquals(6000.0, solde, 0.001)

        val m2 = CustomerMovement(
            id = "m2",
            customerId = "c1",
            date = "2026-12-01 14:30",
            type = "dette",
            montant = 2500.0,
            ancienSolde = solde,
            nouveauSolde = solde + 2500.0,
            motif = "Ancien reliquat chantier"
        )
        solde = m2.nouveauSolde
        assertEquals(8500.0, solde, 0.001)

        val receipt = VersementReceipt(
            id = "r2",
            customerId = "c1",
            customerName = "Showroom Zohir",
            customerTel = "0550123456",
            date = m2.date,
            montant = m2.montant,
            ancienSolde = m2.ancienSolde,
            nouveauSolde = m2.nouveauSolde,
            settledInvoiceRefs = emptyList(),
            auteur = "Admin",
            operationType = "dette",
            motif = m2.motif
        )
        assertEquals("dette", receipt.operationType)
        assertEquals(8500.0, receipt.nouveauSolde, 0.001)
    }

    @Test
    fun appSettings_includesDefaultInvoiceAndTicketTemplates() {
        val settings = AppSettings()
        assertEquals("A4", settings.invoiceTemplate.paperFormat)
        assertEquals("portrait", settings.invoiceTemplate.orientation)
        assertEquals(80, settings.ticketTemplate.paperWidthMm)
        assertEquals("elegance", settings.ticketTemplate.stylePreset)
        assertTrue(settings.ticketTemplate.showLogo)
    }
}
