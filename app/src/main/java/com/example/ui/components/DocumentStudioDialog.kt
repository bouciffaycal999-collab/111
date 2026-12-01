// Casaceram POS — Android Visual Studio Editor for Invoices / Bon de Livraison & Elegant Ticket de Caisse
package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CartItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceClient
import com.example.data.model.InvoiceTemplateConfig
import com.example.data.model.StoreInfo
import com.example.data.model.TicketTemplateConfig
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerCyan
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple400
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
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val ACCENT_SWATCHES = listOf(
    "#111827" to "Noir Encre",
    "#B45309" to "Or Luxe",
    "#0E7490" to "Cyan Pro",
    "#065F46" to "Émeraude",
    "#7C2D12" to "Terre Cuite",
    "#312E81" to "Indigo"
)

private fun buildStudioSampleInvoice(storeInfo: StoreInfo): Invoice = Invoice(
    id = "studio-sample",
    reference = "2026-0148",
    date = "2026-12-01 10:45",
    magasin = storeInfo.nom.ifBlank { "CASACERAM" },
    vendeur = "Walid",
    vendeurTel = storeInfo.tel.ifBlank { "0676754124" },
    client = InvoiceClient(
        id = "sample-cli",
        nom = "Showroom Zohir",
        tel = "0550 12 34 56"
    ),
    articles = listOf(
        CartItem(
            id = "s1",
            productId = "p1",
            name = "Arbero Bleu",
            usine = "BCRAM",
            dimension = "60/60",
            m2Carton = 1.44,
            pcs = 4,
            prixUnitaire = 1950.0,
            prixAchat = 1500.0,
            cartons = 12,
            pieces = 0,
            m2Total = 17.28,
            sousTotal = 33696.0
        ),
        CartItem(
            id = "s2",
            productId = "p2",
            name = "Calacatta Gold",
            usine = "BATI",
            dimension = "120/60",
            m2Carton = 1.44,
            pcs = 2,
            prixUnitaire = 2400.0,
            prixAchat = 1700.0,
            cartons = 0,
            pieces = 10,
            m2Total = 7.20,
            sousTotal = 18500.0,
            prixPiece = 1850.0,
            pricingUnit = "piece"
        ),
        CartItem(
            id = "s3",
            productId = "p3",
            name = "Plinthe Arbero Bleu",
            usine = "BCRAM",
            dimension = "8/45",
            m2Carton = 1.0,
            pcs = 12,
            prixUnitaire = 950.0,
            prixAchat = 700.0,
            cartons = 4,
            pieces = 0,
            m2Total = 4.0,
            sousTotal = 3800.0
        )
    ),
    lignesLibres = emptyList(),
    totalBrut = 55996.0,
    remise = 996.0,
    totalNet = 55000.0,
    montantPaye = 40000.0,
    resteAPayer = 15000.0,
    modePaiement = "Espèces",
    statut = "Partiel",
    destination = "Remchi / Tlemcen"
)

