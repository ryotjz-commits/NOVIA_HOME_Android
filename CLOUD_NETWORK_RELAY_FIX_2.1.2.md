# NOVIA HOME 2.1.2 — Cloud Network & Relay Grid Fix

## Perbaikan utama
- Saat masuk halaman Cloud, aplikasi melepas `bindProcessToNetwork(Wi-Fi)` agar koneksi HTTPS Worker memakai jaringan default Android (termasuk data seluler).
- Saat keluar dari Cloud ke halaman lokal, pengikatan Wi-Fi lokal dipulihkan untuk menjaga akses ESP32 pada jaringan AP/Router. Callback Wi-Fi dan `onResume` tidak lagi memaksa Wi-Fi ketika halaman Cloud aktif.
- Error lokal yang tertinggal dibersihkan saat masuk halaman Cloud agar pesan `ENONET` lokal tidak menutupi status Cloud.
- Relay Cloud menggunakan `LazyVerticalGrid` dua kolom seperti halaman lokal. Sebelumnya setiap tile `fillMaxWidth()` ditempatkan langsung di dalam `Row`, sehingga tile kedua terdorong keluar dan CH 2 serta CH 4 tidak terlihat.
- Empat channel V0–V3 tetap dipetakan ke CH 1–4.

## Kompatibilitas dan uji
- versionCode: 6
- versionName: 2.1.2
- minSdk 29 (Android 10), targetSdk 35, Java 17.
- Source telah diperbarui dan arsip ZIP akan diperiksa integritasnya. Build Gradle dan pengujian perangkat belum dapat dijalankan di lingkungan ini.

## Uji perangkat yang disarankan
1. Hubungkan HP ke Wi-Fi rumah, buka Cloud, pastikan login dan empat relay tampil.
2. Matikan Wi-Fi dan aktifkan data seluler, masuk ulang ke halaman Cloud dan uji login/status.
3. Uji CH 1, CH 2, CH 3, CH 4 satu per satu dengan perangkat/output aman dan pengawasan orang dewasa.
4. Kembali ke mode lokal AP/Router dan pastikan koneksi lokal tetap berfungsi.
