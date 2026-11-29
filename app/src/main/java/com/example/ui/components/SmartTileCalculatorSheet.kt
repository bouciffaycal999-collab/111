// Casaceram POS
package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CartItem
import com.example.data.model.FaienceTone
import com.example.data.model.FreeLineItem
import com.example.data.model.TileCalculationResult
import com.example.data.model.TileCalculatorMath
import com.example.data.model.TileProduct
import com.example.data.model.detectFaienceTone
import com.example.data.model.findMatchingMotifsForFaience
import com.example.data.model.findPairedToneCompanion
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isPieceEligibleTileDimension
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isTile120x60
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerCyan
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
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose300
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
import com.example.ui.theme.Yellow400
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.round

private enum class CalcFieldTarget(val allowDecimal: Boolean) {
    QUANTITY(true),
    CARTONS(false),
    PIECES(false),
    COLISAGE_M2(true),
    PRICE_PER_M2(true),
    PRICE_PER_PIECE(true)
}

private enum class CalcTextTarget {
    NONE,
    ONETIME_NAME,
    ONETIME_DIM
}

private val cleanDecimalFormat = DecimalFormat("0.####", DecimalFormatSymbols(Locale.US))

private fun formatDimNum(v: Double): String {
    val clean = (v * 10000.0).let { round(it) / 10000.0 }
    return cleanDecimalFormat.format(clean)
}

private fun formatMoneyInput(v: Double): String {
    return if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
}

private enum class DuoToneSplitMode { HALF_HALF, ONLY_CLAIR, ONLY_FONCE, CUSTOM }

