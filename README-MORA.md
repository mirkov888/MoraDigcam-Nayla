# Mora RideCompUltimate

Fork Mora dari **RideComp** karya Wahyu Rama
(https://github.com/wahyurama-creator/Ridecomp), basis rilis **v0.13.0**,
lisensi **Apache-2.0** (lihat `LICENSE` dan `NOTICE`).

Bike computer Android: rekam GPS (layar mati, auto-pause, lap, recovery),
sensor Bluetooth LE (heart rate, speed/cadence, power, smart trainer FTMS),
halaman data custom, rute GPX + panduan belokan/tanjakan, peta online dan
offline 38 provinsi Indonesia, training plan/interval, ghost ride,
export FIT/GPX/KML/KMZ, widget dan Quick Settings tile. Bahasa Indonesia/Inggris.

## Identitas fork

- Nama aplikasi: **Mora RideCompUltimate**
- applicationId: `com.mora.ridecomp` (package internal Kotlin tetap
  `com.ridecomp.*` supaya diff kecil dan aman)
- Versi: `0.13.0-mora.8` (versionCode 138)
- Icon: kepala bajak laut hitam memakai topi cowboy, background pink pastel
  (`docs/brand/MoraRideComp-banner.png`, `MoraRideComp-icon-1024.png`)

## Tahap 2 (OpenTracks/OSMDashboard-style, satu engine)

- Marker saat rekam: tombol MARKER menyimpan waktu, posisi, altitude dan
  jarak; foto opsional via kamera (intent, file di storage aplikasi) atau
  galeri (izin baca persisten). Marker tampil di detail ride dan ikut
  export GPX (waypoint) / KML-KMZ (Placemark); URI foto tetap lokal.
- Auto-export opsional (Pengaturan ride, mati default): sesudah ride
  disimpan, GPX+KML+KMZ ditulis ke `Download/Mora RideCompUltimate/`
  via MediaStore (Android 10+, tanpa izin storage).
- Altitude barometer: kalibrasi offset memakai altitude MSL platform
  (Android 14+, berbasis EGM2008 dari chipset bila tersedia) sehingga
  altitude barometrik jadi ortometrik. Aplikasi tidak membawa grid
  EGM2008 sendiri dan tidak mengklaim akurasi grid; tanpa MSL platform
  dipakai altitude elipsoid GPS (selisih absolut bisa puluhan meter,
  ascent/descent barometer tidak terpengaruh). Lihat `GeoidCorrection`.
- Indoor BLE tanpa GPS: profil Indoor tidak memulai GPS/barometer dan
  fix GPS liar dibuang di recorder; speed/cadence/power/HR BLE tetap
  direkam. Satu engine GPS/BLE yang sama, Rust core tetap.

## Rust core

Hitungan jarak/bearing GPS, kecepatan rata-rata lap, zona heart rate/power,
dan estimasi power dijalankan Rust (`rust/mora-ride-core`) lewat JNI
`MoraRustCore`, dengan fallback Kotlin persis bila library native tidak ada.
CI menjalankan `cargo test`, membangun `libmora_ride_core.so` arm64-v8a dan
armeabi-v7a dengan cargo-ndk, lalu memasukkannya ke APK.

## Strava dan Google Drive: mati default

- Strava: `ridecomp.strava.clientId` dan `ridecomp.strava.tokenServerUrl`
  di `gradle.properties` dikosongkan, jadi Strava tersembunyi. Untuk
  mengaktifkan, buat aplikasi Strava API sendiri + token server sendiri
  (kode contoh ada di `server/strava-token-server`), isi kedua nilai itu.
  Redirect scheme fork ini: `moraridecomp://localhost/strava-auth`.
- Google Drive backup: folder diganti `Mora RideComp Backup`. Sign-in Drive
  terikat OAuth Android client di Google Cloud (package + SHA-1 signing),
  jadi dengan package/signing baru fitur ini tidak bisa connect sampai
  didaftarkan OAuth client sendiri untuk `com.mora.ridecomp`. Backup file
  lokal tetap bekerja.

## Peta dan update

Paket peta offline dan cek update masih menunjuk rilis upstream
wahyurama-creator/Ridecomp (data ODbL, atribusi di `NOTICE`). APK update
upstream package-nya beda, jadi tidak menimpa Mora RideCompUltimate. Kalau nanti
hosting sendiri, ubah `MapPacks.ALLOWED_URL_PREFIX` dan `AppUpdates`.

## Build

Lokal butuh JDK 21 + Android SDK API 37 (paket sdkmanager `platforms;android-37.0`):

```bash
./gradlew assembleDebug
```

Release signing sendiri: buat `keystore.properties` (sudah git-ignored)
berisi `storeFile`, `storePassword`, `keyAlias`, `keyPassword`, lalu
`./gradlew assembleRelease`. Tanpa file itu release APK tidak ter-sign.

GitHub Actions (`.github/workflows/build.yml`) build otomatis tiap push ke
`main`: tanpa Secrets hasilnya debug APK; dengan Secrets
`MORA_KEYSTORE_BASE64`, `MORA_KEYSTORE_PASSWORD`, `MORA_KEY_ALIAS`,
`MORA_KEY_PASSWORD` hasilnya release APK ter-sign keystore sendiri.
Artifact: `MoraRideComp-APK` (arm64-v8a + armeabi-v7a).

Dibuat oleh Mora, berdasarkan RideComp karya Wahyu Rama.

## Profil Fixie + poles UI (mora.7)

- Profil **Fixie** bawaan (GPS nyala) sesudah Road: halaman data speed/cadence/avg cadence/
  jarak/waktu/avg speed, lalu max speed/grade/ascent/HR/jam. Tidak ada metrik skid di engine,
  jadi tidak dibuat palsu; tombol MARKER bisa menandai skid. User lama dapat profil ini lewat
  migrasi database v19→v20, profil kustom tidak disentuh.
- UI dipoles satu bahasa pink pastel/plum gelap: aksen, kartu, bottom nav, radius dan spacing
  konsisten; tombol tetap ≥48dp (target sentuh utama 56dp). Fungsi tidak diubah.


## Stage 3 + animasi 120Hz (0.13.0-mora.9)

- Public API kompatibel OpenTracks (default OFF di Settings > Ride): StartRecording/StopRecording/CreateMarker + Dashboard live stats broadcast 1 dtk.
- Peta offline Mapsforge .map + tema XML opsional di Settings peta, berdampingan MapLibre (pratinjau renderer asli).
- Animasi UI: request refresh rate tertinggi, transisi fade 150ms, animasi draw/graphicsLayer, Frame Meter di Settings > Display (p50/p95/%<=8,3ms). Target 120fps, belum diklaim tercapai tanpa ukur di HP.

## Stage 4 + mode LongRide (0.13.0-mora.10)

- Mode **LongRide** (Settings > Ride > Layar & baterai, default OFF): layar dibatasi 60 Hz,
  battery Saver jadi lantai (peta breadcrumb tanpa tile online, layar auto-dim), performa
  diturunkan supaya HP awet sepedahan jauh — tapi GPS tetap akurat penuh 1 Hz dan rencana
  ride panjang (GPS lambat) diabaikan. Hemat daya sistem tidak bisa dinyalakan aplikasi;
  ada tombol membuka pengaturan hemat daya sistem. Berlaku mulai ride berikutnya.
- Peta Mapsforge `.map` yang dipilih di Settings peta sekarang jadi peta ride (posisi mengikuti,
  garis ridden pink), kecuali baterai kritis/darurat kembali breadcrumb. MapLibre tetap default.
- Public API: `TRACK_DESCRIPTION`/`TRACK_CATEGORY`/`TRACK_ICON` sekarang tersimpan di ride
  (migrasi database v20→v21), bukan cuma di-echo di dashboard stats.
- LeakCanary hanya `debugImplementation`; CI memeriksa `releaseRuntimeClasspath` bersih darinya.
