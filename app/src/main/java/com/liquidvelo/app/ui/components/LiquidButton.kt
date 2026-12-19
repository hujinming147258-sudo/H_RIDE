package com.liquidvelo.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.liquidGlass
import com.liquidvelo.app.ui.glass.InteractiveHighlight

@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    backgroundColor: Color? = null,
    borderHighlightColor: Color? = null,
    isInteractive: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = LocalThemePalette.current
    val resolvedBg = backgroundColor ?: palette.accent
    val resolvedBorder = borderHighlightColor ?: palette.borderHighlight
    val scope = rememberCoroutineScope()
    val highlightState = remember(scope) { InteractiveHighlight(scope) }

    val glassMod = modifier
        .liquidGlass(
            shape = shape,
            backgroundColor = resolvedBg,
            borderHighlightColor = resolvedBorder,
            elevation = 14.dp,
            blurRadius = 3.dp,
            refractionHeight = 10.dp,
            refractionAmount = 18.dp,
            lighten = 0.42f,
            chromaticAberration = isInteractive && highlightState.pressProgress > 0.08f,
            highlight = if (isInteractive) {
                {
                    val p = highlightState.pressProgress.coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        Highlight(
                            width = 0.85.dp,
                            blurRadius = 0.5.dp,
                            alpha = p * 0.52f,
                            style = HighlightStyle.Default
                        )
                    } else null
                }
            } else null,
            innerShadow = if (isInteractive) {
                {
                    val p = highlightState.pressProgress.coerceIn(0f, 1f)
                    if (p > 0.02f) {
                        InnerShadow(
                            radius = 7.dp * p,
                            offset = DpOffset(0.dp, 2.dp),
                            alpha = p * 0.28f
                        )
                    } else null
                }
            } else null,
            layerBlock = if (isInteractive) {
                {
                    val trans = highlightState.rubberTranslation
                    val (sx, sy) = highlightState.computeElasticScale(size.width, size.height)
                    translationX = trans.x
                    translationY = trans.y
                    scaleX = sx
                    scaleY = sy
                }
            } else null
        )
        .let { m ->
            if (isInteractive) {
                m.then(highlightState.modifier).then(highlightState.gestureModifier)
            } else {
                m
            }
        }
        .clickable(
            interactionSource = null,
            indication = null,
            role = Role.Button,
            onClick = onClick
        )
        .padding(contentPadding)

    Row(
        modifier = glassMod,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    text: String,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    textColor: Color? = null
) {
    val palette = LocalThemePalette.current
    LiquidButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        backgroundColor = backgroundColor ?: palette.surfaceContainer,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            color = textColor ?: palette.primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
