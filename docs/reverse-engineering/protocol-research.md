# Stage D — Protocol Research & Public Ecosystem Comparison

- **Date**: `2026-12-26`
- **Target Hardware**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`, faulty unit)
- **Companion App**: `Da Fit` (`com.crrepa.band.dafit` `2.9.28-24-gf2611b7c4f`)

> [!IMPORTANT]
> This document strictly separates **confirmed live observations** on `FireBoltt 162`, **static binary references** in the installed Da Fit APK, and **hypotheses** derived from public reverse-engineering and Bluetooth SIG documentation.

---

## 1. Confirmed Facts vs. Da Fit References vs. Public Hypotheses

| Service / Component | Confirmed on Live Watch (`E5:4B:CC:30:84:85`) | Da Fit DEX Binary Reference | Public Ecosystem Hypothesis (Gadgetbridge / Realtek / SIG) | Confidence |
| --- | --- | --- | --- | --- |
| **`0x1800` Generic Access** | Present (`PRIMARY SERVICE`, `CLIENT` view) | Standard GAP | Standard BLE device name / appearance characteristics (`0x2A00`, `0x2A01`) | Service confirmed; internals pending expansion |
| **`0x1801` Generic Attribute** | Present (`PRIMARY SERVICE`); `0x2A05` Service Changed seen in `BluetoothGatt` `logcat` | Standard GATT | Standard Service Changed indication (`0x2A05`) | Service confirmed; internals pending expansion |
| **`0x180F` Battery Service** | Present; `0x2A19` Battery Level (`READ`, `NOTIFY`, CCCD `0x2902`) confirmed visually | `0000180f-...`, `00002a19-...` | Standard Bluetooth SIG Battery Percentage (`0–100%` uint8) | **Confirmed** (value not yet read) |
| **`0x180A` Device Information** | Present; `0x2A29`, `0x2A24`, `0x2A25`, `0x2A27`, `0x2A26`, `0x2A28`, `0x2A23`, `0x2A2A`, `0x2A50` (`READ`) confirmed | `0000180a-...`, `2a23`, `2a29`, `2a50` | Standard Bluetooth SIG UTF-8 hardware/firmware/manufacturer metadata | **Confirmed** (values not yet read) |
| **`0x180D` Heart Rate** | Present; `0x2A37` (`NOTIFY`, `0x2902`), `0x2A38` (`READ`), `0x2A39` (`WRITE`) confirmed visually | — | Standard Bluetooth SIG Heart Rate Measurement, Body Sensor Location, Control Point | **Confirmed** (values/notifications not yet captured) |
| **`0xFEEA`** | Present (`PRIMARY SERVICE`); `0000fee1` and `0000fee3` seen in `setCharacteristicNotification()` `logcat` | `feea`, `fee1`, `fee2`, `fee3` | **Gadgetbridge MoYoung / Da Fit (`Crrepa`) primary command & data service** (`FEE1`/`FEE2`/`FEE3` TX/RX channels) | Service confirmed; sub-characteristics & opcodes **hypothesized** pending expansion |
| **`0xFEE7`** | Present (`PRIMARY SERVICE`); `0000fea1` seen in `setCharacteristicNotification()` `logcat` | `fee7`, `fea1` | **Tencent / WeChat Sports compatibility service** (`0xFEE7` with `0xFEA1`/`0xFEA2` step/pedometer characteristics) | Service confirmed; role **hypothesized** pending expansion |
| **`0000d0ff-3c17-d293-8e48-14fe2e4da212`** | Present (`PRIMARY SERVICE`, corroborated by `uiautomator` dump) | `0000d0ff-3c17-d293-8e48-14fe2e4da212` | **Realtek (Realsil) RTL8762x/RTL8763x OTA / DFU & Version Service** (`ffd1`–`ffd4` control/patch info) — **HIGH RISK: do not write** | Service confirmed; Realtek OTA identity **strongly supported** by public Realtek UUIDs |
| **`000001ff-3c17-d293-8e48-14fe2e4da212`** | Present (`PRIMARY SERVICE` in `CLIENT` view); `0000ff03` seen in `logcat` (parent service unconfirmed) | `0000ff01`–`0000ff04` and `-3c17-d293-8e48-14fe2e4da212` family | **Realtek vendor-specific command / telemetry channel** | Service confirmed; sub-characteristics & role **hypothesized** pending expansion |
| **Dual-Mode Classic HFP (`HeadsetService`)** | `HeadsetService` connected (`E5:4B:CC:30:84:85`), `A2dpService` disconnected; `[ DUAL ]` link keys (`BR: UNAUTH_COMB`, `LE: LID`) | `BtBluetoothDeviceManager`, `0x111E` (HFP) | Bluetooth calling capability over Classic HFP alongside BLE GATT data link | **Confirmed** |

---

## 2. Key Architectural Implications for FireOS

1. **Chipset Family Indicator (Hypothesis)**:
   - The presence of both `000001ff-3c17-d293-8e48-14fe2e4da212` and `0000d0ff-3c17-d293-8e48-14fe2e4da212` alongside `0xFEEA` and Classic BT HFP strongly points to a **Realtek BLE + BR/EDR dual-mode SoC** (RTL8762x / RTL8763x class) running a **MoYoung / Crrepa (Da Fit)** firmware stack.
2. **Comparison with Gadgetbridge**:
   - Gadgetbridge's `MoYoung` / `DaFit` handler targets service `0xFEEA` (`FEE1` notify, `FEE2` write, `FEE3` notify/write) for proprietary watch commands, sync, and notifications.
   - Unlike older bands that hide battery and device metadata strictly inside proprietary `0xFEEA` frames, the Fire-Boltt 162 **also** exposes standard Bluetooth SIG `0x180F` (Battery Service) and `0x180A` (Device Information).
3. **Diagnostic Relevance to the Faulty Battery-Drain Unit**:
   - Because `E5:4B:CC:30:84:85` keeps **both** a BLE GATT connection (`interval=24, latency=9, timeout=500`, `mtu=247`) and an active Classic Bluetooth **HFP** (`HeadsetService`) link, future power/behavior comparisons between the faulty watch and the untouched working watch should track both BLE activity (Da Fit minute-boundary `writeCharacteristic()` bursts) and Classic HFP state, strictly without modifying firmware or factory-resetting either unit.
4. **Safety Boundaries Confirmed by Stage D**:
   - `0000d0ff-3c17-d293-8e48-14fe2e4da212` is associated with Realtek OTA/DFU control; **never write** to its characteristics (`ffd1`, etc.).
   - `0x2A39` (Heart Rate Control Point) and proprietary `0xFEEA` / `000001ff` write characteristics remain **off-limits** during read-only Phase 0 and initial client prototyping.

---

## 3. Public References

- Gadgetbridge project & MoYoung/Da Fit protocol notes: <https://gadgetbridge.org>
- Public Realtek (`-3c17-d293-8e48-14fe2e4da212`) `0xD0FF` / `0x01FF` BLE service documentation (Realtek RTL8762x/RTL8763x GATT profiles)
- Bluetooth SIG Assigned Numbers & GATT Specifications (`0x1800`, `0x1801`, `0x180A`, `0x180D`, `0x180F`)
