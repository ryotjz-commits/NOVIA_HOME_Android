# NOVIA HOME 2.1.1 — UI/UX Refresh

## Perubahan tampilan
- Halaman Cloud menggunakan bahasa visual yang sama dengan dashboard lokal.
- Kontrol Cloud memakai komponen kartu relay yang sama (`SmoothRelayTile`) dengan animasi status ON/OFF.
- Header Cloud dirapikan dengan status akun, status ESP32, dan koneksi HTTPS.
- Login Cloud memiliki tombol tampil/sembunyikan password dan indikator proses.
- Bagian koneksi remote dirapikan menjadi informasi gateway, transport, status perangkat, dan interval pembaruan.
- Radius kartu, jarak antar elemen, dan tipografi diselaraskan agar lebih bersih dan mudah dibaca.
- Logika API, autentikasi, penyimpanan sesi terenkripsi, kontrol relay, dan mode lokal AP/Router dipertahankan.

## Versi
- versionCode: 5
- versionName: 2.1.1

## Verifikasi
Source ZIP diuji integritas arsipnya. Build Android dan uji perangkat belum dijalankan di lingkungan ini; lakukan Gradle Sync, Make Project, lalu uji mode AP, Router, dan Cloud sebelum dipakai sebagai rilis produksi.
