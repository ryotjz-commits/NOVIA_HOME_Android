# NOVIA HOME V4.5 R9.3 — System Management

## R9.2 capabilities retained
- Router WiFi scan, save, connect, status and RSSI.
- Runtime Blynk Device Auth Token configuration persisted in NVS.
- Live ESP32 diagnostics: IP, RSSI, channel, AP clients, free heap, uptime and chip model.
- Existing relay, automation, timer, schedule, AP+STA and NVS keys retained.

## R9.3 additions
- Dashboard action to forget router SSID/password from NVS without stopping the NOVIA SoftAP.
- Dashboard action to clear the Blynk Auth Token from NVS and disconnect Blynk.
- Both actions are POST endpoints and use the existing local-subnet access guard.
- Confirmation prompts prevent accidental credential removal.

## Important boundary
BLYNK_TEMPLATE_ID and BLYNK_TEMPLATE_NAME remain build-time metadata required by the installed Blynk library. They must be set correctly once before firmware compilation. After that, the device Auth Token can be changed or cleared from the dashboard without recompiling.

## Validation
ZIP integrity and inline JavaScript syntax should be checked before deployment. No claim of hardware/Arduino compilation is made; test on ESP32 DevKit V1 before relying on the changes.
