# Island Expanded Media Card Implementation Plan

> **For the implementer:** execute this plan task by task in order. Each task compiles and commits. Do not skip verification.

**Goal:** Add a complete HyperOS Super Island "expanded media card" port to HyperPull: settings UI, live refresh, and the SystemUI hooks/rendering for card theme, cover style, background style (including blurred cover, gradients, soft cover), and ambient flow.

**Reference:** HyperLyrics-Enhanced (`juren233/HyperLyrics-Enhanced`) at commit `5c6d3ea3eb8a5a2c879a768d980f5a7aa36d77ab`. A sparse checkout exists at `/tmp/opencode/hle`. If absent, re-clone and check out that commit.

**Scope decisions (approved by user):**
- Full port: settings + hooks + all island expanded card features.
- HyperPull's existing features stay always-on; only the ported media-card features are preference-driven.
- No lyric/AOD features. Lyric bridge calls are removed, not stubbed, unless a value is needed for behavior.
- No Compose animation dependency: use plain `if` blocks in the settings UI (existing screen style).

## Porting rules (apply to every ported file)

1. Destination package: `io.github.satoxyan.hyperpull.mediacard.island` (subpackage `background` where the reference has one).
2. Import rewrites:
   - `com.juren233.hyperlyricsenhanced.BuildConfig` → `io.github.satoxyan.hyperpull.BuildConfig`
   - `com.juren233.hyperlyricsenhanced.common.RootConstants` → `io.github.satoxyan.hyperpull.settings.MediaCardConstants as RootConstants`
   - `com.juren233.hyperlyricsenhanced.root.SystemUiEnhancementGate` → `io.github.satoxyan.hyperpull.mediacard.SystemUiEnhancementGate`
   - `com.juren233.hyperlyricsenhanced.root.reload.SystemUiHookLifetime` → `io.github.satoxyan.hyperpull.mediacard.SystemUiHookLifetime`
   - `com.juren233.hyperlyricsenhanced.root.utils.HookLogger` / `MediaCardDiagnosticLogger` → `io.github.satoxyan.hyperpull.util.*`
   - `com.juren233.hyperlyricsenhanced.root.mediacard.` → `io.github.satoxyan.hyperpull.mediacard.`
   - `com.juren233.hyperlyricsenhanced.root.island.IslandProbeUtils` → `io.github.satoxyan.hyperpull.mediacard.island.IslandProbeUtils`
3. Replace the private prefs getter:
   ```kotlin
   private val prefs: SharedPreferences?
       get() = MediaCardRuntime.prefs
   ```
   (imports: `io.github.satoxyan.hyperpull.mediacard.MediaCardRuntime`). Delete `root.HookEntry` imports.
4. Delete the `module: XposedModule?` field and any `initialize(xposedModule)` method that only stored it; delete callers. Keep `hook(module, classLoader)` signatures for the installers.
5. Keep the original Apache-2.0 header on every ported file.
6. Skip `IslandReflect.kt`, `IslandBackgroundTraceDiagnostics.kt`, `IslandAlbumCoverStyleHooker.kt`, `IslandTextHookerSupport.kt`, and all lyric/AOD files. They are either unused by the expanded card or belong to out-of-scope features.

## Task 1: Constants, values, refresh routing

**Files:**
- Modify `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardConstants.kt`
- Modify `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValues.kt`
- Modify `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargets.kt`
- Modify `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshPolicy.kt`
- Test `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValuesTest.kt`
- Test `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargetsTest.kt`

- [ ] **Step 1: Add keys and values.** Exact names and numbers:

```kotlin
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME = "hyperpull_island_media_card_theme"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE = "hyperpull_island_media_cover_style"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE = "hyperpull_island_media_hide_cover_source"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH = "hyperpull_island_media_hide_device_switch"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE = "hyperpull_island_media_background_style"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR = "hyperpull_island_media_background_blur"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION = "hyperpull_island_media_background_color_animation"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT = "hyperpull_island_media_background_auto_invert"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE = "hyperpull_island_media_soft_cover_tone"
const val KEY_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE = "hyperpull_island_media_ambient_flow_mode"

const val ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT = 0
const val ISLAND_EXPANDED_MEDIA_COVER_STYLE_CIRCLE = 1
const val ISLAND_EXPANDED_MEDIA_COVER_STYLE_ROTATING_CIRCLE = 2
const val ISLAND_EXPANDED_MEDIA_COVER_STYLE_HIDDEN = 3

const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_DEFAULT = 0
const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_COVER_ART = 1
const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_BLURRED_COVER = 2
const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_RADIAL_GRADIENT = 3
const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT = 4
const val ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_SOFT_COVER = 5

const val ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DEFAULT = 0
const val ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DISABLED = 1
const val ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR = 2
const val ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL = 3

const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_CARD_THEME = MEDIA_CARD_THEME_ALWAYS_DARK
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_COVER_STYLE = ISLAND_EXPANDED_MEDIA_COVER_STYLE_DEFAULT
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_COVER_SOURCE = false
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_HIDE_DEVICE_SWITCH = false
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE = ISLAND_EXPANDED_MEDIA_BACKGROUND_STYLE_DEFAULT
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_BLUR = 10
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_COLOR_ANIMATION = false
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_BACKGROUND_AUTO_INVERT = false
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_SOFT_COVER_TONE = MEDIA_SOFT_COVER_TONE_DARK
const val DEFAULT_HOOK_ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE = ISLAND_EXPANDED_MEDIA_AMBIENT_FLOW_MODE_DEFAULT
```

