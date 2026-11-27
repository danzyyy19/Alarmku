# Terjaga (Alarmku) ⏰

**Terjaga** adalah aplikasi alarm Android anti-tidur-lagi (*anti-oversleep*) berbasis **Jetpack Compose**, **Material 3**, dan **ML Kit on-device verification**. Alarm tidak berhenti berbunyi sebelum pengguna menyelesaikan misi verifikasi bangun—dilengkapi fitur **Re-Check 5 Menit**, pengelompokan jadwal, pemilihan nada dering & audio lokal, kontrol volume per-alarm, serta jam dunia dengan sinkronisasi waktu internet.

---

## ✨ Fitur Utama

### 🔔 Manajemen Alarm Cerdas
- **Grup Alarm Terstruktur** — Kelompokkan alarm (*Pagi Kerja*, *Akhir Pekan*, *Obat & Rutinitas*, atau buat grup kustom dengan ikon sendiri), ubah nama & ikon grup, hapus grup beserta isinya secara aman, serta aktif/nonaktifkan satu grup sekaligus.
- **Mode Sekali & Berulang** — Pilihan eksplisit antara:
  - **Sekali**: otomatis untuk jadwal terdekat, atau pilih tanggal spesifik via kalender (*Date Picker*).
  - **Berulang**: pilih preset cepat (*Setiap Hari*, *Sen–Jum*, *Sab–Min*) atau pilih hari kustom (`Sn`–`Mg`).
- **Pemilih Nada Dering & Audio Lokal** — Pilih nada alarm/ringtone bawaan perangkat atau file audio lokal (`.mp3`, `.wav`, `.ogg`) dengan pratinjau suara langsung (*live preview*).
- **Kontrol Volume & Efek Audio Per-Alarm** — Atur volume alarm (`10%–100%`), *Fade-In* bertahap (*crescendo*), serta opsi getar (*vibration*).
- **Editor Layar Penuh Anti-Terswipe** — Editor alarm tidak mudah tertutup akibat ketidaksengajaan *swipe* ke bawah dan melindungi input dengan dialog konfirmasi simpan saat keluar.
- **Mode Multi-Pilih (*Bulk Select*)** — Tekan lama kartu alarm atau ketuk **Pilih** untuk melakukan aksi massal: aktifkan, nonaktifkan, ubah jadwal pengulangan, pindahkan grup, atau hapus banyak alarm sekaligus.
- **Pengingat Pra-Alarm** — Notifikasi opsional `5m / 10m / 15m / 30m` sebelum alarm utama dengan mode *Tenang* atau *Chime* serta tombol *Sudah Bangun* untuk melewati jadwal berikutnya.

### 🛡️ Misi Verifikasi Anti-Rebahan
Alarm otomatis membuka layar verifikasi penuh (termasuk saat layar terkunci / di atas aplikasi lain) dengan kombinasi langkah yang dapat disesuaikan:
1. **Wajah (*Face & Eyes*)** — Deteksi wajah dengan ML Kit Face Detection untuk memastikan mata terbuka dan kepala menoleh.
2. **Gerak Tubuh (*Body Pose*)** — Deteksi pose tubuh penuh (*hands raise*, *knee lift*, *squat*) secara real-time menggunakan ML Kit Pose Detection & skeleton overlay + deteksi anti-shake.
3. **Scan QR / Barcode** — Memindai kode QR/Barcode target (misalnya di kamar mandi atau meja kerja) menggunakan CameraX + ML Kit Barcode Scanning.
4. **Cek Cahaya (*Light Check*)** — Membaca sensor cahaya (`TYPE_LIGHT`) hingga tingkat kecerahan kamar mencapai target lux.
5. **Memori Grid (*Memory Grid*)** — Tantangan pola 3×3 untuk mengaktifkan fokus kognitif.
6. **Wake-Up Re-Check 5 Menit** — 5 menit setelah misi selesai, aplikasi memeriksa ulang apakah pengguna benar-benar terjaga; jika tidak dikonfirmasi dalam 30 detik, alarm berbunyi kembali.
7. **Keluar Darurat** — Memerlukan pengetikan kode acak 12 karakter (tombol volume perangkat juga dikunci selama alarm aktif).

### 🌍 Jam Dunia & Tema
- **Jam Dunia (*World Clock*)** — Mendukung sinkronisasi waktu UTC online (fallback otomatis ke zona waktu lokal IANA), konverter pergeseran jam (*time-travel slider* `0..+23 jam`), serta mode Digital & Analog.
- **5 Tema Kurasi & Jam Digital/Analog** — *Slate Atelier*, *Nordic Dawn*, *Sage Calm*, *Pure Midnight*, dan *Material You* (Android 12+), lengkap dengan mode *Sistem / Terang / Gelap* dan gaya dial analog (*Minimalis* / *Detail 60*).
- **Notifikasi & Ikon Kustom** — Dilengkapi ikon logo Terjaga khusus pada status bar dan *large icon* notifikasi.

