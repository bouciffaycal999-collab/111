package com.casaceram.workspace.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.casaceram.workspace.ui.*
import com.casaceram.workspace.ui.components.*
import com.casaceram.workspace.ui.theme.LocalSectionPalette
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors
import com.casaceram.workspace.util.ClientPrintManager
import com.casaceram.workspace.util.WorkspaceSystemActions
import kotlin.math.abs

@Composable
fun ClientsScreen(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onPreviewPhoto: (String, String) -> Unit
) {
  val context = LocalContext.current
  var showClientForm by remember { mutableStateOf(false) }
  var editingClient by remember { mutableStateOf<CreditClient?>(null) }
  var opTypeForSelected by remember { mutableStateOf<String?>(null) }
  var deletingClient by remember { mutableStateOf<CreditClient?>(null) }
  var deletingMovement by remember { mutableStateOf<ClientMovement?>(null) }
  var callingPhones by remember { mutableStateOf<List<PhoneContact>?>(null) }

  val selectedClient = ui.selectedClient

  if (selectedClient != null) {
    BackHandler { vm.selectClient(null) }
    ClientDetailView(
      client = selectedClient,
      ledger = ui.selectedClientLedger,
      onBack = { vm.selectClient(null) },
      onEdit = { editingClient = selectedClient; showClientForm = true },
      onDelete = { deletingClient = selectedClient },
      onCall = {
        val phones = selectedClient.allPhones
        if (phones.size == 1) WorkspaceSystemActions.dialPhone(context, phones.first().number)
        else if (phones.size > 1) callingPhones = phones
        else vm.showToast("Aucun téléphone enregistré.")
      },
      onNewVersement = { opTypeForSelected = "versement" },
      onNewBon = { opTypeForSelected = "marchandise" },
      onPrintStatement = {
        val ok = ClientPrintManager.printClientStatementA4(context, selectedClient, ui.selectedClientLedger, ui.settings)
        if (!ok) vm.showToast("Erreur lors de l'impression.")
      },
      onPrintRowReceipt = { row ->
        val summary = ClientOperationSummary(selectedClient, row.movement, row.balanceBefore, row.balanceAfter)
        val ok = ClientPrintManager.printOperationReceipt(context, summary, ui.settings)
        if (!ok) vm.showToast("Erreur lors de l'impression.")
      },
      onDeleteMovement = { deletingMovement = it },
      onPreviewPhoto = onPreviewPhoto
    )
  } else {
    ClientListView(
      ui = ui,
      vm = vm,
      onAddClient = { editingClient = null; showClientForm = true },
      onSelectClient = { vm.selectClient(it.id) }
    )
  }

  if (showClientForm) {
    ClientFormDialog(
      editing = editingClient,
      onSave = { id, nom, ch, p1, l1, p2, l2, p3, l3, adr, notes, init ->
        vm.saveClient(id, nom, ch, p1, l1, p2, l2, p3, l3, adr, notes, init)
      },
      onDismiss = { showClientForm = false; editingClient = null }
    )
  }

  val activeOp = opTypeForSelected
  if (activeOp != null && selectedClient != null) {
    ClientOperationDialog(
      client = selectedClient,
      operationType = activeOp,
      onPreviewPhoto = { path -> onPreviewPhoto(path, "Bon ${selectedClient.nom}") },
      onConfirm = { amount, paidNow, ref, note, photo ->
        vm.recordClientOperation(selectedClient.id, activeOp, amount, paidNow, ref, note, photo)
      },
      onDismiss = { opTypeForSelected = null }
    )
  }

  ui.pendingClientReceipt?.let { summary ->
    ClientOperationReceiptDialog(
      summary = summary,
      defaultPaper = ui.settings.clientPaperFormat,
      onPrint = { fmt ->
        val ok = ClientPrintManager.printOperationReceipt(context, summary, ui.settings, fmt)
        if (!ok) vm.showToast("Impossible d'imprimer le reçu.")
      },
      onDismiss = { vm.dismissClientReceipt() }
    )
  }

  callingPhones?.let { phones ->
    PhonePickerDialog(
      title = "Appeler le client",
      phones = phones,
      actionLabel = "Appeler",
      onSelect = { WorkspaceSystemActions.dialPhone(context, it.number); callingPhones = null },
      onDismiss = { callingPhones = null }
    )
  }

  deletingClient?.let { c ->
    ConfirmDeleteDialog(
      title = "Supprimer ${c.nom} ?",
      message = "L'historique des bons et les photos associées seront supprimés définitivement.",
      onConfirm = { vm.deleteClient(c.id); deletingClient = null },
      onDismiss = { deletingClient = null }
    )
  }

  deletingMovement?.let { mv ->
    ConfirmDeleteDialog(
      title = "Supprimer cette opération ?",
      message = "Le solde du client sera automatiquement recalculé (${formatDa(mv.amount)}).",
      onConfirm = { vm.deleteClientMovement(mv.id); deletingMovement = null },
      onDismiss = { deletingMovement = null }
    )
  }
}

