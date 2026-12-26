# Android ADB Setup Guide (macOS Apple Silicon × Redmi 10 Prime)

## 1. Workstation ADB Environment (Verified)

Checked on `2026-12-26`:

- **ADB Binary**: `/opt/homebrew/bin/adb`
- **ADB Version**: `Android Debug Bridge version 1.0.41` / `Version 37.0.1-15733141`
- **Host Architecture**: `Darwin 27.2.0 (arm64)`
- **Initial Device Check (`adb devices -l`)**: No devices attached (`List of devices attached` empty; no USB Android device or Wireless Debugging mDNS service detected yet).

## 2. Enabling ADB on Redmi 10 Prime (MIUI / HyperOS)

> [!IMPORTANT]
> Only enable read-only debugging access. Do **not** factory reset, unpair the Fire-Boltt 162, or clear Da Fit data.

1. Open **Settings → About phone**.
2. Tap **MIUI version** (or **OS version**) 7 times until *"You are now a developer!"* appears.
3. Go to **Settings → Additional settings → Developer options**.
4. Enable **USB debugging**.
   - *(Optional for UI inspection if needed later, not required for read-only ADB)*: On MIUI, installing/inputting via ADB requires **USB debugging (Security settings)**, which we avoid unless strictly necessary.

## 3. Connection Methods

### Option A — USB Cable (Recommended)

1. Connect the Redmi 10 Prime to the MacBook Air using a **data-capable USB-C cable** (charge-only cables will not enumerate ADB).
2. On the phone, if prompted **"Use USB for"**, select **File transfer / Android Auto** (or **PTP**) rather than *No data transfer*.
3. When the **"Allow USB debugging?"** RSA fingerprint dialog appears on the phone, check *Always allow from this computer* (optional) and tap **Allow**.

### Option B — Wireless Debugging (Android 11+, Same Wi-Fi)

1. In **Developer options**, enable **Wireless debugging**.
2. Tap **Wireless debugging → Pair device with pairing code**.
3. Run on the Mac:
   ```bash
   adb pair <IP>:<PAIR_PORT>
   ```
   Enter the 6-digit pairing code shown on the phone.
4. Connect to the main Wireless Debugging port shown on the Wireless debugging screen:
   ```bash
   adb connect <IP>:<CONNECT_PORT>
   ```

## 4. Verification Commands (Read-Only) — Verified `2026-12-26`

Observed `adb devices -l` output (USB transport explicitly selected via `-s 124c3bf00603`; stale/secondary wireless `_adb-tls-connect._tcp` transport ignored):

```text
List of devices attached
124c3bf00603           device usb:1310720X product:selene_in model:22011119TI device:selene transport_id:1
```

Confirmed `adb -s 124c3bf00603 get-state`:

```text
device
```

- USB transport `124c3bf00603` (`transport_id:1`) is authorized and in state `device`.
- All Stage A and Stage B commands use `adb -s 124c3bf00603` exclusively.

- State must show `device` (not `unauthorized` or `offline`).
- **MIUI 14 / Android 13 ADB Restriction (Observed `2026-12-26`)**:
  - Standard USB debugging (`user/release-keys`, without MIUI *USB debugging (Security settings)*) permits read-only `dumpsys`, `logcat`, `pm list`, `am start`, and `uiautomator dump`.
  - `adb shell input tap` fails with `SecurityException: Injecting input events requires ... INJECT_EVENTS`.
  - `adb shell pm grant` fails with `SecurityException: grantRuntimePermission: Neither user 2000 nor current process has android.permission.GRANT_RUNTIME_PERMISSIONS`.
  - Therefore, first-run tutorial dismissal, runtime permission prompts, and UI actions inside nRF Connect are performed directly on the phone screen by the operator.

## 5. Next Stage

After `adb devices -l` reports `device`, proceed to **Stage A** read-only system, Bluetooth, and Da Fit package inspection in [device-discovery.md](./device-discovery.md).
