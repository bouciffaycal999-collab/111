package com.casaceram.fournisseurs.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.fournisseurs.data.PrivateAppSettings
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.SupplierOperationReceipt
import com.casaceram.fournisseurs.data.computeRunningLedger
import com.casaceram.fournisseurs.data.formatDa
import com.casaceram.fournisseurs.data.formatShortDate
import com.casaceram.fournisseurs.data.formatSignedBalance
import com.casaceram.fournisseurs.data.round2
import com.casaceram.fournisseurs.ui.theme.Amber500
import com.casaceram.fournisseurs.ui.theme.BannerGold
import com.casaceram.fournisseurs.ui.theme.Cyan300
import com.casaceram.fournisseurs.ui.theme.Cyan400
import com.casaceram.fournisseurs.ui.theme.Emerald300
import com.casaceram.fournisseurs.ui.theme.Emerald400
import com.casaceram.fournisseurs.ui.theme.Emerald500
import com.casaceram.fournisseurs.ui.theme.Emerald950
import com.casaceram.fournisseurs.ui.theme.Navy950
import com.casaceram.fournisseurs.ui.theme.NumericTextStyle
import com.casaceram.fournisseurs.ui.theme.OnDark
import com.casaceram.fournisseurs.ui.theme.OnGold
import com.casaceram.fournisseurs.ui.theme.Purple300
import com.casaceram.fournisseurs.ui.theme.Rose400
import com.casaceram.fournisseurs.ui.theme.Rose500
import com.casaceram.fournisseurs.ui.theme.Rose950
import com.casaceram.fournisseurs.ui.theme.Slate100
import com.casaceram.fournisseurs.ui.theme.Slate200
import com.casaceram.fournisseurs.ui.theme.Slate400
import com.casaceram.fournisseurs.ui.theme.Slate700
import com.casaceram.fournisseurs.ui.theme.Slate800
import com.casaceram.fournisseurs.ui.theme.Slate850
import com.casaceram.fournisseurs.ui.theme.Slate900
import com.casaceram.fournisseurs.ui.theme.Slate950
import com.casaceram.fournisseurs.util.SupplierDocuments
import java.io.File
import java.util.UUID
import kotlin.math.abs

