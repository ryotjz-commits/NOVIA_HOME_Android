# NOVIA HOME Android 2.2.0 — UI/UX & Stability Update

## Mobile usability
- Increased baseline typography for headers, titles, body copy, and labels. The previous global type scale made secondary text too small on phones.
- Header typography and body typography now have independent persistent controls (90–130%).
- Body text presets are Normal, Nyaman, and Besar; both sliders support fine adjustment.
- Increased top-bar spacing and refresh-button touch target.
- Kept compact/comfortable card density as a user preference.

## Flexible appearance
- Retained five coordinated theme palettes: Midnight, Slate, Ocean Light, Nature, and Champagne.
- Theme, header size, body size, and card density are saved in app preferences and restored after restart.

## Performance and stability
- Reduced background status polling frequency from every 4 seconds to every 5 seconds.
- Health diagnostics are refreshed at most once every 30 seconds during background polling instead of on every status cycle.
- Existing manual refresh still requests current state and health diagnostics.
- Existing API timeouts, redirect protections, authentication handling, and device/network logic are preserved.

## Version
- versionCode: 10
- versionName: 2.2.0

## Validation
- Source edits and ZIP integrity checked.
- A Gradle build was not run in this environment because the project does not include Gradle Wrapper and a Gradle executable is unavailable. Build and test with Android Studio or GitHub Actions before installing on the device.
