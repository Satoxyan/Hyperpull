package io.github.satoxyan.hyperpull.mediacard.color

import io.github.satoxyan.hyperpull.mediacard.notification.background.NotificationMediaColorConfig
import io.github.satoxyan.hyperpull.settings.MediaCardConstants
import kotlin.math.roundToInt

internal object MediaContentTint {
    const val DEFAULT_RATIO = 0.20f
    const val NEUTRAL_LIGHT = 0xFFFFFFFF.toInt()
    const val NEUTRAL_DARK = 0xFF1D1D1F.toInt()

    fun tint(base: Int, accent: Int, ratio: Float = DEFAULT_RATIO): Int {
        val r = blend((base ushr 16) and 0xFF, (accent ushr 16) and 0xFF, ratio)
        val g = blend((base ushr 8) and 0xFF, (accent ushr 8) and 0xFF, ratio)
        val b = blend(base and 0xFF, accent and 0xFF, ratio)
        return (base and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
    }

    fun isLight(color: Int): Boolean {
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        return r * 299 + g * 587 + b * 114 >= 128_000
    }

    fun tintedText(
        existing: Int,
        accentLight: Int,
        accentDark: Int,
        ratio: Float = DEFAULT_RATIO
    ): Int {
        val accent = if (isLight(existing)) accentLight else accentDark
        return tint(existing, accent, ratio)
    }

    fun tintAtStrength(
        existing: Int,
        accentLight: Int,
        accentDark: Int,
        strength: Int
    ): Int {
        val light = isLight(existing)
        val accent = if (light) accentLight else accentDark
        val neutral = if (light) NEUTRAL_LIGHT else NEUTRAL_DARK
        val base = (existing and 0xFF000000.toInt()) or (neutral and 0x00FFFFFF)
        val ratio = strength.coerceIn(
            MediaCardConstants.MEDIA_TINT_STRENGTH_MIN,
            MediaCardConstants.MEDIA_TINT_STRENGTH_MAX
        ) / 100f
        return tint(base, accent, ratio)
    }

    private fun blend(from: Int, to: Int, ratio: Float): Int =
        (from + (to - from) * ratio).roundToInt().coerceIn(0, 255)
}

internal fun tintColorConfig(
    config: NotificationMediaColorConfig,
    accentLight: Int,
    accentDark: Int,
    ratio: Float = MediaContentTint.DEFAULT_RATIO
): NotificationMediaColorConfig = config.copy(
    textPrimary = MediaContentTint.tintedText(config.textPrimary, accentLight, accentDark, ratio),
    textSecondary = MediaContentTint.tintedText(config.textSecondary, accentLight, accentDark, ratio)
)

internal fun tintColorConfigStrength(
    config: NotificationMediaColorConfig,
    accentLight: Int,
    accentDark: Int,
    strength: Int
): NotificationMediaColorConfig = config.copy(
    textPrimary = MediaContentTint.tintAtStrength(config.textPrimary, accentLight, accentDark, strength),
    textSecondary = MediaContentTint.tintAtStrength(config.textSecondary, accentLight, accentDark, strength)
)
