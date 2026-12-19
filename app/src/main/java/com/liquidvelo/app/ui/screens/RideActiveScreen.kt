package com.liquidvelo.app.ui.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.liquidvelo.app.data.LocationTrackingHelper
import com.liquidvelo.app.data.RideRepository
import com.liquidvelo.app.model.RideRecord
import com.liquidvelo.app.model.RideTrackPoint
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.SignalDangerRed
import com.liquidvelo.app.theme.SignalSafeGreen
import com.liquidvelo.app.theme.SignalWarningAmber
import com.liquidvelo.app.theme.liquidGlass
import com.liquidvelo.app.theme.solidRideCard
import com.liquidvelo.app.ui.components.ElevationChart
import com.liquidvelo.app.ui.components.GForceRadarView
import com.liquidvelo.app.ui.components.SpeedometerDial
import com.liquidvelo.app.ui.glass.InteractiveHighlight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.util.Locale
import kotlin.math.max

@Composable
fun RideActiveScreen(
    trackingHelper: LocationTrackingHelper,
    repository: RideRepository,
    onFinishRide: () -> Unit,
    onDiscardRide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    val rideState by trackingHelper.rideState.collectAsState()
    val gpsStatus by trackingHelper.gpsStatus.collectAsState()
    val gForceData by trackingHelper.sensorHelper.gForceFlow.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }

    val hours = rideState.elapsedSeconds / 3600L
    val minutes = (rideState.elapsedSeconds % 3600L) / 60L
    val seconds = rideState.elapsedSeconds % 60L
    val elapsedStr = if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (rideState.isPaused) SignalWarningAmber else SignalSafeGreen)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (rideState.isPaused) "已暂停" else "实时记录中",
                        color = palette.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceContainerHigh)
                        .clickable { showExitDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "退出或暂停",
                        tint = palette.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            SpeedometerDial(
                speedKmh = rideState.currentSpeedKmh,
                maxRecordedSpeed = rideState.maxSpeedKmh,
                solidOpaque = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlanceCard(
                    label = "骑行耗时",
                    value = elapsedStr,
                    modifier = Modifier.weight(1f)
                )
                GlanceCard(
                    label = "累计里程",
                    value = "${String.format(Locale.US, "%.2f", rideState.distanceKm)} km",
                    modifier = Modifier.weight(1f),
                    valueColor = palette.accent
                )
                GlanceCard(
                    label = "当前海拔",
                    value = "${String.format(Locale.US, "%.0f", rideState.currentAltitudeM)} m",
                    modifier = Modifier.weight(1f)
                )
            }

            GForceRadarView(
                gX = gForceData.gX,
                gY = gForceData.gY,
                totalG = gForceData.totalG,
                peakG = max(rideState.maxG, gForceData.peakG),
                solidOpaque = true
            )

            ElevationChart(
                points = rideState.trackPoints,
                elevationGainM = rideState.elevationGainM,
                currentAltitudeM = rideState.currentAltitudeM,
                solidOpaque = true
            )

            SafeTrajectoryMinimap(
                trackPoints = rideState.trackPoints,
                currentLat = gpsStatus.latitude,
                currentLng = gpsStatus.longitude,
                hasGpsFix = gpsStatus.isGranted && !gpsStatus.isSearching,
                solidOpaquePills = true
            )

            Spacer(modifier = Modifier.height(20.dp))
        }

        if (showExitDialog) {
            ExitSafetyDialog(
                isPaused = rideState.isPaused,
                onPauseToggle = {
                    if (rideState.isPaused) {
                        trackingHelper.resumeRide()
                    } else {
                        trackingHelper.pauseRide()
                    }
                    showExitDialog = false
                },
                onComplete3SecondHold = {
                    val finalState = trackingHelper.stopRide()
                    val pts = finalState.trackPoints
                    val avgSpeed = if (finalState.elapsedSeconds > 0L) {
                        finalState.distanceKm / (finalState.elapsedSeconds.toDouble() / 3600.0)
                    } else {
                        0.0
                    }
                    val maxSpd = max(
                        finalState.maxSpeedKmh.toDouble(),
                        pts.maxOfOrNull { it.speedKmh.toDouble() } ?: 0.0
                    )
                    val maxAlt = pts.maxOfOrNull { it.altitude } ?: finalState.currentAltitudeM
                    val minAlt = pts.minOfOrNull { it.altitude } ?: finalState.currentAltitudeM
                    val avgG = if (pts.isEmpty()) 1.0f else pts.map { it.totalG }.average().toFloat()
                    val distLabel = String.format(Locale.US, "%.2f km", finalState.distanceKm)
                    val now = System.currentTimeMillis()
                    repository.saveRide(
                        RideRecord(
                            title = "骑行记录 $distLabel",
                            startTime = now - finalState.elapsedSeconds * 1000L,
                            endTime = now,
                            durationSeconds = finalState.elapsedSeconds,
                            distanceKm = finalState.distanceKm,
                            avgSpeedKmh = avgSpeed,
                            maxSpeedKmh = maxSpd,
                            elevationGainM = finalState.elevationGainM,
                            maxAltitudeM = maxAlt,
                            minAltitudeM = minAlt,
                            maxGForce = finalState.maxG,
                            avgGForce = avgG,
                            points = pts
                        )
                    )
                    showExitDialog = false
                    onFinishRide()
                },
                onDiscardWithoutSaving = {
                    trackingHelper.stopRide()
                    showExitDialog = false
                    onDiscardRide()
                },
                onCancelDialog = {
                    showExitDialog = false
                }
            )
        }
    }
}

