package com.liquidvelo.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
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

@Composable
fun LiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    accentColor: Color? = null,
    trackColor: Color? = null
) {
    val palette = LocalThemePalette.current
    val resolvedAccent = accentColor ?: palette.accent
    val resolvedTrack = trackColor ?: palette.surfaceContainerHighest.copy(alpha = 0.72f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)

    fun toNormalized(v: Float): Float =
        ((v.coerceIn(valueRange.start, valueRange.endInclusive) - valueRange.start) / span).coerceIn(0f, 1f)

    fun quantize(norm: Float): Float {
        val clamped = norm.coerceIn(0f, 1f)
        val raw = valueRange.start + clamped * span
        if (steps <= 0) return raw
        val stepSize = span / (steps + 1)
        val idx = ((raw - valueRange.start) / stepSize).roundToInt().coerceIn(0, steps + 1)
        return (valueRange.start + idx * stepSize).coerceIn(valueRange.start, valueRange.endInclusive)
    }

    var isTouched by remember { mutableStateOf(false) }
    val sliderScaleX by animateFloatAsState(
        targetValue = if (isTouched) 1.03f else 1f,
        animationSpec = spring(0.76f, 460f),
        label = "slider_sx"
    )
    val sliderScaleY by animateFloatAsState(
        targetValue = if (isTouched) 1.12f else 1f,
        animationSpec = spring(0.76f, 460f),
        label = "slider_sy"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isTouched) 1.18f else 1f,
        animationSpec = spring(0.72f, 480f),
        label = "thumb_scale"
    )

    val norm = toNormalized(value)
    val trackBackdrop = rememberGlassBackdrop()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .graphicsLayer {
                scaleX = sliderScaleX
                scaleY = sliderScaleY
            }
            .pointerInput(valueRange, steps, isRtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isTouched = true
                    val thumbHalfPx = 18.dp.toPx()
                    val usableW = (size.width - thumbHalfPx * 2f).coerceAtLeast(1f)
                    fun normForX(x: Float): Float {
                        val raw = ((x - thumbHalfPx) / usableW).coerceIn(0f, 1f)
                        return if (isRtl) 1f - raw else raw
                    }
                    latestOnValueChange(quantize(normForX(down.position.x)))
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            latestOnValueChange(quantize(normForX(change.position.x)))
                        }
                    } finally {
                        isTouched = false
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val thumbW = 36.dp
        val thumbH = 24.dp
        val maxOffsetPx = with(density) { (maxWidth - thumbW).coerceAtLeast(0.dp).toPx() }
        val thumbX = (norm * maxOffsetPx).roundToInt()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(resolvedTrack)
                .glassBackdropRoot(trackBackdrop)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(norm.coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(resolvedAccent)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbX, 0) }
                .size(thumbW, thumbH)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .liquidGlass(
                    shape = RoundedCornerShape(999.dp),
                    backgroundColor = Color.White,
                    elevation = if (isTouched) 10.dp else 6.dp,
                    blurRadius = 2.dp,
                    refractionHeight = 10.dp,
                    refractionAmount = 18.dp,
                    lighten = 0.72f,
                    backdropOverride = trackBackdrop,
                    chromaticAberration = isTouched,
                    highlight = {
                        Highlight(
                            width = 0.8.dp,
                            blurRadius = 0.5.dp,
                            alpha = if (isTouched) 0.7f else 0.35f,
                            style = HighlightStyle.Default
                        )
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 5.dp,
                            offset = DpOffset(0.dp, 1.5.dp),
                            alpha = 0.16f
                        )
                    }
                )
        )
    }
}

