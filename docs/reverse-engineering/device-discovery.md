# Device Discovery Report — Stage A & Stage B

- **Date**: `2026-12-26`
- **Transport**: USB ADB only (`adb -s 124c3bf00603`, `transport_id:1`)
- **Mode**: Strictly read-only inspection; no configuration changes, unpairing, resets, or undocumented BLE writes performed.

---

## Stage A — Android Host & ADB Verification

### 1. ADB Connectivity & Device Identity

| Property | Command | Observed Value |
| --- | --- | --- |
| **ADB State** | `adb -s 124c3bf00603 get-state` | `device` |
| **Model** | `getprop ro.product.model` | `22011119TI` (Redmi 10 Prime 2022) |
| **Manufacturer / Brand** | `getprop ro.product.manufacturer` / `ro.product.brand` | `Xiaomi` / `Redmi` |
| **Device / Product** | `getprop ro.product.device` | `selene` (`selene_in`) |
| **Android Version** | `getprop ro.build.version.release` | `13` |
| **SDK Level** | `getprop ro.build.version.sdk` | `33` |
| **Build Fingerprint** | `getprop ro.build.fingerprint` | `Redmi/selene_in/selene:13/TP1A.220624.014/V14.0.8.0.TKUINXM:user/release-keys` |

### 2. Bluetooth System State

From `settings get global bluetooth_on` and `dumpsys bluetooth_manager`:

- **Bluetooth Enabled**: `true` (`bluetooth_on = 1`, `state: ON`, `ScanMode: SCAN_MODE_CONNECTABLE`, `ConnectionState: STATE_CONNECTED`)
- **Host Adapter Name**: `Redmi 10 Prime 2022`
- **Bluetooth Crash Count**: `0`
- **HCI Snoop Logging**: `mSnoopLogSettingAtEnable = empty` (disabled by default; left unchanged)
- **Enabled Profile Services**: `A2dpService`, `AvrcpTargetService`, `BatteryService`, `HeadsetService`, `HearingAidService`, `HidDeviceService`, `HidHostService`, `GattService`, `BluetoothMapService`, `BluetoothOppService`, `PanService`, `BluetoothPbapService`, `SapService`

### 3. Da Fit Installation & Permissions

From `pm list packages | grep -i -E 'dafit|da\.fit'` and `dumpsys package com.crrepa.band.dafit`:

- **Package Name**: `com.crrepa.band.dafit`
- **UID**: `10286` (`u0a286`)
- **Version Name**: `2.9.28-24-gf2611b7c4f`
- **Version Code**: `23009`
- **SDK Targets**: `minSdk=23`, `targetSdk=36`
- **Installer**: `com.android.vending` (Google Play Store)
- **Install / Update Timestamps**: `firstInstallTime=2026-08-08 14:23:27`, `lastUpdateTime=2026-12-22 10:13:53`

Relevant Bluetooth, notification, and background permissions (runtime + install):

| Permission | Status | Notes |
| --- | --- | --- |
| `android.permission.BLUETOOTH_SCAN` | `granted=true` | Required for BLE scanning on Android 12+ |
| `android.permission.BLUETOOTH_CONNECT` | `granted=true` | Required for GATT & Classic BT connections on Android 12+ |
| `android.permission.ACCESS_FINE_LOCATION` | `granted=true` | Granted |
| `android.permission.ACCESS_COARSE_LOCATION` | `granted=true` | Granted |
| `android.permission.ACCESS_BACKGROUND_LOCATION` | `granted=false` | Denied |
| `android.permission.POST_NOTIFICATIONS` | `granted=true` | Foreground service & app notifications |
| `android.permission.FOREGROUND_SERVICE` | `granted=true` | Also declares `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `LOCATION`, `DATA_SYNC` |
| `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | `granted=true` | Keeps persistent watch connection alive |
| `android.permission.RECEIVE_BOOT_COMPLETED` | `granted=true` | Auto-start on boot |
| `android.permission.READ_PHONE_STATE` / `CALL_PHONE` / `ANSWER_PHONE_CALLS` / `READ_CALL_LOG` / `READ_CONTACTS` | `granted=true` | Call alerts / BT calling support |
| `android.permission.READ_SMS` / `SEND_SMS` / `READ_CALENDAR` / `ACTIVITY_RECOGNITION` / `READ_LOGS` | `granted=false` | Not granted |

