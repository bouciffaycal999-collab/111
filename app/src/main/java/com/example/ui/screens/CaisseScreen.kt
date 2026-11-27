// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CaisseMovement
import com.example.data.model.DailyCaisseCount
import com.example.data.model.PosSeeds
import com.example.data.model.formatDa
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.NonImeNumericKeypad
import com.example.ui.components.NumericDisplayField
import com.example.ui.components.applyKeypadInput
import com.example.ui.components.applyKeypadQuickDelta
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.BannerEmerald
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.PosNumericTextStyle
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaisseScreen(
    movements: List<CaisseMovement>,
    dailyCounts: List<DailyCaisseCount>,
    activeStore: String,
    onAddMovement: (type: String, motif: String, montant: Double) -> Unit,
    onSaveDailyCount: (Double, Double, Double, Double, Double, Double, String) -> Unit
) {
    val context = LocalContext.current
    var showMoveType by remember { mutableStateOf<String?>(null) }
    var showPointageDialog by remember { mutableStateOf(false) }

    val solde = remember(movements) { movements.sumOf { if (it.type == "entree") it.montant else -it.montant } }
    val todayPrefix = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayMoves = remember(movements) { movements.filter { it.date.startsWith(todayPrefix) } }

    Column(modifier = Modifier.fillMaxSize().background(Slate950)) {
        Surface(color = Navy950) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Caisse & Trésorerie",
                            style = MaterialTheme.typography.titleLarge,
                            color = OnDark,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Solde Actuel : ${formatDa(solde)}",
                            style = PosNumericTextStyle.copy(fontSize = 18.sp),
                            color = BannerEmerald
                        )
                    }
                    Button(
                        onClick = { showPointageDialog = true },
                        modifier = Modifier.height(48.dp).testTag("caisse_pointage_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pointage", fontWeight = FontWeight.Black)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showMoveType = "entree" },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("caisse_entree_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Entrée", fontWeight = FontWeight.Black)
                    }
                    Button(
                        onClick = { showMoveType = "sortie" },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("caisse_sortie_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dépense / Sortie", fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (dailyCounts.isNotEmpty()) {
                item {
                    val last = dailyCounts.first()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Slate900,
                        border = BorderStroke(1.5.dp, Amber500)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Dernier Pointage (${last.date.take(10)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Amber400,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "Compté: ${formatDa(last.compteReel)} • Théorique: ${formatDa(last.theorique)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate100
                                )
                            }
                            Text(
                                text = "Écart: ${formatDa(last.ecart)}",
                                color = if (kotlin.math.abs(last.ecart) < 1.0) Emerald400 else Rose400,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            items(movements, key = { it.id }) { m ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Slate900,
                    border = BorderStroke(1.dp, Slate800)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                m.motif,
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate100,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${m.date.take(16).replace('T', ' ')} • ${m.auteur}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        Text(
                            text = (if (m.type == "entree") "+" else "-") + formatDa(m.montant),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (m.type == "entree") Emerald400 else Rose400,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }

    showMoveType?.let { type ->
        BackHandler { showMoveType = null }
        val defaultMotif = if (type == "entree") "Apport Caisse" else "Dépense magasin"
        var amtStr by remember { mutableStateOf("0") }
        var motif by remember { mutableStateOf(defaultMotif) }
        var showKeypad by remember { mutableStateOf(true) }
        var isPristine by remember { mutableStateOf(true) }
        Dialog(
            onDismissRequest = { showMoveType = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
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
                                text = if (type == "entree") "Nouvelle Entrée" else "Nouvelle Dépense",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (type == "entree") BannerEmerald else BannerGold,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showMoveType = null },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }
                    NumericDisplayField(
                        label = "Montant (DA)",
                        value = amtStr,
                        isActive = showKeypad,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { amtStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = if (type == "entree") Emerald500 else Rose500
                    )
                    ClearableOutlinedTextField(
                        value = motif,
                        onValueChange = { motif = it },
                        label = { Text("Motif") },
                        autoClearValues = setOf("Apport Caisse", "Dépense magasin"),
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                    AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                        NonImeNumericKeypad(
                            onKeyPress = { k ->
                                val (n, p) = applyKeypadInput(amtStr, k, false, isPristine)
                                amtStr = n; isPristine = p
                            },
                            quickChips = listOf("+500" to 500.0, "+2000" to 2000.0, "+5000" to 5000.0),
                            onQuickDelta = { d ->
                                amtStr = applyKeypadQuickDelta(amtStr, d, false)
                                isPristine = false
                            },
                            allowDecimal = false,
                            onValidate = {
                                val v = amtStr.toDoubleOrNull() ?: 0.0
                                val finalMotif = motif.trim().ifBlank { defaultMotif }
                                if (v > 0) {
                                    onAddMovement(type, finalMotif, v)
                                    showMoveType = null
                                }
                            },
                            accentColor = if (type == "entree") Emerald500 else Rose500
                        )
                    }
                }
            }
        }
    }

    if (showPointageDialog) {
        BackHandler { showPointageDialog = false }
        val ventesJour = todayMoves.filter { it.type == "entree" && it.referenceFacture != null }.sumOf { it.montant }
        val entreesDiv = todayMoves.filter { it.type == "entree" && it.referenceFacture == null }.sumOf { it.montant }
        val sortiesJour = todayMoves.filter { it.type == "sortie" }.sumOf { it.montant }
        val fondOuverture = (solde - ventesJour - entreesDiv + sortiesJour).coerceAtLeast(0.0)
        var compteStr by remember { mutableStateOf(solde.coerceAtLeast(0.0).toInt().toString()) }
        var notes by remember { mutableStateOf("") }
        var showKeypad by remember { mutableStateOf(true) }
        var isPristine by remember { mutableStateOf(true) }
        val compteReel = compteStr.toDoubleOrNull() ?: 0.0
        val ecart = compteReel - solde

        Dialog(
            onDismissRequest = { showPointageDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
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
                                "Pointage ($activeStore)",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnDark,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showPointageDialog = false },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Slate800)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "Solde Théorique : ${formatDa(solde)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Cyan400,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "Ouverture : ${formatDa(fondOuverture)} • Ventes : +${formatDa(ventesJour)} • Divers : +${formatDa(entreesDiv)} • Sorties : -${formatDa(sortiesJour)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                    }
                    NumericDisplayField(
                        label = "Montant Compté Réel",
                        value = compteStr,
                        isActive = showKeypad,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { compteStr = ""; isPristine = false },
                        suffix = "DA",
                        accentColor = Emerald500
                    )
                    Text(
                        "Écart : ${formatDa(ecart)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (kotlin.math.abs(ecart) < 1.0) Emerald400 else Rose400,
                        fontWeight = FontWeight.Black
                    )
                    ClearableOutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes clôture") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                    AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                        NonImeNumericKeypad(
                            onKeyPress = { k ->
                                val (n, p) = applyKeypadInput(compteStr, k, false, isPristine)
                                compteStr = n; isPristine = p
                            },
                            allowDecimal = false,
                            onValidate = {
                                onSaveDailyCount(
                                    fondOuverture,
                                    ventesJour,
                                    entreesDiv,
                                    sortiesJour,
                                    solde,
                                    compteReel,
                                    notes
                                )
                                showPointageDialog = false
                            },
                            validateLabel = "Clôturer Caisse",
                            accentColor = Emerald500
                        )
                    }
                    Button(
                        onClick = {
                            val msg = "💰 *CLÔTURE CAISSE $activeStore — CASACERAM*\n" +
                                "Ouverture: ${formatDa(fondOuverture)}\n" +
                                "Ventes Jour: ${formatDa(ventesJour)}\n" +
                                "Sorties: ${formatDa(sortiesJour)}\n" +
                                "Théorique: ${formatDa(solde)}\n" +
                                "Compté: ${formatDa(compteReel)}\n" +
                                "Écart: ${formatDa(ecart)}"
                            openWhatsApp(context, PosSeeds.WHATSAPP_MANAGEMENT, msg)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Envoyer Bilan Direction (WA)", fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
