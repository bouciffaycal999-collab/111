package com.casaceram.clients.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.casaceram.clients.data.ClientAppSettings
import com.casaceram.clients.data.ClientFilter
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.ClientOperationSummary
import com.casaceram.clients.data.ClientSort
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.data.formatClientBalance
import com.casaceram.clients.data.formatDa
import com.casaceram.clients.ui.components.ClientEditorDialog
import com.casaceram.clients.ui.components.ClientHistoryDialog
import com.casaceram.clients.ui.components.ClientMoveDialog
import com.casaceram.clients.ui.components.ClientOperationResultDialog
import com.casaceram.clients.ui.components.ClientTextField
import com.casaceram.clients.ui.theme.Amber500
import com.casaceram.clients.ui.theme.Amber950
import com.casaceram.clients.ui.theme.CanvasGradient
import com.casaceram.clients.ui.theme.Coral400
import com.casaceram.clients.ui.theme.Coral500
import com.casaceram.clients.ui.theme.Coral950
import com.casaceram.clients.ui.theme.Emerald500
import com.casaceram.clients.ui.theme.Emerald950
import com.casaceram.clients.ui.theme.GoldBanner
import com.casaceram.clients.ui.theme.Mint300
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
import kotlin.math.abs

@Composable
fun ClientsHomeScreen(
    clients: List<CreditClient>,
    movements: List<ClientMovement>,
    settings: ClientAppSettings,
    lastOperation: ClientOperationSummary?,
    onSaveClient: (CreditClient) -> Unit,
    onDeleteClient: (String) -> Unit,
    onRecordVersement: (String, Double, String, String?, Uri?) -> Unit,
    onRecordBon: (String, Double, String, String?, Double, Uri?) -> Unit,
    onDeleteMovement: (String) -> Unit,
    onDismissOperation: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClientFilter.ALL) }
    var sort by remember { mutableStateOf(ClientSort.CREDIT_DESC) }
    var versementTarget by remember { mutableStateOf<CreditClient?>(null) }
    var bonTarget by remember { mutableStateOf<CreditClient?>(null) }
    var historyTargetId by remember { mutableStateOf<String?>(null) }
    var editingClient by remember { mutableStateOf<CreditClient?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CreditClient?>(null) }

    val lastMoveByClient = remember(movements) {
        movements.groupBy { it.clientId }.mapValues { (_, list) -> list.maxOfOrNull { it.date } ?: "" }
    }
    val paidByClient = remember(movements) {
        movements.filter { it.type == "versement" }
            .groupBy { it.clientId }
            .mapValues { (_, list) -> list.sumOf { it.montant } }
    }
    val photoCountByClient = remember(movements) {
        movements.filter { !it.photoPath.isNullOrBlank() }
            .groupingBy { it.clientId }
            .eachCount()
    }

    val filtered = remember(clients, search, filter, sort, lastMoveByClient) {
        val q = search.trim().lowercase()
        val base = clients.filter { c ->
            val matchQ = q.isEmpty() ||
                c.nom.lowercase().contains(q) ||
                c.chantier.lowercase().contains(q) ||
                c.contact.lowercase().contains(q) ||
                c.contact2.lowercase().contains(q) ||
                c.contact3.lowercase().contains(q) ||
                c.tel.contains(q) ||
                c.tel2.contains(q) ||
                c.tel3.contains(q)
            val matchF = when (filter) {
                ClientFilter.ALL -> true
                ClientFilter.CREDIT -> c.soldeCredit > 0.01
                ClientFilter.ADVANCE -> c.soldeCredit < -0.01
                ClientFilter.SETTLED -> abs(c.soldeCredit) <= 0.01
            }
            matchQ && matchF
        }
        when (sort) {
            ClientSort.CREDIT_DESC -> base.sortedByDescending { it.soldeCredit }
            ClientSort.NAME_ASC -> base.sortedBy { it.nom.lowercase() }
            ClientSort.RECENT -> base.sortedByDescending { lastMoveByClient[it.id] ?: "" }
        }
    }

    val totalCredits = remember(clients) { clients.filter { it.soldeCredit > 0.01 }.sumOf { it.soldeCredit } }
    val totalAdvances = remember(clients) { clients.filter { it.soldeCredit < -0.01 }.sumOf { abs(it.soldeCredit) } }
    val totalEncaisse = remember(movements) { movements.filter { it.type == "versement" }.sumOf { it.montant } }

    Column(modifier = Modifier.fillMaxSize().background(CanvasGradient)) {
        // KPI + Search + Filter Strip
        Surface(color = TealDeep950.copy(alpha = 0.9f)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClientKpiCard("CRÉDITS DUS", formatDa(totalCredits), Coral400, Coral950, Modifier.weight(1f))
                    ClientKpiCard("AVANCES CLIENTS", "+${formatDa(totalAdvances)}", Mint300, Emerald950, Modifier.weight(1f))
                    ClientKpiCard("TOTAL ENCAISSÉ", formatDa(totalEncaisse), Sky300, TealElevated, Modifier.weight(1f))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClientTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Chercher client, chantier, tél...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Sky400) },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.height(52.dp).testTag("home_add_client_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                        contentPadding = PaddingValues(horizontal = 13.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Client", fontWeight = FontWeight.Black)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClientFilter.entries.forEach { f ->
                        val active = filter == f
                        Surface(
                            onClick = { filter = f },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) Amber950 else TealCard,
                            border = BorderStroke(1.dp, if (active) GoldBanner else TealBorder)
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) GoldBanner else TextMuted,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        onClick = {
                            val entries = ClientSort.entries
                            sort = entries[(entries.indexOf(sort) + 1) % entries.size]
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = TealElevated,
                        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "Tri : ${sort.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TealDeep900,
                    border = BorderStroke(1.2.dp, TealBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, tint = GoldBanner, modifier = Modifier.size(44.dp))
                        Text(
                            text = if (clients.isEmpty()) "Votre Carnet Privé Clients est prêt" else "Aucun client trouvé",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (clients.isEmpty()) {
                                "Ajoutez vos clients crédit & avances, enregistrez chaque Bon avec photo, suivez le solde restant et imprimez un reçu si besoin."
                            } else {
                                "Essayez un autre filtre ou mot-clé."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (clients.isEmpty()) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajouter mon 1er Client", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val cols = if (maxWidth >= 640.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().testTag("clients_grid")
                ) {
                    items(filtered, key = { it.id }) { c ->
                        val isAdvance = c.soldeCredit < -0.01
                        val hasCredit = c.soldeCredit > 0.01
                        val paidTotal = paidByClient[c.id] ?: (c.totalMarchandise - c.soldeCredit).coerceAtLeast(0.0)
                        val photos = photoCountByClient[c.id] ?: 0
                        val badgeBg = when {
                            isAdvance -> Emerald950
                            hasCredit -> Coral950
                            else -> TealCard
                        }
                        val badgeBorder = when {
                            isAdvance -> Emerald500
                            hasCredit -> Coral500
                            else -> TealBorder
                        }
                        val badgeFg = if (hasCredit) Coral400 else Mint300

                        Surface(
                            onClick = { historyTargetId = c.id },
                            modifier = Modifier.fillMaxWidth().testTag("client_card_${c.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = TealDeep900,
                            border = BorderStroke(
                                1.3.dp,
                                if (hasCredit) Coral500.copy(alpha = 0.7f) else if (isAdvance) Emerald500.copy(alpha = 0.7f) else TealBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = TealElevated) {
                                        Text(
                                            text = buildString {
                                                append(c.chantier.ifBlank { "CLIENT" }.take(12))
                                                if (photos > 0) append(" • 📷$photos")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Sky300,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(onClick = { historyTargetId = c.id }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.History, contentDescription = "Historique", tint = GoldBanner, modifier = Modifier.size(17.dp))
                                    }
                                }

                                Text(
                                    text = c.nom,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg,
                                    border = BorderStroke(1.dp, badgeBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formatClientBalance(c.soldeCredit),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeFg,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Text(
                                    text = "Bons: ${formatDa(c.totalMarchandise)} • Ver: ${formatDa(paidTotal)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Button(
                                        onClick = { versementTarget = c },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 3.dp)
                                    ) {
                                        Text("+ Vers.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { bonTarget = c },
                                        modifier = Modifier.weight(1f).height(38.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                                        contentPadding = PaddingValues(horizontal = 3.dp)
                                    ) {
                                        Text("+ Bon", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    versementTarget?.let { cli ->
        ClientMoveDialog(
            title = "Versement / Avance — ${cli.nom}",
            defaultMotif = "Versement / Avance client",
            currentBalance = cli.soldeCredit,
            isBonMarchandise = false,
            accentColor = Emerald500,
            onDismiss = { versementTarget = null },
            onConfirm = { amt, motif, bonRef, _, photoUri ->
                onRecordVersement(cli.id, amt, motif, bonRef, photoUri)
                versementTarget = null
            }
        )
    }

    bonTarget?.let { cli ->
        ClientMoveDialog(
            title = "Bon Marchandise — ${cli.nom}",
            defaultMotif = "Bon marchandise (Carrelage)",
            currentBalance = cli.soldeCredit,
            isBonMarchandise = true,
            accentColor = Coral500,
            onDismiss = { bonTarget = null },
            onConfirm = { amt, motif, bonRef, paidNow, photoUri ->
                onRecordBon(cli.id, amt, motif, bonRef, paidNow, photoUri)
                bonTarget = null
            }
        )
    }

    val liveHistoryClient = remember(historyTargetId, clients) {
        historyTargetId?.let { id -> clients.find { it.id == id } }
    }
    liveHistoryClient?.let { cli ->
        ClientHistoryDialog(
            client = cli,
            movements = movements,
            settings = settings,
            onDismiss = { historyTargetId = null },
            onEdit = {
                historyTargetId = null
                editingClient = cli
            },
            onDeleteClient = {
                historyTargetId = null
                deleteTarget = cli
            },
            onDeleteMovement = onDeleteMovement
        )
    }

    if (showAddDialog || editingClient != null) {
        ClientEditorDialog(
            editTarget = editingClient,
            onDismiss = {
                showAddDialog = false
                editingClient = null
            },
            onSave = { saved ->
                onSaveClient(saved)
                showAddDialog = false
                editingClient = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = TealDeep900,
            titleContentColor = OnDark,
            textContentColor = TextSecondary,
            title = { Text("Supprimer ce client ?", fontWeight = FontWeight.Black) },
            text = { Text("Voulez-vous supprimer « ${target.nom} », son historique et ses photos de bons définitivement ?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteClient(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark)
                ) { Text("Supprimer", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Annuler", color = TextMuted) }
            }
        )
    }

    lastOperation?.let { op ->
        ClientOperationResultDialog(
            summary = op,
            settings = settings,
            onDismiss = onDismissOperation
        )
    }
}

@Composable
private fun ClientKpiCard(
    label: String,
    value: String,
    valueColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, valueColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted, fontWeight = FontWeight.Black, maxLines = 1)
            Text(value, style = NumericTextStyle.copy(fontSize = 13.sp), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
