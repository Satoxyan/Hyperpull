# Desain: warna teks & tombol media ter-tint warna konten

## Tujuan

Semua style background modul di **island expanded** dan **media notification**
memakai warna teks, tombol, icon, dan seekbar yang sedikit ter-tint dengan
warna aksen dari cover/konten media — bukan putih/abu netral yang berdiri
sendiri.

## Alasan

Saat ini sumber warna foreground tidak konsisten:

- style 1 (cover art) & 4 (linear gradient) memakai aksen penuh dari palette,
- style 2 (blurred cover) & 3 (radial) memakai neutral palette,
- style 5 (soft cover) memakai putih/hitam tetap,
- jalur tema terang island memakai `CardColors` putih tetap.

Hasilnya, di sebagian style tombol dan teks tidak terasa menyatu dengan cover.
Permintaan pengguna: seluruh style dibuat sedikit ter-tint warna konten.

## Scope

### Termasuk

- Foreground modul untuk style background island 1–5:
  judul, artis, durasi, tombol `action0..4`, icon seamless, seekbar.
- Foreground modul untuk style background notification 1–5 (field yang sama).
- Jalur tema terang island (`CardColors`) saat background style default.

### Tidak termasuk

- Style default/native (0): modul tidak mengatur foreground; SystemUI sudah
  memakai warna cover bawaannya.
- Perubahan layout, ukuran font, atau bentuk tombol.
- Warna background kartu (tetap seperti sekarang).

## Non-goals

- Tidak menambah setelan baru untuk kekuatan tint.
- Tidak mengubah alpha/opasitas teks yang sudah ada.

## Anti-goals

- Kontras teks harus tetap terjaga: aksen dipilih dari shade dengan luminansi
  yang sama dengan warna dasar.
- Tidak boleh menambah view overlay, filter, atau hook baru.

## Pendekatan

**A. Tint di sumber warna bersama (dipilih).**

`NotificationMediaBackgroundRenderer.colorConfig()` sudah menjadi satu-satunya
sumber `textPrimary`/`textSecondary` untuk island dan notification style 1–5.
Di situ warna teks per-style dihitung ulang:

1. Pakai warna teks style saat ini sebagai dasar (alpha dan aksen lama
   dipertahankan, supaya style 1 & 4 yang sudah beraksen penuh tidak berubah).
2. Pakai shade aksen langsung sebagai foreground, sama seperti style 4
   (linear gradient): `palette.accent1[8]` (shade 600, terang) untuk dasar
   terang, `palette.accent1[2]` (shade 50, gelap) untuk dasar gelap.
   `allShades` urut gelap→terang, jadi index 2 gelap dan index 8 terang.
3. Alpha warna asli otomatis ikut karena warna dasar mempertahankannya.

Tombol, icon, dan seekbar ikut karena semuanya sudah di-tint dari `textPrimary`
di `applyCustomForeground` (island) dan `applyForeground` (notification).

Untuk jalur tema terang island, `CardColors.from()` menerima aksen opsional dan
menerapkan campuran yang sama ke semua field warnanya. Aksen diambil dari
artwork lewat `MediaArtworkSampler` + `MediaAmbientFlowPaletteExtractor`
(hasil di-cache per binder + identitas drawable).

**B. Tint di tiap pemakai foreground (ditolak).** Logika terduplikasi di island
dan notification, aksen harus dioper lewat color config, rawan beda hasil.

**C. Overlay/filter warna (ditolak).** Teks dan tombol native bukan satu layer;
berisiko merusak animasi dan ripple.

## Bagian yang diputuskan

- Foreground semua style = shade aksen langsung, sama seperti linear gradient
  (style 4), bukan campuran persentase.
- Aksen: `accent1` dari palette Monet yang sudah dipakai renderer.
- Warna dasar = warna teks style saat ini; tint hanya menggeser rona, tidak
  mengganti aksen yang sudah ada.
- Alpha warna lama dipertahankan.
- Token cache aksen = identity hash Drawable + hash `constantState`, sama
  seperti token cover di `scheduleCoverColors`.

## Yang diserahkan ke implementer

- Nama helper dan lokasi file test.
- Bentuk cache aksen untuk jalur tema terang (cukup `WeakHashMap` per binder).

## Verifikasi

- Unit test murni untuk fungsi campur warna:
  - rasio 0 mengembalikan warna dasar,
  - rasio 1 mengembalikan aksen,
  - alpha warna dasar dipertahankan,
  - dasar terang tetap terang, dasar gelap tetap gelap.
- Build `:app:testDebugUnitTest :app:assembleRelease`.
- Uji di perangkat oleh pengguna pada style 2, 3, 5 (island + notification)
  dan tema terang island.
