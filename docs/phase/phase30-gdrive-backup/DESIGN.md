---
Phase: phase30-gdrive-backup
Status: in-progress
Depends on: -
Related: D-15, D-79
---

# Rancangan — Fase 30: Backup otomatis ke Google Drive

Gambar layar: [mockup.png](mockup.png), disetujui pemilik 2026-12-26 · Rencana fase: [PHASE-PLAN.md](PHASE-PLAN.md)

## Tujuan
Riwayat ride tidak hilang saat HP hilang, rusak, atau diganti, tanpa pengguna harus ingat membuat backup.

**Berhasil bila:** setelah dihubungkan sekali, setiap ride baru sampai ke Drive tanpa tindakan pengguna, dan di HP baru semuanya
kembali dengan akun Google dan kata sandi backup.

**Tidak dikerjakan:** sinkronisasi dua HP, menggabungkan data saat restore, penyimpanan awan lain, backup peta offline, login RideComp.

**Tidak boleh terjadi:** backup lama terhapus sebelum yang baru terbukti utuh; gagal tanpa diberi tahu; bekerja saat ride; data terkirim
sebelum dikunci.

## Cara yang dipertimbangkan
| Cara | Untung | Rugi |
|---|---|---|
| **A. Hubungkan akun Google** (dipilih pemilik) | Sekali ketuk, beberapa versi, restore dari daftar | Komponen Google baru, app didaftarkan di Google, tidak jalan di HP tanpa layanan Google |
| B. Pilih satu file di Drive | Tanpa komponen baru | Satu versi, bisa gagal diam-diam, restore harus mencari file |
| C. Backup bawaan Android | Tanpa kode | Kuota kecil, tanpa status, sengaja dimatikan (D-15) |

Backup manual ke file tetap ada.

## Perilaku
### Menghubungkan
1. Setelan → Backup & restore → "Hubungkan Google Drive". Layar pilih akun milik Google muncul.
2. Bila akun itu sudah berisi backup RideComp, tawarkan "Ambil backup" atau "Mulai backup baru".
3. Buat kata sandi, ketik ulang, nyalakan "Sudah saya catat". Backup pertama langsung berjalan.

HP tanpa layanan Google: tombol diganti keterangan singkat, cara manual tetap bisa.

### Kapan backup berjalan
- Setelah ride disimpan dan saat app dibuka, hanya bila ada perubahan sejak backup terakhir (ride baru, diubah, atau dihapus) dan ada minimal satu ride.
- Hanya saat app hidup, tanpa jadwal di belakang layar (BAT-05). Terputus berarti dicoba lagi saat app dibuka.
- Tidak pernah saat ride. Ride yang dimulai saat mengunggah menghentikan unggahan.
- Bawaan lewat Wi-Fi. "Pakai data seluler" mati sejak awal.
- "Backup sekarang" memakai aturan jaringan yang sama, dan bertanya dulu bila hanya ada data seluler.

### Isi dan penyimpanan
- Isi sama dengan backup manual: tanpa token Strava, kontak darurat, dan peta.
- Folder "RideComp Backup" di Drive, terlihat oleh pengguna. Nama file memuat tanggal dan jam.
- Lima backup terakhir **per HP**, ditambah satu dengan ride terbanyak bila belum termasuk. HP kedua tidak menghapus backup HP pertama.
- Yang lama dihapus hanya setelah ukuran dan checksum file baru di Drive cocok.

### Kata sandi
- Wajib untuk Google Drive. Minimal 10 karakter; yang gampang ditebak ditolak (karakter sama, urutan, daftar pendek kata sandi umum).
- Layar mengingatkan agar tidak memakai kata sandi akun Google.
- Setelah 30 hari, satu kali: "Masih ingat kata sandi backup?" Pengguna mengetiknya untuk memastikan, atau menggantinya. Bisa dilewati.
- "Ganti kata sandi" berlaku untuk backup berikutnya dan langsung membuat backup baru. Layar memberi tahu bahwa backup lama tetap memakai kata sandi lama.

### Restore
- Dari Setelan, atau "Sudah punya backup?" saat app pertama kali dibuka.
- Hubungkan akun → daftar (tanggal, jumlah ride, ukuran, nama HP) → kata sandi → ringkasan → konfirmasi dua langkah yang sudah ada.
- File diunduh utuh dan diperiksa dulu. Gagal di langkah mana pun berarti data di HP tidak berubah.

### Memutuskan
Menghapus kunci dan status di HP dan menghentikan backup. File di Drive tetap ada; layar memberi tahu cara menghapusnya.