@Composable
fun LiquidSegmentedSlider(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    fontSize: TextUnit = 13.sp,
    fontFamily: FontFamily? = null,
    accentColor: Color? = null,
    trackColor: Color? = null,
    useGlass: Boolean = true
) {
    if (options.isEmpty()) return

    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val scope = rememberCoroutineScope()
    val resolvedAccent = accentColor ?: palette.accent
    val resolvedTrack = trackColor ?: palette.surfaceContainerHigh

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
            vibrator?.vibrate(VibrationEffect.createOneShot(12L, 60))
        }
    }

    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val slotCount = options.size
    val maxSlotFloat = (slotCount - 1).coerceAtLeast(1).toFloat()

    val indicatorSlot = remember { Animatable(safeSelected.toFloat()) }
    var isTouched by remember { mutableStateOf(false) }
    var lastHoveredSlot by remember { mutableIntStateOf(safeSelected) }
    var dragSpeedTarget by remember { mutableFloatStateOf(0f) }

    val trackPressScale by animateFloatAsState(
        targetValue = if (isTouched) 1.015f else 1f,
        animationSpec = spring(0.78f, 520f),
        label = "seg_track_scale"
    )
    val smoothedDragSpeed by animateFloatAsState(
        targetValue = dragSpeedTarget,
        animationSpec = spring(0.8f, 380f),
        label = "seg_drag_speed"
    )

    LaunchedEffect(safeSelected) {
        if (!isTouched) {
            indicatorSlot.animateTo(safeSelected.toFloat(), spring(0.82f, 560f))
        }
        lastHoveredSlot = safeSelected
    }

    val pillShape = RoundedCornerShape(999.dp)
    val containerBackdrop = rememberGlassBackdrop()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = trackPressScale
                scaleY = trackPressScale
            }
            .then(
                if (useGlass) {
                    Modifier.liquidGlass(
                        shape = pillShape,
                        backgroundColor = resolvedTrack,
                        elevation = 6.dp,
                        blurRadius = 4.dp,
                        refractionHeight = 10.dp,
                        refractionAmount = 16.dp,
                        lighten = 0.52f
                    )
                } else {
                    Modifier
                        .clip(pillShape)
                        .background(resolvedTrack, pillShape)
                }
            )
            .glassBackdropRoot(containerBackdrop)
            .padding(4.dp)
    ) {
        val density = LocalDensity.current
        val slotWidthDp = maxWidth / slotCount
        val slotWidthPx = with(density) { slotWidthDp.toPx().coerceAtLeast(1f) }
        val latestSlotWidthPx by rememberUpdatedState(slotWidthPx)
        val latestMaxSlotFloat by rememberUpdatedState(maxSlotFloat)
        val latestSlotCount by rememberUpdatedState(slotCount)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slotCount) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isTouched = true
                        dragSpeedTarget = 0f
                        val startSlot = (down.position.x / latestSlotWidthPx)
                            .toInt()
                            .coerceIn(0, latestSlotCount - 1)
                        lastHoveredSlot = startSlot
                        scope.launch {
                            indicatorSlot.animateTo(startSlot.toFloat(), spring(0.82f, 650f))
                        }
                        var prevX = down.position.x
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - prevX
                                prevX = change.position.x
                                dragSpeedTarget = (abs(dx) / 20f).coerceIn(0f, 1f)
                                val frac = ((change.position.x - latestSlotWidthPx / 2f) / latestSlotWidthPx)
                                    .coerceIn(0f, latestMaxSlotFloat)
                                scope.launch { indicatorSlot.snapTo(frac) }
                                val hovered = frac.roundToInt().coerceIn(0, latestSlotCount - 1)
                                if (hovered != lastHoveredSlot) {
                                    lastHoveredSlot = hovered
                                    vibrateTick()
                                    latestOnSelect(hovered)
                                }
                            }
                        } finally {
                            isTouched = false
                            dragSpeedTarget = 0f
                            val finalSlot = indicatorSlot.value.roundToInt().coerceIn(0, latestSlotCount - 1)
                            if (finalSlot != safeSelected) {
                                latestOnSelect(finalSlot)
                            }
                            scope.launch {
                                indicatorSlot.animateTo(finalSlot.toFloat(), spring(0.78f, 520f))
                            }
                        }
                    }
                }
        ) {
            val offsetXPx = (indicatorSlot.value * slotWidthPx).roundToInt()
            val stretchX = 1f + smoothedDragSpeed * 0.08f + if (isTouched) 0.04f else 0f
            val stretchY = 1f - smoothedDragSpeed * 0.04f + if (isTouched) 0.05f else 0f

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetXPx, 0) }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = stretchX
                        scaleY = stretchY
                    }
                    .then(
                        if (useGlass) {
                            Modifier.liquidGlass(
                                shape = CircleShape,
                                backgroundColor = resolvedAccent,
                                elevation = if (isTouched) 8.dp else 4.dp,
                                blurRadius = 2.dp,
                                refractionHeight = 9.dp,
                                refractionAmount = 16.dp,
                                lighten = 0.78f,
                                backdropOverride = containerBackdrop,
                                chromaticAberration = isTouched
                            )
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(resolvedAccent, CircleShape)
                        }
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val selected = index == indicatorSlot.value.roundToInt().coerceIn(0, options.lastIndex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(interactionSource = null, indication = null) {
                                vibrateTick()
                                latestOnSelect(index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) palette.onAccent else palette.secondaryText,
                            fontSize = fontSize,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
