# NOVIA HOME V4.5 — Dashboard Sync R9

- Dashboard visual layer diselaraskan dengan GitHub R8: seluruh CSS dan JavaScript dibundel ke `NOVIA_Dashboard.h`.
- Hero SVG light/dark disematkan sebagai data URI agar tidak membutuhkan file asset terpisah di ESP32.
- Dashboard menggunakan API native firmware: GET `/api/state`, POST `/api/set`, `/api/timer`, dan `/api/schedule` dengan form-urlencoded.
- PIN/Worker API tidak dipakai untuk kontrol lokal ESP32.
- Otomasi jadwal yang ditampilkan mengikuti kemampuan firmware saat ini: jadwal harian; pilihan weekday tidak didukung firmware dan dinonaktifkan secara visual.
- GPS pada origin HTTP ESP32 dapat diblokir browser; status HTTPS tetap dijelaskan oleh UI asal.
- Service worker/PWA registration tidak dibundel karena dashboard disajikan langsung dari ESP32 dan bukan hosting HTTPS.

Validasi: delimiter raw string diperiksa. Belum diklaim sebagai hasil kompilasi Arduino atau uji perangkat fisik.

## R9.1 — Konfigurasi WiFi pada tab Sistem
- Ditambahkan panel konfigurasi WiFi router pada tab **Sistem**: status koneksi, SSID tersimpan, IP router, dan RSSI.
- Pengguna dapat memindai jaringan, memilih SSID, memasukkan password, lalu menyimpan dan menghubungkan ESP32.
- Menambahkan endpoint lokal GET `/api/wifi/config`; endpoint POST `/savewifi` kini mengembalikan JSON agar dashboard dapat menampilkan hasil tanpa berpindah halaman.
- Validasi SSID 1–32 karakter dan password 8–63 karakter; password kosong diizinkan untuk jaringan terbuka. Password tidak pernah dikirim kembali ke dashboard.
- Kredensial tetap menggunakan Preferences/NVS namespace `novia` dengan key lama `ssid` dan `pass`; tidak mengubah key maupun format data yang sudah ada.
- Mode `WIFI_AP_STA` dan NOVIA SoftAP tetap dipertahankan saat konfigurasi router diganti.
- Validasi statis: keseimbangan delimiter seluruh file sumber dan sintaks lima blok JavaScript inline lolos pemeriksaan. Belum diklaim sebagai hasil kompilasi Arduino atau uji perangkat fisik.
