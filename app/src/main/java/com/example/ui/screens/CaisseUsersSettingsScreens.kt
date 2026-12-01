// Casaceram POS
package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.WifiTethering
import com.example.ui.LanSyncUiState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.AppSettings
import com.example.data.model.CaisseMovement
import com.example.data.model.DailyCaisseCount
import com.example.data.model.DepotNotification
import com.example.data.model.EffectivePermissions
import com.example.data.model.PosSeeds
import com.example.data.model.RolePolicy
import com.example.data.model.StaffUser
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.WaRecipient
import com.example.data.model.formatDa
import com.example.data.model.formatProductDesignation
import com.example.util.CatalogSpreadsheetEngine
import com.example.util.SaleSystemNotifier
import com.example.util.SpreadsheetImportResult
import com.example.data.model.formatM2
import com.example.data.model.toDzWhatsAppDigits
import com.example.util.QrCodeGenerator
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.DocumentStudioDialog
import com.example.ui.components.InvoicePdfGenerator
import com.example.ui.components.NonImeNumericKeypad
import com.example.ui.components.NumericDisplayField
import com.example.ui.components.applyKeypadInput
import com.example.ui.components.applyKeypadQuickDelta
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerEmerald
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple500
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun SettingsScreen(
    storeInfo: StoreInfo,
    settings: AppSettings,
    autoWhatsappPhoto: Boolean = true,
    isAdmin: Boolean = true,
    onChangeAdminPin: (String) -> Boolean = { true },
    onSaveStoreInfo: (StoreInfo) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onSetAutoWhatsappPhoto: (Boolean) -> Unit = {},
    onExportJson: ((String) -> Unit) -> Unit,
    onImportJson: (String) -> Unit,
    productsCount: Int = 0,
    activeProducts: List<TileProduct> = emptyList(),
    onClearActiveCatalog: () -> Unit = {},
    onImportSpreadsheetCatalog: (List<TileProduct>, Boolean) -> Unit = { _, _ -> },
    onExportFullBackup: () -> Unit = {},
    onRestoreFullBackup: (String) -> Unit = {},
    lanSyncState: LanSyncUiState = LanSyncUiState(),
    onOpenLanSync: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var nom by remember(storeInfo) { mutableStateOf(storeInfo.nom) }
    var adresse by remember(storeInfo) { mutableStateOf(storeInfo.adresse) }
    var tel by remember(storeInfo) { mutableStateOf(storeInfo.tel.ifBlank { "0676754124" }) }
    var tel2 by remember(storeInfo) {
        mutableStateOf(
            storeInfo.tel2.trim().takeIf { it.isNotBlank() && it != storeInfo.tel.trim() } ?: "0674369056"
        )
    }
    var whatsappQrPhone by remember(storeInfo) { mutableStateOf(storeInfo.whatsappQrPhone.ifBlank { storeInfo.tel.ifBlank { "0676754124" } }) }
    var depotLocationUrl by remember(storeInfo) { mutableStateOf(storeInfo.depotLocationUrl.ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }) }
    var gerantWaPhone by remember(storeInfo) { mutableStateOf(storeInfo.gerantWaPhone) }
    var deviceSellerName by remember(settings) { mutableStateOf(settings.deviceSellerName) }
    var deviceSellerPhone by remember(settings) { mutableStateOf(settings.deviceSellerPhone) }
    var invoiceRecipients by remember(storeInfo) { mutableStateOf(storeInfo.invoiceWaRecipients) }
    var dispoRecipients by remember(storeInfo) { mutableStateOf(storeInfo.dispoWaRecipients) }
    var newAdminPin by remember { mutableStateOf("") }
    var confirmAdminPin by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<String?>(null) }
    var logoVersion by remember { mutableIntStateOf(0) }
    val logoBitmap by produceState(
        initialValue = InvoicePdfGenerator.getCachedStoreLogoBitmap(),
        key1 = logoVersion
    ) {
        value = withContext(Dispatchers.IO) {
            InvoicePdfGenerator.loadStoreLogoBitmap(context)
        }
    }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingSpreadsheetImport by remember { mutableStateOf<SpreadsheetImportResult?>(null) }
    var spreadsheetFeedback by remember { mutableStateOf<String?>(null) }
    var showClearCatalogConfirm by remember { mutableStateOf(false) }
    var showDocumentStudio by remember { mutableStateOf(false) }
    var documentStudioTab by remember { mutableIntStateOf(0) }
    var isSharingApk by remember { mutableStateOf(false) }
    var shareApkError by remember { mutableStateOf<String?>(null) }

    fun shareCatalogSpreadsheetFile(file: File, mimeType: String, subject: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(sendIntent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
        }.onSuccess {
            spreadsheetFeedback = "Fichier prêt : ${file.name}"
        }.onFailure { err ->
            spreadsheetFeedback = err.localizedMessage ?: "Impossible de partager le fichier Excel."
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && InvoicePdfGenerator.saveStoreLogoFromUri(context, uri)) {
            logoVersion++
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = pendingExportJson
        if (uri != null && json != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
        }
        pendingExportJson = null
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) onImportJson(text)
        }
    }

    val fullBackupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) onRestoreFullBackup(text)
        }
    }

    val excelImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            CatalogSpreadsheetEngine.parseSpreadsheet(stream, uri.lastPathSegment.orEmpty())
                        }
                    }.getOrNull()
                }
                if (parsed == null) {
                    spreadsheetFeedback = "Impossible de lire ce fichier Excel/CSV."
                } else if (parsed.products.isEmpty()) {
                    spreadsheetFeedback = parsed.warnings.firstOrNull() ?: "Aucun article valide trouvé dans ce fichier."
                } else {
                    spreadsheetFeedback = null
                    pendingSpreadsheetImport = parsed
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Slate950).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = Navy950) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                Text("Paramètres CASACERAM", style = MaterialTheme.typography.titleLarge, color = OnDark, fontWeight = FontWeight.Black)
                Text("Code PIN Admin, WhatsApp, Localisation Dépôt GPS et sauvegarde", style = MaterialTheme.typography.bodySmall, color = BannerGold, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Synchronisation PC (Hotspot / Réseau Local)
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Default.WifiTethering,
                            contentDescription = null,
                            tint = if (lanSyncState.isRunning) Emerald400 else Amber400,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            "Synchronisation PC en Direct (Hotspot / Wi-Fi)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (lanSyncState.isRunning) Emerald400 else Amber400,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = if (lanSyncState.isRunning) {
                            val ip = lanSyncState.endpoints.firstOrNull()?.displayAddress ?: "Activez le Hotspot"
                            "Actif • IP : $ip • Code PC : ${lanSyncState.pairingCode}"
                        } else {
                            "Synchronisez automatiquement les quantités de stock entre votre téléphone et votre PC sans Internet externe."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Button(
                        onClick = onOpenLanSync,
                        modifier = Modifier.fillMaxWidth().testTag("settings_open_lan_sync_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lanSyncState.isRunning) Emerald500 else Amber500,
                            contentColor = Navy950
                        )
                    ) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ouvrir Synchro PC (IP & Code)", fontWeight = FontWeight.Black)
                    }
                }
            }

            if (isAdmin) {
                // Code PIN Administrateur (Modifiable à tout moment)
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Amber400, modifier = Modifier.size(20.dp))
                            Text("Code PIN Administrateur (Défaut : 5697)", style = MaterialTheme.typography.titleMedium, color = Amber400, fontWeight = FontWeight.Black)
                        }
                        Text(
                            "Le Vendeur accède sans code PIN. L'Administrateur utilise ce code PIN pour voir les prix d'achat, fournisseurs, caisse et réglages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                        ClearableOutlinedTextField(
                            value = newAdminPin,
                            onValueChange = { raw -> newAdminPin = raw.filter { it.isDigit() }.take(4) },
                            label = { Text("Nouveau PIN (4 chiffres)") },
                            modifier = Modifier.fillMaxWidth().testTag("settings_new_pin_input")
                        )
                        ClearableOutlinedTextField(
                            value = confirmAdminPin,
                            onValueChange = { raw -> confirmAdminPin = raw.filter { it.isDigit() }.take(4) },
                            label = { Text("Confirmer le nouveau PIN") },
                            modifier = Modifier.fillMaxWidth().testTag("settings_confirm_pin_input")
                        )
                        if (pinFeedback != null) {
                            Text(
                                text = pinFeedback ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pinFeedback?.contains("mis à jour", ignoreCase = true) == true) Emerald400 else Rose400,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                when {
                                    newAdminPin.length != 4 -> pinFeedback = "Entrez 4 chiffres pour le nouveau code PIN."
                                    newAdminPin != confirmAdminPin -> pinFeedback = "Les deux codes PIN ne correspondent pas."
                                    else -> {
                                        val ok = onChangeAdminPin(newAdminPin)
                                        if (ok) {
                                            pinFeedback = "Code PIN mis à jour avec succès ($newAdminPin)."
                                            newAdminPin = ""
                                            confirmAdminPin = ""
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_pin_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Changer le Code PIN Admin", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // WhatsApp Factures : Principal (0676754124) + 2ème numéro optionnel Gérant
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("WhatsApp Factures (Photo PNG + PDF)", style = MaterialTheme.typography.titleMedium, color = Emerald400, fontWeight = FontWeight.Black)
                    Text(
                        "Envoi immédiat après vente vers le numéro principal (0676754124) + un deuxième numéro Gérant optionnel si souhaité.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    ClearableOutlinedTextField(
                        value = tel,
                        onValueChange = { tel = it },
                        label = { Text("Mon N° / WhatsApp Principal (0676754124)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_wa_principal_input")
                    )
                    ClearableOutlinedTextField(
                        value = tel2,
                        onValueChange = { tel2 = it },
                        label = { Text("2ème N° Tél Facture (optionnel)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_walid_phone_input")
                    )
                    ClearableOutlinedTextField(
                        value = whatsappQrPhone,
                        onValueChange = { whatsappQrPhone = it },
                        label = { Text("N° WhatsApp Code QR Facture") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_wa_qr_input")
                    )
                    ClearableOutlinedTextField(
                        value = depotLocationUrl,
                        onValueChange = { depotLocationUrl = it },
                        label = { Text("Lien Localisation Dépôt (GPS Google Maps)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_depot_gps_input")
                    )
                    OutlinedButton(
                        onClick = {
                            QrCodeGenerator.openDepotLocationInMaps(
                                context = context,
                                depotUrl = depotLocationUrl.trim().ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_open_depot_gps_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.3.dp, Cyan500)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Tester localisation dépôt", tint = Cyan400, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ouvrir Localisation Dépôt (GPS)", color = Cyan400, fontWeight = FontWeight.Black)
                    }
                    ClearableOutlinedTextField(
                        value = gerantWaPhone,
                        onValueChange = { gerantWaPhone = it },
                        label = { Text("N° WhatsApp Gérant (Optionnel)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_wa_gerant_input")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Envoyer Photo + PDF WhatsApp auto après vente", color = Slate100, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Ouvre WhatsApp automatiquement avec l'image et le PDF vers 0676754124 après validation", color = Slate400, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = autoWhatsappPhoto,
                            onCheckedChange = onSetAutoWhatsappPhoto,
                            modifier = Modifier.testTag("settings_auto_wa_photo_switch")
                        )
                    }
                    Button(
                        onClick = {
                            val cleanMain = tel.trim().ifBlank { "0676754124" }
                            val cleanQr = whatsappQrPhone.trim().ifBlank { cleanMain }
                            val cleanDepotUrl = depotLocationUrl.trim().ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }
                            val cleanGerant = gerantWaPhone.trim()
                            val nextInvoiceList = buildList {
                                add(WaRecipient("Principal / Admin ($cleanMain)", cleanMain))
                                if (cleanGerant.isNotBlank() && cleanGerant != cleanMain) {
                                    add(WaRecipient("Gérant ($cleanGerant)", cleanGerant))
                                }
                            }
                            invoiceRecipients = nextInvoiceList
                            onSaveStoreInfo(
                                storeInfo.copy(
                                    nom = nom.trim().ifBlank { storeInfo.nom },
                                    adresse = adresse.trim().ifBlank { storeInfo.adresse },
                                    tel = cleanMain,
                                    tel2 = tel2.trim(),
                                    email = "",
                                    gerantWaPhone = cleanGerant,
                                    whatsappQrPhone = cleanQr,
                                    depotLocationUrl = cleanDepotUrl,
                                    invoiceWaRecipients = nextInvoiceList,
                                    dispoWaRecipients = dispoRecipients
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_save_wa_invoice_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enregistrer Numéros Factures", fontWeight = FontWeight.Black)
                    }
                }
            }

            // Numéros WhatsApp Dispo Dépôt (Principal 0676754124 + multiples contacts manuels)
            WaRecipientsEditorCard(
                title = "WhatsApp Demande Dispo Dépôt",
                subtitle = "Principal : 0676754124. Ajoutez ici manuellement tous les numéros de dépôt pour envoyer une demande de disponibilité.",
                recipients = dispoRecipients,
                onUpdateRecipients = { dispoRecipients = it },
                onSaveAll = {
                    val safeList = if (dispoRecipients.any { it.phone.contains("0676754124") }) {
                        dispoRecipients
                    } else {
                        listOf(WaRecipient("Principal / Admin (0676754124)", "0676754124")) + dispoRecipients
                    }
                    dispoRecipients = safeList
                    onSaveStoreInfo(
                        storeInfo.copy(
                            invoiceWaRecipients = invoiceRecipients,
                            dispoWaRecipients = safeList,
                            gerantWaPhone = gerantWaPhone.trim(),
                            whatsappQrPhone = whatsappQrPhone.trim().ifBlank { tel.trim().ifBlank { "0676754124" } },
                            depotLocationUrl = depotLocationUrl.trim().ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }
                        )
                    )
                },
                accentColor = Cyan400,
                testTagPrefix = "wa_dispo"
            )

            // Logo Magasin sur Facture (Photo Picker zero-permission)
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                val hasCustomLogo = remember(logoVersion) { InvoicePdfGenerator.hasCustomStoreLogo(context) }
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Logo sur Facture & Bon de Livraison", style = MaterialTheme.typography.titleMedium, color = Purple400, fontWeight = FontWeight.Black)
                    val currentLogo = logoBitmap
                    if (currentLogo != null) {
                        val logoImageBitmap = remember(currentLogo) { currentLogo.asImageBitmap() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = logoImageBitmap,
                                contentDescription = "Logo magasin CASACERAM",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Slate850)
                                    .padding(4.dp)
                            )
                            Text(
                                text = if (hasCustomLogo) {
                                    "Logo personnalisé actif — imprimé sur vos factures."
                                } else {
                                    "Logo CASACERAM officiel actif — imprimé automatiquement sur vos factures."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Emerald400,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                logoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("settings_pick_logo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Purple500, contentColor = OnDark)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasCustomLogo) "Changer Logo" else "Logo Perso", fontWeight = FontWeight.Black)
                        }
                        if (hasCustomLogo) {
                            OutlinedButton(
                                onClick = {
                                    InvoicePdfGenerator.deleteStoreLogo(context)
                                    logoVersion++
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, Rose500)
                            ) {
                                Text("Revenir CASACERAM", color = Rose400, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

            // Éditeur Visuel Facture / Bon de Livraison & Ticket de Caisse
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                val invCfg = settings.invoiceTemplate.normalized()
                val tktCfg = settings.ticketTemplate.normalized()
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = BannerGold, modifier = Modifier.size(22.dp))
                        Text(
                            "Éditeur Visuel Facture & Ticket de Caisse",
                            style = MaterialTheme.typography.titleMedium,
                            color = BannerGold,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        "Personnalisez le format (A4/A5), l'orientation, la police, la position et la rotation du logo ou du numéro, le filigrane, les notes et le style élégant du ticket de caisse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Facture active : ${invCfg.paperFormat} ${if (invCfg.orientation == "landscape") "Paysage" else "Portrait"} • Police ${invCfg.fontFamily.uppercase()} • Logo ${invCfg.logoRotation}°",
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber300,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ticket actif : ${tktCfg.paperWidthMm}mm • Style ${tktCfg.stylePreset.replaceFirstChar { it.uppercase() }} • Police ${tktCfg.fontFamily.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Cyan300,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                documentStudioTab = 0
                                showDocumentStudio = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_open_invoice_studio_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Modèle Facture", fontWeight = FontWeight.Black)
                        }
                        Button(
                            onClick = {
                                documentStudioTab = 1
                                showDocumentStudio = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_open_ticket_studio_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Style Ticket", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            if (showDocumentStudio) {
                DocumentStudioDialog(
                    initialInvoiceTemplate = settings.invoiceTemplate,
                    initialTicketTemplate = settings.ticketTemplate,
                    storeInfo = storeInfo,
                    initialTab = documentStudioTab,
                    onSave = { nextInv, nextTkt ->
                        onSaveSettings(
                            settings.copy(
                                printFormat = nextInv.paperFormat,
                                invoiceTemplate = nextInv.normalized(),
                                ticketTemplate = nextTkt.normalized()
                            )
                        )
                        showDocumentStudio = false
                    },
                    onDismiss = { showDocumentStudio = false }
                )
            }

            // Vendeur configuré sur ce téléphone
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vendeur de cet Appareil (Factures)", style = MaterialTheme.typography.titleMedium, color = Indigo400, fontWeight = FontWeight.Black)
                    Text(
                        "Ce nom et numéro s'impriment automatiquement comme contact vendeur sur chaque facture créée depuis ce téléphone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    ClearableOutlinedTextField(
                        value = deviceSellerName,
                        onValueChange = { deviceSellerName = it },
                        label = { Text("Nom du Vendeur sur ce téléphone") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_seller_name_input")
                    )
                    ClearableOutlinedTextField(
                        value = deviceSellerPhone,
                        onValueChange = { deviceSellerPhone = it },
                        label = { Text("Tél Vendeur (sur facture)") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_seller_phone_input")
                    )
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    deviceSellerName = deviceSellerName.trim(),
                                    deviceSellerPhone = deviceSellerPhone.trim()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_seller_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enregistrer Vendeur Appareil", fontWeight = FontWeight.Black)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.5.dp, Slate800)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Site Actif & Magasin", style = MaterialTheme.typography.titleMedium, color = Amber400, fontWeight = FontWeight.Black)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PosSeeds.SITES.forEach { s ->
                            FilterChip(
                                selected = settings.activeStore == s,
                                onClick = { onSaveSettings(settings.copy(activeStore = s)) },
                                label = { Text(s.replace("Magasin ", "Mag "), fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan500, selectedLabelColor = OnGold)
                            )
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.5.dp, Slate800)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Identité Magasin (Factures)", style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                    ClearableOutlinedTextField(value = nom, onValueChange = { nom = it }, label = { Text("Nom commercial") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = adresse, onValueChange = { adresse = it }, label = { Text("Adresse") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveStoreInfo(
                                storeInfo.copy(
                                    nom = nom.trim(),
                                    adresse = adresse.trim(),
                                    tel = tel.trim().ifBlank { "0676754124" },
                                    tel2 = tel2.trim(),
                                    email = "",
                                    gerantWaPhone = gerantWaPhone.trim(),
                                    whatsappQrPhone = whatsappQrPhone.trim().ifBlank { tel.trim().ifBlank { "0676754124" } },
                                    depotLocationUrl = depotLocationUrl.trim().ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sauvegarder Identité Magasin", fontWeight = FontWeight.Black)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.5.dp, Amber500.copy(alpha = 0.55f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Catalogue Excel (.xlsx / .csv)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Amber400,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Amber950,
                            border = BorderStroke(1.dp, Amber500.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "$productsCount articles",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber300,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "Téléchargez le modèle Excel (.xlsx), remplissez vos articles rapidement, partagez-le vers un autre téléphone, puis importez le nouveau fichier sans toucher aux factures.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val saved = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        val file = CatalogSpreadsheetEngine.exportBlankTemplateXlsx(File(dir, "CASACERAM_MODELE_VIERGE.xlsx"))
                                        val dl = com.example.util.DailyClosingReportEngine.saveFileToPublicDownloads(
                                            context,
                                            file,
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        )
                                        file to dl.isSuccess
                                    }
                                    spreadsheetFeedback = if (saved.second) {
                                        "Enregistré dans Téléchargements/CASACERAM (${saved.first.name})"
                                    } else {
                                        "Prêt à partager : ${saved.first.name}"
                                    }
                                    shareCatalogSpreadsheetFile(
                                        saved.first,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "Modèle Excel CASACERAM (.xlsx)"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("settings_export_template_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Modèle (.xlsx)", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        CatalogSpreadsheetEngine.exportBlankTemplateCsv(File(dir, "CASACERAM_MODELE_VIERGE.csv"))
                                    }
                                    shareCatalogSpreadsheetFile(file, "text/csv", "Modèle CSV CASACERAM (.csv)")
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("settings_export_template_csv_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Cyan500),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Modèle (.csv)", color = Cyan400, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "catalog_exports").apply { mkdirs() }
                                        val f = CatalogSpreadsheetEngine.exportProductsXlsx(File(dir, "CASACERAM_CATALOGUE_ACTIF.xlsx"), activeProducts)
                                        com.example.util.DailyClosingReportEngine.saveFileToPublicDownloads(
                                            context,
                                            f,
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        )
                                        f
                                    }
                                    shareCatalogSpreadsheetFile(
                                        file,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "Catalogue Actif CASACERAM (.xlsx)"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_export_active_xlsx_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Exporter Catalogue Actif (.xlsx)", fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = {
                            excelImportLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "*/*"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_import_excel_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importer Excel / CSV (.xlsx / .csv)", fontWeight = FontWeight.Black)
                    }
                    if (spreadsheetFeedback != null) {
                        Text(
                            text = spreadsheetFeedback ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = Amber300,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isAdmin) {
                        HorizontalDivider(color = Slate800)
                        OutlinedButton(
                            onClick = { showClearCatalogConfirm = true },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_clear_catalog_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.3.dp, Rose500),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Vider le Catalogue Actif (Recommencer à zéro)", color = Rose400, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.5.dp, Emerald500.copy(alpha = 0.55f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sauvegarde & Restauration Complète (1-Tap)", style = MaterialTheme.typography.titleMedium, color = Emerald400, fontWeight = FontWeight.Black)
                    Text(
                        "Sauvegardez tout (catalogue, factures, devis, crédits clients, fournisseurs, caisse et réglages) vers WhatsApp ou Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Button(
                        onClick = onExportFullBackup,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_export_backup_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Partager Sauvegarde Complète (.json)", fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = { fullBackupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restore_backup_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Cyan500)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = Cyan400, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restaurer depuis Sauvegarde (.json)", color = Cyan400, fontWeight = FontWeight.Black)
                    }
                    HorizontalDivider(color = Slate800)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onExportJson { json ->
                                    pendingExportJson = json
                                    exportLauncher.launch("CASACERAM_BACKUP.json")
                                }
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Slate850, contentColor = Slate100)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fichier Local", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, Slate700)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = Slate100, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Importer", color = Slate100, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Slate900, border = BorderStroke(1.5.dp, Slate800)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Partager l'application (.apk)", style = MaterialTheme.typography.titleMedium, color = Purple400, fontWeight = FontWeight.Black)
                    Text(
                        "Envoyez directement le fichier d'installation CASACERAM_POS.apk vers un autre téléphone via WhatsApp, Telegram ou Bluetooth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    if (shareApkError != null) {
                        Text(
                            text = shareApkError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose400
                        )
                    }
                    Button(
                        onClick = {
                            if (isSharingApk) return@Button
                            isSharingApk = true
                            shareApkError = null
                            coroutineScope.launch {
                                val result = runCatching {
                                    val apkFile = withContext(Dispatchers.IO) {
                                        val splits = context.applicationInfo.splitSourceDirs
                                        if (!splits.isNullOrEmpty()) {
                                            error("Installation App Bundle détectée (APK scindé). Exportez un APK universel depuis les paramètres du projet pour installer sur un autre téléphone.")
                                        }
                                        val sourcePath = context.applicationInfo.sourceDir
                                            ?: error("Fichier APK introuvable sur cet appareil.")
                                        val sourceApk = File(sourcePath)
                                        if (!sourceApk.exists() || !sourceApk.canRead()) {
                                            error("Impossible de lire le fichier APK installé.")
                                        }
                                        val shareDir = File(context.cacheDir, "shared_apks").apply { mkdirs() }
                                        val targetApk = File(shareDir, "CASACERAM_POS.apk")
                                        sourceApk.copyTo(targetApk, overwrite = true)
                                        targetApk
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        apkFile
                                    )
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/vnd.android.package-archive"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "CASACERAM POS (.apk)")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Installez CASACERAM POS sur votre téléphone Android en ouvrant le fichier CASACERAM_POS.apk joint."
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    val chooserIntent = Intent.createChooser(sendIntent, "Partager CASACERAM POS (.apk)").apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(chooserIntent)
                                }
                                result.onFailure { err ->
                                    shareApkError = err.localizedMessage ?: "Impossible de partager l'APK."
                                }
                                isSharingApk = false
                            }
                        },
                        enabled = !isSharingApk,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_apk_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple500, contentColor = OnDark)
                    ) {
                        if (isSharingApk) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = OnDark
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Préparation de CASACERAM_POS.apk...", fontWeight = FontWeight.Black)
                        } else {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Partager CASACERAM_POS.apk", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    pendingSpreadsheetImport?.let { res ->
        BackHandler { pendingSpreadsheetImport = null }
        Dialog(onDismissRequest = { pendingSpreadsheetImport = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(16.dp).testTag("excel_import_confirm_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Emerald500)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${res.products.size} article(s) détecté(s) (${res.format})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Emerald400,
                        fontWeight = FontWeight.Black
                    )
                    res.products.take(3).forEach { prod ->
                        Text(
                            text = "• ${formatProductDesignation(prod)} (${formatDa(prod.prix)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate100
                        )
                    }
                    Button(
                        onClick = {
                            onImportSpreadsheetCatalog(res.products, false)
                            pendingSpreadsheetImport = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("excel_import_merge_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                    ) {
                        Text("Ajouter au catalogue existant", fontWeight = FontWeight.Black)
                    }
                    Button(
                        onClick = {
                            onImportSpreadsheetCatalog(res.products, true)
                            pendingSpreadsheetImport = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("excel_import_replace_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Text("Remplacer tout le catalogue actif", fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = { pendingSpreadsheetImport = null },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Slate700)
                    ) {
                        Text("Annuler", color = Slate400, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showClearCatalogConfirm) {
        BackHandler { showClearCatalogConfirm = false }
        Dialog(onDismissRequest = { showClearCatalogConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Rose500)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Vider le catalogue actif ?", style = MaterialTheme.typography.titleMedium, color = Rose300, fontWeight = FontWeight.Black)
                    Text("Tous les articles du catalogue seront supprimés. Vos factures, clients, caisse et paramètres sont conservés.", style = MaterialTheme.typography.bodySmall, color = Slate100)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showClearCatalogConfirm = false },
                            modifier = Modifier.weight(1f).height(46.dp),
                            border = BorderStroke(1.dp, Slate700)
                        ) { Text("Annuler", color = Slate400, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                showClearCatalogConfirm = false
                                onClearActiveCatalog()
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("confirm_clear_catalog_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                        ) { Text("Vider", fontWeight = FontWeight.Black) }
                    }
                }
            }
        }
    }

}

@Composable
private fun WaRecipientsEditorCard(
    title: String,
    subtitle: String,
    recipients: List<WaRecipient>,
    onUpdateRecipients: (List<WaRecipient>) -> Unit,
    onSaveAll: () -> Unit,
    accentColor: androidx.compose.ui.graphics.Color,
    testTagPrefix: String
) {
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accentColor, fontWeight = FontWeight.Black)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Slate400)

            recipients.forEachIndexed { idx, rec ->
                Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ClearableOutlinedTextField(
                                value = rec.name,
                                onValueChange = { updatedName ->
                                    val mutable = recipients.toMutableList()
                                    mutable[idx] = rec.copy(name = updatedName)
                                    onUpdateRecipients(mutable)
                                },
                                label = { Text("Nom / Rôle") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            ClearableOutlinedTextField(
                                value = rec.phone,
                                onValueChange = { updatedPhone ->
                                    val mutable = recipients.toMutableList()
                                    mutable[idx] = rec.copy(phone = updatedPhone)
                                    onUpdateRecipients(mutable)
                                },
                                label = { Text("Numéro WhatsApp") },
                                modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_phone_$idx")
                            )
                        }
                        if (recipients.size > 1) {
                            IconButton(
                                onClick = {
                                    val mutable = recipients.toMutableList()
                                    mutable.removeAt(idx)
                                    onUpdateRecipients(mutable)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Supprimer contact", tint = Rose500)
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ClearableOutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Ajouter Nom") },
                    modifier = Modifier.weight(1f)
                )
                ClearableOutlinedTextField(
                    value = newPhone,
                    onValueChange = { newPhone = it },
                    label = { Text("Tél") },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onUpdateRecipients(recipients + WaRecipient(newName.trim(), newPhone.trim()))
                            newName = ""
                            newPhone = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (accentColor == Cyan400 || accentColor == Cyan500 || accentColor == Amber400 || accentColor == Amber500) OnGold else OnDark
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter")
                }
            }

            Button(
                onClick = onSaveAll,
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("${testTagPrefix}_save_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enregistrer Contacts WhatsApp", fontWeight = FontWeight.Black)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<DepotNotification>,
    storeInfo: StoreInfo,
    onOpenInvoice: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var categoryFilter by remember { mutableStateOf("Toutes") }

    val filtered = remember(notifications, categoryFilter) {
        notifications.filter { n ->
            val ref = n.reference.uppercase()
            when (categoryFilter) {
                "Ventes" -> ref.contains("[VENTE]")
                "Modifs" -> ref.contains("[MODIF]") || ref.contains("[SUPPR]")
                "Stock/Alertes" -> ref.contains("[STOCK]") || ref.contains("[ALERTE]")
                "Dispo Dépôt" -> ref.contains("[DISPO]")
                else -> true
            }
        }
    }

    val waManagementDigits = PosSeeds.WHATSAPP_MANAGEMENT
    val waDepotDigits = PosSeeds.WHATSAPP_MANAGEMENT

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Slate950,
        contentColor = Slate100
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("notifications_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate900,
                border = BorderStroke(1.dp, Slate800)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = Amber500, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Alertes Direction & Dépôt (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                            Text("Ventes • Modifs Factures • Stock • Dispo", style = MaterialTheme.typography.labelSmall, color = Cyan400, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.height(44.dp).testTag("notifications_close_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("FERMER", fontWeight = FontWeight.Black)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Toutes", "Ventes", "Modifs", "Stock/Alertes", "Dispo Dépôt").forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Cyan500,
                            selectedLabelColor = OnGold,
                            containerColor = Slate900,
                            labelColor = Slate100
                        )
                    )
                }
            }

            HorizontalDivider(color = Slate800)

            if (filtered.isEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = Slate900, border = BorderStroke(1.dp, Slate800)) {
                    Text(
                        text = "Aucune alerte dans cette catégorie.",
                        color = Slate400,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(18.dp)
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { n ->
                        val upperRef = n.reference.uppercase()
                        val badgeColor = when {
                            upperRef.contains("[MODIF]") || upperRef.contains("[ALERTE]") -> Amber500
                            upperRef.contains("[SUPPR]") -> Rose500
                            upperRef.contains("[STOCK]") || upperRef.contains("[DISPO]") -> Cyan500
                            else -> Emerald500
                        }
                        val badgeLabel = when {
                            upperRef.contains("[MODIF]") -> "MODIF"
                            upperRef.contains("[SUPPR]") -> "SUPPR"
                            upperRef.contains("[ALERTE]") -> "ALERTE STOCK"
                            upperRef.contains("[STOCK]") -> "STOCK"
                            upperRef.contains("[DISPO]") -> "DISPO DÉPÔT"
                            else -> "VENTE"
                        }
                        val hasOpenableInvoice = n.invoiceId.isNotBlank() &&
                            !upperRef.contains("[DISPO]") &&
                            !upperRef.contains("[STOCK]") &&
                            !upperRef.contains("[ALERTE]") &&
                            !upperRef.contains("[SUPPR]")

                        Surface(shape = RoundedCornerShape(14.dp), color = Slate900, border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.6f))) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = badgeColor) {
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (badgeColor == Amber500 || badgeColor == Cyan500) OnGold else OnDark,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${n.cartonsTotal} ctn • ${formatM2(n.m2Total)} m² • ${n.date.take(16).replace('T', ' ')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("#${n.reference} • ${n.client}", style = MaterialTheme.typography.titleSmall, color = Slate100, fontWeight = FontWeight.Black)
                                Text(n.articlesSummary, style = MaterialTheme.typography.bodySmall, color = Slate400)
                                if (hasOpenableInvoice) {
                                    OutlinedButton(
                                        onClick = { onOpenInvoice(n.invoiceId) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .testTag("notif_open_invoice_${n.invoiceId}"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.5.dp, Cyan500)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = Cyan400, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ouvrir la Facture & Photo", color = Cyan400, fontWeight = FontWeight.Black)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            val msg = "🔔 *ALERTE DIRECTION #${n.reference}*\nClient/Auteur: ${n.client}\n${n.articlesSummary}"
                                            openWhatsApp(context, waManagementDigits, msg)
                                        },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("WA Direction", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                                    }
                                    Button(
                                        onClick = {
                                            val msg = "📦 *DÉPÔT #${n.reference}*\nClient: ${n.client}\n${n.articlesSummary}"
                                            openWhatsApp(context, waDepotDigits, msg)
                                        },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                                        contentPadding = PaddingValues(horizontal = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Warehouse, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("WA Dépôt", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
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
