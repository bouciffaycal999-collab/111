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
import com.casaceram.workspace.util.SupplierExportManager
import com.casaceram.workspace.util.WorkspaceSystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

@Composable
fun FournisseursScreen(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onPreviewPhoto: (String, String, (() -> Unit)?) -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showSupplierForm by remember { mutableStateOf(false) }
  var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
  var opTypeForSelected by remember { mutableStateOf<String?>(null) }
  var deletingSupplier by remember { mutableStateOf<Supplier?>(null) }
  var deletingMovement by remember { mutableStateOf<SupplierMovement?>(null) }
  var phonePickerState by remember { mutableStateOf<Pair<String, Pair<List<PhoneContact>, (PhoneContact) -> Unit>>?>(null) }

  val selectedSupplier = ui.selectedSupplier

  fun pickPhoneOrExecute(supplier: Supplier, title: String, action: (String?) -> Unit) {
    val phones = supplier.allPhones
    when {
      phones.isEmpty() -> action(ui.settings.ownerWhatsAppPhone.takeIf { it.isNotBlank() })
      phones.size == 1 -> action(phones.first().number)
      else -> phonePickerState = title to (phones to { contact ->
        phonePickerState = null
        action(contact.number)
      })
    }
  }

  if (selectedSupplier != null) {
    BackHandler { vm.selectSupplier(null) }
    SupplierDetailView(
      supplier = selectedSupplier,
      ledger = ui.selectedSupplierLedger,
      onBack = { vm.selectSupplier(null) },
      onEdit = { editingSupplier = selectedSupplier; showSupplierForm = true },
      onDelete = { deletingSupplier = selectedSupplier },
      onCall = {
        val phones = selectedSupplier.allPhones
        if (phones.isEmpty()) vm.showToast("Aucun numéro enregistré.")
        else if (phones.size == 1) WorkspaceSystemActions.dialPhone(context, phones.first().number)
        else phonePickerState = "Appeler ${selectedSupplier.displayTitle}" to (phones to { contact ->
          phonePickerState = null
          WorkspaceSystemActions.dialPhone(context, contact.number)
        })
      },
      onNewVersement = { opTypeForSelected = "versement" },
      onNewChargement = { opTypeForSelected = "chargement" },
      onSharePdfStatement = {
        pickPhoneOrExecute(selectedSupplier, "Envoyer Relevé PDF") { phone ->
          scope.launch {
            val file = withContext(Dispatchers.IO) {
              SupplierExportManager.generateCumulativePdf(context, selectedSupplier, ui.selectedSupplierLedger, ui.settings)
            }
            if (file != null) {
              SupplierExportManager.shareFileViaWhatsAppOrChooser(
                context,
                file,
                "application/pdf",
                "Relevé Fournisseur ${selectedSupplier.displayTitle} — ${SupplierExportManager.formatSupplierDetteLabel(selectedSupplier.soldeDette)}",
                phone
              )
            } else {
              vm.showToast("Erreur lors de la génération du PDF.")
            }
          }
        }
      },
      onShareRowReceipt = { row ->
        pickPhoneOrExecute(selectedSupplier, "Partager Reçu") { phone ->
          scope.launch {
            val receipt = SupplierOperationReceipt(selectedSupplier, row.movement, row.balanceBefore, row.balanceAfter)
            val file = withContext(Dispatchers.IO) {
              SupplierExportManager.generateReceiptPng(context, receipt, ui.settings)
            }
            if (file != null) {
              SupplierExportManager.shareFileViaWhatsAppOrChooser(
                context,
                file,
                "image/png",
                "Reçu ${selectedSupplier.displayTitle} (${formatDa(row.movement.amount)})",
                phone
              )
            } else {
              vm.showToast("Erreur lors de la génération du reçu.")
            }
          }
        }
      },
      onDeleteMovement = { deletingMovement = it },
      onPreviewPhoto = { path, title ->
        onPreviewPhoto(path, title) {
          val file = File(path)
          if (file.exists()) {
            pickPhoneOrExecute(selectedSupplier, "Partager Facture / BL") { phone ->
              SupplierExportManager.shareFileViaWhatsAppOrChooser(context, file, "image/jpeg", title, phone)
            }
          }
        }
      }
    )
  } else {
    SupplierListView(
      ui = ui,
      vm = vm,
      onAddSupplier = { editingSupplier = null; showSupplierForm = true },
      onSelectSupplier = { vm.selectSupplier(it.id) }
    )
  }

  if (showSupplierForm) {
    SupplierFormDialog(
      editing = editingSupplier,
      onSave = { id, nom, usine, p1, l1, p2, l2, p3, l3, adr, notes, init ->
        vm.saveSupplier(id, nom, usine, p1, l1, p2, l2, p3, l3, adr, notes, init)
      },
      onDismiss = { showSupplierForm = false; editingSupplier = null }
    )
  }

  val activeOp = opTypeForSelected
  if (activeOp != null && selectedSupplier != null) {
    SupplierOperationDialog(
      supplier = selectedSupplier,
      operationType = activeOp,
      onPreviewPhoto = { path -> onPreviewPhoto(path, "Facture / BL ${selectedSupplier.displayTitle}", null) },
      onConfirm = { amount, paidNow, ref, note, photo ->
        vm.recordSupplierOperation(selectedSupplier.id, activeOp, amount, paidNow, ref, note, photo)
      },
      onDismiss = { opTypeForSelected = null }
    )
  }

  ui.pendingSupplierReceipt?.let { receipt ->
    SupplierOperationReceiptDialog(
      receipt = receipt,
      onShareReceipt = {
        pickPhoneOrExecute(receipt.supplier, "Partager Reçu") { phone ->
          scope.launch {
            val file = withContext(Dispatchers.IO) {
              SupplierExportManager.generateReceiptPng(context, receipt, ui.settings)
            }
            if (file != null) {
              SupplierExportManager.shareFileViaWhatsAppOrChooser(
                context,
                file,
                "image/png",
                "Reçu ${receipt.supplier.displayTitle} • Nouveau solde : ${SupplierExportManager.formatSupplierDetteLabel(receipt.newDette)}",
                phone
              )
            }
          }
        }
      },
      onDismiss = { vm.dismissSupplierReceipt() }
    )
  }

  phonePickerState?.let { (title, pair) ->
    PhonePickerDialog(
      title = title,
      phones = pair.first,
      actionLabel = "Choisir",
      onSelect = pair.second,
      onDismiss = { phonePickerState = null }
    )
  }

  deletingSupplier?.let { s ->
    ConfirmDeleteDialog(
      title = "Supprimer ${s.displayTitle} ?",
      message = "Tous les chargements, versements et photos de factures de ce fournisseur seront supprimés.",
      onConfirm = { vm.deleteSupplier(s.id); deletingSupplier = null },
      onDismiss = { deletingSupplier = null }
    )
  }

  deletingMovement?.let { mv ->
    ConfirmDeleteDialog(
      title = "Supprimer ce mouvement ?",
      message = "Le solde du fournisseur sera automatiquement recalculé (${formatDa(mv.amount)}).",
      onConfirm = { vm.deleteSupplierMovement(mv.id); deletingMovement = null },
      onDismiss = { deletingMovement = null }
    )
  }
}

