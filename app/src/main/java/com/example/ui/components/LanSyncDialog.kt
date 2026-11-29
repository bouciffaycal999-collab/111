// Casaceram POS — Dialogue Synchronisation PC (Hotspot / Réseau Local)
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LanSyncUiState
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber950
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Navy950
import com.example.ui.theme.OnDark
import com.example.ui.theme.Rose400
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900

@Composable
fun LanSyncDialog(
    lanState: LanSyncUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onRefreshIps: () -> Unit,
    onRegenerateCode: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate900,
        titleContentColor = OnDark,
        textContentColor = Slate100,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (lanState.isRunning) Emerald950 else Slate800,
                    border = BorderStroke(1.dp, if (lanState.isRunning) Emerald400 else Slate700)
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiTethering,
                        contentDescription = null,
                        tint = if (lanState.isRunning) Emerald400 else Slate400,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Synchro PC en Direct",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = OnDark
                    )
                    Text(
                        text = "Hotspot / Partage de connexion / Wi-Fi",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald300
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Server toggle row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Navy950,
                    border = BorderStroke(1.dp, if (lanState.isRunning) Emerald400.copy(alpha = 0.5f) else Slate700)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lanState.isRunning) "Serveur Synchro ACTIF" else "Serveur Synchro ARRÊTÉ",
                                fontWeight = FontWeight.Bold,
                                color = if (lanState.isRunning) Emerald400 else Slate400,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Synchronise prix, quantités, fiches, clients & factures avec le PC",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400
                            )
                        }
                        Switch(
                            checked = lanState.isRunning,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnDark,
                                checkedTrackColor = Emerald400
                            ),
                            modifier = Modifier.testTag("lan_sync_toggle")
                        )
                    }
                }

                if (!lanState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = "Erreur : ${lanState.errorMessage}",
                        color = Rose400,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Pairing Code card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Amber950,
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "CODE D'APPAIRAGE (PC)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber400,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lanState.pairingCode.ifBlank { "----" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 4.sp,
                                color = OnDark
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(lanState.pairingCode))
                                    copiedMessage = "Code ${lanState.pairingCode} copié"
                                },
                                modifier = Modifier.testTag("lan_sync_copy_code")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copier code", tint = Amber400)
                            }
                            IconButton(
                                onClick = onRegenerateCode,
                                modifier = Modifier.testTag("lan_sync_regen_code")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Nouveau code", tint = Amber400)
                            }
                        }
                    }
                }

                // Active IP addresses
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Adresse IP à entrer sur le PC :",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onRefreshIps,
                            modifier = Modifier.testTag("lan_sync_refresh_ip")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Actualiser IP")
                        }
                    }

                    if (lanState.endpoints.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate800,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Aucune adresse locale détectée. Activez le Point d'accès mobile (Hotspot) ou connectez le Wi-Fi, puis cliquez sur « Actualiser IP ».",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        lanState.endpoints.forEach { ep ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate800,
                                border = BorderStroke(
                                    1.dp,
                                    if (ep.isLikelyHotspot) Emerald400 else Slate700
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ep.displayAddress,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp,
                                            color = OnDark
                                        )
                                        Text(
                                            text = if (ep.isLikelyHotspot) "Hotspot Mobile (${ep.interfaceName})" else "Wi-Fi Local (${ep.interfaceName})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ep.isLikelyHotspot) Emerald300 else Slate400
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(ep.displayAddress))
                                            copiedMessage = "Adresse ${ep.displayAddress} copiée"
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copier IP",
                                            tint = Emerald400
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!copiedMessage.isNullOrBlank()) {
                    Text(
                        text = "✓ $copiedMessage",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!lanState.lastPeerSyncText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald950,
                        border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = Emerald400, modifier = Modifier.size(18.dp))
                            Text(
                                text = lanState.lastPeerSyncText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Emerald300,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = Slate700)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Mode d'emploi rapide :",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1. Activez le partage de connexion (Hotspot) sur ce téléphone et connectez votre PC dessus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Text(
                        text = "2. Sur le PC, cliquez sur « 📡 Synchro Tel » en haut et saisissez l'IP + le code 4 chiffres.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                    Text(
                        text = "3. Toute modification de quantité sur le téléphone met à jour votre PC automatiquement !",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Emerald400, contentColor = Navy950),
                modifier = Modifier.testTag("lan_sync_close_btn")
            ) {
                Text("Fermer", fontWeight = FontWeight.Black)
            }
        }
    )
}
