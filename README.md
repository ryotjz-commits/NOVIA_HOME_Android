# NOVIA HOME — Native Android

Android Studio project (Kotlin + Jetpack Compose) for the NOVIA HOME ESP32 firmware supplied as `NOVIA_HOME_V4_5_2_3_AP_LOCAL_CONTROL_FIX.zip`.

- **Application:** NOVIA HOME
- **Minimum Android:** 10 (API 29)
- **Theme:** follows the Android system light/dark setting
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Network:** direct HTTP requests to the existing ESP32 local API
- **Firmware:** unchanged; original uploaded firmware files are copied into `firmware-reference/` for reference only.

## Open and build

1. Extract this ZIP.
2. Open the `NOVIA_HOME_Android` folder in Android Studio (Hedgehog or newer; current stable recommended).
3. Allow Gradle sync and install the Android SDK Platform 35 if prompted.
4. Connect an Android device with USB debugging enabled, or start an emulator.
5. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
6. The debug APK is normally generated at `app/build/outputs/apk/debug/app-debug.apk`.

This source delivery does not include a prebuilt APK or Gradle wrapper JAR. Android Studio will resolve the declared Gradle/Android Gradle Plugin versions during sync. A successful build on a local Android Studio installation is still required before installing on the phone.

## First connection

1. Power the ESP32.
2. Connect the phone to the NOVIA HOME access point. The firmware's default AP address is `192.168.4.1`.
3. If Android warns that the Wi-Fi has no internet, choose the option to remain connected to that network. Keep mobile data from taking over the route if the phone offers that choice.
4. Open NOVIA HOME. The default address is `http://192.168.4.1`.
5. In router/STA mode, enter the ESP32's current LAN IP in the Wi-Fi page and tap **Gunakan alamat ini**.

The app does not silently change the phone's Wi-Fi network. Android 10+ requires user-approved network selection; connect to the ESP32 AP in Android Wi-Fi settings first.

## Firmware API mapping

The application calls only routes already registered in `NOVIA_Web.h`:

| App function | Existing firmware endpoint | Method / parameters |
|---|---|---|
| Read relay + automation state | `/api/state` | GET |
| Set relay | `/api/set` | POST `ch=1..4`, `state=0|1` |
| Set AUTO/MANUAL | `/api/mode` | POST `mode=AUTO|MANUAL` |
| Set/cancel timer | `/api/timer` | POST `ch`, `minutes=0..1440` |
| Daily schedule | `/api/schedule` | POST `ch`, `enabled=0|1`, `on`, `off` (minutes after midnight) |
| System monitoring | `/api/system/health` | GET |
| Read/save router Wi-Fi | `/api/wifi/config`, `/savewifi` | GET / POST `ssid`, `pass` |
| Forget router credentials | `/api/wifi/forget` | POST |
| Scan Wi-Fi | `/api/scan`, `/api/scan/status` | GET |
| Device identity | `/api/device/config` | GET / POST `name` |
| Blynk config | `/api/blynk/config`, `/api/blynk/clear` | GET / POST; clear POST |
| Configure AP | `/saveap` | POST `ssid`, `pass` (ESP32 restarts) |

State fields used by the app are sourced from the firmware JSON: `channels`, `mode`, `timers`, `usageSeconds`, `scheduleEnabled`, `scheduleOn`, `scheduleOff`, `wifi`, `blynk`, `ip`, and `apSSID`. System monitoring reads `wifiConnected`, `blynkConnected`, `blynkConfigured`, `rssi`, `wifiChannel`, `apClients`, `freeHeap`, `uptimeSeconds`, `chipModel`, `deviceName`, and `mac`.

## Notes / limitations to validate on hardware

- The app intentionally uses the current local HTTP API; it does not add routes or modify the ESP32 firmware.
- Cleartext HTTP is enabled because the supplied firmware exposes an HTTP server on the local network. Use only on trusted local Wi-Fi; do not expose the ESP32 web server directly to the public internet.
- Wi-Fi scanning temporarily changes the ESP32's shared 2.4 GHz radio channel; the supplied firmware already documents that clients may briefly pause during scans.
- `/saveap` causes the ESP32 to restart. Reconnect the phone to the new AP credentials and update the address if needed.
- Timer and schedule behavior is executed by the ESP32 firmware. The app only configures and displays the values returned by the API.
- Firmware routes enforce local-client access. The Android device must be on the ESP32 AP or the same trusted LAN.
- The source currently implements the app screens and API operations; real-device testing is needed to validate Android vendor Wi-Fi behavior, ESP32 response timing, and all configuration flows.

