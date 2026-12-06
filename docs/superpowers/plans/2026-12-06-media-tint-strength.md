# Media Tint Strength Slider Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a 1–100 foreground tint-strength slider for notification and island media cards, default 35, resettable per section.

**Architecture:** One preference per surface flows into the shared `NotificationMediaBackgroundRenderer.colorConfig()`. The tint base becomes neutral (white or `#1D1D1F`, chosen from the current text luminance) blended toward the matching accent shade by `strength / 100`; 100 reproduces the current full-accent look and 1 is nearly neutral. The island light-theme `CardColors` path uses the same island value.

**Tech Stack:** Kotlin, Android/Compose, Miuix KMP, JUnit 4, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-06-media-tint-strength-design.md`

## Global Constraints

- Slider range is `1..100`; default is `35`; reset target is `35`.
- Notification and island values are independent.
- Slider affects foreground only (text, buttons, icons, seekbar), never background colors.
- Existing text alpha values must be preserved.
- Settings copy stays English and MIUI-simple.
- Version stays `versionCode = 12`, `versionName = "0.8.4"` (the fix and this feature ship together in unreleased 0.8.4).
- Do not modify `0.8.3` tags or releases.

## Review Focus

- Strength `1` must be nearly neutral and strength `100` must exactly equal the accent shade; both directions are tested.
- Dark text must stay dark at every strength; light text must stay light; both are tested.
- A text color that is already the accent (styles 1 and 4) must still move toward neutral below 100; tested via `tintColorConfigStrength`.
- Changing the slider must invalidate the render cache and token; the cache/token fields include `tintStrength`.
- Notification and island must read their own preference; island light-theme `CardColors` must use the island value.

---

### Task 1: Tint math, constants, bounds, and refresh routing

**Files:**
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardConstants.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValues.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTint.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargets.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValuesTest.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargetsTest.kt`

**Interfaces:**
- Produces: `MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_TINT_STRENGTH`, `KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH`, `MEDIA_TINT_STRENGTH_MIN = 1`, `MEDIA_TINT_STRENGTH_MAX = 100`, `MEDIA_TINT_STRENGTH_DEFAULT = 35`.
- Produces: `MediaCardValues.clampTintStrength(value: Int): Int`.
- Produces: `MediaContentTint.tintAtStrength(existing: Int, accentLight: Int, accentDark: Int, strength: Int): Int`.
- Produces: `tintColorConfigStrength(config: NotificationMediaColorConfig, accentLight: Int, accentDark: Int, strength: Int): NotificationMediaColorConfig`.

- [ ] **Step 1: Write failing tint tests**

Add to `MediaContentTintTest.kt`:

```kotlin
@Test fun strengthHundredReturnsAccentForLightAndDarkText() {
    assertEquals(0xFF90CAF9.toInt(), MediaContentTint.tintAtStrength(0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 100))
    assertEquals(0xFF0D47A1.toInt(), MediaContentTint.tintAtStrength(0xFF1D1D1F.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 100))
}

@Test fun strengthOneStaysNearlyNeutral() {
    val light = MediaContentTint.tintAtStrength(0xFFFFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
    val dark = MediaContentTint.tintAtStrength(0xFF1D1D1F.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 1)
    assertTrue(MediaContentTint.isLight(light))
    assertFalse(MediaContentTint.isLight(dark))
}

@Test fun strengthPreservesAlpha() {
    assertEquals(0x80, MediaContentTint.tintAtStrength(0x80FFFFFF.toInt(), 0xFF90CAF9.toInt(), 0xFF0D47A1.toInt(), 35) ushr 24)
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
```

Add to `MediaCardValuesTest.kt`:

```kotlin
@Test fun clampsTintStrength() {
    assertEquals(1, MediaCardValues.clampTintStrength(0))
    assertEquals(100, MediaCardValues.clampTintStrength(101))
    assertEquals(35, MediaCardValues.clampTintStrength(35))
}
```

Add both tint keys to the list in `MediaCardRefreshTargetsTest.routesEveryBackgroundKey`.

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --tests '*MediaCardValuesTest' --tests '*MediaCardRefreshTargetsTest' --console=plain --no-daemon`
Expected: FAIL / unresolved references for the new constants and functions.

- [ ] **Step 3: Implement constants and clamp**

Add key/bounds/default constants to `MediaCardConstants`. Add `clampTintStrength` to `MediaCardValues`. Add both tint keys to the `BACKGROUND` branch of `MediaCardRefreshTargets.forKey`.

- [ ] **Step 4: Implement neutral-base tint**

In `MediaContentTint`, add `NEUTRAL_LIGHT = 0xFFFFFFFF.toInt()`, `NEUTRAL_DARK = 0xFF1D1D1F.toInt()`, and:

```kotlin
fun tintAtStrength(existing: Int, accentLight: Int, accentDark: Int, strength: Int): Int {
    val light = isLight(existing)
    val accent = if (light) accentLight else accentDark
    val neutral = if (light) NEUTRAL_LIGHT else NEUTRAL_DARK
    val base = (existing and 0xFF000000.toInt()) or (neutral and 0x00FFFFFF)
    return tint(base, accent, strength.coerceIn(1, 100) / 100f)
}
```

Add `tintColorConfigStrength` in the same file, copying only `textPrimary` and `textSecondary` through `tintAtStrength`.

- [ ] **Step 5: Run tests to verify they pass**

Run the Step 2 command. Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTint.kt android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargets.kt android/app/src/test
git commit -m "feat: add tint strength math and preference keys"
```

---

### Task 2: Renderer and controller wiring

