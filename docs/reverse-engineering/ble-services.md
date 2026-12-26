# Fire-Boltt 162 BLE Services & GATT Profile (Authoritative 10-Service Inventory)

- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain unit
- **Connection Status**: `CONNECTED` and `BONDED` (`mtu=247`, coexisting with Da Fit `appId=8` and nRF Connect `appId=9`/`10`)
- **Authoritative Sources**:
  - Inventory: `FireOSBle` `BluetoothGatt.services` discovery trace (`PID 19031`, `2026-12-26 20:35:47`, [full-gatt-inventory-run3.md](./evidence/full-gatt-inventory-run3.md))
  - Proprietary READs: `FireOSBle` Phase 0.5 trace (`PID 23102`, `2026-12-26 20:46:17–20:46:22`, [proprietary-read-probe-run4.md](./evidence/proprietary-read-probe-run4.md))
  - Standard GATT & CCCD Inspection: `FireOSBle` Phase 1 trace (`PID 29359`, `2026-12-26 21:07:09–21:08:59`, [standard-gatt-and-cccd-run5.md](./evidence/standard-gatt-and-cccd-run5.md))

---

## 1. Evidence Confidence Tiers

1. **Services, Characteristic UUIDs, Properties & Descriptors Confirmed Live** (`PID 19031` / `PID 23102` / `PID 29359` `FireOSBle` traces):
   - All **10** primary GATT services (`SVC[0]`–`SVC[9]`), all **42** characteristics, their exact property bitmasks, and CCCD (`0x2902`) descriptors.
2. **Values Actually Read** (`status=0` unless noted):
   - `0x2A00` Device Name: **`FireBoltt 162`** (`14B`, NUL-terminated)
   - `0x2A01` Appearance: **`Sports Watch (0x00C1)`** (`2B`)
   - `0x2A04` PPCP: **`00 00 00 00 00 00 00 00`** (unpopulated, `8B`)
   - `0x2AA6` Central Address Resolution: **`Not Supported (0)`** (`1B`)
   - `0x2B3A` Server Supported Features: **`None (00)`** (`1B`)
   - `0x2A19` Battery Level: **`70%`–`72%`** (`1B`)
   - `0x2A29` Manufacturer Name String: **`MOYOUNG-V2`** (`10B`)
   - `0x2A28` Software Revision String: **`MOY-DXC3-2.0.4`** (`14B`)
   - `0x2A2A` IEEE 11073 Regulatory Cert.: **`FE 00` + `"experimental"`** (`14B`)
   - `0x2A50` PnP ID: **`BT_SIG VID=0x005D (Realtek) PID=0x0000 ver=0x0100`** (`7B`)
   - `0x2A38` Body Sensor Location: **`Other`** (`0`, `1B`)
   - `0x2A24` Model Number, `0x2A27` Hardware Revision, `0x2A26` Firmware Revision: **Verified `0`-byte empty (`bytes=0`, `status=0`)**
   - `0xD0FF` Realtek X0014 DFU info: `0xFFF3` = `14 00` (`protocolType=0x0014`), `0xFFF1` = `13B` (`icType=0x0B/BB2`, `spec=1`, `flags=0x1D`, `tempBuf=345`, `mtu=247`), `0xFFE0` = `62B` (`10` images `0x2790..0x279D`), `0xFFF4` = `55B` (`9` flash partition sizes `8 KiB..1024 KiB`), `0xFFE1`/`0xFFF5` = `0B` empty, `0xFFD3`/`0xFFD4` = `status=10` (ATT `0x0A`, unsupported on `0x0014`).
   - `0x01FF` `0xFF04`: `0B` empty (`status=0`).
   - `0xFEE7` `0xFEA1`: `10B` (`07 00 00 00 00 00 00 00 00 00`; format unverified).
   - `0xFEEA` `0xFEE1`: `9B` (`00 00 00 00 00 00 00 00 00`; idle zero buffer).
   - `0xFEEA` `0xFEE4`: `6B` matched watch MAC -> **redacted pre-log and now permanently excluded**.
   - **Read-only CCCD (`0x2902`) inspection**: `0x2A19/0x2902` = `01 00` (`0x0001`), `0x2A37/0x2902` = `01 00` (`0x0001`).
3. **Values Never Read / Blocked (Privacy & Safety)**:
   - Excluded PII/device IDs: `0x2A25` (Serial Number), `0x2A23` (System ID), `0xFFD2` (Realtek OTA MAC), `0xFEC9` (WeChat AirSync MAC), and `0xFEE4` (`FEEA` MAC-matching read).
4. **Notifications**:
   - `0x2A19` Battery Level: local Android listener registered (`setCharacteristicNotification(..., true)`, `cccdWrite=false`); **`0` notifications received** during `21:07:09`–`21:08:59`.
   - `0x2A37` Heart Rate Measurement & all proprietary notify chars: **NOT registered / NOT subscribed** pending separate experiment approval.

