# NOVIA HOME V4.5.2 - NETWORK STABILITY EDITION

## Isi paket
- `NOVIA_HOME_V4_5.ino` — entry point (`setup()` dan `loop()`).
- `NOVIA_Config.h` — library, konfigurasi Blynk/hardware/network, variabel global, deklarasi fungsi.
- `NOVIA_Core.h` — watchdog, kontrol relay, sinkronisasi tombol fisik dan Blynk.
- `NOVIA_Automation.h` — timer, jadwal harian, mode AUTO/MANUAL, NTP, statistik.
- `NOVIA_Network.h` — penyimpanan WiFi/AP, koneksi dan reconnect WiFi/Blynk.
- `NOVIA_Dashboard.h` — HTML/CSS/JavaScript dashboard.
- `NOVIA_Web.h` — API, kontrol akses klien AP/LAN, WiFi scanner, konfigurasi runtime Template ID/Name/Auth Token Blynk, telemetri ESP32, dan routing web.

## Cara membuka
1. Ekstrak ZIP.
2. Pastikan semua file berada dalam satu folder bernama `NOVIA_HOME_V4_5`.
3. Buka `NOVIA_HOME_V4_5.ino` dari Arduino IDE/ArduinoDroid.
4. Pilih board ESP32 Dev Module / ESP32 DevKit V1.
5. Pasang library yang dipakai source: Blynk, ESP32 core (WiFi/WebServer/Preferences), serta dependensi bawaan ESP32.
6. Tidak perlu mengisi Template ID/Name/Auth Token di source. Setelah firmware pertama kali di-upload, buka tab **Sistem → Koneksi Blynk IoT** dan isi Template ID, Template Name, serta Device Auth Token dari satu Device pada Blynk Console. Ketiganya disimpan di NVS masing-masing ESP32 dan dapat diganti tanpa compile ulang.
7. Hubungkan HP ke AP NOVIA HOME (default awal mengikuti nilai `DEFAULT_AP_SSID` / `DEFAULT_AP_PASS` di `NOVIA_Config.h`).
8. Buka Chrome/browser secara manual, lalu ketik `http://192.168.4.1/` untuk membuka dashboard.
9. Dari dashboard, ubah SSID dan password AP. Password wajib 8-63 karakter. ESP32 akan menyimpan konfigurasi lalu restart; sambungkan HP ke SSID baru.
10. Compile terlebih dahulu, baru upload.

## Hardware sesuai source
Relay ACTIVE LOW (sesuai `NOVIA_Config.h`):
- CH1 GPIO23
- CH2 GPIO22
- CH3 GPIO21
- CH4 GPIO19

Tombol INPUT_PULLUP:
- CH1 GPIO32
- CH2 GPIO33
- CH3 GPIO25
- CH4 GPIO26

Blynk:
- V0=CH1, V1=CH2, V2=CH3, V3=CH4

## Catatan refactor
- Pemisahan dilakukan dari file `NOVIA_HOME_V4_3_AUTOMATION.ino` yang diberikan pada percakapan ini.
- Alur dan implementasi fitur sumber dipertahankan saat dipisahkan ke beberapa header.
- Autentikasi PIN lokal dihapus. Dashboard dan API hanya menerima klien dari subnet SoftAP NOVIA HOME atau subnet LAN router yang sama dengan koneksi STA ESP32. Akses dari jaringan lain tetap ditolak.
- Kunci PIN lama (`authSalt` dan `authHash`) dibersihkan dari Preferences saat startup. Kredensial WiFi, AP, jadwal, timer, dan statistik tidak dihapus.
- Mode akses adalah browser biasa: tidak ada DNS wildcard, captive portal, pop-up Sign in to Wi-Fi, atau redirect otomatis. Buka `http://192.168.4.1/` secara manual dari browser setelah tersambung ke AP.
- SSID/password AP disimpan dengan Preferences/NVS pada key `ap_ssid` dan `ap_pass`. Kredensial WiFi router, jadwal, mode, dan statistik yang sudah ada tidak dihapus saat AP diubah. Restart/power-cycle biasa tidak menghapus data; hanya penghapusan NVS/factory erase yang mengembalikan default.
- Token Blynk lama tidak disertakan dalam paket hasil. Buat/regenerasi token di Blynk Console, lalu isi `BLYNK_AUTH_TOKEN` di `NOVIA_Config.h` sebelum compile. Ini mencegah token yang ada di arsip sumber ikut tersebar.
- Arduino CLI tidak tersedia pada lingkungan pemeriksaan ini, sehingga kompilasi firmware dan uji perangkat ESP32 fisik belum dapat diklaim.
- Jangan mengandalkan inisialisasi software saja untuk mencegah relay aktif saat boot; gunakan rangkaian bias/pull-up hardware yang sesuai agar input relay ACTIVE LOW tetap OFF saat boot dan pastikan rangkaian aman.


