# Mora Digcam Nayla

Aplikasi kamera Android bergaya digicam/camcorder lawas: 443 preset kamera,
Rak Media insert roll/tape, circuit bend + Bend Advance, Simulasi Rakit Tape
Cam terpadu Advance Tape Setup dan Aksesoris Rig, kustomisasi panel/mur/
stiker 360, Lab Editor/Pro/Timelapse/LUT/Dual/QR, Field Recorder, stabilisasi
video, foto 108MP bila HAL membuka, rekam berhenti tersimpan saat layar mati.

Package `com.mora.digcam.test`, terpisah dari Mora Digcam versi Claude.
Basis source: v5.3-tes32 (versionCode 61). Preset Hi8 dipertahankan persis.

Dibuat oleh Mora.

## Struktur repo

```text
app/src/main/java/com/mora/digcam/   Source Java programmatic (tanpa AndroidX/Compose)
app/src/main/res/                    Resource dan ilustrasi kamera
app/src/main/AndroidManifest.xml     Manifest, minSdk 29 targetSdk 33
rust/mora-core/                      Inti Rust, migrasi bertahap
tools/build-apk.sh                   Build APK tanpa Gradle
.github/workflows/build.yml          CI: cargo test + build Rust Android + APK
art/                                 Script generator ikon
```

## Migrasi Rust bertahap

Java tetap memegang kamera, GPU shader, encoder, dan UI karena API Android
ada di sana. Rust mengambil logika murni satu per satu, selalu dengan
fallback Java (`RustCore.java`) bila `libmora_core.so` tidak ada:

1. Tahap 1 (sekarang): blend Intensity, skor rig, kode resep + checksum,
   parser LUT `.cube` trilinear. Semua ada unit test Rust.
2. Tahap 2: katalog preset dan tuning realistis, RigState.
3. Tahap 3: QR resep, editor galeri proses pixel.
4. Tahap berikutnya hanya bila tahap sebelumnya terbukti di HP.

## Build

GitHub Actions membangun APK otomatis tiap push ke `main`, artifact
`MoraDigcam-Nayla-APK`. Keystore tidak disimpan di repo; CI memakai debug
keystore sementara, jadi APK CI tidak bisa menimpa install build lokal
(sertifikat beda). Untuk update menimpa, build lokal dengan keystore yang
sama seperti sebelumnya:

```bash
MORA_KEYSTORE=/path/ke/debug.keystore bash tools/build-apk.sh
```

Butuh Android SDK build-tools 35.0.0 dan platform android-35, Java 17.

## Lisensi

Belum ditentukan pemilik. Lihat `LICENSE-STATUS.md`.
