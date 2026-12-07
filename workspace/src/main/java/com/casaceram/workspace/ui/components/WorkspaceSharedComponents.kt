package com.casaceram.workspace.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.casaceram.workspace.data.DateKeyUtils
import com.casaceram.workspace.data.PhoneContact
import com.casaceram.workspace.ui.theme.WorkspaceColors
import com.casaceram.workspace.util.PhotoFolder
import com.casaceram.workspace.util.WorkspacePhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ── Custom Warm Stone Numeric Keypad ────────────────────────────────────────

@Composable
fun WorkspaceNumericKeypad(
  valueText: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val rows = listOf(
    listOf("7", "8", "9"),
    listOf("4", "5", "6"),
    listOf("1", "2", "3"),
    listOf("00", "0", "DEL")
  )
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        row.forEach { key ->
          val isDel = key == "DEL"
          Surface(
            onClick = {
              when {
                isDel -> onValueChange(valueText.dropLast(1))
                key == "00" -> {
                  if (valueText.isNotEmpty() && valueText.length <= 10) onValueChange(valueText + "00")
                }
                else -> {
                  if (valueText.length <= 11) {
                    onValueChange(if (valueText == "0") key else valueText + key)
                  }
                }
              }
            },
            shape = RoundedCornerShape(10.dp),
            color = if (isDel) WorkspaceColors.NegativeBg else WorkspaceColors.SurfaceAlt,
            border = BorderStroke(1.dp, WorkspaceColors.Border),
            modifier = Modifier
              .weight(1f)
              .height(46.dp)
              .testTag("keypad_$key")
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (isDel) {
                Icon(
                  Icons.AutoMirrored.Filled.Backspace,
                  contentDescription = "Effacer",
                  tint = WorkspaceColors.Negative,
                  modifier = Modifier.size(20.dp)
                )
              } else {
                Text(
                  text = key,
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = WorkspaceColors.Ink
                )
              }
            }
          }
        }
      }
    }
  }
}

// ── Date Picker Row ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceDateField(
  label: String,
  dateKey: String,
  onDateSelected: (String) -> Unit,
  modifier: Modifier = Modifier,
  showQuickTodayYesterday: Boolean = false
) {
  var showPicker by remember { mutableStateOf(false) }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Surface(
      onClick = { showPicker = true },
      shape = RoundedCornerShape(12.dp),
      color = WorkspaceColors.SurfaceAlt,
      border = BorderStroke(1.dp, WorkspaceColors.Border),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(label, style = MaterialTheme.typography.labelSmall, color = WorkspaceColors.InkMuted)
          Text(
            DateKeyUtils.formatFrenchLong(dateKey),
            style = MaterialTheme.typography.titleSmall,
            color = WorkspaceColors.Ink
          )
        }
        Icon(Icons.Default.CalendarMonth, contentDescription = label, tint = WorkspaceColors.PrimaryTeal)
      }
    }

    if (showQuickTodayYesterday) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val today = DateKeyUtils.todayKey()
        val yesterday = DateKeyUtils.yesterdayKey()
        FilterChip(
          selected = dateKey == today,
          onClick = { onDateSelected(today) },
          label = { Text("Aujourd'hui") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WorkspaceColors.PrimaryTealSoft,
            selectedLabelColor = WorkspaceColors.Ink,
            containerColor = WorkspaceColors.SurfaceAlt,
            labelColor = WorkspaceColors.InkMuted
          )
        )
        FilterChip(
          selected = dateKey == yesterday,
          onClick = { onDateSelected(yesterday) },
          label = { Text("Hier") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WorkspaceColors.CaisseSoft,
            selectedLabelColor = WorkspaceColors.Ink,
            containerColor = WorkspaceColors.SurfaceAlt,
            labelColor = WorkspaceColors.InkMuted
          )
        )
      }
    }
  }

  if (showPicker) {
    val state = rememberDatePickerState(initialSelectedDateMillis = DateKeyUtils.toMillis(dateKey))
    DatePickerDialog(
      onDismissRequest = { showPicker = false },
      colors = DatePickerDefaults.colors(containerColor = WorkspaceColors.Card),
      confirmButton = {
        TextButton(onClick = {
          state.selectedDateMillis?.let { onDateSelected(DateKeyUtils.fromMillis(it)) }
          showPicker = false
        }) { Text("Valider", color = WorkspaceColors.PrimaryTeal, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showPicker = false }) { Text("Annuler", color = WorkspaceColors.InkMuted) }
      }
    ) {
      DatePicker(
        state = state,
        colors = DatePickerDefaults.colors(
          containerColor = WorkspaceColors.Card,
          selectedDayContainerColor = WorkspaceColors.PrimaryTeal,
          selectedDayContentColor = WorkspaceColors.OnChrome,
          todayDateBorderColor = WorkspaceColors.PrimaryTeal
        )
      )
    }
  }
}

