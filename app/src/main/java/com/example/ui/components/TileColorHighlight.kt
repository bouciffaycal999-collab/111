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
 * Visual color styling for tile color words so sellers can scan designations with their eyes
 * (e.g. "BEIGE" jumps out in warm beige, "BLEU" in vivid blue, "NOIR" in crisp black on a bright pill).
 */
data class TileVisualColorSpec(
    val key: String,
    val label: String,
    val textColor: Color,
    val pillBackground: Color,
    val swatchColor: Color,
    val accentBorderColor: Color,
    val underline: Boolean = false
)

private val COLOR_BEIGE = TileVisualColorSpec(
    key = "beige",
    label = "Beige",
    textColor = Color(0xFFF3D5A5),
    pillBackground = Color(0xFF3E2F1A),
    swatchColor = Color(0xFFE6C89B),
    accentBorderColor = Color(0xFFD6B27C)
)

private val COLOR_BLANC = TileVisualColorSpec(
    key = "blanc",
    label = "Blanc",
    textColor = Color(0xFFFFFFFF),
    pillBackground = Color(0xFF334155),
    swatchColor = Color(0xFFFFFFFF),
    accentBorderColor = Color(0xFFE2E8F0)
)

private val COLOR_NOIR = TileVisualColorSpec(
    key = "noir",
    label = "Noir",
    textColor = Color(0xFF090D16),
    pillBackground = Color(0xFFE2E8F0),
    swatchColor = Color(0xFF111827),
    accentBorderColor = Color(0xFF94A3B8)
)

private val COLOR_BLEU = TileVisualColorSpec(
    key = "bleu",
    label = "Bleu",
    textColor = Color(0xFF38BDF8),
    pillBackground = Color(0xFF0A2E4D),
    swatchColor = Color(0xFF3B82F6),
    accentBorderColor = Color(0xFF38BDF8)
)

private val COLOR_GRIS = TileVisualColorSpec(
    key = "gris",
    label = "Gris",
    textColor = Color(0xFFCBD5E1),
    pillBackground = Color(0xFF2A3648),
    swatchColor = Color(0xFF94A3B8),
    accentBorderColor = Color(0xFF94A3B8)
)

private val COLOR_DORE = TileVisualColorSpec(
    key = "dore",
    label = "Doré",
    textColor = Color(0xFFFACC15),
    pillBackground = Color(0xFF3D2E05),
    swatchColor = Color(0xFFF5C542),
    accentBorderColor = Color(0xFFEAB308)
)

private val COLOR_ROUGE = TileVisualColorSpec(
    key = "rouge",
    label = "Rouge",
    textColor = Color(0xFFFF6B6B),
    pillBackground = Color(0xFF471219),
    swatchColor = Color(0xFFEF4444),
    accentBorderColor = Color(0xFFF87171)
)

private val COLOR_JAUNE = TileVisualColorSpec(
    key = "jaune",
    label = "Jaune",
    textColor = Color(0xFFFDE047),
    pillBackground = Color(0xFF3E3405),
    swatchColor = Color(0xFFFDE047),
    accentBorderColor = Color(0xFFFACC15)
)

private val COLOR_VERT = TileVisualColorSpec(
    key = "vert",
    label = "Vert",
    textColor = Color(0xFF4ADE80),
    pillBackground = Color(0xFF0A3821),
    swatchColor = Color(0xFF22C55E),
    accentBorderColor = Color(0xFF4ADE80)
)

private val COLOR_MARRON = TileVisualColorSpec(
    key = "marron",
    label = "Marron",
    textColor = Color(0xFFE5A46C),
    pillBackground = Color(0xFF3B200F),
    swatchColor = Color(0xFFB46A3C),
    accentBorderColor = Color(0xFFD98A4E)
)

private val COLOR_ROSE = TileVisualColorSpec(
    key = "rose",
    label = "Rose",
    textColor = Color(0xFFF472B6),
    pillBackground = Color(0xFF441330),
    swatchColor = Color(0xFFF472B6),
    accentBorderColor = Color(0xFFF472B6)
)

private val COLOR_MAUVE = TileVisualColorSpec(
    key = "mauve",
    label = "Mauve",
    textColor = Color(0xFFC084FC),
    pillBackground = Color(0xFF321452),
    swatchColor = Color(0xFFA855F7),
    accentBorderColor = Color(0xFFC084FC)
)

private val COLOR_MOUCHETE = TileVisualColorSpec(
    key = "mouchete",
    label = "Moucheté",
    textColor = Color(0xFFEAD7BE),
    pillBackground = Color(0xFF3B342D),
    swatchColor = Color(0xFFC4B39D),
    accentBorderColor = Color(0xFFD6C2A8),
    underline = true
)

private val COLOR_CREME = TileVisualColorSpec(
    key = "creme",
    label = "Crème",
    textColor = Color(0xFFFEF3C7),
    pillBackground = Color(0xFF3D331B),
    swatchColor = Color(0xFFF7E7C4),
    accentBorderColor = Color(0xFFE8D3A2)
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
 * using its real, high-contrast color so sellers can instantly spot Beige, Bleu, Noir, Blanc,
 * Doré, Rouge, Jaune, Vert, Gris, Moucheté, etc. visually at a glance.
 */
fun buildColorizedDesignation(
    designation: String,
    baseColor: Color = Color.White,
    highlightEnabled: Boolean = true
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
                    color = spec.textColor,
                    background = spec.pillBackground,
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
