# Fire-Boltt 162 BLE Services & GATT Profile (Authoritative 10-Service Inventory)

- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain unit
- **Connection Status**: `CONNECTED` and `BONDED` (`mtu=247`, coexisting with Da Fit `appId=8` and nRF Connect `appId=9`/`10`)
- **Authoritative Source**: `FireOSBle` `BluetoothGatt.services` discovery trace (`PID 19031`, `2026-12-26 20:35:47`, [full-gatt-inventory-run3.md](./evidence/full-gatt-inventory-run3.md)), corroborating earlier nRF Connect `CLIENT` screenshots.

---

## 1. Evidence Confidence Tiers

1. **Services, Characteristic UUIDs, Properties & Descriptors Confirmed Live** (`PID 19031` `FireOSBle` trace):
   - All **10** primary GATT services (`SVC[0]`–`SVC[9]`), all **42** characteristics, their exact property bitmasks, and CCCD (`0x2902`) descriptors.
2. **Values Actually Read** (standard read-only characteristics, `status=0`):
   - `0x2A19` Battery Level: **`71%`–`72%`** (`bytes=1`)
   - `0x2A29` Manufacturer Name String: **`MOYOUNG-V2`** (`bytes=10`)
   - `0x2A28` Software Revision String: **`MOY-DXC3-2.0.4`** (`bytes=14`)
   - `0x2A38` Body Sensor Location: **`Other`** (`0`, `bytes=1`)
   - `0x2A24` Model Number, `0x2A27` Hardware Revision, `0x2A26` Firmware Revision: **Verified `0`-byte empty (`bytes=0`, `status=0`)**
3. **Values Not Read (Privacy / Safety / Pending)**:
   - Excluded PII/device IDs: `0x2A25` (Serial Number), `0x2A23` (System ID), `0xFFD2` (hypothesized Realtek OTA MAC), `0xFEC9` (hypothesized WeChat MAC).
   - Pending safe read exploration: `0x1800` (`0x2A00`, `0x2A01`, `0x2A04`, `0x2AA6`), `0x1801` (`0x2B3A`), `0x180A` (`0x2A2A`, `0x2A50`), and vetted proprietary `READ` characteristics (see Section 5).
4. **Notifications Actually Received**:
   - **None** subscribed or decoded yet (all proprietary CCCDs remain untouched).

---

## 2. Complete 10-Service × 42-Characteristic GATT Inventory

### `SVC[0]` — Generic Attribute (`00001801-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Status / Notes |
| --- | --- | --- | --- | --- |
| Service Changed | `00002a05-0000-1000-8000-00805f9b34fb` | `INDICATE` | `0x2902` | Standard SIG; do not modify |
| Server Supported Features | `00002b3a-0000-1000-8000-00805f9b34fb` | `READ` | — | Standard SIG; safe to read |

### `SVC[1]` — Generic Access (`00001800-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Status / Notes |
| --- | --- | --- | --- | --- |
| Device Name | `00002a00-0000-1000-8000-00805f9b34fb` | `READ` | — | Standard SIG; safe to read |
| Appearance | `00002a01-0000-1000-8000-00805f9b34fb` | `READ` | — | Standard SIG; safe to read |
| Peripheral Preferred Connection Parameters | `00002a04-0000-1000-8000-00805f9b34fb` | `READ` | — | Standard SIG; safe to read |
| Central Address Resolution | `00002aa6-0000-1000-8000-00805f9b34fb` | `READ` | — | Standard SIG; safe to read |

### `SVC[2]` — Realtek Vendor Channel (`000001ff-3c17-d293-8e48-14fe2e4da212`, Proprietary)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Role / Risk Assessment |
| --- | --- | --- | --- | --- |
| `0000ff02-0000-1000-8000-00805f9b34fb` | `WRITE` | — | `3` occurrences | Vendor write channel; **do not write** |
| `0000ff03-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | `2` occurrences | Vendor notify channel; keep unsubscribed |
| `0000ff04-0000-1000-8000-00805f9b34fb` | `READ, WRITE` | — | `1` occurrence | Note: `READ, WRITE` (not notify); low-risk read candidate, never write |

### `SVC[3]` — Battery Service (`0000180f-0000-1000-8000-00805f9b34fb`, SIG)

| Characteristic | UUID | Properties | Descriptors | Observed Value |
| --- | --- | --- | --- | --- |
| Battery Level | `00002a19-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | **`71%`–`72%`** (`bytes=1`, `status=0`) |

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
| IEEE 11073-20601 Regulatory Cert. | `00002a2a-0000-1000-8000-00805f9b34fb` | `READ` | Unread (safe optional read) |
| PnP ID | `00002a50-0000-1000-8000-00805f9b34fb` | `READ` | Unread (safe optional read) |

### `SVC[5]` — Realtek OTA / DFU & Image Info (`0000d0ff-3c17-d293-8e48-14fe2e4da212`, Proprietary)

