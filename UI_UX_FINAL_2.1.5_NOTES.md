# NOVIA HOME 2.1.5 — UI/UX Final Correction

## Based on 2.1.4 Cloud Automation source

### Corrections
- Sidebar mode chip now follows the active destination: CLOUD when the Cloud page is selected, HTTPS for a remote-HTTPS device elsewhere, and LOKAL for local mode.
- Sidebar footer now uses matching labels: Mode Cloud Remote Aktif, Mode HTTPS Remote Aktif, or Mode Jaringan Lokal.
- This corrects the mismatch visible in the supplied screenshot where the Cloud page header was active while the sidebar still said LOKAL.
- Existing left-side hamburger position, sidebar navigation, Cloud API, relay controls, local automation, and Cloud automation logic are preserved.

### Version
- versionCode: 9
- versionName: 2.1.5

### Validation
- Source changes reviewed and ZIP integrity checked.
- Android Gradle build has not been run in this environment; install/test the generated APK from Android Studio or the project's GitHub Actions workflow before production use.
