// Casaceram POS
package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.model.TileProduct
import com.example.data.model.normalizeSearchText
import java.text.Normalizer
import java.util.Locale

/**
 * Full-card & inline visual color specification for ceramic tiles so sellers can scan
 * whole cards and designations with their eyes (Beige card in warm beige, Bleu card in cobalt blue,
 * Noir card in jet black, Blanc card in crisp porcelain white, Rouge in crimson, Doré in gold, etc.)
 * while preserving WCAG-grade text/price readability on both light and dark surfaces.
 */
data class TileVisualColorSpec(
    val key: String,
    val label: String,
    val textColor: Color,
    val pillBackground: Color,
    val swatchColor: Color,
    val accentBorderColor: Color,
    val cardBackground: Color,
    val cardHoverBackground: Color,
    val cardBorderColor: Color,
    val isLightCard: Boolean,
    val onLightTextColor: Color,
    val onLightPillBg: Color,
    val sortOrder: Int,
    val underline: Boolean = false
)

private val COLOR_BLANC = TileVisualColorSpec(
    key = "blanc",
    label = "Blanc",
    textColor = Color(0xFFFFFFFF),
    pillBackground = Color(0xFF334155),
    swatchColor = Color(0xFFFFFFFF),
    accentBorderColor = Color(0xFFE2E8F0),
    cardBackground = Color(0xFFF1F5F9),
    cardHoverBackground = Color(0xFFFFFFFF),
    cardBorderColor = Color(0xFFCBD5E1),
    isLightCard = true,
    onLightTextColor = Color(0xFF0F172A),
    onLightPillBg = Color(0xFFE2E8F0),
    sortOrder = 1
)

private val COLOR_CREME = TileVisualColorSpec(
    key = "creme",
    label = "Crème",
    textColor = Color(0xFFFEF3C7),
    pillBackground = Color(0xFF3D331B),
    swatchColor = Color(0xFFF7E7C4),
    accentBorderColor = Color(0xFFE8D3A2),
    cardBackground = Color(0xFFF5ECD7),
    cardHoverBackground = Color(0xFFFAF3E3),
    cardBorderColor = Color(0xFFD4BE8D),
    isLightCard = true,
    onLightTextColor = Color(0xFF3B280B),
    onLightPillBg = Color(0xFFE6D5B0),
    sortOrder = 2
)

private val COLOR_BEIGE = TileVisualColorSpec(
    key = "beige",
    label = "Beige",
    textColor = Color(0xFFF3D5A5),
    pillBackground = Color(0xFF3E2F1A),
    swatchColor = Color(0xFFE6C89B),
    accentBorderColor = Color(0xFFD6B27C),
    cardBackground = Color(0xFFE6D0AE),
    cardHoverBackground = Color(0xFFEFDEC2),
    cardBorderColor = Color(0xFFC29E6B),
    isLightCard = true,
    onLightTextColor = Color(0xFF3A2309),
    onLightPillBg = Color(0xFFD4B483),
    sortOrder = 3
)

private val COLOR_MOUCHETE = TileVisualColorSpec(
    key = "mouchete",
    label = "Moucheté",
    textColor = Color(0xFFEAD7BE),
    pillBackground = Color(0xFF3B342D),
    swatchColor = Color(0xFFC4B39D),
    accentBorderColor = Color(0xFFD6C2A8),
    cardBackground = Color(0xFFD8CEC1),
    cardHoverBackground = Color(0xFFE3DBD0),
    cardBorderColor = Color(0xFFA69884),
    isLightCard = true,
    onLightTextColor = Color(0xFF231D17),
    onLightPillBg = Color(0xFFBDB09F),
    sortOrder = 4,
    underline = true
)

private val COLOR_JAUNE = TileVisualColorSpec(
    key = "jaune",
    label = "Jaune",
    textColor = Color(0xFFFDE047),
    pillBackground = Color(0xFF3E3405),
    swatchColor = Color(0xFFFDE047),
    accentBorderColor = Color(0xFFFACC15),
    cardBackground = Color(0xFFFCE488),
    cardHoverBackground = Color(0xFFFEEDAA),
    cardBorderColor = Color(0xFFD99E08),
    isLightCard = true,
    onLightTextColor = Color(0xFF3D2702),
    onLightPillBg = Color(0xFFF3C63B),
    sortOrder = 5
)

private val COLOR_DORE = TileVisualColorSpec(
    key = "dore",
    label = "Doré",
    textColor = Color(0xFFFACC15),
    pillBackground = Color(0xFF3D2E05),
    swatchColor = Color(0xFFF5C542),
    accentBorderColor = Color(0xFFEAB308),
    cardBackground = Color(0xFFEEC968),
    cardHoverBackground = Color(0xFFF5D887),
    cardBorderColor = Color(0xFFC88A09),
    isLightCard = true,
    onLightTextColor = Color(0xFF331F02),
    onLightPillBg = Color(0xFFDCAC38),
    sortOrder = 6
)

