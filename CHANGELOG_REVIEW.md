# NOVIA HOME Android — Review / Correction

## Changes made

1. Replaced the permanently visible left navigation rail with a hamburger-controlled overlay drawer.
2. Added dim scrim, tap-outside close, Android Back close, horizontal expand/collapse animation, and auto-close after selecting a route/device.
3. Connected the device manager UI to `UniversalRepository`; active device, endpoint, and API key now drive the actual `NoviaApi` instance instead of being isolated UI state.
4. Persisted device list and active device selection. Editing a device preserves its ID and updates the active connection.
5. Added encrypted SharedPreferences storage via Android Keystore and one-time migration from the previous plain `novia_universal` preference file.
6. Normalized local addresses to HTTP and public domains to HTTPS; public HTTP URLs are upgraded to HTTPS.
7. Added `Authorization: Bearer` and `X-API-Key` headers to every API request when a key exists.
8. Disabled automatic redirects so credentials are not forwarded to another host; improved timeout and HTTP error messages.
9. Reconstructed the truncated `RemoteDeviceDialog` source, which previously ended mid-expression and could not compile.
10. Updated project documentation and app version to 1.1.0.

## Known security boundary

The supplied firmware's `requireLocalClient()` checks whether the TCP peer is inside the ESP32 AP/LAN subnet. It does **not** validate `Authorization` or `X-API-Key`. Therefore, the Android header alone does not create API authentication. For remote access, put an authentication layer in front of the Tunnel. The current app is compatible with an API gateway/Cloudflare Worker that validates `X-API-Key`. Direct Cloudflare Access Service Token authentication is not yet supported because the app does not send `CF-Access-Client-Id` and `CF-Access-Client-Secret`. Do not expose the ESP32 web server directly to the internet. Direct firmware token validation remains a separate firmware change.

## Validation status

- ZIP/source structure inspected.
- Kotlin delimiter balance checked; no unmatched braces or parentheses found.
- A standalone Kotlin parse attempt found no syntax/"expecting" errors, but cannot resolve Android/Compose dependencies.
- Full Gradle/Android build was not run because Gradle and Android SDK are not installed in this execution environment.
- No live ESP32, HTTPS certificate, Cloudflare Tunnel, or API gateway was available for runtime tests.


## NOVIA HOME 2.1.4 — UI/UX refinement
- Memindahkan tombol hamburger ke sisi kiri header agar navigasi lebih mudah dijangkau.
- Memperbesar area sentuh tombol menu menjadi 36dp dan ikon menjadi 18dp.
- Mempertahankan sidebar dari sisi kiri, animasi buka/tutup, serta perilaku menutup otomatis setelah memilih menu.
- Tidak mengubah jalur API, autentikasi Cloud, relay, timer, maupun schedule dari versi 2.1.3.


## 2.2.0 — Mobile UI/UX and stability
- Improved default typography and separated header/body font scaling.
- Added persistent 90–130% fine adjustment for header and body text.
- Preserved five selectable coordinated color themes and compact/comfortable card density.
- Increased top-bar spacing and refresh touch target.
- Slowed background polling and rate-limited health diagnostics to reduce network/API load.
- Gradle build not executed in the current environment; see UI_UX_2.2.0_NOTES.md.