@Composable
fun SupplierMoveDialog(
    title: String,
    defaultMotif: String,
    currentBalance: Double,
    isChargement: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, motif: String, blRef: String?, paidNow: Double, photoUri: Uri?) -> Unit
) {
    BackHandler { onDismiss() }
    var amtStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("0") }
    var editingPaid by remember { mutableStateOf(false) }
    var motif by remember { mutableStateOf(defaultMotif) }
    var blRef by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showKeypad by remember { mutableStateOf(true) }
    var isPristine by remember { mutableStateOf(true) }

    val amtVal = (amtStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val paidVal = if (isChargement) (paidStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) else 0.0
    val projectedDebt = round2(if (isChargement) currentBalance + amtVal - paidVal else currentBalance - amtVal)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, accentColor)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = BannerGold, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                if (isChargement) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericDisplayBox(
                            label = "Coût Chargement",
                            value = amtStr,
                            isActive = showKeypad && !editingPaid,
                            accentColor = accentColor,
                            onSelect = { editingPaid = false; isPristine = true; showKeypad = true },
                            onClear = { amtStr = "0"; isPristine = true },
                            modifier = Modifier.weight(1f)
                        )
                        NumericDisplayBox(
                            label = "Payé sur place",
                            value = paidStr,
                            isActive = showKeypad && editingPaid,
                            accentColor = Emerald500,
                            onSelect = { editingPaid = true; isPristine = true; showKeypad = true },
                            onClear = { paidStr = "0"; isPristine = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    NumericDisplayBox(
                        label = "Montant Versé (DA)",
                        value = amtStr,
                        isActive = showKeypad,
                        accentColor = accentColor,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { amtStr = "0"; isPristine = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val projBg = when {
                    projectedDebt < -0.01 -> Emerald950
                    projectedDebt > 0.01 -> Rose950
                    else -> Slate850
                }
                val projFg = if (projectedDebt > 0.01) Rose400 else Emerald300

                Surface(shape = RoundedCornerShape(10.dp), color = projBg, border = BorderStroke(1.dp, projFg.copy(alpha = 0.6f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("Ancien solde : ${formatSignedBalance(currentBalance)}", style = MaterialTheme.typography.labelSmall, color = Slate200, fontWeight = FontWeight.Bold)
                        Text("Nouveau solde : ${formatSignedBalance(projectedDebt)}", style = MaterialTheme.typography.labelMedium, color = projFg, fontWeight = FontWeight.Black)
                    }
                }

                ClearableTextField(
                    value = motif,
                    onValueChange = { motif = it },
                    label = { Text("Note / Détail") },
                    onFocusGained = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )
                ClearableTextField(
                    value = blRef,
                    onValueChange = { blRef = it },
                    label = { Text("N° Facture / Bon de livraison (optionnel)") },
                    onFocusGained = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )

                if (isChargement) {
                    FacturePhotoAttachCard(
                        selectedUri = selectedPhotoUri,
                        onPhotoSelected = { selectedPhotoUri = it },
                        onInteractStart = { showKeypad = false }
                    )
                }

                AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                    AmountNumericKeypad(
                        onKeyPress = { key ->
                            val cur = if (isChargement && editingPaid) paidStr else amtStr
                            val (next, nextPristine) = applyKeypadInput(cur, key, isPristine)
                            if (isChargement && editingPaid) paidStr = next else amtStr = next
                            isPristine = nextPristine
                        },
                        onQuickDelta = { d ->
                            if (isChargement && editingPaid) paidStr = applyQuickDelta(paidStr, d)
                            else amtStr = applyQuickDelta(amtStr, d)
                            isPristine = false
                        }
                    )
                }

                Button(
                    onClick = {
                        if (amtVal > 0.0) {
                            onConfirm(
                                amtVal,
                                motif.ifBlank { defaultMotif },
                                blRef.trim().takeIf { it.isNotBlank() },
                                paidVal,
                                if (isChargement) selectedPhotoUri else null
                            )
                        }
                    },
                    enabled = amtVal > 0.0,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("supplier_move_save_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnDark)
                ) {
                    Text(
                        text = if (isChargement) "Enregistrer Chargement" else "Enregistrer Versement",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun SupplierEditorDialog(
    editTarget: Supplier?,
    onDismiss: () -> Unit,
    onSave: (Supplier) -> Unit
) {
    BackHandler { onDismiss() }
    var usine by remember(editTarget?.id) {
        mutableStateOf(editTarget?.usineRepresentee?.ifBlank { editTarget.nom } ?: "")
    }
    var nom by remember(editTarget?.id) {
        val sub = editTarget?.displaySubtitle() ?: ""
        mutableStateOf(sub)
    }
    var contact1 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact ?: "") }
    var tel1 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel ?: "") }
    var contact2 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact2 ?: "") }
    var tel2 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel2 ?: "") }
    var contact3 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact3 ?: "") }
    var tel3 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel3 ?: "") }

    val initialVisiblePhones = remember(editTarget?.id) {
        when {
            editTarget == null -> 1
            editTarget.tel3.isNotBlank() || editTarget.contact3.isNotBlank() -> 3
            editTarget.tel2.isNotBlank() || editTarget.contact2.isNotBlank() -> 2
            else -> 1
        }
    }
    var visiblePhoneSlots by remember(editTarget?.id) { mutableIntStateOf(initialVisiblePhones) }

    var soldeInitStr by remember(editTarget?.id) { mutableStateOf("0") }
    var isAvanceInit by remember(editTarget?.id) { mutableStateOf(false) }

    val canSave = usine.isNotBlank() || nom.isNotBlank()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Slate700)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editTarget != null) "Modifier Fournisseur" else "Nouveau Fournisseur",
                            style = MaterialTheme.typography.titleLarge,
                            color = BannerGold,
                            fontWeight = FontWeight.Black
                        )
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                ClearableTextField(
                    value = usine,
                    onValueChange = { usine = it },
                    label = { Text("Nom de l'usine * (ex: BATI, NOVA, BCRAM)") },
                    modifier = Modifier.fillMaxWidth().testTag("supplier_factory_input")
                )
                ClearableTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Société / Dépôt (optionnel)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Up to 3 phone numbers section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Slate950,
                    border = BorderStroke(1.dp, Slate800)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Contacts & Téléphones ($visiblePhoneSlots / 3)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Cyan300,
                                fontWeight = FontWeight.Black
                            )
                            if (visiblePhoneSlots < 3) {
                                OutlinedButton(
                                    onClick = { visiblePhoneSlots = (visiblePhoneSlots + 1).coerceAtMost(3) },
                                    modifier = Modifier.height(34.dp).testTag("add_phone_slot_btn"),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, BannerGold),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = BannerGold, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("N° ${visiblePhoneSlots + 1}", color = BannerGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        PhoneSlotInputs(
                            slotNumber = 1,
                            personLabel = contact1,
                            onPersonLabelChange = { contact1 = it },
                            phoneValue = tel1,
                            onPhoneValueChange = { tel1 = it }
                        )

                        if (visiblePhoneSlots >= 2) {
                            PhoneSlotInputs(
                                slotNumber = 2,
                                personLabel = contact2,
                                onPersonLabelChange = { contact2 = it },
                                phoneValue = tel2,
                                onPhoneValueChange = { tel2 = it }
                            )
                        }

                        if (visiblePhoneSlots >= 3) {
                            PhoneSlotInputs(
                                slotNumber = 3,
                                personLabel = contact3,
                                onPersonLabelChange = { contact3 = it },
                                phoneValue = tel3,
                                onPhoneValueChange = { tel3 = it }
                            )
                        }
                    }
                }

                if (editTarget == null) {
                    ClearableTextField(
                        value = soldeInitStr,
                        onValueChange = { soldeInitStr = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                        label = { Text("Solde de départ (DA, optionnel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { isAvanceInit = false },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!isAvanceInit) Rose950 else Slate850,
                                contentColor = if (!isAvanceInit) Rose400 else Slate400
                            ),
                            border = BorderStroke(1.2.dp, if (!isAvanceInit) Rose500 else Slate700)
                        ) { Text("Je dois (Dette)", fontWeight = FontWeight.Black) }
                        OutlinedButton(
                            onClick = { isAvanceInit = true },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isAvanceInit) Emerald950 else Slate850,
                                contentColor = if (isAvanceInit) Emerald300 else Slate400
                            ),
                            border = BorderStroke(1.2.dp, if (isAvanceInit) Emerald500 else Slate700)
                        ) { Text("Avance (Pour moi)", fontWeight = FontWeight.Black) }
                    }
                }

                Button(
                    onClick = {
                        if (canSave) {
                            val cleanFactory = usine.trim().ifBlank { nom.trim() }
                            val cleanNom = nom.trim().ifBlank { cleanFactory }
                            val initAmt = soldeInitStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val signedInit = if (isAvanceInit) -initAmt else initAmt
                            val result = if (editTarget != null) {
                                editTarget.copy(
                                    nom = cleanNom,
                                    usineRepresentee = cleanFactory,
                                    contact = contact1.trim(),
                                    tel = tel1.trim(),
                                    contact2 = contact2.trim(),
                                    tel2 = tel2.trim(),
                                    contact3 = contact3.trim(),
                                    tel3 = tel3.trim()
                                )
                            } else {
                                Supplier(
                                    id = "f_${UUID.randomUUID().toString().take(8)}",
                                    nom = cleanNom,
                                    contact = contact1.trim(),
                                    tel = tel1.trim(),
                                    contact2 = contact2.trim(),
                                    tel2 = tel2.trim(),
                                    contact3 = contact3.trim(),
                                    tel3 = tel3.trim(),
                                    adresse = "",
                                    usineRepresentee = cleanFactory,
                                    soldeDette = round2(signedInit),
                                    totalAchats = if (!isAvanceInit) round2(initAmt) else 0.0
                                )
                            }
                            onSave(result)
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_supplier_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) { Text(if (editTarget != null) "Enregistrer Modifications" else "Créer Fournisseur", fontWeight = FontWeight.Black) }
            }
        }
    }
}

