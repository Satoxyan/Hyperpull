package io.github.satoxyan.hyperpull.mediacard

import io.github.satoxyan.hyperpull.settings.MediaCardConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCardRefreshTargetsTest {
    @Test fun routesCardTheme() {
        assertEquals(
            setOf(MediaCardRefreshTargets.Target.CARD_THEME),
            MediaCardRefreshTargets.forKey(MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME),
        )
    }

    @Test fun routesEveryBackgroundKey() {
        val backgroundKeys = listOf(
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_TINT_STRENGTH,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH,
        )
        backgroundKeys.forEach { key ->
            assertEquals(
                setOf(MediaCardRefreshTargets.Target.BACKGROUND),
                MediaCardRefreshTargets.forKey(key),
            )
        }
    }

    @Test fun routesPauseRestoreAndCoverKeys() {
        assertEquals(
            setOf(MediaCardRefreshTargets.Target.AMBIENT_FLOW),
            MediaCardRefreshTargets.forKey(
                MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT,
            ),
        )
        listOf(
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE,
            MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH,
        ).forEach { key ->
            assertEquals(
                setOf(MediaCardRefreshTargets.Target.COVER),
                MediaCardRefreshTargets.forKey(key),
            )
        }
    }

    @Test fun routesIslandCardAndBackgroundKeys() {
        listOf(
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE,
        ).forEach { key ->
            assertEquals(
                setOf(MediaCardRefreshTargets.Target.CARD_THEME),
                MediaCardRefreshTargets.forKey(key),
            )
        }
        listOf(
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE,
        ).forEach { key ->
            assertEquals(
                setOf(MediaCardRefreshTargets.Target.BACKGROUND),
                MediaCardRefreshTargets.forKey(key),
            )
        }
    }

    @Test fun routesIslandCoverKeys() {
        listOf(
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE,
            MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH,
        ).forEach { key ->
            assertEquals(
                setOf(MediaCardRefreshTargets.Target.COVER),
                MediaCardRefreshTargets.forKey(key),
            )
        }
    }

    @Test fun ignoresUnrelatedKeys() {
        assertEquals(emptySet<MediaCardRefreshTargets.Target>(), MediaCardRefreshTargets.forKey("other"))
        assertEquals(emptySet<MediaCardRefreshTargets.Target>(), MediaCardRefreshTargets.forKey(null))
    }
}