// ── Photo Attachment Card (Zero CAMERA Permission Needed!) ──────────────────

@Composable
fun PhotoAttachCard(
  title: String,
  folder: PhotoFolder,
  photoPath: String,
  onPhotoChanged: (String) -> Unit,
  onPreviewClick: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var pendingCameraFile by remember { mutableStateOf<File?>(null) }

  val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
    val f = pendingCameraFile
    pendingCameraFile = null
    if (ok && f != null) {
      scope.launch {
        val saved = withContext(Dispatchers.IO) { WorkspacePhotoStore.normalizeCapturedFile(f) }
        if (!saved.isNullOrBlank()) {
          if (photoPath.isNotBlank() && photoPath != saved) {
            withContext(Dispatchers.IO) { WorkspacePhotoStore.deleteOwnedPhoto(context, photoPath) }
          }
          onPhotoChanged(saved)
        }
      }
    } else if (f != null && f.exists()) {
      f.delete()
    }
  }

  val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      scope.launch {
        val saved = withContext(Dispatchers.IO) { WorkspacePhotoStore.importAndCompressFromUri(context, uri, folder) }
        if (!saved.isNullOrBlank()) {
          if (photoPath.isNotBlank() && photoPath != saved) {
            withContext(Dispatchers.IO) { WorkspacePhotoStore.deleteOwnedPhoto(context, photoPath) }
          }
          onPhotoChanged(saved)
        }
      }
    }
  }

  val thumb by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
    value = if (photoPath.isBlank()) null else withContext(Dispatchers.IO) {
      WorkspacePhotoStore.loadThumbnail(photoPath, 420)
    }
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = WorkspaceColors.SurfaceAlt,
    border = BorderStroke(1.dp, WorkspaceColors.Border),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = WorkspaceColors.PrimaryTeal, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = WorkspaceColors.Ink)
      }

      if (thumb != null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Image(
            bitmap = thumb!!.asImageBitmap(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(84.dp)
              .clip(RoundedCornerShape(10.dp))
              .border(1.dp, WorkspaceColors.Border, RoundedCornerShape(10.dp))
              .clickable { onPreviewClick(photoPath) }
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Photo jointe ✓", style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.Positive)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { onPreviewClick(photoPath) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Voir")
              }
              OutlinedButton(
                onClick = {
                  val old = photoPath
                  onPhotoChanged("")
                  scope.launch(Dispatchers.IO) { WorkspacePhotoStore.deleteOwnedPhoto(context, old) }
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WorkspaceColors.Negative),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retirer")
              }
            }
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilledTonalButton(
          onClick = {
            runCatching {
              val (file, uri) = WorkspacePhotoStore.createTempCameraCapture(context, folder)
              pendingCameraFile = file
              cameraLauncher.launch(uri)
            }
          },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = WorkspaceColors.PrimaryTealSoft,
            contentColor = WorkspaceColors.Ink
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("photo_camera_btn")
        ) {
          Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Appareil photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = WorkspaceColors.Card,
            contentColor = WorkspaceColors.Ink
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("photo_gallery_btn")
        ) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Galerie", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@Composable
