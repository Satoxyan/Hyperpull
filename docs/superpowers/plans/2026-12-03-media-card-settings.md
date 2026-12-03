# HyperPull Media Notification Card + Settings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add an LSPosed-accessible, MIUI-style settings screen and port the full notification-center media card feature set from HyperLyrics-Enhanced to HyperPull.

**Architecture:** Port the already-verified HyperOS 4 media-card hooks and renderers from HyperLyrics-Enhanced into a new `mediacard` package, adapt their preferences/logging/gate dependencies to HyperPull, and add a Compose + Miuix settings activity backed by local `SharedPreferences` synced to SystemUI through libxposed remote preferences.

**Tech Stack:** Kotlin, AGP 9.5.1, Gradle 9.9.0, compileSdk 37, minSdk 33, JVM 21, libxposed API/service 102.0.0, Jetpack Compose (BOM 2026.04.01), Miuix 0.9.4, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-03-media-card-settings-design.md`

## Global Constraints

- Repository root: `/home/syoxide/git/Hyperpull`; Android module: `android/app`.
- License is GPL-3.0. Preserve the original copyright headers on ported files and add attribution to `juren233/HyperLyrics-Enhanced`.
- Reference source is `https://github.com/juren233/HyperLyrics-Enhanced` at commit `5c6d3ea3eb8a5a2c879a768d980f5a7aa36d77ab`.
- Do not port AOD, lyric, island-expanded, online-provider, or Apple Music code.
- Do not change the existing mini-window, freeform, or island-unlock behavior.
- Preference group name: `hyperpull_preferences`.
- UI strings are English and live in `android/app/src/main/res/values/strings.xml`.
- Build toolchain: AGP 9.5.1 (built-in Kotlin), Gradle 9.9.0, Kotlin 2.3.21 via the Compose compiler plugin, `compileSdk 37`, `minSdk 33`, JVM 21.
- Dependencies: Compose BOM `2026.04.01`, Miuix `0.9.4`, `io.github.libxposed:service:102.0.0` as `implementation`, `io.github.libxposed:api:102.0.0` stays `compileOnly`.
- No launcher icon: the settings activity uses `MAIN` + `de.robv.android.xposed.category.MODULE_SETTINGS` + `android.intent.category.INFO`, never `LAUNCHER`.
- Every device-dependent step must be left for the user; no device is connected to this machine.
- Release signing uses `~/.local/keystores/hyperpull-release.jks` with `~/.local/keystores/hyperpull-keystore.properties`.

## Review Focus

- **Settings change while SystemUI is alive:** every media-card preference key must map to a refresh call and the card must re-render without a SystemUI restart. Pinned by `MediaCardRefreshTargetsTest` in Task 9 and the device checklist in Task 10.
- **Default settings must be inert:** a fresh install must leave the stock card untouched (follow-system theme, default cover, default background, ambient flow disabled). Pinned by `MediaCardValuesTest` defaults in Task 3.
- **Out-of-range stored values:** a corrupted or migrated preference must be clamped, never crash the card. Pinned by `MediaCardValuesTest` clamp tests in Task 3.
- **Missing SystemUI classes/methods:** on an unexpected HyperOS build the hooks must no-op and log, never crash SystemUI. Covered by the `runCatching` structure in Tasks 7–8 and the logcat check in Task 10.
- **LSPosed service unavailable:** settings must still persist locally and synchronize on the next bind. Covered by `RemotePrefsSync.push` returning without a service in Task 3 and the bind-time `syncAll` in Task 2.

---

### Task 1: GPL license, attribution, branch

**Files:**
- Create: `LICENSE`
- Modify: `README.md`
- Modify: `CHANGELOG.md`
- Commit: `docs/superpowers/specs/2026-12-03-media-card-settings-design.md`

**Interfaces:**
- Consumes: nothing.
- Produces: repository licensed GPL-3.0, ready to receive GPL ported code.

- [ ] **Step 1: Create the feature branch**

```bash
cd /home/syoxide/git/Hyperpull
git checkout -b feature/media-card-settings
```

- [ ] **Step 2: Add the GPL-3.0 license text**

```bash
curl -fsSL https://www.gnu.org/licenses/gpl-3.0.txt -o LICENSE
```

- [ ] **Step 3: Add attribution to README**

Add a short section (or extend the existing credits section) with this exact wording:

```markdown
## License

HyperPull is licensed under the GNU General Public License v3.0 (GPL-3.0).

The media-notification-card hooks and renderers are ported from
[juren233/HyperLyrics-Enhanced](https://github.com/juren233/HyperLyrics-Enhanced)
(commit `5c6d3ea`), Copyright 2026 juren233, also GPL-3.0.
```

- [ ] **Step 4: Add an Unreleased changelog entry**

```markdown
## Unreleased

- Add an LSPosed settings screen and notification-center media card customization.
- License HyperPull under GPL-3.0 and credit HyperLyrics-Enhanced.
```

- [ ] **Step 5: Verify and commit**

Run: `head -2 LICENSE && grep -q "GPL-3.0" README.md && echo OK`
Expected: `GNU GENERAL PUBLIC LICENSE` printed and `OK`.

```bash
git add LICENSE README.md CHANGELOG.md \
  docs/superpowers/specs/2026-12-03-media-card-settings-design.md \
  docs/superpowers/plans/2026-12-03-media-card-settings.md
git commit -m "chore: license GPL-3.0 and credit HyperLyrics-Enhanced"
```

