package com.casaceram.fournisseurs.ui.components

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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
    onConfirm: (amount: Double, motif: String, blRef: String?, paidNow: Double) -> Unit
) {
    BackHandler { onDismiss() }
    var amtStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("0") }
    var editingPaid by remember { mutableStateOf(false) }
    var motif by remember { mutableStateOf(defaultMotif) }
    var blRef by remember { mutableStateOf("") }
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
                    label = { Text("N° BL / Bon (optionnel)") },
                    onFocusGained = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )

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
                            onConfirm(amtVal, motif.ifBlank { defaultMotif }, blRef.trim().takeIf { it.isNotBlank() }, paidVal)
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
    var nom by remember(editTarget?.id) { mutableStateOf(editTarget?.nom ?: "") }
    var usine by remember(editTarget?.id) { mutableStateOf(editTarget?.usineRepresentee ?: "") }
    var contact by remember(editTarget?.id) { mutableStateOf(editTarget?.contact ?: "") }
    var tel by remember(editTarget?.id) { mutableStateOf(editTarget?.tel ?: "") }
    var soldeInitStr by remember(editTarget?.id) { mutableStateOf("0") }
    var isAvanceInit by remember(editTarget?.id) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(14.dp),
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
                ClearableTextField(value = nom, onValueChange = { nom = it }, label = { Text("Nom / Raison sociale *") }, modifier = Modifier.fillMaxWidth())
                ClearableTextField(value = usine, onValueChange = { usine = it }, label = { Text("Usine / Marque représentée") }, modifier = Modifier.fillMaxWidth())
                ClearableTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact (optionnel)") }, modifier = Modifier.fillMaxWidth())
                ClearableTextField(
                    value = tel,
                    onValueChange = { tel = it },
                    label = { Text("Téléphone / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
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
                        if (nom.isNotBlank()) {
                            val initAmt = soldeInitStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val signedInit = if (isAvanceInit) -initAmt else initAmt
                            val result = if (editTarget != null) {
                                editTarget.copy(
                                    nom = nom.trim(),
                                    usineRepresentee = usine.trim().ifBlank { "USINE" },
                                    contact = contact.trim(),
                                    tel = tel.trim()
                                )
                            } else {
                                Supplier(
                                    id = "f_${UUID.randomUUID().toString().take(8)}",
                                    nom = nom.trim(),
                                    contact = contact.trim(),
                                    tel = tel.trim(),
                                    adresse = "",
                                    usineRepresentee = usine.trim().ifBlank { "USINE" },
                                    soldeDette = round2(signedInit),
                                    totalAchats = if (!isAvanceInit) round2(initAmt) else 0.0
                                )
                            }
                            onSave(result)
                        }
                    },
                    enabled = nom.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_supplier_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) { Text(if (editTarget != null) "Enregistrer Modifications" else "Créer Fournisseur", fontWeight = FontWeight.Black) }
            }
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
    onShareMovementPng: (SupplierMovement, Double, Boolean) -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var pendingDeleteMov by remember { mutableStateOf<SupplierMovement?>(null) }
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
                            Text(supplier.nom, style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(supplier.usineRepresentee.ifBlank { "Fournisseur" }, style = MaterialTheme.typography.labelSmall, color = Purple300)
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

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onDownloadPdf,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF Relevé", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                    }
                    if (supplier.tel.isNotBlank()) {
                        OutlinedButton(
                            onClick = { SupplierDocuments.dialPhone(context, supplier.tel) },
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Cyan400),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Appeler", tint = Cyan400, modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                SupplierDocuments.openWhatsAppText(
                                    context,
                                    supplier.tel,
                                    "Salam ${supplier.nom}, ${settings.companyName}. Solde actuel : ${formatSignedBalance(supplier.soldeDette)}."
                                )
                            },
                            modifier = Modifier.weight(0.9f).height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Emerald500),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("WhatsApp", color = Emerald300, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                        }
                    }
                }

                if (ledger.isEmpty()) {
                    Text("Aucun mouvement enregistré pour ce fournisseur.", color = Slate400, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ledger.forEach { entry ->
                            val m = entry.movement
                            val isVers = m.type == "versement"
                            val afterLabel = when {
                                entry.balanceAfter > 0.01 -> "-${formatDa(entry.balanceAfter)}"
                                entry.balanceAfter < -0.01 -> "+${formatDa(abs(entry.balanceAfter))}"
                                else -> "0 DA"
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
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
                                        onClick = { onShareMovementPng(m, entry.balanceAfter, supplier.tel.isNotBlank()) },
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
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteMov?.let { mv ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMov = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate200,
            title = { Text("Supprimer ce mouvement ?", fontWeight = FontWeight.Black) },
            text = { Text("Le solde de ${supplier.nom} sera automatiquement recalculé après suppression de ${formatDa(mv.montant)}.") },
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

                if (!receipt.receiptPngPath.isNullOrBlank()) {
                    val pngFile = remember(receipt.receiptPngPath) { File(receipt.receiptPngPath) }
                    Button(
                        onClick = {
                            if (pngFile.exists()) {
                                val targetPhone = receipt.supplierTel.ifBlank { settings.ownerWhatsAppPhone }
                                SupplierDocuments.shareReceiptPngToWhatsApp(context, pngFile, targetPhone, receipt)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (receipt.supplierTel.isNotBlank()) "Envoyer Reçu PNG au Fournisseur" else "Envoyer Reçu PNG WhatsApp",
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
}
