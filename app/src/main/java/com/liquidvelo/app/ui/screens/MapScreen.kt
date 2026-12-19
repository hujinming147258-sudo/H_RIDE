package com.liquidvelo.app.ui.screens

import android.Manifest
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.liquidvelo.app.data.LocationTrackingHelper
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.SignalGpsActive
import com.liquidvelo.app.theme.SignalWarningAmber
import com.liquidvelo.app.theme.liquidGlass
import com.liquidvelo.app.ui.components.CountdownOverlay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.util.Locale

val ArcGisSatelliteSource: OnlineTileSourceBase = object : OnlineTileSourceBase(
    "ArcGIS_World_Imagery",
    0,
    19,
    256,
    "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$zoom/$y/$x$mImageFilenameEnding"
    }
}

@Composable
fun MapScreen(
    trackingHelper: LocationTrackingHelper,
    onStartRideConfirmed: () -> Unit,
    isMapVisible: Boolean = true,
    showHeader: Boolean = true,
    onCountdownVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val gpsStatus by trackingHelper.gpsStatus.collectAsState()

    var isSatelliteMode by remember { mutableStateOf(false) }
    var showCountdown by remember { mutableStateOf(false) }
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var hasCenteredUserLocation by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            trackingHelper.startGpsWarmup()
        }
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid", android.content.Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = context.packageName
    }

    LaunchedEffect(showCountdown) {
        onCountdownVisibilityChanged(showCountdown)
    }

    LaunchedEffect(trackingHelper) {
        trackingHelper.recenterMapEvent.collect {
            val mv = mapViewInstance ?: return@collect
            if (!gpsStatus.isGranted) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            mv.controller.animateTo(GeoPoint(gpsStatus.latitude, gpsStatus.longitude))
            if (mv.zoomLevelDouble < 15.5) {
                mv.controller.setZoom(16.0)
            }
        }
    }

    LaunchedEffect(trackingHelper) {
        trackingHelper.startRideEvent.collect {
            showCountdown = true
        }
    }

    LaunchedEffect(gpsStatus.isGranted, gpsStatus.isSearching, gpsStatus.latitude, gpsStatus.longitude) {
        val mv = mapViewInstance ?: return@LaunchedEffect
        if (gpsStatus.isGranted && !gpsStatus.isSearching && !hasCenteredUserLocation) {
            hasCenteredUserLocation = true
            mv.controller.setZoom(16.0)
            mv.controller.animateTo(GeoPoint(gpsStatus.latitude, gpsStatus.longitude))
        }
        mv.invalidate()
    }

    DisposableEffect(isMapVisible, mapViewInstance) {
        val mv = mapViewInstance
        if (isMapVisible) {
            mv?.onResume()
        } else {
            mv?.onPause()
        }
        onDispose {
            mv?.onPause()
        }
    }

    val accentArgb = palette.accent.toArgb()

    Box(modifier = modifier.fillMaxSize()) {
        if (isMapVisible) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(if (isSatelliteMode) ArcGisSatelliteSource else TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                        controller.setZoom(15.5)
                        controller.setCenter(GeoPoint(gpsStatus.latitude, gpsStatus.longitude))

                        overlays.add(object : Overlay() {
                            private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                            }
                            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                color = android.graphics.Color.WHITE
                            }
                            private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                            }

                            override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
                                if (shadow) return
                                val status = trackingHelper.gpsStatus.value
                                val pt = Point()
                                mapView.projection.toPixels(GeoPoint(status.latitude, status.longitude), pt)
                                haloPaint.color = accentArgb
                                haloPaint.alpha = 56
                                dotPaint.color = accentArgb
                                canvas.drawCircle(pt.x.toFloat(), pt.y.toFloat(), 32f, haloPaint)
                                canvas.drawCircle(pt.x.toFloat(), pt.y.toFloat(), 15f, borderPaint)
                                canvas.drawCircle(pt.x.toFloat(), pt.y.toFloat(), 10.5f, dotPaint)
                            }
                        })
                        mapViewInstance = this
                    }
                },
                update = { mv ->
                    val targetSource = if (isSatelliteMode) ArcGisSatelliteSource else TileSourceFactory.MAPNIK
                    if (mv.tileProvider.tileSource.name() != targetSource.name()) {
                        mv.setTileSource(targetSource)
                    }
                    mv.invalidate()
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(999.dp),
                            backgroundColor = palette.surface,
                            elevation = 12.dp,
                            lighten = 0.62f
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLocked = gpsStatus.isGranted && !gpsStatus.isSearching
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isLocked) SignalGpsActive else SignalWarningAmber)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLocked) {
                            "GPS正常 · ±${String.format(Locale.US, "%.0f", gpsStatus.accuracyM)}m"
                        } else {
                            "搜寻 GPS..."
                        },
                        color = palette.primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .liquidGlass(
                            shape = RoundedCornerShape(999.dp),
                            backgroundColor = palette.surface,
                            elevation = 12.dp,
                            lighten = 0.62f
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { isSatelliteMode = !isSatelliteMode }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isSatelliteMode) "卫星影像" else "道路矢量",
                        color = palette.primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showCountdown) {
            CountdownOverlay(
                onCountdownFinished = {
                    showCountdown = false
                    onStartRideConfirmed()
                },
                onCancel = {
                    showCountdown = false
                }
            )
        }
    }
}
