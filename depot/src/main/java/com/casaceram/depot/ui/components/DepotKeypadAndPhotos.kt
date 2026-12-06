package com.casaceram.depot.ui.components

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.ui.theme.DepotAmber
import com.casaceram.depot.ui.theme.DepotBorder
import com.casaceram.depot.ui.theme.DepotCanvas
import com.casaceram.depot.ui.theme.DepotCoral
import com.casaceram.depot.ui.theme.DepotSurface
import com.casaceram.depot.ui.theme.DepotSurfaceHigh
import com.casaceram.depot.ui.theme.DepotTextMuted
import com.casaceram.depot.ui.theme.DepotTextPrimary
import com.casaceram.depot.util.DepotPhotosAndPrint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

fun showDatePicker(context: Context, initialDateKey: String, onPicked: (String) -> Unit) {
    val cal = DateKeyUtils.parseCalendar(initialDateKey)
    DatePickerDialog(
        context,
        { _, year, month0, day ->
            onPicked(DateKeyUtils.formatKey(year, month0 + 1, day))
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@Composable
fun DepotAmountKeypad(
    rawAmount: String,
    onRawChange: (String) -> Unit,
    accentColor: Color = DepotAmber,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("7", "8", "9"),
        listOf("4", "5", "6"),
        listOf("1", "2", "3"),
        listOf("00", "0", "DEL")
    )

    fun applyKey(key: String) {
        when (key) {
            "DEL" -> onRawChange(if (rawAmount.isNotEmpty()) rawAmount.dropLast(1) else "")
            "00" -> {
                if (rawAmount.isNotEmpty() && rawAmount.length <= 9) {
                    onRawChange(rawAmount + "00")
                }
            }
            else -> {
                if (rawAmount.length < 11) {
                    val next = if (rawAmount == "0") key else rawAmount + key
                    onRawChange(next)
                }
            }
        }
    }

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
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { applyKey(key) }
                            .testTag("keypad_$key"),
                        color = if (isDel) DepotSurfaceHigh else DepotCanvas,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isDel) accentColor.copy(alpha = 0.45f) else DepotBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDel) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Effacer",
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    color = DepotTextPrimary,
                                    fontSize = 18.sp,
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

@Composable
fun BonPhotoThumbnail(
    photoPath: String?,
    size: Dp = 56.dp,
    onClick: (() -> Unit)? = null
) {
    if (photoPath.isNullOrBlank()) return
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            DepotPhotosAndPrint.loadBitmapThumbnail(photoPath, 360)
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(DepotCanvas)
            .border(1.dp, DepotAmber.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = "Photo du bon d'achat",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = "Agrandir la photo",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = "Chargement photo",
                tint = DepotTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BonPhotoAttachRow(
    selectedUri: Uri?,
    existingPhotoPath: String?,
    onPhotoSelected: (Uri?) -> Unit,
    onRemoveExisting: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            onPhotoSelected(pendingCameraUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val (uri, _) = DepotPhotosAndPrint.createTempCameraPhotoUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } catch (_: Exception) {
                onError("Impossible d'ouvrir la caméra")
            }
        } else {
            onError("Permission caméra refusée — utilisez la galerie")
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, selectedUri, existingPhotoPath) {
        value = withContext(Dispatchers.IO) {
            when {
                selectedUri != null -> try {
                    context.contentResolver.openInputStream(selectedUri)?.use { stream ->
                        android.graphics.BitmapFactory.decodeStream(stream)
                    }
                } catch (_: Exception) {
                    null
                }
                !existingPhotoPath.isNullOrBlank() -> DepotPhotosAndPrint.loadBitmapThumbnail(existingPhotoPath, 360)
                else -> null
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Photo du Bon d'Achat (archivage)",
            color = DepotTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val hasCam = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCam) {
                        try {
                            val (uri, _) = DepotPhotosAndPrint.createTempCameraPhotoUri(context)
                            pendingCameraUri = uri
                            takePictureLauncher.launch(uri)
                        } catch (_: Exception) {
                            onError("Caméra indisponible")
                        }
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bon_photo_camera_btn"),
                border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotAmber),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = "Caméra", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Caméra", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bon_photo_gallery_btn"),
                border = BorderStroke(1.dp, DepotBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DepotTextPrimary),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Galerie", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Galerie", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        val bmp = previewBitmap
        if (bmp != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DepotCanvas,
                border = BorderStroke(1.dp, DepotAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Aperçu bon d'achat",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "Photo du bon prête à être archivée",
                        color = DepotTextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onPhotoSelected(null)
                            onRemoveExisting()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer la photo",
                            tint = DepotCoral
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BonPhotoZoomViewer(
    photoPath: String,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit
) {
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            DepotPhotosAndPrint.loadBitmapThumbnail(photoPath, 1600)
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
        ) {
            val loaded = bmp
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = "Photo bon d'achat agrandie",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = if (nextScale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } else {
                Text(
                    text = "Chargement de la photo...",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = Color.White)
                }
            }

            Text(
                text = "Pincez pour zoomer",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
        }
    }
}
