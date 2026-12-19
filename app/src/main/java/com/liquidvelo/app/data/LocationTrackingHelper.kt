package com.liquidvelo.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import com.liquidvelo.app.model.LiveRideState
import com.liquidvelo.app.model.RideTrackPoint
import com.liquidvelo.app.service.CyclingTrackingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

data class GpsStatus(
    val isGranted: Boolean = false,
    val isSearching: Boolean = true,
    val accuracyM: Float = 0f,
    val altitudeM: Double = 0.0,
    val speedKmh: Float = 0f,
    val latitude: Double = 31.2304,
    val longitude: Double = 121.4737
)

class LocationTrackingHelper(
    private val context: Context,
    val sensorHelper: SensorManagerHelper
) : LocationListener {

    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _rideState = MutableStateFlow(LiveRideState())
    val rideState: StateFlow<LiveRideState> = _rideState.asStateFlow()

    private val _gpsStatus = MutableStateFlow(GpsStatus())
    val gpsStatus: StateFlow<GpsStatus> = _gpsStatus.asStateFlow()

    private val _recenterMapEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val recenterMapEvent: SharedFlow<Unit> = _recenterMapEvent.asSharedFlow()

    private val _startRideEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val startRideEvent: SharedFlow<Unit> = _startRideEvent.asSharedFlow()

    private var trackingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile
    private var latestLocation: Location? = null

    @Volatile
    private var lastLocationNanos: Long = 0L

    private val locationWindow = ArrayDeque<TimedLocation>()
    private var distanceAnchorLocation: Location? = null
    private var distanceAnchorNanos: Long = 0L
    private var lastRecordedTrackPointLocation: Location? = null

    private var smoothedSpeedKmh: Float = 0f
    private var smoothedAltitude: Double = 0.0
    private var hasInitializedAltitude: Boolean = false
    private var lastElevationReferenceAlt: Double? = null

    private data class TimedLocation(
        val location: Location,
        val timeNanos: Long
    )

    init {
        startGpsWarmup()
    }

    fun triggerRecenterMap() {
        _recenterMapEvent.tryEmit(Unit)
    }

    fun triggerStartRide() {
        _startRideEvent.tryEmit(Unit)
    }

    @SuppressLint("MissingPermission")
    fun startGpsWarmup() {
        try {
            val lm = locationManager ?: return
            val mainLooper = Looper.getMainLooper()

            val gpsLoc = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
            val fusedLoc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { lm.getLastKnownLocation(LocationManager.FUSED_PROVIDER) }.getOrNull()
            } else {
                null
            }
            val netLoc = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()

            val bestLoc = when {
                gpsLoc != null && gpsLoc.hasAccuracy() && gpsLoc.accuracy < 40.0f -> gpsLoc
                fusedLoc != null && fusedLoc.hasAccuracy() && fusedLoc.accuracy < 40.0f -> fusedLoc
                gpsLoc != null -> gpsLoc
                fusedLoc != null -> fusedLoc
                else -> netLoc
            }
            if (bestLoc != null) {
                onLocationChanged(bestLoc)
            }

            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0.0f, this, mainLooper)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    if (lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                        lm.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 500L, 0.0f, this, mainLooper)
                    }
                }
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000L, 0.0f, this, mainLooper)
            }
        } catch (_: SecurityException) {
            _gpsStatus.value = _gpsStatus.value.copy(isGranted = false, isSearching = true)
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    fun startRide() {
        try {
            sensorHelper.startListening()
        } catch (t: Throwable) {
            t.printStackTrace()
        }
        startGpsWarmup()

        val nowNanos = SystemClock.elapsedRealtimeNanos()
        synchronized(locationWindow) {
            locationWindow.clear()
            latestLocation?.let { loc ->
                locationWindow.add(TimedLocation(Location(loc), nowNanos))
            }
        }
        distanceAnchorLocation = latestLocation?.let { Location(it) }
        distanceAnchorNanos = nowNanos
        lastRecordedTrackPointLocation = null
        smoothedSpeedKmh = 0f
        lastElevationReferenceAlt = null

        val initialPoints = ArrayList<RideTrackPoint>()
        val loc = latestLocation
        val initialAlt = smoothedAltitude
        if (loc != null) {
            lastRecordedTrackPointLocation = Location(loc)
            val g = sensorHelper.gForceFlow.value
            initialPoints.add(
                RideTrackPoint(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitude = initialAlt,
                    speedKmh = 0f,
                    timestamp = System.currentTimeMillis(),
                    gX = g.gX,
                    gY = g.gY,
                    gZ = g.gZ,
                    totalG = g.totalG
                )
            )
        }

        _rideState.value = LiveRideState(
            isRiding = true,
            isPaused = false,
            currentSpeedKmh = 0f,
            distanceKm = 0.0,
            elapsedSeconds = 0L,
            currentAltitudeM = initialAlt,
            trackPoints = initialPoints
        )

        try {
            CyclingTrackingService.startService(context)
        } catch (t: Throwable) {
            t.printStackTrace()
        }

        trackingJob?.cancel()
        trackingJob = scope.launch {
            while (isActive && _rideState.value.isRiding) {
                delay(1000L)
                if (!_rideState.value.isPaused) {
                    try {
                        processTick()
                    } catch (t: Throwable) {
                        t.printStackTrace()
                    }
                }
            }
        }
    }

    fun pauseRide() {
        smoothedSpeedKmh = 0f
        synchronized(locationWindow) {
            locationWindow.clear()
        }
        distanceAnchorLocation = null
        _rideState.value = _rideState.value.copy(isPaused = true, currentSpeedKmh = 0f)
    }

    fun resumeRide() {
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        synchronized(locationWindow) {
            locationWindow.clear()
            latestLocation?.let { loc ->
                locationWindow.add(TimedLocation(Location(loc), nowNanos))
            }
        }
        distanceAnchorLocation = latestLocation?.let { Location(it) }
        distanceAnchorNanos = nowNanos
        _rideState.value = _rideState.value.copy(isPaused = false)
    }

    fun stopRide(): LiveRideState {
        val finalState = _rideState.value
        sensorHelper.stopListening()
        trackingJob?.cancel()
        trackingJob = null
        synchronized(locationWindow) {
            locationWindow.clear()
        }
        CyclingTrackingService.stopService(context)
        _rideState.value = LiveRideState(isRiding = false)
        return finalState
    }

    private fun updateFusedAltitude(loc: Location?): Double {
        if (loc == null) return smoothedAltitude
        val isNetwork = loc.provider == LocationManager.NETWORK_PROVIDER
        val goodAccuracy = !loc.hasAccuracy() || loc.accuracy < 40.0f
        if (loc.hasAltitude() && loc.altitude != 0.0 && !isNetwork && goodAccuracy) {
            val alt = loc.altitude
            if (!hasInitializedAltitude) {
                smoothedAltitude = alt
                hasInitializedAltitude = true
            } else if (abs(alt - smoothedAltitude) < 60.0) {
                smoothedAltitude += (alt - smoothedAltitude) * 0.2
            }
        }
        return smoothedAltitude
    }

    private fun processTick() {
        val current = _rideState.value
        val newElapsed = current.elapsedSeconds + 1L
        val gData = sensorHelper.gForceFlow.value
        val loc = latestLocation
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val fusedAlt = updateFusedAltitude(loc)

        if ((nowNanos - lastLocationNanos) / 1_000_000L > 3500L) {
            smoothedSpeedKmh = if (smoothedSpeedKmh < 0.4f) 0f else smoothedSpeedKmh * 0.65f
        }

        var elevationGain = current.elevationGainM
        if (hasInitializedAltitude) {
            val refAlt = lastElevationReferenceAlt
            if (refAlt == null) {
                lastElevationReferenceAlt = fusedAlt
            } else {
                val delta = fusedAlt - refAlt
                if (delta >= 1.0) {
                    elevationGain += delta
                    lastElevationReferenceAlt = fusedAlt
                } else if (delta <= -1.0) {
                    lastElevationReferenceAlt = fusedAlt
                }
            }
        }

        val updatedPoints = if (loc != null) {
            val prevRecorded = lastRecordedTrackPointLocation
            val dist = prevRecorded?.distanceTo(loc) ?: Float.MAX_VALUE
            if (prevRecorded == null || dist >= 1.5f || (dist >= 0.7f && smoothedSpeedKmh >= 0.4f)) {
                lastRecordedTrackPointLocation = Location(loc)
                current.trackPoints + RideTrackPoint(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    altitude = fusedAlt,
                    speedKmh = smoothedSpeedKmh,
                    timestamp = System.currentTimeMillis(),
                    gX = gData.gX,
                    gY = gData.gY,
                    gZ = gData.gZ,
                    totalG = gData.totalG
                )
            } else {
                current.trackPoints
            }
        } else {
            current.trackPoints
        }

        val validMaxSpeed = if (smoothedSpeedKmh in 0.5f..120.0f) smoothedSpeedKmh else 0f
        _rideState.value = current.copy(
            currentSpeedKmh = smoothedSpeedKmh,
            elapsedSeconds = newElapsed,
            currentAltitudeM = fusedAlt,
            elevationGainM = elevationGain,
            gX = gData.gX,
            gY = gData.gY,
            gZ = gData.gZ,
            totalG = gData.totalG,
            maxG = max(current.maxG, gData.peakG),
            maxSpeedKmh = max(current.maxSpeedKmh, validMaxSpeed),
            trackPoints = updatedPoints
        )

        CyclingTrackingService.updateMetrics(context, smoothedSpeedKmh, current.distanceKm, newElapsed)
    }

    override fun onLocationChanged(location: Location) {
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val provider = location.provider ?: ""
        val dtMs = (nowNanos - lastLocationNanos) / 1_000_000L

        if (provider == LocationManager.NETWORK_PROVIDER && latestLocation != null && dtMs < 12_000L) {
            return
        }
        if (location.hasAccuracy() && location.accuracy > 50.0f && latestLocation != null) {
            return
        }
        if (dtMs < 200L && latestLocation != null) {
            val newAcc = if (location.hasAccuracy()) location.accuracy else 999.0f
            val oldAcc = latestLocation?.let { if (it.hasAccuracy()) it.accuracy else 999.0f } ?: 999.0f
            if (!location.hasSpeed() && newAcc >= oldAcc) {
                return
            }
        }

        latestLocation = location
        lastLocationNanos = nowNanos

        synchronized(locationWindow) {
            locationWindow.addLast(TimedLocation(Location(location), nowNanos))
            while (locationWindow.isNotEmpty() && nowNanos - locationWindow.first().timeNanos > 4_500_000_000L) {
                locationWindow.removeFirst()
            }
        }

        val fusedAlt = updateFusedAltitude(location)

        val candidateSpeed: Float? = if (location.hasSpeed() && location.speed >= 0.45f) {
            (location.speed * 3.6f).coerceIn(0f, 130.0f)
        } else {
            var bestRef: TimedLocation? = null
            synchronized(locationWindow) {
                var bestDiff = Long.MAX_VALUE
                for (entry in locationWindow) {
                    val age = nowNanos - entry.timeNanos
                    if (age in 700_000_000L..2_800_000_000L) {
                        val diff = abs(age - 1_300_000_000L)
                        if (diff < bestDiff) {
                            bestDiff = diff
                            bestRef = entry
                        }
                    }
                }
            }
            val ref = bestRef
            if (ref != null) {
                val dtSec = (nowNanos - ref.timeNanos) / 1.0e9
                val dist = ref.location.distanceTo(location)
                if (dtSec >= 0.5) {
                    val spd = ((dist.toDouble() / dtSec) * 3.6).toFloat()
                    when {
                        dist < 0.35f -> 0f
                        smoothedSpeedKmh < 1.0f && spd > 20.0f && dist < 15.0f -> 0f
                        else -> spd.coerceIn(0f, 110.0f)
                    }
                } else {
                    null
                }
            } else {
                null
            }
        }

        if (candidateSpeed != null) {
            smoothedSpeedKmh = if (candidateSpeed >= 0.4f) {
                if (smoothedSpeedKmh < 0.3f) {
                    candidateSpeed
                } else {
                    candidateSpeed * 0.65f + smoothedSpeedKmh * 0.35f
                }
            } else {
                val decayed = smoothedSpeedKmh * 0.5f
                if (decayed < 0.25f) 0f else decayed
            }
        }

        val current = _rideState.value
        var newDistanceKm = current.distanceKm
        if (current.isRiding && !current.isPaused) {
            val anchor = distanceAnchorLocation
            if (anchor == null) {
                distanceAnchorLocation = Location(location)
                distanceAnchorNanos = nowNanos
            } else {
                val stepDist = anchor.distanceTo(location)
                val stepSec = ((nowNanos - distanceAnchorNanos) / 1.0e9).coerceAtLeast(0.1)
                if (stepDist >= 0.65f && smoothedSpeedKmh >= 0.4f) {
                    newDistanceKm += stepDist.toDouble() / 1000.0
                    distanceAnchorLocation = Location(location)
                    distanceAnchorNanos = nowNanos
                } else if (stepSec > 6.0) {
                    distanceAnchorLocation = Location(location)
                    distanceAnchorNanos = nowNanos
                }
            }
        }

        _gpsStatus.value = GpsStatus(
            isGranted = true,
            isSearching = false,
            accuracyM = if (location.hasAccuracy()) location.accuracy else 5.0f,
            altitudeM = fusedAlt,
            speedKmh = smoothedSpeedKmh,
            latitude = location.latitude,
            longitude = location.longitude
        )

        if (!current.isRiding || current.isPaused) return

        val validMaxSpeed = if (smoothedSpeedKmh in 0.5f..120.0f) smoothedSpeedKmh else 0f
        _rideState.value = current.copy(
            currentSpeedKmh = smoothedSpeedKmh,
            distanceKm = newDistanceKm,
            currentAltitudeM = fusedAlt,
            maxSpeedKmh = max(current.maxSpeedKmh, validMaxSpeed)
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit
}
