package com.casaceram.clients.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Print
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.clients.data.ClientAppSettings
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.ClientOperationSummary
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.data.ReceiptPaperFormat
import com.casaceram.clients.data.computeClientRunningLedger
import com.casaceram.clients.data.formatClientBalance
import com.casaceram.clients.data.formatClientBalanceShort
import com.casaceram.clients.data.formatDa
import com.casaceram.clients.data.formatShortDate
import com.casaceram.clients.data.round2
import com.casaceram.clients.ui.theme.Amber500
import com.casaceram.clients.ui.theme.Amber950
import com.casaceram.clients.ui.theme.Coral400
import com.casaceram.clients.ui.theme.Coral500
import com.casaceram.clients.ui.theme.Coral950
import com.casaceram.clients.ui.theme.Emerald500
import com.casaceram.clients.ui.theme.Emerald950
import com.casaceram.clients.ui.theme.GoldBanner
import com.casaceram.clients.ui.theme.Mint300
import com.casaceram.clients.ui.theme.Mint400
import com.casaceram.clients.ui.theme.NumericTextStyle
import com.casaceram.clients.ui.theme.OnDark
import com.casaceram.clients.ui.theme.OnGold
import com.casaceram.clients.ui.theme.Sky300
import com.casaceram.clients.ui.theme.Sky400
import com.casaceram.clients.ui.theme.TealBorder
import com.casaceram.clients.ui.theme.TealCard
import com.casaceram.clients.ui.theme.TealDeep900
import com.casaceram.clients.ui.theme.TealDeep950
import com.casaceram.clients.ui.theme.TealElevated
import com.casaceram.clients.ui.theme.TextMuted
import com.casaceram.clients.ui.theme.TextPrimary
import com.casaceram.clients.ui.theme.TextSecondary
import com.casaceram.clients.util.ClientPrintAndPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun ClientMoveDialog(
    title: String,
    defaultMotif: String,
    currentBalance: Double,
    isBonMarchandise: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, motif: String, bonRef: String?, paidNow: Double, photoUri: Uri?) -> Unit
) {
    BackHandler { onDismiss() }
    var amtStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("0") }
    var editingPaid by remember { mutableStateOf(false) }
    var motif by remember { mutableStateOf(defaultMotif) }
    var bonRef by remember { mutableStateOf("") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showKeypad by remember { mutableStateOf(true) }
    var isPristine by remember { mutableStateOf(true) }

    val amtVal = (amtStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val paidVal = if (isBonMarchandise) (paidStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) else 0.0
    val projected = round2(if (isBonMarchandise) currentBalance + amtVal - paidVal else currentBalance - amtVal)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = TealDeep900,
            border = BorderStroke(1.5.dp, accentColor)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = TealDeep950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = GoldBanner, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                if (isBonMarchandise) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClientNumericBox(
                            label = "Montant du Bon (Crédit)",
                            value = amtStr,
                            isActive = showKeypad && !editingPaid,
                            accentColor = accentColor,
                            onSelect = { editingPaid = false; isPristine = true; showKeypad = true },
                            onClear = { amtStr = "0"; isPristine = true },
                            modifier = Modifier.weight(1f)
                        )
                        ClientNumericBox(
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
                    ClientNumericBox(
                        label = "Montant Versé / Avance (DA)",
                        value = amtStr,
                        isActive = showKeypad,
                        accentColor = accentColor,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { amtStr = "0"; isPristine = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val projBg = when {
                    projected < -0.01 -> Emerald950
                    projected > 0.01 -> Coral950
                    else -> TealCard
                }
                val projFg = if (projected > 0.01) Coral400 else Mint300

                Surface(shape = RoundedCornerShape(10.dp), color = projBg, border = BorderStroke(1.dp, projFg.copy(alpha = 0.6f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("Ancien solde : ${formatClientBalance(currentBalance)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontWeight = FontWeight.Bold)
                        Text("Nouveau solde : ${formatClientBalance(projected)}", style = MaterialTheme.typography.labelMedium, color = projFg, fontWeight = FontWeight.Black)
                    }
                }

                ClientTextField(
                    value = motif,
                    onValueChange = { motif = it },
                    label = { Text(if (isBonMarchandise) "Détail marchandise / Carrelage" else "Note (Versement / Avance)") },
                    onFocusGained = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )
                ClientTextField(
                    value = bonRef,
                    onValueChange = { bonRef = it },
                    label = { Text("N° Bon / Référence (optionnel)") },
                    onFocusGained = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )

                BonPhotoAttachCard(
                    label = if (isBonMarchandise) "Photo du Bon / Marchandise (optionnel)" else "Photo justificatif (optionnel)",
                    selectedUri = selectedPhotoUri,
                    onPhotoSelected = { selectedPhotoUri = it },
                    onInteractStart = { showKeypad = false }
                )

                AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                    ClientAmountKeypad(
                        onKeyPress = { key ->
                            val cur = if (isBonMarchandise && editingPaid) paidStr else amtStr
                            val (next, nextPristine) = applyClientKeypad(cur, key, isPristine)
                            if (isBonMarchandise && editingPaid) paidStr = next else amtStr = next
                            isPristine = nextPristine
                        },
                        onQuickDelta = { d ->
                            if (isBonMarchandise && editingPaid) paidStr = applyClientQuickDelta(paidStr, d)
                            else amtStr = applyClientQuickDelta(amtStr, d)
                            isPristine = false
                        }
                    )
                }

                Button(
                    onClick = {
                        if (amtVal > 0.0) {
                            onConfirm(amtVal, motif.ifBlank { defaultMotif }, bonRef.trim().takeIf { it.isNotBlank() }, paidVal, selectedPhotoUri)
                        }
                    },
                    enabled = amtVal > 0.0,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("client_move_save_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnDark)
                ) {
                    Text(
                        text = if (isBonMarchandise) "Enregistrer Bon / Crédit" else "Enregistrer Versement / Avance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun ClientEditorDialog(
    editTarget: CreditClient?,
    onDismiss: () -> Unit,
    onSave: (CreditClient) -> Unit
) {
    BackHandler { onDismiss() }
    var nom by remember(editTarget?.id) { mutableStateOf(editTarget?.nom ?: "") }
    var chantier by remember(editTarget?.id) { mutableStateOf(editTarget?.chantier ?: "") }
    var contact1 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact ?: "") }
    var tel1 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel ?: "") }
    var contact2 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact2 ?: "") }
    var tel2 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel2 ?: "") }
    var contact3 by remember(editTarget?.id) { mutableStateOf(editTarget?.contact3 ?: "") }
    var tel3 by remember(editTarget?.id) { mutableStateOf(editTarget?.tel3 ?: "") }

    val initSlots = remember(editTarget?.id) {
        when {
            editTarget == null -> 1
            editTarget.tel3.isNotBlank() || editTarget.contact3.isNotBlank() -> 3
            editTarget.tel2.isNotBlank() || editTarget.contact2.isNotBlank() -> 2
            else -> 1
        }
    }
    var visiblePhones by remember(editTarget?.id) { mutableIntStateOf(initSlots) }
    var soldeInitStr by remember(editTarget?.id) { mutableStateOf("0") }
    var isAvanceInit by remember(editTarget?.id) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = TealDeep900,
            border = BorderStroke(1.5.dp, TealBorder)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = TealDeep950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editTarget != null) "Modifier Client" else "Nouveau Client",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBanner,
                            fontWeight = FontWeight.Black
                        )
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                ClientTextField(
                    value = nom,
                    onValueChange = { nom = it },
                    label = { Text("Nom du client *") },
                    modifier = Modifier.fillMaxWidth().testTag("client_name_input")
                )
                ClientTextField(
                    value = chantier,
                    onValueChange = { chantier = it },
                    label = { Text("Chantier / Entreprise / Ville (optionnel)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(shape = RoundedCornerShape(14.dp), color = TealDeep950, border = BorderStroke(1.dp, TealBorder)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Téléphones ($visiblePhones / 3)", style = MaterialTheme.typography.labelLarge, color = Sky300, fontWeight = FontWeight.Black)
                            if (visiblePhones < 3) {
                                OutlinedButton(
                                    onClick = { visiblePhones = (visiblePhones + 1).coerceAtMost(3) },
                                    modifier = Modifier.height(34.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(1.dp, GoldBanner),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = GoldBanner, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("N° ${visiblePhones + 1}", color = GoldBanner, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        ClientPhoneSlot(1, tel1, { tel1 = it }, contact1, { contact1 = it })
                        if (visiblePhones >= 2) ClientPhoneSlot(2, tel2, { tel2 = it }, contact2, { contact2 = it })
                        if (visiblePhones >= 3) ClientPhoneSlot(3, tel3, { tel3 = it }, contact3, { contact3 = it })
                    }
                }

                if (editTarget == null) {
                    ClientTextField(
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
                                containerColor = if (!isAvanceInit) Coral950 else TealCard,
                                contentColor = if (!isAvanceInit) Coral400 else TextMuted
                            ),
                            border = BorderStroke(1.2.dp, if (!isAvanceInit) Coral500 else TealBorder)
                        ) { Text("Client me doit (Crédit)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                        OutlinedButton(
                            onClick = { isAvanceInit = true },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isAvanceInit) Emerald950 else TealCard,
                                contentColor = if (isAvanceInit) Mint300 else TextMuted
                            ),
                            border = BorderStroke(1.2.dp, if (isAvanceInit) Emerald500 else TealBorder)
                        ) { Text("Client en Avance", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                Button(
                    onClick = {
                        if (nom.isNotBlank()) {
                            val initAmt = soldeInitStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val signedInit = if (isAvanceInit) -initAmt else initAmt
                            val result = if (editTarget != null) {
                                editTarget.copy(
                                    nom = nom.trim(),
                                    chantier = chantier.trim(),
                                    contact = contact1.trim(),
                                    tel = tel1.trim(),
                                    contact2 = contact2.trim(),
                                    tel2 = tel2.trim(),
                                    contact3 = contact3.trim(),
                                    tel3 = tel3.trim()
                                )
                            } else {
                                CreditClient(
                                    id = "c_${UUID.randomUUID().toString().take(8)}",
                                    nom = nom.trim(),
                                    chantier = chantier.trim(),
                                    contact = contact1.trim(),
                                    tel = tel1.trim(),
                                    contact2 = contact2.trim(),
                                    tel2 = tel2.trim(),
                                    contact3 = contact3.trim(),
                                    tel3 = tel3.trim(),
                                    soldeCredit = round2(signedInit),
                                    totalMarchandise = if (!isAvanceInit) round2(initAmt) else 0.0
                                )
                            }
                            onSave(result)
                        }
                    },
                    enabled = nom.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_client_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) { Text(if (editTarget != null) "Enregistrer Modifications" else "Créer Client", fontWeight = FontWeight.Black) }
            }
        }
    }
}

@Composable
private fun ClientPhoneSlot(
    slot: Int,
    tel: String,
    onTelChange: (String) -> Unit,
    person: String,
    onPersonChange: (String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ClientTextField(
            value = tel,
            onValueChange = onTelChange,
            label = { Text("Tél. $slot") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.weight(1.15f)
        )
        ClientTextField(
            value = person,
            onValueChange = onPersonChange,
            label = { Text("Personne $slot") },
            placeholder = { Text("Ex: Maçon") },
            modifier = Modifier.weight(0.95f)
        )
    }
}

@Composable
fun ClientHistoryDialog(
    client: CreditClient,
    movements: List<ClientMovement>,
    settings: ClientAppSettings,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDeleteClient: () -> Unit,
    onDeleteMovement: (String) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var pendingDeleteMov by remember { mutableStateOf<ClientMovement?>(null) }
    var viewingPhotoMov by remember { mutableStateOf<ClientMovement?>(null) }
    var onlyWithPhotos by remember { mutableStateOf(false) }

    val phones = remember(client) { client.allPhones() }
    val fullLedger = remember(client, movements) { computeClientRunningLedger(client, movements).reversed() }
    val shownLedger = remember(fullLedger, onlyWithPhotos) {
        if (!onlyWithPhotos) fullLedger
        else fullLedger.filter { !it.movement.photoPath.isNullOrBlank() && File(it.movement.photoPath).exists() }
    }
    val photoCount = remember(fullLedger) {
        fullLedger.count { !it.movement.photoPath.isNullOrBlank() && File(it.movement.photoPath).exists() }
    }
    val totalBons = remember(fullLedger, client) {
        fullLedger.filter { it.movement.type != "versement" }.sumOf { it.movement.montant }.coerceAtLeast(client.totalMarchandise)
    }
    val totalVers = remember(fullLedger) { fullLedger.filter { it.movement.type == "versement" }.sumOf { it.movement.montant } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(12.dp),
            shape = RoundedCornerShape(22.dp),
            color = TealDeep900,
            border = BorderStroke(1.5.dp, TealBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = TealDeep950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(client.nom, style = MaterialTheme.typography.titleMedium, color = GoldBanner, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(client.chantier.ifBlank { "Compte Client Crédit / Avances" }, style = MaterialTheme.typography.labelSmall, color = Sky300, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = Sky400, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = onDeleteClient, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Coral400, modifier = Modifier.size(19.dp))
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                        }
                    }
                }

                // Balance card
                Surface(shape = RoundedCornerShape(12.dp), color = TealDeep950, border = BorderStroke(1.dp, TealBorder)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bons pris : ${formatDa(totalBons)}", style = MaterialTheme.typography.labelMedium, color = Coral400, fontWeight = FontWeight.Bold)
                            Text("Versé / Avances : ${formatDa(totalVers)}", style = MaterialTheme.typography.labelMedium, color = Mint400, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Solde Actuel : ${formatClientBalance(client.soldeCredit)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (client.soldeCredit > 0.01) Coral400 else Mint300,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Contacts (Appeler only — no WhatsApp clutter)
                if (phones.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = TealDeep950, border = BorderStroke(1.dp, TealBorder)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            phones.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.label, style = MaterialTheme.typography.labelSmall, color = Sky300, fontWeight = FontWeight.Bold)
                                        Text(entry.number, style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.Black)
                                    }
                                    OutlinedButton(
                                        onClick = { ClientPrintAndPhotos.dialPhone(context, entry.number) },
                                        modifier = Modifier.height(34.dp),
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(1.dp, Sky400),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Appeler", tint = Sky400, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Appeler", color = Sky300, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Row: Filter Bon Photos + Optional Print Statement
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onlyWithPhotos = !onlyWithPhotos },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (onlyWithPhotos) Amber950 else TealCard,
                            contentColor = if (onlyWithPhotos) GoldBanner else TextSecondary
                        ),
                        border = BorderStroke(1.2.dp, if (onlyWithPhotos) GoldBanner else TealBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Photos Bons ($photoCount)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                    }
                    Button(
                        onClick = { ClientPrintAndPhotos.printClientStatement(context, client, movements, settings) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Imprimer Relevé", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                    }
                }

                if (shownLedger.isEmpty()) {
                    Text(
                        text = if (onlyWithPhotos) "Aucune photo de bon enregistrée pour ce client." else "Aucun mouvement enregistré pour ce client.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shownLedger.forEach { entry ->
                            val m = entry.movement
                            val isVers = m.type == "versement"
                            val hasPhoto = !m.photoPath.isNullOrBlank() && File(m.photoPath).exists()
                            val ancienForRow = round2(if (isVers) entry.balanceAfter + m.montant else entry.balanceAfter - m.montant)

                            Surface(shape = RoundedCornerShape(12.dp), color = TealDeep950, border = BorderStroke(1.dp, TealBorder)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.motif, style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                            val refPart = m.bonRef?.takeIf { it.isNotBlank() }?.let { " • Bon: $it" } ?: ""
                                            Text("${formatShortDate(m.date)}$refPart", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = (if (isVers) "+" else "-") + formatDa(m.montant),
                                                style = NumericTextStyle.copy(fontSize = 13.5.sp),
                                                color = if (isVers) Mint400 else Coral400
                                            )
                                            Text(
                                                text = "Solde: ${formatClientBalanceShort(entry.balanceAfter)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.balanceAfter > 0.01) Coral400 else Mint300,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val rec = ClientOperationSummary(
                                                    id = m.id,
                                                    clientId = client.id,
                                                    clientName = client.nom,
                                                    chantier = client.chantier,
                                                    clientPhone = client.primaryPhone(),
                                                    date = m.date,
                                                    type = m.type,
                                                    montant = m.montant,
                                                    paidNow = 0.0,
                                                    note = m.motif,
                                                    bonRef = m.bonRef,
                                                    photoPath = m.photoPath,
                                                    ancienSolde = ancienForRow,
                                                    nouveauSolde = entry.balanceAfter,
                                                    auteur = m.auteur
                                                )
                                                ClientPrintAndPhotos.printOperationReceipt(context, rec, settings)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = "Imprimer reçu", tint = GoldBanner, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(onClick = { pendingDeleteMov = m }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Supprimer mouvement", tint = Coral400, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    if (hasPhoto) {
                                        InlineBonThumbnailRow(
                                            filePath = m.photoPath!!,
                                            onClick = { viewingPhotoMov = m }
                                        )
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
            BonPhotoFileViewerDialog(
                title = "Photo Bon — ${client.nom}",
                subtitle = buildString {
                    append(formatShortDate(mv.date))
                    mv.bonRef?.takeIf { it.isNotBlank() }?.let { append(" • Bon: $it") }
                    append(" • ${formatDa(mv.montant)}")
                },
                filePath = path,
                onDismiss = { viewingPhotoMov = null }
            )
        }
    }

    pendingDeleteMov?.let { mv ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMov = null },
            containerColor = TealDeep900,
            titleContentColor = OnDark,
            textContentColor = TextSecondary,
            title = { Text("Supprimer ce mouvement ?", fontWeight = FontWeight.Black) },
            text = { Text("Le solde de ${client.nom} sera automatiquement recalculé après suppression de ${formatDa(mv.montant)}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMovement(mv.id)
                        pendingDeleteMov = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark)
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMov = null }) { Text("Annuler", color = TextMuted) }
            }
        )
    }
}

@Composable
fun InlineBonThumbnailRow(
    filePath: String,
    onClick: () -> Unit
) {
    val thumb by produceState<Bitmap?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) { ClientPrintAndPhotos.loadScaledBitmap(filePath, 240) }
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = TealCard,
        border = BorderStroke(1.dp, GoldBanner.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = "Miniature photo du bon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(Icons.Default.Image, contentDescription = null, tint = GoldBanner, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Photo du Bon enregistrée", style = MaterialTheme.typography.labelSmall, color = GoldBanner, fontWeight = FontWeight.Black)
                Text("Touchez pour agrandir et montrer au client", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
            }
        }
    }
}

