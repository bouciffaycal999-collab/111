// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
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
 * Filter by Usine or search, adjust physical cartons vs theoretical stock,
 * see live carton + DA discrepancy, and apply all adjustments atomically in 1 tap.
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
    val countedMap = remember(products) {
        mutableStateMapOf<String, Int>().apply {
            products.forEach { put(it.id, it.stock) }
        }
    }

    val usines = remember(products) {
        listOf("Toutes") + products.map { it.usine }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filtered = remember(products, search, selectedUsine) {
        val q = search.trim().lowercase()
        products.filter { p ->
            val matchUsine = selectedUsine == "Toutes" || p.usine.equals(selectedUsine, ignoreCase = true)
            val matchQ = q.isEmpty() || p.name.lowercase().contains(q) || p.dimension.lowercase().contains(q) || p.usine.lowercase().contains(q)
            matchUsine && matchQ
        }
    }

    val changedProducts = products.mapNotNull { p ->
        val counted = countedMap[p.id] ?: p.stock
        val delta = counted - p.stock
        if (delta != 0) Triple(p, counted, delta) else null
    }
    val netCartonDelta = changedProducts.sumOf { it.third }
    val netValueDelta = changedProducts.sumOf { (p, _, delta) ->
        val rate = if (p.prixAchat > 0.0) p.prixAchat else p.prix
        delta * p.m2Carton.coerceAtLeast(1.0) * rate
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(12.dp)
                .testTag("stock_quick_inventory_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Amber500)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inventaire Rapide Dépôt", style = MaterialTheme.typography.titleMedium, color = BannerGold, fontWeight = FontWeight.Black)
                            Text("Comparez le stock physique au stock théorique", style = MaterialTheme.typography.labelSmall, color = Cyan300)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", fontWeight = FontWeight.Black) }
                    }
                }

                ClearableOutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filtrer par nom ou dimension...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth()
                )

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
                                text = u,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Amber300 else Slate400,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Live discrepancy strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        changedProducts.isEmpty() -> Slate950
                        netCartonDelta < 0 -> Rose950
                        else -> Emerald950
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            changedProducts.isEmpty() -> Slate800
                            netCartonDelta < 0 -> Rose500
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
                        val sign = if (netCartonDelta > 0) "+" else ""
                        val valuePart = if (canViewPrixAchat && changedProducts.isNotEmpty()) {
                            " (${if (netValueDelta > 0) "+" else ""}${formatDa(netValueDelta)})"
                        } else ""
                        Text(
                            text = "Écart net : ${sign}${netCartonDelta} crt$valuePart",
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                changedProducts.isEmpty() -> Slate400
                                netCartonDelta < 0 -> Rose300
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
                        val delta = counted - p.stock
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                    val deltaStr = when {
                                        delta > 0 -> " • Écart: +$delta crt"
                                        delta < 0 -> " • Écart: $delta crt"
                                        else -> " • OK"
                                    }
                                    Text(
                                        text = "${p.usine} • Théorique: ${p.stock} crt$deltaStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            delta > 0 -> Emerald300
                                            delta < 0 -> Rose400
                                            else -> Slate400
                                        },
                                        fontWeight = if (delta != 0) FontWeight.Black else FontWeight.Normal
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { countedMap[p.id] = (counted - 1).coerceAtLeast(0) },
                                        modifier = Modifier.testTag("inv_minus_${p.id}")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Moins", tint = Rose300)
                                    }
                                    Text(
                                        text = "$counted",
                                        style = PosNumericTextStyle.copy(fontSize = 16.sp),
                                        color = if (delta != 0) Amber300 else Slate100
                                    )
                                    IconButton(
                                        onClick = { countedMap[p.id] = counted + 1 },
                                        modifier = Modifier.testTag("inv_plus_${p.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Plus", tint = Emerald300)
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