---

## 🛠️ Teknologi & Arsitektur

| Komponen | Teknologi |
|---|---|
| **Bahasa** | Kotlin 2.1.10 (JVM 17) |
| **UI Framework** | Jetpack Compose + Material 3 (Compose BOM `2025.02.00`) |
| **Penyimpanan Lokal** | Room Database (`v2` dengan `MIGRATION_1_2`) & Jetpack DataStore Preferences |
| **Penjadwalan Alarm** | `AlarmManager.setAlarmClock` & `setExactAndAllowWhileIdle` + `BootReceiver` |
| **Audio & Notifikasi** | Foreground Service (`mediaPlayback`), `AudioManager.STREAM_ALARM`, `MediaPlayer`, `FullScreenIntent` |
| **Kamera & ML On-Device** | CameraX (`1.4.1`) + Google ML Kit (Face Detection, Pose Detection, Barcode Scanning) |
| **Jaringan** | `HttpURLConnection` + Kotlinx Serialization (sinkronisasi waktu UTC) |
| **Minimum / Target SDK** | Android 8.0 (`minSdk 26`) – Android 15 (`targetSdk 35`) |

---

## 📁 Struktur Proyek

```text
app/src/main/java/com/terjaga/alarm/
├── MainActivity.kt                  # Shell utama, redirect otomatis saat alarm aktif, manajemen izin
├── TerjagaApp.kt                    # Container dependensi aplikasi
├── data/
│   ├── local/                       # Room DAO, Entities, Database + Migration, DataStore
│   ├── model/                       # Domain models (AlarmItem, AlarmGroup, UserPreferences)
│   ├── network/                     # WorldTimeSyncService & katalog kota dunia
│   └── repository/                  # AlarmRepository (CRUD, bulk ops, reschedule)
├── engine/
│   ├── AlarmScheduler.kt            # Penjadwalan AlarmManager (main, pre-alarm, re-check, relapse)
│   ├── AlarmBroadcastReceiver.kt    # Receiver event alarm & notifikasi pra-alarm/re-check
│   ├── AlarmRingingService.kt       # Foreground Service audio, volume, getar, notifikasi penuh
│   ├── AlarmTriggerCalculator.kt    # Kalkulasi jadwal sekali, tanggal spesifik, dan berulang
│   ├── RingtoneHelper.kt            # Katalog nada dering sistem, file audio lokal, preview player
│   └── NotificationLogoHelper.kt    # Generator bitmap logo kustom untuk notifikasi
├── ui/
│   ├── components/                  # Editor alarm anti-swipe, RingtonePickerDialog, jam analog/digital
│   ├── icons/                       # Suite ikon vektor kustom (AppIcons)
│   ├── ringing/                     # AlarmRingActivity (lock-screen, misi, darurat)
│   ├── screens/                     # AlarmHomeScreen (multi-select), WorldClockScreen, MissionConfigScreen, ThemeSettingsScreen
│   └── theme/                       # Palet tema & tipografi tabular Terjaga
└── verification/                    # Analyzer CameraX/ML Kit & PoseChallengeEngine
```

---

## 🚀 Cara Build & Menjalankan

### Prasyarat
- Android Studio Ladybug / Meerkat atau JDK 17 + Android SDK (API 35)
- Perangkat Android minimal API 26 (Android 8.0)

### Build via Gradle
1. Pastikan `local.properties` mengarah ke lokasi Android SDK Anda:
   ```properties
   sdk.dir=C\:/Users/<USERNAME>/AppData/Local/Android/Sdk
   ```
2. Jalankan unit test dan build APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Build Release APK (opsional: siapkan `keystore.properties` untuk penandatanganan rilis):
   ```bash
   ./gradlew assembleRelease
   ```
4. Instal ke perangkat via ADB:
   ```bash
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

---

## 🔐 Izin Penting Android (Android 12–15)
Agar alarm berbunyi tepat waktu dan langsung membuka layar misi di berbagai perangkat (termasuk MIUI/HyperOS, OneUI, ColorOS):
- **Alarm & Pengingat (`SCHEDULE_EXACT_ALARM`)** — Menjamin alarm berbunyi tepat detik.
- **Notifikasi (`POST_NOTIFICATIONS`)** — Menampilkan notifikasi foreground dan pra-alarm.
- **Layar Penuh (`USE_FULL_SCREEN_INTENT`)** — Membuka layar alarm saat ponsel terkunci (Android 14+).
- **Tampil di Atas Aplikasi Lain (`SYSTEM_ALERT_WINDOW`)** — Membantu membuka layar alarm otomatis saat ponsel sedang aktif/tidak terkunci.
- **Kamera (`CAMERA`)** — Untuk misi Wajah, Pose Tubuh, dan Scan QR.

---

## 📦 Unduh Rilis
Silakan unduh APK siap pasang pada halaman **[Releases](https://github.com/danzyyy19/Alarmku/releases)**.