---

### Task 2: Compose + Miuix build foundation and LSPosed entry

**Files:**
- Modify: `android/build.gradle.kts`
- Modify: `android/app/build.gradle.kts`
- Modify: `android/app/src/main/AndroidManifest.xml`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullApp.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/SettingsActivity.kt`
- Create: `android/app/src/main/res/values/themes.xml`
- Modify: `android/app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: nothing.
- Produces: `HyperPullApp` application class; exported `SettingsActivity` reachable from LSPosed; Compose enabled.

- [ ] **Step 1: Add the Compose compiler plugin**

In `android/build.gradle.kts`, add the plugin declaration:

```kotlin
plugins {
    id("com.android.application") version "9.5.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}
```

In `android/app/build.gradle.kts`, apply it:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
```

- [ ] **Step 2: Enable Compose and add dependencies**

Inside `android { ... }` add:

```kotlin
buildFeatures {
    compose = true
}
```

Replace the dependencies block with:

```kotlin
dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")

    implementation(platform("androidx.compose:compose-bom:2026.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-ktx:1.17.0")

    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-icons-android:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-nav-android:0.9.4")

    testImplementation("junit:junit:4.13.2")
}
```

If a version does not resolve, use the exact version from the reference `gradle/libs.versions.toml` (`androidx.activity` and `core-ktx` entries) rather than guessing.

- [ ] **Step 3: Create the application class**

`HyperPullApp.kt`:

```kotlin
package io.github.satoxyan.hyperpull

import android.app.Application

class HyperPullApp : Application()
```

Task 3 adds the `RemotePrefsSync.attach(this)` call to `onCreate`.

- [ ] **Step 4: Create the placeholder settings activity**

`SettingsActivity.kt`:

```kotlin
package io.github.satoxyan.hyperpull

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MiuixTheme(controller = ThemeController(colorSchemeMode = ColorSchemeMode.System)) {
                Text("HyperPull")
            }
        }
    }
}
```

- [ ] **Step 5: Add the manifest entry and theme**

`android/app/src/main/AndroidManifest.xml`:

```xml
<application
    android:name=".HyperPullApp"
    android:label="@string/app_name"
    android:description="@string/module_description"
    android:allowBackup="false"
    android:theme="@style/Theme.HyperPull">

    <activity
        android:name=".SettingsActivity"
        android:exported="true"
        android:label="@string/app_name">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="de.robv.android.xposed.category.MODULE_SETTINGS" />
            <category android:name="android.intent.category.INFO" />
        </intent-filter>
    </activity>
</application>
```

`res/values/themes.xml`:

```xml
<resources>
    <style name="Theme.HyperPull" parent="android:Theme.DeviceDefault.DayNight">
        <item name="android:windowActionBar">false</item>
        <item name="android:windowNoTitle">true</item>
    </style>
</resources>
```

- [ ] **Step 6: Add the settings strings**

Add to `strings.xml`:

```xml
<string name="settings_title">Media Notification Card</string>
<string name="settings_summary">Changes apply immediately. Restart System UI after updating the module.</string>
```

- [ ] **Step 7: Build and verify the entry point**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:assembleDebug --no-daemon --console=plain
find app/build/intermediates -name AndroidManifest.xml -path '*debug*' -exec grep -l "MODULE_SETTINGS" {} \;
```

Expected: build succeeds and one merged manifest contains `MODULE_SETTINGS`.

- [ ] **Step 8: Commit**

```bash
git add android/build.gradle.kts android/app/build.gradle.kts android/app/src/main/AndroidManifest.xml \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullApp.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/SettingsActivity.kt \
  android/app/src/main/res/values/themes.xml android/app/src/main/res/values/strings.xml
git commit -m "build: add Compose/Miuix settings entry point"
```

---

### Task 3: Media card constants, value clamping, preferences, remote sync

**Files:**
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardConstants.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValues.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardPrefs.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings/RemotePrefsSync.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullApp.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValuesTest.kt`

**Interfaces:**
- Consumes: `MediaCardConstants.PREF_NAME`.
- Produces:
  - `MediaCardConstants` with all `KEY_*`, `DEFAULT_*`, and value constants named exactly as in the reference `RootConstants`.
  - `MediaCardValues` with option lists and clamp functions.
  - `MediaCardPrefs.getInt(context,key,default)`, `getBoolean(...)`, `putInt(...)`, `putBoolean(...)`.
  - `RemotePrefsSync.attach(context)`, `push(key,value)`, `syncAll(context)`.

- [ ] **Step 1: Write the failing value test**

`MediaCardValuesTest.kt`:

```kotlin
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

    @Test fun defaultsLeaveTheStockCardUntouched() {
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_CARD_THEME)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_COVER_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE)
        assertEquals(0, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE)
        assertEquals(false, MediaCardConstants.DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH)
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:testDebugUnitTest --tests '*MediaCardValuesTest' --no-daemon --console=plain
```

Expected: FAIL because `MediaCardValues` does not exist.

- [ ] **Step 3: Implement the constants**

`MediaCardConstants.kt` must contain the exact names used by the ported code:

```kotlin
object MediaCardConstants {
    const val PREF_NAME = "hyperpull_preferences"

