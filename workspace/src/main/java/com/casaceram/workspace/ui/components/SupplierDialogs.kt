package com.casaceram.workspace.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.workspace.data.*
import com.casaceram.workspace.ui.theme.LocalSectionPalette
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors
import com.casaceram.workspace.util.PhotoFolder
import com.casaceram.workspace.util.SupplierExportManager

@Composable
fun SupplierFormDialog(
  editing: Supplier? = null,
  onSave: (
    existingId: String?,
    nom: String,
    usine: String,
    phone1: String, label1: String,
    phone2: String, label2: String,
    phone3: String, label3: String,
    adresse: String,
    notes: String,
    initialDette: Double?
  ) -> Unit,
  onDismiss: () -> Unit
) {
  var nom by remember { mutableStateOf(editing?.nom ?: "") }
  var usine by remember { mutableStateOf(editing?.usineRepresentee ?: "") }
  var phone1 by remember { mutableStateOf(editing?.telephone ?: "") }
  var label1 by remember { mutableStateOf(editing?.telephoneLabel ?: "Commercial") }
  var phone2 by remember { mutableStateOf(editing?.telephone2 ?: "") }
  var label2 by remember { mutableStateOf(editing?.telephone2Label ?: "") }
  var phone3 by remember { mutableStateOf(editing?.telephone3 ?: "") }
  var label3 by remember { mutableStateOf(editing?.telephone3Label ?: "") }
  var adresse by remember { mutableStateOf(editing?.adresse ?: "") }
  var notes by remember { mutableStateOf(editing?.notes ?: "") }
  var initialDetteText by remember { mutableStateOf("") }
  var initialIsAdvance by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = WorkspaceColors.Card,
      border = BorderStroke(1.dp, WorkspaceColors.Border),
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .widthIn(max = 540.dp)
        .heightIn(max = 750.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            if (editing == null) "Nouveau Fournisseur / Usine" else "Modifier Fournisseur",
            style = MaterialTheme.typography.titleLarge,
            color = WorkspaceColors.Ink
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = WorkspaceColors.InkMuted)
          }
        }

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = usine,
            onValueChange = { usine = it },
            label = { Text("Nom de l'usine (ex: Ceram Décor, Nova...)") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = nom,
            onValueChange = { nom = it },
            label = { Text("Nom du Fournisseur / Contact") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            "Un seul des deux suffit (nom de l'usine ou nom du fournisseur).",
            style = MaterialTheme.typography.labelSmall,
            color = LocalSectionPalette.current.accent
          )

          Text("Contacts téléphoniques (jusqu'à 3 numéros)", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
          PhoneInputRow(phone1, { phone1 = it }, label1, { label1 = it }, "Téléphone 1", "Rôle (Patron, Commercial...)")
          PhoneInputRow(phone2, { phone2 = it }, label2, { label2 = it }, "Téléphone 2", "Rôle 2 (Comptable, Chauffeur...)")
          PhoneInputRow(phone3, { phone3 = it }, label3, { label3 = it }, "Téléphone 3", "Rôle 3")

          OutlinedTextField(
            value = adresse,
            onValueChange = { adresse = it },
            label = { Text("Adresse / Ville") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            minLines = 2,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )

          if (editing == null) {
            Text("Solde initial (optionnel)", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !initialIsAdvance,
                onClick = { initialIsAdvance = false },
                label = { Text("Dette à payer") },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.NegativeBg,
                  selectedLabelColor = WorkspaceColors.Negative,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.InkMuted
                )
              )
              FilterChip(
                selected = initialIsAdvance,
                onClick = { initialIsAdvance = true },
                label = { Text("Notre avance") },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.PositiveBg,
                  selectedLabelColor = WorkspaceColors.Positive,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.InkMuted
                )
              )
            }
            OutlinedTextField(
              value = initialDetteText,
              onValueChange = { initialDetteText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
              label = { Text("Montant initial (DA)") },
              singleLine = true,
              colors = workspaceFieldColors(),
              modifier = Modifier.fillMaxWidth()
            )
          }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
            Text("Annuler", color = WorkspaceColors.InkMuted)
          }
          Button(
            onClick = {
              val rawInit = initialDetteText.replace(',', '.').toDoubleOrNull() ?: 0.0
              val signedInit = if (editing == null) (if (initialIsAdvance) -rawInit else rawInit) else null
              onSave(editing?.id, nom, usine, phone1, label1, phone2, label2, phone3, label3, adresse, notes, signedInit)
              onDismiss()
            },
            enabled = nom.trim().isNotBlank() || usine.trim().isNotBlank(),
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.SupplierAccent,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_supplier_btn")
          ) { Text("Enregistrer", fontWeight = FontWeight.Bold) }
        }
      }
    }
  }
}

