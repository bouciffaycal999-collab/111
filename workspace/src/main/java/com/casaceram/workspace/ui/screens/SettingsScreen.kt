package com.casaceram.workspace.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.casaceram.workspace.data.*
import com.casaceram.workspace.ui.WorkspaceUiState
import com.casaceram.workspace.ui.WorkspaceViewModel
import com.casaceram.workspace.ui.components.ConfirmDeleteDialog
import com.casaceram.workspace.ui.components.StoreFormDialog
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors

@Composable
fun SettingsScreen(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel
) {
  var companyName by remember(ui.settings.companyName) { mutableStateOf(ui.settings.companyName) }
  var companyPhone by remember(ui.settings.companyPhone) { mutableStateOf(ui.settings.companyPhone) }
  var companyAddress by remember(ui.settings.companyAddress) { mutableStateOf(ui.settings.companyAddress) }
  var ownerWhatsApp by remember(ui.settings.ownerWhatsAppPhone) { mutableStateOf(ui.settings.ownerWhatsAppPhone) }
  var paperFormat by remember(ui.settings.clientPaperFormat) { mutableStateOf(ui.settings.clientPaperFormat) }

  var showPinDialog by remember { mutableStateOf(false) }
  var showStoreDialog by remember { mutableStateOf(false) }
  var editingStore by remember { mutableStateOf<StoreInfo?>(null) }
  var deletingStore by remember { mutableStateOf<StoreInfo?>(null) }

  val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) vm.importBackupFromUri(uri)
  }

  LazyColumn(
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    // 1. Workspace Summary Banner
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.Chrome,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("WORKSPACE • COFFRE PRIVÉ", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.GoldAccent)
          Text(
            "${ui.stores.size} Showrooms • ${ui.bons.size} Bons • ${ui.clients.size} Clients • ${ui.suppliers.size} Fournisseurs • ${ui.deliveryNotes.count { !it.isDelivered }} À livrer",
            style = MaterialTheme.typography.titleMedium,
            color = WorkspaceColors.OnChrome
          )
          Text(
            "Toutes les données sont stockées localement sur votre téléphone.",
            style = MaterialTheme.typography.bodySmall,
            color = WorkspaceColors.OnChromeMuted
          )
        }
      }
    }

    // 2. PIN Security Card
    item {
      SettingsSectionCard(title = "Sécurité PIN Privé", icon = Icons.Default.Lock) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              if (ui.settings.pinEnabled) "Verrouillage PIN activé" else "Verrouillage PIN désactivé",
              style = MaterialTheme.typography.titleSmall,
              color = if (ui.settings.pinEnabled) WorkspaceColors.Positive else WorkspaceColors.InkMuted
            )
            Text(
              "Protégez l'accès à Caisse, Clients et Fournisseurs par un code à 4 chiffres.",
              style = MaterialTheme.typography.bodySmall,
              color = WorkspaceColors.InkMuted
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = { showPinDialog = true },
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.PrimaryTeal,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1f).height(46.dp).testTag("set_pin_btn")
          ) {
            Text(if (ui.settings.pinEnabled) "Changer PIN" else "Activer PIN")
          }
          if (ui.settings.pinEnabled) {
            OutlinedButton(
              onClick = vm::disablePin,
              modifier = Modifier.weight(1f).height(46.dp)
            ) { Text("Désactiver", color = WorkspaceColors.Negative) }
          }
        }
      }
    }

    // 3. Showrooms Manager
    item {
      SettingsSectionCard(title = "Showrooms / Magasins (Caisse)", icon = Icons.Default.Storefront) {
        ui.stores.forEach { st ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = WorkspaceColors.SurfaceAlt,
            border = BorderStroke(1.dp, WorkspaceColors.Border),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(st.name, style = MaterialTheme.typography.titleSmall, color = WorkspaceColors.Ink)
                if (st.managerOrNote.isNotBlank()) {
                  Text(st.managerOrNote, style = MaterialTheme.typography.bodySmall, color = WorkspaceColors.InkMuted)
                }
              }
              IconButton(onClick = { editingStore = st; showStoreDialog = true }) {
                Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = WorkspaceColors.PrimaryTeal)
              }
              if (ui.stores.size > 1) {
                IconButton(onClick = { deletingStore = st }) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative)
                }
              }
            }
          }
        }
        FilledTonalButton(
          onClick = { editingStore = null; showStoreDialog = true },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = WorkspaceColors.CaisseSoft,
            contentColor = WorkspaceColors.Ink
          ),
          modifier = Modifier.fillMaxWidth().height(46.dp).testTag("add_store_btn")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ajouter un Showroom")
        }
      }
    }

    // 4. Company / Depot Profile & Receipt Format
    item {
      SettingsSectionCard(title = "Profil Dépôt & Impressions", icon = Icons.Default.Business) {
        OutlinedTextField(
          value = companyName,
          onValueChange = { companyName = it },
          label = { Text("Nom affiché sur reçus & rapports") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = companyPhone,
          onValueChange = { companyPhone = it },
          label = { Text("Téléphone Dépôt") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = companyAddress,
          onValueChange = { companyAddress = it },
          label = { Text("Adresse") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = ownerWhatsApp,
          onValueChange = { ownerWhatsApp = it },
          label = { Text("Votre N° WhatsApp (secours Fournisseurs)") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )

        Text("Format par défaut des reçus Clients", style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.InkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ReceiptPaperFormat.entries.forEach { fmt ->
            FilterChip(
              selected = paperFormat == fmt,
              onClick = { paperFormat = fmt },
              label = { Text(fmt.label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = WorkspaceColors.Chrome,
                selectedLabelColor = WorkspaceColors.OnChrome,
                containerColor = WorkspaceColors.SurfaceAlt,
                labelColor = WorkspaceColors.Ink
              )
            )
          }
        }

        Button(
          onClick = { vm.saveSettings(companyName, companyPhone, companyAddress, ownerWhatsApp, paperFormat) },
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.Chrome,
            contentColor = WorkspaceColors.OnChrome
          ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_settings_btn")
        ) {
          Text("Enregistrer le profil", fontWeight = FontWeight.Bold)
        }
      }
    }

    // 5. Unified Backup & Smart Legacy Import
    item {
      SettingsSectionCard(title = "Sauvegarde & Restauration JSON", icon = Icons.Default.CloudDone) {
        Text(
          "Exportez tout Workspace (Caisse, Clients, Fournisseurs) en un seul fichier JSON, ou importez une sauvegarde Workspace ou d'une ancienne app (Fournisseurs, Clients, Caisse).",
          style = MaterialTheme.typography.bodySmall,
          color = WorkspaceColors.InkMuted
        )
        if (ui.settings.lastBackupAt.isNotBlank()) {
          Text(
            "Dernière sauvegarde : ${formatShortDate(ui.settings.lastBackupAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = WorkspaceColors.Positive
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = vm::exportBackup,
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.PrimaryTeal,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_btn")
          ) {
            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Exporter")
          }
          FilledTonalButton(
            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = WorkspaceColors.SurfaceAlt,
              contentColor = WorkspaceColors.Ink
            ),
            modifier = Modifier.weight(1f).height(48.dp).testTag("import_backup_btn")
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Importer")
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }

  if (showPinDialog) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      containerColor = WorkspaceColors.Card,
      title = { Text("Définir le code PIN (4 chiffres)", color = WorkspaceColors.Ink) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = pin1,
            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = it },
            label = { Text("Nouveau PIN (4 chiffres)") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = pin2,
            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = it },
            label = { Text("Confirmer le PIN") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = { vm.setPin(pin1); showPinDialog = false },
          enabled = pin1.length == 4 && pin1 == pin2,
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.PrimaryTeal,
            contentColor = WorkspaceColors.OnChrome
          )
        ) { Text("Valider") }
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) { Text("Annuler", color = WorkspaceColors.InkMuted) }
      }
    )
  }

  if (showStoreDialog) {
    StoreFormDialog(
      editing = editingStore,
      onSave = vm::saveStore,
      onDismiss = { showStoreDialog = false; editingStore = null }
    )
  }

  deletingStore?.let { st ->
    ConfirmDeleteDialog(
      title = "Supprimer ${st.name} ?",
      message = "Tous les bons et ajustements liés à ce showroom seront supprimés.",
      onConfirm = { vm.deleteStore(st.id); deletingStore = null },
      onDismiss = { deletingStore = null }
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = WorkspaceColors.Card,
    border = BorderStroke(1.dp, WorkspaceColors.Border),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = WorkspaceColors.PrimaryTeal, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink)
      }
      content()
    }
  }
}
