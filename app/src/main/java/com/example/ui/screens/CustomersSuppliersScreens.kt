// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CaisseMovement
import com.example.data.model.Customer
import com.example.data.model.CustomerMovement
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierMovement
import com.example.data.model.SupplierOperationReceipt
import com.example.data.model.VersementReceipt
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isTile120x60
import com.example.data.model.toDzWhatsAppDigits
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.NonImeNumericKeypad
import com.example.ui.components.NumericDisplayField
import com.example.ui.components.SupplierStatementGenerator
import com.example.ui.components.applyKeypadInput
import com.example.ui.components.applyKeypadQuickDelta
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Amber950
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Cyan950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Purple300
import com.example.ui.theme.Purple950
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import java.io.File
import java.util.UUID

private data class ClientJournalEntry(
    val date: String,
    val title: String,
    val detail: String,
    val amountText: String,
    val color: Color
)

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    onSaveCustomer: (Customer) -> Unit,
    onPayDebt: (String, Double) -> Unit,
    onPayDebtWithNote: ((String, Double, String) -> Unit)? = null,
    onAddDebt: ((String, Double, String) -> Unit)? = null,
    onDeleteCustomer: ((String) -> Unit)? = null,
    onToggleFavorite: ((String) -> Unit)? = null,
    invoices: List<Invoice> = emptyList(),
    caisseMovements: List<CaisseMovement> = emptyList(),
    customerMovements: List<CustomerMovement> = emptyList(),
    onPreviewInvoice: ((Invoice) -> Unit)? = null,
    lastVersementReceipt: VersementReceipt? = null,
    storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    onDismissVersementReceipt: () -> Unit = {}
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var repayTarget by remember { mutableStateOf<Customer?>(null) }
    var debtTarget by remember { mutableStateOf<Customer?>(null) }
    var dossierCustomerId by remember { mutableStateOf<String?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var deleteConfirmCustomer by remember { mutableStateOf<Customer?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val invoicesByCustomer = remember(invoices, customers) {
        val nameToId = customers.associate { it.nom.trim().lowercase() to it.id }
        val map = mutableMapOf<String, MutableList<Invoice>>()
        invoices.forEach { inv ->
            val key = inv.client.id?.takeIf { it.isNotBlank() }
                ?: nameToId[inv.client.nom.trim().lowercase()]
            if (!key.isNullOrBlank()) {
                map.getOrPut(key) { mutableListOf() }.add(inv)
            }
        }
        map.mapValues { (_, list) -> list.sortedByDescending { it.date } }
    }

    val movementsByCustomer = remember(customerMovements) {
        customerMovements.groupBy { it.customerId }
            .mapValues { (_, list) -> list.sortedByDescending { it.date } }
    }

    val liveSoldeByCustomer = remember(customers, invoicesByCustomer, movementsByCustomer) {
        customers.associate { c ->
            val hasCustomMoves = !movementsByCustomer[c.id].isNullOrEmpty()
            val realSales = invoicesByCustomer[c.id].orEmpty().filter { it.isRealSale }
            val invoiceReste = realSales.sumOf { it.resteAPayer.coerceAtLeast(0.0) }
            val solde = when {
                hasCustomMoves || kotlin.math.abs(c.dette) > 0.01 -> c.dette
                else -> invoiceReste
            }
            c.id to solde
        }
    }

    val filtered = remember(customers, search, onlyFavorites) {
        val q = search.trim().lowercase()
        customers
            .filter {
                (!onlyFavorites || it.isFavorite) &&
                    (q.isEmpty() || it.nom.lowercase().contains(q) || it.tel.contains(q))
            }
            .sortedWith(compareByDescending<Customer> { it.isFavorite }.thenBy { it.nom.lowercase() })
    }

    val totalCreditsLive = remember(customers, liveSoldeByCustomer) {
        customers.sumOf { (liveSoldeByCustomer[it.id] ?: it.dette).coerceAtLeast(0.0) }
    }

    Column(modifier = Modifier.fillMaxSize().background(Slate950)) {
        Surface(color = Navy950) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clients & Crédits", style = MaterialTheme.typography.titleLarge, color = OnDark, fontWeight = FontWeight.Black)
                        Text(
                            text = "${customers.size} clients • Crédits: ${formatDa(totalCreditsLive)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BannerGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onlyFavorites = !onlyFavorites },
                            modifier = Modifier.height(44.dp).testTag("customers_fav_filter_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (onlyFavorites) BannerGold else Slate700),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (onlyFavorites) Amber950 else Slate900
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (onlyFavorites) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Filtrer favoris",
                                tint = if (onlyFavorites) BannerGold else Slate400,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.height(44.dp).testTag("customers_add_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Client", fontWeight = FontWeight.Black)
                        }
                    }
                }
                ClearableOutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Rechercher client ou téléphone...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cols = if (maxWidth >= 640.dp) 3 else 2
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().testTag("customers_grid")
            ) {
                gridItems(filtered, key = { it.id }) { c ->
                    val clientInvs = invoicesByCustomer[c.id].orEmpty()
                    val realInvs = clientInvs.filter { it.isRealSale }
                    val currentSolde = liveSoldeByCustomer[c.id] ?: c.dette
                    val hasDebt = currentSolde > 0.01
                    val tierLabel = c.tier.ifBlank { "Particulier" }
                    val isPro = !tierLabel.equals("Particulier", ignoreCase = true)

                    Surface(
                        onClick = { dossierCustomerId = c.id },
                        modifier = Modifier.fillMaxWidth().testTag("customer_card_${c.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Slate900,
                        border = BorderStroke(
                            1.3.dp,
                            when {
                                c.isFavorite -> BannerGold.copy(alpha = 0.75f)
                                hasDebt -> Rose500.copy(alpha = 0.7f)
                                else -> Slate800
                            }
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Row: Favorite Star + Tier Badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isPro) Amber950 else Slate850,
                                    border = BorderStroke(0.9.dp, if (isPro) Amber500 else Slate700)
                                ) {
                                    Text(
                                        text = tierLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (isPro) Amber300 else Slate400,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (onToggleFavorite != null) {
                                    IconButton(
                                        onClick = { onToggleFavorite(c.id) },
                                        modifier = Modifier.size(32.dp).testTag("customer_fav_btn_${c.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (c.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = if (c.isFavorite) "Retirer favori" else "Mettre en favori",
                                            tint = if (c.isFavorite) BannerGold else Slate400,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            // Name & Phone
                            Text(
                                text = c.nom,
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate100,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = c.tel.ifBlank { "Sans tél" } + " • ${realInvs.size} bon(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Auto-calculated Balance Pill (Dû / Avance / Soldé)
                            val isAdvance = currentSolde < -0.01
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    hasDebt -> Rose950
                                    isAdvance -> Cyan950
                                    else -> Emerald950
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        hasDebt -> Rose500
                                        isAdvance -> Cyan500
                                        else -> Emerald500
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when {
                                        hasDebt -> "Solde : ${formatDa(currentSolde)}"
                                        isAdvance -> "Avance : +${formatDa(kotlin.math.abs(currentSolde))}"
                                        else -> "À jour (0 DA)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        hasDebt -> Rose400
                                        isAdvance -> Cyan300
                                        else -> Emerald300
                                    },
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            // Quick actions inside tile
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (hasDebt) {
                                    Button(
                                        onClick = { repayTarget = c },
                                        modifier = Modifier.weight(1f).height(34.dp).testTag("customer_pay_btn_${c.id}"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        Text("Verser", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { dossierCustomerId = c.id },
                                    modifier = Modifier.weight(1f).height(34.dp).testTag("customer_dossier_btn_${c.id}"),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Cyan500),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Text("Dossier", style = MaterialTheme.typography.labelSmall, color = Cyan400, fontWeight = FontWeight.Black, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Client Dossier Dialog (Grouped Invoices, Purchased Articles, Transaction Ledger)
    val dossierCustomer = remember(dossierCustomerId, customers) {
        dossierCustomerId?.let { id -> customers.firstOrNull { it.id == id } }
    }
    if (dossierCustomer != null) {
        BackHandler { dossierCustomerId = null }
        val clientInvoices = invoicesByCustomer[dossierCustomer.id].orEmpty()
        val realSales = clientInvoices.filter { it.isRealSale }
        val liveSolde = liveSoldeByCustomer[dossierCustomer.id] ?: dossierCustomer.dette
        val clientVersements = remember(caisseMovements, dossierCustomer.nom) {
            val lowerNom = dossierCustomer.nom.trim().lowercase()
            caisseMovements.filter { m ->
                (m.type == "versement" || m.motif.lowercase().contains("versement") || m.motif.lowercase().contains("remboursement")) &&
                    m.motif.lowercase().contains(lowerNom)
            }.sortedByDescending { it.date }
        }
        var activeTab by remember(dossierCustomer.id) { mutableIntStateOf(0) } // 0=Factures/Bons, 1=Journal

        Dialog(
            onDismissRequest = { dossierCustomerId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(12.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (dossierCustomer.isFavorite) "★ " else "") + dossierCustomer.nom,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BannerGold,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dossierCustomer.tel.ifBlank { "Sans tél" }} • ${dossierCustomer.adresse.ifBlank { dossierCustomer.tier }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val c = dossierCustomer
                                        dossierCustomerId = null
                                        editingCustomer = c
                                    },
                                    modifier = Modifier.size(38.dp).testTag("customer_edit_btn_${dossierCustomer.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier client", tint = Cyan400, modifier = Modifier.size(19.dp))
                                }
                                if (onDeleteCustomer != null) {
                                    IconButton(
                                        onClick = {
                                            val c = dossierCustomer
                                            dossierCustomerId = null
                                            deleteConfirmCustomer = c
                                        },
                                        modifier = Modifier.size(38.dp).testTag("customer_delete_btn_${dossierCustomer.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Supprimer client", tint = Rose400, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Button(
                                    onClick = { dossierCustomerId = null },
                                    modifier = Modifier.height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                            }
                        }
                    }

                    // Auto Solde & Factures Count Card
                    val isClientAdvance = liveSolde < -0.01
                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Factures / Bons", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text("${clientInvoices.size}", style = PosNumericTextStyle.copy(fontSize = 16.sp), color = Slate100)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Solde Actuel", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text(
                                    text = when {
                                        liveSolde > 0.01 -> "${formatDa(liveSolde)} (Dû)"
                                        isClientAdvance -> "+${formatDa(kotlin.math.abs(liveSolde))} (Avance)"
                                        else -> "0 DA (À jour)"
                                    },
                                    style = PosNumericTextStyle.copy(fontSize = 17.sp),
                                    color = when {
                                        liveSolde > 0.01 -> Rose400
                                        isClientAdvance -> Cyan300
                                        else -> Emerald400
                                    }
                                )
                            }
                        }
                    }

                    // Balance Tracking Actions: + Versement & + Dette (like Fournisseurs!)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val c = dossierCustomer
                                dossierCustomerId = null
                                repayTarget = c
                            },
                            modifier = Modifier.weight(1f).height(46.dp).testTag("dossier_client_versement_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("+ Versement", fontWeight = FontWeight.Black, maxLines = 1)
                        }
                        if (onAddDebt != null) {
                            Button(
                                onClick = {
                                    val c = dossierCustomer
                                    dossierCustomerId = null
                                    debtTarget = c
                                },
                                modifier = Modifier.weight(1f).height(46.dp).testTag("dossier_client_dette_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("+ Dette", fontWeight = FontWeight.Black, maxLines = 1)
                            }
                        }
                    }

                    if (dossierCustomer.tel.isNotBlank()) {
                        val unpaidRefs = realSales.filter { it.resteAPayer > 0.01 }.map { "${it.reference} (${formatDa(it.resteAPayer)})" }
                        OutlinedButton(
                            onClick = {
                                val msg = if (liveSolde > 0.01) {
                                    buildCreditReminderWhatsAppMessage(dossierCustomer.copy(dette = liveSolde), unpaidRefs, storeInfo)
                                } else {
                                    "Bonjour ${dossierCustomer.nom}, message de ${storeInfo.nom.ifBlank { "CASACERAM" }}."
                                }
                                openWhatsApp(context, toDzWhatsAppDigits(dossierCustomer.tel), msg)
                            },
                            modifier = Modifier.fillMaxWidth().height(42.dp).testTag("customer_credit_reminder_btn_${dossierCustomer.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, if (liveSolde > 0.01) Amber500 else Emerald500)
                        ) {
                            Icon(
                                imageVector = if (liveSolde > 0.01) Icons.Default.NotificationsActive else Icons.Default.Share,
                                contentDescription = null,
                                tint = if (liveSolde > 0.01) Amber300 else Emerald400,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (liveSolde > 0.01) "Envoyer Rappel Solde WhatsApp" else "Contacter sur WhatsApp",
                                color = if (liveSolde > 0.01) Amber300 else Emerald400,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // 2 Tabs: Factures / Bons | Journal
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Factures / Bons (${clientInvoices.size})", "Journal").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Button(
                                onClick = { activeTab = idx },
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Cyan500 else Slate850,
                                    contentColor = if (selected) OnGold else Slate200
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                            }
                        }
                    }

                    // Tab Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                if (clientInvoices.isEmpty()) {
                                    Text("Aucune facture ou bon pour ce client.", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    clientInvoices.forEach { inv ->
                                        Surface(
                                            onClick = {
                                                if (onPreviewInvoice != null) {
                                                    dossierCustomerId = null
                                                    onPreviewInvoice(inv)
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Slate950,
                                            border = BorderStroke(1.dp, if (inv.resteAPayer > 0.01) Rose500.copy(alpha = 0.6f) else Slate800)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("#${inv.reference} • ${inv.statut}", style = MaterialTheme.typography.labelMedium, color = BannerGold, fontWeight = FontWeight.Black)
                                                    Text("${inv.date.take(10)} • ${inv.articles.size + inv.lignesLibres.size} art. • Payé: ${formatDa(inv.montantPaye)}", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(formatDa(inv.totalNet), style = PosNumericTextStyle.copy(fontSize = 13.5.sp), color = Slate100)
                                                    if (inv.resteAPayer > 0.01) {
                                                        Text("Reste ${formatDa(inv.resteAPayer)}", style = MaterialTheme.typography.labelSmall, color = Rose400, fontWeight = FontWeight.Black)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                val directMoves = movementsByCustomer[dossierCustomer.id].orEmpty()
                                val journal = remember(clientInvoices, clientVersements, directMoves) {
                                    val salesEntries = clientInvoices.map { inv ->
                                        ClientJournalEntry(
                                            date = inv.date,
                                            title = "${if (inv.isDevis) "Devis" else if (inv.isAvoir) "Avoir" else "Facture"} #${inv.reference}",
                                            detail = "Net: ${formatDa(inv.totalNet)} • Payé: ${formatDa(inv.montantPaye)} • Reste: ${formatDa(inv.resteAPayer)}",
                                            amountText = formatDa(inv.totalNet),
                                            color = if (inv.resteAPayer > 0.01) Rose400 else Emerald400
                                        )
                                    }
                                    val moveEntries = directMoves.map { mv ->
                                        val isVers = mv.type == "versement"
                                        val soldeStep = "Solde : ${formatDa(mv.ancienSolde)} → ${formatDa(mv.nouveauSolde)}"
                                        ClientJournalEntry(
                                            date = mv.date,
                                            title = if (isVers) "Versement Client" else "Dette / Crédit Ajouté",
                                            detail = listOf(mv.motif.trim(), soldeStep).filter { it.isNotBlank() }.joinToString(" • "),
                                            amountText = (if (isVers) "−" else "+") + formatDa(mv.montant),
                                            color = if (isVers) Emerald400 else Rose400
                                        )
                                    }
                                    // Include legacy caisse versements only if no direct CustomerMovement exists for that timestamp
                                    val directDates = directMoves.map { it.date.take(16) }.toSet()
                                    val legacyVersEntries = clientVersements
                                        .filter { it.date.take(16) !in directDates }
                                        .map { m ->
                                            ClientJournalEntry(
                                                date = m.date,
                                                title = "Versement / Règlement",
                                                detail = "${m.motif} • ${m.auteur}",
                                                amountText = "−${formatDa(m.montant)}",
                                                color = Emerald400
                                            )
                                        }
                                    (salesEntries + moveEntries + legacyVersEntries).sortedByDescending { it.date }
                                }
                                if (journal.isEmpty()) {
                                    Text("Aucune transaction enregistrée.", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    journal.forEach { entry ->
                                        Surface(shape = RoundedCornerShape(10.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("${entry.date.take(10)} • ${entry.title}", style = MaterialTheme.typography.labelMedium, color = Slate100, fontWeight = FontWeight.Bold)
                                                    Text(entry.detail, style = MaterialTheme.typography.labelSmall, color = Slate400)
                                                }
                                                Text(entry.amountText, style = PosNumericTextStyle.copy(fontSize = 13.sp), color = entry.color)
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
    }

    repayTarget?.let { cust ->
        val curSolde = liveSoldeByCustomer[cust.id] ?: cust.dette
        CustomerBalanceOperationDialog(
            customer = cust,
            currentSolde = curSolde,
            isVersement = true,
            onDismiss = { repayTarget = null },
            onConfirm = { amt, note ->
                if (onPayDebtWithNote != null) onPayDebtWithNote(cust.id, amt, note)
                else onPayDebt(cust.id, amt)
                repayTarget = null
            }
        )
    }

    debtTarget?.let { cust ->
        val curSolde = liveSoldeByCustomer[cust.id] ?: cust.dette
        CustomerBalanceOperationDialog(
            customer = cust,
            currentSolde = curSolde,
            isVersement = false,
            onDismiss = { debtTarget = null },
            onConfirm = { amt, note ->
                onAddDebt?.invoke(cust.id, amt, note)
                debtTarget = null
            }
        )
    }

    lastVersementReceipt?.let { receipt ->
        BackHandler { onDismissVersementReceipt() }
        val isDetteOp = receipt.operationType == "dette"
        val accentCol = if (isDetteOp) Rose500 else Emerald500
        Dialog(
            onDismissRequest = onDismissVersementReceipt,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .padding(16.dp)
                    .testTag("versement_receipt_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, accentCol)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDetteOp) "AVIS DE DETTE / CRÉDIT" else "REÇU DE VERSEMENT",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BannerGold,
                                    fontWeight = FontWeight.Black
                                )
                                Text("N° ${receipt.id} • ${receipt.date.take(10)}", style = MaterialTheme.typography.labelSmall, color = Cyan400, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onDismissVersementReceipt,
                                modifier = Modifier.height(40.dp).testTag("versement_close_btn"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }

                    Surface(shape = RoundedCornerShape(14.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Client : ${receipt.customerName}", style = MaterialTheme.typography.titleSmall, color = Slate100, fontWeight = FontWeight.Black)
                            if (receipt.customerTel.isNotBlank()) {
                                Text("Tél : ${receipt.customerTel}", style = MaterialTheme.typography.bodySmall, color = Slate400)
                            }
                            if (receipt.motif.isNotBlank()) {
                                Text("Note : ${receipt.motif}", style = MaterialTheme.typography.bodySmall, color = Cyan300, fontWeight = FontWeight.SemiBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ancien solde :", style = MaterialTheme.typography.bodySmall, color = Slate400)
                                Text(formatDa(receipt.ancienSolde), style = MaterialTheme.typography.bodyMedium, color = Slate100, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = if (isDetteOp) "Dette ajoutée :" else "Montant versé :",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDetteOp) Rose400 else Emerald300,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = (if (isDetteOp) "+" else "−") + formatDa(receipt.montant),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDetteOp) Rose400 else Emerald400,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Nouveau solde :", style = MaterialTheme.typography.bodyMedium, color = BannerGold, fontWeight = FontWeight.Bold)
                                Text(
                                    text = when {
                                        receipt.nouveauSolde > 0.01 -> "${formatDa(receipt.nouveauSolde)} (Dû)"
                                        receipt.nouveauSolde < -0.01 -> "+${formatDa(kotlin.math.abs(receipt.nouveauSolde))} (Avance)"
                                        else -> "0 DA (Soldé ✓)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        receipt.nouveauSolde > 0.01 -> Rose400
                                        receipt.nouveauSolde < -0.01 -> Cyan300
                                        else -> Emerald300
                                    },
                                    fontWeight = FontWeight.Black
                                )
                            }
                            if (receipt.settledInvoiceRefs.isNotEmpty()) {
                                Text(
                                    text = "Factures réglées (FIFO) : ${receipt.settledInvoiceRefs.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Cyan400,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val waMessage = remember(receipt, storeInfo) {
                        val nextSoldeStr = when {
                            receipt.nouveauSolde > 0.01 -> formatDa(receipt.nouveauSolde)
                            receipt.nouveauSolde < -0.01 -> "+${formatDa(kotlin.math.abs(receipt.nouveauSolde))} (Avance)"
                            else -> "0 DA (Soldé)"
                        }
                        buildString {
                            append("*${storeInfo.nom.ifBlank { "CASACERAM" }} — ${if (isDetteOp) "SUIVI SOLDE CLIENT" else "REÇU DE VERSEMENT"}*\n")
                            append("Réf : ${receipt.id} (${receipt.date.take(10)})\n")
                            append("Client : ${receipt.customerName}\n")
                            if (receipt.motif.isNotBlank()) append("Note : ${receipt.motif}\n")
                            append("Ancien solde : ${formatDa(receipt.ancienSolde)}\n")
                            append("${if (isDetteOp) "Crédit ajouté" else "Versement reçu"} : *${formatDa(receipt.montant)}*\n")
                            append("Nouveau solde : *$nextSoldeStr*")
                            if (receipt.settledInvoiceRefs.isNotEmpty()) {
                                append("\nFactures réglées : ${receipt.settledInvoiceRefs.joinToString(", ")}")
                            }
                            append("\nMerci pour votre confiance — ${storeInfo.tel.ifBlank { "0676754124" }}")
                        }
                    }

                    Button(
                        onClick = {
                            val targetPhone = receipt.customerTel.ifBlank { storeInfo.tel.ifBlank { "0676754124" } }
                            openWhatsApp(context, toDzWhatsAppDigits(targetPhone), waMessage)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("versement_whatsapp_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Envoyer Reçu par WhatsApp", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    deleteConfirmCustomer?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmCustomer = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate100,
            title = { Text("Supprimer ce client ?", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous supprimer \"${target.nom}\" définitivement ?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer?.invoke(target.id)
                        deleteConfirmCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                    modifier = Modifier.testTag("confirm_delete_customer_btn")
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmCustomer = null }) {
                    Text("Annuler", color = Slate400)
                }
            }
        )
    }

    if (showAddDialog || editingCustomer != null) {
        val editTarget = editingCustomer
        BackHandler {
            showAddDialog = false
            editingCustomer = null
        }
        var nom by remember(editTarget?.id) { mutableStateOf(editTarget?.nom ?: "") }
        var tel by remember(editTarget?.id) { mutableStateOf(editTarget?.tel ?: "") }
        var adr by remember(editTarget?.id) { mutableStateOf(editTarget?.adresse ?: "") }
        var tier by remember(editTarget?.id) { mutableStateOf(editTarget?.tier?.ifBlank { "Particulier" } ?: "Particulier") }
        var isFav by remember(editTarget?.id) { mutableStateOf(editTarget?.isFavorite ?: false) }
        Dialog(
            onDismissRequest = {
                showAddDialog = false
                editingCustomer = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (editTarget != null) "Modifier Client" else "Nouveau Client",
                                style = MaterialTheme.typography.titleLarge,
                                color = BannerGold,
                                fontWeight = FontWeight.Black
                            )
                            Button(
                                onClick = {
                                    showAddDialog = false
                                    editingCustomer = null
                                },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }
                    ClearableOutlinedTextField(value = nom, onValueChange = { nom = it }, label = { Text("Nom complet") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = tel, onValueChange = { tel = it }, label = { Text("Téléphone") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = adr, onValueChange = { adr = it }, label = { Text("Adresse") }, modifier = Modifier.fillMaxWidth())
                    Surface(
                        onClick = { isFav = !isFav },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFav) Amber950 else Slate850,
                        border = BorderStroke(1.dp, if (isFav) BannerGold else Slate700),
                        modifier = Modifier.fillMaxWidth().testTag("client_fav_toggle_dialog")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (isFav) BannerGold else Slate400
                            )
                            Text(
                                text = if (isFav) "Client Favori (affiché au panier)" else "Marquer comme Client Favori",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isFav) Amber300 else Slate100,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Tarif client :", style = MaterialTheme.typography.labelMedium, color = Slate400, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Particulier", "Maçon", "Revendeur").forEach { t ->
                                val active = tier == t
                                Surface(
                                    onClick = { tier = t },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) Amber950 else Slate850,
                                    border = BorderStroke(1.dp, if (active) Amber500 else Slate700),
                                    modifier = Modifier.weight(1f).testTag("client_tier_chip_$t")
                                ) {
                                    Text(
                                        text = t,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) Amber300 else Slate400,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (nom.isNotBlank()) {
                                val updated = if (editTarget != null) {
                                    editTarget.copy(
                                        nom = nom.trim(),
                                        tel = tel.trim(),
                                        adresse = adr.trim(),
                                        tier = tier,
                                        isFavorite = isFav
                                    )
                                } else {
                                    Customer(
                                        id = "c_${UUID.randomUUID().toString().take(6)}",
                                        nom = nom.trim(),
                                        tel = tel.trim(),
                                        adresse = adr.trim(),
                                        dette = 0.0,
                                        totalAchats = 0.0,
                                        tier = tier,
                                        isFavorite = isFav
                                    )
                                }
                                onSaveCustomer(updated)
                                showAddDialog = false
                                editingCustomer = null
                            }
                        },
                        enabled = nom.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) { Text(if (editTarget != null) "Enregistrer" else "Créer Client", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}

fun buildCreditReminderWhatsAppMessage(
    customer: Customer,
    unpaidInvoiceRefs: List<String>,
    storeInfo: StoreInfo
): String = buildString {
    appendLine("Salam *${customer.nom}*,")
    appendLine("Rappel amical de *${storeInfo.nom.ifBlank { "CASACERAM" }}* concernant votre solde crédit actuel : *${formatDa(customer.dette)}*.")
    if (unpaidInvoiceRefs.isNotEmpty()) {
        appendLine("Factures concernées : ${unpaidInvoiceRefs.joinToString(", ")}")
    }
    append("Merci de nous contacter au ${storeInfo.tel.ifBlank { "0676754124" }} pour le règlement. Baraka Allahou fikoum.")
}

@Composable
fun SuppliersScreen(
    suppliers: List<Supplier>,
    movements: List<SupplierMovement>,
    onSaveSupplier: (Supplier) -> Unit,
    onDeleteSupplier: ((String) -> Unit)? = null,
    onRecordVersement: (String, Double, String, String?) -> Unit,
    onRecordInvoice: (String, Double, String, String?) -> Unit,
    onRecordInvoiceWithPaid: ((String, Double, String, String?, Double) -> Unit)? = null,
    storeInfo: StoreInfo = PosSeeds.DEFAULT_STORE_INFO,
    lastSupplierReceipt: SupplierOperationReceipt? = null,
    onDismissSupplierReceipt: () -> Unit = {},
    onDownloadCumulativePdf: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var versementTarget by remember { mutableStateOf<Supplier?>(null) }
    var factureTarget by remember { mutableStateOf<Supplier?>(null) }
    var historyTarget by remember { mutableStateOf<Supplier?>(null) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var deleteConfirmSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var autoSharedReceiptId by remember { mutableStateOf<String?>(null) }

    // Automatically send PNG receipt to WhatsApp whenever a new Versement or Chargement is recorded
    LaunchedEffect(lastSupplierReceipt?.id) {
        val rec = lastSupplierReceipt ?: return@LaunchedEffect
        if (autoSharedReceiptId == rec.id) return@LaunchedEffect
        autoSharedReceiptId = rec.id
        val pngPath = rec.receiptPngPath
        if (!pngPath.isNullOrBlank()) {
            val f = File(pngPath)
            if (f.exists()) {
                SupplierStatementGenerator.shareSupplierReceiptPngToWhatsApp(context, f, storeInfo, rec)
            }
        }
    }

    val filtered = remember(suppliers, search) {
        val q = search.trim().lowercase()
        suppliers.filter { q.isEmpty() || it.nom.lowercase().contains(q) || it.usineRepresentee.lowercase().contains(q) }
    }

    val totalOwedByUs = remember(suppliers) { suppliers.filter { it.soldeDette > 0.01 }.sumOf { it.soldeDette } }
    val totalAdvances = remember(suppliers) { suppliers.filter { it.soldeDette < -0.01 }.sumOf { -it.soldeDette } }
    SuppliersScreenBody(
        suppliers = suppliers,
        filtered = filtered,
        movements = movements,
        search = search,
        onSearchChange = { search = it },
        totalOwedByUs = totalOwedByUs,
        totalAdvances = totalAdvances,
        onShowAddDialog = { showAddDialog = true },
        onDownloadCumulativePdf = onDownloadCumulativePdf,
        onVersement = { versementTarget = it },
        onFacture = { factureTarget = it },
        onHistory = { historyTarget = it },
        onEditSupplier = { editingSupplier = it },
        onDeleteSupplier = if (onDeleteSupplier != null) {
            { deleteConfirmSupplier = it }
        } else null,
        context = context
    )

    // Confirmation & Quick Re-share Dialog after Versement / Chargement
    lastSupplierReceipt?.let { rec ->
        BackHandler { onDismissSupplierReceipt() }
        val isVers = rec.type == "versement"
        val prevLabel = when {
            rec.ancienSolde < -0.01 -> "+${formatDa(-rec.ancienSolde)} (Avance)"
            rec.ancienSolde > 0.01 -> "-${formatDa(rec.ancienSolde)} (Dû)"
            else -> "0 DA (Soldé)"
        }
        val nextLabel = when {
            rec.nouveauSolde < -0.01 -> "+${formatDa(-rec.nouveauSolde)} (Avance)"
            rec.nouveauSolde > 0.01 -> "-${formatDa(rec.nouveauSolde)} (Dû)"
            else -> "0 DA (Soldé)"
        }
        Dialog(
            onDismissRequest = onDismissSupplierReceipt,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .padding(14.dp)
                    .testTag("supplier_receipt_dialog"),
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
                                Text(
                                    text = "${rec.supplierName} • Indépendant caisse",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400
                                )
                            }
                            Button(
                                onClick = onDismissSupplierReceipt,
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }

                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Montant :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                Text(formatDa(rec.montant), color = if (isVers) Emerald400 else Rose400, style = PosNumericTextStyle.copy(fontSize = 16.sp))
                            }
                            if (rec.paidNow > 0.01) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Payé immédiat :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                    Text(formatDa(rec.paidNow), color = Emerald400, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ancien solde :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                Text(prevLabel, color = Slate200, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Nouveau solde :", color = Slate400, style = MaterialTheme.typography.bodySmall)
                                Text(nextLabel, color = BannerGold, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
                            }
                            if (rec.note.isNotBlank()) {
                                Text("Note : ${rec.note}", color = Cyan300, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (!rec.receiptPngPath.isNullOrBlank()) {
                        Button(
                            onClick = {
                                val f = File(rec.receiptPngPath)
                                if (f.exists()) {
                                    SupplierStatementGenerator.shareSupplierReceiptPngToWhatsApp(context, f, storeInfo, rec)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supplier_receipt_wa_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Envoyer Photo PNG WhatsApp", fontWeight = FontWeight.Black)
                        }
                    }

                    Button(
                        onClick = {
                            val pdfFile = rec.cumulativePdfPath?.let { File(it) }?.takeIf { it.exists() }
                            if (pdfFile != null) {
                                SupplierStatementGenerator.shareOrOpenCumulativePdf(context, pdfFile)
                            } else {
                                onDownloadCumulativePdf?.invoke(null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supplier_receipt_pdf_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Télécharger / Ouvrir PDF Suivi Cumulatif", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }

    versementTarget?.let { sup ->
        SupplierMoveDialog(
            title = "Versement à ${sup.nom}",
            defaultMotif = "Versement acompte / solde fournisseur",
            initialAmount = 0.0,
            currentBalance = sup.soldeDette,
            isChargement = false,
            accentColor = Emerald500,
            onDismiss = { versementTarget = null },
            onConfirm = { amt, motif, ref, _ ->
                onRecordVersement(sup.id, amt, motif, ref)
                versementTarget = null
            }
        )
    }

    factureTarget?.let { sup ->
        SupplierMoveDialog(
            title = "Chargement — ${sup.nom}",
            defaultMotif = "Arrivée chargement carrelage",
            initialAmount = 0.0,
            currentBalance = sup.soldeDette,
            isChargement = true,
            accentColor = Rose500,
            onDismiss = { factureTarget = null },
            onConfirm = { amt, motif, ref, paidNow ->
                if (onRecordInvoiceWithPaid != null) {
                    onRecordInvoiceWithPaid(sup.id, amt, motif, ref, paidNow)
                } else {
                    onRecordInvoice(sup.id, amt, motif, ref)
                }
                factureTarget = null
            }
        )
    }

    historyTarget?.let { sup ->
        BackHandler { historyTarget = null }
        val supMovesChrono = movements.filter { it.supplierId == sup.id }.sortedBy { it.date }
        val netMoves = supMovesChrono.sumOf { if (it.type == "versement") -it.montant else it.montant }
        val openingDebt = kotlin.math.round((sup.soldeDette - netMoves) * 100.0) / 100.0
        var runningDebt = openingDebt
        val supMovesWithRunning = supMovesChrono.map { m ->
            runningDebt = kotlin.math.round((runningDebt + if (m.type == "versement") -m.montant else m.montant) * 100.0) / 100.0
            m to runningDebt
        }.reversed()
        val totalChargements = supMovesChrono.filter { it.type == "achat" }.sumOf { it.montant }.coerceAtLeast(sup.totalAchats)
        val totalVersements = supMovesChrono.filter { it.type == "versement" }.sumOf { it.montant }
        val histBalanceText = when {
            sup.soldeDette < -0.01 -> "Solde : +${formatDa(-sup.soldeDette)} (Avance)"
            sup.soldeDette > 0.01 -> "Solde : -${formatDa(sup.soldeDette)} (Dû)"
            else -> "Solde : 0 DA (Soldé)"
        }
        val histBalanceColor = if (sup.soldeDette > 0.01) Rose400 else Emerald300
        Dialog(onDismissRequest = { historyTarget = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 540.dp).padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sup.nom, style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sup.usineRepresentee.ifBlank { "Fournisseur" }, style = MaterialTheme.typography.labelSmall, color = Purple300)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        historyTarget = null
                                        editingSupplier = sup
                                    },
                                    modifier = Modifier.size(38.dp).testTag("supplier_edit_btn_${sup.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier fournisseur", tint = Cyan400, modifier = Modifier.size(19.dp))
                                }
                                if (onDeleteSupplier != null) {
                                    IconButton(
                                        onClick = {
                                            historyTarget = null
                                            deleteConfirmSupplier = sup
                                        },
                                        modifier = Modifier.size(38.dp).testTag("supplier_delete_btn_${sup.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Supprimer fournisseur", tint = Rose400, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Button(
                                    onClick = { historyTarget = null },
                                    modifier = Modifier.height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Slate800)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Chargements: ${formatDa(totalChargements)}", style = MaterialTheme.typography.labelMedium, color = Rose400, fontWeight = FontWeight.Bold)
                                Text("Versé: ${formatDa(totalVersements)}", style = MaterialTheme.typography.labelMedium, color = Emerald400, fontWeight = FontWeight.Bold)
                            }
                            Text(histBalanceText, style = MaterialTheme.typography.titleSmall, color = histBalanceColor, fontWeight = FontWeight.Black)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onDownloadCumulativePdf != null) {
                            Button(
                                onClick = { onDownloadCumulativePdf(sup.id) },
                                modifier = Modifier.weight(1f).height(42.dp).testTag("supplier_hist_pdf_btn_${sup.id}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF Relevé", fontWeight = FontWeight.Black)
                            }
                        }
                        if (sup.tel.isNotBlank()) {
                            OutlinedButton(
                                onClick = { openWhatsApp(context, toDzWhatsAppDigits(sup.tel), "Salam ${sup.nom}, CASACERAM.") },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.3.dp, Emerald500)
                            ) {
                                Text("WhatsApp", color = Emerald400, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    if (supMovesWithRunning.isEmpty()) {
                        Text("Aucun mouvement enregistré.", color = Slate400, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            supMovesWithRunning.forEach { (m, afterDebt) ->
                                val afterLabel = when {
                                    afterDebt > 0.01 -> "-${formatDa(afterDebt)}"
                                    afterDebt < -0.01 -> "+${formatDa(-afterDebt)}"
                                    else -> "0 DA"
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.motif, style = MaterialTheme.typography.bodySmall, color = Slate100, fontWeight = FontWeight.SemiBold)
                                            val refPart = m.pieceJointeRef?.takeIf { it.isNotBlank() }?.let { " • BL: $it" } ?: ""
                                            Text("${m.date.take(10)} • ${m.auteur}$refPart", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = (if (m.type == "versement") "+" else "-") + formatDa(m.montant),
                                                style = PosNumericTextStyle.copy(fontSize = 13.5.sp),
                                                color = if (m.type == "versement") Emerald400 else Rose400
                                            )
                                            Text(
                                                text = "Solde: $afterLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (afterDebt > 0.01) Rose400 else Emerald300,
                                                fontWeight = FontWeight.Bold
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
    }

    deleteConfirmSupplier?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSupplier = null },
            containerColor = Slate900,
            titleContentColor = OnDark,
            textContentColor = Slate100,
            title = { Text("Supprimer ce fournisseur ?", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous supprimer \"${target.nom}\" définitivement ?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSupplier?.invoke(target.id)
                        deleteConfirmSupplier = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                    modifier = Modifier.testTag("confirm_delete_supplier_btn")
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmSupplier = null }) {
                    Text("Annuler", color = Slate400)
                }
            }
        )
    }

    if (showAddDialog || editingSupplier != null) {
        val editTarget = editingSupplier
        BackHandler {
            showAddDialog = false
            editingSupplier = null
        }
        var nom by remember(editTarget?.id) { mutableStateOf(editTarget?.nom ?: "") }
        var usine by remember(editTarget?.id) { mutableStateOf(editTarget?.usineRepresentee ?: "") }
        var contact by remember(editTarget?.id) { mutableStateOf(editTarget?.contact ?: "") }
        var tel by remember(editTarget?.id) { mutableStateOf(editTarget?.tel ?: "") }
        Dialog(
            onDismissRequest = {
                showAddDialog = false
                editingSupplier = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 500.dp).padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                onClick = {
                                    showAddDialog = false
                                    editingSupplier = null
                                },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }
                    ClearableOutlinedTextField(value = nom, onValueChange = { nom = it }, label = { Text("Raison sociale") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = usine, onValueChange = { usine = it }, label = { Text("Usine représentée") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact") }, modifier = Modifier.fillMaxWidth())
                    ClearableOutlinedTextField(value = tel, onValueChange = { tel = it }, label = { Text("Téléphone") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (nom.isNotBlank()) {
                                val updated = if (editTarget != null) {
                                    editTarget.copy(
                                        nom = nom.trim(),
                                        contact = contact.trim(),
                                        tel = tel.trim(),
                                        usineRepresentee = usine.trim().ifBlank { "USINE" }
                                    )
                                } else {
                                    Supplier("f_${UUID.randomUUID().toString().take(6)}", nom.trim(), contact.trim(), tel.trim(), "", usine.trim().ifBlank { "USINE" }, 0.0, 0.0)
                                }
                                onSaveSupplier(updated)
                                showAddDialog = false
                                editingSupplier = null
                            }
                        },
                        enabled = nom.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) { Text(if (editTarget != null) "Enregistrer" else "Créer Fournisseur", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}

@Composable
fun NonImeAmountDialog(
    title: String,
    initialAmount: Double,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    BackHandler { onDismiss() }
    var amtStr by remember { mutableStateOf(if (initialAmount > 0) initialAmount.toInt().toString() else "0") }
    var isPristine by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Slate700)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                        ) { Text("FERMER", fontWeight = FontWeight.Black) }
                    }
                }
                NumericDisplayField(
                    label = "Montant (DA)",
                    value = amtStr,
                    isActive = true,
                    onSelect = {},
                    onClear = { amtStr = ""; isPristine = false },
                    suffix = "DA",
                    accentColor = accentColor
                )
                NonImeNumericKeypad(
                    onKeyPress = { key ->
                        val (next, nextPristine) = applyKeypadInput(amtStr, key, false, isPristine)
                        amtStr = next
                        isPristine = nextPristine
                    },
                    quickChips = listOf("+1000" to 1000.0, "+5000" to 5000.0, "+10000" to 10000.0),
                    onQuickDelta = { d -> amtStr = applyKeypadQuickDelta(amtStr, d, false); isPristine = false },
                    allowDecimal = false,
                    onValidate = {
                        val v = amtStr.toDoubleOrNull() ?: 0.0
                        if (v > 0) onConfirm(v)
                    },
                    validateLabel = "Valider",
                    accentColor = accentColor
                )
            }
        }
    }
}

@Composable
private fun SuppliersScreenBody(
    suppliers: List<Supplier>,
    filtered: List<Supplier>,
    movements: List<SupplierMovement>,
    search: String,
    onSearchChange: (String) -> Unit,
    totalOwedByUs: Double,
    totalAdvances: Double,
    onShowAddDialog: () -> Unit,
    onDownloadCumulativePdf: ((String?) -> Unit)? = null,
    onVersement: (Supplier) -> Unit,
    onFacture: (Supplier) -> Unit,
    onHistory: (Supplier) -> Unit,
    onEditSupplier: (Supplier) -> Unit,
    onDeleteSupplier: ((Supplier) -> Unit)? = null,
    context: android.content.Context
) {
    val paidBySupplier = remember(movements) {
        movements.filter { it.type == "versement" }
            .groupBy { it.supplierId }
            .mapValues { (_, list) -> list.sumOf { it.montant } }
    }
    Column(modifier = Modifier.fillMaxSize().background(Slate950)) {
        Surface(color = Navy950) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fournisseurs & Usines", style = MaterialTheme.typography.titleLarge, color = OnDark, fontWeight = FontWeight.Black)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Dû: ${formatDa(totalOwedByUs)}", style = MaterialTheme.typography.labelMedium, color = Rose400, fontWeight = FontWeight.Black)
                            if (totalAdvances > 0.01) {
                                Text("Avance: +${formatDa(totalAdvances)}", style = MaterialTheme.typography.labelMedium, color = Emerald400, fontWeight = FontWeight.Black)
                            }
                        }
                        Text(
                            text = "Compte indépendant de la caisse journalière",
                            style = MaterialTheme.typography.labelSmall,
                            color = Cyan400
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (onDownloadCumulativePdf != null) {
                            OutlinedButton(
                                onClick = { onDownloadCumulativePdf(null) },
                                modifier = Modifier.height(44.dp).testTag("suppliers_cumulative_pdf_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.3.dp, Cyan500),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Suivi", tint = Cyan400, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", color = Cyan400, fontWeight = FontWeight.Black)
                            }
                        }
                        Button(
                            onClick = onShowAddDialog,
                            modifier = Modifier.height(44.dp).testTag("suppliers_add_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Ajout", fontWeight = FontWeight.Black)
                        }
                    }
                }
                ClearableOutlinedTextField(
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Rechercher fournisseur ou usine...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Cyan400) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cols = if (maxWidth >= 640.dp) 3 else 2
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().testTag("suppliers_grid")
            ) {
                gridItems(filtered, key = { it.id }) { s ->
                    val isPositiveCredit = s.soldeDette < -0.01
                    val hasDebt = s.soldeDette > 0.01
                    val paidTotal = paidBySupplier[s.id] ?: (s.totalAchats - s.soldeDette).coerceAtLeast(0.0)
                    val badgeBg = when {
                        isPositiveCredit -> Emerald950
                        hasDebt -> Rose950
                        else -> Slate850
                    }
                    val badgeBorder = when {
                        isPositiveCredit -> Emerald500
                        hasDebt -> Rose500
                        else -> Slate700
                    }
                    val badgeTextColor = when {
                        isPositiveCredit -> Emerald300
                        hasDebt -> Rose400
                        else -> Emerald300
                    }
                    val badgeText = when {
                        isPositiveCredit -> "+${formatDa(-s.soldeDette)} (Avance)"
                        hasDebt -> "-${formatDa(s.soldeDette)} (Dû)"
                        else -> "0 DA (Soldé)"
                    }

                    Surface(
                        onClick = { onHistory(s) },
                        modifier = Modifier.fillMaxWidth().testTag("supplier_card_${s.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = Slate900,
                        border = BorderStroke(1.3.dp, if (hasDebt) Rose500.copy(alpha = 0.65f) else if (isPositiveCredit) Emerald500.copy(alpha = 0.65f) else Slate800),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (s.usineRepresentee.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = Purple950) {
                                        Text(
                                            text = s.usineRepresentee,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Purple300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onHistory(s) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = "Historique", tint = Cyan400, modifier = Modifier.size(17.dp))
                                }
                            }

                            Text(
                                text = s.nom,
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate100,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeBg,
                                border = BorderStroke(1.dp, badgeBorder),
                                modifier = Modifier.fillMaxWidth().testTag("supplier_balance_badge_${s.id}")
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeTextColor,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = "Chg: ${formatDa(s.totalAchats)} • Ver: ${formatDa(paidTotal)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Button(
                                    onClick = { onVersement(s) },
                                    modifier = Modifier.weight(1f).height(36.dp).testTag("supplier_versement_btn_${s.id}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                    contentPadding = PaddingValues(horizontal = 3.dp)
                                ) {
                                    Text("+ Vers.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                }
                                Button(
                                    onClick = { onFacture(s) },
                                    modifier = Modifier.weight(1f).height(36.dp).testTag("supplier_chargement_btn_${s.id}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark),
                                    contentPadding = PaddingValues(horizontal = 3.dp)
                                ) {
                                    Text("+ Chg.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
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
private fun SupplierMoveDialog(
    title: String,
    defaultMotif: String,
    initialAmount: Double,
    currentBalance: Double,
    isChargement: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, motif: String, ref: String?, paidNow: Double) -> Unit
) {
    BackHandler { onDismiss() }
    var amtStr by remember { mutableStateOf(if (initialAmount > 0) initialAmount.toInt().toString() else "0") }
    var paidStr by remember { mutableStateOf("0") }
    var editingPaid by remember { mutableStateOf(false) }
    var motif by remember { mutableStateOf(defaultMotif) }
    var ref by remember { mutableStateOf("") }
    var showKeypad by remember { mutableStateOf(true) }
    var isPristine by remember { mutableStateOf(true) }

    val amtVal = (amtStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val paidVal = if (isChargement) (paidStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) else 0.0
    val projectedDebt = if (isChargement) currentBalance + amtVal - paidVal else currentBalance - amtVal

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, Slate700)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = OnDark, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                        ) { Text("FERMER", fontWeight = FontWeight.Black) }
                    }
                }
                if (isChargement) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericDisplayField(
                            label = "Coût Chargement",
                            value = amtStr,
                            isActive = showKeypad && !editingPaid,
                            onSelect = { editingPaid = false; isPristine = true; showKeypad = true },
                            onClear = { amtStr = ""; isPristine = false },
                            suffix = "DA",
                            accentColor = accentColor,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        NumericDisplayField(
                            label = "Payé maintenant",
                            value = paidStr,
                            isActive = showKeypad && editingPaid,
                            onSelect = { editingPaid = true; isPristine = true; showKeypad = true },
                            onClear = { paidStr = ""; isPristine = false },
                            suffix = "DA",
                            accentColor = Emerald500,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    NumericDisplayField(
                        label = "Montant Versé (DA)",
                        value = amtStr,
                        isActive = showKeypad,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { amtStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = accentColor,
                        compact = true
                    )
                }

                // Live Preview of Resulting Balance (+Avance vs Reste dû)
                val projBg = when {
                    projectedDebt < -0.01 -> Emerald950
                    projectedDebt > 0.01 -> Rose950
                    else -> Slate850
                }
                val projFg = when {
                    projectedDebt < -0.01 -> Emerald300
                    projectedDebt > 0.01 -> Rose400
                    else -> Emerald300
                }
                val curLabel = when {
                    currentBalance < -0.01 -> "+${formatDa(-currentBalance)} (Avance)"
                    currentBalance > 0.01 -> "-${formatDa(currentBalance)} (Dû)"
                    else -> "0 DA (Soldé)"
                }
                val projLabel = when {
                    projectedDebt < -0.01 -> "+${formatDa(-projectedDebt)} (Avance)"
                    projectedDebt > 0.01 -> "-${formatDa(projectedDebt)} (Dû)"
                    else -> "0 DA (Soldé)"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = projBg,
                    border = BorderStroke(1.dp, projFg.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Ancien solde : $curLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Nouveau solde : $projLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = projFg,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                ClearableOutlinedTextField(
                    value = motif,
                    onValueChange = { motif = it },
                    label = { Text("Note / Détail chargement") },
                    autoClearValues = setOf(defaultMotif),
                    onDismissKeypad = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )
                ClearableOutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text("N° BL / Bon (optionnel)") },
                    onDismissKeypad = { showKeypad = false },
                    modifier = Modifier.fillMaxWidth()
                )
                AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                    NonImeNumericKeypad(
                        onKeyPress = { key ->
                            val cur = if (isChargement && editingPaid) paidStr else amtStr
                            val (next, nextPristine) = applyKeypadInput(cur, key, false, isPristine)
                            if (isChargement && editingPaid) paidStr = next else amtStr = next
                            isPristine = nextPristine
                        },
                        quickChips = listOf("+5000" to 5000.0, "+20000" to 20000.0, "+50000" to 50000.0),
                        onQuickDelta = { d ->
                            if (isChargement && editingPaid) {
                                paidStr = applyKeypadQuickDelta(paidStr, d, false)
                            } else {
                                amtStr = applyKeypadQuickDelta(amtStr, d, false)
                            }
                            isPristine = false
                        },
                        allowDecimal = false,
                        compact = true,
                        ultraCompact = true,
                        onValidate = null,
                        accentColor = accentColor
                    )
                }
                Button(
                    onClick = {
                        if (amtVal > 0) {
                            onConfirm(amtVal, motif.ifBlank { defaultMotif }, ref.takeIf { it.isNotBlank() }, paidVal)
                        }
                    },
                    enabled = amtVal > 0.0,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supplier_move_save_btn"),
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
private fun CustomerBalanceOperationDialog(
    customer: Customer,
    currentSolde: Double,
    isVersement: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String) -> Unit
) {
    BackHandler { onDismiss() }
    val accentColor = if (isVersement) Emerald500 else Rose500
    var amtStr by remember(customer.id, isVersement) {
        mutableStateOf(
            if (isVersement && currentSolde > 0.01) currentSolde.toLong().toString() else ""
        )
    }
    var isPristine by remember { mutableStateOf(true) }
    var showKeypad by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }

    val amtVal = amtStr.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val projectedSolde = if (isVersement) currentSolde - amtVal else currentSolde + amtVal

    fun formatSigned(s: Double): String = when {
        s > 0.01 -> "${formatDa(s)} (Dû)"
        s < -0.01 -> "+${formatDa(kotlin.math.abs(s))} (Avance)"
        else -> "0 DA (Soldé)"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(14.dp)
                .testTag(if (isVersement) "customer_versement_dialog" else "customer_dette_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate900,
            border = BorderStroke(1.5.dp, accentColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVersement) "Versement Client" else "Ajouter Dette / Crédit",
                                style = MaterialTheme.typography.titleMedium,
                                color = BannerGold,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = customer.nom,
                                style = MaterialTheme.typography.labelSmall,
                                color = Cyan400,
                                fontWeight = FontWeight.Bold
                            )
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

                NumericDisplayField(
                    label = if (isVersement) "Montant Versé (DA)" else "Montant Dette / Crédit (DA)",
                    value = amtStr,
                    isActive = showKeypad,
                    onSelect = { isPristine = true; showKeypad = true },
                    onClear = { amtStr = ""; isPristine = false },
                    suffix = "DA",
                    accentColor = accentColor,
                    compact = true
                )

                ClearableOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isVersement) "Note / Motif (optionnel)" else "Motif de la dette (ex: ancien solde, marchandise...)") },
                    modifier = Modifier.fillMaxWidth().testTag("customer_op_note_input")
                )

                val projColor = when {
                    projectedSolde > 0.01 -> Rose400
                    projectedSolde < -0.01 -> Cyan300
                    else -> Emerald300
                }
                val projBg = when {
                    projectedSolde > 0.01 -> Rose950
                    projectedSolde < -0.01 -> Cyan950
                    else -> Emerald950
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = projBg,
                    border = BorderStroke(1.dp, projColor.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Ancien solde : ${formatSigned(currentSolde)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Nouveau solde : ${formatSigned(projectedSolde)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = projColor,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                    NonImeNumericKeypad(
                        onKeyPress = { key ->
                            val (nextVal, nextPristine) = applyKeypadInput(
                                current = amtStr,
                                key = key,
                                allowDecimal = false,
                                isPristine = isPristine
                            )
                            amtStr = nextVal
                            isPristine = nextPristine
                        },
                        onQuickDelta = { delta ->
                            amtStr = applyKeypadQuickDelta(amtStr, delta, allowDecimal = false)
                            isPristine = false
                        },
                        allowDecimal = false,
                        ultraCompact = true,
                        onValidate = null,
                        accentColor = accentColor
                    )
                }

                Button(
                    onClick = {
                        if (amtVal > 0.0) {
                            onConfirm(amtVal, note.trim())
                        }
                    },
                    enabled = amtVal > 0.0,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("customer_op_confirm_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = OnDark)
                ) {
                    Text(
                        text = if (isVersement) "Valider Versement" else "Enregistrer Dette",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

