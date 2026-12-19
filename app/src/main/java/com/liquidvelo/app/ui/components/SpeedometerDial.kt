package com.liquidvelo.app.ui.components

import android.graphics.BitmapFactory
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.SpeedDecimalTextStyle
import com.liquidvelo.app.theme.SpeedHeroTextStyle
import com.liquidvelo.app.theme.SpeedUnitTextStyle
import com.liquidvelo.app.theme.ThemeManager
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.theme.solidRideCard
import java.io.File
import java.util.Locale

@Composable
fun SpeedometerDial(
    speedKmh: Float,
    maxRecordedSpeed: Float = 0f,
    solidOpaque: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    val safeSpeed = speedKmh.coerceAtLeast(0f)
    val maxScale = ThemeManager.maxSpeedSetting.toFloat().coerceAtLeast(20f)
    val animatedProgress by animateFloatAsState(
        targetValue = (safeSpeed / maxScale).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "speed_progress"
    )

    val bgPath = ThemeManager.speedometerBgPath
    val bgIsVideo = ThemeManager.speedometerBgIsVideo
    val hasValidBg = remember(bgPath) { !bgPath.isNullOrBlank() && File(bgPath).exists() }
    val bgBitmap = remember(bgPath, bgIsVideo, hasValidBg) {
        if (hasValidBg && !bgIsVideo && bgPath != null) {
            runCatching { BitmapFactory.decodeFile(bgPath) }.getOrNull()
        } else {
            null
        }
    }

    val shape = RoundedCornerShape(24.dp)
    val cardModifier = if (solidOpaque) {
        Modifier.solidRideCard(shape = shape, color = palette.surface)
    } else {
        Modifier.glassPanel(shape = shape, color = palette.surface)
    }

    val primaryTextColor = if (hasValidBg) Color.White else palette.primaryText
    val secondaryTextColor = if (hasValidBg) Color.White.copy(alpha = 0.78f) else palette.secondaryText

    val formattedSpeed = String.format(Locale.US, "%.1f", safeSpeed)
    val dotIdx = formattedSpeed.indexOf('.')
    val intPart = if (dotIdx >= 0) formattedSpeed.substring(0, dotIdx) else formattedSpeed
    val decPart = if (dotIdx >= 0) formattedSpeed.substring(dotIdx) else ".0"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(cardModifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasValidBg && bgPath != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
            ) {
                if (bgIsVideo) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoPath(bgPath)
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.setVolume(0f, 0f)
                                    mp.start()
                                }
                            }
                        },
                        modifier = Modifier.matchParentSize()
                    )
                } else if (bgBitmap != null) {
                    Image(
                        bitmap = bgBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(258.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokePx = 14.dp.toPx()
                    val minDim = size.minDimension
                    if (minDim <= strokePx * 2f) return@Canvas
                    val radius = (minDim - strokePx) / 2f
                    if (radius <= 0f) return@Canvas

                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val topLeft = Offset(cx - radius, cy - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    val trackColor = if (hasValidBg) {
                        Color.White.copy(alpha = 0.24f)
                    } else {
                        palette.primaryText.copy(alpha = 0.13f)
                    }

                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    val sweep = (animatedProgress * 270f).coerceAtLeast(2.5f)
                    drawArc(
                        color = palette.accent,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = intPart,
                            style = SpeedHeroTextStyle,
                            color = primaryTextColor
                        )
                        Text(
                            text = decPart,
                            style = SpeedDecimalTextStyle,
                            color = primaryTextColor.copy(alpha = 0.86f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Text(
                        text = "km/h",
                        style = SpeedUnitTextStyle,
                        color = secondaryTextColor
                    )

                    if (maxRecordedSpeed > 0f) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "最大速度 ${String.format(Locale.US, "%.1f km/h", maxRecordedSpeed)}",
                            color = secondaryTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