private val COLOR_MARRON = TileVisualColorSpec(
    key = "marron",
    label = "Marron",
    textColor = Color(0xFFE5A46C),
    pillBackground = Color(0xFF3B200F),
    swatchColor = Color(0xFFB46A3C),
    accentBorderColor = Color(0xFFD98A4E),
    cardBackground = Color(0xFF4F2B16),
    cardHoverBackground = Color(0xFF61361D),
    cardBorderColor = Color(0xFFD98A4E),
    isLightCard = false,
    onLightTextColor = Color(0xFF431E09),
    onLightPillBg = Color(0xFFE3B894),
    sortOrder = 7
)

private val COLOR_GRIS = TileVisualColorSpec(
    key = "gris",
    label = "Gris",
    textColor = Color(0xFFE2E8F0),
    pillBackground = Color(0xFF273447),
    swatchColor = Color(0xFF94A3B8),
    accentBorderColor = Color(0xFF94A3B8),
    cardBackground = Color(0xFF3B4759),
    cardHoverBackground = Color(0xFF475569),
    cardBorderColor = Color(0xFF94A3B8),
    isLightCard = false,
    onLightTextColor = Color(0xFF1E293B),
    onLightPillBg = Color(0xFFCBD5E1),
    sortOrder = 8
)

private val COLOR_NOIR = TileVisualColorSpec(
    key = "noir",
    label = "Noir",
    textColor = Color(0xFF090D16),
    pillBackground = Color(0xFFE2E8F0),
    swatchColor = Color(0xFF0A0D14),
    accentBorderColor = Color(0xFF64748B),
    cardBackground = Color(0xFF06080D),
    cardHoverBackground = Color(0xFF111622),
    cardBorderColor = Color(0xFF64748B),
    isLightCard = false,
    onLightTextColor = Color(0xFF020409),
    onLightPillBg = Color(0xFFCBD5E1),
    sortOrder = 9
)

private val COLOR_BLEU = TileVisualColorSpec(
    key = "bleu",
    label = "Bleu",
    textColor = Color(0xFF7DD3FC),
    pillBackground = Color(0xFF072540),
    swatchColor = Color(0xFF2563EB),
    accentBorderColor = Color(0xFF38BDF8),
    cardBackground = Color(0xFF0E376B),
    cardHoverBackground = Color(0xFF154787),
    cardBorderColor = Color(0xFF38BDF8),
    isLightCard = false,
    onLightTextColor = Color(0xFF0C3B7A),
    onLightPillBg = Color(0xFFBAE6FD),
    sortOrder = 10
)

private val COLOR_VERT = TileVisualColorSpec(
    key = "vert",
    label = "Vert",
    textColor = Color(0xFF86EFAC),
    pillBackground = Color(0xFF072E1B),
    swatchColor = Color(0xFF22C55E),
    accentBorderColor = Color(0xFF4ADE80),
    cardBackground = Color(0xFF0F4A2D),
    cardHoverBackground = Color(0xFF155D3A),
    cardBorderColor = Color(0xFF4ADE80),
    isLightCard = false,
    onLightTextColor = Color(0xFF0A4728),
    onLightPillBg = Color(0xFFBBF7D0),
    sortOrder = 11
)

private val COLOR_ROUGE = TileVisualColorSpec(
    key = "rouge",
    label = "Rouge",
    textColor = Color(0xFFFCA5A5),
    pillBackground = Color(0xFF3F0D14),
    swatchColor = Color(0xFFEF4444),
    accentBorderColor = Color(0xFFF87171),
    cardBackground = Color(0xFF6A1420),
    cardHoverBackground = Color(0xFF811B2A),
    cardBorderColor = Color(0xFFF87171),
    isLightCard = false,
    onLightTextColor = Color(0xFF7F1D1D),
    onLightPillBg = Color(0xFFFECACA),
    sortOrder = 12
)

private val COLOR_ROSE = TileVisualColorSpec(
    key = "rose",
    label = "Rose",
    textColor = Color(0xFFF9A8D4),
    pillBackground = Color(0xFF3F0F2B),
    swatchColor = Color(0xFFF472B6),
    accentBorderColor = Color(0xFFF472B6),
    cardBackground = Color(0xFF6B1A48),
    cardHoverBackground = Color(0xFF832259),
    cardBorderColor = Color(0xFFF472B6),
    isLightCard = false,
    onLightTextColor = Color(0xFF831843),
    onLightPillBg = Color(0xFFFBCFE8),
    sortOrder = 13
)

private val COLOR_MAUVE = TileVisualColorSpec(
    key = "mauve",
    label = "Mauve",
    textColor = Color(0xFFD8B4FE),
    pillBackground = Color(0xFF2B1047),
    swatchColor = Color(0xFFA855F7),
    accentBorderColor = Color(0xFFC084FC),
    cardBackground = Color(0xFF451B6E),
    cardHoverBackground = Color(0xFF562387),
    cardBorderColor = Color(0xFFC084FC),
    isLightCard = false,
    onLightTextColor = Color(0xFF4C1D95),
    onLightPillBg = Color(0xFFE9D5FF),
    sortOrder = 14
)

