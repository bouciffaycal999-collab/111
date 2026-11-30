// Casaceram POS
package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import java.io.ByteArrayInputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.TileProduct
import com.example.data.model.TileVisualGeometry
import com.example.data.model.TileVisualKind
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.formatProductDesignation
import com.example.data.model.resolveSemanticSwatchHex
import com.example.data.model.resolveTileVisualGeometry
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber500
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Emerald500
import com.example.ui.theme.OnDark
import com.example.ui.theme.OnGold
import com.example.ui.theme.Purple400
import com.example.ui.theme.Purple500
import com.example.ui.theme.Rose500
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

fun parseCeramicColor(hex: String): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val parsed = when (clean.length) {
            6 -> ("FF$clean").toLong(16)
            8 -> clean.toLong(16)
            else -> 0xFF8C847A
        }
        Color(parsed)
    }.getOrDefault(Color(0xFF8C847A))
}

fun saveProductPhotoFromUri(context: Context, uri: Uri): String? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxOrig / sample > 1400) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val rawDecoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val decoded = if (degrees != 0f) {
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(rawDecoded, 0, 0, rawDecoded.width, rawDecoded.height, matrix, true).also {
                if (it != rawDecoded) rawDecoded.recycle()
            }
        } else {
            rawDecoded
        }
        val maxDim = 900f
        val scale = minOf(maxDim / decoded.width, maxDim / decoded.height, 1f)
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val resized = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } else {
            decoded
        }
        val dir = File(context.filesDir, "product_photos").apply { mkdirs() }
        val dest = File(dir, "tile_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        FileOutputStream(dest).use { out ->
            resized.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        if (resized != decoded) resized.recycle()
        decoded.recycle()
        dest.absolutePath
    }.getOrNull()
}

private val tilePhotoLruCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 1024L).toInt() / 12).coerceIn(4 * 1024, 16 * 1024)
) {
    override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
}

private fun decodeScaledBitmapFromFile(path: String, targetMaxPx: Int = 420): Bitmap? {
    val cacheKey = "$targetMaxPx:$path"
    tilePhotoLruCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }
    return runCatching {
        val file = File(path)
        if (!file.exists() || file.length() <= 0L || !file.canRead()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) return null
        var sample = 1
        while (maxDim / sample > targetMaxPx) {
            sample *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )?.also { bmp ->
            tilePhotoLruCache.put(cacheKey, bmp)
        }
    }.getOrNull()
}

