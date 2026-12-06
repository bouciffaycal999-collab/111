package com.casaceram.workspace.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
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
import com.casaceram.workspace.util.PhotoFolder

@Composable
fun BonAchatFormDialog(
  stores: List<StoreInfo>,
  defaultStoreId: String,
  defaultDateKey: String,
  editingBon: BonAchat? = null,
  onPreviewPhoto: (String) -> Unit,
  onSave: (
    existingId: String?,
    storeId: String,
    amount: Double,
    bonDate: String,
    pickupDate: String,
    bonRef: String,
    clientName: String,
    deliveryStatus: String,
    note: String,
    photoPath: String
  ) -> Unit,
  onDismiss: () -> Unit
) {
  var storeId by remember { mutableStateOf(editingBon?.storeId ?: defaultStoreId) }
  var amountText by remember {
    mutableStateOf(editingBon?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
  }
  var bonDate by remember { mutableStateOf(editingBon?.bonDate ?: defaultDateKey) }
  var pickupDate by remember { mutableStateOf(editingBon?.pickupDate ?: DateKeyUtils.todayKey()) }
  var bonRef by remember { mutableStateOf(editingBon?.bonRef ?: "") }
  var clientName by remember { mutableStateOf(editingBon?.clientName ?: "") }
  var deliveryStatus by remember { mutableStateOf(editingBon?.deliveryStatus ?: DeliveryStatus.COMPLETE) }
  var note by remember { mutableStateOf(editingBon?.note ?: "") }
  var photoPath by remember { mutableStateOf(editingBon?.photoPath ?: "") }
  var showKeypad by remember { mutableStateOf(editingBon == null) }

  val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val isDeferred = bonDate.take(10) != pickupDate.take(10)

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
        .widthIn(max = 560.dp)
        .heightIn(max = 760.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            if (editingBon == null) "Nouveau Bon d'Achat" else "Modifier Bon d'Achat",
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
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Store Selector
          Text("Showroom", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            stores.forEach { st ->
              val selected = storeId == st.id
              FilterChip(
                selected = selected,
                onClick = { storeId = st.id },
                label = { Text(st.name) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.storeAccent(st.colorTag),
                  selectedLabelColor = WorkspaceColors.OnChrome,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.Ink
                )
              )
            }
          }

          // Amount Box + Keypad
          Surface(
            onClick = { showKeypad = !showKeypad },
            shape = RoundedCornerShape(14.dp),
            color = WorkspaceColors.CaisseSoft,
            border = BorderStroke(1.dp, WorkspaceColors.CaisseAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text("Montant du Bon", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
                Text(
                  if (parsedAmount > 0) formatDa(parsedAmount) else "0 DA",
                  style = MaterialTheme.typography.headlineSmall,
                  color = WorkspaceColors.CaisseAccent
                )
              }
              Text(
                if (showKeypad) "Masquer clavier" else "Modifier",
                style = MaterialTheme.typography.labelMedium,
                color = WorkspaceColors.PrimaryTeal
              )
            }
          }

          if (showKeypad) {
            WorkspaceNumericKeypad(valueText = amountText, onValueChange = { amountText = it })
          }

          // Accounting Date vs Pickup Date
          WorkspaceDateField(
            label = "Date du Bon (Caisse comptabilisée)",
            dateKey = bonDate,
            onDateSelected = { bonDate = it },
            showQuickTodayYesterday = true
          )

          WorkspaceDateField(
            label = "Date d'enlèvement / Retrait au dépôt",
            dateKey = pickupDate,
            onDateSelected = { pickupDate = it },
            showQuickTodayYesterday = true
          )

          if (isDeferred) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = WorkspaceColors.WarningBg,
              border = BorderStroke(1.dp, WorkspaceColors.Warning.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                "Retrait différé : compté uniquement dans la caisse du ${DateKeyUtils.formatFrenchShort(bonDate)}, et mis en évidence le ${DateKeyUtils.formatFrenchShort(pickupDate)} (0 DA, sans double comptage).",
                style = MaterialTheme.typography.bodySmall,
                color = WorkspaceColors.Warning,
                modifier = Modifier.padding(10.dp)
              )
            }
          }

          // Ref & Client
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
              value = clientName,
              onValueChange = { clientName = it },
              label = { Text("Client / Réf") },
              singleLine = true,
              colors = workspaceFieldColors(),
              modifier = Modifier.weight(1.3f)
            )
          }

          // Delivery status
          Text("Statut livraison", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
              DeliveryStatus.COMPLETE to "Complet",
              DeliveryStatus.PARTIAL to "Partiel",
              DeliveryStatus.PENDING to "Manquant"
            ).forEach { (code, lbl) ->
              val sel = deliveryStatus == code
              FilterChip(
                selected = sel,
                onClick = { deliveryStatus = code },
                label = { Text(lbl) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = if (code == DeliveryStatus.COMPLETE) WorkspaceColors.PositiveBg else WorkspaceColors.WarningBg,
                  selectedLabelColor = if (code == DeliveryStatus.COMPLETE) WorkspaceColors.Positive else WorkspaceColors.Warning,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.InkMuted
                )
              )
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (articles manquants, reste à livrer...)") },
            minLines = 2,
            maxLines = 4,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )

          PhotoAttachCard(
            title = "Photo du Bon d'Achat",
            folder = PhotoFolder.CAISSE,
            photoPath = photoPath,
            onPhotoChanged = { photoPath = it },
            onPreviewClick = onPreviewPhoto
          )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).height(48.dp)
          ) { Text("Annuler", color = WorkspaceColors.InkMuted) }
          Button(
            onClick = {
              onSave(editingBon?.id, storeId, parsedAmount, bonDate, pickupDate, bonRef, clientName, deliveryStatus, note, photoPath)
              onDismiss()
            },
            enabled = storeId.isNotBlank() && parsedAmount > 0.0,
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.PrimaryTeal,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_bon_btn")
          ) {
            Text(if (editingBon == null) "Enregistrer" else "Mettre à jour", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun CaisseAdjustmentDialog(
  stores: List<StoreInfo>,
  defaultStoreId: String,
  defaultDateKey: String,
  onSave: (storeId: String, dateKey: String, direction: String, amount: Double, reason: String, note: String) -> Unit,
  onDismiss: () -> Unit
) {
  var storeId by remember { mutableStateOf(defaultStoreId) }
  var dateKey by remember { mutableStateOf(defaultDateKey) }
  var direction by remember { mutableStateOf(AdjustmentDirection.ADD) }
  var amountText by remember { mutableStateOf("") }
  var reason by remember { mutableStateOf(AdjustmentReason.STORE_SALE) }
  var note by remember { mutableStateOf("") }

  val reasons = if (direction == AdjustmentDirection.ADD) AdjustmentReason.addReasons else AdjustmentReason.subtractReasons
  val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = WorkspaceColors.Card,
      border = BorderStroke(1.dp, WorkspaceColors.Border),
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .widthIn(max = 520.dp)
        .heightIn(max = 740.dp)
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Ajustement Caisse", style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.Ink)
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Fermer", tint = WorkspaceColors.InkMuted)
          }
        }

        Column(
          modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Direction Toggle
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val isAdd = direction == AdjustmentDirection.ADD
            Button(
              onClick = {
                direction = AdjustmentDirection.ADD
                reason = AdjustmentReason.addReasons.first()
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isAdd) WorkspaceColors.Positive else WorkspaceColors.SurfaceAlt,
                contentColor = if (isAdd) WorkspaceColors.OnChrome else WorkspaceColors.Ink
              ),
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Ajouter (+)")
            }
            Button(
              onClick = {
                direction = AdjustmentDirection.SUBTRACT
                reason = AdjustmentReason.subtractReasons.first()
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (!isAdd) WorkspaceColors.Negative else WorkspaceColors.SurfaceAlt,
                contentColor = if (!isAdd) WorkspaceColors.OnChrome else WorkspaceColors.Ink
              ),
              modifier = Modifier.weight(1f).height(48.dp)
            ) {
              Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Retirer (-)")
            }
          }

          // Store
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            stores.forEach { st ->
              FilterChip(
                selected = storeId == st.id,
                onClick = { storeId = st.id },
                label = { Text(st.name) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.storeAccent(st.colorTag),
                  selectedLabelColor = WorkspaceColors.OnChrome,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.Ink
                )
              )
            }
          }

          // Amount display + keypad
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (direction == AdjustmentDirection.ADD) WorkspaceColors.PositiveBg else WorkspaceColors.NegativeBg,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text("Montant", style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
              Text(
                (if (direction == AdjustmentDirection.ADD) "+ " else "- ") + formatDa(parsedAmount),
                style = MaterialTheme.typography.headlineSmall,
                color = if (direction == AdjustmentDirection.ADD) WorkspaceColors.Positive else WorkspaceColors.Negative
              )
            }
          }
          WorkspaceNumericKeypad(valueText = amountText, onValueChange = { amountText = it })

          // Motif chips
          Text("Motif", style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.InkMuted)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            reasons.forEach { r ->
              FilterChip(
                selected = reason == r,
                onClick = { reason = r },
                label = { Text(r) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = WorkspaceColors.PrimaryTealSoft,
                  selectedLabelColor = WorkspaceColors.Ink,
                  containerColor = WorkspaceColors.SurfaceAlt,
                  labelColor = WorkspaceColors.InkMuted
                )
              )
            }
          }

          WorkspaceDateField(label = "Date de la caisse", dateKey = dateKey, onDateSelected = { dateKey = it })

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note explicative (erreur, monnaie, remboursement...)") },
            minLines = 2,
            colors = workspaceFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
            Text("Annuler", color = WorkspaceColors.InkMuted)
          }
          Button(
            onClick = {
              onSave(storeId, dateKey, direction, parsedAmount, reason, note)
              onDismiss()
            },
            enabled = storeId.isNotBlank() && parsedAmount > 0.0,
            colors = ButtonDefaults.buttonColors(
              containerColor = WorkspaceColors.PrimaryTeal,
              contentColor = WorkspaceColors.OnChrome
            ),
            modifier = Modifier.weight(1.4f).height(48.dp).testTag("save_adjustment_btn")
          ) {
            Text("Valider", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun StoreFormDialog(
  editing: StoreInfo? = null,
  onSave: (existingId: String?, name: String, managerOrNote: String, colorTag: String) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf(editing?.name ?: "") }
  var manager by remember { mutableStateOf(editing?.managerOrNote ?: "") }
  var colorTag by remember { mutableStateOf(editing?.colorTag ?: "terracotta") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = WorkspaceColors.Card,
    title = { Text(if (editing == null) "Nouveau Showroom" else "Modifier Showroom", color = WorkspaceColors.Ink) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nom du Showroom *") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = manager,
          onValueChange = { manager = it },
          label = { Text("Responsable / Note") },
          singleLine = true,
          colors = workspaceFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        Text("Couleur du badge", style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.InkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("terracotta" to "Ocre", "teal" to "Océan", "sage" to "Sauge", "indigo" to "Ardoise").forEach { (tag, lbl) ->
            FilterChip(
              selected = colorTag == tag,
              onClick = { colorTag = tag },
              label = { Text(lbl) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = WorkspaceColors.storeAccent(tag),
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
        onClick = {
          onSave(editing?.id, name, manager, colorTag)
          onDismiss()
        },
        enabled = name.trim().isNotBlank(),
        colors = ButtonDefaults.buttonColors(
          containerColor = WorkspaceColors.PrimaryTeal,
          contentColor = WorkspaceColors.OnChrome
        )
      ) { Text("Enregistrer") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler", color = WorkspaceColors.InkMuted) }
    }
  )
}
