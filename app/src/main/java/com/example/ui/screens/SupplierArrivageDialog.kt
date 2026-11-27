// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Supplier
import com.example.data.model.SupplierArrivalLine
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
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
 * Atomic "Bon d'Entrée / Arrivage Usine" modal:
 * Lets Admin/Gérant receive factory cartons, update purchase cost + Bain/Calibre,
 * record immediate cash payment (Caisse sortie), and reconcile supplier debt in one tap.
 */
@Composable
fun SupplierArrivageDialog(
    supplier: Supplier,
    products: List<TileProduct>,
    onDismiss: () -> Unit,
    onConfirm: (
        lines: List<SupplierArrivalLine>,
        paidNow: Double,
        blRef: String?,
        note: String
    ) -> Unit
) {
    BackHandler { onDismiss() }
    var search by remember { mutableStateOf("") }
    var onlySupplierFactory by remember {
        mutableStateOf(supplier.usineRepresentee.isNotBlank() && products.any { it.usine.equals(supplier.usineRepresentee, ignoreCase = true) })
    }
    var blRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var paidNowStr by remember { mutableStateOf("0") }

    val draftLines = remember { mutableStateListOf<SupplierArrivalLine>() }
    var selectedProduct by remember { mutableStateOf<TileProduct?>(null) }
    var lineCartonsStr by remember { mutableStateOf("20") }
    var linePrixAchatStr by remember { mutableStateOf("") }

    val candidateProducts = remember(products, search, onlySupplierFactory, supplier.usineRepresentee) {
        val q = search.trim().lowercase()
        products.filter { p ->
            val matchFactory = !onlySupplierFactory || p.usine.equals(supplier.usineRepresentee, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.usine.lowercase().contains(q) ||
                p.dimension.lowercase().contains(q)
            matchFactory && matchQuery
        }.take(25)
    }

    val totalCartons = draftLines.sumOf { it.cartons }
    val totalCost = draftLines.sumOf { it.lineCostDa }
    val paidNowVal = (paidNowStr.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val projectedSolde = supplier.soldeDette + totalCost - paidNowVal

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(12.dp)
                .testTag("supplier_arrivage_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Cyan500)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Arrivage Usine — ${supplier.nom}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BannerGold,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Met à jour Prix d'Achat, Compte Fournisseur & Caisse",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Cyan300
                                )
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("FERMER", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                // Product picker + filter
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClearableOutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Chercher article à réceptionner...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                            modifier = Modifier.weight(1f).testTag("arrivage_product_search")
                        )
                        if (supplier.usineRepresentee.isNotBlank()) {
                            Surface(
                                onClick = { onlySupplierFactory = !onlySupplierFactory },
                                shape = RoundedCornerShape(10.dp),
                                color = if (onlySupplierFactory) Amber950 else Slate850,
                                border = BorderStroke(1.dp, if (onlySupplierFactory) Amber500 else Slate700)
                            ) {
                                Text(
                                    text = if (onlySupplierFactory) supplier.usineRepresentee else "Toutes usines",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (onlySupplierFactory) Amber300 else Slate400,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Selected article input editor
                item {
                    val activeProd = selectedProduct
                    if (activeProd != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Slate950,
                            border = BorderStroke(1.2.dp, Emerald500)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(activeProd.name, style = MaterialTheme.typography.titleSmall, color = Slate100, fontWeight = FontWeight.Black)
                                        Text(
                                            "${activeProd.usine} • ${activeProd.dimension} • ${formatM2(activeProd.m2Carton)} m²/crt",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Cyan400
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { selectedProduct = null },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) { Text("Changer", style = MaterialTheme.typography.labelSmall) }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = lineCartonsStr,
                                        onValueChange = { lineCartonsStr = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Cartons reçus") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("arrivage_line_cartons_input")
                                    )
                                    OutlinedTextField(
                                        value = linePrixAchatStr,
                                        onValueChange = { linePrixAchatStr = it },
                                        label = { Text("Prix Achat/m²") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f).testTag("arrivage_line_cost_input")
                                    )
                                }
                                val crtVal = (lineCartonsStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                                val costUnit = (linePrixAchatStr.trim().replace(',', '.').toDoubleOrNull() ?: activeProd.prixAchat).coerceAtLeast(0.0)
                                Button(
                                    onClick = {
                                        if (crtVal > 0) {
                                            val newLine = SupplierArrivalLine(
                                                productId = activeProd.id,
                                                productName = activeProd.name,
                                                cartons = crtVal,
                                                m2Carton = activeProd.m2Carton,
                                                prixAchatUnit = costUnit,
                                                bain = "",
                                                calibre = ""
                                            )
                                            val existingIdx = draftLines.indexOfFirst { it.productId == activeProd.id }
                                            if (existingIdx >= 0) draftLines[existingIdx] = newLine else draftLines.add(newLine)
                                            selectedProduct = null
                                        }
                                    },
                                    enabled = crtVal > 0,
                                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("arrivage_add_line_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ajouter +$crtVal crt (${formatDa(crtVal * activeProd.m2Carton * costUnit)})", fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Sélectionner un article (${candidateProducts.size}) :",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400,
                                fontWeight = FontWeight.Bold
                            )
                            candidateProducts.take(6).forEach { prod ->
                                Surface(
                                    onClick = {
                                        selectedProduct = prod
                                        lineCartonsStr = "20"
                                        linePrixAchatStr = if (prod.prixAchat > 0.0) prod.prixAchat.toInt().toString() else ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Slate950,
                                    border = BorderStroke(1.dp, Slate800),
                                    modifier = Modifier.fillMaxWidth().testTag("arrivage_pick_${prod.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prod.name, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${prod.usine} • ${prod.dimension}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Slate400
                                            )
                                        }
                                        Text("+ Choisir", style = MaterialTheme.typography.labelMedium, color = Cyan400, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }

                // Draft lines summary
                if (draftLines.isNotEmpty()) {
                    item {
                        Text(
                            text = "Lignes du Bon d'Entrée (${draftLines.size} • +$totalCartons crt)",
                            style = MaterialTheme.typography.labelLarge,
                            color = BannerGold,
                            fontWeight = FontWeight.Black
                        )
                    }
                    items(draftLines, key = { it.productId }) { line ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Emerald950.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.productName, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                    Text(
                                        "+${line.cartons} crt × ${formatDa(line.prixAchatUnit)}/m² = ${formatDa(line.lineCostDa)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald300
                                    )
                                }
                                IconButton(onClick = { draftLines.remove(line) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Retirer", tint = Rose400)
                                }
                            }
                        }
                    }
                }

                // Payment & BL details
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = paidNowStr,
                            onValueChange = { paidNowStr = it },
                            label = { Text("Payé espèces (DA)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("arrivage_paid_now_input")
                        )
                        OutlinedTextField(
                            value = blRef,
                            onValueChange = { blRef = it },
                            label = { Text("N° BL Usine") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("arrivage_bl_ref_input")
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note / Camion (optionnel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Accounting summary card
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Slate700)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Arrivage (+$totalCartons crt) :", style = MaterialTheme.typography.bodyMedium, color = Slate400)
                                Text(formatDa(totalCost), style = MaterialTheme.typography.titleMedium, color = BannerGold, fontWeight = FontWeight.Black)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Payé maintenant (Sortie Caisse) :", style = MaterialTheme.typography.bodySmall, color = Slate400)
                                Text(formatDa(paidNowVal), style = MaterialTheme.typography.bodyMedium, color = Emerald400, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Nouveau solde fournisseur :", style = MaterialTheme.typography.bodySmall, color = Slate400)
                                Text(
                                    text = when {
                                        projectedSolde > 0.01 -> "Reste dû : ${formatDa(projectedSolde)}"
                                        projectedSolde < -0.01 -> "+${formatDa(-projectedSolde)} (Pour vous)"
                                        else -> "Soldé (0 DA)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (projectedSolde > 0.01) Rose400 else Emerald300,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            if (draftLines.isNotEmpty()) {
                                onConfirm(
                                    draftLines.toList(),
                                    paidNowVal,
                                    blRef.trim().takeIf { it.isNotBlank() },
                                    note.trim()
                                )
                            }
                        },
                        enabled = draftLines.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("arrivage_confirm_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Valider Arrivage Fournisseur", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
