# Bug & temuan — T30.1 sampai T30.4 Backup Google Drive

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Database rusak atau penyimpanan habis membuat app crash setiap dibuka. | Tinjauan kode | fixed | Menjadi pesan di layar backup. Diuji dengan database yang sungguh dirusak. |
| 2 | "Semua ride aman" tetap tampil setelah folder di Drive dihapus. | Tinjauan kode | fixed | Backup otomatis memeriksa file terakhir, paling sering sekali sehari. |
| 3 | Pembuatan arsip terus berjalan setelah ride dimulai. | Tinjauan kode | fixed | Salinan, pemeriksaan, dan penguncian berhenti di tengah. |
| 4 | Backup yang gagal diulang penuh setiap app dibuka. | Tinjauan kode | fixed | Menunggu 10 menit, kecuali ada ride baru. Ruang Drive dicek sebelum arsip dibuat. |
| 5 | Memutuskan akun tidak menghentikan unggahan yang berjalan. | Tinjauan kode | fixed | Unggahan berhenti. |
| 6 | Salinan pengaman sebelum restore tidak bisa dipakai, dan restore yang gagal menimpanya. | Tinjauan kode | fixed | Tombol "Batalkan restore terakhir"; salinan baru disimpan setelah backup terbaca. |
| 7 | File yang rusak di jalan bisa tertinggal di Drive dan dihitung sebagai backup baik. | Tinjauan kode | fixed | Dihapus dulu sebelum backup berikutnya. |
| 8 | Membuka file yang sudah hilang membuat crash. | Tinjauan kode | fixed | Menjadi pesan. |
| 9 | Kebijakan privasi tidak menyebut tanda acak HP. | Tinjauan kode | fixed | Ditambahkan, juga di halaman publik. |
| 10 | Pesan "kata sandi salah" tetap tampil setelah berhasil, judul restore keliru, pesan offline kurang pas. | Emulator | fixed | Teks diperbaiki. |
| 11 | App lain mungkin bisa membuka layar restore lewat tautan internal navigasi. | Tinjauan kode | open | Belum dibuktikan. Restore tetap butuh dua kali konfirmasi. |