- [ ] **Step 2: Add `MediaCardValues` lists and clamp helpers.**

```kotlin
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
```
`clampTheme`, `clampCoverStyle`, `clampBackgroundStyle`, `clampBlur`, `clampSoftCoverTone`, `clampAmbientFlowMode` already fit both card families.

- [ ] **Step 3: Route island keys.**
  - `CARD_THEME`: island card theme key, island ambient flow mode key.
  - `BACKGROUND`: island background style, blur, color animation, auto invert, soft cover tone.
  - `COVER`: island cover style, hide cover source, hide device switch.

- [ ] **Step 4: Dispatch island refreshes in `MediaCardRefreshPolicy`** (same `mainHandler.post`):
  - `CARD_THEME` → `Notification...refreshCardTheme()` **and** `IslandExpandedMediaAmbientFlowHooker.refreshCardTheme()`.
  - `BACKGROUND` → both `refreshBackgroundStyle()`.
  - `COVER` → `NotificationMediaCoverStyleHooker.refresh()` **and** `IslandExpandedMediaAmbientFlowHooker.refreshMediaElements()`.
  - `AMBIENT_FLOW` → notification `refreshAmbientFlow()` only (island flow keys map to `CARD_THEME`).

- [ ] **Step 5: Extend tests.** Add assertions that every island key routes to the expected target and that island option lists contain the exact documented values (`ISLAND_AMBIENT_FLOW_MODES == listOf(0, 2, 3, 1)`).

- [ ] **Step 6: Run** `./gradlew :app:testDebugUnitTest --tests '*MediaCardValuesTest' --tests '*MediaCardRefreshTargetsTest'` and commit.

---

## Task 2: Settings section

**Files:**
- Modify `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/ui/MediaCardSettingsScreen.kt`
- Modify `android/app/src/main/res/values/strings.xml`

- [ ] **Step 1: Add strings** (MIUI-style English; reuse existing notification strings where identical):
  - `settings_island_section` = "Super Island media card"
  - `settings_island_ambient_flow` = "Ambient flow"
  - `settings_island_ambient_flow_default` = "Dynamic (default)"
  - `settings_island_ambient_flow_cover_color` = "Dynamic (cover color)"
  - Reuse: `settings_cover_style`, cover option strings, hide-cover/device strings, `settings_background_style` and background option strings, `settings_card_theme` and theme options, `settings_background_color_animation`, `settings_background_blur`, `settings_background_auto_invert`, `settings_soft_cover_tone` and tone options, `settings_ambient_flow_custom_full`, `settings_ambient_flow_disabled`.

- [ ] **Step 2: Add a new `item(key = "island_expanded_media")`** after the notification `background` item, mirroring `/tmp/opencode/hle/.../island/IslandExpandedMediaCardSection.kt`:
  - Card 1: cover style dropdown, hide cover source switch, hide device switch switch.
  - Card 2: background style dropdown.
  - If background style is `ISLAND...DEFAULT`: card theme dropdown + island ambient flow dropdown (options in `ISLAND_AMBIENT_FLOW_MODES` order: Default, Cover color, Custom full, Disabled).
  - Else: soft-cover tone dropdown when `SOFT_COVER`; color-animation switch; blur slider (1..20) when `BLURRED_COVER`; auto-invert switch when `LINEAR_GRADIENT`.
  - Use plain `if`/`Column`, not `AnimatedVisibility`.
  - Default island card theme is `ALWAYS_DARK`; load/clamp with the constants above.

- [ ] **Step 3: Persist** every change through `MediaCardPrefs.putInt/putBoolean` with the island key. Local state uses `remember` exactly like the notification section.

- [ ] **Step 4: Verify** `./gradlew :app:assembleDebug` and commit.

---

## Task 3: Port primitives (no SystemUI calls)

