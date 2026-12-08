# sirkursus-desktop
# sirkursus-desktop
# sirkursus-desktop

## UAS II - Fitur Kuitansi Jasper Per Pembayaran
- Halaman Transaksi Pembayaran: pilih satu baris pada JTable, klik **Cetak Kuitansi**.
- `PembayaranFrame` -> `ReportService.showKuitansiPembayaran(id)` -> parameter `P_ID_PEMBAYARAN` -> `kuitansi_pembayaran.jrxml`.
- Query report memakai `WHERE pb.id_pembayaran = $P{P_ID_PEMBAYARAN}` sehingga hanya satu pembayaran yang tercetak.
- `PembayaranDAO.findById(int)` dipakai untuk memastikan data ada sebelum report dibuka.
- File `.jasper` otomatis dikompilasi dari `.jrxml` saat pertama dibuka (atau jalankan `report.ReportCompiler`).

## UAS I - Profil Saya
- Menu Profil > Profil Saya (`view.ProfilFrame`): ubah nama lengkap, email, no HP, foto profil, dan ganti password.
- Akses data lewat `UserDAO` (findProfile, updateProfile, updateFoto, changePassword); kolom `users.nama_lengkap`, `email`, `no_hp`, `foto_profil` sudah ada di database.
