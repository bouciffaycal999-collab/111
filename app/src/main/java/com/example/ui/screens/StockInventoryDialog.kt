// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.data.model.normalizeDimensionKey
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950

/**
 * Fast depot stock physical count ("Inventaire Rapide") modal:
 * Filter by Dimension, Usine, or search; type exact physical quantity directly
 * (auto-selects on focus so typing replaces the old number immediately) or use -1/+1;
 * see live unit + DA discrepancy, and apply all adjustments atomically in 1 tap.
 */
@Composable
fun StockInventoryDialog(
    products: List<TileProduct>,
    canViewPrixAchat: Boolean,
    onDismiss: () -> Unit,
    onApplyInventory: (Map<String, Int>) -> Unit
) {
    BackHandler { onDismiss() }
    var search by remember { mutableStateOf("") }
    var selectedUsine by remember { mutableStateOf("Toutes") }
    var selectedDimension by remember { mutableStateOf("Toutes") }

    val countedMap = remember(products) {
        mutableStateMapOf<String, Int>().apply {
            products.forEach { put(it.id, it.stock) }
        }
    }
    val textMap = remember(products) {
        mutableStateMapOf<String, TextFieldValue>().apply {
            products.forEach {
                val s = it.stock.toString()
                put(it.id, TextFieldValue(s, TextRange(s.length)))
            }
        }
    }

    val usines = remember(products) {
        listOf("Toutes") + products.map { it.usine.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val dimensions = remember(products) {
        listOf("Toutes") + products.map { normalizeDimensionKey(it.dimension) }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(products, search, selectedUsine, selectedDimension) {
        val q = search.trim().lowercase()
        products.filter { p ->
            val matchUsine = selectedUsine == "Toutes" || p.usine.equals(selectedUsine, ignoreCase = true)
            val matchDim = selectedDimension == "Toutes" || normalizeDimensionKey(p.dimension).equals(selectedDimension, ignoreCase = true)
            val matchQ = q.isEmpty() || p.name.lowercase().contains(q) || p.dimension.lowercase().contains(q) || p.usine.lowercase().contains(q)
            matchUsine && matchDim && matchQ
        }
    }

    val changedProducts = products.mapNotNull { p ->
        val counted = countedMap[p.id] ?: p.stock
        val delta = counted - p.stock
        if (delta != 0) Triple(p, counted, delta) else null
    }
    val netUnitDelta = changedProducts.sumOf { it.third }
    val netValueDelta = changedProducts.sumOf { (p, _, delta) ->
        if (p.isSoldByPiece) {
            val rate = if (p.prixAchat > 0.0) p.prixAchat else if (p.prixPiece > 0.0) p.prixPiece else p.prix
            delta * rate
        } else {
            val rate = if (p.prixAchat > 0.0) p.prixAchat else p.prix
            delta * p.m2Carton.coerceAtLeast(1.0) * rate
        }
    }

    fun setCountedValue(productId: String, nextVal: Int) {
        val safe = nextVal.coerceAtLeast(0)
        countedMap[productId] = safe
        val str = safe.toString()
        textMap[productId] = TextFieldValue(str, TextRange(str.length))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(10.dp)
                .testTag("stock_quick_inventory_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Amber500)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inventaire Rapide Dépôt", style = MaterialTheme.typography.titleMedium, color = BannerGold, fontWeight = FontWeight.Black)
                            Text("Tapez directement la quantité réelle ou ajustez avec − / +", style = MaterialTheme.typography.labelSmall, color = Cyan300)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("FERMER", fontWeight = FontWeight.Black) }
                    }
                }

                ClearableOutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Rechercher article, format ou usine...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth().testTag("inv_search_input")
                )

                if (dimensions.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dimensions.forEach { d ->
                            val active = selectedDimension == d
                            Surface(
                                onClick = { selectedDimension = d },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) Cyan950 else Slate850,
                                border = BorderStroke(1.dp, if (active) Cyan500 else Slate700)
                            ) {
                                Text(
                                    text = if (d == "Toutes") "Tous formats" else d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Cyan300 else Slate400,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (usines.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        usines.forEach { u ->
                            val active = selectedUsine == u
                            Surface(
                                onClick = { selectedUsine = u },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) Amber950 else Slate850,
                                border = BorderStroke(1.dp, if (active) Amber500 else Slate700)
                            ) {
                                Text(
                                    text = if (u == "Toutes") "Toutes usines" else u,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Amber300 else Slate400,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Live discrepancy strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        changedProducts.isEmpty() -> Slate950
                        netUnitDelta < 0 -> Rose950
                        else -> Emerald950
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            changedProducts.isEmpty() -> Slate800
                            netUnitDelta < 0 -> Rose500
                            else -> Emerald500
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Écarts saisis : ${changedProducts.size} art.",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate100,
                            fontWeight = FontWeight.Bold
                        )
                        val sign = if (netUnitDelta > 0) "+" else ""
                        val valuePart = if (canViewPrixAchat && changedProducts.isNotEmpty()) {
                            " (${if (netValueDelta > 0) "+" else ""}${formatDa(netValueDelta)})"
                        } else ""
                        Text(
                            text = "Écart net : ${sign}${netUnitDelta}$valuePart",
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                changedProducts.isEmpty() -> Slate400
                                netUnitDelta < 0 -> Rose300
                                else -> Emerald300
                            },
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        val counted = countedMap[p.id] ?: p.stock
                        val tfv = textMap[p.id] ?: TextFieldValue(counted.toString(), TextRange(counted.toString().length))
                        val delta = counted - p.stock
                        val unitShort = if (p.isSoldByPiece) "pc" else "crt"

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Slate950,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    delta < 0 -> Rose500
                                    delta > 0 -> Emerald500
                                    else -> Slate800
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Slate100,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaPrefix = listOf(p.dimension, p.usine).filter { it.isNotBlank() }.joinToString(" • ")
                                    val deltaStr = when {
                                        delta > 0 -> " • Écart: +$delta $unitShort"
                                        delta < 0 -> " • Écart: $delta $unitShort"
                                        else -> " • OK"
                                    }
                                    Text(
                                        text = "${if (metaPrefix.isNotBlank()) "$metaPrefix • " else ""}Théor.: ${p.stock} $unitShort$deltaStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            delta > 0 -> Emerald300
                                            delta < 0 -> Rose400
                                            else -> Slate400
                                        },
                                        fontWeight = if (delta != 0) FontWeight.Black else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { setCountedValue(p.id, counted - 1) },
                                        modifier = Modifier.size(44.dp).testTag("inv_minus_${p.id}")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Moins 1", tint = Rose300)
                                    }

                                    // Direct numeric input box — auto-selects on focus so typing replaces the old number immediately
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (delta != 0) Amber950.copy(alpha = 0.65f) else Slate850,
                                        border = BorderStroke(
                                            1.2.dp,
                                            when {
                                                delta > 0 -> Emerald500
                                                delta < 0 -> Rose500
                                                else -> Slate700
                                            }
                                        ),
                                        modifier = Modifier.width(74.dp).height(44.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                                        ) {
                                            BasicTextField(
                                                value = tfv,
                                                onValueChange = { incoming ->
                                                    val digits = incoming.text.filter { it.isDigit() }.take(6)
                                                    textMap[p.id] = incoming.copy(
                                                        text = digits,
                                                        selection = TextRange(digits.length)
                                                    )
                                                    countedMap[p.id] = digits.toIntOrNull() ?: 0
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                cursorBrush = SolidColor(Amber300),
                                                textStyle = PosNumericTextStyle.copy(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (delta != 0) Amber300 else Slate100,
                                                    textAlign = TextAlign.Center
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusChanged { focusState ->
                                                        if (focusState.isFocused) {
                                                            // Select all on focus so typing replaces the existing number directly
                                                            val cur = textMap[p.id]?.text ?: counted.toString()
                                                            textMap[p.id] = TextFieldValue(cur, TextRange(0, cur.length))
                                                        } else {
                                                            // Normalize empty input back to 0 on blur
                                                            val safe = countedMap[p.id] ?: p.stock
                                                            val norm = safe.toString()
                                                            textMap[p.id] = TextFieldValue(norm, TextRange(norm.length))
                                                        }
                                                    }
                                                    .testTag("inv_qty_input_${p.id}")
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { setCountedValue(p.id, counted + 1) },
                                        modifier = Modifier.size(44.dp).testTag("inv_plus_${p.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Plus 1", tint = Emerald300)
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val deltaMap = changedProducts.associate { (p, counted, _) -> p.id to counted }
                        onApplyInventory(deltaMap)
                    },
                    enabled = changedProducts.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stock_inventory_apply_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Appliquer l'Inventaire (${changedProducts.size} ajustement(s))", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
