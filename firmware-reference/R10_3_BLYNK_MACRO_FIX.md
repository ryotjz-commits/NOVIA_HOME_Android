# NOVIA HOME R10.3 - Blynk macro compile fix

## Cause
The previous R10.2 mapped `BLYNK_TEMPLATE_ID` to a runtime `char[]`. In the installed Blynk library, `BLYNK_FIRMWARE_TYPE` defaults to `BLYNK_TEMPLATE_ID`, and `BLYNK_PARAM_KV` concatenates that value into a compile-time string literal. A runtime buffer cannot be concatenated this way, causing the `expected ',' or ';' before blynkTemplateIdRuntime` error.

## Fix
`NOVIA_Config.h` now defines `BLYNK_FIRMWARE_TYPE` as the fixed literal `"NOVIA_HOME_UNIVERSAL"` before including `BlynkSimpleEsp32.h`. `BLYNK_TEMPLATE_ID` remains mapped to `blynkTemplateIdRuntime`; the current Blynk `sendInfo()` implementation reads it as `const char*` and adds it to the dynamic device-info payload (`tmpl`). This preserves the intended runtime Template ID selection without using a variable in compile-time string concatenation.

`BLYNK_TEMPLATE_NAME` remains defined for the library's required configuration check and is stored locally by NOVIA HOME.

## Verification
- Source-level macro ordering inspected.
- Confirmed from the Blynk library source that `BLYNK_FIRMWARE_TYPE` is used in the static profile while `BLYNK_TEMPLATE_ID` is separately added to the dynamic profile.
- ZIP integrity checked.
- ArduinoDroid / ESP32 compilation and live Blynk connection still require testing on the user's device.
