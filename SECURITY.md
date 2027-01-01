# Kebijakan Keamanan

## Melaporkan celah
Gunakan "Report a vulnerability" pada tab Security repositori ini. Jangan membuka Issue publik untuk celah keamanan.

## Versi yang didukung
Hanya rilis terbaru.

## Risiko yang diketahui
- Engine 7-Zip 16.02 memiliki celah pada decoder RAR, ZIP, dan 7z yang diperbaiki di versi 7-Zip lebih baru. Jangan membuka arsip dari sumber yang tidak tepercaya.
- Log aktivitas di akar penyimpanan memuat nama dan lokasi file dan dapat dibaca aplikasi lain yang punya akses penyimpanan.
- Sortify menerima file dari aplikasi lain (`ACTION_SEND`). Isi file tidak tepercaya; jangan membuka atau mengekstrak file dari sumber yang tidak Anda kenal.
- "Edit dengan…" mengizinkan aplikasi editor pilihan Anda menulis ke salinan file. Periksa sebelum menyimpan kembali.
- Hapus permanen dan opsi Ganti di folder terbatas tidak bisa dibatalkan.
- Akses root dan Shizuku memberi kemampuan yang dapat merusak data. Berikan hanya bila Anda memahami akibatnya.
