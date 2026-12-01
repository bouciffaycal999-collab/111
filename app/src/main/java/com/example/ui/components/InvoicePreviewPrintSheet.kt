// Casaceram POS
package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.Invoice
import com.example.data.model.InvoiceTemplateConfig
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.formatCartItemDesignation
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.toDzWhatsAppDigits
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerCyan
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewPrintSheet(
    invoice: Invoice,
    storeInfo: StoreInfo,
    settings: AppSettings,
    autoEmailPdf: Boolean = false,
    autoWhatsappPhoto: Boolean = false,
    canHideInvoicePrices: Boolean = false,
    isSellerModified: Boolean = false,
    onToggleHidePrices: (invoiceId: String, hide: Boolean) -> Unit = { _, _ -> },
    onToggleHideDetails: (invoiceId: String, hide: Boolean) -> Unit = { _, _ -> },
    onMarkWhatsappSent: (invoiceId: String) -> Unit = {},
    onUpdateSettings: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hideBain = true
    var hidePrices by remember(invoice.id, invoice.hidePrices) { mutableStateOf(invoice.hidePrices) }
    var hideDetails by remember(invoice.id, invoice.hideDetails) { mutableStateOf(invoice.hideDetails) }
    var whatsappSent by remember(invoice.id, invoice.whatsappSentBeforePrint) { mutableStateOf(invoice.whatsappSentBeforePrint) }

    // 0 = Bon de Livraison / Facture (A4/A5), 1 = Ticket de Caisse (58mm/80mm Élégant)
    var selectedPrintMode by remember(invoice.id) { mutableIntStateOf(0) }
    var asBonDeLivraison by remember(invoice.id) { mutableStateOf(false) }
    var prePrintNote by remember(invoice.id) { mutableStateOf("") }
    var showStudioDialog by remember { mutableStateOf(false) }

    val baseInvoiceTemplate = remember(settings.invoiceTemplate) { settings.invoiceTemplate.normalized() }
    val activeInvoiceTemplate = remember(baseInvoiceTemplate, asBonDeLivraison, invoice.isDevis) {
        if (asBonDeLivraison && !invoice.isDevis) {
            baseInvoiceTemplate.copy(numberLabel = "BON DE LIVRAISON")
        } else {
            baseInvoiceTemplate
        }
    }
    val activeTicketTemplate = remember(settings.ticketTemplate) { settings.ticketTemplate.normalized() }
    val activeFormatLabel = remember(activeInvoiceTemplate) {
        "${activeInvoiceTemplate.paperFormat} ${if (activeInvoiceTemplate.orientation == "landscape") "Paysage" else "Portrait"}"
    }

    var savedPdfFile by remember { mutableStateOf<File?>(null) }
    var savedPngFile by remember { mutableStateOf<File?>(null) }
    var autoWaLaunchedForId by remember { mutableStateOf<String?>(null) }

    val effectiveInvoice = remember(invoice, hidePrices, hideDetails, whatsappSent) {
        invoice.copy(
            hidePrices = hidePrices,
            hideDetails = hideDetails,
            whatsappSentBeforePrint = whatsappSent
        )
    }

    // Live WYSIWYG preview bitmap reflecting exact InvoiceTemplateConfig OR TicketTemplateConfig + prePrintNote
    val livePreviewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = Triple(selectedPrintMode, effectiveInvoice, prePrintNote),
        key2 = activeInvoiceTemplate to activeTicketTemplate
    ) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                if (selectedPrintMode == 1) {
                    ThermalTicketGenerator.renderElegantTicketBitmap(
                        context = context,
                        invoice = effectiveInvoice,
                        storeInfo = storeInfo,
                        ticketTemplate = activeTicketTemplate,
                        hidePrices = hidePrices,
                        prePrintNote = prePrintNote,
                        scale = 2.5f
                    )
                } else {
                    InvoicePdfGenerator.renderInvoicePreviewBitmap(
                        context = context,
                        invoice = effectiveInvoice,
                        storeInfo = storeInfo,
                        template = activeInvoiceTemplate,
                        hidePrices = hidePrices,
                        hideDetails = hideDetails,
                        prePrintNote = prePrintNote,
                        scale = 1.45f
                    )
                }
            }.getOrNull()
        }
    }

    val soleWaTarget = PosSeeds.WHATSAPP_MANAGEMENT
    val gerantDigits = remember(storeInfo.gerantWaPhone) {
        toDzWhatsAppDigits(storeInfo.gerantWaPhone)?.takeIf { it != soleWaTarget }
    }
    val waCaption = remember(effectiveInvoice, isSellerModified) {
        if (isSellerModified) buildWhatsAppManagementMessage(effectiveInvoice, isModified = true) else ""
    }

    val requiresWaGate = effectiveInvoice.isRealSale
    val canPrintNow = whatsappSent || !requiresWaGate

    LaunchedEffect(
        invoice.id,
        activeInvoiceTemplate,
        hideBain,
        hidePrices,
        hideDetails,
        prePrintNote
    ) {
        val (pdf, png) = withContext(Dispatchers.IO) {
            val p = runCatching {
                InvoicePdfGenerator.generateAndSavePdf(
                    context = context,
                    invoice = effectiveInvoice,
                    storeInfo = storeInfo,
                    format = activeInvoiceTemplate.paperFormat,
                    hideBain = hideBain,
                    hidePrices = hidePrices,
                    hideDetails = hideDetails,
                    template = activeInvoiceTemplate,
                    prePrintNote = prePrintNote
                )
            }.getOrNull()
            val img = runCatching {
                InvoicePdfGenerator.generateAndSaveInvoicePhotoPng(
                    context = context,
                    invoice = effectiveInvoice,
                    storeInfo = storeInfo,
                    hideBain = hideBain,
                    hidePrices = hidePrices,
                    hideDetails = hideDetails,
                    template = activeInvoiceTemplate,
                    prePrintNote = prePrintNote
                )
            }.getOrNull()
            p to img
        }
        savedPdfFile = pdf
        savedPngFile = png
        if (requiresWaGate && autoWhatsappPhoto && !whatsappSent && png != null && autoWaLaunchedForId != invoice.id) {
            autoWaLaunchedForId = invoice.id
            val launched = if (pdf != null) {
                InvoicePdfGenerator.shareInvoicePhotoAndPdfViaWhatsApp(
                    context = context,
                    pngFile = png,
                    pdfFile = pdf,
                    phone213 = soleWaTarget,
                    message = waCaption,
                    invoiceRef = effectiveInvoice.reference
                )
            } else {
                InvoicePdfGenerator.shareInvoicePhotoViaWhatsApp(
                    context = context,
                    pngFile = png,
                    phone213 = soleWaTarget,
                    message = waCaption
                )
            }
            if (launched) {
                whatsappSent = true
                onMarkWhatsappSent(invoice.id)
            }
        }
    }

    fun dispatchInvoicePhotoAndPdfWhatsApp(targetPhone213: String) {
        runCatching {
            val png = savedPngFile ?: InvoicePdfGenerator.generateAndSaveInvoicePhotoPng(
                context = context,
                invoice = effectiveInvoice,
                storeInfo = storeInfo,
                hideBain = hideBain,
                hidePrices = hidePrices,
                hideDetails = hideDetails,
                template = activeInvoiceTemplate,
                prePrintNote = prePrintNote
            ).also { savedPngFile = it }
            val pdf = savedPdfFile ?: InvoicePdfGenerator.generateAndSavePdf(
                context = context,
                invoice = effectiveInvoice,
                storeInfo = storeInfo,
                format = activeInvoiceTemplate.paperFormat,
                hideBain = hideBain,
                hidePrices = hidePrices,
                hideDetails = hideDetails,
                template = activeInvoiceTemplate,
                prePrintNote = prePrintNote
            ).also { savedPdfFile = it }
            InvoicePdfGenerator.shareInvoicePhotoAndPdfViaWhatsApp(
                context = context,
                pngFile = png,
                pdfFile = pdf,
                phone213 = targetPhone213,
                message = waCaption,
                invoiceRef = effectiveInvoice.reference
            )
            if (!whatsappSent) {
                whatsappSent = true
                onMarkWhatsappSent(invoice.id)
            }
        }
    }

    fun launchBonOrFacturePrint() {
        val file = savedPdfFile ?: InvoicePdfGenerator.generateAndSavePdf(
            context = context,
            invoice = effectiveInvoice,
            storeInfo = storeInfo,
            format = activeInvoiceTemplate.paperFormat,
            hideBain = hideBain,
            hidePrices = hidePrices,
            hideDetails = hideDetails,
            template = activeInvoiceTemplate,
            prePrintNote = prePrintNote
        ).also { savedPdfFile = it }
        printInvoicePdf(
            context = context,
            pdfFile = file,
            invoice = effectiveInvoice,
            storeInfo = storeInfo,
            format = activeInvoiceTemplate.paperFormat,
            hideBain = hideBain,
            hidePrices = hidePrices,
            hideDetails = hideDetails,
            template = activeInvoiceTemplate,
            prePrintNote = prePrintNote
        )
    }

    fun launchTicketCaissePrint() {
        runCatching {
            val thermalPdf = ThermalTicketGenerator.generateThermal80mmPdf(
                context = context,
                invoice = effectiveInvoice,
                storeInfo = storeInfo,
                hidePrices = hidePrices,
                ticketTemplate = activeTicketTemplate,
                prePrintNote = prePrintNote
            )
            ThermalTicketGenerator.printPdfFile(
                context = context,
                pdfFile = thermalPdf,
                jobName = "Ticket_${activeTicketTemplate.paperWidthMm}mm_${effectiveInvoice.reference}"
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Slate950,
        contentColor = Slate100,
        dragHandle = null
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("invoice_preview_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Navy Sheet Header Banner + Quick Studio Button
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Navy950,
                    border = BorderStroke(1.5.dp, BannerGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Navy950, Navy900)))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (invoice.isDevis) "Devis / Proforma #${invoice.reference}" else "Document #${invoice.reference}",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDark,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${invoice.magasin} • ${invoice.vendeur}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BannerCyan,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { showStudioDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, BannerGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("invoice_open_studio_btn")
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = "Modifier modèle", tint = BannerGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Modèle", color = BannerGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("invoice_preview_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // CLEAR 2-CHOICE SELECTOR: BON DE LIVRAISON / FACTURE  vs  TICKET DE CAISSE
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Slate900,
                    border = BorderStroke(1.2.dp, Slate700)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Choisir le document à imprimer :",
                            style = MaterialTheme.typography.labelLarge,
                            color = BannerGold,
                            fontWeight = FontWeight.Black
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isBonSelected = selectedPrintMode == 0
                            Button(
                                onClick = { selectedPrintMode = 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("mode_bon_livraison_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBonSelected) Amber500 else Slate850,
                                    contentColor = if (isBonSelected) OnGold else Slate100
                                ),
                                border = if (isBonSelected) null else BorderStroke(1.dp, Slate700)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Text("Bon / Facture", fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1)
                                    }
                                    Text(
                                        text = activeFormatLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Button(
                                onClick = { selectedPrintMode = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("mode_ticket_caisse_btn"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!isBonSelected) Cyan500 else Slate850,
                                    contentColor = if (!isBonSelected) OnGold else Slate100
                                ),
                                border = if (!isBonSelected) null else BorderStroke(1.dp, Slate700)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Text("Ticket Caisse", fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1)
                                    }
                                    Text(
                                        text = "${activeTicketTemplate.paperWidthMm}mm • ${activeTicketTemplate.stylePreset.replaceFirstChar { it.uppercase() }}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Sub-choice inside Bon / Facture: Facture vs Bon de Livraison
                        if (selectedPrintMode == 0 && !invoice.isDevis) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !asBonDeLivraison,
                                    onClick = { asBonDeLivraison = false },
                                    label = { Text("Facture", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1f).testTag("submode_facture_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Amber500.copy(alpha = 0.25f),
                                        selectedLabelColor = Amber300
                                    )
                                )
                                FilterChip(
                                    selected = asBonDeLivraison,
                                    onClick = { asBonDeLivraison = true },
                                    label = { Text("Bon de Livraison", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.weight(1.2f).testTag("submode_bon_livraison_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Cyan500.copy(alpha = 0.25f),
                                        selectedLabelColor = Cyan300
                                    )
                                )
                            }
                        }
                    }
                }

                // Mandatory WhatsApp Gate Alert Banner (Real Sales) / Optional Share Banner (Devis/Proforma)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (canPrintNow) Emerald950 else Amber950,
                    border = BorderStroke(1.5.dp, if (canPrintNow) Emerald500 else Amber500)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (canPrintNow) Icons.Default.CheckCircle else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (canPrintNow) Emerald300 else Amber300,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    !requiresWaGate -> "Devis / Proforma prêt — Impression et partage immédiats ✓"
                                    whatsappSent -> "Photo + PDF envoyés sur WhatsApp — Impression déverrouillée ✓"
                                    else -> "Envoi Photo + PDF WhatsApp obligatoire (copie Admin) avant impression"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canPrintNow) Emerald300 else Amber300,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Button(
                            onClick = { dispatchInvoicePhotoAndPdfWhatsApp(soleWaTarget) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("invoice_wa_bureau_photo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                contentColor = OnDark
                            )
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Photo + PDF → Admin (0676754124)",
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (gerantDigits != null) {
                            OutlinedButton(
                                onClick = { dispatchInvoicePhotoAndPdfWhatsApp(gerantDigits) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("invoice_wa_gerant_photo_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, Cyan500)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Cyan400, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Photo + PDF → Gérant (${storeInfo.gerantWaPhone})",
                                    color = Cyan400,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Quick Pre-Print Note (applies live to both Ticket de Caisse & Bon / Facture)
                ClearableOutlinedTextField(
                    value = prePrintNote,
                    onValueChange = { prePrintNote = it.take(140) },
                    label = { Text("Note rapide avant impression (optionnel)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invoice_preprint_note_input")
                )

                // Admin-only Options: Mode Simplifié + Masquer Prix
                if (canHideInvoicePrices) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (hideDetails) Amber950 else Slate900,
                        border = BorderStroke(1.2.dp, if (hideDetails) Amber500 else Slate700)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Mode Simplifié (Sans m²/c ni Cartons)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate100,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Admin — Garde Total m² et Prix (masque m²/carton et colis)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                            Switch(
                                checked = hideDetails,
                                onCheckedChange = {
                                    hideDetails = it
                                    onToggleHideDetails(invoice.id, it)
                                },
                                modifier = Modifier.testTag("toggle_hide_invoice_details")
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (hidePrices) Purple950 else Slate900,
                        border = BorderStroke(1.2.dp, if (hidePrices) Purple400 else Slate700)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Purple400, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "Masquer Tous Les Prix (Bon Dépôt / Revendeur)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Slate100,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Réservé Admin — Quantités seules sans montants",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400
                                    )
                                }
                            }
                            Switch(
                                checked = hidePrices,
                                onCheckedChange = {
                                    hidePrices = it
                                    onToggleHidePrices(invoice.id, it)
                                },
                                modifier = Modifier.testTag("toggle_hide_invoice_prices")
                            )
                        }
                    }
                }

                // Live WYSIWYG Preview Box (shows exact styled Ticket de Caisse OR exact styled Facture / Bon de Livraison)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Slate900,
                    border = BorderStroke(1.5.dp, if (selectedPrintMode == 1) Cyan500.copy(alpha = 0.6f) else Amber500.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedPrintMode == 1) {
                                    "Aperçu Ticket de Caisse (${activeTicketTemplate.paperWidthMm}mm • ${activeTicketTemplate.stylePreset.replaceFirstChar { it.uppercase() }})"
                                } else {
                                    "Aperçu ${if (asBonDeLivraison) "Bon de Livraison" else "Facture"} ($activeFormatLabel)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedPrintMode == 1) Cyan400 else Amber300,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 460.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE2E8F0))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = livePreviewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                val img = remember(bmp) { bmp.asImageBitmap() }
                                Image(
                                    bitmap = img,
                                    contentDescription = if (selectedPrintMode == 1) "Aperçu du ticket de caisse" else "Aperçu de la facture ou bon de livraison",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 444.dp)
                                )
                            } else {
                                CircularProgressIndicator(
                                    color = Amber400,
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                    }
                }

                // CLEAR PRIMARY PRINT ACTIONS MATCHING SELECTED MODE
                if (selectedPrintMode == 1) {
                    // Ticket de Caisse Primary Action
                    Button(
                        onClick = { launchTicketCaissePrint() },
                        enabled = canPrintNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("invoice_print_80mm_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan500,
                            contentColor = OnGold,
                            disabledContainerColor = Slate850,
                            disabledContentColor = Slate400
                        )
                    ) {
                        Icon(
                            imageVector = if (canPrintNow) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canPrintNow) {
                                "Imprimer Ticket de Caisse (${activeTicketTemplate.paperWidthMm}mm)"
                            } else {
                                "Envoyer Photo + PDF WA d'abord pour Imprimer"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    runCatching {
                                        ThermalTicketGenerator.generateElegantTicketPng(
                                            context = context,
                                            invoice = effectiveInvoice,
                                            storeInfo = storeInfo,
                                            ticketTemplate = activeTicketTemplate,
                                            hidePrices = hidePrices,
                                            prePrintNote = prePrintNote
                                        )
                                    }.getOrNull()
                                }
                                if (file != null) {
                                    runCatching {
                                        ThermalTicketGenerator.shareTicketPngToWhatsApp(context, file, effectiveInvoice.reference)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("invoice_share_ticket_wa_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald500,
                            contentColor = OnDark
                        )
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Partager Photo Ticket (WhatsApp)", fontWeight = FontWeight.Black)
                    }

                    OutlinedButton(
                        onClick = { launchBonOrFacturePrint() },
                        enabled = canPrintNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("invoice_print_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (canPrintNow) Amber500 else Slate700)
                    ) {
                        Icon(
                            imageVector = if (canPrintNow) Icons.Default.Print else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (canPrintNow) Amber300 else Slate400,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Imprimer Bon de Livraison / Facture ($activeFormatLabel)",
                            color = if (canPrintNow) Amber300 else Slate400,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    // Bon de Livraison / Facture Primary Action
                    Button(
                        onClick = { launchBonOrFacturePrint() },
                        enabled = canPrintNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("invoice_print_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber500,
                            contentColor = OnGold,
                            disabledContainerColor = Slate850,
                            disabledContentColor = Slate400
                        )
                    ) {
                        Icon(
                            imageVector = if (canPrintNow) Icons.Default.Print else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canPrintNow) {
                                "Imprimer ${if (asBonDeLivraison) "Bon de Livraison" else "Facture"} ($activeFormatLabel)"
                            } else {
                                "Envoyer Photo + PDF WA d'abord pour Imprimer"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = {
                            val file = savedPdfFile ?: InvoicePdfGenerator.generateAndSavePdf(
                                context = context,
                                invoice = effectiveInvoice,
                                storeInfo = storeInfo,
                                format = activeInvoiceTemplate.paperFormat,
                                hideBain = hideBain,
                                hidePrices = hidePrices,
                                hideDetails = hideDetails,
                                template = activeInvoiceTemplate,
                                prePrintNote = prePrintNote
                            ).also { savedPdfFile = it }
                            InvoicePdfGenerator.openPdfViewer(context, file)
                        },
                        enabled = canPrintNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("invoice_open_pdf_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Cyan500,
                            contentColor = OnGold,
                            disabledContainerColor = Slate850,
                            disabledContentColor = Slate400
                        )
                    ) {
                        Icon(
                            imageVector = if (canPrintNow) Icons.Default.PictureAsPdf else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ouvrir PDF ($activeFormatLabel)", fontWeight = FontWeight.Black)
                    }

                    OutlinedButton(
                        onClick = { launchTicketCaissePrint() },
                        enabled = canPrintNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("invoice_print_80mm_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (canPrintNow) Emerald500 else Slate700)
                    ) {
                        Icon(
                            imageVector = if (canPrintNow) Icons.AutoMirrored.Filled.ReceiptLong else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (canPrintNow) Emerald300 else Slate400,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Imprimer Ticket de Caisse (${activeTicketTemplate.paperWidthMm}mm)",
                            color = if (canPrintNow) Emerald300 else Slate400,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        QrCodeGenerator.openDepotLocationInMaps(
                            context = context,
                            depotUrl = storeInfo.depotLocationUrl.ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("invoice_open_depot_gps_btn"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, Cyan500)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = "Ouvrir localisation dépôt", tint = Cyan400, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Localisation Dépôt (GPS)", color = Cyan400, fontWeight = FontWeight.Black)
                }
            }
        }
    }

    if (showStudioDialog) {
        DocumentStudioDialog(
            initialInvoiceTemplate = settings.invoiceTemplate,
            initialTicketTemplate = settings.ticketTemplate,
            storeInfo = storeInfo,
            previewInvoice = effectiveInvoice,
            initialTab = if (selectedPrintMode == 1) 1 else 0,
            onSave = { nextInv, nextTkt ->
                onUpdateSettings(
                    settings.copy(
                        printFormat = nextInv.paperFormat,
                        invoiceTemplate = nextInv.normalized(),
                        ticketTemplate = nextTkt.normalized()
                    )
                )
                showStudioDialog = false
            },
            onDismiss = { showStudioDialog = false }
        )
    }
}

fun openWhatsApp(context: Context, phone213: String?, message: String) {
    dispatchWhatsAppText(context, phone213, message)
}

fun buildWhatsAppDepotMessage(invoice: Invoice): String {
    val lines = invoice.articles.joinToString("\n") {
        val qtyTag = when {
            it.isSoldByPiece -> "${it.pieces} pcs [Pièce]"
            it.pieces > 0 -> "${it.cartons} ctn + ${it.pieces} pcs"
            else -> "${it.cartons} ctn (${formatM2(it.m2Carton)} m²/crt)"
        }
        "• ${formatCartItemDesignation(it)} — $qtyTag • ${formatM2(it.m2Total)} m²"
    }
    return buildString {
        appendLine("📦 *PRÉPARATION DÉPÔT - ${invoice.magasin}*")
        appendLine("Réf: #${invoice.reference} | Vendeur: ${invoice.vendeur}")
        appendLine("Client: ${invoice.client.nom}")
        if (invoice.destination.isNotBlank()) {
            appendLine("Destination: ${invoice.destination}")
        }
        appendLine("----------------------")
        appendLine(lines)
        appendLine("Surface totale: ${formatM2(invoice.articles.sumOf { it.m2Total })} m²")
    }
}

fun buildWhatsAppClientMessage(invoice: Invoice, store: StoreInfo): String {
    val items = invoice.articles.joinToString("\n") {
        val qtyStr = if (it.isSoldByPiece) "${it.pieces} pcs" else "${it.cartons} ctn (${formatM2(it.m2Total)} m²)"
        val pricePart = if (invoice.hidePrices) "" else " = ${formatDa(it.sousTotal)}"
        "• ${formatCartItemDesignation(it)}: $qtyStr$pricePart"
    }
    return buildString {
        appendLine("🏛️ *${store.nom}*")
        appendLine("Facture #${invoice.reference} (${invoice.date.take(10)})")
        appendLine("Client: ${invoice.client.nom}")
        appendLine(items)
        if (invoice.lignesLibres.isNotEmpty()) {
            invoice.lignesLibres.forEach {
                val pricePart = if (invoice.hidePrices) "" else " = ${formatDa(it.sousTotal)}"
                appendLine("• ${it.designation}: ${formatM2(it.quantite)} ${it.unite}$pricePart")
            }
        }
        if (!invoice.hidePrices) {
            appendLine("----------------------")
            appendLine("Total Net: *${formatDa(invoice.totalNet)}*")
            appendLine("Payé: ${formatDa(invoice.montantPaye)} | Reste: ${formatDa(invoice.resteAPayer)}")
        }
        appendLine("Merci de votre confiance !")
    }
}

fun buildWhatsAppManagementMessage(invoice: Invoice, isModified: Boolean = false): String {
    val totalStr = if (invoice.hidePrices) "Bon Revendeur (Sans Prix)" else "Total Net: ${formatDa(invoice.totalNet)} | Encaissé: ${formatDa(invoice.montantPaye)} (${invoice.modePaiement})"
    val itemsPreview = invoice.articles.take(5).joinToString("\n") {
        val qty = if (it.isSoldByPiece && it.cartons == 0) "${it.pieces} pcs" else "${it.cartons} ctn (${formatM2(it.m2Total)} m²)"
        "• ${formatCartItemDesignation(it)}: $qty"
    }
    return buildString {
        if (isModified) {
            appendLine("🔔 *[MODIFIÉE PAR VENDEUR]*")
        }
        appendLine("🧾 *FACTURE #${invoice.reference}* (${invoice.magasin})")
        appendLine("Vendeur: ${invoice.vendeur}${if (invoice.vendeurTel.isNotBlank()) " (${invoice.vendeurTel})" else ""} | Client: ${invoice.client.nom}${if (invoice.client.tel.isNotBlank()) " (${invoice.client.tel})" else ""}")
        if (itemsPreview.isNotBlank()) appendLine(itemsPreview)
        append(totalStr)
    }
}

private fun printInvoicePdf(
    context: Context,
    pdfFile: File,
    invoice: Invoice,
    storeInfo: StoreInfo,
    format: String,
    hideBain: Boolean,
    hidePrices: Boolean,
    hideDetails: Boolean,
    template: InvoiceTemplateConfig = InvoiceTemplateConfig(),
    prePrintNote: String = ""
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val tpl = template.normalized()
    val baseMediaSize = if (format.equals("A5", ignoreCase = true) || tpl.paperFormat.equals("A5", ignoreCase = true)) {
        PrintAttributes.MediaSize.ISO_A5
    } else {
        PrintAttributes.MediaSize.ISO_A4
    }
    val defaultMediaSize = if (tpl.orientation.equals("landscape", ignoreCase = true)) {
        baseMediaSize.asLandscape()
    } else {
        baseMediaSize.asPortrait()
    }
    val jobName = "Facture_${invoice.reference}"
    var activePrintPdfFile = pdfFile

    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val ms = newAttributes?.mediaSize ?: defaultMediaSize
            val rawW = (ms.widthMils * 72f / 1000f).toInt()
            val rawH = (ms.heightMils * 72f / 1000f).toInt()
            val (targetW, targetH) = if (ms.isPortrait) {
                minOf(rawW, rawH).coerceIn(300, 1200) to maxOf(rawW, rawH).coerceIn(300, 1200)
            } else {
                maxOf(rawW, rawH).coerceIn(300, 1200) to minOf(rawW, rawH).coerceIn(300, 1200)
            }
            val resolvedFormat = when {
                targetH <= 460 -> "A5_LANDSCAPE"
                targetW <= 460 -> "A5"
                targetW > targetH -> "A4_LANDSCAPE"
                else -> "A4"
            }
            if (InvoicePdfGenerator.pdfFileFactoryOverride == null) {
                val tempPrintFile = File(
                    context.cacheDir,
                    "print_${invoice.id}_${targetW}x${targetH}.pdf"
                )
                runCatching {
                    InvoicePdfGenerator.generateAndSavePdf(
                        context = context,
                        invoice = invoice,
                        storeInfo = storeInfo,
                        format = resolvedFormat,
                        hideBain = hideBain,
                        hidePrices = hidePrices,
                        hideDetails = hideDetails,
                        overridePageWidthPt = targetW,
                        overridePageHeightPt = targetH,
                        overrideOutputFile = tempPrintFile,
                        template = tpl,
                        prePrintNote = prePrintNote
                    )
                }.onSuccess { generated ->
                    activePrintPdfFile = generated
                }
            }
            val info = PrintDocumentInfo.Builder(activePrintPdfFile.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor?,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            val dest = destination ?: run {
                callback.onWriteFailed("Destination introuvable")
                return
            }
            runCatching {
                activePrintPdfFile.inputStream().use { input ->
                    ParcelFileDescriptor.AutoCloseOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
            }.onSuccess {
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }.onFailure { err ->
                callback.onWriteFailed(err.localizedMessage ?: "Erreur impression PDF")
            }
        }
    }
    printManager.print(
        jobName,
        adapter,
        PrintAttributes.Builder()
            .setMediaSize(defaultMediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
            .build()
    )
}
