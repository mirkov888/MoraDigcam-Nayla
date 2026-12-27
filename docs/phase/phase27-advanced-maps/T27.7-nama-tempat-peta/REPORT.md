---
Phase: phase27-advanced-maps
Status: done
Depends on: T27.4 (peta offline 38 provinsi), T27.6 (peta lebih jelas)
Related: D-129, D-258, D-271, D-272, D-273, D-274, D-275, D-276, D-277
---

# Feature Report — T27.7: Nama daerah dan tempat di peta

**Tanggal:** 2026-12-27
**Branch:** `feature/T27.7-nama-tempat-peta`
**Status:** Pemilik mengizinkan merge setelah code review (2026-12-26). Laporan ini belum dibaca pemilik saat digabungkan.

## 1. Ringkasan
Semua peta yang bisa digeser kini menampilkan nama daerah, jalan, dan tempat; gambar kecil di Riwayat tetap tanpa tulisan. Bengkel sepeda, tambal ban,
dan bengkel motor didahulukan. Nama tempat juga tampil tanpa internet, dari file kecil per provinsi yang ikut terunduh bersama petanya. Pengguna lama
cukup mengunduh file tempatnya, petanya tidak diunduh ulang.

Di Setelan → Peta ada halaman "Detail peta": Nama daerah saja, Ringan, Sedang, Lengkap, atau Otomatis menurut RAM HP. Bila peta tersendat, aplikasi
menawarkan tingkat yang lebih ringan dan tidak pernah menggantinya sendiri.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `MapDetail`, `MapLabels`, `PlacePack`, `MapStutter`, `MapLabelUseCases`, `MapStutterUseCases` | Tingkat per HP, apa yang dinamai peta, dan kapan peta dianggap tersendat |
| Domain (`:core`) | `Province`, `MapPackUseCases` | File tempat ikut unduhan dan hapus provinsi |
| Data (`:data`) | `SettingsDao`, `SettingsRepositoryImpls` | Pilihan Detail peta dan temuan tersendat |
| Platform (`:platform`) | `AndroidPlacePackStore`, `AndroidMapPackDownloader`, `AndroidMapRegionIndexSource` | Simpan, periksa, dan unduh file tempat |
| Komponen (`:ui-common`) | `MapLabelStyle`, `MapLabelIcons`, `MapCredits`, `MapMotionWatch`, huruf Noto Sans | Lapisan nama di gaya peta, atribusi, dan pengukur gerakan |
| UI (`:feature-settings`) | `MapDetailScreen`, `MapStutterCard`, `ProvinceSection`, lisensi | Halaman Detail peta, tawaran, dan teks unduhan |
| Aplikasi (`:app`) | `MapStutterViewModel`, `assets/places/regions.json` | Indeks 38 provinsi, rilis `places-2026-12` |
| Skrip | `scripts/places/` | Pembuat file tempat dari OpenStreetMap dan Overture |

### File tempat
38 file, 49,6 MB, di rilis GitHub `places-2026-12`. Ukuran dan SHA-256 semua file di GitHub sama dengan indeks. Terbesar Jawa Barat 6,64 MB, terkecil
Papua Selatan 47 kB.