@Composable
private fun ClientListView(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onAddClient: () -> Unit,
  onSelectClient: (CreditClient) -> Unit
) {
  val palette = LocalSectionPalette.current
  val totalCredit = remember(ui.clients) { round2(ui.clients.filter { it.soldeCredit > 0.005 }.sumOf { it.soldeCredit }) }
  val totalAdvances = remember(ui.clients) { round2(ui.clients.filter { it.soldeCredit < -0.005 }.sumOf { abs(it.soldeCredit) }) }

  val filtered = remember(ui.clients, ui.clientSearch, ui.clientFilter, ui.clientSort) {
    val q = ui.clientSearch.trim().lowercase()
    val list = ui.clients.filter { c ->
      val matchQ = q.isBlank() ||
        c.nom.lowercase().contains(q) ||
        c.chantierOuProjet.lowercase().contains(q) ||
        c.primaryPhone.contains(q)
      val matchF = when (ui.clientFilter) {
        ClientFilter.ALL -> true
        ClientFilter.CREDIT -> c.soldeCredit > 0.005
        ClientFilter.ADVANCE -> c.soldeCredit < -0.005
        ClientFilter.SETTLED -> abs(c.soldeCredit) <= 0.005
      }
      matchQ && matchF
    }
    when (ui.clientSort) {
      ClientSort.CREDIT_DESC -> list.sortedByDescending { it.soldeCredit }
      ClientSort.NAME_ASC -> list.sortedBy { it.nom.lowercase() }
      ClientSort.RECENT -> list.sortedByDescending { it.lastMovementAt.ifBlank { it.createdAt } }
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    // KPI Hero Row with Red / Green LED Voyants
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = WorkspaceColors.NegativeBg,
          border = BorderStroke(1.2.dp, WorkspaceColors.Negative.copy(alpha = 0.45f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              VoyantDot(isRed = true)
              Text("CRÉDITS DUS", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Negative, fontWeight = FontWeight.Bold)
            }
            Text(formatDa(totalCredit), style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Negative)
          }
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = WorkspaceColors.PositiveBg,
          border = BorderStroke(1.2.dp, WorkspaceColors.Positive.copy(alpha = 0.45f)),
          modifier = Modifier.weight(1f)
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              VoyantDot(isRed = false)
              Text("AVANCES CLIENTS", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Positive, fontWeight = FontWeight.Bold)
            }
            Text(formatDa(totalAdvances), style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Positive)
          }
        }
      }
    }

    // Search + Add Button
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = ui.clientSearch,
          onValueChange = vm::setClientSearch,
          placeholder = { Text("Rechercher client ou chantier...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.weight(1f)
        )
        Button(
          onClick = onAddClient,
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.height(54.dp).testTag("add_client_btn")
        ) {
          Icon(Icons.Default.PersonAdd, contentDescription = "Nouveau client")
        }
      }
    }

    // Filters & Sort
    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        ClientFilter.entries.forEach { f ->
          FilterChip(
            selected = ui.clientFilter == f,
            onClick = { vm.setClientFilter(f) },
            label = { Text(f.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.chrome,
              selectedLabelColor = WorkspaceColors.OnChrome,
              containerColor = palette.card,
              labelColor = WorkspaceColors.InkMuted
            )
          )
        }
        Spacer(Modifier.width(4.dp))
        ClientSort.entries.forEach { s ->
          FilterChip(
            selected = ui.clientSort == s,
            onClick = { vm.setClientSort(s) },
            label = { Text(s.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.softBadge,
              selectedLabelColor = palette.chrome,
              containerColor = palette.card,
              labelColor = WorkspaceColors.InkMuted
            )
          )
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        WorkspaceEmptyCard(
          icon = Icons.Default.PeopleOutline,
          title = "Aucun client enregistré",
          subtitle = "Ajoutez vos clients à crédit ou en avance pour suivre leurs bons et versements."
        )
      }
    } else {
      items(filtered, key = { it.id }) { client ->
        val isRed = client.soldeCredit > 0.005
        val statusLabel = when {
          client.soldeCredit > 0.005 -> "Crédit dû"
          client.soldeCredit < -0.005 -> "Avance"
          else -> "Soldé ✓"
        }
        val amtText = when {
          client.soldeCredit > 0.005 -> formatDa(client.soldeCredit)
          client.soldeCredit < -0.005 -> formatDa(abs(client.soldeCredit))
          else -> "0 DA"
        }
        Surface(
          onClick = { onSelectClient(client) },
          shape = RoundedCornerShape(16.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth().testTag("client_card_${client.id}")
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(client.nom, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (client.chantierOuProjet.isNotBlank()) {
                Text(client.chantierOuProjet, style = MaterialTheme.typography.bodySmall, color = palette.accent)
              }
              if (client.primaryPhone.isNotBlank()) {
                Text(client.primaryPhone, style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
              }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                amtText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isRed) WorkspaceColors.Negative else WorkspaceColors.Positive
              )
              SoldeVoyantBadge(isRed = isRed, label = statusLabel)
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun ClientDetailView(
  client: CreditClient,
  ledger: List<ClientMovementWithBalance>,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onCall: () -> Unit,
  onNewVersement: () -> Unit,
  onNewBon: () -> Unit,
  onPrintStatement: () -> Unit,
  onPrintRowReceipt: (ClientMovementWithBalance) -> Unit,
  onDeleteMovement: (ClientMovement) -> Unit,
  onPreviewPhoto: (String, String) -> Unit
) {
  val palette = LocalSectionPalette.current
  val isRed = client.soldeCredit > 0.005

  LazyColumn(
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = WorkspaceColors.Ink)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(client.nom, style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
          if (client.chantierOuProjet.isNotBlank()) {
            Text(client.chantierOuProjet, style = MaterialTheme.typography.labelMedium, color = palette.accent)
          }
        }
        IconButton(onClick = onCall) { Icon(Icons.Default.Call, contentDescription = "Appeler", tint = palette.accent) }
        IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = WorkspaceColors.Ink) }
        IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative) }
      }
    }

    // Balance Summary Card with LED Voyant
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.chrome,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("SITUATION CLIENT", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.OnChromeMuted)
            SoldeVoyantBadge(
              isRed = isRed,
              label = when {
                client.soldeCredit > 0.005 -> "Crédit dû"
                client.soldeCredit < -0.005 -> "Avance"
                else -> "Soldé ✓"
              }
            )
          }
          Text(
            ClientPrintManager.formatClientSoldeLabel(client.soldeCredit),
            style = MaterialTheme.typography.headlineSmall,
            color = WorkspaceColors.OnChrome
          )
          Text(
            "Total marchandise prise : ${formatDa(client.totalMarchandise)} • ${ledger.size} mouvement(s)",
            style = MaterialTheme.typography.bodySmall,
            color = WorkspaceColors.OnChromeMuted
          )
          if (client.allPhones.isNotEmpty()) {
            Text(
              client.allPhones.joinToString(" • ") { "${it.label}: ${it.number}" },
              style = MaterialTheme.typography.labelSmall,
              color = WorkspaceColors.OnChromeMuted
            )
          }
        }
      }
    }

    // Primary Actions
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = onNewVersement,
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.Positive,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("client_versement_btn")
        ) { Text("+ Versement", fontWeight = FontWeight.Bold) }
        Button(
          onClick = onNewBon,
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.CaisseCopper,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("client_bon_btn")
        ) { Text("+ Bon Crédit", fontWeight = FontWeight.Bold) }
      }
    }

    item {
      OutlinedButton(
        onClick = onPrintStatement,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.chrome),
        modifier = Modifier.fillMaxWidth().height(46.dp)
      ) {
        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.chrome)
        Spacer(Modifier.width(6.dp))
        Text("Imprimer Relevé Client (A4)", color = palette.chrome)
      }
    }

    item {
      Text("Historique des opérations", style = MaterialTheme.typography.titleSmall, color = WorkspaceColors.InkMuted)
    }

    if (ledger.isEmpty()) {
      item {
        WorkspaceEmptyCard(
          icon = Icons.AutoMirrored.Filled.ReceiptLong,
          title = "Aucune opération",
          subtitle = "Enregistrez un versement/avance ou un bon marchandise avec photo."
        )
      }
    } else {
      items(ledger, key = { it.movement.id }) { row ->
        val mv = row.movement
        val isVers = mv.type == "versement"
        val rowRed = row.balanceAfter > 0.005
        Surface(
          shape = RoundedCornerShape(15.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              if (mv.photoPath.isNotBlank()) {
                SmallPhotoThumb(
                  photoPath = mv.photoPath,
                  onClick = { onPreviewPhoto(mv.photoPath, "Bon ${client.nom} ${mv.bonRef}") }
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  if (isVers) "Versement / Avance" else "Bon Marchandise ${if (mv.bonRef.isNotBlank()) "#${mv.bonRef}" else ""}",
                  style = MaterialTheme.typography.titleSmall,
                  color = if (isVers) WorkspaceColors.Positive else WorkspaceColors.CaisseCopper
                )
                Text(formatShortDate(mv.createdAt), style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
                if (mv.paidNow > 0) {
                  Text("Payé comptant : ${formatDa(mv.paidNow)}", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Positive)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                  VoyantDot(isRed = rowRed)
                  Text(
                    "Solde : ${ClientPrintManager.formatClientSoldeLabel(row.balanceAfter)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rowRed) WorkspaceColors.Negative else WorkspaceColors.Positive,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
              Text(
                (if (isVers) "- " else "+ ") + formatDa(mv.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isVers) WorkspaceColors.Positive else WorkspaceColors.Negative
              )
            }
            if (mv.note.isNotBlank()) {
              Text(mv.note, style = MaterialTheme.typography.bodySmall, color = WorkspaceColors.InkMuted)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              TextButton(onClick = { onPrintRowReceipt(row) }) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.chrome)
                Spacer(Modifier.width(4.dp))
                Text("Reçu", color = palette.chrome)
              }
              IconButton(onClick = { onDeleteMovement(mv) }) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative, modifier = Modifier.size(20.dp))
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(16.dp)) }
  }
}
