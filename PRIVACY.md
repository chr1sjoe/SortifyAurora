# Kebijakan Privasi Sortify Aurora

Berlaku sejak 1 Januari 2027.

- Aplikasi tidak memiliki akun, iklan, atau analitik, dan aplikasi tidak meminta izin INTERNET, sehingga tidak mengirim data lewat jaringan.
- Nama, lokasi, dan isi file diproses di perangkat. Indeks, riwayat operasi, dan pengaturan disimpan di penyimpanan aplikasi.
- Aplikasi menulis log aktivitas ke `sortify<tanggal-jam>.log` di akar penyimpanan utama (maksimal 10 berkas). Log memuat nama dan lokasi file, operasi, laporan crash, versi Android, dan model perangkat. Aplikasi lain yang punya akses penyimpanan dapat membacanya. Log tidak dikirim otomatis; periksa isinya sebelum membagikannya.
- Bila log tidak bisa ditulis saat crash, laporan disimpan di folder Download.
- Izin "Akses semua file" dipakai untuk mengelola file. Izin notifikasi dipakai untuk progres dan automasi. Komponen Android yang dipakai aplikasi dapat menambahkan izin sistem sendiri.
- Izin "Tampil di atas aplikasi lain" dipakai untuk antrean melayang. File hanya dibagikan ke aplikasi tujuan saat Anda menyeretnya ke sana.
- Shizuku dan root hanya dipakai setelah Anda memberi izin.
- "Edit dengan…" memberi aplikasi editor akses baca dan tulis ke salinan file di cache Sortify. Aplikasi tersebut mengikuti kebijakan privasinya sendiri.
- File yang dibagikan ke Sortify hanya disimpan ke folder yang Anda pilih.
- Foreground service dipakai saat salin atau pindah agar operasi tidak mudah dihentikan sistem.
- Menghapus aplikasi menghapus data internalnya. File yang Anda kelola, folder `.SortifyTrash`, log, dan laporan crash di Download tetap ada.

Pertanyaan dapat diajukan lewat halaman Issues repositori ini. Jangan cantumkan data pribadi.
