package com.casaceram.fournisseurs.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.fournisseurs.R
import com.casaceram.fournisseurs.data.PrivateAppSettings
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.formatDa
import com.casaceram.fournisseurs.data.formatShortDate
import com.casaceram.fournisseurs.ui.components.ClearableTextField
import com.casaceram.fournisseurs.ui.components.FacturePhotoFileViewerDialog
import java.io.File
import com.casaceram.fournisseurs.ui.theme.Amber500
import com.casaceram.fournisseurs.ui.theme.Amber950
import com.casaceram.fournisseurs.ui.theme.BannerGold
import com.casaceram.fournisseurs.ui.theme.CanvasGradient
import com.casaceram.fournisseurs.ui.theme.Cyan300
import com.casaceram.fournisseurs.ui.theme.Cyan400
import com.casaceram.fournisseurs.ui.theme.Cyan500
import com.casaceram.fournisseurs.ui.theme.Emerald300
import com.casaceram.fournisseurs.ui.theme.Emerald400
import com.casaceram.fournisseurs.ui.theme.Emerald500
import com.casaceram.fournisseurs.ui.theme.Emerald950
import com.casaceram.fournisseurs.ui.theme.Navy900
import com.casaceram.fournisseurs.ui.theme.Navy950
import com.casaceram.fournisseurs.ui.theme.NumericTextStyle
import com.casaceram.fournisseurs.ui.theme.OnDark
import com.casaceram.fournisseurs.ui.theme.OnGold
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