**Create under** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/`:

| Source (`/tmp/opencode/hle/.../root/`) | Notes |
|---|---|
| `island/IslandProbeUtils.kt` | Only gate import changes. |
| `mediacard/island/IslandExpandedMediaBinderMethodProfile.kt` | Verbatim + import rewrite. |
| `mediacard/island/IslandExpandedMediaBionicsProfile.kt` | Verbatim + import rewrite. |
| `mediacard/island/IslandExpandedMediaNotificationGlassProfile.kt` | Verbatim + import rewrite. |
| `mediacard/island/IslandExpandedMediaLightBackgroundPolicy.kt` | Verbatim + import rewrite (uses `RootConstants` alias). |
| `mediacard/island/IslandMediaElementVisibilityOverride.kt` | Verbatim. |
| `mediacard/island/IslandMediaVisibilityDiagnosticSampler.kt` | Verbatim. |
| `mediacard/island/IslandExpandedMediaElementController.kt` | Verbatim + import rewrite; no lyric refs. |
| `mediacard/island/AmbientFlowRelease.kt` | Verbatim. |

- [ ] **Step 1:** Copy each file, then apply the porting rules. Keep original copyright headers.
- [ ] **Step 2:** `./gradlew :app:compileDebugKotlin` must pass (the files may be unused at this point). Commit.

---

## Task 4: Port `NativeApi`

**Create** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowNativeApi.kt` from `/tmp/opencode/hle/.../IslandExpandedAmbientFlowNativeApi.kt` (980 lines).

- [ ] **Step 1:** Copy with the porting rules.
- [ ] **Step 2:** Remove the unused `IslandAlbumCoverStyleHooker` import. Replace `HookEntry` references and no others.
- [ ] **Step 3:** Verify `IslandExpandedMediaLightBackgroundPolicy`, `IslandExpandedMediaBionicsProfile`, `IslandExpandedMediaNotificationGlassProfile` all resolve. Compile. Commit.

---

## Task 5: Port background controller

**Create** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/background/IslandExpandedMediaBackgroundController.kt` from `/tmp/opencode/hle/.../background/IslandExpandedMediaBackgroundController.kt` (891 lines).

- [ ] **Step 1:** Copy with the porting rules.
- [ ] **Step 2:** Replace `prefs` getter with `MediaCardRuntime.prefs`; delete `module`/`initialize`.
- [ ] **Step 3:** `currentStyle`, `currentSoftCoverTone`, `currentBlurAmount`, `currentAutoInvert`, `currentColorAnimation` now read island keys via `MediaCardConstants` (already aliased as `RootConstants`).
- [ ] **Step 4:** Compile. Commit.

---

## Task 6: Port theme extensions

**Create** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowTheme.kt` from `/tmp/opencode/hle/.../IslandExpandedAmbientFlowTheme.kt` (945 lines).

- [ ] **Step 1:** Copy with porting rules.
- [ ] **Step 2:** Remove unused `IslandAlbumCoverStyleHooker` import.
- [ ] **Step 3:** Delete `onIslandAlbumIconUpdated` and `applyCoverPalette` (only the removed lyric island icon hook calls them). Keep `scheduleCoverColors` — it is the binder-artwork path and still drives cover-color mode.
- [ ] **Step 4:** Keep `refreshCardTheme`, `refreshBackgroundStyle`, `refreshAmbientFlow`, `refreshMediaElements`, fake-transition helpers, light-theme helpers, and the ambient-flow view builders.
- [ ] **Step 5:** Compile. Commit.

---

## Task 7: Port the hooker

