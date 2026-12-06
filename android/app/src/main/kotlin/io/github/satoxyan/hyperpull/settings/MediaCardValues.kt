package io.github.satoxyan.hyperpull.settings

object MediaCardValues {
    val THEMES = listOf(
        MediaCardConstants.MEDIA_CARD_THEME_FOLLOW_SYSTEM,
        MediaCardConstants.MEDIA_CARD_THEME_ALWAYS_LIGHT,
        MediaCardConstants.MEDIA_CARD_THEME_ALWAYS_DARK,
    )
    val COVER_STYLES = listOf(
        MediaCardConstants.NOTIFICATION_MEDIA_COVER_STYLE_DEFAULT,
        MediaCardConstants.NOTIFICATION_MEDIA_COVER_STYLE_CIRCLE,
        MediaCardConstants.NOTIFICATION_MEDIA_COVER_STYLE_ROTATING_CIRCLE,
        MediaCardConstants.NOTIFICATION_MEDIA_COVER_STYLE_HIDDEN,
    )
    val BACKGROUND_STYLES = listOf(
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_DEFAULT,
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_COVER_ART,
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_BLURRED_COVER,
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_RADIAL_GRADIENT,
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT,
        MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_SOFT_COVER,
    )
    val SOFT_COVER_TONES = listOf(
        MediaCardConstants.MEDIA_SOFT_COVER_TONE_LIGHT,
        MediaCardConstants.MEDIA_SOFT_COVER_TONE_DARK,
    )
    val AMBIENT_FLOW_MODES = listOf(
        MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DYNAMIC,
        MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR,
        MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL,
        MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DISABLED,
    )
    val ISLAND_COVER_STYLES = listOf(
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_CIRCLE,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_ROTATING_CIRCLE,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_COVER_STYLE_HIDDEN,
    )
    val ISLAND_BACKGROUND_STYLES = listOf(
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_DEFAULT,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_COVER_ART,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_BLURRED_COVER,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_RADIAL_GRADIENT,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_SOFT_COVER,
    )
    val ISLAND_AMBIENT_FLOW_MODES = listOf(
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DEFAULT,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL,
        MediaCardConstants.ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DISABLED,
    )

    fun clampTheme(value: Int) = value.coerceIn(0, 2)
    fun clampCoverStyle(value: Int) = value.coerceIn(0, 3)
    fun clampBackgroundStyle(value: Int) = value.coerceIn(0, 5)
    fun clampBlur(value: Int) = value.coerceIn(1, 20)
    fun clampSoftCoverTone(value: Int) = value.coerceIn(0, 1)
    fun clampTintStrength(value: Int) = value.coerceIn(
        MediaCardConstants.MEDIA_TINT_STRENGTH_MIN,
        MediaCardConstants.MEDIA_TINT_STRENGTH_MAX
    )
    fun clampAmbientFlowMode(value: Int) = value.coerceIn(0, 3)
}
