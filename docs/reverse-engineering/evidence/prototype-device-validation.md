# FireOS Android Prototype — Device Validation Evidence (Tasks 1–3)

- **Timestamp**: `2026-12-26 20:19` (IST)
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, Android 13 / SDK 33)
- **Target Watch**: Faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`)

---

## Task 1 — APK Verification (`aapt2` & `apksigner`)

- **Artifact**: `android/fireos-ble-prototype/app/build/outputs/apk/debug/app-debug.apk` (`3.1M`)
- **Package**: `com.fireos.ble.prototype`
- **Version**: `versionCode='1'`, `versionName='0.1.0-readonly'`
- **SDK Targets**: `sdkVersion:'26'` (Android 8.0 min), `targetSdkVersion:'34'`, `compileSdkVersion:'34'`
- **Launchable Activity**: `com.fireos.ble.MainActivity`
- **Requested Permissions**:
  - `android.permission.BLUETOOTH_CONNECT`
  - `android.permission.BLUETOOTH` (`maxSdkVersion='30'`)
  - `com.fireos.ble.prototype.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
- **APK Signing (`apksigner verify --verbose --print-certs`)**:
  - `Verifies` (APK Signature Scheme v2: `true`)
  - Signer #1: `CN=Android Debug`, RSA 2048-bit (`SHA-256: ee97fe83f35733e47a4378b7828daeb777c5d8ac9ce40d841f985ab8ea4194b3`)

---

## Task 2 — ADB Installation

Command executed:

```bash
adb -s 124c3bf00603 install -r android/fireos-ble-prototype/app/build/outputs/apk/debug/app-debug.apk
```

Result:

```text
Performing Streamed Install
Success
```

*(Da Fit `com.crrepa.band.dafit` and nRF Connect `no.nordicsemi.android.mcp` were preserved untouched.)*

---

## Task 3 — Launch, Logcat, Permissions & UI Inspection

- **Launch**: `am start -n com.fireos.ble.prototype/com.fireos.ble.MainActivity` → `Displayed ... +1s522ms` (`PID 22482`)
- **Crash Check**: Zero uncaught exceptions or crashes in `logcat`.
- **Runtime Permissions (`dumpsys package com.fireos.ble.prototype`)**:
  - `android.permission.BLUETOOTH_CONNECT: granted=false` (awaiting user prompt approval on first tap of `CONNECT (READ-ONLY)`)
- **UI Hierarchy (`uiautomator dump`)**:
  - Header: `'FireOS BLE Reader'`
  - Telemetry text: `'State: DISCONNECTED\nBattery: --\nManufacturer: --\nModel: --\nHardware: --\nFirmware: --\nSoftware: --\nSensor Location: --\n'`
  - Buttons: `'CONNECT (READ-ONLY)'` and `'DISCONNECT'`

---

## Task 4 — Live BLE Connection & Read-Only Verification (Pending User Tap)

Because MIUI blocks `adb shell input tap` (`INJECT_EVENTS`) and `adb shell pm grant` (`GRANT_RUNTIME_PERMISSIONS`), tapping **`CONNECT (READ-ONLY)`** and granting **Allow** on the `Nearby devices` (`BLUETOOTH_CONNECT`) prompt must be performed on-screen on the Redmi 10 Prime.
