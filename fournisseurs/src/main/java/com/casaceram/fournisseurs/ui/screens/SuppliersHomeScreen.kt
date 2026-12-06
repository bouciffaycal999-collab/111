package com.casaceram.fournisseurs.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.fournisseurs.data.PrivateAppSettings
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierFilter
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.SupplierOperationReceipt
import com.casaceram.fournisseurs.data.SupplierSort
import com.casaceram.fournisseurs.data.formatDa
import com.casaceram.fournisseurs.data.formatSignedBalance
import com.casaceram.fournisseurs.ui.components.ClearableTextField
import com.casaceram.fournisseurs.ui.components.SupplierEditorDialog
import com.casaceram.fournisseurs.ui.components.SupplierHistoryDialog
import com.casaceram.fournisseurs.ui.components.SupplierMoveDialog
import com.casaceram.fournisseurs.ui.components.SupplierReceiptDialog
import com.casaceram.fournisseurs.ui.theme.Amber300
import com.casaceram.fournisseurs.ui.theme.Amber500
import com.casaceram.fournisseurs.ui.theme.Amber950
import com.casaceram.fournisseurs.ui.theme.BannerGold
import com.casaceram.fournisseurs.ui.theme.CanvasGradient
import com.casaceram.fournisseurs.ui.theme.Cyan300
import com.casaceram.fournisseurs.ui.theme.Cyan400
import com.casaceram.fournisseurs.ui.theme.Cyan500
import com.casaceram.fournisseurs.ui.theme.Emerald300
import com.casaceram.fournisseurs.ui.theme.Emerald400
import com.casaceram.fournisseurs.ui.theme.Emerald500
import com.casaceram.fournisseurs.ui.theme.Emerald950
import com.casaceram.fournisseurs.ui.theme.Navy900
import com.casaceram.fournisseurs.ui.theme.Navy950
import com.casaceram.fournisseurs.ui.theme.NumericTextStyle
import com.casaceram.fournisseurs.ui.theme.OnDark
import com.casaceram.fournisseurs.ui.theme.OnGold
import com.casaceram.fournisseurs.ui.theme.Purple300
import com.casaceram.fournisseurs.ui.theme.Purple950
import com.casaceram.fournisseurs.ui.theme.Rose400
import com.casaceram.fournisseurs.ui.theme.Rose500
import com.casaceram.fournisseurs.ui.theme.Rose950
import com.casaceram.fournisseurs.ui.theme.Slate100
import com.casaceram.fournisseurs.ui.theme.Slate200
import com.casaceram.fournisseurs.ui.theme.Slate400
import com.casaceram.fournisseurs.ui.theme.Slate700
import com.casaceram.fournisseurs.ui.theme.Slate800
import com.casaceram.fournisseurs.ui.theme.Slate850
import com.casaceram.fournisseurs.ui.theme.Slate900
import com.casaceram.fournisseurs.util.SupplierDocuments
import java.io.File
import kotlin.math.abs