    const val KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME = "hyperpull_media_card_theme"
    const val KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE = "hyperpull_media_cover_style"
    const val KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE = "hyperpull_media_hide_cover_source"
    const val KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH = "hyperpull_media_hide_device_switch"
    const val KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE = "hyperpull_media_background_style"
    const val KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR = "hyperpull_media_background_blur"
    const val KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION = "hyperpull_media_background_color_animation"
    const val KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT = "hyperpull_media_background_auto_invert"
    const val KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE = "hyperpull_media_soft_cover_tone"
    const val KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE = "hyperpull_media_ambient_flow_mode"
    const val KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT =
        "hyperpull_media_ambient_flow_pause_restore_default"

    const val MEDIA_CARD_THEME_FOLLOW_SYSTEM = 0
    const val MEDIA_CARD_THEME_ALWAYS_LIGHT = 1
    const val MEDIA_CARD_THEME_ALWAYS_DARK = 2

    const val NOTIFICATION_MEDIA_COVER_STYLE_DEFAULT = 0
    const val NOTIFICATION_MEDIA_COVER_STYLE_CIRCLE = 1
    const val NOTIFICATION_MEDIA_COVER_STYLE_ROTATING_CIRCLE = 2
    const val NOTIFICATION_MEDIA_COVER_STYLE_HIDDEN = 3

    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_DEFAULT = 0
    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_COVER_ART = 1
    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_BLURRED_COVER = 2
    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_RADIAL_GRADIENT = 3
    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_LINEAR_GRADIENT = 4
    const val NOTIFICATION_MEDIA_BACKGROUND_STYLE_SOFT_COVER = 5

    const val MEDIA_SOFT_COVER_TONE_LIGHT = 0
    const val MEDIA_SOFT_COVER_TONE_DARK = 1

    const val NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DISABLED = 0
    const val NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DYNAMIC = 1
    const val NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_COVER_COLOR = 2
    const val NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_CUSTOM_FULL = 3

    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_CARD_THEME = MEDIA_CARD_THEME_FOLLOW_SYSTEM
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_COVER_STYLE = NOTIFICATION_MEDIA_COVER_STYLE_DEFAULT
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE = false
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH = false
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE = NOTIFICATION_MEDIA_BACKGROUND_STYLE_DEFAULT
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR = 10
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION = false
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT = false
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE = MEDIA_SOFT_COVER_TONE_DARK
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE = NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE_DISABLED
    const val DEFAULT_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT = true
}
```

- [ ] **Step 4: Implement the values object**

`MediaCardValues.kt`:

```kotlin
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

    fun clampTheme(value: Int) = value.coerceIn(0, 2)
    fun clampCoverStyle(value: Int) = value.coerceIn(0, 3)
    fun clampBackgroundStyle(value: Int) = value.coerceIn(0, 5)
    fun clampBlur(value: Int) = value.coerceIn(1, 20)
    fun clampSoftCoverTone(value: Int) = value.coerceIn(0, 1)
    fun clampAmbientFlowMode(value: Int) = value.coerceIn(0, 3)
}
```

- [ ] **Step 5: Implement local preferences and remote sync**

`MediaCardPrefs.kt`:

```kotlin
package io.github.satoxyan.hyperpull.settings

import android.content.Context
import android.content.SharedPreferences

object MediaCardPrefs {
    fun local(context: Context): SharedPreferences =
        context.getSharedPreferences(MediaCardConstants.PREF_NAME, Context.MODE_PRIVATE)

    fun getInt(context: Context, key: String, default: Int): Int =
        local(context).getInt(key, default)

    fun getBoolean(context: Context, key: String, default: Boolean): Boolean =
        local(context).getBoolean(key, default)

    fun putInt(context: Context, key: String, value: Int) {
        local(context).edit().putInt(key, value).apply()
        RemotePrefsSync.push(key, value)
    }

    fun putBoolean(context: Context, key: String, value: Boolean) {
        local(context).edit().putBoolean(key, value).apply()
        RemotePrefsSync.push(key, value)
    }
}
```

`RemotePrefsSync.kt`:

```kotlin
package io.github.satoxyan.hyperpull.settings

import android.content.Context
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

object RemotePrefsSync {
    @Volatile
    private var service: XposedService? = null

    fun attach(context: Context) {
        XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                this@RemotePrefsSync.service = service
                syncAll(context)
            }

            override fun onServiceDied(service: XposedService) {
                this@RemotePrefsSync.service = null
            }
        })
    }

    fun push(key: String, value: Any?) {
        val remote = service?.getRemotePreferences(MediaCardConstants.PREF_NAME) ?: return
        val editor = remote.edit()
        when (value) {
            null -> editor.remove(key)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is String -> editor.putString(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
        }
        editor.apply()
    }

    fun syncAll(context: Context) {
        MediaCardPrefs.local(context).all.forEach { (key, value) -> push(key, value) }
    }
}
```

- [ ] **Step 6: Attach the sync listener in the application class**

```kotlin
package io.github.satoxyan.hyperpull

import android.app.Application
import io.github.satoxyan.hyperpull.settings.RemotePrefsSync

class HyperPullApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RemotePrefsSync.attach(this)
    }
}
```

- [ ] **Step 7: Run the test to verify it passes**

```bash
./gradlew :app:testDebugUnitTest --tests '*MediaCardValuesTest' --no-daemon --console=plain
```

Expected: PASS (3 tests).

- [ ] **Step 8: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/settings \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullApp.kt \
  android/app/src/test/kotlin/io/github/satoxyan/hyperpull/settings/MediaCardValuesTest.kt
git commit -m "feat: add media card preferences and remote sync"
```