private val WORD_TOKEN_REGEX = Regex("""[\p{L}\p{N}]+""")

private fun foldAccentWord(word: String): String {
    val decomposed = Normalizer.normalize(word, Normalizer.Form.NFD)
    return decomposed.replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
        .lowercase(Locale.ROOT)
}

fun resolveColorSpecForToken(rawWord: String): TileVisualColorSpec? {
    return when (foldAccentWord(rawWord)) {
        "beige", "beiges", "sable", "champagne", "sand" -> COLOR_BEIGE
        "creme", "crema", "ivoire", "ivory", "marfil", "perla" -> COLOR_CREME
        "blanc", "blanche", "blancs", "blanches", "blanco", "white", "neige", "bianco" -> COLOR_BLANC
        "noir", "noire", "noirs", "noires", "black", "negro", "nero", "ebene", "onyx" -> COLOR_NOIR
        "bleu", "bleue", "bleus", "bleues", "blue", "azul", "azur", "marine", "turquoise", "cobalt", "ciel", "ocean" -> COLOR_BLEU
        "gris", "grise", "grises", "grey", "gray", "anthracite", "argent", "silver", "plomb", "cendre" -> COLOR_GRIS
        "dore", "doree", "dores", "dorees", "gold", "golden", "or" -> COLOR_DORE
        "rouge", "rouges", "red", "rojo", "bordeaux", "grenat", "terracotta", "brique", "corail" -> COLOR_ROUGE
        "jaune", "jaunes", "yellow", "amarillo", "ocre", "moutarde" -> COLOR_JAUNE
        "vert", "verte", "verts", "vertes", "green", "verde", "emeraude", "olive", "menthe", "sapin" -> COLOR_VERT
        "marron", "marrons", "brown", "chocolat", "wenge", "bois", "chene", "noyer", "caramel", "cappuccino", "taupe", "miel", "tabac", "acajou", "moka" -> COLOR_MARRON
        "rose", "roses", "pink", "rosa", "saumon" -> COLOR_ROSE
        "mauve", "mauves", "move", "violet", "violette", "lilas", "prune" -> COLOR_MAUVE
        "mouchete", "mouchetee", "mouchetes", "mouchetees", "mouchte", "mouchti", "granite", "terrazzo", "piquete" -> COLOR_MOUCHETE
        else -> null
    }
}

/**
 * Highlights every tile color word inside a designation (e.g. "ARBERO 60 BEIGE")
 * with high-contrast styling adapted for either dark surfaces or light colored cards.
 */
fun buildColorizedDesignation(
    designation: String,
    baseColor: Color = Color.White,
    highlightEnabled: Boolean = true,
    isLightSurface: Boolean = false
): AnnotatedString {
    if (!highlightEnabled || designation.isBlank()) {
        return AnnotatedString(designation)
    }
    return buildAnnotatedString {
        append(designation)
        addStyle(SpanStyle(color = baseColor), 0, designation.length)
        WORD_TOKEN_REGEX.findAll(designation).forEach { match ->
            val spec = resolveColorSpecForToken(match.value) ?: return@forEach
            val start = match.range.first
            val end = match.range.last + 1
            addStyle(
                style = SpanStyle(
                    color = if (isLightSurface) spec.onLightTextColor else spec.textColor,
                    background = if (isLightSurface) spec.onLightPillBg else spec.pillBackground,
                    fontWeight = FontWeight.Black,
                    textDecoration = if (spec.underline) TextDecoration.Underline else null
                ),
                start = start,
                end = end
            )
        }
    }
}

/**
 * Resolves the primary visual color spec of a TileProduct (preferring color words explicitly
 * present in its designation/name, falling back to its stored `colorName`).
 */
fun resolvePrimaryTileVisualColor(
    product: TileProduct,
    designation: String = product.name
): TileVisualColorSpec? {
    for (match in WORD_TOKEN_REGEX.findAll(designation)) {
        resolveColorSpecForToken(match.value)?.let { return it }
    }
    for (match in WORD_TOKEN_REGEX.findAll(product.name)) {
        resolveColorSpecForToken(match.value)?.let { return it }
    }
    val normColor = normalizeSearchText(product.colorName)
    if (normColor.isNotBlank()) {
        for (tok in normColor.split(' ')) {
            resolveColorSpecForToken(tok)?.let { return it }
        }
    }
    return null
}

/**
 * Stable visual color sort rank so sellers can group all Blanc, Beige, Noir, Bleu, Gris, etc.
 * cards side-by-side in 1 tap.
 */
fun colorSortRank(product: TileProduct, designation: String = product.name): Int {
    return resolvePrimaryTileVisualColor(product, designation)?.sortOrder ?: 99
}
