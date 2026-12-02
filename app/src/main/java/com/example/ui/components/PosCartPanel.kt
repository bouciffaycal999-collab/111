// Casaceram POS
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CartItem
import com.example.data.model.FreeLineItem
import com.example.data.model.Invoice
import com.example.data.model.TileProduct
import com.example.data.model.formatCartItemDesignation
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isSoldByBag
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
import com.example.ui.theme.Navy900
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
import com.example.ui.theme.Yellow400
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import com.example.data.model.TileCalculatorMath
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.round

private enum class CartInlineEditField {
    UNIT_PRICE,
    PIECE_PRICE,
    METERS_WANTED,
    CARTONS_DIRECT,
    PIECES_DIRECT,
    COLISAGE_M2
}

private val cartCleanFmt = DecimalFormat("0.##", DecimalFormatSymbols(Locale.US))

private fun fmtCartNum(v: Double): String {
    val clean = round(v * 100.0) / 100.0
    return cartCleanFmt.format(clean)
}

/**
 * Pure helper computing live preview cartons & delivered m² when typing desired meters inside Panier.
 */
fun previewCartMetersConversion(desiredMeters: Double, m2PerCarton: Double): Pair<Int, Double> {
    if (!desiredMeters.isFinite() || desiredMeters <= 0.0) return 0 to 0.0
    val safeM2Ctn = m2PerCarton.coerceAtLeast(0.01)
    val cartons = ceil((desiredMeters / safeM2Ctn) - 1e-9).toInt().coerceAtLeast(1)
    val deliveredM2 = round(cartons * safeM2Ctn * 100.0) / 100.0
    return cartons to deliveredM2
}

/**
 * Redesigned, high-contrast, showroom-readable Panier panel:
 * - Larger typography (17sp titles, 17sp m²/qty, 20sp line totals, 24sp grand total)
 * - Numbered color-coded elevated cards (Cyan tiles, Purple pieces, Amber libres/sacs, Gold CC)
 * - Direct inline quantity editor: tap any item's quantity pill to input exact Mètres (m²), Cartons, or Pièces
 *   without leaving the Panier.
 */
