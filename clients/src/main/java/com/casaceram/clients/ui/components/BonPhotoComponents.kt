package com.casaceram.clients.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.casaceram.clients.ui.theme.Coral400
import com.casaceram.clients.ui.theme.Coral500
import com.casaceram.clients.ui.theme.Emerald500
import com.casaceram.clients.ui.theme.GoldBanner
import com.casaceram.clients.ui.theme.Mint300
import com.casaceram.clients.ui.theme.OnDark
import com.casaceram.clients.ui.theme.Sky300
import com.casaceram.clients.ui.theme.Sky400
import com.casaceram.clients.ui.theme.TealBorder
import com.casaceram.clients.ui.theme.TealCard
import com.casaceram.clients.ui.theme.TealDeep900
import com.casaceram.clients.ui.theme.TealDeep950
import com.casaceram.clients.ui.theme.TextMuted
import com.casaceram.clients.ui.theme.TextSecondary
import com.casaceram.clients.util.ClientPrintAndPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BonPhotoAttachCard(
    label: String = "Photo du Bon (optionnel)",
    selectedUri: Uri?,
    onPhotoSelected: (Uri?) -> Unit,
    onInteractStart: () -> Unit = {}
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewFullScreen by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPhotoSelected(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            onPhotoSelected(pendingCameraUri)
        }
    }

    fun launchCameraNow() {
        runCatching {
            val (_, uri) = ClientPrintAndPhotos.createTempCameraPhoto(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Caméra indisponible sur cet appareil", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraNow()
        else Toast.makeText(context, "Permission caméra refusée — utilisez la Galerie", Toast.LENGTH_SHORT).show()
    }

    val thumbnail by produceState<Bitmap?>(initialValue = null, selectedUri) {
        value = if (selectedUri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(selectedUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 480 || bounds.outHeight / sample > 480) sample *= 2
                context.contentResolver.openInputStream(selectedUri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TealDeep950,
        border = BorderStroke(1.2.dp, if (selectedUri != null) Emerald500 else TealBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedUri != null) Mint300 else TextSecondary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (selectedUri != null) "Photo enregistrée • Touchez pour agrandir" else "Pour garder preuve et montrer au client",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                if (selectedUri != null) {
                    IconButton(onClick = { onPhotoSelected(null) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Retirer photo", tint = Coral400, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (thumbnail != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TealCard)
                        .clickable { previewFullScreen = true }
                ) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = "Aperçu photo du bon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TealDeep950.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = GoldBanner, modifier = Modifier.size(14.dp))
                            Text("Agrandir", style = MaterialTheme.typography.labelSmall, color = GoldBanner, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onInteractStart()
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchCameraNow() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f).height(42.dp).testTag("take_bon_photo_btn"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, Sky400),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Sky300, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (selectedUri != null) "Reprendre" else "Prendre Photo", color = Sky300, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onInteractStart()
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).height(42.dp).testTag("pick_bon_photo_btn"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, GoldBanner),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = GoldBanner, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Galerie", color = GoldBanner, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, maxLines = 1)
                }
            }
        }
    }

    if (previewFullScreen && selectedUri != null) {
        BonPhotoUriPreviewDialog(uri = selectedUri, onDismiss = { previewFullScreen = false })
    }
}

@Composable
fun BonPhotoFileViewerDialog(
    title: String,
    subtitle: String,
    filePath: String,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val bitmap by produceState<Bitmap?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) { ClientPrintAndPhotos.loadScaledBitmap(filePath, 1600) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            shape = RoundedCornerShape(20.dp),
            color = TealDeep950,
            border = BorderStroke(1.5.dp, GoldBanner.copy(alpha = 0.75f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = TealDeep900) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = GoldBanner, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (subtitle.isNotBlank()) {
                                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(TealDeep950)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                                scale = nextScale
                                offset = if (nextScale <= 1.02f) Offset.Zero else offset + pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = "Photo du bon client",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    } else {
                        Text("Photo introuvable sur cet appareil", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun BonPhotoUriPreviewDialog(
    uri: Uri,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) sample *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = TealDeep950,
            border = BorderStroke(1.5.dp, GoldBanner)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = TealDeep900) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Aperçu Photo du Bon", style = MaterialTheme.typography.titleMedium, color = GoldBanner, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Coral500, contentColor = OnDark),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("FERMER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black) }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = "Aperçu Bon",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Chargement...", color = TextMuted)
                    }
                }
            }
        }
    }
}
