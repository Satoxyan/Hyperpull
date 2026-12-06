# Changelog

Feature history for HyperPull. Versions before 0.3.0 are documented from the
existing release notes.

## 0.8.4

- Media text, action buttons, seamless icon, and seekbar now use the cover
  accent color in every notification and expanded-card background style,
  matching the linear-gradient style instead of a faint blend. A new "Tint
  strength" slider (1–100, default 35) controls it separately for the
  notification card and the island, with a per-section Reset.
- The accent shade is picked by the background luminance (shade 50 for light
  backgrounds, shade 600 for dark ones), so contrast and the existing text
  alpha are preserved.

## 0.8.3

- Text, action buttons, seamless icon, and seekbar in the expanded media card
  and the notification-center media card now take a slight tint from the cover
  art's accent color in every background style, instead of staying neutral
  white/gray.
- Cover-art (1) and linear-gradient (4) styles keep their existing full accent;
  blurred-cover (2), radial (3), and soft-cover (5) styles now pick up the
  cover tint. The island light card theme is tinted too.
- The tint uses the same-luminance accent shade, so text stays readable and
  existing text alpha is preserved.

## 0.8.2

- Fixed the expanded media card background fading out before the next track's art
  faded in. The new cover now fades in over the still-opaque previous cover, so
  the background no longer turns translucent mid-transition.

## 0.8.1

- Fixed the expanded media card style not being applied after an app resumes the
  previous media session (seen with Bitchord): the card now re-applies its style
  when the expanded view becomes visible or when a binder attaches while the
  card is already shown, instead of waiting for the next island interaction.

## 0.8.0

- Fixed the media Super Island transition when a floated window is dropped back
  into the notch: the window now morphs into the media bar smoothly instead of
  showing a transparent or static black bar.
- Pulling the expanded media island out to a floating window keeps the custom
  cover style for the whole gesture.

## 0.7.0

- Added an LSPosed settings screen (no launcher icon) with media card
  customization for the notification center and the Super Island expanded card.
- Ported HyperLyrics-Enhanced's notification-center media card: cover styles,
  background styles (cover art, blurred cover, radial/linear gradient, soft
  cover), blur amount, auto-invert, color animation, card theme, and ambient
  flow.
- Ported the Super Island expanded media card with the same cover/background
  options plus island-specific card theme and ambient flow modes.
- Settings changes apply live to SystemUI and the `miui.systemui.plugin` without
  reopening SystemUI.
- Licensed HyperPull under GPL-3.0 and credited HyperLyrics-Enhanced. Ported
  Apache-2.0 files keep their original headers.

## 0.4.0

- Unlocked the media Super Island's pull-to-floating-window gesture for every
  media app, not only the packages in Xiaomi's
  `config_dynamic_island_miniwindow_media_whitelist` (Spotify and a few others).
- The gate is `NotificationSettingsManager.mediaIslandSupportMiniWindow(pkg)`
  inside the SystemUI plugin; the module attaches to the plugin's ClassLoader
  because the base SystemUI only contains a shell class without that method.

## 0.3.0

- Unlocked the simultaneous freeform window limit. Opening more floating windows
  no longer closes the oldest one.
- Removed the per-package freeform start gate (`shouldStopStartFreeform`).
- Removed the game-window freeform exclusivity rule, while keeping game windows
  pinnable.
- Added the `system` (System Framework) scope for the hooks in `system_server`.

## 0.2.0

- The notification mini-window bar now follows the stock heads-up rule: it
  appears only on heads-up notifications and never on rows inside the shade.
- Replaced the forced per-row visibility with a whitelist unlock at
  `AppMiniWindowManagerImpl.canNotificationSlide`, so SystemUI keeps deciding
  `canSlide` and every other gate.

## 0.1.0

- Initial release: every normal notification can be pulled into a HyperOS
  floating window, not just Xiaomi-whitelisted apps.
