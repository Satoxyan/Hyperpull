package io.github.satoxyan.hyperpull.mediacard

import io.github.satoxyan.hyperpull.settings.MediaCardConstants

object MediaCardRefreshTargets {
    enum class Target { CARD_THEME, BACKGROUND, AMBIENT_FLOW, COVER }

    fun forKey(key: String?): Set<Target> = when (key) {
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE ->
            setOf(Target.CARD_THEME)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_TINT_STRENGTH,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH ->
            setOf(Target.BACKGROUND)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT ->
            setOf(Target.AMBIENT_FLOW)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE,
        MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH ->
            setOf(Target.COVER)

        else -> emptySet()
    }
}
