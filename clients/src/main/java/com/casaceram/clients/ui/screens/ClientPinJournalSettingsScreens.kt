package com.casaceram.clients.ui.screens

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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.clients.R
import com.casaceram.clients.data.ClientAppSettings
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.data.ReceiptPaperFormat
import com.casaceram.clients.data.formatDa
import com.casaceram.clients.data.formatShortDate
import com.casaceram.clients.ui.components.BonPhotoFileViewerDialog
import com.casaceram.clients.ui.components.ClientTextField
import com.casaceram.clients.ui.components.InlineBonThumbnailRow
import com.casaceram.clients.ui.theme.Amber500
import com.casaceram.clients.ui.theme.Amber950
import com.casaceram.clients.ui.theme.CanvasGradient
import com.casaceram.clients.ui.theme.Coral400
import com.casaceram.clients.ui.theme.Coral500
import com.casaceram.clients.ui.theme.Coral950
import com.casaceram.clients.ui.theme.Emerald500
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
import java.io.File

@Composable
fun ClientPinLockScreen(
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
            color = TealDeep900,
            border = BorderStroke(1.5.dp, GoldBanner.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_clients_fg),
                    contentDescription = "Logo Clients Crédit",
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                )
                Text("Accès Privé • Clients Crédit", style = MaterialTheme.typography.titleLarge, color = GoldBanner, fontWeight = FontWeight.Black)
                Text(companyName, style = MaterialTheme.typography.labelMedium, color = TextMuted)

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (filled) GoldBanner else TealElevated)
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = Coral400, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                                    containerColor = if (key == "C") Coral950 else TealCard,
                                    contentColor = if (key == "C") Coral400 else OnDark
                                ),
                                border = BorderStroke(1.dp, TealBorder)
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
fun ClientJournalScreen(
    clients: List<CreditClient>,
    movements: List<ClientMovement>
) {
    var search by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") } // "all" | "versement" | "bon" | "photos"
    var viewingPhotoMov by remember { mutableStateOf<ClientMovement?>(null) }
    val clientById = remember(clients) { clients.associateBy { it.id } }

    val filtered = remember(movements, search, typeFilter, clientById) {
        val q = search.trim().lowercase()
        movements.filter { m ->
            val matchType = when (typeFilter) {
                "versement" -> m.type == "versement"
                "bon" -> m.type != "versement"
                "photos" -> !m.photoPath.isNullOrBlank() && File(m.photoPath).exists()
                else -> true
            }
            val cliName = clientById[m.clientId]?.nom?.lowercase() ?: ""
            val matchQ = q.isEmpty() ||
                cliName.contains(q) ||
                m.motif.lowercase().contains(q) ||
                (m.bonRef?.lowercase()?.contains(q) == true)
            matchType && matchQ
        }
    }

    val sumVers = remember(filtered) { filtered.filter { it.type == "versement" }.sumOf { it.montant } }
    val sumBons = remember(filtered) { filtered.filter { it.type != "versement" }.sumOf { it.montant } }

    Column(modifier = Modifier.fillMaxSize().background(CanvasGradient)) {
        Surface(color = TealDeep950.copy(alpha = 0.9f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Journal Global (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Black)
                Text("Versé / Avances : ${formatDa(sumVers)} • Bons : ${formatDa(sumBons)}", style = MaterialTheme.typography.labelSmall, color = Sky300, fontWeight = FontWeight.Bold)
                ClientTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filtrer par client, note ou N° Bon...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Sky400) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "Tous", "versement" to "Vers. (+)", "bon" to "Bons (−)", "photos" to "Photos").forEach { (key, label) ->
                        val active = typeFilter == key
                        Surface(
                            onClick = { typeFilter = key },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) Amber950 else TealCard,
                            border = BorderStroke(1.dp, if (active) GoldBanner else TealBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) GoldBanner else TextMuted,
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
                Text("Aucune opération trouvée.", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.id }) { m ->
                    val isVers = m.type == "versement"
                    val cli = clientById[m.clientId]
                    val hasPhoto = !m.photoPath.isNullOrBlank() && File(m.photoPath).exists()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TealDeep900,
                        border = BorderStroke(1.dp, if (isVers) Emerald500.copy(alpha = 0.5f) else Coral500.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cli?.nom ?: "Client", style = MaterialTheme.typography.titleSmall, color = GoldBanner, fontWeight = FontWeight.Black)
                                    Text(m.motif, style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    val refPart = m.bonRef?.takeIf { it.isNotBlank() }?.let { " • Bon: $it" } ?: ""
                                    Text("${formatShortDate(m.date)}$refPart", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = (if (isVers) "+" else "-") + formatDa(m.montant),
                                        style = NumericTextStyle.copy(fontSize = 14.5.sp),
                                        color = if (isVers) Mint400 else Coral400
                                    )
                                    Text(
                                        text = if (isVers) "VERSEMENT" else "BON / CRÉDIT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = if (isVers) Mint300 else Coral400,
                                        fontWeight = FontWeight.Black
                                    )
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

    viewingPhotoMov?.let { mv ->
        mv.photoPath?.let { path ->
            val name = clientById[mv.clientId]?.nom ?: "Client"
            BonPhotoFileViewerDialog(
                title = "Photo Bon — $name",
                subtitle = "${formatShortDate(mv.date)} • ${formatDa(mv.montant)}",
                filePath = path,
                onDismiss = { viewingPhotoMov = null }
            )
        }
    }
}

@Composable
fun ClientSettingsScreen(
    settings: ClientAppSettings,
    clientCount: Int,
    movementCount: Int,
    onUpdateSettings: (ClientAppSettings) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackupUri: (Uri, Boolean) -> Unit
) {
    var company by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var companyPhone by remember(settings.companyPhone) { mutableStateOf(settings.companyPhone) }
    var companyAddress by remember(settings.companyAddress) { mutableStateOf(settings.companyAddress) }
    var paperFormat by remember(settings.paperFormat) { mutableStateOf(settings.paperFormat) }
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
        // Private PIN card
        Surface(shape = RoundedCornerShape(16.dp), color = TealDeep900, border = BorderStroke(1.3.dp, GoldBanner.copy(alpha = 0.65f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = GoldBanner)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protection Privée (Code PIN)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Black)
                        Text(
                            text = if (settings.pinEnabled) "Verrouillage 4 chiffres ACTIF" else "Déverrouillé — Activez un PIN pour protéger vos comptes clients",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.pinEnabled) Mint300 else TextMuted
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.weight(1f).height(46.dp),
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
                            border = BorderStroke(1.2.dp, Coral500)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = null, tint = Coral400, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retirer", color = Coral400, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Printing Preferences Card
        Surface(shape = RoundedCornerShape(16.dp), color = TealDeep900, border = BorderStroke(1.2.dp, TealBorder)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = Sky300)
                    Text("Impression Reçus (Optionnelle)", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Black)
                }
                ClientTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Nom showroom / société sur reçu") },
                    modifier = Modifier.fillMaxWidth()
                )
                ClientTextField(
                    value = companyPhone,
                    onValueChange = { companyPhone = it },
                    label = { Text("Téléphone showroom (optionnel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                ClientTextField(
                    value = companyAddress,
                    onValueChange = { companyAddress = it },
                    label = { Text("Adresse (optionnel)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Format d'impression par défaut", style = MaterialTheme.typography.labelMedium, color = Sky300, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReceiptPaperFormat.entries.forEach { fmt ->
                        val active = paperFormat == fmt
                        Surface(
                            onClick = { paperFormat = fmt },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) Amber950 else TealCard,
                            border = BorderStroke(1.2.dp, if (active) GoldBanner else TealBorder)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                Text(fmt.label, style = MaterialTheme.typography.labelSmall, color = if (active) GoldBanner else TextMuted, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        onUpdateSettings(
                            settings.copy(
                                companyName = company,
                                companyPhone = companyPhone,
                                companyAddress = companyAddress,
                                paperFormat = paperFormat
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealElevated, contentColor = GoldBanner),
                    border = BorderStroke(1.2.dp, GoldBanner)
                ) { Text("Enregistrer Préférences", fontWeight = FontWeight.Black) }
            }
        }

        // Local Backup JSON Card
        Surface(shape = RoundedCornerShape(16.dp), color = TealDeep900, border = BorderStroke(1.2.dp, Sky400.copy(alpha = 0.6f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sauvegarde Locale (.json)", style = MaterialTheme.typography.titleMedium, color = Sky300, fontWeight = FontWeight.Black)
                Text(
                    text = "Base privée locale : $clientCount client(s) • $movementCount mouvement(s). Compatible avec les sauvegardes Clients Crédit et Casaceram 1.1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exporter Sauvegarde JSON", fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.3.dp, Sky400)
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Sky300, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importer Sauvegarde JSON", color = Sky300, fontWeight = FontWeight.Black)
                }
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = TealDeep900,
            titleContentColor = GoldBanner,
            textContentColor = TextSecondary,
            title = { Text("Définir Code PIN (4 chiffres)", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClientTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4); err = null },
                        label = { Text("Code PIN (4 chiffres)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClientTextField(
                        value = confirmPin,
                        onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(4); err = null },
                        label = { Text("Confirmer le code PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = Coral400, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
                TextButton(onClick = { showPinDialog = false }) { Text("Annuler", color = TextMuted) }
            }
        )
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = TealDeep900,
            titleContentColor = Sky300,
            textContentColor = TextSecondary,
            title = { Text("Mode d'importation JSON", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous fusionner avec vos clients actuels ou tout remplacer ?", textAlign = TextAlign.Start) },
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
                        border = BorderStroke(1.dp, Coral500)
                    ) { Text("Remplacer tout", color = Coral400, fontWeight = FontWeight.Bold) }
                    TextButton(onClick = { pendingImportUri = null }) { Text("Annuler", color = TextMuted) }
                }
            }
        )
    }
}