| Provinsi | Ukuran (MB) | Tempat | Bengkel dan toko sepeda | Tambal ban dan bengkel motor | Bengkel mobil |
|---|---|---|---|---|---|
| Aceh | 0,85 | 28.715 | 35 | 172 | 265 |
| Bali | 1,39 | 64.823 | 77 | 518 | 362 |
| Banten | 1,57 | 63.297 | 158 | 741 | 668 |
| Bengkulu | 0,33 | 8.766 | 7 | 59 | 51 |
| DI Yogyakarta | 1,19 | 50.239 | 123 | 500 | 414 |
| DKI Jakarta | 2,62 | 129.400 | 291 | 1.358 | 1.298 |
| Gorontalo | 0,16 | 5.128 | 5 | 32 | 48 |
| Jambi | 0,39 | 9.907 | 4 | 89 | 77 |
| Jawa Barat | 6,64 | 285.234 | 614 | 3.306 | 2.742 |
| Jawa Tengah | 4,19 | 157.349 | 350 | 1.657 | 1.238 |
| Jawa Timur | 5,51 | 215.445 | 369 | 1.981 | 1.569 |
| Kalimantan Barat | 0,95 | 29.194 | 35 | 281 | 321 |
| Kalimantan Selatan | 0,56 | 15.257 | 18 | 66 | 89 |
| Kalimantan Tengah | 0,76 | 20.421 | 21 | 122 | 126 |
| Kalimantan Timur | 0,93 | 30.750 | 45 | 308 | 362 |
| Kalimantan Utara | 0,19 | 5.434 | 6 | 43 | 54 |
| Kepulauan Bangka Belitung | 0,22 | 5.371 | 8 | 40 | 23 |
| Kepulauan Riau | 2,61 | 107.107 | 314 | 888 | 1.643 |
| Lampung | 2,82 | 121.971 | 262 | 1.170 | 1.160 |
| Maluku | 0,24 | 6.611 | 9 | 31 | 10 |
| Maluku Utara | 0,60 | 22.188 | 35 | 175 | 138 |
| Nusa Tenggara Barat | 0,67 | 25.560 | 29 | 121 | 140 |
| Nusa Tenggara Timur | 0,63 | 16.923 | 10 | 89 | 54 |
| Papua | 0,17 | 4.826 | 2 | 27 | 17 |
| Papua Barat | 0,11 | 3.139 | 9 | 14 | 8 |
| Papua Barat Daya | 0,11 | 2.918 | 9 | 13 | 5 |
| Papua Pegunungan | 0,05 | 839 | 2 | 0 | 0 |
| Papua Selatan | 0,05 | 1.023 | 3 | 4 | 3 |
| Papua Tengah | 0,06 | 1.269 | 1 | 12 | 10 |
| Riau | 5,75 | 233.330 | 666 | 2.280 | 4.137 |
| Sulawesi Barat | 0,51 | 17.427 | 25 | 169 | 189 |
| Sulawesi Selatan | 1,27 | 42.688 | 41 | 292 | 242 |
| Sulawesi Tengah | 1,16 | 37.922 | 47 | 286 | 284 |
| Sulawesi Tenggara | 0,26 | 7.524 | 7 | 51 | 45 |
| Sulawesi Utara | 0,61 | 22.566 | 34 | 175 | 144 |
| Sumatera Barat | 0,97 | 31.867 | 42 | 262 | 325 |
| Sumatera Selatan | 1,04 | 30.666 | 29 | 245 | 257 |
| Sumatera Utara | 1,49 | 48.745 | 60 | 346 | 474 |
| **Jumlah** | **49,6** | **1.911.839** | **3.802** | **17.923** | **18.992** |

Angka dihitung per kotak provinsi, sama seperti paket peta, jadi tempat di provinsi atau negara tetangga ikut terhitung. Riau dan Kepulauan Riau memuat
Singapura; Banten dan Lampung memuat Jakarta. Karena itu jumlah di baris terakhir menghitung sebagian tempat lebih dari sekali.

## 3. Dependency baru
Aplikasi: tidak ada. Skrip pembuat file memakai DuckDB dan `pmtiles` di Mac; keduanya tidak ikut ke APK.

## 4. Resource & siklus hidup
| Resource | Diakuisisi | Dilepas | Diverifikasi dengan |
|---|---|---|---|
| Pengukur gerakan peta | 3 detik setelah gaya peta dimuat, selama layar terlihat | Layar tidak terlihat atau peta ditutup | `MapMotionWatchTest`, 30 kali buka-tutup: `Views` dan `Activities` 0 |
| File tempat di peta | Peta dibuka, di tingkat Ringan ke atas | MapView dihancurkan | Pengukuran yang sama |
| Unduhan | Tombol unduh | Selesai, batal, atau aplikasi ditinggalkan (jalur T27.4) | `MapPackDownloadsTest` |

