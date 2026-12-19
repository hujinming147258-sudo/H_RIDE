package com.liquidvelo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.theme.solidRideCard
import java.util.Locale

@Composable
fun GForceRadarView(
    gX: Float = 0f,
    gY: Float = 0f,
    totalG: Float,
    peakG: Float,
    solidOpaque: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    val shape = RoundedCornerShape(20.dp)
    val cardModifier = if (solidOpaque) {
        Modifier.solidRideCard(shape = shape, color = palette.surface)
    } else {
        Modifier.glassPanel(shape = shape, color = palette.surface)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(cardModifier)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "实时加速度",
                    color = palette.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "实时加速度",
                    color = palette.secondaryText,
                    fontSize = 12.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format(Locale.US, "%.2f", totalG),
                        color = palette.primaryText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = " G",
                        modifier = Modifier.padding(bottom = 3.dp),
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "最高峰值: ${String.format(Locale.US, "%.2f", peakG)} G",
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