## Akses browser & pengaturan AP
- AP memakai IP lokal `192.168.4.1`; dashboard dibuka langsung melalui browser. Tidak ada DNS wildcard.
- Setelah perangkat tersambung ke AP NOVIA HOME, buka browser (misalnya Chrome) dan ketik `http://192.168.4.1/`. Dashboard tidak dibuka otomatis. Jika ponsel memperingatkan bahwa WiFi tidak memiliki internet, pilih opsi tetap terhubung / gunakan jaringan ini.
- Form Access Point di dashboard dapat mengubah SSID dan password. Setelah simpan, ESP32 restart dan ponsel harus menyambung ulang ke SSID baru.
- Akses browser dibatasi ke klien subnet AP atau LAN router yang sama. Tidak ada halaman login atau PIN.

## V4.5.2 — konektivitas dan stabilitas lokal
- Kontrol relay lokal melalui AP NOVIA tetap tersedia saat router/WiFi STA atau Blynk offline. Blynk/cloud memerlukan koneksi STA; tombol fisik dan dashboard lokal tidak.
- Reconnect STA dikelola satu tempat dengan jeda bertahap 5, 10, 20, 40, lalu maksimum 60 detik. Auto-reconnect internal WiFi dinonaktifkan agar tidak beradu dengan retry manager.
- WiFi sleep dinonaktifkan untuk mengutamakan latensi kontrol lokal (konsumsi daya sedikit lebih tinggi).
- Scanner diproses dari `loop()` dan hasilnya di-cache meski ponsel terputus sementara. Polling dashboard mencoba ulang gangguan sementara saat radio berpindah kanal. Durasi per kanal diturunkan dari 250 ms ke 120 ms.
- ESP32 DevKit V1 memakai relay ACTIVE LOW pada GPIO 23, 22, 21, 19 dan tombol INPUT_PULLUP pada GPIO 32, 33, 25, 26. README diselaraskan dengan konfigurasi firmware.
- Catatan: AP dan STA berbagi satu radio 2,4 GHz. Pemindaian WiFi tetap dapat menyebabkan jeda singkat koneksi ponsel ke AP; firmware tidak dapat menghilangkan batasan perangkat keras radio tunggal ini.

## Perbaikan WiFi Scanner (Scanner Rebuild)
- Memperbaiki bug JavaScript: pemanggilan `scanTimer` yang tidak pernah dideklarasikan membuat fungsi scan berhenti sebelum mengirim request.
- Scan tetap asynchronous pada mode AP+STA; handler tidak lagi mengganti mode radio saat HP sedang terhubung ke AP NOVIA.
- Hasil scan disimpan sementara dalam JSON agar dashboard dapat meminta ulang hasil jika respons HTTP pertama terputus.
- Dashboard menunggu radio menyelesaikan perpindahan kanal sebelum mulai mengambil status, lalu mencoba ulang jika koneksi AP terjeda.
- Request dashboard memiliki batas waktu sehingga tombol scan tidak tertahan selamanya.
- Timeout pemindaian ESP32 30 detik; durasi scan 250 ms per kanal.
- Serial Monitor menampilkan mode WiFi, status mulai, jumlah jaringan, SSID, RSSI, dan kanal (`[WIFI SCAN]`).
- ESP32 hanya dapat menemukan jaringan 2,4 GHz. Pada mode AP-only, AP dan scanner berbagi satu radio; koneksi HP dapat terjeda singkat selama pemindaian.


## Akses dashboard melalui router (STA)
- Saat HP/PC berada pada WiFi router yang sama dengan ESP32, buka alamat IP STA ESP32 yang diberikan router, misalnya `http://192.168.1.xxx/`.
- Alamat `http://192.168.4.1/` hanya dapat digunakan saat perangkat terhubung ke hotspot NOVIA HOME.
- IP STA ditampilkan di Serial Monitor setelah ESP32 berhasil tersambung ke router.


## V4.5 upgrade notes

