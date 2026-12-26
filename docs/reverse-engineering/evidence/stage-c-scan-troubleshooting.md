# Stage C — Scanner Troubleshooting & Bonded-Route GATT Discovery

- **Timestamp**: `2026-12-26 19:54`–`19:56` (IST)
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, Android 13 / SDK 33)
- **Target Watch (Faulty Unit)**: `FireBoltt 162` (`E5:4B:CC:30:84:85`)
- **Tool**: `no.nordicsemi.android.mcp` (nRF Connect v4.29.1)

---

## Step 1 — Permissions, Location Services & Bluetooth Adapter Verification

Verified via `adb -s 124c3bf00603`:

- **nRF Connect Runtime Permissions (`dumpsys package no.nordicsemi.android.mcp`)**:
  - `android.permission.BLUETOOTH_SCAN`: `granted=true`
  - `android.permission.BLUETOOTH_CONNECT`: `granted=true`
  - `android.permission.ACCESS_FINE_LOCATION`: `granted=true`
  - `android.permission.ACCESS_COARSE_LOCATION`: `granted=true`
  - `android.permission.POST_NOTIFICATIONS`: `granted=true`
- **Location Services (`settings get secure location_mode`)**: `3` (Location enabled)
- **Bluetooth Adapter (`dumpsys bluetooth_manager`)**: `enabled: true`, `state: ON`, `ScanMode: SCAN_MODE_CONNECTABLE`, `ConnectionState: STATE_CONNECTED`

**Result**: Permissions and Android location/adapter settings were **not** blocking discovery.

---

## Step 2 & Step 3 — Scanner Configuration & Advertising Behaviour

Inspected via `dumpsys bluetooth_manager` (`GATT Scanner Map` / `mAppScanStats`) and `uiautomator dump`:

- **Android Stack Scan Activity (`no.nordicsemi.android.mcp`)**:
  - `LE scans (started/stopped)`: `3 / 3` (`LOW_LATENCY`, `callbackType=ALL_MATCHES`)
  - `Scan time`: `54623 ms` (`19:54:21`, `19:54:24`, `19:54:41`)
  - `Total number of results`: `228` (`3 + 24 + 201`) — zero scan errors reported by Android.
- **nRF Connect UI State (`SCANNER` tab)**:
  - `filter_header`: `"No filter"`
  - `filter_excludes`: `"Apple, Microsoft, Samsung, Google, Exposure Notification Service"`
  - Displayed state: `"No devices found."`

### Root Cause Established

1. **Connected watch suppresses connectable advertising**: `FireBoltt 162` (`E5:4B:CC:30:84:85`) already holds an active BLE GATT connection with Da Fit (`com.crrepa.band.dafit`, `appId=8`). Single-link BLE wearables normally stop advertising while connected to a central, so `FireBoltt 162` is absent from passive BLE scan results.
2. **Default exclusion filter hid ambient beacons**: The `228` raw callbacks delivered to nRF Connect came from nearby consumer devices excluded by nRF Connect's default `Apple, Microsoft, Samsung, Google, Exposure Notification Service` exclusion setting, leaving an empty list on the `SCANNER` tab.

---

## Step 4 — Bonded-Device Route & Simultaneous GATT Connection

Because `FireBoltt 162` (`E5:4B:CC:30:84:85`) is already bonded in Android (`[ DUAL ]`), connecting from nRF Connect's **`BONDED`** tab succeeded **without disconnecting Da Fit**:

### `dumpsys bluetooth_manager` (`GATT Client Map`)

```text
  Application Id: 8
  name=com.crrepa.band.dafit
  UUID: 1bfe38c4-2ac4-4992-939e-68c343b876c5
  Connections: 1
    8: E5:4B:CC:30:84:85  appId=8

  Application Id: 9
  name=no.nordicsemi.android.mcp
  UUID: d1337475-e39d-4d86-a088-983e2b8700b3
  Connections: 1
    9: E5:4B:CC:30:84:85  appId=9

  Application Id: 10
  name=no.nordicsemi.android.mcp
  UUID: d801dcef-1003-4b95-abd3-7c2973f5d2fd
  Connections: 1
    10: E5:4B:CC:30:84:85  appId=10
```

### `logcat` Connection & Discovery Trace (`PID 8819`)

- `19:55:53.980` / `19:56:06.345` — `BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false`
- `19:55:54.009` / `19:56:06.360` — `onClientConnectionState() - status=0 ... device=E5:4B:CC:30:84:85`
- `19:55:54.010` / `19:56:06.360` — `BtGatt.GattService: bleAppName = com.crrepa.band.dafit#no.nordicsemi.android.mcp#` (shared multi-client GATT connection confirmed)
- `19:55:54.015` / `19:56:06.364` — `onConfigureMTU() - Device=E5:4B:CC:30:84:85 mtu=247 status=0`
- `19:55:55.611` → `19:55:55.628` — `discoverServices()` → `onSearchComplete() Status=0`

### Primary GATT Services Discovered (nRF Connect UI Dump)

| # | Service UUID | Name in nRF Connect | Classification |
| --- | --- | --- | --- |
| 1 | `0x1801` | Generic Attribute | Standard Bluetooth SIG |
| 2 | `0x1800` | Generic Access | Standard Bluetooth SIG |
| 3 | `000001ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor UUID |
| 4 | `0x180F` | Battery Service | Standard Bluetooth SIG |
| 5 | `0x180A` | Device Information | Standard Bluetooth SIG |
| 6 | `0000d0ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor UUID |
| 7 | `0xFEE7` | Unknown Service | 16-bit Vendor UUID |
| 8 | `0xFEEA` | Unknown Service | 16-bit Vendor UUID |
| 9 | `0x180D` | Heart Rate | Standard Bluetooth SIG |

### Characteristics with Notify/Indicate Auto-Enabled During Discovery (`logcat`)

Observed via `BluetoothGatt: setCharacteristicNotification() ... enable: true`:

- `00002a05-0000-1000-8000-00805f9b34fb` (Service Changed)
- `0000ff03-0000-1000-8000-00805f9b34fb`
- `00002a19-0000-1000-8000-00805f9b34fb` (Battery Level)
- `0000fea1-0000-1000-8000-00805f9b34fb`
- `0000fee1-0000-1000-8000-00805f9b34fb`
- `0000fee3-0000-1000-8000-00805f9b34fb`
- `00002a37-0000-1000-8000-00805f9b34fb` (Heart Rate Measurement)
- `0000fd04-0000-1000-8000-00805f9b34fb`

---

## Unresolved Questions & Next Steps

1. **Full characteristic table & properties**: All 9 services are currently collapsed in the nRF Connect UI; remaining read/write-only characteristics (such as `0x180A` Device Information fields and `0xFEEA`/`0xFEE7`/`000001ff`/`0000d0ff` write characteristics) have not yet been expanded/exported.
2. **Readable values**: Standard characteristics (`0x2A19` Battery Level, `0x180A` Device Information, `0x1800` Device Name) have not yet been read in nRF Connect.
3. **Additional services below `0x180D`**: Scroll check needed to confirm whether `0x180D` is the final service in the GATT table.
4. **Advertised name & manufacturer data**: Since the watch does not advertise while connected to Da Fit, passive advertisement payload / manufacturer data remains uncaptured in Stage C (can only be observed passively if/when the watch enters an unconnected advertising state without modifying Da Fit).
5. **Next Action**: Expand the services in nRF Connect, read only safe standard readable characteristics (no writes), and save/export the nRF Connect log to `/sdcard/Download/` or `/sdcard/Documents/` for ADB retrieval into `docs/reverse-engineering/ble-services.md`.
