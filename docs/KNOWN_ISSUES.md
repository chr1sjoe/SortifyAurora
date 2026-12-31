# Masalah yang diketahui (1.1.0)

## Folder belum bisa diseret beserta strukturnya

**Masalah.** Pengguna ingin menyeret folder dari rak ke situs web, dengan folder dan isinya tetap utuh.

**Dampak.** Folder bisa masuk rak, tetapi saat diseret muncul pesan bahwa folder belum didukung.

**Penyebab.** Drag antar aplikasi Android membagikan daftar URI, bukan pohon folder. Kami belum menemukan cara agar browser menerima strukturnya lewat drag.

**Ditolak.** Kompresi ke ZIP atau arsip lain, dan meratakan isi folder menjadi file lepas.

**Jalan sementara.** Di situs yang punya tombol pilih folder, gunakan pemilih file sistem pada Chrome Android versi baru. Situs yang hanya punya area drop belum terbantu.

**Status.** Ditunda, solusi masih dicari.

## Batasan lain
- Rak tidak menerima file yang di-drop dari aplikasi lain.
- Dukungan drop bergantung pada aplikasi atau situs tujuan.
- File di `Android/data` dan `Android/obb` tidak bisa masuk Sampah.
- Favorit dan Terbaru tidak mengikuti file yang dipindahkan.