## Status dan kegagalan
| Keadaan | Yang dilihat pengguna |
|---|---|
| Berhasil | "Semua ride sudah aman", waktu, jumlah ride, ukuran, akun |
| Menunggu | "Menunggu Wi-Fi" |
| Internet terganggu | "Dicoba lagi saat app dibuka" |
| Drive penuh | Alasan, jumlah ride yang belum aman, "Coba lagi" |
| Izin dicabut | "Hubungkan lagi" |
| Folder atau file dihapus pengguna | Dibuat lagi tanpa pesan |
| Kunci di HP tidak terbaca | Minta kata sandi lagi |
| Ada ride yang belum aman lebih dari 7 hari | Kartu di Beranda, menggantikan kartu pengingat backup yang sekarang |

## Kasus terbaik dan terburuk
**Terbaik:** ride selesai, Wi-Fi ada, backup terkirim sebelum app ditutup. HP hilang, dan di HP baru semua ride kembali.

| Kasus buruk | Yang terjadi | Data yang hilang |
|---|---|---|
| HP hilang sebelum ride terakhir terkirim | Tidak bisa dicegah. Jumlah ride yang belum aman selalu terlihat | Ride yang belum terkirim |
| Kata sandi lupa, HP lama masih ada | Ganti kata sandi di HP lama, backup baru langsung dibuat | Tidak ada |
| Kata sandi lupa, HP lama sudah tidak ada | Backup tidak bisa dibuka. Dicegah dengan catatan di awal dan satu kali cek ingatan setelah 30 hari | Semua |
| Internet putus atau app dimatikan saat mengunggah | Unggahan dilanjutkan atau diulang. File setengah jadi tidak pernah dianggap backup | Tidak ada |
| Data di HP rusak lalu ikut dicadangkan | Database diperiksa sebelum dikirim. Kalau rusak, tidak ada yang dikirim atau dihapus, dan pengguna diberi tahu | Tidak ada di Drive |
| Banyak ride terhapus, lalu backup baru mendorong backup lama keluar | Backup dengan ride terbanyak tidak pernah dihapus otomatis, di luar lima yang terakhir | Tidak ada |
| App dipasang ulang, isinya kosong | HP tanpa ride tidak mencadangkan. Backup lama ditawarkan dulu | Tidak ada |
| Restore di HP yang sudah punya ride | Jumlah ride di HP dan di backup ditampilkan berdampingan. Peringatan lebih keras bila ride di HP lebih banyak. Salinan pengaman dibuat dulu | Tidak ada, selama salinan pengaman ada |
| Restore terputus di tengah | Data lama tetap dipakai sampai yang baru lolos pemeriksaan | Tidak ada |
| Backup dari app yang lebih baru | Ditolak dengan pesan untuk memperbarui RideComp | Tidak ada |
| Drive penuh | Backup lama tidak dihapus untuk memberi tempat. Pengguna diberi tahu | Ride baru sampai Drive dikosongkan |
| Penyimpanan HP penuh | Ruang diperiksa sebelum file sementara dibuat, file sementara selalu dihapus | Ride baru sampai ada ruang |
| Akun Google hilang atau diblokir | Hubungkan akun lain, backup penuh dibuat lagi dari HP | Tidak ada selama HP masih ada |
| Dua HP memakai satu akun | Setiap HP punya jatahnya sendiri. HP hasil restore dianggap HP baru | Tidak ada |
| Jam HP salah | Urutan memakai waktu dari server Google | Tidak ada |
| File diganti nama atau dipindah pengguna | Dikenali dari tanda di file, tidak dari nama | Tidak ada |
| Proyek Google milik RideComp dihapus atau diblokir | Backup otomatis berhenti untuk semua pengguna dan mereka diberi tahu. File tetap terlihat di Drive, bisa diunduh lalu dibuka lewat "Restore dari file" | Tidak ada |
| Gagal terus-menerus | Satu percobaan otomatis tiap app dibuka, supaya baterai dan kuota tidak terkuras | Ride baru sampai sebabnya diperbaiki |

Kasus di tabel ini dan di tabel duplikasi masing-masing mendapat tes otomatis atau langkah uji di T30.4.

## Tidak boleh ada duplikasi
| Yang bisa dobel | Pencegahan |
|---|---|
| Ride setelah restore | Restore mengganti semua data, tidak menggabungkan. Restore file yang sama dua kali memberi hasil yang sama |
| Dua backup berjalan bersamaan (ride selesai, app dibuka, tombol ditekan) | Hanya satu yang berjalan. Permintaan lain menunggu, lalu dilewati bila tidak ada perubahan |
| Backup tanpa perubahan | Isi dibandingkan dengan backup terakhir dari HP ini. Sama berarti tidak diunggah, juga untuk "Backup sekarang" |
| File yang sama terunggah dua kali karena balasan Google hilang | ID file diminta dulu dari Drive dan disimpan sebelum mengunggah. Percobaan ulang memakai ID yang sama, jadi Drive menolak salinan kedua dan app menganggapnya sudah terkirim |
| Folder "RideComp Backup" dobel | Folder dicari dulu dari tandanya, baru dibuat dengan cara ID yang sama. Dua HP yang membuatnya bersamaan: folder tertua dipakai, isi folder lain tetap terbaca di daftar |
| Ride terunggah lagi ke Strava setelah restore | Status unggahan ikut di backup. Ride yang diunggah setelah backup dibuat dikirim dengan UUID yang sama; bila Strava menjawab duplikat, ride dihubungkan ke aktivitas yang sudah ada (perilaku sekarang) |

