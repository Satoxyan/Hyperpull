package io.github.satoxyan.hyperpull.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.satoxyan.hyperpull.R
import io.github.satoxyan.hyperpull.settings.MediaCardConstants
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_CARD_THEME
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_COVER_STYLE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH
import io.github.satoxyan.hyperpull.settings.MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE
import io.github.satoxyan.hyperpull.settings.MediaCardValues
import io.github.satoxyan.hyperpull.settings.MediaCardPrefs
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MediaCardSettingsScreen() {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()

    var coverStyle by remember {
        mutableIntStateOf(
            MediaCardValues.clampCoverStyle(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE, DEFAULT_HOOK_NOTIFICATION_MEDIA_COVER_STYLE)
            )
        )
    }
    var hideCoverSource by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE, DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE)
        )
    }
    var hideDeviceSwitch by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH, DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH)
        )
    }
    var backgroundStyle by remember {
        mutableIntStateOf(
            MediaCardValues.clampBackgroundStyle(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE, DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE)
            )
        )
    }
    var cardTheme by remember {
        mutableIntStateOf(
            MediaCardValues.clampTheme(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME, DEFAULT_HOOK_NOTIFICATION_MEDIA_CARD_THEME)
            )
        )
    }
    var ambientFlowMode by remember {
        mutableIntStateOf(
            MediaCardValues.clampAmbientFlowMode(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE, DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE)
            )
        )
    }
    var pauseRestore by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(
                context,
                KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT,
                DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT,
            )
        )
    }
    var backgroundColorAnimation by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION, DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION)
        )
    }
    var backgroundBlur by remember {
        mutableIntStateOf(
            MediaCardValues.clampBlur(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR, DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR)
            )
        )
    }
    var backgroundTintStrength by remember {
        mutableIntStateOf(
            MediaCardValues.clampTintStrength(
                MediaCardPrefs.getInt(
                    context,
                    MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_TINT_STRENGTH,
                    MediaCardConstants.MEDIA_TINT_STRENGTH_DEFAULT
                )
            )
        )
    }
    var backgroundAutoInvert by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT, DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT)
        )
    }
    var softCoverTone by remember {
        mutableIntStateOf(
            MediaCardValues.clampSoftCoverTone(
                MediaCardPrefs.getInt(context, KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE, DEFAULT_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE)
            )
        )
    }
    var islandCoverStyle by remember {
        mutableIntStateOf(
            MediaCardValues.clampCoverStyle(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE)
            )
        )
    }
    var islandHideCoverSource by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE)
        )
    }
    var islandHideDeviceSwitch by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH)
        )
    }
    var islandBackgroundStyle by remember {
        mutableIntStateOf(
            MediaCardValues.clampBackgroundStyle(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE)
            )
        )
    }
    var islandCardTheme by remember {
        mutableIntStateOf(
            MediaCardValues.clampTheme(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME)
            )
        )
    }
    var islandAmbientFlowMode by remember {
        mutableIntStateOf(
            MediaCardValues.clampAmbientFlowMode(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE)
            )
        )
    }
    var islandBackgroundColorAnimation by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION)
        )
    }
    var islandBackgroundBlur by remember {
        mutableIntStateOf(
            MediaCardValues.clampBlur(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR)
            )
        )
    }
    var islandTintStrength by remember {
        mutableIntStateOf(
            MediaCardValues.clampTintStrength(
                MediaCardPrefs.getInt(
                    context,
                    MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH,
                    MediaCardConstants.MEDIA_TINT_STRENGTH_DEFAULT
                )
            )
        )
    }
    var islandBackgroundAutoInvert by remember {
        mutableStateOf(
            MediaCardPrefs.getBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT)
        )
    }
    var islandSoftCoverTone by remember {
        mutableIntStateOf(
            MediaCardValues.clampSoftCoverTone(
                MediaCardPrefs.getInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE, MediaCardConstants.DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE)
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_summary),
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        val state = rememberLazyListState()
        val contentPadding = remember(innerPadding) {
            PaddingValues(
                start = 0.dp,
                top = innerPadding.calculateTopPadding() + 4.dp,
                end = 0.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            )
        }
        LazyColumn(
            state = state,
            contentPadding = contentPadding,
        ) {
            item(key = "cover") {
                SmallTitle(text = stringResource(R.string.settings_cover))
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                ) {
                    val styles = MediaCardValues.COVER_STYLES
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_cover_style),
                        items = listOf(
                            stringResource(R.string.settings_cover_default),
                            stringResource(R.string.settings_cover_circle),
                            stringResource(R.string.settings_cover_rotating_circle),
                            stringResource(R.string.settings_cover_hidden),
                        ),
                        selectedIndex = styles.indexOf(coverStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            coverStyle = styles[index]
                            MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE, coverStyle)
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.settings_hide_cover_source),
                        checked = hideCoverSource,
                        onCheckedChange = {
                            hideCoverSource = it
                            MediaCardPrefs.putBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE, it)
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.settings_hide_device_switch),
                        checked = hideDeviceSwitch,
                        onCheckedChange = {
                            hideDeviceSwitch = it
                            MediaCardPrefs.putBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH, it)
                        },
                    )
                }
            }

            item(key = "background") {
                SmallTitle(text = stringResource(R.string.settings_background))
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                ) {
                    val styles = MediaCardValues.BACKGROUND_STYLES
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_background_style),
                        items = listOf(
                            stringResource(R.string.settings_background_default),
                            stringResource(R.string.settings_background_cover_art),
                            stringResource(R.string.settings_background_blurred_cover),
                            stringResource(R.string.settings_background_radial_gradient),
                            stringResource(R.string.settings_background_linear_gradient),
                            stringResource(R.string.settings_background_soft_cover),
                        ),
                        selectedIndex = styles.indexOf(backgroundStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            backgroundStyle = styles[index]
                            MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE, backgroundStyle)
                        },
                    )

                    Column {
                        if (backgroundStyle == MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_DEFAULT) {
                            val themes = MediaCardValues.THEMES
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_card_theme),
                                items = listOf(
                                    stringResource(R.string.settings_theme_follow_system),
                                    stringResource(R.string.settings_theme_light),
                                    stringResource(R.string.settings_theme_dark),
                                ),
                                selectedIndex = themes.indexOf(cardTheme).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    cardTheme = themes[index]
                                    MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME, cardTheme)
                                },
                            )

                            val modes = MediaCardValues.AMBIENT_FLOW_MODES
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_ambient_flow_mode),
                                items = listOf(
                                    stringResource(R.string.settings_ambient_flow_dynamic),
                                    stringResource(R.string.settings_ambient_flow_cover_color),
                                    stringResource(R.string.settings_ambient_flow_custom_full),
                                    stringResource(R.string.settings_ambient_flow_disabled),
                                ),
                                selectedIndex = modes.indexOf(ambientFlowMode).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    ambientFlowMode = modes[index]
                                    MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE, ambientFlowMode)
                                },
                            )

                            val pauseToggleVisible =
                                ambientFlowMode == MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DYNAMIC ||
                                    ambientFlowMode == MediaCardConstants.NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR
                            if (pauseToggleVisible) {
                                SwitchPreference(
                                    title = stringResource(R.string.settings_ambient_flow_pause_restore),
                                    summary = stringResource(R.string.settings_ambient_flow_pause_restore_summary),
                                    checked = pauseRestore,
                                    onCheckedChange = {
                                        pauseRestore = it
                                        MediaCardPrefs.putBoolean(
                                            context,
                                            KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT,
                                            it,
                                        )
                                    },
                                )
                            }
                        } else {
                            if (backgroundStyle == MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_SOFT_COVER) {
                                val tones = MediaCardValues.SOFT_COVER_TONES
                                OverlayDropdownPreference(
                                    title = stringResource(R.string.settings_soft_cover_tone),
                                    items = listOf(
                                        stringResource(R.string.settings_tone_light),
                                        stringResource(R.string.settings_tone_dark),
                                    ),
                                    selectedIndex = tones.indexOf(softCoverTone).coerceAtLeast(0),
                                    onSelectedIndexChange = { index ->
                                        softCoverTone = tones[index]
                                        MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE, softCoverTone)
                                    },
                                )
                            }

                            SwitchPreference(
                                title = stringResource(R.string.settings_background_color_animation),
                                checked = backgroundColorAnimation,
                                onCheckedChange = {
                                    backgroundColorAnimation = it
                                    MediaCardPrefs.putBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION, it)
                                },
                            )

                            TintStrengthPreference(
                                value = backgroundTintStrength,
                                onValueChangeFinished = {
                                    backgroundTintStrength = it
                                    MediaCardPrefs.putInt(
                                        context,
                                        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_TINT_STRENGTH,
                                        it
                                    )
                                },
                            )

                            if (backgroundStyle == MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_BLURRED_COVER) {
                                var sliderValue by remember(backgroundBlur) {
                                    mutableIntStateOf(backgroundBlur)
                                }
                                BasicComponent(
                                    title = stringResource(R.string.settings_background_blur),
                                    endActions = {
                                        Text(
                                            text = sliderValue.toString(),
                                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                    bottomAction = {
                                        Slider(
                                            value = sliderValue.toFloat(),
                                            onValueChange = {
                                                sliderValue = it.roundToInt().coerceIn(1, 20)
                                            },
                                            onValueChangeFinished = {
                                                backgroundBlur = sliderValue
                                                MediaCardPrefs.putInt(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR, sliderValue)
                                            },
                                            valueRange = 1f..20f,
                                            steps = 18,
                                        )
                                    },
                                )
                            }

                            if (backgroundStyle == MediaCardConstants.NOTIFICATION_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT) {
                                SwitchPreference(
                                    title = stringResource(R.string.settings_background_auto_invert),
                                    checked = backgroundAutoInvert,
                                    onCheckedChange = {
                                        backgroundAutoInvert = it
                                        MediaCardPrefs.putBoolean(context, KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT, it)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "island_expanded_media") {
                SmallTitle(text = stringResource(R.string.settings_island_section))
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                ) {
                    val styles = MediaCardValues.ISLAND_COVER_STYLES
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_cover_style),
                        items = listOf(
                            stringResource(R.string.settings_cover_default),
                            stringResource(R.string.settings_cover_circle),
                            stringResource(R.string.settings_cover_rotating_circle),
                            stringResource(R.string.settings_cover_hidden),
                        ),
                        selectedIndex = styles.indexOf(islandCoverStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            islandCoverStyle = styles[index]
                            MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE, islandCoverStyle)
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.settings_hide_cover_source),
                        checked = islandHideCoverSource,
                        onCheckedChange = {
                            islandHideCoverSource = it
                            MediaCardPrefs.putBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE, it)
                        },
                    )
                    SwitchPreference(
                        title = stringResource(R.string.settings_hide_device_switch),
                        checked = islandHideDeviceSwitch,
                        onCheckedChange = {
                            islandHideDeviceSwitch = it
                            MediaCardPrefs.putBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH, it)
                        },
                    )
                }
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                ) {
                    val styles = MediaCardValues.ISLAND_BACKGROUND_STYLES
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_background_style),
                        items = listOf(
                            stringResource(R.string.settings_background_default),
                            stringResource(R.string.settings_background_cover_art),
                            stringResource(R.string.settings_background_blurred_cover),
                            stringResource(R.string.settings_background_radial_gradient),
                            stringResource(R.string.settings_background_linear_gradient),
                            stringResource(R.string.settings_background_soft_cover),
                        ),
                        selectedIndex = styles.indexOf(islandBackgroundStyle).coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            islandBackgroundStyle = styles[index]
                            MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE, islandBackgroundStyle)
                        },
                    )

                    TintStrengthPreference(
                        value = islandTintStrength,
                        onValueChangeFinished = {
                            islandTintStrength = it
                            MediaCardPrefs.putInt(
                                context,
                                MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH,
                                it
                            )
                        },
                    )

                    Column {
                        if (islandBackgroundStyle == MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_DEFAULT) {
                            val themes = MediaCardValues.THEMES
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_card_theme),
                                items = listOf(
                                    stringResource(R.string.settings_theme_follow_system),
                                    stringResource(R.string.settings_theme_light),
                                    stringResource(R.string.settings_theme_dark),
                                ),
                                selectedIndex = themes.indexOf(islandCardTheme).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    islandCardTheme = themes[index]
                                    MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME, islandCardTheme)
                                },
                            )

                            val modes = MediaCardValues.ISLAND_AMBIENT_FLOW_MODES
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_island_ambient_flow),
                                items = listOf(
                                    stringResource(R.string.settings_island_ambient_flow_default),
                                    stringResource(R.string.settings_island_ambient_flow_cover_color),
                                    stringResource(R.string.settings_ambient_flow_custom_full),
                                    stringResource(R.string.settings_ambient_flow_disabled),
                                ),
                                selectedIndex = modes.indexOf(islandAmbientFlowMode).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    islandAmbientFlowMode = modes[index]
                                    MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE, islandAmbientFlowMode)
                                },
                            )
                        } else {
                            if (islandBackgroundStyle == MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_SOFT_COVER) {
                                val tones = MediaCardValues.SOFT_COVER_TONES
                                OverlayDropdownPreference(
                                    title = stringResource(R.string.settings_soft_cover_tone),
                                    items = listOf(
                                        stringResource(R.string.settings_tone_light),
                                        stringResource(R.string.settings_tone_dark),
                                    ),
                                    selectedIndex = tones.indexOf(islandSoftCoverTone).coerceAtLeast(0),
                                    onSelectedIndexChange = { index ->
                                        islandSoftCoverTone = tones[index]
                                        MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE, islandSoftCoverTone)
                                    },
                                )
                            }

                            SwitchPreference(
                                title = stringResource(R.string.settings_background_color_animation),
                                checked = islandBackgroundColorAnimation,
                                onCheckedChange = {
                                    islandBackgroundColorAnimation = it
                                    MediaCardPrefs.putBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION, it)
                                },
                            )

                            if (islandBackgroundStyle == MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_BLURRED_COVER) {
                                var sliderValue by remember(islandBackgroundBlur) {
                                    mutableIntStateOf(islandBackgroundBlur)
                                }
                                BasicComponent(
                                    title = stringResource(R.string.settings_background_blur),
                                    endActions = {
                                        Text(
                                            text = sliderValue.toString(),
                                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                    bottomAction = {
                                        Slider(
                                            value = sliderValue.toFloat(),
                                            onValueChange = {
                                                sliderValue = it.roundToInt().coerceIn(1, 20)
                                            },
                                            onValueChangeFinished = {
                                                islandBackgroundBlur = sliderValue
                                                MediaCardPrefs.putInt(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR, sliderValue)
                                            },
                                            valueRange = 1f..20f,
                                            steps = 18,
                                        )
                                    },
                                )
                            }

                            if (islandBackgroundStyle == MediaCardConstants.ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT) {
                                SwitchPreference(
                                    title = stringResource(R.string.settings_background_auto_invert),
                                    checked = islandBackgroundAutoInvert,
                                    onCheckedChange = {
                                        islandBackgroundAutoInvert = it
                                        MediaCardPrefs.putBoolean(context, MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT, it)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TintStrengthPreference(
    value: Int,
    onValueChangeFinished: (Int) -> Unit,
) {
    var sliderValue by remember(value) { mutableIntStateOf(value) }
    BasicComponent(
        title = stringResource(R.string.settings_foreground_tint),
        endActions = {
            if (sliderValue != MediaCardConstants.MEDIA_TINT_STRENGTH_DEFAULT) {
                Text(
                    text = stringResource(R.string.settings_reset),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .clickable {
                            sliderValue = MediaCardConstants.MEDIA_TINT_STRENGTH_DEFAULT
                            onValueChangeFinished(MediaCardConstants.MEDIA_TINT_STRENGTH_DEFAULT)
                        },
                )
            }
            Text(
                text = sliderValue.toString(),
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        bottomAction = {
            Slider(
                value = sliderValue.toFloat(),
                onValueChange = {
                    sliderValue = it.roundToInt().coerceIn(
                        MediaCardConstants.MEDIA_TINT_STRENGTH_MIN,
                        MediaCardConstants.MEDIA_TINT_STRENGTH_MAX
                    )
                },
                onValueChangeFinished = { onValueChangeFinished(sliderValue) },
                valueRange = MediaCardConstants.MEDIA_TINT_STRENGTH_MIN.toFloat()..
                    MediaCardConstants.MEDIA_TINT_STRENGTH_MAX.toFloat(),
                steps = MediaCardConstants.MEDIA_TINT_STRENGTH_MAX -
                    MediaCardConstants.MEDIA_TINT_STRENGTH_MIN - 1,
            )
        },
    )
}