| UUID | Properties | Da Fit DEX Matches | Hypothesized Role (Realtek DFU SDK) & Safety |
| --- | --- | --- | --- |
| `0000ffd1-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | `3` occurrences | OTA Control / Enter DFU — **HIGH RISK: NEVER WRITE** |
| `0000ffd2-0000-1000-8000-00805f9b34fb` | `READ` | `2` occurrences | Hypothesized OTA Device BD_ADDR/MAC — **exclude from reading/publishing** |
| `0000ffd3-0000-1000-8000-00805f9b34fb` | `READ` | `5` occurrences | Hypothesized Realtek OTA Patch Version — safe `READ`-only candidate |
| `0000ffd4-0000-1000-8000-00805f9b34fb` | `READ` | `1` occurrence | Hypothesized Realtek OTA App Version — safe `READ`-only candidate |
| `0000fff1-0000-1000-8000-00805f9b34fb` | `READ` | `3` occurrences | Hypothesized Realtek OTA Device Info — safe `READ`-only candidate |
| `0000ffe0-0000-1000-8000-00805f9b34fb` | `READ` | `2` occurrences | Realtek DFU / vendor info read candidate (unread) |
| `0000ffe1-0000-1000-8000-00805f9b34fb` | `READ` | `5` occurrences | Realtek DFU / vendor info read candidate (unread) |
| `0000fff3-0000-1000-8000-00805f9b34fb` | `READ` | `3` occurrences | Realtek DFU bank/image read candidate (unread) |
| `0000fff4-0000-1000-8000-00805f9b34fb` | `READ` | `3` occurrences | Realtek DFU bank/image read candidate (unread) |
| `0000fff5-0000-1000-8000-00805f9b34fb` | `READ` | `4` occurrences | Realtek DFU bank/image read candidate (unread) |

### `SVC[6]` — Vendor Service `0xFEE7` (`0000fee7-0000-1000-8000-00805f9b34fb`, Vendor 16-bit)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Hypothesized Role & Safety |
| --- | --- | --- | --- | --- |
| `0000fea1-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | `2` occurrences | Hypothesized WeChat/Tencent Simple Sport step data (`READ` candidate; do not subscribe) |
| `0000fec9-0000-1000-8000-00805f9b34fb` | `READ` | — | `0` occurrences | Hypothesized WeChat AirSync MAC identifier — **exclude from reading/publishing** |

### `SVC[7]` — Vendor Service `0xFEEA` (`0000feea-0000-1000-8000-00805f9b34fb`, MoYoung / Da Fit)

| UUID | Properties | Descriptors | Da Fit DEX Matches | Hypothesized Role & Safety |
| --- | --- | --- | --- | --- |
| `0000fee1-0000-1000-8000-00805f9b34fb` | `READ, NOTIFY` | `0x2902` | `4` occurrences | Primary MoYoung/Da Fit RX/Notify channel (`READ` candidate; do not subscribe yet) |
| `0000fee2-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `3` occurrences | Primary MoYoung/Da Fit TX command pipe — **do not write** |
| `0000fee3-0000-1000-8000-00805f9b34fb` | `NOTIFY` | `0x2902` | `4` occurrences | Secondary MoYoung/Da Fit sensor/health notify — keep unsubscribed |
| `0000fee5-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `4` occurrences | Bulk/watchface TX pipe — **do not write** |
| `0000fee6-0000-1000-8000-00805f9b34fb` | `WRITE_NO_RESPONSE` | — | `3` occurrences | Auxiliary TX pipe — **do not write** |
| `0000fee4-0000-1000-8000-00805f9b34fb` | `READ` | — | `0` occurrences | Unused/legacy `READ` characteristic (no DEX reference; unread) |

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
| `0x2A19` Battery Level | `0x180F` | `READ, NOTIFY` | `0x2902` | Standard SIG battery percentage; **low risk** | Safe when explicitly enabled |
| `0x2A37` HR Measurement | `0x180D` | `NOTIFY` | `0x2902` | Standard SIG optical HR stream; **low risk** | Requires explicit approval |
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
- **Proprietary `READ` characteristics**: None of the proprietary `READ` characteristics have been read yet, so **no live evidence** currently confirms model, hardware revision, firmware revision, device capabilities, or protocol version from proprietary services — they remain **unavailable / unverified** until read.
- **Hypotheses for safe metadata candidates**: Realtek DFU documentation and Da Fit's `com.realsil.sdk.dfu` DEX references indicate `0xFFD3` (Patch Version), `0xFFD4` (App Version), and `0xFFF1` (Device Info) inside `0000d0ff-3c17-...` are the most likely read-only firmware/hardware metadata sources.

---

## 5. Safe Next Read-Only Experiments (Strictly No Writes / No CCCDs)

1. **Standard SIG `READ`-only completions (zero risk)**:
   - `0x1800`: `0x2A00` (Device Name), `0x2A01` (Appearance), `0x2A04` (PPCP), `0x2AA6` (Central Address Resolution)
   - `0x1801`: `0x2B3A` (Server Supported Features)
   - `0x180A`: `0x2A2A` (Regulatory Cert List), `0x2A50` (PnP ID)
2. **Vetted Realtek `0xD0FF` version/info `READ`-only inspection (exclude `0xFFD2` MAC & never touch `0xFFD1` write)**:
   - `0xFFD3` (Patch Version), `0xFFD4` (App Version), `0xFFF1` (Device Info), followed by `0xFFE0`, `0xFFE1`, `0xFFF3`, `0xFFF4`, `0xFFF5` (purely `READ` property, decode raw hex byte length without assuming format).
3. **Other proprietary `READ` candidates (exclude `0xFEC9` MAC)**:
   - `0xFF04` (read-only), `0xFEA1` (read-only), `0xFEE1` / `0xFEE4` (read-only; note `0xFEE4` is absent from Da Fit DEX so likely empty/static).
