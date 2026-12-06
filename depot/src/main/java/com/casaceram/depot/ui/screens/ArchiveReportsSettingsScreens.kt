package com.casaceram.depot.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.PrintFormat
import com.casaceram.depot.data.ReportPeriod
import com.casaceram.depot.data.StoreInfo
import com.casaceram.depot.data.formatDa
import com.casaceram.depot.ui.DepotUiState
import com.casaceram.depot.ui.components.depotFieldColors
import com.casaceram.depot.ui.theme.DepotAmber
import com.casaceram.depot.ui.theme.DepotAmberSoft
import com.casaceram.depot.ui.theme.DepotAmberText
import com.casaceram.depot.ui.theme.DepotBorder
import com.casaceram.depot.ui.theme.DepotCanvas
import com.casaceram.depot.ui.theme.DepotCoral
import com.casaceram.depot.ui.theme.DepotEmerald
import com.casaceram.depot.ui.theme.DepotEmeraldSoft
import com.casaceram.depot.ui.theme.DepotSky
import com.casaceram.depot.ui.theme.DepotSurface
import com.casaceram.depot.ui.theme.DepotSurfaceHigh
import com.casaceram.depot.ui.theme.DepotTextMuted
import com.casaceram.depot.ui.theme.DepotTextPrimary
import com.casaceram.depot.ui.theme.parseStoreColor