**Files:**
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundRenderer.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundController.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/background/IslandExpandedMediaBackgroundController.kt`

**Interfaces:**
- Consumes: `tintColorConfigStrength` and the constants from Task 1.
- Produces: `render(..., softCoverTone: Int, tintStrength: Int, width: Int, height: Int)` and `renderDrawable(..., softCoverTone: Int, tintStrength: Int, width: Int, height: Int)`.
- Produces: `currentTintStrength(): Int` in both controllers (private).

- [ ] **Step 1: Thread `tintStrength` through the renderer**

Add the parameter after `softCoverTone` in `render`, `renderDrawable`, and `renderArtwork`; add it to `RenderCacheKey`; pass it to `colorConfig`; replace the final `tintColorConfig(..., ratio = 1f)` call with `tintColorConfigStrength(base, palette.accent1[8], palette.accent1[2], tintStrength)`. Update the comment to say 100 = full accent, lower = neutral blend.

- [ ] **Step 2: Wire the notification controller**

Add `currentTintStrength()` reading the notification key with `MEDIA_TINT_STRENGTH_DEFAULT`, clamped to min/max. Include it in the render token and pass it to `renderer.render(...)`. On the post-render recheck, compare `currentTintStrength()` with the captured value as well.

- [ ] **Step 3: Wire the island controller**

Same as Step 2 using the island key, `renderer.renderDrawable(...)`, and the existing token/recheck block.

- [ ] **Step 4: Compile**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:compileDebugKotlin --console=plain --no-daemon`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard
git commit -m "feat: apply tint strength to every media background style"
```

---

### Task 3: Island light-theme `CardColors`

**Files:**
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowNativeApi.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowTheme.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedMediaAmbientFlowHooker.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt`

**Interfaces:**
- Consumes: `MediaCardConstants.KEY_HOOK_ISLAND_EXPANDED_MEDIA_TINT_STRENGTH`, `MEDIA_TINT_STRENGTH_DEFAULT`.
- Produces: `CardColors.tinted(accent: Int, strength: Int)`, `CardColors.accented(accent: Int?, strength: Int = MEDIA_TINT_STRENGTH_DEFAULT)`, `CardColors.from(context: Context, accent: Int? = null, tintStrength: Int = MEDIA_TINT_STRENGTH_DEFAULT)`.
- Produces: `IslandExpandedMediaAmbientFlowHooker.islandTintStrength(): Int` (internal, in the theme file).

- [ ] **Step 1: Add a failing CardColors strength test**

```kotlin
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
```

- [ ] **Step 2: Run it to verify it fails**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --console=plain --no-daemon`
Expected: FAIL / no `tinted(Int, Int)` overload.

- [ ] **Step 3: Implement the overload and the island accessor**

Add `tinted(accent, strength)` delegating to the existing ratio method with `strength.coerceIn(1,100) / 100f`; change `accented` and `from` to take `tintStrength`. Add `islandTintStrength()` in the theme file reading `MediaCardRuntime.prefs` with clamp, and pass it at both `CardColors.from(...)` call sites.

- [ ] **Step 4: Run the test**

Run the Step 2 command. Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt
git commit -m "feat: use island tint strength in light theme"
```

---

### Task 4: Settings sliders and reset

**Files:**
- Modify: `android/app/src/main/res/values/strings.xml`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/ui/MediaCardSettingsScreen.kt`

**Interfaces:**
- Consumes: keys, default, and `clampTintStrength` from Task 1.

- [ ] **Step 1: Add strings**

```xml
<string name="settings_foreground_tint">Tint strength</string>
<string name="settings_reset">Reset</string>
```

- [ ] **Step 2: Add state**

Two `var ... by remember { mutableIntStateOf(MediaCardValues.clampTintStrength(MediaCardPrefs.getInt(...))) }` values: notification and island.

- [ ] **Step 3: Add the notification slider**

Inside the non-default background branch (alongside the animate/auto-invert rows), add a `BasicComponent` titled `settings_foreground_tint` with the current value in `endActions` and a Reset `Text` shown only when the value differs from `MEDIA_TINT_STRENGTH_DEFAULT`. The Reset click writes the default. `Slider` uses `valueRange = 1f..100f`, `steps = 98`; persist on `onValueChangeFinished` and refresh local state at the same time.

- [ ] **Step 4: Add the island slider**

Same component immediately after the island background-style dropdown (visible for every island style because the light-theme path also uses it), persisting the island key.

- [ ] **Step 5: Compile**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:compileDebugKotlin --console=plain --no-daemon`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/res/values/strings.xml android/app/src/main/kotlin/io/github/satoxyan/hyperpull/ui/MediaCardSettingsScreen.kt
git commit -m "feat: add tint strength sliders with reset"
```

---

### Task 5: Build, sign, and device check

**Files:**
- Modify: `CHANGELOG.md`

- [ ] **Step 1: Add the changelog bullet**

Under 0.8.4, record the 1–100 foreground tint slider (default 35) for notification and island.

- [ ] **Step 2: Full build and sign**

Run the project's existing sequence: `:app:testDebugUnitTest :app:assembleRelease`, `zipalign -f -p 4`, `apksigner sign`, output `/home/syoxide/HyperPull-0.8.4.apk`. Verify `versionCode=12`, `versionName=0.8.4`, and record SHA-256.

- [ ] **Step 3: Install and verify on device**

`adb install -r`, restart SystemUI with `su -c killall com.android.systemui`, then ask the user to expand the island and notification with a colorful cover. Confirm: slider moves live, default 35, Reset returns to 35, notification and island stay independent, and low values look nearly neutral while 100 matches the full accent.

- [ ] **Step 4: Commit changelog**

```bash
git add CHANGELOG.md
git commit -m "docs: note tint strength slider in 0.8.4"
```
