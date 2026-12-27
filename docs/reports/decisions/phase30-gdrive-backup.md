# Keputusan — Fase 30 Backup otomatis Google Drive

Indeks: [../DECISIONS.md](../DECISIONS.md) · Rencana: [../../phase/phase30-gdrive-backup/PHASE-PLAN.md](../../phase/phase30-gdrive-backup/PHASE-PLAN.md)

| # | Tanggal | Task | Keputusan | Alternatif | Alasan | Oleh |
|---|---|---|---|---|---|---|
| D-279 | 2026-12-26 | T30.0 | Backup lewat akun Google yang dihubungkan, izin hanya `drive.file`. Backup manual ke file tetap ada. | Satu file di Drive yang dipilih pengguna; backup bawaan Android | Sekali ketuk, beberapa versi, restore dari daftar | Pemilik |
| D-280 | 2026-12-26 | T30.0 | Kunci backup (turunan kata sandi) disimpan di HP, dienkripsi Android Keystore. Pengecualian SEC-BK-02. Kata sandinya sendiri tidak disimpan. | Tanya kata sandi tiap backup | Tanpa ini backup tidak bisa otomatis | Pemilik |
| D-281 | 2026-12-27 | T30.0 | Tambah `play-services-auth` 22.0.0. Dua komponen login lamanya dibuang dari manifest. | Tidak ada: Google tidak mendukung cara lain di Android | +0,24 MB, tanpa izin Android baru, tanpa CVE tercatat | Pemilik |
| D-282 | 2026-12-27 | T30.0 | Halaman depan dan kebijakan privasi di GitHub Pages (`gh-pages`). Verifikasi nama dan logo ditunda. | Domain sendiri (berbayar) | Google mewajibkan halamannya; verifikasi tidak wajib untuk `drive.file` | Pemilik |
| D-283 | 2026-12-27 | T30.1 | Status, kunci, dan tanda HP disimpan di satu file di `noBackupFilesDir`, di luar database. Hanya kuncinya yang dienkripsi Keystore, jadi kunci yang tidak terbaca tidak ikut memutus akun. | Tabel `settings` | Database ikut di backup, jadi HP lain akan mewarisi tanda HP dan statusnya | Agent |
| D-284 | 2026-12-27 | T30.2 | Hasil backup hanya dicatat bila akun dan kunci masih sama dengan saat mulai. | Menghentikan unggahan saat kata sandi diganti | Tanpa ini, file dengan kata sandi lama dianggap backup terbaru | Agent |
| D-285 | 2026-12-27 | T30.3 | "Sudah punya backup?" ada di setiap halaman perkenalan, sebelum izin dan profil diisi. | Langkah tersendiri di onboarding | Pengguna HP baru tidak perlu mengisi data yang akan diganti | Agent |
| D-286 | 2026-12-27 | T30.2 | Setelah gagal, backup otomatis menunggu 10 menit. File terakhir di Drive diperiksa paling sering sekali sehari. | Mencoba dan memeriksa setiap app dibuka | Hemat baterai di HP low-end | Agent |
| D-287 | 2026-12-27 | T30.3 | Salinan pengaman sebelum restore bisa dibuka lewat "Batalkan restore terakhir". | Hanya disimpan, tanpa tombol | Tanpa tombol, salinannya tidak berguna bagi pengguna | Agent |