@Composable
fun SupplierOperationDialog(
  supplier: Supplier,
  operationType: String, // "versement" or "chargement"
  onPreviewPhoto: (String) -> Unit,
  onConfirm: (amount: Double, paidNow: Double, reference: String, note: String, photoPath: String) -> Unit,
  onDismiss: () -> Unit
) {
  val isVersement = operationType == "versement"
  var amountText by remember { mutableStateOf("") }
  var paidNowText by remember { mutableStateOf("") }
  var reference by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var photoPath by remember { mutableStateOf("") }

  val amount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val paidNow = if (isVersement) 0.0 else (paidNowText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, amount)
  val projectedDette = round2(supplier.soldeDette + if (isVersement) -amount else (amount - paidNow))

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = WorkspaceColors.Card,
      border = BorderStroke(1.dp, WorkspaceColors.Border),
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .widthIn(max = 540.dp)
        .heightIn(max = 760.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              if (isVersement) "Versement Fournisseur" else "Nouveau Chargement / Facture",
              style = MaterialTheme.typography.titleLarge,
              color = WorkspaceColors.Ink
            )
            Text(
              supplier.nom + (if (supplier.usineRepresentee.isNotBlank()) " • ${supplier.usineRepresentee}" else ""),
              style = MaterialTheme.typography.labelMedium,
              color = WorkspaceColors.SupplierAccent
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = WorkspaceColors.InkMuted)
          }
        }

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isVersement) WorkspaceColors.PositiveBg else WorkspaceColors.SupplierSoft,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                if (isVersement) "Montant versé" else "Montant du Chargement / Facture",
                style = MaterialTheme.typography.labelSmall,
                color = WorkspaceColors.InkMuted
              )
              Text(
                formatDa(amount),
                style = MaterialTheme.typography.headlineSmall,
                color = if (isVersement) WorkspaceColors.Positive else WorkspaceColors.SupplierAccent
              )
              Text(
                "Situation après opération : ${SupplierExportManager.formatSupplierDetteLabel(projectedDette)}",
                style = MaterialTheme.typography.labelMedium,
                color = WorkspaceColors.Ink
              )
            }
          }

          WorkspaceNumericKeypad(valueText = amountText, onValueChange = { amountText = it })

          if (!isVersement) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text("N° Facture / BL") },
                singleLine = true,
                colors = workspaceFieldColors(),
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = paidNowText,
                onValueChange = { paidNowText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                label = { Text("Versé comptant (DA)") },
                singleLine = true,
                colors = workspaceFieldColors(),
                modifier = Modifier.weight(1.2f)
              )
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note / Détails chargement") },
            minLines = 2,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )

          PhotoAttachCard(
            title = if (isVersement) "Photo du reçu / virement (optionnel)" else "Photo de la Facture ou Bon de Livraison",
            folder = PhotoFolder.FOURNISSEURS,
            photoPath = photoPath,
            onPhotoChanged = { photoPath = it },
            onPreviewClick = onPreviewPhoto
          )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
            Text("Annuler", color = WorkspaceColors.InkMuted)
          }
          Button(
            onClick = {
              onConfirm(amount, paidNow, reference, note, photoPath)
              onDismiss()
            },
            enabled = amount > 0.0,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isVersement) WorkspaceColors.Positive else WorkspaceColors.SupplierAccent,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("confirm_supplier_op_btn")
          ) { Text("Valider", fontWeight = FontWeight.Bold) }
        }
      }
    }
  }
}

@Composable
fun SupplierOperationReceiptDialog(
  receipt: SupplierOperationReceipt,
  onShareReceipt: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = WorkspaceColors.Card,
    title = {
      Text(
        if (receipt.movement.type == "versement") "Versement enregistré ✓" else "Chargement enregistré ✓",
        color = WorkspaceColors.Positive
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(receipt.supplier.nom, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink)
        if (receipt.supplier.usineRepresentee.isNotBlank()) {
          Text("Usine : ${receipt.supplier.usineRepresentee}", style = MaterialTheme.typography.bodySmall, color = WorkspaceColors.SupplierAccent)
        }
        Text("Ancien solde : ${SupplierExportManager.formatSupplierDetteLabel(receipt.previousDette)}", color = WorkspaceColors.InkMuted)
        Text("Montant : ${formatDa(receipt.movement.amount)}", fontWeight = FontWeight.Bold, color = WorkspaceColors.Ink)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = WorkspaceColors.SurfaceAlt,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            "Nouveau solde : ${SupplierExportManager.formatSupplierDetteLabel(receipt.newDette)}",
            style = MaterialTheme.typography.titleSmall,
            color = WorkspaceColors.Ink,
            modifier = Modifier.padding(10.dp)
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onShareReceipt(); onDismiss() },
        colors = ButtonDefaults.buttonColors(
          containerColor = WorkspaceColors.SupplierAccent,
          contentColor = WorkspaceColors.OnChrome
        )
      ) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Partager Reçu")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Fermer", color = WorkspaceColors.InkMuted) }
    }
  )
}
