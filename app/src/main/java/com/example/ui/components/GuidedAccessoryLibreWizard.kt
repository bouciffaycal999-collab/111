// Casaceram POS
package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AccessoryCategory
import com.example.data.model.ActiveTileContext
import com.example.data.model.BAGUETTE_TYPE_OPTIONS
import com.example.data.model.COURDON_COLOR_OPTIONS
import com.example.data.model.COURDON_MODEL_OPTIONS
import com.example.data.model.CartItem
import com.example.data.model.FRISE_ALLOWED_DIMENSIONS
import com.example.data.model.PATE_A_JOINT_COLOR_OPTIONS
import com.example.data.model.PLINTHE_ALLOWED_DIMENSIONS
import com.example.data.model.POS_COLOR_OPTIONS
import com.example.data.model.TileProduct
import com.example.data.model.baguetteColorsForType
import com.example.data.model.estimateCimentColleBags
import com.example.data.model.extractActiveTileContexts
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isPlinthe8x45
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow950
import java.util.Locale
import java.util.UUID
import kotlin.math.round

private enum class AccNumericField { QTY, PRICE }

private data class AccessoryCardOption(
    val title: String,
    val subtitle: String,
    val key: String,
    val tagKey: String
)

private val PLINTHE_DIM_OPTIONS = PLINTHE_ALLOWED_DIMENSIONS // strictly 8/60, 8/45, 9/45, 8/33
private val PLINTHE_COLOR_OPTIONS: List<Pair<String, String>> = POS_COLOR_OPTIONS.map { it.label to it.hex }

private data class MotifTypePreset(
    val label: String,
    val subtitle: String,
    val tagKey: String
)

private val MOTIF_TYPE_PRESETS = listOf(
    MotifTypePreset("Cuisine", "Crédence", "cuisine"),
    MotifTypePreset("Douche", "SDB / Mur", "douche"),
    MotifTypePreset("Mosaïque", "Décor", "mosaique"),
    MotifTypePreset("Dessin 3D", "3D / Décor", "dessin_3d"),
    MotifTypePreset("Relief", "Structuré", "relief"),
    MotifTypePreset("Autre", "Libre", "autre")
)
// Strictly NO 30/65 motif
private val MOTIF_DIM_OPTIONS = listOf("30/60", "25/60", "25/70", "25/75", "45/90")
// Strictly 10/60, 15/60, 10/30, 7/60
private val FRISE_DIM_OPTIONS = FRISE_ALLOWED_DIMENSIONS
private val FRISE_COLOR_OPTIONS: List<Pair<String, String>> = POS_COLOR_OPTIONS.map { it.label to it.hex }
private val MOTIF_COLOR_OPTIONS: List<Pair<String, String>> = POS_COLOR_OPTIONS.map { it.label to it.hex }

private data class CourdonQuickPreset(
    val title: String,
    val subtitle: String,
    val dimension: String,
    val subtype: String,
    val priceDa: String,
    val tagKey: String
)

private val COURDON_PRESETS = listOf(
    CourdonQuickPreset("2/60 Simple", "150 DA / pc", "2/60", "Simple", "150", "2_60_simple"),
    CourdonQuickPreset("2/60 Modèle", "200 DA / pc", "2/60", "Dam3a", "200", "2_60_modele"),
    CourdonQuickPreset("3/60", "250 DA / pc", "3/60", "Simple", "250", "3_60"),
    CourdonQuickPreset("4/60", "280 DA / pc", "4/60", "Simple", "280", "4_60"),
    CourdonQuickPreset("2/30", "150 DA / pc", "2/30", "Simple", "150", "2_30")
)

fun resolveAccessoryDefaultPrice(
    category: AccessoryCategory,
    dimension: String,
    subtype: String = "",
    colorLabel: String = ""
): String {
    return when (category) {
        AccessoryCategory.PLINTHE -> when (normalizeDimensionKey(dimension)) {
            "8/45", "9/45" -> "800"
            "8/33" -> "120"
            "8/60" -> "150"
            else -> "150"
        }
        AccessoryCategory.MOTIF -> when (normalizeDimensionKey(dimension)) {
            "45/90" -> "600"
            else -> "400"
        }
        AccessoryCategory.FRISE -> {
            if (colorLabel.contains("Doré", ignoreCase = true) || colorLabel.contains("Dore", ignoreCase = true)) "300" else "250"
        }
        AccessoryCategory.COURDON -> when (normalizeDimensionKey(dimension)) {
            "2/60" -> if (subtype.isNotBlank() && !subtype.equals("Simple", ignoreCase = true)) "200" else "150"
            "3/60" -> "250"
            "4/60" -> "280"
            "2/30" -> "150"
            else -> "200"
        }
        AccessoryCategory.BAGUETTE -> when (subtype) {
            "1 Coin" -> "300"
            "2 Coins" -> "350"
            else -> {
                if (colorLabel.equals("Noir", ignoreCase = true) || colorLabel.equals("Beige", ignoreCase = true)) "600"
                else "500"
            }
        }
        AccessoryCategory.CIMENT_COLLE -> "500"
        AccessoryCategory.PATE_A_JOINT -> "700"
    }
}

/**
 * Showroom-grade Guided Accessoire Libre dialog:
 * - Strict edge-to-edge inset handling (statusBarsPadding + navigationBarsPadding + imePadding)
 *   so the bottom "Ajouter au Panier" dock is 100% ALWAYS visible on screen.
 * - Spacious multi-column option cards for Type de Motif, Courdons (with direct prices), Plinthes,
 *   Baguettes, Ciment Colle 25 kg, and Pâte à Joint 5 kg.
 * - Fast inline quantity stepper (-1 / +1 / +5 / +10) plus tap-to-open compact numeric keypad.
 * - Accessories NEVER inherit tile factory (usine) or tile model name.
 */
