# Read-Only Android Prototype Plan (Kotlin + Android BLE)

- **Status**: Planned (Priority 4 — awaiting completion of Phase 0 Stage C live reads/exports before implementation begins)
- **Target Host**: Redmi 10 Prime (`Android 13` / `SDK 33`, `minSdk >= 26`, `targetSdk 34+`)
- **Target Watch**: Bonded `FireBoltt 162` (`E5:4B:CC:30:84:85`)
- **Coexistence Requirement**: Must preserve `com.crrepa.band.dafit` connection and bond at all times.

---

## 1. Functional Scope (Strictly Read-Only)

The prototype will perform **only** the following operations:

1. Verify `BLUETOOTH_CONNECT` runtime permission (and `BLUETOOTH_SCAN` only if needed for optional fallback UI).
2. Resolve the already-bonded `BluetoothDevice` from `BluetoothManager.adapter.bondedDevices` matching `FireBoltt 162` (`E5:4B:CC:30:84:85`).
3. Connect a secondary `BluetoothGatt` client (`device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)`).
4. Discover services (`discoverServices()`) and verify presence of `0x180F` and `0x180A`.
5. Sequentially queue read-only `readCharacteristic()` calls **strictly from the allowlist**:
   - `0x2A19` — Battery Level (`uint8` percentage)
   - `0x2A29` — Manufacturer Name String
   - `0x2A24` — Model Number String
   - `0x2A27` — Hardware Revision String
   - `0x2A26` — Firmware Revision String
   - `0x2A28` — Software Revision String
   *(Explicitly excludes `0x2A25` Serial Number String, `0x2A39` Heart Rate Control Point, and all proprietary write/OTA services.)*
6. Display live connection state (`DISCONNECTED`, `CONNECTING`, `CONNECTED`, `DISCOVERING`, `READY`), battery level, and non-PII device metadata in a minimal Jetpack Compose screen.
7. Provide an explicit **Disconnect** button calling `gatt.disconnect()` followed by `gatt.close()` in `onConnectionStateChange(STATE_DISCONNECTED)` so no leaked `GattService` `clientIf` slots remain on Android.

---

## 2. Android BLE Engineering Guards

- **Sequential GATT Queue**: Android's `BluetoothGatt` allows only **one** in-flight GATT operation at a time; a `GattOperationQueue` coroutine/channel will serialize reads and wait for `onCharacteristicRead()` before issuing the next read.
- **No Unsolicited CCCD Writes**: Prototype will not write to `0x2902` descriptors or call `writeCharacteristic()` until explicitly approved in a later phase.
- **Clean Teardown**: Register `LifecycleEventObserver` / `onCleared()` to call `gatt.disconnect()` + `gatt.close()` cleanly without touching the Android Bluetooth bond or Da Fit's `BandConnectService`.

---

## 3. Planned Module Layout (Post-Phase 0)

```text
android/
└── fireos-ble-prototype/
    ├── app/src/main/java/com/fireos/ble/
    │   ├── BondedWatchRepository.kt
    │   ├── ReadOnlyGattClient.kt
    │   ├── GattOperationQueue.kt
    │   ├── UuidAllowlist.kt        (synced from shared/uuid-registry.json)
    │   └── WatchStatusViewModel.kt
    └── app/src/test/java/com/fireos/ble/
        ├── GattParsersTest.kt      (Battery uint8 + UTF-8 string parsing)
        └── UuidAllowlistTest.kt    (Verifies 0x2A25 / 0x2A39 / 0xD0FF are blocked)
```

---

## 4. Verification Plan (When Implemented)

- Unit tests (`./gradlew testDebugUnitTest`) for battery percentage decoding, UTF-8 string parsing, and allowlist enforcement (`0x2A25`, `0x2A39`, and `0000d0ff-...` rejected).
- On-device verification on Redmi 10 Prime (`adb -s 124c3bf00603`): verify `dumpsys bluetooth_manager` shows both `com.crrepa.band.dafit` and the prototype connected simultaneously, then verify clean `clientIf` release upon clicking Disconnect.
