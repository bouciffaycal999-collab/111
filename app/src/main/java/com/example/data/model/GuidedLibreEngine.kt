// Casaceram POS
package com.example.data.model

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Semantic ceramic color family used to recommend matching accessories
 * (plinthes, cordons dorés vs gris/argent, baguettes, etc.).
 */
enum class CeramicToneFamily(
    val displayLabel: String,
    val plintheColorLabel: String,
    val plintheHex: String,
    val cordonColorLabel: String,
    val cordonHex: String,
    val baguetteColorLabel: String,
    val baguetteHex: String
) {
    BEIGE_WARM(
        displayLabel = "Beige / Crème",
        plintheColorLabel = "Beige",
        plintheHex = "#E2D4C0",
        cordonColorLabel = "Doré",
        cordonHex = "#D4AF37",
        baguetteColorLabel = "Doré",
        baguetteHex = "#D4AF37"
    ),
    GREY_COOL(
        displayLabel = "Gris / Argent",
        plintheColorLabel = "Gris",
        plintheHex = "#94A3B8",
        cordonColorLabel = "Argent",
        cordonHex = "#C0C8D2",
        baguetteColorLabel = "Argent",
        baguetteHex = "#C0C8D2"
    ),
    WHITE(
        displayLabel = "Blanc",
        plintheColorLabel = "Blanc",
        plintheHex = "#F8FAFC",
        cordonColorLabel = "Doré",
        cordonHex = "#D4AF37",
        baguetteColorLabel = "Argent",
        baguetteHex = "#C0C8D2"
    ),
    BLACK(
        displayLabel = "Noir",
        plintheColorLabel = "Noir",
        plintheHex = "#1E293B",
        cordonColorLabel = "Doré",
        cordonHex = "#D4AF37",
        baguetteColorLabel = "Noir",
        baguetteHex = "#111827"
    ),
    BLUE(
        displayLabel = "Bleu",
        plintheColorLabel = "Bleu",
        plintheHex = "#3B82F6",
        cordonColorLabel = "Argent",
        cordonHex = "#C0C8D2",
        baguetteColorLabel = "Argent",
        baguetteHex = "#C0C8D2"
    ),
    GREEN(
        displayLabel = "Vert",
        plintheColorLabel = "Vert",
        plintheHex = "#22C55E",
        cordonColorLabel = "Doré",
        cordonHex = "#D4AF37",
        baguetteColorLabel = "Doré",
        baguetteHex = "#D4AF37"
    ),
    ROSE_MAUVE(
        displayLabel = "Rose / Mauve",
        plintheColorLabel = "Blanc",
        plintheHex = "#F472B6",
        cordonColorLabel = "Argent",
        cordonHex = "#C0C8D2",
        baguetteColorLabel = "Argent",
        baguetteHex = "#C0C8D2"
    ),
    NEUTRAL(
        displayLabel = "Standard",
        plintheColorLabel = "Beige",
        plintheHex = "#D4C4AE",
        cordonColorLabel = "Doré",
        cordonHex = "#D4AF37",
        baguetteColorLabel = "Doré",
        baguetteHex = "#D4AF37"
    )
}

enum class AccessoryCategory(
    val label: String,
    val shortLabel: String,
    val defaultPricingUnit: String,
    val unitDisplay: String
) {
    PLINTHE("Plinthe", "Plinthe", "piece", "pcs"),
    MOTIF("Motif", "Motif", "piece", "pcs"),
    FRISE("Frise", "Frise", "piece", "pcs"),
    COURDON("Courdon", "Courdon", "piece", "pcs"),
    BAGUETTE("Baguette", "Baguette", "piece", "pcs"),
    CIMENT_COLLE("Ciment Colle 25 kg", "Ciment Colle", "piece", "sac(s)"),
    PATE_A_JOINT("Pâte à Joint", "Pâte à Joint", "piece", "pcs")
}

val COURDON_COLOR_OPTIONS = listOf(
    "Doré" to "#D4AF37",
    "Argent" to "#C0C8D2"
)

val BAGUETTE_TYPE_OPTIONS = listOf("Baguette F", "1 Coin", "2 Coins")

fun baguetteColorsForType(baguetteType: String): List<Pair<String, String>> {
    return if (normalizeSearchText(baguetteType).contains("coin")) {
        listOf(
            "Argent" to "#C0C8D2",
            "Doré" to "#D4AF37"
        )
    } else {
        listOf(
            "Argent" to "#C0C8D2",
            "Doré" to "#D4AF37",
            "Noir" to "#1E293B",
            "Beige" to "#E2D4C0"
        )
    }
}

val PATE_A_JOINT_COLOR_OPTIONS = listOf(
    "Blanc" to "#F8FAFC",
    "Beige clair" to "#F3ECE1",
    "Beige foncé" to "#C4AD8E",
    "Gris clair" to "#CBD5E1",
    "Gris foncé" to "#475569"
)

data class ActiveTileContext(
    val id: String,
    val designation: String,
    val modelShortName: String,
    val dimension: String,
    val normDim: String,
    val usine: String,
    val colorName: String,
    val colorHex: String,
    val tone: CeramicToneFamily,
    val surfaceM2: Double
)

