package com.casaceram.workspace.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.casaceram.workspace.data.*
import com.casaceram.workspace.ui.CaisseSubView
import com.casaceram.workspace.ui.WorkspaceUiState
import com.casaceram.workspace.ui.WorkspaceViewModel
import com.casaceram.workspace.ui.components.*
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors
import com.casaceram.workspace.util.CaissePrintManager

@Composable
fun CaisseScreen(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onPreviewPhoto: (String, String) -> Unit
) {
  val context = LocalContext.current
  var showBonDialog by remember { mutableStateOf(false) }
  var editingBon by remember { mutableStateOf<BonAchat?>(null) }
  var showAdjDialog by remember { mutableStateOf(false) }
  var deletingBon by remember { mutableStateOf<BonAchat?>(null) }
  var deletingAdj by remember { mutableStateOf<CaisseAdjustment?>(null) }

  val defaultStoreId = ui.selectedStoreId ?: ui.stores.firstOrNull()?.id.orEmpty()

  Column(modifier = Modifier.fillMaxSize()) {
    // Sub-View Segmented Selector (Caisse Jour | Archives | Rapports)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      CaisseSubView.entries.forEach { tab ->
        val selected = ui.caisseSubView == tab
        Surface(
          onClick = { vm.setCaisseSubView(tab) },
          shape = RoundedCornerShape(12.dp),
          color = if (selected) WorkspaceColors.Chrome else WorkspaceColors.Card,
          border = BorderStroke(1.dp, if (selected) WorkspaceColors.Chrome else WorkspaceColors.Border),
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .testTag("caisse_sub_${tab.name.lowercase()}")
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              tab.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) WorkspaceColors.OnChrome else WorkspaceColors.InkMuted,
              maxLines = 1
            )
          }
        }
      }
    }

    // Store Selector Chips (Tous | Ihab Showroom | Zohir Showroom | ...)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = ui.selectedStoreId == null,
        onClick = { vm.setSelectedStore(null) },
        label = { Text("Tous (${ui.stores.size})") },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = WorkspaceColors.PrimaryTeal,
          selectedLabelColor = WorkspaceColors.OnChrome,
          containerColor = WorkspaceColors.Card,
          labelColor = WorkspaceColors.Ink
        )
      )
      ui.stores.forEach { st ->
        val sel = ui.selectedStoreId == st.id
        FilterChip(
          selected = sel,
          onClick = { vm.setSelectedStore(st.id) },
          label = { Text(st.name) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WorkspaceColors.storeAccent(st.colorTag),
            selectedLabelColor = WorkspaceColors.OnChrome,
            containerColor = WorkspaceColors.Card,
            labelColor = WorkspaceColors.Ink
          )
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    when (ui.caisseSubView) {
      CaisseSubView.JOUR -> CaisseDayView(
        ui = ui,
        vm = vm,
        onAddBon = { editingBon = null; showBonDialog = true },
        onEditBon = { editingBon = it; showBonDialog = true },
        onAddAdj = { showAdjDialog = true },
        onDeleteBon = { deletingBon = it },
        onDeleteAdj = { deletingAdj = it },
        onPreviewPhoto = onPreviewPhoto
      )

      CaisseSubView.ARCHIVES -> CaisseArchivesView(
        ui = ui,
        vm = vm,
        onEditBon = { editingBon = it; showBonDialog = true },
        onDeleteBon = { deletingBon = it },
        onPreviewPhoto = onPreviewPhoto
      )

      CaisseSubView.RAPPORTS -> CaisseReportsView(
        ui = ui,
        vm = vm,
        onPrintReport = { thermal ->
          val ok = CaissePrintManager.printPeriodReport(
            context = context,
            report = ui.periodReport,
            settings = ui.settings,
            storesById = ui.storesById,
            thermal80mm = thermal
          )
          if (!ok) vm.showToast("Impossible d'ouvrir l'impression.")
        }
      )
    }
  }

  if (showBonDialog && ui.stores.isNotEmpty()) {
    BonAchatFormDialog(
      stores = ui.stores,
      defaultStoreId = defaultStoreId,
      defaultDateKey = ui.selectedDateKey,
      editingBon = editingBon,
      onPreviewPhoto = { path -> onPreviewPhoto(path, "Bon d'Achat") },
      onSave = { id, storeId, amount, bonDate, pickupDate, ref, client, status, note, photo ->
        vm.saveBonAchat(id, storeId, amount, bonDate, pickupDate, ref, client, status, note, photo)
      },
      onDismiss = { showBonDialog = false; editingBon = null }
    )
  }

  if (showAdjDialog && ui.stores.isNotEmpty()) {
    CaisseAdjustmentDialog(
      stores = ui.stores,
      defaultStoreId = defaultStoreId,
      defaultDateKey = ui.selectedDateKey,
      onSave = { storeId, dateKey, dir, amount, reason, note ->
        vm.addAdjustment(storeId, dateKey, dir, amount, reason, note)
      },
      onDismiss = { showAdjDialog = false }
    )
  }

  deletingBon?.let { b ->
    ConfirmDeleteDialog(
      title = "Supprimer ce Bon d'Achat ?",
      message = "Montant ${formatDa(b.amount)} du ${DateKeyUtils.formatFrenchShort(b.bonDate)}. La photo associée sera également supprimée.",
      onConfirm = { vm.deleteBon(b.id); deletingBon = null },
      onDismiss = { deletingBon = null }
    )
  }

  deletingAdj?.let { a ->
    ConfirmDeleteDialog(
      title = "Supprimer cet ajustement ?",
      message = "${a.reason} (${formatDa(a.amount)}) du ${DateKeyUtils.formatFrenchShort(a.dateKey)}.",
      onConfirm = { vm.deleteAdjustment(a.id); deletingAdj = null },
      onDismiss = { deletingAdj = null }
    )
  }
}