---

### Task 4: Settings screen

**Files:**
- Replace: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/SettingsActivity.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/ui/MediaCardSettingsScreen.kt`
- Modify: `android/app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `MediaCardConstants`, `MediaCardValues`, `MediaCardPrefs`.
- Produces: `MediaCardSettingsScreen()` composable; every control writes through `MediaCardPrefs` so remote sync and live refresh run.

- [ ] **Step 1: Add all UI strings**

Use these labels (English):

```xml
<string name="settings_cover">Cover</string>
<string name="settings_cover_style">Cover style</string>
<string name="settings_cover_default">Default</string>
<string name="settings_cover_circle">Circle</string>
<string name="settings_cover_rotating_circle">Rotating circle</string>
<string name="settings_cover_hidden">Hidden</string>
<string name="settings_hide_cover_source">Hide cover source</string>
<string name="settings_hide_device_switch">Hide device switch</string>
<string name="settings_background">Background</string>
<string name="settings_background_style">Background style</string>
<string name="settings_background_default">Default</string>
<string name="settings_background_cover_art">Cover art</string>
<string name="settings_background_blurred_cover">Blurred cover</string>
<string name="settings_background_radial_gradient">Radial gradient</string>
<string name="settings_background_linear_gradient">Linear gradient</string>
<string name="settings_background_soft_cover">Soft cover</string>
<string name="settings_card_theme">Card background color</string>
<string name="settings_theme_follow_system">Follow system</string>
<string name="settings_theme_light">Always light</string>
<string name="settings_theme_dark">Always dark</string>
<string name="settings_background_color_animation">Animate background colors</string>
<string name="settings_background_blur">Blur strength</string>
<string name="settings_background_auto_invert">Auto-invert cover colors</string>
<string name="settings_soft_cover_tone">Soft cover tone</string>
<string name="settings_tone_light">Light</string>
<string name="settings_tone_dark">Dark</string>
<string name="settings_ambient_flow_mode">Ambient flow</string>
<string name="settings_ambient_flow_dynamic">Dynamic</string>
<string name="settings_ambient_flow_cover_color">Cover color</string>
<string name="settings_ambient_flow_custom_full">Custom full</string>
<string name="settings_ambient_flow_disabled">Disabled</string>
<string name="settings_ambient_flow_pause_restore">Pause restores default background</string>
<string name="settings_ambient_flow_pause_restore_summary">Stop the flow while playback is paused</string>
```

- [ ] **Step 2: Implement the screen**

Create `MediaCardSettingsScreen.kt` following the reference layout
`ui/page/hooksettings/media/notification/NotificationCenterMediaCardSection.kt`, with these rules:

- `Scaffold(topBar = { TopAppBar(title = stringResource(R.string.settings_title), subtitle = stringResource(R.string.settings_summary)) })`.
- `LazyColumn` with two `SmallTitle` + `Card` groups.
- Read each value with `MediaCardPrefs.getInt/getBoolean` and clamp with `MediaCardValues`.
- On change: update local Compose state and call `MediaCardPrefs.putInt/putBoolean`.
- Use `OverlayDropdownPreference` for theme, cover style, background style, soft tone, ambient flow mode.
- Use `SwitchPreference` for hide cover source, hide device switch, color animation, auto-invert, pause restore.
- Show card theme + ambient flow only when `backgroundStyle == DEFAULT`.
- Show blur slider only for `BLURRED_COVER`; range `1f..20f`, `steps = 18`, write on `onValueChangeFinished`.
- Show auto-invert only for `LINEAR_GRADIENT`.
- Show soft tone only for `SOFT_COVER`.
- Show pause restore only for `DYNAMIC` or `COVER_COLOR`.
- Use plain `if` for conditional blocks (no `AnimatedVisibility` needed).

- [ ] **Step 3: Replace the placeholder activity body**

```kotlin
setContent {
    MiuixTheme(controller = ThemeController(colorSchemeMode = ColorSchemeMode.System)) {
        MediaCardSettingsScreen()
    }
}
```

- [ ] **Step 4: Build and verify**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:assembleDebug --no-daemon --console=plain
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/SettingsActivity.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/ui/MediaCardSettingsScreen.kt \
  android/app/src/main/res/values/strings.xml
git commit -m "feat: add MIUI-style media card settings screen"
```

---

### Task 5: Runtime stubs for the ported code

**Files:**
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/util/HookLogger.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/util/MediaCardDiagnosticLogger.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRuntime.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/SystemUiEnhancementGate.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/SystemUiHookLifetime.kt`

**Interfaces:**
- Consumes: `BuildConfig.DEBUG`.
- Produces:
  - `HookLogger.module: XposedModule?`, `d/i/w/e(tag, msg, throwable = null)`.
  - `MediaCardDiagnosticLogger.log/logLazy/view/identity/sanitize`.
  - `MediaCardRuntime.prefs: SharedPreferences?` and `prefListener`.
  - `SystemUiEnhancementGate.isEnabled(): Boolean` (always true).
  - `SystemUiHookLifetime.retired: Boolean` (default false).

- [ ] **Step 1: Implement `HookLogger`**