data class AccessoryRecommendation(
    val id: String,
    val category: AccessoryCategory,
    val title: String,
    val subtitle: String,
    val reasonBadge: String,
    val suggestedDesignation: String,
    val suggestedDimension: String,
    val suggestedColorLabel: String,
    val suggestedColorHex: String,
    val pricingUnit: String, // "piece" or "carton"
    val suggestedQty: Int,
    val suggestedPrice: Double,
    val priorityScore: Int
)

/**
 * Detects the dominant ceramic tone family from a product/cart item's color name,
 * designation, and hex swatch so accessories match naturally.
 */
fun detectCeramicToneFamily(
    name: String,
    colorName: String = "",
    colorHex: String = ""
): CeramicToneFamily {
    val combined = normalizeSearchText("$colorName $name")
    return when {
        combined.contains("gris") || combined.contains("grey") || combined.contains("gray") ||
            combined.contains("anthracite") || combined.contains("argent") || combined.contains("silver") ||
            combined.contains("ciment") || combined.contains("beton") || combined.contains("plomb") ||
            combined.contains("fumee") || combined.contains("graphite") || combined.contains("acier") ->
            CeramicToneFamily.GREY_COOL

        combined.contains("beige") || combined.contains("crem") || combined.contains("ivoir") ||
            combined.contains("sable") || combined.contains("sand") || combined.contains("marron") ||
            combined.contains("bois") || combined.contains("wood") || combined.contains("chene") ||
            combined.contains("noyer") || combined.contains("parquet") || combined.contains("dore") ||
            combined.contains("gold") || combined.contains("taupe") || combined.contains("perla") ||
            combined.contains("miel") || combined.contains("caramel") || combined.contains("travertin") ->
            CeramicToneFamily.BEIGE_WARM

        combined.contains("noir") || combined.contains("black") || combined.contains("nero") ||
            combined.contains("ebony") || combined.contains("marquina") ->
            CeramicToneFamily.BLACK

        combined.contains("bleu") || combined.contains("blue") || combined.contains("azul") ||
            combined.contains("marine") || combined.contains("turquoi") ->
            CeramicToneFamily.BLUE

        combined.contains("vert") || combined.contains("green") || combined.contains("emeraude") ||
            combined.contains("olive") ->
            CeramicToneFamily.GREEN

        combined.contains("rose") || combined.contains("pink") || combined.contains("mauve") ||
            combined.contains("violet") || combined.contains("lilas") ->
            CeramicToneFamily.ROSE_MAUVE

        combined.contains("blanc") || combined.contains("white") || combined.contains("bianco") ||
            combined.contains("calacatta") || combined.contains("carrara") || combined.contains("statuario") ->
            CeramicToneFamily.WHITE

        else -> {
            // Fallback heuristic from hex color if provided
            val hex = colorHex.trim().removePrefix("#")
            if (hex.length == 6) {
                val r = hex.substring(0, 2).toIntOrNull(16) ?: 180
                val g = hex.substring(2, 4).toIntOrNull(16) ?: 180
                val b = hex.substring(4, 6).toIntOrNull(16) ?: 180
                when {
                    r < 55 && g < 55 && b < 55 -> CeramicToneFamily.BLACK
                    r > 235 && g > 235 && b > 235 -> CeramicToneFamily.WHITE
                    r - b >= 18 && g >= b -> CeramicToneFamily.BEIGE_WARM
                    kotlin.math.abs(r - g) <= 18 && kotlin.math.abs(g - b) <= 22 -> CeramicToneFamily.GREY_COOL
                    b > r + 25 && b > g + 15 -> CeramicToneFamily.BLUE
                    g > r + 20 && g > b + 15 -> CeramicToneFamily.GREEN
                    else -> CeramicToneFamily.NEUTRAL
                }
            } else {
                CeramicToneFamily.NEUTRAL
            }
        }
    }
}

/**
 * Extracts a clean model suffix (without dimension, usine, or finition noise)
 * so suggested Plinthe / Motif names read cleanly.
 */
fun extractCleanModelName(rawName: String, dimension: String, usine: String): String {
    val normDim = normalizeDimensionKey(dimension)
    val dimTokens = normDim.split('/').filter { it.isNotBlank() }.toSet()
    val normUsine = normalizeSearchText(usine)
    val words = rawName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val filtered = words.filter { w ->
        val nw = normalizeSearchText(w)
        val dimW = normalizeDimensionKey(w)
        nw.isNotBlank() &&
            dimW != normDim &&
            nw != normUsine &&
            nw !in dimTokens &&
            nw != "cc" && nw != "1er" && nw != "choix"
    }
    return filtered.joinToString(" ").trim()
}

/**
 * Builds a clean, non-repetitive designation from the Guided Article Libre fields,
 * including the chosen color cleanly and NEVER injecting placeholder text like "ARTICLE LIBRE".
 * Example: dimension="60/60", usine="BCRAM", modelName="ARBERO", colorName="Bleu", finition="Rectifié"
 * -> "60/60 BCRAM ARBERO BLEU • Rectifié"
 */