---

## 2. Complete 10-Service × 42-Characteristic GATT Inventory

### `SVC[0]` — Generic Attribute (`00001801-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Status / Notes |
| --- | --- | --- | --- | --- |
| Service Changed | `00002a05-0000-1000-8000-00805f9b34fb` | `INDICATE` | `0x2902` | Standard SIG; do not modify |
| Server Supported Features | `00002b3a-0000-1000-8000-00805f9b34fb` | `READ` | — | **`None (0x00)`** (`1B`, `status=0`) |

### `SVC[1]` — Generic Access (`00001800-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Status / Notes |
| --- | --- | --- | --- | --- |
| Device Name | `00002a00-0000-1000-8000-00805f9b34fb` | `READ` | — | **`FireBoltt 162`** (`14B`, `status=0`) |
| Appearance | `00002a01-0000-1000-8000-00805f9b34fb` | `READ` | — | **`Sports Watch (0x00C1)`** (`2B`, `status=0`) |
| Peripheral Preferred Connection Parameters | `00002a04-0000-1000-8000-00805f9b34fb` | `READ` | — | **Unpopulated (`00 00 00 00 00 00 00 00`)** (`8B`, `status=0`) |
| Central Address Resolution | `00002aa6-0000-1000-8000-00805f9b34fb` | `READ` | — | **`Not Supported (0)`** (`1B`, `status=0`) |

### `SVC[2]` — Realtek Vendor Channel (`000001ff-3c17-d293-8e48-14fe2e4da212`, Proprietary)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Role / Risk Assessment |
| --- | --- | --- | --- | --- |
| `0000ff02-0000-1000-8000-00805f9b34fb` | `WRITE` | — | `3` occurrences | Vendor write channel; **do not write** |
| `0000ff03-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | `2` occurrences | Vendor notify channel; keep unsubscribed |
| `0000ff04-0000-1000-8000-00805f9b34fb` | `READ, WRITE` | — | `1` occurrence | Run 4: `status=0`, `0B` empty when idle; never write |

### `SVC[3]` — Battery Service (`0000180f-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Observed Value |
| --- | --- | --- | --- | --- |
| Battery Level | `00002a19-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | **`70%`–`72%`** (`bytes=1`, `status=0`) |

### `SVC[4]` — Device Information (`0000180a-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Observed Value / Policy |
| --- | --- | --- | --- |
| Manufacturer Name String | `00002a29-0000-1000-8000-00805f9b34fb` | `READ` | **`MOYOUNG-V2`** (`bytes=10`, `status=0`) |
| Model Number String | `00002a24-0000-1000-8000-00805f9b34fb` | `READ` | Empty (`bytes=0`, `status=0`; not retried) |
| Serial Number String | `00002a25-0000-1000-8000-00805f9b34fb` | `READ` | **Excluded — do NOT read or publish** |
| Hardware Revision String | `00002a27-0000-1000-8000-00805f9b34fb` | `READ` | Empty (`bytes=0`, `status=0`; not retried) |
| Firmware Revision String | `00002a26-0000-1000-8000-00805f9b34fb` | `READ` | Empty (`bytes=0`, `status=0`; not retried) |
| Software Revision String | `00002a28-0000-1000-8000-00805f9b34fb` | `READ` | **`MOY-DXC3-2.0.4`** (`bytes=14`, `status=0`) |
| System ID | `00002a23-0000-1000-8000-00805f9b34fb` | `READ` | **Excluded — do NOT read or publish** |
| IEEE 11073-20601 Regulatory Cert. | `00002a2a-0000-1000-8000-00805f9b34fb` | `READ` | **`FE 00` + `"experimental"`** (`14B`, `status=0`) |
| PnP ID | `00002a50-0000-1000-8000-00805f9b34fb` | `READ` | **`BT_SIG VID=0x005D (Realtek) PID=0x0000 ver=0x0100`** (`7B`, `status=0`) |

### `SVC[5]` — Realtek OTA / DFU & Image Info (`0000d0ff-3c17-d293-8e48-14fe2e4da212`, Proprietary)

