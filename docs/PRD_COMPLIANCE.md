# Kepatuhan PRD (v1.1.0–v1.2.x)

Status berdasarkan pembacaan kode dan test unit, per 1 Januari 2027. "Sebagian" dan "Belum" tidak boleh dianggap selesai.

| Butir | Status | Catatan |
|---|---|---|
| FR-01.01 terima file dari sumber | Sebagian | Hanya dari Berkas Sortify |
| FR-01.02 drag dari aplikasi lain | Belum | |
| FR-01.03 drag ke aplikasi lain | Terpenuhi | File saja, bergantung pada tujuan |
| FR-01.04 pindah antar folder lewat drag | Belum | Tersedia lewat tombol Pindahkan |
| FR-01.05 salin dan pindah | Sebagian | Tidak lewat rak |
| FR-01.06 antrean banyak file | Terpenuhi | |
| FR-01.07 umpan balik tujuan tidak valid | Sebagian | Ringkasan hasil; drop ke aplikasi lain tidak dipantau |
| FR-01.08 integritas saat batal/gagal | Sebagian | Akses langsung; root/Shizuku tidak bisa dibatalkan di tengah item |
| FR-01.09 progres | Sebagian | Root/Shizuku hanya per item |
| FR-01.10 nama ganda | Terpenuhi | Pilihan Lewati atau Simpan keduanya |
| FR-02 editor teks | Sebagian | UTF-8, maks. 512 KB |
| FR-03 pratinjau musik | Sebagian | Audio focus ditangani pemutar; belum diuji di perangkat |
| FR-04 favorit | Sebagian | Item hilang ditandai di daftar; pindah lewat Sampah tidak memperbarui daftar |
| FR-05 terbaru | Diganti | Diganti Log aktivitas atas keputusan pemilik produk |
| FR-06 sampah | Sebagian | Bentrok saat pulihkan diberi nama baru |
| 1.2 cari di Android/data dan obb | Belum diverifikasi | |
| 1.2 penemuan paket | Belum | OQ-11 terbuka |
| 1.2 salin/pindah folder terbatas | Sebagian | Belum diuji di perangkat dengan root |
| 1.2 hapus rekursif | Sebagian | Daftar gagal maksimal 50 per folder untuk root/Shizuku |
| 1.2 simpan balik (ACTION_EDIT) | Sebagian | Bergantung pada aplikasi editor; belum diuji di perangkat |
| Impor (ACTION_SEND) | Sebagian | Hanya ke penyimpanan dengan akses langsung |
| 8.5 layanan terputus | Belum diuji | |

## Acceptance criteria 6.1 D
| Butir | Status |
|---|---|
| 1–4 antrean: tambah, ciutkan, hapus item | Terpenuhi |
| 5 salin dan pindah | Lewat tombol, bukan rak |
| 6 nama ganda eksplisit | Terpenuhi |
| 7 akses ditolak jelas | Sebagian (root/Shizuku hanya "gagal") |
| 8 tidak melaporkan sukses palsu | Belum diuji di perangkat |
| 9 file besar tidak membekukan UI | Belum diuji performa |
| 10 pindah gagal tidak kehilangan sumber | Diuji unit untuk akses langsung |

## Bagian 7 dan 9
- Model data 7.1/7.2 tidak dibuat sebagai entitas; PRD menyebutnya konseptual.
- Metrik 9.1–9.3 belum diukur dan tidak ada analitik.

## Keputusan yang belum dikonfirmasi
- OQ-03: format, batas ukuran, dan fitur editor.
- OQ-04: Sampah memakai folder `.SortifyTrash` per volume.

## Definition of Done yang belum dipenuhi
- Uji performa dan regresi.
- Uji root dan Shizuku secara terpisah di perangkat.
- Operasi belum bertahan jika proses aplikasi dihentikan.