fun buildGuidedTileDesignation(
    dimension: String,
    usine: String,
    modelName: String,
    finition: String,
    colorName: String = ""
): String {
    val cleanName = modelName.trim()
    val cleanColor = colorName.trim()
    val combinedModelAndColor = when {
        cleanName.isBlank() && cleanColor.isBlank() -> ""
        cleanName.isBlank() -> cleanColor
        cleanColor.isBlank() -> cleanName
        normalizeSearchText(cleanName).contains(normalizeSearchText(cleanColor)) -> cleanName
        else -> "$cleanName $cleanColor"
    }
    val synthetic = TileProduct(
        id = "guided_preview",
        name = combinedModelAndColor,
        usine = usine.trim(),
        dimension = formatDimensionSlash(dimension).ifBlank { dimension.trim() },
        finition = finition.trim(),
        m2Carton = 1.44,
        pcs = 4,
        prix = 0.0,
        prixAchat = 0.0,
        stock = 0
    )
    return formatProductDesignation(synthetic)
}

/**
 * Exact showroom colisages (m²/carton) explicitly requested by the store owner.
 */
val STANDARD_USER_COLISAGES = listOf(
    0.75, 0.77, 0.90, 1.00, 1.01, 1.21, 1.42, 1.44, 1.45, 1.56
)

/**
 * Returns prioritized m²/carton presets for a selected dimension, combining real catalog
 * values for that dimension with all standard showroom colisage values.
 */
fun resolveColisagePresetsForDimension(
    dimension: String,
    products: List<TileProduct>,
    usine: String = ""
): List<Double> {
    val normDim = normalizeDimensionKey(dimension)
    val defaultForDim = resolveDefaultColisage(dimension, usine)
    val catalogCounts = LinkedHashMap<Double, Int>()
    products.forEach { p ->
        if (normalizeDimensionKey(p.dimension) == normDim && p.m2Carton > 0.05) {
            val clean = round(p.m2Carton * 100.0) / 100.0
            catalogCounts[clean] = (catalogCounts[clean] ?: 0) + 1
        }
    }
    val fromCatalog = catalogCounts.entries
        .sortedByDescending { it.value }
        .map { it.key }

    val merged = LinkedHashSet<Double>()
    if (defaultForDim > 0.05) merged.add(round(defaultForDim * 100.0) / 100.0)
    fromCatalog.forEach { merged.add(it) }
    STANDARD_USER_COLISAGES.forEach { merged.add(it) }
    return merged.take(14)
}

/**
 * Estimates default pieces per carton for a guided tile dimension.
 */
fun estimatePcsPerCartonForDimension(dimension: String, m2Carton: Double): Int {
    val normDim = normalizeDimensionKey(dimension)
    val parts = normDim.split('/')
    if (parts.size == 2) {
        val wCm = parts[0].toDoubleOrNull() ?: 0.0
        val hCm = parts[1].toDoubleOrNull() ?: 0.0
        val pieceArea = (wCm / 100.0) * (hCm / 100.0)
        if (pieceArea > 0.005 && m2Carton > 0.05) {
            return round(m2Carton / pieceArea).toInt().coerceIn(1, 40)
        }
    }
    return when (normDim) {
        "120/60" -> 2
        "60/60" -> 4
        "45/45" -> 7
        "30/60" -> 8
        "25/60" -> 10
        else -> 4
    }
}

/**
 * Returns up to 5 common selling prices for a given dimension from the local catalog
 * to speed up price entry in the Guided Article Libre wizard.
 */
fun resolvePriceHintsForDimension(
    dimension: String,
    products: List<TileProduct>
): List<Double> {
    val normDim = normalizeDimensionKey(dimension)
    val counts = LinkedHashMap<Double, Int>()
    products.forEach { p ->
        if (normalizeDimensionKey(p.dimension) == normDim && p.prix > 100.0) {
            val clean = round(p.prix / 50.0) * 50.0
            counts[clean] = (counts[clean] ?: 0) + 1
        }
    }
    val fromCat = counts.entries.sortedByDescending { it.value }.map { it.key }.take(5)
    if (fromCat.isNotEmpty()) return fromCat
    return when (normDim) {
        "120/60" -> listOf(2800.0, 3200.0, 3500.0, 3800.0)
        "60/60" -> listOf(1600.0, 1800.0, 2000.0, 2200.0, 2500.0)
        "45/45" -> listOf(1200.0, 1350.0, 1500.0, 1650.0)
        "30/60", "25/60", "25/70", "25/75" -> listOf(1300.0, 1500.0, 1700.0, 1900.0)
        else -> listOf(1400.0, 1600.0, 1800.0, 2000.0)
    }
}

/**
 * Extracts all non-accessory ceramic tile contexts from the current cart (most recent first)
 * plus any explicitly passed last-created tile.
 */