@Composable
fun ArchiveBonsScreen(
    state: DepotUiState,
    onClickBon: (BonAchat) -> Unit,
    onOpenPhoto: (BonAchat) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // all | incomplete | deferred | photo
    var storeIdFilter by remember { mutableStateOf<String?>(null) }
    val storeMap = state.stores.associateBy { it.id }

    val filtered = remember(state.allBons, query, filterMode, storeIdFilter) {
        val q = query.trim().lowercase()
        state.allBons.filter { bon ->
            val storeOk = storeIdFilter == null || bon.storeId == storeIdFilter
            val modeOk = when (filterMode) {
                "incomplete" -> bon.isIncomplete()
                "deferred" -> bon.isDeferredPickup()
                "photo" -> !bon.photoPath.isNullOrBlank()
                else -> true
            }
            val qOk = if (q.isBlank()) true else {
                bon.reference.lowercase().contains(q) ||
                    bon.clientName.lowercase().contains(q) ||
                    bon.note.lowercase().contains(q) ||
                    bon.bonDate.contains(q) ||
                    DateKeyUtils.formatFrShort(bon.bonDate).contains(q) ||
                    (storeMap[bon.storeId]?.name?.lowercase()?.contains(q) == true)
            }
            storeOk && modeOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DepotCanvas),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Rechercher N° bon, client, note, date...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = DepotAmber) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("archive_search_input"),
                colors = depotFieldColors()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "all" to "Tous (${state.allBons.size})",
                    "incomplete" to "Manquants (${state.allBons.count { it.isIncomplete() }})",
                    "deferred" to "Différés (${state.allBons.count { it.isDeferredPickup() }})",
                    "photo" to "Avec photo (${state.allBons.count { !it.photoPath.isNullOrBlank() }})"
                ).forEach { (key, lbl) ->
                    val sel = filterMode == key
                    FilterChip(
                        selected = sel,
                        onClick = { filterMode = key },
                        label = { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DepotAmber,
                            selectedLabelColor = Color(0xFF1B1510),
                            containerColor = DepotSurface,
                            labelColor = DepotTextMuted
                        )
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = storeIdFilter == null,
                    onClick = { storeIdFilter = null },
                    label = { Text("Tous magasins", fontSize = 11.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DepotSurfaceHigh,
                        selectedLabelColor = DepotTextPrimary,
                        containerColor = DepotCanvas,
                        labelColor = DepotTextMuted
                    )
                )
                state.stores.forEach { st ->
                    val c = parseStoreColor(st.colorHex)
                    val sel = storeIdFilter == st.id
                    FilterChip(
                        selected = sel,
                        onClick = { storeIdFilter = st.id },
                        label = { Text(st.name, fontSize = 11.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.copy(alpha = 0.25f),
                            selectedLabelColor = c,
                            containerColor = DepotCanvas,
                            labelColor = DepotTextMuted
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DepotSurface,
                    border = BorderStroke(1.dp, DepotBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = DepotTextMuted, modifier = Modifier.size(30.dp))
                        Text("Aucun bon trouvé", color = DepotTextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            items(filtered, key = { "arch_${it.id}" }) { bon ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Caisse du ${DateKeyUtils.formatFrShort(bon.bonDate)}",
                        color = DepotTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    BonCardItem(
                        bon = bon,
                        store = storeMap[bon.storeId],
                        isDeferredHighlight = false,
                        onClick = { onClickBon(bon) },
                        onPhotoClick = { onOpenPhoto(bon) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReportsPrintScreen(
    state: DepotUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectReportStore: (String?) -> Unit,
    onQuickMarkBonComplete: (BonAchat) -> Unit,
    onPrintReport: (PrintFormat) -> Unit
) {
    val report = state.periodReport
    val storeMap = state.stores.associateBy { it.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DepotCanvas),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period Tabs (Jour / Semaine / Mois)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    val sel = state.reportPeriod == p
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPeriod(p) }
                            .testTag("report_period_${p.name.lowercase()}"),
                        color = if (sel) DepotAmber else DepotSurface,
                        border = BorderStroke(1.dp, if (sel) DepotAmber else DepotBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = p.label,
                                color = if (sel) Color(0xFF1B1510) else DepotTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Period Range Stepper
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onStepPeriod(-1) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Période précédente", tint = DepotAmber)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = report.title,
                            color = DepotTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${DateKeyUtils.formatFrShort(report.startDate)} → ${DateKeyUtils.formatFrShort(report.endDate)}",
                            color = DepotTextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = { onStepPeriod(1) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Période suivante", tint = DepotAmber)
                    }
                }
            }
        }

        // Store Scope Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.reportStoreId == null,
                    onClick = { onSelectReportStore(null) },
                    label = { Text("Tous les magasins", fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DepotAmber,
                        selectedLabelColor = Color(0xFF1B1510),
                        containerColor = DepotSurface,
                        labelColor = DepotTextMuted
                    )
                )
                state.stores.forEach { st ->
                    val sel = state.reportStoreId == st.id
                    val c = parseStoreColor(st.colorHex)
                    FilterChip(
                        selected = sel,
                        onClick = { onSelectReportStore(st.id) },
                        label = { Text(st.name, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c,
                            selectedLabelColor = Color(0xFF1B1510),
                            containerColor = DepotSurface,
                            labelColor = DepotTextPrimary
                        )
                    )
                }
            }
        }

        // Delivery Completeness Readiness Banner
        item {
            val allDone = report.allDeliveredComplete
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (allDone) DepotEmeraldSoft else DepotAmberSoft,
                border = BorderStroke(1.2.dp, if (allDone) DepotEmerald else DepotAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (allDone) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (allDone) DepotEmerald else DepotAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (allDone) {
                                "Tous les bons sont livrés complets (${report.completeBonsCount}/${report.bonsCount})"
                            } else {
                                "${report.incompleteBonsCount} bon(s) encore incomplet(s) ou en attente"
                            },
                            color = if (allDone) DepotEmerald else DepotAmberText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (allDone) {
                                "Vous pouvez imprimer et archiver la caisse de cette période."
                            } else {
                                "Vérifiez les articles manquants ci-dessous avant la clôture définitive."
                            },
                            color = DepotTextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // Summary Card + Print Actions
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CAISSE NETTE (${report.period.label.uppercase()})",
                        color = DepotAmberText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDa(report.caisseNette),
                        color = DepotTextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.testTag("report_caisse_total")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Bons (${report.bonsCount})", color = DepotTextMuted, fontSize = 11.sp)
                            Text(formatDa(report.totalBons), color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Ajouts (+)", color = DepotTextMuted, fontSize = 11.sp)
                            Text(formatDa(report.totalAdditions, showSign = report.totalAdditions > 0), color = DepotEmerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Retraits (-)", color = DepotTextMuted, fontSize = 11.sp)
                            Text(formatDa(-report.totalRemovals), color = DepotCoral, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onPrintReport(PrintFormat.A4) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_period_a4_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DepotAmber, contentColor = Color(0xFF1B1510))
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Imprimer A4", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { onPrintReport(PrintFormat.THERMAL_80MM) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_period_80mm_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, DepotAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ticket 80mm", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Per-Showroom Totals
        item {
            Text(
                text = "VENTILATION PAR SHOWROOM",
                color = DepotTextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        items(report.storeSummaries, key = { "rep_st_${it.store.id}" }) { ss ->
            val c = parseStoreColor(ss.store.colorHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(c)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ss.store.name, color = c, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            text = "${ss.bonsCount} bon(s) • Bons: ${formatDa(ss.totalBons)} • Ajust: ${formatDa(ss.totalAdditions - ss.totalRemovals, showSign = true)}",
                            color = DepotTextMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    Text(
                        text = formatDa(ss.caisseNette),
                        color = DepotTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp
                    )
                }
            }
        }

        // Incomplete Bons Action List (1-tap mark complete before printing!)
        if (report.incompleteBons.isNotEmpty()) {
            item {
                Text(
                    text = "BONS AVEC ARTICLES MANQUANTS / EN ATTENTE (${report.incompleteBons.size})",
                    color = DepotAmberText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            items(report.incompleteBons, key = { "inc_${it.id}" }) { bon ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DepotAmberSoft.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${DateKeyUtils.formatFrShort(bon.bonDate)} • ${storeMap[bon.storeId]?.name ?: ""} • ${formatDa(bon.montant)}",
                                color = DepotTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = DeliveryStatus.label(bon.deliveryStatus) + if (bon.note.isNotBlank()) " — ${bon.note}" else "",
                                color = DepotAmberText,
                                fontSize = 11.5.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { onQuickMarkBonComplete(bon) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            border = BorderStroke(1.dp, DepotEmerald),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotEmerald)
                        ) {
                            Text("Livré ✓", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Daily breakdown for Week / Month
        if (report.dailyBreakdown.size > 1) {
            item {
                Text(
                    text = "DÉTAIL PAR JOUR (${report.dailyBreakdown.size} jours actifs)",
                    color = DepotTextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            items(report.dailyBreakdown, key = { "day_${it.dateKey}" }) { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DepotSurface,
                    border = BorderStroke(1.dp, DepotBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(DateKeyUtils.formatFrShort(row.dateKey), color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(
                                text = "${row.bonsCount} bon(s)" +
                                    if (row.incompleteCount > 0) " • ${row.incompleteCount} incomplet" else " • Tout livré",
                                color = if (row.incompleteCount > 0) DepotAmber else DepotTextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Text(formatDa(row.caisseNette), color = DepotAmberText, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun StoresAndSettingsScreen(
    state: DepotUiState,
    onAddStore: () -> Unit,
    onEditStore: (StoreInfo) -> Unit,
    onDeleteStore: (StoreInfo) -> Unit,
    onSaveDepotName: (String) -> Unit,
    onSetPin: (String?) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    var depotNameInput by remember(state.settings.depotName) { mutableStateOf(state.settings.depotName) }
    var newPinInput by remember { mutableStateOf("") }
    var showPinEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DepotCanvas),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stores Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("MES MAGASINS / SHOWROOMS", color = DepotAmberText, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Button(
                    onClick = onAddStore,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DepotAmber, contentColor = Color(0xFF1B1510)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_store_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ajouter", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }

        items(state.stores, key = { it.id }) { store ->
            val col = parseStoreColor(store.colorHex)
            val bonCount = state.allBons.count { it.storeId == store.id }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, col.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(col)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(store.name, color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        val sub = buildString {
                            if (store.managerName.isNotBlank()) append("Resp: ${store.managerName} • ")
                            append("$bonCount bon(s) archivé(s)")
                        }
                        Text(sub, color = DepotTextMuted, fontSize = 12.sp)
                    }
                    IconButton(onClick = { onEditStore(store) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier magasin", tint = DepotAmber)
                    }
                    if (state.stores.size > 1) {
                        IconButton(onClick = { onDeleteStore(store) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer magasin", tint = DepotCoral)
                        }
                    }
                }
            }
        }

        // Depot header name (printed on A4/80mm reports)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("EN-TÊTE DES RAPPORTS IMPRIMÉS", color = DepotTextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = depotNameInput,
                        onValueChange = { depotNameInput = it },
                        label = { Text("Nom du dépôt") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = depotFieldColors()
                    )
                    Button(
                        onClick = { onSaveDepotName(depotNameInput) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DepotSurfaceHigh, contentColor = DepotAmber)
                    ) {
                        Text("Enregistrer le nom", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // PIN Security
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = DepotAmber)
                            Column {
                                Text("Verrouillage Code PIN (4 chiffres)", color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    text = if (state.settings.pinEnabled) "Activé — accès privé protégé" else "Désactivé",
                                    color = DepotTextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Switch(
                            checked = state.settings.pinEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) showPinEditor = true else onSetPin(null)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1B1510), checkedTrackColor = DepotAmber)
                        )
                    }

                    if (showPinEditor) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPinInput = it },
                            label = { Text("Choisir 4 chiffres") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = depotFieldColors()
                        )
                        Button(
                            onClick = {
                                if (newPinInput.length == 4) {
                                    onSetPin(newPinInput)
                                    newPinInput = ""
                                    showPinEditor = false
                                }
                            },
                            enabled = newPinInput.length == 4,
                            colors = ButtonDefaults.buttonColors(containerColor = DepotAmber, contentColor = Color(0xFF1B1510))
                        ) {
                            Text("Activer le PIN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Local Backup Export / Import
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DepotSurface,
                border = BorderStroke(1.dp, DepotBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("SAUVEGARDE LOCALE (JSON)", color = DepotTextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exporter", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            border = BorderStroke(1.dp, DepotSky.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotSky)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restaurer", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DepotPinLockScreen(
    depotName: String,
    onVerifyPin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DepotCanvas)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = DepotAmber, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(depotName, color = DepotTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("Entrez votre code PIN privé", color = DepotTextMuted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) DepotAmber else DepotSurfaceHigh)
                )
            }
        }
        if (error) {
            Spacer(Modifier.height(10.dp))
            Text("Code PIN incorrect", color = DepotCoral, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(26.dp))

        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "DEL"))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.width(260.dp)) {
            rows.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    r.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        error = false
                                        if (key == "DEL") {
                                            if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        } else if (entered.length < 4) {
                                            val next = entered + key
                                            entered = next
                                            if (next.length == 4) {
                                                if (!onVerifyPin(next)) {
                                                    error = true
                                                    entered = ""
                                                }
                                            }
                                        }
                                    },
                                color = DepotSurface,
                                border = BorderStroke(1.dp, DepotBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Effacer", tint = DepotAmber)
                                    } else {
                                        Text(key, color = DepotTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