@Composable
fun TileSwatchImage(
    imageUrl: String,
    colorHex: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    dimension: String = "",
    categorie: String = "",
    productName: String = "",
    colorName: String = "",
    proportionalFrame: Boolean = false
) {
    val effectiveHex = remember(colorHex, productName, colorName) {
        resolveSemanticSwatchHex(colorHex = colorHex, productName = productName, colorName = colorName)
    }
    val swatchColor = remember(effectiveHex) { parseCeramicColor(effectiveHex) }
    val geometry = remember(dimension, categorie, productName) {
        resolveTileVisualGeometry(dimension = dimension, categorie = categorie, productName = productName)
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val trimmed = remember(imageUrl) { imageUrl.trim() }
    val isRemoteHttp = remember(trimmed) {
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }
    val isContentUri = remember(trimmed) {
        trimmed.startsWith("content://", ignoreCase = true)
    }
    val localPath = remember(trimmed, isRemoteHttp, isContentUri) {
        if (trimmed.isBlank() || isRemoteHttp || isContentUri) null
        else if (trimmed.startsWith("file://", ignoreCase = true)) {
            Uri.parse(trimmed).path ?: trimmed.removePrefix("file://")
        } else {
            trimmed
        }
    }
    val cachedLocalBitmap = remember(localPath) {
        localPath?.let { p -> tilePhotoLruCache.get("420:$p")?.takeIf { !it.isRecycled } }
    }
    val localBitmap by produceState<Bitmap?>(initialValue = cachedLocalBitmap, key1 = localPath) {
        if (localPath == null) {
            value = null
        } else if (value == null || value?.isRecycled == true) {
            value = withContext(Dispatchers.IO) { decodeScaledBitmapFromFile(localPath, 420) }
        }
    }
    val context = LocalContext.current
    val contentRequest = remember(trimmed, isContentUri, context) {
        if (!isContentUri) null
        else ImageRequest.Builder(context)
            .data(Uri.parse(trimmed))
            .size(480)
            .crossfade(false)
            .build()
    }

    val stageBg = if (proportionalFrame) Slate950 else swatchColor
    Box(
        modifier = modifier
            .clip(shape)
            .background(stageBg),
        contentAlignment = Alignment.Center
    ) {
        if (proportionalFrame) {
            ProportionalCeramicStageFallback(
                baseColor = swatchColor,
                geometry = geometry
            )
        } else {
            CeramicSwatchFallback(swatchColor)
        }
        val bmp = localBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (contentRequest != null) {
            AsyncImage(
                model = contentRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private val STAGE_BG_BRUSH = Brush.verticalGradient(
    colors = listOf(Color(0xFF161C33), Color(0xFF0B0E1A))
)
private val STAGE_GRID_COLOR = Color(0xFF2B345E).copy(alpha = 0.50f)

@Composable
private fun ProportionalCeramicStageFallback(
    baseColor: Color,
    geometry: TileVisualGeometry
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Modern luminous dark ceramic showcase stage
        drawRect(brush = STAGE_BG_BRUSH)
        // Subtle technical scale grid for visual size comparison
        val gridPaint = STAGE_GRID_COLOR
        val stepX = size.width / 4f
        val stepY = size.height / 3f
        for (i in 1..3) {
            drawLine(gridPaint, Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 1f)
        }
        for (j in 1..2) {
            drawLine(gridPaint, Offset(0f, stepY * j), Offset(size.width, stepY * j), strokeWidth = 1f)
        }

        val minSide = minOf(size.width, size.height)
        val isSquare = kotlin.math.abs(geometry.widthFraction - geometry.heightFraction) < 0.02f
        val shapeW: Float
        val shapeH: Float
        if (isSquare) {
            val s = (minSide * geometry.widthFraction).coerceAtLeast(18f)
            shapeW = s
            shapeH = s
        } else {
            shapeW = (size.width * geometry.widthFraction).coerceAtLeast(24f)
            val aspectTarget = geometry.heightFraction / geometry.widthFraction.coerceAtLeast(0.1f)
            val naturalH = if (geometry.kind == TileVisualKind.TILE) {
                (shapeW * aspectTarget).coerceAtMost(size.height * 0.84f)
            } else {
                size.height * geometry.heightFraction
            }
            shapeH = naturalH.coerceAtLeast(10f)
        }

        val left = (size.width - shapeW) / 2f
        val top = (size.height - shapeH) / 2f
        val cornerPx = when (geometry.kind) {
            TileVisualKind.BAGUETTE, TileVisualKind.CORDON -> 3.dp.toPx()
            TileVisualKind.SACK -> 8.dp.toPx()
            else -> 4.dp.toPx()
        }
        val outlineColor = if (
            baseColor.red < 0.16f && baseColor.green < 0.16f && baseColor.blue < 0.16f
        ) {
            Color(0xFF94A3B8) // High-contrast silver outline for Noir accessories
        } else {
            Color.White.copy(alpha = 0.55f)
        }

        // Ambient drop shadow behind ceramic piece
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(left + 2.dp.toPx(), top + 3.dp.toPx()),
            size = Size(shapeW, shapeH),
            cornerRadius = CornerRadius(cornerPx, cornerPx)
        )

        // Primary ceramic body fill
        val bodyBrush = Brush.linearGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(alpha = 0.86f),
                Color.Black.copy(alpha = 0.22f).let { overlay ->
                    Color(
                        red = (baseColor.red * 0.84f + overlay.red * 0.16f).coerceIn(0f, 1f),
                        green = (baseColor.green * 0.84f + overlay.green * 0.16f).coerceIn(0f, 1f),
                        blue = (baseColor.blue * 0.84f + overlay.blue * 0.16f).coerceIn(0f, 1f),
                        alpha = 1f
                    )
                }
            ),
            start = Offset(left, top),
            end = Offset(left + shapeW, top + shapeH)
        )
        drawRoundRect(
            brush = bodyBrush,
            topLeft = Offset(left, top),
            size = Size(shapeW, shapeH),
            cornerRadius = CornerRadius(cornerPx, cornerPx)
        )

        // Visual motif / accessory surface cues for rapid visual memory
        when (geometry.kind) {
            TileVisualKind.MOTIF_MOZAIK -> {
                val cols = 4
                val rows = 3
                val cellW = shapeW / cols
                val cellH = shapeH / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val shade = if ((r + c) % 2 == 0) 0.28f else 0.10f
                        drawRect(
                            color = Color.White.copy(alpha = shade),
                            topLeft = Offset(left + c * cellW + 1.5f, top + r * cellH + 1.5f),
                            size = Size((cellW - 3f).coerceAtLeast(2f), (cellH - 3f).coerceAtLeast(2f))
                        )
                    }
                }
            }
            TileVisualKind.MOTIF_DOUCHE -> {
                val waveColor = Color.White.copy(alpha = 0.42f)
                for (i in 1..4) {
                    val x = left + shapeW * (i / 5f)
                    drawLine(
                        color = waveColor,
                        start = Offset(x, top + shapeH * 0.14f),
                        end = Offset(x, top + shapeH * 0.86f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            TileVisualKind.MOTIF_SALLE_BAIN -> {
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = minOf(shapeW, shapeH) * 0.28f,
                    center = Offset(left + shapeW * 0.5f, top + shapeH * 0.5f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            TileVisualKind.MOTIF_CUISINE -> {
                val accent = Color.White.copy(alpha = 0.35f)
                drawLine(accent, Offset(left + shapeW * 0.12f, top + shapeH * 0.28f), Offset(left + shapeW * 0.88f, top + shapeH * 0.28f), strokeWidth = 1.8.dp.toPx())
                drawLine(accent, Offset(left + shapeW * 0.12f, top + shapeH * 0.72f), Offset(left + shapeW * 0.88f, top + shapeH * 0.72f), strokeWidth = 1.8.dp.toPx())
            }
            TileVisualKind.BAGUETTE -> {
                // Specular aluminum / brass sheen + end corner notch
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(left + 4f, top + shapeH * 0.32f),
                    end = Offset(left + shapeW - 4f, top + shapeH * 0.32f),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(left + shapeW - shapeH * 0.9f, top),
                    size = Size(shapeH * 0.9f, shapeH)
                )
            }
            TileVisualKind.CORDON -> {
                // Carved trim dual edge lines + diamond bead hint
                drawLine(Color.White.copy(alpha = 0.42f), Offset(left, top + shapeH * 0.28f), Offset(left + shapeW, top + shapeH * 0.28f), strokeWidth = 1.1.dp.toPx())
                drawLine(Color.Black.copy(alpha = 0.32f), Offset(left, top + shapeH * 0.72f), Offset(left + shapeW, top + shapeH * 0.72f), strokeWidth = 1.1.dp.toPx())
            }
            TileVisualKind.PLINTHE, TileVisualKind.FRISE -> {
                // Top bevel glaze edge
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(left + 2f, top + 2.dp.toPx()),
                    end = Offset(left + shapeW - 2f, top + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
            TileVisualKind.TACO -> {
                // Centered diamond bevel inside taco insert
                val p = Path().apply {
                    moveTo(left + shapeW * 0.5f, top + 3.dp.toPx())
                    lineTo(left + shapeW - 3.dp.toPx(), top + shapeH * 0.5f)
                    lineTo(left + shapeW * 0.5f, top + shapeH - 3.dp.toPx())
                    lineTo(left + 3.dp.toPx(), top + shapeH * 0.5f)
                    close()
                }
                drawPath(p, color = Color.White.copy(alpha = 0.28f))
            }
            TileVisualKind.SACK -> {
                // Bag label strap across center
                drawRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(left + 2.dp.toPx(), top + shapeH * 0.36f),
                    size = Size(shapeW - 4.dp.toPx(), shapeH * 0.26f)
                )
            }
            TileVisualKind.TILE -> {
                // Crisp subtle architectural porcelain sheen diagonal
                drawLine(
                    color = Color.White.copy(alpha = 0.26f),
                    start = Offset(left + 2f, top + 2f),
                    end = Offset(left + shapeW - 2f, top + 2f),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
        }

        // Sharp edge stroke so size differences stand out effortlessly
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(left, top),
            size = Size(shapeW, shapeH),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

@Composable
private fun CeramicSwatchFallback(baseColor: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    baseColor,
                    baseColor.copy(alpha = 0.82f),
                    Slate950.copy(alpha = 0.28f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        // Subtle architectural ceramic sheen highlight
        drawLine(
            color = Slate100.copy(alpha = 0.16f),
            start = Offset(0f, 1.5f),
            end = Offset(size.width, 1.5f),
            strokeWidth = 2f
        )
        val jointColor = Slate950.copy(alpha = 0.42f)
        drawLine(
            color = jointColor,
            start = Offset(size.width * 0.5f, 0f),
            end = Offset(size.width * 0.5f, size.height),
            strokeWidth = 1.5f
        )
        drawLine(
            color = jointColor,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.5f
        )
    }
}

@Composable
fun ProductPhotoLightboxDialog(
    product: TileProduct,
    onDismiss: () -> Unit,
    onCheckDepotDispo: () -> Unit,
    onOpenCalculator: (() -> Unit)? = null,
    onUpdatePhoto: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onUpdatePhoto != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    saveProductPhotoFromUri(context, uri)
                }
                if (!savedPath.isNullOrBlank()) {
                    onUpdatePhoto(savedPath)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .testTag("product_photo_lightbox"),
                shape = RoundedCornerShape(24.dp),
                color = Slate900,
                border = BorderStroke(1.5.dp, Slate700)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Slate950,
                        border = BorderStroke(1.dp, Slate700)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = formatProductDesignation(product),
                                style = MaterialTheme.typography.titleLarge,
                                color = Slate100,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${product.usine} • ${product.dimension} • ${product.finition.replaceFirstChar { it.uppercase() }} • ${product.choix}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Amber400,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TileSwatchImage(
                        imageUrl = product.image,
                        colorHex = product.color,
                        contentDescription = product.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp),
                        cornerRadius = 18.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate950,
                            border = BorderStroke(1.dp, Cyan500.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${product.finition.replaceFirstChar { it.uppercase() }} • ${product.choix}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Cyan300,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Emerald950,
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (product.isSoldByPiece && product.prixPiece > 0.0) {
                                    "${formatDa(product.prixPiece)} / pc"
                                } else {
                                    "${formatDa(product.prix)} / m²"
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = Emerald300,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    val isPieceProduct = product.isSoldByPiece || com.example.data.model.isTile120x60(product.dimension)
                    val is8x45 = com.example.data.model.isPlinthe8x45(product.dimension)
                    Text(
                        text = when {
                            isPieceProduct -> "Vente à la pièce • Couleur : ${product.colorName}"
                            is8x45 -> "Vente par carton (${product.pcs.coerceAtLeast(1)} pcs/crt) • Couleur : ${product.colorName}"
                            else -> "Colisage : ${formatM2(product.m2Carton)} m²/ctn • Couleur : ${product.colorName}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate100,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (product.description.isNotBlank()) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                    }

                    if (onUpdatePhoto != null) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("lightbox_change_photo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, Purple500)
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = Purple400, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (product.image.isBlank()) "Ajouter une Photo du Produit" else "Changer la Photo du Produit",
                                color = Purple400,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCheckDepotDispo,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("lightbox_dispo_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan500, contentColor = OnGold)
                        ) {
                            Icon(Icons.Default.Warehouse, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dispo Dépôt", fontWeight = FontWeight.Black)
                        }

                        if (onOpenCalculator != null) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenCalculator()
                                },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(52.dp)
                                    .testTag("lightbox_calc_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = OnGold)
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Calculer & Ajouter", fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Big Prominent Red Exit Button
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("lightbox_close_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Rose500, contentColor = OnDark)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fermer la photo", modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("FERMER", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