@Composable
private fun SafeTrajectoryMinimap(
    trackPoints: List<RideTrackPoint>,
    currentLat: Double,
    currentLng: Double,
    hasGpsFix: Boolean,
    solidOpaquePills: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    var isSatelliteActive by remember { mutableStateOf(false) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var hasCenteredInitialFix by remember { mutableStateOf(false) }

    val latestPoints by rememberUpdatedState(trackPoints)
    val latestLat by rememberUpdatedState(currentLat)
    val latestLng by rememberUpdatedState(currentLng)
    val accentArgb = palette.accent.toArgb()

    LaunchedEffect(hasGpsFix, currentLat, currentLng, trackPoints.size) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (hasGpsFix && !hasCenteredInitialFix) {
            hasCenteredInitialFix = true
            mv.controller.setZoom(16.0)
            mv.controller.animateTo(GeoPoint(currentLat, currentLng))
        }
        mv.invalidate()
    }

    DisposableEffect(mapViewRef) {
        mapViewRef?.onResume()
        onDispose { mapViewRef?.onPause() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .solidRideCard(shape = RoundedCornerShape(20.dp), color = palette.surface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "实时轨迹记录",
                    color = palette.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${trackPoints.size} 个轨迹点",
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surfaceContainerHigh)
                        .clickable { isSatelliteActive = !isSatelliteActive }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isSatelliteActive) "卫星" else "道路",
                        color = palette.primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceContainerHigh)
                        .clickable {
                            mapViewRef?.controller?.animateTo(GeoPoint(latestLat, latestLng))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "定位当前位置",
                        tint = palette.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(if (isSatelliteActive) ArcGisSatelliteSource else TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                        controller.setZoom(15.5)
                        controller.setCenter(GeoPoint(latestLat, latestLng))
                        overlays.add(object : Overlay() {
                            private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = 9f
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                            }
                            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                color = android.graphics.Color.WHITE
                            }

                            override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
                                if (shadow) return
                                val pts = latestPoints
                                pathPaint.color = accentArgb
                                if (pts.size >= 2) {
                                    val path = android.graphics.Path()
                                    val pt = Point()
                                    pts.forEachIndexed { idx, tp ->
                                        mapView.projection.toPixels(GeoPoint(tp.latitude, tp.longitude), pt)
                                        if (idx == 0) path.moveTo(pt.x.toFloat(), pt.y.toFloat())
                                        else path.lineTo(pt.x.toFloat(), pt.y.toFloat())
                                    }
                                    canvas.drawPath(path, pathPaint)
                                }
                                if (pts.isNotEmpty()) {
                                    val startPt = Point()
                                    mapView.projection.toPixels(
                                        GeoPoint(pts.first().latitude, pts.first().longitude),
                                        startPt
                                    )
                                    dotPaint.color = SignalSafeGreen.toArgb()
                                    canvas.drawCircle(startPt.x.toFloat(), startPt.y.toFloat(), 11f, borderPaint)
                                    canvas.drawCircle(startPt.x.toFloat(), startPt.y.toFloat(), 7.5f, dotPaint)
                                }
                                val curPt = Point()
                                mapView.projection.toPixels(GeoPoint(latestLat, latestLng), curPt)
                                dotPaint.color = accentArgb
                                canvas.drawCircle(curPt.x.toFloat(), curPt.y.toFloat(), 13f, borderPaint)
                                canvas.drawCircle(curPt.x.toFloat(), curPt.y.toFloat(), 8.5f, dotPaint)
                            }
                        })
                        mapViewRef = this
                    }
                },
                update = { mv ->
                    val desired = if (isSatelliteActive) ArcGisSatelliteSource else TileSourceFactory.MAPNIK
                    if (mv.tileProvider.tileSource.name() != desired.name()) {
                        mv.setTileSource(desired)
                    }
                    mv.invalidate()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SignalSafeGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "起点", color = palette.secondaryText, fontSize = 11.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "当前与轨迹", color = palette.secondaryText, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun GlanceCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    val palette = LocalThemePalette.current
    Column(
        modifier = modifier
            .solidRideCard(shape = RoundedCornerShape(18.dp), color = palette.surface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = palette.secondaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor ?: palette.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun ExitSafetyDialog(
    isPaused: Boolean,
    onPauseToggle: () -> Unit,
    onComplete3SecondHold: () -> Unit,
    onDiscardWithoutSaving: () -> Unit,
    onCancelDialog: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val scope = rememberCoroutineScope()

    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun vibrateTick() {
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(18L, 75)) }
    }

    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var holdJob by remember { mutableStateOf<Job?>(null) }

    val outerProgressAlpha by animateFloatAsState(
        targetValue = if (isHolding) 1f else 0.35f,
        animationSpec = tween(220),
        label = "hold_alpha"
    )
    val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }

    Dialog(
        onDismissRequest = onCancelDialog,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .solidRideCard(shape = RoundedCornerShape(28.dp), color = palette.surface)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "骑行控制中心",
                    color = palette.primaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(24.dp))

                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ComposeCanvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = outerProgressAlpha }
                    ) {
                        val strokePx = 8.dp.toPx()
                        drawArc(
                            color = palette.primaryText.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        if (holdProgress > 0f) {
                            drawArc(
                                color = palette.accent,
                                startAngle = -90f,
                                sweepAngle = holdProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                backgroundColor = palette.accent,
                                elevation = 14.dp,
                                blurRadius = 3.dp,
                                refractionHeight = 12.dp,
                                refractionAmount = 22.dp,
                                lighten = 0.68f,
                                chromaticAberration = isHolding,
                                highlight = {
                                    val p = if (isHolding) 1f else interactiveHighlight.pressProgress.coerceIn(0f, 1f)
                                    if (p > 0.02f) {
                                        Highlight(
                                            width = 0.9.dp,
                                            blurRadius = 0.5.dp,
                                            alpha = p * 0.6f,
                                            style = HighlightStyle.Default
                                        )
                                    } else null
                                },
                                innerShadow = {
                                    if (isHolding) {
                                        InnerShadow(
                                            radius = 8.dp,
                                            offset = DpOffset(0.dp, 2.dp),
                                            color = palette.accent.copy(alpha = 0.35f)
                                        )
                                    } else null
                                },
                                layerBlock = {
                                    val s = if (isHolding) 1.05f else 1f
                                    scaleX = s
                                    scaleY = s
                                }
                            )
                            .then(interactiveHighlight.modifier)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    isHolding = true
                                    holdProgress = 0f
                                    vibrateTick()
                                    holdJob?.cancel()
                                    holdJob = scope.launch {
                                        val startMs = System.currentTimeMillis()
                                        var lastSecTick = 0
                                        while (isActive && isHolding) {
                                            val elapsed = System.currentTimeMillis() - startMs
                                            val frac = (elapsed / 3000f).coerceIn(0f, 1f)
                                            holdProgress = frac
                                            val sec = (elapsed / 1000L).toInt()
                                            if (sec > lastSecTick && sec < 3) {
                                                lastSecTick = sec
                                                vibrateTick()
                                            }
                                            if (frac >= 1f) {
                                                vibrateTick()
                                                isHolding = false
                                                onComplete3SecondHold()
                                                break
                                            }
                                            delay(16L)
                                        }
                                    }
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                        }
                                    } finally {
                                        isHolding = false
                                        holdJob?.cancel()
                                        holdProgress = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isHolding) {
                                    "${((1f - holdProgress) * 3f).toInt() + 1}s"
                                } else {
                                    "长按3秒"
                                },
                                color = palette.onAccent,
                                fontSize = if (isHolding) 28.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "完成并保存",
                                color = palette.onAccent.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surfaceContainerHigh)
                            .clickable(onClick = onPauseToggle)
                            .padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPaused) "继续记录" else "暂停记录",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SignalDangerRed.copy(alpha = 0.14f))
                            .clickable(onClick = onDiscardWithoutSaving)
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "放弃记录",
                            color = SignalDangerRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onCancelDialog)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "返回码表",
                        color = palette.secondaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
