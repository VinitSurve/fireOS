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
| **`0x1800` Generic Access** | Present (`SVC[1]`); `0x2A00`, `0x2A01`, `0x2A04`, `0x2AA6` (`READ`) confirmed live | Standard GAP | Standard BLE GAP metadata & connection parameters | Characteristics confirmed; values unread |
| **`0x1801` Generic Attribute** | Present (`SVC[0]`); `0x2A05` (`INDICATE`, `0x2902`) and `0x2B3A` (`READ`) confirmed live | Standard GATT | Standard GATT Service Changed & Server Supported Features | Characteristics confirmed; `0x2B3A` unread |
| **`0x180F` Battery Service** | Present (`SVC[3]`); `0x2A19` (`READ`, `NOTIFY`, `0x2902`) confirmed; read **`71%`–`72%`** | `0000180f-...`, `00002a19-...` | Standard Bluetooth SIG Battery Percentage (`0–100%` uint8) | **Confirmed** |
| **`0x180A` Device Information** | Present (`SVC[4]`); all 9 chars confirmed; `0x2A29`=`MOYOUNG-V2`, `0x2A28`=`MOY-DXC3-2.0.4`, `0x2A24`/`2A27`/`2A26`=`0` bytes (`status=0`) | `0000180a-...`, `2a23`, `2a29`, `2a50` | Standard Bluetooth SIG UTF-8 hardware/firmware/manufacturer metadata | **Confirmed** |
| **`0x180D` Heart Rate** | Present (`SVC[8]`); `0x2A37` (`NOTIFY`, `0x2902`), `0x2A38`=`Other`, `0x2A39` (`WRITE`) | — | Standard Bluetooth SIG Heart Rate Measurement, Body Sensor Location, Control Point | **Confirmed** (`0x2A37` not subscribed) |
| **`0xFEEA`** | Present (`SVC[7]`); `0xFEE1` (`READ, NOTIFY`), `0xFEE2` (`WRITE_NO_RESPONSE`), `0xFEE3` (`NOTIFY`), `0xFEE5`/`0xFEE6` (`WRITE_NO_RESPONSE`), `0xFEE4` (`READ`) | `feea` (2), `fee1` (4), `fee2` (3), `fee3` (4), `fee5` (4), `fee6` (3), `fee4` (0) | **Gadgetbridge MoYoung / Da Fit (`Crrepa`) primary command & data service** | Characteristics confirmed; opcodes **hypothesized** |
| **`0xFEE7`** | Present (`SVC[6]`); `0xFEA1` (`READ, NOTIFY`, `0x2902`), `0xFEC9` (`READ`) | `fee7` (2), `fea1` (2), `fec9` (0) | **Tencent / WeChat Sports compatibility service** (`0xFEC9` often MAC; `0xFEA1` step data) | Characteristics confirmed; role **hypothesized** |
| **`0000d0ff-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[5]`); `0xFFD1` (`WRITE_NO_RESPONSE`) + 9 `READ` chars (`ffd2`–`ffd4`, `fff1`, `ffe0`, `ffe1`, `fff3`–`fff5`) | `com.realsil.sdk.dfu`, `d0ff` (3), `ffd1`–`ffd4`, `fff1`, `fff3`–`fff5`, `ffe0`–`ffe1` in DEX | **Realtek (`com.realsil.sdk.dfu`) OTA / DFU & Version Service** (`ffd3` patch ver, `ffd4` app ver, `fff1` info; `ffd2` MAC) | Characteristics confirmed; Realtek DFU identity **strongly supported** |
| **`000001ff-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[2]`); `0xFF02` (`WRITE`), `0xFF03` (`NOTIFY`, `0x2902`), `0xFF04` (`READ, WRITE`) confirmed live | `01ff` (9), `ff02` (3), `ff03` (2), `ff04` (1) DEX hits | **Realtek vendor-specific command / telemetry channel** | Characteristics confirmed; runtime opcodes **hypothesized** |
| **`000002fd-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[9]`, 10th service); `0xFD03` (`WRITE_NO_RESPONSE, WRITE`), `0xFD04` (`NOTIFY`, `0x2902`) confirmed live; zero `READ` chars | `02fd` (2), `fd03` (1), `fd04` (1) + `020002fd-3c17-...` in `classes13.dex` alongside `com.realsil.sdk.dfu` | **Realtek (`-3c17-d293-8e48-14fe2e4da212`) vendor write/notify service** | Characteristics confirmed; runtime role **unconfirmed** (do not write/subscribe) |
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
