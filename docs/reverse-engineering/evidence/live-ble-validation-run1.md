# Live BLE Validation Evidence — Run 1 (FireOS BLE Reader)

- **Timestamp**: `2026-12-26 20:20:21`–`20:20:41` (IST)
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, Android 13 / SDK 33)
- **App Package**: `com.fireos.ble.prototype` (`v0.1.0-readonly`, `PID 22482`)
- **Target Watch**: Faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`)
- **Evidence Sources**:
  - Operator screenshot of `FireOS BLE Reader`
  - Android `logcat` (`BluetoothGatt`, `BtGatt.GattService`, `bt_stack`, `bluetooth`)
  - `dumpsys package com.fireos.ble.prototype` & `dumpsys bluetooth_manager`

---

## 1. Runtime Permission & GATT Connection Trace (`logcat`)

- `20:20:21.519` — Runtime `BLUETOOTH_CONNECT` permission dialog shown (`GrantPermissionsActivity`)
- `20:20:24.068` — `PackageManager: android.permission.BLUETOOTH_CONNECT is granted, packageName: com.fireos.ble.prototype`
- `20:20:24.147` — `BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false`
- `20:20:24.152` — `BluetoothGatt: onClientRegistered() - status=0 clientIf=11`
- `20:20:24.162` — `BtGatt.GattService: bleAppName = com.crrepa.band.dafit#no.nordicsemi.android.mcp#no.nordicsemi.android.mcp#com.fireos.ble.prototype#` *(4 concurrent GATT client slots active simultaneously without disconnecting Da Fit or nRF Connect)*
- `20:20:24.163` — `BluetoothGatt: onClientConnectionState() - status=0 clientIf=11 device=E5:4B:CC:30:84:85` → `discoverServices()`
- `20:20:24.168` — `BluetoothGatt: onConfigureMTU() - Device=E5:4B:CC:30:84:85 mtu=247 status=0`
- `20:20:24.174` — `BluetoothGatt: onSearchComplete() = Device=E5:4B:CC:30:84:85 Status=0`

---

## 2. Sequential ATT Read Trace (`20:20:24.219`–`20:20:26.249`)

All 7 queued allowlisted reads transmitted sequentially over LE L2CAP `cid:0x0004` and received `ATT_READ_RSP` (`opcode: 0x0b`) with `status=0` (`GATT_SUCCESS`):

1. `20:20:24.219` → `20:20:24.269`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
2. `20:20:24.272` → `20:20:24.599`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
3. `20:20:24.604` → `20:20:24.929`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
4. `20:20:24.933` → `20:20:25.259`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
5. `20:20:25.264` → `20:20:25.589`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
6. `20:20:25.593` → `20:20:25.919`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`
7. `20:20:25.924` → `20:20:26.249`: `gatt_client_handle_server_rsp opcode: 0x0b`, `gatt_end_operation status=0 op=2 subtype=2`

---

## 3. Characteristic Read Results (Screenshot + ATT Trace)

| Service | Characteristic | UUID | ATT Status | Observed Value |
| --- | --- | --- | --- | --- |
| `0x180F` | Battery Level | `0x2A19` | `status=0` | `72%` |
| `0x180A` | Manufacturer Name String | `0x2A29` | `status=0` | `MOYOUNG-V2` |
| `0x180A` | Model Number String | `0x2A24` | `status=0` | Blank (`""` after trimming NUL/spaces) |
| `0x180A` | Hardware Revision String | `0x2A27` | `status=0` | Blank (`""` after trimming NUL/spaces) |
| `0x180A` | Firmware Revision String | `0x2A26` | `status=0` | Blank (`""` after trimming NUL/spaces) |
| `0x180A` | Software Revision String | `0x2A28` | `status=0` | `MOY-DXC3-2.0.4` |
| `0x180D` | Body Sensor Location | `0x2A38` | `status=0` | `Other` (enum `0`) |

**Excluded (Not Read)**:
- `0x2A25` (Serial Number String) — blocked by `UuidAllowlist`
- `0x2A23` (System ID) — blocked by `UuidAllowlist`
- `0x2A39` (Heart Rate Control Point) — blocked (`WRITE`)

---

## 4. Explanation for Blank Fields (`0x2A24`, `0x2A27`, `0x2A26`)

- `MainActivity.kt` renders `null` fields as `"--"`, and only renders blank when the state value is an empty string `""`.
- Because all 7 ATT reads returned `opcode: 0x0b` (`ATT_READ_RSP`) with `status=0`, and `GattParsers.parseUtf8String()` trims `\u0000` and spaces, the watch responded to `0x2A24`, `0x2A27`, and `0x2A26` with empty or NUL/space-only payloads.
- Meanwhile, `0x2A29` (`MOYOUNG-V2`) and `0x2A28` (`MOY-DXC3-2.0.4`) carry the vendor/firmware identifiers, confirming MoYoung V2 firmware on the Fire-Boltt 162.

---

## 5. Background Lifecycle & Coexistence Observation

- At `20:20:41.717`, the app moved to the background when switching to `com.brave.browser`.
- At `20:21:07.005`, MIUI `lowmemorykiller` terminated background `com.fireos.ble.prototype` (`pid 22482`, `oom_score_adj 702`).
- Android cleaned up `conn ID: 11` while **Da Fit (`appId=8`) and nRF Connect (`appId=9`, `appId=10`) remained connected and unaffected** (`dumpsys bluetooth_manager` & `logcat` at `20:21:07.553` and `20:22:02`).
- **Pending Stability Check**: Interactive **Disconnect** → **Reconnect** UI cycling on `FireOS BLE Reader` remains to be exercised on-device (blocked from ADB injection by MIUI `INJECT_EVENTS`).
