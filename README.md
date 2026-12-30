# Sortify Aurora

Pengelola dan penata file untuk Android 11 ke atas. Semua pemrosesan dilakukan di perangkat.

> **Peringatan keamanan:** engine 7-Zip 16.02 yang dibundel memiliki celah yang sudah diketahui. Jangan membuka arsip dari sumber yang tidak Anda percayai.

Unduh APK resmi di [halaman Releases](https://github.com/chr1sjoe/SortifyAurora/releases).

[![Get it on Orion Store](https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png)](https://rookieenough.github.io/Orion-Data/app/?id=sortifyaurora)

## Fitur
- Menata file ke folder menurut jenisnya (salin atau pindah), dengan pratinjau, riwayat, dan urungkan.
- Menjelajah, mencari, mengganti nama, menyalin, memindah, dan menghapus file.
- Editor teks UTF-8 (hingga 512 KB) dan pembuatan file txt atau md.
- Membuat ZIP (opsional AES-256) dan 7z. Membaca RAR, 7z, TAR, dan ISO.
- Konversi gambar, audio, video, dan PDF.
- Analisis duplikat dan file rusak, serta automasi folder terjadwal.
- Akses lanjutan opsional lewat Shizuku atau root.

## Screenshot
<img width="719" height="1523" alt="175560" src="https://github.com/user-attachments/assets/1e831e39-201c-46bd-8074-e89136cef241" />
<img width="719" height="1521" alt="175559" src="https://github.com/user-attachments/assets/409ddc80-2a08-4e96-b51e-28dc068d04ae" />
<img width="719" height="1523" alt="175558" src="https://github.com/user-attachments/assets/ee997c5a-9186-45c8-91f5-1086f958e274" />
<img width="719" height="1522" alt="175557" src="https://github.com/user-attachments/assets/4e28af50-e6af-4aa9-aced-482422d96c53" />
<img width="719" height="1518" alt="175556" src="https://github.com/user-attachments/assets/1e09f310-90b2-4f0b-96b3-8412ef5a1483" />
<img width="719" height="1519" alt="175555" src="https://github.com/user-attachments/assets/1bcce194-9726-4dcd-8498-898c1b2d649f" />



## Persyaratan
- Android 11 (API 30) ke atas. APK tersedia untuk arm64-v8a, armeabi-v7a, dan x86_64.
- Izin "Akses semua file" untuk pengelolaan file langsung.

## Peringatan
- Mode Pindahkan dan hapus mengubah data Anda. Cadangkan data penting lebih dulu.
- Engine 7-Zip yang dibundel (16.02) memiliki celah keamanan yang sudah diketahui. Lihat [SECURITY.md](SECURITY.md).

## Build
Butuh JDK 17, Android SDK 35, dan Gradle sesuai `gradle/wrapper/gradle-wrapper.properties`.

    gradle assembleFullDebug
    gradle testFullDebugUnitTest

## Lisensi
Copyright 2026 chr1sjoe. Kode sumber berlisensi [Apache License 2.0](LICENSE). Ikon aplikasi (kucing) dan folder `branding/` tidak termasuk lisensi tersebut. Lisensi pihak ketiga ada di [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
