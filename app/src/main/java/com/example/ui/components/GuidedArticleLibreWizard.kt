// Casaceram POS
package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo950
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow400
import com.example.ui.theme.Yellow950
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.round

enum class ArticleLibreStep(val index: Int, val shortLabel: String, val title: String) {
    DIMENSION(0, "1.Dim", "Choisir la Dimension"),
    USINE(1, "2.Usine", "Choisir l'Usine"),
    COLISAGE(2, "3.m²/C", "m² par Carton (Colisage)"),
    FINITION(3, "4.Fin.", "Choisir la Finition"),
    NOM(4, "5.Nom", "Nom du Modèle & Couleur"),
    METRAGE(5, "6.Métr.", "Métrage ou Cartons voulu"),
    PRIX(6, "7.Prix", "Prix unitaire (DA)"),
    RESUME(7, "8.Résumé", "Vérification & Validation")
}

private enum class MetrageMode { M2, CARTONS, PIECE }

/**
 * Step-by-step guided Article Libre wizard.
 * Preserves ALL user inputs across step jumps & back navigation so the seller can edit
 * any earlier field (Dimension, Usine, Colisage, Finition, Nom, Métrage, Prix) without losing anything.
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
    var currentStep by remember { mutableStateOf(ArticleLibreStep.DIMENSION) }
    var highestStepReached by remember { mutableStateOf(ArticleLibreStep.DIMENSION) }
    var returnToSummaryAfterEdit by remember { mutableStateOf(false) }

    // Persistent form state across all steps (never cleared when navigating back)
    var selectedDimension by remember { mutableStateOf("") }
    var customDimensionInput by remember { mutableStateOf("") }
    var showCustomDimension by remember { mutableStateOf(false) }

    var selectedUsine by remember { mutableStateOf("") }
    var usineSearchQuery by remember { mutableStateOf("") }
    var customUsineInput by remember { mutableStateOf("") }
    var showCustomUsine by remember { mutableStateOf(false) }

    var colisageM2Str by remember { mutableStateOf("") }
    var isExactM2Colisage by remember { mutableStateOf(false) }
    var showCustomColisageKeypad by remember { mutableStateOf(false) }
    var colisagePristine by remember { mutableStateOf(true) }

    var selectedFinition by remember { mutableStateOf("") }

    var modelName by remember { mutableStateOf("") }
    var selectedColorName by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf("#94A3B8") }

    var metrageMode by remember { mutableStateOf(MetrageMode.M2) }
    var metrageInputStr by remember { mutableStateOf("") }
    var metragePristine by remember { mutableStateOf(true) }

    var priceInputStr by remember { mutableStateOf("") }
    var pricePristine by remember { mutableStateOf(true) }

    // Normalized option lists
    val availableDimensions = remember(dimensions) {
        val accessoryDims = setOf("8/33", "8/45", "8/60", "9/45", "10/60", "10/30", "7/60")
        val primary = POS_DIMENSIONS_ORDER.filter { normalizeDimensionKey(it) !in accessoryDims }
        val extras = dimensions
            .filter { it != "Toutes" && it.isNotBlank() && normalizeDimensionKey(it) !in accessoryDims }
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

    // Derived live math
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
            // Par Surface (m²) rounded up to whole cartons
            computedCartons = if (rawMetrageNum > 0.0) ceil(rawMetrageNum / effectiveColisage).toInt().coerceAtLeast(1) else 0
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
        )
    }

    fun navigateTo(step: ArticleLibreStep, returningToSummary: Boolean = false) {
        currentStep = step
        if (step.index > highestStepReached.index) {
            highestStepReached = step
        }
        returnToSummaryAfterEdit = returningToSummary
    }

    fun advanceFrom(step: ArticleLibreStep) {
        if (returnToSummaryAfterEdit && step != ArticleLibreStep.RESUME) {
            returnToSummaryAfterEdit = false
            currentStep = ArticleLibreStep.RESUME
            return
        }
        val next = ArticleLibreStep.entries.getOrNull(step.index + 1) ?: ArticleLibreStep.RESUME
        navigateTo(next, returningToSummary = false)
    }

    fun stepBack() {
        if (returnToSummaryAfterEdit) {
            returnToSummaryAfterEdit = false
            currentStep = ArticleLibreStep.RESUME
            return
        }
        if (currentStep.index > 0) {
            currentStep = ArticleLibreStep.entries[currentStep.index - 1]
        } else {
            onDismiss()
        }
    }

    fun buildPayloadAndSubmit(openAccessoriesAfter: Boolean) {
        val isPieceSale = metrageMode == MetrageMode.PIECE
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
            onAddAndOpenAccessories(
                product,
                computedCartons,
                computedPieces,
                computedDeliveredM2,
                unitPrice,
                prixPc,
                context
            )
        } else {
            onAddToCart(
                product,
                computedCartons,
                computedPieces,
                computedDeliveredM2,
                unitPrice,
                prixPc,
                context
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { stepBack() }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("guided_tile_wizard"),
            shape = RoundedCornerShape(22.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, Amber500.copy(alpha = 0.55f)),
            shadowElevation = 12.dp
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactH = maxHeight < 640.dp
                val isWide = maxWidth >= 560.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (isCompactH) 8.dp else 10.dp),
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
                                    if (currentStep != ArticleLibreStep.DIMENSION || returnToSummaryAfterEdit) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Slate850,
                                            border = BorderStroke(1.dp, Slate700),
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { stepBack() }
                                                .testTag("guided_back_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Retour étape précédente",
                                                    tint = Slate100,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Amber950,
                                            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.6f)),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = Amber400,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ARTICLE LIBRE GUIDÉ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Amber400,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = currentStep.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Slate100,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

                            // Clickable Stepper Pills — jump back or forward to any reached step without losing data
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(ArticleLibreStep.entries) { step ->
                                    val isCurrent = step == currentStep
                                    val isReached = step.index <= highestStepReached.index
                                    val hasVal = when (step) {
                                        ArticleLibreStep.DIMENSION -> selectedDimension.isNotBlank()
                                        ArticleLibreStep.USINE -> isReached && step != currentStep
                                        ArticleLibreStep.COLISAGE -> colisageM2Str.isNotBlank() || isExactM2Colisage
                                        ArticleLibreStep.FINITION -> isReached && step != currentStep
                                        ArticleLibreStep.NOM -> modelName.isNotBlank()
                                        ArticleLibreStep.METRAGE -> rawMetrageNum > 0.0
                                        ArticleLibreStep.PRIX -> unitPrice > 0.0
                                        ArticleLibreStep.RESUME -> highestStepReached == ArticleLibreStep.RESUME
                                    }
                                    val bg = when {
                                        isCurrent -> Amber500
                                        hasVal -> Emerald950
                                        isReached -> Slate850
                                        else -> Slate900
                                    }
                                    val fg = when {
                                        isCurrent -> OnGold
                                        hasVal -> Emerald300
                                        isReached -> Slate200
                                        else -> Slate500
                                    }
                                    val border = when {
                                        isCurrent -> Amber400
                                        hasVal -> Emerald500.copy(alpha = 0.55f)
                                        else -> Slate800
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = bg,
                                        border = BorderStroke(1.dp, border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = isReached || step == currentStep) {
                                                currentStep = step
                                                returnToSummaryAfterEdit = false
                                            }
                                            .testTag("guided_step_pill_${step.name.lowercase(Locale.ROOT)}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (hasVal && !isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Emerald400,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = step.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = fg,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Live Progressive Designation Banner
                            if (selectedDimension.isNotBlank() || selectedUsine.isNotBlank() || modelName.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Slate900,
                                    border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "DÉSIGNATION EN COURS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                color = Cyan400,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = liveDesignation.ifBlank { selectedDimension },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Slate100,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("guided_live_designation")
                                            )
                                        }
                                        if (computedTotalDa > 0.0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Yellow950,
                                                border = BorderStroke(1.dp, BannerGold.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = formatDa(computedTotalDa),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = BannerGold,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Step Body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (currentStep) {
                            ArticleLibreStep.DIMENSION -> {
                                GuidedDimensionStep(
                                    dimensions = availableDimensions,
                                    selectedDimension = selectedDimension,
                                    showCustomInput = showCustomDimension,
                                    customInput = customDimensionInput,
                                    onToggleCustom = { showCustomDimension = !showCustomDimension },
                                    onCustomInputChange = { customDimensionInput = it },
                                    isWide = isWide,
                                    onSelectDimension = { dim ->
                                        val prevNorm = normalizeDimensionKey(selectedDimension)
                                        val nextNorm = normalizeDimensionKey(dim)
                                        selectedDimension = formatDimensionSlash(dim).ifBlank { dim.trim() }
                                        // Update colisage default only if dimension actually changed & no custom value entered yet
                                        if (prevNorm != nextNorm && colisageM2Str.isBlank() && !isExactM2Colisage) {
                                            val firstPreset = resolveColisagePresetsForDimension(selectedDimension, products).firstOrNull()
                                            if (firstPreset != null) {
                                                colisageM2Str = formatM2(firstPreset)
                                            }
                                        }
                                        if (!isPieceEligibleTileDimension(selectedDimension) && metrageMode == MetrageMode.PIECE) {
                                            metrageMode = MetrageMode.M2
                                        }
                                        advanceFrom(ArticleLibreStep.DIMENSION)
                                    }
                                )
                            }

                            ArticleLibreStep.USINE -> {
                                GuidedUsineStep(
                                    usines = availableUsines,
                                    selectedUsine = selectedUsine,
                                    searchQuery = usineSearchQuery,
                                    onSearchQueryChange = { usineSearchQuery = it },
                                    showCustomInput = showCustomUsine,
                                    customInput = customUsineInput,
                                    onToggleCustom = { showCustomUsine = !showCustomUsine },
                                    onCustomInputChange = { customUsineInput = it },
                                    isWide = isWide,
                                    onSelectUsine = { u ->
                                        selectedUsine = u.trim()
                                        advanceFrom(ArticleLibreStep.USINE)
                                    }
                                )
                            }

                            ArticleLibreStep.COLISAGE -> {
                                GuidedColisageStep(
                                    dimension = selectedDimension,
                                    presets = colisagePresets,
                                    colisageM2Str = colisageM2Str,
                                    isExactM2 = isExactM2Colisage,
                                    isPieceMode = metrageMode == MetrageMode.PIECE,
                                    showCustomKeypad = showCustomColisageKeypad,
                                    onSelectPreset = { preset ->
                                        isExactM2Colisage = false
                                        colisageM2Str = formatM2(preset)
                                        colisagePristine = true
                                        showCustomColisageKeypad = false
                                        if (metrageMode == MetrageMode.PIECE) metrageMode = MetrageMode.M2
                                        advanceFrom(ArticleLibreStep.COLISAGE)
                                    },
                                    onSelectExactM2 = {
                                        isExactM2Colisage = true
                                        colisageM2Str = "1"
                                        colisagePristine = true
                                        showCustomColisageKeypad = false
                                        metrageMode = MetrageMode.M2
                                        advanceFrom(ArticleLibreStep.COLISAGE)
                                    },
                                    onSelectPieceMode = {
                                        isExactM2Colisage = false
                                        colisageM2Str = "1"
                                        colisagePristine = true
                                        showCustomColisageKeypad = false
                                        metrageMode = MetrageMode.PIECE
                                        advanceFrom(ArticleLibreStep.COLISAGE)
                                    },
                                    onToggleCustomKeypad = {
                                        showCustomColisageKeypad = true
                                        isExactM2Colisage = false
                                        colisagePristine = true
                                    },
                                    onKeypadPress = { key ->
                                        val (next, nextPristine) = applyKeypadInput(
                                            current = colisageM2Str,
                                            key = key,
                                            allowDecimal = true,
                                            isPristine = colisagePristine
                                        )
                                        colisageM2Str = next
                                        colisagePristine = nextPristine
                                    },
                                    onConfirmCustom = {
                                        val parsed = colisageM2Str.replace(',', '.').toDoubleOrNull() ?: 0.0
                                        if (parsed > 0.01) {
                                            isExactM2Colisage = false
                                            advanceFrom(ArticleLibreStep.COLISAGE)
                                        }
                                    },
                                    compactKeypad = isCompactH,
                                    returnToSummary = returnToSummaryAfterEdit
                                )
                            }

                            ArticleLibreStep.FINITION -> {
                                GuidedFinitionStep(
                                    finitions = availableFinitions,
                                    selectedFinition = selectedFinition,
                                    isWide = isWide,
                                    returnToSummary = returnToSummaryAfterEdit,
                                    onToggleFinition = { fin ->
                                        selectedFinition = toggleFinitionSelection(selectedFinition, fin)
                                    },
                                    onClearAndContinue = {
                                        selectedFinition = ""
                                        advanceFrom(ArticleLibreStep.FINITION)
                                    },
                                    onContinue = {
                                        advanceFrom(ArticleLibreStep.FINITION)
                                    }
                                )
                            }

                            ArticleLibreStep.NOM -> {
                                GuidedModelNameStep(
                                    dimension = selectedDimension,
                                    usine = selectedUsine,
                                    finition = selectedFinition,
                                    modelName = modelName,
                                    onModelNameChange = { modelName = it },
                                    selectedColorName = selectedColorName,
                                    onSelectColor = { label, hex ->
                                        if (selectedColorName == label) {
                                            selectedColorName = ""
                                            selectedColorHex = "#94A3B8"
                                        } else {
                                            selectedColorName = label
                                            selectedColorHex = hex
                                        }
                                    },
                                    returnToSummary = returnToSummaryAfterEdit,
                                    onNext = { advanceFrom(ArticleLibreStep.NOM) }
                                )
                            }

                            ArticleLibreStep.METRAGE -> {
                                GuidedMetrageStep(
                                    dimension = selectedDimension,
                                    effectiveColisage = effectiveColisage,
                                    isExactM2Colisage = isExactM2Colisage,
                                    isPieceEligible = isPieceEligibleFormat,
                                    metrageMode = metrageMode,
                                    onChangeMode = { newMode ->
                                        metrageMode = newMode
                                        metragePristine = true
                                    },
                                    metrageInputStr = metrageInputStr,
                                    computedCartons = computedCartons,
                                    computedPieces = computedPieces,
                                    computedDeliveredM2 = computedDeliveredM2,
                                    onKeyPress = { key ->
                                        val allowDec = metrageMode == MetrageMode.M2
                                        val (next, nextPristine) = applyKeypadInput(
                                            current = metrageInputStr,
                                            key = key,
                                            allowDecimal = allowDec,
                                            isPristine = metragePristine
                                        )
                                        metrageInputStr = next
                                        metragePristine = nextPristine
                                    },
                                    onQuickDelta = { delta ->
                                        val allowDec = metrageMode == MetrageMode.M2
                                        metrageInputStr = applyKeypadQuickDelta(metrageInputStr, delta, allowDec)
                                        metragePristine = false
                                    },
                                    onClear = {
                                        metrageInputStr = ""
                                        metragePristine = false
                                    },
                                    onApplyCartonsDirect = { cartonsChoice ->
                                        metrageMode = MetrageMode.CARTONS
                                        metrageInputStr = cartonsChoice.toString()
                                        metragePristine = false
                                    },
                                    compactKeypad = isCompactH,
                                    returnToSummary = returnToSummaryAfterEdit,
                                    onNext = {
                                        if (rawMetrageNum > 0.0) {
                                            advanceFrom(ArticleLibreStep.METRAGE)
                                        }
                                    }
                                )
                            }

                            ArticleLibreStep.PRIX -> {
                                GuidedPrixStep(
                                    isPieceMode = metrageMode == MetrageMode.PIECE && isPieceEligibleFormat,
                                    priceInputStr = priceInputStr,
                                    priceHints = priceHints,
                                    computedDeliveredM2 = computedDeliveredM2,
                                    computedCartons = computedCartons,
                                    computedPieces = computedPieces,
                                    computedTotalDa = computedTotalDa,
                                    onSelectPriceHint = { hint ->
                                        priceInputStr = hint.toInt().toString()
                                        pricePristine = true
                                    },
                                    onKeyPress = { key ->
                                        val (next, nextPristine) = applyKeypadInput(
                                            current = priceInputStr,
                                            key = key,
                                            allowDecimal = false,
                                            isPristine = pricePristine
                                        )
                                        priceInputStr = next
                                        pricePristine = nextPristine
                                    },
                                    onQuickDelta = { delta ->
                                        priceInputStr = applyKeypadQuickDelta(priceInputStr, delta, false)
                                        pricePristine = false
                                    },
                                    onClear = {
                                        priceInputStr = ""
                                        pricePristine = false
                                    },
                                    compactKeypad = isCompactH,
                                    returnToSummary = returnToSummaryAfterEdit,
                                    onNext = {
                                        if (unitPrice > 0.0) {
                                            advanceFrom(ArticleLibreStep.PRIX)
                                        }
                                    }
                                )
                            }

                            ArticleLibreStep.RESUME -> {
                                GuidedResumeStep(
                                    designation = liveDesignation,
                                    dimension = selectedDimension,
                                    usine = selectedUsine,
                                    colisageDisplay = when {
                                        metrageMode == MetrageMode.PIECE -> "Vente par pièce (unitaire)"
                                        isExactM2Colisage -> "m² exact (sans carton)"
                                        else -> "${formatM2(effectiveColisage)} m² / carton"
                                    },
                                    finition = selectedFinition.ifBlank { "Aucune" },
                                    modelName = modelName.ifBlank { "—" },
                                    colorName = selectedColorName.ifBlank { "Aucune" },
                                    metrageSummary = when {
                                        metrageMode == MetrageMode.PIECE && isPieceEligibleFormat ->
                                            "$computedPieces pièce(s) (≈ ${formatM2(computedDeliveredM2)} m²)"
                                        isExactM2Colisage ->
                                            "${formatM2(computedDeliveredM2)} m² exact"
                                        else ->
                                            "$computedCartons carton(s) → ${formatM2(computedDeliveredM2)} m²"
                                    },
                                    priceSummary = if (metrageMode == MetrageMode.PIECE && isPieceEligibleFormat) {
                                        "${formatDa(unitPrice)} / pièce"
                                    } else {
                                        "${formatDa(unitPrice)} / m²"
                                    },
                                    totalDa = computedTotalDa,
                                    canSubmit = rawMetrageNum > 0.0 && unitPrice > 0.0 && selectedDimension.isNotBlank(),
                                    onEditStep = { step ->
                                        navigateTo(step, returningToSummary = true)
                                    },
                                    onAddToCart = { buildPayloadAndSubmit(openAccessoriesAfter = false) },
                                    onAddAndOpenAccessories = { buildPayloadAndSubmit(openAccessoriesAfter = true) }
                                )
                            }
                        }
                    }

                    // Return-to-summary floating shortcut bar if editing an earlier step from Résumé
                    if (returnToSummaryAfterEdit && currentStep != ArticleLibreStep.RESUME) {
                        Surface(
                            color = Navy900,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Vos autres choix sont conservés",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Emerald300,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        returnToSummaryAfterEdit = false
                                        currentStep = ArticleLibreStep.RESUME
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Emerald500,
                                        contentColor = OnDark
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("guided_return_resume_btn")
                                ) {
                                    Text("Retour au Résumé ✓", fontWeight = FontWeight.Black)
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
private fun GuidedDimensionStep(
    dimensions: List<String>,
    selectedDimension: String,
    showCustomInput: Boolean,
    customInput: String,
    onToggleCustom: () -> Unit,
    onCustomInputChange: (String) -> Unit,
    isWide: Boolean,
    onSelectDimension: (String) -> Unit
) {
    val cols = if (isWide) 4 else 3
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Tapez simplement la dimension du carreau :",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate400,
            fontWeight = FontWeight.SemiBold
        )

        dimensions.chunked(cols).forEach { rowDims ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowDims.forEach { dim ->
                    val isSel = normalizeDimensionKey(selectedDimension) == normalizeDimensionKey(dim)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDimension(dim) }
                            .testTag("guided_dim_${normalizeDimensionKey(dim).replace("/", "_")}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) Cyan500 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.2.dp,
                            color = if (isSel) Cyan300 else Slate700
                        ),
                        shadowElevation = if (isSel) 4.dp else 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = dim,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSel) OnGold else Slate100,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                repeat(cols - rowDims.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Custom dimension option
        OutlinedButton(
            onClick = onToggleCustom,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("guided_dim_custom_toggle"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, Amber500.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Amber950.copy(alpha = 0.45f),
                contentColor = Amber300
            )
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Autre dimension (saisir manuellement)", fontWeight = FontWeight.Bold)
        }

        if (showCustomInput) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClearableOutlinedTextField(
                    value = customInput,
                    onValueChange = onCustomInputChange,
                    label = { Text("Ex: 50/50, 75/75") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guided_dim_custom_input")
                )
                Button(
                    onClick = {
                        if (customInput.isNotBlank()) onSelectDimension(customInput)
                    },
                    enabled = customInput.isNotBlank(),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("guided_dim_custom_ok"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                ) {
                    Text("OK", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun GuidedUsineStep(
    usines: List<String>,
    selectedUsine: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    showCustomInput: Boolean,
    customInput: String,
    onToggleCustom: () -> Unit,
    onCustomInputChange: (String) -> Unit,
    isWide: Boolean,
    onSelectUsine: (String) -> Unit
) {
    val filteredUsines = remember(usines, searchQuery) {
        val q = normalizeSearchText(searchQuery)
        if (q.isBlank()) usines else usines.filter { normalizeSearchText(it).contains(q) }
    }
    val cols = if (isWide) 3 else 2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (usines.size > 6) {
            ClearableOutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Filtrer les usines enregistrées...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Amber400) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guided_usine_search")
            )
        }

        // Sans usine shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onSelectUsine("") },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("guided_usine_none"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Slate700),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Slate900,
                    contentColor = Slate200
                )
            ) {
                Text("Sans usine (Passer)", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onToggleCustom,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("guided_usine_custom_toggle"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Amber500.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Amber950.copy(alpha = 0.5f),
                    contentColor = Amber300
                )
            ) {
                Text("+ Autre usine", fontWeight = FontWeight.Black, maxLines = 1)
            }
        }

        if (showCustomInput) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClearableOutlinedTextField(
                    value = customInput,
                    onValueChange = onCustomInputChange,
                    label = { Text("Nom de l'usine") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guided_usine_custom_input")
                )
                Button(
                    onClick = { if (customInput.isNotBlank()) onSelectUsine(customInput) },
                    enabled = customInput.isNotBlank(),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("guided_usine_custom_ok"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                ) {
                    Text("OK", fontWeight = FontWeight.Black)
                }
            }
        }

        Text(
            text = "Usines enregistrées sur l'appareil (${filteredUsines.size}) :",
            style = MaterialTheme.typography.labelLarge,
            color = Slate400,
            fontWeight = FontWeight.Bold
        )

        filteredUsines.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { usine ->
                    val isSel = normalizeSearchText(selectedUsine) == normalizeSearchText(usine) && selectedUsine.isNotBlank()
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectUsine(usine) }
                            .testTag("guided_usine_${normalizeSearchText(usine).replace(" ", "_")}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) Amber500 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.2.dp,
                            color = if (isSel) Amber300 else Slate700
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Factory,
                                contentDescription = null,
                                tint = if (isSel) OnGold else Amber400,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = usine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSel) OnGold else Slate100,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(cols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GuidedColisageStep(
    dimension: String,
    presets: List<Double>,
    colisageM2Str: String,
    isExactM2: Boolean,
    isPieceMode: Boolean,
    showCustomKeypad: Boolean,
    onSelectPreset: (Double) -> Unit,
    onSelectExactM2: () -> Unit,
    onSelectPieceMode: () -> Unit,
    onToggleCustomKeypad: () -> Unit,
    onKeypadPress: (String) -> Unit,
    onConfirmCustom: () -> Unit,
    compactKeypad: Boolean,
    returnToSummary: Boolean
) {
    val parsed = colisageM2Str.replace(',', '.').toDoubleOrNull() ?: 0.0
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Choisissez le colisage pour le $dimension (m²/carton ou à la pièce) :",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate400,
            fontWeight = FontWeight.SemiBold
        )

        presets.chunked(3).forEach { rowVals ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowVals.forEach { preset ->
                    val label = formatM2(preset)
                    val isSel = !isExactM2 && !isPieceMode && !showCustomKeypad && kotlin.math.abs(parsed - preset) < 0.005
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPreset(preset) }
                            .testTag("guided_colisage_${label.replace(".", "_")}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) Cyan500 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.2.dp,
                            color = if (isSel) Cyan300 else Slate700
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$label m²",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSel) OnGold else Slate100,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "par carton",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) OnGold.copy(alpha = 0.8f) else Slate400
                            )
                        }
                    }
                }
                repeat(3 - rowVals.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Exact m² (1:1), À la Pièce, & Custom Colisage buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectExactM2() }
                    .testTag("guided_colisage_exact_m2"),
                shape = RoundedCornerShape(14.dp),
                color = if (isExactM2) Emerald500 else Emerald950,
                border = BorderStroke(1.3.dp, Emerald500.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "1 (m² exact)",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isExactM2) OnDark else Emerald300,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Sans carton",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isExactM2) OnDark.copy(alpha = 0.85f) else Slate400
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectPieceMode() }
                    .testTag("guided_colisage_piece_btn"),
                shape = RoundedCornerShape(14.dp),
                color = if (isPieceMode) Purple500 else Purple950,
                border = BorderStroke(1.3.dp, if (isPieceMode) Purple300 else Purple500.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "À la Pièce",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isPieceMode) OnDark else Purple300,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Vente / pièce",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPieceMode) OnDark.copy(alpha = 0.85f) else Slate400
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleCustomKeypad() }
                    .testTag("guided_colisage_custom_btn"),
                shape = RoundedCornerShape(14.dp),
                color = if (showCustomKeypad) Amber500 else Amber950,
                border = BorderStroke(1.3.dp, Amber500.copy(alpha = 0.75f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Autre valeur",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (showCustomKeypad) OnGold else Amber300,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Case libre m²/crt",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (showCustomKeypad) OnGold.copy(alpha = 0.8f) else Slate400
                    )
                }
            }
        }

        if (showCustomKeypad) {
            SuppressSystemSoftKeyboard(suppress = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericDisplayField(
                        label = "m² par Carton personnalisé",
                        value = colisageM2Str,
                        isActive = true,
                        onSelect = {},
                        suffix = "m²/crt",
                        placeholder = "Ex: 1.56",
                        accentColor = Amber400,
                        compact = compactKeypad,
                        testTag = "guided_colisage_custom_field"
                    )
                    NonImeNumericKeypad(
                        onKeyPress = onKeypadPress,
                        onValidate = onConfirmCustom,
                        allowDecimal = true,
                        validateLabel = if (returnToSummary) "Retour Résumé ✓" else "Suivant : Finition →",
                        accentColor = Amber500,
                        compact = compactKeypad
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedFinitionStep(
    finitions: List<String>,
    selectedFinition: String,
    isWide: Boolean,
    returnToSummary: Boolean,
    onToggleFinition: (String) -> Unit,
    onClearAndContinue: () -> Unit,
    onContinue: () -> Unit
) {
    val cols = if (isWide) 3 else 2
    val selectedSet = remember(selectedFinition) {
        splitFinitions(selectedFinition).map { normalizeSearchText(it) }.toSet()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Choisissez une ou plusieurs finitions (ex: Polie + Rectifié, Mat + Rectifié) :",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate400,
            fontWeight = FontWeight.SemiBold
        )

        finitions.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { fin ->
                    val isSel = normalizeSearchText(fin) in selectedSet
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFinition(fin) }
                            .testTag("guided_finition_${normalizeSearchText(fin).replace(" ", "_")}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) Purple500 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.2.dp,
                            color = if (isSel) Purple300 else Slate700
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = if (isSel) "✓ $fin" else fin,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSel) OnDark else Slate100,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(cols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (selectedFinition.isNotBlank()) {
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("guided_finition_next_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
            ) {
                Text(
                    text = if (returnToSummary) "Valider ($selectedFinition) ✓" else "Suivant : Nom ($selectedFinition) →",
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedButton(
            onClick = onClearAndContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("guided_finition_none"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, Slate700),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Slate900,
                contentColor = Slate200
            )
        ) {
            Text("Sans finition (Passer)", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GuidedModelNameStep(
    dimension: String,
    usine: String,
    finition: String,
    modelName: String,
    onModelNameChange: (String) -> Unit,
    selectedColorName: String,
    onSelectColor: (String, String) -> Unit,
    returnToSummary: Boolean,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Recap of already assisted parts
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Cyan950.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Déjà rempli automatiquement :",
                    style = MaterialTheme.typography.labelSmall,
                    color = Cyan300,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dimension.isNotBlank()) MiniBadge(text = dimension, bg = Cyan500, fg = OnGold)
                    if (usine.isNotBlank()) MiniBadge(text = usine, bg = Amber500, fg = OnGold)
                    if (finition.isNotBlank()) MiniBadge(text = finition, bg = Purple500, fg = OnDark)
                }
            }
        }

        Text(
            text = "Tapez uniquement le nom du modèle (le clavier texte s'ouvre directement) :",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate200,
            fontWeight = FontWeight.Bold
        )

        // Direct system text keyboard — NO SuppressSystemSoftKeyboard
        ClearableOutlinedTextField(
            value = modelName,
            onValueChange = onModelNameChange,
            label = { Text("Nom du modèle (ex: ARBERO BLEU, NOOR CREMA)") },
            placeholder = { Text("Ex: LUNA BEIGE, MARBRE GRIS...") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guided_name_input")
        )

        // Optional quick color picker (powers smart matching in Accessoire Libre!)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Couleur dominante (optionnel — aide à proposer la plinthe/courdon assorti) :",
                style = MaterialTheme.typography.labelMedium,
                color = Slate400,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(POS_COLOR_OPTIONS) { opt ->
                    val isSel = selectedColorName == opt.label
                    val dotColor = remember(opt.hex) {
                        runCatching { Color(android.graphics.Color.parseColor(opt.hex)) }.getOrDefault(Slate400)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) Cyan950 else Slate900,
                        border = BorderStroke(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) Cyan400 else Slate700
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectColor(opt.label, opt.hex) }
                            .testTag("guided_color_${normalizeSearchText(opt.label).replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) Cyan300 else Slate200,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("guided_name_next_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald500,
                contentColor = OnDark
            )
        ) {
            Text(
                text = if (returnToSummary) "Enregistrer & Retour au Résumé ✓" else "Suivant : Métrage voulu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
            if (!returnToSummary) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun GuidedMetrageStep(
    dimension: String,
    effectiveColisage: Double,
    isExactM2Colisage: Boolean,
    isPieceEligible: Boolean,
    metrageMode: MetrageMode,
    onChangeMode: (MetrageMode) -> Unit,
    metrageInputStr: String,
    computedCartons: Int,
    computedPieces: Int,
    computedDeliveredM2: Double,
    onKeyPress: (String) -> Unit,
    onQuickDelta: (Double) -> Unit,
    onClear: () -> Unit,
    onApplyCartonsDirect: (Int) -> Unit,
    compactKeypad: Boolean,
    returnToSummary: Boolean,
    onNext: () -> Unit
) {
    SuppressSystemSoftKeyboard(suppress = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Clear Mode Selector (Surface m² / Cartons / Pièces for 120/60, 80/80, 45/90)
            if (!isExactM2Colisage || isPieceEligible) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeTogglePill(
                        label = "Surface (m²)",
                        selected = metrageMode == MetrageMode.M2,
                        activeColor = Cyan500,
                        onClick = { onChangeMode(MetrageMode.M2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guided_mode_m2")
                    )
                    if (!isExactM2Colisage) {
                        ModeTogglePill(
                            label = "Cartons",
                            selected = metrageMode == MetrageMode.CARTONS,
                            activeColor = Amber500,
                            onClick = { onChangeMode(MetrageMode.CARTONS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guided_mode_cartons")
                        )
                    }
                    if (isPieceEligible) {
                        ModeTogglePill(
                            label = "Pièces",
                            selected = metrageMode == MetrageMode.PIECE,
                            activeColor = Purple500,
                            onClick = { onChangeMode(MetrageMode.PIECE) },
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("guided_mode_pieces")
                        )
                    }
                }
            }

            val (fieldLabel, suffix, accent) = when {
                metrageMode == MetrageMode.PIECE && isPieceEligible -> Triple("Nombre de pièces ($dimension)", "pcs", Purple400)
                metrageMode == MetrageMode.CARTONS && !isExactM2Colisage -> Triple("Nombre de cartons", "crt", Amber400)
                else -> Triple("Métrage voulu", "m²", Cyan400)
            }

            NumericDisplayField(
                label = fieldLabel,
                value = metrageInputStr,
                isActive = true,
                onSelect = {},
                suffix = suffix,
                placeholder = "0",
                accentColor = accent,
                onClear = onClear,
                compact = compactKeypad,
                testTag = "guided_metrage_field"
            )

            // Prominent Ideal Cartons Hero Readout (impossible to miss when typing m²)
            val showIdealCartonHero = !isExactM2Colisage && metrageMode != MetrageMode.PIECE
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guided_ideal_cartons_card"),
                shape = RoundedCornerShape(14.dp),
                color = if (showIdealCartonHero && computedCartons > 0) Amber950.copy(alpha = 0.72f) else Slate900,
                border = BorderStroke(
                    width = if (showIdealCartonHero && computedCartons > 0) 1.8.dp else 1.dp,
                    color = if (showIdealCartonHero && computedCartons > 0) Amber500 else Slate800
                )
            ) {
                if (showIdealCartonHero) {
                    val requestedM2 = metrageInputStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val lowerCrt = (computedCartons - 1).coerceAtLeast(1)
                    val lowerM2 = kotlin.math.round(lowerCrt * effectiveColisage * 100.0) / 100.0
                    val showLowerAlt = metrageMode == MetrageMode.M2 && computedCartons > 1 && requestedM2 > 0.0 && (computedDeliveredM2 - requestedM2) > 0.05
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "CARTONS IDÉAL PROPOSÉ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber300,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = "$computedCartons CARTON${if (computedCartons > 1) "S" else ""}",
                                    fontSize = 24.sp,
                                    lineHeight = 26.sp,
                                    color = BannerGold,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${formatM2(computedDeliveredM2)} m²",
                                    fontSize = 20.sp,
                                    lineHeight = 22.sp,
                                    color = Cyan300,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${formatM2(effectiveColisage)} m²/crt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate200,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (showLowerAlt) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ou arrondi inférieur :",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Slate900,
                                    border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onApplyCartonsDirect(lowerCrt) }
                                        .testTag("guided_apply_lower_cartons_btn")
                                ) {
                                    Text(
                                        text = "$lowerCrt crt (${formatM2(lowerM2)} m²)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Cyan300,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                metrageMode == MetrageMode.PIECE && isPieceEligible ->
                                    "$computedPieces pièce(s) sélectionnée(s)"
                                else ->
                                    "Mode m² exact (sans arrondi carton)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatM2(computedDeliveredM2)} m²",
                            style = MaterialTheme.typography.titleMedium,
                            color = Cyan300,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            val quickChips = when {
                metrageMode == MetrageMode.CARTONS || metrageMode == MetrageMode.PIECE ->
                    listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+20" to 20.0)
                else ->
                    listOf("+5" to 5.0, "+10" to 10.0, "+20" to 20.0, "+50" to 50.0)
            }

            NonImeNumericKeypad(
                onKeyPress = onKeyPress,
                onValidate = onNext,
                allowDecimal = metrageMode == MetrageMode.M2,
                quickChips = quickChips,
                onQuickDelta = onQuickDelta,
                validateLabel = if (returnToSummary) "Retour Résumé ✓" else "Suivant : Prix →",
                accentColor = Cyan500,
                compact = compactKeypad
            )
        }
    }
}

@Composable
private fun GuidedPrixStep(
    isPieceMode: Boolean,
    priceInputStr: String,
    priceHints: List<Double>,
    computedDeliveredM2: Double,
    computedCartons: Int,
    computedPieces: Int,
    computedTotalDa: Double,
    onSelectPriceHint: (Double) -> Unit,
    onKeyPress: (String) -> Unit,
    onQuickDelta: (Double) -> Unit,
    onClear: () -> Unit,
    compactKeypad: Boolean,
    returnToSummary: Boolean,
    onNext: () -> Unit
) {
    SuppressSystemSoftKeyboard(suppress = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NumericDisplayField(
                label = if (isPieceMode) "Prix unitaire par Pièce" else "Prix du m²",
                value = priceInputStr,
                isActive = true,
                onSelect = {},
                suffix = if (isPieceMode) "DA/pc" else "DA/m²",
                placeholder = "0",
                accentColor = Emerald400,
                onClear = onClear,
                compact = compactKeypad,
                testTag = "guided_prix_field"
            )

            // Quick catalog price suggestions
            if (priceHints.isNotEmpty() && !isPieceMode) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(priceHints) { hint ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Emerald950,
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPriceHint(hint) }
                                .testTag("guided_price_hint_${hint.toInt()}")
                        ) {
                            Text(
                                text = "${hint.toInt()} DA",
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald300,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Live Total Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Yellow950,
                border = BorderStroke(1.2.dp, BannerGold.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPieceMode) "$computedPieces pcs" else "${formatM2(computedDeliveredM2)} m²" + if (computedCartons > 0) " ($computedCartons crt)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Yellow300,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDa(computedTotalDa),
                        style = MaterialTheme.typography.titleLarge,
                        color = BannerGold,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            NonImeNumericKeypad(
                onKeyPress = onKeyPress,
                onValidate = onNext,
                allowDecimal = false,
                quickChips = listOf("-100" to -100.0, "+50" to 50.0, "+100" to 100.0, "+500" to 500.0),
                onQuickDelta = onQuickDelta,
                validateLabel = if (returnToSummary) "Retour Résumé ✓" else "Voir le Résumé →",
                accentColor = Emerald500,
                compact = compactKeypad
            )
        }
    }
}

@Composable
private fun GuidedResumeStep(
    designation: String,
    dimension: String,
    usine: String,
    colisageDisplay: String,
    finition: String,
    modelName: String,
    colorName: String,
    metrageSummary: String,
    priceSummary: String,
    totalDa: Double,
    canSubmit: Boolean,
    onEditStep: (ArticleLibreStep) -> Unit,
    onAddToCart: () -> Unit,
    onAddAndOpenAccessories: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("guided_resume_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Navy900,
            border = BorderStroke(1.5.dp, BannerGold.copy(alpha = 0.65f)),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "RÉSULTAT FINAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber400,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = designation,
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate100,
                    fontWeight = FontWeight.Black
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(metrageSummary, style = MaterialTheme.typography.bodyMedium, color = Cyan300, fontWeight = FontWeight.Bold)
                        Text(priceSummary, style = MaterialTheme.typography.bodySmall, color = Slate400, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = formatDa(totalDa),
                        style = MaterialTheme.typography.headlineSmall,
                        color = BannerGold,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Text(
            text = "Tapez une ligne pour modifier sans rien perdre :",
            style = MaterialTheme.typography.labelMedium,
            color = Slate400,
            fontWeight = FontWeight.Bold
        )

        // Editable rows
        ResumeEditableRow("Dimension", dimension.ifBlank { "Non définie" }, ArticleLibreStep.DIMENSION, onEditStep)
        ResumeEditableRow("Usine", usine.ifBlank { "Sans usine" }, ArticleLibreStep.USINE, onEditStep)
        ResumeEditableRow("m² / Carton", colisageDisplay, ArticleLibreStep.COLISAGE, onEditStep)
        ResumeEditableRow("Finition", finition, ArticleLibreStep.FINITION, onEditStep)
        ResumeEditableRow("Nom & Couleur", "$modelName • $colorName", ArticleLibreStep.NOM, onEditStep)
        ResumeEditableRow("Métrage / Quantité", metrageSummary, ArticleLibreStep.METRAGE, onEditStep)
        ResumeEditableRow("Prix Unitaire", priceSummary, ArticleLibreStep.PRIX, onEditStep)

        Spacer(modifier = Modifier.height(4.dp))

        // Primary Add to Cart CTA
        Button(
            onClick = onAddToCart,
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("guided_add_to_cart_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald500,
                contentColor = OnDark
            )
        ) {
            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ajouter au Panier • ${formatDa(totalDa)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
        }

        // Secondary CTA: Add + Immediately open smart matching Accessories!
        OutlinedButton(
            onClick = onAddAndOpenAccessories,
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("guided_add_and_accessories_btn"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, Cyan400),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Cyan950,
                contentColor = Cyan300
            )
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ajouter + Accessoires assortis →",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResumeEditableRow(
    label: String,
    value: String,
    step: ArticleLibreStep,
    onEditStep: (ArticleLibreStep) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onEditStep(step) }
            .testTag("guided_edit_step_${step.name.lowercase(Locale.ROOT)}"),
        shape = RoundedCornerShape(12.dp),
        color = Slate900,
        border = BorderStroke(1.dp, Slate800)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate100,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Indigo950,
                border = BorderStroke(1.dp, Indigo500.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Modifier $label", tint = Indigo400, modifier = Modifier.size(13.dp))
                    Text("Modifier", style = MaterialTheme.typography.labelSmall, color = Indigo400, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = if (activeColor == Purple500) OnDark else OnGold
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor else Slate900,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) activeColor else Slate700
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) fg else Slate200,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniBadge(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
