---
Phase: phase30-gdrive-backup
Status: in-progress
Depends on: -
Related: [DESIGN.md](DESIGN.md)
---

# Panduan pemilik: mendaftarkan RideComp di Google

Dikerjakan pemilik dengan akun Google miliknya. Jangan kirim kata sandi atau file rahasia ke siapa pun; tidak ada yang perlu disalin ke app.

1. Buka https://console.cloud.google.com, buat proyek baru bernama `RideComp`. Tidak perlu mengaktifkan penagihan.
2. Cari "Google Drive API", lalu **Enable**.
3. Buka https://console.cloud.google.com/auth/overview, tekan **Get started**. App name `RideComp`, email dukungan, Audience **External**, email kontak.
4. **Data Access** → tambahkan hanya `https://www.googleapis.com/auth/drive.file`.
5. **Clients** → **Create client** → jenis **Android**, dua kali:

| Nama | Package name | SHA-1 |
|---|---|---|
| RideComp rilis | `com.ridecomp.app` | `7B:B7:2F:90:91:43:D7:B9:4B:00:1F:EE:F6:3B:57:ED:30:E5:70:F8` |
| RideComp uji | `com.ridecomp.app.debug` | `26:BD:CD:07:5B:73:C4:10:78:E7:FA:B4:38:8A:5B:F8:9D:1E:93:DF` |

6. **Audience** → **Publish app**, sampai statusnya "In production". Status "Testing" membuat izin hangus setelah 7 hari.
7. Di emulator, masuk ke akun Google untuk uji (Settings → Passwords & accounts → Add account).

SHA-1 rilis dibaca dari APK 0.12.0 yang sudah publik, SHA-1 uji dari APK yang terpasang di emulator.

## Branding
Diisi sebelum langkah 6: home page `https://wahyurama-creator.github.io/Ridecomp/`, privacy policy `https://wahyurama-creator.github.io/Ridecomp/privacy.html`, authorized domain `wahyurama-creator.github.io`. Logo dan terms of service dikosongkan. Jangan kirim verifikasi dulu, lihat [laporan T30.0](T30.0-pembuktian-drive/REPORT.md).

Sebelum "In production", akun uji ditambahkan di **Audience** → **Test users**.