## Keamanan
- Izin Google hanya `drive.file`: file yang dibuat atau dibuka lewat RideComp. Google menggolongkannya tidak sensitif.
- File dikunci di HP dengan enkripsi backup yang sudah ada (AES-256-GCM, PBKDF2 600.000 putaran) sebelum diunggah. Format file tidak berubah.
- **Pengecualian SEC-BK-02, disetujui pemilik 2026-12-26:** kunci backup disimpan di HP. Yang disimpan adalah kunci turunan dan salt-nya, bukan kata sandinya,
  dienkripsi dengan Android Keystore di `noBackupFilesDir`. Salt dipakai ulang selama kata sandi sama; awalan nonce tetap acak untuk setiap file.
- Token akses Google hanya di memori, tidak di-log. Tidak ada refresh token atau client secret di app.
- Domain baru: `www.googleapis.com`. HTTPS, batas waktu, balasan dibatasi dan divalidasi, unduhan dibatasi ukuran.
- Nama file, email, dan kode kesalahan dari Google tidak masuk log rilis.
- Google melihat bahwa RideComp dipakai, waktu, ukuran, dan keterangan file (jumlah ride, nama HP). Isi ride tidak terbaca.
- `PRIVACY.md`, daftar domain, dan threat model diperbarui.

## Komponen baru (SUP-07, belum disetujui)
| Hal | Isi |
|---|---|
| Nama | `com.google.android.gms:play-services-auth` 22.0.0 (Agustus 2026), dari repo Google |
| Untuk | Layar pilih akun dan token. Perintah Drive memakai `HttpsURLConnection` seperti Strava, tanpa pustaka Drive |
| Tanpa komponen ini | Tidak bisa: Google tidak lagi mendukung login lewat browser dengan skema URI sendiri di Android |
| Lisensi | Android SDK License, bukan open source |
| Tambahan di manifest | `SignInHubActivity` (tertutup) dan `RevocationBoundService` (terbuka, dijaga izin milik Google). Keduanya untuk cara login lama; dicoba dibuang |
| Belum diperiksa | CVE, tambahan ukuran APK, manifest gabungan, perilaku di HP tanpa layanan Google |

## Yang disiapkan pemilik
Langkah lengkap: [PANDUAN-GOOGLE-CLOUD.md](PANDUAN-GOOGLE-CLOUD.md)

1. Membuat proyek di Google Cloud dengan akun pemilik, dipandu langkah demi langkah.
2. Mendaftarkan sidik jari app rilis dan app uji.
3. Status persetujuan "In production". Status "Testing" membuat izin hangus setelah 7 hari.
4. Akun Google untuk uji di emulator.

## Dibuktikan dulu sebelum fitur ditulis (T30.0)
1. Token didapat lagi tanpa layar setelah app dibuka ulang.
2. Backup lama tetap terlihat setelah app dipasang ulang, di HP lain, dan setelah izin dicabut lalu diberikan lagi. Kalau tidak, restore di HP baru gagal dan rancangan ini harus diubah.
3. Unggahan besar bisa dilanjutkan setelah terputus.
4. Email akun bisa dibaca dengan izin `drive.file` saja.
5. Peringatan apa yang dilihat pengguna karena app tidak ada di Play Store.
6. File yang diunduh manual dari Drive bisa dibuka lewat "Restore dari file".
7. ID file yang diminta di awal berlaku untuk unggahan yang bisa dilanjutkan, dan unggahan kedua dengan ID sama ditolak.

## Tugas
- T30.0 Pembuktian di atas dan evaluasi komponen → **izin pemilik**.
- T30.1 Hubungkan akun, kata sandi, dan penyimpanan kunci.
- T30.2 Backup otomatis, status, kegagalan, dan kartu Beranda.
- T30.3 Restore dari Setelan dan saat app pertama kali dibuka.
- T30.4 Dokumen privasi, panduan, dan uji menyeluruh.

## Diserahkan ke pembuat
Pembagian kelas, format status di `settings`, ukuran potongan unggahan, dan isi daftar kata sandi umum.