**Create** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedMediaAmbientFlowHooker.kt` from `/tmp/opencode/hle/.../IslandExpandedMediaAmbientFlowHooker.kt` (605 lines).

- [ ] **Step 1:** Copy with porting rules.
- [ ] **Step 2:** Delete lyric/AOD integration:
  - Remove `LyriconDataBridge` import and the `rendererOwns` branches in `BinderHook` and `schedulePauseRecheck` (no lyric renderer exists).
  - Remove `IslandAlbumCoverStyleHooker.onPlaybackStateChanged(...)` calls and, because they are now the only consumer, remove `lastPlaybackBinder`, `playbackBinderFirstSeenAt`, `isRecentPlaybackBinder`, `schedulePauseRecheck`, `BINDER_SWITCH_GRACE_MS`, and `mainHandler`.
  - Remove `IslandBackgroundTraceDiagnostics` import and its `event(...)` calls inside `MiniBarUpdateHook` and `BackgroundUpdateHook`.
  - Remove `iconColorRequest`/`iconColorToken`/`iconColorPalette` fields and their reset lines in `releaseAll` (their only consumer was the removed `onIslandAlbumIconUpdated`).
- [ ] **Step 3:** Delete the `module` field, the `prefs` getter replacement per porting rule, and `initialize`. `hook(module, classLoader)` still installs binder/bg-view/seekbar hooks and must leave `nativeApi` set.
- [ ] **Step 4:** Keep `releaseAll`, fake-flow state fields, theme state fields, and all hooks (`BinderHook`, `PlaybackStartHook`, `ForegroundColorsHook`, `HeadGlowUpdateHook`, `BackgroundUpdateHook`, `ExpandedVisibilityHook`, `ClosingToExpandedHook`, `MiniBarUpdateHook`).
- [ ] **Step 5:** Compile. Commit.

Expected: after this task the only unresolved references are the fake-transition installer functions and the island media installer, added next.

---

## Task 8: Install hooks and wire live refresh

**Create** `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedMediaViewHooker.kt`:

- [ ] **Step 1:** Port the theme/visibility subset of `/tmp/opencode/hle/.../root/island/FakeIslandTransitionHooker.kt`:
  - `TrackingStartHook`: run `chain.proceed()`, then `applyFakeTransitionTheme(fakeView)`.
  - `PrepareVisibleHook`: run `chain.proceed()`, then `restoreFakeTransitionTheme(fakeView)`.
  - `VisibilityHook`: before `proceed()` when visibility == `VISIBLE`, call `restoreFakeTransitionTheme(fakeView)`; after `proceed()` when visibility == `INVISIBLE`, call `restoreFakeTransitionTheme(fakeView)`.
  - Skip `StateChangedHook` (it only synchronized the removed lyric gradient cover), `FakeIslandTransitionState`, and all `IslandTextHookerSupport` calls.
- [ ] **Step 2:** Add an `install(module, cl)` that loads these classes and installs:
  - `DynamicIslandContentFakeView`: `onTrackingFakeViewStart()` and `updateViewStateWhenOpenAnimStart()` (both no-arg), `setVisibility(int)` declared on the fake class.
  - `DynamicIslandBaseContentView`: `updateMiniBar(1 param)`, `updateBackgroundBg(View, boolean)`.
  - `DynamicIslandExpandedView`: `onVisibilityChanged(View, int)`.
  - `DynamicIslandContentFakeView`: `setClosingToExpanded(boolean, boolean)`.
  - Wrap each group in `runCatching` + `HookLogger.w` so a missing class on an older build does not break the other groups. Use `deoptimize` before each hook and `isAccessible = true` for non-public methods.
- [ ] **Step 3:** In `HyperPullModule`:
  - Keep the existing `com.android.systemui` branch. Add `IslandExpandedMediaAmbientFlowHooker.hook(this, param.defaultClassLoader)` there.
  - Add a `miui.systemui.plugin` branch that calls `IslandExpandedMediaViewHooker.install(this, param.defaultClassLoader)`.
  - Guard both with `runCatching` + `HookLogger.e` so a missing class does not abort the rest of `onPackageLoaded`.
- [ ] **Step 4:** Add `miui.systemui.plugin` to `android/app/src/main/resources/META-INF/xposed/scope.list` (keep existing entries).
- [ ] **Step 5:** Compile and run the unit suite. Commit.

---

## Task 9: Final verification and signed APK

- [ ] **Step 1:** `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease --no-daemon --console=plain` → BUILD SUCCESSFUL.
- [ ] **Step 2:** Sign exactly as the previous plan (build-tools 37.0.0, `~/.local/keystores/hyperpull-release.jks` + `hyperpull-keystore.properties`), output `/home/syoxide/HyperPull-media-card-test.apk`, then `apksigner verify --print-certs` and `sha256sum`.
- [ ] **Step 3:** Commit any remaining changes. Record the APK hash and device checklist in `.superpowers/sdd/2026-12-03-island-expanded-media-card/progress.md`:
  - Enable HyperPull in LSPosed, scope SystemUI + `miui.systemui.plugin`, reboot.
  - Open a media player; pull down the Super Island expanded card.
  - Check cover styles, background styles (default/cover art/blur/radial/linear/soft), blur slider, auto-invert, color animation, ambient flow modes, card theme.
  - Confirm toggling each setting updates the expanded card without reopening SystemUI.
  - Confirm notification-center card behavior is unchanged.

## Self-check

- [ ] Island settings match the reference option order and defaults.
- [ ] Island card theme default is Always dark, not Follow system.
- [ ] Island ambient flow values are `0,2,3,1` in the UI; notification values stay `1,2,3,0`.
- [ ] No lyric/AOD imports remain in `mediacard/island`.
- [ ] Both loaders are covered: main SystemUI for the media binder, `miui.systemui.plugin` for island views.
- [ ] Every island preference key has a refresh route.
