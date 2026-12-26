# Fire-Boltt 162 BLE Services & GATT Profile

- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain unit
- **Connection Status**: `CONNECTED` and `BONDED` (simultaneous GATT client connection via nRF Connect v4.29.1 alongside active Da Fit `com.crrepa.band.dafit` connection; `mtu=247`)
- **View Scope**: **nRF Connect `CLIENT` tab only** (the `SERVER` tab displays the Android phone's own local GATT server and is excluded).
- **Evidence Status**:
  - **10 primary GATT services** confirmed in Android `BluetoothGatt` (`FireOSBle: Services discovered=10`), of which **9** UUIDs are visually identified via nRF Connect screenshots/UI dumps and **1** additional service remains to be scrolled/exported in nRF Connect.
  - Expanded characteristics for `0x180F`, `0x180D`, and `0x180A` are **visually confirmed** via nRF Connect screenshots and corroborated by live `uiautomator` UI hierarchy dumps (`0x180A`) and `BluetoothGatt` `logcat`.
  - **7 allowlisted standard characteristic reads** were executed and verified with per-UUID `FireOSBle` telemetry (`status=0` for all 7 reads in Run 1 & Run 2; see [live-ble-validation-run1.md](./evidence/live-ble-validation-run1.md) and [live-ble-validation-run2.md](./evidence/live-ble-validation-run2.md)).
  - **No actual notification payloads have been captured yet.**
  - Machine-readable nRF Connect log export is still pending for final UUID/property verification across the remaining unexpanded services (including the 10th service).

---

## 1. Evidence Confidence Tiers

1. **UUID & Properties Confirmed Visually** (nRF Connect `CLIENT` screenshots + live `uiautomator` dump):
   - All 9 primary service UUIDs.
   - Full characteristic lists and properties for `0x180F` (Battery Service), `0x180D` (Heart Rate), and `0x180A` (Device Information).
2. **Values Actually Read** (`com.fireos.ble.prototype` live GATT reads, `status=0` on `2026-12-26 20:20:24`–`20:20:26`):
   - `0x2A19` Battery Level: **`72%`**
   - `0x2A29` Manufacturer Name String: **`MOYOUNG-V2`**
   - `0x2A28` Software Revision String: **`MOY-DXC3-2.0.4`**
   - `0x2A38` Body Sensor Location: **`Other`** (raw enum `0`)
   - `0x2A24` Model Number String, `0x2A27` Hardware Revision String, `0x2A26` Firmware Revision String: **Read succeeded (`status=0`), watch returned empty/NUL-only string (`""`)**
3. **Notifications Actually Received**:
   - **None** captured yet. Note: `BluetoothGatt` `logcat` showed nRF Connect calling `setCharacteristicNotification(..., enable: true)` on 8 notify/indicate UUIDs during initial discovery (and `BluetoothLeBasicConnection.onCharacteristicChanged` at `20:00:00.063`), which has not yet been exported or parsed into payloads.
4. **Capabilities Inferred / Cross-Referenced, Not Yet Verified on Live Watch**:
   - Internal characteristics of `0x1800`, `0x1801`, `000001ff-3c17-d293-8e48-14fe2e4da212`, `0000d0ff-3c17-d293-8e48-14fe2e4da212`, `0xFEE7`, and `0xFEEA` (currently collapsed in UI; only partial clues from `logcat` and Da Fit DEX).

---

## 2. Primary GATT Services (`CLIENT` View)

| # | Service UUID | Display Name | Classification | Expansion / Verification Status |
| --- | --- | --- | --- | --- |
| 1 | `0x1801` (`00001801-0000-1000-8000-00805f9b34fb`) | Generic Attribute | Standard Bluetooth SIG | Collapsed in UI; Service Changed `0x2A05` seen in `logcat` |
| 2 | `0x1800` (`00001800-0000-1000-8000-00805f9b34fb`) | Generic Access | Standard Bluetooth SIG | Collapsed in UI |
| 3 | `000001ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor | Collapsed in UI |
| 4 | `0x180F` (`0000180f-0000-1000-8000-00805f9b34fb`) | Battery Service | Standard Bluetooth SIG | **Expanded & confirmed visually** (screenshot) |
| 5 | `0x180A` (`0000180a-0000-1000-8000-00805f9b34fb`) | Device Information | Standard Bluetooth SIG | **Expanded & confirmed visually** (screenshot + `uiautomator`) |
| 6 | `0000d0ff-3c17-d293-8e48-14fe2e4da212` | Unknown Service | Proprietary 128-bit Vendor | Collapsed in UI; exact 8-hex prefix `0000d0ff` corroborated by `uiautomator` dump & Da Fit DEX (verify in export) |
| 7 | `0xFEE7` | Unknown Service | 16-bit Vendor / Assigned | Collapsed in UI; `fea1` / `fee7` present in Da Fit DEX |
| 8 | `0xFEEA` | Unknown Service | 16-bit Vendor / Assigned | Collapsed in UI; `feea` / `fee1` / `fee2` / `fee3` present in Da Fit DEX |
| 9 | `0x180D` (`0000180d-0000-1000-8000-00805f9b34fb`) | Heart Rate | Standard Bluetooth SIG | **Expanded & confirmed visually** (screenshot) |

*(Android `BluetoothGatt` reports `Services discovered=10`, so **1 additional service** remains below/outside the initial 9-service viewport; scroll check and exported nRF Connect log are required to identify it.)*

---

## 3. Confirmed Characteristics (Visually Verified in `CLIENT` View)

### Battery Service — `0x180F`

| Characteristic | UUID | Properties | Descriptors | Observed Value |
| --- | --- | --- | --- | --- |
| Battery Level | `0x2A19` | `READ`, `NOTIFY` | CCCD `0x2902` | **`72%`** (`status=0`) |

### Heart Rate Service — `0x180D`

| Characteristic | UUID | Properties | Descriptors | Observed Value / Safety |
| --- | --- | --- | --- | --- |
| Heart Rate Measurement | `0x2A37` | `NOTIFY` | CCCD `0x2902` | No notifications captured yet |
| Body Sensor Location | `0x2A38` | `READ` | — | **`Other`** (`0`, `status=0`) |
| Heart Rate Control Point | `0x2A39` | `WRITE` | — | **Do NOT write** |

### Device Information Service — `0x180A`

| Characteristic | UUID | Properties | Observed Value / Safety |
| --- | --- | --- | --- |
| Manufacturer Name String | `0x2A29` | `READ` | **`MOYOUNG-V2`** (`status=0`) |
| Model Number String | `0x2A24` | `READ` | Empty/NUL payload (`""`, `status=0`) |
| Serial Number String | `0x2A25` | `READ` | **Excluded — do NOT read or publish** |
| Hardware Revision String | `0x2A27` | `READ` | Empty/NUL payload (`""`, `status=0`) |
| Firmware Revision String | `0x2A26` | `READ` | Empty/NUL payload (`""`, `status=0`) |
| Software Revision String | `0x2A28` | `READ` | **`MOY-DXC3-2.0.4`** (`status=0`) |
| System ID | `0x2A23` | `READ` | **Excluded — do NOT read or publish** |
| IEEE 11073-20601 Regulatory Certification Data List | `0x2A2A` | `READ` | Not read |
| PnP ID | `0x2A50` | `READ` *(visually in screenshot; full title & UUID confirmed in `uiautomator`, verify full details in export)* | Not read |

---

## 4. Unexpanded Services & Preliminary Observations (Not Yet Verified Characteristic-by-Characteristic)

### Observations from `BluetoothGatt` `logcat` (`PID 8819`, discovery callback registration)

During initial GATT service discovery, nRF Connect called `setCharacteristicNotification(..., enable: true)` for:

- `00002a05-0000-1000-8000-00805f9b34fb` (Service Changed — standard under `0x1801`)
- `00002a19-0000-1000-8000-00805f9b34fb` (Battery Level — confirmed under `0x180F`)
- `00002a37-0000-1000-8000-00805f9b34fb` (Heart Rate Measurement — confirmed under `0x180D`)
- `0000ff03-0000-1000-8000-00805f9b34fb` (parent service & properties unconfirmed — likely under `000001ff-3c17-...` or another vendor service; present in Da Fit DEX)
- `0000fea1-0000-1000-8000-00805f9b34fb` (parent service & properties unconfirmed — hypothesized under `0xFEE7`; present in Da Fit DEX)
- `0000fee1-0000-1000-8000-00805f9b34fb` (parent service & properties unconfirmed — hypothesized under `0xFEEA`; present in Da Fit DEX)
- `0000fee3-0000-1000-8000-00805f9b34fb` (parent service & properties unconfirmed — hypothesized under `0xFEEA`; present in Da Fit DEX)
- `0000fd04-0000-1000-8000-00805f9b34fb` (parent service & properties unconfirmed)

### Da Fit DEX Cross-Reference (`com.crrepa.band.dafit`)

Static string search of installed Da Fit DEX files (`2.9.28-24-gf2611b7c4f`) confirms Da Fit references:
- `0000d0ff-3c17-d293-8e48-14fe2e4da212` (exact match for live service #6)
- Related `-3c17-d293-8e48-14fe2e4da212` UUIDs (`00006287`, `00006387`, `00006487`, `00006587`, `020002fd`)
- `0000ff01`–`0000ff04`, `fee7`/`fea1`, `feea`/`fee1`/`fee2`/`fee3`

*These DEX references do **not** establish that every such characteristic exists on the Fire-Boltt 162; live expansion and export are required.*

---

## 5. Read-Only Next Experiments Plan

1. **Read-only standard characteristic reads** (single `READ` tap in nRF Connect, no writes, no CCCD changes):
   - Battery Level (`0x2A19`)
   - Manufacturer Name (`0x2A29`)
   - Model Number (`0x2A24`)
   - Hardware Revision (`0x2A27`)
   - Firmware Revision (`0x2A26`)
   - Software Revision (`0x2A28`)
   - Body Sensor Location (`0x2A38`)
2. **Privacy & safety guards**:
   - **Do NOT read or publish** Serial Number String (`0x2A25`).
   - **Do NOT write** to Heart Rate Control Point (`0x2A39`) or any proprietary characteristic.
3. **Expand remaining 6 services & export log**:
   - Expand `0x1801`, `0x1800`, `000001ff-3c17-...`, `0000d0ff-3c17-...`, `0xFEE7`, and `0xFEEA`, confirm bottom of service list, and export nRF Connect log to `docs/reverse-engineering/evidence/`.