```kotlin
package io.github.satoxyan.hyperpull.util

import android.util.Log
import io.github.libxposed.api.XposedModule

object HookLogger {
    private const val TAG = "HyperPull"

    @Volatile
    var module: XposedModule? = null

    fun d(tag: String, message: String) = write(Log.DEBUG, tag, message, null)
    fun i(tag: String, message: String) = write(Log.INFO, tag, message, null)
    fun w(tag: String, message: String, throwable: Throwable? = null) =
        write(Log.WARN, tag, message, throwable)
    fun e(tag: String, message: String, throwable: Throwable? = null) =
        write(Log.ERROR, tag, message, throwable)

    private fun write(priority: Int, tag: String, message: String, throwable: Throwable?) {
        val line = "$tag: $message"
        runCatching { Log.println(priority, TAG, line) }
        runCatching { module?.log(priority, null, line, throwable) }
    }
}
```

- [ ] **Step 2: Implement the diagnostic logger**

```kotlin
package io.github.satoxyan.hyperpull.util

import android.view.View
import io.github.satoxyan.hyperpull.BuildConfig
import java.util.concurrent.atomic.AtomicLong

object MediaCardDiagnosticLogger {
    private const val TAG = "MediaCardDiag"
    private const val PREFIX = "[MEDIA_CARD_DIAG]"
    private const val MAX_TEXT_CHARS = 80
    private val sequence = AtomicLong(0)

    inline fun logLazy(
        stage: String,
        event: String,
        reason: String? = null,
        positionSample: Boolean = false,
        details: () -> String,
    ) {
        if (!BuildConfig.DEBUG) return
        log(stage, event, reason, details(), positionSample)
    }

    fun log(
        stage: String,
        event: String,
        reason: String? = null,
        details: String = "",
        positionSample: Boolean = false,
    ) {
        if (!BuildConfig.DEBUG) return
        val message = buildString {
            append(PREFIX)
            append(" seq=").append(sequence.incrementAndGet())
            append(" stage=").append(sanitize(stage))
            append(" event=").append(sanitize(event))
            reason?.takeIf(String::isNotBlank)?.let { append(" reason=").append(sanitize(it)) }
            if (details.isNotBlank()) append(" ").append(details.trim())
        }
        runCatching { HookLogger.i(TAG, message) }
    }

    fun view(view: View?): String {
        if (view == null) return "null"
        return "${view.javaClass.simpleName}@${System.identityHashCode(view)}" +
            "{visibility=${view.visibility},shown=${view.isShown},attached=${view.isAttachedToWindow}," +
            "alpha=${view.alpha},size=${view.width}x${view.height}}"
    }

    fun identity(value: Any?): String = value?.let {
        "${it.javaClass.simpleName}@${System.identityHashCode(it)}"
    } ?: "null"

    fun sanitize(value: Any?): String = value?.toString()
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        ?.take(MAX_TEXT_CHARS)
        ?.replace(',', ';')
        .orEmpty()
}
```

- [ ] **Step 3: Implement the runtime holder and gate**

```kotlin
package io.github.satoxyan.hyperpull.mediacard

import android.content.SharedPreferences

object MediaCardRuntime {
    @Volatile var prefs: SharedPreferences? = null
    @Volatile var prefListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
}
```

```kotlin
package io.github.satoxyan.hyperpull.mediacard

internal object SystemUiEnhancementGate {
    fun isEnabled(): Boolean = true
}
```

```kotlin
package io.github.satoxyan.hyperpull.mediacard

internal object SystemUiHookLifetime {
    @Volatile var retired = false
}
```

- [ ] **Step 4: Build**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:compileDebugKotlin --no-daemon --console=plain
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/util \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRuntime.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/SystemUiEnhancementGate.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/SystemUiHookLifetime.kt
git commit -m "feat: add media card runtime scaffolding"
```

---

### Task 6: Port rendering primitives

**Files (create, ported):**
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/color/ColorExtractor.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaAmbientFlowPalette.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaArtworkSampler.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCoverRotationController.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/background/MediaArtworkCrossfade.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/background/AppleLyricsFlowRenderer.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/background/MediaSoftFlow.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/background/MediaArtworkCrossfadeTest.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/background/AppleLyricsFlowBlurTest.kt`

**Interfaces:**
- Consumes: `HookLogger`, `BuildConfig`, `ColorExtractor`.
- Produces: `MediaFlowBackgroundView`, `MediaFlowArtwork`, `MediaFlowTone`, `MediaFlowOverlayLayout`, `MediaSoftPaletteExtractor`, `MediaSoftArtworkFactory`, `MediaArtworkCrossfade`, `AppleLyricsFlowRenderer`, `MediaAmbientFlowPaletteExtractor`, `MediaArtworkSampler`, `MediaCoverRotationController`.

- [ ] **Step 1: Fetch the pinned reference source**

```bash
REF=/tmp/opencode/hle-ref
rm -rf "$REF"
git clone --filter=blob:none --no-checkout https://github.com/juren233/HyperLyrics-Enhanced "$REF"
git -C "$REF" checkout 5c6d3ea3eb8a5a2c879a768d980f5a7aa36d77ab
```

- [ ] **Step 2: Copy the seven source files**

Use these source paths relative to `$REF/app/src/main/java/com/juren233/hyperlyricsenhanced/`:

```text
common/color/ColorExtractor.kt                         -> mediacard/color/ColorExtractor.kt
root/mediacard/MediaAmbientFlowPalette.kt              -> mediacard/MediaAmbientFlowPalette.kt
root/mediacard/MediaArtworkSampler.kt                  -> mediacard/MediaArtworkSampler.kt
root/mediacard/MediaCoverRotationController.kt         -> mediacard/MediaCoverRotationController.kt
root/mediacard/background/MediaArtworkCrossfade.kt     -> mediacard/background/MediaArtworkCrossfade.kt
root/mediacard/background/AppleLyricsFlowRenderer.kt   -> mediacard/background/AppleLyricsFlowRenderer.kt
root/mediacard/background/MediaSoftFlow.kt             -> mediacard/background/MediaSoftFlow.kt
```

