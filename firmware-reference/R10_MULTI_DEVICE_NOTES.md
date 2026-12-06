# NOVIA HOME V4.5 R10.1 — Universal Runtime Blynk Configuration

## Arsitektur yang dituju
- Satu firmware NOVIA HOME dapat dipasang pada ESP32 baru yang masing-masing terhubung ke proyek/Template Blynk berbeda.
- Setiap ESP32 menyimpan Template ID, Template Name, Device Auth Token, nama perangkat, SSID, dan password router pada NVS lokal board itu sendiri.
- Template ID tidak lagi dikunci sebagai string literal build-time pada sketch. `BLYNK_TEMPLATE_ID` dipetakan ke buffer karakter runtime yang diisi dari NVS sebelum Blynk dikonfigurasi.
- Implementasi mengikuti jalur `BlynkApi<Proto>::sendInfo()` pada Blynk Arduino library, yang membaca `BLYNK_TEMPLATE_ID` sebagai `const char*` ketika mengirim informasi perangkat. Dengan demikian nilai macro dapat berupa pointer/buffer runtime.
- Template Name disimpan sebagai metadata lokal dashboard. Protokol device-info Blynk memakai Template ID (`tmpl`) untuk memilih template.
- Penggantian Template ID/Name/Auth Token dari tab Sistem memutus sesi lama, memperbarui buffer runtime, menyimpan nilai ke NVS, memanggil ulang `Blynk.config()`, lalu antre reconnect otomatis.
- Tidak perlu compile ulang untuk berpindah ke Template Blynk lain selama versi Blynk Arduino library yang dipakai mempertahankan implementasi `sendInfo()` tersebut.

## Konfigurasi per perangkat
Tab Sistem menyediakan tiga input wajib:
1. Blynk Template ID (awalan `TMPL`).
2. Blynk Template Name.
3. Device Auth Token yang diterbitkan untuk device pada Template tersebut.

Setiap ESP32 perlu dibuat sebagai Device di Blynk Console dan menggunakan token milik Device itu. Token tidak pernah dikirim kembali oleh endpoint status.

## Datastream / Virtual Pin
Untuk mempertahankan perilaku relay NOVIA HOME tanpa pemetaan tambahan, setiap Template Blynk yang dipakai harus menyediakan Virtual Pin yang sama:
- V0 = Relay CH1
- V1 = Relay CH2
- V2 = Relay CH3
- V3 = Relay CH4

Template boleh berbeda nama, dashboard/skin, dan pengaturan lain. Namun datastream V0-V3 harus kompatibel dengan firmware ini.

## NVS
Kunci baru:
- `blynk_tid` — Template ID
- `blynk_tname` — Template Name

Kunci lama dipertahankan:
- `blynk_token` — Device Auth Token
- `ssid`, `pass` — WiFi router
- `ap_ssid`, `ap_pass` — NOVIA AP
- seluruh kunci timer, schedule, mode, dan statistik

Tidak ada factory reset atau penghapusan NVS saat upgrade. Unit yang sebelumnya hanya menyimpan token perlu melengkapi Template ID dan Template Name di tab Sistem.

## Batasan dan keamanan
- Satu firmware tetap melayani satu ESP32. Nilai konfigurasi tidak dibagi antar-board.
- Template ID dan Auth Token harus berasal dari satu Device/Template pair yang valid di Blynk Console.
- Template Name disimpan dan ditampilkan lokal; Template ID yang mengikat device ke Template Blynk.
- Token disimpan di Preferences/NVS tanpa enkripsi aplikasi. Dashboard lokal memakai HTTP; gunakan AP/LAN tepercaya dan password AP yang kuat. Jangan buka port dashboard ke internet.
- Ini bukan dashboard pusat yang menggabungkan banyak ESP32. Setiap unit mengelola koneksi Blynk-nya sendiri.

## Validasi paket
- Pemeriksaan sintaks seluruh inline JavaScript dashboard: lulus.
- Pemeriksaan struktur source dan route API: lulus.
- Integritas ZIP: diperiksa setelah pengemasan.
- Arduino CLI tidak tersedia di lingkungan ini; kompilasi Arduino dan uji koneksi ESP32 fisik belum dapat diklaim.
