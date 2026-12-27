# Mora RideComp

Fork Mora dari **RideComp** karya Wahyu Rama
(https://github.com/wahyurama-creator/Ridecomp), basis rilis **v0.13.0**,
lisensi **Apache-2.0** (lihat `LICENSE` dan `NOTICE`).

Bike computer Android: rekam GPS (layar mati, auto-pause, lap, recovery),
sensor Bluetooth LE (heart rate, speed/cadence, power, smart trainer FTMS),
halaman data custom, rute GPX + panduan belokan/tanjakan, peta online dan
offline 38 provinsi Indonesia, training plan/interval, ghost ride,
export FIT/GPX, widget dan Quick Settings tile. Bahasa Indonesia/Inggris.

## Identitas fork

- Nama aplikasi: **Mora RideComp**
- applicationId: `com.mora.ridecomp` (package internal Kotlin tetap
  `com.ridecomp.*` supaya diff kecil dan aman)
- Versi: `0.13.0-mora.2` (versionCode 132)
- Icon: kepala bajak laut hitam memakai topi cowboy, background pink pastel
  (`docs/brand/MoraRideComp-banner.png`, `MoraRideComp-icon-1024.png`)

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
upstream package-nya beda, jadi tidak menimpa Mora RideComp. Kalau nanti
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