| UUID | Properties | Da Fit DEX Matches | Hypothesized Role (Realtek DFU SDK) & Safety |
| --- | --- | --- | --- |
| `0000ffd1-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | `3` occurrences | OTA Control / Enter DFU — **HIGH RISK: NEVER WRITE** |
| `0000ffd2-0000-1000-8000-00805f9b34fb` | `READ` | `2` occurrences | Hypothesized OTA Device BD_ADDR/MAC — **exclude from reading/publishing** |
| `0000ffd3-0000-1000-8000-00805f9b34fb` | `READ` | `5` occurrences | Legacy Realtek Patch Version — Run 4: **`status=10`** (`ATT 0x0A` on `0x0014`); do not retry |
| `0000ffd4-0000-1000-8000-00805f9b34fb` | `READ` | `1` occurrence | Legacy Realtek App Version — Run 4: **`status=10`** (`ATT 0x0A` on `0x0014`); do not retry |
| `0000fff1-0000-1000-8000-00805f9b34fb` | `READ` | `3` occurrences | **Confirmed (`13B`)**: Realtek X0014 `DeviceInfo` (`ic=BB2/0x0B`, `spec=1`, `flags=0x1D`, `tempBuf=345`, `mtu=247`) |
| `0000ffe0-0000-1000-8000-00805f9b34fb` | `READ` | `2` DEX hits (`p/a`) | **Confirmed (`62B`)**: Active Image Version Table (`bank=0x00`, `10` images `0x2790..0x279D`) |
| `0000ffe1-0000-1000-8000-00805f9b34fb` | `READ` | `5` occurrences | **Confirmed (`0B`)**: secondary image-version bank empty |
| `0000fff3-0000-1000-8000-00805f9b34fb` | `READ` | `3` occurrences | **Confirmed (`2B`)**: Realtek OTA Protocol Type = `0x0014` (`20`) |
| `0000fff4-0000-1000-8000-00805f9b34fb` | `READ` | `3` DEX hits (`p/a`) | **Confirmed (`55B`)**: Image Section Size Table (`9` partitions `8 KiB..1024 KiB`) |
| `0000fff5-0000-1000-8000-00805f9b34fb` | `READ` | `4` occurrences | **Confirmed (`0B`)**: secondary section-size bank empty |

### `SVC[6]` — Vendor Service `0xFEE7` (`0000fee7-0000-1000-8000-00805f9b34fb`, Vendor 16-bit)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Hypothesized Role & Safety |
| --- | --- | --- | --- | --- |
| `0000fea1-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | `0` DEX refs (`f5/b` uses `fee7`/`8`/`9`) | **Confirmed (`10B`)**: `07 00 00 00 00 00 00 00 00 00` (format unverified; do not subscribe) |
| `0000fec9-0000-1000-8000-00805f9b34fb` | `READ` | — | `0` occurrences | Hypothesized WeChat AirSync MAC identifier — **exclude from reading/publishing** |

### `SVC[7]` — Vendor Service `0xFEEA` (`0000feea-0000-1000-8000-00805f9b34fb`, MoYoung / Da Fit)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Hypothesized Role & Safety |
| --- | --- | --- | --- | --- |
| `0000fee1-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | `4` occurrences | **Confirmed (`9B`)**: idle `00 00 00 00 00 00 00 00 00`; do not subscribe yet |
| `0000fee2-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `3` occurrences | Primary MoYoung/Da Fit TX command pipe — **do not write** |
| `0000fee3-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | `4` occurrences | Secondary MoYoung/Da Fit sensor/health notify — keep unsubscribed |
| `0000fee5-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `4` occurrences | Bulk/watchface TX pipe — **do not write** |
| `0000fee6-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `3` occurrences | Auxiliary TX pipe — **do not write** |
| `0000fee4-0000-1000-8000-00805f9b34fb` | `READ` | — | `0` occurrences | **Excluded (`6B` MAC-matching in Run 4)** — redacted pre-log; do NOT read or publish |

### `SVC[8]` — Heart Rate (`0000180d-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Observed Value / Policy |
| --- | --- | --- | --- | --- |
| Heart Rate Measurement | `00002a37-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | Unsubscribed (low risk; requires explicit approval) |
| Body Sensor Location | `00002a38-0000-1000-8000-00805f9b34fb` | `READ` | — | **`Other`** (`0`, `bytes=1`, `status=0`) |
| Heart Rate Control Point | `00002a39-0000-1000-8000-00805f9b34fb` | `WRITE` | — | **Do NOT write** |

### `SVC[9]` — 10th Service (`000002fd-3c17-d293-8e48-14fe2e4da212`, Proprietary Realtek)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Assessment |
| --- | --- | --- | --- | --- |
| `0000fd03-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE, WRITE` | — | `1` occurrence | Proprietary write pipe — **do not write** |
| `0000fd04-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | `1` occurrence | Proprietary notify pipe — keep unsubscribed |

*(Note: `classes13.dex` in Da Fit contains `020002fd-3c17-d293-8e48-14fe2e4da212` alongside `0000d0ff-3c17-d293-8e48-14fe2e4da212` and `com.realsil.sdk.dfu`, as well as `02fd`/`fd03`/`fd04` references; `000002fd-...` exposes **zero** `READ` characteristics.)*