fun extractActiveTileContexts(
    cart: List<CartItem>,
    lastCreatedContext: ActiveTileContext? = null
): List<ActiveTileContext> {
    val out = ArrayList<ActiveTileContext>()
    if (lastCreatedContext != null) {
        out.add(lastCreatedContext)
    }
    cart.asReversed().forEach { item ->
        val normDim = normalizeDimensionKey(item.dimension)
        val normName = normalizeSearchText(item.name)
        val looksLikeAccessory = isPlinthe8x45(normDim) || isPlinthe8x60(normDim) ||
            isFrise10x60(normDim) || isCordonDimension(normDim) ||
            normDim in setOf("8/33", "7/60", "9/45", "10/30") ||
            normName.contains("plinthe") || normName.contains("motif") ||
            normName.contains("courdon") || normName.contains("cordon") ||
            normName.contains("baguette") || normName.contains("ciment") ||
            normName.contains("colle") || normName.contains("friza") || normName.contains("frise")
        if (!looksLikeAccessory && normDim.isNotBlank()) {
            val tone = detectCeramicToneFamily(item.name, item.colorName, item.color)
            val modelShort = extractCleanModelName(item.name, item.dimension, item.usine)
            val surface = if (item.m2Total > 0.0) item.m2Total
            else if (item.cartons > 0 && item.m2Carton > 0.0) round(item.cartons * item.m2Carton * 100.0) / 100.0
            else if (item.pieces > 0 && isTile120x60(normDim)) round(item.pieces * 0.72 * 100.0) / 100.0
            else 0.0
            if (out.none { it.id == item.id || (it.designation.equals(item.name, ignoreCase = true) && it.normDim == normDim) }) {
                out.add(
                    ActiveTileContext(
                        id = item.id,
                        designation = formatCartItemDesignation(item),
                        modelShortName = modelShort,
                        dimension = formatDimensionSlash(item.dimension).ifBlank { item.dimension },
                        normDim = normDim,
                        usine = item.usine,
                        colorName = item.colorName.ifBlank { tone.displayLabel },
                        colorHex = item.color,
                        tone = tone,
                        surfaceM2 = surface
                    )
                )
            }
        }
    }
    return out
}

/**
 * Estimates Ciment Colle 25 kg bags from total tile surface (1 bag ≈ 4.5 m²).
 */
fun estimateCimentColleBags(totalSurfaceM2: Double): Int {
    if (totalSurfaceM2 <= 0.1) return 2
    return ceil(totalSurfaceM2 / 4.5).toInt().coerceAtLeast(1)
}

/**
 * Estimates number of 60cm plinthe pieces from a floor surface in m²
 * (perimeter of an equivalent square room ≈ 4 * sqrt(m2) divided by 0.60 m + 10% cuts).
 */
fun estimatePlinthe60Pieces(surfaceM2: Double): Int {
    if (surfaceM2 <= 0.5) return 15
    val perimeterM = 4.0 * sqrt(surfaceM2) * 1.10
    return ceil(perimeterM / 0.60).toInt().coerceIn(5, 200)
}

/**
 * Estimates cartons of 8/45 plinthe (≈ 20 pcs / carton × 0.45 m = 9 ml / carton).
 */
fun estimatePlinthe45Cartons(surfaceM2: Double): Int {
    if (surfaceM2 <= 0.5) return 2
    val perimeterM = 4.0 * sqrt(surfaceM2) * 1.10
    return ceil(perimeterM / 9.0).toInt().coerceIn(1, 40)
}

private fun lookupTypicalAccessoryPrice(
    products: List<TileProduct>,
    category: AccessoryCategory,
    dimension: String = ""
): Double {
    val normDim = normalizeDimensionKey(dimension)
    val matches = products.filter { p ->
        val n = normalizeSearchText("${p.name} ${p.categorie}")
        when (category) {
            AccessoryCategory.PLINTHE ->
                (n.contains("plinthe") || normalizeDimensionKey(p.dimension) == normDim) &&
                    (normDim.isBlank() || normalizeDimensionKey(p.dimension) == normDim)
            AccessoryCategory.MOTIF ->
                (n.contains("motif") || n.contains("douche") || n.contains("cuisine")) &&
                    (normDim.isBlank() || normalizeDimensionKey(p.dimension) == normDim)
            AccessoryCategory.FRISE ->
                (n.contains("frise") || n.contains("frize") || n.contains("friza")) &&
                    (normDim.isBlank() || normalizeDimensionKey(p.dimension) == normDim)
            AccessoryCategory.COURDON -> n.contains("courdon") || n.contains("cordon")
            AccessoryCategory.BAGUETTE -> n.contains("baguette")
            AccessoryCategory.CIMENT_COLLE -> n.contains("ciment") || n.contains("colle")
            AccessoryCategory.PATE_A_JOINT -> n.contains("joint")
        }
    }
    val prices = matches.mapNotNull { p ->
        val rate = if (p.pricingUnit == "piece" && p.prixPiece > 0.0) p.prixPiece else p.prix
        rate.takeIf { it > 0.0 }
    }
    if (prices.isNotEmpty()) {
        val sorted = prices.sorted()
        return sorted[sorted.size / 2]
    }
    return when (category) {
        AccessoryCategory.PLINTHE -> when (normDim) {
            "8/45" -> 800.0
            "9/45" -> 850.0
            "10/60" -> 250.0
            "7/60", "8/60", "8/33" -> 150.0
            else -> 150.0
        }
        AccessoryCategory.MOTIF -> when (normDim) {
            "45/90" -> 600.0
            else -> 400.0
        }
        AccessoryCategory.FRISE -> 250.0
        AccessoryCategory.COURDON -> 250.0
        AccessoryCategory.BAGUETTE -> 500.0
        AccessoryCategory.CIMENT_COLLE -> 500.0
        AccessoryCategory.PATE_A_JOINT -> 700.0
    }
}