@Composable
fun SuppliersHomeScreen(
    suppliers: List<Supplier>,
    movements: List<SupplierMovement>,
    settings: PrivateAppSettings,
    lastReceipt: SupplierOperationReceipt?,
    onSaveSupplier: (Supplier) -> Unit,
    onDeleteSupplier: (String) -> Unit,
    onRecordVersement: (String, Double, String, String?) -> Unit,
    onRecordChargement: (String, Double, String, String?, Double, Uri?) -> Unit,
    onDeleteMovement: (String) -> Unit,
    onDismissReceipt: () -> Unit,
    onDownloadPdf: (String?) -> Unit,
    onShareExistingMovementPng: (Supplier, SupplierMovement, Double, String?) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SupplierFilter.ALL) }
    var sort by remember { mutableStateOf(SupplierSort.DEBT_DESC) }
    var versementTarget by remember { mutableStateOf<Supplier?>(null) }
    var chargementTarget by remember { mutableStateOf<Supplier?>(null) }
    var historyTargetId by remember { mutableStateOf<String?>(null) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Supplier?>(null) }
    var autoSharedId by remember { mutableStateOf<String?>(null) }

    // Optional auto-share WhatsApp PNG right after recording a movement
    LaunchedEffect(lastReceipt?.id, settings.autoShareWhatsAppPng) {
        val rec = lastReceipt ?: return@LaunchedEffect
        if (!settings.autoShareWhatsAppPng || autoSharedId == rec.id) return@LaunchedEffect
        autoSharedId = rec.id
        val pngPath = rec.receiptPngPath
        if (!pngPath.isNullOrBlank()) {
            val f = File(pngPath)
            if (f.exists()) {
                val targetPhone = settings.ownerWhatsAppPhone.ifBlank { rec.supplierTel }
                SupplierDocuments.shareReceiptPngToWhatsApp(context, f, targetPhone, rec)
            }
        }
    }

    val lastMoveBySupplier = remember(movements) {
        movements.groupBy { it.supplierId }.mapValues { (_, list) -> list.maxOfOrNull { it.date } ?: "" }
    }
    val paidBySupplier = remember(movements) {
        movements.filter { it.type == "versement" }
            .groupBy { it.supplierId }
            .mapValues { (_, list) -> list.sumOf { it.montant } }
    }

    val filtered = remember(suppliers, search, filter, sort, lastMoveBySupplier) {
        val q = search.trim().lowercase()
        val base = suppliers.filter { s ->
            val matchQ = q.isEmpty() ||
                s.nom.lowercase().contains(q) ||
                s.usineRepresentee.lowercase().contains(q) ||
                s.contact.lowercase().contains(q) ||
                s.contact2.lowercase().contains(q) ||
                s.contact3.lowercase().contains(q) ||
                s.tel.contains(q) ||
                s.tel2.contains(q) ||
                s.tel3.contains(q)
            val matchF = when (filter) {
                SupplierFilter.ALL -> true
                SupplierFilter.DEBT -> s.soldeDette > 0.01
                SupplierFilter.ADVANCE -> s.soldeDette < -0.01
                SupplierFilter.SETTLED -> abs(s.soldeDette) <= 0.01
            }
            matchQ && matchF
        }
        when (sort) {
            SupplierSort.DEBT_DESC -> base.sortedByDescending { it.soldeDette }
            SupplierSort.NAME_ASC -> base.sortedBy { it.nom.lowercase() }
            SupplierSort.RECENT -> base.sortedByDescending { lastMoveBySupplier[it.id] ?: "" }
        }
    }

    val totalOwed = remember(suppliers) { suppliers.filter { it.soldeDette > 0.01 }.sumOf { it.soldeDette } }
    val totalAdvances = remember(suppliers) { suppliers.filter { it.soldeDette < -0.01 }.sumOf { abs(it.soldeDette) } }
    val totalVers = remember(movements) { movements.filter { it.type == "versement" }.sumOf { it.montant } }

    Column(modifier = Modifier.fillMaxSize().background(CanvasGradient)) {
        // KPI + Action Strip
        Surface(color = Navy950.copy(alpha = 0.85f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiMiniCard("TOTAL DÛ", formatDa(totalOwed), Rose400, Rose950, Modifier.weight(1f))
                    KpiMiniCard("AVANCES", "+${formatDa(totalAdvances)}", Emerald300, Emerald950, Modifier.weight(1f))
                    KpiMiniCard("VERSÉ TOTAL", formatDa(totalVers), Cyan300, Navy900, Modifier.weight(1f))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearableTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Chercher fournisseur, usine, tél...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onDownloadPdf(null) },
                        modifier = Modifier.height(52.dp).testTag("home_pdf_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.3.dp, Cyan500),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Global", tint = Cyan400, modifier = Modifier.size(19.dp))
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.height(52.dp).testTag("home_add_supplier_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Ajout", fontWeight = FontWeight.Black)
                    }
                }

                // Filter & Sort Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SupplierFilter.entries.forEach { f ->
                        val active = filter == f
                        Surface(
                            onClick = { filter = f },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) Amber950 else Slate850,
                            border = BorderStroke(1.dp, if (active) BannerGold else Slate800)
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) BannerGold else Slate400,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        onClick = {
                            val entries = SupplierSort.entries
                            sort = entries[(entries.indexOf(sort) + 1) % entries.size]
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = Navy900,
                        border = BorderStroke(1.dp, Cyan400.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Tri : ${sort.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Cyan300,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Slate900,
                    border = BorderStroke(1.2.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = BannerGold, modifier = Modifier.size(44.dp))
                        Text(
                            text = if (suppliers.isEmpty()) "Votre Carnet Privé Fournisseurs est prêt" else "Aucun fournisseur trouvé",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate100,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (suppliers.isEmpty()) {
                                "Ajoutez vos usines et fournisseurs ici, ou importez-les directement depuis une sauvegarde Casaceram dans l'onglet Privé."
                            } else {
                                "Essayez un autre filtre ou mot-clé."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                        if (suppliers.isEmpty()) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajouter mon 1er Fournisseur", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val cols = if (maxWidth >= 640.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().testTag("suppliers_grid")
                ) {
                    items(filtered, key = { it.id }) { s ->
                        val isAdvance = s.soldeDette < -0.01
                        val hasDebt = s.soldeDette > 0.01
                        val paidTotal = paidBySupplier[s.id] ?: (s.totalAchats - s.soldeDette).coerceAtLeast(0.0)
                        val badgeBg = when {
                            isAdvance -> Emerald950
                            hasDebt -> Rose950
                            else -> Slate850
                        }
                        val badgeBorder = when {
                            isAdvance -> Emerald500
                            hasDebt -> Rose500
                            else -> Slate700
                        }
                        val badgeFg = if (hasDebt) Rose400 else Emerald300

                        Surface(
                            onClick = { historyTargetId = s.id },
                            modifier = Modifier.fillMaxWidth().testTag("supplier_card_${s.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = Slate900,
                            border = BorderStroke(
                                1.3.dp,
                                if (hasDebt) Rose500.copy(alpha = 0.7f) else if (isAdvance) Emerald500.copy(alpha = 0.7f) else Slate800
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val phoneCount = s.allPhones().size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = Purple950) {
                                        Text(
                                            text = if (phoneCount > 0) "USINE • $phoneCount tél." else "USINE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Purple300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(onClick = { historyTargetId = s.id }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.History, contentDescription = "Historique", tint = Cyan400, modifier = Modifier.size(17.dp))
                                    }
                                }

                                Text(
                                    text = s.displayTitle(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Slate100,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = s.displaySubtitle()
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Cyan300,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg,
                                    border = BorderStroke(1.dp, badgeBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formatSignedBalance(s.soldeDette),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeFg,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = "Chg: ${formatDa(s.totalAchats)} • Ver: ${formatDa(paidTotal)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Button(
                                        onClick = { versementTarget = s },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 3.dp)
                                    ) {
                                        Text("+ Vers.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { chargementTarget = s },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 3.dp)
                                    ) {
                                        Text("+ Chg.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    versementTarget?.let { sup ->
        SupplierMoveDialog(
            title = "Versement à ${sup.displayTitle()}",
            defaultMotif = "Versement fournisseur",
            currentBalance = sup.soldeDette,
            isChargement = false,
            accentColor = Emerald500,
            onDismiss = { versementTarget = null },
            onConfirm = { amt, motif, blRef, _, _ ->
                onRecordVersement(sup.id, amt, motif, blRef)
                versementTarget = null
            }
        )
    }

    chargementTarget?.let { sup ->
        SupplierMoveDialog(
            title = "Chargement — ${sup.displayTitle()}",
            defaultMotif = "Arrivée chargement marchandise",
            currentBalance = sup.soldeDette,
            isChargement = true,
            accentColor = Rose500,
            onDismiss = { chargementTarget = null },
            onConfirm = { amt, motif, blRef, paidNow, photoUri ->
                onRecordChargement(sup.id, amt, motif, blRef, paidNow, photoUri)
                chargementTarget = null
            }
        )
    }

    val liveHistorySupplier = remember(historyTargetId, suppliers) {
        historyTargetId?.let { id -> suppliers.find { it.id == id } }
    }
    liveHistorySupplier?.let { sup ->
        SupplierHistoryDialog(
            supplier = sup,
            movements = movements,
            settings = settings,
            onDismiss = { historyTargetId = null },
            onEdit = {
                historyTargetId = null
                editingSupplier = sup
            },
            onDeleteSupplier = {
                historyTargetId = null
                deleteTarget = sup
            },
            onDeleteMovement = onDeleteMovement,
            onDownloadPdf = { onDownloadPdf(sup.id) },
            onShareMovementPng = { mv, balAfter, pickedPhone ->
                onShareExistingMovementPng(sup, mv, balAfter, pickedPhone)
            }
        )
    }

    if (showAddDialog || editingSupplier != null) {
        SupplierEditorDialog(
            editTarget = editingSupplier,
            onDismiss = {
                showAddDialog = false
                editingSupplier = null
            },
            onSave = { saved ->
                onSaveSupplier(saved)
                showAddDialog = false
                editingSupplier = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Supprimer ce fournisseur ?", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous supprimer « ${target.nom} » et son historique définitivement ?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSupplier(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Annuler", color = Slate400) }
            }
        )
    }

    lastReceipt?.let { rec ->
        SupplierReceiptDialog(
            receipt = rec,
            settings = settings,
            onDismiss = onDismissReceipt,
            onDownloadPdf = { onDownloadPdf(null) }
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    valueColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, valueColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = Slate400, fontWeight = FontWeight.Black, maxLines = 1)
            Text(value, style = NumericTextStyle.copy(fontSize = 13.sp), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
