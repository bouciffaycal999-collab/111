package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.CatalogIndex
import com.example.data.model.POS_ACCESSORY_FILTER_OPTIONS
import com.example.data.model.POS_COLOR_OPTIONS
import com.example.data.model.POS_DIMENSIONS_ORDER
import com.example.data.model.POS_FINITION_OPTIONS
import com.example.data.model.PosSeeds
import com.example.data.model.SearchCorrectionSuggestion
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.buildCatalogIndex
import com.example.data.model.buildCatalogSearchVocabulary
import com.example.data.model.buildProductSearchBlob
import com.example.data.model.formatDa
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatFinitionChipLabel
import com.example.data.model.formatFinitionLabel
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.isJetonProduct
import com.example.data.model.isMotifEligibleDimension
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isPlinthe8x60
import com.example.data.model.isTile120x60
import com.example.data.model.isTile45x45
import com.example.data.model.isTile60x60
import com.example.data.model.matchesColorFilter
import com.example.data.model.matchesFinitionFilter
import com.example.data.model.matchesProductSearch
import com.example.data.model.STANDARD_USER_COLISAGES
import com.example.data.model.normalizeDimensionKey
import com.example.data.model.normalizeSearchText
import com.example.data.model.resolveDefaultColisage
import com.example.data.model.resolveDefaultPcsPerCarton
import com.example.data.model.resolveDefaultUnitsPerPalette
import com.example.data.model.resolveEffectiveUnitsPerPalette
import com.example.data.model.splitFinitions
import com.example.data.model.suggestSearchCorrections
import com.example.data.model.toggleFinitionSelection
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.DispoDepotRecipientsDialog
import com.example.ui.components.NonImeAlphanumericKeypad
import com.example.ui.components.NonImeNumericKeypad
import com.example.ui.components.buildColorizedDesignation
import com.example.ui.components.NumericDisplayField
import com.example.ui.components.ProductPhotoLightboxDialog
import com.example.ui.components.SuppressSystemSoftKeyboard
import com.example.ui.components.TileSwatchImage
import com.example.ui.components.applyAlphanumericKeypadInput
import com.example.ui.components.applyKeypadInput
import com.example.ui.components.parseCeramicColor
import com.example.ui.components.saveProductPhotoFromUri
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
import com.example.ui.theme.Purple400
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
import com.example.util.DailyClosingReportEngine
import com.example.util.SpreadsheetImportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun StockScreen(
    products: List<TileProduct>,
    catalogIndex: CatalogIndex? = null,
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
    onUpdateProductPhoto: ((String, String) -> Unit)? = null,
    onImportSpreadsheetCatalog: ((List<TileProduct>, Boolean) -> Unit)? = null,
    onDeleteProduct: ((String) -> Unit)? = null,
    onApplyQuickInventory: ((Map<String, Int>) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var dimFilter by remember { mutableStateOf("Toutes") }
    var accessoryFilter by remember { mutableStateOf("Tous") }
    var usineFilter by remember { mutableStateOf("Toutes") }
    var finitionFilter by remember { mutableStateOf("Toutes") }
    var colorFilter by remember { mutableStateOf("Toutes") }
    var onlyInStock by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(true) }

    var ficheProduct by remember { mutableStateOf<TileProduct?>(null) }
    var showNewFiche by remember { mutableStateOf(false) }
    var previewProduct by remember { mutableStateOf<TileProduct?>(null) }
    var dispoTargetProduct by remember { mutableStateOf<TileProduct?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<TileProduct?>(null) }
    var showExcelDialog by remember { mutableStateOf(false) }
    var showQuickInventory by remember { mutableStateOf(false) }
    var stockEditProduct by remember { mutableStateOf<TileProduct?>(null) }
    var pendingSpreadsheetImport by remember { mutableStateOf<SpreadsheetImportResult?>(null) }
    var excelFeedback by remember { mutableStateOf<String?>(null) }

    val excelImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            CatalogSpreadsheetEngine.parseSpreadsheet(stream, uri.lastPathSegment.orEmpty())
                        }
                    }.getOrNull()
                }
                if (parsed == null) {
                    val errMsg = "Impossible de lire ce fichier Excel (.xlsx / .csv)."
                    excelFeedback = errMsg
                    onShowMessage?.invoke(errMsg)
                } else if (parsed.products.isEmpty()) {
                    val warn = parsed.warnings.firstOrNull() ?: "Aucun article valide trouvé dans ce fichier."
                    excelFeedback = warn
                    onShowMessage?.invoke(warn)
                } else {
                    excelFeedback = null
                    pendingSpreadsheetImport = parsed
                }
            }
        }
    }

    fun launchExcelImportPicker() {
        excelImportLauncher.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "text/csv",
                "text/comma-separated-values",
                "*/*"
            )
        )
    }

    fun shareExcelFile(file: File, subject: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(sendIntent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
        }.onSuccess {
            excelFeedback = "Fichier prêt à partager : ${file.name}"
        }.onFailure { err ->
            excelFeedback = err.localizedMessage ?: "Impossible de partager le fichier Excel."
        }
    }

    val hasActiveFilter = searchQuery.isNotBlank() || onlyInStock ||
        dimFilter != "Toutes" || accessoryFilter != "Tous" || usineFilter != "Toutes" || finitionFilter != "Toutes" || colorFilter != "Toutes"

    val effectiveIndex = remember(catalogIndex, products) {
        if (catalogIndex != null && catalogIndex.entries.size == products.size) {
            catalogIndex
        } else {
            buildCatalogIndex(products)
        }
    }
    val colorHexMap = remember {
        POS_COLOR_OPTIONS.associate { it.label to it.hex }
    }

    var stockStats by remember { mutableStateOf(Triple(0, 0, 0.0)) } // (inStockCount, totalCartons, totalM2)
    var totalPiecesStock by remember { mutableStateOf(0) }
    LaunchedEffect(products) {
        val computed = withContext(Dispatchers.Default) {
            var countPos = 0
            var sumCrt = 0
            var sumPc = 0
            var sumM2 = 0.0
            for (p in products) {
                if (p.stock > 0) {
                    countPos++
                    if (p.isSoldByPiece) {
                        sumPc += p.stock
                    } else {
                        sumCrt += p.stock
                        sumM2 += p.stock * p.m2Carton
                    }
                }
            }
            Pair(Triple(countPos, sumCrt, sumM2), sumPc)
        }
        stockStats = computed.first
        totalPiecesStock = computed.second
    }

    var facets by remember {
        mutableStateOf(
            effectiveIndex.computeAvailableFacets(
                queryTokens = emptyList(),
                selectedDimension = "Toutes",
                selectedUsine = "Toutes",
                selectedFinition = "Toutes",
                selectedColor = "Toutes",
                selectedAccessory = "Tous"
            )
        )
    }
    var filtered by remember { mutableStateOf(products) }

    LaunchedEffect(effectiveIndex, searchQuery, dimFilter, accessoryFilter, usineFilter, finitionFilter, colorFilter, onlyInStock) {
        if (searchQuery.isNotBlank()) delay(75L)
        val (nextFacets, nextFiltered) = withContext(Dispatchers.Default) {
            val tokens = normalizeSearchText(searchQuery).split(' ').filter { it.isNotBlank() }
            val f = effectiveIndex.computeAvailableFacets(
                queryTokens = tokens,
                selectedDimension = dimFilter,
                selectedUsine = usineFilter,
                selectedFinition = finitionFilter,
                selectedColor = colorFilter,
                selectedAccessory = accessoryFilter
            )
            val baseList = effectiveIndex.filter(
                queryTokens = tokens,
                selectedDimension = dimFilter,
                selectedUsine = usineFilter,
                selectedFinition = finitionFilter,
                selectedColor = colorFilter,
                selectedAccessory = accessoryFilter
            )
            val list = if (onlyInStock) baseList.filter { it.stock > 0 } else baseList
            f to list
        }
        facets = nextFacets
        filtered = nextFiltered
    }

    val dimensions = facets.dimensions
    val accessoryOptions = facets.accessories
    val usines = facets.usines
    val finitions = facets.finitions
    val colorOptions = facets.colors

    var searchSuggestions by remember { mutableStateOf<List<SearchCorrectionSuggestion>>(emptyList()) }
    LaunchedEffect(searchQuery, filtered.size, effectiveIndex) {
        if (searchQuery.trim().length < 2 || filtered.isNotEmpty()) {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(160L)
        searchSuggestions = withContext(Dispatchers.Default) {
            suggestSearchCorrections(searchQuery, products, effectiveIndex.searchPairs, effectiveIndex.vocabulary)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Slate950)) {
        val isNarrow = maxWidth < 360.dp
        val gridColumns = when {
            maxWidth >= 1360.dp -> 5
            maxWidth >= 1000.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Doré Luxe Studio Header + Compact 3 Filter Strips
            Surface(color = Slate900) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isNarrow) 10.dp else 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Stock & Palettes",
                                    style = if (isNarrow) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                    color = Slate100,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = Amber950,
                                    border = BorderStroke(1.dp, Amber500.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "${filtered.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Amber300,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (hasActiveFilter) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Rose950,
                                        border = BorderStroke(1.dp, Rose500.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .clickable {
                                                searchQuery = ""
                                                onlyInStock = false
                                                dimFilter = "Toutes"
                                                accessoryFilter = "Tous"
                                                usineFilter = "Toutes"
                                                finitionFilter = "Toutes"
                                                colorFilter = "Toutes"
                                            }
                                            .testTag("stock_reset_filters_btn")
                                    ) {
                                        Text(
                                            text = "Réinit.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Rose400,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (filtersExpanded) Amber950 else Slate950,
                                border = BorderStroke(1.dp, if (filtersExpanded) Amber500.copy(alpha = 0.55f) else Slate700),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { filtersExpanded = !filtersExpanded }
                                    .testTag("stock_toggle_filters_btn")
                            ) {
                                Text(
                                    text = if (filtersExpanded) "Filtres ▴" else "Filtres ▾",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (filtersExpanded) Amber300 else Slate400,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }

                            // Grid / List segmented toggle
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = Slate950,
                                border = BorderStroke(1.dp, Slate800)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isGridView) Amber500 else Slate950,
                                        modifier = Modifier
                                            .clickable { isGridView = true }
                                            .testTag("stock_view_grid_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = "Vue Grille",
                                            tint = if (isGridView) OnGold else Slate400,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).size(17.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (!isGridView) Amber500 else Slate950,
                                        modifier = Modifier
                                            .clickable { isGridView = false }
                                            .testTag("stock_view_list_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TableRows,
                                            contentDescription = "Vue Liste",
                                            tint = if (!isGridView) OnGold else Slate400,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).size(17.dp)
                                        )
                                    }
                                }
                            }

                            if (onApplyQuickInventory != null) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = Cyan950,
                                    border = BorderStroke(1.2.dp, Cyan500.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { showQuickInventory = true }
                                        .testTag("stock_quick_inventory_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = if (isNarrow) 7.dp else 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Checklist, contentDescription = "Inventaire Dépôt", tint = Cyan300, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (isNarrow) "Qté" else "Inventaire",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Cyan300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (onImportSpreadsheetCatalog != null && (canAddProducts || canModifyStock)) {
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = Emerald950,
                                    border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { showExcelDialog = true }
                                        .testTag("stock_excel_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = if (isNarrow) 7.dp else 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.TableChart, contentDescription = "Excel", tint = Emerald300, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Excel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Emerald300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (canAddProducts || canModifyStock) {
                                Button(
                                    onClick = { showNewFiche = true },
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("stock_add_model_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                                    contentPadding = PaddingValues(horizontal = if (isNarrow) 8.dp else 11.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Modèle", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    ClearableOutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "Ex: 120 bati, limouzine, cmc, fcm, hogar...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Amber400) },
                        modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
                    )

                    // Compact Depot KPI & Quick Stock Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (onlyInStock) Emerald500 else Slate950,
                            border = BorderStroke(1.dp, if (onlyInStock) Emerald400 else Emerald500.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onlyInStock = !onlyInStock }
                                .testTag("stock_filter_instock_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                Text(
                                    text = if (onlyInStock) "✓ En stock (${stockStats.first})" else "En stock (${stockStats.first})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (onlyInStock) OnDark else Emerald300,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate950,
                            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.35f)),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                Text(
                                    text = "${stockStats.second} crt • ${formatM2(stockStats.third)} m²",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Cyan300,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (totalPiecesStock > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate950,
                                border = BorderStroke(1.dp, Amber500.copy(alpha = 0.35f)),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                    Text(
                                        text = "$totalPiecesStock pc",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Amber300,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (searchSuggestions.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stock_search_fuzzy_suggestions"),
                            shape = RoundedCornerShape(10.dp),
                            color = Amber950.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Voulez-vous dire :",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Amber300,
                                    fontWeight = FontWeight.Black
                                )
                                searchSuggestions.forEachIndexed { idx, sug ->
                                    Surface(
                                        onClick = { searchQuery = sug.suggestedQuery },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Amber500,
                                        modifier = Modifier.testTag("stock_fuzzy_chip_$idx")
                                    ) {
                                        Text(
                                            text = "${sug.suggestedQuery} (${sug.matchCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnGold,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtersExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StockFilterLine(
                                title = "Format",
                                options = dimensions,
                                selected = dimFilter,
                                activeColor = Cyan500,
                                labelColor = Cyan300,
                                matchesOption = { opt, sel -> normalizeDimensionKey(opt) == normalizeDimensionKey(sel) },
                                testTagPrefix = "stock_filter_dim",
                                onSelect = { opt ->
                                    val next = if (opt != "Toutes" && normalizeDimensionKey(dimFilter) == normalizeDimensionKey(opt)) "Toutes" else opt
                                    dimFilter = next
                                    if (next != "Toutes" && accessoryFilter.contains('/')) accessoryFilter = "Tous"
                                }
                            )
                            StockFilterLine(
                                title = "Acces.",
                                options = accessoryOptions,
                                selected = accessoryFilter,
                                activeColor = BannerGold,
                                labelColor = Yellow300,
                                matchesOption = { opt, sel -> normalizeSearchText(opt) == normalizeSearchText(sel) },
                                testTagPrefix = "stock_filter_accessory",
                                onSelect = { opt ->
                                    val next = if (opt != "Tous" && normalizeSearchText(accessoryFilter) == normalizeSearchText(opt)) "Tous" else opt
                                    accessoryFilter = next
                                    if (next != "Tous" && next.contains('/')) dimFilter = "Toutes"
                                }
                            )
                            StockFilterLine(
                                title = "Usine",
                                options = usines,
                                selected = usineFilter,
                                activeColor = Amber500,
                                labelColor = Amber300,
                                matchesOption = { opt, sel -> normalizeSearchText(opt) == normalizeSearchText(sel) },
                                testTagPrefix = "stock_filter_usine",
                                onSelect = { opt ->
                                    usineFilter = if (opt != "Toutes" && normalizeSearchText(usineFilter) == normalizeSearchText(opt)) "Toutes" else opt
                                }
                            )
                            StockFilterLine(
                                title = "Finition",
                                options = finitions,
                                selected = finitionFilter,
                                activeColor = Purple500,
                                labelColor = Purple300,
                                matchesOption = { opt, sel ->
                                    if (opt == "Toutes") {
                                        sel == "Toutes" || sel.isBlank()
                                    } else {
                                        splitFinitions(sel).any { normalizeSearchText(it) == normalizeSearchText(opt) }
                                    }
                                },
                                formatOption = { f ->
                                    if (f == "Toutes") f
                                    else {
                                        val base = formatFinitionChipLabel(f).ifBlank { f.replaceFirstChar { it.uppercase() } }
                                        val isOn = splitFinitions(finitionFilter).any { normalizeSearchText(it) == normalizeSearchText(f) }
                                        if (isOn) "✓ $base" else base
                                    }
                                },
                                testTagPrefix = "stock_filter_finition",
                                onSelect = { opt ->
                                    finitionFilter = if (opt == "Toutes") {
                                        "Toutes"
                                    } else {
                                        val cur = if (finitionFilter == "Toutes") "" else finitionFilter
                                        toggleFinitionSelection(cur, opt).ifBlank { "Toutes" }
                                    }
                                }
                            )
                            StockFilterLine(
                                title = "Couleur",
                                options = colorOptions,
                                selected = colorFilter,
                                activeColor = Emerald500,
                                labelColor = Emerald300,
                                matchesOption = { opt, sel -> normalizeSearchText(opt) == normalizeSearchText(sel) },
                                colorHexForOption = { opt -> colorHexMap[opt] },
                                testTagPrefix = "stock_filter_color",
                                onSelect = { opt ->
                                    colorFilter = if (opt != "Toutes" && normalizeSearchText(colorFilter) == normalizeSearchText(opt)) "Toutes" else opt
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = Amber500.copy(alpha = 0.25f))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Slate900,
                        border = BorderStroke(1.2.dp, Slate700),
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, tint = Amber400, modifier = Modifier.size(48.dp))
                            Text(
                                text = if (products.isEmpty()) "Catalogue vide — Prêt pour vos modèles" else "Aucun article dans ce filtre",
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate100,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = if (products.isEmpty()) {
                                    "Ajoutez vos modèles avec « + Modèle » (plinthe 8/60 ou 8/45 créée automatiquement) ou importez votre fichier Excel (.xlsx)."
                                } else {
                                    "Modifiez les filtres ou la recherche pour afficher d'autres articles."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400
                            )
                            if (products.isEmpty() && (canAddProducts || canModifyStock)) {
                                Button(
                                    onClick = { showNewFiche = true },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_empty_add_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ajouter mon premier modèle", fontWeight = FontWeight.Black)
                                }
                                if (onImportSpreadsheetCatalog != null) {
                                    OutlinedButton(
                                        onClick = { showExcelDialog = true },
                                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("stock_empty_excel_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.3.dp, Emerald500)
                                    ) {
                                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = Emerald400, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Importer Excel (.xlsx)", color = Emerald400, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(if (isNarrow) 8.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
                    modifier = Modifier.fillMaxSize().testTag("stock_catalog_grid")
                ) {
                    items(filtered, key = { it.id }, contentType = { "tile_product" }) { p ->
                        StockGridProductCard(
                            product = p,
                            precomputedDesignation = effectiveIndex.designationById[p.id],
                            isNarrow = isNarrow,
                            canModifyStock = canModifyStock,
                            canViewPrixAchat = canViewPrixAchat,
                            onPreviewImage = { previewProduct = p },
                            onEditFiche = { ficheProduct = p },
                            onAdjustStock = { delta -> onAdjustStock(p.id, delta) },
                            onOpenStockInput = { stockEditProduct = p },
                            onRequestDelete = if (canModifyStock && onDeleteProduct != null) { { pendingDeleteProduct = p } } else null,
                            onRequestDispo = {
                                onRequestDepotDispo(p)
                                dispoTargetProduct = p
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(if (isNarrow) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
                    modifier = Modifier.fillMaxSize().testTag("stock_catalog_list")
                ) {
                    items(filtered, key = { it.id }, contentType = { "tile_product" }) { p ->
                        StockListProductCard(
                            product = p,
                            precomputedDesignation = effectiveIndex.designationById[p.id],
                            isNarrow = isNarrow,
                            canModifyStock = canModifyStock,
                            canViewPrixAchat = canViewPrixAchat,
                            onPreviewImage = { previewProduct = p },
                            onEditFiche = { ficheProduct = p },
                            onAdjustStock = { delta -> onAdjustStock(p.id, delta) },
                            onSetStock = { qty -> onSetStock(p.id, qty) },
                            onOpenStockInput = { stockEditProduct = p },
                            onRequestDelete = if (canModifyStock && onDeleteProduct != null) { { pendingDeleteProduct = p } } else null,
                            onRequestDispo = {
                                onRequestDepotDispo(p)
                                dispoTargetProduct = p
                            }
                        )
                    }
                }
            }
        }
    }

    if (showNewFiche || ficheProduct != null) {
        ProductFicheDialog(
            initial = ficheProduct,
            existingUsines = effectiveIndex.usines.drop(1),
            existingFinitions = effectiveIndex.finitions.drop(1),
            canViewPrixAchat = canViewPrixAchat,
            onDelete = if (ficheProduct != null && canModifyStock && onDeleteProduct != null) {
                {
                    val toDelete = ficheProduct
                    ficheProduct = null
                    showNewFiche = false
                    pendingDeleteProduct = toDelete
                }
            } else null,
            onDismiss = {
                ficheProduct = null
                showNewFiche = false
            },
            onSave = { prod, createMatchingPlinthe, plinthePrix, createMotifs, createFrise ->
                when {
                    onSaveProductWithAuto != null -> onSaveProductWithAuto(prod, createMatchingPlinthe, plinthePrix, createMotifs, createFrise)
                    onSaveProductWithPlinthe != null -> onSaveProductWithPlinthe(prod, createMatchingPlinthe, plinthePrix)
                    else -> onSaveProduct(prod)
                }
                ficheProduct = null
                showNewFiche = false
            }
        )
    }

    if (showQuickInventory && onApplyQuickInventory != null) {
        StockInventoryDialog(
            products = products,
            canViewPrixAchat = canViewPrixAchat,
            onDismiss = { showQuickInventory = false },
            onApplyInventory = { deltaMap ->
                onApplyQuickInventory(deltaMap)
                showQuickInventory = false
            }
        )
    }

    stockEditProduct?.let { target ->
        DepotStockInputDialog(
            product = target,
            onDismiss = { stockEditProduct = null },
            onSaveStock = { qty, updatedPal ->
                if (updatedPal != null && updatedPal != target.unitsPerPalette && updatedPal >= 0) {
                    onSaveProduct(target.copy(stock = qty, unitsPerPalette = updatedPal))
                } else {
                    onSetStock(target.id, qty)
                }
                stockEditProduct = null
            }
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            containerColor = Slate900,
            titleContentColor = Rose300,
            textContentColor = Slate100,
            title = { Text("Supprimer cet article ?", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Voulez-vous supprimer « ${formatProductDesignation(target)} » du catalogue ? Idéal pour nettoyer les doublons ou les articles arrêtés.",
                    style = MaterialTheme.typography.bodyMedium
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
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Supprimer", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProduct = null },
                    modifier = Modifier.testTag("stock_cancel_delete_btn")
                ) {
                    Text("Annuler", color = Slate200, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    previewProduct?.let { prod ->
        ProductPhotoLightboxDialog(
            product = prod,
            onDismiss = { previewProduct = null },
            onCheckDepotDispo = {
                previewProduct = null
                onRequestDepotDispo(prod)
                dispoTargetProduct = prod
            },
            onOpenCalculator = null,
            onUpdatePhoto = if ((canAddProducts || canModifyStock) && onUpdateProductPhoto != null) {
                { savedPath ->
                    onUpdateProductPhoto(prod.id, savedPath)
                    previewProduct = prod.copy(image = savedPath)
                }
            } else null
        )
    }

    if (showExcelDialog && onImportSpreadsheetCatalog != null) {
        BackHandler { showExcelDialog = false }
        Dialog(onDismissRequest = { showExcelDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(16.dp).testTag("stock_excel_dialog"),
                    shape = RoundedCornerShape(20.dp),
                    color = Slate900,
                    border = BorderStroke(1.5.dp, Emerald500)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Catalogue Excel (.xlsx)",
                                style = MaterialTheme.typography.titleLarge,
                                color = BannerGold,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showExcelDialog = false },
                                modifier = Modifier.height(40.dp).testTag("stock_excel_close_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("FERMER", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Text(
                            text = "1) Téléchargez le modèle Excel (.xlsx), remplissez vos articles rapidement sur téléphone ou PC, 2) Partagez-le vers le téléphone Vendeur, 3) Importez le fichier ici.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )

                        Button(
                            onClick = {
                                showExcelDialog = false
                                launchExcelImportPicker()
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("stock_import_excel_btn"),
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
                                    coroutineScope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                            val f = CatalogSpreadsheetEngine.exportBlankTemplateXlsx(File(dir, "CASACERAM_MODELE_VIERGE.xlsx"))
                                            DailyClosingReportEngine.saveFileToPublicDownloads(
                                                context,
                                                f,
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                            )
                                        }
                                        val msg = if (saved.isSuccess) {
                                            "Modèle enregistré dans Téléchargements/CASACERAM"
                                        } else {
                                            "Impossible d'enregistrer dans Téléchargements"
                                        }
                                        excelFeedback = msg
                                        onShowMessage?.invoke(msg)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("stock_download_template_xlsx_btn"),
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
                                    coroutineScope.launch {
                                        val f = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                            CatalogSpreadsheetEngine.exportBlankTemplateXlsx(File(dir, "CASACERAM_MODELE_VIERGE.xlsx"))
                                        }
                                        shareExcelFile(f, "Modèle Excel CASACERAM (.xlsx)")
                                    }
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("stock_share_template_xlsx_btn"),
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
                                    coroutineScope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                            val f = CatalogSpreadsheetEngine.exportProductsXlsx(File(dir, "CASACERAM_CATALOGUE_ACTIF.xlsx"), products)
                                            DailyClosingReportEngine.saveFileToPublicDownloads(
                                                context,
                                                f,
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                            )
                                        }
                                        val msg = if (saved.isSuccess) {
                                            "Catalogue (.xlsx) enregistré dans Téléchargements/CASACERAM"
                                        } else {
                                            "Impossible d'enregistrer dans Téléchargements"
                                        }
                                        excelFeedback = msg
                                        onShowMessage?.invoke(msg)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("stock_download_active_xlsx_btn"),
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
                                    coroutineScope.launch {
                                        val f = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                            CatalogSpreadsheetEngine.exportProductsXlsx(File(dir, "CASACERAM_CATALOGUE_ACTIF.xlsx"), products)
                                        }
                                        shareExcelFile(f, "Catalogue CASACERAM (.xlsx)")
                                    }
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("stock_share_active_xlsx_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, Amber500),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Amber400, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Partager Actif", color = Amber400, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }

                        if (!excelFeedback.isNullOrBlank()) {
                            Text(
                                text = excelFeedback ?: "",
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

    pendingSpreadsheetImport?.let { res ->
        BackHandler { pendingSpreadsheetImport = null }
        Dialog(onDismissRequest = { pendingSpreadsheetImport = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(16.dp).testTag("stock_excel_import_confirm_dialog"),
                    shape = RoundedCornerShape(20.dp),
                    color = Slate900,
                    border = BorderStroke(1.5.dp, Emerald500)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${res.products.size} article(s) détecté(s) (${res.format})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Emerald400,
                            fontWeight = FontWeight.Black
                        )
                        res.products.take(4).forEach { prod ->
                            Text(
                                text = "• ${formatProductDesignation(prod)} (${formatDa(prod.prix)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate100
                            )
                        }
                        Button(
                            onClick = {
                                onImportSpreadsheetCatalog?.invoke(res.products, false)
                                pendingSpreadsheetImport = null
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_excel_import_merge_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                        ) {
                            Text("Ajouter / Mettre à jour le catalogue", fontWeight = FontWeight.Black)
                        }
                        Button(
                            onClick = {
                                onImportSpreadsheetCatalog?.invoke(res.products, true)
                                pendingSpreadsheetImport = null
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_excel_import_replace_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                        ) {
                            Text("Remplacer tout le catalogue actif", fontWeight = FontWeight.Black)
                        }
                        OutlinedButton(
                            onClick = { pendingSpreadsheetImport = null },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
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

    dispoTargetProduct?.let { prod ->
        DispoDepotRecipientsDialog(
            product = prod,
            recipients = storeInfo.dispoWaRecipients.ifEmpty { PosSeeds.DEFAULT_DISPO_WA_RECIPIENTS },
            onDismiss = { dispoTargetProduct = null }
        )
    }
}

@Composable
private fun StockFilterLine(
    title: String,
    options: List<String>,
    selected: String,
    activeColor: Color,
    labelColor: Color,
    matchesOption: (String, String) -> Boolean = { a, b -> a.equals(b, ignoreCase = true) },
    formatOption: (String) -> String = { it },
    colorHexForOption: ((String) -> String?)? = null,
    testTagPrefix: String? = null,
    onSelect: (String) -> Unit
) {
    val selectedTextColor = if (activeColor == Amber500 || activeColor == Amber400 || activeColor == Cyan500 || activeColor == Yellow500) OnGold else OnDark
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.width(56.dp).height(28.dp),
            shape = RoundedCornerShape(7.dp),
            color = activeColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, activeColor.copy(alpha = 0.5f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(options, key = { it }) { opt ->
                val isAllOption = opt == "Toutes" || opt == "Tous"
                val isSel = if (isAllOption) (selected == "Toutes" || selected == "Tous") else (selected != "Toutes" && selected != "Tous" && matchesOption(opt, selected))
                val dotHex = colorHexForOption?.invoke(opt)
                Surface(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(opt) }
                        .let { mod -> if (testTagPrefix != null) mod.testTag("${testTagPrefix}_${opt}") else mod },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSel) activeColor else Slate950,
                    border = BorderStroke(1.dp, if (isSel) activeColor else Slate800)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!dotHex.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseCeramicColor(dotHex))
                            )
                        }
                        Text(
                            text = formatOption(opt),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) selectedTextColor else Slate200,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StockGridProductCard(
    product: TileProduct,
    precomputedDesignation: String? = null,
    isNarrow: Boolean,
    canModifyStock: Boolean,
    canViewPrixAchat: Boolean,
    onPreviewImage: () -> Unit,
    onEditFiche: () -> Unit,
    onAdjustStock: (Int) -> Unit,
    onOpenStockInput: () -> Unit,
    onRequestDelete: (() -> Unit)? = null,
    onRequestDispo: () -> Unit
) {
    val designation = precomputedDesignation ?: remember(product.id, product.name, product.usine, product.dimension, product.finition, product.choix) {
        formatProductDesignation(product)
    }
    val isJeton = remember(product.id, product.name) { isJetonProduct(product) }
    val unitShort = if (product.isSoldByPiece) "pc" else "crt"
    val hasStock = product.stock > 0
    Surface(
        color = if (isJeton) Yellow950 else Slate900,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isJeton) 2.dp else 1.dp, if (isJeton) BannerGold else Slate800),
        shadowElevation = if (isJeton) 6.dp else 3.dp
    ) {
        Column(
            modifier = Modifier.padding(if (isNarrow) 9.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box {
                TileSwatchImage(
                    imageUrl = product.image,
                    colorHex = product.color,
                    contentDescription = designation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isNarrow) 108.dp else 124.dp)
                        .clickable(onClick = onPreviewImage)
                        .testTag("stock_photo_${product.id}"),
                    cornerRadius = 14.dp
                )
                val dimTheme = remember(product.dimension) { dimensionBadgeTheme(product.dimension) }
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = if (isJeton) BannerGold else dimTheme.containerColor,
                    border = BorderStroke(1.dp, if (isJeton) Yellow300 else dimTheme.borderColor)
                ) {
                    Text(
                        text = if (isJeton) "★ JETON" else product.dimension,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isJeton) OnGold else dimTheme.textColor,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                val finLabel = formatFinitionLabel(product.finition).ifBlank { product.finition.replaceFirstChar { it.uppercase() } }
                if (finLabel.isNotBlank()) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = Purple950.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, Purple500.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = finLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Purple300,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            val colorizedDesignation = remember(designation, isJeton) {
                buildColorizedDesignation(designation, baseColor = if (isJeton) BannerGold else Slate100, highlightEnabled = !isJeton)
            }
            Text(
                text = colorizedDesignation,
                style = MaterialTheme.typography.titleSmall,
                color = Slate100,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val effectivePal = remember(product.id, product.unitsPerPalette, product.dimension, product.usine, product.name, product.pricingUnit) {
                resolveEffectiveUnitsPerPalette(product)
            }
            val packagingLine = remember(product.id, product.isSoldByPiece, product.m2Carton, product.pcs, effectivePal) {
                buildString {
                    if (product.isSoldByPiece) {
                        append("Vente pièce")
                        if (product.name.contains("motif", ignoreCase = true) && product.pcs > 1) {
                            append(" • ${product.pcs} pc/crt")
                        }
                        if (effectivePal > 0) append(" • 1 pal = $effectivePal pc")
                    } else {
                        append("${formatM2(product.m2Carton)} m²/ctn")
                        if (product.pcs > 1) append(" • ${product.pcs} pc")
                        if (effectivePal > 0) append(" • 1 pal = $effectivePal crt")
                    }
                }
            }
            Text(
                text = packagingLine,
                style = MaterialTheme.typography.labelSmall,
                color = Cyan300,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val priceStr = if (product.isSoldByPiece && product.prixPiece > 0.0) {
                    "${formatDa(product.prixPiece)}/pc"
                } else {
                    "${formatDa(product.prix)}/m²"
                }
                Text(
                    text = priceStr,
                    style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 14.sp else 15.sp),
                    color = Emerald400
                )
                if (canViewPrixAchat && product.prixAchat > 0.0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Purple950) {
                        Text(
                            text = "Ach: ${formatDa(product.prixAchat)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Purple300,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Fast Depot Stock & Palette Control (tap box for exact qty / palette calculator, or - / + / +1 Pal)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (hasStock) Emerald950 else Slate950,
                border = BorderStroke(
                    1.2.dp,
                    if (hasStock) Emerald500.copy(alpha = 0.85f) else Amber500.copy(alpha = 0.65f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (effectivePal > 0 && hasStock) {
                                val palEq = product.stock.toDouble() / effectivePal.toDouble()
                                "DÉPÔT • ${String.format(java.util.Locale.US, "%.1f", palEq)} pal"
                            } else "STOCK DÉPÔT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasStock) Emerald300 else Amber300,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp,
                            maxLines = 1
                        )
                        if (!product.isSoldByPiece && hasStock) {
                            Text(
                                text = "≈ ${formatM2(product.stock * product.m2Carton)} m²",
                                style = MaterialTheme.typography.labelSmall,
                                color = Cyan300,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate850,
                            border = BorderStroke(1.dp, Slate700),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = product.stock > 0) { onAdjustStock(-1) }
                                .testTag("stock_dec_${product.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Diminuer stock",
                                    tint = if (product.stock > 0) Slate100 else Slate700,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Navy950,
                            border = BorderStroke(1.dp, if (hasStock) Emerald400 else Amber400),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenStockInput)
                                .testTag("stock_qty_box_${product.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${product.stock} $unitShort",
                                    style = PosNumericTextStyle.copy(fontSize = if (isNarrow) 13.sp else 14.sp),
                                    color = if (hasStock) Emerald300 else Amber300,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Saisir quantité ou palette",
                                    tint = if (hasStock) Emerald400 else Amber400,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Emerald500,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onAdjustStock(1) }
                                .testTag("stock_inc_${product.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Augmenter stock",
                                    tint = OnDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (effectivePal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Amber950,
                                border = BorderStroke(1.dp, Amber500.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { onAdjustStock(effectivePal) }
                                    .testTag("stock_add_pal_${product.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+1 Pal (+$effectivePal $unitShort)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Amber300,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onRequestDispo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("stock_dispo_btn_${product.id}"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.Warehouse, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Dispo Dépôt", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditFiche)
                        .testTag("stock_edit_btn_${product.id}"),
                    shape = RoundedCornerShape(8.dp),
                    color = Amber950,
                    border = BorderStroke(1.dp, Amber500.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Amber300, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Prix / Fiche",
                            color = Amber300,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (canModifyStock && onRequestDelete != null) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRequestDelete)
                            .testTag("stock_delete_btn_${product.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = Rose950,
                        border = BorderStroke(1.dp, Rose500.copy(alpha = 0.8f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Supprimer article",
                                tint = Rose300,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockListProductCard(
    product: TileProduct,
    precomputedDesignation: String? = null,
    isNarrow: Boolean,
    canModifyStock: Boolean,
    canViewPrixAchat: Boolean,
    onPreviewImage: () -> Unit,
    onEditFiche: () -> Unit,
    onAdjustStock: (Int) -> Unit,
    onSetStock: (Int) -> Unit,
    onOpenStockInput: () -> Unit,
    onRequestDelete: (() -> Unit)? = null,
    onRequestDispo: () -> Unit
) {
    val designation = precomputedDesignation ?: remember(product.id, product.name, product.usine, product.dimension, product.finition, product.choix) {
        formatProductDesignation(product)
    }
    val isJeton = remember(product.id, product.name) { isJetonProduct(product) }
    val unitShort = if (product.isSoldByPiece) "pc" else "crt"
    val hasStock = product.stock > 0
    var inlineQtyText by remember(product.id, product.stock) { mutableStateOf(product.stock.toString()) }
    val parsedInlineQty = inlineQtyText.toIntOrNull()?.coerceAtLeast(0)
    val isInlineDirty = parsedInlineQty != null && parsedInlineQty != product.stock

    Surface(
        color = if (isJeton) Yellow950 else Slate900,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isJeton) 2.dp else 1.dp, if (isJeton) BannerGold else Slate800),
        shadowElevation = if (isJeton) 5.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(if (isNarrow) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    TileSwatchImage(
                        imageUrl = product.image,
                        colorHex = product.color,
                        contentDescription = designation,
                        modifier = Modifier
                            .size(if (isNarrow) 62.dp else 70.dp)
                            .clickable(onClick = onPreviewImage)
                            .testTag("stock_photo_${product.id}"),
                        cornerRadius = 13.dp
                    )
                    val dimTheme = remember(product.dimension) { dimensionBadgeTheme(product.dimension) }
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(2.dp),
                        shape = RoundedCornerShape(5.dp),
                        color = dimTheme.containerColor,
                        border = BorderStroke(0.8.dp, dimTheme.borderColor)
                    ) {
                        Text(
                            text = product.dimension,
                            style = MaterialTheme.typography.labelSmall,
                            color = dimTheme.textColor,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val colorizedDesignation = remember(designation, isJeton) {
                        buildColorizedDesignation(designation, baseColor = if (isJeton) BannerGold else Slate100, highlightEnabled = !isJeton)
                    }
                    Text(
                        text = colorizedDesignation,
                        style = if (isNarrow) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val effectivePal = remember(product.id, product.unitsPerPalette, product.dimension, product.usine, product.name, product.pricingUnit) {
                        resolveEffectiveUnitsPerPalette(product)
                    }
                    val priceStr = if (product.isSoldByPiece && product.prixPiece > 0.0) {
                        "${formatDa(product.prixPiece)}/pc"
                    } else {
                        "${formatDa(product.prix)}/m²"
                    }
                    val specPrefix = if (product.isSoldByPiece) {
                        if (effectivePal > 0) "1 pal = $effectivePal pc • " else ""
                    } else {
                        val palTxt = if (effectivePal > 0) " • 1 pal = $effectivePal crt" else ""
                        "${formatM2(product.m2Carton)} m²/ctn$palTxt • "
                    }
                    Text(
                        text = "$specPrefix$priceStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val finLabel = formatFinitionLabel(product.finition).ifBlank { product.finition.replaceFirstChar { it.uppercase() } }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (finLabel.isNotBlank() && !designation.contains(finLabel, ignoreCase = true)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Purple950,
                                border = BorderStroke(0.8.dp, Purple500.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = finLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Purple300,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (product.isSoldByPiece) Purple950 else Slate850
                        ) {
                            Text(
                                text = if (product.isSoldByPiece) "Vente: Pièce" else "Vente: Carton",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (product.isSoldByPiece) Purple300 else Slate400,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (canViewPrixAchat && product.prixAchat > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Purple950
                            ) {
                                Text(
                                    text = "Achat: ${formatDa(product.prixAchat)}/m²",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Purple300,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Direct Inline Depot Quantity Input Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hasStock) Emerald950 else Slate950,
                border = BorderStroke(
                    1.2.dp,
                    if (isInlineDirty) Cyan400 else if (hasStock) Emerald500.copy(alpha = 0.85f) else Amber500.copy(alpha = 0.65f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenStockInput)
                    ) {
                        Text(
                            text = "Qté Dépôt ($unitShort)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasStock) Emerald300 else Amber300,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (!product.isSoldByPiece && product.stock > 0) {
                                "≈ ${formatM2(product.stock * product.m2Carton)} m² en dépôt"
                            } else {
                                "Tapez la qté réelle → synchro PC"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = product.stock > 0) { onAdjustStock(-1) }
                            .testTag("stock_list_dec_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Diminuer stock",
                                tint = if (product.stock > 0) Slate100 else Slate700,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inlineQtyText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            inlineQtyText = digits
                        },
                        singleLine = true,
                        textStyle = PosNumericTextStyle.copy(
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            color = Slate100
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val qty = (inlineQtyText.toIntOrNull() ?: 0).coerceAtLeast(0)
                                inlineQtyText = qty.toString()
                                onSetStock(qty)
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Emerald400,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Navy950,
                            unfocusedContainerColor = Navy950,
                            cursorColor = Emerald400
                        ),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .width(86.dp)
                            .testTag("stock_qty_input_${product.id}")
                    )

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isInlineDirty) Cyan500 else Emerald500,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                val qty = (inlineQtyText.toIntOrNull() ?: 0).coerceAtLeast(0)
                                inlineQtyText = qty.toString()
                                onSetStock(qty)
                            }
                            .testTag("stock_qty_save_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Valider quantité dépôt",
                                tint = OnDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Emerald950,
                        border = BorderStroke(1.2.dp, Emerald500),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onAdjustStock(1) }
                            .testTag("stock_list_inc_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Augmenter stock",
                                tint = Emerald300,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            val listEffectivePal = remember(product.id, product.unitsPerPalette, product.dimension, product.usine, product.name, product.pricingUnit) {
                resolveEffectiveUnitsPerPalette(product)
            }
            if (listEffectivePal > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Amber950,
                        border = BorderStroke(1.dp, Amber500.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onAdjustStock(listEffectivePal) }
                            .testTag("stock_list_add_pal_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+1 Palette (+$listEffectivePal $unitShort)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber300,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpenStockInput)
                            .testTag("stock_list_pal_calc_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "Palettes / Recalcul",
                                style = MaterialTheme.typography.labelSmall,
                                color = Cyan300,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRequestDispo,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("stock_dispo_btn_${product.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.Warehouse, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dispo Dépôt", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onEditFiche,
                    modifier = Modifier.height(42.dp).testTag("stock_edit_btn_${product.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, Amber500)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Éditer prix et fiche", tint = Amber400, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prix / Fiche", color = Amber400, fontWeight = FontWeight.Black)
                }
                if (canModifyStock && onRequestDelete != null) {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRequestDelete)
                            .testTag("stock_delete_btn_${product.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = Rose500,
                        border = BorderStroke(1.2.dp, Rose300.copy(alpha = 0.7f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Delete, contentDescription = "Supprimer article", tint = OnDark, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DepotStockInputDialog(
    product: TileProduct,
    onDismiss: () -> Unit,
    onSaveStock: (Int, Int?) -> Unit
) {
    val unitLabel = if (product.isSoldByPiece) "pièces" else "cartons"
    val unitShort = if (product.isSoldByPiece) "pc" else "crt"
    val initialPalSize = remember(product.id) { resolveEffectiveUnitsPerPalette(product) }
    var qtyText by remember(product.id) { mutableStateOf(product.stock.coerceAtLeast(0).toString()) }
    var palCountText by remember(product.id) { mutableStateOf("1") }
    var palSizeText by remember(product.id) { mutableStateOf(if (initialPalSize > 0) initialPalSize.toString() else "") }
    val currentQty = (qtyText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val palCount = (palCountText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val palSize = (palSizeText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val palTotalUnits = palCount * palSize

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = Slate100,
        textContentColor = Slate100,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Gestion Stock & Palettes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Emerald400
                )
                Text(
                    text = formatProductDesignation(product),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate200,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw ->
                        qtyText = raw.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("Quantité réelle ($unitLabel)") },
                    suffix = { Text(unitShort, fontWeight = FontWeight.Black, color = Emerald400) },
                    singleLine = true,
                    textStyle = PosNumericTextStyle.copy(
                        fontSize = 24.sp,
                        textAlign = TextAlign.Center,
                        color = Slate100
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val updatedPal = palSize.takeIf { it > 0 && it != initialPalSize }
                            onSaveStock(currentQty, updatedPal)
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Emerald400,
                        unfocusedBorderColor = Slate700,
                        focusedContainerColor = Navy950,
                        unfocusedContainerColor = Navy950,
                        cursorColor = Emerald400
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("depot_stock_dialog_input")
                )

                val summaryInfo = buildString {
                    if (!product.isSoldByPiece) {
                        append("Surface : ${formatM2(currentQty * product.m2Carton)} m² (${formatM2(product.m2Carton)} m²/crt)")
                    } else {
                        append("$currentQty pièces au dépôt")
                    }
                    if (palSize > 0 && currentQty > 0) {
                        val palEq = currentQty.toDouble() / palSize.toDouble()
                        append(" • ${String.format(java.util.Locale.US, "%.2f", palEq)} pal")
                    }
                }
                Text(
                    text = summaryInfo,
                    style = MaterialTheme.typography.labelMedium,
                    color = Cyan300,
                    fontWeight = FontWeight.Bold
                )

                // Dedicated Palette Reception & Adjustment Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Amber950.copy(alpha = 0.45f),
                    border = BorderStroke(1.2.dp, Amber500.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Réception / Ajustement par Palette",
                            style = MaterialTheme.typography.labelLarge,
                            color = Amber300,
                            fontWeight = FontWeight.Black
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = palCountText,
                                onValueChange = { palCountText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Nb Palettes") },
                                singleLine = true,
                                textStyle = PosNumericTextStyle.copy(fontSize = 18.sp, textAlign = TextAlign.Center, color = Slate100),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Amber400,
                                    unfocusedBorderColor = Slate700,
                                    focusedContainerColor = Navy950,
                                    unfocusedContainerColor = Navy950
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("depot_pal_count_input")
                            )
                            OutlinedTextField(
                                value = palSizeText,
                                onValueChange = { palSizeText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("$unitShort / Pal") },
                                singleLine = true,
                                textStyle = PosNumericTextStyle.copy(fontSize = 18.sp, textAlign = TextAlign.Center, color = Amber300),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Amber400,
                                    unfocusedBorderColor = Slate700,
                                    focusedContainerColor = Navy950,
                                    unfocusedContainerColor = Navy950
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("depot_pal_size_input")
                            )
                        }

                        // Quick palette count presets (1, 2, 3, 5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 5).forEach { pNum ->
                                val isSel = palCount == pNum
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) Amber500 else Slate900,
                                    border = BorderStroke(1.dp, if (isSel) Amber300 else Slate700),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { palCountText = pNum.toString() }
                                        .testTag("depot_pal_quick_$pNum")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$pNum pal",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) OnGold else Slate200,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        if (palTotalUnits > 0) {
                            val m2Preview = if (!product.isSoldByPiece) " (${formatM2(palTotalUnits * product.m2Carton)} m²)" else ""
                            Text(
                                text = "$palCount pal × $palSize $unitShort = $palTotalUnits $unitShort$m2Preview",
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber300,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            Text(
                                text = "Indiquez le nombre de $unitLabel par palette (ex: 70, 48, 72, 36, 71).",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (palTotalUnits > 0) {
                                        qtyText = (currentQty + palTotalUnits).toString()
                                    }
                                },
                                enabled = palTotalUnits > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.weight(1f).height(40.dp).testTag("depot_pal_add_btn")
                            ) {
                                Text("+ Ajouter", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (palTotalUnits > 0) {
                                        qtyText = (currentQty - palTotalUnits).coerceAtLeast(0).toString()
                                    }
                                },
                                enabled = palTotalUnits > 0 && currentQty > 0,
                                border = BorderStroke(1.dp, Rose500),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.weight(1f).height(40.dp).testTag("depot_pal_sub_btn")
                            ) {
                                Text("− Retirer", color = Rose300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (palTotalUnits > 0) {
                                        qtyText = palTotalUnits.toString()
                                    }
                                },
                                enabled = palTotalUnits > 0,
                                border = BorderStroke(1.dp, Cyan500),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier.weight(1f).height(40.dp).testTag("depot_pal_set_btn")
                            ) {
                                Text("= Fixer", color = Cyan300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }

                // Quick increment / reset chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        "0" to 0,
                        "-10" to -10,
                        "-1" to -1,
                        "+1" to 1,
                        "+5" to 5,
                        "+10" to 10,
                        "+25" to 25,
                        "+50" to 50
                    )
                    presets.forEach { (label, delta) ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = when {
                                delta == 0 -> Rose950
                                delta < 0 -> Slate850
                                else -> Emerald950
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    delta == 0 -> Rose500
                                    delta < 0 -> Slate700
                                    else -> Emerald500
                                }
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    val next = if (delta == 0) 0 else (currentQty + delta).coerceAtLeast(0)
                                    qtyText = next.toString()
                                }
                                .testTag("depot_stock_preset_${label.replace("+", "p").replace("-", "m")}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        delta == 0 -> Rose300
                                        delta < 0 -> Slate200
                                        else -> Emerald300
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("depot_stock_dialog_cancel")
            ) {
                Text("Annuler", color = Slate400)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedPal = palSize.takeIf { it > 0 && it != initialPalSize }
                    onSaveStock(currentQty, updatedPal)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("depot_stock_dialog_save")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enregistrer & Synchro", fontWeight = FontWeight.Black)
            }
        }
    )
}

private enum class FicheNumField(val decimal: Boolean) { M2_CTN(true), PCS_CTN(false), UNITS_PALETTE(false), PRIX(false), PRIX_PIECE(false), PRIX_ACHAT(false), STOCK(false), PLINTHE_PRIX(false) }
private enum class FicheAlphaField { NAME, USINE, DIMENSION, FINITION }

@Composable
private fun ProductFicheDialog(
    initial: TileProduct?,
    existingUsines: List<String> = emptyList(),
    existingFinitions: List<String> = emptyList(),
    canViewPrixAchat: Boolean,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (TileProduct, Boolean, Double, Boolean, Boolean) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var usine by remember { mutableStateOf(initial?.usine ?: "") }
    var dimension by remember { mutableStateOf(initial?.dimension ?: "60×60") }
    var finition by remember { mutableStateOf(initial?.finition ?: "") }
    var colorHex by remember { mutableStateOf(initial?.color ?: "#94A3B8") }
    var colorName by remember { mutableStateOf(initial?.colorName ?: "") }
    var pricingUnit by remember { mutableStateOf(initial?.pricingUnit ?: "carton") }
    var photoPath by remember { mutableStateOf(initial?.image ?: "") }
    var m2CtnStr by remember { mutableStateOf(formatM2(initial?.m2Carton ?: 1.44)) }
    var pcsStr by remember { mutableStateOf((initial?.pcs ?: 4).toString()) }
    var unitsPerPaletteStr by remember {
        val initPal = if (initial != null) {
            resolveEffectiveUnitsPerPalette(initial)
        } else {
            resolveDefaultUnitsPerPalette("60×60", "", "", "carton")
        }
        mutableStateOf(if (initPal > 0) initPal.toString() else "")
    }
    var prixStr by remember { mutableStateOf((initial?.prix ?: 1200.0).toInt().toString()) }
    var prixPieceStr by remember { mutableStateOf((initial?.prixPiece ?: 0.0).toInt().toString()) }
    var prixAchatStr by remember { mutableStateOf((initial?.prixAchat ?: 950.0).toInt().toString()) }
    var stockStr by remember { mutableStateOf((initial?.stock ?: 0).coerceAtLeast(0).toString()) }
    var autoCreatePlinthe by remember { mutableStateOf(initial == null) }
    var autoCreateMotifs by remember { mutableStateOf(initial == null) }
    var autoCreateFrise by remember { mutableStateOf(initial == null) }
    var plinthePrixStr by remember { mutableStateOf("250") }

    var activeField by remember { mutableStateOf(FicheNumField.PRIX) }
    var activeAlphaField by remember { mutableStateOf<FicheAlphaField?>(null) }
    var showKeypad by remember { mutableStateOf(false) }
    var showAlphaKeypad by remember { mutableStateOf(false) }
    var isPristine by remember { mutableStateOf(true) }
    var isAlphaPristine by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { saveProductPhotoFromUri(context, uri) }
                if (!saved.isNullOrBlank()) {
                    photoPath = saved
                }
            }
        }
    }

    fun applySmartPackagingSpecs(rawDim: String, rawUsine: String = usine, rawName: String = name) {
        val normDim = normalizeDimensionKey(rawDim)
        val isMotif = normalizeSearchText(rawName).contains("motif")
        val nextUnit = when {
            isPlinthe8x60(rawDim) || isTile120x60(rawDim) || normDim == "80/80" || isMotif -> "piece"
            isPlinthe8x45(rawDim) -> "carton"
            else -> "carton"
        }
        pricingUnit = nextUnit
        if (isPlinthe8x60(rawDim) || isPlinthe8x45(rawDim)) {
            usine = ""
        }
        m2CtnStr = formatM2(resolveDefaultColisage(rawDim, rawUsine, rawName))
        pcsStr = resolveDefaultPcsPerCarton(rawDim, rawUsine, rawName, pcsStr.toIntOrNull() ?: 4).toString()
        val pal = resolveDefaultUnitsPerPalette(rawDim, rawUsine, rawName, nextUnit)
        unitsPerPaletteStr = if (pal > 0) pal.toString() else ""
        if (isTile60x60(rawDim)) plinthePrixStr = "250"
        if (isTile45x45(rawDim)) plinthePrixStr = "950"
    }

    fun applyDimensionAutoSpecs(rawDim: String) {
        dimension = rawDim
        if (initial == null) {
            applySmartPackagingSpecs(rawDim, usine, name)
        }
    }

    val isEligibleForAutoPlinthe = initial == null && (isTile60x60(dimension) || isTile45x45(dimension))
    val isEligibleForAutoMotifs = initial == null && isMotifEligibleDimension(dimension)
    val isEligibleForAutoFrise = initial == null && isTile120x60(dimension)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            SuppressSystemSoftKeyboard {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.92f)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("product_fiche_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // 1. PINNED Header
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (initial == null) "Nouveau Modèle" else "Modifier Modèle",
                                style = MaterialTheme.typography.titleLarge,
                                color = BannerGold,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.height(44.dp).testTag("fiche_close_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("FERMER", fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 2. SCROLLABLE Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                    // Photo du Modèle (affichée dans Stock et Vente)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, if (photoPath.isNotBlank()) Purple500.copy(alpha = 0.65f) else Slate800)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TileSwatchImage(
                                imageUrl = photoPath,
                                colorHex = colorHex,
                                contentDescription = name.ifBlank { "Aperçu photo" },
                                modifier = Modifier.size(64.dp),
                                cornerRadius = 12.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (photoPath.isNotBlank()) "Photo du produit active" else "Photo du modèle (optionnel)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (photoPath.isNotBlank()) Purple300 else Slate100,
                                    fontWeight = FontWeight.Black
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            showKeypad = false
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f).height(40.dp).testTag("fiche_pick_photo_btn"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Purple500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (photoPath.isNotBlank()) "Changer" else "Choisir Photo",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1
                                        )
                                    }
                                    if (photoPath.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { photoPath = "" },
                                            modifier = Modifier.height(40.dp).testTag("fiche_clear_photo_btn"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, Rose500),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Retirer photo", tint = Rose400, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    fun openAlphaField(field: FicheAlphaField) {
                        activeAlphaField = field
                        showAlphaKeypad = true
                        isAlphaPristine = false
                        showKeypad = false
                    }

                    ClearableOutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Désignation / Nom du modèle") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    openAlphaField(FicheAlphaField.NAME)
                                }
                            }
                            .onFocusChanged { if (it.isFocused) openAlphaField(FicheAlphaField.NAME) }
                            .testTag("fiche_name_input")
                    )
                val isPlintheForm = (initial?.categorie?.trim()?.equals("plinthe", ignoreCase = true) == true) ||
                    isPlinthe8x60(dimension) || isPlinthe8x45(dimension)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClearableOutlinedTextField(
                        value = if (isPlintheForm && initial == null) "" else usine,
                        onValueChange = { if (!(isPlintheForm && initial == null)) usine = it },
                        label = { Text(if (isPlintheForm) "Usine (Sans usine)" else "Usine (optionnel)") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    openAlphaField(FicheAlphaField.USINE)
                                }
                            }
                            .onFocusChanged { if (it.isFocused) openAlphaField(FicheAlphaField.USINE) }
                            .testTag("fiche_usine_input")
                    )
                    ClearableOutlinedTextField(
                        value = dimension,
                        onValueChange = { applyDimensionAutoSpecs(it) },
                        label = { Text("Dimension (Format)") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    openAlphaField(FicheAlphaField.DIMENSION)
                                }
                            }
                            .onFocusChanged { if (it.isFocused) openAlphaField(FicheAlphaField.DIMENSION) }
                            .testTag("fiche_dimension_input")
                    )
                }

                if (!isPlintheForm) {
                    val factoryChoices = remember(existingUsines) {
                        (listOf("BCRAM", "NOVA", "CEVICO", "NCM", "BATI") + existingUsines)
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinctBy { normalizeSearchText(it) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Usine :", style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
                        factoryChoices.forEach { fac ->
                            val selectedFac = normalizeSearchText(usine) == normalizeSearchText(fac) && usine.isNotBlank()
                            FilterChip(
                                selected = selectedFac,
                                onClick = {
                                    val nextUsine = if (selectedFac) "" else fac
                                    usine = nextUsine
                                    if (initial == null && nextUsine.isNotBlank()) {
                                        applySmartPackagingSpecs(dimension, nextUsine, name)
                                    }
                                    showKeypad = false
                                },
                                label = { Text(fac, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Amber500,
                                    selectedLabelColor = OnGold,
                                    containerColor = Slate950,
                                    labelColor = Slate400
                                )
                            )
                        }
                    }
                }

                // Quick Dimension Presets (all 24 POS dimensions)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Format :", style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
                    POS_DIMENSIONS_ORDER.forEach { dim ->
                        val dimTheme = dimensionBadgeTheme(dim)
                        val isSel = normalizeDimensionKey(dimension) == normalizeDimensionKey(dim)
                        FilterChip(
                            selected = isSel,
                            onClick = { applyDimensionAutoSpecs(dim); showKeypad = false },
                            label = { Text(dim, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = dimTheme.containerColor,
                                selectedLabelColor = dimTheme.textColor,
                                containerColor = Slate950,
                                labelColor = dimTheme.borderColor
                            ),
                            border = BorderStroke(1.dp, if (isSel) dimTheme.textColor else dimTheme.borderColor.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("fiche_dim_chip_${dim.replace("×", "x").replace("/", "_")}")
                        )
                    }
                }

                // Finitions (multi-sélection : ex. Polie + Rectifié, Mat + Rectifié, Satiné, Rustic...)
                ClearableOutlinedTextField(
                    value = finition,
                    onValueChange = { finition = it },
                    label = { Text("Finitions (multi-choix : Polie + Rectifié, Mat + Rectifié...)") },
                    onDismissKeypad = { showKeypad = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                openAlphaField(FicheAlphaField.FINITION)
                            }
                        }
                        .onFocusChanged { if (it.isFocused) openAlphaField(FicheAlphaField.FINITION) }
                        .testTag("fiche_finition_input")
                )
                val finitionChoices = remember(existingFinitions) {
                    (POS_FINITION_OPTIONS + existingFinitions.flatMap { splitFinitions(it) })
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinctBy { normalizeSearchText(it) }
                }
                val activeFinitionTokens = remember(finition) {
                    splitFinitions(finition).map { normalizeSearchText(it) }.toSet()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = finition.isBlank(),
                        onClick = { finition = ""; showKeypad = false },
                        label = { Text("Aucune", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Slate700,
                            selectedLabelColor = OnDark,
                            containerColor = Slate950,
                            labelColor = Slate400
                        ),
                        modifier = Modifier.testTag("fiche_finition_none_chip")
                    )
                    finitionChoices.forEach { fin ->
                        val selectedFin = normalizeSearchText(fin) in activeFinitionTokens
                        FilterChip(
                            selected = selectedFin,
                            onClick = {
                                finition = toggleFinitionSelection(finition, fin)
                                showKeypad = false
                            },
                            label = {
                                Text(
                                    (if (selectedFin) "✓ " else "") + (formatFinitionChipLabel(fin).ifBlank { fin.replaceFirstChar { it.uppercase() } }),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Purple500,
                                selectedLabelColor = OnDark,
                                containerColor = Slate950,
                                labelColor = Slate400
                            ),
                            modifier = Modifier.testTag("fiche_finition_chip_${normalizeSearchText(fin)}")
                        )
                    }
                }

                // Couleur (optionnelle — 13 couleurs exactes, appuyer pour choisir, ré-appuyer pour désélectionner)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Couleur :", style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = colorName.isBlank(),
                        onClick = {
                            colorName = ""
                            colorHex = "#94A3B8"
                            showKeypad = false
                        },
                        label = { Text("Aucune", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Slate700,
                            selectedLabelColor = OnDark,
                            containerColor = Slate950,
                            labelColor = Slate400
                        ),
                        modifier = Modifier.testTag("fiche_color_none_chip")
                    )
                    POS_COLOR_OPTIONS.forEach { opt ->
                        val swatchColor = remember(opt.hex) {
                            runCatching { Color(android.graphics.Color.parseColor(opt.hex)) }.getOrElse { Color.Gray }
                        }
                        val isColorSelected = colorName.isNotBlank() && normalizeSearchText(colorName) == normalizeSearchText(opt.label)
                        FilterChip(
                            selected = isColorSelected,
                            onClick = {
                                if (isColorSelected) {
                                    colorName = ""
                                    colorHex = "#94A3B8"
                                } else {
                                    colorHex = opt.hex
                                    colorName = opt.label
                                }
                                showKeypad = false
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                )
                            },
                            label = { Text(opt.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = OnGold,
                                containerColor = Slate950,
                                labelColor = Slate400
                            ),
                            modifier = Modifier.testTag("fiche_color_chip_${normalizeSearchText(opt.label)}")
                        )
                    }
                }

                // Mode de vente: Carton (m²) vs Pièce
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vendu par :", style = MaterialTheme.typography.labelMedium, color = Slate400, fontWeight = FontWeight.Bold)
                    FilterChip(
                        selected = pricingUnit == "carton",
                        onClick = { pricingUnit = "carton"; showKeypad = false },
                        label = { Text("Carton (m²)", fontWeight = FontWeight.Black) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Cyan500,
                            selectedLabelColor = OnGold,
                            containerColor = Slate950,
                            labelColor = Slate400
                        ),
                        modifier = Modifier.testTag("fiche_unit_carton")
                    )
                    FilterChip(
                        selected = pricingUnit == "piece",
                        onClick = { pricingUnit = "piece"; showKeypad = false },
                        label = { Text("Pièce", fontWeight = FontWeight.Black) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Amber500,
                            selectedLabelColor = OnGold,
                            containerColor = Slate950,
                            labelColor = Slate400
                        ),
                        modifier = Modifier.testTag("fiche_unit_piece")
                    )
                }

                if (pricingUnit != "piece") {
                    NumericDisplayField(
                        label = "Colisage (m² / Carton)",
                        value = m2CtnStr,
                        isActive = showKeypad && activeField == FicheNumField.M2_CTN,
                        onSelect = { activeField = FicheNumField.M2_CTN; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { m2CtnStr = ""; isPristine = false },
                        suffix = "m²/ctn",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "fiche_m2ctn_field"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val parsedColis = m2CtnStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                        STANDARD_USER_COLISAGES.forEach { preset ->
                            val isSel = kotlin.math.abs(parsedColis - preset) < 0.005
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    m2CtnStr = formatM2(preset)
                                    showKeypad = false
                                },
                                label = { Text(formatM2(preset), fontWeight = FontWeight.Black) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Cyan500,
                                    selectedLabelColor = OnGold,
                                    containerColor = Slate950,
                                    labelColor = Slate200
                                ),
                                modifier = Modifier.testTag("fiche_colisage_chip_${formatM2(preset).replace(".", "_")}")
                            )
                        }
                    }
                }

                // Palette capacity & Pieces per carton (editable per article for Limouzine, CMC, FCM, 120/60, Motifs...)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericDisplayField(
                        label = if (pricingUnit == "piece") "Pièces / Palette" else "Cartons / Palette",
                        value = unitsPerPaletteStr,
                        isActive = showKeypad && activeField == FicheNumField.UNITS_PALETTE,
                        onSelect = { activeField = FicheNumField.UNITS_PALETTE; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { unitsPerPaletteStr = ""; isPristine = false },
                        suffix = if (pricingUnit == "piece") "pc/pal" else "crt/pal",
                        accentColor = Amber500,
                        modifier = Modifier.weight(1f),
                        testTag = "fiche_units_palette_field"
                    )
                    NumericDisplayField(
                        label = "Pièces / Carton",
                        value = pcsStr,
                        isActive = showKeypad && activeField == FicheNumField.PCS_CTN,
                        onSelect = { activeField = FicheNumField.PCS_CTN; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { pcsStr = ""; isPristine = false },
                        suffix = "pc/ctn",
                        accentColor = Cyan500,
                        modifier = Modifier.weight(1f),
                        testTag = "fiche_pcs_carton_field"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pal:", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Black)
                    listOf(36, 48, 70, 71, 72).forEach { palPreset ->
                        val isSel = unitsPerPaletteStr.toIntOrNull() == palPreset
                        FilterChip(
                            selected = isSel,
                            onClick = { unitsPerPaletteStr = palPreset.toString(); showKeypad = false },
                            label = { Text("$palPreset", fontWeight = FontWeight.Black) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = OnGold,
                                containerColor = Slate950,
                                labelColor = Amber300
                            ),
                            modifier = Modifier.testTag("fiche_pal_preset_$palPreset")
                        )
                    }
                    Text("Pc/ctn:", style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Black)
                    listOf(4, 6, 8, 10).forEach { pcPreset ->
                        val isSel = pcsStr.toIntOrNull() == pcPreset
                        FilterChip(
                            selected = isSel,
                            onClick = { pcsStr = pcPreset.toString(); showKeypad = false },
                            label = { Text("$pcPreset", fontWeight = FontWeight.Black) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan500,
                                selectedLabelColor = OnGold,
                                containerColor = Slate950,
                                labelColor = Cyan300
                            ),
                            modifier = Modifier.testTag("fiche_pcs_preset_$pcPreset")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericDisplayField(
                        label = "Prix Vente/m²",
                        value = prixStr,
                        isActive = showKeypad && activeField == FicheNumField.PRIX,
                        onSelect = { activeField = FicheNumField.PRIX; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { prixStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = Emerald500,
                        modifier = Modifier.weight(1f),
                        testTag = "fiche_prix_field"
                    )
                    NumericDisplayField(
                        label = if (pricingUnit == "piece") "Prix / Pièce *" else "Prix / Pièce",
                        value = prixPieceStr,
                        isActive = showKeypad && activeField == FicheNumField.PRIX_PIECE,
                        onSelect = { activeField = FicheNumField.PRIX_PIECE; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { prixPieceStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = Cyan500,
                        modifier = Modifier.weight(1f),
                        testTag = "fiche_prix_piece_field"
                    )
                }

                NumericDisplayField(
                    label = "Quantité Stock Dépôt (${if (pricingUnit == "piece") "Pièces" else "Cartons"})",
                    value = stockStr,
                    isActive = showKeypad && activeField == FicheNumField.STOCK,
                    onSelect = { activeField = FicheNumField.STOCK; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                    onClear = { stockStr = "0"; isPristine = true },
                    suffix = if (pricingUnit == "piece") "pc" else "crt",
                    accentColor = Amber500,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "fiche_stock_field"
                )

                if (canViewPrixAchat) {
                    NumericDisplayField(
                        label = "Prix Achat/m² (Confidentiel Admin)",
                        value = prixAchatStr,
                        isActive = showKeypad && activeField == FicheNumField.PRIX_ACHAT,
                        onSelect = { activeField = FicheNumField.PRIX_ACHAT; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                        onClear = { prixAchatStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = Purple500,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "fiche_prix_achat_field"
                    )
                }

                if (isEligibleForAutoPlinthe) {
                    val plintheDimLabel = if (isTile60x60(dimension)) "8/60 (Pièce)" else "8/45 (Carton)"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (autoCreatePlinthe) Amber950 else Slate950,
                        border = BorderStroke(1.2.dp, if (autoCreatePlinthe) Amber500 else Slate800)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Créer plinthe assortie $plintheDimLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (autoCreatePlinthe) Amber300 else Slate100,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Ajoute automatiquement la plinthe correspondante du même nom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400
                                    )
                                }
                                Switch(
                                    checked = autoCreatePlinthe,
                                    onCheckedChange = { autoCreatePlinthe = it },
                                    modifier = Modifier.testTag("fiche_auto_plinthe_switch")
                                )
                            }
                            if (autoCreatePlinthe) {
                                NumericDisplayField(
                                    label = if (isTile60x60(dimension)) "Prix Plinthe 8/60 (DA/pièce)" else "Prix Plinthe 8/45 (DA/m² ctn)",
                                    value = plinthePrixStr,
                                    isActive = showKeypad && activeField == FicheNumField.PLINTHE_PRIX,
                                    onSelect = { activeField = FicheNumField.PLINTHE_PRIX; isPristine = true; showKeypad = true; showAlphaKeypad = false },
                                    onClear = { plinthePrixStr = ""; isPristine = false },
                                    suffix = "DA",
                                    accentColor = Amber500,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "fiche_plinthe_prix_field"
                                )
                            }
                        }
                    }
                }

                if (isEligibleForAutoMotifs) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (autoCreateMotifs) Cyan950 else Slate950,
                        border = BorderStroke(1.2.dp, if (autoCreateMotifs) Cyan500 else Slate800)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Créer Motifs (Douche / Cuisine selon couleur)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (autoCreateMotifs) Cyan300 else Slate100,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Sans motif sur 30/60 uni, Douche seule pour Rose/Bleu, sans Mozaik auto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                            Switch(
                                checked = autoCreateMotifs,
                                onCheckedChange = { autoCreateMotifs = it },
                                modifier = Modifier.testTag("fiche_auto_motifs_switch")
                            )
                        }
                    }
                }

                if (isEligibleForAutoFrise) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (autoCreateFrise) Amber950 else Slate950,
                        border = BorderStroke(1.2.dp, if (autoCreateFrise) Amber500 else Slate800)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Créer Frise 10/60 assortie (FRIZA)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (autoCreateFrise) Amber300 else Slate100,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "Ajoute automatiquement la frise 10/60 vendue à la pièce",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                            Switch(
                                checked = autoCreateFrise,
                                onCheckedChange = { autoCreateFrise = it },
                                modifier = Modifier.testTag("fiche_auto_frise_switch")
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showAlphaKeypad && activeAlphaField != null, enter = expandVertically(), exit = shrinkVertically()) {
                    val curAlpha = when (activeAlphaField) {
                        FicheAlphaField.NAME -> name
                        FicheAlphaField.USINE -> usine
                        FicheAlphaField.DIMENSION -> dimension
                        FicheAlphaField.FINITION -> finition
                        null -> ""
                    }
                    NonImeAlphanumericKeypad(
                        onKeyPress = { key ->
                            val (next, nextPristine) = applyAlphanumericKeypadInput(
                                current = curAlpha,
                                key = key,
                                isPristine = isAlphaPristine,
                                uppercase = activeAlphaField != FicheAlphaField.FINITION
                            )
                            when (activeAlphaField) {
                                FicheAlphaField.NAME -> name = next
                                FicheAlphaField.USINE -> if (!(isPlintheForm && initial == null)) usine = next
                                FicheAlphaField.DIMENSION -> applyDimensionAutoSpecs(next)
                                FicheAlphaField.FINITION -> finition = next
                                null -> Unit
                            }
                            isAlphaPristine = nextPristine
                        },
                        onClear = {
                            when (activeAlphaField) {
                                FicheAlphaField.NAME -> name = ""
                                FicheAlphaField.USINE -> if (!(isPlintheForm && initial == null)) usine = ""
                                FicheAlphaField.DIMENSION -> dimension = ""
                                FicheAlphaField.FINITION -> finition = ""
                                null -> Unit
                            }
                            isAlphaPristine = false
                        },
                        onValidate = {
                            showAlphaKeypad = false
                            activeAlphaField = null
                        },
                        validateLabel = "OK"
                    )
                }

                AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                    NonImeNumericKeypad(
                        onKeyPress = { key ->
                            val cur = when (activeField) {
                                FicheNumField.M2_CTN -> m2CtnStr
                                FicheNumField.PCS_CTN -> pcsStr
                                FicheNumField.UNITS_PALETTE -> unitsPerPaletteStr
                                FicheNumField.PRIX -> prixStr
                                FicheNumField.PRIX_PIECE -> prixPieceStr
                                FicheNumField.PRIX_ACHAT -> prixAchatStr
                                FicheNumField.STOCK -> stockStr
                                FicheNumField.PLINTHE_PRIX -> plinthePrixStr
                            }
                            val (next, nextPristine) = applyKeypadInput(cur, key, activeField.decimal, isPristine)
                            when (activeField) {
                                FicheNumField.M2_CTN -> m2CtnStr = next
                                FicheNumField.PCS_CTN -> pcsStr = next
                                FicheNumField.UNITS_PALETTE -> unitsPerPaletteStr = next
                                FicheNumField.PRIX -> prixStr = next
                                FicheNumField.PRIX_PIECE -> prixPieceStr = next
                                FicheNumField.PRIX_ACHAT -> prixAchatStr = next
                                FicheNumField.STOCK -> stockStr = next
                                FicheNumField.PLINTHE_PRIX -> plinthePrixStr = next
                            }
                            isPristine = nextPristine
                        },
                        allowDecimal = activeField.decimal,
                        onValidate = { showKeypad = false },
                        validateLabel = "OK"
                    )
                    } // End of scrollable body Column

                    Spacer(modifier = Modifier.height(8.dp))

                    // 3. PINNED Footer Buttons (Always 100% visible)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val cleanDim = dimension.trim().ifBlank { "60×60" }
                                    val safePrixAchat = if (canViewPrixAchat) {
                                        (prixAchatStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                    } else {
                                        initial?.prixAchat ?: 0.0
                                    }
                                    val effectiveCategorie = when {
                                        isPlinthe8x60(cleanDim) || isPlinthe8x45(cleanDim) -> "plinthe"
                                        else -> initial?.categorie?.takeIf { it.isNotBlank() } ?: "sol"
                                    }
                                    val cleanUsine = if (effectiveCategorie == "plinthe" && (initial == null || usine.equals("BCRAM", ignoreCase = true))) {
                                        ""
                                    } else {
                                        usine.trim()
                                    }
                                    val plinthePrixVal = (plinthePrixStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                    onSave(
                                        TileProduct(
                                            id = initial?.id ?: "p_${UUID.randomUUID().toString().take(8)}",
                                            name = name.trim(),
                                            usine = cleanUsine,
                                            dimension = cleanDim,
                                            m2Carton = (m2CtnStr.toDoubleOrNull() ?: 1.44).coerceAtLeast(0.01),
                                            pcs = (pcsStr.toIntOrNull() ?: 4).coerceAtLeast(1),
                                            prix = (prixStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                            prixAchat = safePrixAchat,
                                            stock = (stockStr.toIntOrNull() ?: initial?.stock ?: 0).coerceAtLeast(0),
                                            color = colorHex,
                                            colorName = colorName.trim(),
                                            image = photoPath.trim(),
                                            finition = finition.trim().lowercase(),
                                            choix = initial?.choix ?: "",
                                            categorie = effectiveCategorie,
                                            description = initial?.description ?: listOf(name.trim(), cleanUsine).filter { it.isNotBlank() }.joinToString(" - "),
                                            pricingUnit = pricingUnit,
                                            prixPiece = (prixPieceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                            bain = "",
                                            calibre = "",
                                            prixGros = 0.0,
                                            unitsPerPalette = (unitsPerPaletteStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                                        ),
                                        isEligibleForAutoPlinthe && autoCreatePlinthe,
                                        plinthePrixVal,
                                        isEligibleForAutoMotifs && autoCreateMotifs,
                                        isEligibleForAutoFrise && autoCreateFrise
                                    )
                                }
                            },
                            enabled = name.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("fiche_save_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (initial == null) "Ajouter au Catalogue" else "Enregistrer Modèle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (initial != null && onDelete != null) {
                            OutlinedButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("fiche_delete_product_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, Rose500),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose300)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Rose400, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Supprimer cet article", color = Rose300, fontWeight = FontWeight.Black)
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
