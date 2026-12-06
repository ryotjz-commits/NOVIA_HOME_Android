# NOVIA HOME Universal v2 — Fix compile error

The GitHub Actions errors shown in the build log are caused by mixing two different implementations of `EspDevice`:

- `DeviceModels.kt` from the earlier Universal Stage 1 patch defines `EspDevice` with `DeviceProtocol` and `createdAt`.
- `UniversalModels.kt` in this full v2 project defines `EspDevice` with `protocol: String` and `isDefault`.

These classes have the same package and class name, so Kotlin reports a redeclaration. The `MainActivity.kt` and `UniversalModels.kt` errors that follow are consequences of the conflicting model definitions.

## Required repository update

Use this v2 project as a complete replacement, not as files merged on top of the old repository. In particular, remove these three Stage 1 files if they are still present in GitHub:

- `app/src/main/java/com/noviahome/app/DeviceModels.kt`
- `app/src/main/java/com/noviahome/app/DeviceRepository.kt`
- `app/src/main/java/com/noviahome/app/DeviceManager.kt`

Keep `UniversalModels.kt`; it is the model/repository implementation used by this v2 `MainActivity.kt`.

No firmware change is required. No Gradle dependency change is required for this correction.
