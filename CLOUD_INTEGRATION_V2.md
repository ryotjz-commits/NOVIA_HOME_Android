# NOVIA HOME Android 2.0 — Cloud API integration layer

Cloudflare Worker base URL:
`https://novia-home-api.ryo-tjz.workers.dev`

This update adds `NoviaCloudApi.kt`, a dedicated HTTPS/JSON client for the existing Worker contract. It supports login, session validation/logout, status, relay control, timers and schedules. It deliberately does not reuse the ESP32 form-encoded REST client.

## Worker contract used
- `POST /api/auth/login` JSON `{username,password}` → `{token, expires_at, user}`
- `GET /api/auth/me` with `Authorization: Bearer <session>`
- `POST /api/auth/logout`
- `GET /api/status`
- `POST /api/control` JSON `{channel:0..3,value:0|1}`
- `GET /api/timers`, `POST /api/timer` JSON `{channel,minutes}`
- `GET /api/schedules`, `POST /api/schedule` JSON `{channel,enabled,on_time,off_time,weekday_mask,name}`

## Security notes
- The Android app must store the returned session token in Android Keystore-backed encrypted preferences, never store the Blynk device token in the APK.
- Do not embed `NOVIA_SETUP_SECRET`, D1 credentials, or Blynk credentials in Android resources/source.
- The Worker currently restricts browser CORS to the GitHub Pages origin. Native Android HTTP clients are not governed by browser CORS; Worker-side authentication remains mandatory.

## Integration boundary
The existing `NoviaApi` and AP/Router firmware calls are unchanged. `NoviaCloudApi` is intentionally a separate transport so a later UI mode switch can route Cloud operations without accidentally sending Worker JSON to the ESP32 or local form data to Cloudflare.