## 5. Checklist kode
| Bagian ② | Hasil |
|---|---|
| Arsitektur | Terpenuhi. Aturan tingkat dan tersendat di `:core`; `:ui-common` tetap tanpa tipe `:core` (D-06) |
| Penamaan dan gaya | ktlint dan detekt lulus; teks UI tersedia dalam `id` dan `en` |
| Error dan konkurensi | Nama yang gagal dibaca dicatat di log dan peta tetap terbuka. Pilihan dan temuan disimpan dalam satu transaksi |
| Memori dan baterai | Pengukur gerakan tercatat di 09-RELIABILITY-RULES §1. Tanpa peta di layar tidak ada yang berjalan |
| Data | Tidak ada perubahan skema database |
| UI | Komponen dipakai ulang; 320 dp dengan huruf 1,3 dan 2.0 dicek |

## 6. Hasil testing
| Pemeriksaan | Hasil |
|---|---|
| `ktlintCheck detekt lint test koverVerify assembleDebug` | BUILD SUCCESSFUL (2026-12-27), 1.328 test, 0 gagal; coverage `:core` di atas batas |
| Test pembuat file tempat (Python) | 52 test lulus dengan DuckDB; tanpa DuckDB 4 dilewati |
| Unduhan asli dari GitHub | Provinsi baru (Papua Selatan): peta dan file tempat masuk, SHA-256 cocok. Provinsi yang petanya sudah ada (Jakarta): hanya file tempat, 2,7 MB, yang diunduh |
| Hapus provinsi | Pertanyaannya menyebut nama tempat, dua bahasa; peta dan file tempatnya hilang, provinsi lain utuh |
| Peta online dan mode pesawat | Nama tampil di Buat rute, halaman peta saat ride, detail ride, buat segmen, semua ride, dan detail rute; sumber data menyebut Overture |
| Empat tingkat | Tampil sesuai pilihan; Sedang dan Lengkap bertanya dulu di HP 4 GB |
| Ride simulasi | 0,53 km dengan halaman peta, lalu dihapus |
| File tempat dirusak lewat `adb`: header, separuh isi, terpotong, daftar isi | Peta tetap terbuka, tidak ada crash. Header rusak: file dilewati dan layar Peta menawarkan unduh lagi |
| 320 dp, huruf 1,3 dan 2.0, tegak dan mendatar | Benar setelah perbaikan (BUGS no. 9, 12, 13); sumber data terpanjang tidak menutupi tombol |
| Kelancaran, build release | Frame terlambat: tanpa nama 0,8%, Nama daerah 0,9%, Ringan 9,7%, Sedang 44,5%, Lengkap 42,5% ([EVALUATION](EVALUATION.md#pengukuran-akhir-data-dan-build-akhir)) |
| Buka-tutup peta 30 kali | LeakCanary dan StrictMode tidak melaporkan apa pun |
| Tanpa peta di layar | CPU 0,01 detik per menit, 0 byte data, tidak ada service, job, sensor, atau GPS |
| Ukuran APK arm64, release tanpa tanda tangan | 15,32 MB sebelum task ini, 16,07 MB sesudah (+0,75 MB); batasnya 20 MB |

Semua uji layar dilakukan di emulator Pixel 10 Pro (Android 17, RAM 4 GB).

## 7. Keamanan
Checklist §D untuk seluruh diff task ini:

| # | Poin | Jawaban |
|---|---|---|
| 1 | Input luar baru | Ya. File tempat dari GitHub: alamat hanya rilis proyek, ukuran, SHA-256, dan header diperiksa. File berheader rusak dilewati |
| 2 | Komponen manifest | Tidak |
| 3 | Data sensitif baru | Tidak. Yang disimpan hanya pilihan Detail peta, temuan tersendat, dan model HP |
| 4 | File | Ya, hanya di internal storage, dengan nama dari indeks |
| 5 | PendingIntent | Tidak |
| 6 | Request jaringan | Ya, ke GitHub Releases lewat HTTPS, jalur unduh yang sama dengan peta |
| 7 | SQL di luar `@Query` | Ya, satu `execSQL` di salinan database untuk backup: nama tabel konstanta, nilainya lewat parameter |
| 8 | Rahasia atau URL debug | Tidak |
| 9 | Izin baru | Tidak |
| 10 | Dependency baru | Tidak |
| 11 | Error membocorkan informasi | Tidak. Pesan di layar umum, rinciannya di log |
| 12 | Fitur debug aktif di release | Tidak ada yang baru |
| 13 | SMS, kontak darurat, kartu share | Tidak disentuh |

Threat model di [11-SECURITY-RULES](../../../core/11-SECURITY-RULES.md) §E sudah memuat file tempat. Sisa risiko: GitHub tahu provinsi mana yang diunduh,
sama seperti paket peta.

## 8. Penyimpangan dari spesifikasi / RULE-EXCEPTION
- RULE-EXCEPTION di `MapEngine.kt`: semua error saat membaca nama ditangkap (`TooGenericExceptionCaught`), supaya peta tetap terbuka. `CancellationException` tetap diteruskan.
- Tanpa test otomatis untuk perbaikan tata letak di BUGS no. 5, 8, dan 9: versi Espresso yang dipakai tidak jalan di Android 17. Semuanya diperiksa dengan mata.
- Atas pilihan pemilik (2026-12-26), langkah `/code-review` terpisah tidak dijalankan. Gantinya satu review akhir seluruh branch.

## 9. Risiko & bug yang diketahui
- Sedang dan Lengkap tersendat di emulator, jadi hanya aktif bila dipilih pengguna. Angkanya di [EVALUATION](EVALUATION.md#pengukuran-akhir-data-dan-build-akhir).
- File tempat yang isinya rusak tetapi headernya utuh menyembunyikan nama tempat di daerah itu, juga saat online. Peta, nama jalan, dan nama daerah tetap tampil.
  Unduhan diperiksa SHA-256, jadi ini hanya terjadi bila file rusak setelah tersimpan. Hapus dan unduh lagi provinsinya untuk memperbaiki.
- Diperbaiki di [T27.8](../T27.8-jarak-dan-peta-kosong/REPORT.md): ride 0,00 km bila GPS melaporkan kecepatan 0 (no. 6), dan peta semua ride tanpa ride terbuka di laut dekat Afrika (no. 11).
  Semua temuan ada di [BUGS.md](BUGS.md).

### Review
- Tiap bagian direview sendiri, lalu satu review atas seluruh branch (2026-12-27): tidak ada temuan berat atau penting, siap digabungkan.
  Review kedua (`/code-review`) dilewati atas pilihan pemilik supaya lebih cepat.
- Dicatat untuk nanti: peta yang sudah terbuka baru menampilkan nama setelah dibuka ulang bila unduhan selesai saat peta terbuka; kartu tawaran
  yang hilang karena tema atau koneksi berganti baru muncul lagi setelah aplikasi dibuka ulang; empat perbaikan tampilan tidak punya test otomatis;
  periksa ulang provinsi yang bertumpuk setiap kali MapLibre diperbarui; coba pembaruan dari 0.12.0 sekali sebelum rilis.

### Belum diverifikasi
HP asli, HP 2-3 GB, pemakaian baterai nyata, pemasangan versi ini di atas 0.12.0 (keadaannya ditiru dengan menghapus file tempatnya), TalkBack, dan ke-38
file satu per satu di aplikasi (yang dicoba DKI Jakarta dan Papua Selatan, ditambah Banten dan Jawa Barat di aplikasi ukur).

## 10. Cara menguji (untuk pemilik proyek)
1. Buka Peta offline. Provinsi yang petanya sudah ada menawarkan "Nama tempat belum diunduh". Unduh; petanya tidak ikut diunduh lagi.
2. Nyalakan mode pesawat, buka Buat rute atau halaman peta saat ride. Nama tempat tetap tampil.
3. Buka Setelan → Peta → Detail peta, pilih tingkat lain, lalu lihat lagi petanya.
4. Hapus provinsi itu. Pertanyaannya menyebut nama tempat ikut dihapus.
