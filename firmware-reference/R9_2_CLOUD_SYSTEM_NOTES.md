# NOVIA HOME V4.5 R9.2 — Cloud & System

## Added
- Runtime Blynk Device Auth Token editor in System tab.
- NVS persistence in namespace `novia`, key `blynk_token`.
- Blynk reconnect after token update without firmware rebuild.
- Local ESP32 telemetry: WiFi/Blynk state, IP, RSSI, channel, AP clients, free heap, uptime, chip model.
- Existing router WiFi editor and asynchronous scan remain in System tab.

## Compatibility
- Existing NVS keys `ssid`, `pass`, `ap_ssid`, `ap_pass`, automation and timer keys are unchanged.
- AP+STA mode is preserved.
- Relay logic, pin mapping, Blynk virtual pins V0-V3 and dashboard tabs are unchanged.
- `BLYNK_TEMPLATE_ID` and `BLYNK_TEMPLATE_NAME` remain compile-time metadata and must be correct before building firmware. The device Auth Token is now runtime-configurable.

## Validation
- Inline dashboard JavaScript syntax checked with Node.js.
- ZIP archive integrity checked.
- Hardware build and live ESP32/Blynk connection test still required.