/**
 * Builds intelligent, ranked accessory recommendations tailored to the active tile context
 * (dimension, wall faience vs floor tile, color tone, and total surface m²).
 *
 * Rules:
 * - 60/60 (or 80/80, 90/90) floor tile -> #1 Plinthe 8/60 in matching color (e.g. Grise if Gris), #2 Ciment Colle 25 kg, #3 Baguette matching tone
 * - 45/45 floor tile -> #1 Plinthe 8/45 (Carton) in matching color, #2 Ciment Colle 25 kg, #3 Baguette
 * - 33/33 or 30/30 floor tile -> #1 Plinthe 8/33 in matching color, #2 Ciment Colle 25 kg
 * - 120/60 slab -> #1 Plinthe / Frise 8/60 or 10/60 matching color, #2 Ciment Colle 25 kg, #3 Baguette
 * - 30/60, 25/60, 25/70, 25/75, 45/90 wall faience ->
 *     #1 Motif Douche (same dim), #2 Motif Cuisine (same dim),
 *     #3 Courdon matching tone (Doré for Beige/Warm, Gris/Argent for Grey!),
 *     #4 Baguette matching tone (Dorée for Beige, Grise/Argent for Grey!),
 *     #5 Ciment Colle 25 kg
 * - 30/65 faïence: Pas de motif pour le 30/65 -> Courdon & Baguettes uniquement !
 */