@Composable
fun DocumentStudioDialog(
    initialInvoiceTemplate: InvoiceTemplateConfig,
    initialTicketTemplate: TicketTemplateConfig,
    storeInfo: StoreInfo,
    previewInvoice: Invoice? = null,
    initialTab: Int = 0, // 0 = Facture / Bon, 1 = Ticket de Caisse
    onSave: (InvoiceTemplateConfig, TicketTemplateConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var invTpl by remember(initialInvoiceTemplate) { mutableStateOf(initialInvoiceTemplate.normalized()) }
    var tktTpl by remember(initialTicketTemplate) { mutableStateOf(initialTicketTemplate.normalized()) }
    var showZoomPreview by remember { mutableStateOf(false) }

    val sampleInvoice = remember(previewInvoice, storeInfo) {
        previewInvoice ?: buildStudioSampleInvoice(storeInfo)
    }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = activeTab,
        key2 = invTpl,
        key3 = tktTpl
    ) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                if (activeTab == 0) {
                    InvoicePdfGenerator.renderInvoicePreviewBitmap(
                        context = context,
                        invoice = sampleInvoice,
                        storeInfo = storeInfo,
                        template = invTpl,
                        hidePrices = false,
                        hideDetails = false,
                        prePrintNote = "",
                        scale = 1.35f
                    )
                } else {
                    ThermalTicketGenerator.renderElegantTicketBitmap(
                        context = context,
                        invoice = sampleInvoice,
                        storeInfo = storeInfo,
                        ticketTemplate = tktTpl,
                        hidePrices = false,
                        prePrintNote = "",
                        scale = 2.4f
                    )
                }
            }.getOrNull()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .testTag("document_studio_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate950,
            border = BorderStroke(1.5.dp, BannerGold.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Navy950, Navy900)))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = null,
                            tint = BannerGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Studio Facture & Ticket",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDark,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Modifiez format, police, logo, rotation & disposition",
                                style = MaterialTheme.typography.labelSmall,
                                color = BannerCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("doc_studio_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer", tint = Rose400)
                    }
                }

                // 2 Primary Mode Tabs: Facture / Bon vs Ticket de Caisse
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isInv = activeTab == 0
                    Button(
                        onClick = { activeTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("doc_studio_tab_invoice"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInv) Amber500 else Slate900,
                            contentColor = if (isInv) OnGold else Slate100
                        ),
                        border = if (isInv) null else BorderStroke(1.dp, Slate700)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Facture / Bon", fontWeight = FontWeight.Black, maxLines = 1)
                    }
                    Button(
                        onClick = { activeTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("doc_studio_tab_ticket"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isInv) Cyan500 else Slate900,
                            contentColor = if (!isInv) OnGold else Slate100
                        ),
                        border = if (!isInv) null else BorderStroke(1.dp, Slate700)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ticket Caisse", fontWeight = FontWeight.Black, maxLines = 1)
                    }
                }

                // Scrollable Live Preview + Controls
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live WYSIWYG Preview Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Slate900,
                        border = BorderStroke(1.2.dp, if (activeTab == 0) Amber500.copy(alpha = 0.45f) else Cyan500.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (activeTab == 0) {
                                        "Aperçu en direct • ${invTpl.paperFormat} ${if (invTpl.orientation == "landscape") "Paysage" else "Portrait"} • ${invTpl.fontFamily.uppercase()}"
                                    } else {
                                        "Aperçu Ticket • ${tktTpl.paperWidthMm}mm • ${tktTpl.stylePreset.replaceFirstChar { it.uppercase() }} • ${tktTpl.fontFamily.uppercase()}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (activeTab == 0) Amber300 else Cyan400,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { showZoomPreview = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Slate700),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Agrandir l'aperçu", tint = Slate100, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Zoom", color = Slate100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 190.dp, max = 300.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE2E8F0))
                                    .clickable { showZoomPreview = true }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = previewBitmap
                                if (bmp != null && !bmp.isRecycled) {
                                    val img = remember(bmp) { bmp.asImageBitmap() }
                                    Image(
                                        bitmap = img,
                                        contentDescription = "Aperçu du modèle en direct",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 284.dp)
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        color = Amber400,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp
                                    )
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        InvoiceTemplateEditorBody(
                            cfg = invTpl,
                            onChange = { invTpl = it.normalized() }
                        )
                    } else {
                        TicketTemplateEditorBody(
                            cfg = tktTpl,
                            onChange = { tktTpl = it.normalized() }
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                }

                HorizontalDivider(color = Slate800)

                // Sticky Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Navy950)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (activeTab == 0) {
                                invTpl = InvoiceTemplateConfig()
                            } else {
                                tktTpl = TicketTemplateConfig()
                            }
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .testTag("doc_studio_reset_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Slate700)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Slate400, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Défaut", color = Slate100, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onSave(invTpl.normalized(), tktTpl.normalized()) },
                        modifier = Modifier
                            .weight(1.6f)
                            .height(50.dp)
                            .testTag("doc_studio_save_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enregistrer Modèle", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    if (showZoomPreview && previewBitmap != null) {
        Dialog(
            onDismissRequest = { showZoomPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                shape = RoundedCornerShape(18.dp),
                color = Slate950,
                border = BorderStroke(1.5.dp, BannerGold)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Navy950)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeTab == 0) "Aperçu Plein Écran — Facture / Bon" else "Aperçu Plein Écran — Ticket de Caisse",
                            color = OnDark,
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleSmall
                        )
                        IconButton(onClick = { showZoomPreview = false }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fermer zoom", tint = Rose400)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .background(Color(0xFFE2E8F0))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            val img = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = img,
                                contentDescription = "Aperçu plein écran",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceTemplateEditorBody(
    cfg: InvoiceTemplateConfig,
    onChange: (InvoiceTemplateConfig) -> Unit
) {
    // 1. Presets
    StudioSectionCard(title = "Modèles Prêts à l'Emploi", accent = BannerGold) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Classique A4" to InvoiceTemplateConfig.PRESET_CLASSIC,
                "Or Luxe" to InvoiceTemplateConfig.PRESET_LUXURY_GOLD,
                "Compact A5" to InvoiceTemplateConfig.PRESET_COMPACT_A5,
                "Paysage Pro" to InvoiceTemplateConfig.PRESET_LANDSCAPE_PRO
            ).forEach { (label, preset) ->
                OutlinedButton(
                    onClick = { onChange(preset) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Amber500.copy(alpha = 0.6f)),
                    modifier = Modifier.height(42.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(label, color = Amber300, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    // 2. Format, Orientation, Police & Couleur
    StudioSectionCard(title = "Format, Orientation & Police", accent = Cyan400) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioChoiceRow(
                label = "Format",
                options = listOf("A4" to "A4", "A5" to "A5"),
                selected = cfg.paperFormat,
                onSelect = { onChange(cfg.copy(paperFormat = it)) },
                modifier = Modifier.weight(1f)
            )
            StudioChoiceRow(
                label = "Orientation",
                options = listOf("portrait" to "Portrait", "landscape" to "Paysage"),
                selected = cfg.orientation,
                onSelect = { onChange(cfg.copy(orientation = it)) },
                modifier = Modifier.weight(1.3f)
            )
        }

        StudioChoiceRow(
            label = "Police d'écriture",
            options = listOf("sans" to "Moderne (Sans)", "serif" to "Classique (Serif)", "mono" to "Technique (Mono)"),
            selected = cfg.fontFamily,
            onSelect = { onChange(cfg.copy(fontFamily = it)) }
        )

        StudioSliderRow(
            label = "Taille texte",
            valueText = "${(cfg.fontScale * 100).roundToInt()}%",
            value = cfg.fontScale,
            range = 0.80f..1.25f,
            onValueChange = { onChange(cfg.copy(fontScale = it)) }
        )

        Text("Couleur d'accent (bordures & badges)", style = MaterialTheme.typography.labelMedium, color = Slate400, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ACCENT_SWATCHES.forEach { (hex, name) ->
                val isSelected = cfg.accentColorHex.equals(hex, ignoreCase = true)
                val swatchColor = remember(hex) {
                    Color(android.graphics.Color.parseColor(hex))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onChange(cfg.copy(accentColorHex = hex)) }
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) Amber400 else Slate700,
                                shape = CircleShape
                            )
                    )
                    Text(name, fontSize = 10.sp, color = if (isSelected) Amber300 else Slate400, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // 3. Logo Placement, Offset & Rotation
    StudioSectionCard(title = "Logo — Position, Taille & Rotation", accent = Purple400) {
        StudioSwitchRow(
            label = "Afficher le logo sur la facture",
            checked = cfg.logoVisible,
            onCheckedChange = { onChange(cfg.copy(logoVisible = it)) }
        )
        if (cfg.logoVisible) {
            StudioChoiceRow(
                label = "Position du logo",
                options = listOf("left" to "Gauche", "center" to "Centre", "right" to "Droite"),
                selected = cfg.logoPlacement,
                onSelect = { onChange(cfg.copy(logoPlacement = it)) }
            )
            StudioSliderRow(
                label = "Taille logo",
                valueText = "${cfg.logoSizeDp} pt",
                value = cfg.logoSizeDp.toFloat(),
                range = 28f..96f,
                onValueChange = { onChange(cfg.copy(logoSizeDp = it.roundToInt())) }
            )
            StudioSliderRow(
                label = "Décalage horizontal (X)",
                valueText = "${cfg.logoOffsetX} pt",
                value = cfg.logoOffsetX.toFloat(),
                range = -60f..60f,
                onValueChange = { onChange(cfg.copy(logoOffsetX = it.roundToInt())) }
            )
            StudioSliderRow(
                label = "Décalage vertical (Y)",
                valueText = "${cfg.logoOffsetY} pt",
                value = cfg.logoOffsetY.toFloat(),
                range = -30f..40f,
                onValueChange = { onChange(cfg.copy(logoOffsetY = it.roundToInt())) }
            )
            StudioRotationControl(
                label = "Rotation du logo",
                degrees = cfg.logoRotation,
                minDeg = -180,
                maxDeg = 180,
                onChange = { onChange(cfg.copy(logoRotation = it)) }
            )
        }
    }

    // 4. Invoice Number & Header Alignment / Rotation
    StudioSectionCard(title = "Numéro de Facture & En-tête", accent = Emerald400) {
        StudioSwitchRow(
            label = "Afficher le bloc Numéro",
            checked = cfg.numberVisible,
            onCheckedChange = { onChange(cfg.copy(numberVisible = it)) }
        )
        if (cfg.numberVisible) {
            ClearableOutlinedTextField(
                value = cfg.numberLabel,
                onValueChange = { onChange(cfg.copy(numberLabel = it.take(28))) },
                label = { Text("Libellé (ex: FACTURE, BON DE LIVRAISON)") },
                modifier = Modifier.fillMaxWidth()
            )
            StudioChoiceRow(
                label = "Position du numéro",
                options = listOf("left" to "Gauche", "center" to "Centre", "right" to "Droite"),
                selected = cfg.numberPlacement,
                onSelect = { onChange(cfg.copy(numberPlacement = it)) }
            )
            StudioChoiceRow(
                label = "Style du numéro",
                options = listOf("boxed" to "Encadré", "badge" to "Badge Plein", "plain" to "Simple"),
                selected = cfg.numberStyle,
                onSelect = { onChange(cfg.copy(numberStyle = it)) }
            )
            StudioRotationControl(
                label = "Rotation du numéro",
                degrees = cfg.numberRotation,
                minDeg = -180,
                maxDeg = 180,
                onChange = { onChange(cfg.copy(numberRotation = it)) }
            )
        }
        HorizontalDivider(color = Slate800)
        StudioChoiceRow(
            label = "Alignement en-tête magasin",
            options = listOf("left" to "Gauche", "center" to "Centre", "right" to "Droite"),
            selected = cfg.headerAlign,
            onSelect = { onChange(cfg.copy(headerAlign = it)) }
        )
        StudioRotationControl(
            label = "Inclinaison en-tête",
            degrees = cfg.headerRotation,
            minDeg = -45,
            maxDeg = 45,
            quickAngles = listOf(-15, 0, 15),
            onChange = { onChange(cfg.copy(headerRotation = it)) }
        )
    }

    // 5. QR, Signatures, Watermark & Default Note
    StudioSectionCard(title = "Options, Filigrane & Note par Défaut", accent = Amber400) {
        StudioSwitchRow(
            label = "Afficher les Codes QR (WhatsApp & GPS)",
            checked = cfg.showQrCodes,
            onCheckedChange = { onChange(cfg.copy(showQrCodes = it)) }
        )
        StudioSwitchRow(
            label = "Afficher les zones de Signature",
            checked = cfg.showSignatures,
            onCheckedChange = { onChange(cfg.copy(showSignatures = it)) }
        )
        ClearableOutlinedTextField(
            value = cfg.watermarkText,
            onValueChange = { onChange(cfg.copy(watermarkText = it.take(28))) },
            label = { Text("Filigrane en fond (ex: CASACERAM, ORIGINAL)") },
            modifier = Modifier.fillMaxWidth()
        )
        if (cfg.watermarkText.isNotBlank()) {
            StudioRotationControl(
                label = "Rotation du filigrane",
                degrees = cfg.watermarkRotation,
                minDeg = -90,
                maxDeg = 90,
                quickAngles = listOf(-45, -30, 0, 30),
                onChange = { onChange(cfg.copy(watermarkRotation = it)) }
            )
        }
        ClearableOutlinedTextField(
            value = cfg.footerNote,
            onValueChange = { onChange(cfg.copy(footerNote = it.take(180))) },
            label = { Text("Note fixe en bas de chaque facture") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TicketTemplateEditorBody(
    cfg: TicketTemplateConfig,
    onChange: (TicketTemplateConfig) -> Unit
) {
    // 1. Style Presets
    StudioSectionCard(title = "Style du Ticket de Caisse", accent = Cyan400) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Élégance (Encadré)" to TicketTemplateConfig.PRESET_ELEGANCE,
                "Moderne Noir" to TicketTemplateConfig.PRESET_MODERN_DARK,
                "Minimaliste" to TicketTemplateConfig.PRESET_MINIMAL
            ).forEach { (label, preset) ->
                val active = cfg.stylePreset == preset.stylePreset
                FilterChip(
                    selected = active,
                    onClick = { onChange(cfg.copy(stylePreset = preset.stylePreset, fontFamily = preset.fontFamily)) },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan500,
                        selectedLabelColor = OnGold
                    )
                )
            }
        }

        StudioChoiceRow(
            label = "Largeur papier thermique",
            options = listOf("80" to "80 mm (Standard)", "58" to "58 mm (Compact)"),
            selected = cfg.paperWidthMm.toString(),
            onSelect = { onChange(cfg.copy(paperWidthMm = it.toIntOrNull() ?: 80)) }
        )

        StudioChoiceRow(
            label = "Police du ticket",
            options = listOf("sans" to "Moderne (Sans)", "serif" to "Élégante (Serif)", "mono" to "Ticket (Mono)"),
            selected = cfg.fontFamily,
            onSelect = { onChange(cfg.copy(fontFamily = it)) }
        )

        StudioSliderRow(
            label = "Taille des caractères",
            valueText = "${(cfg.fontScale * 100).roundToInt()}%",
            value = cfg.fontScale,
            range = 0.85f..1.20f,
            onValueChange = { onChange(cfg.copy(fontScale = it)) }
        )
    }

    // 2. Logo & Rotation
    StudioSectionCard(title = "Logo sur Ticket de Caisse", accent = Purple400) {
        StudioSwitchRow(
            label = "Afficher le logo CASACERAM en haut",
            checked = cfg.showLogo,
            onCheckedChange = { onChange(cfg.copy(showLogo = it)) }
        )
        if (cfg.showLogo) {
            StudioSliderRow(
                label = "Taille logo",
                valueText = "${cfg.logoSizeDp} pt",
                value = cfg.logoSizeDp.toFloat(),
                range = 28f..76f,
                onValueChange = { onChange(cfg.copy(logoSizeDp = it.roundToInt())) }
            )
            StudioRotationControl(
                label = "Rotation logo ticket",
                degrees = cfg.logoRotation,
                minDeg = -180,
                maxDeg = 180,
                onChange = { onChange(cfg.copy(logoRotation = it)) }
            )
        }
    }

    // 3. Texts & Branding
    StudioSectionCard(title = "Textes & Mentions Personnalisées", accent = BannerGold) {
        ClearableOutlinedTextField(
            value = cfg.headerTitle,
            onValueChange = { onChange(cfg.copy(headerTitle = it.take(32))) },
            label = { Text("Titre en-tête (ex: CASACERAM)") },
            modifier = Modifier.fillMaxWidth()
        )
        ClearableOutlinedTextField(
            value = cfg.headerSubtitle,
            onValueChange = { onChange(cfg.copy(headerSubtitle = it.take(48))) },
            label = { Text("Sous-titre boutique") },
            modifier = Modifier.fillMaxWidth()
        )
        ClearableOutlinedTextField(
            value = cfg.extraNote,
            onValueChange = { onChange(cfg.copy(extraNote = it.take(120))) },
            label = { Text("Note encadrée fixe sur le ticket") },
            modifier = Modifier.fillMaxWidth()
        )
        ClearableOutlinedTextField(
            value = cfg.footerMessage,
            onValueChange = { onChange(cfg.copy(footerMessage = it.take(120))) },
            label = { Text("Message de remerciement final") },
            modifier = Modifier.fillMaxWidth()
        )
    }

    // 4. Visibility Toggles
    StudioSectionCard(title = "Éléments Affichés sur le Ticket", accent = Emerald400) {
        StudioSwitchRow("Adresse magasin", cfg.showStoreAddress) { onChange(cfg.copy(showStoreAddress = it)) }
        StudioSwitchRow("Numéros de téléphone", cfg.showStorePhones) { onChange(cfg.copy(showStorePhones = it)) }
        StudioSwitchRow("Nom du vendeur", cfg.showSeller) { onChange(cfg.copy(showSeller = it)) }
        StudioSwitchRow("Nom & Tél du client", cfg.showClientInfo) { onChange(cfg.copy(showClientInfo = it)) }
        StudioSwitchRow("Détails m² par ligne", cfg.showM2Details) { onChange(cfg.copy(showM2Details = it)) }
        StudioSwitchRow("Codes QR (WhatsApp & Dépôt GPS)", cfg.showQrCodes) { onChange(cfg.copy(showQrCodes = it)) }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Slate900,
        border = BorderStroke(1.dp, Slate800)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Black
            )
            content()
        }
    }
}

@Composable
private fun StudioChoiceRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Slate400, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, title) ->
                val isSelected = selected.equals(value, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    label = { Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Amber500,
                        selectedLabelColor = OnGold
                    )
                )
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Slate100, fontWeight = FontWeight.Bold)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = Amber300, fontWeight = FontWeight.Black)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Amber400,
                activeTrackColor = Amber500,
                inactiveTrackColor = Slate800
            )
        )
    }
}

@Composable
private fun StudioRotationControl(
    label: String,
    degrees: Int,
    minDeg: Int,
    maxDeg: Int,
    quickAngles: List<Int> = listOf(-90, 0, 90, 180),
    onChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.RotateRight, contentDescription = null, tint = Cyan400, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = Slate100, fontWeight = FontWeight.Bold)
            }
            Text("${degrees}°", style = MaterialTheme.typography.labelMedium, color = Cyan400, fontWeight = FontWeight.Black)
        }
        Slider(
            value = degrees.coerceIn(minDeg, maxDeg).toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = minDeg.toFloat()..maxDeg.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Cyan400,
                activeTrackColor = Cyan500,
                inactiveTrackColor = Slate800
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickAngles.filter { it in minDeg..maxDeg }.forEach { angle ->
                val isSelected = degrees == angle
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) Cyan500 else Slate850,
                    border = BorderStroke(1.dp, if (isSelected) Cyan400 else Slate700),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { onChange(angle) }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${angle}°",
                            color = if (isSelected) OnGold else Slate100,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Slate100,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
