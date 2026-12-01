// Casaceram POS
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Share
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.toDzWhatsAppDigits
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.ThermalTicketGenerator
import com.example.ui.components.openWhatsApp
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
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import com.example.util.ArchivedPdfInfo
import com.example.util.DailyArchivePdfManager
import com.example.util.DailyClosingReportEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun InvoicesScreen(
    invoices: List<Invoice>,
    canEdit: Boolean,
    canDelete: Boolean,
    onPreviewInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit,
    onCancelInvoice: ((String) -> Unit)? = null,
    onDeleteInvoice: (String) -> Unit,
    onConvertDevis: (String, String) -> Unit = { _, _ -> },
    onRecordReturn: (String, Map<String, Int>, String) -> Unit = { _, _, _ -> },
    onUpdateDelivery: (String, Map<String, Int>) -> Unit = { _, _ -> },
    storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    totalInvoiceCount: Int = invoices.size,
    sqlSearchResults: List<Invoice>? = null,
    onSearchSql: (String) -> Unit = {},
    onLoadMoreInvoices: () -> Unit = {},
    onRecordBackupDone: () -> Unit = {},
    onGenerateDailySoldesPdf: (((File?) -> Unit) -> Unit)? = null,
    onShowMessage: (String) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("Toutes") }
    var typeFilter by remember { mutableStateOf("Tous") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var selectedInvoiceId by remember { mutableStateOf<String?>(null) }
    var showArchivesDialog by remember { mutableStateOf(false) }

    var convertDevisTarget by remember { mutableStateOf<Invoice?>(null) }
    var returnTarget by remember { mutableStateOf<Invoice?>(null) }
    var deliveryTarget by remember { mutableStateOf<Invoice?>(null) }
    var confirmCancelTarget by remember { mutableStateOf<Invoice?>(null) }
    var confirmDeleteTarget by remember { mutableStateOf<Invoice?>(null) }

    val todayPrefix = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val yesterdayPrefix = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    val monthPrefix = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val weekCutoff = remember { System.currentTimeMillis() - 7L * 24 * 3600 * 1000 }

    val devisCount = remember(invoices) { invoices.count { it.isDevis } }
    val pendingDeliveryCount = remember(invoices) { invoices.count { it.hasPendingDelivery } }

    val context = LocalContext.current
    val searchSource = remember(invoices, search, sqlSearchResults) {
        if (search.isNotBlank() && sqlSearchResults != null) {
            (sqlSearchResults + invoices).distinctBy { it.id }
        } else {
            invoices
        }
    }
    val filtered = remember(searchSource, search, dateFilter, typeFilter) {
        val q = search.trim()
        val tokens = q.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        searchSource.filter { inv ->
            val matchQ = if (tokens.isEmpty()) true else {
                tokens.all { tok ->
                    inv.reference.lowercase().contains(tok) ||
                    inv.client.nom.lowercase().contains(tok) ||
                    inv.client.tel.contains(tok) ||
                    inv.destination.lowercase().contains(tok) ||
                    inv.vendeur.lowercase().contains(tok) ||
                    inv.articles.any { art ->
                        art.name.lowercase().contains(tok) ||
                        art.dimension.lowercase().contains(tok) ||
                        art.usine.lowercase().contains(tok) ||
                        art.colorName.lowercase().contains(tok) ||
                        art.choix.lowercase().contains(tok)
                    } ||
                    inv.lignesLibres.any { fl ->
                        fl.designation.lowercase().contains(tok)
                    }
                }
            }
            val matchDate = when (dateFilter) {
                "Aujourd'hui" -> inv.date.startsWith(todayPrefix)
                "Hier" -> inv.date.startsWith(yesterdayPrefix)
                "7 jours" -> parseIsoMillis(inv.date) >= weekCutoff
                "Ce mois" -> inv.date.startsWith(monthPrefix)
                else -> true
            }
            val matchType = when (typeFilter) {
                "Factures" -> inv.isRealSale
                "Devis" -> inv.isDevis
                else -> true
            }
            matchQ && matchDate && matchType
        }
    }
    val hasMoreInvoicesToLoad = search.isBlank() && invoices.size < totalInvoiceCount

    Column(modifier = Modifier.fillMaxSize().background(Slate950)) {
        Surface(color = Navy950) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Historique Factures & Devis", style = MaterialTheme.typography.titleLarge, color = OnDark, fontWeight = FontWeight.Black)
                        Text("Factures • Devis / Proforma", style = MaterialTheme.typography.labelSmall, color = BannerCyan, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(8.dp), color = Amber950, border = BorderStroke(1.dp, BannerGold)) {
                            Text(
                                text = if (totalInvoiceCount > invoices.size && search.isBlank()) "${filtered.size}/$totalInvoiceCount" else "${filtered.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Amber300,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val cacheFile = withContext(Dispatchers.IO) {
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                        val fileName = "CASACERAM_Factures_$stamp.json"
                                        val jsonArray = JSONArray()
                                        invoices.forEach { inv ->
                                            val obj = JSONObject().apply {
                                                put("id", inv.id)
                                                put("reference", inv.reference)
                                                put("date", inv.date)
                                                put("vendeur", inv.vendeur)
                                                put("clientNom", inv.client.nom)
                                                put("clientTel", inv.client.tel)
                                                put("destination", inv.destination)
                                                put("totalBrut", inv.totalBrut)
                                                put("remise", inv.remise)
                                                put("totalNet", inv.totalNet)
                                                put("montantPaye", inv.montantPaye)
                                                put("modePaiement", inv.modePaiement)
                                                put("isDevis", inv.isDevis)
                                                put("isAvoir", inv.isAvoir)
                                                val artsArr = JSONArray()
                                                inv.articles.forEach { art ->
                                                    artsArr.put(JSONObject().apply {
                                                        put("name", art.name)
                                                        put("dimension", art.dimension)
                                                        put("usine", art.usine)
                                                        put("cartons", art.cartons)
                                                        put("pieces", art.pieces)
                                                        put("m2Total", art.m2Total)
                                                        put("sousTotal", art.sousTotal)
                                                    })
                                                }
                                                put("articles", artsArr)
                                            }
                                            jsonArray.put(obj)
                                        }
                                        val f = File(context.cacheDir, fileName).apply {
                                            writeText(jsonArray.toString(2), Charsets.UTF_8)
                                        }
                                        DailyClosingReportEngine.saveFileToPublicDownloads(context, f, "application/json")
                                        f
                                    }
                                    onRecordBackupDone()
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "Sauvegarde Factures CASACERAM")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Sauvegarder / Partager Factures"))
                                }
                            },
                            modifier = Modifier.height(34.dp).testTag("invoices_backup_btn"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Sauvegarde", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = { showArchivesDialog = true },
                            modifier = Modifier.height(34.dp).testTag("invoices_archives_pdf_btn"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Archives PDF", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                ClearableOutlinedTextField(
                    value = search,
                    onValueChange = {
                        search = it
                        onSearchSql(it)
                    },
                    placeholder = { Text("Rechercher réf, client, tél ou carreau...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth().testTag("invoices_search_input")
                )

                // Type Filter Chips (Factures & Devis)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val typeOptions = listOf(
                        "Tous" to "Tous",
                        "Factures" to "Factures",
                        "Devis" to if (devisCount > 0) "Devis ($devisCount)" else "Devis"
                    )
                    typeOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = { typeFilter = key },
                            modifier = Modifier.testTag("invoices_type_filter_$key"),
                            label = { Text(label, fontWeight = FontWeight.Black) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (key == "Devis") Cyan500 else Emerald500,
                                selectedLabelColor = OnGold,
                                containerColor = Navy900,
                                labelColor = OnDark
                            )
                        )
                    }
                }

                // Date Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Toutes", "Aujourd'hui", "Hier", "7 jours", "Ce mois").forEach { d ->
                        FilterChip(
                            selected = dateFilter == d,
                            onClick = { dateFilter = d },
                            label = { Text(d, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = OnGold,
                                containerColor = Navy900,
                                labelColor = OnDark
                            )
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = Amber500, thickness = 2.dp)

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = Slate400, modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Aucun document trouvé", color = Slate100, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Les ventes, devis et avoirs apparaîtront ici.", color = Slate400, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isDesktopMasterDetail = maxWidth >= 900.dp
                if (isDesktopMasterDetail) {
                    val selectedInv = filtered.find { it.id == selectedInvoiceId } ?: filtered.firstOrNull()
                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Pane: Scrollable selectable invoice list
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .testTag("invoices_desktop_list_pane")
                        ) {
                            items(filtered, key = { it.id }) { inv ->
                                InvoiceDesktopListRow(
                                    inv = inv,
                                    selected = selectedInv?.id == inv.id,
                                    onClick = { selectedInvoiceId = inv.id }
                                )
                            }
                            if (hasMoreInvoicesToLoad) {
                                item(key = "load_more_desktop") {
                                    OutlinedButton(
                                        onClick = onLoadMoreInvoices,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("invoices_load_more_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.3.dp, Amber500)
                                    ) {
                                        Text(
                                            text = "Charger +100 anciennes (${totalInvoiceCount - invoices.size} restantes)",
                                            color = Amber300,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = Slate800,
                            modifier = Modifier.width(1.dp).fillMaxHeight()
                        ) {}

                        // Right Pane: Persistent Invoice Detail & Action Workbench
                        Box(
                            modifier = Modifier
                                .weight(0.56f)
                                .fillMaxHeight()
                                .background(Slate950)
                                .testTag("invoices_desktop_detail_pane")
                        ) {
                            if (selectedInv != null) {
                                InvoiceDesktopDetailPane(
                                    inv = selectedInv,
                                    canEdit = canEdit,
                                    canDelete = canDelete,
                                    onPreviewInvoice = { onPreviewInvoice(selectedInv) },
                                    onEditInvoice = { onEditInvoice(selectedInv) },
                                    onCancelInvoice = if (onCancelInvoice != null && !selectedInv.isCancelled && !selectedInv.isAvoir) {
                                        { confirmCancelTarget = selectedInv }
                                    } else null,
                                    onDeleteInvoice = { confirmDeleteTarget = selectedInv },
                                    onConvertDevis = { convertDevisTarget = selectedInv }
                                )
                            }
                        }
                    }
                } else {
                    val gridColumns = if (maxWidth >= 600.dp) 3 else 2
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize().testTag("invoices_grid")
                    ) {
                        gridItems(filtered, key = { it.id }) { inv ->
                            val isCredit = inv.resteAPayer > 0.01 && !inv.isDevis && !inv.isAvoir && !inv.isCancelled
                            val tileBorderColor = when {
                                inv.isCancelled -> Slate700
                                inv.isDevis -> Cyan500.copy(alpha = 0.7f)
                                inv.isAvoir -> Rose500.copy(alpha = 0.7f)
                                isCredit -> Rose500.copy(alpha = 0.75f)
                                else -> Emerald500.copy(alpha = 0.55f)
                            }
                            val statusBg = when {
                                inv.isCancelled -> Slate850
                                inv.isDevis -> Cyan950
                                inv.isAvoir -> Rose950
                                inv.resteAPayer <= 0.01 -> Emerald950
                                inv.statut == "Partiel" -> Amber950
                                else -> Rose950
                            }
                            val statusFg = when {
                                inv.isCancelled -> Rose300
                                inv.isDevis -> Cyan300
                                inv.isAvoir -> Rose300
                                inv.resteAPayer <= 0.01 -> Emerald300
                                inv.statut == "Partiel" -> Amber300
                                else -> Rose400
                            }
                            val statusText = when {
                                inv.isCancelled -> "ANNULÉE"
                                inv.isDevis -> "DEVIS"
                                inv.isAvoir -> "AVOIR"
                                inv.resteAPayer <= 0.01 -> inv.statut
                                else -> inv.statut
                            }
                            Surface(
                                onClick = { expandedId = inv.id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invoice_card_${inv.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = Slate900,
                                border = BorderStroke(1.3.dp, tileBorderColor),
                                shadowElevation = 2.dp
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
                                        Text(
                                            text = "#${inv.reference}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BannerGold,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = statusBg,
                                            border = BorderStroke(0.9.dp, statusFg.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                text = statusText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = statusFg,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = inv.client.nom.ifBlank { "Client Comptoir" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Slate100,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    val artCount = inv.articles.size + inv.lignesLibres.size
                                    Text(
                                        text = "${inv.date.take(10)} • $artCount art.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Text(
                                            text = if (inv.isAvoir) "-${formatDa(inv.totalNet)}" else formatDa(inv.totalNet),
                                            style = PosNumericTextStyle.copy(fontSize = 14.5.sp),
                                            color = if (inv.isAvoir) Rose400 else if (inv.isDevis) Cyan400 else Emerald400,
                                            maxLines = 1
                                        )
                                        if (isCredit) {
                                            Text(
                                                text = "R: ${formatDa(inv.resteAPayer)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = Rose400,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Button(
                                            onClick = { onPreviewInvoice(inv) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .testTag("invoice_preview_btn_${inv.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = "Aperçu facture", modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Voir", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val pdf = withContext(Dispatchers.IO) {
                                                        DailyArchivePdfManager.archiveInvoicePdf(context, inv, storeInfo)
                                                    }
                                                    if (pdf != null) {
                                                        onShowMessage("PDF #${inv.reference} enregistré dans Téléchargements/CASACERAM")
                                                        DailyArchivePdfManager.openOrSharePdf(context, pdf)
                                                    } else {
                                                        onShowMessage("Erreur génération PDF #${inv.reference}")
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("invoice_pdf_dl_btn_${inv.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                            contentPadding = PaddingValues(horizontal = 7.dp)
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Télécharger PDF facture", modifier = Modifier.size(14.dp))
                                        }
                                        if (canEdit && !inv.isAvoir) {
                                            Button(
                                                onClick = { onEditInvoice(inv) },
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .testTag("invoice_edit_btn_${inv.id}"),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                                                contentPadding = PaddingValues(horizontal = 7.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Modifier facture", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (hasMoreInvoicesToLoad) {
                            item(key = "load_more_compact", span = { GridItemSpan(gridColumns) }) {
                                OutlinedButton(
                                    onClick = onLoadMoreInvoices,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("invoices_load_more_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.3.dp, Amber500)
                                ) {
                                    Text(
                                        text = "Charger +100 anciennes factures (${totalInvoiceCount - invoices.size} restantes)",
                                        color = Amber300,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    val tappedInv = remember(expandedId, filtered, invoices) {
                        expandedId?.let { id -> filtered.firstOrNull { it.id == id } ?: invoices.firstOrNull { it.id == id } }
                    }
                    if (tappedInv != null) {
                        BackHandler { expandedId = null }
                        Dialog(
                            onDismissRequest = { expandedId = null },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 540.dp)
                                    .padding(12.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = Slate900,
                                border = BorderStroke(1.5.dp, Slate700)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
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
                                                Text(
                                                    text = "#${tappedInv.reference} • ${tappedInv.client.nom}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = OnDark,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Text(
                                                    text = "${tappedInv.date.take(10)} • ${tappedInv.statut} • ${tappedInv.modePaiement}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Slate400
                                                )
                                            }
                                            Button(
                                                onClick = { expandedId = null },
                                                modifier = Modifier.height(40.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                                        }
                                    }

                                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text("Total Net", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                                Text(formatDa(tappedInv.totalNet), style = PosNumericTextStyle.copy(fontSize = 16.sp), color = OnDark)
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("Payé", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                                Text(formatDa(tappedInv.montantPaye), style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Emerald400)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Reste", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                                Text(
                                                    formatDa(tappedInv.resteAPayer),
                                                    style = PosNumericTextStyle.copy(fontSize = 15.sp),
                                                    color = if (tappedInv.resteAPayer > 0.01) Rose400 else Emerald400
                                                )
                                            }
                                        }
                                    }

                                    tappedInv.articles.forEach { a ->
                                        val is120 = com.example.data.model.isTile120x60(a.dimension)
                                        val unitShort = if (com.example.data.model.isSoldByBag(a.name)) "sac" else "pc"
                                        val qtyLabel = when {
                                            is120 || (a.isSoldByPiece && a.cartons == 0) -> "${a.pieces.coerceAtLeast(a.cartons)} $unitShort"
                                            a.isSoldByPiece -> "${a.cartons} ctn +${a.pieces}p"
                                            else -> "${a.cartons} ctn • ${formatM2(a.m2Total)} m²"
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "${a.name} ($qtyLabel)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Slate100,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(formatDa(a.sousTotal), style = PosNumericTextStyle.copy(fontSize = 13.sp), color = Cyan400)
                                        }
                                    }
                                    tappedInv.lignesLibres.forEach { l ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = "${l.designation} (${formatM2(l.quantite)} ${l.unite})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Slate100,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(formatDa(l.sousTotal), style = PosNumericTextStyle.copy(fontSize = 13.sp), color = Amber400)
                                        }
                                    }
                                    if (tappedInv.deductionRetour > 0.01) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Déduction Retour", style = MaterialTheme.typography.bodySmall, color = Rose300, fontWeight = FontWeight.Bold)
                                            Text("-${formatDa(tappedInv.deductionRetour)}", style = PosNumericTextStyle.copy(fontSize = 13.sp), color = Rose400)
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val target = tappedInv
                                                expandedId = null
                                                onPreviewInvoice(target)
                                            },
                                            modifier = Modifier.weight(1.3f).height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Photo / PDF / WA", fontWeight = FontWeight.Black)
                                        }
                                        if (canEdit && !tappedInv.isAvoir) {
                                            Button(
                                                onClick = {
                                                    val target = tappedInv
                                                    expandedId = null
                                                    onEditInvoice(target)
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Modifier", fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }

                                    if (tappedInv.isDevis) {
                                        Button(
                                            onClick = {
                                                val target = tappedInv
                                                expandedId = null
                                                convertDevisTarget = target
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("invoice_convert_devis_btn_${tappedInv.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Convertir en Facture (Valider Vente)", fontWeight = FontWeight.Black)
                                        }
                                    }

                                    if (canDelete || (canEdit && onCancelInvoice != null)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (onCancelInvoice != null && !tappedInv.isCancelled && !tappedInv.isAvoir) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val target = tappedInv
                                                        expandedId = null
                                                        confirmCancelTarget = target
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .testTag("invoice_cancel_btn_${tappedInv.id}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.3.dp, Amber500),
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Icon(Icons.Default.Block, contentDescription = null, tint = Amber300, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Annuler", color = Amber300, fontWeight = FontWeight.Black, maxLines = 1)
                                                }
                                            }
                                            if (canDelete) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val target = tappedInv
                                                        expandedId = null
                                                        confirmDeleteTarget = target
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .testTag("invoice_delete_btn_${tappedInv.id}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.3.dp, Rose500),
                                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Rose400, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Supprimer", color = Rose400, fontWeight = FontWeight.Black, maxLines = 1)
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
    }

    // 1. Convert Devis to Facture Confirmation Dialog
    convertDevisTarget?.let { devis ->
        Dialog(onDismissRequest = { convertDevisTarget = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Emerald500)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Convertir Devis #${devis.reference}", style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black)
                    Text(
                        text = "Client : ${devis.client.nom} • Total : ${formatDa(devis.totalNet)}. La facture sera enregistrée en caisse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onConvertDevis(devis.id, "Espèces")
                                convertDevisTarget = null
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("convert_devis_cash_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                        ) {
                            Text("Espèces", fontWeight = FontWeight.Black)
                        }
                        Button(
                            onClick = {
                                onConvertDevis(devis.id, "Crédit")
                                convertDevisTarget = null
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("convert_devis_credit_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                        ) {
                            Text("À Crédit", fontWeight = FontWeight.Black)
                        }
                    }
                    OutlinedButton(
                        onClick = { convertDevisTarget = null },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Annuler", color = Slate200, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 2. Partial Depot Delivery Dialog ("Enlèvement Dépôt")
    deliveryTarget?.let { inv ->
        DepotDeliveryModalDialog(
            invoice = inv,
            storeInfo = storeInfo,
            onDismiss = { deliveryTarget = null },
            onSave = { deliveredMap ->
                onUpdateDelivery(inv.id, deliveredMap)
                deliveryTarget = null
            }
        )
    }

    // 3. Merchandise Return / Avoir Dialog ("Retour / Avoir")
    returnTarget?.let { inv ->
        InvoiceReturnModalDialog(
            invoice = inv,
            onDismiss = { returnTarget = null },
            onConfirmReturn = { returnMap, refundMode ->
                onRecordReturn(inv.id, returnMap, refundMode)
                returnTarget = null
            }
        )
    }

    // 4. Daily PDF Archives Dialog (État des Soldes, Factures, Versements)
    if (showArchivesDialog) {
        var refreshKey by remember { mutableStateOf(0) }
        val archivedPdfs = remember(refreshKey) { DailyArchivePdfManager.listArchivedPdfs(context) }
        Dialog(
            onDismissRequest = { showArchivesDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(14.dp)
                    .testTag("daily_archives_pdf_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Amber500)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Archives PDF Quotidiennes", style = MaterialTheme.typography.titleMedium, color = BannerGold, fontWeight = FontWeight.Black)
                            Text("Factures • Versements • État des Soldes (visibles aussi sur PC)", style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        IconButton(onClick = { showArchivesDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate400)
                        }
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val targetDay = if (dateFilter == "Hier") yesterdayPrefix else todayPrefix
                                val file = withContext(Dispatchers.IO) {
                                    DailyArchivePdfManager.generateAllInvoicesForDayPdf(
                                        context = context,
                                        day = targetDay,
                                        invoices = invoices,
                                        storeInfo = storeInfo
                                    )
                                }
                                refreshKey++
                                if (file != null) {
                                    onShowMessage("Factures du $targetDay enregistrées en PDF dans Téléchargements/CASACERAM")
                                    DailyArchivePdfManager.openOrSharePdf(context, file)
                                } else {
                                    onShowMessage("Erreur génération PDF des factures du jour")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("download_all_day_invoices_pdf_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Télécharger Toutes les Factures du Jour (PDF)", fontWeight = FontWeight.Black)
                    }

                    if (onGenerateDailySoldesPdf != null) {
                        Button(
                            onClick = {
                                onGenerateDailySoldesPdf { file ->
                                    refreshKey++
                                    if (file != null) {
                                        DailyArchivePdfManager.openOrSharePdf(context, file)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("generate_etat_soldes_pdf_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Générer & Ouvrir État des Soldes du jour (PDF)", fontWeight = FontWeight.Black)
                        }
                    }

                    if (archivedPdfs.isEmpty()) {
                        Text(
                            text = "Aucun PDF archivé pour le moment. Les factures et versements sont archivés automatiquement chaque jour.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(340.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(archivedPdfs, key = { it.relativePath }) { pdf ->
                                val badgeColor = when (pdf.category) {
                                    "etat_soldes" -> Emerald400
                                    "versement" -> Cyan400
                                    else -> Amber300
                                }
                                val badgeLabel = when (pdf.category) {
                                    "etat_soldes" -> "ÉTAT SOLDES"
                                    "versement" -> "VERSEMENT"
                                    else -> "FACTURE"
                                }
                                Surface(
                                    onClick = {
                                        DailyArchivePdfManager.resolveArchiveFile(context, pdf.relativePath)?.let { f ->
                                            DailyArchivePdfManager.openOrSharePdf(context, f)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Slate950,
                                    border = BorderStroke(1.dp, Slate800),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pdf.fileName, style = MaterialTheme.typography.labelLarge, color = Slate100, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${pdf.dayFolder} • $badgeLabel • ${(pdf.sizeBytes / 1024).coerceAtLeast(1)} Ko", style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                        }
                                        Icon(Icons.Default.Share, contentDescription = "Ouvrir / Partager PDF", tint = Cyan400, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 5. Confirm Cancel Invoice Dialog
    confirmCancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmCancelTarget = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Annuler la facture #${target.reference} ?", fontWeight = FontWeight.Black, color = Amber300) },
            text = {
                Text("La facture sera marquée « ANNULÉE » (gardée dans l'historique). Le stock, la caisse et le solde client seront automatiquement restitués.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelInvoice?.invoke(target.id)
                        confirmCancelTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                    modifier = Modifier.testTag("confirm_cancel_invoice_btn")
                ) { Text("Confirmer Annulation", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancelTarget = null }) {
                    Text("Retour", color = Slate400)
                }
            }
        )
    }

    // 6. Confirm Delete Invoice Dialog
    confirmDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Supprimer la facture #${target.reference} ?", fontWeight = FontWeight.Black, color = Rose400) },
            text = {
                Text(
                    if (target.isCancelled) {
                        "Cette facture déjà annulée sera supprimée définitivement de l'historique."
                    } else {
                        "La facture sera supprimée définitivement. Le stock, la caisse et le solde client seront automatiquement restitués."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInvoice(target.id)
                        confirmDeleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                    modifier = Modifier.testTag("confirm_delete_invoice_btn")
                ) { Text("Supprimer Définitivement", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) {
                    Text("Annuler", color = Slate400)
                }
            }
        )
    }
}

@Composable
private fun InvoiceDesktopListRow(
    inv: Invoice,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interactionSource)
            .testTag("invoice_card_${inv.id}"),
        shape = RoundedCornerShape(14.dp),
        color = when {
            selected -> Navy900
            isHovered -> Slate850
            else -> Slate900
        },
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = when {
                selected -> BannerGold
                isHovered -> BannerGold.copy(alpha = 0.5f)
                else -> Slate800
            }
        ),
        shadowElevation = if (selected) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${inv.reference} • ${inv.client.nom}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) Amber300 else Slate100,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (inv.isAvoir) "-${formatDa(inv.totalNet)}" else formatDa(inv.totalNet),
                    style = PosNumericTextStyle.copy(fontSize = 15.sp),
                    color = if (inv.isAvoir) Rose400 else if (inv.isDevis) Cyan400 else Emerald400
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${inv.date.take(10)} • ${inv.vendeur} • ${inv.articles.size + inv.lignesLibres.size} lig.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        inv.isCancelled -> Slate850
                        inv.isDevis -> Cyan950
                        inv.isAvoir -> Rose950
                        inv.resteAPayer <= 0.01 -> Emerald950
                        else -> Rose950
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            inv.isCancelled -> Rose400
                            inv.isDevis -> Cyan400
                            inv.isAvoir -> Rose400
                            inv.resteAPayer <= 0.01 -> Emerald300
                            else -> Rose400
                        }
                    )
                ) {
                    Text(
                        text = when {
                            inv.isCancelled -> "ANNULÉE"
                            inv.isDevis -> "DEVIS"
                            inv.isAvoir -> "AVOIR"
                            inv.resteAPayer <= 0.01 -> inv.statut
                            else -> "Reste ${formatDa(inv.resteAPayer)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            inv.isCancelled -> Rose300
                            inv.isDevis -> Cyan300
                            inv.isAvoir -> Rose300
                            inv.resteAPayer <= 0.01 -> Emerald300
                            else -> Rose400
                        },
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InvoiceDesktopDetailPane(
    inv: Invoice,
    canEdit: Boolean,
    canDelete: Boolean,
    onPreviewInvoice: () -> Unit,
    onEditInvoice: () -> Unit,
    onCancelInvoice: (() -> Unit)? = null,
    onDeleteInvoice: () -> Unit,
    onConvertDevis: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Status Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Navy950,
            border = BorderStroke(1.2.dp, BannerGold.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "#${inv.reference}",
                            style = MaterialTheme.typography.titleLarge,
                            color = BannerGold,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = inv.client.nom + (if (inv.client.tel.isNotBlank()) " • ${inv.client.tel}" else ""),
                            style = MaterialTheme.typography.titleMedium,
                            color = OnDark,
                            fontWeight = FontWeight.Bold
                        )
                        val meta = buildList {
                            add(inv.date.take(16).replace("T", " "))
                            add(inv.magasin)
                            add("Vendeur: ${inv.vendeur}")
                            if (inv.destination.isNotBlank()) add("Dest: ${inv.destination}")
                        }.joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = Slate400)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (inv.isAvoir) "-${formatDa(inv.totalNet)}" else formatDa(inv.totalNet),
                            style = PosNumericTextStyle.copy(fontSize = 22.sp),
                            color = if (inv.isAvoir) Rose400 else if (inv.isDevis) Cyan400 else Emerald400
                        )
                        Text(
                            text = "${inv.modePaiement} • ${inv.statut}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BannerCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Quick Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPreviewInvoice,
                        modifier = Modifier.weight(1.4f).height(46.dp).testTag("invoice_preview_btn_${inv.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo / PDF / Ticket / WA", fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (canEdit && !inv.isAvoir) {
                        Button(
                            onClick = onEditInvoice,
                            modifier = Modifier.height(46.dp).testTag("invoice_edit_btn_${inv.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifier facture", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Modifier", fontWeight = FontWeight.Black)
                        }
                    }
                    if (onCancelInvoice != null) {
                        OutlinedButton(
                            onClick = onCancelInvoice,
                            modifier = Modifier.height(46.dp).testTag("invoice_cancel_btn_${inv.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, Amber500),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Block, contentDescription = "Annuler facture", tint = Amber300, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Annuler", color = Amber300, fontWeight = FontWeight.Black)
                        }
                    }
                    if (canDelete) {
                        OutlinedButton(
                            onClick = onDeleteInvoice,
                            modifier = Modifier.height(46.dp).testTag("invoice_delete_btn_${inv.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, Rose500),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Supprimer facture", tint = Rose400, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Supprimer", color = Rose400, fontWeight = FontWeight.Black)
                        }
                    }
                }

                if (inv.isDevis) {
                    Button(
                        onClick = onConvertDevis,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("invoice_convert_devis_btn_${inv.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Convertir en Facture (Valider Vente)", fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        // Itemized Lines Table
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate900,
            border = BorderStroke(1.dp, Slate800)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Détail des Articles (${inv.articles.size + inv.lignesLibres.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Amber300,
                    fontWeight = FontWeight.Black
                )
                HorizontalDivider(color = Slate800)
                inv.articles.forEach { a ->
                    val unitShort = if (com.example.data.model.isSoldByBag(a.name)) "sac" else "pcs"
                    val qtyLabel = if (a.isSoldByPiece && a.cartons == 0) "${a.pieces} $unitShort"
                    else if (a.isSoldByPiece) "${a.cartons} ctn + ${a.pieces} $unitShort"
                    else "${a.cartons} ctn • ${formatM2(a.m2Total)} m²"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.name, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${a.dimension} • ${a.usine.ifBlank { "Standard" }} • $qtyLabel • PU ${formatDa(a.prixUnitaire)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(formatDa(a.sousTotal), style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Cyan400)
                    }
                    HorizontalDivider(color = Slate850)
                }
                inv.lignesLibres.forEach { l ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(l.designation, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Article libre • ${formatM2(l.quantite)} ${l.unite} × ${formatDa(l.prixUnitaire)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(formatDa(l.sousTotal), style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Amber400)
                    }
                    HorizontalDivider(color = Slate850)
                }
            }
        }

        // Financial Summary Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate900,
            border = BorderStroke(1.dp, Slate800)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Brut", style = MaterialTheme.typography.bodyMedium, color = Slate400)
                    Text(formatDa(inv.totalBrut), style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Slate100)
                }
                if (inv.remise > 0.01) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Remise Commerciale", style = MaterialTheme.typography.bodyMedium, color = Amber300)
                        Text("-${formatDa(inv.remise)}", style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Amber400)
                    }
                }
                if (inv.deductionRetour > 0.01) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Déduction Retour Client", style = MaterialTheme.typography.bodyMedium, color = Rose300, fontWeight = FontWeight.Bold)
                        Text("-${formatDa(inv.deductionRetour)}", style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Rose400)
                    }
                }
                HorizontalDivider(color = Slate800)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL NET À PAYER", style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black)
                    Text(formatDa(inv.totalNet), style = PosNumericTextStyle.copy(fontSize = 18.sp), color = Emerald400)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Montant Versé", style = MaterialTheme.typography.bodyMedium, color = Emerald300)
                    Text(formatDa(inv.montantPaye), style = PosNumericTextStyle.copy(fontSize = 15.sp), color = Emerald300)
                }
                if (inv.resteAPayer > 0.01) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Reste à Payer (Crédit)", style = MaterialTheme.typography.bodyMedium, color = Rose300, fontWeight = FontWeight.Black)
                        Text(formatDa(inv.resteAPayer), style = PosNumericTextStyle.copy(fontSize = 16.sp), color = Rose400)
                    }
                }
            }
        }
    }
}

@Composable
private fun DepotDeliveryModalDialog(
    invoice: Invoice,
    storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    onDismiss: () -> Unit,
    onSave: (Map<String, Int>) -> Unit
) {
    val context = LocalContext.current
    val initialDeliveredMap = remember(invoice.id) {
        invoice.articles.filter { it.cartons > 0 }.associate { it.id to it.effectiveDeliveredCartons }
    }
    val deliveredMap = remember(invoice.id) {
        mutableStateMapOf<String, Int>().apply {
            putAll(initialDeliveredMap)
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(16.dp)
                .testTag("depot_delivery_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Amber500)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enlèvement Dépôt #${invoice.reference}", style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black)
                        Text("Client : ${invoice.client.nom}", style = MaterialTheme.typography.labelSmall, color = Amber300)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate200)
                    }
                }

                invoice.articles.filter { it.cartons > 0 }.forEach { item ->
                    val current = deliveredMap[item.id] ?: item.effectiveDeliveredCartons
                    val maxCrt = (item.cartons - item.returnedCartons).coerceAtLeast(0)
                    val remaining = (maxCrt - current).coerceAtLeast(0)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, if (remaining > 0) Amber500.copy(alpha = 0.6f) else Emerald500.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Livré $current / $maxCrt crt • Reste : $remaining crt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remaining > 0) Amber300 else Emerald300,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { deliveredMap[item.id] = (current - 1).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("delivery_minus_${item.id}")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Moins", tint = Rose300)
                                }
                                Text("$current", style = PosNumericTextStyle.copy(fontSize = 16.sp), color = Amber300)
                                IconButton(
                                    onClick = { deliveredMap[item.id] = (current + 1).coerceAtMost(maxCrt) },
                                    modifier = Modifier.testTag("delivery_plus_${item.id}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Plus", tint = Emerald300)
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            invoice.articles.filter { it.cartons > 0 }.forEach { item ->
                                deliveredMap[item.id] = (item.cartons - item.returnedCartons).coerceAtLeast(0)
                            }
                        },
                        modifier = Modifier.weight(1f).height(46.dp).testTag("delivery_mark_all_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Cyan400)
                    ) {
                        Text("Tout Livrer", color = Cyan300, fontWeight = FontWeight.Black)
                    }
                    Button(
                        onClick = { onSave(deliveredMap.toMap()) },
                        modifier = Modifier.weight(1.2f).height(46.dp).testTag("delivery_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Black)
                    }
                }

                // 1-Tap Bon de Sortie Dépôt (Sans Prix) Print & WhatsApp
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val totalMap = deliveredMap.toMap()
                            val deltaMap = totalMap.mapValues { (id, v) -> (v - (initialDeliveredMap[id] ?: 0)).coerceAtLeast(0) }
                            val slipPdf = ThermalTicketGenerator.generateDepotDeliverySlipPdf(
                                context = context,
                                invoice = invoice,
                                storeInfo = storeInfo,
                                deliveredNowMap = deltaMap,
                                totalDeliveredMap = totalMap
                            )
                            onSave(totalMap)
                            ThermalTicketGenerator.printPdfFile(context, slipPdf, "Bon_Enlevement_${invoice.reference}")
                        },
                        modifier = Modifier.weight(1.25f).height(44.dp).testTag("delivery_bon_sortie_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Amber500)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = Amber300, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bon Sortie (Sans Prix)", color = Amber300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val totalMap = deliveredMap.toMap()
                            val deltaMap = totalMap.mapValues { (id, v) -> (v - (initialDeliveredMap[id] ?: 0)).coerceAtLeast(0) }
                            val msg = ThermalTicketGenerator.buildDepotDeliveryWhatsAppText(
                                invoice = invoice,
                                storeInfo = storeInfo,
                                deliveredNowMap = deltaMap,
                                totalDeliveredMap = totalMap
                            )
                            onSave(totalMap)
                            openWhatsApp(context, toDzWhatsAppDigits(invoice.client.tel.ifBlank { storeInfo.tel }), msg)
                        },
                        modifier = Modifier.weight(0.95f).height(44.dp).testTag("delivery_wa_depot_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Emerald500)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Emerald300, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WA Dépôt", color = Emerald300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceReturnModalDialog(
    invoice: Invoice,
    onDismiss: () -> Unit,
    onConfirmReturn: (Map<String, Int>, String) -> Unit
) {
    val returnMap = remember(invoice.id) {
        mutableStateMapOf<String, Int>().apply {
            invoice.articles.filter { it.returnableCartons > 0 }.forEach { item ->
                put(item.id, 0)
            }
        }
    }
    var refundMode by remember {
        mutableStateOf(if (invoice.client.id != null && invoice.resteAPayer > 0.01) "Crédit" else "Espèces")
    }
    val totalRefund = invoice.articles.sumOf { item ->
        val ret = (returnMap[item.id] ?: 0).coerceIn(0, item.returnableCartons)
        if (ret > 0) ret * item.m2Carton * item.prixUnitaire else 0.0
    }
    val hasAnyReturn = returnMap.values.any { it > 0 }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(16.dp)
                .testTag("invoice_return_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Rose400)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Retour Marchandise / Avoir", style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black)
                        Text("Facture #${invoice.reference} • ${invoice.client.nom}", style = MaterialTheme.typography.labelSmall, color = Rose300)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Slate200)
                    }
                }

                invoice.articles.filter { it.returnableCartons > 0 }.forEach { item ->
                    val current = returnMap[item.id] ?: 0
                    val maxRet = item.returnableCartons
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, if (current > 0) Rose400 else Slate800)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Max retournable : $maxRet crt (${formatM2(item.m2Carton)} m²/c)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { returnMap[item.id] = (current - 1).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("return_minus_${item.id}")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Moins retour", tint = Slate200)
                                }
                                Text("$current", style = PosNumericTextStyle.copy(fontSize = 16.sp), color = if (current > 0) Rose300 else Slate400)
                                IconButton(
                                    onClick = { returnMap[item.id] = (current + 1).coerceAtMost(maxRet) },
                                    modifier = Modifier.testTag("return_plus_${item.id}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Plus retour", tint = Rose300)
                                }
                            }
                        }
                    }
                }

                Text("Mode de remboursement :", style = MaterialTheme.typography.labelMedium, color = Slate200, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Espèces" to "Sortie Caisse", "Crédit" to "Déduire Crédit").forEach { (mode, label) ->
                        val selected = refundMode == mode
                        Button(
                            onClick = { refundMode = mode },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("return_mode_$mode"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) Rose500 else Slate850,
                                contentColor = if (selected) OnDark else Slate200
                            )
                        ) {
                            Text(label, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Montant Avoir (Remis en stock) :", style = MaterialTheme.typography.labelMedium, color = Slate200)
                        Text(formatDa(totalRefund), style = PosNumericTextStyle.copy(fontSize = 18.sp), color = Rose300)
                    }
                }

                Button(
                    onClick = { onConfirmReturn(returnMap.toMap(), refundMode) },
                    enabled = hasAnyReturn,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("return_confirm_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                ) {
                    Text("Valider le Retour & Créer Avoir", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

fun parseIsoMillis(iso: String): Long {
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(iso.take(19))?.time ?: 0L
    }.getOrDefault(0L)
}