---

## 3. Notification-Capable Characteristics & Risk Matrix

*(Note on `0xFEE7` vs `0xFEEA`: live inventory shows `0xFEA1` under `0xFEE7`, while `0xFEE1` and `0xFEE3` are under `0xFEEA`; `0xFF04` under `000001ff` is `READ, WRITE` rather than `NOTIFY`.)*

| Characteristic | Parent Service | Properties | CCCD | Identity & Risk Assessment | Subscription Decision |
| --- | --- | --- | --- | --- | --- |
| `0x2A19` Battery Level | `0x180F` | `READ, NOTIFY` | `0x2902` (`0x0001` remote) | Standard SIG battery percentage; local listener active (`cccdWrite=false`), `count=0` | Passive monitoring active; **no CCCD write needed** |
| `0x2A37` HR Measurement | `0x180D` | `NOTIFY` | `0x2902` (`0x0001` remote) | Standard SIG optical HR stream; **low risk** | **Requires separate experiment approval** |
| `0x2A05` Service Changed | `0x1801` | `INDICATE` | `0x2902` | Standard SIG GATT database change indication | OS-managed; do not alter |
| `0xFF03` | `000001ff-3c17-...` | `NOTIFY` | `0x2902` | Realtek vendor notify; **unknown trigger/payload** | **Do NOT subscribe yet** |
| `0xFF04` | `000001ff-3c17-...` | `READ, WRITE` | None | **Not notify-capable**; paired write/status register | **Do NOT write** |
| `0xFEA1` | `0xFEE7` | `READ, NOTIFY` | `0x2902` | Hypothesized WeChat/Tencent step notify; **medium risk** | **Do NOT subscribe yet** |
| `0xFEE1` | `0xFEEA` | `READ, NOTIFY` | `0x2902` | Primary MoYoung/Da Fit RX notify; **medium risk (active with Da Fit)** | **Do NOT subscribe yet** |
| `0xFEE3` | `0xFEEA` | `NOTIFY` | `0x2902` | Secondary MoYoung/Da Fit notify; **medium risk** | **Do NOT subscribe yet** |
| `0xFD04` | `000002fd-3c17-...` | `NOTIFY` | `0x2902` | Realtek vendor notify paired with `0xFD03`; **unverified role** | **Do NOT subscribe yet** |

---

## 4. Proprietary Metadata Availability Assessment

- **Confirmed unavailable in standard `0x180A`**: `Model Number` (`0x2A24`), `Hardware Revision` (`0x2A27`), and `Firmware Revision` (`0x2A26`) are verified `0`-byte empty responses (`bytes=0`, `status=0`). Only `Manufacturer Name` (`MOYOUNG-V2`) and `Software Revision` (`MOY-DXC3-2.0.4`) are populated.
- **Confirmed via Realtek `0xD0FF` (Run 4 + Da Fit `classes13.dex`)**:
  - Protocol version (`0xFFF3`): **`0x0014`** (`20`)
  - Hardware SoC family & capabilities (`0xFFF1`): **`icType=0x0B` (`BB2`)**, `specVersion=1`, `featureFlags=0x1D`, `otaTempBufferSize=345`, `mtu=247`.
  - Firmware component image IDs (`0xFFE0`) and flash section sizes (`0xFFF4`): 10 image slots (`OTA Header`, `Secure Boot Loader`, `App` `1024 KiB`, `DSP System`, `DSP App`, `DSP Config`, `App Config`, `Ext Image 0`, `Sys Patch`, `Stack Patch`) with raw `uint32` version words (human model/hardware marketing strings remain absent).

---

## 5. Safe Next Experiments (Pending Approval)

1. **Completed Standard SIG `READ`s (`0x1800`, `0x1801`, `0x180A`)**: All 7 remaining standard characteristics read cleanly with `status=0` in Run 5 ([standard-gatt-and-cccd-run5.md](./evidence/standard-gatt-and-cccd-run5.md)).
2. **Controlled Heart Rate (`0x2A37`) Notification Experiment (Requires Explicit Approval)**:
   - Because remote `0x2A37/0x2902` already reads `0x0001` over the shared bonded link, **Stage 1** proposes registering only local `setCharacteristicNotification(hrChar, true)` (`cccdWrite=false`) while wearing/measuring HR on the watch.
   - **Stage 2 (`writeDescriptor`)** remains gated on explicit separate approval and would only be requested if Stage 1 receives zero `0x2A37` packets.
3. **Do NOT retry or re-read**: `0xFFD3`/`0xFFD4` (`status=10` on `0x0014`), empty `0x2A24`/`0x2A26`/`0x2A27`, or sensitive MAC/IDs (`0x2A25`, `0x2A23`, `0xFFD2`, `0xFEC9`, `0xFEE4`).
