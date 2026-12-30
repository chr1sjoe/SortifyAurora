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
<img width="719" height="1522" alt="173014" src="https://github.com/user-attachments/assets/1d562996-77d4-4eff-8f94-8c35c658157f" />
<img width="719" height="1523" alt="173013" src="https://github.com/user-attachments/assets/eb3fb20e-84ae-4381-a8ac-78697295b66f" />
<img width="719" height="1521" alt="173121" src="https://github.com/user-attachments/assets/e4bc0cbc-642d-4638-9111-4bed5079682c" />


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
