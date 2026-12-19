package com.liquidvelo.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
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
import com.liquidvelo.app.theme.liquidInteractiveButton
import com.liquidvelo.app.ui.glass.glassBackdropRoot
import com.liquidvelo.app.ui.glass.rememberGlassBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class OverlayPhase {
    SLIDE_TO_START,
    COUNTING_DOWN
}

@Composable
fun CountdownOverlay(
    onCountdownFinished: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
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

    fun vibrateSingleTick() {
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(18L, 70)) }
    }

    fun vibrateTwice() {
        runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 40L, 80L, 50L), -1)) }
    }

    var phase by remember { mutableStateOf(OverlayPhase.SLIDE_TO_START) }
    var displayDigit by remember { mutableIntStateOf(3) }
    val sweepProgress = remember { Animatable(1f) }
    var hasFinished by remember { mutableStateOf(false) }
    var isZoomingOut by remember { mutableStateOf(false) }

    fun finishSafely() {
        if (!hasFinished) {
            hasFinished = true
            onCountdownFinished()
        }
    }

    val zoomScale by animateFloatAsState(
        targetValue = if (isZoomingOut) 1.18f else 1f,
        animationSpec = tween(260),
        label = "countdown_zoom"
    )
    val zoomAlpha by animateFloatAsState(
        targetValue = if (isZoomingOut) 0f else 1f,
        animationSpec = tween(260),
        label = "countdown_alpha"
    )

    LaunchedEffect(phase) {
        if (phase == OverlayPhase.COUNTING_DOWN) {
            for (digit in 3 downTo 1) {
                displayDigit = digit
                vibrateSingleTick()
                sweepProgress.snapTo(1f)
                sweepProgress.animateTo(0f, tween(980, easing = LinearEasing))
            }
            vibrateTwice()
            isZoomingOut = true
            delay(220L)
            finishSafely()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.84f * zoomAlpha))
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                alpha = zoomAlpha
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.92f)) togetherWith
                    (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.06f))
            },
            label = "overlay_phase"
        ) { currentPhase ->
            if (currentPhase == OverlayPhase.SLIDE_TO_START) {
                val trackWidthDp = 280.dp
                val trackHeightDp = 64.dp
                val handleSizeDp = 52.dp
                val trackPaddingDp = 6.dp
                val density = LocalDensity.current
                val maxDragPx = with(density) { (trackWidthDp - handleSizeDp - trackPaddingDp * 2).toPx() }
                val handleOffsetX = remember { Animatable(0f) }
                var isHandleTouched by remember { mutableStateOf(false) }
                var dragSpeedTarget by remember { mutableFloatStateOf(0f) }

                val trackPressScale by animateFloatAsState(
                    targetValue = if (isHandleTouched) 1.02f else 1f,
                    animationSpec = spring(0.76f, 460f),
                    label = "track_press"
                )
                val effectiveScale by animateFloatAsState(
                    targetValue = if (isHandleTouched) 1.08f else 1f,
                    animationSpec = spring(0.72f, 440f),
                    label = "handle_scale"
                )
                val smoothedDragSpeed by animateFloatAsState(
                    targetValue = dragSpeedTarget,
                    animationSpec = spring(0.8f, 380f),
                    label = "handle_speed"
                )
                val trackBackdrop = rememberGlassBackdrop()

                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "准备就绪",
                        color = palette.primaryText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(42.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .width(trackWidthDp)
                            .height(trackHeightDp)
                            .graphicsLayer {
                                scaleX = trackPressScale
                                scaleY = trackPressScale
                            }
                            .liquidGlass(
                                shape = RoundedCornerShape(999.dp),
                                backgroundColor = palette.surfaceContainerHighest,
                                elevation = 16.dp,
                                blurRadius = 4.dp,
                                refractionHeight = 14.dp,
                                refractionAmount = 24.dp,
                                lighten = 0.52f
                            )
                            .glassBackdropRoot(trackBackdrop)
                            .padding(trackPaddingDp)
                    ) {
                        val progress = (handleOffsetX.value / maxDragPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

                        Text(
                            text = "右滑开始骑行  >>>",
                            color = palette.secondaryText.copy(alpha = (1f - progress * 1.4f).coerceIn(0f, 0.85f)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(start = 34.dp)
                        )

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(handleOffsetX.value.roundToInt(), 0) }
                                .size(handleSizeDp)
                                .graphicsLayer {
                                    scaleX = effectiveScale + smoothedDragSpeed * 0.08f
                                    scaleY = effectiveScale - smoothedDragSpeed * 0.04f
                                }
                                .liquidGlass(
                                    shape = CircleShape,
                                    backgroundColor = palette.accent,
                                    elevation = if (isHandleTouched) 12.dp else 6.dp,
                                    blurRadius = 2.dp,
                                    refractionHeight = 12.dp,
                                    refractionAmount = 20.dp,
                                    lighten = 0.72f,
                                    backdropOverride = trackBackdrop,
                                    chromaticAberration = isHandleTouched,
                                    highlight = {
                                        Highlight(
                                            width = 0.85.dp,
                                            blurRadius = 0.4.dp,
                                            alpha = if (isHandleTouched) 0.56f else 0.25f,
                                            style = HighlightStyle.Default
                                        )
                                    },
                                    innerShadow = {
                                        InnerShadow(
                                            radius = if (isHandleTouched) 9.dp else 5.dp,
                                            offset = DpOffset(0.dp, 2.dp),
                                            alpha = 0.24f
                                        )
                                    }
                                )
                                .pointerInput(maxDragPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        isHandleTouched = true
                                        dragSpeedTarget = 0f
                                        var prevX = down.position.x
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                val dx = change.position.x - prevX
                                                prevX = change.position.x
                                                dragSpeedTarget = (abs(dx) / 22f).coerceIn(0f, 1f)
                                                val next = (handleOffsetX.value + dx).coerceIn(0f, maxDragPx)
                                                scope.launch { handleOffsetX.snapTo(next) }
                                                if (next >= maxDragPx * 0.88f) {
                                                    vibrateSingleTick()
                                                    phase = OverlayPhase.COUNTING_DOWN
                                                    break
                                                }
                                            }
                                        } finally {
                                            isHandleTouched = false
                                            dragSpeedTarget = 0f
                                            if (phase == OverlayPhase.SLIDE_TO_START) {
                                                scope.launch {
                                                    handleOffsetX.animateTo(0f, spring(0.72f, 420f))
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .liquidInteractiveButton(
                                onClick = onCancel,
                                shape = CircleShape,
                                color = palette.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "取消",
                            modifier = Modifier.size(22.dp),
                            tint = palette.primaryText
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                backgroundColor = palette.surface,
                                elevation = 20.dp,
                                blurRadius = 4.dp,
                                refractionHeight = 18.dp,
                                refractionAmount = 32.dp,
                                lighten = 0.56f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(190.dp)) {
                            val strokePx = 10.dp.toPx()
                            drawArc(
                                color = palette.primaryText.copy(alpha = 0.1f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = palette.accent,
                                startAngle = -90f,
                                sweepAngle = sweepProgress.value * 360f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }

                        Text(
                            text = displayDigit.toString(),
                            color = palette.primaryText,
                            fontSize = 82.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .liquidInteractiveButton(
                                onClick = {
                                    vibrateTwice()
                                    finishSafely()
                                },
                                shape = CircleShape,
                                color = palette.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "跳过",
                            modifier = Modifier.size(26.dp),
                            tint = palette.primaryText
                        )
                    }
                }
            }
        }
    }
}