@Composable
fun PinLockScreen(
    companyName: String,
    onVerifyPin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize().background(CanvasGradient).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, BannerGold.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_fournisseurs_fg),
                    contentDescription = "Logo Fournisseurs",
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                )
                Text("Accès Privé • Fournisseurs", style = MaterialTheme.typography.titleLarge, color = BannerGold, fontWeight = FontWeight.Black)
                Text(companyName, style = MaterialTheme.typography.labelMedium, color = Slate400)

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (filled) BannerGold else Slate800)
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = Rose400, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "BS"))
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { key ->
                            Button(
                                onClick = {
                                    errorMsg = null
                                    when (key) {
                                        "C" -> entered = ""
                                        "BS" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> {
                                            if (entered.length < 4) {
                                                val next = entered + key
                                                entered = next
                                                if (next.length == 4) {
                                                    if (!onVerifyPin(next)) {
                                                        errorMsg = "Code PIN incorrect"
                                                        entered = ""
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (key == "C") Rose950 else Slate850,
                                    contentColor = if (key == "C") Rose400 else OnDark
                                ),
                                border = BorderStroke(1.dp, Slate800)
                            ) {
                                if (key == "BS") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Effacer")
                                } else {
                                    Text(key, style = NumericTextStyle.copy(fontSize = 20.sp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JournalScreen(
    suppliers: List<Supplier>,
    movements: List<SupplierMovement>,
    onDownloadPdf: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") } // "all" | "versement" | "achat"
    var viewingPhotoMov by remember { mutableStateOf<SupplierMovement?>(null) }
    val supplierById = remember(suppliers) { suppliers.associateBy { it.id } }

    val filtered = remember(movements, search, typeFilter, supplierById) {
        val q = search.trim().lowercase()
        movements.filter { m ->
            val matchType = when (typeFilter) {
                "versement" -> m.type == "versement"
                "achat" -> m.type != "versement"
                else -> true
            }
            val supName = supplierById[m.supplierId]?.nom?.lowercase() ?: ""
            val matchQ = q.isEmpty() ||
                supName.contains(q) ||
                m.motif.lowercase().contains(q) ||
                (m.pieceJointeRef?.lowercase()?.contains(q) == true)
            matchType && matchQ
        }
    }

    val sumVers = remember(filtered) { filtered.filter { it.type == "versement" }.sumOf { it.montant } }
    val sumChg = remember(filtered) { filtered.filter { it.type != "versement" }.sumOf { it.montant } }

    Column(modifier = Modifier.fillMaxSize().background(CanvasGradient)) {
        Surface(color = Navy950.copy(alpha = 0.85f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Journal Global (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                        Text("Versé : ${formatDa(sumVers)} • Chg : ${formatDa(sumChg)}", style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDownloadPdf,
                        modifier = Modifier.height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, Cyan500),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Cyan400, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", color = Cyan400, fontWeight = FontWeight.Black)
                    }
                }
                ClearableTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filtrer par fournisseur, note ou N° BL...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "Tous", "versement" to "Versements (+)", "achat" to "Chargements (−)").forEach { (key, label) ->
                        val active = typeFilter == key
                        Surface(
                            onClick = { typeFilter = key },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) Amber950 else Slate850,
                            border = BorderStroke(1.dp, if (active) BannerGold else Slate800)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) BannerGold else Slate400,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Aucune opération enregistrée.", color = Slate400, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.id }) { m ->
                    val isVers = m.type == "versement"
                    val sup = supplierById[m.supplierId]
                    val hasPhoto = !m.photoPath.isNullOrBlank() && File(m.photoPath).exists()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate900,
                        border = BorderStroke(1.dp, if (isVers) Emerald500.copy(alpha = 0.5f) else Rose500.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sup?.displayTitle() ?: "Fournisseur", style = MaterialTheme.typography.titleSmall, color = BannerGold, fontWeight = FontWeight.Black)
                                    Text(m.motif, style = MaterialTheme.typography.bodySmall, color = Slate100, fontWeight = FontWeight.SemiBold)
                                    val refPart = m.pieceJointeRef?.takeIf { it.isNotBlank() }?.let { " • BL: $it" } ?: ""
                                    Text("${formatShortDate(m.date)}$refPart", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = (if (isVers) "+" else "-") + formatDa(m.montant),
                                        style = NumericTextStyle.copy(fontSize = 14.5.sp),
                                        color = if (isVers) Emerald400 else Rose400
                                    )
                                    Text(
                                        text = if (isVers) "VERSEMENT" else "CHARGEMENT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = if (isVers) Emerald300 else Rose400,
                                        fontWeight = FontWeight.Black
                                    )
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

    viewingPhotoMov?.let { mv ->
        mv.photoPath?.let { path ->
            val supTitle = supplierById[mv.supplierId]?.displayTitle() ?: "Fournisseur"
            FacturePhotoFileViewerDialog(
                title = "Facture / BL — $supTitle",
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
}

@Composable
fun PrivateSettingsScreen(
    settings: PrivateAppSettings,
    supplierCount: Int,
    movementCount: Int,
    onUpdateSettings: (PrivateAppSettings) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackupUri: (Uri, Boolean) -> Unit,
    onDownloadPdf: () -> Unit
) {
    var company by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var waPhone by remember(settings.ownerWhatsAppPhone) { mutableStateOf(settings.ownerWhatsAppPhone) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasGradient)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Private PIN Card
        Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.3.dp, BannerGold.copy(alpha = 0.6f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = BannerGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protection Privée (Moi Seul)", style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                        Text(
                            text = if (settings.pinEnabled) "Verrouillage par code PIN 4 chiffres ACTIF" else "Déverrouillé — Activez un code PIN pour sécuriser l'accès",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.pinEnabled) Emerald300 else Slate400
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.weight(1f).height(46.dp).testTag("setup_pin_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (settings.pinEnabled) "Changer le PIN" else "Activer Code PIN", fontWeight = FontWeight.Black)
                    }
                    if (settings.pinEnabled) {
                        OutlinedButton(
                            onClick = onDisablePin,
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Rose500)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, tint = Rose400, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retirer", color = Rose400, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Backup & Casaceram Import Card
        Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.2.dp, Cyan500.copy(alpha = 0.6f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sauvegarde & Transfert Casaceram", style = MaterialTheme.typography.titleMedium, color = Cyan300, fontWeight = FontWeight.Black)
                Text(
                    text = "Base privée locale : $supplierCount fournisseur(s) • $movementCount mouvement(s). Vous pouvez importer directement un fichier .json exporté depuis Casaceram 1.1 pour récupérer tous vos fournisseurs et leurs soldes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_backup_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exporter Sauvegarde JSON", fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_backup_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.3.dp, Cyan400)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Cyan300, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importer JSON (Fournisseurs ou Casaceram 1.1)", color = Cyan300, fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, BannerGold)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = BannerGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Générer PDF Global Cumulatif", color = BannerGold, fontWeight = FontWeight.Black)
                }
            }
        }

        // Identity & WhatsApp Preferences Card
        Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.dp, Slate700)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("En-tête PDF & WhatsApp", style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                ClearableTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Nom société (sur PDF & reçus)") },
                    modifier = Modifier.fillMaxWidth()
                )
                ClearableTextField(
                    value = waPhone,
                    onValueChange = { waPhone = it },
                    label = { Text("Mon N° WhatsApp (réception reçus PNG)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Envoi auto reçu PNG WhatsApp", style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                        Text("Ouvre WhatsApp automatiquement après chaque opération", style = MaterialTheme.typography.labelSmall, color = Slate400)
                    }
                    Switch(
                        checked = settings.autoShareWhatsAppPng,
                        onCheckedChange = { checked -> onUpdateSettings(settings.copy(autoShareWhatsAppPng = checked)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = OnDark, checkedTrackColor = Emerald500)
                    )
                }
                Button(
                    onClick = { onUpdateSettings(settings.copy(companyName = company, ownerWhatsAppPhone = waPhone)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = BannerGold),
                    border = BorderStroke(1.2.dp, BannerGold)
                ) { Text("Enregistrer Préférences", fontWeight = FontWeight.Black) }
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = Slate900,
            titleContentColor = BannerGold,
            textContentColor = Slate200,
            title = { Text("Définir Code PIN Privé (4 chiffres)", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClearableTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4); err = null },
                        label = { Text("Code PIN (4 chiffres)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClearableTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4); err = null },
                        label = { Text("Confirmer le code PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = Rose400, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPin.length != 4 -> err = "Entrez exactement 4 chiffres"
                            newPin != confirmPin -> err = "Les deux codes ne correspondent pas"
                            else -> {
                                onEnablePin(newPin)
                                showPinDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) { Text("Activer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Annuler", color = Slate400) }
            }
        )
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = Slate900,
            titleContentColor = Cyan300,
            textContentColor = Slate200,
            title = { Text("Mode d'importation JSON", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous fusionner les fournisseurs importés avec ceux déjà présents, ou tout remplacer ?", textAlign = TextAlign.Start) },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBackupUri(uri, false)
                        pendingImportUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) { Text("Fusionner", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onImportBackupUri(uri, true)
                            pendingImportUri = null
                        },
                        border = BorderStroke(1.dp, Rose500)
                    ) { Text("Remplacer tout", color = Rose400, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { pendingImportUri = null }) { Text("Annuler", color = Slate400) }
                }
            }
        )
    }
}
