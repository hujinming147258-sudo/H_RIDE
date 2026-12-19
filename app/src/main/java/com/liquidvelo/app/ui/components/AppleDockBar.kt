package com.liquidvelo.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastFirstOrNull
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.liquidGlass
import com.liquidvelo.app.ui.glass.glassBackdropRoot
import com.liquidvelo.app.ui.glass.rememberGlassBackdrop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class NavigationTab(
    val title: String,
    val icon: ImageVector
) {
    RIDE("骑行", Icons.AutoMirrored.Rounded.DirectionsBike),
    HISTORY("记录", Icons.Rounded.History),
    TOOLS("工具", Icons.Rounded.Build),
    PROFILE("我的", Icons.Rounded.Person)
}

@Composable
fun AppleDockBar(
    currentTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    onLocationClick: () -> Unit = {},
    onStartRideClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val scope = rememberCoroutineScope()
    val tabs = NavigationTab.entries
    val tabCount = tabs.size
    val maxTabFloat = (tabCount - 1).toFloat()

    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun vibrateTick() {
        runCatching {
            vibrator?.vibrate(VibrationEffect.createOneShot(14L, 65))
        }
    }

    var isTouched by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var committedTab by remember { mutableIntStateOf(currentTabIndex) }
    var lastHoveredTab by remember { mutableIntStateOf(currentTabIndex) }
    var dragSpeedTarget by remember { mutableFloatStateOf(0f) }

    val indicatorPos = remember { Animatable(currentTabIndex.toFloat()) }

    val touchScale by animateFloatAsState(
        targetValue = if (isTouched) 1.07f else 1f,
        animationSpec = spring(0.74f, 440f),
        label = "dock_touch_scale"
    )
    val dockBasePressScale by animateFloatAsState(
        targetValue = if (isTouched) 1.015f else 1f,
        animationSpec = spring(0.78f, 480f),
        label = "dock_base_scale"
    )
    val smoothedDragSpeed by animateFloatAsState(
        targetValue = dragSpeedTarget,
        animationSpec = spring(0.8f, 380f),
        label = "dock_drag_speed"
    )
    val mainTabExtrasProgress by animateFloatAsState(
        targetValue = if (currentTabIndex == 0) 1f else 0f,
        animationSpec = spring(0.82f, 420f),
        label = "dock_extras_progress"
    )

    var isLocPressed by remember { mutableStateOf(false) }
    val locScale by animateFloatAsState(
        targetValue = if (isLocPressed) 1.1f else 1f,
        animationSpec = spring(0.72f, 460f),
        label = "loc_scale"
    )

    var isStartPressed by remember { mutableStateOf(false) }
    val startScale by animateFloatAsState(
        targetValue = if (isStartPressed) 1.1f else 1f,
        animationSpec = spring(0.72f, 460f),
        label = "start_scale"
    )

    LaunchedEffect(currentTabIndex) {
        committedTab = currentTabIndex
        lastHoveredTab = currentTabIndex
        if (!isDragging) {
            indicatorPos.animateTo(currentTabIndex.toFloat(), spring(0.8f, 520f))
        }
    }

    val latestCurrentTabIndex by rememberUpdatedState(currentTabIndex)
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)
    val dockBackdrop = rememberGlassBackdrop()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (mainTabExtrasProgress > 0.02f) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .graphicsLayer {
                        alpha = mainTabExtrasProgress
                        translationY = (1f - mainTabExtrasProgress) * 28f
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer {
                            scaleX = locScale
                            scaleY = locScale
                        }
                        .liquidGlass(
                            shape = CircleShape,
                            backgroundColor = palette.surface,
                            elevation = 14.dp,
                            blurRadius = 3.5.dp,
                            refractionHeight = 14.dp,
                            refractionAmount = 24.dp,
                            lighten = 0.56f,
                            chromaticAberration = isLocPressed
                        )
                        .pointerInput(onLocationClick) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                isLocPressed = true
                                var releasedInside = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            releasedInside = (change.position - down.position).getDistance() < 28.dp.toPx()
                                            break
                                        }
                                    }
                                } finally {
                                    isLocPressed = false
                                }
                                if (releasedInside) {
                                    vibrateTick()
                                    onLocationClick()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "定位当前位置",
                        tint = palette.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .graphicsLayer {
                            scaleX = startScale
                            scaleY = startScale
                        }
                        .liquidGlass(
                            shape = CircleShape,
                            backgroundColor = palette.accent,
                            elevation = 16.dp,
                            blurRadius = 3.dp,
                            refractionHeight = 14.dp,
                            refractionAmount = 24.dp,
                            lighten = 0.68f,
                            chromaticAberration = isStartPressed
                        )
                        .pointerInput(onStartRideClick) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                isStartPressed = true
                                var releasedInside = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            releasedInside = (change.position - down.position).getDistance() < 28.dp.toPx()
                                            break
                                        }
                                    }
                                } finally {
                                    isStartPressed = false
                                }
                                if (releasedInside) {
                                    vibrateTick()
                                    onStartRideClick()
                                }
                            }
                        }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "开始骑行",
                            tint = palette.onAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "开始骑行",
                            color = palette.onAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .graphicsLayer {
                    scaleX = dockBasePressScale
                    scaleY = dockBasePressScale
                }
                .liquidGlass(
                    shape = RoundedCornerShape(999.dp),
                    backgroundColor = palette.surface,
                    elevation = 18.dp,
                    blurRadius = 4.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 28.dp,
                    lighten = 0.48f
                )
                .glassBackdropRoot(dockBackdrop)
                .padding(5.dp)
        ) {
            val density = LocalDensity.current
            val tabWidthDp = maxWidth / tabCount
            val tabWidthPx = with(density) { tabWidthDp.toPx().coerceAtLeast(1f) }
            val latestTabWidthPx by rememberUpdatedState(tabWidthPx)
            val latestMaxTabFloat by rememberUpdatedState(maxTabFloat)
            val latestTabCount by rememberUpdatedState(tabCount)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabCount) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isTouched = true
                            isDragging = true
                            dragSpeedTarget = 0f
                            val tappedIdx = (down.position.x / latestTabWidthPx)
                                .toInt()
                                .coerceIn(0, latestTabCount - 1)
                            lastHoveredTab = tappedIdx
                            var prevX = down.position.x
                            var moved = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val dx = change.position.x - prevX
                                    if (abs(change.position.x - down.position.x) > 8.dp.toPx()) {
                                        moved = true
                                    }
                                    prevX = change.position.x
                                    if (moved) {
                                        dragSpeedTarget = (abs(dx) / 18f).coerceIn(0f, 1f)
                                        val frac = ((change.position.x - latestTabWidthPx / 2f) / latestTabWidthPx)
                                            .coerceIn(0f, latestMaxTabFloat)
                                        scope.launch { indicatorPos.snapTo(frac) }
                                        val hovered = frac.roundToInt().coerceIn(0, latestTabCount - 1)
                                        if (hovered != lastHoveredTab) {
                                            lastHoveredTab = hovered
                                            vibrateTick()
                                        }
                                    }
                                }
                            } finally {
                                val target = if (moved) {
                                    indicatorPos.value.roundToInt().coerceIn(0, latestTabCount - 1)
                                } else {
                                    tappedIdx
                                }
                                isTouched = false
                                isDragging = false
                                dragSpeedTarget = 0f
                                if (target != latestCurrentTabIndex) {
                                    vibrateTick()
                                    committedTab = target
                                    latestOnTabSelected(target)
                                }
                                scope.launch {
                                    indicatorPos.animateTo(target.toFloat(), spring(0.76f, 480f))
                                }
                            }
                        }
                    }
            ) {
                val indicatorXPx = (indicatorPos.value * tabWidthPx).roundToInt()
                val stretchX = touchScale + smoothedDragSpeed * 0.09f
                val stretchY = touchScale - smoothedDragSpeed * 0.05f

                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorXPx, 0) }
                        .width(tabWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = stretchX
                            scaleY = stretchY
                        }
                        .liquidGlass(
                            shape = CircleShape,
                            backgroundColor = palette.accent,
                            elevation = if (isTouched) 10.dp else 4.dp,
                            blurRadius = 2.dp,
                            refractionHeight = 11.dp,
                            refractionAmount = 20.dp,
                            lighten = 0.22f,
                            backdropOverride = dockBackdrop,
                            chromaticAberration = isTouched,
                            highlight = {
                                Highlight(
                                    width = 0.85.dp,
                                    blurRadius = 0.5.dp,
                                    alpha = if (isTouched) 0.65f else 0.35f,
                                    style = HighlightStyle.Default
                                )
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 6.dp,
                                    offset = DpOffset(0.dp, 2.dp),
                                    alpha = if (isTouched) 0.24f else 0.12f
                                )
                            }
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { index, tab ->
                        val activeIdx = indicatorPos.value.roundToInt().coerceIn(0, tabs.lastIndex)
                        val isSelected = index == activeIdx
                        val tint = if (isSelected) palette.accent else palette.secondaryText
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(interactionSource = null, indication = null) {
                                    vibrateTick()
                                    onTabSelected(index)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.title,
                                color = tint,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
