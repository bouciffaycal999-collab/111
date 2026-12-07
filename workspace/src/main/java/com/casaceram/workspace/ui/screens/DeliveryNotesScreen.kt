package com.casaceram.workspace.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.workspace.data.DeliveryNote
import com.casaceram.workspace.data.formatShortDate
import com.casaceram.workspace.ui.WorkspaceUiState
import com.casaceram.workspace.ui.WorkspaceViewModel
import com.casaceram.workspace.ui.components.*
import com.casaceram.workspace.ui.theme.LocalSectionPalette
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors
import com.casaceram.workspace.util.WorkspaceSystemActions

@Composable
fun DeliveryNotesScreen(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel
) {
  val context = LocalContext.current
  val palette = LocalSectionPalette.current

  var showForm by remember { mutableStateOf(false) }
  var editingNote by remember { mutableStateOf<DeliveryNote?>(null) }
  var deletingNote by remember { mutableStateOf<DeliveryNote?>(null) }

  val pendingCount = remember(ui.deliveryNotes) { ui.deliveryNotes.count { !it.isDelivered } }
  val archivedCount = remember(ui.deliveryNotes) { ui.deliveryNotes.count { it.isDelivered } }

  val visibleNotes = remember(ui.deliveryNotes, ui.deliveryShowArchive, ui.deliverySearch) {
    val q = ui.deliverySearch.trim().lowercase()
    ui.deliveryNotes.filter { note ->
      note.isDelivered == ui.deliveryShowArchive &&
        (q.isBlank() ||
          note.clientName.lowercase().contains(q) ||
          note.phone.lowercase().contains(q) ||
          note.address.lowercase().contains(q) ||
          note.remainingItems.lowercase().contains(q) ||
          note.note.lowercase().contains(q))
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Segmented Toggle: À livrer vs Archives réglées
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Surface(
        onClick = { vm.setDeliveryShowArchive(false) },
        shape = RoundedCornerShape(14.dp),
        color = if (!ui.deliveryShowArchive) palette.chrome else palette.card,
        border = BorderStroke(1.dp, if (!ui.deliveryShowArchive) palette.chrome else palette.border),
        modifier = Modifier
          .weight(1f)
          .height(46.dp)
          .testTag("delivery_tab_pending")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          VoyantDot(isRed = pendingCount > 0)
          Spacer(Modifier.width(6.dp))
          Text(
            "À livrer ($pendingCount)",
            style = MaterialTheme.typography.labelLarge,
            color = if (!ui.deliveryShowArchive) WorkspaceColors.OnChrome else WorkspaceColors.Ink
          )
        }
      }

      Surface(
        onClick = { vm.setDeliveryShowArchive(true) },
        shape = RoundedCornerShape(14.dp),
        color = if (ui.deliveryShowArchive) palette.chrome else palette.card,
        border = BorderStroke(1.dp, if (ui.deliveryShowArchive) palette.chrome else palette.border),
        modifier = Modifier
          .weight(1f)
          .height(46.dp)
          .testTag("delivery_tab_archive")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          VoyantDot(isRed = false)
          Spacer(Modifier.width(6.dp))
          Text(
            "Archives ($archivedCount)",
            style = MaterialTheme.typography.labelLarge,
            color = if (ui.deliveryShowArchive) WorkspaceColors.OnChrome else WorkspaceColors.Ink
          )
        }
      }
    }

    // Search + Add Tile Button
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedTextField(
        value = ui.deliverySearch,
        onValueChange = vm::setDeliverySearch,
        placeholder = { Text("Client, tél, adresse, article...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        colors = workspaceFieldColors(),
        modifier = Modifier.weight(1f)
      )
      Button(
        onClick = { editingNote = null; showForm = true },
        colors = ButtonDefaults.buttonColors(
          containerColor = palette.accent,
          contentColor = WorkspaceColors.OnChrome
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .height(54.dp)
          .testTag("add_delivery_note_btn")
      ) {
        Icon(Icons.Default.Add, contentDescription = "Nouveau carreau")
        Spacer(Modifier.width(4.dp))
        Text("Note", fontWeight = FontWeight.Bold)
      }
    }

    Spacer(Modifier.height(10.dp))

    if (visibleNotes.isEmpty()) {
      Box(modifier = Modifier.padding(14.dp)) {
        WorkspaceEmptyCard(
          icon = if (ui.deliveryShowArchive) Icons.Default.Inventory else Icons.Default.CheckCircleOutline,
          title = if (ui.deliveryShowArchive) "Aucune archive réglée" else "Aucun reste à livrer",
          subtitle = if (ui.deliveryShowArchive) {
            "Dès que vous cochez un carreau récupéré par le client, il est conservé ici en archive."
          } else {
            "Appuyez sur « + Note » pour créer un petit carreau avec le client, téléphone, adresse et articles restants."
          }
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 165.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
      ) {
        items(visibleNotes, key = { it.id }) { item ->
          DeliveryNoteTileCard(
            note = item,
            onToggleSettled = { checked -> vm.setDeliveryNoteSettled(item.id, checked) },
            onCall = {
              if (item.phone.isNotBlank()) WorkspaceSystemActions.dialPhone(context, item.phone)
              else vm.showToast("Aucun numéro sur ce carreau.")
            },
            onEdit = { editingNote = item; showForm = true },
            onDelete = { deletingNote = item }
          )
        }
      }
    }
  }

  if (showForm) {
    DeliveryNoteFormDialog(
      editing = editingNote,
      onSave = { id, name, phone, address, items, extra ->
        vm.saveDeliveryNote(id, name, phone, address, items, extra)
      },
      onDismiss = { showForm = false; editingNote = null }
    )
  }

  deletingNote?.let { dn ->
    ConfirmDeleteDialog(
      title = "Supprimer cette note ?",
      message = "Client : ${dn.clientName}\nArticles : ${dn.remainingItems}",
      onConfirm = { vm.deleteDeliveryNote(dn.id); deletingNote = null },
      onDismiss = { deletingNote = null }
    )
  }
}

@Composable
private fun DeliveryNoteTileCard(
  note: DeliveryNote,
  onToggleSettled: (Boolean) -> Unit,
  onCall: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  val palette = LocalSectionPalette.current
  val topStripeColor = if (note.isDelivered) WorkspaceColors.Positive else palette.accent

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.card,
    border = BorderStroke(1.2.dp, if (note.isDelivered) WorkspaceColors.Positive.copy(alpha = 0.5f) else palette.border),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit)
      .testTag("delivery_tile_${note.id}")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Colored Top Strip with Voyant + Checkbox
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(topStripeColor)
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          VoyantDot(isRed = !note.isDelivered)
          Text(
            if (note.isDelivered) "Réglé ✓" else "À livrer",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = WorkspaceColors.OnChrome
          )
        }
        Checkbox(
          checked = note.isDelivered,
          onCheckedChange = onToggleSettled,
          colors = CheckboxDefaults.colors(
            checkedColor = WorkspaceColors.PositiveBg,
            uncheckedColor = WorkspaceColors.OnChrome,
            checkmarkColor = WorkspaceColors.Positive
          ),
          modifier = Modifier
            .size(26.dp)
            .testTag("delivery_check_${note.id}")
        )
      }

      Column(
        modifier = Modifier.padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        // Client Name
        Text(
          note.clientName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = WorkspaceColors.Ink,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )

        // Phone (tappable to dial)
        if (note.phone.isNotBlank()) {
          Surface(
            onClick = onCall,
            shape = RoundedCornerShape(8.dp),
            color = palette.softBadge
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(Icons.Default.Call, contentDescription = "Appeler", tint = palette.chrome, modifier = Modifier.size(13.dp))
              Text(
                note.phone,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = WorkspaceColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // Address
        if (note.address.isNotBlank()) {
          Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = WorkspaceColors.InkMuted, modifier = Modifier.size(14.dp))
            Text(
              note.address,
              style = MaterialTheme.typography.bodySmall,
              color = WorkspaceColors.InkMuted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Remaining Items Highlight Box
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = palette.surfaceAlt,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              "ARTICLES RESTANTS",
              style = MaterialTheme.typography.labelSmall,
              color = palette.chrome,
              fontWeight = FontWeight.Bold
            )
            Text(
              note.remainingItems,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = WorkspaceColors.Ink,
              maxLines = 4,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (note.note.isNotBlank()) {
          Text(
            note.note,
            style = MaterialTheme.typography.labelSmall,
            color = WorkspaceColors.InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Footer Date & Quick Actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            if (note.isDelivered && note.deliveredAt.isNotBlank()) "✓ ${formatShortDate(note.deliveredAt).take(10)}"
            else formatShortDate(note.createdAt).take(10),
            style = MaterialTheme.typography.labelSmall,
            color = if (note.isDelivered) WorkspaceColors.Positive else WorkspaceColors.InkMuted
          )
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(30.dp)
          ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative, modifier = Modifier.size(17.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun DeliveryNoteFormDialog(
  editing: DeliveryNote? = null,
  onSave: (existingId: String?, clientName: String, phone: String, address: String, remainingItems: String, note: String) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalSectionPalette.current
  var clientName by remember { mutableStateOf(editing?.clientName ?: "") }
  var phone by remember { mutableStateOf(editing?.phone ?: "") }
  var address by remember { mutableStateOf(editing?.address ?: "") }
  var remainingItems by remember { mutableStateOf(editing?.remainingItems ?: "") }
  var extraNote by remember { mutableStateOf(editing?.note ?: "") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = palette.card,
      border = BorderStroke(1.dp, palette.border),
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .widthIn(max = 520.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            if (editing == null) "Nouveau Carreau — Reste à Livrer" else "Modifier Carreau",
            style = MaterialTheme.typography.titleLarge,
            color = WorkspaceColors.Ink
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = WorkspaceColors.InkMuted)
          }
        }

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = clientName,
            onValueChange = { clientName = it },
            label = { Text("Nom du Client *") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Numéro de téléphone") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Adresse / Lieu de livraison") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = remainingItems,
            onValueChange = { remainingItems = it },
            label = { Text("Articles restant à livrer *") },
            placeholder = { Text("Ex: 4 cartons 60x60 blanc, 12 plinthes...") },
            minLines = 3,
            maxLines = 5,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = extraNote,
            onValueChange = { extraNote = it },
            label = { Text("Remarque supplémentaire (optionnel)") },
            minLines = 2,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
            Text("Annuler", color = WorkspaceColors.InkMuted)
          }
          Button(
            onClick = {
              onSave(editing?.id, clientName, phone, address, remainingItems, extraNote)
              onDismiss()
            },
            enabled = clientName.trim().isNotBlank() && remainingItems.trim().isNotBlank(),
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier
              .weight(1.4f)
              .height(48.dp)
              .testTag("save_delivery_note_btn")
          ) {
            Text("Enregistrer", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
