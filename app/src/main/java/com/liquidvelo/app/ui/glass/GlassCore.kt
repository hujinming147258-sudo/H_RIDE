package com.liquidvelo.app.ui.glass

import android.os.Build
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangularShape
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.ThemePalette

object GlassStyle {
    val blur: Dp = 3.5.dp
    val panelBlur: Dp = 5.dp
    val refractionHeight: Dp = 18.dp
    val refractionAmount: Dp = 32.dp
    val panelRefractionHeight: Dp = 14.dp
    val panelRefractionAmount: Dp = 24.dp
    val tint: Color = Color.White.copy(alpha = 0.24f)
    val panelRadius: Dp = 20.dp
    val pillRadius: Dp = 999.dp
}

val LocalGlassBackdrop = compositionLocalOf<Backdrop> { emptyBackdrop() }

@Composable
fun rememberGlassBackdrop(): LayerBackdrop = rememberLayerBackdrop()

@Composable
fun rememberCombinedGlassBackdrop(backdrop1: Backdrop, backdrop2: Backdrop): Backdrop =
    rememberCombinedBackdrop(backdrop1, backdrop2)

fun Modifier.glassBackdropRoot(backdrop: LayerBackdrop): Modifier =
    this.layerBackdrop(backdrop)

@Composable
fun ProvideGlassBackdrop(
    backdrop: Backdrop,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
        content()
    }
}

fun DrawScope.drawTopographicBackdropPattern(palette: ThemePalette) {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val isLight = palette.background.luminance() > 0.5f

    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                palette.background,
                palette.surfaceContainer.copy(alpha = 0.82f),
                palette.background
            )
        )
    )

    val c1 = Offset(w * 0.84f, h * 0.14f)
    val r1 = w * 0.72f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = if (isLight) 0.14f else 0.18f),
                palette.accent.copy(alpha = if (isLight) 0.05f else 0.06f),
                Color.Transparent
            ),
            center = c1,
            radius = r1
        ),
        radius = r1,
        center = c1
    )

    val c2 = Offset(w * 0.14f, h * 0.46f)
    val r2 = w * 0.68f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.secondaryAccent.copy(alpha = if (isLight) 0.12f else 0.14f),
                palette.secondaryAccent.copy(alpha = 0.04f),
                Color.Transparent
            ),
            center = c2,
            radius = r2
        ),
        radius = r2,
        center = c2
    )

    val c3 = Offset(w * 0.62f, h * 0.88f)
    val r3 = w * 0.78f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = if (isLight) 0.11f else 0.14f),
                palette.secondaryAccent.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = c3,
            radius = r3
        ),
        radius = r3,
        center = c3
    )
}

@Composable
fun rememberAtmosphericBackdrop(): Backdrop {
    val palette = LocalThemePalette.current
    return rememberCanvasBackdrop {
        drawTopographicBackdropPattern(palette)
    }
}

private fun Shape.asLensSafeShape(): Shape {
    return if (this is RoundedRectangularShape || this is CornerBasedShape || this is AbsoluteRoundedCornerShape) {
        this
    } else {
        RoundedCornerShape(0.dp)
    }
}

@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(GlassStyle.panelRadius),
    tint: Color = GlassStyle.tint,
    elevation: Dp = 10.dp,
    blurRadius: Dp = GlassStyle.blur,
    refractionHeight: Dp = GlassStyle.refractionHeight,
    refractionAmount: Dp = GlassStyle.refractionAmount,
    backdropOverride: Backdrop? = null,
    useVibrancy: Boolean = true,
    depthEffect: Boolean = true,
    chromaticAberration: Boolean = false,
    highlight: (() -> Highlight?)? = null,
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    tag: String = ""
): Modifier {
    val palette = LocalThemePalette.current
    val atmosphericBackdrop = rememberAtmosphericBackdrop()
    val resolvedBackdrop = backdropOverride ?: run {
        val local = LocalGlassBackdrop.current
        if (local == emptyBackdrop()) atmosphericBackdrop else local
    }

    val safeShape = remember(shape) { shape.asLensSafeShape() }
    val isLight = palette.background.luminance() > 0.5f || tint.luminance() > 0.55f
    val glassEnabled = palette.glassEnabled
    val strength = if (glassEnabled) palette.glassStrength.coerceIn(0.25f, 2.0f) else 0f

    return this.drawBackdrop(
        backdrop = resolvedBackdrop,
        shape = { safeShape },
        effects = {
            if (glassEnabled) {
                if (useVibrancy) {
                    vibrancy()
                }
                val blurPx = (blurRadius * strength.coerceIn(0.45f, 1.25f)).toPx()
                if (blurPx > 0.5f) {
                    blur(blurPx)
                }
                val refHeightPx = (refractionHeight * strength).toPx()
                    .coerceAtMost((size.minDimension * 0.36f).coerceAtLeast(0f))
                val refAmountPx = (refractionAmount * strength).toPx()
                    .coerceAtMost((size.minDimension * 0.78f).coerceAtLeast(0f))
                if (refHeightPx > 0.5f && refAmountPx > 0.5f) {
                    lens(refHeightPx, refAmountPx, depthEffect, chromaticAberration)
                }
            }
        },
        highlight = if (glassEnabled && highlight != null) highlight else ({ null }),
        shadow = {
            if (elevation <= 0.dp) {
                null
            } else {
                Shadow(
                    radius = elevation.coerceIn(4.dp, 24.dp),
                    offset = DpOffset(0.dp, (elevation / 3.5f).coerceIn(1.dp, 8.dp)),
                    color = Color.Black.copy(alpha = if (isLight) 0.08f else 0.24f)
                )
            }
        },
        innerShadow = if (glassEnabled) innerShadow else null,
        layerBlock = layerBlock,
        exportedBackdrop = exportedBackdrop,
        onDrawSurface = {
            val resolvedTint = if (!glassEnabled) {
                val alpha = if (tint.alpha <= 0.45f) {
                    tint.alpha.coerceIn(0.14f, 0.34f)
                } else {
                    tint.alpha.coerceAtLeast(0.88f)
                }
                tint.copy(alpha = alpha)
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                tint.copy(alpha = tint.alpha.coerceAtLeast(0.72f))
            } else {
                tint
            }
            if (resolvedTint.alpha > 0.002f) {
                drawRect(resolvedTint)
            }
        }
    )
}
