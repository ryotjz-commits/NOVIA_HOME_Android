# NOVIA HOME Android 2.4.0 — Modern Smart Home Dashboard

## UI/UX
- Reworked the top app bar with a compact NOVIA identity block, connection indicator, quick Light/Dark switch, and refresh action.
- Added a home hero banner with smart-living message and ESP32 active-device summary.
- Reorganized the home page into a clear hero, room-control heading, relay/mode/network summary, device cards, and telemetry.
- Redesigned relay cards as spacious two-column mobile tiles with large pastel device icon areas, native switches, readable device names, virtual pin/GPIO details, and clear ON/OFF state.
- Increased spacing and corner radii for touch-friendly use on phones.
- Kept device cards within a fixed two-row grid sized to avoid clipping in the home list.

## Preserved
- Existing custom theme editor, palette overrides, font scaling, and density preference.
- Relay commands, manual/auto mode, device configuration, local Wi-Fi binding, cloud mode, Blynk/API integration, monitoring, timer, and schedule logic.
- Existing five built-in palettes and persisted preferences.

## Version
- versionCode: 12
- versionName: 2.4.0

## Validation
- Source-level structure and ZIP integrity checked.
- Gradle/Android compilation was not run in this environment; build and device testing are still required before replacing the installed stable build.
