package com.casaceram.workspace.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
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
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.workspaceFieldColors
import com.casaceram.workspace.util.ClientPrintManager
import com.casaceram.workspace.util.PhotoFolder

@Composable
fun ClientFormDialog(
  editing: CreditClient? = null,
  onSave: (
    existingId: String?,
    nom: String,
    chantier: String,
    phone1: String, label1: String,
    phone2: String, label2: String,
    phone3: String, label3: String,
    adresse: String,
    notes: String,
    initialSolde: Double?
  ) -> Unit,
  onDismiss: () -> Unit
) {
  var nom by remember { mutableStateOf(editing?.nom ?: "") }
  var chantier by remember { mutableStateOf(editing?.chantierOuProjet ?: "") }
  var phone1 by remember { mutableStateOf(editing?.telephone ?: "") }
  var label1 by remember { mutableStateOf(editing?.telephoneLabel ?: "Principal") }
  var phone2 by remember { mutableStateOf(editing?.telephone2 ?: "") }
  var label2 by remember { mutableStateOf(editing?.telephone2Label ?: "") }
  var phone3 by remember { mutableStateOf(editing?.telephone3 ?: "") }
  var label3 by remember { mutableStateOf(editing?.telephone3Label ?: "") }
  var adresse by remember { mutableStateOf(editing?.adresse ?: "") }
  var notes by remember { mutableStateOf(editing?.notes ?: "") }
  var initialSoldeText by remember { mutableStateOf("") }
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
        .heightIn(max = 740.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            if (editing == null) "Nouveau Client Crédit" else "Modifier Client",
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
            value = nom,
            onValueChange = { nom = it },
            label = { Text("Nom du Client *") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = chantier,
            onValueChange = { chantier = it },
            label = { Text("Chantier / Projet (optionnel)") },
            singleLine = true,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )

          Text("Téléphones (jusqu'à 3 numéros)", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
          PhoneInputRow(phone1, { phone1 = it }, label1, { label1 = it }, "Téléphone 1", "Libellé")
          PhoneInputRow(phone2, { phone2 = it }, label2, { label2 = it }, "Téléphone 2", "Libellé 2")
          PhoneInputRow(phone3, { phone3 = it }, label3, { label3 = it }, "Téléphone 3", "Libellé 3")

          OutlinedTextField(
            value = adresse,
            onValueChange = { adresse = it },
            label = { Text("Adresse") },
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
                label = { Text("Crédit dû") },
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
                label = { Text("Avance client") },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.PositiveBg,
                  selectedLabelColor = WorkspaceColors.Positive,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.InkMuted
                )
              )
            }
            OutlinedTextField(
              value = initialSoldeText,
              onValueChange = { initialSoldeText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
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
              val rawInit = initialSoldeText.replace(',', '.').toDoubleOrNull() ?: 0.0
              val signedInit = if (editing == null) (if (initialIsAdvance) -rawInit else rawInit) else null
              onSave(editing?.id, nom, chantier, phone1, label1, phone2, label2, phone3, label3, adresse, notes, signedInit)
              onDismiss()
            },
            enabled = nom.trim().isNotBlank(),
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.ClientAccent,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_client_btn")
          ) { Text("Enregistrer", fontWeight = FontWeight.Bold) }
        }
      }
    }
  }
}