fun buildSmartAccessoryRecommendations(
    tileContext: ActiveTileContext?,
    totalCartTileM2: Double,
    products: List<TileProduct>
): List<AccessoryRecommendation> {
    val effectiveM2 = (tileContext?.surfaceM2?.takeIf { it > 0.0 } ?: totalCartTileM2).coerceAtLeast(0.0)
    val bags = estimateCimentColleBags(if (totalCartTileM2 > 0.0) totalCartTileM2 else effectiveM2)
    val collePrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.CIMENT_COLLE)

    if (tileContext == null) {
        return listOf(
            AccessoryRecommendation(
                id = "rec_default_plinthe60",
                category = AccessoryCategory.PLINTHE,
                title = "Plinthe 8/60",
                subtitle = "Plinthe standard 60 cm • à la pièce",
                reasonBadge = "Essentiel Sol",
                suggestedDesignation = "PLINTHE 8/60",
                suggestedDimension = "8/60",
                suggestedColorLabel = "Beige",
                suggestedColorHex = "#E2D4C0",
                pricingUnit = "piece",
                suggestedQty = 20,
                suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "8/60"),
                priorityScore = 100
            ),
            AccessoryRecommendation(
                id = "rec_default_colle",
                category = AccessoryCategory.CIMENT_COLLE,
                title = "Ciment Colle 25 kg",
                subtitle = "Sac 25 kg • ~4.5 m² / sac",
                reasonBadge = "Indispensable",
                suggestedDesignation = "CIMENT COLLE 25 KG",
                suggestedDimension = "25 kg",
                suggestedColorLabel = "Gris",
                suggestedColorHex = "#64748B",
                pricingUnit = "piece",
                suggestedQty = bags,
                suggestedPrice = collePrice,
                priorityScore = 90
            ),
            AccessoryRecommendation(
                id = "rec_default_courdon",
                category = AccessoryCategory.COURDON,
                title = "Courdon 2/60 Doré",
                subtitle = "Finition murale faïence • à la pièce",
                reasonBadge = "Décoration",
                suggestedDesignation = "COURDON 2/60 DORÉ",
                suggestedDimension = "2/60",
                suggestedColorLabel = "Doré",
                suggestedColorHex = "#D4AF37",
                pricingUnit = "piece",
                suggestedQty = 10,
                suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.COURDON),
                priorityScore = 80
            ),
            AccessoryRecommendation(
                id = "rec_default_baguette",
                category = AccessoryCategory.BAGUETTE,
                title = "Baguette d'Angle",
                subtitle = "Profilé finition angle • à la pièce",
                reasonBadge = "Finition",
                suggestedDesignation = "BAGUETTE DORÉE",
                suggestedDimension = "Pièce",
                suggestedColorLabel = "Dorée",
                suggestedColorHex = "#D4AF37",
                pricingUnit = "piece",
                suggestedQty = 4,
                suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.BAGUETTE),
                priorityScore = 70
            )
        )
    }

    val dim = tileContext.normDim
    val tone = tileContext.tone
    // Accessories NEVER inherit the tile's factory or model name automatically.
    val modelTag = ""
    val recs = ArrayList<AccessoryRecommendation>()

    val isWallFaience = dim in setOf("30/60", "25/60", "25/70", "25/75", "30/65", "45/90", "30/90", "20/60", "25/50")
    val is60Floor = dim in setOf("60/60", "80/80", "90/90")
    val is120Floor = dim == "120/60" || dim == "60/120"
    val is45Floor = dim == "45/45"
    val is33Floor = dim in setOf("33/33", "30/30")

    when {
        isWallFaience -> {
            val dimLabel = tileContext.dimension.ifBlank { dim }
            val motifPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.MOTIF, dimLabel)
            val courdonDim = if (dim.endsWith("/60") || dim.endsWith("/65") || dim.endsWith("/70") || dim.endsWith("/75") || dim.endsWith("/90")) "2/60" else "2/30"
            val courdonPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.COURDON)
            val baguettePrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.BAGUETTE)

            // Pas de motif pour le 30/65 !
            if (!isTile30x65(dim)) {
                // #1 Motif Douche
                recs.add(
                    AccessoryRecommendation(
                        id = "rec_motif_douche_${tileContext.id}",
                        category = AccessoryCategory.MOTIF,
                        title = "Motif $dimLabel Douche",
                        subtitle = "Assorti au ${tileContext.dimension} (${tone.displayLabel})",
                        reasonBadge = "Recommandé Faïence $dimLabel",
                        suggestedDesignation = "MOTIF $dimLabel DOUCHE$modelTag".trim(),
                        suggestedDimension = dimLabel,
                        suggestedColorLabel = tone.plintheColorLabel,
                        suggestedColorHex = "#0284C7",
                        pricingUnit = "piece",
                        suggestedQty = 6,
                        suggestedPrice = motifPrice,
                        priorityScore = 100
                    )
                )
                // #2 Motif Cuisine
                recs.add(
                    AccessoryRecommendation(
                        id = "rec_motif_cuisine_${tileContext.id}",
                        category = AccessoryCategory.MOTIF,
                        title = "Motif $dimLabel Cuisine",
                        subtitle = "Décor cuisine assorti à votre faïence $dimLabel",
                        reasonBadge = "Recommandé Faïence $dimLabel",
                        suggestedDesignation = "MOTIF $dimLabel CUISINE$modelTag".trim(),
                        suggestedDimension = dimLabel,
                        suggestedColorLabel = tone.plintheColorLabel,
                        suggestedColorHex = "#D97706",
                        pricingUnit = "piece",
                        suggestedQty = 6,
                        suggestedPrice = motifPrice,
                        priorityScore = 95
                    )
                )
            }
            // #3 Courdon matched strictly to tile color tone (Beige -> Doré, Gris -> Gris/Argent)
            val toneReason = when (tone) {
                CeramicToneFamily.BEIGE_WARM -> "Assorti Beige → Doré"
                CeramicToneFamily.GREY_COOL -> "Assorti Gris → Gris/Argent"
                CeramicToneFamily.BLACK -> "Contraste Noir → Doré"
                CeramicToneFamily.WHITE -> "Assorti Blanc → Doré"
                else -> "Assorti ${tone.displayLabel}"
            }
            recs.add(
                AccessoryRecommendation(
                    id = "rec_courdon_${tileContext.id}",
                    category = AccessoryCategory.COURDON,
                    title = "Courdon $courdonDim ${tone.cordonColorLabel}",
                    subtitle = "Listel mural assorti à votre $dimLabel ${tone.displayLabel}",
                    reasonBadge = toneReason,
                    suggestedDesignation = "COURDON $courdonDim ${tone.cordonColorLabel.uppercase(Locale.ROOT)}",
                    suggestedDimension = courdonDim,
                    suggestedColorLabel = tone.cordonColorLabel,
                    suggestedColorHex = tone.cordonHex,
                    pricingUnit = "piece",
                    suggestedQty = 12,
                    suggestedPrice = courdonPrice,
                    priorityScore = 90
                )
            )
            // #4 Baguette matched to tone
            recs.add(
                AccessoryRecommendation(
                    id = "rec_baguette_${tileContext.id}",
                    category = AccessoryCategory.BAGUETTE,
                    title = "Baguette ${tone.baguetteColorLabel}",
                    subtitle = "Profilé d'angle assorti (${tone.displayLabel})",
                    reasonBadge = "Finition ${tone.baguetteColorLabel}",
                    suggestedDesignation = "BAGUETTE ${tone.baguetteColorLabel.uppercase(Locale.ROOT)}",
                    suggestedDimension = "Pièce",
                    suggestedColorLabel = tone.baguetteColorLabel,
                    suggestedColorHex = tone.baguetteHex,
                    pricingUnit = "piece",
                    suggestedQty = 5,
                    suggestedPrice = baguettePrice,
                    priorityScore = 82
                )
            )
            // #5 Ciment Colle 25 kg
            recs.add(
                AccessoryRecommendation(
                    id = "rec_colle_${tileContext.id}",
                    category = AccessoryCategory.CIMENT_COLLE,
                    title = "Ciment Colle 25 kg ($bags sacs)",
                    subtitle = if (effectiveM2 > 0.0) "Calculé pour ${formatM2(effectiveM2)} m² (~4.5 m²/sac)" else "Sac 25 kg pose faïence",
                    reasonBadge = "Pose $dimLabel",
                    suggestedDesignation = "CIMENT COLLE 25 KG",
                    suggestedDimension = "25 kg",
                    suggestedColorLabel = "Gris",
                    suggestedColorHex = "#64748B",
                    pricingUnit = "piece",
                    suggestedQty = bags,
                    suggestedPrice = collePrice,
                    priorityScore = 75
                )
            )
        }

        is60Floor || is120Floor -> {
            val plintheColor = tone.plintheColorLabel
            val plinthePrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "8/60")
            val estPcs = estimatePlinthe60Pieces(effectiveM2)
            // #1 Plinthe 8/60 matching color
            recs.add(
                AccessoryRecommendation(
                    id = "rec_plinthe60_${tileContext.id}",
                    category = AccessoryCategory.PLINTHE,
                    title = "Plinthe 8/60 $plintheColor",
                    subtitle = if (effectiveM2 > 0.0) "Assortie à votre ${tileContext.dimension} $plintheColor • ~$estPcs pcs" else "Assortie à votre ${tileContext.dimension} $plintheColor",
                    reasonBadge = "N°1 pour ${tileContext.dimension} $plintheColor",
                    suggestedDesignation = "PLINTHE 8/60 ${plintheColor.uppercase(Locale.ROOT)}$modelTag".trim(),
                    suggestedDimension = "8/60",
                    suggestedColorLabel = plintheColor,
                    suggestedColorHex = tone.plintheHex,
                    pricingUnit = "piece",
                    suggestedQty = estPcs,
                    suggestedPrice = plinthePrice,
                    priorityScore = 100
                )
            )
            // For 120/60 also offer Frise 10/60
            if (is120Floor) {
                recs.add(
                    AccessoryRecommendation(
                        id = "rec_frise1060_${tileContext.id}",
                        category = AccessoryCategory.PLINTHE,
                        title = "Frise / Plinthe 10/60 $plintheColor",
                        subtitle = "Format haut 10/60 assorti 120/60",
                        reasonBadge = "Spécial 120/60",
                        suggestedDesignation = "FRISE 10/60 ${plintheColor.uppercase(Locale.ROOT)}$modelTag".trim(),
                        suggestedDimension = "10/60",
                        suggestedColorLabel = plintheColor,
                        suggestedColorHex = tone.plintheHex,
                        pricingUnit = "piece",
                        suggestedQty = estPcs,
                        suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "10/60"),
                        priorityScore = 93
                    )
                )
            }
            // #2 Ciment Colle 25 kg
            val colleTitle = if (is120Floor) "Ciment Colle 25 kg Flex ($bags sacs)" else "Ciment Colle 25 kg ($bags sacs)"
            recs.add(
                AccessoryRecommendation(
                    id = "rec_colle_${tileContext.id}",
                    category = AccessoryCategory.CIMENT_COLLE,
                    title = colleTitle,
                    subtitle = if (effectiveM2 > 0.0) "Estimé pour ${formatM2(effectiveM2)} m²" else "Sac 25 kg pose sol",
                    reasonBadge = if (is120Floor) "Grand Format 120/60" else "Pose ${tileContext.dimension}",
                    suggestedDesignation = if (is120Floor) "CIMENT COLLE 25 KG FLEX" else "CIMENT COLLE 25 KG",
                    suggestedDimension = "25 kg",
                    suggestedColorLabel = "Gris",
                    suggestedColorHex = "#64748B",
                    pricingUnit = "piece",
                    suggestedQty = bags,
                    suggestedPrice = collePrice,
                    priorityScore = 88
                )
            )
            // #3 Baguette matching tone
            recs.add(
                AccessoryRecommendation(
                    id = "rec_baguette_${tileContext.id}",
                    category = AccessoryCategory.BAGUETTE,
                    title = "Baguette ${tone.baguetteColorLabel}",
                    subtitle = "Finition seuil / marche assortie (${tone.displayLabel})",
                    reasonBadge = "Assorti ${tone.displayLabel}",
                    suggestedDesignation = "BAGUETTE ${tone.baguetteColorLabel.uppercase(Locale.ROOT)}",
                    suggestedDimension = "Pièce",
                    suggestedColorLabel = tone.baguetteColorLabel,
                    suggestedColorHex = tone.baguetteHex,
                    pricingUnit = "piece",
                    suggestedQty = 4,
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.BAGUETTE),
                    priorityScore = 80
                )
            )
        }

        is45Floor -> {
            val plintheColor = tone.plintheColorLabel
            val estCartons = estimatePlinthe45Cartons(effectiveM2)
            // #1 Plinthe 8/45 (Carton) matching color
            recs.add(
                AccessoryRecommendation(
                    id = "rec_plinthe45_${tileContext.id}",
                    category = AccessoryCategory.PLINTHE,
                    title = "Plinthe 8/45 $plintheColor (Carton)",
                    subtitle = "Assortie à votre 45/45 $plintheColor • ~$estCartons carton(s)",
                    reasonBadge = "N°1 pour 45/45 $plintheColor",
                    suggestedDesignation = "PLINTHE 8/45 ${plintheColor.uppercase(Locale.ROOT)}$modelTag".trim(),
                    suggestedDimension = "8/45",
                    suggestedColorLabel = plintheColor,
                    suggestedColorHex = tone.plintheHex,
                    pricingUnit = "carton",
                    suggestedQty = estCartons,
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "8/45"),
                    priorityScore = 100
                )
            )
            recs.add(
                AccessoryRecommendation(
                    id = "rec_colle_${tileContext.id}",
                    category = AccessoryCategory.CIMENT_COLLE,
                    title = "Ciment Colle 25 kg ($bags sacs)",
                    subtitle = if (effectiveM2 > 0.0) "Estimé pour ${formatM2(effectiveM2)} m²" else "Sac 25 kg pose sol 45/45",
                    reasonBadge = "Pose 45/45",
                    suggestedDesignation = "CIMENT COLLE 25 KG",
                    suggestedDimension = "25 kg",
                    suggestedColorLabel = "Gris",
                    suggestedColorHex = "#64748B",
                    pricingUnit = "piece",
                    suggestedQty = bags,
                    suggestedPrice = collePrice,
                    priorityScore = 88
                )
            )
            recs.add(
                AccessoryRecommendation(
                    id = "rec_baguette_${tileContext.id}",
                    category = AccessoryCategory.BAGUETTE,
                    title = "Baguette ${tone.baguetteColorLabel}",
                    subtitle = "Profilé de finition assorti (${tone.displayLabel})",
                    reasonBadge = "Assorti ${tone.displayLabel}",
                    suggestedDesignation = "BAGUETTE ${tone.baguetteColorLabel.uppercase(Locale.ROOT)}",
                    suggestedDimension = "Pièce",
                    suggestedColorLabel = tone.baguetteColorLabel,
                    suggestedColorHex = tone.baguetteHex,
                    pricingUnit = "piece",
                    suggestedQty = 4,
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.BAGUETTE),
                    priorityScore = 78
                )
            )
        }

        is33Floor -> {
            val plintheColor = tone.plintheColorLabel
            recs.add(
                AccessoryRecommendation(
                    id = "rec_plinthe33_${tileContext.id}",
                    category = AccessoryCategory.PLINTHE,
                    title = "Plinthe 8/33 $plintheColor",
                    subtitle = "Assortie à votre ${tileContext.dimension} $plintheColor",
                    reasonBadge = "N°1 pour ${tileContext.dimension}",
                    suggestedDesignation = "PLINTHE 8/33 ${plintheColor.uppercase(Locale.ROOT)}$modelTag".trim(),
                    suggestedDimension = "8/33",
                    suggestedColorLabel = plintheColor,
                    suggestedColorHex = tone.plintheHex,
                    pricingUnit = "piece",
                    suggestedQty = 20,
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "8/33"),
                    priorityScore = 100
                )
            )
            recs.add(
                AccessoryRecommendation(
                    id = "rec_colle_${tileContext.id}",
                    category = AccessoryCategory.CIMENT_COLLE,
                    title = "Ciment Colle 25 kg ($bags sacs)",
                    subtitle = if (effectiveM2 > 0.0) "Estimé pour ${formatM2(effectiveM2)} m²" else "Sac 25 kg pose carrelage",
                    reasonBadge = "Pose ${tileContext.dimension}",
                    suggestedDesignation = "CIMENT COLLE 25 KG",
                    suggestedDimension = "25 kg",
                    suggestedColorLabel = "Gris",
                    suggestedColorHex = "#64748B",
                    pricingUnit = "piece",
                    suggestedQty = bags,
                    suggestedPrice = collePrice,
                    priorityScore = 88
                )
            )
        }

        else -> {
            // Other formats (e.g., 15/60, 15/75, 20/75 wood planks, etc.)
            val plintheColor = tone.plintheColorLabel
            recs.add(
                AccessoryRecommendation(
                    id = "rec_plinthe_gen_${tileContext.id}",
                    category = AccessoryCategory.PLINTHE,
                    title = "Plinthe 8/60 $plintheColor",
                    subtitle = "Assortie à votre ${tileContext.dimension} (${tone.displayLabel})",
                    reasonBadge = "Assorti ${tone.displayLabel}",
                    suggestedDesignation = "PLINTHE 8/60 ${plintheColor.uppercase(Locale.ROOT)}$modelTag".trim(),
                    suggestedDimension = "8/60",
                    suggestedColorLabel = plintheColor,
                    suggestedColorHex = tone.plintheHex,
                    pricingUnit = "piece",
                    suggestedQty = estimatePlinthe60Pieces(effectiveM2),
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.PLINTHE, "8/60"),
                    priorityScore = 95
                )
            )
            recs.add(
                AccessoryRecommendation(
                    id = "rec_colle_${tileContext.id}",
                    category = AccessoryCategory.CIMENT_COLLE,
                    title = "Ciment Colle 25 kg ($bags sacs)",
                    subtitle = if (effectiveM2 > 0.0) "Estimé pour ${formatM2(effectiveM2)} m²" else "Sac 25 kg",
                    reasonBadge = "Pose ${tileContext.dimension}",
                    suggestedDesignation = "CIMENT COLLE 25 KG",
                    suggestedDimension = "25 kg",
                    suggestedColorLabel = "Gris",
                    suggestedColorHex = "#64748B",
                    pricingUnit = "piece",
                    suggestedQty = bags,
                    suggestedPrice = collePrice,
                    priorityScore = 88
                )
            )
            recs.add(
                AccessoryRecommendation(
                    id = "rec_baguette_${tileContext.id}",
                    category = AccessoryCategory.BAGUETTE,
                    title = "Baguette ${tone.baguetteColorLabel}",
                    subtitle = "Finition assortie (${tone.displayLabel})",
                    reasonBadge = "Finition",
                    suggestedDesignation = "BAGUETTE ${tone.baguetteColorLabel.uppercase(Locale.ROOT)}",
                    suggestedDimension = "Pièce",
                    suggestedColorLabel = tone.baguetteColorLabel,
                    suggestedColorHex = tone.baguetteHex,
                    pricingUnit = "piece",
                    suggestedQty = 4,
                    suggestedPrice = lookupTypicalAccessoryPrice(products, AccessoryCategory.BAGUETTE),
                    priorityScore = 80
                )
            )
        }
    }

    return recs.sortedByDescending { it.priorityScore }
}
