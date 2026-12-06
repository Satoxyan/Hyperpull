# Media Content-Tinted Foreground Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tint island-expanded and media-notification text/buttons/icons/seekbar with the artwork's content accent, across module background styles 1–5 and the island light-theme path.

**Architecture:** A pure tint helper blends a style's existing foreground color 20% toward a same-luminance Monet accent. The shared `NotificationMediaBackgroundRenderer.colorConfig()` applies it once for island and notification. The island light-theme `CardColors` path applies the same helper using an accent extracted from the artwork and cached per binder.

**Tech Stack:** Kotlin, Android SystemUI hooks (LSPosed/libxposed), JUnit4 (plain JVM tests, no Robolectric).

**Spec:** `docs/superpowers/specs/2026-12-06-media-content-tinted-foreground-design.md`

## Global Constraints

- Tint ratio: `0.20f`.
- Light base color: `0xFFFFFFFF`; dark base color: `0xFF1D1D1F`.
- Accent source: Monet palette `accent1[2]` (light) and `accent1[8]` (dark).
- Preserve the original alpha channel of every foreground color.
- Do not touch style 0 / native foreground behavior.
- Do not add views, overlays, filters, or new hooks.
- No new dependencies.
- Verify with `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon`.
- Helper code must be pure Kotlin (no `android.graphics.Color` calls) so plain JUnit tests run.

## Review Focus

- Light secondary text on a dark background must stay light after tint (readable contrast).
- Dark text on a light background must stay dark after tint.
- Alpha of secondary/duration text must survive tint (e.g. `0xCC` stays `0xCC`).
- Missing artwork accent must leave `CardColors` exactly as before.
- Cached accent must recompute when the artwork drawable identity changes.

---

### Task 1: Pure tint helper + color-config transform

**Files:**
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTint.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt`

**Interfaces:**
- Produces:
  - `object MediaContentTint { const val DEFAULT_RATIO = 0.20f; fun tint(base: Int, accent: Int, ratio: Float = DEFAULT_RATIO): Int; fun isLight(color: Int): Boolean; fun tintedText(existing: Int, accentLight: Int, accentDark: Int, ratio: Float = DEFAULT_RATIO): Int }`
  - `fun tintColorConfig(config: NotificationMediaColorConfig, accentLight: Int, accentDark: Int, ratio: Float = MediaContentTint.DEFAULT_RATIO): NotificationMediaColorConfig`

- [ ] **Step 1: Write the failing tests**

Create `MediaContentTintTest.kt`:

```kotlin
package io.github.satoxyan.hyperpull.mediacard.color

import io.github.satoxyan.hyperpull.mediacard.notification.background.NotificationMediaColorConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --console=plain --no-daemon`
Expected: FAIL, unresolved reference `MediaContentTint` / `tintColorConfig`.

- [ ] **Step 3: Implement the helper**

Create `MediaContentTint.kt`:

```kotlin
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
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --console=plain --no-daemon`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTint.kt \
        android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt
git commit -m "feat: add content tint helper for media foreground colors"
```

---

### Task 2: Apply tint to shared island + notification color config

**Files:**
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundRenderer.kt:183-225`

**Interfaces:**
- Consumes: `tintColorConfig(config, accentLight, accentDark)` from Task 1.

- [ ] **Step 1: Wrap the per-style color result**

In `colorConfig()`, import `io.github.satoxyan.hyperpull.mediacard.color.tintColorConfig` and change the `when (style) { ... }` result so the computed `NotificationMediaColorConfig` is passed through:

```kotlin
val base = when (style) {
    // ...existing branches unchanged...
}
return tintColorConfig(base, palette.accent1[2], palette.accent1[8])
```

Do not change `backgroundStart` / `backgroundEnd`; only `textPrimary` / `textSecondary` are transformed.

- [ ] **Step 2: Build and run the whole test suite**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundRenderer.kt
git commit -m "feat: tint island and notification media text with cover accent"
```

---

### Task 3: Tint the island light-theme `CardColors`

**Files:**
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowNativeApi.kt:94-122`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowTheme.kt:362-376, ~700-800`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedMediaAmbientFlowHooker.kt:432-444`
- Test: add cases to `MediaContentTintTest.kt`

**Interfaces:**
- Consumes: `MediaContentTint.tint(base, accent, ratio)` from Task 1.
- Produces:
  - `CardColors.tinted(accent: Int, ratio: Float = MediaContentTint.DEFAULT_RATIO): CardColors`
  - `CardColors.accented(accent: Int?): CardColors`
  - `CardColors.Companion.from(context: Context, accent: Int? = null): CardColors`
  - `IslandExpandedMediaAmbientFlowHooker.contentAccent(api: NativeApi, binder: Any): Int?`

- [ ] **Step 1: Write the failing test**

Append to `MediaContentTintTest.kt`:

```kotlin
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
```

- [ ] **Step 2: Run test to verify it fails**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --console=plain --no-daemon`
Expected: FAIL, unresolved `tinted`.

- [ ] **Step 3: Add `tinted` and the accent parameter**

In `IslandExpandedAmbientFlowNativeApi.kt`, add to `CardColors`:

```kotlin
fun tinted(accent: Int, ratio: Float = MediaContentTint.DEFAULT_RATIO): CardColors = copy(
    primaryText = MediaContentTint.tint(primaryText, accent, ratio),
    secondaryText = MediaContentTint.tint(secondaryText, accent, ratio),
    durationText = MediaContentTint.tint(durationText, accent, ratio),
    action = MediaContentTint.tint(action, accent, ratio),
    seekBarForeground = MediaContentTint.tint(seekBarForeground, accent, ratio),
    seekBarBackground = MediaContentTint.tint(seekBarBackground, accent, ratio)
)

fun accented(accent: Int?): CardColors = if (accent == null) this else tinted(accent)
```

Change the companion factory signature to `fun from(context: Context, accent: Int? = null): CardColors` and return the existing white-level `CardColors` with `.accented(accent)` applied.

- [ ] **Step 4: Run test to verify it passes**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest --tests '*MediaContentTintTest' --console=plain --no-daemon`
Expected: PASS.

- [ ] **Step 5: Add the cached accent extractor**

In `IslandExpandedAmbientFlowTheme.kt`, add near the other caches:

```kotlin
private data class CachedAccent(val artwork: Drawable?, val color: Int?)
private val accentCache = Collections.synchronizedMap(WeakHashMap<Any, CachedAccent>())

internal fun IslandExpandedMediaAmbientFlowHooker.contentAccent(
    api: NativeApi,
    binder: Any
): Int? {
    val artwork = api.getArtwork(binder)
    accentCache[binder]?.let { cached ->
        if (cached.artwork === artwork) return cached.color
    }
    val color = artwork?.let { MediaArtworkSampler.sample(it) }?.let { bitmap ->
        try {
            MediaAmbientFlowPaletteExtractor.extractCoverMainColor(bitmap)
        } finally {
            bitmap.recycle()
        }
    }
    accentCache[binder] = CachedAccent(artwork, color)
    return color
}
```

Also clear the entry in `cleanupBinder()`: `accentCache.remove(binder)`.

- [ ] **Step 6: Pass the accent at both light-theme call sites**

In `applyCardTheme()` (`IslandExpandedAmbientFlowTheme.kt`):

```kotlin
val accent = contentAccent(api, binder)
val colors = CardColors.from(lightContext, accent)
```

In `ForegroundColorsHook` (`IslandExpandedMediaAmbientFlowHooker.kt`):

```kotlin
val accent = contentAccent(api, binder)
applyLightForeground(api, holder, CardColors.from(lightContext, accent))
```

- [ ] **Step 7: Build and run the whole test suite**

Run: `cd android && export JAVA_HOME=$(echo ~/.local/opt/jdk-21*) && ./gradlew :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowNativeApi.kt \
        android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedAmbientFlowTheme.kt \
        android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/island/IslandExpandedMediaAmbientFlowHooker.kt \
        android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/color/MediaContentTintTest.kt
git commit -m "feat: tint island light-theme card colors with cover accent"
```

---

### Task 4: Build signed test APK for device verification

**Files:**
- Output: `/home/syoxide/HyperPull-0.8.2-content-tint-test.apk`

- [ ] **Step 1: Build and sign**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:testDebugUnitTest :app:assembleRelease --console=plain --no-daemon
un=$(sed -n 's/^storePassword=//p' /home/syoxide/.local/keystores/hyperpull-keystore.properties)
kp=$(sed -n 's/^keyPassword=//p' /home/syoxide/.local/keystores/hyperpull-keystore.properties)
export PATH="$JAVA_HOME/bin:/home/syoxide/.local/opt/android-sdk/build-tools/37.0.0:$PATH"
zipalign -f -p 4 app/build/outputs/apk/release/app-release-unsigned.apk /tmp/opencode/hp-aligned.apk
apksigner sign --ks /home/syoxide/.local/keystores/hyperpull-release.jks \
  --ks-pass "pass:$un" --ks-key-alias hyperpull --key-pass "pass:$kp" \
  --out /home/syoxide/HyperPull-0.8.2-content-tint-test.apk /tmp/opencode/hp-aligned.apk
apksigner verify /home/syoxide/HyperPull-0.8.2-content-tint-test.apk
sha256sum /home/syoxide/HyperPull-0.8.2-content-tint-test.apk
```

Expected: `BUILD SUCCESSFUL`, signature verified, SHA-256 printed.

- [ ] **Step 2: Hand off to the user for device verification**

Ask the user to check, for island expanded **and** notification center:

1. Gaya *cover blur* (2), *radial* (3), *soft cover* (5): teks/tombol/seekbar ikut warna cover, tetap terbaca.
2. Gaya *cover art* (1) dan *linear* (4): tetap tampil seperti sebelumnya (aksen penuh) dan tidak rusak.
3. Tema kartu *always light* di island: teks tetap kontras dan ikut warna cover.
4. Ganti track ke cover berbeda: tint ikut berganti (cache aksen tidak basi).

Do not bump the version or create a release until the user confirms. After confirmation, follow the normal release flow (0.8.3, CHANGELOG, tag, GitHub release).