@Composable
private fun SupplierListView(
  ui: WorkspaceUiState,
  vm: WorkspaceViewModel,
  onAddSupplier: () -> Unit,
  onSelectSupplier: (Supplier) -> Unit
) {
  val palette = LocalSectionPalette.current
  val totalDebts = remember(ui.suppliers) { round2(ui.suppliers.filter { it.soldeDette > 0.005 }.sumOf { it.soldeDette }) }
  val totalAdvances = remember(ui.suppliers) { round2(ui.suppliers.filter { it.soldeDette < -0.005 }.sumOf { abs(it.soldeDette) }) }

  val filtered = remember(ui.suppliers, ui.supplierSearch, ui.supplierFilter, ui.supplierSort) {
    val q = ui.supplierSearch.trim().lowercase()
    val list = ui.suppliers.filter { s ->
      val matchQ = q.isBlank() ||
        s.displayTitle.lowercase().contains(q) ||
        s.usineRepresentee.lowercase().contains(q) ||
        s.primaryPhone.contains(q)
      val matchF = when (ui.supplierFilter) {
        SupplierFilter.ALL -> true
        SupplierFilter.DEBT -> s.soldeDette > 0.005
        SupplierFilter.ADVANCE -> s.soldeDette < -0.005
        SupplierFilter.SETTLED -> abs(s.soldeDette) <= 0.005
      }
      matchQ && matchF
    }
    when (ui.supplierSort) {
      SupplierSort.DEBT_DESC -> list.sortedByDescending { it.soldeDette }
      SupplierSort.NAME_ASC -> list.sortedBy { it.displayTitle.lowercase() }
      SupplierSort.RECENT -> list.sortedByDescending { it.lastMovementAt.ifBlank { it.createdAt } }
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize()
  ) {
    // KPI Hero Cards with Red / Green LED Voyants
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
              Text("DETTES USINES", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Negative, fontWeight = FontWeight.Bold)
            }
            Text(formatDa(totalDebts), style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Negative)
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
              Text("NOS AVANCES", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Positive, fontWeight = FontWeight.Bold)
            }
            Text(formatDa(totalAdvances), style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Positive)
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = ui.supplierSearch,
          onValueChange = vm::setSupplierSearch,
          placeholder = { Text("Rechercher fournisseur ou usine...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.weight(1f)
        )
        Button(
          onClick = onAddSupplier,
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.height(54.dp).testTag("add_supplier_btn")
        ) {
          Icon(Icons.Default.AddBusiness, contentDescription = "Nouveau fournisseur")
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        SupplierFilter.entries.forEach { f ->
          FilterChip(
            selected = ui.supplierFilter == f,
            onClick = { vm.setSupplierFilter(f) },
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
        SupplierSort.entries.forEach { s ->
          FilterChip(
            selected = ui.supplierSort == s,
            onClick = { vm.setSupplierSort(s) },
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
          icon = Icons.Default.Factory,
          title = "Aucun fournisseur enregistré",
          subtitle = "Ajoutez le nom d'une usine ou d'un fournisseur (un seul suffit) avec jusqu'à 3 numéros."
        )
      }
    } else {
      items(filtered, key = { it.id }) { supplier ->
        val isRed = supplier.soldeDette > 0.005
        val statusLabel = when {
          supplier.soldeDette > 0.005 -> "Dette"
          supplier.soldeDette < -0.005 -> "Avance"
          else -> "Soldé ✓"
        }
        val amtText = when {
          supplier.soldeDette > 0.005 -> formatDa(supplier.soldeDette)
          supplier.soldeDette < -0.005 -> formatDa(abs(supplier.soldeDette))
          else -> "0 DA"
        }

        Surface(
          onClick = { onSelectSupplier(supplier) },
          shape = RoundedCornerShape(16.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.border),
          modifier = Modifier.fillMaxWidth().testTag("supplier_card_${supplier.id}")
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              if (supplier.displaySubtitle.isNotBlank()) {
                Surface(shape = RoundedCornerShape(6.dp), color = palette.softBadge) {
                  Text(
                    supplier.displaySubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.chrome,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
              Text(supplier.displayTitle, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (supplier.allPhones.isNotEmpty()) {
                Text(
                  "${supplier.primaryPhone}" + if (supplier.allPhones.size > 1) " (+${supplier.allPhones.size - 1})" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = WorkspaceColors.InkMuted
                )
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
private fun SupplierDetailView(
  supplier: Supplier,
  ledger: List<SupplierMovementWithBalance>,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onCall: () -> Unit,
  onNewVersement: () -> Unit,
  onNewChargement: () -> Unit,
  onSharePdfStatement: () -> Unit,
  onShareRowReceipt: (SupplierMovementWithBalance) -> Unit,
  onDeleteMovement: (SupplierMovement) -> Unit,
  onPreviewPhoto: (String, String) -> Unit
) {
  val palette = LocalSectionPalette.current
  val isRed = supplier.soldeDette > 0.005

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
          Text(supplier.displayTitle, style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
          if (supplier.displaySubtitle.isNotBlank()) {
            Text("Usine : ${supplier.displaySubtitle}", style = MaterialTheme.typography.labelMedium, color = palette.accent)
          }
        }
        IconButton(onClick = onCall) { Icon(Icons.Default.Call, contentDescription = "Appeler", tint = palette.accent) }
        IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = WorkspaceColors.Ink) }
        IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = WorkspaceColors.Negative) }
      }
    }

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
            Text("SITUATION FOURNISSEUR", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.OnChromeMuted)
            SoldeVoyantBadge(
              isRed = isRed,
              label = when {
                supplier.soldeDette > 0.005 -> "Dette"
                supplier.soldeDette < -0.005 -> "Avance"
                else -> "Soldé ✓"
              }
            )
          }
          Text(
            SupplierExportManager.formatSupplierDetteLabel(supplier.soldeDette),
            style = MaterialTheme.typography.headlineSmall,
            color = WorkspaceColors.OnChrome
          )
          Text(
            "Total chargements : ${formatDa(supplier.totalAchats)} • ${ledger.size} mouvement(s)",
            style = MaterialTheme.typography.bodySmall,
            color = WorkspaceColors.OnChromeMuted
          )
          if (supplier.allPhones.isNotEmpty()) {
            Text(
              supplier.allPhones.joinToString(" • ") { "${it.label}: ${it.number}" },
              style = MaterialTheme.typography.labelSmall,
              color = WorkspaceColors.OnChromeMuted
            )
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = onNewVersement,
          colors = ButtonDefaults.buttonColors(
            containerColor = WorkspaceColors.Positive,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("supplier_versement_btn")
        ) { Text("+ Versement", fontWeight = FontWeight.Bold) }
        Button(
          onClick = onNewChargement,
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = WorkspaceColors.OnChrome
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("supplier_chargement_btn")
        ) { Text("+ Chargement", fontWeight = FontWeight.Bold) }
      }
    }

    item {
      OutlinedButton(
        onClick = onSharePdfStatement,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.accent),
        modifier = Modifier.fillMaxWidth().height(46.dp)
      ) {
        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
        Spacer(Modifier.width(6.dp))
        Text("Exporter / Envoyer Relevé PDF (WhatsApp)", color = palette.accent)
      }
    }

    item {
      Text("Historique des opérations", style = MaterialTheme.typography.titleSmall, color = WorkspaceColors.InkMuted)
    }

    if (ledger.isEmpty()) {
      item {
        WorkspaceEmptyCard(
          icon = Icons.Default.LocalShipping,
          title = "Aucune opération",
          subtitle = "Enregistrez un versement ou un chargement avec photo de la facture / BL."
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
                  onClick = { onPreviewPhoto(mv.photoPath, "Facture/BL ${supplier.displayTitle} ${mv.reference}") }
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  if (isVers) "Versement" else "Chargement ${if (mv.reference.isNotBlank()) "#${mv.reference}" else ""}",
                  style = MaterialTheme.typography.titleSmall,
                  color = if (isVers) WorkspaceColors.Positive else palette.accent
                )
                Text(formatShortDate(mv.createdAt), style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
                if (mv.paidNow > 0) {
                  Text("Versé comptant : ${formatDa(mv.paidNow)}", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.Positive)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                  VoyantDot(isRed = rowRed)
                  Text(
                    "Solde : ${SupplierExportManager.formatSupplierDetteLabel(row.balanceAfter)}",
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
              TextButton(onClick = { onShareRowReceipt(row) }) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                Spacer(Modifier.width(4.dp))
                Text("Reçu", color = palette.accent)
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
