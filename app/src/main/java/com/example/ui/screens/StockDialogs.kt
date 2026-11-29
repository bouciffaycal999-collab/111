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
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.POS_DIMENSIONS_ORDER
import com.example.data.model.TileProduct
import com.example.data.model.factoryDimRuleKey
import com.example.data.model.formatDa
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatFinitionChipLabel
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isTile120x60
import com.example.data.model.isTile45x45
import com.example.data.model.isTile60x60
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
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

private val FICHE_COLOR_SWATCHES = listOf(
    "Blanc" to "#F8FAFC",
    "Beige" to "#E2D4C0",
    "Gris" to "#94A3B8",
    "Gris Foncé" to "#475569",
    "Noir" to "#111827",
    "Marron" to "#854D0E",
    "Bleu" to "#3B82F6",
    "Vert" to "#22C55E",
    "Rose" to "#F472B6",
    "Doré" to "#D4AF37"
)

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
                                if (!isPiece && !isPlinthe8x45(product.dimension) && product.m2Carton > 0.0) {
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
    onSave: (product: TileProduct, autoCreatePlinthe: Boolean, plinthePrice: Double) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = initialProduct != null

    val existingUsines = remember(existingProducts) {
        existingProducts.map { it.usine.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
            .sorted()
    }
    val existingFinitions = remember(existingProducts) {
        existingProducts.flatMap { splitFinitions(it.finition) }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
            .sorted()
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
    var colorHex by remember { mutableStateOf(initialProduct?.color ?: "#E2D4C0") }
    var colorName by remember { mutableStateOf(initialProduct?.colorName ?: "Beige") }
    var imagePath by remember { mutableStateOf(initialProduct?.image ?: "") }

    val effectiveDim = remember(selectedDim, customDimInput) {
        formatDimensionSlash(customDimInput.trim().ifBlank { selectedDim })
    }
    val is60 = isTile60x60(effectiveDim)
    val is45 = isTile45x45(effectiveDim)
    val isPlintheEligible = !isEditing && (is60 || is45)

    var pricingUnit by remember {
        mutableStateOf(
            initialProduct?.pricingUnit ?: resolveDefaultPricingUnitForDimension(effectiveDim)
        )
    }
    var m2CartonStr by remember {
        mutableStateOf(
            initialProduct?.m2Carton?.takeIf { it > 0.0 }?.let { formatM2(it) }
                ?: if (is60) "1.44" else "1.44"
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
    var plinthePriceStr by remember { mutableStateOf(if (is60) "150" else "800") }
    var memorizedRuleHint by remember { mutableStateOf<String?>(null) }

    // Smart Per-(Usine, Dimension) Colisage Auto-Fill on new products (and 60/60 = ALWAYS 1.44!)
    LaunchedEffect(effectiveDim, usine, isEditing) {
        if (is60) {
            m2CartonStr = "1.44"
        }
        if (!isEditing) {
            val defaultUnit = resolveDefaultPricingUnitForDimension(effectiveDim)
            pricingUnit = defaultUnit
            val resolved = resolveRememberedPackaging(
                dimension = effectiveDim,
                usine = usine,
                name = name,
                pricingUnit = defaultUnit,
                existingProducts = existingProducts,
                savedRules = factoryDimPackaging
            )
            if (is60) {
                m2CartonStr = "1.44"
                memorizedRuleHint = "60/60 : toujours 1.44 m²/crt"
            } else {
                m2CartonStr = formatM2(resolved.m2Carton)
                val key = factoryDimRuleKey(usine, effectiveDim)
                val hasSaved = usine.isNotBlank() && (
                    factoryDimPackaging.containsKey(key) ||
                        existingProducts.any {
                            normalizeSearchText(it.usine) == normalizeSearchText(usine) &&
                                normalizeDimensionKey(it.dimension) == normalizeDimensionKey(effectiveDim)
                        }
                    )
                memorizedRuleHint = if (hasSaved) {
                    "Colisage mémorisé pour ${usine.trim()} $effectiveDim (${formatM2(resolved.m2Carton)} m²/crt)"
                } else null
            }
            if (resolved.pcsPerCarton > 0) pcsStr = resolved.pcsPerCarton.toString()
            unitsPerPalStr = if (resolved.unitsPerPalette > 0) resolved.unitsPerPalette.toString() else ""
            if (is60) plinthePriceStr = "150" else if (is45) plinthePriceStr = "800"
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
            .sorted()
    }

    val isPieceSale = pricingUnit == "piece"
    val canSubmit = name.trim().isNotBlank() && effectiveDim.isNotBlank()

    fun handleSave() {
        if (!canSubmit) return
        val cleanName = name.trim()
        val cleanUsine = usine.trim()
        val parsedM2 = if (is60) 1.44 else (m2CartonStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.44)
        val parsedPcs = pcsStr.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
        val parsedPal = unitsPerPalStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val parsedPrix = prixStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val parsedPrixPiece = prixPieceStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0)
            ?: if (isPieceSale) parsedPrix else 0.0
        val parsedPrixAchat = prixAchatStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val parsedStock = stockStr.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val resolvedCategory = when {
            isPlinthe8x60(effectiveDim) || isPlinthe8x45(effectiveDim) -> "plinthe"
            effectiveDim in setOf("30/60", "30/65", "25/60", "25/70", "25/75", "45/90") -> "faience"
            else -> initialProduct?.categorie ?: "sol"
        }

        val finalProduct = TileProduct(
            id = initialProduct?.id ?: "p_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            name = cleanName,
            usine = cleanUsine,
            dimension = effectiveDim,
            m2Carton = if (isPieceSale && !isTile120x60(effectiveDim)) 1.0 else parsedM2,
            pcs = parsedPcs,
            prix = parsedPrix,
            prixAchat = if (canViewPrixAchat) parsedPrixAchat else (initialProduct?.prixAchat ?: 0.0),
            stock = parsedStock,
            color = colorHex,
            colorName = colorName.trim().ifBlank { "Standard" },
            image = imagePath,
            finition = selectedFinitions.trim(),
            choix = initialProduct?.choix ?: "1er Choix",
            categorie = resolvedCategory,
            description = initialProduct?.description ?: "",
            pricingUnit = pricingUnit,
            prixPiece = if (isPieceSale) parsedPrix else parsedPrixPiece,
            unitsPerPalette = parsedPal
        )
        val plinthePx = plinthePriceStr.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        onSave(finalProduct, isPlintheEligible && autoCreatePlinthe, plinthePx)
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

                        // Dimension Selector + Custom Dimension Input
                        FicheSectionLabel("DIMENSION / FORMAT", Cyan400)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allDimOptions.forEach { dim ->
                                val isSel = customDimInput.isBlank() && normalizeDimensionKey(selectedDim) == normalizeDimensionKey(dim)
                                Surface(
                                    onClick = {
                                        customDimInput = ""
                                        selectedDim = dim
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSel) Cyan500 else Slate900,
                                    border = BorderStroke(1.dp, if (isSel) Cyan300 else Slate700),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("fiche_dim_${normalizeDimensionKey(dim).replace("/", "_")}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = dim,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) OnGold else Slate200,
                                            fontWeight = FontWeight.Black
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

                        // Usine (ZERO hardcoded factories — suggests ONLY user's own factories!)
                        FicheSectionLabel("USINE (AJOUTÉE AUTO AUX FILTRES)", Amber400)
                        ClearableOutlinedTextField(
                            value = usine,
                            onValueChange = { usine = it },
                            label = { Text("Nom de l'usine") },
                            placeholder = { Text("Tapez votre usine (ex: BATI, FCM, NOVA...)") },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fiche_usine_input")
                        )
                        if (existingUsines.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                existingUsines.forEach { u ->
                                    val isSel = normalizeSearchText(usine) == normalizeSearchText(u)
                                    Surface(
                                        onClick = { usine = u },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) Amber500 else Slate900,
                                        border = BorderStroke(1.dp, if (isSel) Amber400 else Slate700),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                            Text(
                                                text = u,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) OnGold else Slate200,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }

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

                        // Color Swatch Picker
                        FicheSectionLabel("COULEUR", Emerald400)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FICHE_COLOR_SWATCHES.forEach { (lbl, hex) ->
                                val isSel = colorName.equals(lbl, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        colorName = lbl
                                        colorHex = hex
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
                                                .background(parseCeramicColor(hex))
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) OnDark else Slate200,
                                            fontWeight = FontWeight.Bold
                                        )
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
                            if (!isPieceSale) {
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

                        // Prices + Initial Stock
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClearableOutlinedTextField(
                                value = prixStr,
                                onValueChange = { prixStr = it },
                                label = { Text(if (isPieceSale) "Prix / Pièce (DA)" else "Prix / m² (DA)") },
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

                        // Dedicated Plinthe Creation Toggle ONLY for 45/45 and 60/60 Models
                        if (isPlintheEligible) {
                            val plintheDim = if (is60) "8/60" else "8/45"
                            val plintheUnitText = if (is60) "DA/pc" else "DA/crt"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fiche_plinthe_auto_card"),
                                shape = RoundedCornerShape(12.dp),
                                color = Navy950,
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
                                                text = "Créer Plinthe dédiée ($plintheDim)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Cyan300,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "Crée automatiquement la plinthe assortie au même nom",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Slate400
                                            )
                                        }
                                        Switch(
                                            checked = autoCreatePlinthe,
                                            onCheckedChange = { autoCreatePlinthe = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = OnGold,
                                                checkedTrackColor = Cyan500
                                            ),
                                            modifier = Modifier.testTag("fiche_plinthe_auto_switch")
                                        )
                                    }
                                    if (autoCreatePlinthe) {
                                        ClearableOutlinedTextField(
                                            value = plinthePriceStr,
                                            onValueChange = { plinthePriceStr = it },
                                            label = { Text("Prix Plinthe $plintheDim ($plintheUnitText)") },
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
