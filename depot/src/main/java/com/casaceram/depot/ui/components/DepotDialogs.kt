package com.casaceram.depot.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.depot.data.AdjustmentCategory
import com.casaceram.depot.data.AdjustmentDirection
import com.casaceram.depot.data.BonAchat
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.StoreInfo
import com.casaceram.depot.data.formatDa
import com.casaceram.depot.ui.theme.DepotAmber
import com.casaceram.depot.ui.theme.DepotAmberSoft
import com.casaceram.depot.ui.theme.DepotAmberText
import com.casaceram.depot.ui.theme.DepotBorder
import com.casaceram.depot.ui.theme.DepotCanvas
import com.casaceram.depot.ui.theme.DepotCoral
import com.casaceram.depot.ui.theme.DepotCoralSoft
import com.casaceram.depot.ui.theme.DepotDeferredBg
import com.casaceram.depot.ui.theme.DepotDeferredBorder
import com.casaceram.depot.ui.theme.DepotEmerald
import com.casaceram.depot.ui.theme.DepotEmeraldSoft
import com.casaceram.depot.ui.theme.DepotSky
import com.casaceram.depot.ui.theme.DepotSurface
import com.casaceram.depot.ui.theme.DepotSurfaceHigh
import com.casaceram.depot.ui.theme.DepotTextMuted
import com.casaceram.depot.ui.theme.DepotTextPrimary
import com.casaceram.depot.ui.theme.STORE_PRESET_COLORS
import com.casaceram.depot.ui.theme.parseStoreColor

