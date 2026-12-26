# Stage C — nRF Connect Installation & Launch Evidence

- **Timestamp**: `2026-12-26 19:49:50` (IST)
- **Target Phone**: `124c3bf00603` (Redmi 10 Prime, USB ADB `transport_id:1`)
- **Target Watch (Faulty Unit)**: `FireBoltt 162` (`E5:4B:CC:30:84:85`)

## Package Verification (`adb -s 124c3bf00603`)

```text
package:no.nordicsemi.android.mcp
    versionCode=132 minSdk=18 targetSdk=35
    versionName=4.29.1
    installerPackageName=com.android.vending
      firstInstallTime=2026-12-26 19:49:50
```

## Launch & Initial UI State

- Launched `no.nordicsemi.android.mcp` via `monkey -p no.nordicsemi.android.mcp -c android.intent.category.LAUNCHER 1`.
- UI dump confirmed nRF Connect v4.29.1 is open on the initial **Welcome** tutorial screen.
- Runtime permissions pending user approval on-device:
  - `android.permission.BLUETOOTH_SCAN`: `granted=false`
  - `android.permission.BLUETOOTH_CONNECT`: `granted=false`
  - `android.permission.ACCESS_FINE_LOCATION`: `granted=false`
  - `android.permission.ACCESS_COARSE_LOCATION`: `granted=false`
  - `android.permission.POST_NOTIFICATIONS`: `granted=false`
- Da Fit (`com.crrepa.band.dafit`) connection to `E5:4B:CC:30:84:85` remains undisturbed.
