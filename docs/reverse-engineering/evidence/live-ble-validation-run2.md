# Live BLE Validation Evidence — Run 2 (Per-UUID Telemetry & Post-Reinstall Reconnect)

- **Timestamp**: `2026-12-26 20:23:49`–`20:25:15` (IST)
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, Android 13 / SDK 33)
- **App Package**: `com.fireos.ble.prototype` (`v0.1.0-readonly`, commit `79eda92`, `PID 4062`)
- **Target Watch**: Faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`)

---

## 1. Scope & Honest Reconnect Verification Status

- **What IS verified in `PID 4062` logs**: Clean post-reinstall / post-OOM-kill **fresh-process reconnection** to `E5:4B:CC:30:84:85` alongside Da Fit (`appId=8`) and nRF Connect (`appId=9`, `appId=10`), full service discovery, and per-UUID `FireOSBle` telemetry across all 7 allowlisted reads.
- **What is NOT yet in `PID 4062` logs**: An **in-app `DISCONNECT` → `CONNECT (READ-ONLY)` button cycle** within the same process (`PID 4062` contains only the single `connect()` at `20:25:02.371` and no `disconnect()` / `close()` event prior to it). Full interactive disconnect/reconnect cycling remains pending one `DISCONNECT` → `CONNECT (READ-ONLY)` tap cycle on screen.

---

## 2. GATT Connection & `FireOSBle` Telemetry Trace (`PID 4062`)

```text
12-26 20:25:02.371  4062  4062 D BluetoothGatt: connect() - device: E5:4B:CC:30:84:85, auto: false
12-26 20:25:02.386  4062  4110 D BluetoothGatt: onClientRegistered() - status=0 clientIf=11
12-26 20:25:02.424 15122 15239 D BtGatt.GattService: bleAppName = com.crrepa.band.dafit#no.nordicsemi.android.mcp#no.nordicsemi.android.mcp#com.fireos.ble.prototype#
12-26 20:25:02.425  4062  4161 D BluetoothGatt: onClientConnectionState() - status=0 clientIf=11 device=E5:4B:CC:30:84:85
12-26 20:25:02.426  4062  4161 D BluetoothGatt: discoverServices() - device: E5:4B:CC:30:84:85
12-26 20:25:02.434  4062  4161 D BluetoothGatt: onConfigureMTU() - Device=E5:4B:CC:30:84:85 mtu=247 status=0
12-26 20:25:02.461  4062  4161 D BluetoothGatt: onSearchComplete() = Device=E5:4B:CC:30:84:85 Status=0
12-26 20:25:02.505  4062  4161 I FireOSBle: Services discovered=10, queuedReads=7
12-26 20:25:02.764  4062  6223 I FireOSBle: Read uuid=00002a19-0000-1000-8000-00805f9b34fb status=0 bytes=1
12-26 20:25:03.093  4062  6223 I FireOSBle: Read uuid=00002a29-0000-1000-8000-00805f9b34fb status=0 bytes=10
12-26 20:25:03.422  4062  6223 I FireOSBle: Read uuid=00002a24-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:25:03.752  4062  6223 I FireOSBle: Read uuid=00002a27-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:25:04.082  4062  6223 I FireOSBle: Read uuid=00002a26-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:25:04.412  4062  6223 I FireOSBle: Read uuid=00002a28-0000-1000-8000-00805f9b34fb status=0 bytes=14
12-26 20:25:04.742  4062  6223 I FireOSBle: Read uuid=00002a38-0000-1000-8000-00805f9b34fb status=0 bytes=1
```

---

## 3. Verified UI & `GATT Client Map` State

- **UI Dump (`uiautomator`)**:
  - `State: READY`
  - `Battery: 71%` *(dropped from 72% in Run 1)*
  - `Manufacturer: MOYOUNG-V2` (`bytes=10`)
  - `Model: (empty)` (`bytes=0`, `status=0`)
  - `Hardware: (empty)` (`bytes=0`, `status=0`)
  - `Firmware: (empty)` (`bytes=0`, `status=0`)
  - `Software: MOY-DXC3-2.0.4` (`bytes=14`)
  - `Sensor Location: Other` (`bytes=1`)
- **`GATT Client Map` (`dumpsys bluetooth_manager`)**:
  - `Entries for mApps: 4` (`appId=8` `com.crrepa.band.dafit`, `appId=9` & `10` `no.nordicsemi.android.mcp`, `appId=11` `com.fireos.ble.prototype` all simultaneously connected to `E5:4B:CC:30:84:85`).

---

## 4. New Finding: 10 Total GATT Services

- `FireOSBle: Services discovered=10` proves the Fire-Boltt 162 exposes **10** primary GATT services in Android's `BluetoothGatt.services` list (one service beyond the 9 visible above the fold in the initial nRF Connect `CLIENT` screenshots, likely below `0x180D`).

---

## 5. Follow-Up Verification (`20:31`, `PID 16645`)

- At `20:30:02.761`–`20:30:02.796`, the prior `PID 4062` process was terminated by Android (`signal 9`, `GATT_Deregister gatt_if=11`) with no prior in-app `disconnect()` / `close()`.
- At `20:31:24.454`, launching from the home screen started a new process `PID 16645`, which ran a single `connect()` (`20:31:30.938`) → `onClientConnectionState(status=0, clientIf=11)` → `discoverServices()` → `onSearchComplete(Status=0)` → `FireOSBle: Services discovered=10, queuedReads=7` → all 7 reads `status=0` (`20:31:31.416`–`20:31:33.393`).
- `GATT Client Map` confirmed `appId=8` (`com.crrepa.band.dafit`), `appId=9`/`10` (`no.nordicsemi.android.mcp`), and `appId=11` (`com.fireos.ble.prototype`) all simultaneously connected to `E5:4B:CC:30:84:85`.
- **In-App Same-PID Cycle Status**: Still **UNVERIFIED** — neither `PID 4062` nor `PID 16645` recorded an in-app `disconnect()` / `close()` followed by a new `connect()` within the same process.
