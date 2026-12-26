# Stage C — Characteristic Discovery & UI Automation Assessment

- **Timestamp**: `2026-12-26 20:02` (IST)
- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty unit
- **Android Host**: `124c3bf00603` (Redmi 10 Prime `22011119TI`, MIUI 14 / Android 13)
- **Source Evidence**:
  - Three user-supplied nRF Connect `CLIENT` view screenshots (expanded `0x180F`, `0x180D`, `0x180A`)
  - Live `uiautomator` hierarchy dump of `no.nordicsemi.android.mcp` (`CLIENT` view, `CONNECTED` / `BONDED`)
  - `adb -s 124c3bf00603 shell input tap` UI automation feasibility check
  - Installed Da Fit (`com.crrepa.band.dafit` `2.9.28-24-gf2611b7c4f`) DEX UUID cross-reference
  - `/sdcard/Download` & `/sdcard/Documents` check: no exported nRF Connect log file saved yet

---

## 1. UI Automation Feasibility Check (Task 2)

Tested whether ADB UI automation can expand nRF Connect service rows non-destructively:

- `adb -s 124c3bf00603 shell input tap 950 2260` failed with:
  `java.lang.SecurityException: Injecting input events requires the caller (or the source of the instrumentation, if any) to have the INJECT_EVENTS permission.`
- **Conclusion**: On this MIUI 14 `user/release-keys` device without *USB debugging (Security settings)* enabled, ADB cannot inject touch events to expand UI rows. Service rows are expanded directly on-device by the operator and verified read-only via `uiautomator dump`, screenshots, and nRF Connect exports.

---

## 2. Live `uiautomator` Verification of Device Information (`0x180A`)

Observed live in `no.nordicsemi.android.mcp` `CLIENT` view (`connection_state: CONNECTED`, `bond_state: BONDED`):

- `0x180A` (`Device Information`, `PRIMARY SERVICE`):
  - `0x2A29` — `Manufacturer Name String` (`Properties: READ`)
  - `0x2A24` — `Model Number String` (`Properties: READ`)
  - `0x2A25` — `Serial Number String` (`Properties: READ`) *(must not be read or exposed publicly)*
  - `0x2A27` — `Hardware Revision String` (`Properties: READ`)
  - `0x2A26` — `Firmware Revision String` (`Properties: READ`)
  - `0x2A28` — `Software Revision String` (`Properties: READ`)
  - `0x2A23` — `System ID` (`Properties: READ`)
  - `0x2A2A` — `IEEE 11073-20601 Regulatory Certification Data List` (`Properties: READ`)
  - `0x2A50` — `PnP ID` (full UUID & name confirmed in live UI dump; `READ` property observed in screenshot)

---

## 3. Da Fit DEX UUID Cross-Reference (`com.crrepa.band.dafit`)

Read-only string search across installed Da Fit DEX files (`classes*.dex`, excluding ad-network assets) returned:

- Vendor 128-bit base `-3c17-d293-8e48-14fe2e4da212`:
  - `0000d0ff-3c17-d293-8e48-14fe2e4da212` *(matches live watch service #6)*
  - `00006287-3c17-d293-8e48-14fe2e4da212`
  - `00006387-3c17-d293-8e48-14fe2e4da212`
  - `00006487-3c17-d293-8e48-14fe2e4da212`
  - `00006587-3c17-d293-8e48-14fe2e4da212`
  - `020002fd-3c17-d293-8e48-14fe2e4da212`
- Other matching UUID/marker strings in Da Fit DEX:
  - `0000ff03-0000-1000-8000-00805f9b34fb`
  - `fee7`, `feea`, `fea1`, `fee1`, `fee2`, `fee3`

*(These DEX strings prove Da Fit implements the `-3c17-d293-8e48-14fe2e4da212`, `0xFEE7`, and `0xFEEA` service families; whether each sub-characteristic exists on the Fire-Boltt 162 still requires live expansion/export on the watch.)*

---

## 4. Safe Read-Only Test Plan (Next Experiments)

Perform **READ-only** operations in nRF Connect `CLIENT` view on the faulty `FireBoltt 162` (`E5:4B:CC:30:84:85`) — **no writes, no CCCD/notification changes, and no reading/exposing `0x2A25` Serial Number**:

| Priority | Service | Characteristic | UUID | Property | Safety Notes |
| --- | --- | --- | --- | --- | --- |
| 1 | `0x180F` | Battery Level | `0x2A19` | `READ` | Safe single read; do not toggle `0x2902` CCCD yet |
| 2 | `0x180A` | Manufacturer Name String | `0x2A29` | `READ` | Safe read-only identifier |
| 3 | `0x180A` | Model Number String | `0x2A24` | `READ` | Safe read-only identifier |
| 4 | `0x180A` | Hardware Revision String | `0x2A27` | `READ` | Safe read-only version string |
| 5 | `0x180A` | Firmware Revision String | `0x2A26` | `READ` | Safe read-only version string |
| 6 | `0x180A` | Software Revision String | `0x2A28` | `READ` | Safe read-only version string |
| 7 | `0x180D` | Body Sensor Location | `0x2A38` | `READ` | Safe read-only enum; **do NOT write `0x2A39` Heart Rate Control Point** |

**Explicitly excluded from reads / public logs**:
- `0x2A25` (`Serial Number String`) — **do not read or publish**.
- `0x2A39` (`Heart Rate Control Point`) — **`WRITE` property; do not write**.