@Composable
fun PhoneInputRow(
  phone: String,
  onPhoneChange: (String) -> Unit,
  label: String,
  onLabelChange: (String) -> Unit,
  phoneHint: String,
  labelHint: String
) {
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = phone,
      onValueChange = onPhoneChange,
      label = { Text(phoneHint) },
      singleLine = true,
      colors = workspaceFieldColors(),
      modifier = Modifier.weight(1.3f)
    )
    OutlinedTextField(
      value = label,
      onValueChange = onLabelChange,
      label = { Text(labelHint) },
      singleLine = true,
      colors = workspaceFieldColors(),
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
fun ClientOperationDialog(
  client: CreditClient,
  operationType: String, // "versement" or "marchandise"
  onPreviewPhoto: (String) -> Unit,
  onConfirm: (amount: Double, paidNow: Double, bonRef: String, note: String, photoPath: String) -> Unit,
  onDismiss: () -> Unit
) {
  val isVersement = operationType == "versement"
  var amountText by remember { mutableStateOf("") }
  var paidNowText by remember { mutableStateOf("") }
  var bonRef by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var photoPath by remember { mutableStateOf("") }

  val amount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val paidNow = if (isVersement) 0.0 else (paidNowText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, amount)
  val projectedSolde = round2(client.soldeCredit + if (isVersement) -amount else (amount - paidNow))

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
              if (isVersement) "Versement / Avance Client" else "Bon Marchandise (Crédit)",
              style = MaterialTheme.typography.titleLarge,
              color = WorkspaceColors.Ink
            )
            Text(client.nom, style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.ClientAccent)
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
            color = if (isVersement) WorkspaceColors.PositiveBg else WorkspaceColors.NegativeBg,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                if (isVersement) "Montant reçu" else "Montant du Bon Marchandise",
                style = MaterialTheme.typography.labelSmall,
                color = WorkspaceColors.InkMuted
              )
              Text(
                formatDa(amount),
                style = MaterialTheme.typography.headlineSmall,
                color = if (isVersement) WorkspaceColors.Positive else WorkspaceColors.Negative
              )
              Text(
                "Solde après opération : ${ClientPrintManager.formatClientSoldeLabel(projectedSolde)}",
                style = MaterialTheme.typography.labelMedium,
                color = WorkspaceColors.Ink
              )
            }
          }

          WorkspaceNumericKeypad(valueText = amountText, onValueChange = { amountText = it })

          if (!isVersement) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = bonRef,
                onValueChange = { bonRef = it },
                label = { Text("N° Bon") },
                singleLine = true,
                colors = workspaceFieldColors(),
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = paidNowText,
                onValueChange = { paidNowText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                label = { Text("Payé sur place (DA)") },
                singleLine = true,
                colors = workspaceFieldColors(),
                modifier = Modifier.weight(1.2f)
              )
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note / Détails marchandise") },
            minLines = 2,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )

          PhotoAttachCard(
            title = if (isVersement) "Photo du reçu (optionnel)" else "Photo du Bon Marchandise",
            folder = PhotoFolder.CLIENTS,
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
              onConfirm(amount, paidNow, bonRef, note, photoPath)
              onDismiss()
            },
            enabled = amount > 0.0,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isVersement) WorkspaceColors.Positive else WorkspaceColors.ClientAccent,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("confirm_client_op_btn")
          ) { Text("Valider", fontWeight = FontWeight.Bold) }
        }
      }
    }
  }
}

@Composable
fun ClientOperationReceiptDialog(
  summary: ClientOperationSummary,
  defaultPaper: ReceiptPaperFormat,
  onPrint: (ReceiptPaperFormat) -> Unit,
  onDismiss: () -> Unit
) {
  var paper by remember { mutableStateOf(defaultPaper) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = WorkspaceColors.Card,
    title = {
      Text(
        if (summary.movement.type == "versement") "Versement enregistré ✓" else "Bon enregistré ✓",
        color = WorkspaceColors.Positive
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(summary.client.nom, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink)
        Text("Ancien solde : ${ClientPrintManager.formatClientSoldeLabel(summary.previousSolde)}", color = WorkspaceColors.InkMuted)
        Text("Montant : ${formatDa(summary.movement.amount)}", fontWeight = FontWeight.Bold, color = WorkspaceColors.Ink)
        if (summary.movement.paidNow > 0) {
          Text("Payé comptant : ${formatDa(summary.movement.paidNow)}", color = WorkspaceColors.InkMuted)
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = WorkspaceColors.SurfaceAlt,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            "Solde actuel : ${ClientPrintManager.formatClientSoldeLabel(summary.newSolde)}",
            style = MaterialTheme.typography.titleSmall,
            color = WorkspaceColors.Ink,
            modifier = Modifier.padding(10.dp)
          )
        }
        Text("Imprimer un reçu (optionnel) :", style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.InkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ReceiptPaperFormat.entries.forEach { fmt ->
            FilterChip(
              selected = paper == fmt,
              onClick = { paper = fmt },
              label = { Text(fmt.code) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = WorkspaceColors.Chrome,
                selectedLabelColor = WorkspaceColors.OnChrome,
                containerColor = WorkspaceColors.SurfaceAlt,
                labelColor = WorkspaceColors.Ink
              )
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onPrint(paper); onDismiss() },
        colors = ButtonDefaults.buttonColors(
          containerColor = WorkspaceColors.Chrome,
          contentColor = WorkspaceColors.OnChrome
        )
      ) {
        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Imprimer Reçu")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Fermer", color = WorkspaceColors.InkMuted) }
    }
  )
}