Preserve the original copyright headers. Add `Modified for HyperPull (GPL-3.0).` under each header.

- [ ] **Step 3: Apply the mechanical package/import transform**

Run this script from `/home/syoxide/git/Hyperpull/android/app/src/main/java/io/github/satoxyan/hyperpull`:

```python
import pathlib

repl = [
    ("com.juren233.hyperlyricsenhanced.root.mediacard.notification.background",
     "io.github.satoxyan.hyperpull.mediacard.notification.background"),
    ("com.juren233.hyperlyricsenhanced.root.mediacard.notification",
     "io.github.satoxyan.hyperpull.mediacard.notification"),
    ("com.juren233.hyperlyricsenhanced.root.mediacard.background",
     "io.github.satoxyan.hyperpull.mediacard.background"),
    ("com.juren233.hyperlyricsenhanced.root.mediacard",
     "io.github.satoxyan.hyperpull.mediacard"),
    ("com.juren233.hyperlyricsenhanced.common.color",
     "io.github.satoxyan.hyperpull.mediacard.color"),
    ("com.juren233.hyperlyricsenhanced.common.RootConstants",
     "io.github.satoxyan.hyperpull.settings.MediaCardConstants"),
    ("com.juren233.hyperlyricsenhanced.root.HookEntry",
     "io.github.satoxyan.hyperpull.mediacard.MediaCardRuntime"),
    ("com.juren233.hyperlyricsenhanced.root.SystemUiEnhancementGate",
     "io.github.satoxyan.hyperpull.mediacard.SystemUiEnhancementGate"),
    ("com.juren233.hyperlyricsenhanced.root.reload.SystemUiHookLifetime",
     "io.github.satoxyan.hyperpull.mediacard.SystemUiHookLifetime"),
    ("com.juren233.hyperlyricsenhanced.root.utils.HookLogger",
     "io.github.satoxyan.hyperpull.util.HookLogger"),
    ("com.juren233.hyperlyricsenhanced.root.utils.MediaCardDiagnosticLogger",
     "io.github.satoxyan.hyperpull.util.MediaCardDiagnosticLogger"),
    ("com.juren233.hyperlyricsenhanced.BuildConfig",
     "io.github.satoxyan.hyperpull.BuildConfig"),
]

for path in pathlib.Path("mediacard").rglob("*.kt"):
    text = path.read_text()
    for old, new in repl:
        text = text.replace(old, new)
    text = text.replace("RootConstants.", "MediaCardConstants.")
    text = text.replace("(module as? HookEntry)?.prefs", "MediaCardRuntime.prefs")
    path.write_text(text)
```

- [ ] **Step 4: Port the two tests**

Copy `app/src/test/java/com/juren233/hyperlyricsenhanced/root/mediacard/background/MediaArtworkCrossfadeTest.kt` and `AppleLyricsFlowBlurTest.kt` to the target test package and change the package declaration to `io.github.satoxyan.hyperpull.mediacard.background`.

- [ ] **Step 5: Verify no reference imports remain**

```bash
grep -rn "com.juren233\|LyriconDataBridge\|HookEntry" \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard
```

Expected: no output.

- [ ] **Step 6: Run the tests**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:testDebugUnitTest --tests '*MediaArtworkCrossfadeTest' --tests '*AppleLyricsFlowBlurTest' --no-daemon --console=plain
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard \
  android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard
git commit -m "feat: port media card rendering primitives"
```

---

### Task 7: Port background controller and renderer

**Files (create, ported):**
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/MediaBackgroundRendererPool.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundRenderer.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background/NotificationMediaBackgroundController.kt`

**Interfaces:**
- Consumes: rendering primitives from Task 6, `MediaCardConstants`, `MediaCardRuntime.prefs`.
- Produces:
  - `NotificationMediaBackgroundController.initialize(xposedModule: XposedModule)`.
  - `NotificationMediaBackgroundController.refresh(controllers: Collection<Any>, refreshNative: (Any) -> Unit)`.
  - `NotificationMediaBackgroundController.releaseAll()`.
  - `NotificationMediaBackgroundRenderer` and `MediaBackgroundRendererPool` used by the ambient-flow hooker.

- [ ] **Step 1: Copy the three files**

From `$REF/app/src/main/java/com/juren233/hyperlyricsenhanced/root/mediacard/notification/background/` to the target `mediacard/notification/background/` directory.

- [ ] **Step 2: Apply the same mechanical transform**

Run the script from Task 6 Step 3 again (it is idempotent), then verify the `prefs` getter reads `MediaCardRuntime.prefs`.

- [ ] **Step 3: Build**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:compileDebugKotlin --no-daemon --console=plain
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/background
git commit -m "feat: port media card background controller"
```

---

### Task 8: Port media card hookers

**Files (create, ported):**
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/NotificationMediaHookMethodProfile.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/NotificationMediaMaterialThemeHooker.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/NotificationMediaCoverStyleHooker.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/NotificationMediaAmbientFlowInternals.kt`
- `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification/NotificationMediaAmbientFlowHooker.kt`

