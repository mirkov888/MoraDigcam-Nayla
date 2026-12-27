# Rencana Fase 30 — Backup otomatis Google Drive

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 30 — Backup otomatis Google Drive

**Hasil/tujuan:** Backup terenkripsi (pola sama Fase 2) otomatis terjadwal ke Google Drive pengguna sendiri — pelengkap backup ke file manual yang sudah ada.
**Status saat dokumen ini dibuat:** Selesai (5/5)

**Catatan fase:** Dependency baru (Google Drive API / Credential Manager untuk sign-in) wajib evaluasi SUP-07 + persetujuan pemilik (DEP-02). File tetap dienkripsi sebelum diunggah (pola sama backup lokal Fase 2) — Google Drive hanya jadi lokasi penyimpanan, bukan penerima data mentah.

**Rancangan:** [DESIGN.md](DESIGN.md) · **Rencana kerja:** [PLAN.md](PLAN.md)

## Daftar task (draf awal, disempurnakan saat fase dimulai)
- [x] T30.0 Pembuktian Google Drive dan evaluasi komponen (tabel SUP-07), disetujui pemilik 2026-12-27.
- [x] T30.1 Hubungkan akun, kata sandi, dan penyimpanan kunci.
- [x] T30.2 Backup otomatis saat app hidup, status, kegagalan, dan kartu Beranda.
- [x] T30.3 Restore dari backup Google Drive.
- [x] T30.4 Dokumen privasi, panduan, dan uji menyeluruh.

## DoD
Backup terenkripsi berjalan otomatis terjadwal ke Google Drive pengguna sendiri; restore dari backup tersebut berhasil memulihkan data ride.
