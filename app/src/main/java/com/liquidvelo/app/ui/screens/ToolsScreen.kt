package com.liquidvelo.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidvelo.app.model.BikeDiscipline
import com.liquidvelo.app.model.MtbCasing
import com.liquidvelo.app.model.RoadCasing
import com.liquidvelo.app.model.RoadCondition
import com.liquidvelo.app.model.TirePressureCalculator
import com.liquidvelo.app.model.TrailTerrain
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.ui.components.LiquidSegmentedSlider
import com.liquidvelo.app.ui.components.LiquidSlider
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ToolsScreen(modifier: Modifier = Modifier) {
    val palette = LocalThemePalette.current

    var selectedDiscipline by remember { mutableStateOf(BikeDiscipline.MTB) }
    var riderWeight by remember { mutableFloatStateOf(70.0f) }
    var bikeWeightMtb by remember { mutableFloatStateOf(14.0f) }
    var bikeWeightRoad by remember { mutableFloatStateOf(8.2f) }

    var selectedMtbWidth by remember { mutableFloatStateOf(2.35f) }
    var selectedMtbCasing by remember { mutableStateOf(MtbCasing.TUBELESS) }
    var selectedMtbTerrain by remember { mutableStateOf(TrailTerrain.ROOTS_ROCKS) }

    var selectedRoadWidthMm by remember { mutableIntStateOf(28) }
    var selectedRoadCasing by remember { mutableStateOf(RoadCasing.TUBELESS) }
    var selectedRoadCondition by remember { mutableStateOf(RoadCondition.SMOOTH_TARMAC) }

    val activeBikeWeight = if (selectedDiscipline == BikeDiscipline.MTB) bikeWeightMtb else bikeWeightRoad

    val result = remember(
        selectedDiscipline,
        riderWeight,
        activeBikeWeight,
        selectedMtbWidth,
        selectedMtbCasing,
        selectedMtbTerrain,
        selectedRoadWidthMm,
        selectedRoadCasing,
        selectedRoadCondition
    ) {
        if (selectedDiscipline == BikeDiscipline.MTB) {
            TirePressureCalculator.calculateMtb(
                riderWeightKg = riderWeight,
                bikeWeightKg = bikeWeightMtb,
                tireWidthInches = selectedMtbWidth,
                casing = selectedMtbCasing,
                terrain = selectedMtbTerrain
            )
        } else {
            TirePressureCalculator.calculateRoad(
                riderWeightKg = riderWeight,
                bikeWeightKg = bikeWeightRoad,
                tireWidthMm = selectedRoadWidthMm,
                casing = selectedRoadCasing,
                condition = selectedRoadCondition
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "胎压测算",
                    color = palette.primaryText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                val disciplines = BikeDiscipline.entries
                LiquidSegmentedSlider(
                    options = disciplines.map { it.displayName },
                    selectedIndex = disciplines.indexOf(selectedDiscipline),
                    onSelect = { idx -> selectedDiscipline = disciplines[idx] }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PressureResultCard(
                    title = "前轮推荐气压",
                    psi = result.frontPsi,
                    bar = result.frontBar,
                    modifier = Modifier.weight(1f)
                )
                PressureResultCard(
                    title = "后轮推荐气压",
                    psi = result.rearPsi,
                    bar = result.rearBar,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(22.dp), color = palette.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "骑手体重",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeightStepperButton(
                                icon = Icons.Rounded.Remove,
                                onClick = { riderWeight = (riderWeight - 0.5f).coerceAtLeast(40f) }
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", riderWeight)} kg",
                                color = palette.accent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            WeightStepperButton(
                                icon = Icons.Rounded.Add,
                                onClick = { riderWeight = (riderWeight + 0.5f).coerceAtMost(125f) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LiquidSlider(
                        value = riderWeight,
                        onValueChange = { riderWeight = (it * 2f).roundToInt() / 2f },
                        valueRange = 40f..125f,
                        accentColor = palette.accent
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    val bikeMin = if (selectedDiscipline == BikeDiscipline.MTB) 8f else 5.5f
                    val bikeMax = if (selectedDiscipline == BikeDiscipline.MTB) 30f else 15f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "整车重量",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeightStepperButton(
                                icon = Icons.Rounded.Remove,
                                onClick = {
                                    if (selectedDiscipline == BikeDiscipline.MTB) {
                                        bikeWeightMtb = (bikeWeightMtb - 0.2f).coerceAtLeast(bikeMin)
                                    } else {
                                        bikeWeightRoad = (bikeWeightRoad - 0.2f).coerceAtLeast(bikeMin)
                                    }
                                }
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", activeBikeWeight)} kg",
                                color = palette.accent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            WeightStepperButton(
                                icon = Icons.Rounded.Add,
                                onClick = {
                                    if (selectedDiscipline == BikeDiscipline.MTB) {
                                        bikeWeightMtb = (bikeWeightMtb + 0.2f).coerceAtMost(bikeMax)
                                    } else {
                                        bikeWeightRoad = (bikeWeightRoad + 0.2f).coerceAtMost(bikeMax)
                                    }
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LiquidSlider(
                        value = activeBikeWeight,
                        onValueChange = { raw ->
                            val snapped = (raw * 10f).roundToInt() / 10f
                            if (selectedDiscipline == BikeDiscipline.MTB) {
                                bikeWeightMtb = snapped
                            } else {
                                bikeWeightRoad = snapped
                            }
                        },
                        valueRange = bikeMin..bikeMax,
                        accentColor = palette.accent
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (selectedDiscipline == BikeDiscipline.MTB) "外胎胎宽 (英寸)" else "外胎胎宽规格",
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (selectedDiscipline == BikeDiscipline.MTB) {
                        val mtbWidths = listOf(2.1f, 2.25f, 2.35f, 2.4f, 2.6f)
                        LiquidSegmentedSlider(
                            options = mtbWidths.map { "${it}\"" },
                            selectedIndex = mtbWidths.indexOf(selectedMtbWidth).coerceAtLeast(0),
                            onSelect = { idx -> selectedMtbWidth = mtbWidths[idx] },
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        val roadWidths = listOf(25, 28, 30, 32)
                        LiquidSegmentedSlider(
                            options = roadWidths.map { "${it}c" },
                            selectedIndex = roadWidths.indexOf(selectedRoadWidthMm).coerceAtLeast(0),
                            onSelect = { idx -> selectedRoadWidthMm = roadWidths[idx] },
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "轮胎胎体系统",
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedDiscipline == BikeDiscipline.MTB) {
                        MtbCasing.entries.forEach { casing ->
                            SelectionOptionRow(
                                label = casing.displayName,
                                isSelected = selectedMtbCasing == casing,
                                onClick = { selectedMtbCasing = casing }
                            )
                        }
                    } else {
                        RoadCasing.entries.forEach { casing ->
                            SelectionOptionRow(
                                label = casing.displayName,
                                isSelected = selectedRoadCasing == casing,
                                onClick = { selectedRoadCasing = casing }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (selectedDiscipline == BikeDiscipline.MTB) "骑行林道路况" else "铺装道路工况",
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedDiscipline == BikeDiscipline.MTB) {
                        TrailTerrain.entries.forEach { terrain ->
                            SelectionOptionRow(
                                label = terrain.displayName,
                                isSelected = selectedMtbTerrain == terrain,
                                onClick = { selectedMtbTerrain = terrain }
                            )
                        }
                    } else {
                        RoadCondition.entries.forEach { condition ->
                            SelectionOptionRow(
                                label = condition.displayName,
                                isSelected = selectedRoadCondition == condition,
                                onClick = { selectedRoadCondition = condition }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalThemePalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) palette.accent.copy(alpha = 0.14f) else palette.surfaceContainerHigh.copy(alpha = 0.6f)
            )
            .border(
                width = if (isSelected) 1.2.dp else 0.6.dp,
                color = if (isSelected) palette.accent else palette.borderHighlight,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isSelected) palette.accent else palette.primaryText,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) palette.accent else palette.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PressureResultCard(
    title: String,
    psi: Float,
    bar: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Column(
        modifier = modifier
            .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = title,
            color = palette.secondaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = String.format(Locale.US, "%.1f", psi),
                color = palette.accent,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "psi",
                color = palette.secondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = String.format(Locale.US, "%.2f bar", bar),
            color = palette.primaryText.copy(alpha = 0.78f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun WeightStepperButton(
    icon: ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalThemePalette.current
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(palette.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryText,
            modifier = Modifier.size(16.dp)
        )
    }
}
