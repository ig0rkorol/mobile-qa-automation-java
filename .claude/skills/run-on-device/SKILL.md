---
name: run-on-device
description: Run this suite on a specific Android emulator or a physical phone and leave the device exactly as it was. Use when the user asks to run the tests "on my device", on a given emulator/API level, or to reproduce a CI failure locally.
---

# Run on an emulator or a physical device

## 1. Pick and inspect the device

```bash
adb devices
adb -s <serial> shell getprop ro.product.model
adb -s <serial> shell getprop ro.build.version.release
adb -s <serial> shell cmd uimode night
```
Note model, Android version and **theme** (dark theme changes results — BUG-7). Screen must be on and unlocked.

## 2. Save the settings the run may touch (physical devices)

```bash
for k in window_animation_scale transition_animation_scale animator_duration_scale stay_on_while_plugged_in wifi_on mobile_data; do echo "$k=$(adb -s <serial> shell settings get global $k)"; done
adb -s <serial> shell settings get system accelerometer_rotation
adb -s <serial> shell settings get system user_rotation
```
Then keep the screen on while plugged in: `adb -s <serial> shell svc power stayon usb`.

## 3. Run

```bash
ANDROID_SERIAL=<serial> ./scripts/run_tests.sh
```
~4–5 min; run it in the background. Scenarios restore rotation, network and theme themselves (`Hooks.restoreDevice`).

## 4. Restore and verify

- `adb -s <serial> shell svc power stayon false` and any setting that differs from step 2 (`settings put …`; use `settings delete global <key>` where it was `null`).
- Re-read the settings and compare with step 2 before reporting.
- The app and Appium helper apps (`io.appium.settings`, `io.appium.uiautomator2.server*`) stay installed — mention it.

## 5. Report

Device + Android version + theme, the gate summary (`GATE PASS/FAIL`, passed/failed, known bugs listed), anything that differs from the emulator/CI result (different results on a real device are findings — e.g. BUG-3 is worse on Samsung, BUG-7 only shows in dark theme).
