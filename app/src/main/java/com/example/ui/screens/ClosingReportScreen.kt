// Casaceram POS
package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.toDzWhatsAppDigits
import com.example.ui.components.DailyReportPdfGenerator
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerCyan
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple500
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.Yellow300
import com.example.ui.theme.Yellow500
import com.example.ui.theme.Yellow950
import com.example.util.ClosingMergeResult
import com.example.util.DailyClosingReportEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ClosingReportScreen(
    invoices: List<Invoice>,
    products: List<TileProduct>,
    storeInfo: StoreInfo,
    settings: AppSettings,
    isAdmin: Boolean,
    currentUserName: String,
    currentUserPhone: String,
    importedCategoryMap: Map<String, String> = emptyMap(),
    onImportClosingJsonList: (List<String>, (ClosingMergeResult, List<String>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenDashboard: () -> Unit = {},
    lastBackupTimestampMs: Long = 0L,
    isBackupOverdue: Boolean = false,
    onBuildFullBackupFile: (suspend (android.content.Context) -> File)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val today = remember { DailyClosingReportEngine.todayDateStr() }
    var periodMode by remember { mutableStateOf("Aujourd'hui") } // "Aujourd'hui" | "Tout"
    var sellerFilter by remember { mutableStateOf("Tous") }
    var lastMergeInfo by remember { mutableStateOf<String?>(null) }

    val availableSellers = remember(invoices) {
        listOf("Tous") + invoices.map { it.vendeur.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val scopedInvoices = remember(invoices, periodMode, sellerFilter, isAdmin, currentUserName, today) {
        invoices.filter { inv ->
            val matchDate = periodMode != "Aujourd'hui" || inv.date.startsWith(today)
            val matchSeller = when {
                !isAdmin -> true // Seller closing exports their device's day invoices
                sellerFilter == "Tous" -> true
                else -> inv.vendeur.trim().equals(sellerFilter, ignoreCase = true)
            }
            matchDate && matchSeller
        }
    }

    val summary = remember(scopedInvoices, products, importedCategoryMap) {
        DailyClosingReportEngine.computeSalesBreakdown(
            invoices = scopedInvoices,
            products = products,
            extraCategoryMap = importedCategoryMap
        )
    }

    val activeDateLabel = if (periodMode == "Aujourd'hui") today else "Complet"
    val targetWaPhone = remember(storeInfo) {
        val raw = storeInfo.invoiceWaRecipients.firstOrNull()?.phone?.takeIf { it.isNotBlank() }
            ?: storeInfo.tel.takeIf { it.isNotBlank() }
            ?: "0676754124"
        toDzWhatsAppDigits(raw) ?: PosSeeds.WHATSAPP_MANAGEMENT
    }

    // Admin multi-file .json importer
    val jsonPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val rawContents = uris.mapNotNull { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
        }
        if (rawContents.isEmpty()) {
            onShowMessage("Impossible de lire les fichiers sélectionnés")
            return@rememberLauncherForActivityResult
        }
        onImportClosingJsonList(rawContents) { mergeRes, dates ->
            val targetPeriod = dates.firstOrNull()
            lastMergeInfo = "Importé : +${mergeRes.newInvoicesOnly.size} facture(s) • ${mergeRes.duplicateSkippedCount} doublon(s) ignoré(s) (${targetPeriod ?: today})"
        }
    }

    // Lazy on-demand Photo PNG + A4 PDF cache (only generated when user requests preview/print/share so opening Clôture is instant!)
    var previewPhotoFile by remember(activeDateLabel, sellerFilter) { mutableStateOf<File?>(null) }
    var previewPdfFile by remember(activeDateLabel, sellerFilter) { mutableStateOf<File?>(null) }
    var showPhotoPreview by remember(activeDateLabel, sellerFilter) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate950)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Banner
        Surface(color = Navy950, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) "Clôture Admin & Rapports Offline" else "Clôture Fin de Journée (Vendeur)",
                            style = MaterialTheme.typography.titleLarge,
                            color = OnDark,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "100% Hors-Ligne • Fichier .json → WhatsApp → Photo & PDF A4",
                            style = MaterialTheme.typography.labelSmall,
                            color = BannerCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isAdmin) {
                        OutlinedButton(
                            onClick = onOpenDashboard,
                            border = BorderStroke(1.2.dp, Amber500),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(38.dp).testTag("cloture_open_stats_btn")
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = Amber300, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stats", color = Amber300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Period + Seller filter chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Aujourd'hui", "Tout").forEach { p ->
                        FilterChip(
                            selected = periodMode == p,
                            onClick = { periodMode = p },
                            label = { Text(if (p == "Aujourd'hui") "Aujourd'hui ($today)" else "Toutes les factures", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Amber500,
                                selectedLabelColor = OnGold,
                                containerColor = Navy900,
                                labelColor = OnDark
                            )
                        )
                    }
                }
                if (isAdmin && availableSellers.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableSellers.forEach { s ->
                            FilterChip(
                                selected = sellerFilter == s,
                                onClick = { sellerFilter = s },
                                label = { Text(s, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Cyan500,
                                    selectedLabelColor = OnGold,
                                    containerColor = Navy900,
                                    labelColor = OnDark
                                )
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Amber500, thickness = 2.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1140.dp)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Core Drawer & CA KPI Cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Emerald950,
                    border = BorderStroke(1.3.dp, Emerald500.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("ENCAISSÉ TIROIR", style = MaterialTheme.typography.labelSmall, color = Emerald300, fontWeight = FontWeight.Black)
                        Text(formatDa(summary.totalEncaisseTiroir), style = PosNumericTextStyle.copy(fontSize = 18.sp), color = Slate100, maxLines = 1)
                        Text("${summary.invoiceCount} vente(s) • Reste ${formatDa(summary.totalResteCredit)}", style = MaterialTheme.typography.labelSmall, color = Emerald400)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Amber950,
                    border = BorderStroke(1.3.dp, Amber500.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("CHIFFRE D'AFFAIRES", style = MaterialTheme.typography.labelSmall, color = Amber300, fontWeight = FontWeight.Black)
                        Text(formatDa(summary.totalCa), style = PosNumericTextStyle.copy(fontSize = 18.sp), color = Slate100, maxLines = 1)
                        Text("${formatM2(summary.totalM2)} m² • ${summary.totalCartons} ctn • ${summary.totalPieces} pcs", style = MaterialTheme.typography.labelSmall, color = Amber300)
                    }
                }
            }

            // Minimalist End-of-Day Partner Store Compte Rendu PDFs (Ihab & Zohir)
            val targetDateFilter = if (periodMode == "Aujourd'hui") today else ""
            val partnerSummaries = remember(invoices, targetDateFilter) {
                listOf("Ihab", "Zohir").map { pName ->
                    val key = pName.lowercase()
                    val matched = invoices.filter { inv ->
                        inv.isRealSale &&
                            (targetDateFilter.isBlank() || inv.date.startsWith(targetDateFilter)) &&
                            (inv.client.nom.lowercase().contains(key) || inv.destination.lowercase().contains(key))
                    }
                    Triple(
                        pName,
                        matched.size,
                        matched.sumOf { it.totalNet } to matched.sumOf { it.montantPaye }
                    )
                }
            }
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                modifier = Modifier.fillMaxWidth().testTag("cloture_partner_pdf_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Compte Rendu Journalier PDF — Ihab & Zohir",
                        style = MaterialTheme.typography.titleSmall,
                        color = Cyan300,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "PDF minimaliste imprimable & sauvegardé par magasin : chaque bon (N° 1, 2...), articles vendus, montant reçu et chiffre d'affaires du jour.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        partnerSummaries.forEach { (pName, count, totals) ->
                            val (ca, recu) = totals
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate950,
                                border = BorderStroke(1.2.dp, Cyan500.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Magasin $pName ($count bon${if (count > 1) "s" else ""})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Amber300,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "CA : ${formatDa(ca)}",
                                        style = PosNumericTextStyle.copy(fontSize = 14.sp),
                                        color = Slate100
                                    )
                                    Text(
                                        text = "Reçu : ${formatDa(recu)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Emerald400,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val pdf = withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            DailyReportPdfGenerator.generatePartnerStoreDailyPdf(
                                                                context = context,
                                                                partnerName = pName,
                                                                dateStr = targetDateFilter,
                                                                storeInfo = storeInfo,
                                                                allInvoices = invoices
                                                            )
                                                        }.getOrNull()
                                                    }
                                                    if (pdf != null) {
                                                        DailyReportPdfGenerator.printClosingPdf(context, pdf, "Compte Rendu $pName $activeDateLabel")
                                                        onShowMessage("PDF $pName enregistré dans Téléchargements/CASACERAM & prêt à imprimer")
                                                    } else {
                                                        onShowMessage("Erreur génération PDF $pName")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(38.dp).testTag("cloture_pdf_print_${pName.lowercase()}"),
                                            shape = RoundedCornerShape(9.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = "Imprimer PDF $pName", modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("PDF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    val pdf = withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            DailyReportPdfGenerator.generatePartnerStoreDailyPdf(
                                                                context = context,
                                                                partnerName = pName,
                                                                dateStr = targetDateFilter,
                                                                storeInfo = storeInfo,
                                                                allInvoices = invoices
                                                            )
                                                        }.getOrNull()
                                                    }
                                                    if (pdf != null) {
                                                        DailyReportPdfGenerator.shareClosingFilesViaWhatsApp(
                                                            context = context,
                                                            files = listOf(pdf),
                                                            mimeTypes = arrayOf("application/pdf"),
                                                            phone213 = targetWaPhone,
                                                            message = "📄 Compte Rendu $pName ($activeDateLabel) — $count bon(s) — CA : ${formatDa(ca)} — Reçu : ${formatDa(recu)}"
                                                        )
                                                        onShowMessage("PDF $pName sauvegardé & prêt au partage")
                                                    } else {
                                                        onShowMessage("Erreur génération PDF $pName")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.height(38.dp).testTag("cloture_pdf_share_${pName.lowercase()}"),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(1.1.dp, Emerald500),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Partager PDF $pName", tint = Emerald400, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val pdf = withContext(Dispatchers.IO) {
                                    com.example.util.DailyArchivePdfManager.generateAllInvoicesForDayPdf(
                                        context = context,
                                        day = today,
                                        invoices = invoices,
                                        storeInfo = storeInfo
                                    )
                                }
                                if (pdf != null) {
                                    com.example.util.DailyArchivePdfManager.openOrSharePdf(context, pdf)
                                    onShowMessage("Copie PDF des factures du $today enregistrée dans Téléchargements/CASACERAM")
                                } else {
                                    onShowMessage("Erreur génération PDF des factures du jour")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("cloture_all_day_invoices_pdf_btn"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, Amber500)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Amber300, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Télécharger Toutes les Factures du Jour (PDF)", color = Amber300, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Anti-Fraud Audit Card (Return Deductions & Sequential Invoice Gaps)
            val hasAntiFraudAlerts = summary.returnDeductionAudits.isNotEmpty() || summary.sequenceGaps.isNotEmpty()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloture_antifraud_card"),
                shape = RoundedCornerShape(14.dp),
                color = if (hasAntiFraudAlerts) Rose950 else Emerald950.copy(alpha = 0.7f),
                border = BorderStroke(
                    width = if (hasAntiFraudAlerts) 1.8.dp else 1.dp,
                    color = if (hasAntiFraudAlerts) Rose500 else Emerald500.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAntiFraudAlerts) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (hasAntiFraudAlerts) Rose400 else Emerald400,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasAntiFraudAlerts) {
                                "CONTRÔLE ANTI-FRAUDE — ${summary.returnDeductionAudits.size} retour(s) • ${summary.sequenceGaps.size} trou(s) de séquence"
                            } else {
                                "Contrôle Anti-Fraude OK — Aucun écart de séquence ni retour suspect"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasAntiFraudAlerts) Rose300 else Emerald300,
                            fontWeight = FontWeight.Black
                        )
                    }

                    if (summary.returnDeductionAudits.isNotEmpty()) {
                        Text(
                            text = "Déductions Retour (Total : -${formatDa(summary.totalReturnDeductions)}) :",
                            style = MaterialTheme.typography.labelMedium,
                            color = Rose400,
                            fontWeight = FontWeight.Black
                        )
                        summary.returnDeductionAudits.forEach { ret ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate950.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Rose500.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${ret.reference} • ${ret.vendeur}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OnDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "-${formatDa(ret.amount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Rose400,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    Text(
                                        text = "Motif : ${ret.reason.ifBlank { "NON PRÉCISÉ" }} • Client : ${ret.clientNom}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Rose300
                                    )
                                }
                            }
                        }
                    }

                    if (summary.sequenceGaps.isNotEmpty()) {
                        Text(
                            text = "Numéros de factures manquants (trous détectés) :",
                            style = MaterialTheme.typography.labelMedium,
                            color = Rose400,
                            fontWeight = FontWeight.Black
                        )
                        summary.sequenceGaps.forEach { gap ->
                            val missingStr = gap.missingNumbers.joinToString(", ") { "#${it.toString().padStart(3, '0')}" }
                            Text(
                                text = "• ${gap.prefix}-... : manque $missingStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = Rose300,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Backup Safety Net Status Card
            val lastBackupFormatted = remember(lastBackupTimestampMs) {
                if (lastBackupTimestampMs <= 0L) "Aucune sauvegarde complète effectuée"
                else java.text.SimpleDateFormat("dd/MM/yyyy à HH:mm", java.util.Locale.FRANCE).format(java.util.Date(lastBackupTimestampMs))
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloture_backup_status_card"),
                shape = RoundedCornerShape(12.dp),
                color = if (isBackupOverdue) Amber950 else Navy900,
                border = BorderStroke(1.2.dp, if (isBackupOverdue) Amber500 else Cyan500.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBackupOverdue) Icons.Default.Warning else Icons.Default.Security,
                        contentDescription = null,
                        tint = if (isBackupOverdue) Amber300 else Cyan300,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBackupOverdue) "Sauvegarde complète en retard (> 3 jours)" else "Filet de sécurité Sauvegarde Auto",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isBackupOverdue) Amber300 else Cyan300,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Dernière sauvegarde : $lastBackupFormatted • Incluse automatiquement à chaque clôture.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                    }
                }
            }

            // Vendeur Section: Generate .json file and send to Admin via WhatsApp
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                modifier = Modifier.testTag("cloture_seller_export_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAdmin) "Exporter une Clôture Complète" else "Envoyer Ma Clôture du Jour",
                        style = MaterialTheme.typography.titleMedium,
                        color = Amber300,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Génère instantanément la photo récapitulative, le rapport PDF A4 officiel et le fichier de données, puis les transmet directement à l'administrateur sur WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    val exportFileName = remember(currentUserName, activeDateLabel) {
                        val safeSeller = currentUserName.ifBlank { "Vendeur" }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        "Cloture_${safeSeller}_$activeDateLabel.json"
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                runCatching {
                                    val reportTitle = if (sellerFilter == "Tous") "Clôture ${currentUserName.ifBlank { "Vendeur" }} — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                    val (photoPng, reportPdf, jsonFile, fullBackupFile) = withContext(Dispatchers.IO) {
                                        val p = runCatching { DailyReportPdfGenerator.generateClosingPhotoPng(context, reportTitle, activeDateLabel, storeInfo, summary) }.getOrNull()
                                        val d = runCatching { DailyReportPdfGenerator.generateClosingPdf(context, reportTitle, activeDateLabel, storeInfo, summary) }.getOrNull()
                                        val jsonStr = DailyClosingReportEngine.serializeClosingReport(
                                            date = if (periodMode == "Aujourd'hui") today else "",
                                            sellerName = currentUserName,
                                            sellerPhone = currentUserPhone,
                                            site = settings.activeStore,
                                            invoices = scopedInvoices,
                                            products = products,
                                            extraCategoryMap = importedCategoryMap
                                        )
                                        val jf = runCatching { DailyClosingReportEngine.saveClosingJsonFile(context, exportFileName, jsonStr) }.getOrNull()
                                        val bf = runCatching { onBuildFullBackupFile?.invoke(context) }.getOrNull()
                                        listOf(p, d, jf, bf)
                                    }
                                    val filesToSend = listOfNotNull(photoPng, reportPdf, jsonFile, fullBackupFile)
                                    val mimeTypes = buildList {
                                        if (photoPng != null) add("image/png")
                                        if (reportPdf != null) add("application/pdf")
                                        if (jsonFile != null) add("application/json")
                                        if (fullBackupFile != null) add("application/json")
                                    }.toTypedArray()
                                    val fraudAlertLine = buildString {
                                        if (summary.returnDeductionAudits.isNotEmpty()) {
                                            append("\n⚠️ Retours déduits : ${summary.returnDeductionAudits.size} (-${formatDa(summary.totalReturnDeductions)})")
                                        }
                                        if (summary.sequenceGaps.isNotEmpty()) {
                                            append("\n⚠️ Trous séquence détectés : ${summary.sequenceGaps.sumOf { it.missingNumbers.size }}")
                                        }
                                    }
                                    val caption = "📊 *CLÔTURE CASACERAM — $currentUserName*\n" +
                                        "📅 Date : $activeDateLabel\n" +
                                        "🧾 Ventes : ${summary.invoiceCount} tickets\n" +
                                        "💵 Encaissé Tiroir : *${formatDa(summary.totalEncaisseTiroir)}*\n" +
                                        "📈 Chiffre d'Affaires : *${formatDa(summary.totalCa)}*\n" +
                                        "🧱 Carrelage : ${formatM2(summary.totalM2)} m² (${summary.totalCartons} ctn + ${summary.totalPieces} pcs)" +
                                        fraudAlertLine + "\n" +
                                        "📎 Photo récapitulative + PDF A4 + Clôture + Sauvegarde Complète joints."
                                    val sent = DailyReportPdfGenerator.shareClosingFilesViaWhatsApp(
                                        context = context,
                                        files = filesToSend,
                                        mimeTypes = mimeTypes,
                                        phone213 = targetWaPhone,
                                        message = caption
                                    )
                                    onShowMessage(if (sent) "Clôture + Sauvegarde Complète prêtes sur WhatsApp" else "Impossible d'ouvrir le partage")
                                }.onFailure { err ->
                                    onShowMessage("Erreur clôture : ${err.localizedMessage ?: "réessayez"}")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cloture_seller_send_all_wa_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Envoyer Clôture + Backup sur WhatsApp",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                runCatching {
                                    val reportTitle = if (sellerFilter == "Tous") "Clôture ${currentUserName.ifBlank { "Vendeur" }} — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                    val savedPublic = withContext(Dispatchers.IO) {
                                        val photoPng = DailyReportPdfGenerator.generateClosingPhotoPng(context, reportTitle, activeDateLabel, storeInfo, summary)
                                        val reportPdf = DailyReportPdfGenerator.generateClosingPdf(context, reportTitle, activeDateLabel, storeInfo, summary)
                                        val jsonStr = DailyClosingReportEngine.serializeClosingReport(
                                            date = if (periodMode == "Aujourd'hui") today else "",
                                            sellerName = currentUserName,
                                            sellerPhone = currentUserPhone,
                                            site = settings.activeStore,
                                            invoices = scopedInvoices,
                                            products = products,
                                            extraCategoryMap = importedCategoryMap
                                        )
                                        val jsonFile = DailyClosingReportEngine.saveClosingJsonFile(context, exportFileName, jsonStr)
                                        val r1 = DailyClosingReportEngine.saveFileToPublicDownloads(context, photoPng, "image/png")
                                        val r2 = DailyClosingReportEngine.saveFileToPublicDownloads(context, reportPdf, "application/pdf")
                                        runCatching { DailyClosingReportEngine.saveFileToPublicDownloads(context, jsonFile, "application/json") }
                                        runCatching { onBuildFullBackupFile?.invoke(context) }
                                        r1.isSuccess || r2.isSuccess
                                    }
                                    onShowMessage(if (savedPublic) "Photo + PDF + Clôture + Sauvegarde enregistrés dans Téléchargements/CASACERAM" else "Fichiers sauvegardés localement")
                                }.onFailure { err ->
                                    onShowMessage("Erreur sauvegarde : ${err.localizedMessage ?: "réessayez"}")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("cloture_save_all_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Cyan500)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Cyan300, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enregistrer tout (Photo + PDF + Clôture + Backup)", color = Cyan300, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Admin Section: Upload .json file(s), Graphic, Eco B&W PNG Photo Preview + A4 PDF + Print + WhatsApp
            if (isAdmin) {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    modifier = Modifier.testTag("cloture_admin_import_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Importer les Fichiers Vendeurs (.json)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Cyan300,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Sélectionnez un ou plusieurs fichiers Clôture reçus par WhatsApp. Les doublons sont ignorés automatiquement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                        Button(
                            onClick = { jsonPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cloture_import_json_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importer Fichier(s) .json Vendeur", fontWeight = FontWeight.Black)
                        }
                        lastMergeInfo?.let { info ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Emerald950,
                                border = BorderStroke(1.dp, Emerald500)
                            ) {
                                Text(
                                    text = info,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Emerald300,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Graphic Overview (Tiroir vs CA + Top Categories + Top Articles)
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                modifier = Modifier.testTag("cloture_graphic_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Graphique Clôture (Vendeurs • Articles)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate100,
                        fontWeight = FontWeight.Black
                    )
                    if (summary.bySeller.isEmpty() && summary.topArticles.isEmpty()) {
                        Text("Aucune vente dans cette sélection.", style = MaterialTheme.typography.bodySmall, color = Slate400)
                    } else {
                        if (summary.bySeller.isNotEmpty()) {
                            Text("Comparatif Tiroir (Vert) vs CA (Or)", style = MaterialTheme.typography.labelSmall, color = BannerCyan, fontWeight = FontWeight.Bold)
                            val maxVal = summary.bySeller.maxOf { maxOf(it.totalCa, it.encaisseTiroir) }.coerceAtLeast(1.0)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((summary.bySeller.size * 34).coerceIn(48, 150).dp)
                            ) {
                                val rowH = size.height / summary.bySeller.size.coerceAtLeast(1)
                                summary.bySeller.forEachIndexed { idx, s ->
                                    val y0 = idx * rowH
                                    val barH = (rowH * 0.34f).coerceAtLeast(6f)
                                    val caW = ((s.totalCa / maxVal).toFloat() * size.width).coerceAtLeast(6f)
                                    val drW = ((s.encaisseTiroir / maxVal).toFloat() * size.width).coerceAtLeast(6f)
                                    drawRoundRect(
                                        color = Amber500.copy(alpha = 0.65f),
                                        topLeft = Offset(0f, y0 + 2f),
                                        size = Size(caW, barH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    drawRoundRect(
                                        color = Emerald500,
                                        topLeft = Offset(0f, y0 + barH + 5f),
                                        size = Size(drW, barH),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                            summary.bySeller.forEach { s ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.vendeur} (${s.invoiceCount}v)", style = MaterialTheme.typography.bodySmall, color = Slate100, fontWeight = FontWeight.Bold)
                                    Text("Tiroir: ${formatDa(s.encaisseTiroir)} • CA: ${formatDa(s.totalCa)}", style = MaterialTheme.typography.labelSmall, color = Emerald300, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        HorizontalDivider(color = Slate800)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Plinthes: ${summary.plinthesCartons} ctn • ${summary.plinthesPieces} pcs", style = MaterialTheme.typography.labelSmall, color = Yellow300, fontWeight = FontWeight.Black)
                            Text("120×60: ${summary.pieces120x60} pcs (${formatM2(summary.m2120x60)} m²)", style = MaterialTheme.typography.labelSmall, color = Cyan300, fontWeight = FontWeight.Black)
                        }

                        if (summary.topArticles.isNotEmpty()) {
                            HorizontalDivider(color = Slate800)
                            Text("Top Articles Vendus", style = MaterialTheme.typography.labelMedium, color = Amber300, fontWeight = FontWeight.Black)
                            summary.topArticles.take(10).forEachIndexed { idx, a ->
                                val qText = if (a.isFreeLine) "${formatM2(a.freeQty)} u"
                                else buildList {
                                    if (a.m2Total > 0.01) add("${formatM2(a.m2Total)} m²")
                                    if (a.cartons > 0) add("${a.cartons}c")
                                    if (a.pieces > 0) add("${a.pieces}p")
                                }.joinToString(" ")
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${idx + 1}. ${a.designation}", style = MaterialTheme.typography.bodySmall, color = Slate100, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("$qText • ${formatDa(a.caTotal)}", style = MaterialTheme.typography.labelSmall, color = Emerald300, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Admin Report Export: Photo PNG Preview + Print A4 PDF + Send Both to WhatsApp + Save
            if (isAdmin) {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    modifier = Modifier.testTag("cloture_admin_export_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Rapport Photo PNG & PDF A4 (Noir & Blanc Éco)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate100,
                            fontWeight = FontWeight.Black
                        )

                        OutlinedButton(
                            onClick = {
                                if (showPhotoPreview && previewPhotoFile?.exists() == true) {
                                    showPhotoPreview = false
                                } else {
                                    coroutineScope.launch {
                                        val reportTitle = if (sellerFilter == "Tous") "Clôture Générale — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                        val png = withContext(Dispatchers.IO) {
                                            runCatching {
                                                DailyReportPdfGenerator.generateClosingPhotoPng(context, reportTitle, activeDateLabel, storeInfo, summary)
                                            }.getOrNull()
                                        }
                                        if (png != null) {
                                            previewPhotoFile = png
                                            showPhotoPreview = true
                                        } else {
                                            onShowMessage("Erreur génération aperçu photo")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(40.dp).testTag("cloture_toggle_photo_preview_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Slate700)
                        ) {
                            Text(
                                text = if (showPhotoPreview) "Masquer l'aperçu photo" else "Afficher l'aperçu photo du rapport",
                                color = Slate200,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (showPhotoPreview) {
                            previewPhotoFile?.takeIf { it.exists() }?.let { png ->
                                val bmp by produceState<android.graphics.Bitmap?>(
                                    initialValue = null,
                                    key1 = png.absolutePath,
                                    key2 = png.lastModified()
                                ) {
                                    value = withContext(Dispatchers.IO) {
                                        runCatching { BitmapFactory.decodeFile(png.absolutePath) }.getOrNull()
                                    }
                                }
                                bmp?.let {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Slate100,
                                        border = BorderStroke(1.2.dp, Slate800),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.fillMaxWidth().testTag("cloture_photo_preview")
                                    ) {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Aperçu Photo Clôture",
                                            modifier = Modifier.fillMaxWidth().padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        runCatching {
                                            val reportTitle = if (sellerFilter == "Tous") "Clôture Générale — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                            val (png, pdf) = withContext(Dispatchers.IO) {
                                                val p = previewPhotoFile?.takeIf { it.exists() }
                                                    ?: DailyReportPdfGenerator.generateClosingPhotoPng(context, reportTitle, activeDateLabel, storeInfo, summary)
                                                val d = previewPdfFile?.takeIf { it.exists() }
                                                    ?: DailyReportPdfGenerator.generateClosingPdf(context, reportTitle, activeDateLabel, storeInfo, summary)
                                                p to d
                                            }
                                            previewPhotoFile = png
                                            previewPdfFile = pdf
                                            val sent = DailyReportPdfGenerator.shareClosingFilesViaWhatsApp(
                                                context = context,
                                                files = listOf(png, pdf),
                                                mimeTypes = arrayOf("image/png", "application/pdf"),
                                                phone213 = targetWaPhone,
                                                message = "📊 Clôture $activeDateLabel • Tiroir: ${formatDa(summary.totalEncaisseTiroir)} • CA: ${formatDa(summary.totalCa)}"
                                            )
                                            onShowMessage(if (sent) "Photo + PDF prêts pour envoi WhatsApp" else "Erreur ouverture partage")
                                        }.onFailure { err ->
                                            onShowMessage("Erreur partage : ${err.localizedMessage ?: "réessayez"}")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("cloture_send_photo_pdf_wa_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Envoyer Photo+PDF WA", fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        runCatching {
                                            val reportTitle = if (sellerFilter == "Tous") "Clôture Générale — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                            val pdf = withContext(Dispatchers.IO) {
                                                previewPdfFile?.takeIf { it.exists() }
                                                    ?: DailyReportPdfGenerator.generateClosingPdf(context, reportTitle, activeDateLabel, storeInfo, summary)
                                            }
                                            previewPdfFile = pdf
                                            DailyReportPdfGenerator.printClosingPdf(context, pdf, "Cloture_$activeDateLabel")
                                        }.onFailure { err ->
                                            onShowMessage("Erreur impression : ${err.localizedMessage ?: "réessayez"}")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(0.9f).height(48.dp).testTag("cloture_print_pdf_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, Amber500)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = Amber300, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Imprimer A4", color = Amber300, fontWeight = FontWeight.Black, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    runCatching {
                                        val reportTitle = if (sellerFilter == "Tous") "Clôture Générale — ${storeInfo.nom.ifBlank { "CASACERAM" }}" else "Clôture $sellerFilter — ${storeInfo.nom.ifBlank { "CASACERAM" }}"
                                        val saved = withContext(Dispatchers.IO) {
                                            val png = previewPhotoFile?.takeIf { it.exists() }
                                                ?: DailyReportPdfGenerator.generateClosingPhotoPng(context, reportTitle, activeDateLabel, storeInfo, summary)
                                            val pdf = previewPdfFile?.takeIf { it.exists() }
                                                ?: DailyReportPdfGenerator.generateClosingPdf(context, reportTitle, activeDateLabel, storeInfo, summary)
                                            val r1 = DailyClosingReportEngine.saveFileToPublicDownloads(context, png, "image/png")
                                            val r2 = DailyClosingReportEngine.saveFileToPublicDownloads(context, pdf, "application/pdf")
                                            r1.isSuccess || r2.isSuccess
                                        }
                                        onShowMessage(
                                            if (saved) "Photo + PDF enregistrés dans Téléchargements/CASACERAM"
                                            else "Fichiers enregistrés en stockage interne"
                                        )
                                    }.onFailure { err ->
                                        onShowMessage("Erreur enregistrement : ${err.localizedMessage ?: "réessayez"}")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("cloture_save_photo_pdf_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Cyan500)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Cyan300, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sauvegarder Photo PNG + PDF A4", color = Cyan300, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
