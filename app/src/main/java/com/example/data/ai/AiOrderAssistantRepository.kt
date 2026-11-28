package com.example.data.ai

import com.example.data.model.TileProduct
import com.example.data.model.isSoldByBag
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.round

/**
 * Single AI repository interface for the Casaceram Voice & Natural-Language Order & Surface Assistant.
 * Route every showroom AI call through this contract so a live Firebase AI Logic (Gemini)
 * implementation can be plugged in seamlessly whenever Firebase is enabled.
 */
interface AiOrderAssistantRepository {
    suspend fun analyzeShowroomRequest(
        requestText: String,
        catalog: List<TileProduct>
    ): AiOrderDraftResult
}

data class AiSuggestedCartLine(
    val id: String = "ai_line_${UUID.randomUUID().toString().take(8)}",
    val roleLabel: String,
    val reason: String,
    val product: TileProduct,
    val cartons: Int,
    val pieces: Int,
    val m2Total: Double,
    val prixPerM2: Double,
    val prixPiece: Double,
    val included: Boolean = true
) {
    val lineTotalDa: Double
        get() = when {
            product.isSoldByPiece || isSoldByBag(product.name) -> {
                val qty = if (pieces > 0) pieces else cartons.coerceAtLeast(1)
                val rate = if (prixPiece > 0.0) prixPiece else prixPerM2
                round(qty * rate * 100.0) / 100.0
            }
            else -> round(m2Total * prixPerM2 * 100.0) / 100.0
        }
}

data class AiOrderDraftResult(
    val isPlaceholderMode: Boolean,
    val noticeBanner: String,
    val summaryFr: String,
    val detectedRoomSummary: String?,
    val suggestedItems: List<AiSuggestedCartLine>
)

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Always returns clearly labeled sample responses paired with real catalog items
 * so the seller can preview the full voice-to-cart flow.
 */
class PlaceholderAiOrderAssistantRepository : AiOrderAssistantRepository {

    companion object {
        const val FIREBASE_REQUIRED_NOTICE =
            "Mode aperçu (réponse exemple) — L'assistant IA Gemini en direct (FR / Darija / Arabe) nécessite Firebase AI Logic."
    }

    override suspend fun analyzeShowroomRequest(
        requestText: String,
        catalog: List<TileProduct>
    ): AiOrderDraftResult {
        delay(280L)
        val norm = normalizeSearchText(requestText)

        val isSdb = norm.contains("sdb") || norm.contains("bain") || norm.contains("douche") ||
            norm.contains("faience") || norm.contains("hammam") || norm.contains("حمام") || norm.contains("دوش")
        val isCuisine = norm.contains("cuisine") || norm.contains("kouzina") || norm.contains("مطبخ")

        return when {
            isSdb -> buildSampleSdbDraft(catalog)
            isCuisine -> buildSampleCuisineDraft(catalog)
            else -> buildSampleSalonDraft(catalog)
        }
    }

