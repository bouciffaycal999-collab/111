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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Search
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
import com.example.data.model.ActiveTileContext
import com.example.data.model.POS_COLOR_OPTIONS
import com.example.data.model.POS_DIMENSIONS_ORDER
import com.example.data.model.POS_FINITION_OPTIONS
import com.example.data.model.TileCalculatorMath
import com.example.data.model.TileProduct
import com.example.data.model.buildGuidedTileDesignation
import com.example.data.model.canonicalFactoryAlias
import com.example.data.model.canonicalFactoryDisplayLabel
import com.example.data.model.detectCeramicToneFamily
import com.example.data.model.estimatePcsPerCartonForDimension
import com.example.data.model.extractCleanModelName
import com.example.data.model.formatDa
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatM2
import com.example.data.model.isPieceEligibleTileDimension
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.data.model.pieceAreaM2ForDimension
import com.example.data.model.resolveColisagePresetsForDimension
import com.example.data.model.resolvePriceHintsForDimension
import com.example.data.model.splitFinitions
import com.example.data.model.toggleFinitionSelection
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
import kotlin.math.ceil
import kotlin.math.round

enum class ArticleLibreStep(val index: Int, val shortLabel: String, val title: String) {
    FORMAT_USINE(0, "1. Format", "Format, Usine & Colisage"),
    STYLE(1, "2. Style", "Modèle, Finition & Couleur"),
    QUANTITE_PRIX(2, "3. Prix", "Quantité, Prix & Validation")
}

private enum class MetrageMode { M2, CARTONS, PIECE }
private enum class ArticleNumTarget { COLISAGE, METRAGE, PRICE }

/**
 * Fast 3-step Guided Article Libre wizard:
 * - Step 1: Dimension + Usine + Colisage (m²/carton)
 * - Step 2: Model Name + Multi-select Finition + Full Color Palette
 * - Step 3: Quantity (m² / Cartons / Pièce) + Unit Price + Live Total + Add / + Accessoires
 * Uses decorFitsSystemWindows = true so the pinned bottom dock is ALWAYS visible on all Android phones.
 */