**Interfaces:**
- Consumes: `MediaCardConstants`, `MediaCardRuntime.prefs`, background controller/renderer, `SystemUiEnhancementGate`, `SystemUiHookLifetime`, `HookLogger`, `MediaCardDiagnosticLogger`.
- Produces:
  - `NotificationMediaCoverStyleHooker.hook(xposedModule: XposedModule, classLoader: ClassLoader)`.
  - `NotificationMediaCoverStyleHooker.refresh()` and `releaseAll()`.
  - `NotificationMediaAmbientFlowHooker.hook(xposedModule: XposedModule, classLoader: ClassLoader)`.
  - `NotificationMediaAmbientFlowHooker.refreshCardTheme()`, `refreshBackgroundStyle()`, `refreshAmbientFlow()`, `releaseAll()`.

- [ ] **Step 1: Copy the five files**

From `$REF/app/src/main/java/com/juren233/hyperlyricsenhanced/root/mediacard/notification/` to the target `mediacard/notification/` directory.

- [ ] **Step 2: Apply the mechanical transform**

Run the Task 6 Step 3 script again.

- [ ] **Step 3: Remove the lyric playback fallback**

In `NotificationMediaAmbientFlowHooker.kt`, delete this block inside `snapshot.forEach` (the `if (view.isShown) { ... }` wrapper and its contents):

```kotlin
if (view.isShown) {
    // SystemUI 暂停时不重发 bindMediaData ...
    val bridgePlaying = LyriconDataBridge.currentPlaybackState
    if (bridgePlaying != null && bridgePlaying != state.isPlaying) {
        state.isPlaying = bridgePlaying
        if (shouldRemoveFlowForState(state)) {
            removeFlowGracefully(controller)
            return@forEach
        }
        syncPlayback(state)
    }
}
```

Keep the following `if (!flowShouldPlay(state) || !view.isShown) return@forEach` and the rest of the loop.

Remove the now-unused `import com.juren233.hyperlyricsenhanced.root.LyriconDataBridge` if the transform left it.

- [ ] **Step 4: Verify no lyric/reference imports remain**

```bash
grep -rn "com.juren233\|LyriconDataBridge\|HookEntry" \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard
```

Expected: no output.

- [ ] **Step 5: Build**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:compileDebugKotlin --no-daemon --console=plain
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/notification
git commit -m "feat: port notification media card hooks"
```

---

### Task 9: Wire hooks into the module and live refresh

**Files:**
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargets.kt`
- Create: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshPolicy.kt`
- Modify: `android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullModule.kt`
- Test: `android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargetsTest.kt`

**Interfaces:**
- Consumes: the hookers from Task 8, `MediaCardRuntime`, `MediaCardConstants`.
- Produces:
  - `MediaCardRefreshTargets.Target` enum and `forKey(key: String?): Set<Target>`.
  - `MediaCardRefreshPolicy.onPreferenceChanged(key: String?)`.
  - `HyperPullModule` installs media card hooks and registers the remote-prefs listener.

- [ ] **Step 1: Write the failing refresh-routing test**

`MediaCardRefreshTargetsTest.kt`:

```kotlin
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

    @Test fun ignoresUnrelatedKeys() {
        assertEquals(emptySet<MediaCardRefreshTargets.Target>(), MediaCardRefreshTargets.forKey("other"))
        assertEquals(emptySet<MediaCardRefreshTargets.Target>(), MediaCardRefreshTargets.forKey(null))
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:testDebugUnitTest --tests '*MediaCardRefreshTargetsTest' --no-daemon --console=plain
```

Expected: FAIL because `MediaCardRefreshTargets` does not exist.

- [ ] **Step 3: Implement the pure routing object**

`MediaCardRefreshTargets.kt`:

```kotlin
package io.github.satoxyan.hyperpull.mediacard

import io.github.satoxyan.hyperpull.settings.MediaCardConstants

object MediaCardRefreshTargets {
    enum class Target { CARD_THEME, BACKGROUND, AMBIENT_FLOW, COVER }

    fun forKey(key: String?): Set<Target> = when (key) {
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_CARD_THEME ->
            setOf(Target.CARD_THEME)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_MODE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_STYLE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_BLUR,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_COLOR_ANIMATION,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_BACKGROUND_AUTO_INVERT,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_SOFT_COVER_TONE ->
            setOf(Target.BACKGROUND)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_AMBIENT_FLOW_PAUSE_RESTORE_DEFAULT ->
            setOf(Target.AMBIENT_FLOW)

        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_COVER_STYLE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_COVER_SOURCE,
        MediaCardConstants.KEY_HOOK_NOTIFICATION_MEDIA_HIDE_DEVICE_SWITCH ->
            setOf(Target.COVER)

        else -> emptySet()
    }
}
```

- [ ] **Step 4: Implement the dispatcher**

`MediaCardRefreshPolicy.kt`:

```kotlin
package io.github.satoxyan.hyperpull.mediacard

import android.os.Handler
import android.os.Looper
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaAmbientFlowHooker
import io.github.satoxyan.hyperpull.mediacard.notification.NotificationMediaCoverStyleHooker

object MediaCardRefreshPolicy {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun onPreferenceChanged(key: String?) {
        val targets = MediaCardRefreshTargets.forKey(key)
        if (targets.isEmpty()) return
        mainHandler.post {
            if (MediaCardRefreshTargets.Target.CARD_THEME in targets) {
                NotificationMediaAmbientFlowHooker.refreshCardTheme()
            }
            if (MediaCardRefreshTargets.Target.BACKGROUND in targets) {
                NotificationMediaAmbientFlowHooker.refreshBackgroundStyle()
            }
            if (MediaCardRefreshTargets.Target.AMBIENT_FLOW in targets) {
                NotificationMediaAmbientFlowHooker.refreshAmbientFlow()
            }
            if (MediaCardRefreshTargets.Target.COVER in targets) {
                NotificationMediaCoverStyleHooker.refresh()
            }
        }
    }
}
```

- [ ] **Step 5: Wire the module**

Modify `HyperPullModule.kt`:

```kotlin
override fun onPackageLoaded(param: PackageLoadedParam) {
    if (param.packageName != "com.android.systemui") return
    HookLogger.module = this

    val prefs = getRemotePreferences(MediaCardConstants.PREF_NAME)
    MediaCardRuntime.prefs = prefs
    MediaCardRuntime.prefListener?.let { prefs.unregisterOnSharedPreferenceChangeListener(it) }
    MediaCardRuntime.prefListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            MediaCardRefreshPolicy.onPreferenceChanged(key)
        }.also { prefs.registerOnSharedPreferenceChangeListener(it) }

    MiniWindowWhitelistHook.install(this, param.defaultClassLoader)
    IslandWhitelistHook.install(this)
    NotificationMediaCoverStyleHooker.hook(this, param.defaultClassLoader)
    NotificationMediaAmbientFlowHooker.hook(this, param.defaultClassLoader)

    log(android.util.Log.INFO, "HyperPull", "loaded in ${param.packageName}")
}
```

Add the required imports. Keep `onSystemServerStarting` unchanged.

- [ ] **Step 6: Run the test and build**

```bash
./gradlew :app:testDebugUnitTest --tests '*MediaCardRefreshTargetsTest' --no-daemon --console=plain
./gradlew :app:assembleDebug --no-daemon --console=plain
```

Expected: tests PASS and BUILD SUCCESSFUL.

- [ ] **Step 7: Commit**

```bash
git add android/app/src/main/kotlin/io/github/satoxyan/hyperpull/HyperPullModule.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargets.kt \
  android/app/src/main/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshPolicy.kt \
  android/app/src/test/kotlin/io/github/satoxyan/hyperpull/mediacard/MediaCardRefreshTargetsTest.kt
