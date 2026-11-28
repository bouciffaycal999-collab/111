package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.TileProduct
import com.example.data.model.buildCatalogIndex
import com.example.ui.components.buildColorizedDesignation
import com.example.ui.components.colorSortRank
import com.example.ui.components.resolvePrimaryTileVisualColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PosVisualAndFilterUnitTest {

    private val sampleCatalog = listOf(
        TileProduct(
            id = "p_beige",
            name = "ARBERO 60 BEIGE",
            usine = "BORDJ",
            dimension = "60/60",
            m2Carton = 1.44,
            pcs = 4,
            prix = 1250.0,
            prixAchat = 950.0,
            stock = 40,
            finition = "mat",
            colorName = "Beige"
        ),
        TileProduct(
            id = "p_bleu_120",
            name = "OCEAN 120/60 BLEU",
            usine = "BATI",
            dimension = "120/60",
            m2Carton = 1.44,
            pcs = 2,
            prix = 2400.0,
            prixAchat = 1800.0,
            stock = 25,
            finition = "brillant + rectifié",
            colorName = "Bleu"
        ),
        TileProduct(
            id = "p_noir_45",
            name = "ONYX 45/45 NOIR",
            usine = "BORDJ",
            dimension = "45/45",
            m2Carton = 1.62,
            pcs = 8,
            prix = 950.0,
            prixAchat = 700.0,
            stock = 60,
            finition = "brillant",
            colorName = "Noir"
        ),
        TileProduct(
            id = "p_blanc_60",
            name = "CARRARA 60/60 BLANC",
            usine = "BATI",
            dimension = "60/60",
            m2Carton = 1.44,
            pcs = 4,
            prix = 1350.0,
            prixAchat = 1000.0,
            stock = 35,
            finition = "brillant",
            colorName = "Blanc"
        ),
        TileProduct(
            id = "p_dore_60",
            name = "ROYAL 60/60 DORÉ",
            usine = "BATI",
            dimension = "60/60",
            m2Carton = 1.44,
            pcs = 4,
            prix = 1650.0,
            prixAchat = 1200.0,
            stock = 18,
            finition = "brillant",
            colorName = "Doré"
        ),
        TileProduct(
            id = "p_rouge_30",
            name = "RUBIS 30/60 ROUGE",
            usine = "FCM",
            dimension = "30/60",
            m2Carton = 1.08,
            pcs = 6,
            prix = 1100.0,
            prixAchat = 800.0,
            stock = 22,
            finition = "brillant",
            colorName = "Rouge"
        ),
        TileProduct(
            id = "p_mouchete_60",
            name = "TERRAZZO 60/60 MOUCHETÉ",
            usine = "FCM",
            dimension = "60/60",
            m2Carton = 1.44,
            pcs = 4,
            prix = 1400.0,
            prixAchat = 1050.0,
            stock = 30,
            finition = "mat",
            colorName = "Moucheté"
        )
    )

    @Test
    fun fullCardColorSpecs_classifyLightAndDarkSurfacesWithDistinctBackgrounds() {
        val beige = resolvePrimaryTileVisualColor(sampleCatalog[0])!!
        val bleu = resolvePrimaryTileVisualColor(sampleCatalog[1])!!
        val noir = resolvePrimaryTileVisualColor(sampleCatalog[2])!!
        val blanc = resolvePrimaryTileVisualColor(sampleCatalog[3])!!
        val dore = resolvePrimaryTileVisualColor(sampleCatalog[4])!!
        val rouge = resolvePrimaryTileVisualColor(sampleCatalog[5])!!
        val mouchete = resolvePrimaryTileVisualColor(sampleCatalog[6])!!

        // Light full-card colors must flag isLightCard = true so titles/prices/buttons switch to high-contrast dark ink
        assertTrue(blanc.isLightCard)
        assertTrue(beige.isLightCard)
        assertTrue(dore.isLightCard)
        assertTrue(mouchete.isLightCard)

        // Dark full-card colors keep isLightCard = false so titles stay crisp white
        assertFalse(bleu.isLightCard)
        assertFalse(noir.isLightCard)
        assertFalse(rouge.isLightCard)

        // Distinct full-card backgrounds
        val uniqueCardColors = setOf(
            beige.cardBackground,
            bleu.cardBackground,
            noir.cardBackground,
            blanc.cardBackground,
            dore.cardBackground,
            rouge.cardBackground,
            mouchete.cardBackground
        )
        assertEquals(7, uniqueCardColors.size)
        assertNotEquals(beige.cardBackground, beige.cardHoverBackground)
    }

    @Test
    fun colorSortRank_groupsSameColorsTogetherInVisualSpectrumOrder() {
        val sortedByColor = sampleCatalog.sortedBy { colorSortRank(it) }
        val keys = sortedByColor.mapNotNull { resolvePrimaryTileVisualColor(it)?.key }
        assertEquals(
            listOf("blanc", "beige", "mouchete", "dore", "noir", "bleu", "rouge"),
            keys
        )
    }

    @Test
    fun buildColorizedDesignation_adaptsSpansForLightAndDarkCards() {
        val onLight = buildColorizedDesignation(
            designation = "60/60 BORDJ ARBERO BEIGE",
            baseColor = Color(0xFF111827),
            highlightEnabled = true,
            isLightSurface = true
        )
        val onDark = buildColorizedDesignation(
            designation = "120/60 BATI OCEAN BLEU",
            baseColor = Color(0xFFF8FAFC),
            highlightEnabled = true,
            isLightSurface = false
        )

        assertTrue(onLight.spanStyles.isNotEmpty())
        assertTrue(onDark.spanStyles.isNotEmpty())
        assertNotNull(onLight.spanStyles.find { it.start == 19 && it.end == 24 })
        assertNotNull(onDark.spanStyles.find { it.start == 18 && it.end == 22 })
    }

    @Test
    fun cascadingFacetsHideNonMatchingFactoriesWhileFullIndexPreservesAllForArticleLibre() {
        val index = buildCatalogIndex(sampleCatalog)
        val facets120 = index.computeAvailableFacets(
            queryTokens = emptyList(),
            selectedDimension = "120/60",
            selectedUsine = "Toutes",
            selectedFinition = "Toutes",
            selectedColor = "Toutes",
            selectedAccessory = "Tous"
        )

        // Filtered facets for 120/60 only include BATI (not BORDJ or FCM)
        assertTrue(facets120.usines.contains("BATI"))
        assertFalse(facets120.usines.contains("BORDJ"))
        assertFalse(facets120.usines.contains("FCM"))

        // Full CatalogIndex lists passed to GuidedArticleLibreWizard still expose all factories and formats
        assertTrue(index.usines.contains("BATI"))
        assertTrue(index.usines.contains("BORDJ"))
        assertTrue(index.usines.contains("FCM"))
        assertTrue(index.tileDimensions.contains("60/60"))
        assertTrue(index.tileDimensions.contains("120/60"))
    }

    @Test
    fun placeholderAiOrderAssistant_returnsClearlyLabeledSampleDraftWithFirebaseNotice() = kotlinx.coroutines.runBlocking {
        val repo = com.example.data.ai.PlaceholderAiOrderAssistantRepository()
        val sdbDraft = repo.analyzeShowroomRequest(
            requestText = "SDB 3m par 2.5m hauteur 2.8m faience 30/60 beige + motif + colle",
            catalog = sampleCatalog
        )
        assertTrue(sdbDraft.isPlaceholderMode)
        assertTrue(sdbDraft.noticeBanner.contains("Firebase", ignoreCase = true))
        assertTrue(sdbDraft.summaryFr.contains("Exemple", ignoreCase = true))
        assertEquals(3, sdbDraft.suggestedItems.size)
        assertTrue(sdbDraft.suggestedItems.all { it.lineTotalDa > 0.0 })

        val salonDraft = repo.analyzeShowroomRequest(
            requestText = "Salon 5m sur 4m dalle 60/60 beige + plinthes",
            catalog = sampleCatalog
        )
        assertTrue(salonDraft.isPlaceholderMode)
        assertEquals("p_beige", salonDraft.suggestedItems.first().product.id)
    }
}
