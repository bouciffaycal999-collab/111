// Casaceram POS
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatFinitionLabel
import com.example.data.model.formatProductDesignation
import com.example.data.model.matchesProductSearch
import com.example.data.model.normalizeSearchText
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.TileSwatchImage
import com.example.ui.components.ZeroStockPhotoGenerator
import com.example.ui.components.parseCeramicColor
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber950
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.dimensionBadgeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Independent informational "Articles Zéro" section.
 * Marking an article here NEVER hides it from Stock or Vente and NEVER blocks sales.
 * Used purely to track out-of-stock articles and send a clean PNG photo via WhatsApp to the team.
 */
@Composable
fun ZeroStockScreen(
    products: List<TileProduct>,
    zeroStockIds: Set<String>,
    storeInfo: StoreInfo,
    onToggleZeroStock: (productId: String, productName: String) -> Unit,
    onClearAll: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var addSearchQuery by remember { mutableStateOf("") }
    var showConfirmClear by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    val zeroProducts = remember(products, zeroStockIds) {
        products
            .filter { it.id in zeroStockIds }
            .sortedWith(
                compareBy<TileProduct>(
                    { it.usine.ifBlank { "ZZZ" }.uppercase(Locale.ROOT) },
                    { it.name.lowercase(Locale.ROOT) },
                    { it.dimension }
                )
            )
    }

    val quickAddMatches = remember(products, zeroStockIds, addSearchQuery) {
        val q = addSearchQuery.trim()
        if (q.length < 2) emptyList()
        else {
            val tokens = normalizeSearchText(q).split(' ').filter { it.isNotBlank() }
            if (tokens.isEmpty()) emptyList()
            else products
                .filter { it.id !in zeroStockIds && matchesProductSearch(it, tokens) }
                .take(8)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy950)
            .padding(12.dp)
            .testTag("zero_stock_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate900,
            border = BorderStroke(1.2.dp, Rose500.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Rose950,
                        border = BorderStroke(1.dp, Rose500.copy(alpha = 0.7f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DoNotDisturbOn,
                                contentDescription = "Articles Zéro",
                                tint = Rose400,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Articles Zéro (${zeroProducts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnDark,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Info équipe uniquement — n'affecte ni le stock ni la vente",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (zeroProducts.isEmpty()) {
                                onShowMessage("Ajoutez au moins un article avant d'envoyer la photo")
                                return@Button
                            }
                            if (isExporting) return@Button
                            isExporting = true
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        ZeroStockPhotoGenerator.generateAndSavePng(
                                            context = context,
                                            products = zeroProducts,
                                            storeInfo = storeInfo
                                        )
                                    }
                                    onShowMessage("Photo enregistrée (${result.savedDisplayPath})")
                                    ZeroStockPhotoGenerator.sharePngToWhatsApp(
                                        context = context,
                                        file = result.shareFile,
                                        count = zeroProducts.size,
                                        fallbackUri = result.mediaStoreUri
                                    )
                                } catch (e: Exception) {
                                    onShowMessage("Erreur génération photo : ${e.message ?: "inconnue"}")
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        enabled = !isExporting && zeroProducts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("zero_stock_whatsapp_photo_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald500,
                            contentColor = OnDark
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Envoyer Photo WhatsApp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isExporting) "Génération..." else "Photo WhatsApp Équipe",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }

                    if (zeroProducts.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showConfirmClear = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("zero_stock_clear_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Rose500.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Vider la liste",
                                tint = Rose400,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Vider", color = Rose300, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Quick search & add bar
        ClearableOutlinedTextField(
            value = addSearchQuery,
            onValueChange = { addSearchQuery = it },
            label = { Text("Rechercher un article à ajouter aux Articles Zéro...", color = Slate400) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = Cyan300)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zero_stock_add_search_input")
        )

        if (quickAddMatches.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate900,
                border = BorderStroke(1.dp, Cyan300.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Appuyez pour ajouter à la liste Articles Zéro :",
                        style = MaterialTheme.typography.labelSmall,
                        color = Cyan300,
                        fontWeight = FontWeight.Bold
                    )
                    quickAddMatches.forEach { prod ->
                        Surface(
                            onClick = {
                                onToggleZeroStock(prod.id, prod.name)
                                addSearchQuery = ""
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Navy950,
                            border = BorderStroke(1.dp, Slate800),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zero_stock_quick_add_${prod.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(parseCeramicColor(prod.color))
                                )
                                Text(
                                    text = formatProductDesignation(prod),
                                    color = OnDark,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Ajouter",
                                    tint = Rose400,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main List
        if (zeroProducts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate900,
                border = BorderStroke(1.dp, Slate800),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Aucun article dans la liste Articles Zéro",
                        style = MaterialTheme.typography.titleSmall,
                        color = Slate200,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Appuyez sur le bouton « Zéro » dans la section Stock ou recherchez un article ci-dessus pour l'ajouter ici, puis envoyez la photo à votre équipe sur WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(zeroProducts, key = { it.id }) { prod ->
                    val dimTheme = remember(prod.dimension) { dimensionBadgeTheme(prod.dimension) }
                    val finLabel = remember(prod.finition) { formatFinitionLabel(prod.finition) }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Slate900,
                        border = BorderStroke(1.dp, Rose500.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zero_stock_item_${prod.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Slate700),
                                modifier = Modifier.size(48.dp)
                            ) {
                                TileSwatchImage(
                                    imageUrl = prod.image,
                                    colorHex = prod.color,
                                    contentDescription = prod.name,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 9.dp
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = formatProductDesignation(prod),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnDark,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (prod.usine.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Cyan950
                                        ) {
                                            Text(
                                                text = prod.usine.uppercase(Locale.ROOT),
                                                color = Cyan300,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (prod.dimension.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = dimTheme.containerColor
                                        ) {
                                            Text(
                                                text = formatDimensionSlash(prod.dimension),
                                                color = dimTheme.textColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (finLabel.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Amber950
                                        ) {
                                            Text(
                                                text = finLabel,
                                                color = Amber300,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onToggleZeroStock(prod.id, prod.name) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("zero_stock_remove_${prod.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Retirer de la liste Articles Zéro",
                                    tint = Rose400
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = Slate900,
            title = { Text("Vider la liste Articles Zéro ?", color = OnDark, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Ceci vide uniquement cette liste d'information. Vos articles restent intacts dans Stock et Vente.",
                    color = Slate200
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClear = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500)
                ) {
                    Text("Vider", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text("Annuler", color = Slate400)
                }
            }
        )
    }
}
