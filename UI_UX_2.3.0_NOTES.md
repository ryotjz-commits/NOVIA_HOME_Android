# NOVIA HOME Android 2.3.0 — Custom Theme Editor

## Custom appearance
- Added a live custom color editor in the Tampilan page.
- Users can override primary/accent, secondary accent, app background, card/surface, and primary and secondary text colors.
- Color input accepts six-digit HEX values, with or without the leading `#`.
- Valid values apply immediately and are persisted in the existing app preferences.
- Empty a color field to fall back to the selected palette's default for that color.
- Added a theme preview and a one-tap reset for all custom color overrides.
- Existing five palettes remain available; custom overrides are shared across palettes until reset or cleared individually.

## Existing controls retained
- Independent header and body typography scales (90–130%).
- Compact/comfortable card density preference.
- Existing five coordinated palettes.

## Stability and compatibility
- No changes to ESP32, Blynk, Cloudflare API, relay, network, timer, or schedule request logic.
- Custom colors are stored using the app's existing `SharedPreferences` namespace.
- Invalid/incomplete HEX input is not applied or persisted.
- Existing settings are preserved when upgrading; new custom color keys default to the selected palette.

## Version
- versionCode: 11
- versionName: 2.3.0

## Validation
- ZIP integrity and source structure checked.
- Gradle compilation was not run in this environment (Gradle executable and wrapper are not available). Build with Android Studio or the repository GitHub Actions workflow before distributing an APK.
