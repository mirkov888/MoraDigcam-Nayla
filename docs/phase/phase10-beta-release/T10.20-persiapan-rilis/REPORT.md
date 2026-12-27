---
Phase: phase10-beta-release
Status: done
Depends on: T27.7, T27.8, T30.4
Related: D-279, SUP-06
---

# Feature Report — T10.20: Persiapan rilis 0.13.0

**Tanggal:** 2026-12-27
**Branch:** `feature/T10.20-persiapan-rilis`
**Status:** Rilis diminta pemilik 2026-12-27

## 1. Ringkasan
Rilis berisi T27.7, T27.8, dan Fase 30. Versi naik ke 0.13.0 (versionCode 130). README mencantumkan jumlah unduhan APK, nama tempat di peta, dan backup Google Drive.

Jumlah unduhan dihitung dari GitHub Releases, file `.apk` saja: 1.501 pada 2026-12-27. Lencana otomatis tidak dipakai karena ikut menghitung file peta (2,6 ribu). Perbarui angkanya setiap rilis. Angka ini unduhan, bukan jumlah orang: update dan pasang ulang ikut terhitung.

## 2. Dependency baru
`play-services-auth` 22.0.0 (D-281). Skema database tetap v18.

## 3. Pemeriksaan keamanan
| Pemeriksaan | Hasil |
|---|---|
| CVE (Dependency-Check, NVD 2026-12-27) | Tidak ada High/Critical. Dua Medium salah cocok, lihat [T30.4](../../phase30-gdrive-backup/T30.1-4-backup-drive/REPORT.md) |
| Secret (gitleaks, 594 commit) | Tidak ada temuan |
| Izin Android | Sama dengan 0.12.0 |
| Sertifikat rilis | Sama (`F4:E9:68:90…:09:41`), kedua APK |
| MobSF | Tidak dijalankan |

## 4. Hasil testing
- `ktlintCheck detekt lint test koverVerify :app:assembleRelease generateLicenseReport`: lulus.
- Emulator, 0.12.0 dari GitHub diisi 1 ride, 3 rekor, dan tujuan latihan, lalu dipasang 0.13.0 di atasnya: ride, ringkasan bulan, tujuan, dan izin utuh, tanpa crash.
- Ride baru di 0.13.0 dengan kecepatan GPS 0: tercatat 0,22 km.
- Backup Google Drive di build release: lihat laporan T30.
- Belum diuji: HP fisik, APK armeabi-v7a, backup di dua HP berbeda.
