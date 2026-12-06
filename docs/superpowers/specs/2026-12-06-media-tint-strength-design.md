# Desain: slider kekuatan tint media

## Tujuan

Kekuatan tint foreground media (teks, tombol, icon, seekbar) bisa diatur
1–100 secara terpisah untuk media notification dan island expanded, dan
direset ke default. Default 35 (campuran sedang); 100 = shade aksen penuh.

## Kenapa

Pengguna meminta tint bisa disetel, bukan satu nilai tetap, setelah tint
linear gradient terasa lebih kuat daripada style lain. Slider memberi
kontrol tanpa menambah pilihan style background.

## Scope

Termasuk:

- Setelan "Tint strength" 1–100 di bagian media notification dan island.
- Tint foreground semua style background 1–5.
- Jalur tema terang island (`CardColors`).
- Reset per bagian ke default 100.

Tidak termasuk:

- Warna background kartu.
- Style default/native 0.
- Nilai 0 (minimum slider 1).

## Pendekatan (A, dipilih)

Satu nilai `tintStrength` per permukaan dialirkan ke `colorConfig()`.
Warna dasar tint = netral (putih untuk teks terang, `#1D1D1F` untuk teks
gelap) dipilih dari luminansi warna teks style saat ini, lalu dicampur ke
shade aksen dengan rasio `strength / 100`. Di 100 hasilnya shade aksen penuh
seperti sekarang; di 1 hampir netral. Alpha warna lama dipertahankan.

Ditolak:

- **B:** style 1 & 4 selalu aksen penuh → slider tidak konsisten.
- Tint per-style → setelan berlebihan.

## Bagian yang diputuskan

- Dua pref baru (notification, island), default 35, clamp 1–100.
- Slider linear 1–100, `steps = 98`, pola sama dengan slider blur.
- Reset: aksi "Reset" di baris slider, hanya tampil saat nilai != 35.
- `RenderCacheKey` menyertakan nilai tint supaya perubahan langsung berlaku.
- Perubahan pref memicu refresh `BACKGROUND` yang sudah ada.
- Jalur tema terang island memakai nilai island.
- Kontras aman: campuran netral → aksen berluminansi sama, jadi teks tidak
  berbalik terang/gelap di nilai berapa pun.

## Diserahkan ke implementer

- Nama string dan penempatan persis tombol Reset.
- Nama parameter/field baru.
- Detail unit test murni untuk rasio.

## Verifikasi

- Unit test: rasio 0.5, rasio 1, alpha, dasar terang tetap terang dan dasar
  gelap tetap gelap.
- Build `:app:testDebugUnitTest :app:assembleRelease`.
- Uji perangkat: ubah slider notification dan island, pastikan live, lalu
  reset ke 35.

## Rilis

Perbaikan "semua style aksen penuh" yang sudah dibangun menyatu dengan
fitur ini sebagai **0.8.4** (0.8.3 sudah terlanjur rilis).