@Composable
fun PosCartPanel(
    cart: List<CartItem>,
    freeLines: List<FreeLineItem>,
    catalogById: Map<String, TileProduct> = emptyMap(),
    totalBrut: Double,
    returnDeductionDa: Double = 0.0,
    onSetReturnDeduction: (Double) -> Unit = {},
    editingInvoice: Invoice?,
    canModifyPrices: Boolean = true,
    onUpdateCartItemDirect: (String, String, Int, Int, Double, Int, Double, Double) -> Unit,
    onUpdateCartItemMeters: (String, Double) -> Unit = { _, _ -> },
    onAdjustCartItemCarton: (String, Int) -> Unit,
    onAdjustCartItemLoosePiece: (String, Int) -> Unit = { _, _ -> },
    onToggleCartItemCc: (String) -> Unit = {},
    onRemoveCartItem: (String) -> Unit,
    onEditFreeLine: (FreeLineItem) -> Unit,
    onAdjustFreeLineQty: (String, Double) -> Unit,
    onRemoveFreeLine: (String) -> Unit,
    onClearCart: () -> Unit,
    onOpenOneTimeProduct: () -> Unit,
    onOpenDivers: () -> Unit,
    onCloseSheet: (() -> Unit)?,
    onOpenCheckout: () -> Unit,
    heldCartsCount: Int = 0,
    onHoldCart: (() -> Unit)? = null,
    onOpenHeldCarts: (() -> Unit)? = null
) {
    val cartListState = rememberLazyListState()
    var inlineEditItemId by remember { mutableStateOf<String?>(null) }
    var inlineEditField by remember { mutableStateOf(CartInlineEditField.METERS_WANTED) }
    var inlineEditValue by remember { mutableStateOf("") }
    var inlineEditPristine by remember { mutableStateOf(true) }

    var editingReturnDeduction by remember { mutableStateOf(false) }
    var returnDraftValue by remember { mutableStateOf("") }
    var returnDraftPristine by remember { mutableStateOf(true) }

    val activeInlineItem = remember(cart, inlineEditItemId) {
        if (inlineEditItemId == null) null else cart.find { it.id == inlineEditItemId }
    }
    if (inlineEditItemId != null && activeInlineItem == null) {
        inlineEditItemId = null
    }

    fun startReturnDeductionEdit() {
        inlineEditItemId = null
        editingReturnDeduction = true
        returnDraftValue = if (returnDeductionDa > 0.0) round(returnDeductionDa).toInt().toString() else ""
        returnDraftPristine = true
    }

    fun applyReturnDeductionEdit() {
        val parsed = (returnDraftValue.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        onSetReturnDeduction(parsed)
        editingReturnDeduction = false
    }

    fun startInlineEdit(item: CartItem, field: CartInlineEditField) {
        editingReturnDeduction = false
        val initialText = when (field) {
            CartInlineEditField.UNIT_PRICE -> {
                val v = if (item.isSoldByPiece && item.cartons == 0 && item.prixPiece > 0.0) item.prixPiece else item.prixUnitaire
                if (v % 1.0 == 0.0) v.toInt().toString() else fmtCartNum(v)
            }
            CartInlineEditField.PIECE_PRICE -> {
                val v = item.effectiveLoosePieceRate
                if (v % 1.0 == 0.0) v.toInt().toString() else fmtCartNum(v)
            }
            CartInlineEditField.METERS_WANTED -> {
                if (item.m2Total > 0.0) fmtCartNum(item.m2Total) else ""
            }
            CartInlineEditField.CARTONS_DIRECT -> item.cartons.coerceAtLeast(1).toString()
            CartInlineEditField.PIECES_DIRECT -> {
                val p = if (item.isSoldByPiece && item.cartons == 0) item.pieces else item.pieces.coerceAtLeast(item.cartons)
                p.coerceAtLeast(1).toString()
            }
            CartInlineEditField.COLISAGE_M2 -> fmtCartNum(item.m2Carton.coerceAtLeast(0.01))
        }
        inlineEditItemId = item.id
        inlineEditField = field
        inlineEditValue = initialText
        inlineEditPristine = true
    }

    fun applyInlineEdit() {
        val item = activeInlineItem ?: return
        val parsed = (inlineEditValue.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val isPieceOnlyRow = item.isSoldByPiece && item.cartons == 0
        when (inlineEditField) {
            CartInlineEditField.UNIT_PRICE -> {
                if (isPieceOnlyRow) {
                    onUpdateCartItemDirect(
                        item.id, item.name, item.cartons, item.pieces,
                        item.m2Carton, item.pcs, parsed, parsed
                    )
                } else {
                    onUpdateCartItemDirect(
                        item.id, item.name, item.cartons, item.pieces,
                        item.m2Carton, item.pcs, parsed, item.prixPiece
                    )
                }
            }
            CartInlineEditField.PIECE_PRICE -> {
                onUpdateCartItemDirect(
                    item.id, item.name, item.cartons, item.pieces,
                    item.m2Carton, item.pcs, item.prixUnitaire, parsed
                )
            }
            CartInlineEditField.METERS_WANTED -> {
                if (parsed > 0.0) {
                    onUpdateCartItemMeters(item.id, parsed)
                }
            }
            CartInlineEditField.CARTONS_DIRECT -> {
                val nextCtn = parsed.toInt().coerceAtLeast(1)
                onUpdateCartItemDirect(
                    item.id, item.name, nextCtn, item.pieces,
                    item.m2Carton, item.pcs, item.prixUnitaire, item.prixPiece
                )
            }
            CartInlineEditField.PIECES_DIRECT -> {
                val nextPcs = parsed.toInt().coerceAtLeast(1)
                if (isPieceOnlyRow) {
                    onUpdateCartItemDirect(
                        item.id, item.name, 0, nextPcs,
                        item.m2Carton, item.pcs, item.prixUnitaire,
                        if (item.prixPiece > 0.0) item.prixPiece else item.prixUnitaire
                    )
                } else {
                    onUpdateCartItemDirect(
                        item.id, item.name, nextPcs, 0,
                        item.m2Carton, item.pcs, item.prixUnitaire, item.prixPiece
                    )
                }
            }
            CartInlineEditField.COLISAGE_M2 -> {
                if (parsed > 0.01) {
                    onUpdateCartItemDirect(
                        item.id, item.name, item.cartons, item.pieces,
                        parsed, item.pcs, item.prixUnitaire, item.prixPiece
                    )
                }
            }
        }
        inlineEditItemId = null
    }

    val totalCartons = cart.sumOf { it.cartons }
    val totalM2 = cart.sumOf { it.m2Total }
    val totalLines = cart.size + freeLines.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.CasaceramCanvasGradient)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("panier_panel_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. BOLD SHOWROOM PANIER HEADER
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.3.dp, com.example.ui.theme.BrandPinkLilac.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(com.example.ui.theme.CasaceramHeaderGradient)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (editingInvoice != null) "Édition #${editingInvoice.reference}" else "Mon Panier",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        color = OnDark,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderStatPill("$totalLines art.", Cyan300, Cyan950)
                        if (totalCartons > 0) HeaderStatPill("$totalCartons ctn", Amber300, Amber950)
                        if (totalM2 > 0.0) HeaderStatPill("${formatM2(totalM2)} m²", Emerald300, Emerald950)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (heldCartsCount > 0 && onOpenHeldCarts != null) {
                        Surface(
                            onClick = onOpenHeldCarts,
                            shape = RoundedCornerShape(10.dp),
                            color = Cyan950,
                            border = BorderStroke(1.dp, Cyan400),
                            modifier = Modifier.height(40.dp).testTag("panier_open_held_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text("Att.($heldCartsCount)", style = MaterialTheme.typography.labelMedium, color = Cyan300, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    if ((cart.isNotEmpty() || freeLines.isNotEmpty()) && onHoldCart != null) {
                        Surface(
                            onClick = {
                                inlineEditItemId = null
                                onHoldCart()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Amber950,
                            border = BorderStroke(1.dp, Amber400),
                            modifier = Modifier.height(40.dp).testTag("pos_hold_cart_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Icon(Icons.Default.Pause, contentDescription = "Mettre en attente", tint = Amber300, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (cart.isNotEmpty() || freeLines.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                inlineEditItemId = null
                                onClearCart()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Vider panier", tint = Rose400, modifier = Modifier.size(22.dp))
                        }
                    }
                    if (onCloseSheet != null) {
                        Button(
                            onClick = onCloseSheet,
                            modifier = Modifier.height(40.dp).testTag("panier_close_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer panier", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 2. QUICK ADD BAR INSIDE PANIER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onCloseSheet != null) {
                OutlinedButton(
                    onClick = onCloseSheet,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.3.dp, Cyan500),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Cyan400, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Catalogue", color = Cyan300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
            Button(
                onClick = onOpenOneTimeProduct,
                modifier = Modifier
                    .weight(1.1f)
                    .height(42.dp)
                    .testTag("panier_add_onetime_btn"),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Article Libre", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            Button(
                onClick = onOpenDivers,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("panier_add_accessory_btn"),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Accessoire", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        // 3. CART ITEMS LIST (High-Contrast, Larger Fonts, Direct Mètres Input)
        if (cart.isEmpty() && freeLines.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Navy900,
                        border = BorderStroke(1.5.dp, Slate700),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Cyan400, modifier = Modifier.size(36.dp))
                        }
                    }
                    Text("Votre panier est vide", color = OnDark, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    Text("Ajoutez un modèle du catalogue, un Article Libre ou un Accessoire", color = Slate400, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                state = cartListState,
                modifier = Modifier
                    .weight(1f, fill = true)
                    .fillMaxWidth()
                    .testTag("panier_items_list"),
                contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(cart, key = { index, item -> "${item.id.ifBlank { "c" }}_$index" }) { index, item ->
                    val isOneTime = item.productId.startsWith("onetime_")
                    val is120x60Row = com.example.data.model.isTile120x60(item.dimension)
                    val isPieceOnlyRow = (item.isSoldByPiece && item.cartons == 0) || is120x60Row
                    val isBagRow = isSoldByBag(item.name)
                    val is8x45Row = isPlinthe8x45(item.dimension)
                    val isOneTimeExactM2Row = isOneTime && !item.isSoldByPiece && !is120x60Row && !is8x45Row &&
                        item.cartons == 0 && item.pieces == 0 && item.m2Total > 0.0
                    val isStandardTileRow = !isPieceOnlyRow && !isBagRow && !is8x45Row && !isOneTimeExactM2Row
                    val canAddLoosePieces = isStandardTileRow && item.cartons > 0
                    val catalogProd = catalogById[item.productId]
                    val itemDesignation = formatCartItemDesignation(item, catalogProd)
                    val isCcActive = item.isCc || (
                        !item.choix.equals("1er Choix", ignoreCase = true) &&
                            itemDesignation.contains(Regex("""(?:^|\s|•)CC(?:\s|$)"""))
                        )
                    val canEditThisPrice = canModifyPrices || isOneTime
                    val isEditingThisItem = inlineEditItemId == item.id
                    val isEditingQty = isEditingThisItem && inlineEditField in setOf(
                        CartInlineEditField.METERS_WANTED,
                        CartInlineEditField.CARTONS_DIRECT,
                        CartInlineEditField.PIECES_DIRECT
                    )
                    val isEditingUnitPrice = isEditingThisItem && inlineEditField == CartInlineEditField.UNIT_PRICE
                    val isEditingPiecePrice = isEditingThisItem && inlineEditField == CartInlineEditField.PIECE_PRICE

                    val priceUnitSuffix = when {
                        isBagRow -> "/sac"
                        isPieceOnlyRow -> "/pc"
                        is8x45Row -> "/ctn"
                        else -> "/m²"
                    }
                    val displayUnitPrice = if (isPieceOnlyRow && item.prixPiece > 0.0) item.prixPiece else item.prixUnitaire
                    val itemVisualColor = remember(item.id, itemDesignation, catalogProd?.colorName) {
                        if (catalogProd != null) {
                            resolvePrimaryTileVisualColor(catalogProd, itemDesignation)
                        } else {
                            itemDesignation.split(' ', '-', '/', '•').firstNotNullOfOrNull { resolveColorSpecForToken(it) }
                        }
                    }
                    val colorizedItemTitle = remember(itemDesignation) {
                        buildColorizedDesignation(itemDesignation, baseColor = OnDark, highlightEnabled = true, isLightSurface = false)
                    }
                    val accentStripe = when {
                        isEditingThisItem -> Emerald400
                        itemVisualColor != null -> itemVisualColor.swatchColor
                        isCcActive -> BannerGold
                        isBagRow -> Amber500
                        isPieceOnlyRow -> Purple500
                        isOneTime -> Amber400
                        else -> Cyan400
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panier_cart_item_${item.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = Navy900,
                        border = BorderStroke(
                            if (isEditingThisItem) 2.dp else 1.2.dp,
                            if (isEditingThisItem) Emerald400 else (itemVisualColor?.accentBorderColor ?: accentStripe).copy(alpha = 0.6f)
                        ),
                        shadowElevation = 3.dp
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            // Left color-coded visual accent stripe for instant item recognition
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .fillMaxHeight()
                                    .background(accentStripe)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                // ROW 1: #Index + BIG Colorized Product Name + Format/Libre Pill + CC + Delete
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Item Number Badge
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = (itemVisualColor?.pillBackground ?: accentStripe.copy(alpha = 0.2f)),
                                        border = BorderStroke(1.dp, (itemVisualColor?.accentBorderColor ?: accentStripe).copy(alpha = 0.75f)),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = itemVisualColor?.textColor ?: OnDark,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = colorizedItemTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 17.sp,
                                                lineHeight = 21.sp
                                            ),
                                            color = OnDark,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (item.dimension.isNotBlank()) {
                                                MiniTagBadge(
                                                    text = item.dimension,
                                                    bg = Slate950,
                                                    fg = BannerCyan,
                                                    border = Cyan500.copy(alpha = 0.5f)
                                                )
                                            }
                                            if (isOneTime) {
                                                MiniTagBadge(
                                                    text = "LIBRE",
                                                    bg = Amber950,
                                                    fg = Amber300,
                                                    border = Amber500
                                                )
                                            }
                                            if (isStandardTileRow) {
                                                Text(
                                                    text = "${formatM2(item.m2Carton)} m²/ctn",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Slate400,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // CC + Delete compact actions
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Surface(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onToggleCartItemCc(item.id) }
                                                .testTag("cart_cc_btn_${item.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCcActive) Amber500 else Slate950,
                                            border = BorderStroke(1.3.dp, if (isCcActive) BannerGold else Slate700)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "CC",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isCcActive) OnGold else Slate200,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    if (inlineEditItemId == item.id) inlineEditItemId = null
                                                    onRemoveCartItem(item.id)
                                                }
                                                .testTag("cart_remove_btn_${item.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Rose950,
                                            border = BorderStroke(1.3.dp, Rose500)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Delete, contentDescription = "Supprimer article", tint = Rose300, modifier = Modifier.size(19.dp))
                                            }
                                        }
                                    }
                                }

                                // ROW 2: BIG QUANTITY & DIRECT MÈTRES INPUT STRIP ( [−]  [ Tappable m² / Qty ✎ ]  [+] )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onAdjustCartItemCarton(item.id, -1) }
                                            .testTag("cart_qty_minus_${item.id}"),
                                        color = Rose950,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.4.dp, Rose500)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Remove, contentDescription = "Diminuer quantité", tint = Rose300, modifier = Modifier.size(22.dp))
                                        }
                                    }

                                    // Center Tappable Quantity / Mètres Pill — tap to enter exact m² or qty!
                                    Surface(
                                        onClick = {
                                            val defaultField = when {
                                                isStandardTileRow || isOneTimeExactM2Row -> CartInlineEditField.METERS_WANTED
                                                is8x45Row -> CartInlineEditField.CARTONS_DIRECT
                                                else -> CartInlineEditField.PIECES_DIRECT
                                            }
                                            startInlineEdit(item, defaultField)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("cart_qty_input_btn_${item.id}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isEditingQty) Emerald950 else Slate950,
                                        border = BorderStroke(
                                            if (isEditingQty) 2.dp else 1.4.dp,
                                            if (isEditingQty) Emerald400 else Cyan500.copy(alpha = 0.75f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = when {
                                                        isBagRow -> "${item.pieces.coerceAtLeast(item.cartons)} sac(s)"
                                                        isPieceOnlyRow -> "${item.pieces} pcs"
                                                        is8x45Row -> "${item.cartons} carton(s)"
                                                        isOneTimeExactM2Row -> "${formatM2(item.m2Total)} m²"
                                                        else -> "${formatM2(item.m2Total)} m²  •  ${item.cartons} ctn"
                                                    },
                                                    style = PosNumericTextStyle.copy(fontSize = 17.sp),
                                                    color = when {
                                                        isEditingQty -> Emerald300
                                                        isPieceOnlyRow -> Yellow300
                                                        isBagRow || is8x45Row -> Amber300
                                                        else -> OnDark
                                                    },
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = when {
                                                        isStandardTileRow -> "Appuyer pour saisir m² ou cartons"
                                                        isOneTimeExactM2Row -> "Appuyer pour modifier les m²"
                                                        isBagRow -> "Appuyer pour saisir nb sacs"
                                                        isPieceOnlyRow -> "Appuyer pour saisir nb pièces"
                                                        else -> "Appuyer pour saisir nb cartons"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isEditingQty) Emerald300 else BannerCyan,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Saisir quantité ou mètres",
                                                tint = if (isEditingQty) Emerald300 else Cyan400,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onAdjustCartItemCarton(item.id, 1) }
                                            .testTag("cart_qty_plus_${item.id}"),
                                        color = Emerald950,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.4.dp, Emerald500)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = "Augmenter quantité", tint = Emerald300, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }

                                // ROW 3: Tappable Unit Price Pill + Editable m²/crt Pill + BIG EMERALD LINE SUBTOTAL
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isStandardTileRow) {
                                            val isEditingColisage = inlineEditItemId == item.id && inlineEditField == CartInlineEditField.COLISAGE_M2
                                            Surface(
                                                onClick = { startInlineEdit(item, CartInlineEditField.COLISAGE_M2) },
                                                modifier = Modifier
                                                    .heightIn(min = 40.dp)
                                                    .testTag("cart_inline_colisage_btn_${item.id}"),
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isEditingColisage) Yellow950 else Slate950,
                                                border = BorderStroke(
                                                    if (isEditingColisage) 2.dp else 1.2.dp,
                                                    if (isEditingColisage) Yellow400 else Yellow500.copy(alpha = 0.65f)
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = "${fmtCartNum(item.m2Carton)} m²/c",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Yellow300,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = "Modifier m² par carton",
                                                        tint = Yellow400,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = { if (canEditThisPrice) startInlineEdit(item, CartInlineEditField.UNIT_PRICE) },
                                        enabled = canEditThisPrice,
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .testTag("cart_inline_price_btn_${item.id}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isEditingUnitPrice) Emerald950 else Slate950,
                                        border = BorderStroke(
                                            if (isEditingUnitPrice) 2.dp else 1.2.dp,
                                            when {
                                                isEditingUnitPrice -> Emerald400
                                                canEditThisPrice -> Amber500.copy(alpha = 0.75f)
                                                else -> Slate800
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "${formatDa(displayUnitPrice)}$priceUnitSuffix",
                                                style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                                color = if (isEditingUnitPrice) Emerald300 else Amber300,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1
                                            )
                                            if (canEditThisPrice) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Modifier le prix",
                                                    tint = if (isEditingUnitPrice) Emerald300 else Amber400,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    }

                                    Text(
                                        text = formatDa(item.sousTotal),
                                        style = PosNumericTextStyle.copy(fontSize = 20.sp),
                                        color = Emerald400,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }

                                // ROW 4: Optional Loose Pieces (0..5) for standard tiles (clean compact bar)
                                if (canAddLoosePieces) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cart_loose_pieces_row_${item.id}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Slate950,
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isEditingPiecePrice -> Emerald400
                                                item.pieces > 0 -> Yellow500.copy(alpha = 0.7f)
                                                else -> Slate800
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    onClick = { onAdjustCartItemLoosePiece(item.id, -1) },
                                                    enabled = item.pieces > 0,
                                                    modifier = Modifier
                                                        .size(width = 34.dp, height = 32.dp)
                                                        .testTag("cart_loose_piece_minus_${item.id}"),
                                                    color = if (item.pieces > 0) Rose950 else Slate850,
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, if (item.pieces > 0) Rose500 else Slate700)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.Remove, contentDescription = "Retirer 1 pièce", tint = if (item.pieces > 0) Rose300 else Slate400, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                                Text(
                                                    text = if (item.pieces > 0) "+${item.pieces} pc" else "0/5 pc",
                                                    style = PosNumericTextStyle.copy(fontSize = 14.sp),
                                                    color = if (item.pieces > 0) Yellow300 else Slate400
                                                )
                                                Surface(
                                                    onClick = { onAdjustCartItemLoosePiece(item.id, 1) },
                                                    enabled = item.pieces < 5,
                                                    modifier = Modifier
                                                        .size(width = 34.dp, height = 32.dp)
                                                        .testTag("cart_loose_piece_plus_${item.id}"),
                                                    color = if (item.pieces < 5) Yellow950 else Slate850,
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, if (item.pieces < 5) Yellow500 else Slate700)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.Add, contentDescription = "Ajouter 1 pièce", tint = if (item.pieces < 5) Yellow300 else Slate400, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                            }

                                            if (item.pieces > 0) {
                                                Surface(
                                                    onClick = { if (canEditThisPrice) startInlineEdit(item, CartInlineEditField.PIECE_PRICE) },
                                                    enabled = canEditThisPrice,
                                                    modifier = Modifier.testTag("cart_inline_piece_price_btn_${item.id}"),
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isEditingPiecePrice) Emerald950 else Slate850,
                                                    border = BorderStroke(1.2.dp, if (isEditingPiecePrice) Emerald400 else Yellow500.copy(alpha = 0.7f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = "${formatDa(item.effectiveLoosePieceRate)}/pc",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (isEditingPiecePrice) Emerald300 else Yellow300,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                        if (canEditThisPrice) {
                                                            Icon(Icons.Default.Edit, contentDescription = "Modifier prix pièce", tint = Yellow300, modifier = Modifier.size(12.dp))
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = "Pièces au détail",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Slate400,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Free Lines Cards (same clean big-font elevated styling)
                itemsIndexed(freeLines, key = { index, line -> "${line.id.ifBlank { "f" }}_$index" }) { index, line ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onEditFreeLine(line) }
                            .testTag("panier_free_item_${line.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = Navy900,
                        border = BorderStroke(1.3.dp, Amber500.copy(alpha = 0.75f)),
                        shadowElevation = 3.dp
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(Amber500))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Amber950,
                                        border = BorderStroke(1.dp, Amber500),
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("${cart.size + index + 1}", style = MaterialTheme.typography.labelLarge, color = Amber300, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.designation,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                            color = OnDark,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "${fmtCartNum(line.quantite)} ${line.unite} × ${formatDa(line.prixUnitaire)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Amber300,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Surface(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onEditFreeLine(line) }
                                                .testTag("free_edit_btn_${line.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Amber950,
                                            border = BorderStroke(1.3.dp, Amber500)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Edit, contentDescription = "Modifier article divers", tint = Amber300, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onRemoveFreeLine(line.id) }
                                                .testTag("free_remove_btn_${line.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Rose950,
                                            border = BorderStroke(1.3.dp, Rose500)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Delete, contentDescription = "Supprimer article divers", tint = Rose300, modifier = Modifier.size(19.dp))
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable { onAdjustFreeLineQty(line.id, -1.0) },
                                            color = Rose950,
                                            shape = RoundedCornerShape(11.dp),
                                            border = BorderStroke(1.3.dp, Rose500)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Remove, contentDescription = "Diminuer quantité", tint = Rose300, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Text(
                                            text = "${fmtCartNum(line.quantite)} ${line.unite}",
                                            style = PosNumericTextStyle.copy(fontSize = 17.sp),
                                            color = Amber300,
                                            fontWeight = FontWeight.Black
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable { onAdjustFreeLineQty(line.id, 1.0) },
                                            color = Emerald950,
                                            shape = RoundedCornerShape(11.dp),
                                            border = BorderStroke(1.3.dp, Emerald500)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Add, contentDescription = "Augmenter quantité", tint = Emerald300, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = formatDa(line.sousTotal),
                                        style = PosNumericTextStyle.copy(fontSize = 20.sp),
                                        color = Emerald400,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. DOCKED INLINE QUANTITY (MÈTRES / CARTONS / PIÈCES) & PRICE EDITOR
        AnimatedVisibility(
            visible = activeInlineItem != null,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            activeInlineItem?.let { editItem ->
                val isOneTime = editItem.productId.startsWith("onetime_")
                val isPieceOnlyRow = editItem.isSoldByPiece && editItem.cartons == 0
                val isBagRow = isSoldByBag(editItem.name)
                val is8x45Row = isPlinthe8x45(editItem.dimension)
                val isExactM2Row = isOneTime && !editItem.isSoldByPiece && !is8x45Row &&
                    editItem.cartons == 0 && editItem.pieces == 0 && editItem.m2Total > 0.0
                val supportsMetersAndCartonsToggle = !isPieceOnlyRow && !isBagRow && !is8x45Row && !isExactM2Row &&
                    (inlineEditField == CartInlineEditField.METERS_WANTED || inlineEditField == CartInlineEditField.CARTONS_DIRECT)

                val parsedVal = (inlineEditValue.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                val allowDecimal = inlineEditField in setOf(
                    CartInlineEditField.METERS_WANTED,
                    CartInlineEditField.UNIT_PRICE,
                    CartInlineEditField.PIECE_PRICE,
                    CartInlineEditField.COLISAGE_M2
                )
                val quickChips = when (inlineEditField) {
                    CartInlineEditField.METERS_WANTED -> listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+20" to 20.0)
                    CartInlineEditField.CARTONS_DIRECT,
                    CartInlineEditField.PIECES_DIRECT -> listOf("+1" to 1.0, "+5" to 5.0, "+10" to 10.0, "+20" to 20.0)
                    CartInlineEditField.UNIT_PRICE,
                    CartInlineEditField.PIECE_PRICE -> listOf("+50" to 50.0, "+100" to 100.0, "-50" to -50.0)
                    CartInlineEditField.COLISAGE_M2 -> listOf("+0.01" to 0.01, "+0.1" to 0.1, "-0.01" to -0.01)
                }

                val editLabel = when (inlineEditField) {
                    CartInlineEditField.METERS_WANTED -> "Saisir Surface voulue (m²)"
                    CartInlineEditField.CARTONS_DIRECT -> "Saisir Nombre de Cartons"
                    CartInlineEditField.PIECES_DIRECT -> if (isBagRow) "Saisir Nombre de Sacs" else "Saisir Nombre de Pièces"
                    CartInlineEditField.COLISAGE_M2 -> "Corriger m² / Carton"
                    CartInlineEditField.PIECE_PRICE -> "Prix / Pièce (DA)"
                    CartInlineEditField.UNIT_PRICE -> when {
                        isBagRow -> "Prix / Sac (DA)"
                        isPieceOnlyRow -> "Prix / Pièce (DA)"
                        is8x45Row -> "Prix / Carton (DA)"
                        else -> "Prix / m² (DA)"
                    }
                }
                val livePreviewText = when (inlineEditField) {
                    CartInlineEditField.METERS_WANTED -> {
                        if (isExactM2Row) {
                            "${inlineEditValue.ifBlank { "0" }} m² • ${formatDa(parsedVal * editItem.prixUnitaire)}"
                        } else {
                            val (ctn, realM2) = previewCartMetersConversion(parsedVal, editItem.m2Carton)
                            val (_, estTotal) = TileCalculatorMath.calculateCartItemTotals(
                                cartons = ctn,
                                pieces = editItem.pieces,
                                m2PerCarton = editItem.m2Carton,
                                pcsPerCarton = editItem.pcs,
                                prixPerM2 = editItem.prixUnitaire,
                                prixParPiece = editItem.prixPiece
                            )
                            "${inlineEditValue.ifBlank { "0" }} m² → $ctn ctn (${formatM2(realM2)} m²) • ${formatDa(estTotal)}"
                        }
                    }
                    CartInlineEditField.CARTONS_DIRECT -> {
                        val ctn = parsedVal.toInt().coerceAtLeast(0)
                        if (is8x45Row) "$ctn ctn • ${formatDa(ctn * editItem.prixUnitaire)}"
                        else {
                            val realM2 = round(ctn * editItem.m2Carton * 100.0) / 100.0
                            "$ctn ctn = ${formatM2(realM2)} m² • ${formatDa(realM2 * editItem.prixUnitaire)}"
                        }
                    }
                    CartInlineEditField.PIECES_DIRECT -> {
                        val p = parsedVal.toInt().coerceAtLeast(0)
                        val unitRate = if (isPieceOnlyRow && editItem.prixPiece > 0.0) editItem.prixPiece else editItem.prixUnitaire
                        val unitWord = if (isBagRow) "sacs" else "pcs"
                        "$p $unitWord • ${formatDa(p * unitRate)}"
                    }
                    CartInlineEditField.COLISAGE_M2 -> {
                        val newM2Ctn = parsedVal.coerceAtLeast(0.01)
                        val nextM2 = round(editItem.cartons * newM2Ctn * 100.0) / 100.0
                        "${editItem.cartons} ctn × ${fmtCartNum(newM2Ctn)} = ${formatM2(nextM2)} m² • ${formatDa(nextM2 * editItem.prixUnitaire)}"
                    }
                    CartInlineEditField.UNIT_PRICE,
                    CartInlineEditField.PIECE_PRICE -> "${inlineEditValue.ifBlank { "0" }} DA"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cart_inline_price_editor"),
                    shape = RoundedCornerShape(15.dp),
                    color = Navy950,
                    border = BorderStroke(1.8.dp, if (inlineEditField == CartInlineEditField.METERS_WANTED) Cyan400 else Emerald500)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Mode switch (Mètres m² vs Cartons) when editing standard tile quantity
                        if (supportsMetersAndCartonsToggle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        inlineEditField = CartInlineEditField.METERS_WANTED
                                        inlineEditValue = fmtCartNum(editItem.m2Total)
                                        inlineEditPristine = true
                                    },
                                    modifier = Modifier.weight(1f).height(34.dp).testTag("cart_inline_mode_meters"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (inlineEditField == CartInlineEditField.METERS_WANTED) Cyan500 else Slate900,
                                    border = BorderStroke(1.dp, if (inlineEditField == CartInlineEditField.METERS_WANTED) Cyan400 else Slate700)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Surface (m²)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (inlineEditField == CartInlineEditField.METERS_WANTED) OnGold else Slate200,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        inlineEditField = CartInlineEditField.CARTONS_DIRECT
                                        inlineEditValue = editItem.cartons.coerceAtLeast(1).toString()
                                        inlineEditPristine = true
                                    },
                                    modifier = Modifier.weight(1f).height(34.dp).testTag("cart_inline_mode_cartons"),
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (inlineEditField == CartInlineEditField.CARTONS_DIRECT) Amber500 else Slate900,
                                    border = BorderStroke(1.dp, if (inlineEditField == CartInlineEditField.CARTONS_DIRECT) Amber500 else Slate700)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Cartons",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (inlineEditField == CartInlineEditField.CARTONS_DIRECT) OnGold else Slate200,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = editLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Cyan300,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = livePreviewText,
                                    style = PosNumericTextStyle.copy(fontSize = 16.sp),
                                    color = BannerGold,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("cart_inline_price_value")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { inlineEditItemId = null },
                                    modifier = Modifier.height(38.dp).testTag("cart_inline_price_cancel_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, Slate700),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Annuler", tint = Slate200, modifier = Modifier.size(16.dp))
                                }
                                Button(
                                    onClick = { applyInlineEdit() },
                                    modifier = Modifier.height(38.dp).testTag("cart_inline_price_apply_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Valider", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("OK", fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        NonImeNumericKeypad(
                            onKeyPress = { key ->
                                val (nextVal, nextPristine) = applyKeypadInput(
                                    current = inlineEditValue,
                                    key = key,
                                    allowDecimal = allowDecimal,
                                    isPristine = inlineEditPristine
                                )
                                inlineEditValue = nextVal
                                inlineEditPristine = nextPristine
                            },
                            allowDecimal = allowDecimal,
                            quickChips = quickChips,
                            onQuickDelta = { delta ->
                                inlineEditValue = applyKeypadQuickDelta(
                                    current = inlineEditValue,
                                    delta = delta,
                                    allowDecimal = allowDecimal
                                )
                                inlineEditPristine = false
                            },
                            compact = true,
                            ultraCompact = true,
                            onValidate = { applyInlineEdit() }
                        )
                    }
                }
            }
        }

        // 5. INLINE DÉDUCTION RETOUR (DA) EDITOR
        AnimatedVisibility(
            visible = editingReturnDeduction,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cart_return_deduction_editor"),
                shape = RoundedCornerShape(14.dp),
                color = Navy950,
                border = BorderStroke(1.8.dp, Rose500)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Déduction Retour Client (DA)", style = MaterialTheme.typography.labelSmall, color = Rose300, fontWeight = FontWeight.Black)
                            Text(
                                text = "- ${returnDraftValue.ifBlank { "0" }} DA",
                                style = PosNumericTextStyle.copy(fontSize = 18.sp),
                                color = Rose400,
                                modifier = Modifier.testTag("cart_return_deduction_value")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onSetReturnDeduction(0.0)
                                    editingReturnDeduction = false
                                },
                                modifier = Modifier.height(38.dp).testTag("cart_return_deduction_clear_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, Slate700),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("0 DA", color = Slate200, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { applyReturnDeductionEdit() },
                                modifier = Modifier.height(38.dp).testTag("cart_return_deduction_apply_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Valider déduction retour", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("OK", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    NonImeNumericKeypad(
                        onKeyPress = { key ->
                            val (nextVal, nextPristine) = applyKeypadInput(
                                current = returnDraftValue,
                                key = key,
                                allowDecimal = false,
                                isPristine = returnDraftPristine
                            )
                            returnDraftValue = nextVal
                            returnDraftPristine = nextPristine
                        },
                        allowDecimal = false,
                        quickChips = listOf("+500" to 500.0, "+1000" to 1000.0, "+5000" to 5000.0),
                        onQuickDelta = { delta ->
                            returnDraftValue = applyKeypadQuickDelta(
                                current = returnDraftValue,
                                delta = delta,
                                allowDecimal = false
                            )
                            returnDraftPristine = false
                        },
                        compact = true,
                        ultraCompact = true,
                        onValidate = { applyReturnDeductionEdit() }
                    )
                }
            }
        }

        // 6. HIGH-CONTRAST PINNED TOTAL & CHECKOUT FOOTER
        val effectiveNetInCart = (totalBrut - returnDeductionDa).coerceAtLeast(0.0)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (cart.isNotEmpty() || freeLines.isNotEmpty()) {
                Surface(
                    onClick = {
                        if (editingReturnDeduction) applyReturnDeductionEdit() else startReturnDeductionEdit()
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = if (returnDeductionDa > 0.01) Rose950 else Navy900,
                    border = BorderStroke(1.2.dp, if (editingReturnDeduction || returnDeductionDa > 0.01) Rose500 else Slate700),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panier_return_deduction_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, tint = if (returnDeductionDa > 0.01) Rose300 else Slate400, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (returnDeductionDa > 0.01) "Déduction Retour" else "Déduire un retour (DA)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (returnDeductionDa > 0.01) Rose300 else Slate200,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (returnDeductionDa > 0.01) "-${formatDa(returnDeductionDa)}" else "0 DA",
                                style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                color = if (returnDeductionDa > 0.01) Rose400 else Slate400,
                                fontWeight = FontWeight.Black
                            )
                            Icon(Icons.Default.Edit, contentDescription = "Saisir déduction retour", tint = if (returnDeductionDa > 0.01) Rose300 else Amber400, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Navy950,
                border = BorderStroke(1.5.dp, Emerald500.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (returnDeductionDa > 0.01) "NET À PAYER" else "TOTAL PANIER",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate200,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = formatDa(effectiveNetInCart),
                        style = PosNumericTextStyle.copy(fontSize = 24.sp),
                        color = Emerald400,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Button(
                onClick = {
                    if (activeInlineItem != null) applyInlineEdit()
                    if (editingReturnDeduction) applyReturnDeductionEdit()
                    onOpenCheckout()
                },
                enabled = cart.isNotEmpty() || freeLines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("pos_checkout_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editingInvoice != null) "Mettre à jour la facture" else "Conclure la vente • ${formatDa(effectiveNetInCart)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HeaderStatPill(text: String, fg: Color, bg: Color) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MiniTagBadge(text: String, bg: Color, fg: Color, border: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
