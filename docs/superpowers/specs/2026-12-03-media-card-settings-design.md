# Desain: layar setelan + Media Notification Card

## Tujuan

HyperPull mendapat layar setelan bergaya MIUI yang bisa dibuka dari LSPosed
(tanpa ikon launcher), dan memport seluruh fitur **Media Notification Card**
dari [juren233/HyperLyrics-Enhanced](https://github.com/juren233/HyperLyrics-Enhanced)
ke HyperOS 4.

## Alasan

HyperPull sekarang hanya punya hook yang selalu aktif dan tidak punya UI.
Pengguna ingin bisa mengatur tampilan kartu media di notification center:
tema kartu, gaya cover, dan latar belakang/ambient flow. Kode HLE sudah
memetakan dan memverifikasi kelas-kelas SystemUI HyperOS 4, jadi menyalin
subsystem itu jauh lebih murah dan lebih aman daripada menebak ulang.

## Scope

### Termasuk

- Satu layar setelan Compose + Miuix, dibuka dari LSPosed.
- Seluruh opsi **notification-center media card**:
  - tema kartu: follow system / selalu terang / selalu gelap
  - gaya cover: default / lingkaran / lingkaran berputar / sembunyikan
  - sembunyikan sumber cover
  - sembunyikan tombol pilih perangkat
  - gaya background: default / cover art / cover blur / gradien radial /
    gradien linear / soft cover
  - animasi warna background
  - kekuatan blur (1–20, hanya untuk cover blur)
  - auto-invert (hanya untuk gradien linear)
  - tone soft cover: terang / gelap
  - mode ambient flow: dinamis / warna cover / custom penuh / nonaktif
  - "pause mengembalikan default" untuk mode dinamis & warna cover
- Penyimpanan preferensi lokal + sinkronisasi ke proses yang di-hook lewat
  remote preferences libxposed.
- Refresh langsung saat setelan diubah (tanpa reboot SystemUI).

### Tidak termasuk

- Media card super island / expanded island.
- AOD lyrics, lirik, terjemahan, provider online, Apple Music.
- Toggle untuk fitur HyperPull yang sudah ada (mini-window, freeform,
  island unlock) — tetap selalu aktif seperti sekarang.
- Ikon launcher.

## Non-goals

- Tidak menambah blacklist/whitelist per app untuk kartu media.
- Tidak mengubah notifikasi non-media.
- Tidak membuat renderer kartu sendiri; memakai jalur native SystemUI.

## Anti-goals

- SystemUI tidak boleh crash. Setiap hook dibungkus `runCatching`; kalau
  kelas/metode tidak ada, fitur diam dan menulis log.
- Setelan tidak boleh membuat kartu media hilang total; nilai selalu
  di-clamp ke rentang yang dikenal.

## Pendekatan

### A. Port subsystem HLE + UI Compose/Miuix (dipilih)

Salin ~15 file inti (~5.000 baris) dari `root/mediacard` HLE, adaptasi
package/import, ganti dependensi lirik dengan stub kecil. UI memakai
Compose + `top.yukonga.miuix.kmp` seperti HLE.

- Plus: parity penuh, hook sudah diverifikasi terhadap HyperOS 4, tampilan
  MIUI langsung dapat.
- Minus: APK membesar (Compose + Miuix), kode asing yang harus diadaptasi,
  lisensi GPL-3.0.

### B. Port hook + UI View biasa

Hook sama, UI ditulis manual dengan view Android + tema warna MIUI.

- Plus: APK kecil, dependensi minim.
- Minus: tampilan MIUI harus ditiru manual, lebih banyak kode UI sendiri,
  tetap port ~5.000 baris.

### C. Implementasi ulang fitur inti

Tulis hook sendiri untuk theme, cover, hide, dan background.

- Plus: kode kecil dan dipahami penuh.
- Minus: ambient flow dan soft cover adalah bagian tersulit; kemungkinan
  besar fitur harus dikurangi, sehingga tidak memenuhi "semua fitur".

**Keputusan:** A.

## Lisensi

HyperPull berubah menjadi **GPL-3.0**. Tambahkan `LICENSE`, pertahankan
header hak cipta file yang disalin, dan cantumkan atribusi
`juren233/HyperLyrics-Enhanced` di README serta CHANGELOG.

## Arsitektur

### Preferensi

- Grup remote: `hyperpull_preferences`.
- Proses app menulis `SharedPreferences` lokal, lalu menyinkronkan tiap
  key ke `XposedService.getRemotePreferences("hyperpull_preferences")`.
- Proses yang di-hook membaca `XposedModule.getRemotePreferences(...)`.
- Key memakai prefix `hyperpull_media_*`; nilai integer mengikuti konstanta
  HLE agar kode hasil port tidak perlu diubah.
- Saat service bind, app menyinkronkan seluruh preferensi (termasuk nilai
  default yang belum pernah ditulis).

### UI

- `SettingsActivity` (Compose + Miuix) dengan satu layar:
  - section "Kartu Media Notifikasi"
  - kartu cover, kartu background, kontrol kondisional seperti HLE.
- Entry point di manifest:
  ```xml
  <activity android:name=".SettingsActivity" android:exported="true">
      <intent-filter>
          <action android:name="android.intent.action.MAIN" />
          <category android:name="de.robv.android.xposed.category.MODULE_SETTINGS" />
          <category android:name="android.intent.category.INFO" />
      </intent-filter>
  </activity>
  ```
  Tanpa kategori `LAUNCHER`, sehingga tidak ada ikon di launcher.
- `HyperPullApp` (Application) mendaftarkan `XposedServiceHelper` listener
  dan menyinkronkan preferensi.

### Hook

- `HyperPullModule.onPackageLoaded` untuk `com.android.systemui` juga
  memasang:
  - `NotificationMediaMaterialThemeHooker`
  - `NotificationMediaCoverStyleHooker`
  - `NotificationMediaAmbientFlowHooker`
- Kelas yang diport:
  - `NotificationMediaHookMethodProfile`
  - `NotificationMediaMaterialThemeHooker`
  - `NotificationMediaCoverStyleHooker`
  - `NotificationMediaAmbientFlowHooker` + `Internals`
  - `background/NotificationMediaBackgroundController`
  - `background/NotificationMediaBackgroundRenderer`
  - `background/MediaBackgroundRendererPool`
  - `background/MediaSoftFlow` (berisi `MediaFlowBackgroundView`,
    `MediaFlowArtwork`, `MediaSoftPaletteExtractor`,
    `MediaSoftArtworkFactory`, `MediaFlowOverlayLayout`)
  - `background/MediaArtworkCrossfade`
  - `background/AppleLyricsFlowRenderer`
  - `MediaAmbientFlowPalette` (+ extractor)
  - `MediaArtworkSampler`
  - `MediaCoverRotationController`
  - `common/color/ColorExtractor`
- Stub/adaptor kecil:
  - `MediaCardPrefs` (pengganti `HookEntry.prefs` + `moduleContext`)
  - `HookLogger` → `XposedModule.log`
  - `SystemUiEnhancementGate` → selalu aktif
  - `SystemUiHookLifetime` → `retired = false`
  - `BuildConfig` → BuildConfig HyperPull
  - `MediaCardConstants` → subset `RootConstants` yang dipakai
- `LyriconDataBridge.currentPlaybackState` di ambient flow dibuang; status
  main dipakai dari data media native. Ini satu-satunya penurunan fidelity
  yang diketahui (lihat Risiko).

### Refresh langsung

- Tidak memakai broadcast. Proses SystemUI mendaftarkan
  `SharedPreferences.OnSharedPreferenceChangeListener` pada objek remote
  preferences, lalu memanggil `refresh()` sesuai key:
  - tema kartu → `refreshCardTheme()`
  - mode ambient flow / gaya background / blur / animasi / auto-invert /
    tone soft cover → `refreshBackgroundStyle()`
  - pause-restore → `refreshAmbientFlow()`
  - gaya cover / hide source / hide device switch → `refresh()`
- Ini jalur yang dipakai HLE dan menghindari race antara `apply()`
  asinkron dan broadcast.
- Tidak perlu receiver exported maupun izin tambahan.

## Struktur file baru

```
android/app/src/main/kotlin/io/github/satoxyan/hyperpull/
  HyperPullApp.kt
  SettingsActivity.kt
  settings/MediaCardPrefs.kt
  settings/RemotePrefsSync.kt
  settings/MediaCardConstants.kt
  mediacard/...            (hasil port)
  util/HookLogger.kt
android/app/src/main/res/
  values/strings.xml       (label + nama opsi)
  values/themes.xml        (tema activity)
android/app/src/main/AndroidManifest.xml
LICENSE
```

## Build

- AGP 9.5.1 (built-in Kotlin), Gradle 9.9.0, `compileSdk 37`, `minSdk 33`.
- Tambah plugin `org.jetbrains.kotlin.plugin.compose` versi yang selaras
  dengan Kotlin (2.3.21, sama seperti HLE).
- `android.buildFeatures.compose = true`.
- Dependensi:
  - `androidx.compose:compose-bom:2026.04.01`
  - `androidx.compose.ui:ui`, `ui-graphics`, `material3`
  - `androidx.activity:activity-compose`
  - `top.yukonga.miuix.kmp:miuix-ui-android:0.9.4`
  - `miuix-preference-android`, `miuix-icons-android`, `miuix-nav-android`
  - `io.github.libxposed:service:102.0.0` (implementation)
  - `io.github.libxposed:api:102.0.0` tetap `compileOnly`
- Perkiraan APK: 8–12 MB (dari 2,1 MB).

## Risiko

1. **Kelas SystemUI berbeda antar versi HyperOS.** Hook sudah memverifikasi
   beberapa build OS4 (0.0.6/0.0.8/0.0.34), tetapi perangkat pengguna bisa
   berbeda. Semua hook gagal secara diam + log.
2. **Pause tidak langsung menghentikan ambient flow.** HLE memakai bridge
   lirik untuk mengoreksi status main; kita membuangnya. Untuk v1, status
   main memakai data media native. Kalau uji perangkat menunjukkan lag,
   tambahkan hook ringan pada jalur play/pause media controller sebagai
   perbaikan terpisah.
3. **Compose + Miuix memperbesar APK dan menambah waktu build.** Diterima
   karena tampilan MIUI diminta.
4. **Remote preferences butuh service LSPosed aktif.** Kalau service belum
   bind, setelan lokal tetap tersimpan dan disinkronkan saat bind berikutnya.

## Keputusan yang diambil

- **Bahasa UI: Inggris**, konsisten dengan string/README HyperPull yang
  sudah ada. Semua label ditaruh di `strings.xml` agar terjemahan bisa
  ditambahkan nanti tanpa mengubah kode.
- **Tanpa broadcast**: live refresh lewat listener remote preferences.
- **Pause-restore memakai state native dulu**; hook play/pause hanya jika
  hasil uji perangkat membuktikan perlu.
- **Signing rilis memakai keystore yang sudah ada**:
  `~/.local/keystores/hyperpull-release.jks` dan
  `~/.local/keystores/hyperpull-keystore.properties`.

## Verifikasi

1. `./gradlew :app:testDebugUnitTest :app:assembleDebug` berhasil.
2. Unit test baru: mapping nilai setelan (index UI → nilai tersimpan) dan
   clamp rentang.
3. Di perangkat:
   - buka HyperPull dari LSPosed (tidak ada ikon launcher)
   - ubah tema kartu, cover, background, ambient flow → kartu media berubah
     tanpa reboot
   - restart SystemUI → setelan tetap terbaca
   - `adb logcat -s HyperPull` tidak menunjukkan crash hook
4. Build release + tanda tangan memakai keystore yang sudah ada.

## Keputusan yang diserahkan ke builder

- Nama persis kelas/package hasil port.
- Apakah `MediaCardClick` ikut diport (saat ini tidak dipakai fitur setelan).
- Detail tata letak Compose selama mengikuti pola HLE.
- Apakah test tambahan dari HLE ikut diport bila murah.
