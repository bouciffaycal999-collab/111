package com.casaceram.clients

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casaceram.clients.ui.ClientsViewModel
import com.casaceram.clients.ui.screens.ClientJournalScreen
import com.casaceram.clients.ui.screens.ClientPinLockScreen
import com.casaceram.clients.ui.screens.ClientSettingsScreen
import com.casaceram.clients.ui.screens.ClientsHomeScreen
import com.casaceram.clients.ui.theme.ClientsCreditTheme
import com.casaceram.clients.ui.theme.Coral300
import com.casaceram.clients.ui.theme.Coral500
import com.casaceram.clients.ui.theme.Coral950
import com.casaceram.clients.ui.theme.Emerald500
import com.casaceram.clients.ui.theme.GoldBanner
import com.casaceram.clients.ui.theme.HeaderGradient
import com.casaceram.clients.ui.theme.OnDark
import com.casaceram.clients.ui.theme.OnGold
import com.casaceram.clients.ui.theme.TealDeep950
import com.casaceram.clients.ui.theme.TextMuted
import com.casaceram.clients.ui.theme.TextPrimary
import kotlinx.coroutines.delay

enum class ClientAppTab(val label: String, val icon: ImageVector) {
    CLIENTS("Clients", Icons.Default.People),
    JOURNAL("Journal", Icons.Default.ReceiptLong),
    SETTINGS("Privé", Icons.Default.Security)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            ClientsCreditTheme {
                ClientsRootApp()
            }
        }
    }
}

@Composable
private fun ClientsRootApp(vm: ClientsViewModel = viewModel()) {
    val clients by vm.clients.collectAsStateWithLifecycle()
    val movements by vm.movements.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isLocked by vm.isLocked.collectAsStateWithLifecycle()
    val lastOperation by vm.lastOperation.collectAsStateWithLifecycle()
    val banner by vm.banner.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(ClientAppTab.CLIENTS) }

    LaunchedEffect(banner?.id) {
        if (banner != null) {
            delay(3200)
            vm.clearBanner()
        }
    }

    if (isLocked && settings.pinEnabled) {
        ClientPinLockScreen(
            companyName = settings.companyName,
            onVerifyPin = { vm.unlockWithPin(it) }
        )
        return
    }

    if (currentTab != ClientAppTab.CLIENTS) {
        BackHandler { currentTab = ClientAppTab.CLIENTS }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = TealDeep950,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Box(modifier = Modifier.fillMaxWidth().background(HeaderGradient)) {
                    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.ic_clients_fg),
                                    contentDescription = "Clients Crédit",
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = "Clients Crédit",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnDark,
                                    fontWeight = FontWeight.Black
                                )
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = GoldBanner,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "PRIVÉ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnGold,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (settings.pinEnabled) {
                                IconButton(
                                    onClick = { vm.lockNow() },
                                    modifier = Modifier.testTag("clients_lock_now_btn")
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = "Verrouiller", tint = GoldBanner)
                                }
                            }
                        }
                        HorizontalDivider(color = GoldBanner.copy(alpha = 0.45f), thickness = 1.dp)
                    }
                }
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = TealDeep950, tonalElevation = 0.dp) {
                        ClientAppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OnDark,
                                    selectedTextColor = GoldBanner,
                                    indicatorColor = Emerald500,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWide) {
                        NavigationRail(containerColor = TealDeep950) {
                            ClientAppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OnDark,
                                        selectedTextColor = GoldBanner,
                                        indicatorColor = Emerald500,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            ClientAppTab.CLIENTS -> ClientsHomeScreen(
                                clients = clients,
                                movements = movements,
                                settings = settings,
                                lastOperation = lastOperation,
                                onSaveClient = vm::saveClient,
                                onDeleteClient = vm::deleteClient,
                                onRecordVersement = vm::recordVersement,
                                onRecordBon = vm::recordBonMarchandise,
                                onDeleteMovement = vm::deleteMovement,
                                onDismissOperation = vm::dismissOperationSummary
                            )
                            ClientAppTab.JOURNAL -> ClientJournalScreen(
                                clients = clients,
                                movements = movements
                            )
                            ClientAppTab.SETTINGS -> ClientSettingsScreen(
                                settings = settings,
                                clientCount = clients.size,
                                movementCount = movements.size,
                                onUpdateSettings = vm::updateSettings,
                                onEnablePin = vm::enablePin,
                                onDisablePin = vm::disablePin,
                                onExportBackup = vm::exportBackupJson,
                                onImportBackupUri = vm::importBackupFromUri
                            )
                        }
                    }
                }

                banner?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (msg.isError) Coral950 else TealDeep950,
                        border = BorderStroke(1.3.dp, if (msg.isError) Coral500 else GoldBanner),
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isError) Coral300 else TextPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