git commit -m "feat: install media card hooks and live refresh"
```

---

### Task 10: Release build, signing, device verification

**Files:**
- No source changes unless the build or device test exposes a defect.
- Output: signed APK under `/home/syoxide/`.

**Interfaces:**
- Consumes: all previous tasks.
- Produces: a signed test APK and a verification checklist for the user.

- [ ] **Step 1: Run the full unit test suite and release build**

```bash
cd /home/syoxide/git/Hyperpull/android
export JAVA_HOME=$(echo ~/.local/opt/jdk-21*)
./gradlew :app:testDebugUnitTest :app:assembleRelease --no-daemon --console=plain
```

Expected: all tests PASS and `app/build/outputs/apk/release/` contains an unsigned release APK.

- [ ] **Step 2: Align and sign**

```bash
BT=/home/syoxide/.local/opt/android-sdk/build-tools/37.0.0
PROPS=/home/syoxide/.local/keystores/hyperpull-keystore.properties
UNSIGNED=$(ls app/build/outputs/apk/release/*.apk | head -1)
OUT=/home/syoxide/HyperPull-media-card-test.apk
STORE_PASS=$(sed -n 's/^storePassword=//p' "$PROPS")
KEY_PASS=$(sed -n 's/^keyPassword=//p' "$PROPS")
"$BT/zipalign" -f 4 "$UNSIGNED" "$OUT"
"$BT/apksigner" sign \
  --ks /home/syoxide/.local/keystores/hyperpull-release.jks \
  --ks-pass "pass:$STORE_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --ks-key-alias hyperpull \
  "$OUT"
"$BT/apksigner" verify --print-certs "$OUT"
sha256sum "$OUT"
```

Expected: `apksigner verify` succeeds and prints the existing HyperPull certificate.

- [ ] **Step 3: Hand the APK and checklist to the user**

Device checklist:

1. Install the APK and enable the module in LSPosed, scope System UI, then reboot.
2. Open HyperPull from LSPosed (there must be no launcher icon).
3. Change card theme, cover style, and background style; the notification-center media card updates without a SystemUI restart.
4. Enable each ambient-flow mode and pause/play; the flow starts, stops, or restores the default background as selected.
5. Reboot; settings persist.
6. Check `adb logcat -s HyperPull` for hook failures or crashes.

- [ ] **Step 4: Report results**

Do not bump `versionCode`/`versionName` or publish a release until the user confirms the device checklist. If a defect appears, return to the owning task, add a failing test where possible, fix, and rebuild.

---

## Self-Review Notes

- Spec coverage: license (Task 1), Compose/Miuix + LSPosed entry (Task 2), preferences/sync (Task 3), all notification-card controls (Task 4), runtime stubs (Task 5), rendering (Task 6), background controller (Task 7), hookers (Task 8), live refresh (Task 9), release/device verification (Task 10).
- Deliberately not ported: AOD lyric hookers, island expanded card, `MediaCardClick`, online/lyrics/provider code.
- Known fidelity gap: pause/play state uses native media data; add a playback hook only if the device checklist shows lag.
