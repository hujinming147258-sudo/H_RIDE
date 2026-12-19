package com.liquidvelo.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidvelo.app.model.RideTrackPoint
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.theme.solidRideCard
import java.util.Locale

private fun sampleElevationSpline(values: List<Double>, fraction: Float): Double {
    if (values.isEmpty()) return 0.0
    if (values.size == 1) return values.first()
    val scaled = fraction.coerceIn(0f, 1f) * (values.size - 1)
    val idx = scaled.toInt().coerceIn(0, values.size - 2)
    val nextIdx = (idx + 1).coerceAtMost(values.size - 1)
    val t = (scaled - idx).coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return values[idx] + (values[nextIdx] - values[idx]) * smooth.toDouble()
}

@Composable
fun ElevationChart(
    points: List<RideTrackPoint>,
    elevationGainM: Double,
    currentAltitudeM: Double = 0.0,
    solidOpaque: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    var touchFraction by remember { mutableStateOf<Float?>(null) }

    val altitudes = remember(points, currentAltitudeM) {
        if (points.size >= 2) {
            points.map { it.altitude }
        } else {
            val base = points.firstOrNull()?.altitude ?: currentAltitudeM
            listOf(base, base)
        }
    }

    val minAlt = remember(altitudes) { altitudes.minOrNull() ?: currentAltitudeM }
    val maxAlt = remember(altitudes) {
        val mx = altitudes.maxOrNull() ?: currentAltitudeM
        if (mx - minAlt < 1.0) minAlt + 1.0 else mx
    }
    val activeFraction = touchFraction ?: 1f
    val inspectedAlt = remember(altitudes, activeFraction) {
        sampleElevationSpline(altitudes, activeFraction)
    }

    val outerShape = RoundedCornerShape(20.dp)
    val outerCardModifier = if (solidOpaque) {
        Modifier.solidRideCard(shape = outerShape, color = palette.surface)
    } else {
        Modifier.glassPanel(shape = outerShape, color = palette.surface)
    }

    val pillShape = RoundedCornerShape(14.dp)
    val pillModifier = if (solidOpaque) {
        Modifier.solidRideCard(shape = pillShape, color = palette.surfaceContainerHigh, elevation = 0.dp)
    } else {
        Modifier.glassPanel(shape = pillShape, color = palette.surfaceContainerHigh)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(outerCardModifier)
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "海拔轮廓分析",
                    color = palette.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "累计爬升 +${String.format(Locale.US, "%.1f", elevationGainM)} m",
                    color = palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(pillModifier)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", inspectedAlt)} m",
                    color = palette.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "最高 ${String.format(Locale.US, "%.0f", altitudes.maxOrNull() ?: currentAltitudeM)}m · 最低 ${String.format(Locale.US, "%.0f", minAlt)}m",
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(altitudes) {
                            detectTapGestures(
                                onPress = { offset ->
                                    touchFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    tryAwaitRelease()
                                    touchFraction = null
                                }
                            )
                        }
                        .pointerInput(altitudes) {
                            detectHorizontalDragGestures(
                                onDragEnd = { touchFraction = null },
                                onDragCancel = { touchFraction = null },
                                onHorizontalDrag = { change, _ ->
                                    touchFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                }
                            )
                        }
                ) {
                    if (altitudes.size < 2) return@Canvas
                    val w = size.width
                    val h = size.height
                    val span = (maxAlt - minAlt).toFloat().coerceAtLeast(1f)

                    fun altToY(alt: Double): Float {
                        val norm = ((alt - minAlt).toFloat() / span).coerceIn(0f, 1f)
                        return h - norm * (h - 28f) - 14f
                    }

                    val linePath = Path()
                    val fillPath = Path()
                    for (i in 0..100) {
                        val frac = i / 100f
                        val x = frac * w
                        val y = altToY(sampleElevationSpline(altitudes, frac))
                        if (i == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.22f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = palette.accent,
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val markerX = (activeFraction * w).coerceIn(0f, w)
                    val markerY = altToY(inspectedAlt)
                    val markerCenter = Offset(markerX, markerY)

                    drawLine(
                        color = palette.primaryText.copy(alpha = 0.35f),
                        start = Offset(markerX, 0f),
                        end = Offset(markerX, h),
                        strokeWidth = 1.4f
                    )
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.32f),
                        radius = 10f,
                        center = markerCenter
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 5.5f,
                        center = markerCenter
                    )
                    drawCircle(
                        color = palette.onAccent,
                        radius = 2.5f,
                        center = markerCenter
                    )
                }
            }
        }
    }
}