fun SmallPhotoThumb(
  photoPath: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (photoPath.isBlank()) return
  val bmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
    value = withContext(Dispatchers.IO) { WorkspacePhotoStore.loadThumbnail(photoPath, 220) }
  }
  Box(
    modifier = modifier
      .size(52.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(WorkspaceColors.SurfaceAlt)
      .border(1.dp, WorkspaceColors.Border, RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    if (bmp != null) {
      Image(
        bitmap = bmp!!.asImageBitmap(),
        contentDescription = "Aperçu document",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    } else {
      Icon(Icons.Default.Image, contentDescription = "Photo", tint = WorkspaceColors.InkMuted)
    }
  }
}

// ── Pinch-to-Zoom Photo Viewer (Slate-Teal Backdrop — NOT Black) ────────────

@Composable
fun ZoomablePhotoDialog(
  photoPath: String,
  title: String = "Photo du document",
  onShareClick: (() -> Unit)? = null,
  onDismiss: () -> Unit
) {
  val bmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
    value = withContext(Dispatchers.IO) { WorkspacePhotoStore.loadThumbnail(photoPath, 1600) }
  }
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = WorkspaceColors.Chrome
    ) {
      Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(title, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.OnChrome)
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (onShareClick != null) {
              IconButton(onClick = onShareClick) {
                Icon(Icons.Default.Share, contentDescription = "Partager", tint = WorkspaceColors.OnChrome)
              }
            }
            IconButton(onClick = { scale = 1f; offset = Offset.Zero }) {
              Icon(Icons.Default.CenterFocusStrong, contentDescription = "Réinitialiser zoom", tint = WorkspaceColors.OnChrome)
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Default.Close, contentDescription = "Fermer", tint = WorkspaceColors.OnChrome)
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(WorkspaceColors.ChromeSoft)
            .pointerInput(Unit) {
              detectTransformGestures { _, pan, zoom, _ ->
                scale = (scale * zoom).coerceIn(1f, 4f)
                offset = if (scale == 1f) Offset.Zero else offset + pan
              }
            },
          contentAlignment = Alignment.Center
        ) {
          if (bmp != null) {
            Image(
              bitmap = bmp!!.asImageBitmap(),
              contentDescription = title,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offset.x,
                  translationY = offset.y
                )
            )
          } else {
            Text("Photo introuvable", color = WorkspaceColors.OnChromeMuted)
          }
        }
      }
    }
  }
}

// ── Multi-Phone Picker Dialog ───────────────────────────────────────────────

@Composable
fun PhonePickerDialog(
  title: String,
  phones: List<PhoneContact>,
  actionLabel: String,
  onSelect: (PhoneContact) -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = WorkspaceColors.Card,
    title = { Text(title, color = WorkspaceColors.Ink) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        phones.forEach { contact ->
          Surface(
            onClick = { onSelect(contact) },
            shape = RoundedCornerShape(12.dp),
            color = WorkspaceColors.SurfaceAlt,
            border = BorderStroke(1.dp, WorkspaceColors.Border),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(contact.label, style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.InkMuted)
                Text(contact.number, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink)
              }
              Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = WorkspaceColors.PrimaryTeal)
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Fermer", color = WorkspaceColors.InkMuted) }
    }
  )
}

// ── PIN Lock Screen (Warm Travertine & Slate-Teal) ──────────────────────────

