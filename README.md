# Sortify Aurora

Pengelola dan penata file untuk **Android 11 ke atas**. Seluruh pemrosesan file dilakukan langsung di perangkat.

> [!WARNING]
> Engine 7-Zip versi **16.02** yang dibundel memiliki kerentanan keamanan yang telah diketahui. Jangan membuka arsip dari sumber yang tidak tepercaya. Detail selengkapnya tersedia di [SECURITY.md](SECURITY.md).

## Unduh

- **APK resmi:** [GitHub Releases](https://github.com/chr1sjoe/SortifyAurora/releases)
- **Orion Store:**

<p align="center">
  <a href="https://rookieenough.github.io/Orion-Data/app/?id=sortifyaurora">
    <img
      src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png"
      alt="Dapatkan Sortify Aurora di Orion Store"
      width="190"
    />
  </a>
</p>

## Fitur

- **Organisasi file** — menata file ke folder berdasarkan jenisnya, dengan pilihan salin atau pindah, pratinjau, riwayat, dan fitur urungkan.
- **Manajemen file** — menjelajah, mencari, mengganti nama, menyalin, memindahkan, dan menghapus file.
- **Editor teks** — mengedit teks UTF-8 hingga 512 KB serta membuat file `.txt` dan `.md`.
- **Arsip** — membuat ZIP (opsional AES-256) dan 7z, serta membaca RAR, 7z, TAR, dan ISO.
- **Konversi** — mengonversi gambar, audio, video, dan PDF.
- **Analisis dan automasi** — menganalisis file duplikat dan rusak, serta menjalankan automasi folder terjadwal.
- **Akses lanjutan** — dukungan opsional untuk Shizuku atau root.
- **Rak, Favorit, Sampah** — drag and drop melayang dan pemulihan file. Lihat [batasan](docs/KNOWN_ISSUES.md).
- **Integrasi aplikasi lain** — edit file di aplikasi lain lalu simpan kembali, dan terima file yang dibagikan.
- **Log aktivitas** — tampilan seperti console, juga disimpan sebagai `sortify<waktu>.log`.

## Screenshot
<table>
  <tr>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/1bcce194-9726-4dcd-8498-898c1b2d649f">
        <img src="https://github.com/user-attachments/assets/1bcce194-9726-4dcd-8498-898c1b2d649f" alt="Beranda Sortify Aurora — ringkasan penyimpanan dan file terbaru" width="100%" />
      </a>
      <strong>Beranda</strong>
    </td>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/1e09f310-90b2-4f0b-96b3-8412ef5a1483">
        <img src="https://github.com/user-attachments/assets/1e09f310-90b2-4f0b-96b3-8412ef5a1483" alt="Pengelola file — daftar folder dan navigasi penyimpanan" width="100%" />
      </a>
      <strong>Pengelola File</strong>
    </td>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/4e28af50-e6af-4aa9-aced-482422d96c53">
        <img src="https://github.com/user-attachments/assets/4e28af50-e6af-4aa9-aced-482422d96c53" alt="Organisasi file — pemilihan folder sumber" width="100%" />
      </a>
      <strong>Organisasi File</strong>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/ee997c5a-9186-45c8-91f5-1086f958e274">
        <img src="https://github.com/user-attachments/assets/ee997c5a-9186-45c8-91f5-1086f958e274" alt="Organisasi file — ringkasan operasi dan pratinjau folder" width="100%" />
      </a>
      <strong>Pratinjau Organisasi</strong>
    </td>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/409ddc80-2a08-4e96-b51e-28dc068d04ae">
        <img src="https://github.com/user-attachments/assets/409ddc80-2a08-4e96-b51e-28dc068d04ae" alt="Konversi file — pemilihan file dan folder tujuan" width="100%" />
      </a>
      <strong>Konversi File</strong>
    </td>
    <td align="center" width="33%">
      <a href="https://github.com/user-attachments/assets/1e831e39-201c-46bd-8074-e89136cef241">
        <img src="https://github.com/user-attachments/assets/1e831e39-201c-46bd-8074-e89136cef241" alt="Pengaturan — bahasa, tampilan, izin penyimpanan, dan performa" width="100%" />
      </a>
      <strong>Pengaturan</strong>
    </td>
  </tr>
</table>

## Persyaratan

- Android 11 (API 30) atau lebih baru.
- APK tersedia untuk arsitektur `arm64-v8a`, `armeabi-v7a`, dan `x86_64`.
- Izin **Akses semua file** diperlukan untuk pengelolaan file secara langsung.
- Izin **Tampil di atas aplikasi lain** (opsional) untuk rak melayang.

## Catatan keamanan

- Operasi **Pindahkan** dan **Hapus** dapat mengubah atau menghilangkan data. Cadangkan data penting sebelum menggunakannya.
- Engine 7-Zip 16.02 memiliki kerentanan keamanan yang telah diketahui. Baca [SECURITY.md](SECURITY.md) sebelum menggunakan fitur arsip.

## Build dari source

### Persyaratan build

- JDK 17
- Android SDK 35
- Gradle sesuai versi yang ditentukan dalam `gradle/wrapper/gradle-wrapper.properties`

### Perintah

```bash
gradle assembleFullDebug
gradle testFullDebugUnitTest
```

## Lisensi

Hak cipta © 2026 **chr1sjoe**.

Kode sumber dilisensikan di bawah [Apache License 2.0](LICENSE). Ikon aplikasi (kucing) dan folder `branding/` **tidak termasuk** dalam lisensi tersebut.

Lisensi dan pemberitahuan komponen pihak ketiga tersedia di [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