@Composable
private fun PhoneSlotInputs(
    slotNumber: Int,
    personLabel: String,
    onPersonLabelChange: (String) -> Unit,
    phoneValue: String,
    onPhoneValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ClearableTextField(
                value = phoneValue,
                onValueChange = onPhoneValueChange,
                label = { Text("Téléphone $slotNumber") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(1.15f).testTag("supplier_phone_${slotNumber}_input")
            )
            ClearableTextField(
                value = personLabel,
                onValueChange = onPersonLabelChange,
                label = { Text("Personne $slotNumber") },
                placeholder = { Text("Ex: Commercial") },
                modifier = Modifier.weight(0.95f)
            )
        }
    }
}

@Composable
fun SupplierHistoryDialog(
    supplier: Supplier,
    movements: List<SupplierMovement>,
    settings: PrivateAppSettings,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDeleteSupplier: () -> Unit,
    onDeleteMovement: (String) -> Unit,
    onDownloadPdf: () -> Unit,
    onShareMovementPng: (SupplierMovement, Double, String?) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var pendingDeleteMov by remember { mutableStateOf<SupplierMovement?>(null) }
    var viewingPhotoMov by remember { mutableStateOf<SupplierMovement?>(null) }
    var pendingShareMov by remember { mutableStateOf<Pair<SupplierMovement, Double>?>(null) }

    val phones = remember(supplier) { supplier.allPhones() }
    val ledger = remember(supplier, movements) { computeRunningLedger(supplier, movements).reversed() }
    val totalCharg = remember(ledger, supplier) {
        ledger.filter { it.movement.type != "versement" }.sumOf { it.movement.montant }.coerceAtLeast(supplier.totalAchats)
    }
    val totalVers = remember(ledger) { ledger.filter { it.movement.type == "versement" }.sumOf { it.movement.montant } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(12.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Slate700)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = supplier.displayTitle(),
                                style = MaterialTheme.typography.titleMedium,
                                color = BannerGold,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = supplier.displaySubtitle()
                            Text(
                                text = if (sub.isNotBlank()) "Usine • $sub" else "Usine / Fournisseur",
                                style = MaterialTheme.typography.labelSmall,
                                color = Purple300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = Cyan400, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = onDeleteSupplier, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Rose400, modifier = Modifier.size(19.dp))
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                        }
                    }
                }

                // Balance summary
                Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chargements : ${formatDa(totalCharg)}", style = MaterialTheme.typography.labelMedium, color = Rose400, fontWeight = FontWeight.Bold)
                            Text("Versé : ${formatDa(totalVers)}", style = MaterialTheme.typography.labelMedium, color = Emerald400, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Solde : ${formatSignedBalance(supplier.soldeDette)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (supplier.soldeDette > 0.01) Rose400 else Emerald300,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Contacts & Phones Card (1 to 3 contacts with Call + WhatsApp per person)
                if (phones.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            phones.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.label, style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.number, style = MaterialTheme.typography.bodySmall, color = Slate100, fontWeight = FontWeight.Black)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        OutlinedButton(
                                            onClick = { SupplierDocuments.dialPhone(context, entry.number) },
                                            modifier = Modifier.height(34.dp),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(1.dp, Cyan400),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = "Appeler ${entry.label}", tint = Cyan400, modifier = Modifier.size(15.dp))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                SupplierDocuments.openWhatsAppText(
                                                    context,
                                                    entry.number,
                                                    "Salam ${entry.label} (${supplier.displayTitle()}), ${settings.companyName}. Solde actuel : ${formatSignedBalance(supplier.soldeDette)}."
                                                )
                                            },
                                            modifier = Modifier.height(34.dp),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(1.dp, Emerald500),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("WhatsApp", color = Emerald300, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDownloadPdf,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Télécharger / Partager PDF Relevé", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                }

                if (ledger.isEmpty()) {
                    Text("Aucun mouvement enregistré pour ce fournisseur.", color = Slate400, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ledger.forEach { entry ->
                            val m = entry.movement
                            val isVers = m.type == "versement"
                            val hasPhoto = !m.photoPath.isNullOrBlank() && File(m.photoPath).exists()
                            val afterLabel = when {
                                entry.balanceAfter > 0.01 -> "-${formatDa(entry.balanceAfter)}"
                                entry.balanceAfter < -0.01 -> "+${formatDa(abs(entry.balanceAfter))}"
                                else -> "0 DA"
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.motif, style = MaterialTheme.typography.bodySmall, color = Slate100, fontWeight = FontWeight.SemiBold)
                                            val refPart = m.pieceJointeRef?.takeIf { it.isNotBlank() }?.let { " • BL: $it" } ?: ""
                                            Text("${formatShortDate(m.date)}$refPart", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = (if (isVers) "+" else "-") + formatDa(m.montant),
                                                style = NumericTextStyle.copy(fontSize = 13.5.sp),
                                                color = if (isVers) Emerald400 else Rose400
                                            )
                                            Text(
                                                text = "Solde: $afterLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.balanceAfter > 0.01) Rose400 else Emerald300,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (phones.size > 1) {
                                                    pendingShareMov = m to entry.balanceAfter
                                                } else {
                                                    onShareMovementPng(m, entry.balanceAfter, phones.firstOrNull()?.number)
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Partager reçu PNG", tint = Cyan400, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteMov = m },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Supprimer mouvement", tint = Rose400, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    if (hasPhoto) {
                                        OutlinedButton(
                                            onClick = { viewingPhotoMov = m },
                                            modifier = Modifier.fillMaxWidth().height(34.dp),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(1.dp, BannerGold.copy(alpha = 0.75f)),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Image, contentDescription = null, tint = BannerGold, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Voir Photo Facture / BL", color = BannerGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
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

    viewingPhotoMov?.let { mv ->
        mv.photoPath?.let { path ->
            FacturePhotoFileViewerDialog(
                title = "Facture / BL — ${supplier.displayTitle()}",
                subtitle = buildString {
                    append(formatShortDate(mv.date))
                    mv.pieceJointeRef?.takeIf { it.isNotBlank() }?.let { append(" • BL: $it") }
                    append(" • ${formatDa(mv.montant)}")
                },
                filePath = path,
                onDismiss = { viewingPhotoMov = null }
            )
        }
    }

    pendingShareMov?.let { (mv, balAfter) ->
        PhonePickerSheetDialog(
            title = "Envoyer Reçu PNG à...",
            phones = phones,
            ownerFallbackPhone = settings.ownerWhatsAppPhone,
            onPickPhone = { picked -> onShareMovementPng(mv, balAfter, picked) },
            onDismiss = { pendingShareMov = null }
        )
    }

    pendingDeleteMov?.let { mv ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMov = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Supprimer ce mouvement ?", fontWeight = FontWeight.Black) },
            text = { Text("Le solde de ${supplier.displayTitle()} sera automatiquement recalculé après suppression de ${formatDa(mv.montant)}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMovement(mv.id)
                        pendingDeleteMov = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMov = null }) { Text("Annuler", color = Slate400) }
            }
        )
    }
}

@Composable
fun SupplierReceiptDialog(
    receipt: SupplierOperationReceipt,
    settings: PrivateAppSettings,
    onDismiss: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val isVers = receipt.type == "versement"
    var showPhotoViewer by remember { mutableStateOf(false) }
    var showPhonePicker by remember { mutableStateOf(false) }
    val hasFacturePhoto = !receipt.facturePhotoPath.isNullOrBlank() && File(receipt.facturePhotoPath).exists()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, if (isVers) Emerald500 else Rose500)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVers) "Versement Enregistré ✓" else "Chargement Enregistré ✓",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isVers) Emerald400 else Rose400,
                                fontWeight = FontWeight.Black
                            )
                            Text(receipt.supplierName, style = MaterialTheme.typography.labelSmall, color = Slate400)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Montant :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                            Text(formatDa(receipt.montant), color = if (isVers) Emerald400 else Rose400, style = NumericTextStyle.copy(fontSize = 16.sp))
                        }
                        if (receipt.paidNow > 0.01) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Payé sur place :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                Text(formatDa(receipt.paidNow), color = Emerald400, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ancien solde :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                            Text(formatSignedBalance(receipt.ancienSolde), color = Slate200, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nouveau solde :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                            Text(formatSignedBalance(receipt.nouveauSolde), color = BannerGold, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                        }
                        if (receipt.note.isNotBlank()) {
                            Text("Note : ${receipt.note}", color = Cyan300, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (hasFacturePhoto) {
                    OutlinedButton(
                        onClick = { showPhotoViewer = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.3.dp, Cyan400)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = Cyan300, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Voir / Partager Photo Facture / BL", color = Cyan300, fontWeight = FontWeight.Black)
                    }
                }

                if (!receipt.receiptPngPath.isNullOrBlank()) {
                    val pngFile = remember(receipt.receiptPngPath) { File(receipt.receiptPngPath) }
                    Button(
                        onClick = {
                            if (pngFile.exists()) {
                                if (receipt.supplierPhones.size > 1) {
                                    showPhonePicker = true
                                } else {
                                    val targetPhone = receipt.supplierTel.ifBlank { settings.ownerWhatsAppPhone }
                                    SupplierDocuments.shareReceiptPngToWhatsApp(context, pngFile, targetPhone, receipt)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                receipt.supplierPhones.size > 1 -> "Envoyer Reçu PNG (Choisir Contact)"
                                receipt.supplierTel.isNotBlank() -> "Envoyer Reçu PNG au Fournisseur"
                                else -> "Envoyer Reçu PNG WhatsApp"
                            },
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Button(
                    onClick = {
                        val pdfFile = receipt.cumulativePdfPath?.let { File(it) }?.takeIf { it.exists() }
                        if (pdfFile != null) {
                            SupplierDocuments.shareOrOpenFile(context, pdfFile, "application/pdf", "PDF Suivi Fournisseurs")
                        } else {
                            onDownloadPdf()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ouvrir / Partager PDF Cumulatif", fontWeight = FontWeight.Black)
                }
            }
        }
    }

    if (showPhotoViewer && !receipt.facturePhotoPath.isNullOrBlank()) {
        FacturePhotoFileViewerDialog(
            title = "Facture / BL — ${receipt.supplierName}",
            subtitle = "${formatShortDate(receipt.date)} • ${formatDa(receipt.montant)}",
            filePath = receipt.facturePhotoPath,
            onDismiss = { showPhotoViewer = false }
        )
    }

    if (showPhonePicker && !receipt.receiptPngPath.isNullOrBlank()) {
        val pngFile = File(receipt.receiptPngPath)
        PhonePickerSheetDialog(
            title = "Envoyer Reçu PNG à...",
            phones = receipt.supplierPhones,
            ownerFallbackPhone = settings.ownerWhatsAppPhone,
            onPickPhone = { picked ->
                if (pngFile.exists()) {
                    SupplierDocuments.shareReceiptPngToWhatsApp(context, pngFile, picked, receipt)
                }
            },
            onDismiss = { showPhonePicker = false }
        )
    }
}