- Removed the local PIN gate, PIN setup/login UI, session tokens, and authentication endpoints. Access is limited to the NOVIA SoftAP subnet and the connected home-router LAN; HTTP traffic is not encrypted.
- Legacy PIN keys are removed at startup without clearing other Preferences data.
- Existing NVS namespace and existing configuration keys are unchanged. New timer keys `tmR0`–`tmR3` (remaining seconds) and `tmX0`–`tmX3` (NTP expiry epoch) are additive.
- Timer OFF continues across ESP32 reboot using an NTP epoch deadline when time is available. Remaining time is checkpointed about once per minute. If NTP is unavailable for 90 seconds after boot, it safely falls back to the last saved remaining duration (power-off time is paused in this fallback mode). On expiry or manual clear, saved timer keys are removed.
- Existing relay startup safety remains unchanged: all relays initialize OFF. Schedule settings, WiFi credentials, AP credentials, usage statistics, Blynk, and physical buttons are retained.

Security note: dashboard access has no PIN and uses plain HTTP. Keep NOVIA HOME on a trusted AP/LAN, use a strong AP password, and do not expose TCP port 80 to the internet.


## R9.2 — Konfigurasi cloud dan monitoring dari dashboard
- Tab **Sistem** memuat konfigurasi WiFi router, konfigurasi Blynk IoT, dan telemetri lokal ESP32.
- SSID/password router dapat diubah dari dashboard; AP NOVIA tetap aktif dalam mode AP+STA.
- Device Auth Token Blynk dapat disimpan/diganti dari dashboard dan disimpan pada Preferences/NVS dengan key `blynk_token`. Token tidak pernah dikirim kembali pada endpoint status.
- Status Blynk, IP aktif, RSSI, kanal WiFi, jumlah klien AP, free heap, uptime, dan model chip tersedia melalui monitoring lokal.
- **Batasan:** `BLYNK_TEMPLATE_ID` dan `BLYNK_TEMPLATE_NAME` adalah metadata build-time Blynk. Keduanya harus ditetapkan sekali di `NOVIA_Config.h` sebelum firmware dikompilasi. Setelah itu, pergantian Device Auth Token untuk device/template yang sama tidak memerlukan edit atau compile ulang.
- Endpoint konfigurasi hanya menerima klien lokal yang lolos pemeriksaan subnet AP NOVIA atau LAN router.


## R9.3 — Pengelolaan kredensial dari dashboard
- Tab Sistem kini dapat menghapus konfigurasi SSID/password router dari NVS tanpa mematikan hotspot NOVIA.
- Tab Sistem dapat menghapus Device Auth Token Blynk dari NVS dan memutus koneksi Cloud.
- Kedua aksi meminta konfirmasi di browser dan hanya tersedia untuk klien lokal yang lolos pemeriksaan subnet.
- Template ID dan Template Name Blynk tetap perlu ditetapkan sekali saat build firmware; Device Auth Token dapat diganti/dihapus tanpa compile ulang.


## R10 — Multi-device single-template architecture
- Deploy the same firmware binary/source to each ESP32 using one shared Blynk Template ID/Name.
- Each ESP32 stores its own router SSID/password, Device Auth Token, and friendly device name in its own NVS.
- The dashboard exposes the local device name and immutable WiFi MAC address as its unique identifier.
- Each board's dashboard monitors that board locally; this is not a centralized cross-device cloud console.
- Template ID/Name remain compile-time Blynk metadata. Changing the shared template requires a firmware rebuild; changing per-device Auth Token does not.


## R10.1 — Universal Runtime Blynk Template
- Template ID dan Template Name tidak lagi dikunci di source sebagai satu proyek Blynk tetap. Tab Sistem meminta Template ID, Template Name, dan Device Auth Token untuk setiap ESP32.
- `BLYNK_TEMPLATE_ID` dipetakan ke buffer runtime yang diisi dari NVS sebelum koneksi Blynk. Ini memanfaatkan cara Blynk Arduino library mengirim `tmpl` pada paket device-info.
- Setiap board dapat menggunakan Template Blynk dan skin/dashboard Blynk yang berbeda, dengan satu firmware NOVIA HOME yang sama.
- Agar kontrol relay tetap sinkron tanpa pemetaan ulang, setiap Template harus mendefinisikan V0=CH1, V1=CH2, V2=CH3, V3=CH4.
- Kunci NVS baru: `blynk_tid` dan `blynk_tname`. Kunci `blynk_token` yang lama tetap dipakai.
- Unit lama yang sudah menyimpan token saja perlu memasukkan ulang Template ID dan Template Name di tab Sistem. NVS lain tidak dihapus.
- Lihat `R10_MULTI_DEVICE_NOTES.md` untuk detail arsitektur, syarat library, batasan, dan keamanan.
