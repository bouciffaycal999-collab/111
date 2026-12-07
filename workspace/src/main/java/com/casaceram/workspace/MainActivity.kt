package com.casaceram.workspace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casaceram.workspace.ui.WorkspaceTab
import com.casaceram.workspace.ui.WorkspaceViewModel
import com.casaceram.workspace.ui.components.WorkspacePinLockScreen
import com.casaceram.workspace.ui.components.ZoomablePhotoDialog
import com.casaceram.workspace.ui.screens.CaisseScreen
import com.casaceram.workspace.ui.screens.ClientsScreen
import com.casaceram.workspace.ui.screens.DeliveryNotesScreen
import com.casaceram.workspace.ui.screens.FournisseursScreen
import com.casaceram.workspace.ui.screens.SettingsScreen
import com.casaceram.workspace.ui.theme.SectionPalette
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.WorkspaceTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val initialChrome = WorkspaceColors.CaissePalette.chrome.toArgb()
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(initialChrome),
      navigationBarStyle = SystemBarStyle.dark(initialChrome)
    )
    setContent {
      WorkspaceRootApp()
    }
  }
}

private data class PhotoPreviewState(
  val path: String,
  val title: String,
  val onShare: (() -> Unit)? = null
)

private fun paletteForTab(tab: WorkspaceTab): SectionPalette = when (tab) {
  WorkspaceTab.CAISSE -> WorkspaceColors.CaissePalette
  WorkspaceTab.CLIENTS -> WorkspaceColors.ClientPalette
  WorkspaceTab.FOURNISSEURS -> WorkspaceColors.SupplierPalette
  WorkspaceTab.LIVRER -> WorkspaceColors.DeliveryPalette
  WorkspaceTab.REGLAGES -> WorkspaceColors.SettingsPalette
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceRootApp(vm: WorkspaceViewModel = viewModel()) {
  val ui by vm.uiState.collectAsStateWithLifecycle()
  val palette = paletteForTab(ui.activeTab)
  val snackbarHostState = remember { SnackbarHostState() }
  var photoPreview by remember { mutableStateOf<PhotoPreviewState?>(null) }

  // Sync Android system bars with the active section's distinctive color
  val view = LocalView.current
  LaunchedEffect(palette) {
    val activity = view.context as? ComponentActivity
    if (activity != null) {
      val argb = palette.chrome.toArgb()
      activity.enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(argb),
        navigationBarStyle = SystemBarStyle.dark(argb)
      )
    }
  }

  LaunchedEffect(ui.toastMessage) {
    val msg = ui.toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
    vm.clearToast()
  }

  WorkspaceTheme(palette = palette) {
    if (!ui.pinChecked) {
      Box(modifier = Modifier.fillMaxSize().background(palette.canvas))
      return@WorkspaceTheme
    }

    if (ui.isLocked) {
      WorkspacePinLockScreen(
        errorMessage = ui.pinError,
        onPinComplete = vm::unlockWithPin
      )
      return@WorkspaceTheme
    }

    val pendingDeliveryCount = remember(ui.deliveryNotes) { ui.deliveryNotes.count { !it.isDelivered } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.canvas)) {
      val useRail = maxWidth >= 700.dp

      Scaffold(
        containerColor = palette.canvas,
        snackbarHost = {
          SnackbarHost(snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = palette.chrome,
              contentColor = WorkspaceColors.OnChrome
            )
          }
        },
        topBar = {
          TopAppBar(
            title = {
              Column {
                Text(
                  "Workspace",
                  style = MaterialTheme.typography.titleLarge,
                  color = WorkspaceColors.OnChrome,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  when (ui.activeTab) {
                    WorkspaceTab.CAISSE -> "Caisse Showrooms & Bons d'Achat"
                    WorkspaceTab.CLIENTS -> "Clients Crédit & Avances"
                    WorkspaceTab.FOURNISSEURS -> "Usines & Fournisseurs"
                    WorkspaceTab.LIVRER -> "Reste à Livrer • Carreaux Clients"
                    WorkspaceTab.REGLAGES -> "Coffre Privé & Sauvegarde"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = WorkspaceColors.OnChromeMuted
                )
              }
            },
            actions = {
              if (ui.settings.pinEnabled) {
                IconButton(onClick = vm::lockNow, modifier = Modifier.testTag("lock_now_btn")) {
                  Icon(Icons.Default.Lock, contentDescription = "Verrouiller", tint = WorkspaceColors.GoldSoft)
                }
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = palette.chrome,
              titleContentColor = WorkspaceColors.OnChrome
            )
          )
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              containerColor = palette.chrome,
              contentColor = WorkspaceColors.OnChrome
            ) {
              WorkspaceTab.entries.forEach { tab ->
                val selected = ui.activeTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { vm.selectTab(tab) },
                  icon = {
                    if (tab == WorkspaceTab.LIVRER && pendingDeliveryCount > 0) {
                      BadgedBox(
                        badge = {
                          Badge(
                            containerColor = WorkspaceColors.VoyantRedCore,
                            contentColor = WorkspaceColors.OnChrome
                          ) { Text("$pendingDeliveryCount") }
                        }
                      ) { Icon(tabIcon(tab), contentDescription = tab.label) }
                    } else {
                      Icon(tabIcon(tab), contentDescription = tab.label)
                    }
                  },
                  label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.chrome,
                    selectedTextColor = WorkspaceColors.OnChrome,
                    indicatorColor = palette.indicatorPill,
                    unselectedIconColor = WorkspaceColors.OnChromeMuted,
                    unselectedTextColor = WorkspaceColors.OnChromeMuted
                  ),
                  modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                )
              }
            }
          }
        }
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          if (useRail) {
            NavigationRail(
              containerColor = palette.chrome,
              contentColor = WorkspaceColors.OnChrome
            ) {
              Spacer(Modifier.height(12.dp))
              WorkspaceTab.entries.forEach { tab ->
                val selected = ui.activeTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { vm.selectTab(tab) },
                  icon = {
                    if (tab == WorkspaceTab.LIVRER && pendingDeliveryCount > 0) {
                      BadgedBox(
                        badge = {
                          Badge(
                            containerColor = WorkspaceColors.VoyantRedCore,
                            contentColor = WorkspaceColors.OnChrome
                          ) { Text("$pendingDeliveryCount") }
                        }
                      ) { Icon(tabIcon(tab), contentDescription = tab.label) }
                    } else {
                      Icon(tabIcon(tab), contentDescription = tab.label)
                    }
                  },
                  label = { Text(tab.label) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.chrome,
                    selectedTextColor = WorkspaceColors.OnChrome,
                    indicatorColor = palette.indicatorPill,
                    unselectedIconColor = WorkspaceColors.OnChromeMuted,
                    unselectedTextColor = WorkspaceColors.OnChromeMuted
                  ),
                  modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
          ) {
            Box(modifier = Modifier.fillMaxSize().widthIn(max = 780.dp)) {
              when (ui.activeTab) {
                WorkspaceTab.CAISSE -> CaisseScreen(
                  ui = ui,
                  vm = vm,
                  onPreviewPhoto = { path, title -> photoPreview = PhotoPreviewState(path, title) }
                )
                WorkspaceTab.CLIENTS -> ClientsScreen(
                  ui = ui,
                  vm = vm,
                  onPreviewPhoto = { path, title -> photoPreview = PhotoPreviewState(path, title) }
                )
                WorkspaceTab.FOURNISSEURS -> FournisseursScreen(
                  ui = ui,
                  vm = vm,
                  onPreviewPhoto = { path, title, onShare -> photoPreview = PhotoPreviewState(path, title, onShare) }
                )
                WorkspaceTab.LIVRER -> DeliveryNotesScreen(ui = ui, vm = vm)
                WorkspaceTab.REGLAGES -> SettingsScreen(ui = ui, vm = vm)
              }
            }
          }
        }
      }
    }

    photoPreview?.let { preview ->
      ZoomablePhotoDialog(
        photoPath = preview.path,
        title = preview.title,
        onShareClick = preview.onShare,
        onDismiss = { photoPreview = null }
      )
    }
  }
}

private fun tabIcon(tab: WorkspaceTab): ImageVector = when (tab) {
  WorkspaceTab.CAISSE -> Icons.Default.PointOfSale
  WorkspaceTab.CLIENTS -> Icons.Default.People
  WorkspaceTab.FOURNISSEURS -> Icons.Default.Factory
  WorkspaceTab.LIVRER -> Icons.Default.Checklist
  WorkspaceTab.REGLAGES -> Icons.Default.Settings
}
