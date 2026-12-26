# Fire-Boltt 162 BLE Services & GATT Profile (Preliminary)

- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain unit
- **Connection Status**: `CONNECTED` and `BONDED` (simultaneous GATT client connection via nRF Connect v4.29.1 alongside active Da Fit `com.crrepa.band.dafit` connection; `mtu=247`)
- **View Scope**: **nRF Connect `CLIENT` tab only** (the `SERVER` tab displays the Android phone's own local GATT server and is excluded).
- **Evidence Status**: **Preliminary visual & UI-hierarchy evidence** (supplied screenshots + live `uiautomator` UI dump of `no.nordicsemi.android.mcp`, corroborated by `BluetoothGatt` `logcat`). Final confirmation of every UUID, full characteristic/descriptor table, properties, and read values requires an exported machine-readable nRF Connect log.

---

## 1. Confirmed Primary GATT Services (`CLIENT` View)

| # | Service UUID | Display Name | Classification | Verification Status |
| --- | --- | --- | --- | --- |
| 1 | `0x1801` (`00001801-0000-1000-8000-00805f9b34fb`) | Generic Attribute | Standard Bluetooth SIG | Confirmed in UI & screenshot; awaiting export |
| 2 | `0x1800` (`00001800-0000-1000-8000-00805f9b34fb`) | Generic Access | Standard Bluetooth SIG | Confirmed in UI & screenshot; awaiting export |
| 3 | `000001ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor UUID | Confirmed in UI & screenshot; awaiting export |
| 4 | `0x180F` (`0000180f-0000-1000-8000-00805f9b34fb`) | Battery Service | Standard Bluetooth SIG | Confirmed in UI & screenshot; awaiting export |
| 5 | `0x180A` (`0000180a-0000-1000-8000-00805f9b34fb`) | Device Information | Standard Bluetooth SIG | Confirmed in UI & screenshot; awaiting export |
| 6 | `0000d0ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor UUID | UI hierarchy reads `0000d0ff-...` (8 hex chars in first group); screenshot note showed `00000d0ff-...` (9 hex chars) — **must verify in exported nRF Connect log** |
| 7 | `0xFEE7` | Unknown Service | 16-bit Vendor / Assigned UUID | Confirmed in UI & screenshot; awaiting export |
| 8 | `0xFEEA` | Unknown Service | 16-bit Vendor / Assigned UUID | Confirmed in UI & screenshot; awaiting export |
| 9 | `0x180D` (`0000180d-0000-1000-8000-00805f9b34fb`) | Heart Rate | Standard Bluetooth SIG | Confirmed in UI & screenshot; awaiting export |

> [!IMPORTANT]
> Whether any additional services exist below `0x180D` has not yet been confirmed until the service list is scrolled to the end and exported from nRF Connect.

---

## 2. Preliminary Characteristic Observations (Incomplete — Expansion & Export Pending)

Full characteristic discovery (all characteristic UUIDs, descriptors, `READ`/`WRITE`/`WRITE NO RESPONSE`/`NOTIFY`/`INDICATE` properties, and readable values) is **not yet complete** because the 9 primary services have not yet been expanded and exported.

The only characteristic-level evidence currently observed comes from Android `BluetoothGatt` `logcat` (`PID 8819`) when nRF Connect ran service discovery (`setCharacteristicNotification(..., enable: true)`):

- `00002a05-0000-1000-8000-00805f9b34fb` (standard SIG Service Changed — expected under `0x1801`)
- `00002a19-0000-1000-8000-00805f9b34fb` (standard SIG Battery Level — expected under `0x180F`)
- `00002a37-0000-1000-8000-00805f9b34fb` (standard SIG Heart Rate Measurement — expected under `0x180D`)
- `0000ff03-0000-1000-8000-00805f9b34fb` (parent service & full properties pending export)
- `0000fea1-0000-1000-8000-00805f9b34fb` (parent service & full properties pending export)
- `0000fee1-0000-1000-8000-00805f9b34fb` (parent service & full properties pending export)
- `0000fee3-0000-1000-8000-00805f9b34fb` (parent service & full properties pending export)
- `0000fd04-0000-1000-8000-00805f9b34fb` (parent service & full properties pending export)

*(Read-only characteristics without Notify/Indicate, write-only characteristics, and descriptor trees are not logged by `setCharacteristicNotification()` and remain to be captured.)*

---

## 3. Remaining Discovery Work (Stage C)

1. Expand all 9 primary services (and verify whether any additional services exist below `0x180D`) in nRF Connect `CLIENT` view.
2. Perform **read-only** reads on safe standard readable characteristics (`0x1800` Device Name, `0x180F`/`0x2A19` Battery Level, `0x180A` Device Information characteristics) — **do not** issue writes or modify CCCD/notification configurations without approval.
3. Export/save the nRF Connect session log to phone storage, pull it via ADB to `docs/reverse-engineering/evidence/`, and verify every service/characteristic UUID (including `0000d0ff-3c17-d293-8e48-14fe2e4da212`) against the machine-readable export.
