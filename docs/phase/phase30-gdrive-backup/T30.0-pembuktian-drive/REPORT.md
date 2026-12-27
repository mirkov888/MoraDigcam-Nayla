---
Phase: phase30-gdrive-backup
Status: done
Depends on: -
Related: [../DESIGN.md](../DESIGN.md), [../PANDUAN-GOOGLE-CLOUD.md](../PANDUAN-GOOGLE-CLOUD.md)
---

# Report — T30.0: Pembuktian Google Drive dan evaluasi komponen

**Tanggal:** 2026-12-27
**Izin pemilik:** komponen `play-services-auth` dan halaman di GitHub Pages disetujui 2026-12-27.

## Pembuktian
Diuji di emulator dengan akun uji pemilik dan layar uji sementara (sudah dihapus, tidak pernah di-commit). File uji sudah dihapus dari Drive.

| No. | Yang dibuktikan | Hasil |
|---|---|---|
| 1 | Token didapat lagi tanpa layar setelah app dibuka ulang | Ya |
| 2 | File lama terlihat setelah izin dicabut lalu diberikan lagi | Ya, 2 dari 2 |
| 2 | File lama terlihat setelah pasang ulang dan di HP lain | Setelah pasang ulang: ya, diuji di T30.3. Di HP kedua belum diuji |
| 3 | Unggahan dilanjutkan setelah terputus | Ya, 2,6 MB, SHA-256 dari Drive cocok |
| 4 | Email dan sisa ruang terbaca dengan `drive.file` saja | Ya |
| 5 | Peringatan yang dilihat pengguna | Status "Testing" menampilkan "Google hasn't verified this app". Untuk "In production" peringatan itu tidak tampil (dilihat 2026-12-27) |
| 6 | File unduhan manual bisa dibuka lewat "Restore dari file" | Ya, diuji di T30.3 |
| 7 | ID di awal berlaku untuk unggahan yang bisa dilanjutkan, ID yang sama ditolak | Ya, 409 |

## Yang harus diikuti saat menulis fitur
- Setelah izin dicabut, HP tetap memberi token lama dan Google menjawab 401. Token itu harus dibuang dengan `clearToken`, lalu minta izin lagi. Baru setelah itu layar izin muncul.
- Unggahan kedua dengan ID yang sama baru ditolak (409) di akhir, bukan saat dimulai. Cek dulu apakah file dengan ID itu sudah ada supaya kuota tidak terbuang.
- Unggahan yang putus di tengah potongan bisa menyimpan sebagian. Lanjutkan dari angka di header `Range`, bukan dari batas potongan.

## Evaluasi komponen (SUP-07)
| Hal | Hasil |
|---|---|
| Nama | `com.google.android.gms:play-services-auth` 22.0.0 (26 Agustus 2026), repo Google |
| CVE | Tidak ada di OSV untuk komponen ini dan 9 pustaka lain yang diperiksa (2026-12-27) |
| Ukuran APK | arm64 16.066.904 → 16.307.628 byte (+0,24 MB), dengan kode login ikut terpakai |
| Izin Android baru | Tidak ada |
| Manifest | `GoogleApiActivity` (tertutup) masuk. `SignInHubActivity` dan `RevocationBoundService` dibuang |
| Lisensi | Android SDK License, bukan open source |

## Pemeriksaan
- `ktlintCheck detekt lint test koverVerify assembleDebug assembleRelease` lulus dengan cache Gradle kosong, 1.336 tes.
- 12 komponen baru di `verification-metadata.xml`, tidak ada checksum lama yang berubah. 27 berkas cocok dengan checksum yang diterbitkan repository.
- Lint sempat gagal karena dua komponen yang dibuang tidak dikenal modul `app`; ditandai disengaja (`tools:ignore="MissingClass"`).

## Halaman untuk Google
- https://wahyurama-creator.github.io/Ridecomp/ dan `/privacy.html`, dari branch `gh-pages`. Teks kebijakan sama dengan [PRIVACY.md](../../../releases/PRIVACY.md); keduanya harus diubah bersama.
- Izin `drive.file` tidak mewajibkan review Google. Tanpa verifikasi, layar izin hanya menampilkan domain, tanpa nama dan logo.
- Verifikasi meminta bukti domain lewat DNS, yang tidak bisa dilakukan di `github.io`. Untuk itu perlu domain sendiri (berbayar), keputusan pemilik.