    private fun buildSampleSdbDraft(catalog: List<TileProduct>): AiOrderDraftResult {
        val faience = findBestTile(catalog, listOf("30/60", "25/60", "25/75"), "beige")
            ?: TileProduct(
                id = "ai_sample_3060",
                name = "30/60 FCM LUNA BEIGE BRILLANT",
                usine = "FCM",
                dimension = "30/60",
                m2Carton = 1.08,
                pcs = 6,
                prix = 1150.0,
                prixAchat = 850.0,
                stock = 30,
                finition = "brillant",
                colorName = "Beige"
            )
        val motif = catalog.firstOrNull { normalizeSearchText(it.name).contains("motif") }
            ?: TileProduct(
                id = "ai_sample_motif",
                name = "MOTIF 30/60 DOUCHE BEIGE",
                usine = faience.usine,
                dimension = "30/60",
                m2Carton = 1.0,
                pcs = 1,
                prix = 450.0,
                prixAchat = 300.0,
                stock = 20,
                pricingUnit = "piece",
                prixPiece = 450.0,
                categorie = "motif",
                colorName = "Beige"
            )
        val colle = findColle(catalog)

        val targetM2 = 28.8
        val m2Ctn = faience.m2Carton.coerceAtLeast(0.5)
        val cartons = ceil(targetM2 / m2Ctn).toInt().coerceAtLeast(1)
        val deliveredM2 = round(cartons * m2Ctn * 100.0) / 100.0
        val motifPcs = 6
        val colleBags = ceil(deliveredM2 / 4.5).toInt().coerceAtLeast(4)

        val lines = listOf(
            AiSuggestedCartLine(
                roleLabel = "Faïence Murs",
                reason = "Exemple SDB (3.0×2.5m, H 2.8m − porte) ≈ 28.8 m² → $cartons crt",
                product = faience,
                cartons = cartons,
                pieces = 0,
                m2Total = deliveredM2,
                prixPerM2 = faience.prix.coerceAtLeast(700.0),
                prixPiece = faience.prixPiece
            ),
            AiSuggestedCartLine(
                roleLabel = "Motif Décor",
                reason = "Exemple mur douche : 6 pièces motif assorties",
                product = motif,
                cartons = 0,
                pieces = motifPcs,
                m2Total = 0.0,
                prixPerM2 = motif.prix,
                prixPiece = (if (motif.prixPiece > 0.0) motif.prixPiece else motif.prix).coerceAtLeast(350.0)
            ),
            AiSuggestedCartLine(
                roleLabel = "Ciment Colle",
                reason = "Estimation pose (~4.5 m² / sac 25kg) → $colleBags sacs",
                product = colle,
                cartons = 0,
                pieces = colleBags,
                m2Total = 0.0,
                prixPerM2 = colle.prix,
                prixPiece = (if (colle.prixPiece > 0.0) colle.prixPiece else colle.prix).coerceAtLeast(550.0)
            )
        )

        return AiOrderDraftResult(
            isPlaceholderMode = true,
            noticeBanner = FIREBASE_REQUIRED_NOTICE,
            summaryFr = "[Exemple — Firebase requis pour Gemini] Pack Salle de Bain estimé : $cartons cartons de faïence ($deliveredM2 m²), $motifPcs pièces motif et $colleBags sacs de ciment colle.",
            detectedRoomSummary = "Exemple SDB • 3.0m × 2.5m × 2.8m (~28.8 m² nets)",
            suggestedItems = lines
        )
    }

    private fun buildSampleCuisineDraft(catalog: List<TileProduct>): AiOrderDraftResult {
        val faience = findBestTile(catalog, listOf("30/60", "25/60", "45/45"), "blanc")
            ?: TileProduct(
                id = "ai_sample_cuisine",
                name = "30/60 BATI CARRARA BLANC BRILLANT",
                usine = "BATI",
                dimension = "30/60",
                m2Carton = 1.08,
                pcs = 6,
                prix = 1200.0,
                prixAchat = 900.0,
                stock = 25,
                finition = "brillant",
                colorName = "Blanc"
            )
        val colle = findColle(catalog)
        val targetM2 = 18.0
        val m2Ctn = faience.m2Carton.coerceAtLeast(0.5)
        val cartons = ceil(targetM2 / m2Ctn).toInt().coerceAtLeast(1)
        val deliveredM2 = round(cartons * m2Ctn * 100.0) / 100.0
        val colleBags = ceil(deliveredM2 / 4.5).toInt().coerceAtLeast(3)

        val lines = listOf(
            AiSuggestedCartLine(
                roleLabel = "Faïence Cuisine",
                reason = "Exemple cuisine 18 m² (+ marge coupe) → $cartons crt",
                product = faience,
                cartons = cartons,
                pieces = 0,
                m2Total = deliveredM2,
                prixPerM2 = faience.prix.coerceAtLeast(700.0),
                prixPiece = faience.prixPiece
            ),
            AiSuggestedCartLine(
                roleLabel = "Ciment Colle",
                reason = "Estimation pose (~4.5 m² / sac 25kg) → $colleBags sacs",
                product = colle,
                cartons = 0,
                pieces = colleBags,
                m2Total = 0.0,
                prixPerM2 = colle.prix,
                prixPiece = (if (colle.prixPiece > 0.0) colle.prixPiece else colle.prix).coerceAtLeast(550.0)
            )
        )

        return AiOrderDraftResult(
            isPlaceholderMode = true,
            noticeBanner = FIREBASE_REQUIRED_NOTICE,
            summaryFr = "[Exemple — Firebase requis pour Gemini] Pack Cuisine estimé : $cartons cartons ($deliveredM2 m²) + $colleBags sacs de ciment colle.",
            detectedRoomSummary = "Exemple Cuisine • ~18.0 m² murs/crédence",
            suggestedItems = lines
        )
    }

