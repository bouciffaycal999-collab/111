// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ColorFilterOption
import com.example.data.model.FACTORY_TOKENS_ORDER
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.POS_COLOR_OPTIONS
import com.example.data.model.POS_DIMENSIONS_ORDER
import com.example.data.model.POS_FINITION_OPTIONS
import com.example.data.model.TileProduct
import com.example.data.model.dimensionsForFactoryToken
import com.example.data.model.factoryDimRuleKey
import com.example.data.model.formatDa
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatFinitionChipLabel
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isPlintheCartonDimension
import com.example.data.model.isTile120x60
import com.example.data.model.isTile45x45
import com.example.data.model.isTile60x60
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.data.model.resolveDefaultColisage
import com.example.data.model.resolveDefaultPricingUnitForDimension
import com.example.data.model.resolveEffectiveUnitsPerPalette
import com.example.data.model.resolveRememberedPackaging
import com.example.data.model.splitFinitions
import com.example.data.model.toggleFinitionSelection
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.TileSwatchImage
import com.example.ui.components.parseCeramicColor
import com.example.ui.components.saveProductPhotoFromUri
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import com.example.util.CatalogSpreadsheetEngine
import com.example.util.DailyClosingReportEngine
import com.example.util.SpreadsheetImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class StockAdjustOp { ADD, SUBTRACT, SET }

private val PLINTHE_DIMS_STRICT = listOf("8/60", "8/45", "9/45", "8/33")
private val MOTIF_KIND_OPTIONS = listOf("Cuisine", "Douche", "Mosaïque", "Dessin 3D", "Relief")
private val STRICT_PIECE_DIMS = setOf("120/60", "80/80", "90/90", "8/60", "8/33", "10/60", "10/30", "7/60")

/**
 * Phone-first POS Stock & Palette Reception / Recalcul Dialog.
 * Supports: + Ajouter, - Retirer, = Fixer (Recalcul réel), plus 1-tap Palette reception.
 */
