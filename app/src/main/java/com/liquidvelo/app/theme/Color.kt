package com.liquidvelo.app.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.util.Locale
import kotlin.math.abs

val SnowWhiteCanvas = Color(0xFFF6F8FC)
val PureCardWhite = Color(0xFFFFFFFF)
val SoftMistSurface = Color(0xFFEFF3FA)
val GlassSurfaceLight = Color(0xFFFFFFFF)
val GlassSurfaceDark = Color(0xFF14171E)
val TextPrimaryDark = Color(0xFF12161F)
val TextSecondaryMuted = Color(0xFF5D687A)
val TextDim = Color(0xFF8C9AA6)
val SignalSafeGreen = Color(0xFF28B44D)
val SignalWarningAmber = Color(0xFFFF9500)
val SignalDangerRed = Color(0xFFFF3B30)
val SignalGpsActive = Color(0xFF28B44D)

data class AccentOption(
    val name: String,
    val color: Color,
    val hex: String
)

val DefaultAccents: List<AccentOption> = listOf(
    AccentOption("冰川苍蓝", Color(0xFF0A84FF), "#0A84FF"),
    AccentOption("赤陶珊瑚", Color(0xFFD96B43), "#D96B43"),
    AccentOption("松林翠绿", Color(0xFF16A34A), "#16A34A"),
    AccentOption("琥珀暖金", Color(0xFFD97706), "#D97706"),
    AccentOption("鸢尾浅紫", Color(0xFF6D5BD0), "#6D5BD0"),
    AccentOption("极简墨黑", Color(0xFF181C24), "#181C24")
)

val AvailableAccents: List<AccentOption>
    get() = ThemeManager.quickAccents

fun parseHexColor(input: String?): Color? {
    if (input.isNullOrBlank()) return null
    val trimmed = input.trim()
    if (!trimmed.startsWith("#")) return null
    val raw = trimmed.substring(1)
    return try {
        when (raw.length) {
            3 -> Color(
                red = raw[0].toString().repeat(2).toInt(16),
                green = raw[1].toString().repeat(2).toInt(16),
                blue = raw[2].toString().repeat(2).toInt(16)
            )
            6 -> Color(
                red = raw.substring(0, 2).toInt(16),
                green = raw.substring(2, 4).toInt(16),
                blue = raw.substring(4, 6).toInt(16)
            )
            8 -> Color(
                alpha = raw.substring(0, 2).toInt(16),
                red = raw.substring(2, 4).toInt(16),
                green = raw.substring(4, 6).toInt(16),
                blue = raw.substring(6, 8).toInt(16)
            )
            else -> null
        }
    } catch (_: Throwable) {
        null
    }
}

enum class ThemePreset(
    val displayName: String,
    val subtitle: String
) {
    TITANIUM_CREAM("晴空冰川白", "通透画廊纯白底配阿尔卑斯冰川蓝，轻盈空气感"),
    MONOCHROME_PURE("暖绒茶白丝绸", "温润象牙羊皮白配柔和赤陶珊瑚，温柔舒适低对比")
}

data class ThemePalette(
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val onAccent: Color,
    val borderHighlight: Color,
    val glassEnabled: Boolean = true,
    val glassStrength: Float = 0.85f
)

object ThemeManager {
    private const val PREFS_NAME = "h_ride_theme_settings"
    private const val KEY_PRESET = "theme_preset"
    private const val KEY_MAX_SPEED = "max_speed_limit"
    private const val KEY_CUSTOM_HEX_1 = "custom_hex_1"
    private const val KEY_CUSTOM_HEX_2 = "custom_hex_2"
    private const val KEY_CUSTOM_HEX_3 = "custom_hex_3"
    private const val KEY_CUSTOM_ACTIVE = "custom_theme_active"
    private const val KEY_SPEEDO_BG_PATH = "speedometer_bg_path"
    private const val KEY_SPEEDO_BG_IS_VIDEO = "speedometer_bg_is_video"
    private const val KEY_QUICK_ACCENTS = "quick_accents_list"
    private const val KEY_GLASS_ENABLED = "liquid_glass_enabled"
    private const val KEY_GLASS_STRENGTH = "liquid_glass_strength"
    private const val KEY_WHITE_THEME_MIGRATED = "white_theme_v2_migrated"

