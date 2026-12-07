# NOVIA HOME Android 2.1.0 – Cloud integration

## Added
- Dedicated Cloud destination in the existing navigation sidebar.
- Cloud login against `https://novia-home-api.ryo-tjz.workers.dev`.
- Session token stored with AndroidX EncryptedSharedPreferences (Android Keystore-backed MasterKey).
- Session validation on app entry and logout/re-authentication on expired sessions.
- Cloud status polling on the Cloud page and relay controls for V0–V3.
- Cloud route does not call the local ESP32 polling loop; AP and Router screens continue using the existing local API.
- Android app version 2.1.0 / versionCode 4.

## Worker compatibility
This Android client matches the supplied Worker routes and payloads:
- `POST /api/auth/login` JSON `{username,password}`
- `GET /api/auth/me` with `Authorization: Bearer <session>`
- `POST /api/auth/logout`
- `GET /api/status`
- `POST /api/control` JSON `{channel:0..3,value:0|1}`

Worker routes for timers and schedules are retained in `NoviaCloudApi.kt`; this release does not yet expose their Cloud UI. Existing local timer/schedule UI continues to use the ESP32 API.

## First-time setup
1. Deploy the supplied Worker with its existing D1 `AUTH_DB` binding and Blynk secrets configured in Cloudflare.
2. Create the first account once using the Worker setup endpoint and the `NOVIA_SETUP_SECRET` configured privately in Cloudflare. Do not put that secret in Android source or share it in chat.
3. Sign in from the Cloud page using the account username/password.
4. Do not use the Blynk device token as the app password.

## Build
Open this folder in Android Studio (JDK 17, Android Gradle Plugin 8.7.3, Gradle 8.9+ recommended) and build `app` > `assembleDebug`.

## Verification status
Source-level integration only. This environment did not have Android SDK/Gradle build tools available, so no APK build or physical-device/Worker end-to-end test is claimed. Verify login, status and each relay on a safe low-voltage test setup before connecting any mains-powered loads. Mains wiring must be handled by a qualified adult/electrician.
