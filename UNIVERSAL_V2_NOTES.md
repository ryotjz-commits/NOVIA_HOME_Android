# NOVIA HOME Universal v2.0.0

## What changed
- Added a local multi-device registry (name, base URL, protocol identifier).
- Added per-device dashboard component configuration stored locally on Android.
- Added responsive dashboard cards with manual up/down ordering.
- Added component types: relay, temperature, humidity, dimmer, power, servo, motor, and generic.
- Kept the existing NOVIA REST API client and its legacy endpoints for relay, timer, schedule, Wi-Fi, AP, health, and Blynk configuration.
- Kept the four existing themes, fullscreen behavior, Android 10 minimum, app identity, launcher assets, and Wi-Fi binding behavior.
- Migrates the previously saved single-device base URL and theme from the old `novia` preferences when the new device list is first initialized.
- No firmware-reference files were changed.

## Important compatibility boundary
The NOVIA REST adapter currently operates the existing NOVIA HOME V4.5 firmware. The extra dashboard component types can be added and saved, but temperature/humidity/power/dimmer/servo/motor widgets do not yet have live readings or controls because the supplied firmware API does not define those endpoints. They show an adapter-required state rather than sending guessed commands.

The protocol selector currently exposes NOVIA REST only. MQTT and generic third-party ESP adapters need a defined message schema, endpoint map, or MQTT topic/payload contract before they can safely control hardware.

Multiple devices on the same reachable LAN can be registered and selected. A phone generally cannot communicate with multiple isolated ESP access-point networks simultaneously; switching between separate AP networks may require changing the phone's Wi-Fi connection.

## Build
The repository's GitHub Actions workflow remains the build path:
1. Push the extracted project to the repository's `main` branch, or run the workflow manually.
2. Wait for **Build NOVIA HOME APK** to finish.
3. Download the `NOVIA-HOME-debug-apk` artifact.

The build was not executed in this editing environment because no Gradle executable or Gradle wrapper is included in the supplied archive. GitHub Actions performs the actual Android build.
