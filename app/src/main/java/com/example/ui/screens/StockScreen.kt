// Casaceram POS
package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableView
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.CatalogIndex
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.POS_COLOR_OPTIONS
import com.example.data.model.POS_DIMENSIONS_ORDER
import com.example.data.model.POS_FINITION_OPTIONS
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.buildCatalogIndex
import com.example.data.model.formatDa
import com.example.data.model.formatFinitionChipLabel
import com.example.data.model.formatFinitionLabel
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isPlintheCartonDimension
import com.example.data.model.matchesColorFilter
import com.example.data.model.matchesFinitionFilter
import com.example.data.model.matchesProductSearch
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.data.model.resolveEffectiveUnitsPerPalette
import com.example.data.model.splitFinitions
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.DispoDepotRecipientsDialog
import com.example.ui.components.ProductPhotoLightboxDialog
import com.example.ui.components.TileSwatchImage
import com.example.ui.components.parseCeramicColor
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
import com.example.ui.theme.dimensionBadgeTheme
import com.example.util.CatalogSpreadsheetEngine
import com.example.util.SpreadsheetImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class StockStatusFilter { ALL, IN_STOCK, ZERO_STOCK }

@Composable
fun StockScreen(
    products: List<TileProduct>,
    catalogIndex: CatalogIndex? = null,
    factoryDimPackaging: Map<String, FactoryDimPackaging> = emptyMap(),
    storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    canModifyStock: Boolean,
    canAddProducts: Boolean = true,
    canViewPrixAchat: Boolean = false,
    onAdjustStock: (String, Int) -> Unit,
    onSetStock: (String, Int) -> Unit,
    onSaveProduct: (TileProduct) -> Unit,
    onRequestDepotDispo: (TileProduct) -> Unit,
    onSaveProductWithPlinthe: ((TileProduct, Boolean, Double) -> Unit)? = null,
    onSaveProductWithAuto: ((TileProduct, Boolean, Double, Boolean, Boolean) -> Unit)? = null,
    onSaveProductExtended: ((TileProduct, Boolean, Double, String, List<String>) -> Unit)? = null,
    onUpdateProductPhoto: ((String, String) -> Unit)? = null,
    onImportSpreadsheetCatalog: ((List<TileProduct>, Boolean) -> Unit)? = null,
    onDeleteProduct: ((String) -> Unit)? = null,
    onApplyQuickInventory: ((Map<String, Int>) -> Unit)? = null,
    zeroStockIds: Set<String> = emptySet(),
    onToggleZeroStock: ((String, String) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(StockStatusFilter.ALL) }
    var dimFilter by remember { mutableStateOf("Toutes") }
    var usineFilter by remember { mutableStateOf("Toutes") }
    var finitionFilter by remember { mutableStateOf("Toutes") }
    var colorFilter by remember { mutableStateOf("Toutes") }
    var filtersExpanded by remember { mutableStateOf(false) }

    var ficheProduct by remember { mutableStateOf<TileProduct?>(null) }
    var showNewFiche by remember { mutableStateOf(false) }
    var stockEditProduct by remember { mutableStateOf<TileProduct?>(null) }
    var previewProduct by remember { mutableStateOf<TileProduct?>(null) }
    var dispoTargetProduct by remember { mutableStateOf<TileProduct?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<TileProduct?>(null) }
    var showQuickInventory by remember { mutableStateOf(false) }
    var showExcelDialog by remember { mutableStateOf(false) }
    var pendingSpreadsheetImport by remember { mutableStateOf<SpreadsheetImportResult?>(null) }
    var excelFeedback by remember { mutableStateOf<String?>(null) }

    val effectiveIndex = remember(products, catalogIndex) {
        catalogIndex ?: buildCatalogIndex(products)
    }

    // Dynamic facet lists: dimensions always start with standard formats + user custom dims;
    // Usine, Finition, and Couleur are 100% driven by user-added articles (zero artificial defaults!)
    val dimensions = remember(products, effectiveIndex) {
        val base = POS_DIMENSIONS_ORDER
        val custom = products.map { it.dimension.trim() }
            .filter { it.isNotBlank() && base.none { b -> normalizeDimensionKey(b) == normalizeDimensionKey(it) } }
            .distinctBy { normalizeDimensionKey(it) }
            .sorted()
        listOf("Toutes") + base + custom
    }
    val userUsines = remember(products) {
        products.map { it.usine.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
            .sorted()
    }
    val userFinitions = remember(products) {
        (POS_FINITION_OPTIONS + products.flatMap { splitFinitions(it.finition) })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
    }
    val userColors = remember(products) {
        (POS_COLOR_OPTIONS.map { it.label } + products.map { it.colorName.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { normalizeSearchText(it) }
    }
    val searchBlobById = remember(effectiveIndex) {
        effectiveIndex.entries.associate { it.product.id to it.searchBlob }
    }

    // Reset stale filters if an usine/finition/color was deleted
    LaunchedEffect(userUsines) {
        if (usineFilter != "Toutes" && userUsines.none { normalizeSearchText(it) == normalizeSearchText(usineFilter) }) {
            usineFilter = "Toutes"
        }
    }
    LaunchedEffect(userFinitions) {
        if (finitionFilter != "Toutes" && userFinitions.none { normalizeSearchText(it) == normalizeSearchText(finitionFilter) }) {
            finitionFilter = "Toutes"
        }
    }

    val activeFilterCount = remember(dimFilter, usineFilter, finitionFilter, colorFilter) {
        listOf(
            dimFilter != "Toutes",
            usineFilter != "Toutes",
            finitionFilter != "Toutes",
            colorFilter != "Toutes"
        ).count { it }
    }

    val inStockCount = remember(products) { products.count { it.stock > 0 } }
    val zeroStockCount = remember(products) { products.count { it.stock <= 0 } }
    val totalCartons = remember(products) { products.filter { !it.isSoldByPiece }.sumOf { it.stock.coerceAtLeast(0) } }
    val totalM2 = remember(products) {
        products.filter { !it.isSoldByPiece && !isPlintheCartonDimension(it.dimension) }
            .sumOf { it.stock.coerceAtLeast(0) * it.m2Carton.coerceAtLeast(0.0) }
    }
    val totalPieces = remember(products) { products.filter { it.isSoldByPiece }.sumOf { it.stock.coerceAtLeast(0) } }

    var filteredProducts by remember { mutableStateOf(products) }
    LaunchedEffect(products, effectiveIndex, searchQuery, statusFilter, dimFilter, usineFilter, finitionFilter, colorFilter) {
        if (searchQuery.isNotBlank()) delay(75L)
        filteredProducts = withContext(Dispatchers.Default) {
            val queryTokens = normalizeSearchText(searchQuery)
                .split(" ")
                .filter { it.isNotBlank() }
            products.filter { p ->
                val matchStatus = when (statusFilter) {
                    StockStatusFilter.ALL -> true
                    StockStatusFilter.IN_STOCK -> p.stock > 0
                    StockStatusFilter.ZERO_STOCK -> p.stock <= 0
                }
                val matchDim = dimFilter == "Toutes" || normalizeDimensionKey(p.dimension) == normalizeDimensionKey(dimFilter)
                val matchUsine = usineFilter == "Toutes" || normalizeSearchText(p.usine) == normalizeSearchText(usineFilter)
                val matchFin = finitionFilter == "Toutes" || matchesFinitionFilter(p, finitionFilter)
                val matchColor = colorFilter == "Toutes" || matchesColorFilter(p, colorFilter)
                val blob = searchBlobById[p.id]
                val matchQuery = matchesProductSearch(p, queryTokens, blob)
                matchStatus && matchDim && matchUsine && matchFin && matchColor && matchQuery
            }.sortedWith(
                compareBy<TileProduct>(
                    { it.usine.ifBlank { "zzz" }.lowercase(Locale.ROOT) },
                    { normalizeDimensionKey(it.dimension) },
                    { it.name.lowercase(Locale.ROOT) }
                )
            )
        }
    }

    val excelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            CatalogSpreadsheetEngine.parseSpreadsheet(stream, uri.lastPathSegment.orEmpty())
                        }
                    }.getOrNull()
                }
                if (parsed != null && parsed.products.isNotEmpty()) {
                    pendingSpreadsheetImport = parsed
                } else {
                    val msg = "Aucun article valide trouvé dans le fichier sélectionné."
                    excelFeedback = msg
                    onShowMessage?.invoke(msg)
                }
            }
        }
    }

    fun launchExcelImportPicker() {
        excelPicker.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-excel",
                "text/csv",
                "text/comma-separated-values",
                "*/*"
            )
        )
    }

    fun shareExcelFile(file: File, subject: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
        }.onFailure {
            onShowMessage?.invoke("Partage impossible : ${it.message ?: "erreur"}")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950)
            .testTag("stock_screen")
    ) {
        // 1. Pinned Phone-First POS Header
        Surface(
            color = Navy950,
            border = BorderStroke(1.dp, Slate800),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Text(
                            text = "Stock & Palettes",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnDark,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Cyan950,
                            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "${products.size}",
                                style = PosNumericTextStyle.copy(fontSize = 12.sp),
                                color = Cyan300,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (canModifyStock && onApplyQuickInventory != null && products.isNotEmpty()) {
                            Surface(
                                onClick = { showQuickInventory = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Slate900,
                                border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("stock_quick_inventory_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.FactCheck, contentDescription = "Inventaire rapide", tint = Cyan400, modifier = Modifier.size(17.dp))
                                    Text("Inventaire", style = MaterialTheme.typography.labelMedium, color = Cyan300, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (onImportSpreadsheetCatalog != null) {
                            Surface(
                                onClick = {
                                    excelFeedback = null
                                    showExcelDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Slate900,
                                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("stock_excel_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.TableView, contentDescription = "Import / Export Excel", tint = Emerald400, modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        if (canAddProducts) {
                            Button(
                                onClick = { showNewFiche = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("stock_add_product_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Article", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Search Bar
                ClearableOutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Rechercher article, format, usine...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_search_input")
                )

                // Quick Status & Dynamic Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StockQuickPill(
                        label = "Tous (${products.size})",
                        selected = statusFilter == StockStatusFilter.ALL,
                        accent = Cyan500,
                        onClick = { statusFilter = StockStatusFilter.ALL },
                        testTag = "stock_status_all"
                    )
                    StockQuickPill(
                        label = "En stock ($inStockCount)",
                        selected = statusFilter == StockStatusFilter.IN_STOCK,
                        accent = Emerald500,
                        onClick = { statusFilter = StockStatusFilter.IN_STOCK },
                        testTag = "stock_status_instock"
                    )
                    StockQuickPill(
                        label = "Stock 0 ($zeroStockCount)",
                        selected = statusFilter == StockStatusFilter.ZERO_STOCK,
                        accent = Rose500,
                        onClick = { statusFilter = StockStatusFilter.ZERO_STOCK },
                        testTag = "stock_status_zero"
                    )

                    Surface(
                        onClick = { filtersExpanded = !filtersExpanded },
                        shape = RoundedCornerShape(9.dp),
                        color = if (filtersExpanded || activeFilterCount > 0) Amber950 else Slate900,
                        border = BorderStroke(
                            1.2.dp,
                            if (filtersExpanded || activeFilterCount > 0) Amber500 else Slate700
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("stock_toggle_filters_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.FilterList,
                                contentDescription = "Filtres",
                                tint = if (filtersExpanded || activeFilterCount > 0) Amber300 else Slate200,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (activeFilterCount > 0) "Filtres ($activeFilterCount)" else "Filtres",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (filtersExpanded || activeFilterCount > 0) Amber300 else Slate200,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    if (products.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Slate900,
                            border = BorderStroke(1.dp, Slate800),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$totalCartons crt • ${formatM2(totalM2)} m²",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald300,
                                    fontWeight = FontWeight.Bold
                                )
                                if (totalPieces > 0) {
                                    Text(
                                        text = "• $totalPieces pc",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Yellow300,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Collapsible Filter Strips (Dimensions always; Usine/Finition/Couleur appear automatically as user adds them)
                AnimatedVisibility(
                    visible = filtersExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .testTag("stock_filters_panel"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Dimensions (always available + any user custom dimensions)
                        StockFilterRow(
                            title = "Format",
                            options = dimensions,
                            selected = dimFilter,
                            accent = Cyan500,
                            onSelect = { dimFilter = if (it != "Toutes" && it == dimFilter) "Toutes" else it },
                            tagPrefix = "stock_filter_dim"
                        )

                        // Usines (dynamic: appears as soon as user adds at least 1 usine)
                        if (userUsines.isNotEmpty()) {
                            StockFilterRow(
                                title = "Usine",
                                options = listOf("Toutes") + userUsines,
                                selected = usineFilter,
                                accent = Amber500,
                                onSelect = { usineFilter = if (it != "Toutes" && it == usineFilter) "Toutes" else it },
                                tagPrefix = "stock_filter_usine"
                            )
                        }

                        // Finitions (dynamic: appears as soon as user adds at least 1 finition)
                        if (userFinitions.isNotEmpty()) {
                            StockFilterRow(
                                title = "Finition",
                                options = listOf("Toutes") + userFinitions,
                                selected = finitionFilter,
                                accent = Purple500,
                                labelMapper = { if (it == "Toutes") "Toutes" else formatFinitionChipLabel(it).ifBlank { it } },
                                onSelect = { finitionFilter = if (it != "Toutes" && it == finitionFilter) "Toutes" else it },
                                tagPrefix = "stock_filter_fin"
                            )
                        }

                        // Couleurs (dynamic: appears as soon as user adds articles with colors)
                        if (userColors.isNotEmpty()) {
                            StockFilterRow(
                                title = "Couleur",
                                options = listOf("Toutes") + userColors,
                                selected = colorFilter,
                                accent = Emerald500,
                                onSelect = { colorFilter = if (it != "Toutes" && it == colorFilter) "Toutes" else it },
                                tagPrefix = "stock_filter_color"
                            )
                        }

                        if (activeFilterCount > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        dimFilter = "Toutes"
                                        usineFilter = "Toutes"
                                        finitionFilter = "Toutes"
                                        colorFilter = "Toutes"
                                    },
                                    modifier = Modifier.testTag("stock_reset_filters_btn")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Amber400, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Réinitialiser les filtres", color = Amber400, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Main Phone-First Row List (NO grid!)
        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Slate900,
                        border = BorderStroke(1.dp, Slate800),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = Amber400,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = if (products.isEmpty()) "Votre stock est vide" else "Aucun article trouvé",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnDark,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (products.isEmpty()) {
                            "Ajoutez vos articles ici. Chaque usine, finition et dimension ajoutée apparaîtra automatiquement dans les filtres et son colisage sera mémorisé."
                        } else {
                            "Essayez un autre mot-clé ou réinitialisez les filtres actifs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate400,
                        textAlign = TextAlign.Center
                    )
                    if (products.isEmpty() && canAddProducts) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { showNewFiche = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("stock_empty_add_first_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ajouter mon premier article", fontWeight = FontWeight.Black)
                        }
                    } else if (activeFilterCount > 0 || searchQuery.isNotBlank() || statusFilter != StockStatusFilter.ALL) {
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                statusFilter = StockStatusFilter.ALL
                                dimFilter = "Toutes"
                                usineFilter = "Toutes"
                                finitionFilter = "Toutes"
                                colorFilter = "Toutes"
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Amber500),
                            modifier = Modifier.testTag("stock_empty_clear_filters_btn")
                        ) {
                            Text("Tout afficher", color = Amber400, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("stock_products_list")
            ) {
                items(filteredProducts, key = { it.id }, contentType = { "stock_row" }) { product ->
                    StockProductRowCard(
                        product = product,
                        canModifyStock = canModifyStock,
                        canAddProducts = canAddProducts,
                        isInZeroStockList = product.id in zeroStockIds,
                        onToggleZeroStock = onToggleZeroStock?.let { toggle -> { toggle(product.id, product.name) } },
                        onAdjustStock = { delta -> onAdjustStock(product.id, delta) },
                        onOpenStockCalculator = { stockEditProduct = product },
                        onEditProduct = { ficheProduct = product },
                        onDeleteProduct = if (onDeleteProduct != null && canAddProducts) {
                            { pendingDeleteProduct = product }
                        } else null,
                        onPreviewPhoto = { previewProduct = product }
                    )
                }
            }
        }
    }

    // === DIALOGS ===
    stockEditProduct?.let { target ->
        val liveTarget = products.find { it.id == target.id } ?: target
        DepotStockAdjustDialog(
            product = liveTarget,
            onDismiss = { stockEditProduct = null },
            onApplyStock = { newStock, updatedUnitsPerPalette ->
                onSetStock(liveTarget.id, newStock)
                if (updatedUnitsPerPalette > 0 && updatedUnitsPerPalette != liveTarget.unitsPerPalette) {
                    onSaveProduct(liveTarget.copy(stock = newStock, unitsPerPalette = updatedUnitsPerPalette))
                }
                stockEditProduct = null
            }
        )
    }

    if (showNewFiche || ficheProduct != null) {
        ProductFicheDialog(
            initialProduct = ficheProduct,
            existingProducts = products,
            factoryDimPackaging = factoryDimPackaging,
            canViewPrixAchat = canViewPrixAchat,
            onDismiss = {
                showNewFiche = false
                ficheProduct = null
            },
            onSave = { savedProduct, createPlinthe, plinthePrice, plintheDim, motifKinds ->
                when {
                    onSaveProductExtended != null -> onSaveProductExtended(savedProduct, createPlinthe, plinthePrice, plintheDim, motifKinds)
                    onSaveProductWithAuto != null -> onSaveProductWithAuto(savedProduct, createPlinthe, plinthePrice, motifKinds.isNotEmpty(), false)
                    onSaveProductWithPlinthe != null -> onSaveProductWithPlinthe(savedProduct, createPlinthe, plinthePrice)
                    else -> onSaveProduct(savedProduct)
                }
                showNewFiche = false
                ficheProduct = null
            }
        )
    }

    if (showQuickInventory && onApplyQuickInventory != null) {
        StockInventoryDialog(
            products = products,
            canViewPrixAchat = canViewPrixAchat,
            onDismiss = { showQuickInventory = false },
            onApplyInventory = { counts ->
                onApplyQuickInventory(counts)
                showQuickInventory = false
            }
        )
    }

    if (showExcelDialog) {
        StockExcelDialog(
            products = products,
            feedback = excelFeedback,
            onDismiss = { showExcelDialog = false },
            onLaunchImport = {
                showExcelDialog = false
                launchExcelImportPicker()
            },
            onShareFile = { file, title -> shareExcelFile(file, title) },
            onFeedback = { msg ->
                excelFeedback = msg
                onShowMessage?.invoke(msg)
            }
        )
    }

    pendingSpreadsheetImport?.let { importRes ->
        StockExcelImportConfirmDialog(
            result = importRes,
            onDismiss = { pendingSpreadsheetImport = null },
            onMerge = {
                onImportSpreadsheetCatalog?.invoke(importRes.products, false)
                pendingSpreadsheetImport = null
            },
            onReplaceAll = {
                onImportSpreadsheetCatalog?.invoke(importRes.products, true)
                pendingSpreadsheetImport = null
            }
        )
    }

    previewProduct?.let { target ->
        val live = products.find { it.id == target.id } ?: target
        ProductPhotoLightboxDialog(
            product = live,
            onDismiss = { previewProduct = null },
            onCheckDepotDispo = {
                previewProduct = null
                onRequestDepotDispo(live)
                dispoTargetProduct = live
            },
            onUpdatePhoto = if (onUpdateProductPhoto != null && canAddProducts) {
                { newPath -> onUpdateProductPhoto(live.id, newPath) }
            } else null
        )
    }

    dispoTargetProduct?.let { target ->
        DispoDepotRecipientsDialog(
            product = target,
            recipients = storeInfo.dispoWaRecipients,
            onDismiss = { dispoTargetProduct = null }
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Supprimer cet article ?", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Voulez-vous supprimer définitivement \"${formatProductDesignation(target)}\" du catalogue ?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct?.invoke(target.id)
                        pendingDeleteProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                    modifier = Modifier.testTag("stock_confirm_delete_btn")
                ) {
                    Text("Supprimer", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text("Annuler", color = Slate400)
                }
            }
        )
    }
}

@Composable
private fun StockProductRowCard(
    product: TileProduct,
    canModifyStock: Boolean,
    canAddProducts: Boolean,
    isInZeroStockList: Boolean = false,
    onToggleZeroStock: (() -> Unit)? = null,
    onAdjustStock: (Int) -> Unit,
    onOpenStockCalculator: () -> Unit,
    onEditProduct: () -> Unit,
    onDeleteProduct: (() -> Unit)?,
    onPreviewPhoto: () -> Unit
) {
    val designation = remember(product.id, product.name, product.usine, product.dimension, product.finition, product.choix) {
        formatProductDesignation(product)
    }
    val dimTheme = remember(product.dimension) { dimensionBadgeTheme(product.dimension) }
    val effectivePal = remember(product) { resolveEffectiveUnitsPerPalette(product) }
    val isPiece = product.isSoldByPiece || com.example.data.model.isTile120x60(product.dimension)
    val is8x45 = remember(product.dimension) { isPlintheCartonDimension(product.dimension) }
    val unitShort = if (isPiece) "pc" else "crt"
    val stockColor = when {
        product.stock <= 0 -> Rose400
        product.stock <= 10 -> Amber400
        else -> Emerald400
    }
    val stockBg = when {
        product.stock <= 0 -> Rose950
        product.stock <= 10 -> Amber950
        else -> Emerald950
    }
    val priceDisplay = when {
        isPiece && product.prixPiece > 0.0 -> "${formatDa(product.prixPiece)}/pc"
        isPiece -> "${formatDa(product.prix)}/pc"
        else -> "${formatDa(product.prix)}/m²"
    }
    val palText = if (effectivePal > 0 && product.stock > 0) {
        val palVal = product.stock.toDouble() / effectivePal.toDouble()
        String.format(Locale.US, "%.1f pal", palVal)
    } else ""
    val m2Text = if (!isPiece && !is8x45 && product.m2Carton > 0.0 && product.stock > 0) {
        "${formatM2(product.stock * product.m2Carton)} m²"
    } else ""
    val finishText = remember(product.finition) { formatFinitionLabel(product.finition) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_product_row_${product.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Slate900,
        border = BorderStroke(
            width = 1.dp,
            color = if (product.stock <= 0) Rose500.copy(alpha = 0.45f) else Slate800
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Info Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(parseCeramicColor(product.color))
                )

                Surface(
                    onClick = onPreviewPhoto,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("stock_photo_${product.id}")
                ) {
                    TileSwatchImage(
                        imageUrl = product.image,
                        colorHex = product.color,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 9.dp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = designation,
                        style = MaterialTheme.typography.titleSmall,
                        color = OnDark,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = dimTheme.containerColor,
                            border = BorderStroke(0.9.dp, dimTheme.borderColor)
                        ) {
                            Text(
                                text = product.dimension,
                                style = MaterialTheme.typography.labelSmall,
                                color = dimTheme.textColor,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald950,
                            border = BorderStroke(0.9.dp, Emerald500.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = priceDisplay,
                                style = PosNumericTextStyle.copy(fontSize = 11.5.sp),
                                color = Emerald300,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (!isPiece && !is8x45 && product.m2Carton > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Cyan950,
                                border = BorderStroke(0.9.dp, Cyan500.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "${formatM2(product.m2Carton)} m²/crt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Cyan300,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (effectivePal > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Amber950,
                                border = BorderStroke(0.9.dp, Amber500.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "1 pal = $effectivePal $unitShort",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber300,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (finishText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Purple950,
                                border = BorderStroke(0.9.dp, Purple500.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = finishText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Purple300,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (canAddProducts) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEditProduct,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("stock_edit_${product.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifier ${product.name}", tint = Cyan400, modifier = Modifier.size(19.dp))
                        }
                        if (onDeleteProduct != null) {
                            IconButton(
                                onClick = onDeleteProduct,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("stock_delete_${product.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer ${product.name}", tint = Rose400, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Thumb-Friendly POS Stock & Palette Action Bar (48dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canModifyStock) {
                    Surface(
                        onClick = { onAdjustStock(-1) },
                        shape = RoundedCornerShape(10.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stock_minus_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "Retirer 1 $unitShort", tint = Slate100, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Tappable Stock & Palette Status Pill -> opens full Palette/Recalcul Dialog
                Surface(
                    onClick = { if (canModifyStock) onOpenStockCalculator() },
                    shape = RoundedCornerShape(10.dp),
                    color = stockBg,
                    border = BorderStroke(1.2.dp, stockColor.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("stock_qty_pill_${product.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${product.stock} $unitShort",
                            style = PosNumericTextStyle.copy(fontSize = 15.5.sp),
                            color = stockColor,
                            maxLines = 1
                        )
                        val subInfo = listOf(palText, m2Text).filter { it.isNotBlank() }.joinToString(" • ")
                        if (subInfo.isNotBlank()) {
                            Text(
                                text = subInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (canModifyStock) {
                            Text(
                                text = "Toucher pour ajuster / palette",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (canModifyStock) {
                    Surface(
                        onClick = { onAdjustStock(1) },
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald950,
                        border = BorderStroke(1.2.dp, Emerald500),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stock_plus_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Ajouter 1 $unitShort", tint = Emerald300, modifier = Modifier.size(20.dp))
                        }
                    }

                    if (effectivePal > 0) {
                        Surface(
                            onClick = { onAdjustStock(effectivePal) },
                            shape = RoundedCornerShape(10.dp),
                            color = Amber500,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stock_plus_pal_${product.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = OnGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "+1 Pal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnGold,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                // Small informational toggle button to add/remove this article in "Articles Zéro"
                if (onToggleZeroStock != null) {
                    Surface(
                        onClick = onToggleZeroStock,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isInZeroStockList) Rose500 else Slate850,
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (isInZeroStockList) Rose300 else Rose500.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stock_zero_toggle_${product.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isInZeroStockList) "✓ Zéro" else "Zéro",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isInZeroStockList) OnDark else Rose300,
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

@Composable
private fun StockQuickPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) accent else Slate900,
        border = BorderStroke(1.dp, if (selected) accent else Slate700),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) OnGold else Slate200,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StockFilterRow(
    title: String,
    options: List<String>,
    selected: String,
    accent: Color,
    labelMapper: (String) -> String = { it },
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$title:",
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 2.dp)
        )
        options.forEach { opt ->
            val isSel = normalizeSearchText(opt) == normalizeSearchText(selected)
            Surface(
                onClick = { onSelect(opt) },
                shape = RoundedCornerShape(8.dp),
                color = if (isSel) accent else Slate900,
                border = BorderStroke(1.dp, if (isSel) accent else Slate700),
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .testTag("${tagPrefix}_${normalizeSearchText(opt).replace("/", "_").replace(" ", "_")}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = labelMapper(opt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) OnGold else Slate200,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
