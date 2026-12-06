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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.casaceram.workspace.ui.WorkspaceTab
import com.casaceram.workspace.ui.WorkspaceViewModel
import com.casaceram.workspace.ui.components.WorkspacePinLockScreen
import com.casaceram.workspace.ui.components.ZoomablePhotoDialog
import com.casaceram.workspace.ui.screens.CaisseScreen
import com.casaceram.workspace.ui.screens.ClientsScreen
import com.casaceram.workspace.ui.screens.FournisseursScreen
import com.casaceram.workspace.ui.screens.SettingsScreen
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.ui.theme.WorkspaceTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val chromeArgb = WorkspaceColors.Chrome.toArgb()
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(chromeArgb),
      navigationBarStyle = SystemBarStyle.dark(chromeArgb)
    )
    setContent {
      WorkspaceTheme {
        WorkspaceRootApp()
      }
    }
  }
}

private data class PhotoPreviewState(
  val path: String,
  val title: String,
  val onShare: (() -> Unit)? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceRootApp(vm: WorkspaceViewModel = viewModel()) {
  val ui by vm.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var photoPreview by remember { mutableStateOf<PhotoPreviewState?>(null) }

  LaunchedEffect(ui.toastMessage) {
    val msg = ui.toastMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
    vm.clearToast()
  }

  if (!ui.pinChecked) {
    Box(modifier = Modifier.fillMaxSize().background(WorkspaceColors.Canvas))
    return
  }

  if (ui.isLocked) {
    WorkspacePinLockScreen(
      errorMessage = ui.pinError,
      onPinComplete = vm::unlockWithPin
    )
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(WorkspaceColors.Canvas)) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      containerColor = WorkspaceColors.Canvas,
      snackbarHost = {
        SnackbarHost(snackbarHostState) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = WorkspaceColors.Chrome,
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
                Icon(Icons.Default.Lock, contentDescription = "Verrouiller", tint = WorkspaceColors.GoldAccent)
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = WorkspaceColors.Chrome,
            titleContentColor = WorkspaceColors.OnChrome
          )
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = WorkspaceColors.Chrome,
            contentColor = WorkspaceColors.OnChrome
          ) {
            WorkspaceTab.entries.forEach { tab ->
              val selected = ui.activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { vm.selectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = WorkspaceColors.Chrome,
                  selectedTextColor = WorkspaceColors.OnChrome,
                  indicatorColor = WorkspaceColors.GoldSoft,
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
            containerColor = WorkspaceColors.Chrome,
            contentColor = WorkspaceColors.OnChrome
          ) {
            Spacer(Modifier.height(12.dp))
            WorkspaceTab.entries.forEach { tab ->
              val selected = ui.activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { vm.selectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = WorkspaceColors.Chrome,
                  selectedTextColor = WorkspaceColors.OnChrome,
                  indicatorColor = WorkspaceColors.GoldSoft,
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

private fun tabIcon(tab: WorkspaceTab): ImageVector = when (tab) {
  WorkspaceTab.CAISSE -> Icons.Default.PointOfSale
  WorkspaceTab.CLIENTS -> Icons.Default.People
  WorkspaceTab.FOURNISSEURS -> Icons.Default.Factory
  WorkspaceTab.REGLAGES -> Icons.Default.Settings
}