---

## Stage B — Da Fit & System Bluetooth Investigation

### 1. Paired Smartwatch Entries (Unrelated Personal Devices Omitted)

`dumpsys bluetooth_manager` lists two Fire-Boltt devices in `Bonded devices` (both dual-mode BR/EDR + BLE):

| Device Name | Address | Transport Type | Notes |
| --- | --- | --- | --- |
| `FireBoltt 162` | `E5:4B:CC:30:84:85` | `[ DUAL ]` | **Active target** — bonded (`BR: UNAUTH_COMB`, `LE: LID`) |
| `FB BGS002` | `[REDACTED — untouched watch]` | `[ DUAL ]` | Secondary bonded Fire-Boltt device (`BR: UNAUTH_COMB`, `LE: LID`), untouched and not active in `GattService` |

*(Unrelated audio/automotive Bluetooth devices present in the phone's bond table are intentionally omitted for privacy.)*

### 2. Active BLE & Classic Bluetooth Connection State

Verified via `dumpsys bluetooth_manager` and `dumpsys activity services com.crrepa.band.dafit`:

- **Foreground Service Running**:
  - `com.crrepa.band.dafit/com.crrepa.band.my.ble.band.connect.BandConnectService` (`PID 22683`, `isForeground=true`)
  - Notification listeners registered: `NotificationCollectorService` and `NotificationCollectorMonitorService` (message contents not inspected).
- **Active GATT Client Registration (`GattService` → `GATT Client Map`)**:
  - `Application Id`: `8`
  - `name`: `com.crrepa.band.dafit`
  - `UUID`: `1bfe38c4-2ac4-4992-939e-68c343b876c5`
  - `Connections: 1` → `8: E5:4B:CC:30:84:85` (connected since `19:36:07`)
- **Classic Bluetooth Profiles (`E5:4B:CC:30:84:85`)**:
  - **`HeadsetService` (HFP)**: **Connected** (`mActiveDevice: E5:4B:CC:30:84:85`, `mConnectionState: 2`, `mAudioState: 10`, `inbandRingingSupported=true`).
  - **`A2dpService`**: **Disconnected** (`mActiveDevice: null`, connection attempts at `19:36:07`–`19:36:13` transitioned `Connecting -> Disconnected`, consistent with a watch using HFP without persistent A2DP media sink).

### 3. Android Logcat Connection Evidence (Sanitized)

Observed `BluetoothGatt` and `BtGatt.GattService` entries for PID `22683` (`com.crrepa.band.dafit`) and `E5:4B:CC:30:84:85` (all notification/personal strings excluded):

- `19:35:55.535` — `BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false` (`registerApp()` `clientIf=8`)
- `19:36:07.014` — `BluetoothGatt: onClientConnectionState() - status=0 clientIf=8 device=E5:4B:CC:30:84:85`
- `19:36:07.514` — `BluetoothGatt: discoverServices() - device: E5:4B:CC:30:84:85`
- `19:36:07.575` — `onConnectionUpdated() - interval=6 latency=0 timeout=500 status=0` (7.5 ms initial discovery interval)
- `19:36:08.194` — `onSearchComplete() = Device=E5:4B:CC:30:84:85 Status=0`
- `19:36:08.975`–`19:36:09.079` — `configureMTU(512)` → `onConfigureMTU() - mtu=247 status=0`
- `19:36:12.473` — `onConnectionUpdated() - interval=24 latency=9 timeout=500 status=0` (30 ms interval, slave latency 9, 5000 ms supervision timeout)
- `19:36:13.544` — `com.crrepa.band.my.ble.band.bt.BtBluetoothDeviceManager.createBond` triggered Classic BT bonding (`bond_state_changed: BOND_STATE_BONDED` at `19:36:07.247`).
- `19:45:00.066`–`19:45:04.198` — Periodic burst of ~20 `BtGatt.GattService: writeCharacteristic()` / `onWriteCharacteristic()` operations to `E5:4B:CC:30:84:85` at the minute boundary.

### 4. Standard vs. Proprietary BLE Services (Da Fit Binary Evidence)

Static string inspection of the installed Da Fit `base.apk` (`com.crrepa.ble` / `com.moyoung` SDK) confirms Da Fit implements **both** standard Bluetooth SIG GATT profiles and proprietary vendor GATT services:

- **Standard SIG GATT UUIDs present in Da Fit DEX**:
  - `0000180a-0000-1000-8000-00805f9b34fb` (Device Information Service) and characteristics `2a23` (System ID), `2a29` (Manufacturer Name), `2a50` (PnP ID)
  - `0000180f-0000-1000-8000-00805f9b34fb` (Battery Service) and characteristic `2a19` (Battery Level)
  - `00002902-0000-1000-8000-00805f9b34fb` (CCCD descriptor)
- **Proprietary / Vendor BLE UUIDs & markers present in Da Fit DEX**:
  - `FEEA` / `FEE9` (`crrepa` / MoYoung proprietary service family)
  - `0000ff01`–`0000ff04`, `0000ffd0`–`0000ffd5`, `0000ffd8`, `0000fff1`–`0000fff3`
  - `6e40ff02-b5a3-f393-e0a9-e50e24dcca9e` and `6e40ff03-b5a3-f393-e0a9-e50e24dcca9e` (Nordic UART-style 128-bit vendor characteristics)
  - `com.crrepa.ble.nrf.dfu.*` (Nordic DFU support in SDK)

> [!NOTE]
> The list above reflects UUIDs referenced by the **Da Fit companion app** across all supported watch models. Live Stage C discovery on the faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`) has so far confirmed 9 primary GATT services (including `0x180F`, `0x180A`, `0x180D`, `0xFEE7`, `0xFEEA`, `000001ff-3c17-d293-8e48-14fe2e4da212`, and `0000d0ff-3c17-d293-8e48-14fe2e4da212`) and expanded standard characteristics for `0x180F`, `0x180D`, and `0x180A`. See [ble-services.md](./ble-services.md) and [stage-c-characteristic-discovery.md](./evidence/stage-c-characteristic-discovery.md) for the exact separation of visually confirmed UUIDs/properties, unread values, unreceived notifications, and DEX cross-references.

---

## Stage C Summary (Complete Inventory & Standard Reads Verified)

- **Simultaneous GATT Connection**: Verified `no.nordicsemi.android.mcp` (nRF Connect v4.29.1) and `com.fireos.ble.prototype` (`appId=11`) connected via the Android `BONDED` route to `E5:4B:CC:30:84:85` (`mtu=247`) while `com.crrepa.band.dafit` (`appId=8`) remained connected (`4` concurrent GATT clients).
- **Authoritative 10-Service × 42-Characteristic Inventory (`PID 19031`)**: Captured via `FireOSBle`, revealing the 10th service `000002fd-3c17-d293-8e48-14fe2e4da212` (`0xFD03`, `0xFD04`) alongside `0x1801`, `0x1800`, `000001ff-3c17-...`, `0x180F`, `0x180A`, `0000d0ff-3c17-...`, `0xFEE7`, `0xFEEA`, and `0x180D`. See [ble-services.md](./ble-services.md) and [full-gatt-inventory-run3.md](./evidence/full-gatt-inventory-run3.md).
- **Confirmed Standard Read Results**:
  - `0x180F` Battery Service: `0x2A19` → **`71%`–`72%`** (`bytes=1`, `status=0`)
  - `0x180D` Heart Rate: `0x2A38` → **`Other`** (`0`, `bytes=1`, `status=0`); `0x2A37` (`NOTIFY` unsubscribed); `0x2A39` (`WRITE` untouched)
  - `0x180A` Device Information: `0x2A29` (`MOYOUNG-V2`), `0x2A28` (`MOY-DXC3-2.0.4`), `0x2A24`/`0x2A27`/`0x2A26` (`0`-byte empty payloads, `status=0`); `0x2A25` Serial Number & `0x2A23` System ID excluded; `0x2A2A`/`0x2A50` unread.
- **Next**: Complete safe read-only inspection of remaining SIG `READ` characteristics (`0x1800`, `0x1801`, `0x2A2A`, `0x2A50`) and vetted non-PII Realtek `0xD0FF` version reads (`0xFFD3`, `0xFFD4`, `0xFFF1`, etc.) without writes or CCCD changes.
