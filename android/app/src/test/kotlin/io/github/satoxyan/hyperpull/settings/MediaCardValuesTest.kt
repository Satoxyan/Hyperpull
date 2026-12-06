package io.github.satoxyan.hyperpull.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCardValuesTest {
    @Test fun optionListsMatchStoredValues() {
        assertEquals(listOf(0, 1, 2), MediaCardValues.THEMES)
        assertEquals(listOf(0, 1, 2, 3), MediaCardValues.COVER_STYLES)
        assertEquals(listOf(0, 1, 2, 3, 4, 5), MediaCardValues.BACKGROUND_STYLES)
        assertEquals(listOf(0, 1), MediaCardValues.SOFT_COVER_TONES)
        assertEquals(listOf(1, 2, 3, 0), MediaCardValues.AMBIENT_FLOW_MODES)
        assertEquals(listOf(0, 1, 2, 3), MediaCardValues.ISLAND_COVER_STYLES)
        assertEquals(listOf(0, 1, 2, 3, 4, 5), MediaCardValues.ISLAND_BACKGROUND_STYLES)
        assertEquals(listOf(0, 2, 3, 1), MediaCardValues.ISLAND_AMBIENT_FLOW_MODES)
    }

    @Test fun clampsOutOfRangeValues() {
        assertEquals(0, MediaCardValues.clampTheme(-1))
        assertEquals(2, MediaCardValues.clampTheme(9))
        assertEquals(0, MediaCardValues.clampCoverStyle(-5))
        assertEquals(3, MediaCardValues.clampCoverStyle(5))
        assertEquals(0, MediaCardValues.clampBackgroundStyle(-3))
        assertEquals(5, MediaCardValues.clampBackgroundStyle(8))
        assertEquals(1, MediaCardValues.clampBlur(0))
        assertEquals(20, MediaCardValues.clampBlur(99))
        assertEquals(0, MediaCardValues.clampSoftCoverTone(-1))
        assertEquals(1, MediaCardValues.clampSoftCoverTone(4))
        assertEquals(0, MediaCardValues.clampAmbientFlowMode(-1))
        assertEquals(3, MediaCardValues.clampAmbientFlowMode(9))
    }

    @Test fun clampsTintStrength() {
        assertEquals(1, MediaCardValues.clampTintStrength(0))
        assertEquals(100, MediaCardValues.clampTintStrength(101))
        assertEquals(35, MediaCardValues.clampTintStrength(35))
    }

    @Test fun defaultsLeaveTheStockCardUntouched() {
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_CARD_THEME)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_COVER_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH)
    }

    @Test fun islandDefaultsKeepStockCardUntilChosen() {
        assertEquals(MediaCardConstants.MEDIA_CARD_THEME_ALWAYS_DARK, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH)
    }
}