@Composable
fun GuidedAccessoryLibreWizardDialog(
    cart: List<CartItem>,
    lastCreatedTileContext: ActiveTileContext?,
    products: List<TileProduct>,
    onDismiss: () -> Unit,
    onAddAccessoryToCart: (
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        prixPiece: Double
    ) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val activeTile = remember(cart, lastCreatedTileContext) {
        extractActiveTileContexts(cart, lastCreatedTileContext).firstOrNull()
    }
    val totalCartTileM2 = remember(cart, lastCreatedTileContext) {
        val cartM2 = cart.sumOf { item ->
            val n = normalizeSearchText(item.name)
            val isAcc = n.contains("plinthe") || n.contains("motif") || n.contains("courdon") ||
                n.contains("cordon") || n.contains("baguette") || n.contains("ciment") ||
                n.contains("colle") || n.contains("joint")
            if (isAcc) 0.0 else item.m2Total
        }
        if (cartM2 > 0.0) cartM2 else (lastCreatedTileContext?.surfaceM2 ?: 0.0)
    }

    val initialCategory = remember(activeTile) {
        val dim = activeTile?.normDim ?: ""
        when {
            dim in setOf("30/60", "30/65", "25/60", "25/70", "25/75", "45/90") -> AccessoryCategory.MOTIF
            else -> AccessoryCategory.MOTIF
        }
    }

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedDimension by remember {
        mutableStateOf(
            when (initialCategory) {
                AccessoryCategory.MOTIF -> activeTile?.dimension?.takeIf { it in MOTIF_DIM_OPTIONS } ?: "30/60"
                AccessoryCategory.FRISE -> "10/60"
                AccessoryCategory.PLINTHE -> when (activeTile?.normDim) {
                    "45/45" -> "8/45"
                    "33/33", "30/30" -> "8/33"
                    else -> "8/60"
                }
                else -> "8/60"
            }
        )
    }
    var customDimInput by remember { mutableStateOf("") }
    var selectedSubtype by remember {
        mutableStateOf(
            when (initialCategory) {
                AccessoryCategory.MOTIF -> "Douche"
                AccessoryCategory.COURDON -> "Simple"
                AccessoryCategory.BAGUETTE -> "Baguette F"
                else -> ""
            }
        )
    }
    var customMotifTypeInput by remember { mutableStateOf("") }
    var selectedColorLabel by remember {
        mutableStateOf(
            when (initialCategory) {
                AccessoryCategory.COURDON -> activeTile?.tone?.cordonColorLabel ?: "Doré"
                AccessoryCategory.BAGUETTE -> activeTile?.tone?.baguetteColorLabel ?: "Argent"
                AccessoryCategory.PATE_A_JOINT -> "Blanc"
                AccessoryCategory.CIMENT_COLLE -> ""
                else -> activeTile?.tone?.plintheColorLabel ?: "Beige"
            }
        )
    }
    var selectedColorHex by remember {
        mutableStateOf(
            when (initialCategory) {
                AccessoryCategory.COURDON -> activeTile?.tone?.cordonHex ?: "#D4AF37"
                AccessoryCategory.BAGUETTE -> activeTile?.tone?.baguetteHex ?: "#C0C8D2"
                AccessoryCategory.PATE_A_JOINT -> "#F8FAFC"
                AccessoryCategory.CIMENT_COLLE -> "#64748B"
                else -> activeTile?.tone?.plintheHex ?: "#E2D4C0"
            }
        )
    }
    var modelNameInput by remember { mutableStateOf("") }

    var qtyStr by remember {
        mutableStateOf(
            when (initialCategory) {
                AccessoryCategory.MOTIF -> "6"
                AccessoryCategory.FRISE -> "10"
                AccessoryCategory.PLINTHE -> if (selectedDimension == "8/45" || selectedDimension == "9/45") "2" else "15"
                else -> "10"
            }
        )
    }
    var priceStr by remember {
        mutableStateOf(resolveAccessoryDefaultPrice(initialCategory, selectedDimension, selectedSubtype, selectedColorLabel))
    }
    var activeNumField by remember { mutableStateOf(AccNumericField.QTY) }
    // Closed by default so all big option cards fit cleanly without crowding!
    var showNumericKeypad by remember { mutableStateOf(false) }
    var qtyPristine by remember { mutableStateOf(true) }
    var pricePristine by remember { mutableStateOf(true) }
    var addedConfirmationBanner by remember { mutableStateOf<String?>(null) }

    fun selectCategory(cat: AccessoryCategory) {
        selectedCategory = cat
        modelNameInput = ""
        customDimInput = ""
        customMotifTypeInput = ""
        val tone = activeTile?.tone
        when (cat) {
            AccessoryCategory.PLINTHE -> {
                val dim = when (activeTile?.normDim) {
                    "45/45" -> "8/45"
                    "33/33", "30/30" -> "8/33"
                    else -> "8/60"
                }
                selectedDimension = dim
                selectedSubtype = ""
                selectedColorLabel = tone?.plintheColorLabel ?: "Beige"
                selectedColorHex = tone?.plintheHex ?: "#E2D4C0"
                qtyStr = if (dim == "8/45" || dim == "9/45") "2" else "15"
                priceStr = resolveAccessoryDefaultPrice(cat, dim, "", selectedColorLabel)
            }
            AccessoryCategory.MOTIF -> {
                selectedDimension = activeTile?.dimension?.takeIf { it in MOTIF_DIM_OPTIONS } ?: "30/60"
                selectedSubtype = "Douche"
                selectedColorLabel = tone?.plintheColorLabel ?: "Beige"
                selectedColorHex = tone?.plintheHex ?: "#E2D4C0"
                qtyStr = "6"
                priceStr = resolveAccessoryDefaultPrice(cat, selectedDimension, "Douche", selectedColorLabel)
            }
            AccessoryCategory.FRISE -> {
                selectedDimension = "10/60"
                selectedSubtype = ""
                selectedColorLabel = tone?.plintheColorLabel ?: "Beige"
                selectedColorHex = tone?.plintheHex ?: "#E2D4C0"
                qtyStr = "10"
                priceStr = resolveAccessoryDefaultPrice(cat, "10/60", "", selectedColorLabel)
            }
            AccessoryCategory.COURDON -> {
                selectedDimension = "2/60"
                selectedSubtype = "Simple"
                val defaultCordon = tone?.cordonColorLabel ?: "Doré"
                selectedColorLabel = if (defaultCordon == "Argent") "Argent" else "Doré"
                selectedColorHex = if (selectedColorLabel == "Argent") "#C0C8D2" else "#D4AF37"
                qtyStr = "10"
                priceStr = resolveAccessoryDefaultPrice(cat, "2/60", "Simple", selectedColorLabel)
            }
            AccessoryCategory.BAGUETTE -> {
                selectedDimension = "Pièce"
                selectedSubtype = "Baguette F"
                val allowed = baguetteColorsForType("Baguette F")
                val preferred = tone?.baguetteColorLabel ?: "Argent"
                val match = allowed.firstOrNull { it.first.equals(preferred, ignoreCase = true) } ?: allowed.first()
                selectedColorLabel = match.first
                selectedColorHex = match.second
                qtyStr = "4"
                priceStr = resolveAccessoryDefaultPrice(cat, "Pièce", "Baguette F", match.first)
            }
            AccessoryCategory.CIMENT_COLLE -> {
                selectedDimension = "25 kg"
                selectedSubtype = ""
                selectedColorLabel = ""
                selectedColorHex = "#64748B"
                qtyStr = estimateCimentColleBags(totalCartTileM2).toString()
                priceStr = resolveAccessoryDefaultPrice(cat, "25 kg", "", "")
            }
            AccessoryCategory.PATE_A_JOINT -> {
                selectedDimension = "5 kg"
                selectedSubtype = ""
                selectedColorLabel = "Blanc"
                selectedColorHex = "#F8FAFC"
                qtyStr = "2"
                priceStr = resolveAccessoryDefaultPrice(cat, "5 kg", "", "Blanc")
            }
        }
        qtyPristine = true
        pricePristine = true
        activeNumField = AccNumericField.QTY
        showNumericKeypad = false
    }

    val effectiveDimension = remember(selectedDimension, customDimInput) {
        customDimInput.trim().ifBlank { selectedDimension }
    }
    val effectiveMotifType = remember(selectedSubtype, customMotifTypeInput) {
        if (selectedSubtype == "Autre") customMotifTypeInput.trim() else selectedSubtype
    }

    val autoPrefix = remember(selectedCategory, effectiveDimension, effectiveMotifType, selectedSubtype, selectedColorLabel) {
        when (selectedCategory) {
            AccessoryCategory.PLINTHE ->
                listOf("PLINTHE", effectiveDimension, selectedColorLabel.uppercase(Locale.ROOT))
                    .filter { it.isNotBlank() }.joinToString(" ")
            AccessoryCategory.MOTIF ->
                listOf("MOTIF", effectiveDimension, effectiveMotifType.uppercase(Locale.ROOT), selectedColorLabel.uppercase(Locale.ROOT))
                    .filter { it.isNotBlank() }.joinToString(" ")
            AccessoryCategory.FRISE ->
                listOf("FRISE", effectiveDimension, selectedColorLabel.uppercase(Locale.ROOT))
                    .filter { it.isNotBlank() }.joinToString(" ")
            AccessoryCategory.COURDON ->
                listOf(
                    "COURDON",
                    effectiveDimension,
                    selectedSubtype.uppercase(Locale.ROOT),
                    selectedColorLabel.uppercase(Locale.ROOT)
                ).filter { it.isNotBlank() }.joinToString(" ")
            AccessoryCategory.BAGUETTE -> {
                val typeLabel = when (selectedSubtype) {
                    "1 Coin" -> "BAGUETTE 1 COIN"
                    "2 Coins" -> "BAGUETTE 2 COINS"
                    else -> "BAGUETTE F"
                }
                listOf(typeLabel, selectedColorLabel.uppercase(Locale.ROOT))
                    .filter { it.isNotBlank() }.joinToString(" ")
            }
            AccessoryCategory.CIMENT_COLLE -> "CIMENT COLLE 25 KG"
            AccessoryCategory.PATE_A_JOINT ->
                listOf("PÂTE À JOINT", selectedColorLabel.uppercase(Locale.ROOT))
                    .filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    val finalDesignation = remember(autoPrefix, modelNameInput, selectedCategory) {
        val extraModel = if (selectedCategory == AccessoryCategory.CIMENT_COLLE) "" else modelNameInput.trim()
        if (extraModel.isBlank()) autoPrefix else "$autoPrefix ${extraModel.uppercase(Locale.ROOT)}"
    }

    // Plinthe 8/45 is sold by carton (20 pcs/crt); other plinthes, motifs, frises, courdons are sold by piece
    val isCartonMode = selectedCategory == AccessoryCategory.PLINTHE && isPlinthe8x45(effectiveDimension)
    val isBagCategory = selectedCategory == AccessoryCategory.CIMENT_COLLE || selectedCategory == AccessoryCategory.PATE_A_JOINT
    val qtyInt = qtyStr.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val unitPrice = priceStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val totalDa = round(qtyInt * unitPrice * 100.0) / 100.0

    val unitSuffix = when {
        isCartonMode -> "crt"
        isBagCategory -> "sac(s)"
        else -> "pcs"
    }
    val priceSuffix = when {
        isCartonMode -> "DA/crt"
        isBagCategory -> "DA/sac"
        else -> "DA/pc"
    }

    fun submitAccessory(keepOpenForAnother: Boolean) {
        if (qtyInt <= 0 || unitPrice <= 0.0) return
        val prodId = "onetime_acc_${UUID.randomUUID().toString().take(8)}"
        val resolvedCategory = when (selectedCategory) {
            AccessoryCategory.MOTIF -> "motif"
            AccessoryCategory.FRISE -> "frise"
            AccessoryCategory.PLINTHE -> "plinthe"
            else -> "accessoire"
        }
        val product = TileProduct(
            id = prodId,
            name = finalDesignation,
            usine = "",
            dimension = effectiveDimension.ifBlank { "Pièce" },
            m2Carton = 1.0,
            pcs = if (isCartonMode) 20 else 1,
            prix = unitPrice,
            prixAchat = 0.0,
            stock = 0,
            color = selectedColorHex,
            colorName = selectedColorLabel,
            finition = "",
            categorie = resolvedCategory,
            pricingUnit = if (isCartonMode) "carton" else "piece",
            prixPiece = if (isCartonMode) 0.0 else unitPrice
        )
        if (isCartonMode) {
            onAddAccessoryToCart(product, qtyInt, 0, 0.0, unitPrice, 0.0)
        } else {
            onAddAccessoryToCart(product, 0, qtyInt, 0.0, unitPrice, unitPrice)
        }
        if (keepOpenForAnother) {
            addedConfirmationBanner = "✓ $finalDesignation ($qtyInt $unitSuffix) ajouté !"
            modelNameInput = ""
            customMotifTypeInput = ""
            qtyPristine = true
            pricePristine = true
            showNumericKeypad = false
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        BackHandler {
            if (showNumericKeypad) showNumericKeypad = false else onDismiss()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .fillMaxHeight(0.92f)
                    .imePadding()
                    .testTag("guided_acc_wizard"),
                shape = RoundedCornerShape(22.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, Cyan500.copy(alpha = 0.65f)),
                shadowElevation = 12.dp
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isCompactH = maxHeight < 640.dp
                    val colorColumns = if (maxWidth >= 520.dp) 4 else 3

                    Column(modifier = Modifier.fillMaxSize()) {
                        // 1. PINNED HEADER + 6 CATEGORY TABS
                        Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = if (isCompactH) 6.dp else 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Cyan950,
                                            border = BorderStroke(1.dp, Cyan400.copy(alpha = 0.65f)),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Cyan400, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ACCESSOIRE LIBRE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Cyan400,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.7.sp
                                            )
                                            Text(
                                                text = finalDesignation,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Slate100,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("guided_acc_preview_designation")
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("guided_acc_close_btn")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                                    }
                                }

                                addedConfirmationBanner?.let { msg ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(9.dp),
                                        color = Emerald950,
                                        border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Emerald300,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // 7 Category Tabs (Row 1: Motif, Frise, Plinthe, Courdon • Row 2: Baguette, Ciment Colle, Pâte à Joint)
                                val categoryRows = listOf(
                                    listOf(
                                        AccessoryCategory.MOTIF,
                                        AccessoryCategory.FRISE,
                                        AccessoryCategory.PLINTHE,
                                        AccessoryCategory.COURDON
                                    ),
                                    listOf(
                                        AccessoryCategory.BAGUETTE,
                                        AccessoryCategory.CIMENT_COLLE,
                                        AccessoryCategory.PATE_A_JOINT
                                    )
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    categoryRows.forEach { rowCats ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowCats.forEach { cat ->
                                                val isSel = selectedCategory == cat
                                                val accent = when (cat) {
                                                    AccessoryCategory.PLINTHE -> Cyan500
                                                    AccessoryCategory.MOTIF -> Purple500
                                                    AccessoryCategory.FRISE -> Amber400
                                                    AccessoryCategory.COURDON -> BannerGold
                                                    AccessoryCategory.BAGUETTE -> Amber500
                                                    AccessoryCategory.CIMENT_COLLE -> Emerald500
                                                    AccessoryCategory.PATE_A_JOINT -> Cyan400
                                                }
                                                val activeFg = if (cat == AccessoryCategory.MOTIF || cat == AccessoryCategory.CIMENT_COLLE) OnDark else OnGold
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(40.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { selectCategory(cat) }
                                                        .testTag("guided_acc_cat_${cat.name.lowercase(Locale.ROOT)}"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSel) accent else Slate900,
                                                    border = BorderStroke(
                                                        width = if (isSel) 1.6.dp else 1.dp,
                                                        color = if (isSel) accent else Slate700
                                                    )
                                                ) {
                                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                        Text(
                                                            text = cat.shortLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (isSel) activeFg else Slate200,
                                                            fontWeight = FontWeight.Black,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Slate800, thickness = 1.dp)

                        // 2. SCROLLABLE ERGONOMIC BODY (Occupies remaining space; never pushes bottom bar off-screen!)
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (selectedCategory) {
                                AccessoryCategory.PLINTHE -> {
                                    AccessorySectionHeader(
                                        title = "FORMAT & TARIF PLINTHE",
                                        accentColor = Cyan400
                                    )
                                    val plintheOptions = remember(selectedColorLabel) {
                                        PLINTHE_DIM_OPTIONS.map { dim ->
                                            val p = resolveAccessoryDefaultPrice(AccessoryCategory.PLINTHE, dim, "", selectedColorLabel)
                                            val suffix = if (isPlinthe8x45(dim)) "DA/crt" else "DA/pc"
                                            AccessoryCardOption(
                                                title = dim,
                                                subtitle = "$p $suffix",
                                                key = dim,
                                                tagKey = "acc_dim_${normalizeSearchText(dim).replace("/", "_").replace(" ", "_")}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = plintheOptions,
                                        selectedKey = selectedDimension,
                                        columns = 2,
                                        accent = Cyan500,
                                        activeBg = Cyan950,
                                        activeText = Cyan300,
                                        onSelect = { dim ->
                                            selectedDimension = dim
                                            priceStr = resolveAccessoryDefaultPrice(selectedCategory, dim, selectedSubtype, selectedColorLabel)
                                            qtyStr = if (isPlinthe8x45(dim)) "2" else "15"
                                            qtyPristine = true
                                            pricePristine = true
                                        }
                                    )

                                    AccessorySectionHeader(
                                        title = "COULEUR PLINTHE",
                                        accentColor = Cyan400
                                    )
                                    AccessoryColorGrid(
                                        options = PLINTHE_COLOR_OPTIONS,
                                        selected = selectedColorLabel,
                                        columns = colorColumns,
                                        tagPrefix = "acc_color",
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                            if (selectedDimension == "10/60") {
                                                priceStr = resolveAccessoryDefaultPrice(selectedCategory, selectedDimension, selectedSubtype, lbl)
                                            }
                                        }
                                    )
                                }

                                AccessoryCategory.MOTIF -> {
                                    AccessorySectionHeader(
                                        title = "1. DIMENSION MOTIF (UNIVERSEL • HORS STOCK)",
                                        accentColor = Cyan400
                                    )
                                    val motifDimCards = remember {
                                        MOTIF_DIM_OPTIONS.map { dim ->
                                            val p = resolveAccessoryDefaultPrice(AccessoryCategory.MOTIF, dim)
                                            AccessoryCardOption(
                                                title = dim,
                                                subtitle = "$p DA/pc",
                                                key = dim,
                                                tagKey = "acc_dim_${normalizeSearchText(dim).replace("/", "_").replace(" ", "_")}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = motifDimCards,
                                        selectedKey = if (customDimInput.isBlank()) selectedDimension else "",
                                        columns = 3,
                                        accent = Cyan500,
                                        activeBg = Cyan950,
                                        activeText = Cyan300,
                                        onSelect = { dim ->
                                            customDimInput = ""
                                            selectedDimension = dim
                                            priceStr = resolveAccessoryDefaultPrice(selectedCategory, dim, selectedSubtype, selectedColorLabel)
                                            pricePristine = true
                                        }
                                    )
                                    ClearableOutlinedTextField(
                                        value = customDimInput,
                                        onValueChange = { customDimInput = it },
                                        label = { Text("Autre dimension (optionnel)") },
                                        placeholder = { Text("Ex: 20/50, 30/90...") },
                                        onDismissKeypad = { showNumericKeypad = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_acc_motif_custom_dim")
                                    )

                                    AccessorySectionHeader(
                                        title = "2. NOM DU MOTIF",
                                        accentColor = Purple300
                                    )
                                    ClearableOutlinedTextField(
                                        value = modelNameInput,
                                        onValueChange = { modelNameInput = it },
                                        label = { Text("Nom du modèle / motif") },
                                        placeholder = { Text("Ex: LUNA, WARDA, ACARO, FLORAL...") },
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        onDismissKeypad = { showNumericKeypad = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_acc_model_input")
                                    )

                                    AccessorySectionHeader(
                                        title = "3. TYPE DE MOTIF",
                                        accentColor = Purple300
                                    )
                                    val motifTypeCards = remember {
                                        MOTIF_TYPE_PRESETS.map { preset ->
                                            AccessoryCardOption(
                                                title = preset.label,
                                                subtitle = preset.subtitle,
                                                key = preset.label,
                                                tagKey = "acc_motif_type_${preset.tagKey}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = motifTypeCards,
                                        selectedKey = selectedSubtype.ifBlank { "Douche" },
                                        columns = 3,
                                        accent = Purple500,
                                        activeBg = Purple950,
                                        activeText = Purple300,
                                        cardMinHeightDp = 56,
                                        onSelect = { selectedSubtype = it }
                                    )
                                    if (selectedSubtype == "Autre") {
                                        ClearableOutlinedTextField(
                                            value = customMotifTypeInput,
                                            onValueChange = { customMotifTypeInput = it },
                                            label = { Text("Préciser le type de motif") },
                                            placeholder = { Text("Ex: Salon, 3D, Floral, Géométrique...") },
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                            onDismissKeypad = { showNumericKeypad = false },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("guided_acc_motif_custom_type")
                                        )
                                    }

                                    AccessorySectionHeader(
                                        title = "4. COULEUR MOTIF",
                                        accentColor = Purple300
                                    )
                                    AccessoryColorGrid(
                                        options = MOTIF_COLOR_OPTIONS,
                                        selected = selectedColorLabel,
                                        columns = colorColumns,
                                        tagPrefix = "acc_color",
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                        }
                                    )
                                }

                                AccessoryCategory.FRISE -> {
                                    AccessorySectionHeader(
                                        title = "1. FORMAT FRISE (UNIVERSEL • HORS STOCK)",
                                        accentColor = Amber400
                                    )
                                    val friseDimCards = remember(selectedColorLabel) {
                                        FRISE_DIM_OPTIONS.map { dim ->
                                            val p = resolveAccessoryDefaultPrice(AccessoryCategory.FRISE, dim, "", selectedColorLabel)
                                            AccessoryCardOption(
                                                title = dim,
                                                subtitle = "$p DA/pc",
                                                key = dim,
                                                tagKey = "acc_frise_dim_${normalizeSearchText(dim).replace("/", "_")}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = friseDimCards,
                                        selectedKey = if (customDimInput.isBlank()) selectedDimension else "",
                                        columns = 3,
                                        accent = Amber500,
                                        activeBg = Amber950,
                                        activeText = Amber300,
                                        onSelect = { dim ->
                                            customDimInput = ""
                                            selectedDimension = dim
                                            priceStr = resolveAccessoryDefaultPrice(AccessoryCategory.FRISE, dim, "", selectedColorLabel)
                                            pricePristine = true
                                        }
                                    )
                                    ClearableOutlinedTextField(
                                        value = customDimInput,
                                        onValueChange = { customDimInput = it },
                                        label = { Text("Autre dimension frise (optionnel)") },
                                        placeholder = { Text("Ex: 12/60, 5/45...") },
                                        onDismissKeypad = { showNumericKeypad = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_acc_frise_custom_dim")
                                    )

                                    AccessorySectionHeader(
                                        title = "2. NOM / MODÈLE FRISE (OPTIONNEL)",
                                        accentColor = Amber400
                                    )
                                    ClearableOutlinedTextField(
                                        value = modelNameInput,
                                        onValueChange = { modelNameInput = it },
                                        label = { Text("Nom de la frise (optionnel)") },
                                        placeholder = { Text("Ex: GRECQUE, DORÉE, MARBRE...") },
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        onDismissKeypad = { showNumericKeypad = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_acc_model_input")
                                    )

                                    AccessorySectionHeader(
                                        title = "3. COULEUR FRISE",
                                        accentColor = Amber400
                                    )
                                    AccessoryColorGrid(
                                        options = FRISE_COLOR_OPTIONS,
                                        selected = selectedColorLabel,
                                        columns = colorColumns,
                                        tagPrefix = "acc_color",
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                            priceStr = resolveAccessoryDefaultPrice(AccessoryCategory.FRISE, effectiveDimension, "", lbl)
                                            pricePristine = true
                                        }
                                    )
                                }

                                AccessoryCategory.COURDON -> {
                                    AccessorySectionHeader(
                                        title = "FORMAT & PRIX COURDON (1 CLIC)",
                                        accentColor = BannerGold
                                    )
                                    val activeCourdonKey = remember(selectedDimension, selectedSubtype) {
                                        when {
                                            selectedDimension == "2/60" && selectedSubtype.isNotBlank() && !selectedSubtype.equals("Simple", ignoreCase = true) -> "2/60|Dam3a"
                                            selectedDimension == "2/60" -> "2/60|Simple"
                                            else -> "$selectedDimension|Simple"
                                        }
                                    }
                                    val courdonCards = remember {
                                        COURDON_PRESETS.map { preset ->
                                            AccessoryCardOption(
                                                title = preset.title,
                                                subtitle = preset.subtitle,
                                                key = "${preset.dimension}|${preset.subtype}",
                                                tagKey = "acc_dim_${preset.tagKey}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = courdonCards,
                                        selectedKey = activeCourdonKey,
                                        columns = 2,
                                        accent = BannerGold,
                                        activeBg = Amber950,
                                        activeText = Amber300,
                                        cardMinHeightDp = 56,
                                        onSelect = { combined ->
                                            val parts = combined.split("|")
                                            val dim = parts.getOrNull(0).orEmpty().ifBlank { "2/60" }
                                            val sub = parts.getOrNull(1).orEmpty().ifBlank { "Simple" }
                                            selectedDimension = dim
                                            selectedSubtype = sub
                                            priceStr = resolveAccessoryDefaultPrice(AccessoryCategory.COURDON, dim, sub, selectedColorLabel)
                                            pricePristine = true
                                        }
                                    )

                                    AccessorySectionHeader(
                                        title = "MODÈLE DE COURDON",
                                        accentColor = BannerGold
                                    )
                                    val courdonModelCards = remember {
                                        COURDON_MODEL_OPTIONS.map { model ->
                                            AccessoryCardOption(
                                                title = model,
                                                subtitle = if (model == "Simple") "Standard" else "Modèle",
                                                key = model,
                                                tagKey = "acc_courdon_model_${normalizeSearchText(model).replace(" ", "_")}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = courdonModelCards,
                                        selectedKey = selectedSubtype.ifBlank { "Simple" },
                                        columns = 4,
                                        accent = BannerGold,
                                        activeBg = Amber950,
                                        activeText = Amber300,
                                        cardMinHeightDp = 50,
                                        onSelect = { model ->
                                            selectedSubtype = model
                                            priceStr = resolveAccessoryDefaultPrice(AccessoryCategory.COURDON, selectedDimension, model, selectedColorLabel)
                                            pricePristine = true
                                        }
                                    )

                                    AccessorySectionHeader(
                                        title = "COULEUR COURDON",
                                        accentColor = BannerGold
                                    )
                                    AccessoryColorGrid(
                                        options = COURDON_COLOR_OPTIONS,
                                        selected = selectedColorLabel,
                                        columns = 2,
                                        tagPrefix = "acc_color",
                                        cardHeightDp = 52,
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                        }
                                    )
                                }

                                AccessoryCategory.BAGUETTE -> {
                                    val currentBagType = selectedSubtype.ifBlank { "Baguette F" }
                                    val allowedColors = baguetteColorsForType(currentBagType)

                                    AccessorySectionHeader(
                                        title = "TYPE DE BAGUETTE",
                                        accentColor = Amber400
                                    )
                                    val bagTypeCards = remember {
                                        BAGUETTE_TYPE_OPTIONS.map { t ->
                                            val p = resolveAccessoryDefaultPrice(AccessoryCategory.BAGUETTE, "Pièce", t, "Argent")
                                            AccessoryCardOption(
                                                title = t,
                                                subtitle = "$p DA/pc",
                                                key = t,
                                                tagKey = "acc_bag_type_${normalizeSearchText(t).replace(" ", "_")}"
                                            )
                                        }
                                    }
                                    AccessoryOptionCardGrid(
                                        options = bagTypeCards,
                                        selectedKey = currentBagType,
                                        columns = 3,
                                        accent = Amber500,
                                        activeBg = Amber950,
                                        activeText = Amber300,
                                        cardMinHeightDp = 58,
                                        onSelect = { nextType ->
                                            selectedSubtype = nextType
                                            val nextAllowed = baguetteColorsForType(nextType)
                                            if (nextAllowed.none { it.first.equals(selectedColorLabel, ignoreCase = true) }) {
                                                selectedColorLabel = nextAllowed.first().first
                                                selectedColorHex = nextAllowed.first().second
                                            }
                                            priceStr = resolveAccessoryDefaultPrice(selectedCategory, selectedDimension, nextType, selectedColorLabel)
                                            pricePristine = true
                                        }
                                    )

                                    AccessorySectionHeader(
                                        title = "COULEUR BAGUETTE",
                                        accentColor = Amber400
                                    )
                                    AccessoryColorGrid(
                                        options = allowedColors,
                                        selected = selectedColorLabel,
                                        columns = if (allowedColors.size <= 2) 2 else 4,
                                        tagPrefix = "acc_color",
                                        cardHeightDp = 48,
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                            priceStr = resolveAccessoryDefaultPrice(selectedCategory, selectedDimension, selectedSubtype, lbl)
                                        }
                                    )
                                }

                                AccessoryCategory.CIMENT_COLLE -> {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Emerald950.copy(alpha = 0.6f),
                                        border = BorderStroke(1.3.dp, Emerald500.copy(alpha = 0.65f))
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "CIMENT COLLE 25 KG • PRIX MODIFIABLE",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Emerald300,
                                                fontWeight = FontWeight.Black
                                            )
                                            val surfaceHint = if (totalCartTileM2 > 0.1) {
                                                "Surface carrelage détectée : ${formatM2(totalCartTileM2)} m² → ${estimateCimentColleBags(totalCartTileM2)} sac(s) recommandés. Prix modifiable librement ci-dessous."
                                            } else {
                                                "Ajustez la quantité et le prix unitaire librement ci-dessous."
                                            }
                                            Text(
                                                text = surfaceHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Slate200
                                            )
                                        }
                                    }
                                }

                                AccessoryCategory.PATE_A_JOINT -> {
                                    AccessorySectionHeader(
                                        title = "COULEUR PÂTE À JOINT (5 KG • Prix modifiable)",
                                        accentColor = Cyan400
                                    )
                                    AccessoryColorGrid(
                                        options = PATE_A_JOINT_COLOR_OPTIONS,
                                        selected = selectedColorLabel,
                                        columns = 3,
                                        tagPrefix = "acc_color",
                                        cardHeightDp = 48,
                                        onSelect = { lbl, hex ->
                                            selectedColorLabel = lbl
                                            selectedColorHex = hex
                                        }
                                    )
                                }
                            }

                            // Optional Model Name Input for categories that don't already show it prominently above
                            if (selectedCategory != AccessoryCategory.CIMENT_COLLE &&
                                selectedCategory != AccessoryCategory.MOTIF &&
                                selectedCategory != AccessoryCategory.FRISE
                            ) {
                                ClearableOutlinedTextField(
                                    value = modelNameInput,
                                    onValueChange = { modelNameInput = it },
                                    label = { Text("Nom du modèle (optionnel)") },
                                    placeholder = { Text("Ex: LUNA, MARBRE... (laisser vide si standard)") },
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    onDismissKeypad = { showNumericKeypad = false },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("guided_acc_model_input")
                                )
                            }

                            // Quantité & Prix Unitaire Card + Fast Direct Stepper Row
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Navy900,
                                border = BorderStroke(1.dp, Slate800)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NumericDisplayField(
                                            label = "Quantité",
                                            value = qtyStr,
                                            isActive = showNumericKeypad && activeNumField == AccNumericField.QTY,
                                            onSelect = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                activeNumField = AccNumericField.QTY
                                                showNumericKeypad = true
                                            },
                                            suffix = unitSuffix,
                                            accentColor = Cyan400,
                                            compact = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "guided_acc_qty_field"
                                        )
                                        NumericDisplayField(
                                            label = "Prix Unitaire (modifiable)",
                                            value = priceStr,
                                            isActive = showNumericKeypad && activeNumField == AccNumericField.PRICE,
                                            onSelect = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                activeNumField = AccNumericField.PRICE
                                                pricePristine = true
                                                showNumericKeypad = true
                                            },
                                            suffix = priceSuffix,
                                            accentColor = Emerald400,
                                            compact = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "guided_acc_price_field"
                                        )
                                    }

                                    // Fast 1-tap Unit Price Adjuster Row (always visible so sellers know price is 100% editable!)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Prix :",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Emerald400,
                                            fontWeight = FontWeight.Black
                                        )
                                        listOf(-100 to "-100", -50 to "-50", 50 to "+50", 100 to "+100").forEach { (delta, lbl) ->
                                            val isPos = delta > 0
                                            Surface(
                                                onClick = {
                                                    val nextVal = (unitPrice.toInt() + delta).coerceAtLeast(0)
                                                    priceStr = nextVal.toString()
                                                    pricePristine = false
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isPos) Emerald950 else Slate900,
                                                border = BorderStroke(1.dp, if (isPos) Emerald500 else Slate700)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isPos) Emerald300 else Slate200,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                activeNumField = AccNumericField.PRICE
                                                pricePristine = true
                                                showNumericKeypad = true
                                            },
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("guided_acc_edit_price_btn"),
                                            shape = RoundedCornerShape(8.dp),
                                            color = Emerald500
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = "Saisir",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OnDark,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }

                                    // Fast 1-tap Quantity Stepper + Keypad Toggle (works without even opening the keypad!)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val stepDeltas = listOf(-5 to "-5", -1 to "-1", 1 to "+1", 5 to "+5", 10 to "+10")
                                        stepDeltas.forEach { (delta, lbl) ->
                                            val isPos = delta > 0
                                            Surface(
                                                onClick = {
                                                    val nextVal = (qtyInt + delta).coerceAtLeast(1)
                                                    qtyStr = nextVal.toString()
                                                    qtyPristine = false
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isPos) Cyan950 else Slate900,
                                                border = BorderStroke(1.dp, if (isPos) Cyan500.copy(alpha = 0.7f) else Slate700)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (isPos) Cyan300 else Slate200,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                showNumericKeypad = !showNumericKeypad
                                            },
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("guided_acc_toggle_keypad_btn"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (showNumericKeypad) Amber500 else Slate800,
                                            border = BorderStroke(1.dp, if (showNumericKeypad) Amber500 else Slate700)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Dialpad,
                                                    contentDescription = "Clavier numérique",
                                                    tint = if (showNumericKeypad) OnGold else Slate200,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Expandable Compact Numeric Keypad (only when tapped)
                                    AnimatedVisibility(
                                        visible = showNumericKeypad,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        val quickChips = if (activeNumField == AccNumericField.QTY) {
                                            listOf("-1" to -1.0, "+1" to 1.0, "+5" to 5.0, "+10" to 10.0)
                                        } else {
                                            listOf("-50" to -50.0, "+50" to 50.0, "+100" to 100.0, "+500" to 500.0)
                                        }
                                        NonImeNumericKeypad(
                                            onKeyPress = { key ->
                                                if (activeNumField == AccNumericField.QTY) {
                                                    val (next, p) = applyKeypadInput(qtyStr, key, allowDecimal = false, isPristine = qtyPristine)
                                                    qtyStr = next
                                                    qtyPristine = p
                                                } else {
                                                    val (next, p) = applyKeypadInput(priceStr, key, allowDecimal = false, isPristine = pricePristine)
                                                    priceStr = next
                                                    pricePristine = p
                                                }
                                            },
                                            onValidate = { showNumericKeypad = false },
                                            validateLabel = "OK",
                                            allowDecimal = false,
                                            quickChips = quickChips,
                                            onQuickDelta = { delta ->
                                                if (activeNumField == AccNumericField.QTY) {
                                                    qtyStr = applyKeypadQuickDelta(qtyStr, delta, allowDecimal = false)
                                                    qtyPristine = false
                                                } else {
                                                    priceStr = applyKeypadQuickDelta(priceStr, delta, allowDecimal = false)
                                                    pricePristine = false
                                                }
                                            },
                                            accentColor = if (activeNumField == AccNumericField.QTY) Cyan500 else Emerald500,
                                            compact = true,
                                            ultraCompact = isCompactH
                                        )
                                    }
                                }
                            }
                        }

                        // 3. ALWAYS-PINNED BOTTOM DOCK (Live Total + "+ Autre" + "Ajouter au Panier")
                        Surface(
                            color = Navy950,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Slate800),
                            shadowElevation = 10.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = Yellow950,
                                    border = BorderStroke(1.1.dp, BannerGold.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$qtyInt $unitSuffix × ${formatDa(unitPrice)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Yellow300,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatDa(totalDa),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = BannerGold,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { submitAccessory(keepOpenForAnother = true) },
                                        enabled = qtyInt > 0 && unitPrice > 0.0,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(50.dp)
                                            .testTag("guided_acc_add_more_btn"),
                                        shape = RoundedCornerShape(13.dp),
                                        border = BorderStroke(1.4.dp, Cyan400),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Cyan950,
                                            contentColor = Cyan300
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Autre", fontWeight = FontWeight.Black, maxLines = 1)
                                    }

                                    Button(
                                        onClick = { submitAccessory(keepOpenForAnother = false) },
                                        enabled = qtyInt > 0 && unitPrice > 0.0,
                                        modifier = Modifier
                                            .weight(1.7f)
                                            .height(50.dp)
                                            .testTag("guided_acc_add_btn"),
                                        shape = RoundedCornerShape(13.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Emerald500,
                                            contentColor = OnDark
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(19.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ajouter au Panier", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessorySectionHeader(
    title: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun AccessoryOptionCardGrid(
    options: List<AccessoryCardOption>,
    selectedKey: String,
    columns: Int,
    accent: Color,
    activeBg: Color,
    activeText: Color,
    cardMinHeightDp: Int = 56,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { opt ->
                    val isSel = opt.key.equals(selectedKey, ignoreCase = true)
                    Surface(
                        onClick = { onSelect(opt.key) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = cardMinHeightDp.dp)
                            .testTag(opt.tagKey),
                        shape = RoundedCornerShape(13.dp),
                        color = if (isSel) activeBg else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) accent else Slate700
                        ),
                        shadowElevation = if (isSel) 4.dp else 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isSel) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = opt.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSel) OnDark else Slate100,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (opt.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = opt.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSel) activeText else Slate400,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AccessoryColorGrid(
    options: List<Pair<String, String>>,
    selected: String,
    columns: Int,
    tagPrefix: String,
    cardHeightDp: Int = 46,
    onSelect: (String, String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        options.chunked(columns).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowColors.forEach { (lbl, hex) ->
                    val isSel = lbl.equals(selected, ignoreCase = true)
                    val dotColor = remember(hex) {
                        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Slate400)
                    }
                    Surface(
                        onClick = { onSelect(lbl, hex) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = cardHeightDp.dp)
                            .testTag("${tagPrefix}_${normalizeSearchText(lbl).replace(" ", "_")}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) Cyan950 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) Cyan400 else Slate700
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSel) Cyan300 else Slate100,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(columns - rowColors.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