@Composable
fun SmartTileCalculatorSheet(
    product: TileProduct?,
    allProducts: List<TileProduct> = emptyList(),
    editingCartItem: CartItem?,
    isOneTimeProduct: Boolean = false,
    canViewPrixAchat: Boolean = false,
    canModifyPrices: Boolean = true,
    canEditColisage: Boolean = true,
    onDismiss: () -> Unit,
    onConfirmProductCart: (
        product: TileProduct,
        cartons: Int,
        pieces: Int,
        m2Total: Double,
        prixPerM2: Double,
        bain: String,
        calibre: String,
        editingItemId: String?,
        prixPiece: Double
    ) -> Unit,
    onConfirmDuoToneCart: ((
        primaryProduct: TileProduct,
        primaryCartons: Int,
        primaryLoosePieces: Int,
        companionProduct: TileProduct,
        companionCartons: Int,
        prixPerM2: Double,
        prixPiece: Double,
        extraMotifs: List<Pair<TileProduct, Int>>
    ) -> Unit)? = null,
    onConfirmStandaloneFreeLine: (FreeLineItem) -> Unit,
    onQuickAddColle: ((bags: Int, surfaceM2: Double) -> Unit)? = null,
    customerTier: String? = null
) {
    BackHandler { onDismiss() }
    val allowCostView = canViewPrixAchat

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val isCatalogBound = product != null && !isOneTimeProduct
    val canEditPrice = canModifyPrices || isOneTimeProduct || !isCatalogBound
    val colisageEditable = !isCatalogBound || canEditColisage

    val rawDim = editingCartItem?.dimension ?: product?.dimension ?: ""
    val is120x60Tile = isTile120x60(rawDim)
    val isPieceEligibleTile = isPieceEligibleTileDimension(rawDim)
    val is8x60Plinthe = isPlinthe8x60(rawDim)
    val is8x45Plinthe = isPlinthe8x45(rawDim)

    var activeUnit by remember(product?.id, editingCartItem?.id) {
        val initial = when {
            is8x60Plinthe -> "piece"
            is8x45Plinthe -> "carton"
            editingCartItem != null -> editingCartItem.pricingUnit
            is120x60Tile -> product?.pricingUnit?.takeIf { it == "piece" || it == "carton" } ?: "piece"
            isPieceEligibleTile -> product?.pricingUnit?.takeIf { it == "piece" || it == "carton" } ?: "carton"
            product != null -> product.pricingUnit
            else -> "carton"
        }
        mutableStateOf(initial)
    }

    var oneTimePieceToggle by remember(product?.id, editingCartItem?.id) {
        mutableStateOf(isOneTimeProduct && editingCartItem?.isSoldByPiece == true)
    }

    var customProductName by remember {
        mutableStateOf(
            when {
                editingCartItem != null -> editingCartItem.name
                else -> ""
            }
        )
    }
    var customDimensionStr by remember {
        mutableStateOf(
            editingCartItem?.dimension ?: product?.dimension ?: ""
        )
    }

    var colisageM2Str by remember(product?.id, editingCartItem?.id) {
        val defaultStr = when {
            isOneTimeProduct && editingCartItem != null && !editingCartItem.isSoldByPiece && editingCartItem.m2Carton > 0.0 ->
                formatDimNum(editingCartItem.m2Carton)
            isOneTimeProduct -> "1"
            else -> {
                val defaultM2 = editingCartItem?.m2Carton
                    ?: product?.m2Carton?.takeIf { it > 0.0 }
                    ?: com.example.data.model.resolveDefaultColisage(product?.dimension ?: "", product?.usine ?: "")
                formatDimNum(defaultM2)
            }
        }
        mutableStateOf(defaultStr)
    }

    val oneTimeParsedM2 = colisageM2Str.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val isOneTimePieceMode = isOneTimeProduct && oneTimePieceToggle
    val isOneTimeExactM2 = isOneTimeProduct && !isOneTimePieceMode && (oneTimeParsedM2 <= 0.0 || kotlin.math.abs(oneTimeParsedM2 - 1.0) < 0.0001)
    val isTilePieceMode = isPieceEligibleTile && activeUnit == "piece" && !isOneTimeProduct
    val isCatalogPieceOnlyMode = !isOneTimeProduct && (is8x60Plinthe || isTilePieceMode || (activeUnit == "piece" && !isPieceEligibleTile)) && !is8x45Plinthe
    val isPieceOnlyMode = isOneTimePieceMode || isCatalogPieceOnlyMode

    // Unified Quantity + Dual Interpretation (Surface m² vs Direct Cartons)
    var interpretAsCartons by remember(product?.id, editingCartItem?.id) {
        mutableStateOf(editingCartItem != null && !isOneTimeProduct)
    }
    var quantityStr by remember(product?.id, editingCartItem?.id) {
        val initial = when {
            editingCartItem != null && isOneTimeProduct && editingCartItem.m2Total > 0.0 ->
                formatM2(editingCartItem.m2Total)
            editingCartItem != null && editingCartItem.cartons > 0 ->
                editingCartItem.cartons.toString()
            editingCartItem != null && editingCartItem.m2Total > 0.0 ->
                formatM2(editingCartItem.m2Total)
            else -> "1"
        }
        mutableStateOf(initial)
    }

    var cartonsStr by remember(product?.id, editingCartItem?.id) {
        mutableStateOf(
            when {
                editingCartItem != null -> editingCartItem.cartons.toString()
                isPieceOnlyMode -> "0"
                else -> "1"
            }
        )
    }
    var piecesStr by remember(product?.id, editingCartItem?.id) {
        mutableStateOf(
            when {
                editingCartItem != null -> editingCartItem.pieces.coerceAtLeast(if (isPieceOnlyMode) 1 else 0).toString()
                isPieceOnlyMode -> "1"
                else -> "0"
            }
        )
    }
    // Up to 5 independent loose pieces ("petite branche") for standard carton tiles
    var loosePiecesCount by remember(product?.id, editingCartItem?.id) {
        val initialLoose = if (!isPieceOnlyMode && !is8x45Plinthe && !isOneTimeProduct && editingCartItem != null) {
            editingCartItem.pieces.coerceIn(0, 5)
        } else 0
        mutableIntStateOf(initialLoose)
    }

    val internalPcs = (editingCartItem?.pcs ?: product?.pcs ?: if (is120x60Tile) 2 else 4).coerceAtLeast(1)
    val initM2Price = when {
        isOneTimeProduct && editingCartItem != null && editingCartItem.isSoldByPiece && editingCartItem.prixPiece > 0.0 ->
            editingCartItem.prixPiece
        isOneTimeProduct -> editingCartItem?.prixUnitaire ?: product?.prix ?: 0.0
        editingCartItem != null -> editingCartItem.prixUnitaire
        product != null -> com.example.data.model.resolveEffectiveUnitPrice(product, customerTier)
        else -> 1200.0
    }
    val catalogPiecePrice = product?.prixPiece?.takeIf { it > 0.0 }

    var pricePerM2Str by remember { mutableStateOf(formatMoneyInput(initM2Price)) }
    var pricePerPieceStr by remember {
        val initPiecePrice = editingCartItem?.prixPiece?.takeIf { it > 0.0 }
            ?: catalogPiecePrice
            ?: if (is8x60Plinthe && initM2Price > 0.0) initM2Price
            else com.example.data.model.resolveDefaultPiecePriceForDimension(
                dimension = editingCartItem?.dimension ?: product?.dimension ?: customDimensionStr,
                finition = product?.finition ?: "",
                m2Price = initM2Price,
                modelName = editingCartItem?.name ?: product?.name ?: customProductName
            )
        mutableStateOf(formatMoneyInput(initPiecePrice))
    }
    var hasCustomPiecePrice by remember {
        mutableStateOf((editingCartItem?.prixPiece ?: 0.0) > 0.0 || (activeUnit == "piece" && catalogPiecePrice != null))
    }

    var activeField by remember(product?.id, editingCartItem?.id) {
        mutableStateOf(
            when {
                isPieceOnlyMode -> CalcFieldTarget.PIECES
                is8x45Plinthe -> CalcFieldTarget.CARTONS
                else -> CalcFieldTarget.QUANTITY
            }
        )
    }
    var activeTextTarget by remember { mutableStateOf(CalcTextTarget.NONE) }
    var isPristine by remember { mutableStateOf(true) }
    var isTextPristine by remember { mutableStateOf(true) }
    var showKeypad by remember { mutableStateOf(true) }

    val m2PerCartonVal = when {
        isOneTimeProduct -> oneTimeParsedM2.takeIf { it > 0.0 } ?: 1.0
        is8x45Plinthe -> 1.0
        else -> (colisageM2Str.trim().replace(',', '.').toDoubleOrNull() ?: product?.m2Carton ?: 1.44).coerceAtLeast(0.01)
    }
    val prixVal = (pricePerM2Str.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val prixPieceVal = (pricePerPieceStr.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val parsedTypedQty = (quantityStr.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    var cartonOffset by remember(product?.id, editingCartItem?.id) { mutableIntStateOf(0) }

    // Smart Faïence Clair / Foncé Duo Detection
    val pairedCompanion = remember(product?.id, allProducts, isOneTimeProduct, editingCartItem?.id) {
        if (product != null && !isOneTimeProduct && editingCartItem == null && allProducts.isNotEmpty()) {
            findPairedToneCompanion(product, allProducts)
        } else null
    }
    val matchingMotifs = remember(product?.id, allProducts, isOneTimeProduct, editingCartItem?.id) {
        if (product != null && !isOneTimeProduct && editingCartItem == null && allProducts.isNotEmpty()) {
            findMatchingMotifsForFaience(product, allProducts)
        } else emptyList()
    }
    val productTone = remember(product?.id) {
        if (product != null) detectFaienceTone(product) else FaienceTone.NONE
    }
    val clairProduct = remember(product, pairedCompanion, productTone) {
        when {
            pairedCompanion == null || product == null -> null
            productTone == FaienceTone.CLAIR -> product
            else -> pairedCompanion
        }
    }
    val fonceProduct = remember(product, pairedCompanion, productTone) {
        when {
            pairedCompanion == null || product == null -> null
            productTone == FaienceTone.FONCE -> product
            else -> pairedCompanion
        }
    }
    var duoSplitMode by remember(product?.id, editingCartItem?.id) { mutableStateOf(DuoToneSplitMode.HALF_HALF) }
    var customClairCartons by remember(product?.id, editingCartItem?.id) { mutableIntStateOf(0) }
    var selectedMotifQty by remember(product?.id, editingCartItem?.id) { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Compute dual interpretations for unified mode:
    val idealCartonsFromM2 = remember(parsedTypedQty, m2PerCartonVal) {
        if (parsedTypedQty <= 0.0001) 0
        else ceil((parsedTypedQty / m2PerCartonVal) - 1e-9).toInt().coerceAtLeast(1)
    }
    val directCartonsFromQty = remember(parsedTypedQty) {
        round(parsedTypedQty).toInt().coerceAtLeast(0)
    }

    val resolvedCartonsForStandard = remember(
        interpretAsCartons, idealCartonsFromM2, directCartonsFromQty, cartonOffset
    ) {
        val base = if (interpretAsCartons) directCartonsFromQty else idealCartonsFromM2
        if (base <= 0 && cartonOffset <= 0) 0 else (base + cartonOffset).coerceAtLeast(0)
    }

    val hasDuoSplit = clairProduct != null && fonceProduct != null && !isPieceOnlyMode && !is8x45Plinthe && !isOneTimeProduct && editingCartItem == null
    val duoClairCartons = remember(hasDuoSplit, resolvedCartonsForStandard, duoSplitMode, customClairCartons) {
        if (!hasDuoSplit || resolvedCartonsForStandard <= 0) 0
        else when (duoSplitMode) {
            DuoToneSplitMode.HALF_HALF -> (resolvedCartonsForStandard + 1) / 2
            DuoToneSplitMode.ONLY_CLAIR -> resolvedCartonsForStandard
            DuoToneSplitMode.ONLY_FONCE -> 0
            DuoToneSplitMode.CUSTOM -> customClairCartons.coerceIn(0, resolvedCartonsForStandard)
        }
    }
    val duoFonceCartons = if (hasDuoSplit && resolvedCartonsForStandard > 0) {
        (resolvedCartonsForStandard - duoClairCartons).coerceAtLeast(0)
    } else 0
    val selectedMotifsTotalDa = remember(matchingMotifs, selectedMotifQty) {
        matchingMotifs.sumOf { m ->
            val q = selectedMotifQty[m.id] ?: 0
            val rate = if (m.prixPiece > 0.0) m.prixPiece else m.prix
            q * rate
        }
    }

    val result = remember(
        isOneTimeProduct, isOneTimePieceMode, isOneTimeExactM2, isPieceOnlyMode, is8x45Plinthe,
        parsedTypedQty, cartonsStr, piecesStr, resolvedCartonsForStandard,
        m2PerCartonVal, internalPcs, prixVal, prixPieceVal, loosePiecesCount
    ) {
        when {
            isOneTimePieceMode -> {
                val qty = (piecesStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                val tot = round(qty * prixVal * 100.0) / 100.0
                TileCalculationResult(
                    requestedM2 = 0.0,
                    marginPercent = 0,
                    targetM2WithMargin = 0.0,
                    cartons = 0,
                    loosePieces = qty,
                    deliveredM2 = 0.0,
                    surplusM2 = 0.0,
                    totalDa = tot,
                    m2PerCarton = 1.0,
                    pcsPerCarton = 1,
                    m2PerPiece = 0.0,
                    prixParPiece = prixVal,
                    piecesTotalDa = tot
                )
            }
            isOneTimeExactM2 -> {
                val roundedM2 = round(parsedTypedQty * 100.0) / 100.0
                val tot = round(roundedM2 * prixVal * 100.0) / 100.0
                TileCalculationResult(
                    requestedM2 = roundedM2,
                    marginPercent = 0,
                    targetM2WithMargin = roundedM2,
                    cartons = 0,
                    loosePieces = 0,
                    deliveredM2 = roundedM2,
                    surplusM2 = 0.0,
                    totalDa = tot,
                    m2PerCarton = 1.0,
                    pcsPerCarton = 1,
                    m2PerPiece = 0.0,
                    cartonsTotalDa = tot
                )
            }
            isOneTimeProduct -> {
                if (interpretAsCartons) {
                    TileCalculatorMath.calculateFromCartonsAndPieces(
                        cartons = resolvedCartonsForStandard,
                        loosePieces = 0,
                        m2PerCarton = m2PerCartonVal,
                        pcsPerCarton = 1,
                        prixPerM2 = prixVal,
                        prixParPiece = 0.0
                    )
                } else {
                    TileCalculatorMath.calculateFromCartonsAndPieces(
                        cartons = resolvedCartonsForStandard,
                        loosePieces = 0,
                        m2PerCarton = m2PerCartonVal,
                        pcsPerCarton = 1,
                        prixPerM2 = prixVal,
                        prixParPiece = 0.0
                    ).copy(
                        requestedM2 = round(parsedTypedQty * 100.0) / 100.0,
                        surplusM2 = round(((resolvedCartonsForStandard * m2PerCartonVal) - parsedTypedQty).coerceAtLeast(0.0) * 100.0) / 100.0
                    )
                }
            }
            isPieceOnlyMode -> {
                val qty = (piecesStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                val tot = round(qty * prixPieceVal * 100.0) / 100.0
                TileCalculationResult(
                    requestedM2 = 0.0,
                    marginPercent = 0,
                    targetM2WithMargin = 0.0,
                    cartons = 0,
                    loosePieces = qty,
                    deliveredM2 = 0.0,
                    surplusM2 = 0.0,
                    totalDa = tot,
                    m2PerCarton = 1.0,
                    pcsPerCarton = 1,
                    m2PerPiece = 0.0,
                    prixParPiece = prixPieceVal,
                    piecesTotalDa = tot
                )
            }
            is8x45Plinthe -> {
                val ctn = (cartonsStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                val tot = round(ctn * prixVal * 100.0) / 100.0
                TileCalculationResult(
                    requestedM2 = 0.0,
                    marginPercent = 0,
                    targetM2WithMargin = 0.0,
                    cartons = ctn,
                    loosePieces = 0,
                    deliveredM2 = 0.0,
                    surplusM2 = 0.0,
                    totalDa = tot,
                    m2PerCarton = 1.0,
                    pcsPerCarton = internalPcs,
                    m2PerPiece = 0.0,
                    cartonsTotalDa = tot
                )
            }
            else -> {
                TileCalculatorMath.calculateFromCartonsAndPieces(
                    cartons = resolvedCartonsForStandard,
                    loosePieces = if (resolvedCartonsForStandard > 0) loosePiecesCount.coerceIn(0, 5) else 0,
                    m2PerCarton = m2PerCartonVal,
                    pcsPerCarton = internalPcs,
                    prixPerM2 = prixVal,
                    prixParPiece = prixPieceVal
                ).copy(
                    requestedM2 = round(parsedTypedQty * 100.0) / 100.0,
                    surplusM2 = if (!interpretAsCartons) {
                        round(((resolvedCartonsForStandard * m2PerCartonVal) - parsedTypedQty).coerceAtLeast(0.0) * 100.0) / 100.0
                    } else 0.0
                )
            }
        }
    }

    fun selectNumericField(target: CalcFieldTarget) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        activeTextTarget = CalcTextTarget.NONE
        activeField = target
        isPristine = true
        showKeypad = true
    }

    fun selectTextField(target: CalcTextTarget) {
        keyboardController?.hide()
        activeTextTarget = target
        isTextPristine = true
        showKeypad = true
    }

    fun currentFieldValue(): String = when (activeField) {
        CalcFieldTarget.QUANTITY -> quantityStr
        CalcFieldTarget.CARTONS -> cartonsStr
        CalcFieldTarget.PIECES -> piecesStr
        CalcFieldTarget.COLISAGE_M2 -> colisageM2Str
        CalcFieldTarget.PRICE_PER_M2 -> pricePerM2Str
        CalcFieldTarget.PRICE_PER_PIECE -> pricePerPieceStr
    }

    fun setFieldValue(newVal: String) {
        when (activeField) {
            CalcFieldTarget.QUANTITY -> {
                quantityStr = newVal
                cartonOffset = 0
            }
            CalcFieldTarget.CARTONS -> cartonsStr = newVal
            CalcFieldTarget.PIECES -> piecesStr = newVal
            CalcFieldTarget.COLISAGE_M2 -> {
                if (colisageEditable) {
                    colisageM2Str = newVal
                }
            }
            CalcFieldTarget.PRICE_PER_M2 -> {
                pricePerM2Str = newVal
                if (!hasCustomPiecePrice) {
                    val pM2 = (newVal.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    pricePerPieceStr = formatMoneyInput(round(pM2 * (m2PerCartonVal / internalPcs)))
                }
            }
            CalcFieldTarget.PRICE_PER_PIECE -> {
                hasCustomPiecePrice = true
                pricePerPieceStr = newVal
            }
        }
    }

    val hasValidQuantity = result.cartons > 0 || result.loosePieces > 0 || (isOneTimeExactM2 && result.deliveredM2 > 0.0)

    fun submitCalculation() {
        if (!hasValidQuantity) return
        val activePieceCost = if (result.loosePieces > 0 || isPieceOnlyMode) {
            if (isOneTimePieceMode) prixVal else prixPieceVal
        } else 0.0

        if (isOneTimeProduct) {
            val finalDim = customDimensionStr.trim().ifBlank {
                if (isOneTimePieceMode) "Pièce" else "Libre"
            }
            val fallbackName = when {
                isOneTimePieceMode -> "Article $finalDim".trim()
                isOneTimeExactM2 -> "Article $finalDim".trim()
                else -> "Article $finalDim (${formatM2(m2PerCartonVal)}m²/ctn)".trim()
            }
            val effectiveUnit = if (isOneTimePieceMode) "piece" else "carton"
            val effectiveM2Ctn = if (isOneTimePieceMode || isOneTimeExactM2) 1.0 else m2PerCartonVal
            val finalProduct = TileProduct(
                id = product?.id ?: "onetime_${UUID.randomUUID().toString().take(8)}",
                name = customProductName.trim().ifBlank { fallbackName },
                usine = "",
                dimension = finalDim,
                m2Carton = effectiveM2Ctn,
                pcs = 1,
                prix = prixVal,
                prixAchat = product?.prixAchat ?: 0.0,
                stock = 0,
                color = product?.color ?: "#00D4FF",
                colorName = product?.colorName ?: "Cyan",
                image = product?.image ?: "",
                pricingUnit = effectiveUnit,
                prixPiece = if (isOneTimePieceMode) prixVal else 0.0
            )
            onConfirmProductCart(
                finalProduct,
                when {
                    isOneTimePieceMode -> 0
                    isOneTimeExactM2 -> 0
                    else -> result.cartons
                },
                if (isOneTimePieceMode) result.loosePieces else 0,
                if (isOneTimePieceMode) 0.0 else result.deliveredM2,
                prixVal,
                "",
                "",
                editingCartItem?.id,
                if (isOneTimePieceMode) prixVal else 0.0
            )
        } else if (product != null) {
            val lockedM2Carton = if (colisageEditable) m2PerCartonVal else product.m2Carton.coerceAtLeast(0.01)
            val updatedProduct = product.copy(
                m2Carton = if (is8x45Plinthe || isPieceOnlyMode) 1.0 else lockedM2Carton,
                pcs = internalPcs,
                pricingUnit = if (is8x45Plinthe) "carton" else activeUnit,
                prixPiece = if (is8x45Plinthe) 0.0 else prixPieceVal
            )
            val chosenMotifs = matchingMotifs.mapNotNull { m ->
                val q = selectedMotifQty[m.id] ?: 0
                if (q > 0) m to q else null
            }
            if (hasDuoSplit && clairProduct != null && fonceProduct != null && onConfirmDuoToneCart != null) {
                val clairUpdated = clairProduct.copy(
                    m2Carton = lockedM2Carton,
                    pcs = internalPcs,
                    pricingUnit = "carton",
                    prixPiece = prixPieceVal
                )
                val fonceUpdated = fonceProduct.copy(
                    m2Carton = lockedM2Carton,
                    pcs = internalPcs,
                    pricingUnit = "carton",
                    prixPiece = prixPieceVal
                )
                onConfirmDuoToneCart(
                    clairUpdated,
                    duoClairCartons,
                    result.loosePieces,
                    fonceUpdated,
                    duoFonceCartons,
                    prixVal,
                    activePieceCost,
                    chosenMotifs
                )
            } else if (chosenMotifs.isNotEmpty() && onConfirmDuoToneCart != null) {
                onConfirmDuoToneCart(
                    updatedProduct,
                    if (isPieceOnlyMode) 0 else result.cartons,
                    if (is8x45Plinthe) 0 else result.loosePieces,
                    updatedProduct,
                    0,
                    prixVal,
                    activePieceCost,
                    chosenMotifs
                )
            } else {
                onConfirmProductCart(
                    updatedProduct,
                    if (isPieceOnlyMode) 0 else result.cartons,
                    if (is8x45Plinthe) 0 else result.loosePieces,
                    if (isPieceOnlyMode || is8x45Plinthe) 0.0 else result.deliveredM2,
                    prixVal,
                    "",
                    "",
                    editingCartItem?.id,
                    activePieceCost
                )
            }
        } else {
            val dimLabel = customDimensionStr.trim().ifBlank { "Libre" }
            val titlePrefix = customProductName.trim().ifBlank { "Carrelage $dimLabel" }
            onConfirmStandaloneFreeLine(
                FreeLineItem(
                    id = "calc_${UUID.randomUUID().toString().take(8)}",
                    designation = "$titlePrefix (${formatM2(m2PerCartonVal)}m²/ctn • ${result.cartons} ctn)",
                    quantite = result.deliveredM2,
                    unite = "m²",
                    prixUnitaire = prixVal,
                    sousTotal = result.totalDa
                )
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .pointerInput(Unit) {
                        detectTapGestures { onDismiss() }
                    }
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.94f)
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures { }
                    },
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = Slate950,
                contentColor = Slate100,
                shadowElevation = 12.dp
            ) {
                SuppressSystemSoftKeyboard(suppress = true) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                    val isNarrow = maxWidth < 360.dp
                    val isCompactHeight = maxHeight < 760.dp
                    val isUltraShort = maxHeight < 580.dp
                    val hPad = if (isNarrow) 8.dp else 10.dp
                    val vGap = if (isUltraShort) 3.dp else if (isCompactHeight) 4.dp else 5.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = hPad, end = hPad, top = 5.dp, bottom = 8.dp)
                            .testTag("smart_tile_calculator_sheet"),
                        verticalArrangement = Arrangement.spacedBy(vGap)
                    ) {
                        // 1. Pinned Compact Header + Close
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Navy950,
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    isPieceOnlyMode -> Yellow500.copy(alpha = 0.75f)
                                    isPieceEligibleTile -> Amber500.copy(alpha = 0.75f)
                                    else -> Cyan500.copy(alpha = 0.70f)
                                }
                            ),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(Navy950, Navy800)))
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isCatalogBound) {
                                        val catalogProduct = product!!
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.2.dp, BannerGold.copy(alpha = 0.85f))
                                        ) {
                                            TileSwatchImage(
                                                imageUrl = catalogProduct.image,
                                                colorHex = catalogProduct.color,
                                                contentDescription = catalogProduct.name,
                                                modifier = Modifier.size(30.dp),
                                                cornerRadius = 7.dp
                                            )
                                        }
                                    } else {
                                        Surface(
                                            modifier = Modifier.size(30.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isOneTimeProduct) Amber500 else Cyan500
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isOneTimeProduct) Icons.Default.AddBusiness else Icons.Default.Calculate,
                                                    contentDescription = "Calculateur",
                                                    tint = OnGold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = when {
                                                isOneTimeProduct && editingCartItem != null -> "Modifier Article Libre"
                                                isOneTimeProduct -> "Article Libre"
                                                product != null -> formatProductDesignation(product)
                                                editingCartItem != null -> editingCartItem.name
                                                else -> "Calculer & Ajouter"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = OnDark,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val subtitle = when {
                                            isOneTimePieceMode -> "Par Pièce • Prix × Quantité"
                                            isOneTimeExactM2 -> "Surface exacte (×1) • Pas d'arrondi carton"
                                            isOneTimeProduct -> "${formatDimNum(m2PerCartonVal)} m²/ctn"
                                            is8x45Plinthe -> "Plinthe 8/45 • Carton uniquement"
                                            isPieceOnlyMode -> "Vendu à la Pièce • Pièces × Prix/pc"
                                            isPieceEligibleTile -> "$rawDim • ${formatDimNum(m2PerCartonVal)} m²/ctn (m² ou Pièce)"
                                            product != null -> "${formatDimNum(m2PerCartonVal)} m²/ctn"
                                            editingCartItem != null -> "${editingCartItem.usine} • ${formatM2(m2PerCartonVal)} m²/ctn"
                                            else -> "Calculateur Unifié Surface & Cartons"
                                        }
                                        Text(
                                            text = subtitle + if (allowCostView && product != null && product.prixAchat > 0.0) {
                                                " • Achat: ${formatDa(product.prixAchat)}"
                                            } else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPieceOnlyMode) Yellow300 else BannerCyan,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Button(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("calc_close_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(15.dp))
                                    if (!isNarrow) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("FERMER", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // 2. PINNED TOP HERO RESULT + (-1 / Idéal / +1) SQUARE PROPOSALS & DUAL INTERPRETATION
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calc_result_hero_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = Slate900,
                            border = BorderStroke(1.8.dp, Cyan400.copy(alpha = 0.80f)),
                            shadowElevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (isNarrow) 5.dp else 7.dp, vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 4.dp else 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when {
                                        isPieceOnlyMode -> {
                                            Surface(
                                                modifier = Modifier.weight(1.25f),
                                                shape = RoundedCornerShape(11.dp),
                                                color = Yellow950,
                                                border = BorderStroke(2.dp, Yellow400)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = if (isTilePieceMode) "PIÈCES ($rawDim)" else "PIÈCES",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Yellow300,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Text(
                                                        text = "${result.loosePieces}",
                                                        style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 20.sp else 23.sp),
                                                        color = Yellow400,
                                                        maxLines = 1
                                                    )
                                                    val pieceUnitRate = if (isOneTimePieceMode) prixVal else prixPieceVal
                                                    Text("${formatDa(pieceUnitRate)} / pc", style = MaterialTheme.typography.labelSmall, color = Yellow300, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                            EmeraldTotalHeroBox(
                                                totalDa = result.totalDa,
                                                subText = "Vente à la pièce",
                                                isNarrow = isNarrow,
                                                modifier = Modifier.weight(1.35f)
                                            )
                                        }
                                        is8x45Plinthe -> {
                                            Surface(
                                                modifier = Modifier.weight(1.25f),
                                                shape = RoundedCornerShape(11.dp),
                                                color = Amber950,
                                                border = BorderStroke(2.dp, Amber400)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text("CARTONS (8/45)", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Black)
                                                    Text(
                                                        text = "${result.cartons}",
                                                        style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 20.sp else 23.sp),
                                                        color = Amber400,
                                                        maxLines = 1
                                                    )
                                                    Text("${formatDa(prixVal)} / ctn", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                            EmeraldTotalHeroBox(
                                                totalDa = result.totalDa,
                                                subText = "Unité : Carton",
                                                isNarrow = isNarrow,
                                                modifier = Modifier.weight(1.35f)
                                            )
                                        }
                                        isOneTimeExactM2 -> {
                                            Surface(
                                                modifier = Modifier.weight(1.35f),
                                                shape = RoundedCornerShape(11.dp),
                                                color = Cyan950,
                                                border = BorderStroke(2.2.dp, Cyan400)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text("SURFACE EXACTE (×1)", style = MaterialTheme.typography.labelSmall, color = Yellow300, fontWeight = FontWeight.Black, maxLines = 1)
                                                    Text(
                                                        text = "${formatM2(result.deliveredM2)} m²",
                                                        style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 19.sp else 23.sp),
                                                        color = OnDark,
                                                        maxLines = 1
                                                    )
                                                    Text("${formatDa(prixVal)} / m²", style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                            EmeraldTotalHeroBox(
                                                totalDa = result.totalDa,
                                                subText = "Calcul direct m²",
                                                isNarrow = isNarrow,
                                                modifier = Modifier.weight(1.25f)
                                            )
                                        }
                                        else -> {
                                            // Unified Carton + m² + Total Hero Row
                                            Surface(
                                                modifier = Modifier.weight(0.86f),
                                                shape = RoundedCornerShape(11.dp),
                                                color = Amber950,
                                                border = BorderStroke(1.5.dp, Amber500)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text("CARTONS", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Black)
                                                    Text(
                                                        text = "${result.cartons} ctn",
                                                        style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 16.sp else 18.sp),
                                                        color = Amber400,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (result.loosePieces > 0) "+${result.loosePieces} pc(s) br." else "${formatDimNum(m2PerCartonVal)} m²/c",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (result.loosePieces > 0) Yellow300 else Amber300,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }

                                            Surface(
                                                modifier = Modifier.weight(1.34f),
                                                shape = RoundedCornerShape(11.dp),
                                                color = Cyan950,
                                                border = BorderStroke(2.dp, Cyan400),
                                                shadowElevation = 3.dp
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text("SURFACE TOTALE", style = MaterialTheme.typography.labelSmall, color = Yellow300, fontWeight = FontWeight.Black, maxLines = 1)
                                                    Text(
                                                        text = "${formatM2(result.deliveredM2)} m²",
                                                        style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 20.sp else 23.sp),
                                                        color = OnDark,
                                                        maxLines = 1
                                                    )
                                                    val surpText = if (!interpretAsCartons && result.surplusM2 > 0.005) {
                                                        "+${formatM2(result.surplusM2)} surplus"
                                                    } else {
                                                        "${formatDimNum(result.m2PerCarton)} m²/ctn"
                                                    }
                                                    Text(surpText, style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }

                                            EmeraldTotalHeroBox(
                                                totalDa = result.totalDa,
                                                subText = if (result.loosePieces > 0) {
                                                    "Ctn ${formatDa(result.cartonsTotalDa)} + Pc ${formatDa(result.piecesTotalDa)}"
                                                } else {
                                                    "${formatDa(prixVal * result.m2PerCarton)}/ctn"
                                                },
                                                isNarrow = isNarrow,
                                                modifier = Modifier.weight(1.16f)
                                            )
                                        }
                                    }
                                }

                                // Prominent, Unmistakable Mode Selector: Par Surface (m²) vs Par Cartons
                                val showUnifiedModeSelector = !isPieceOnlyMode && !is8x45Plinthe && !isOneTimeExactM2
                                if (showUnifiedModeSelector) {
                                    val qtyDisplay = if (quantityStr.isBlank()) "0" else quantityStr
                                    val m2ChoiceM2 = idealCartonsFromM2 * m2PerCartonVal
                                    val crtChoiceM2 = directCartonsFromQty * m2PerCartonVal
                                    val isM2Active = !interpretAsCartons
                                    val isCrtActive = interpretAsCartons

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("calc_dual_interpret_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                interpretAsCartons = false
                                                selectNumericField(CalcFieldTarget.QUANTITY)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = if (isUltraShort) 46.dp else 52.dp)
                                                .testTag("calc_interpret_as_m2"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isM2Active) Cyan500 else Slate850,
                                            border = BorderStroke(
                                                if (isM2Active) 2.2.dp else 1.2.dp,
                                                if (isM2Active) Cyan300 else Slate700
                                            ),
                                            shadowElevation = if (isM2Active) 4.dp else 0.dp
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isM2Active) {
                                                        Icon(
                                                            Icons.Default.CheckCircle,
                                                            contentDescription = "Mode Surface actif",
                                                            tint = OnGold,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "PAR SURFACE (m²)",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isM2Active) OnGold else Slate200,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = "$qtyDisplay m² → $idealCartonsFromM2 crt (${formatM2(m2ChoiceM2)} m²)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isM2Active) Navy950 else Slate400,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                interpretAsCartons = true
                                                selectNumericField(CalcFieldTarget.QUANTITY)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = if (isUltraShort) 46.dp else 52.dp)
                                                .testTag("calc_interpret_as_cartons"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isCrtActive) Amber500 else Slate850,
                                            border = BorderStroke(
                                                if (isCrtActive) 2.2.dp else 1.2.dp,
                                                if (isCrtActive) Amber300 else Slate700
                                            ),
                                            shadowElevation = if (isCrtActive) 4.dp else 0.dp
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isCrtActive) {
                                                        Icon(
                                                            Icons.Default.CheckCircle,
                                                            contentDescription = "Mode Cartons actif",
                                                            tint = OnGold,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "PAR CARTONS",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isCrtActive) OnGold else Slate200,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = "$directCartonsFromQty crt → ${formatM2(crtChoiceM2)} m²",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCrtActive) Navy950 else Slate400,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    // Fast -1 Carton / +1 Carton adjustment strip
                                    if (result.cartons > 0 || cartonOffset != 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().testTag("calc_carton_offset_row"),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = {
                                                    if (result.cartons > 1) cartonOffset -= 1
                                                },
                                                shape = RoundedCornerShape(9.dp),
                                                color = Rose950,
                                                border = BorderStroke(1.2.dp, Rose500.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .testTag("calc_carton_minus_one")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "−1 Carton (${(result.cartons - 1).coerceAtLeast(0)} crt)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Rose300,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { cartonOffset += 1 },
                                                shape = RoundedCornerShape(9.dp),
                                                color = Emerald950,
                                                border = BorderStroke(1.2.dp, Emerald500.copy(alpha = 0.7f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .testTag("calc_carton_plus_one")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "+1 Carton (${result.cartons + 1} crt)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Emerald300,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Thumb-Accessible Square ("Careau") Inputs Middle Area
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Dual-Unit Switch for 120×60, 80×80, and 45×90 catalog tiles
                            if (isPieceEligibleTile && !isOneTimeProduct) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("calc_120x60_unit_toggle"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CalcModeChip(
                                        selected = activeUnit == "piece",
                                        label = "À la Pièce",
                                        icon = Icons.Default.Style,
                                        selectedColor = Yellow500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            activeUnit = "piece"
                                            if ((piecesStr.toIntOrNull() ?: 0) == 0) piecesStr = "1"
                                            selectNumericField(CalcFieldTarget.PIECES)
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "calc_120x60_piece_btn"
                                    )
                                    CalcModeChip(
                                        selected = activeUnit == "carton",
                                        label = "Par m² / Carton (${formatDimNum(m2PerCartonVal)} m²)",
                                        icon = Icons.Default.GridOn,
                                        selectedColor = Amber500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            activeUnit = "carton"
                                            if ((colisageM2Str.toDoubleOrNull() ?: 0.0) <= 0.0) colisageM2Str = "1.44"
                                            selectNumericField(CalcFieldTarget.QUANTITY)
                                        },
                                        modifier = Modifier.weight(1.18f),
                                        testTag = "calc_120x60_carton_btn"
                                    )
                                }
                            }

                            // Article Libre Text Fields (ALWAYS opens AZERTY keypad on tap/focus, NEVER numeric!)
                            if (isOneTimeProduct) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ClearableOutlinedTextField(
                                        value = customProductName,
                                        onValueChange = { customProductName = it; isTextPristine = false },
                                        label = { Text("Désignation (Article Libre)") },
                                        placeholder = { Text("Ex: Marbre Beige", color = Slate400) },
                                        trailingIconOverride = null,
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                    selectTextField(CalcTextTarget.ONETIME_NAME)
                                                }
                                            }
                                            .onFocusChanged { if (it.isFocused) selectTextField(CalcTextTarget.ONETIME_NAME) }
                                            .clickable { selectTextField(CalcTextTarget.ONETIME_NAME) }
                                            .testTag("calc_onetime_name_input")
                                    )
                                    ClearableOutlinedTextField(
                                        value = customDimensionStr,
                                        onValueChange = { customDimensionStr = it; isTextPristine = false },
                                        label = { Text("Dimension") },
                                        placeholder = { Text("60/60", color = Slate400) },
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                    selectTextField(CalcTextTarget.ONETIME_DIM)
                                                }
                                            }
                                            .onFocusChanged { if (it.isFocused) selectTextField(CalcTextTarget.ONETIME_DIM) }
                                            .clickable { selectTextField(CalcTextTarget.ONETIME_DIM) }
                                            .testTag("calc_onetime_dim_input")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CalcModeChip(
                                        selected = !oneTimePieceToggle,
                                        label = "Par m² / Carton",
                                        icon = Icons.Default.SquareFoot,
                                        selectedColor = Cyan500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            oneTimePieceToggle = false
                                            if ((colisageM2Str.trim().replace(',', '.').toDoubleOrNull() ?: 0.0) <= 0.0) {
                                                colisageM2Str = "1"
                                            }
                                            selectNumericField(CalcFieldTarget.QUANTITY)
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "calc_onetime_mode_m2"
                                    )
                                    CalcModeChip(
                                        selected = oneTimePieceToggle,
                                        label = "Par Pièce",
                                        icon = Icons.Default.Style,
                                        selectedColor = Yellow500,
                                        selectedFg = OnGold,
                                        onClick = {
                                            oneTimePieceToggle = true
                                            if ((piecesStr.toIntOrNull() ?: 0) <= 0) piecesStr = "1"
                                            selectNumericField(CalcFieldTarget.PIECES)
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "calc_onetime_mode_piece"
                                    )
                                }
                            }

                            when {
                                isOneTimePieceMode -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SquareCalcInputTile(
                                            label = "Pièces",
                                            value = piecesStr,
                                            suffix = "pcs",
                                            isActive = showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PIECES,
                                            accent = Yellow500,
                                            onSelect = { selectNumericField(CalcFieldTarget.PIECES) },
                                            modifier = Modifier.weight(1f).testTag("calc_pieces_field")
                                        )
                                        SquareCalcInputTile(
                                            label = "Prix / Pièce",
                                            value = pricePerM2Str,
                                            suffix = "DA/p",
                                            isActive = showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PRICE_PER_M2,
                                            accent = Emerald500,
                                            onSelect = { selectNumericField(CalcFieldTarget.PRICE_PER_M2) },
                                            modifier = Modifier.weight(1f).testTag("calc_price_field")
                                        )
                                    }
                                    StepperRow(
                                        onMinus = {
                                            val p = (piecesStr.toIntOrNull() ?: 0).minus(1).coerceAtLeast(0)
                                            piecesStr = p.toString()
                                        },
                                        onPlus = {
                                            val p = (piecesStr.toIntOrNull() ?: 0) + 1
                                            piecesStr = p.toString()
                                        }
                                    )
                                }

                                isPieceOnlyMode -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SquareCalcInputTile(
                                            label = if (isPieceEligibleTile) "Pièces ($rawDim)" else "Pièces",
                                            value = piecesStr,
                                            suffix = "pcs",
                                            isActive = showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PIECES,
                                            accent = Yellow500,
                                            onSelect = { selectNumericField(CalcFieldTarget.PIECES) },
                                            modifier = Modifier.weight(1f).testTag("calc_pieces_field")
                                        )
                                        SquareCalcInputTile(
                                            label = if (canEditPrice) "Prix / Pièce" else "Prix (Fixe)",
                                            value = pricePerPieceStr,
                                            suffix = "DA/p",
                                            isActive = canEditPrice && showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PRICE_PER_PIECE,
                                            enabled = canEditPrice,
                                            accent = Emerald500,
                                            onSelect = { if (canEditPrice) selectNumericField(CalcFieldTarget.PRICE_PER_PIECE) },
                                            modifier = Modifier.weight(1f).testTag("calc_piece_price_field")
                                        )
                                    }
                                    StepperRow(
                                        onMinus = {
                                            val p = (piecesStr.toIntOrNull() ?: 0).minus(1).coerceAtLeast(0)
                                            piecesStr = p.toString()
                                        },
                                        onPlus = {
                                            val p = (piecesStr.toIntOrNull() ?: 0) + 1
                                            piecesStr = p.toString()
                                        }
                                    )
                                }

                                is8x45Plinthe -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SquareCalcInputTile(
                                            label = "Cartons (8/45)",
                                            value = cartonsStr,
                                            suffix = "ctn",
                                            isActive = showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.CARTONS,
                                            accent = Amber500,
                                            onSelect = { selectNumericField(CalcFieldTarget.CARTONS) },
                                            modifier = Modifier.weight(1f).testTag("calc_cartons_field")
                                        )
                                        SquareCalcInputTile(
                                            label = if (canEditPrice) "Prix / Carton" else "Prix (Fixe)",
                                            value = pricePerM2Str,
                                            suffix = "DA/c",
                                            isActive = canEditPrice && showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PRICE_PER_M2,
                                            enabled = canEditPrice,
                                            accent = Emerald500,
                                            onSelect = { if (canEditPrice) selectNumericField(CalcFieldTarget.PRICE_PER_M2) },
                                            modifier = Modifier.weight(1f).testTag("calc_price_field")
                                        )
                                    }
                                    StepperRow(
                                        onMinus = {
                                            val c = (cartonsStr.toIntOrNull() ?: 0).minus(1).coerceAtLeast(0)
                                            cartonsStr = c.toString()
                                        },
                                        onPlus = {
                                            val c = (cartonsStr.toIntOrNull() ?: 0) + 1
                                            cartonsStr = c.toString()
                                        }
                                    )
                                }

                                else -> {
                                    // STANDARD UNIFIED CAREAU GRID: Quantity + Editable m²/Carton + Prix/m² RIGHT ABOVE KEYPAD!
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SquareCalcInputTile(
                                            label = if (interpretAsCartons) "Cartons voulus" else "Surface voulue",
                                            value = quantityStr,
                                            suffix = if (interpretAsCartons) "crt" else "m²",
                                            isActive = showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.QUANTITY,
                                            accent = if (interpretAsCartons) Amber500 else Cyan500,
                                            compact = isUltraShort,
                                            onSelect = { selectNumericField(CalcFieldTarget.QUANTITY) },
                                            modifier = Modifier.weight(1.05f).testTag("calc_surface_field")
                                        )
                                        SquareCalcInputTile(
                                            label = when {
                                                isOneTimeProduct -> "m² / Ctn (1=exact)"
                                                colisageEditable -> "m² / Carton"
                                                else -> "m²/Ctn (Fixe)"
                                            },
                                            value = colisageM2Str,
                                            suffix = "m²/c",
                                            isActive = colisageEditable && showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.COLISAGE_M2,
                                            enabled = colisageEditable,
                                            accent = Yellow500,
                                            showEditBadge = colisageEditable,
                                            showLockBadge = !colisageEditable,
                                            compact = isUltraShort,
                                            onSelect = { if (colisageEditable) selectNumericField(CalcFieldTarget.COLISAGE_M2) },
                                            modifier = Modifier.weight(0.95f).testTag("calc_colisage_field")
                                        )
                                        SquareCalcInputTile(
                                            label = if (canEditPrice) "Prix / m²" else "Prix (Fixe)",
                                            value = pricePerM2Str,
                                            suffix = "DA",
                                            isActive = canEditPrice && showKeypad && activeTextTarget == CalcTextTarget.NONE && activeField == CalcFieldTarget.PRICE_PER_M2,
                                            enabled = canEditPrice,
                                            accent = Emerald500,
                                            showLockBadge = !canEditPrice,
                                            compact = isUltraShort,
                                            onSelect = { if (canEditPrice) selectNumericField(CalcFieldTarget.PRICE_PER_M2) },
                                            modifier = Modifier.weight(1f).testTag("calc_price_field")
                                        )
                                    }

                                    // Smart Faïence Duo Clair / Foncé Auto-Split Panel (1-tap 50/50, 100% Clair, 100% Foncé, or +/- balance)
                                    if (hasDuoSplit && result.cartons > 0) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("calc_duo_tone_panel"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Navy950,
                                            border = BorderStroke(1.6.dp, BannerGold.copy(alpha = 0.85f))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "DUO CLAIR / FONCÉ (${result.cartons} crt)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = BannerGold,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        val halfLabel = "50/50"
                                                        val isHalf = duoSplitMode == DuoToneSplitMode.HALF_HALF
                                                        val isOnlyClair = duoSplitMode == DuoToneSplitMode.ONLY_CLAIR
                                                        val isOnlyFonce = duoSplitMode == DuoToneSplitMode.ONLY_FONCE
                                                        Surface(
                                                            onClick = { duoSplitMode = DuoToneSplitMode.HALF_HALF },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isHalf) Cyan500 else Slate850,
                                                            border = BorderStroke(1.dp, if (isHalf) Cyan300 else Slate700),
                                                            modifier = Modifier.testTag("calc_duo_preset_5050")
                                                        ) {
                                                            Text(
                                                                text = halfLabel,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isHalf) OnGold else Slate200,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                        Surface(
                                                            onClick = { duoSplitMode = DuoToneSplitMode.ONLY_CLAIR },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isOnlyClair) Amber400 else Slate850,
                                                            border = BorderStroke(1.dp, if (isOnlyClair) Yellow300 else Slate700),
                                                            modifier = Modifier.testTag("calc_duo_preset_clair")
                                                        ) {
                                                            Text(
                                                                text = "100% Clair",
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isOnlyClair) OnGold else Slate200,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                        Surface(
                                                            onClick = { duoSplitMode = DuoToneSplitMode.ONLY_FONCE },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isOnlyFonce) Purple500 else Slate850,
                                                            border = BorderStroke(1.dp, if (isOnlyFonce) Purple300 else Slate700),
                                                            modifier = Modifier.testTag("calc_duo_preset_fonce")
                                                        ) {
                                                            Text(
                                                                text = "100% Foncé",
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isOnlyFonce) OnDark else Slate200,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    // CLAIR side stepper
                                                    Surface(
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = if (duoClairCartons > 0) Amber950 else Slate900,
                                                        border = BorderStroke(1.2.dp, if (duoClairCartons > 0) Amber400 else Slate700)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Surface(
                                                                onClick = {
                                                                    val next = (duoClairCartons - 1).coerceAtLeast(0)
                                                                    customClairCartons = next
                                                                    duoSplitMode = when (next) {
                                                                        0 -> DuoToneSplitMode.ONLY_FONCE
                                                                        result.cartons -> DuoToneSplitMode.ONLY_CLAIR
                                                                        else -> DuoToneSplitMode.CUSTOM
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Slate850,
                                                                modifier = Modifier.size(30.dp).testTag("calc_duo_clair_minus")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Remove, contentDescription = "Moins Clair", tint = Slate100, modifier = Modifier.size(16.dp))
                                                                }
                                                            }
                                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Text("CLAIR", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Black)
                                                                Text(
                                                                    text = "$duoClairCartons crt",
                                                                    style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                                                    color = OnDark,
                                                                    modifier = Modifier.testTag("calc_duo_clair_count")
                                                                )
                                                            }
                                                            Surface(
                                                                onClick = {
                                                                    val next = (duoClairCartons + 1).coerceAtMost(result.cartons)
                                                                    customClairCartons = next
                                                                    duoSplitMode = when (next) {
                                                                        0 -> DuoToneSplitMode.ONLY_FONCE
                                                                        result.cartons -> DuoToneSplitMode.ONLY_CLAIR
                                                                        else -> DuoToneSplitMode.CUSTOM
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Amber500,
                                                                modifier = Modifier.size(30.dp).testTag("calc_duo_clair_plus")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Add, contentDescription = "Plus Clair", tint = OnGold, modifier = Modifier.size(16.dp))
                                                                }
                                                            }
                                                        }
                                                    }

                                                    // FONCE side stepper
                                                    Surface(
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(9.dp),
                                                        color = if (duoFonceCartons > 0) Purple950 else Slate900,
                                                        border = BorderStroke(1.2.dp, if (duoFonceCartons > 0) Purple500 else Slate700)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Surface(
                                                                onClick = {
                                                                    val nextFonce = (duoFonceCartons - 1).coerceAtLeast(0)
                                                                    val nextClair = (result.cartons - nextFonce).coerceIn(0, result.cartons)
                                                                    customClairCartons = nextClair
                                                                    duoSplitMode = when (nextFonce) {
                                                                        0 -> DuoToneSplitMode.ONLY_CLAIR
                                                                        result.cartons -> DuoToneSplitMode.ONLY_FONCE
                                                                        else -> DuoToneSplitMode.CUSTOM
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Slate850,
                                                                modifier = Modifier.size(30.dp).testTag("calc_duo_fonce_minus")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Remove, contentDescription = "Moins Foncé", tint = Slate100, modifier = Modifier.size(16.dp))
                                                                }
                                                            }
                                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                Text("FONCÉ", style = MaterialTheme.typography.labelSmall, color = Purple300, fontWeight = FontWeight.Black)
                                                                Text(
                                                                    text = "$duoFonceCartons crt",
                                                                    style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                                                    color = OnDark,
                                                                    modifier = Modifier.testTag("calc_duo_fonce_count")
                                                                )
                                                            }
                                                            Surface(
                                                                onClick = {
                                                                    val nextFonce = (duoFonceCartons + 1).coerceAtMost(result.cartons)
                                                                    val nextClair = (result.cartons - nextFonce).coerceIn(0, result.cartons)
                                                                    customClairCartons = nextClair
                                                                    duoSplitMode = when (nextFonce) {
                                                                        0 -> DuoToneSplitMode.ONLY_CLAIR
                                                                        result.cartons -> DuoToneSplitMode.ONLY_FONCE
                                                                        else -> DuoToneSplitMode.CUSTOM
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Purple500,
                                                                modifier = Modifier.size(30.dp).testTag("calc_duo_fonce_plus")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Add, contentDescription = "Plus Foncé", tint = OnDark, modifier = Modifier.size(16.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Optional quick matching Motif selector if motifs exist for this faïence model
                                    if (matchingMotifs.isNotEmpty() && result.cartons > 0 && !isOneTimeProduct) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth().testTag("calc_matching_motifs_panel"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Slate900,
                                            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Motifs assortis (optionnel • pièces)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Cyan300,
                                                    fontWeight = FontWeight.Black
                                                )
                                                matchingMotifs.take(2).forEach { motif ->
                                                    val q = selectedMotifQty[motif.id] ?: 0
                                                    val rate = if (motif.prixPiece > 0.0) motif.prixPiece else motif.prix
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "${motif.name} (${formatDa(rate)}/pc)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (q > 0) BannerGold else Slate200,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Surface(
                                                                onClick = {
                                                                    if (q > 0) selectedMotifQty = selectedMotifQty + (motif.id to (q - 1))
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Slate850,
                                                                modifier = Modifier.size(28.dp).testTag("calc_motif_minus_${motif.id}")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Remove, contentDescription = "Moins motif", tint = Slate200, modifier = Modifier.size(15.dp))
                                                                }
                                                            }
                                                            Text(
                                                                text = "$q pc",
                                                                style = PosNumericTextStyle.copy(fontSize = 13.sp),
                                                                color = if (q > 0) Yellow300 else Slate400
                                                            )
                                                            Surface(
                                                                onClick = {
                                                                    selectedMotifQty = selectedMotifQty + (motif.id to (q + 1))
                                                                },
                                                                shape = RoundedCornerShape(7.dp),
                                                                color = Cyan500,
                                                                modifier = Modifier.size(28.dp).testTag("calc_motif_plus_${motif.id}")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(Icons.Default.Add, contentDescription = "Plus motif", tint = OnGold, modifier = Modifier.size(15.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Independent Loose Pieces ("petite branche" 0..5 pcs) for standard catalog tiles with cartons > 0
                                    if (!isOneTimeProduct && result.cartons > 0) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("calc_loose_pieces_branch"),
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (loosePiecesCount > 0) Purple950 else Slate900,
                                            border = BorderStroke(
                                                1.2.dp,
                                                if (loosePiecesCount > 0) Purple500 else Slate800
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Pièces au détail (max 5 • hors m²)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (loosePiecesCount > 0) Purple300 else Slate400,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )
                                                    if (loosePiecesCount > 0) {
                                                        Text(
                                                            text = "+$loosePiecesCount pc × ${formatDa(prixPieceVal)} = ${formatDa(result.piecesTotalDa)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = BannerGold,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (loosePiecesCount > 0 && canEditPrice) {
                                                        Surface(
                                                            onClick = { selectNumericField(CalcFieldTarget.PRICE_PER_PIECE) },
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = Slate850,
                                                            border = BorderStroke(
                                                                1.2.dp,
                                                                if (activeField == CalcFieldTarget.PRICE_PER_PIECE) Emerald400 else Slate700
                                                            ),
                                                            modifier = Modifier.testTag("calc_loose_piece_price_btn")
                                                        ) {
                                                            Text(
                                                                text = "${pricePerPieceStr.ifBlank { "0" }} DA/p",
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Emerald300,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = { if (loosePiecesCount > 0) loosePiecesCount -= 1 },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = Rose950,
                                                        border = BorderStroke(1.dp, Rose500.copy(alpha = 0.65f)),
                                                        modifier = Modifier.size(30.dp).testTag("calc_loose_piece_minus")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Default.Remove, contentDescription = "Moins pièce", tint = Rose300, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Text(
                                                        text = "$loosePiecesCount",
                                                        style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                                        color = if (loosePiecesCount > 0) Yellow300 else Slate400,
                                                        modifier = Modifier.testTag("calc_loose_piece_count")
                                                    )
                                                    Surface(
                                                        onClick = { if (loosePiecesCount < 5) loosePiecesCount += 1 },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = Emerald950,
                                                        border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f)),
                                                        modifier = Modifier.size(30.dp).testTag("calc_loose_piece_plus")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(Icons.Default.Add, contentDescription = "Plus pièce", tint = Emerald300, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Integrated Keypad (Alphanumeric for Article Libre Text OR Numeric Careau Keypad)
                        AnimatedVisibility(
                            visible = showKeypad,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            if (activeTextTarget != CalcTextTarget.NONE) {
                                NonImeAlphanumericKeypad(
                                    onKeyPress = { key ->
                                        when (activeTextTarget) {
                                            CalcTextTarget.ONETIME_NAME -> {
                                                val (next, nextPristine) = applyAlphanumericKeypadInput(
                                                    current = customProductName,
                                                    key = key,
                                                    isPristine = isTextPristine
                                                )
                                                customProductName = next
                                                isTextPristine = nextPristine
                                            }
                                            CalcTextTarget.ONETIME_DIM -> {
                                                val (next, nextPristine) = applyAlphanumericKeypadInput(
                                                    current = customDimensionStr,
                                                    key = key,
                                                    isPristine = isTextPristine
                                                )
                                                customDimensionStr = next
                                                isTextPristine = nextPristine
                                            }
                                            CalcTextTarget.NONE -> Unit
                                        }
                                    },
                                    onValidate = {
                                        activeTextTarget = CalcTextTarget.NONE
                                        selectNumericField(if (isPieceOnlyMode) CalcFieldTarget.PIECES else CalcFieldTarget.QUANTITY)
                                    },
                                    validateLabel = "OK",
                                    accentColor = Cyan500
                                )
                            } else {
                                val chips = when (activeField) {
                                    CalcFieldTarget.QUANTITY -> listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+25" to 25.0)
                                    CalcFieldTarget.CARTONS, CalcFieldTarget.PIECES -> listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+20" to 20.0)
                                    CalcFieldTarget.PRICE_PER_M2, CalcFieldTarget.PRICE_PER_PIECE -> listOf("+50" to 50.0, "+100" to 100.0, "-50" to -50.0)
                                    CalcFieldTarget.COLISAGE_M2 -> emptyList()
                                }
                                NonImeNumericKeypad(
                                    onKeyPress = { key ->
                                        val (nextVal, nextPristine) = applyKeypadInput(
                                            current = currentFieldValue(),
                                            key = key,
                                            allowDecimal = activeField.allowDecimal,
                                            isPristine = isPristine
                                        )
                                        setFieldValue(nextVal)
                                        isPristine = nextPristine
                                    },
                                    allowDecimal = activeField.allowDecimal,
                                    quickChips = chips,
                                    onQuickDelta = { delta ->
                                        val next = applyKeypadQuickDelta(
                                            current = currentFieldValue(),
                                            delta = delta,
                                            allowDecimal = activeField.allowDecimal
                                        )
                                        setFieldValue(next)
                                        isPristine = false
                                    },
                                    compact = true,
                                    ultraCompact = isCompactHeight,
                                    tinyCompact = isUltraShort,
                                    onValidate = null
                                )
                            }
                        }

                        // 5. PINNED Bottom Action Row (always fully visible above system navigation bar)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isCatalogBound) {
                                OutlinedButton(
                                    onClick = {
                                        oneTimePieceToggle = false
                                        interpretAsCartons = false
                                        colisageM2Str = "1"
                                        quantityStr = "1"
                                        cartonsStr = "1"
                                        piecesStr = "1"
                                        loosePiecesCount = 0
                                        selectNumericField(CalcFieldTarget.QUANTITY)
                                    },
                                    modifier = Modifier
                                        .weight(0.82f)
                                        .height(if (isUltraShort) 40.dp else 48.dp)
                                        .testTag("calc_reset_btn"),
                                    border = BorderStroke(1.5.dp, Rose500.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Rose300, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", color = Rose300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            if (isOneTimeProduct && activeTextTarget == CalcTextTarget.NONE) {
                                OutlinedButton(
                                    onClick = { selectTextField(CalcTextTarget.ONETIME_NAME) },
                                    modifier = Modifier
                                        .height(if (isUltraShort) 40.dp else 48.dp)
                                        .testTag("calc_open_alpha_keypad_btn"),
                                    border = BorderStroke(1.3.dp, Indigo500),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Keyboard, contentDescription = "Clavier Texte", tint = Indigo400, modifier = Modifier.size(18.dp))
                                }
                            }
                            Button(
                                onClick = { submitCalculation() },
                                enabled = hasValidQuantity,
                                modifier = Modifier
                                    .weight(1.9f)
                                    .height(if (isUltraShort) 40.dp else 48.dp)
                                    .testTag("calc_confirm_action_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Emerald500,
                                    contentColor = OnDark,
                                    disabledContainerColor = Slate850,
                                    disabledContentColor = Slate400
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                val grandTotalDa = result.totalDa + selectedMotifsTotalDa
                                Text(
                                    text = when {
                                        editingCartItem != null -> "Valider • ${formatDa(grandTotalDa)}"
                                        isPieceOnlyMode -> "Ajouter (${result.loosePieces} pcs) • ${formatDa(grandTotalDa)}"
                                        is8x45Plinthe -> "Ajouter (${result.cartons} ctn) • ${formatDa(grandTotalDa)}"
                                        isOneTimeExactM2 -> "Ajouter (${formatM2(result.deliveredM2)} m²) • ${formatDa(grandTotalDa)}"
                                        hasDuoSplit && duoClairCartons > 0 && duoFonceCartons > 0 ->
                                            "Ajouter (${duoClairCartons}C + ${duoFonceCartons}F) • ${formatDa(grandTotalDa)}"
                                        hasDuoSplit && duoClairCartons > 0 ->
                                            "Ajouter (${duoClairCartons} crt Clair) • ${formatDa(grandTotalDa)}"
                                        hasDuoSplit && duoFonceCartons > 0 ->
                                            "Ajouter (${duoFonceCartons} crt Foncé) • ${formatDa(grandTotalDa)}"
                                        else -> "Ajouter au Panier • ${formatDa(grandTotalDa)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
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
}

/**
 * Clean overload of ClearableOutlinedTextField allowing optional trailingIcon override when keypad handles clearing.
 */
@Composable
private fun ClearableOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    trailingIconOverride: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    ClearableOutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        onDismissKeypad = null,
        modifier = modifier
    )
}

@Composable
private fun SquareCalcInputTile(
    label: String,
    value: String,
    suffix: String,
    isActive: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showEditBadge: Boolean = false,
    showLockBadge: Boolean = false,
    compact: Boolean = false
) {
    val bg = when {
        !enabled -> Slate850
        isActive -> accent.copy(alpha = 0.16f).compositeOver(Slate900)
        else -> accent.copy(alpha = 0.06f).compositeOver(Slate900)
    }
    val border = when {
        !enabled -> Slate800
        isActive -> accent
        else -> accent.copy(alpha = 0.36f)
    }
    Surface(
        modifier = modifier
            .height(if (compact) 60.dp else 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isActive) 2.2.dp else 1.2.dp, border),
        shadowElevation = if (isActive) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) accent else Slate400,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showEditBadge && enabled) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                } else if (showLockBadge) {
                    Icon(Icons.Default.Lock, contentDescription = "Verrouillé", tint = Slate400, modifier = Modifier.size(11.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = value.ifBlank { "0" },
                    style = PosNumericTextStyle.copy(fontSize = if (compact) 17.sp else 20.sp),
                    color = if (enabled) OnDark else Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EmeraldTotalHeroBox(
    totalDa: Double,
    subText: String,
    isNarrow: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = Emerald500,
        border = BorderStroke(1.4.dp, Emerald300.copy(alpha = 0.75f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Emerald500, Emerald950)
                    )
                )
                .padding(horizontal = 7.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "TOTAL À PAYER",
                style = MaterialTheme.typography.labelSmall,
                color = Yellow300,
                fontWeight = FontWeight.Black
            )
            Text(
                text = formatDa(totalDa),
                style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 16.sp else 18.sp),
                color = OnDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = OnDark.copy(alpha = 0.92f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalcModeChip(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    selectedColor: Color,
    selectedFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedColor else Slate900,
        border = BorderStroke(1.4.dp, if (selected) selectedColor else Slate700),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedFg else Slate200,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) selectedFg else Slate100,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepperRow(
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onMinus),
            shape = RoundedCornerShape(8.dp),
            color = Rose950,
            border = BorderStroke(1.2.dp, Rose500.copy(alpha = 0.7f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Remove, contentDescription = "Moins", tint = Rose300, modifier = Modifier.size(16.dp))
            }
        }
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onPlus),
            shape = RoundedCornerShape(8.dp),
            color = Emerald950,
            border = BorderStroke(1.2.dp, Emerald500.copy(alpha = 0.7f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = "Plus", tint = Emerald300, modifier = Modifier.size(16.dp))
            }
        }
    }
}
