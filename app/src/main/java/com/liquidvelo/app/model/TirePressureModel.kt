package com.liquidvelo.app.model

import kotlin.math.pow
import kotlin.math.roundToInt

enum class BikeDiscipline(val displayName: String) {
    MTB("山地车"),
    ROAD("公路车")
}

enum class MtbCasing(val displayName: String, val factor: Float) {
    TUBELESS("真空胎系统 (Tubeless)", 1.0f),
    CUSHCORE("真空胎带防爆内衬 (Insert)", 0.92f),
    WITH_TUBE("带内胎系统 (Tube)", 1.1f)
}

enum class TrailTerrain(val displayName: String, val factor: Float) {
    FLOW_TRAIL("硬质林道 (Flow Trail)", 1.02f),
    ROOTS_ROCKS("碎石树根 (Roots & Rocks)", 0.98f),
    WET_MUDDY("湿滑泥泞 (Wet & Mud)", 0.92f),
    ROCK_GARDEN("重度岩石速降 (Enduro / DH)", 1.06f)
}

enum class RoadCasing(val displayName: String, val factor: Float) {
    TUBELESS("真空胎系统 (Tubeless)", 1.0f),
    TPU_LATEX("开口胎配 TPU / 乳胶内胎", 1.04f),
    BUTYL_TUBE("开口胎配普通丁基内胎", 1.09f),
    TUBULAR("竞技管胎系统 (Tubular)", 1.03f)
}

enum class RoadCondition(val displayName: String, val factor: Float) {
    SMOOTH_TARMAC("平整铺装沥青 (Smooth Tarmac)", 1.02f),
    ROUGH_ASPHALT("粗糙磨耗柏油 (Rough Asphalt)", 0.96f),
    WET_ROAD("湿滑微雨路面 (Wet Road)", 0.92f),
    COBBLE_MIXED("石板与混合铺装 (Cobble / Mixed)", 0.88f)
}

data class TirePressureResult(
    val frontPsi: Float,
    val rearPsi: Float,
    val frontBar: Float,
    val rearBar: Float
)

object TirePressureCalculator {
    fun calculateMtb(
        riderWeightKg: Float,
        bikeWeightKg: Float,
        tireWidthInches: Float,
        casing: MtbCasing,
        terrain: TrailTerrain
    ): TirePressureResult {
        val weightFactor = ((riderWeightKg + bikeWeightKg).toDouble() / 85.0).pow(0.85)
        val widthFactor = (2.35 / tireWidthInches.toDouble()).pow(1.2)
        val modifier = (casing.factor * terrain.factor).toDouble()
        val frontPsi = (((19.5 * weightFactor * widthFactor * modifier).toFloat()
            .coerceIn(14.0f, 38.0f)) * 10.0f).roundToInt() / 10.0f
        val rearPsi = (((22.0 * weightFactor * widthFactor * modifier).toFloat()
            .coerceIn(16.0f, 42.0f)) * 10.0f).roundToInt() / 10.0f
        val frontBar = (frontPsi * 0.0689476f * 100.0f).roundToInt() / 100.0f
        val rearBar = (rearPsi * 0.0689476f * 100.0f).roundToInt() / 100.0f
        return TirePressureResult(frontPsi, rearPsi, frontBar, rearBar)
    }

    fun calculateRoad(
        riderWeightKg: Float,
        bikeWeightKg: Float,
        tireWidthMm: Int,
        casing: RoadCasing,
        condition: RoadCondition
    ): TirePressureResult {
        val weightFactor = ((riderWeightKg + bikeWeightKg).toDouble() / 78.0).pow(0.88)
        val widthFactor = (28.0 / tireWidthMm.toDouble()).pow(1.5)
        val modifier = (casing.factor * condition.factor).toDouble()
        val frontPsi = (((64.0 * weightFactor * widthFactor * modifier).toFloat()
            .coerceIn(38.0f, 125.0f)) * 10.0f).roundToInt() / 10.0f
        val rearPsi = (((68.5 * weightFactor * widthFactor * modifier).toFloat()
            .coerceIn(42.0f, 132.0f)) * 10.0f).roundToInt() / 10.0f
        val frontBar = (frontPsi * 0.0689476f * 100.0f).roundToInt() / 100.0f
        val rearBar = (rearPsi * 0.0689476f * 100.0f).roundToInt() / 100.0f
        return TirePressureResult(frontPsi, rearPsi, frontBar, rearBar)
    }

    fun calculate(
        riderWeightKg: Float,
        bikeWeightKg: Float,
        tireWidthInches: Float,
        casing: MtbCasing,
        terrain: TrailTerrain
    ): TirePressureResult = calculateMtb(riderWeightKg, bikeWeightKg, tireWidthInches, casing, terrain)
}