    var currentPreset by mutableStateOf(ThemePreset.TITANIUM_CREAM)
    var customAccent by mutableStateOf<Color?>(null)
    var maxSpeedSetting by mutableIntStateOf(50)
    var liquidGlassEnabled by mutableStateOf(true)
    var liquidGlassStrength by mutableFloatStateOf(0.85f)
    var quickAccents by mutableStateOf(DefaultAccents)
    var customHex1 by mutableStateOf("#0A84FF")
    var customHex2 by mutableStateOf("#28C2B0")
    var customHex3 by mutableStateOf("#FFFFFF")
    var isCustomThemeActive by mutableStateOf(false)
    var speedometerBgPath by mutableStateOf<String?>(null)
    var speedometerBgIsVideo by mutableStateOf(false)

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_WHITE_THEME_MIGRATED, false)) {
            prefs.edit()
                .putString(KEY_CUSTOM_HEX_1, "#0A84FF")
                .putString(KEY_CUSTOM_HEX_2, "#28C2B0")
                .putString(KEY_CUSTOM_HEX_3, "#FFFFFF")
                .putBoolean(KEY_CUSTOM_ACTIVE, false)
                .remove(KEY_QUICK_ACCENTS)
                .putBoolean(KEY_WHITE_THEME_MIGRATED, true)
                .apply()
        }

        val presetName = prefs.getString(KEY_PRESET, "TITANIUM_CREAM") ?: "TITANIUM_CREAM"
        currentPreset = try {
            ThemePreset.valueOf(presetName)
        } catch (_: Exception) {
            ThemePreset.TITANIUM_CREAM
        }
        maxSpeedSetting = prefs.getInt(KEY_MAX_SPEED, 50)
        liquidGlassEnabled = prefs.getBoolean(KEY_GLASS_ENABLED, true)
        liquidGlassStrength = prefs.getFloat(KEY_GLASS_STRENGTH, 0.85f).coerceIn(0.25f, 2.0f)

        customHex1 = prefs.getString(KEY_CUSTOM_HEX_1, "#0A84FF") ?: "#0A84FF"
        customHex2 = prefs.getString(KEY_CUSTOM_HEX_2, "#28C2B0") ?: "#28C2B0"
        customHex3 = prefs.getString(KEY_CUSTOM_HEX_3, "#FFFFFF") ?: "#FFFFFF"
        isCustomThemeActive = prefs.getBoolean(KEY_CUSTOM_ACTIVE, false)
        if (isCustomThemeActive) {
            customAccent = parseHexColor(customHex1)
        }

        speedometerBgPath = prefs.getString(KEY_SPEEDO_BG_PATH, null)
        speedometerBgIsVideo = prefs.getBoolean(KEY_SPEEDO_BG_IS_VIDEO, false)

        if (prefs.contains(KEY_QUICK_ACCENTS)) {
            val saved = prefs.getString(KEY_QUICK_ACCENTS, "") ?: ""
            if (saved.isBlank()) {
                quickAccents = emptyList()
                return
            }
            val parsed = ArrayList<AccentOption>()
            for (item in saved.split(";")) {
                val parts = item.split(",")
                if (parts.size >= 2) {
                    val name = parts[0]
                    val hex = parts[1]
                    val parsedColor = parseHexColor(hex)
                    if (parsedColor != null) {
                        parsed.add(AccentOption(name, parsedColor, hex))
                    }
                }
            }
            quickAccents = parsed.take(6)
        }
    }

    fun setGlassEnabled(enabled: Boolean, context: Context) {
        liquidGlassEnabled = enabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_GLASS_ENABLED, enabled)
            .apply()
    }

    fun setGlassStrength(strength: Float, context: Context) {
        val clamped = strength.coerceIn(0.25f, 2.0f)
        liquidGlassStrength = clamped
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_GLASS_STRENGTH, clamped)
            .apply()
    }

    fun removeQuickAccent(index: Int, context: Context) {
        if (index < 0 || index >= quickAccents.size) return
        val list = quickAccents.toMutableList()
        list.removeAt(index)
        quickAccents = list
        saveQuickAccents(context)
    }

    fun resetQuickAccents(context: Context) {
        quickAccents = DefaultAccents
        saveQuickAccents(context)
    }

    fun isDuplicateQuickAccent(hex: String): Boolean {
        val parsed = parseHexColor(hex) ?: return false
        val trimmed = hex.trim()
        val normalized = if (trimmed.startsWith("#")) {
            trimmed.uppercase(Locale.ROOT)
        } else {
            "#${trimmed.uppercase(Locale.ROOT)}"
        }
        return quickAccents.any { existing ->
            existing.hex.equals(normalized, ignoreCase = true) ||
                (abs(existing.color.red - parsed.red) < 0.004f &&
                    abs(existing.color.green - parsed.green) < 0.004f &&
                    abs(existing.color.blue - parsed.blue) < 0.004f)
        }
    }

    fun addQuickAccent(hex: String, context: Context): Boolean {
        val parsed = parseHexColor(hex) ?: return false
        if (quickAccents.size >= 6 || isDuplicateQuickAccent(hex)) return false
        val trimmed = hex.trim()
        val normalized = if (trimmed.startsWith("#")) {
            trimmed.uppercase(Locale.ROOT)
        } else {
            "#${trimmed.uppercase(Locale.ROOT)}"
        }
        quickAccents = quickAccents + AccentOption("自定义", parsed, normalized)
        saveQuickAccents(context)
        return true
    }

    private fun saveQuickAccents(context: Context) {
        val serialized = quickAccents.joinToString(";") { "${it.name},${it.hex}" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUICK_ACCENTS, serialized)
            .apply()
    }

    fun setSpeedometerBackground(path: String?, isVideo: Boolean, context: Context) {
        speedometerBgPath = path
        speedometerBgIsVideo = isVideo
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SPEEDO_BG_PATH, path)
            .putBoolean(KEY_SPEEDO_BG_IS_VIDEO, isVideo)
            .apply()
    }

    fun clearSpeedometerBackground(context: Context) {
        speedometerBgPath = null
        speedometerBgIsVideo = false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SPEEDO_BG_PATH)
            .remove(KEY_SPEEDO_BG_IS_VIDEO)
            .apply()
    }

    fun applyCustomHexColors(hex1: String, hex2: String, hex3: String, context: Context): Boolean {
        val c1 = parseHexColor(hex1)
        val c2 = parseHexColor(hex2)
        val c3 = parseHexColor(hex3)
        if (c1 == null && c2 == null && c3 == null) return false
        if (c1 != null) customHex1 = hex1
        if (c2 != null) customHex2 = hex2
        if (c3 != null) customHex3 = hex3
        isCustomThemeActive = true
        customAccent = c1 ?: parseHexColor(customHex1)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_HEX_1, customHex1)
            .putString(KEY_CUSTOM_HEX_2, customHex2)
            .putString(KEY_CUSTOM_HEX_3, customHex3)
            .putBoolean(KEY_CUSTOM_ACTIVE, true)
            .apply()
        return true
    }

    fun setPreset(preset: ThemePreset, context: Context) {
        currentPreset = preset
        isCustomThemeActive = false
        customAccent = null
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESET, preset.name)
            .putBoolean(KEY_CUSTOM_ACTIVE, false)
            .apply()
    }

    fun setQuickAccent(option: AccentOption, context: Context) {
        customAccent = option.color
        customHex1 = option.hex
        isCustomThemeActive = true
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_HEX_1, option.hex)
            .putBoolean(KEY_CUSTOM_ACTIVE, true)
            .apply()
    }

    fun setMaxSpeed(limit: Int, context: Context) {
        maxSpeedSetting = limit
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MAX_SPEED, limit)
            .apply()
    }

    fun getActivePalette(): ThemePalette {
        var accent = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFF0A84FF)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFD96B43)
        }
        var secondaryAccent = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFF28C2B0)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFCF9054)
        }

        if (isCustomThemeActive) {
            (parseHexColor(customHex1) ?: customAccent)?.let { accent = it }
        } else {
            customAccent?.let { accent = it }
        }

        if (isCustomThemeActive) {
            parseHexColor(customHex2)?.let { secondaryAccent = it }
        }

        val customSurface = if (isCustomThemeActive) parseHexColor(customHex3) else null
        val onAccent = if (accent.luminance() > 0.45f) Color(0xFF12161F) else Color(0xFFFFFFFF)

        var background = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFFF6F8FC)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFFAF6F0)
        }
        var surface = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFFFFFFFF)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFFFFDFA)
        }
        var surfaceContainer = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFFEEF3FA)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFF3ECE2)
        }
        var surfaceContainerHigh = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFFE3EBF6)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFEBE1D4)
        }
        var surfaceContainerHighest = when (currentPreset) {
            ThemePreset.TITANIUM_CREAM -> Color(0xFFD6E0EE)
            ThemePreset.MONOCHROME_PURE -> Color(0xFFE0D3C3)
        }

        if (customSurface != null) {
            surface = customSurface
        }
        val isDark = surface.luminance() < 0.35f
        if (customSurface != null) {
            surfaceContainer = customSurface
        }
        if (customSurface != null && isDark) {
            surfaceContainerHigh = Color(0xFF242936)
            surfaceContainerHighest = Color(0xFF303647)
            background = Color(0xFF0C0E12)
        }

        val primaryText = if (isDark) {
            Color(0xFFFAF8F5)
        } else {
            if (currentPreset == ThemePreset.MONOCHROME_PURE) Color(0xFF1E1915) else Color(0xFF12161F)
        }
        val secondaryText = if (isDark) {
            Color(0xFF94A3B8)
        } else {
            if (currentPreset == ThemePreset.MONOCHROME_PURE) Color(0xFF73685D) else Color(0xFF5D687A)
        }

        return ThemePalette(
            background = background,
            surface = surface,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            primaryText = primaryText,
            secondaryText = secondaryText,
            accent = accent,
            secondaryAccent = secondaryAccent,
            onAccent = onAccent,
            borderHighlight = primaryText.copy(alpha = 0.08f),
            glassEnabled = liquidGlassEnabled,
            glassStrength = liquidGlassStrength
        )
    }
}