@Composable
private fun CaisseDayView(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onAddBon: () -> Unit,
  onEditBon: (BonAchat) -> Unit,
  onAddAdj: () -> Unit,
  onDeleteBon: (BonAchat) -> Unit,
  onDeleteAdj: (CaisseAdjustment) -> Unit,
  onPreviewPhoto: (String, String) -> Unit
) {
  val summary = ui.daySummary
  val today = DateKeyUtils.todayKey()
  val yesterday = DateKeyUtils.yesterdayKey()

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    // Date Navigation Card
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Card,
        border = BorderStroke(1.dp, WorkspaceColors.Border),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            IconButton(onClick = { vm.shiftSelectedDate(-1) }) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Jour précédent", tint = WorkspaceColors.Ink)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                DateKeyUtils.formatFrenchLong(ui.selectedDateKey),
                style = MaterialTheme.typography.titleMedium,
                color = WorkspaceColors.Ink
              )
              val badge = when (ui.selectedDateKey) {
                today -> "Aujourd'hui"
                yesterday -> "Hier"
                else -> DateKeyUtils.formatFrenchShort(ui.selectedDateKey)
              }
              Text(badge, style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.PrimaryTeal)
            }
            IconButton(onClick = { vm.shiftSelectedDate(+1) }) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Jour suivant", tint = WorkspaceColors.Ink)
            }
          }
          if (ui.selectedDateKey != today) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
              TextButton(onClick = { vm.setSelectedDate(today) }) {
                Text("Revenir à aujourd'hui", color = WorkspaceColors.PrimaryTeal)
              }
            }
          }
        }
      }
    }

    // Caisse Net KPI Hero
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.Chrome,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("CAISSE NETTE DU JOUR", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.OnChromeMuted)
              Text(
                formatDa(summary.netCaisse),
                style = MaterialTheme.typography.headlineMedium,
                color = WorkspaceColors.OnChrome
              )
            }
            if (summary.incompleteCount > 0) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = WorkspaceColors.WarningBg
              ) {
                Text(
                  "${summary.incompleteCount} incomplet(s)",
                  style = MaterialTheme.typography.labelSmall,
                  color = WorkspaceColors.Warning,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MiniCaisseStat("Bons (${summary.bonsCountedToday.size})", formatDa(summary.bonsTotal), Modifier.weight(1f))
            MiniCaisseStat("Ajouts (+)", formatDa(summary.additionsTotal), Modifier.weight(1f))
            MiniCaisseStat("Retraits (-)", formatDa(summary.subtractionsTotal), Modifier.weight(1f))
          }

          // Per-store quick totals when viewing "Tous"
          if (ui.selectedStoreId == null && ui.stores.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              ui.stores.forEach { st ->
                val sSum = CaisseEngine.buildDaySummary(ui.selectedDateKey, st.id, ui.bons, ui.adjustments)
                Surface(
                  onClick = { vm.setSelectedStore(st.id) },
                  shape = RoundedCornerShape(10.dp),
                  color = WorkspaceColors.ChromeSoft,
                  modifier = Modifier.weight(1f)
                ) {
                  Column(modifier = Modifier.padding(8.dp)) {
                    Text(st.name, style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.OnChromeMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatDa(sSum.netCaisse), style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.OnChrome)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Quick Action Buttons
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = onAddBon,
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.CaisseAccent,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1.3f).height(50.dp).testTag("add_bon_btn")
        ) {
          Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("+ Bon d'Achat", fontWeight = FontWeight.Bold)
        }
        FilledTonalButton(
          onClick = onAddAdj,
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = WorkspaceColors.PrimaryTealSoft,
            contentColor = WorkspaceColors.Ink
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("add_adj_btn")
        ) {
          Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ajuster ±")
        }
      }
    }

    // Deferred Pickups Section (Highlighted, 0 DA — Zero Double Counting!)
    if (summary.deferredPickupsToday.isNotEmpty()) {
      item {
        Text(
          "Retraits aujourd'hui (Bons d'un autre jour — 0 DA)",
          style = MaterialTheme.typography.titleSmall,
          color = WorkspaceColors.Warning,
          modifier = Modifier.padding(top = 4.dp)
        )
      }
      items(summary.deferredPickupsToday, key = { "def_${it.id}" }) { bon ->
        BonAchatRowCard(
          bon = bon,
          store = ui.storesById[bon.storeId],
          isDeferredReminderContext = true,
          onMarkComplete = { vm.markBonComplete(bon.id) },
          onEdit = { onEditBon(bon) },
          onDelete = { onDeleteBon(bon) },
          onPreviewPhoto = { onPreviewPhoto(bon.photoPath, "Bon ${bon.bonRef.ifBlank { DateKeyUtils.formatFrenchShort(bon.bonDate) }}") }
        )
      }
    }

    // Bons Counted Today
    item {
      Text(
        "Bons comptabilisés (${summary.bonsCountedToday.size})",
        style = MaterialTheme.typography.titleSmall,
        color = WorkspaceColors.InkMuted,
        modifier = Modifier.padding(top = 4.dp)
      )
    }

    if (summary.bonsCountedToday.isEmpty()) {
      item {
        WorkspaceEmptyCard(
          icon = Icons.Default.Inventory2,
          title = "Aucun bon pour cette journée",
          subtitle = "Appuyez sur « + Bon d'Achat » pour archiver un bon avec sa photo."
        )
      }
    } else {
      items(summary.bonsCountedToday, key = { it.id }) { bon ->
        BonAchatRowCard(
          bon = bon,
          store = ui.storesById[bon.storeId],
          isDeferredReminderContext = false,
          onMarkComplete = { vm.markBonComplete(bon.id) },
          onEdit = { onEditBon(bon) },
          onDelete = { onDeleteBon(bon) },
          onPreviewPhoto = { onPreviewPhoto(bon.photoPath, "Bon ${bon.bonRef.ifBlank { DateKeyUtils.formatFrenchShort(bon.bonDate) }}") }
        )
      }
    }

    // Caisse Adjustments Today
    if (summary.adjustmentsToday.isNotEmpty()) {
      item {
        Text(
          "Ajustements Caisse (${summary.adjustmentsToday.size})",
          style = MaterialTheme.typography.titleSmall,
          color = WorkspaceColors.InkMuted,
          modifier = Modifier.padding(top = 6.dp)
        )
      }
      items(summary.adjustmentsToday, key = { it.id }) { adj ->
        AdjustmentRowCard(
          adj = adj,
          store = ui.storesById[adj.storeId],
          onDelete = { onDeleteAdj(adj) }
        )
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun MiniCaisseStat(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = WorkspaceColors.ChromeSoft,
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.OnChromeMuted, maxLines = 1)
      Text(value, style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.OnChrome, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun BonAchatRowCard(
  bon: BonAchat,
  store: StoreInfo?,
  isDeferredReminderContext: Boolean,
  onMarkComplete: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onPreviewPhoto: () -> Unit
) {
  val bg = if (isDeferredReminderContext) WorkspaceColors.WarningBg else WorkspaceColors.Card
  val border = if (isDeferredReminderContext) WorkspaceColors.Warning.copy(alpha = 0.55f) else WorkspaceColors.Border

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (bon.photoPath.isNotBlank()) {
          SmallPhotoThumb(photoPath = bon.photoPath, onClick = onPreviewPhoto)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (store != null) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = WorkspaceColors.storeSoft(store.colorTag)
              ) {
                Text(
                  store.name,
                  style = MaterialTheme.typography.labelSmall,
                  color = WorkspaceColors.storeAccent(store.colorTag),
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
            if (bon.bonRef.isNotBlank()) {
              Text("#${bon.bonRef}", style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.InkMuted)
            }
          }

          Text(
            bon.clientName.ifBlank { "Bon d'achat" },
            style = MaterialTheme.typography.titleMedium,
            color = WorkspaceColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          if (isDeferredReminderContext) {
            Text(
              "Enlevé aujourd'hui • Compté le ${DateKeyUtils.formatFrenchShort(bon.bonDate)} (0 DA ici)",
              style = MaterialTheme.typography.labelSmall,
              color = WorkspaceColors.Warning
            )
          } else if (bon.isDeferredPickup) {
            Text(
              "Retrait prévu/fait le ${DateKeyUtils.formatFrenchShort(bon.pickupDate)}",
              style = MaterialTheme.typography.labelSmall,
              color = WorkspaceColors.PrimaryTeal
            )
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            formatDa(bon.amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDeferredReminderContext) WorkspaceColors.Warning else WorkspaceColors.CaisseAccent
          )
          if (bon.hasDeliveryIssue) {
            Text(
              DeliveryStatus.label(bon.deliveryStatus),
              style = MaterialTheme.typography.labelSmall,
              color = WorkspaceColors.Negative
            )
          } else {
            Text("Livré ✓", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Positive)
          }
        }
      }

      if (bon.note.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = WorkspaceColors.SurfaceAlt,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            bon.note,
            style = MaterialTheme.typography.bodySmall,
            color = WorkspaceColors.Ink,
            modifier = Modifier.padding(8.dp)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (bon.hasDeliveryIssue) {
          TextButton(onClick = onMarkComplete) {
            Icon(Icons.Default.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = WorkspaceColors.Positive)
            Spacer(Modifier.width(4.dp))
            Text("Livré complet", color = WorkspaceColors.Positive)
          }
        }
        TextButton(onClick = onEdit) {
          Text("Modifier", color = WorkspaceColors.PrimaryTeal)
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative, modifier = Modifier.size(20.dp))
        }
      }
    }
  }
}

@Composable
private fun AdjustmentRowCard(
  adj: CaisseAdjustment,
  store: StoreInfo?,
  onDelete: () -> Unit
) {
  val isAdd = adj.direction == AdjustmentDirection.ADD
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = WorkspaceColors.Card,
    border = BorderStroke(1.dp, WorkspaceColors.Border),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isAdd) WorkspaceColors.PositiveBg else WorkspaceColors.NegativeBg,
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            if (isAdd) Icons.Default.Add else Icons.Default.Remove,
            contentDescription = null,
            tint = if (isAdd) WorkspaceColors.Positive else WorkspaceColors.Negative
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          adj.reason + (store?.let { " • ${it.name}" } ?: ""),
          style = MaterialTheme.typography.titleSmall,
          color = WorkspaceColors.Ink
        )
        if (adj.note.isNotBlank()) {
          Text(adj.note, style = MaterialTheme.typography.bodySmall, color = WorkspaceColors.InkMuted)
        }
      }
      Text(
        (if (isAdd) "+" else "-") + formatDa(adj.amount),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (isAdd) WorkspaceColors.Positive else WorkspaceColors.Negative
      )
      IconButton(onClick = onDelete) {
        Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative, modifier = Modifier.size(20.dp))
      }
    }
  }
}