@Composable
fun DepotStockAdjustDialog(
    product: TileProduct,
    onDismiss: () -> Unit,
    onApplyStock: (newStock: Int, updatedUnitsPerPalette: Int) -> Unit
) {
    BackHandler { onDismiss() }
    val isPiece = product.isSoldByPiece
    val unitLabel = if (isPiece) "pièces" else "cartons"
    val unitShort = if (isPiece) "pc" else "crt"
    val defaultPal = remember(product) { resolveEffectiveUnitsPerPalette(product) }

    var op by remember { mutableStateOf(StockAdjustOp.ADD) }
    var directQtyStr by remember { mutableStateOf("") }
    var palettesStr by remember { mutableStateOf("") }
    var unitsPerPalStr by remember { mutableStateOf(if (defaultPal > 0) defaultPal.toString() else "") }

    val unitsPerPal = unitsPerPalStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
    val palettesVal = palettesStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val fromPalettesQty = (palettesVal * unitsPerPal).roundToInt()
    val directQty = directQtyStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
    val totalInputQty = fromPalettesQty + directQty

    val previewNewStock = when (op) {
        StockAdjustOp.ADD -> (product.stock + totalInputQty).coerceAtLeast(0)
        StockAdjustOp.SUBTRACT -> (product.stock - totalInputQty).coerceAtLeast(0)
        StockAdjustOp.SET -> if (directQtyStr.isBlank() && palettesStr.isBlank()) product.stock else totalInputQty
    }
    val hasValidChange = totalInputQty > 0 || (op == StockAdjustOp.SET && (directQtyStr.isNotBlank() || palettesStr.isNotBlank()))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(12.dp)
                    .imePadding()
                    .testTag("depot_stock_adjust_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, Cyan500.copy(alpha = 0.7f)),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ajuster Stock / Palettes",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDark,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = formatProductDesignation(product),
                                style = MaterialTheme.typography.bodySmall,
                                color = Cyan300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                        }
                    }

                    // Live Stock Preview Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Navy950,
                        border = BorderStroke(1.2.dp, Emerald500.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("STOCK ACTUEL", style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${product.stock} $unitShort",
                                    style = PosNumericTextStyle.copy(fontSize = 18.sp),
                                    color = Slate200
                                )
                            }
                            Text("→", style = MaterialTheme.typography.titleLarge, color = Amber400, fontWeight = FontWeight.Black)
                            Column(horizontalAlignment = Alignment.End) {
                                Text("NOUVEAU STOCK", style = MaterialTheme.typography.labelSmall, color = Emerald300, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$previewNewStock $unitShort",
                                    style = PosNumericTextStyle.copy(fontSize = 20.sp),
                                    color = Emerald400,
                                    modifier = Modifier.testTag("depot_stock_preview_val")
                                )
                                if (!isPiece && !isPlintheCartonDimension(product.dimension) && product.m2Carton > 0.0) {
                                    Text(
                                        text = "${formatM2(previewNewStock * product.m2Carton)} m²",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Cyan300
                                    )
                                }
                            }
                        }
                    }

                    // Operation Tabs (+ Ajouter / - Retirer / = Fixer)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(StockAdjustOp.ADD, "+ Ajouter", Emerald500),
                            Triple(StockAdjustOp.SUBTRACT, "− Retirer", Rose500),
                            Triple(StockAdjustOp.SET, "= Fixer", Cyan500)
                        ).forEach { (mode, lbl, accent) ->
                            val isSel = op == mode
                            Surface(
                                onClick = { op = mode },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) accent else Slate900,
                                border = BorderStroke(1.2.dp, if (isSel) accent else Slate700),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("depot_stock_op_${mode.name.lowercase(Locale.ROOT)}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSel) (if (mode == StockAdjustOp.SET) OnGold else OnDark) else Slate200,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    // Palette Calculator Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Slate900,
                        border = BorderStroke(1.dp, Amber500.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Amber400, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "RÉCEPTION PAR PALETTE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Amber300,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 2, 3, 5).forEach { palNum ->
                                    val isSel = palettesStr == palNum.toString()
                                    Surface(
                                        onClick = { palettesStr = palNum.toString() },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) Amber500 else Slate850,
                                        border = BorderStroke(1.dp, if (isSel) Amber400 else Slate700),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("depot_pal_quick_$palNum")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$palNum Pal",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSel) OnGold else Slate100,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClearableOutlinedTextField(
                                    value = palettesStr,
                                    onValueChange = { palettesStr = it },
                                    label = { Text("Nb Palettes") },
                                    placeholder = { Text("Ex: 1") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("depot_pal_count_input")
                                )
                                ClearableOutlinedTextField(
                                    value = unitsPerPalStr,
                                    onValueChange = { unitsPerPalStr = it },
                                    label = { Text("$unitShort / Pal") },
                                    placeholder = { Text(if (isPiece) "Ex: 70" else "Ex: 36") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("depot_units_per_pal_input")
                                )
                            }

                            if (fromPalettesQty > 0) {
                                Text(
                                    text = "= $fromPalettesQty $unitLabel depuis palette(s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Amber300,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Direct Quantity Input + Fast Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClearableOutlinedTextField(
                            value = directQtyStr,
                            onValueChange = { directQtyStr = it },
                            label = { Text("Quantité directe ($unitLabel)") },
                            placeholder = { Text("Ex: 10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("depot_direct_qty_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 5, 10, 20, 50).forEach { q ->
                                Surface(
                                    onClick = {
                                        val next = (directQtyStr.toIntOrNull() ?: 0) + q
                                        directQtyStr = next.toString()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Slate900,
                                    border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .testTag("depot_quick_add_$q")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+$q",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Cyan300,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Footer Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Slate700),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Annuler", color = Slate400, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onApplyStock(previewNewStock, unitsPerPal) },
                            enabled = hasValidChange,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(48.dp)
                                .testTag("depot_stock_confirm_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Valider ($previewNewStock $unitShort)", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean, Phone-First Article Creation / Edit Dialog:
 * - Zero artificial factories or finitions (learns & suggests ONLY what the user adds!)
 * - Supports standard + custom dimensions (any new dimension immediately appears in filters)
 * - Auto-remembers per-(Usine, Dimension) colisage (with 60/60 ALWAYS = 1.44 m²/crt)
 * - Dedicated Plinthe creation toggle ONLY for 45/45 and 60/60 models
 */
@Composable
fun ProductFicheDialog(
    initialProduct: TileProduct?,
    existingProducts: List<TileProduct>,
    factoryDimPackaging: Map<String, FactoryDimPackaging>,
    canViewPrixAchat: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        product: TileProduct,
        autoCreatePlinthe: Boolean,
        plinthePrice: Double,
        matchingPlintheDim: String,
        checkedMotifKinds: List<String>
    ) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = initialProduct != null

    val existingUsines = remember(existingProducts) {
        (FACTORY_TOKENS_ORDER + existingProducts.map { it.usine.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
    }
    val existingFinitions = remember(existingProducts) {
        (POS_FINITION_OPTIONS + existingProducts.flatMap { splitFinitions(it.finition) })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
    }
    val allColorOptions = remember(existingProducts) {
        val base = POS_COLOR_OPTIONS
        val baseKeys = base.map { normalizeSearchText(it.label) }.toSet()
        val custom = existingProducts
            .mapNotNull { p ->
                val lbl = p.colorName.trim()
                if (lbl.isNotBlank() && normalizeSearchText(lbl) !in baseKeys) {
                    ColorFilterOption(lbl, p.color.ifBlank { "#94A3B8" })
                } else null
            }
            .distinctBy { normalizeSearchText(it.label) }
        base + custom
    }
    val allDimOptions = remember(existingProducts) {
        val base = POS_DIMENSIONS_ORDER
        val custom = existingProducts.map { it.dimension.trim() }
            .filter { it.isNotBlank() && base.none { b -> normalizeDimensionKey(b) == normalizeDimensionKey(it) } }
            .distinctBy { normalizeDimensionKey(it) }
            .sorted()
        base + custom
    }

    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var selectedDim by remember { mutableStateOf(initialProduct?.dimension?.ifBlank { "60/60" } ?: "60/60") }
    var customDimInput by remember {
        mutableStateOf(
            if (initialProduct != null && allDimOptions.none { normalizeDimensionKey(it) == normalizeDimensionKey(initialProduct.dimension) }) {
                initialProduct.dimension
            } else ""
        )
    }
    var usine by remember { mutableStateOf(initialProduct?.usine ?: "") }
    var selectedFinitions by remember { mutableStateOf(initialProduct?.finition ?: "") }
    var newFinitionInput by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(initialProduct?.color ?: "#DFCBB0") }
    var colorName by remember { mutableStateOf(initialProduct?.colorName ?: "Beige") }
    var customColorInput by remember { mutableStateOf("") }
    var imagePath by remember { mutableStateOf(initialProduct?.image ?: "") }

    // 2-Tone (Duo-Tone) configuration — dynamically follows the article's color (never hardcoded Beige)
    var hasDuoTone by remember { mutableStateOf(initialProduct?.hasDuoTone ?: false) }
    val initDuoDefaults = remember(initialProduct?.id) {
        com.example.data.model.resolveDuoToneDefaultsForColor(
            colorName = initialProduct?.colorName ?: "Beige",
            productName = initialProduct?.name ?: "",
            fallbackHex = initialProduct?.color ?: "#DFCBB0"
        )
    }
    var userEditedTones by remember { mutableStateOf(initialProduct?.tone1Name?.isNotBlank() == true) }
    var tone1Name by remember { mutableStateOf(initialProduct?.tone1Name?.ifBlank { initDuoDefaults.tone1Name } ?: initDuoDefaults.tone1Name) }
    var tone1Hex by remember { mutableStateOf(initialProduct?.tone1Hex?.ifBlank { initDuoDefaults.tone1Hex } ?: initDuoDefaults.tone1Hex) }
    var tone2Name by remember { mutableStateOf(initialProduct?.tone2Name?.ifBlank { initDuoDefaults.tone2Name } ?: initDuoDefaults.tone2Name) }
    var tone2Hex by remember { mutableStateOf(initialProduct?.tone2Hex?.ifBlank { initDuoDefaults.tone2Hex } ?: initDuoDefaults.tone2Hex) }

    LaunchedEffect(colorName, name, colorHex) {
        if (!userEditedTones) {
            val d = com.example.data.model.resolveDuoToneDefaultsForColor(
                colorName = colorName,
                productName = name,
                fallbackHex = colorHex
            )
            tone1Name = d.tone1Name
            tone1Hex = d.tone1Hex
            tone2Name = d.tone2Name
            tone2Hex = d.tone2Hex
        }
    }

    // Motifs checkboxes — strictly ONLY for 45/90, 30/60, 25/60, 25/70, 30/90, 25/75 (NEVER DDS or 120/60!)
    var checkedMotifs by remember { mutableStateOf<Set<String>>(emptySet()) }

    val effectiveDim = remember(selectedDim, customDimInput) {
        formatDimensionSlash(customDimInput.trim().ifBlank { selectedDim })
    }
    val normEffectiveDim = remember(effectiveDim) { normalizeDimensionKey(effectiveDim) }
    val is60 = isTile60x60(effectiveDim)
    val is45 = isTile45x45(effectiveDim)
    val isStrictPieceDim = normEffectiveDim in STRICT_PIECE_DIMS
    val isPlintheDim = normEffectiveDim in PLINTHE_DIMS_STRICT
    // Plinthe dédiée ONLY for 60/60 (8/60) and 45/45 (8/45 or 9/45)
    val isPlintheEligible = !isEditing && !isPlintheDim && (is60 || is45)
    val isMotifEligible = !isEditing && com.example.data.model.isMotifEligibleDimension(effectiveDim)

    var pricingUnit by remember {
        mutableStateOf(
            initialProduct?.pricingUnit ?: resolveDefaultPricingUnitForDimension(effectiveDim)
        )
    }
    var m2CartonStr by remember {
        mutableStateOf(
            initialProduct?.m2Carton?.takeIf { it > 0.0 }?.let { formatM2(it) }
                ?: "1.44"
        )
    }
    var pcsStr by remember {
        mutableStateOf((initialProduct?.pcs?.takeIf { it > 0 } ?: 4).toString())
    }
    var unitsPerPalStr by remember {
        mutableStateOf(
            initialProduct?.unitsPerPalette?.takeIf { it > 0 }?.toString()
                ?: resolveEffectiveUnitsPerPalette(
                    TileProduct(
                        id = "",
                        name = "",
                        usine = usine,
                        dimension = effectiveDim,
                        m2Carton = 1.44,
                        pcs = 4,
                        prix = 0.0,
                        prixAchat = 0.0,
                        stock = 0,
                        pricingUnit = pricingUnit
                    )
                ).takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var prixStr by remember {
        mutableStateOf(
            initialProduct?.let {
                val p = if (it.isSoldByPiece && it.prixPiece > 0.0) it.prixPiece else it.prix
                if (p > 0.0) {
                    if (p % 1.0 == 0.0) p.toInt().toString() else p.toString()
                } else ""
            } ?: ""
        )
    }
    var prixPieceStr by remember {
        mutableStateOf(
            initialProduct?.prixPiece?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var prixAchatStr by remember {
        mutableStateOf(
            initialProduct?.prixAchat?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var stockStr by remember { mutableStateOf((initialProduct?.stock ?: 0).toString()) }

    var autoCreatePlinthe by remember { mutableStateOf(false) }
    var selectedPlintheDim by remember {
        mutableStateOf(
            when {
                is60 -> "8/60"
                is45 -> "8/45"
                normEffectiveDim == "33/33" -> "8/33"
                else -> "8/60"
            }
        )
    }
    var plinthePriceStr by remember { mutableStateOf(if (isPlintheCartonDimension(selectedPlintheDim)) "800" else "150") }
    var memorizedRuleHint by remember { mutableStateOf<String?>(null) }
    val isPlintheCartonDim = isPlintheCartonDimension(effectiveDim)

    LaunchedEffect(effectiveDim, usine, isEditing) {
        if (is60) {
            m2CartonStr = "1.44"
        }
        if (isPlintheCartonDim) {
            pricingUnit = "carton"
            m2CartonStr = "1.0"
        } else if (isStrictPieceDim) {
            pricingUnit = "piece"
        }
        if (normEffectiveDim == "30/65" && checkedMotifs.isNotEmpty()) {
            checkedMotifs = emptySet()
        }
        if (!isEditing) {
            val nextPlintheDim = when {
                is60 -> "8/60"
                is45 -> "8/45"
                normEffectiveDim == "33/33" -> "8/33"
                else -> selectedPlintheDim
            }
            if (nextPlintheDim != selectedPlintheDim) {
                selectedPlintheDim = nextPlintheDim
                plinthePriceStr = if (isPlintheCartonDimension(nextPlintheDim)) "800" else "150"
            }
            val defaultUnit = when {
                isPlintheCartonDim -> "carton"
                isStrictPieceDim -> "piece"
                else -> resolveDefaultPricingUnitForDimension(effectiveDim)
            }
            pricingUnit = defaultUnit
            val resolved = resolveRememberedPackaging(
                dimension = effectiveDim,
                usine = usine,
                name = name,
                pricingUnit = defaultUnit,
                existingProducts = existingProducts,
                savedRules = factoryDimPackaging
            )
            if (isPlintheCartonDim) {
                m2CartonStr = "1.0"
                pcsStr = "20"
                if (prixStr.isBlank()) prixStr = "800"
                memorizedRuleHint = "Plinthe $effectiveDim : vendue par carton (20 pcs/crt • défaut 800 DA)"
            } else if (is60) {
                m2CartonStr = "1.44"
                memorizedRuleHint = "60/60 : toujours 1.44 m²/crt"
            } else if (!isStrictPieceDim) {
                m2CartonStr = formatM2(resolved.m2Carton)
                val key = factoryDimRuleKey(usine, effectiveDim)
                val hasSaved = usine.isNotBlank() && (
                    factoryDimPackaging.containsKey(key) ||
                        existingProducts.any {
                            normalizeSearchText(it.usine) == normalizeSearchText(usine) &&
                                normalizeDimensionKey(it.dimension) == normalizeDimensionKey(effectiveDim)
                        }
                    )
                memorizedRuleHint = when {
                    hasSaved -> "Colisage mémorisé pour ${usine.trim()} $effectiveDim (${formatM2(resolved.m2Carton)} m²/crt)"
                    normEffectiveDim == "45/90" -> "45/90 : 3 pcs = 1.21 m²/crt (vendable par carton/m² OU à la pièce)"
                    usine.isNotBlank() -> "Colisage ${usine.trim()} $effectiveDim : ${formatM2(resolved.m2Carton)} m²/crt"
                    else -> null
                }
            } else {
                memorizedRuleHint = "$effectiveDim : vendu uniquement à la pièce"
            }
            if (!isPlintheCartonDim && resolved.pcsPerCarton > 0) pcsStr = resolved.pcsPerCarton.toString()
            unitsPerPalStr = if (resolved.unitsPerPalette > 0) resolved.unitsPerPalette.toString() else ""
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { saveProductPhotoFromUri(context, uri) }
                if (!saved.isNullOrBlank()) imagePath = saved
            }
        }
    }

    val allFinitionChips = remember(existingFinitions, selectedFinitions) {
        (existingFinitions + splitFinitions(selectedFinitions))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
    }

    val isPieceSale = !isPlintheCartonDim && (isStrictPieceDim || pricingUnit == "piece")
    val canSubmit = name.trim().isNotBlank() && effectiveDim.isNotBlank()

    fun handleSave() {
        if (!canSubmit) return
        val cleanName = name.trim()
        val cleanUsine = if (isPlintheDim) "" else usine.trim()
        val cleanFinitions = if (isPlintheDim) "" else selectedFinitions.trim()
        val parsedM2 = when {
            isPlintheCartonDim -> 1.0
            is60 -> 1.44
            else -> m2CartonStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.44
        }
        val parsedPcs = pcsStr.trim().toIntOrNull()?.coerceAtLeast(1) ?: if (isPlintheCartonDim) 20 else 1
        val parsedPal = unitsPerPalStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val parsedPrix = prixStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val parsedPrixPiece = prixPieceStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0)
            ?: if (isPieceSale) parsedPrix else 0.0
        val parsedPrixAchat = prixAchatStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val parsedStock = stockStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val resolvedCategory = when {
            isPlintheDim || isPlinthe8x60(effectiveDim) || isPlintheCartonDimension(effectiveDim) -> "plinthe"
            effectiveDim in setOf("30/60", "30/65", "25/60", "25/70", "25/75", "45/90") -> "faience"
            else -> initialProduct?.categorie ?: "sol"
        }
        val finalUnit = when {
            isPlintheCartonDim -> "carton"
            isPieceSale -> "piece"
            else -> "carton"
        }

        val formattedDesignation = com.example.data.model.formatRawDesignation(
            name = cleanName,
            usine = cleanUsine,
            dimension = effectiveDim,
            finition = cleanFinitions,
            choix = initialProduct?.choix ?: "1er Choix",
            colorName = colorName.trim()
        ).ifBlank { cleanName }

        val finalProduct = TileProduct(
            id = initialProduct?.id ?: "p_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            name = formattedDesignation,
            usine = cleanUsine,
            dimension = effectiveDim,
            m2Carton = if (isPieceSale || isPlintheCartonDim) 1.0 else parsedM2,
            pcs = parsedPcs,
            prix = parsedPrix,
            prixAchat = if (canViewPrixAchat) parsedPrixAchat else (initialProduct?.prixAchat ?: 0.0),
            stock = parsedStock,
            color = colorHex,
            colorName = colorName.trim().ifBlank { "Standard" },
            image = imagePath,
            finition = cleanFinitions,
            choix = initialProduct?.choix ?: "1er Choix",
            categorie = resolvedCategory,
            description = initialProduct?.description ?: "",
            pricingUnit = finalUnit,
            prixPiece = if (isPlintheCartonDim) 0.0 else if (isPieceSale) parsedPrix else parsedPrixPiece,
            unitsPerPalette = parsedPal,
            hasDuoTone = hasDuoTone,
            tone1Name = if (hasDuoTone) tone1Name.trim() else "",
            tone1Hex = if (hasDuoTone) tone1Hex else "",
            tone2Name = if (hasDuoTone) tone2Name.trim() else "",
            tone2Hex = if (hasDuoTone) tone2Hex else ""
        )
        val plinthePx = plinthePriceStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onSave(
            finalProduct,
            isPlintheEligible && autoCreatePlinthe,
            plinthePx,
            if (isPlintheEligible && autoCreatePlinthe) selectedPlintheDim else "",
            if (isMotifEligible) checkedMotifs.toList() else emptyList()
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .fillMaxHeight(0.93f)
                    .padding(10.dp)
                    .imePadding()
                    .testTag("product_fiche_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, Amber500.copy(alpha = 0.7f)),
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Pinned Header
                    Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isEditing) "Modifier Article" else "Nouvel Article",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDark,
                                fontWeight = FontWeight.Black
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                            }
                        }
                    }
                    HorizontalDivider(color = Slate800)

                    // Scrollable Form
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Photo + Name Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Slate900,
                                border = BorderStroke(1.2.dp, Cyan500.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("fiche_pick_photo_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (imagePath.isNotBlank()) {
                                        TileSwatchImage(
                                            imageUrl = imagePath,
                                            colorHex = colorHex,
                                            contentDescription = "Photo article",
                                            modifier = Modifier.fillMaxSize(),
                                            cornerRadius = 11.dp
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Default.AddAPhoto, contentDescription = "Ajouter photo", tint = Cyan400, modifier = Modifier.size(22.dp))
                                            Text("Photo", style = MaterialTheme.typography.labelSmall, color = Cyan300)
                                        }
                                    }
                                }
                            }

                            ClearableOutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Nom du modèle *") },
                                placeholder = { Text("Ex: LUNA, MARBRE, ARBERO...") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_name_input")
                            )
                        }

                        // Usine (All 18 factory tokens + user custom factories)
                        FicheSectionLabel("USINE (JETONS PRÉDÉFINIS)", Amber400)
                        ClearableOutlinedTextField(
                            value = usine,
                            onValueChange = { usine = it },
                            label = { Text("Nom de l'usine") },
                            placeholder = { Text("Choisissez un jeton ci-dessous ou tapez...") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fiche_usine_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingUsines.forEach { u ->
                                val isSel = normalizeSearchText(usine) == normalizeSearchText(u)
                                Surface(
                                    onClick = {
                                        usine = u
                                        val factoryDims = dimensionsForFactoryToken(u)
                                        if (factoryDims.isNotEmpty() && factoryDims.none { normalizeDimensionKey(it) == normalizeDimensionKey(selectedDim) } && !isEditing) {
                                            customDimInput = ""
                                            selectedDim = factoryDims.first()
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSel) Amber500 else Slate900,
                                    border = BorderStroke(if (isSel) 1.6.dp else 1.dp, if (isSel) Amber300 else Slate700),
                                    modifier = Modifier.height(36.dp).testTag("fiche_usine_chip_${normalizeSearchText(u)}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = u,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) OnGold else Slate200,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        // Dimension Selector (Factory-scoped tokens first + all formats + custom input)
                        val factorySpecificDims = remember(usine) { dimensionsForFactoryToken(usine) }
                        val orderedDimChips = remember(factorySpecificDims, allDimOptions) {
                            if (factorySpecificDims.isEmpty()) allDimOptions
                            else (factorySpecificDims + allDimOptions).distinctBy { normalizeDimensionKey(it) }
                        }
                        FicheSectionLabel(
                            if (factorySpecificDims.isNotEmpty()) "DIMENSIONS ${usine.uppercase()} (JETONS)" else "DIMENSION / FORMAT",
                            Cyan400
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            orderedDimChips.forEach { dim ->
                                val isFactoryNative = factorySpecificDims.any { normalizeDimensionKey(it) == normalizeDimensionKey(dim) }
                                val isSel = customDimInput.isBlank() && normalizeDimensionKey(selectedDim) == normalizeDimensionKey(dim)
                                val subHint = when {
                                    isPlintheCartonDimension(dim) -> "crt"
                                    normalizeDimensionKey(dim) in STRICT_PIECE_DIMS -> "pc"
                                    else -> formatM2(resolveDefaultColisage(dim, usine))
                                }
                                Surface(
                                    onClick = {
                                        customDimInput = ""
                                        selectedDim = dim
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = when {
                                        isSel -> Cyan500
                                        isFactoryNative -> Cyan950
                                        else -> Slate900
                                    },
                                    border = BorderStroke(
                                        if (isSel || isFactoryNative) 1.3.dp else 1.dp,
                                        if (isSel) Cyan300 else if (isFactoryNative) Cyan500.copy(alpha = 0.7f) else Slate700
                                    ),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("fiche_dim_${normalizeDimensionKey(dim).replace("/", "_")}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = dim,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) OnGold else if (isFactoryNative) Cyan300 else Slate200,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = subHint,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = if (isSel) OnGold.copy(alpha = 0.85f) else Slate400,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        ClearableOutlinedTextField(
                            value = customDimInput,
                            onValueChange = { customDimInput = it },
                            label = { Text("Autre dimension (optionnel)") },
                            placeholder = { Text("Ex: 20/60, 50/50, 90/90...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fiche_custom_dim_input")
                        )

                        // Finitions (ZERO hardcoded finitions — user adds their own!)
                        FicheSectionLabel("FINITION(S) (AJOUTÉES AUTO AUX FILTRES)", Purple300)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClearableOutlinedTextField(
                                value = newFinitionInput,
                                onValueChange = { newFinitionInput = it },
                                label = { Text("Ajouter une finition") },
                                placeholder = { Text("Ex: Mat, Brillant, Rectifié, Polie...") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_new_finition_input")
                            )
                            Button(
                                onClick = {
                                    val clean = newFinitionInput.trim()
                                    if (clean.isNotBlank()) {
                                        selectedFinitions = toggleFinitionSelection(selectedFinitions, clean)
                                        newFinitionInput = ""
                                    }
                                },
                                enabled = newFinitionInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Purple500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("fiche_add_finition_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Ajouter finition", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (allFinitionChips.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val selectedNorm = splitFinitions(selectedFinitions).map { normalizeSearchText(it) }.toSet()
                                allFinitionChips.forEach { fin ->
                                    val isSel = normalizeSearchText(fin) in selectedNorm
                                    val lbl = formatFinitionChipLabel(fin).ifBlank { fin }
                                    Surface(
                                        onClick = { selectedFinitions = toggleFinitionSelection(selectedFinitions, fin) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) Purple500 else Slate900,
                                        border = BorderStroke(1.dp, if (isSel) Purple300 else Slate700),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text(
                                                text = if (isSel) "✓ $lbl" else lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) OnDark else Slate200,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Color Swatch Picker (All 21 Colors + Custom Color)
                        FicheSectionLabel("COULEUR (AJOUTÉE AUTO AUX FILTRES)", Emerald400)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            allColorOptions.forEach { opt ->
                                val isSel = colorName.equals(opt.label, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        colorName = opt.label
                                        colorHex = opt.hex
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSel) Slate850 else Slate900,
                                    border = BorderStroke(if (isSel) 1.6.dp else 1.dp, if (isSel) Emerald400 else Slate700)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(parseCeramicColor(opt.hex))
                                        )
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) OnDark else Slate200,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ClearableOutlinedTextField(
                                value = customColorInput,
                                onValueChange = { customColorInput = it },
                                label = { Text("Autre couleur (optionnel)") },
                                placeholder = { Text("Ex: Terracotta, Champagne...") },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_custom_color_input")
                            )
                            Button(
                                onClick = {
                                    val clean = customColorInput.trim()
                                    if (clean.isNotBlank()) {
                                        colorName = clean
                                        customColorInput = ""
                                    }
                                },
                                enabled = customColorInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("fiche_add_color_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Appliquer couleur", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Large, Unmistakable 1-Color vs 2-Tone Selector
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fiche_duo_tone_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = Navy950,
                            border = BorderStroke(1.8.dp, if (hasDuoTone) Purple500 else Emerald500.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "MODE COULEUR DU MODÈLE (1 COULEUR OU 2 TONS)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasDuoTone) Purple300 else Emerald300,
                                    fontWeight = FontWeight.Black
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = { hasDuoTone = false },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (!hasDuoTone) Emerald950 else Slate900,
                                        border = BorderStroke(if (!hasDuoTone) 2.2.dp else 1.2.dp, if (!hasDuoTone) Emerald400 else Slate700),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(64.dp)
                                            .testTag("fiche_single_tone_btn")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (!hasDuoTone) "✓ 1 SEULE COULEUR" else "● 1 SEULE COULEUR",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (!hasDuoTone) Emerald300 else Slate200,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "Quantité directe",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (!hasDuoTone) Slate100 else Slate400,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { hasDuoTone = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (hasDuoTone) Purple950 else Slate900,
                                        border = BorderStroke(if (hasDuoTone) 2.2.dp else 1.2.dp, if (hasDuoTone) Purple500 else Slate700),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(64.dp)
                                            .testTag("fiche_duo_tone_switch")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (hasDuoTone) "✓ 2 TONS (DUO)" else "◐ 2 TONS (DUO)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (hasDuoTone) Purple300 else Slate200,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "Partage Clair + Foncé",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (hasDuoTone) Slate100 else Slate400,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (hasDuoTone) {
                                    Text("Ton 1 : $tone1Name", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        allColorOptions.forEach { opt ->
                                            val sel = tone1Name.equals(opt.label, ignoreCase = true)
                                            Surface(
                                                onClick = { userEditedTones = true; tone1Name = opt.label; tone1Hex = opt.hex },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (sel) Amber950 else Slate900,
                                                border = BorderStroke(1.dp, if (sel) Amber400 else Slate700)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(parseCeramicColor(opt.hex)))
                                                    Text(opt.label, style = MaterialTheme.typography.labelSmall, color = if (sel) Amber300 else Slate200)
                                                }
                                            }
                                        }
                                    }
                                    Text("Ton 2 : $tone2Name", style = MaterialTheme.typography.labelSmall, color = Purple300, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        allColorOptions.forEach { opt ->
                                            val sel = tone2Name.equals(opt.label, ignoreCase = true)
                                            Surface(
                                                onClick = { userEditedTones = true; tone2Name = opt.label; tone2Hex = opt.hex },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (sel) Purple950 else Slate900,
                                                border = BorderStroke(1.dp, if (sel) Purple500 else Slate700)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(parseCeramicColor(opt.hex)))
                                                    Text(opt.label, style = MaterialTheme.typography.labelSmall, color = if (sel) Purple300 else Slate200)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Unit Mode (Carton/m² vs Pièce)
                        FicheSectionLabel("COLISAGE, PALETTE & TARIFS", Cyan400)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("carton" to "Vendu par Carton / m²", "piece" to "Vendu à la Pièce").forEach { (unitKey, lbl) ->
                                val isSel = pricingUnit == unitKey
                                Surface(
                                    onClick = { pricingUnit = unitKey },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) (if (unitKey == "piece") Yellow500 else Cyan500) else Slate900,
                                    border = BorderStroke(1.2.dp, if (isSel) OnDark.copy(alpha = 0.3f) else Slate700),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("fiche_unit_$unitKey")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) OnGold else Slate200,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        memorizedRuleHint?.let { hint ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Emerald950,
                                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✓ $hint",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald300,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Colisage + Pieces + Palette row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isPieceSale && !isPlintheCartonDim) {
                                ClearableOutlinedTextField(
                                    value = if (is60) "1.44" else m2CartonStr,
                                    onValueChange = { if (!is60) m2CartonStr = it },
                                    readOnly = is60,
                                    label = { Text(if (is60) "m²/crt (fixe)" else "m² / Carton") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fiche_m2_input")
                                )
                            }
                            ClearableOutlinedTextField(
                                value = pcsStr,
                                onValueChange = { pcsStr = it },
                                label = { Text("Pcs / Crt") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_pcs_input")
                            )
                            ClearableOutlinedTextField(
                                value = unitsPerPalStr,
                                onValueChange = { unitsPerPalStr = it },
                                label = { Text(if (isPieceSale) "Pc / Pal" else "Crt / Pal") },
                                placeholder = { Text(if (isPieceSale) "70" else "36") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_pal_input")
                            )
                        }

                        // Quick NCM 45/45 toggle (1.42 vs 1.21 m²/crt)
                        if (!isPieceSale && normalizeSearchText(usine).contains("ncm") && normEffectiveDim == "45/45") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("1.42", "1.21").forEach { preset ->
                                    val active = m2CartonStr.trim().replace(',', '.') == preset
                                    Surface(
                                        onClick = { m2CartonStr = preset },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) Amber500 else Slate900,
                                        border = BorderStroke(1.dp, if (active) Amber300 else Slate700),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "NCM 45/45 : $preset m²/crt",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) OnGold else Slate200,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Prices + Initial Stock
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClearableOutlinedTextField(
                                value = prixStr,
                                onValueChange = { prixStr = it },
                                label = {
                                    Text(
                                        when {
                                            isPlintheCartonDim -> "Prix / Carton (DA)"
                                            isPieceSale -> "Prix / Pièce (DA)"
                                            else -> "Prix / m² (DA)"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_prix_input")
                            )
                            ClearableOutlinedTextField(
                                value = stockStr,
                                onValueChange = { stockStr = it },
                                label = { Text(if (isPieceSale) "Stock (pc)" else "Stock (crt)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fiche_stock_input")
                            )
                        }

                        if (!isPieceSale || canViewPrixAchat) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isPieceSale) {
                                    ClearableOutlinedTextField(
                                        value = prixPieceStr,
                                        onValueChange = { prixPieceStr = it },
                                        label = { Text("Prix Pièce (opt.)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fiche_prix_piece_input")
                                    )
                                }
                                if (canViewPrixAchat) {
                                    ClearableOutlinedTextField(
                                        value = prixAchatStr,
                                        onValueChange = { prixAchatStr = it },
                                        label = { Text("Prix Achat (DA)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fiche_prix_achat_input")
                                    )
                                }
                            }
                        }

                        // Motifs associés (Cuisine / Douche / Mosaïque) — Jamais 30/65
                        if (isMotifEligible) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fiche_motifs_auto_card"),
                                shape = RoundedCornerShape(12.dp),
                                color = Navy950,
                                border = BorderStroke(1.2.dp, if (checkedMotifs.isNotEmpty()) Amber500 else Slate700)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Motifs associés (vendus à la pièce)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Amber300,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Cochez uniquement les motifs disponibles pour ce modèle (sans usine ni finition)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MOTIF_KIND_OPTIONS.chunked(3).forEach { rowKinds ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowKinds.forEach { kind ->
                                                    val isChecked = kind in checkedMotifs
                                                    Surface(
                                                        onClick = {
                                                            checkedMotifs = if (isChecked) checkedMotifs - kind else checkedMotifs + kind
                                                        },
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = if (isChecked) Amber500 else Slate900,
                                                        border = BorderStroke(1.2.dp, if (isChecked) Amber300 else Slate700),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(40.dp)
                                                            .testTag("fiche_motif_chk_${normalizeSearchText(kind).replace(' ', '_')}")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                            Text(
                                                                text = if (isChecked) "☑ $kind" else "☐ $kind",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (isChecked) OnGold else Slate200,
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
                        }

                        // Dedicated Plinthe Creation Toggle (strictly 8/60 ONLY on 60/60 • 8/45 or 9/45 ONLY on 45/45)
                        if (isPlintheEligible) {
                            val allowedPlintheDims = if (is60) listOf("8/60") else listOf("8/45", "9/45")
                            val effectivePlintheDim = if (selectedPlintheDim in allowedPlintheDims) selectedPlintheDim else allowedPlintheDims.first()
                            val isSelPlintheCarton = isPlintheCartonDimension(effectivePlintheDim)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fiche_plinthe_auto_card"),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate900,
                                border = BorderStroke(1.2.dp, if (autoCreatePlinthe) Cyan500 else Slate700)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Créer Plinthe dédiée ($effectivePlintheDim)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Cyan400,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = if (isSelPlintheCarton) {
                                                    "Pour 45/45 : vendue par CARTON (20 pcs)"
                                                } else {
                                                    "Pour 60/60 : vendue à la pièce (pc)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Slate400
                                            )
                                        }
                                        Switch(
                                            checked = autoCreatePlinthe,
                                            onCheckedChange = {
                                                autoCreatePlinthe = it
                                                selectedPlintheDim = effectivePlintheDim
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = OnGold,
                                                checkedTrackColor = Cyan500
                                            ),
                                            modifier = Modifier.testTag("fiche_plinthe_auto_switch")
                                        )
                                    }
                                    if (autoCreatePlinthe) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            allowedPlintheDims.forEach { pDim ->
                                                val sel = effectivePlintheDim == pDim
                                                val isCrt = isPlintheCartonDimension(pDim)
                                                Surface(
                                                    onClick = {
                                                        selectedPlintheDim = pDim
                                                        plinthePriceStr = if (isCrt) "800" else "150"
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (sel) Cyan500 else Slate900,
                                                    border = BorderStroke(1.dp, if (sel) Cyan300 else Slate700),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = if (isCrt) "$pDim (carton)" else "$pDim (pc)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (sel) OnGold else Slate200,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        ClearableOutlinedTextField(
                                            value = plinthePriceStr,
                                            onValueChange = { plinthePriceStr = it },
                                            label = {
                                                Text(
                                                    if (isSelPlintheCarton) "Prix Plinthe $effectivePlintheDim (DA / carton)"
                                                    else "Prix Plinthe $effectivePlintheDim (DA / pièce)"
                                                )
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("fiche_plinthe_price_input")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pinned Save Footer
                    HorizontalDivider(color = Slate800)
                    Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Slate700),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Annuler", color = Slate400, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { handleSave() },
                                enabled = canSubmit,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                                modifier = Modifier
                                    .weight(1.7f)
                                    .height(48.dp)
                                    .testTag("fiche_save_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isEditing) "Enregistrer" else "Ajouter au Stock", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FicheSectionLabel(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.6.sp
    )
}

@Composable
fun StockExcelDialog(
    products: List<TileProduct>,
    feedback: String?,
    onDismiss: () -> Unit,
    onLaunchImport: () -> Unit,
    onShareFile: (File, String) -> Unit,
    onFeedback: (String) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .padding(16.dp)
                    .testTag("stock_excel_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Emerald500)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Catalogue Excel (.xlsx)",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnDark,
                            fontWeight = FontWeight.Black
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                        }
                    }

                    Button(
                        onClick = onLaunchImport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("stock_import_excel_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importer un Fichier Excel (.xlsx)", fontWeight = FontWeight.Black)
                    }

                    HorizontalDivider(color = Slate800)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val saved = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        val f = CatalogSpreadsheetEngine.exportBlankTemplateXlsx(File(dir, "CASACERAM_MODELE_VIERGE.xlsx"))
                                        DailyClosingReportEngine.saveFileToPublicDownloads(
                                            context,
                                            f,
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        )
                                    }
                                    onFeedback(
                                        if (saved.isSuccess) "Modèle enregistré dans Téléchargements/CASACERAM"
                                        else "Impossible d'enregistrer dans Téléchargements"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("stock_download_template_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Modèle (.xlsx)", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val f = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        CatalogSpreadsheetEngine.exportBlankTemplateXlsx(File(dir, "CASACERAM_MODELE_VIERGE.xlsx"))
                                    }
                                    onShareFile(f, "Modèle Excel CASACERAM (.xlsx)")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("stock_share_template_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Cyan500),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Cyan400, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Partager Modèle", color = Cyan400, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val saved = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        val f = CatalogSpreadsheetEngine.exportProductsXlsx(File(dir, "CASACERAM_CATALOGUE_ACTIF.xlsx"), products)
                                        DailyClosingReportEngine.saveFileToPublicDownloads(
                                            context,
                                            f,
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        )
                                    }
                                    onFeedback(
                                        if (saved.isSuccess) "Catalogue (.xlsx) enregistré dans Téléchargements/CASACERAM"
                                        else "Impossible d'enregistrer dans Téléchargements"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("stock_download_active_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Télécharger Actif", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val f = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        CatalogSpreadsheetEngine.exportProductsXlsx(File(dir, "CASACERAM_CATALOGUE_ACTIF.xlsx"), products)
                                    }
                                    onShareFile(f, "Catalogue CASACERAM (.xlsx)")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("stock_share_active_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Amber500),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Amber400, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Partager Actif", color = Amber400, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    if (!feedback.isNullOrBlank()) {
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.labelMedium,
                            color = Emerald300,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StockExcelImportConfirmDialog(
    result: SpreadsheetImportResult,
    onDismiss: () -> Unit,
    onMerge: () -> Unit,
    onReplaceAll: () -> Unit
) {
    BackHandler { onDismiss() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .padding(16.dp)
                    .testTag("stock_excel_import_confirm_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Emerald500)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${result.products.size} article(s) détecté(s) (${result.format})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Emerald400,
                        fontWeight = FontWeight.Black
                    )
                    result.products.take(4).forEach { prod ->
                        Text(
                            text = "• ${formatProductDesignation(prod)} (${formatDa(prod.prix)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate100
                        )
                    }
                    Button(
                        onClick = onMerge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stock_excel_import_merge_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                    ) {
                        Text("Ajouter / Mettre à jour le catalogue", fontWeight = FontWeight.Black)
                    }
                    Button(
                        onClick = onReplaceAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stock_excel_import_replace_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Text("Remplacer tout le catalogue actif", fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Slate700)
                    ) {
                        Text("Annuler", color = Slate400, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