/**
 * Clean post-operation recap dialog with OPTIONAL receipt printing (Ticket 80mm / A5 / A4).
 * Zero WhatsApp or PDF share popups.
 */
@Composable
fun ClientOperationResultDialog(
    summary: ClientOperationSummary,
    settings: ClientAppSettings,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val isVers = summary.type == "versement"
    var selectedFormat by remember(summary.id) { mutableStateOf(settings.paperFormat) }
    var showPhotoViewer by remember { mutableStateOf(false) }
    val hasPhoto = !summary.photoPath.isNullOrBlank() && File(summary.photoPath).exists()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = TealDeep900,
            border = BorderStroke(1.5.dp, if (isVers) Emerald500 else Coral500)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = TealDeep950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVers) "Versement / Avance Enregistré ✓" else "Bon Marchandise Enregistré ✓",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isVers) Mint400 else Coral400,
                                fontWeight = FontWeight.Black
                            )
                            Text(summary.clientName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealElevated, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("OK", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = TealDeep950, border = BorderStroke(1.dp, TealBorder)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isVers) "Montant reçu :" else "Montant du bon :", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            Text(formatDa(summary.montant), color = if (isVers) Mint400 else Coral400, style = NumericTextStyle.copy(fontSize = 16.sp))
                        }
                        if (summary.paidNow > 0.01) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Payé sur place :", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                Text(formatDa(summary.paidNow), color = Mint400, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ancien solde :", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            Text(formatClientBalance(summary.ancienSolde), color = TextSecondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Solde actuel :", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            Text(formatClientBalance(summary.nouveauSolde), color = GoldBanner, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                        }
                        if (!summary.bonRef.isNullOrBlank()) {
                            Text("N° Bon : ${summary.bonRef}", color = Sky300, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        if (summary.note.isNotBlank()) {
                            Text("Note : ${summary.note}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (hasPhoto) {
                    InlineBonThumbnailRow(
                        filePath = summary.photoPath!!,
                        onClick = { showPhotoViewer = true }
                    )
                }

                // Paper size selector for optional print
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReceiptPaperFormat.entries.forEach { fmt ->
                        val active = selectedFormat == fmt
                        Surface(
                            onClick = { selectedFormat = fmt },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) Amber950 else TealCard,
                            border = BorderStroke(1.dp, if (active) GoldBanner else TealBorder)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(fmt.label, style = MaterialTheme.typography.labelSmall, color = if (active) GoldBanner else TextMuted, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                Button(
                    onClick = { ClientPrintAndPhotos.printOperationReceipt(context, summary, settings, selectedFormat) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("print_receipt_optional_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Imprimer Reçu (Optionnel)", fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TealBorder)
                ) {
                    Text("Fermer sans imprimer", color = TextSecondary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showPhotoViewer && !summary.photoPath.isNullOrBlank()) {
        BonPhotoFileViewerDialog(
            title = "Photo Bon — ${summary.clientName}",
            subtitle = "${formatShortDate(summary.date)} • ${formatDa(summary.montant)}",
            filePath = summary.photoPath,
            onDismiss = { showPhotoViewer = false }
        )
    }
}
