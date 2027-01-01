# Changelog

## 1.2.5

- Log aktivitas (menggantikan Terbaru), disimpan sebagai `sortify<waktu>.log` di penyimpanan utama.
- Operasi salin/pindah berjalan dengan foreground service.
- Simpan balik dan impor file terbatas lewat root atau Shizuku.
- Perbaikan teks berbahasa Inggris.
- Edit dengan aplikasi lain, lalu simpan kembali ke berkas asli setelah konfirmasi.
- Terima berkas yang dibagikan dari aplikasi lain.
- Opsi Ganti saat nama sudah ada.

## 1.2.0

### Ditambahkan
- Salin dan pindah folder, termasuk folder terbatas lewat root atau Shizuku.
- Hapus permanen folder beserta isinya, dengan peringatan konfirmasi dan daftar item yang gagal.
- Progres, tombol Batal, dan ringkasan hasil saat salin dan pindah.
- Pilihan Lewati atau Simpan keduanya saat nama sudah ada, serta alasan gagal untuk tujuan tak bisa ditulis atau ruang penuh.
- Pratinjau media mengikuti audio focus; item hilang ditandai.
- Matriks kepatuhan PRD di `docs/PRD_COMPLIANCE.md`.

### Diperbaiki
- Salin dan pindah lewat root dan Shizuku tidak lagi menimpa tujuan dan memakai berkas sementara.
- Salin file besar lewat root tidak lagi dihentikan setelah 15 detik.

## 1.1.0

### Ditambahkan
- Rak drag and drop melayang untuk menyeret file ke aplikasi atau situs lain.
- Favorit, Terbaru, dan Sampah dengan pemulihan.
- Editor teks: Simpan sebagai dan deteksi perubahan dari luar.
- Pratinjau audio menampilkan judul, artis, album, dan sampul.
- Indikator persen saat menghapus dan memulihkan.

### Diperbaiki
- Salin file lewat berkas sementara, tanpa menimpa tujuan.
- Ganti nama file di folder yang sama tidak lagi salin lalu hapus.

### Masalah yang diketahui
- Folder belum bisa diseret beserta strukturnya. Lihat [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md).

## 1.0.0
Rilis publik pertama.
- Penataan file dengan pratinjau, riwayat, dan urungkan.
- Pengelola file, pencarian, editor teks, arsip, konversi, analisis, dan automasi.
- Akses opsional lewat Shizuku atau root.
