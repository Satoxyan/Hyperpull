package io.github.satoxyan.hyperpull.mediacard.color

import io.github.satoxyan.hyperpull.mediacard.notification.background.NotificationMediaColorConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaContentTintTest {
    @Test fun ratioZeroKeepsBase() {
        assertEquals(0xFFFFFFFF.toInt(), MediaContentTint.tint(0xFFFFFFFF.toInt(), 0xFF0000FF.toInt(), 0f))
    }

    @Test fun ratioOneReturnsAccentWithBaseAlpha() {
        assertEquals(0x80FF0000.toInt(), MediaContentTint.tint(0x8000FF00.toInt(), 0xFFFF0000.toInt(), 1f))
    }

    @Test fun alphaIsPreserved() {
        val result = MediaContentTint.tint(0xCCFFFFFF.toInt(), 0xFF3366CC.toInt(), 0.2f)
        assertEquals(0xCC, result ushr 24)
    }

    @Test fun lightTextStaysLight() {
        val result = MediaContentTint.tintedText(
            0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt()
        )
        assertTrue(MediaContentTint.isLight(result))
    }

    @Test fun darkTextStaysDark() {
        val result = MediaContentTint.tintedText(
            0xFF1D1D1F.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt()
        )
        assertFalse(MediaContentTint.isLight(result))
    }

    @Test fun secondaryAlphaSurvivesTintedText() {
        val result = MediaContentTint.tintedText(
            0xCCFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt()
        )
        assertEquals(0xCC, result ushr 24)
    }

    @Test fun colorConfigOnlyChangesTextFields() {
        val config = NotificationMediaColorConfig(
            textPrimary = 0xFFFFFFFF.toInt(),
            textSecondary = 0xCCFFFFFF.toInt(),
            backgroundStart = 0xFF101010.toInt(),
            backgroundEnd = 0xFF202020.toInt()
        )
        val tinted = tintColorConfig(config, 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt())
        assertEquals(0xFF101010.toInt(), tinted.backgroundStart)
        assertEquals(0xFF202020.toInt(), tinted.backgroundEnd)
        assertEquals(0xCC, tinted.textSecondary ushr 24)
    }

    @Test fun fullAccentConfigUsesAccentForBothTextFields() {
        val config = NotificationMediaColorConfig(
            textPrimary = 0xFFFFFFFF.toInt(),
            textSecondary = 0xCCFFFFFF.toInt(),
            backgroundStart = 0xFF101010.toInt(),
            backgroundEnd = 0xFF202020.toInt()
        )
        val full = tintColorConfig(config, 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), ratio = 1f)
        assertEquals(0xFF90CAF9.toInt(), full.textPrimary)
        assertEquals(0xCC90CAF9.toInt(), full.textSecondary)
    }

    @Test fun cardColorsTintKeepsAlphaAndContrast() {
        val colors = io.github.satoxyan.hyperpull.mediacard.island.CardColors(
            primaryText = 0xFFFFFFFF.toInt(),
            secondaryText = 0x80FFFFFF.toInt(),
            durationText = 0x66FFFFFF.toInt(),
            action = 0xE6FFFFFF.toInt(),
            seekBarForeground = 0xE5FFFFFF.toInt(),
            seekBarBackground = 0x1AFFFFFF.toInt()
        )
        val tinted = colors.tinted(0xFF90CAF9.toInt())
        assertEquals(0x80, tinted.secondaryText ushr 24)
        assertEquals(0x66, tinted.durationText ushr 24)
        assertTrue(MediaContentTint.isLight(tinted.primaryText))
        assertTrue(MediaContentTint.isLight(tinted.action))
    }

    @Test fun cardColorsAtFullStrengthUseAccent() {
        val colors = io.github.satoxyan.hyperpull.mediacard.island.CardColors(
            primaryText = 0xFFFFFFFF.toInt(),
            secondaryText = 0x80FFFFFF.toInt(),
            durationText = 0x66FFFFFF.toInt(),
            action = 0xE6FFFFFF.toInt(),
            seekBarForeground = 0xE5FFFFFF.toInt(),
            seekBarBackground = 0x1AFFFFFF.toInt()
        )
        val tinted = colors.tinted(0xFF90CAF9.toInt(), 100)
        assertEquals(0xFF90CAF9.toInt(), tinted.primaryText)
        assertEquals(0x80, tinted.secondaryText ushr 24)
    }

    @Test fun nullAccentLeavesCardColorsUnchanged() {
        val colors = io.github.satoxyan.hyperpull.mediacard.island.CardColors(
            primaryText = 0xFFFFFFFF.toInt(),
            secondaryText = 0x80FFFFFF.toInt(),
            durationText = 0x66FFFFFF.toInt(),
            action = 0xE6FFFFFF.toInt(),
            seekBarForeground = 0xE5FFFFFF.toInt(),
            seekBarBackground = 0x1AFFFFFF.toInt()
        )
        assertEquals(colors, colors.accented(null))
    }

    @Test fun existingAccentBaseKeepsItsColor() {
        val accent = 0xFFB3E5FC.toInt()
        assertEquals(
            accent,
            MediaContentTint.tintedText(accent, accent, 0xFF0D47A1.toInt())
        )
    }

    @Test fun neutralTextStillGetsTint() {
        val tinted = MediaContentTint.tintedText(
            0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt()
        )
        assertTrue(tinted != 0xFFFFFFFF.toInt())
    }

    @Test fun strengthHundredReturnsAccentForLightAndDarkText() {
        assertEquals(
            0xFF90CAF9.toInt(),
            MediaContentTint.tintAtStrength(0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 100)
        )
        assertEquals(
            0xFF0D47A1.toInt(),
            MediaContentTint.tintAtStrength(0xFF1D1D1F.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 100)
        )
    }

    @Test fun strengthOneStaysNearlyNeutral() {
        val light = MediaContentTint.tintAtStrength(0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
        val dark = MediaContentTint.tintAtStrength(0xFF1D1D1F.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
        assertTrue(MediaContentTint.isLight(light))
        assertFalse(MediaContentTint.isLight(dark))
        assertTrue(channelDistance(light, 0xFFFFFFFF.toInt()) <= 4)
        assertTrue(channelDistance(dark, 0xFF1D1D1F.toInt()) <= 4)
    }

    @Test fun darkAccentConfigMovesTowardNeutralBelowFullStrength() {
        val darkBase = 0xFF263238.toInt()
        val config = NotificationMediaColorConfig(
            textPrimary = darkBase,
            textSecondary = 0xCC263238.toInt(),
            backgroundStart = 0xFF101010.toInt(),
            backgroundEnd = 0xFF202020.toInt()
        )
        val low = tintColorConfigStrength(config, 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
        assertNotEquals(darkBase, low.textPrimary)
        assertFalse(MediaContentTint.isLight(low.textPrimary))
        assertTrue(channelDistance(low.textPrimary, 0xFF1D1D1F.toInt()) <= 4)
        assertEquals(0xCC, low.textSecondary ushr 24)
    }

    private fun channelDistance(a: Int, b: Int): Int = maxOf(
        kotlin.math.abs(((a ushr 16) and 0xFF) - ((b ushr 16) and 0xFF)),
        kotlin.math.abs(((a ushr 8) and 0xFF) - ((b ushr 8) and 0xFF)),
        kotlin.math.abs((a and 0xFF) - (b and 0xFF))
    )

    @Test fun strengthPreservesAlpha() {
        assertEquals(
            0x80,
            MediaContentTint.tintAtStrength(0x80FFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 35) ushr 24
        )
    }

    @Test fun accentBaseMovesTowardNeutralBelowFullStrength() {
        val accent = 0xFF90CAF9.toInt()
        val result = MediaContentTint.tintAtStrength(accent, accent, 0xFF0D47A1.toInt(), 1)
        assertTrue(result != accent)
        assertTrue(MediaContentTint.isLight(result))
    }

    @Test fun strengthConfigUsesNeutralBaseAtLowStrength() {
        val config = NotificationMediaColorConfig(
            textPrimary = 0xFF90CAF9.toInt(),
            textSecondary = 0xCC90CAF9.toInt(),
            backgroundStart = 0xFF101010.toInt(),
            backgroundEnd = 0xFF202020.toInt()
        )
        val low = tintColorConfigStrength(config, 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
        assertTrue(MediaContentTint.isLight(low.textPrimary))
        assertEquals(0xCC, low.textSecondary ushr 24)
    }
}
