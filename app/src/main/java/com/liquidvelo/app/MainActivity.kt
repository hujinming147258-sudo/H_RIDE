package com.liquidvelo.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.core.view.WindowCompat
import com.liquidvelo.app.data.LocationTrackingHelper
import com.liquidvelo.app.data.RideRepository
import com.liquidvelo.app.data.SensorManagerHelper
import com.liquidvelo.app.theme.LiquidVeloTheme
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.ThemeManager
import com.liquidvelo.app.theme.appGlassBackground
import com.liquidvelo.app.ui.components.AppleDockBar
import com.liquidvelo.app.ui.glass.LocalGlassBackdrop
import com.liquidvelo.app.ui.glass.ProvideGlassBackdrop
import com.liquidvelo.app.ui.glass.glassBackdropRoot
import com.liquidvelo.app.ui.glass.rememberGlassBackdrop
import com.liquidvelo.app.ui.screens.HistoryScreen
import com.liquidvelo.app.ui.screens.MapScreen
import com.liquidvelo.app.ui.screens.ProfileScreen
import com.liquidvelo.app.ui.screens.RideActiveScreen
import com.liquidvelo.app.ui.screens.ToolsScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var repository: RideRepository
    private lateinit var sensorHelper: SensorManagerHelper
    private lateinit var trackingHelper: LocationTrackingHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e("HRideCrash", "Uncaught exception on thread: $thread", throwable)
                File(applicationContext.filesDir, "last_crash.txt")
                    .writeText("Thread: ${thread.name}\n${throwable.stackTraceToString()}")
            } catch (t: Throwable) {
                t.printStackTrace()
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.navigationBarColor = 0
        @Suppress("DEPRECATION")
        window.statusBarColor = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        ThemeManager.init(applicationContext)
        repository = RideRepository(applicationContext)
        sensorHelper = SensorManagerHelper(applicationContext)
        trackingHelper = LocationTrackingHelper(applicationContext, sensorHelper)

        setContent {
            LiquidVeloTheme {
                RequestPermissionsFlow(trackingHelper)
                MainAppContainer(repository, trackingHelper)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorHelper.stopListening()
    }
}

@Composable
fun RequestPermissionsFlow(trackingHelper: LocationTrackingHelper) {
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            trackingHelper.startGpsWarmup()
        }
    }

    LaunchedEffect(Unit) {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }
}

@Composable
fun MainAppContainer(
    repository: RideRepository,
    trackingHelper: LocationTrackingHelper
) {
    val _palette = LocalThemePalette.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val scope = rememberCoroutineScope()

    var isRideActive by remember { mutableStateOf(false) }
    var isCountdownActive by remember { mutableStateOf(false) }
    var isHistoryModalActive by remember { mutableStateOf(false) }
    var isProfileModalActive by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val baseBackdrop = rememberGlassBackdrop()
    val contentBackdrop = rememberGlassBackdrop()

    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            selectedTab = pagerState.currentPage
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .appGlassBackground()
                .glassBackdropRoot(baseBackdrop)
        )

        CompositionLocalProvider(LocalGlassBackdrop provides baseBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassBackdropRoot(contentBackdrop)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                    beyondViewportPageCount = 3,
                    userScrollEnabled = !isRideActive &&
                        !isCountdownActive &&
                        !isHistoryModalActive &&
                        !isProfileModalActive &&
                        pagerState.currentPage != 0
                ) { page ->
                    when (page) {
                        0 -> {
                            val isMapVisible = !isRideActive &&
                                (pagerState.currentPage == 0 ||
                                    (pagerState.targetPage == 0 && pagerState.isScrollInProgress))
                            val showOverlay = !isRideActive && !isCountdownActive
                            MapScreen(
                                trackingHelper = trackingHelper,
                                onStartRideConfirmed = {
                                    isCountdownActive = false
                                    try {
                                        trackingHelper.startRide()
                                    } catch (t: Throwable) {
                                        t.printStackTrace()
                                    }
                                    isRideActive = true
                                },
                                isMapVisible = isMapVisible,
                                showHeader = showOverlay,
                                onCountdownVisibilityChanged = { isCountdownActive = it }
                            )
                        }
                        1 -> HistoryScreen(
                            repository = repository,
                            onModalVisibilityChanged = { isHistoryModalActive = it }
                        )
                        2 -> ToolsScreen()
                        3 -> ProfileScreen(
                            repository = repository,
                            onModalVisibilityChanged = { isProfileModalActive = it }
                        )
                    }
                }
            }
        }

        CompositionLocalProvider(LocalGlassBackdrop provides contentBackdrop) {
            if (!isRideActive && !isCountdownActive) {
                AppleDockBar(
                    currentTabIndex = selectedTab,
                    onTabSelected = { index ->
                        selectedTab = index
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    onLocationClick = { trackingHelper.triggerRecenterMap() },
                    onStartRideClick = { trackingHelper.triggerStartRide() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        ProvideGlassBackdrop(baseBackdrop) {
            AnimatedVisibility(
                visible = isRideActive,
                enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.94f),
                exit = fadeOut(tween(200))
            ) {
                RideActiveScreen(
                    trackingHelper = trackingHelper,
                    repository = repository,
                    onFinishRide = {
                        isRideActive = false
                        selectedTab = 1
                        scope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onDiscardRide = {
                        isRideActive = false
                        selectedTab = 0
                        scope.launch { pagerState.animateScrollToPage(0) }
                    }
                )
            }
        }
    }
}