@Composable
fun GuidedArticleLibreWizardDialog(
    products: List<TileProduct>,
    dimensions: List<String>,
    usines: List<String>,
    finitions: List<String>,
    onDismiss: () -> Unit,
    onAddToCart: (
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        prixPiece: Double,
        createdContext: ActiveTileContext
    ) -> Unit,
    onAddAndOpenAccessories: (
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        prixPiece: Double,
        createdContext: ActiveTileContext
    ) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var currentStep by remember { mutableStateOf(ArticleLibreStep.FORMAT_USINE) }

    // Persistent form state across all 3 steps
    var selectedDimension by remember { mutableStateOf("60/60") }
    var customDimensionInput by remember { mutableStateOf("") }
    var showCustomDimension by remember { mutableStateOf(false) }

    var selectedUsine by remember { mutableStateOf("") }
    var usineSearchQuery by remember { mutableStateOf("") }
    var customUsineInput by remember { mutableStateOf("") }
    var showCustomUsine by remember { mutableStateOf(false) }

    var colisageM2Str by remember { mutableStateOf("1.44") }
    var isExactM2Colisage by remember { mutableStateOf(false) }
    var showColisageKeypad by remember { mutableStateOf(false) }
    var colisagePristine by remember { mutableStateOf(true) }

    var selectedFinition by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("") }
    var selectedColorName by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("#94A3B8") }

    var metrageMode by remember { mutableStateOf(MetrageMode.M2) }
    var metrageInputStr by remember { mutableStateOf("20") }
    var metragePristine by remember { mutableStateOf(true) }

    var priceInputStr by remember { mutableStateOf("1200") }
    var pricePristine by remember { mutableStateOf(true) }

    var activeNumTarget by remember { mutableStateOf(ArticleNumTarget.METRAGE) }
    var showStep3Keypad by remember { mutableStateOf(true) }

    val availableDimensions = remember(dimensions) {
        val accessoryDims = setOf("8/33", "8/45", "8/60", "9/45", "10/60", "10/30", "7/60")
        val primary = POS_DIMENSIONS_ORDER.filter { normalizeDimensionKey(it) !in accessoryDims }
        val extras = dimensions.filter { it != "Toutes" && it.isNotBlank() && normalizeDimensionKey(it) !in accessoryDims }
        val merged = LinkedHashMap<String, String>()
        (primary + extras).forEach { d ->
            val key = normalizeDimensionKey(d)
            if (key.isNotBlank() && !merged.containsKey(key)) {
                merged[key] = formatDimensionSlash(d).ifBlank { d }
            }
        }
        merged.values.toList()
    }

    val availableUsines = remember(usines, products) {
        val merged = LinkedHashMap<String, String>()
        usines.filter { it != "Toutes" && it.isNotBlank() }.forEach { u ->
            val key = canonicalFactoryAlias(u)
            if (key.isNotBlank() && !merged.containsKey(key)) merged[key] = canonicalFactoryDisplayLabel(u)
        }
        products.map { it.usine.trim() }.filter { it.isNotBlank() }.forEach { u ->
            val key = canonicalFactoryAlias(u)
            if (key.isNotBlank() && !merged.containsKey(key)) merged[key] = canonicalFactoryDisplayLabel(u)
        }
        merged.values.sortedBy { it.lowercase(Locale.ROOT) }
    }

    val availableFinitions = remember(finitions) {
        val merged = LinkedHashMap<String, String>()
        (POS_FINITION_OPTIONS + finitions.filter { it != "Toutes" && it.isNotBlank() }).forEach { f ->
            val key = normalizeSearchText(f)
            if (key.isNotBlank() && !merged.containsKey(key)) {
                merged[key] = f.trim().replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.FRENCH) else ch.toString()
                }
            }
        }
        merged.values.toList()
    }

    val colisagePresets = remember(selectedDimension, products) {
        resolveColisagePresetsForDimension(selectedDimension, products)
    }

    val priceHints = remember(selectedDimension, products) {
        resolvePriceHintsForDimension(selectedDimension, products)
    }

    fun applyDimensionSelection(dim: String) {
        val clean = formatDimensionSlash(dim).ifBlank { dim.trim() }
        selectedDimension = clean
        val presets = resolveColisagePresetsForDimension(clean, products)
        if (presets.isNotEmpty()) {
            colisageM2Str = formatM2(presets.first()).replace(",", ".")
            isExactM2Colisage = false
        }
        val hints = resolvePriceHintsForDimension(clean, products)
        if (hints.isNotEmpty() && pricePristine) {
            priceInputStr = hints.first().toInt().toString()
        }
        if (metrageMode == MetrageMode.PIECE && !isPieceEligibleTileDimension(clean)) {
            metrageMode = MetrageMode.M2
        }
    }

    val effectiveColisage = (colisageM2Str.replace(',', '.').toDoubleOrNull() ?: 1.44).coerceAtLeast(0.01)
    val effectivePcsPerCarton = remember(selectedDimension, effectiveColisage) {
        estimatePcsPerCartonForDimension(selectedDimension, effectiveColisage)
    }
    val isPieceEligibleFormat = remember(selectedDimension, metrageMode) {
        isPieceEligibleTileDimension(selectedDimension) || metrageMode == MetrageMode.PIECE
    }
    val pieceAreaM2 = remember(selectedDimension, effectiveColisage, effectivePcsPerCarton) {
        pieceAreaM2ForDimension(selectedDimension, effectiveColisage, effectivePcsPerCarton)
    }
    val rawMetrageNum = metrageInputStr.replace(',', '.').toDoubleOrNull() ?: 0.0
    val unitPrice = priceInputStr.replace(',', '.').toDoubleOrNull() ?: 0.0

    val computedCartons: Int
    val computedPieces: Int
    val computedDeliveredM2: Double
    val computedTotalDa: Double

    when {
        metrageMode == MetrageMode.PIECE && isPieceEligibleFormat -> {
            computedCartons = 0
            computedPieces = rawMetrageNum.toInt().coerceAtLeast(0)
            computedDeliveredM2 = round(computedPieces * pieceAreaM2 * 100.0) / 100.0
            computedTotalDa = round(computedPieces * unitPrice * 100.0) / 100.0
        }
        isExactM2Colisage -> {
            computedCartons = 0
            computedPieces = 0
            computedDeliveredM2 = round(rawMetrageNum * 100.0) / 100.0
            computedTotalDa = round(computedDeliveredM2 * unitPrice * 100.0) / 100.0
        }
        metrageMode == MetrageMode.CARTONS -> {
            computedCartons = rawMetrageNum.toInt().coerceAtLeast(0)
            computedPieces = 0
            val (m2, tot) = TileCalculatorMath.calculateCartItemTotals(
                cartons = computedCartons,
                pieces = 0,
                m2PerCarton = effectiveColisage,
                pcsPerCarton = effectivePcsPerCarton,
                prixPerM2 = unitPrice,
                prixParPiece = 0.0
            )
            computedDeliveredM2 = m2
            computedTotalDa = tot
        }
        else -> {
            computedCartons = if (rawMetrageNum > 0.0) ceil((rawMetrageNum / effectiveColisage) - 1e-9).toInt().coerceAtLeast(1) else 0
            computedPieces = 0
            val (m2, tot) = TileCalculatorMath.calculateCartItemTotals(
                cartons = computedCartons,
                pieces = 0,
                m2PerCarton = effectiveColisage,
                pcsPerCarton = effectivePcsPerCarton,
                prixPerM2 = unitPrice,
                prixParPiece = 0.0
            )
            computedDeliveredM2 = m2
            computedTotalDa = tot
        }
    }

    val liveDesignation = remember(selectedDimension, selectedUsine, modelName, selectedColorName, selectedFinition) {
        buildGuidedTileDesignation(
            dimension = selectedDimension,
            usine = selectedUsine,
            modelName = modelName.trim(),
            finition = selectedFinition,
            colorName = selectedColorName
        ).ifBlank { selectedDimension.ifBlank { "Nouvel Article" } }
    }

    val canSubmit = selectedDimension.isNotBlank() &&
        (computedCartons > 0 || computedPieces > 0 || computedDeliveredM2 > 0.0) &&
        unitPrice > 0.0

    fun buildPayloadAndSubmit(openAccessoriesAfter: Boolean) {
        if (!canSubmit) return
        val isPieceSale = metrageMode == MetrageMode.PIECE && isPieceEligibleFormat
        val cleanDim = formatDimensionSlash(selectedDimension).ifBlank { selectedDimension.ifBlank { "60/60" } }
        val finalDesignation = buildGuidedTileDesignation(
            dimension = cleanDim,
            usine = selectedUsine,
            modelName = modelName.trim(),
            finition = selectedFinition,
            colorName = selectedColorName
        ).ifBlank { listOf(cleanDim, selectedUsine.trim(), selectedColorName.trim()).filter { it.isNotBlank() }.joinToString(" ") }
        val detectedTone = detectCeramicToneFamily(
            name = "$modelName $selectedColorName $finalDesignation",
            colorName = selectedColorName,
            colorHex = selectedColorHex
        )
        val effectiveHex = if (selectedColorName.isNotBlank()) selectedColorHex else detectedTone.plintheHex
        val effectiveColorLabel = selectedColorName.ifBlank { detectedTone.displayLabel }
        val generatedId = "onetime_${UUID.randomUUID().toString().take(8)}"

        val product = TileProduct(
            id = generatedId,
            name = finalDesignation,
            usine = selectedUsine.trim(),
            dimension = cleanDim,
            m2Carton = if (isExactM2Colisage) 1.0 else effectiveColisage,
            pcs = if (isPieceSale) 1 else effectivePcsPerCarton,
            prix = unitPrice,
            prixAchat = 0.0,
            stock = 0,
            color = effectiveHex,
            colorName = effectiveColorLabel,
            finition = selectedFinition.trim(),
            categorie = if (normalizeDimensionKey(cleanDim) in setOf("30/60", "25/60", "25/70", "25/75", "30/65", "45/90")) "mur" else "sol",
            pricingUnit = if (isPieceSale) "piece" else "carton",
            prixPiece = if (isPieceSale) unitPrice else 0.0
        )

        val context = ActiveTileContext(
            id = generatedId,
            designation = finalDesignation,
            modelShortName = extractCleanModelName(modelName.ifBlank { finalDesignation }, cleanDim, selectedUsine),
            dimension = cleanDim,
            normDim = normalizeDimensionKey(cleanDim),
            usine = selectedUsine.trim(),
            colorName = effectiveColorLabel,
            colorHex = effectiveHex,
            tone = detectedTone,
            surfaceM2 = computedDeliveredM2
        )

        val prixPc = if (isPieceSale) unitPrice else 0.0
        if (openAccessoriesAfter) {
            onAddAndOpenAccessories(product, computedCartons, computedPieces, computedDeliveredM2, unitPrice, prixPc, context)
        } else {
            onAddToCart(product, computedCartons, computedPieces, computedDeliveredM2, unitPrice, prixPc, context)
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
            if (currentStep.index > 0) {
                currentStep = ArticleLibreStep.entries[currentStep.index - 1]
            } else {
                onDismiss()
            }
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
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.92f)
                    .imePadding()
                    .testTag("guided_tile_wizard"),
                shape = RoundedCornerShape(22.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, Amber500.copy(alpha = 0.6f)),
                shadowElevation = 12.dp
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isCompactH = maxHeight < 640.dp
                    val colorCols = if (maxWidth >= 500.dp) 4 else 3

                    Column(modifier = Modifier.fillMaxSize()) {
                        // 1. PINNED HEADER + 3-STEP TABS
                        Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = if (isCompactH) 7.dp else 9.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                                            color = Amber950,
                                            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.65f)),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Amber400, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ARTICLE LIBRE RAPIDE (3 ÉTAPES)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Amber400,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.6.sp
                                            )
                                            Text(
                                                text = buildColorizedDesignation(liveDesignation, baseColor = Slate100),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Slate100,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("guided_tile_preview_name")
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("guided_close_btn")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                                    }
                                }

                                // 3 Big Clickable Step Tabs
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ArticleLibreStep.entries.forEach { step ->
                                        val isCurr = step == currentStep
                                        val isDone = step.index < currentStep.index
                                        Surface(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                currentStep = step
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .testTag("guided_step_pill_${step.name.lowercase(Locale.ROOT)}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isCurr -> Amber500
                                                isDone -> Emerald950
                                                else -> Slate900
                                            },
                                            border = BorderStroke(
                                                width = if (isCurr) 1.6.dp else 1.dp,
                                                color = when {
                                                    isCurr -> Amber400
                                                    isDone -> Emerald500.copy(alpha = 0.7f)
                                                    else -> Slate700
                                                }
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (isDone) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Emerald300, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                }
                                                Text(
                                                    text = step.shortLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = when {
                                                        isCurr -> OnGold
                                                        isDone -> Emerald300
                                                        else -> Slate200
                                                    },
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

                        HorizontalDivider(color = Slate800, thickness = 1.dp)

                        // 2. SCROLLABLE STEP BODY
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentStep) {
                                ArticleLibreStep.FORMAT_USINE -> {
                                    // DIMENSION SECTION
                                    WizardSectionLabel("DIMENSION / FORMAT", Cyan400)
                                    val dimChunks = availableDimensions.take(12).chunked(4)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        dimChunks.forEach { rowDims ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowDims.forEach { dim ->
                                                    val isSel = normalizeDimensionKey(dim) == normalizeDimensionKey(selectedDimension)
                                                    Surface(
                                                        onClick = {
                                                            showCustomDimension = false
                                                            applyDimensionSelection(dim)
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(42.dp)
                                                            .testTag("guided_dim_${normalizeSearchText(dim).replace("/", "_")}"),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) Cyan500 else Slate900,
                                                        border = BorderStroke(if (isSel) 1.8.dp else 1.dp, if (isSel) Cyan300 else Slate700)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = dim,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (isSel) OnGold else Slate100,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(4 - rowDims.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { showCustomDimension = !showCustomDimension },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.6f)),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Text(
                                                text = if (showCustomDimension) "Fermer format libre" else "+ Autre dimension",
                                                color = Cyan300,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = showCustomDimension, enter = expandVertically(), exit = shrinkVertically()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ClearableOutlinedTextField(
                                                value = customDimensionInput,
                                                onValueChange = { customDimensionInput = it },
                                                label = { Text("Dimension (ex: 80/80)") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    if (customDimensionInput.isNotBlank()) {
                                                        applyDimensionSelection(customDimensionInput)
                                                        showCustomDimension = false
                                                    }
                                                },
                                                modifier = Modifier.height(50.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                                            ) {
                                                Text("OK", fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }

                                    // COLISAGE SECTION
                                    WizardSectionLabel("COLISAGE (m² / CARTON)", Emerald400)
                                    val colisageOptions = colisagePresets.take(8)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        colisageOptions.chunked(4).forEach { rowVals ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowVals.forEach { v ->
                                                    val vStr = formatM2(v).replace(",", ".")
                                                    val isSel = !isExactM2Colisage && kotlin.math.abs(effectiveColisage - v) < 0.005
                                                    Surface(
                                                        onClick = {
                                                            isExactM2Colisage = false
                                                            colisageM2Str = vStr
                                                            colisagePristine = true
                                                            showColisageKeypad = false
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(40.dp),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) Emerald500 else Slate900,
                                                        border = BorderStroke(if (isSel) 1.6.dp else 1.dp, if (isSel) Emerald300 else Slate700)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = vStr,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (isSel) OnDark else Slate100,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(4 - rowVals.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    isExactM2Colisage = !isExactM2Colisage
                                                    showColisageKeypad = false
                                                },
                                                modifier = Modifier.weight(1f).height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isExactM2Colisage) Amber500 else Slate900,
                                                border = BorderStroke(1.dp, if (isExactM2Colisage) Amber400 else Slate700)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "m² exact (sans carton)",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isExactM2Colisage) OnGold else Slate200,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                    isExactM2Colisage = false
                                                    activeNumTarget = ArticleNumTarget.COLISAGE
                                                    showColisageKeypad = !showColisageKeypad
                                                },
                                                modifier = Modifier.height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (showColisageKeypad) Cyan950 else Slate800,
                                                border = BorderStroke(1.dp, if (showColisageKeypad) Cyan400 else Slate700)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Dialpad, contentDescription = "Saisie libre colisage", tint = Cyan300, modifier = Modifier.size(16.dp))
                                                    Text(colisageM2Str, color = Cyan300, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                                                }
                                            }
                                        }
                                        AnimatedVisibility(visible = showColisageKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                                            NonImeNumericKeypad(
                                                onKeyPress = { key ->
                                                    val (next, p) = applyKeypadInput(colisageM2Str, key, allowDecimal = true, isPristine = colisagePristine)
                                                    colisageM2Str = next
                                                    colisagePristine = p
                                                },
                                                onValidate = { showColisageKeypad = false },
                                                validateLabel = "OK",
                                                allowDecimal = true,
                                                accentColor = Emerald500,
                                                compact = true
                                            )
                                        }
                                    }

                                    // USINE SECTION
                                    WizardSectionLabel("USINE (OPTIONNEL)", Amber400)
                                    ClearableOutlinedTextField(
                                        value = usineSearchQuery,
                                        onValueChange = { usineSearchQuery = it },
                                        placeholder = { Text("Filtrer usine... (ex: BATI, FCM, NOVA)") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Amber400) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    val filteredUsines = remember(availableUsines, usineSearchQuery) {
                                        val q = normalizeSearchText(usineSearchQuery)
                                        if (q.isBlank()) availableUsines else availableUsines.filter { normalizeSearchText(it).contains(q) }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val displayUsines = listOf("Sans usine") + filteredUsines.take(11)
                                        displayUsines.chunked(3).forEach { rowUsines ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowUsines.forEach { u ->
                                                    val value = if (u == "Sans usine") "" else u
                                                    val isSel = selectedUsine.equals(value, ignoreCase = true)
                                                    Surface(
                                                        onClick = { selectedUsine = value },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(40.dp)
                                                            .testTag("guided_usine_${normalizeSearchText(u).replace(" ", "_")}"),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) Amber500 else Slate900,
                                                        border = BorderStroke(if (isSel) 1.6.dp else 1.dp, if (isSel) Amber300 else Slate700)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                            Text(
                                                                text = u,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (isSel) OnGold else Slate100,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(3 - rowUsines.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showCustomUsine = !showCustomUsine },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Amber500.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Text(
                                            text = if (showCustomUsine) "Fermer usine libre" else "+ Autre usine",
                                            color = Amber300,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    AnimatedVisibility(visible = showCustomUsine, enter = expandVertically(), exit = shrinkVertically()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ClearableOutlinedTextField(
                                                value = customUsineInput,
                                                onValueChange = { customUsineInput = it },
                                                label = { Text("Nom usine") },
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    if (customUsineInput.isNotBlank()) {
                                                        selectedUsine = customUsineInput.trim().uppercase(Locale.ROOT)
                                                        showCustomUsine = false
                                                    }
                                                },
                                                modifier = Modifier.height(50.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                                            ) {
                                                Text("OK", fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }

                                ArticleLibreStep.STYLE -> {
                                    // MODEL NAME
                                    WizardSectionLabel("NOM DU MODÈLE (OPTIONNEL)", Amber400)
                                    ClearableOutlinedTextField(
                                        value = modelName,
                                        onValueChange = { modelName = it },
                                        label = { Text("Nom modèle (ex: ARBERO, LUNA, MARBRE)") },
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_model_name_input")
                                    )

                                    // FINITION MULTI-SELECT
                                    WizardSectionLabel("FINITION (MULTI-CHOIX)", Purple300)
                                    val activeFinList = splitFinitions(selectedFinition).map { normalizeSearchText(it) }.toSet()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        availableFinitions.chunked(3).forEach { rowFins ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowFins.forEach { fin ->
                                                    val isSel = normalizeSearchText(fin) in activeFinList
                                                    Surface(
                                                        onClick = { selectedFinition = toggleFinitionSelection(selectedFinition, fin) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(40.dp)
                                                            .testTag("guided_fin_${normalizeSearchText(fin).replace(" ", "_")}"),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (isSel) Purple500 else Slate900,
                                                        border = BorderStroke(if (isSel) 1.6.dp else 1.dp, if (isSel) Purple300 else Slate700)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                            Text(
                                                                text = if (isSel) "✓ $fin" else fin,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (isSel) OnDark else Slate100,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(3 - rowFins.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }

                                    // FULL COLOR PALETTE
                                    WizardSectionLabel("COULEUR DU CARREAU", Cyan400)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        POS_COLOR_OPTIONS.chunked(colorCols).forEach { rowColors ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowColors.forEach { opt ->
                                                    val isSel = selectedColorName.equals(opt.label, ignoreCase = true)
                                                    val dotColor = remember(opt.hex) {
                                                        runCatching { Color(android.graphics.Color.parseColor(opt.hex)) }.getOrDefault(Slate400)
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            if (isSel) {
                                                                selectedColorName = ""
                                                                selectedColorHex = "#94A3B8"
                                                            } else {
                                                                selectedColorName = opt.label
                                                                selectedColorHex = opt.hex
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(44.dp)
                                                            .testTag("guided_color_${normalizeSearchText(opt.label).replace(" ", "_")}"),
                                                        shape = RoundedCornerShape(11.dp),
                                                        color = if (isSel) Cyan950 else Slate900,
                                                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) Cyan400 else Slate700)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.Center
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(14.dp)
                                                                    .clip(CircleShape)
                                                                    .background(dotColor)
                                                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = opt.label,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (isSel) Cyan300 else Slate100,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                repeat(colorCols - rowColors.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }

                                ArticleLibreStep.QUANTITE_PRIX -> {
                                    // SALE MODE TABS (m² / Cartons / Pièce)
                                    val modes = buildList {
                                        add(MetrageMode.M2 to "Surface (m²)")
                                        if (!isExactM2Colisage) add(MetrageMode.CARTONS to "Cartons")
                                        if (isPieceEligibleTileDimension(selectedDimension)) add(MetrageMode.PIECE to "Pièces")
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        modes.forEach { (mode, label) ->
                                            val isSel = metrageMode == mode
                                            Surface(
                                                onClick = {
                                                    metrageMode = mode
                                                    activeNumTarget = ArticleNumTarget.METRAGE
                                                    metragePristine = true
                                                    showStep3Keypad = true
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .testTag("guided_mode_${mode.name.lowercase(Locale.ROOT)}"),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSel) Cyan500 else Slate900,
                                                border = BorderStroke(1.2.dp, if (isSel) Cyan300 else Slate700)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSel) OnGold else Slate200,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // QUANTITY + UNIT PRICE DISPLAY FIELDS
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val qtyLabel = when (metrageMode) {
                                            MetrageMode.M2 -> "Surface voulue"
                                            MetrageMode.CARTONS -> "Cartons"
                                            MetrageMode.PIECE -> "Pièces"
                                        }
                                        val qtySuffix = when (metrageMode) {
                                            MetrageMode.M2 -> "m²"
                                            MetrageMode.CARTONS -> "crt"
                                            MetrageMode.PIECE -> "pcs"
                                        }
                                        NumericDisplayField(
                                            label = qtyLabel,
                                            value = metrageInputStr,
                                            isActive = showStep3Keypad && activeNumTarget == ArticleNumTarget.METRAGE,
                                            onSelect = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                activeNumTarget = ArticleNumTarget.METRAGE
                                                showStep3Keypad = true
                                            },
                                            suffix = qtySuffix,
                                            accentColor = Cyan400,
                                            compact = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "guided_qty_field"
                                        )
                                        NumericDisplayField(
                                            label = "Prix Unitaire",
                                            value = priceInputStr,
                                            isActive = showStep3Keypad && activeNumTarget == ArticleNumTarget.PRICE,
                                            onSelect = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                activeNumTarget = ArticleNumTarget.PRICE
                                                showStep3Keypad = true
                                            },
                                            suffix = if (metrageMode == MetrageMode.PIECE) "DA/pc" else "DA/m²",
                                            accentColor = Emerald400,
                                            compact = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "guided_price_field"
                                        )
                                    }

                                    // Quick Price Hints for the chosen format
                                    if (priceHints.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            priceHints.take(4).forEach { hint ->
                                                val hintStr = hint.toInt().toString()
                                                val isSel = kotlin.math.abs(unitPrice - hint) < 0.5
                                                Surface(
                                                    onClick = {
                                                        priceInputStr = hintStr
                                                        pricePristine = false
                                                    },
                                                    modifier = Modifier.weight(1f).height(34.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isSel) Emerald950 else Navy900,
                                                    border = BorderStroke(1.dp, if (isSel) Emerald400 else Slate700)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "$hintStr DA",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isSel) Emerald300 else Slate200,
                                                            fontWeight = FontWeight.Black,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // LARGE, CRYSTAL-CLEAR CALCULATION RESULT HERO CARD (Section 3 Prix)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guided_step3_result_card"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = Amber950,
                                        border = BorderStroke(2.dp, Amber500)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1.1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                val primaryQtyText = when {
                                                    metrageMode == MetrageMode.PIECE && isPieceEligibleFormat ->
                                                        "$computedPieces pc"
                                                    isExactM2Colisage ->
                                                        "${formatM2(computedDeliveredM2)} m²"
                                                    else ->
                                                        "$computedCartons Cartons"
                                                }
                                                val subSurfaceText = when {
                                                    metrageMode == MetrageMode.PIECE && isPieceEligibleFormat ->
                                                        "Surface : ${formatM2(computedDeliveredM2)} m²"
                                                    isExactM2Colisage ->
                                                        "Métrage exact (sans carton)"
                                                    else ->
                                                        "Surface : ${formatM2(computedDeliveredM2)} m² (${formatM2(effectiveColisage)}/crt)"
                                                }
                                                Text(
                                                    text = primaryQtyText,
                                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontFeatureSettings = "tnum"),
                                                    color = Amber400,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = subSurfaceText,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = Slate100,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "TOTAL À PAYER",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Slate400,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Text(
                                                    text = formatDa(computedTotalDa),
                                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, fontFeatureSettings = "tnum"),
                                                    color = Emerald400,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    // Compact Non-IME Numeric Keypad
                                    AnimatedVisibility(visible = showStep3Keypad, enter = expandVertically(), exit = shrinkVertically()) {
                                        val isQtyTarget = activeNumTarget == ArticleNumTarget.METRAGE
                                        val allowDec = isQtyTarget && metrageMode == MetrageMode.M2
                                        val chips = if (isQtyTarget) {
                                            listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+25" to 25.0)
                                        } else {
                                            listOf("-50" to -50.0, "+50" to 50.0, "+100" to 100.0, "+200" to 200.0)
                                        }
                                        NonImeNumericKeypad(
                                            onKeyPress = { key ->
                                                if (isQtyTarget) {
                                                    val (next, p) = applyKeypadInput(metrageInputStr, key, allowDecimal = allowDec, isPristine = metragePristine)
                                                    metrageInputStr = next
                                                    metragePristine = p
                                                } else {
                                                    val (next, p) = applyKeypadInput(priceInputStr, key, allowDecimal = false, isPristine = pricePristine)
                                                    priceInputStr = next
                                                    pricePristine = p
                                                }
                                            },
                                            onValidate = {
                                                if (isQtyTarget) {
                                                    activeNumTarget = ArticleNumTarget.PRICE
                                                    pricePristine = true
                                                } else {
                                                    showStep3Keypad = false
                                                }
                                            },
                                            validateLabel = if (isQtyTarget) "Prix →" else "OK",
                                            allowDecimal = allowDec,
                                            quickChips = chips,
                                            onQuickDelta = { delta ->
                                                if (isQtyTarget) {
                                                    metrageInputStr = applyKeypadQuickDelta(metrageInputStr, delta, allowDecimal = allowDec)
                                                    metragePristine = false
                                                } else {
                                                    priceInputStr = applyKeypadQuickDelta(priceInputStr, delta, allowDecimal = false)
                                                    pricePristine = false
                                                }
                                            },
                                            accentColor = if (isQtyTarget) Cyan500 else Emerald500,
                                            compact = true,
                                            ultraCompact = isCompactH
                                        )
                                    }
                                }
                            }
                        }

                        // 3. ALWAYS-PINNED BOTTOM DOCK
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
                                // Live calculation preview strip (visible on all steps, enlarged for instant reading)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(11.dp),
                                    color = Yellow950,
                                    border = BorderStroke(1.3.dp, Amber500)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val summaryLeft = when {
                                            metrageMode == MetrageMode.PIECE && isPieceEligibleFormat ->
                                                "$computedPieces pc (${formatM2(computedDeliveredM2)} m²)"
                                            isExactM2Colisage ->
                                                "${formatM2(computedDeliveredM2)} m² exact"
                                            else ->
                                                "$computedCartons Cartons • ${formatM2(computedDeliveredM2)} m²"
                                        }
                                        Text(
                                            text = summaryLeft,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Yellow300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatDa(computedTotalDa),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Amber400,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (currentStep.index > 0) {
                                        OutlinedButton(
                                            onClick = { currentStep = ArticleLibreStep.entries[currentStep.index - 1] },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("guided_back_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, Slate700),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = Slate200, modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    if (currentStep != ArticleLibreStep.QUANTITE_PRIX) {
                                        Button(
                                            onClick = {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                currentStep = ArticleLibreStep.entries[currentStep.index + 1]
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("guided_next_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                                        ) {
                                            Text(
                                                text = if (currentStep == ArticleLibreStep.FORMAT_USINE) "Suivant : Modèle & Couleur" else "Suivant : Quantité & Prix",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { buildPayloadAndSubmit(openAccessoriesAfter = true) },
                                            enabled = canSubmit,
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .height(48.dp)
                                                .testTag("guided_add_and_acc_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.4.dp, Cyan400),
                                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Cyan950, contentColor = Cyan300),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("+ Access.", fontWeight = FontWeight.Black, maxLines = 1)
                                        }

                                        Button(
                                            onClick = { buildPayloadAndSubmit(openAccessoriesAfter = false) },
                                            enabled = canSubmit,
                                            modifier = Modifier
                                                .weight(1.5f)
                                                .height(48.dp)
                                                .testTag("guided_confirm_add_btn"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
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
}

@Composable
private fun WizardSectionLabel(title: String, accentColor: Color) {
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
            letterSpacing = 0.6.sp,
            textAlign = TextAlign.Start
        )
    }
}
