# NOVIA HOME 2.1.3 — Cloud Automation

## Android changes
- Added Local / Cloud selector in the Automation page.
- Local automation remains routed to the existing `NoviaApi` / ESP32 endpoints.
- Cloud automation uses the encrypted session token saved by the Cloud login page.
- Cloud timer and schedule calls use the existing Worker endpoints:
  - `GET /api/timers`, `POST /api/timer`
  - `GET /api/schedules`, `POST /api/schedule`
- Timer values are minutes (0 cancels; maximum 10080).
- Schedule is daily for all seven days (`weekday_mask=127`) and uses Asia/Jakarta as configured by the Worker.

## Required Cloudflare setup
The Worker source already contains timer/schedule handlers and a `scheduled()` handler. Cloud automation will NOT execute in the background until its D1 database and Cron Trigger are configured.

1. Create or select a Cloudflare D1 database for automation.
2. Execute `cloud-automation-schema.sql` against that D1 database.
3. Bind that database to the Worker with binding name `DB`.
4. Keep the existing `AUTH_DB` binding unchanged; it is used for authentication.
5. Add a Cron Trigger of `* * * * *` (every minute) to the Worker. This invokes `scheduled()` to process timers and daily schedules.
6. Keep existing secrets/bindings such as `BLYNK_AUTH_TOKEN` and `BLYNK_BASE_URL` unchanged.
7. Deploy the Worker after verifying the configuration.

If using `wrangler.toml` / `wrangler.jsonc`, merge the D1 binding and cron trigger into the existing configuration. Do not replace the current Worker configuration with a sample, and do not paste secrets into source control.

## Behavior / limitations
- Timer: when the selected channel's deadline expires, the Worker writes OFF to the corresponding Blynk virtual pin and removes the timer row.
- Schedule: one daily ON/OFF pair per channel; all seven days are selected in this UI. The Worker timezone constant is `Asia/Jakarta`.
- The Android UI can save/read Cloud automation while logged in. The phone does not need to remain online for execution after configuration.
- Background execution depends on Cloudflare Cron Trigger, D1 binding/schema, Blynk availability, and the ESP32 being online.
- The UI reports configured automation; verify execution using a safe low-risk test load before relying on it.

## Verification performed
- `node --check` on the included Worker reference.
- ZIP integrity check.
- Android/Gradle compilation and live Worker/D1/Blynk execution were not available in this environment; build and test on the target project/device before replacing the installed app.