@Composable
fun WorkspacePinLockScreen(
  errorMessage: String?,
  onPinComplete: (String) -> Unit
) {
  var pin by remember { mutableStateOf("") }

  LaunchedEffect(errorMessage) {
    if (errorMessage != null) pin = ""
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = WorkspaceColors.Canvas
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Surface(
        shape = CircleShape,
        color = WorkspaceColors.Chrome,
        modifier = Modifier.size(72.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Default.Lock, contentDescription = null, tint = WorkspaceColors.GoldAccent, modifier = Modifier.size(34.dp))
        }
      }
      Spacer(Modifier.height(16.dp))
      Text("Workspace", style = MaterialTheme.typography.headlineMedium, color = WorkspaceColors.Ink)
      Text("Entrez votre code PIN privé", style = MaterialTheme.typography.bodyMedium, color = WorkspaceColors.InkMuted)
      Spacer(Modifier.height(24.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { idx ->
          val filled = idx < pin.length
          Box(
            modifier = Modifier
              .size(18.dp)
              .clip(CircleShape)
              .background(if (filled) WorkspaceColors.PrimaryTeal else WorkspaceColors.SurfaceAlt)
              .border(1.5.dp, WorkspaceColors.Chrome, CircleShape)
          )
        }
      }

      if (errorMessage != null) {
        Spacer(Modifier.height(10.dp))
        Text(errorMessage, style = MaterialTheme.typography.labelMedium, color = WorkspaceColors.Negative)
      }

      Spacer(Modifier.height(28.dp))

      Column(
        modifier = Modifier.widthIn(max = 280.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        val pad = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "DEL"))
        pad.forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            row.forEach { k ->
              Surface(
                onClick = {
                  when (k) {
                    "C" -> pin = ""
                    "DEL" -> pin = pin.dropLast(1)
                    else -> if (pin.length < 4) {
                      val next = pin + k
                      pin = next
                      if (next.length == 4) onPinComplete(next)
                    }
                  }
                },
                shape = RoundedCornerShape(14.dp),
                color = WorkspaceColors.Card,
                border = BorderStroke(1.dp, WorkspaceColors.Border),
                modifier = Modifier
                  .weight(1f)
                  .height(58.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  if (k == "DEL") {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Effacer", tint = WorkspaceColors.Negative)
                  } else {
                    Text(k, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WorkspaceColors.Ink)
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

// ── Shared Empty State & Confirm Delete ─────────────────────────────────────

@Composable
fun WorkspaceEmptyCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = WorkspaceColors.Card,
    border = BorderStroke(1.dp, WorkspaceColors.Border),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(icon, contentDescription = null, tint = WorkspaceColors.InkMuted, modifier = Modifier.size(34.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = WorkspaceColors.Ink, textAlign = TextAlign.Center)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = WorkspaceColors.InkMuted, textAlign = TextAlign.Center)
    }
  }
}

@Composable
fun ConfirmDeleteDialog(
  title: String,
  message: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = WorkspaceColors.Card,
    title = { Text(title, color = WorkspaceColors.Ink) },
    text = { Text(message, color = WorkspaceColors.InkMuted) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(
          containerColor = WorkspaceColors.Negative,
          contentColor = WorkspaceColors.OnChrome
        )
      ) { Text("Supprimer") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annuler", color = WorkspaceColors.InkMuted) }
    }
  )
}

// ── Glowing Red / Green LED Voyants for Balances & Delivery Status ──────────

@Composable
fun VoyantDot(
  isRed: Boolean,
  modifier: Modifier = Modifier
) {
  val halo = if (isRed) WorkspaceColors.VoyantRedHalo else WorkspaceColors.VoyantGreenHalo
  val core = if (isRed) WorkspaceColors.VoyantRedCore else WorkspaceColors.VoyantGreenCore
  Box(
    modifier = modifier
      .size(18.dp)
      .clip(CircleShape)
      .background(halo)
      .border(1.dp, core.copy(alpha = 0.55f), CircleShape),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(core)
    )
  }
}

@Composable
fun SoldeVoyantBadge(
  isRed: Boolean,
  label: String,
  amountText: String? = null,
  modifier: Modifier = Modifier
) {
  val bg = if (isRed) WorkspaceColors.NegativeBg else WorkspaceColors.PositiveBg
  val fg = if (isRed) WorkspaceColors.Negative else WorkspaceColors.Positive
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
    modifier = modifier
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      VoyantDot(isRed = isRed)
      Text(
        text = if (amountText != null) "$label • $amountText" else label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

