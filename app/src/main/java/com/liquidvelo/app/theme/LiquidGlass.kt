package com.liquidvelo.app.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.liquidvelo.app.ui.glass.GlassStyle
import com.liquidvelo.app.ui.glass.InteractiveHighlight
import com.liquidvelo.app.ui.glass.drawTopographicBackdropPattern
import com.liquidvelo.app.ui.glass.liquidGlassSurface

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = GlassSurfaceLight,
    borderHighlightColor: Color = Color.Transparent,
    elevation: Dp = 10.dp,
    blurRadius: Dp = GlassStyle.blur,
    refractionHeight: Dp = GlassStyle.refractionHeight,
    refractionAmount: Dp = GlassStyle.refractionAmount,
    lighten: Float = 0.28f,
    backdropOverride: Backdrop? = null,
    depthEffect: Boolean = true,
    chromaticAberration: Boolean = false,
    highlight: (() -> Highlight?)? = null,
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    tag: String = ""
): Modifier {
    return this.liquidGlassSurface(
        shape = shape,
        tint = backgroundColor.asGlassTint(lighten),
        elevation = elevation,
        blurRadius = blurRadius,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        backdropOverride = backdropOverride,
        useVibrancy = false,
        depthEffect = depthEffect,
        chromaticAberration = chromaticAberration,
        highlight = highlight,
        innerShadow = innerShadow,
        layerBlock = layerBlock,
        exportedBackdrop = exportedBackdrop,
        tag = tag
    )
}

@Composable
fun Modifier.glassPanel(
    shape: Shape,
    color: Color = GlassSurfaceLight,
    elevation: Dp = 10.dp,
    blurRadius: Dp = GlassStyle.panelBlur,
    refractionHeight: Dp = GlassStyle.panelRefractionHeight,
    refractionAmount: Dp = GlassStyle.panelRefractionAmount,
    lighten: Float = 0.56f,
    backdropOverride: Backdrop? = null,
    chromaticAberration: Boolean = false,
    interactive: Boolean = false,
    maxPullDp: Dp = 0.dp,
    tag: String = ""
): Modifier {
    return this.liquidGlassSurface(
        shape = shape,
        tint = color.asGlassTint(lighten),
        elevation = elevation,
        blurRadius = blurRadius,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        backdropOverride = backdropOverride,
        useVibrancy = false,
        depthEffect = true,
        chromaticAberration = chromaticAberration,
        tag = tag
    )
}

@Composable
fun Modifier.liquidInteractiveButton(
    onClick: () -> Unit = {},
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color? = null,
    lighten: Float = 0.42f,
    elevation: Dp = 12.dp,
    maxPullDp: Dp = 6.dp
): Modifier {
    val palette = LocalThemePalette.current
    val baseColor = color ?: palette.accent
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxPullPx = with(density) { maxPullDp.toPx() }
    val cancelTapThresholdPx = with(density) { 24.dp.toPx() }
    val interactiveHighlight = remember(scope, maxPullPx) {
        InteractiveHighlight(
            animationScope = scope,
            maxPullPx = maxPullPx,
            pressScaleBoost = 0.04f
        )
    }

    return this.liquidGlassSurface(
        shape = shape,
        tint = baseColor.asGlassTint(lighten),
        elevation = elevation,
        blurRadius = 2.5.dp,
        refractionHeight = 10.dp,
        refractionAmount = 18.dp,
        useVibrancy = false,
        depthEffect = true,
        chromaticAberration = interactiveHighlight.pressProgress > 0.08f,
        highlight = {
            val p = interactiveHighlight.pressProgress.coerceIn(0f, 1f)
            if (p > 0.02f) {
                Highlight(
                    width = 0.85.dp,
                    blurRadius = 0.5.dp,
                    alpha = p * 0.52f,
                    style = HighlightStyle.Default
                )
            } else {
                null
            }
        },
        innerShadow = {
            val p = interactiveHighlight.pressProgress.coerceIn(0f, 1f)
            if (p > 0.02f) {
                InnerShadow(
                    radius = 7.dp * p,
                    offset = DpOffset(0.dp, 2.dp),
                    alpha = p * 0.28f
                )
            } else {
                null
            }
        },
        layerBlock = {
            val trans = interactiveHighlight.rubberTranslation
            val (sx, sy) = interactiveHighlight.computeElasticScale(size.width, size.height)
            translationX = trans.x
            translationY = trans.y
            scaleX = sx
            scaleY = sy
        }
    )
        .then(interactiveHighlight.modifier)
        .then(interactiveHighlight.gestureModifier)
        .pointerInput(onClick, cancelTapThresholdPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downPos = down.position
                var draggedAway = false
                var completedUp = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.fastFirstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (!draggedAway) {
                            completedUp = true
                            change.consume()
                        }
                        break
                    }
                    if ((change.position - downPos).getDistance() > cancelTapThresholdPx) {
                        draggedAway = true
                    }
                }
                if (completedUp && !draggedAway) {
                    onClick()
                }
            }
        }
}

@Composable
fun Modifier.solidRideCard(
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color? = null,
    elevation: Dp = 8.dp
): Modifier {
    val palette = LocalThemePalette.current
    val resolvedColor = (color ?: palette.surface).copy(alpha = 1f)
    return this
        .shadow(elevation = elevation, shape = shape)
        .clip(shape)
        .background(resolvedColor, shape)
}

fun Color.asGlassTint(strength: Float = 0.3f): Color {
    return this.copy(alpha = (this.alpha * strength).coerceIn(0.04f, 0.86f))
}

fun Color.asAccentGlassTint(): Color {
    return this.copy(alpha = (this.alpha * 0.48f).coerceIn(0.24f, 0.56f))
}

@Composable
fun Modifier.appGlassBackground(): Modifier {
    val palette = LocalThemePalette.current
    return this.drawBehind {
        drawTopographicBackdropPattern(palette)
    }
}
