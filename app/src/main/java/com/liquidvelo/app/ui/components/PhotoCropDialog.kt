package com.liquidvelo.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.glassPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun PhotoCropDialog(
    imageUri: Uri,
    targetAspectRatio: Float = 16f / 9f,
    onCropConfirmed: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(imageUri) { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    var userScale by remember(imageUri) { mutableFloatStateOf(1f) }
    var userRotation by remember(imageUri) { mutableFloatStateOf(0f) }
    var userOffsetX by remember(imageUri) { mutableFloatStateOf(0f) }
    var userOffsetY by remember(imageUri) { mutableFloatStateOf(0f) }
    var activeViewportWidthPx by remember { mutableFloatStateOf(800f) }

    LaunchedEffect(imageUri) {
        isLoading = true
        sourceBitmap = withContext(Dispatchers.IO) { loadAndOrientBitmap(context, imageUri) }
        isLoading = false
    }

    Dialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0C10))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (!isExporting) onDismiss() }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Text(
                    text = "裁切与旋转背景",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Button(
                    onClick = {
                        val bmp = sourceBitmap ?: return@Button
                        if (isExporting) return@Button
                        isExporting = true
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                cropAndSaveBitmap(
                                    context = context,
                                    source = bmp,
                                    aspectRatio = targetAspectRatio,
                                    viewportWidthPx = activeViewportWidthPx,
                                    userScale = userScale,
                                    userRotation = userRotation,
                                    userOffsetX = userOffsetX,
                                    userOffsetY = userOffsetY
                                )
                            }
                            isExporting = false
                            if (file != null) {
                                onCropConfirmed(file)
                            }
                        }
                    },
                    enabled = !isLoading && !isExporting && sourceBitmap != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = palette.onAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Done,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "完成", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val viewportWidthPx = with(density) { (maxWidth - 16.dp).toPx().coerceAtLeast(100f) }
                val viewportWidthDp = with(density) { viewportWidthPx.toDp() }
                val viewportHeightDp = with(density) { (viewportWidthPx / targetAspectRatio).toDp() }
                activeViewportWidthPx = viewportWidthPx

                if (isLoading) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = palette.accent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "正在解析高质量图像...",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    }
                } else {
                    val bmp = sourceBitmap
                    if (bmp != null) {
                        Box(
                            modifier = Modifier
                                .size(viewportWidthDp, viewportHeightDp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black)
                                .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .pointerInput(bmp) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        userScale = (userScale * zoom).coerceIn(0.6f, 5f)
                                        userOffsetX += pan.x
                                        userOffsetY += pan.y
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = userScale
                                        scaleY = userScale
                                        rotationZ = userRotation
                                        translationX = userOffsetX
                                        translationY = userOffsetY
                                    }
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 1.dp.toPx()
                                val lineColor = Color.White.copy(alpha = 0.25f)
                                val thirdW = size.width / 3f
                                val thirdH = size.height / 3f
                                drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
                                drawLine(lineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
                                drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
                                drawLine(lineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidSlider(
                    value = userScale,
                    onValueChange = { userScale = it },
                    valueRange = 0.6f..4.0f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ToolActionButton(
                        icon = Icons.AutoMirrored.Rounded.RotateLeft,
                        label = "向左 90°",
                        onClick = { userRotation = (userRotation - 90f) % 360f }
                    )
                    ToolActionButton(
                        icon = Icons.AutoMirrored.Rounded.RotateRight,
                        label = "向右 90°",
                        onClick = { userRotation = (userRotation + 90f) % 360f }
                    )
                    ToolActionButton(
                        icon = Icons.Rounded.Refresh,
                        label = "重置比例",
                        onClick = {
                            userScale = 1f
                            userRotation = 0f
                            userOffsetX = 0f
                            userOffsetY = 0f
                        }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "16 : 9 比例 · 确认后自动平铺填满名片背景",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ToolActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .glassPanel(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.14f))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp),
            tint = Color.White
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun loadAndOrientBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        var sampleSize = 1
        while (max(boundsOpts.outWidth, boundsOpts.outHeight) / sampleSize > 2560) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        var rotation = 0f
        try {
            val orientation = ExifInterface(ByteArrayInputStream(bytes))
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            rotation = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (t: Throwable) {
            t.printStackTrace()
        }
        if (rotation == 0f) return decoded
        val matrix = Matrix().apply { postRotate(rotation) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated != decoded) decoded.recycle()
        rotated
    } catch (t: Throwable) {
        t.printStackTrace()
        null
    }
}

private fun cropAndSaveBitmap(
    context: Context,
    source: Bitmap,
    aspectRatio: Float,
    viewportWidthPx: Float,
    userScale: Float,
    userRotation: Float,
    userOffsetX: Float,
    userOffsetY: Float
): File? {
    return try {
        val outWidth = 1280
        val outHeight = (outWidth.toFloat() / aspectRatio).roundToInt()
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(output)
        val safeViewW = viewportWidthPx.coerceAtLeast(1f)
        val safeViewH = safeViewW / aspectRatio
        val exportScale = outWidth.toFloat() / safeViewW
        val baseFitScale = max(safeViewW / source.width, safeViewH / source.height) * userScale

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postRotate(userRotation)
            postScale(baseFitScale, baseFitScale)
            postTranslate(safeViewW / 2f + userOffsetX, safeViewH / 2f + userOffsetY)
            postScale(exportScale, exportScale)
        }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val destFile = File(context.filesDir, "header_banner.jpg")
        FileOutputStream(destFile).use { fos ->
            output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        output.recycle()
        destFile
    } catch (t: Throwable) {
        t.printStackTrace()
        null
    }
}