@Composable
fun AddEditBonDialog(
    stores: List<StoreInfo>,
    defaultStoreId: String,
    defaultDate: String,
    editingBon: BonAchat? = null,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    onSave: (
        existingId: String?,
        storeId: String,
        montant: Double,
        bonDate: String,
        pickupDate: String,
        reference: String,
        clientName: String,
        deliveryStatus: String,
        note: String,
        newPhotoUri: Uri?,
        keepExistingPhotoPath: String?,
        removeExistingPhoto: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val today = remember { DateKeyUtils.todayKey() }
    val yesterday = remember { DateKeyUtils.offsetDays(today, -1) }
    val twoDaysAgo = remember { DateKeyUtils.offsetDays(today, -2) }

    var storeId by remember { mutableStateOf(editingBon?.storeId ?: defaultStoreId) }
    var rawAmount by remember {
        mutableStateOf(
            if (editingBon != null && editingBon.montant > 0.0) {
                if (editingBon.montant % 1.0 == 0.0) editingBon.montant.toLong().toString()
                else editingBon.montant.toString()
            } else ""
        )
    }
    var bonDate by remember { mutableStateOf(editingBon?.bonDate ?: defaultDate) }
    var pickupDate by remember { mutableStateOf(editingBon?.pickupDate ?: today) }
    var reference by remember { mutableStateOf(editingBon?.reference ?: "") }
    var clientName by remember { mutableStateOf(editingBon?.clientName ?: "") }
    var deliveryStatus by remember { mutableStateOf(editingBon?.deliveryStatus ?: DeliveryStatus.COMPLETE) }
    var note by remember { mutableStateOf(editingBon?.note ?: "") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var existingPhotoPath by remember { mutableStateOf(editingBon?.photoPath) }
    var removeExistingPhoto by remember { mutableStateOf(false) }

    val parsedAmount = rawAmount.toDoubleOrNull() ?: 0.0
    val isDeferred = bonDate != pickupDate
    val activeStore = stores.firstOrNull { it.id == storeId } ?: stores.first()
    val storeColor = parseStoreColor(activeStore.colorHex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = DepotSurface,
            border = BorderStroke(1.dp, DepotBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingBon == null) "Archiver un Bon d'Achat" else "Modifier le Bon d'Achat",
                            color = DepotTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Compté sur la caisse de la date du bon",
                            color = DepotTextMuted,
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = DepotTextMuted)
                    }
                }

                // Store Picker
                Text("Magasin / Showroom", color = DepotTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stores.forEach { store ->
                        val selected = store.id == storeId
                        val c = parseStoreColor(store.colorHex)
                        FilterChip(
                            selected = selected,
                            onClick = { storeId = store.id },
                            label = {
                                Text(
                                    text = store.name,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.copy(alpha = 0.22f),
                                selectedLabelColor = c,
                                containerColor = DepotCanvas,
                                labelColor = DepotTextMuted
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DepotBorder,
                                selectedBorderColor = c
                            ),
                            modifier = Modifier.testTag("bon_store_${store.id}")
                        )
                    }
                }

                // Amount display + tactile keypad
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DepotCanvas,
                    border = BorderStroke(1.5.dp, storeColor.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Montant du Bon", color = DepotTextMuted, fontSize = 12.sp)
                        Text(
                            text = formatDa(parsedAmount),
                            color = if (parsedAmount > 0) storeColor else DepotTextMuted,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("bon_amount_display")
                        )
                    }
                }

                DepotAmountKeypad(
                    rawAmount = rawAmount,
                    onRawChange = { rawAmount = it },
                    accentColor = storeColor
                )

                // BON DATE (Accounting date)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Date du Bon d'achat (date de caisse)",
                        color = DepotTextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            today to "Aujourd'hui",
                            yesterday to "Hier",
                            twoDaysAgo to "Avant-hier"
                        ).forEach { (dKey, lbl) ->
                            val sel = bonDate == dKey
                            FilterChip(
                                selected = sel,
                                onClick = { bonDate = dKey },
                                label = { Text(lbl, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DepotAmberSoft,
                                    selectedLabelColor = DepotAmberText,
                                    containerColor = DepotCanvas,
                                    labelColor = DepotTextMuted
                                )
                            )
                        }
                        OutlinedButton(
                            onClick = { showDatePicker(context, bonDate) { bonDate = it } },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Choisir date bon", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(DateKeyUtils.formatFrShort(bonDate), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // PICKUP DATE (Physical delivery date at depot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DepotCanvas)
                        .border(1.dp, DepotBorder, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker(context, pickupDate) { pickupDate = it } }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Date d'enlèvement au dépôt", color = DepotTextMuted, fontSize = 11.5.sp)
                        Text(
                            text = DateKeyUtils.formatFrDisplay(pickupDate),
                            color = DepotTextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Date enlèvement", tint = DepotSky)
                }

                // Live Cross-Day Non-Double-Counting Notice
                if (isDeferred) {
                    val gapDays = DateKeyUtils.daysBetween(bonDate, pickupDate)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DepotDeferredBg,
                        border = BorderStroke(1.dp, DepotDeferredBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Enlèvement différé",
                                tint = DepotAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Enlèvement différé (${if (gapDays >= 0) "+$gapDays j" else "$gapDays j"}) : " +
                                    "Ce bon sera compté dans la caisse du ${DateKeyUtils.formatFrShort(bonDate)} " +
                                    "et apparaîtra en surbrillance le ${DateKeyUtils.formatFrShort(pickupDate)} sans être compté deux fois.",
                                color = DepotAmberText,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // Delivery status
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("État de la livraison", color = DepotTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(DeliveryStatus.COMPLETE, "Complet", DepotEmerald),
                            Triple(DeliveryStatus.PARTIAL, "Manquant", DepotAmber),
                            Triple(DeliveryStatus.PENDING, "En attente", DepotSky)
                        ).forEach { (st, lbl, col) ->
                            val sel = deliveryStatus == st
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { deliveryStatus = st }
                                    .testTag("bon_status_$st"),
                                color = if (sel) col.copy(alpha = 0.22f) else DepotCanvas,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (sel) col else DepotBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lbl,
                                        color = if (sel) col else DepotTextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Reference & Client
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text("N° Bon (opt.)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f),
                        colors = depotFieldColors()
                    )
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("Client (opt.)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f),
                        colors = depotFieldColors()
                    )
                }

                // Note (missing items / partial delivery / remark)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Articles manquants / Remarque", fontSize = 12.sp) },
                    placeholder = { Text("Ex: Manque 4 cartons 60/60, reste plinthes...", fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bon_note_input"),
                    colors = depotFieldColors()
                )

                // Photo capture / gallery
                BonPhotoAttachRow(
                    selectedUri = selectedPhotoUri,
                    existingPhotoPath = if (removeExistingPhoto) null else existingPhotoPath,
                    onPhotoSelected = { uri ->
                        selectedPhotoUri = uri
                        if (uri != null) removeExistingPhoto = false
                    },
                    onRemoveExisting = {
                        existingPhotoPath = null
                        removeExistingPhoto = true
                    },
                    onError = onError
                )

                // Save CTA
                Button(
                    onClick = {
                        if (parsedAmount <= 0.0) {
                            onError("Entrez un montant supérieur à 0 DA")
                            return@Button
                        }
                        onSave(
                            editingBon?.id,
                            storeId,
                            parsedAmount,
                            bonDate,
                            pickupDate,
                            reference,
                            clientName,
                            deliveryStatus,
                            note,
                            selectedPhotoUri,
                            existingPhotoPath,
                            removeExistingPhoto
                        )
                        onDismiss()
                    },
                    enabled = parsedAmount > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_bon_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DepotAmber,
                        contentColor = Color(0xFF1B1510)
                    )
                ) {
                    Text(
                        text = if (editingBon == null) "Enregistrer le Bon" else "Enregistrer les modifications",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun AddAdjustmentDialog(
    stores: List<StoreInfo>,
    defaultStoreId: String,
    defaultDate: String,
    initialDirection: String = AdjustmentDirection.ADD,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    onSave: (
        storeId: String,
        entryDate: String,
        direction: String,
        category: String,
        montant: Double,
        note: String
    ) -> Unit
) {
    val context = LocalContext.current
    var direction by remember { mutableStateOf(initialDirection) }
    var storeId by remember { mutableStateOf(defaultStoreId) }
    var entryDate by remember { mutableStateOf(defaultDate) }
    var category by remember {
        mutableStateOf(
            if (initialDirection == AdjustmentDirection.ADD) AdjustmentCategory.VENTE_MAGASIN
            else AdjustmentCategory.REMBOURSEMENT
        )
    }
    var rawAmount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val parsedAmount = rawAmount.toDoubleOrNull() ?: 0.0
    val isAdd = direction == AdjustmentDirection.ADD
    val accent = if (isAdd) DepotEmerald else DepotCoral
    val presets = if (isAdd) AdjustmentCategory.addPresets else AdjustmentCategory.removePresets

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = DepotSurface,
            border = BorderStroke(1.dp, DepotBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ajustement de Caisse",
                        color = DepotTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = DepotTextMuted)
                    }
                }

                // Toggle Add / Remove
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                direction = AdjustmentDirection.ADD
                                category = AdjustmentCategory.VENTE_MAGASIN
                            }
                            .testTag("adj_dir_add"),
                        color = if (isAdd) DepotEmeraldSoft else DepotCanvas,
                        border = BorderStroke(1.5.dp, if (isAdd) DepotEmerald else DepotBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = if (isAdd) DepotEmerald else DepotTextMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ajouter (+)", color = if (isAdd) DepotEmerald else DepotTextMuted, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                direction = AdjustmentDirection.REMOVE
                                category = AdjustmentCategory.REMBOURSEMENT
                            }
                            .testTag("adj_dir_remove"),
                        color = if (!isAdd) DepotCoralSoft else DepotCanvas,
                        border = BorderStroke(1.5.dp, if (!isAdd) DepotCoral else DepotBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.RemoveCircle, contentDescription = null, tint = if (!isAdd) DepotCoral else DepotTextMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retirer (-)", color = if (!isAdd) DepotCoral else DepotTextMuted, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }

                // Store picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    stores.forEach { store ->
                        val sel = store.id == storeId
                        val c = parseStoreColor(store.colorHex)
                        FilterChip(
                            selected = sel,
                            onClick = { storeId = store.id },
                            label = { Text(store.name, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.copy(alpha = 0.22f),
                                selectedLabelColor = c,
                                containerColor = DepotCanvas,
                                labelColor = DepotTextMuted
                            )
                        )
                    }
                }

                // Date selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(DepotCanvas)
                        .border(1.dp, DepotBorder, RoundedCornerShape(10.dp))
                        .clickable { showDatePicker(context, entryDate) { entryDate = it } }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Date caisse : ${DateKeyUtils.formatFrDisplay(entryDate)}", color = DepotTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = "Date", tint = accent)
                }

                // Reason presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (key, label) ->
                        val sel = category == key
                        FilterChip(
                            selected = sel,
                            onClick = { category = key },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.2f),
                                selectedLabelColor = accent,
                                containerColor = DepotCanvas,
                                labelColor = DepotTextMuted
                            )
                        )
                    }
                }

                // Amount display + keypad
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DepotCanvas,
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (isAdd) "Montant à ajouter" else "Montant à retirer", color = DepotTextMuted, fontSize = 12.sp)
                        Text(
                            text = formatDa(if (isAdd) parsedAmount else -parsedAmount, showSign = parsedAmount > 0),
                            color = if (parsedAmount > 0) accent else DepotTextMuted,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                DepotAmountKeypad(
                    rawAmount = rawAmount,
                    onRawChange = { rawAmount = it },
                    accentColor = accent
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Motif / Note (ex: Monnaie donnée, Remb. client...)", fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adj_note_input"),
                    colors = depotFieldColors()
                )

                Button(
                    onClick = {
                        if (parsedAmount <= 0.0) {
                            onError("Entrez un montant supérieur à 0 DA")
                            return@Button
                        }
                        onSave(storeId, entryDate, direction, category, parsedAmount, note)
                        onDismiss()
                    },
                    enabled = parsedAmount > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_adjustment_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) {
                    Text(
                        text = if (isAdd) "Ajouter à la caisse" else "Retirer de la caisse",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun BonDetailDialog(
    bon: BonAchat,
    store: StoreInfo?,
    viewedDate: String?,
    onDismiss: () -> Unit,
    onEditFull: () -> Unit,
    onQuickUpdateStatus: (status: String, note: String) -> Unit,
    onJumpToBonDate: (String) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onDelete: () -> Unit
) {
    var noteText by remember { mutableStateOf(bon.note) }
    var status by remember { mutableStateOf(bon.deliveryStatus) }
    val storeColor = parseStoreColor(store?.colorHex ?: "#F59E0B")
    val isDeferredView = viewedDate != null && bon.bonDate != viewedDate && bon.pickupDate == viewedDate

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = DepotSurface,
            border = BorderStroke(1.dp, DepotBorder)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = store?.name ?: "Magasin",
                            color = storeColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatDa(bon.montant),
                            color = DepotTextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onEditFull, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier le bon", tint = DepotAmber)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = DepotTextMuted)
                    }
                }

                // Dates & info card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DepotCanvas,
                    border = BorderStroke(1.dp, DepotBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Date du Bon (Caisse) : ${DateKeyUtils.formatFrShort(bon.bonDate)}", color = DepotTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Date d'enlèvement : ${DateKeyUtils.formatFrShort(bon.pickupDate)}", color = DepotSky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (bon.reference.isNotBlank()) {
                            Text("N° Bon : ${bon.reference}", color = DepotTextMuted, fontSize = 12.5.sp)
                        }
                        if (bon.clientName.isNotBlank()) {
                            Text("Client : ${bon.clientName}", color = DepotTextMuted, fontSize = 12.5.sp)
                        }
                    }
                }

                if (isDeferredView) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DepotDeferredBg,
                        border = BorderStroke(1.dp, DepotDeferredBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ce bon est déjà comptabilisé dans la caisse du ${DateKeyUtils.formatFrShort(bon.bonDate)} (0 DA dans la caisse d'aujourd'hui).",
                                color = DepotAmberText,
                                fontSize = 12.sp
                            )
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onJumpToBonDate(bon.bonDate)
                                },
                                border = BorderStroke(1.dp, DepotAmber),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber)
                            ) {
                                Text("Voir la caisse du ${DateKeyUtils.formatFrShort(bon.bonDate)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Photo preview (tap to zoom)
                if (!bon.photoPath.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DepotCanvas)
                            .border(1.dp, DepotAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { onOpenPhoto(bon.photoPath) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BonPhotoThumbnail(photoPath = bon.photoPath, size = 64.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Photo du Bon d'achat archivée", color = DepotTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("Touchez pour agrandir et zoomer", color = DepotAmber, fontSize = 12.sp)
                        }
                    }
                }

                // Quick delivery status update + Note editor
                Text("Statut livraison & Note", color = DepotTextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple(DeliveryStatus.COMPLETE, "Complet", DepotEmerald),
                        Triple(DeliveryStatus.PARTIAL, "Manquant", DepotAmber),
                        Triple(DeliveryStatus.PENDING, "En attente", DepotSky)
                    ).forEach { (st, lbl, col) ->
                        val sel = status == st
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { status = st },
                            color = if (sel) col.copy(alpha = 0.22f) else DepotCanvas,
                            border = BorderStroke(1.dp, if (sel) col else DepotBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = when (st) {
                                        DeliveryStatus.COMPLETE -> Icons.Rounded.CheckCircle
                                        DeliveryStatus.PARTIAL -> Icons.Rounded.WarningAmber
                                        else -> Icons.Rounded.Schedule
                                    },
                                    contentDescription = null,
                                    tint = if (sel) col else DepotTextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(lbl, color = if (sel) col else DepotTextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note / Article manquant", fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    colors = depotFieldColors()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp),
                        border = BorderStroke(1.dp, DepotCoral.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotCoral)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = {
                            onQuickUpdateStatus(status, noteText)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DepotEmerald, contentColor = Color.White)
                    ) {
                        Text("Enregistrer statut & note", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StoreEditorDialog(
    editingStore: StoreInfo?,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, manager: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf(editingStore?.name ?: "") }
    var manager by remember { mutableStateOf(editingStore?.managerName ?: "") }
    var colorHex by remember { mutableStateOf(editingStore?.colorHex ?: STORE_PRESET_COLORS.first().first) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DepotSurface,
            border = BorderStroke(1.dp, DepotBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingStore == null) "Nouveau Magasin / Showroom" else "Modifier le Magasin",
                    color = DepotTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du Showroom (ex: Showroom Centre)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = depotFieldColors()
                )
                OutlinedTextField(
                    value = manager,
                    onValueChange = { manager = it },
                    label = { Text("Responsable / Vendeur (opt.)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = depotFieldColors()
                )
                Text("Couleur du magasin", color = DepotTextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    STORE_PRESET_COLORS.forEach { (hex, _) ->
                        val col = parseStoreColor(hex)
                        val selected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else DepotBorder,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Annuler", color = DepotTextMuted)
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(editingStore?.id, name, manager, colorHex)
                                onDismiss()
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DepotAmber, contentColor = Color(0xFF1B1510))
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun depotFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DepotAmber,
    unfocusedBorderColor = DepotBorder,
    focusedLabelColor = DepotAmber,
    unfocusedLabelColor = DepotTextMuted,
    focusedTextColor = DepotTextPrimary,
    unfocusedTextColor = DepotTextPrimary,
    cursorColor = DepotAmber,
    focusedContainerColor = DepotCanvas,
    unfocusedContainerColor = DepotCanvas
)
