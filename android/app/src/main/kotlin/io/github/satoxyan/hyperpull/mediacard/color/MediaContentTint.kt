package io.github.satoxyan.hyperpull.mediacard.color

import io.github.satoxyan.hyperpull.mediacard.notification.background.NotificationMediaColorConfig
import kotlin.math.roundToInt

internal object MediaContentTint {
    const val DEFAULT_RATIO = 0.20f

    private const val LIGHT_BASE = 0x00FFFFFF
    private const val DARK_BASE = 0x001D1D1F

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
        val light = isLight(existing)
        val base = (if (light) LIGHT_BASE else DARK_BASE) or
            (existing and 0xFF000000.toInt())
        return tint(base, if (light) accentLight else accentDark, ratio)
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