    private fun buildSampleSalonDraft(catalog: List<TileProduct>): AiOrderDraftResult {
        val dalle = findBestTile(catalog, listOf("60/60", "120/60", "45/45"), "beige")
            ?: TileProduct(
                id = "ai_sample_6060",
                name = "60/60 BORDJ ARBERO BEIGE",
                usine = "BORDJ",
                dimension = "60/60",
                m2Carton = 1.44,
                pcs = 4,
                prix = 1250.0,
                prixAchat = 950.0,
                stock = 40,
                finition = "mat",
                colorName = "Beige"
            )
        val plinthe = catalog.firstOrNull { normalizeSearchText(it.name).contains("plinthe") || normalizeDimensionKey(it.dimension).startsWith("8/") }
            ?: TileProduct(
                id = "ai_sample_plinthe",
                name = "PLINTHE 8/60 BEIGE",
                usine = dalle.usine,
                dimension = "8/60",
                m2Carton = 1.0,
                pcs = 1,
                prix = 120.0,
                prixAchat = 80.0,
                stock = 100,
                pricingUnit = "piece",
                prixPiece = 120.0,
                categorie = "plinthe",
                colorName = "Beige"
            )
        val colle = findColle(catalog)

        val targetM2 = 22.0 // 5m x 4m + 10% waste
        val m2Ctn = dalle.m2Carton.coerceAtLeast(0.5)
        val cartons = ceil(targetM2 / m2Ctn).toInt().coerceAtLeast(1)
        val deliveredM2 = round(cartons * m2Ctn * 100.0) / 100.0
        val plinthePcs = 30
        val colleBags = ceil(deliveredM2 / 4.5).toInt().coerceAtLeast(4)

        val lines = listOf(
            AiSuggestedCartLine(
                roleLabel = "Dalle de Sol",
                reason = "Exemple salon 5×4m (20 m² + 10% coupe) → $cartons crt",
                product = dalle,
                cartons = cartons,
                pieces = 0,
                m2Total = deliveredM2,
                prixPerM2 = dalle.prix.coerceAtLeast(800.0),
                prixPiece = dalle.prixPiece
            ),
            AiSuggestedCartLine(
                roleLabel = "Plinthes 8/60",
                reason = "Périmètre ~18 ml → $plinthePcs pièces assorties",
                product = plinthe,
                cartons = 0,
                pieces = plinthePcs,
                m2Total = 0.0,
                prixPerM2 = plinthe.prix,
                prixPiece = (if (plinthe.prixPiece > 0.0) plinthe.prixPiece else plinthe.prix).coerceAtLeast(100.0)
            ),
            AiSuggestedCartLine(
                roleLabel = "Ciment Colle",
                reason = "Estimation pose (~4.5 m² / sac 25kg) → $colleBags sacs",
                product = colle,
                cartons = 0,
                pieces = colleBags,
                m2Total = 0.0,
                prixPerM2 = colle.prix,
                prixPiece = (if (colle.prixPiece > 0.0) colle.prixPiece else colle.prix).coerceAtLeast(550.0)
            )
        )

        return AiOrderDraftResult(
            isPlaceholderMode = true,
            noticeBanner = FIREBASE_REQUIRED_NOTICE,
            summaryFr = "[Exemple — Firebase requis pour Gemini] Pack Sol Salon estimé : $cartons cartons ($deliveredM2 m²), $plinthePcs plinthes et $colleBags sacs de ciment colle.",
            detectedRoomSummary = "Exemple Salon • 5.0m × 4.0m (20 m² + 10% coupe)",
            suggestedItems = lines
        )
    }

    private fun findBestTile(
        catalog: List<TileProduct>,
        preferredDims: List<String>,
        preferredColor: String
    ): TileProduct? {
        val tiles = catalog.filter { !it.isSoldByPiece && !isSoldByBag(it.name) && it.m2Carton > 0.2 }
        if (tiles.isEmpty()) return null
        for (dim in preferredDims) {
            val normDim = normalizeDimensionKey(dim)
            val dimMatches = tiles.filter { normalizeDimensionKey(it.dimension) == normDim }
            val colorMatch = dimMatches.firstOrNull {
                normalizeSearchText("${it.name} ${it.colorName}").contains(preferredColor)
            }
            if (colorMatch != null) return colorMatch
            if (dimMatches.isNotEmpty()) return dimMatches.first()
        }
        return tiles.first()
    }

    private fun findColle(catalog: List<TileProduct>): TileProduct {
        return catalog.firstOrNull {
            val n = normalizeSearchText(it.name)
            n.contains("ciment colle") || n.contains("colle")
        } ?: TileProduct(
            id = "ai_sample_colle",
            name = "CIMENT COLLE 25KG",
            usine = "",
            dimension = "Sac",
            m2Carton = 1.0,
            pcs = 1,
            prix = 650.0,
            prixAchat = 500.0,
            stock = 100,
            pricingUnit = "piece",
            prixPiece = 650.0,
            categorie = "accessoire"
        )
    }
}
