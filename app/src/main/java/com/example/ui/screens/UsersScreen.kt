// Casaceram POS
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EffectivePermissions
import com.example.data.model.PosSeeds
import com.example.data.model.RolePolicy
import com.example.data.model.StaffUser
import com.example.ui.components.ClearableOutlinedTextField
import com.example.ui.components.NonImeNumericKeypad
import com.example.ui.components.NumericDisplayField
import com.example.ui.components.applyKeypadInput
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.BannerGold
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import java.util.UUID

@Composable
fun UsersScreen(
    users: List<StaffUser>,
    currentUser: StaffUser?,
    rolePolicies: List<RolePolicy> = PosSeeds.DEFAULT_ROLE_POLICIES,
    effectivePermissions: EffectivePermissions = PosSeeds.resolveEffectivePermissions(currentUser, rolePolicies),
    onSaveUser: (StaffUser) -> Unit,
    onDeleteUser: (String) -> Unit,
    onSaveRolePolicy: (RolePolicy) -> Unit = {}
) {
    var editingUser by remember { mutableStateOf<StaffUser?>(null) }
    var editingPolicy by remember { mutableStateOf<RolePolicy?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val orderedPolicies = remember(rolePolicies) {
        val map = rolePolicies.associateBy { it.roleId }
        PosSeeds.VALID_ROLES.map { rid -> map[rid] ?: PosSeeds.defaultPolicyForRole(rid) }
    }

    Column(modifier = Modifier.fillMaxSize().background(Slate950)) {
        Surface(color = Navy950) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Gestion Équipe & Rôles",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnDark,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "${users.size} comptes • ${orderedPolicies.size} rôles Firestore (Admin / Manager / Seller)",
                        style = MaterialTheme.typography.bodySmall,
                        color = BannerGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (effectivePermissions.canManageUsers) {
                    Button(
                        onClick = { showCreate = true },
                        modifier = Modifier.height(48.dp).testTag("users_add_profile_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Profil", fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text(
                    "Règles de Rôles Cloud (Firestore role_policies)",
                    style = MaterialTheme.typography.titleSmall,
                    color = Amber400,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(orderedPolicies, key = { "policy_${it.roleId}" }) { policy ->
                val badgeColor = when (policy.roleId) {
                    "admin" -> Amber400
                    "gerant" -> Cyan400
                    else -> Slate400
                }
                ElevatedCard(
                    modifier = Modifier.testTag("role_policy_card_${policy.roleId}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = policy.displayName.ifBlank { policy.roleId.uppercase() },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Black
                                )
                                if (policy.description.isNotBlank()) {
                                    Text(
                                        text = policy.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate400
                                    )
                                }
                            }
                            if (policy.roleId != "admin" && effectivePermissions.canManageUsers) {
                                OutlinedButton(
                                    onClick = { editingPolicy = policy },
                                    modifier = Modifier.height(40.dp).testTag("edit_policy_btn_${policy.roleId}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, Cyan500)
                                ) { Text("Règles", color = Cyan400, fontWeight = FontWeight.Black) }
                            } else if (policy.roleId == "admin") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Navy950,
                                    border = BorderStroke(1.dp, Amber500.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "Complet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BannerGold,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Prix Achat: ${if (policy.canViewPrixAchat) "Visible" else "Masqué"} • Modif Tarifs: ${if (policy.canModifyPrices) "Autorisée" else "Verrouillée"} • Stock: ${if (policy.canModifyStock) "Modifiable" else "Lecture seule"} • Caisse: ${if (policy.canViewCaisse) "Oui" else "Non"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate100,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Comptes Utilisateurs (${users.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Cyan400,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            items(users, key = { it.id }) { u ->
                val resolved = PosSeeds.resolveEffectivePermissions(u, orderedPolicies)
                val roleLabel = when (u.role) {
                    "admin" -> "Admin"
                    "gerant" -> "Manager (Owner & Gérant)"
                    else -> "Seller (Vendeur)"
                }
                ElevatedCard(
                    modifier = Modifier.testTag("staff_card_${u.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Slate900),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(u.name, style = MaterialTheme.typography.titleMedium, color = Slate100, fontWeight = FontWeight.Black)
                            Text(
                                text = "$roleLabel • ${u.magasin} • PIN: ${u.pin}" + if (u.phone.isNotBlank()) " • Tél: ${u.phone}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Cyan400,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Stock: ${if (resolved.canModifyStock) "Modif" else "Lecture"} • Prix Achat: ${if (resolved.canViewPrixAchat) "Visible" else "Masqué"} • Tarifs: ${if (resolved.canModifyPrices) "Libre" else "Verrouillés"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        if (effectivePermissions.canManageUsers) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { editingUser = u },
                                    modifier = Modifier.height(44.dp).testTag("edit_user_btn_${u.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, Amber500)
                                ) { Text("Éditer", color = Amber400, fontWeight = FontWeight.Black) }
                                if (u.id != currentUser?.id && u.id != "u_kader") {
                                    IconButton(onClick = { onDeleteUser(u.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Default.Delete, contentDescription = "Supprimer", tint = Rose500)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPolicy?.let { pol ->
        BackHandler { editingPolicy = null }
        var pViewCost by remember(pol) { mutableStateOf(pol.canViewPrixAchat) }
        var pModifyPrices by remember(pol) { mutableStateOf(pol.canModifyPrices) }
        var pModifyStock by remember(pol) { mutableStateOf(pol.canModifyStock) }
        var pEditInvoices by remember(pol) { mutableStateOf(pol.canEditInvoices) }
        var pDeleteInvoices by remember(pol) { mutableStateOf(pol.canDeleteInvoices) }
        var pViewCaisse by remember(pol) { mutableStateOf(pol.canViewCaisse) }
        var pViewSuppliers by remember(pol) { mutableStateOf(pol.canViewSuppliers) }

        Dialog(onDismissRequest = { editingPolicy = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Règles : ${pol.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BannerGold,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { editingPolicy = null },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }

                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Voir Prix d'Achat & Marges", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pViewCost, onCheckedChange = { pViewCost = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Modifier Prix / m² & Remises", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pModifyPrices, onCheckedChange = { pModifyPrices = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Modifier Stock & Catalogue", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pModifyStock, onCheckedChange = { pModifyStock = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Modifier Factures (alerte)", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pEditInvoices, onCheckedChange = { pEditInvoices = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Supprimer Factures", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pDeleteInvoices, onCheckedChange = { pDeleteInvoices = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Accès Caisse & Stats", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pViewCaisse, onCheckedChange = { pViewCaisse = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Accès Usines & Fournisseurs", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = pViewSuppliers, onCheckedChange = { pViewSuppliers = it })
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val nextTabs = buildList {
                                addAll(listOf("pos", "stock", "invoices", "customers", "calculator"))
                                if (pViewCaisse || pViewCost) add("dashboard")
                                if (pViewSuppliers) add("suppliers")
                                if (pViewCaisse) add("caisse")
                                if (pModifyStock || pol.roleId == "gerant") add("settings")
                            }.distinct()
                            onSaveRolePolicy(
                                pol.copy(
                                    canViewPrixAchat = pViewCost,
                                    canModifyPrices = pModifyPrices,
                                    canModifyStock = pModifyStock,
                                    canEditInvoices = pEditInvoices,
                                    canDeleteInvoices = pDeleteInvoices,
                                    canViewSuppliers = pViewSuppliers,
                                    canViewCaisse = pViewCaisse,
                                    allowedTabs = nextTabs
                                )
                            )
                            editingPolicy = null
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_role_policy_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) { Text("Enregistrer Règles Firestore", fontWeight = FontWeight.Black) }
                }
            }
        }
    }

    if (showCreate || editingUser != null) {
        BackHandler { showCreate = false; editingUser = null }
        val init = editingUser
        var name by remember(init) { mutableStateOf(init?.name ?: "") }
        var phone by remember(init) { mutableStateOf(init?.phone ?: "") }
        var pinStr by remember(init) { mutableStateOf(init?.pin ?: "0000") }
        var role by remember(init) { mutableStateOf(init?.role ?: "vendeur") }
        var magasin by remember(init) { mutableStateOf(init?.magasin ?: "Depot Remchi") }
        val defaultPolicy = orderedPolicies.find { it.roleId == role } ?: PosSeeds.defaultPolicyForRole(role)
        var canViewPrixAchat by remember(init) { mutableStateOf(init?.canViewPrixAchat ?: defaultPolicy.canViewPrixAchat) }
        var canModifyPrices by remember(init) { mutableStateOf(init?.canModifyPrices ?: defaultPolicy.canModifyPrices) }
        var canEditInvoices by remember(init) { mutableStateOf(init?.canEditInvoices ?: defaultPolicy.canEditInvoices) }
        var canModifyStock by remember(init) { mutableStateOf(init?.canModifyStock ?: defaultPolicy.canModifyStock) }
        var canViewCaisse by remember(init) { mutableStateOf(init?.canViewCaisse ?: defaultPolicy.canViewCaisse) }
        var canDeleteInvoices by remember(init) { mutableStateOf(init?.canDeleteInvoices ?: defaultPolicy.canDeleteInvoices) }
        var showKeypad by remember { mutableStateOf(false) }
        var isPristine by remember { mutableStateOf(true) }

        Dialog(onDismissRequest = { showCreate = false; editingUser = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = Navy950) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (init == null) "Nouveau Profil Staff" else "Modifier ${init.name}",
                                style = MaterialTheme.typography.titleLarge,
                                color = BannerGold,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showCreate = false; editingUser = null },
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                            ) { Text("FERMER", fontWeight = FontWeight.Black) }
                        }
                    }

                    ClearableOutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ClearableOutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Numéro WhatsApp / Tél (ex: 0676...)") },
                        onDismissKeypad = { showKeypad = false },
                        modifier = Modifier.fillMaxWidth().testTag("user_phone_input")
                    )
                    NumericDisplayField(
                        label = "Code PIN (4 chiffres)",
                        value = pinStr,
                        isActive = showKeypad,
                        onSelect = { isPristine = true; showKeypad = true },
                        onClear = { pinStr = ""; isPristine = false },
                        accentColor = Amber500
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("admin" to "Admin", "gerant" to "Manager (Gérant)", "vendeur" to "Seller (Vendeur)").forEach { (r, label) ->
                            FilterChip(
                                selected = role == r,
                                onClick = {
                                    role = r
                                    showKeypad = false
                                    val pol = orderedPolicies.find { it.roleId == r } ?: PosSeeds.defaultPolicyForRole(r)
                                    canViewPrixAchat = pol.canViewPrixAchat
                                    canModifyPrices = pol.canModifyPrices
                                    canEditInvoices = pol.canEditInvoices
                                    canModifyStock = pol.canModifyStock
                                    canViewCaisse = pol.canViewCaisse
                                    canDeleteInvoices = pol.canDeleteInvoices
                                },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan500, selectedLabelColor = OnGold)
                            )
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PosSeeds.SITES.forEach { s ->
                            FilterChip(
                                selected = magasin == s,
                                onClick = { magasin = s; showKeypad = false },
                                label = { Text(s.replace("Magasin ", "Mag "), fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan500, selectedLabelColor = OnGold)
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(12.dp), color = Slate950, border = BorderStroke(1.dp, Slate800)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Peut voir prix d'achat & marges", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(
                                    checked = canViewPrixAchat,
                                    onCheckedChange = { canViewPrixAchat = it },
                                    enabled = role != "admin"
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Peut modifier prix vente & remises", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(
                                    checked = canModifyPrices,
                                    onCheckedChange = { canModifyPrices = it },
                                    enabled = role != "admin"
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Peut modifier stock & articles", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(
                                    checked = canModifyStock,
                                    onCheckedChange = { canModifyStock = it },
                                    enabled = role != "admin"
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Peut modifier factures (alerte direction)", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = canEditInvoices, onCheckedChange = { canEditInvoices = it }, enabled = role != "admin")
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Accès Caisse & Fournisseurs", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = canViewCaisse, onCheckedChange = { canViewCaisse = it }, enabled = role != "admin")
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Peut supprimer factures", style = MaterialTheme.typography.bodySmall, color = Slate100)
                                Switch(checked = canDeleteInvoices, onCheckedChange = { canDeleteInvoices = it }, enabled = role != "admin")
                            }
                            Text(
                                text = "Les permissions effectives sont l'intersection entre ce profil et la politique Firestore du rôle.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber400,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    AnimatedVisibility(visible = showKeypad, enter = expandVertically(), exit = shrinkVertically()) {
                        NonImeNumericKeypad(
                            onKeyPress = { k -> val (n, p) = applyKeypadInput(pinStr, k, false, isPristine); pinStr = n.take(4); isPristine = p },
                            allowDecimal = false,
                            onValidate = { showKeypad = false },
                            validateLabel = "OK"
                        )
                    }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && pinStr.length == 4) {
                                val isAdmin = role == "admin"
                                val tabs = mutableListOf("pos", "stock", "invoices", "customers", "calculator")
                                if (canViewCaisse || role == "gerant" || isAdmin) {
                                    tabs.addAll(listOf("dashboard", "suppliers", "caisse", "settings"))
                                }
                                if (isAdmin) tabs.add("users")
                                onSaveUser(
                                    StaffUser(
                                        id = init?.id ?: "u_${UUID.randomUUID().toString().take(6)}",
                                        name = name.trim(),
                                        role = role,
                                        pin = pinStr,
                                        magasin = magasin,
                                        allowedTabs = tabs.distinct(),
                                        canEditInvoices = if (isAdmin) true else canEditInvoices,
                                        canDeleteInvoices = if (isAdmin) true else canDeleteInvoices,
                                        canModifyStock = if (isAdmin) true else canModifyStock,
                                        canViewSuppliers = if (isAdmin) true else canViewCaisse,
                                        canViewCaisse = if (isAdmin) true else canViewCaisse,
                                        canManageUsers = isAdmin,
                                        active = true,
                                        phone = phone.trim(),
                                        canViewPrixAchat = if (isAdmin) true else canViewPrixAchat,
                                        canModifyPrices = if (isAdmin) true else canModifyPrices
                                    )
                                )
                                showCreate = false; editingUser = null
                            }
                        },
                        enabled = name.isNotBlank() && pinStr.length == 4,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_user_profile_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = OnDark)
                    ) { Text("Enregistrer Profil", fontWeight = FontWeight.Black) }
                }
            }
        }
    }
}