## Build APK langsung dari HP (tanpa Android Studio)

Proyek ini menyertakan workflow GitHub Actions di `.github/workflows/build-apk.yml`.

1. Dari browser HP, masuk atau buat akun GitHub.
2. Buat repository baru, misalnya `novia-home-android`.
3. Upload seluruh isi folder `NOVIA_HOME_Android` ke repository tersebut (pastikan folder `.github/workflows` ikut terunggah).
4. Buka tab **Actions** pada repository dan pilih **Build NOVIA HOME APK**.
5. Tekan **Run workflow**. Tunggu proses selesai.
6. Buka hasil run yang berstatus sukses, lalu unduh artifact **NOVIA-HOME-debug-apk**.
7. Ekstrak artifact ZIP dan instal `app-debug.apk` di HP. Android mungkin meminta izin instal aplikasi dari sumber tersebut.

Catatan: ini menghasilkan APK debug untuk pengujian, bukan APK rilis bertanda tangan. Build cloud pertama tetap harus dijalankan untuk memastikan seluruh source berhasil dikompilasi.

## Perubahan UI dan koneksi (drawer + remote endpoint)

- Tombol hamburger di TopBar membuka drawer overlay dengan animasi horizontal, scrim redup, dan penutupan melalui sentuhan scrim atau tombol Back Android.
- Menu dan daftar perangkat berada dalam drawer; pemilihan menu/perangkat otomatis menutup drawer.
- Daftar perangkat, endpoint, pilihan perangkat aktif, dan API key disimpan melalui `UniversalRepository`. Preferensi universal memakai `EncryptedSharedPreferences` berbasis Android Keystore; data lama dimigrasikan dari preferensi biasa saat pertama dibuka.
- Endpoint berupa IP/host lokal (contoh `192.168.4.1`, `192.168.1.20`) menggunakan HTTP. Domain publik otomatis menggunakan HTTPS. Domain publik dengan HTTP akan dinormalisasi ke HTTPS.
- Setiap request membawa `Authorization: Bearer <API_KEY>` dan `X-API-Key: <API_KEY>` jika API Key diisi. Redirect HTTP tidak diikuti agar header rahasia tidak diteruskan ke host lain.

### Peringatan keamanan remote yang wajib dibaca

Salinan firmware pada `firmware-reference/` **belum mengimplementasikan validasi `Authorization` atau `X-API-Key`**. Firmware membatasi akses berdasarkan jaringan lokal, tetapi itu bukan autentikasi API. Karena itu, mengisi API Key di aplikasi saja tidak mengamankan ESP32: header tersebut baru berguna bila reverse proxy/API gateway atau firmware benar-benar memvalidasinya.

Untuk akses jarak jauh, pilihan yang disarankan adalah Cloudflare Tunnel menuju jaringan rumah ditambah lapisan autentikasi. Cara paling sesuai dengan aplikasi saat ini adalah API gateway/Cloudflare Worker yang memvalidasi `X-API-Key` sebelum meneruskan request ke ESP32. Cloudflare Access Service Token secara langsung belum didukung oleh aplikasi ini karena aplikasi belum mengirim header `CF-Access-Client-Id` dan `CF-Access-Client-Secret`; dukungan itu perlu ditambahkan terpisah jika ingin memakai Service Auth Access. Jangan melakukan port-forward langsung ke web server ESP32 dan jangan menganggap DuckDNS/HTTPS saja sebagai autentikasi. Sertifikat HTTPS melindungi transport, bukan hak akses.

Jika ingin autentikasi langsung di ESP32 tanpa gateway, firmware juga harus dimodifikasi: semua endpoint kontrol maupun konfigurasi harus memeriksa token sebelum menjalankan handler, token harus disimpan aman di NVS, dan request tanpa token/yang salah harus ditolak. Source Android ini tidak mengklaim firmware sudah melakukan hal tersebut.

### Pengujian yang masih diperlukan

Build APK perlu dijalankan melalui Android Studio atau workflow GitHub Actions. Setelah build, uji drawer di layar kecil dan besar, rotasi layar, tombol Back, tambah/edit/hapus perangkat, pergantian endpoint, sertifikat HTTPS valid, token salah (401/403), koneksi LAN, dan koneksi melalui gateway remote. Pengujian runtime ke ESP32 dan gateway belum dapat dilakukan hanya dari pemeriksaan source.