@Composable
private fun CaisseArchivesView(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onEditBon: (BonAchat) -> Unit,
  onDeleteBon: (BonAchat) -> Unit,
  onPreviewPhoto: (String, String) -> Unit
) {
  val filtered = remember(ui.bons, ui.selectedStoreId, ui.archiveSearch, ui.archiveOnlyIncomplete, ui.archiveOnlyDeferred) {
    val q = ui.archiveSearch.trim().lowercase()
    ui.bons.filter { b ->
      (ui.selectedStoreId == null || b.storeId == ui.selectedStoreId) &&
        (!ui.archiveOnlyIncomplete || b.hasDeliveryIssue) &&
        (!ui.archiveOnlyDeferred || b.isDeferredPickup) &&
        (q.isBlank() ||
          b.bonRef.lowercase().contains(q) ||
          b.clientName.lowercase().contains(q) ||
          b.note.lowercase().contains(q) ||
          b.bonDate.contains(q) ||
          b.pickupDate.contains(q))
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    item {
      OutlinedTextField(
        value = ui.archiveSearch,
        onValueChange = vm::setArchiveSearch,
        placeholder = { Text("Rechercher N° bon, client, note, date...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        colors = workspaceFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = ui.archiveOnlyIncomplete,
          onClick = vm::toggleArchiveOnlyIncomplete,
          label = { Text("Articles manquants") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WorkspaceColors.WarningBg,
            selectedLabelColor = WorkspaceColors.Warning,
            containerColor = WorkspaceColors.Card,
            labelColor = WorkspaceColors.InkMuted
          )
        )
        FilterChip(
          selected = ui.archiveOnlyDeferred,
          onClick = vm::toggleArchiveOnlyDeferred,
          label = { Text("Retraits différés") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WorkspaceColors.PrimaryTealSoft,
            selectedLabelColor = WorkspaceColors.Ink,
            containerColor = WorkspaceColors.Card,
            labelColor = WorkspaceColors.InkMuted
          )
        )
      }
    }
    if (filtered.isEmpty()) {
      item {
        WorkspaceEmptyCard(
          icon = Icons.Default.FolderOpen,
          title = "Aucun bon archivé trouvé",
          subtitle = "Modifiez vos filtres ou ajoutez un bon d'achat dans Caisse Jour."
        )
      }
    } else {
      items(filtered, key = { "arch_${it.id}" }) { bon ->
        BonAchatRowCard(
          bon = bon,
          store = ui.storesById[bon.storeId],
          isDeferredReminderContext = false,
          onMarkComplete = { vm.markBonComplete(bon.id) },
          onEdit = { onEditBon(bon) },
          onDelete = { onDeleteBon(bon) },
          onPreviewPhoto = { onPreviewPhoto(bon.photoPath, "Archive Bon ${bon.bonRef}") }
        )
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun CaisseReportsView(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onPrintReport: (thermal80mm: Boolean) -> Unit
) {
  val report = ui.periodReport

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ReportPeriod.entries.forEach { p ->
          val sel = ui.reportPeriod == p
          FilterChip(
            selected = sel,
            onClick = { vm.setReportPeriod(p) },
            label = { Text(p.label) },
            modifier = Modifier.weight(1f),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = WorkspaceColors.Chrome,
              selectedLabelColor = WorkspaceColors.OnChrome,
              containerColor = WorkspaceColors.Card,
              labelColor = WorkspaceColors.Ink
            )
          )
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.Card,
        border = BorderStroke(1.dp, WorkspaceColors.Border),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "${report.period.label} : ${DateKeyUtils.formatFrenchShort(report.startKey)}" +
              if (report.startKey != report.endKey) " → ${DateKeyUtils.formatFrenchShort(report.endKey)}" else "",
            style = MaterialTheme.typography.titleMedium,
            color = WorkspaceColors.Ink
          )
          Text(report.storeName, style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.PrimaryTeal)

          // Delivery completeness banner
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (report.allItemsDelivered) WorkspaceColors.PositiveBg else WorkspaceColors.WarningBg,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                if (report.allItemsDelivered) Icons.Default.Verified else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (report.allItemsDelivered) WorkspaceColors.Positive else WorkspaceColors.Warning
              )
              Text(
                if (report.allItemsDelivered) "Tous les articles sont livrés ✓ Prêt à imprimer"
                else "${report.incompleteBonsCount} bon(s) incomplet(s) ou en attente",
                style = MaterialTheme.typography.labelLarge,
                color = if (report.allItemsDelivered) WorkspaceColors.Positive else WorkspaceColors.Warning
              )
            }
          }

          HorizontalDivider(color = WorkspaceColors.Border)
          ReportKeyValue("Total Bons (${report.bons.size})", formatDa(report.bonsTotal))
          ReportKeyValue("Ajouts Caisse (+)", formatDa(report.additionsTotal), WorkspaceColors.Positive)
          ReportKeyValue("Retraits / Remboursements (-)", formatDa(report.subtractionsTotal), WorkspaceColors.Negative)
          HorizontalDivider(color = WorkspaceColors.Border)
          ReportKeyValue("CAISSE NETTE", formatDa(report.netCaisse), WorkspaceColors.Ink, bold = true)
        }
      }
    }

    if (report.perStore.isNotEmpty()) {
      item {
        Text("Détail par Showroom", style = MaterialTheme.typography.titleSmall, color = WorkspaceColors.InkMuted)
      }
      items(report.perStore, key = { it.store.id }) { sb ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = WorkspaceColors.Card,
          border = BorderStroke(1.dp, WorkspaceColors.Border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(sb.store.name, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink)
              Text(
                "${sb.bonsCount} bons • Ajustements : ${formatDa(sb.adjustmentsNet)}",
                style = MaterialTheme.typography.bodySmall,
                color = WorkspaceColors.InkMuted
              )
            }
            Text(
              formatDa(sb.netCaisse),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = WorkspaceColors.storeAccent(sb.store.colorTag)
            )
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = { onPrintReport(false) },
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.Chrome,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("print_caisse_a4")
        ) {
          Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Imprimer A4")
        }
        FilledTonalButton(
          onClick = { onPrintReport(true) },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = WorkspaceColors.CaisseSoft,
            contentColor = WorkspaceColors.Ink
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("print_caisse_80mm")
        ) {
          Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ticket 80mm")
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun ReportKeyValue(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color = WorkspaceColors.Ink,
  bold: Boolean = false
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, color = WorkspaceColors.InkMuted)
    Text(value, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = valueColor)
  }
}
