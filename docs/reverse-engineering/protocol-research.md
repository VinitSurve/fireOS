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
| **`0xFEEA`** | Present (`SVC[7]`); `0xFEE1` (`READ, NOTIFY`, `9B` zeroed idle), `0xFEE4` (`READ`, `6B` MAC-matching — now excluded/redacted), `0xFEE2`/`0xFEE3`/`0xFEE5`/`0xFEE6` | `classes9.dex` `m5/b` (`feea`, `fee1`–`fee3`, `fee5`–`fee6`; no `fee4` ref) | **Gadgetbridge MoYoung / Da Fit (`Crrepa`) primary command & data service**; `0xFEE4` exposes watch MAC (`6B`) | `0xFEE1` idle buffer & `0xFEE4` MAC leak **confirmed**; write opcodes unexercised |
| **`0xFEE7`** | Present (`SVC[6]`); `0xFEA1` (`READ, NOTIFY`, `10B` `[07 00 ... 00]`), `0xFEC9` (`READ`, excluded) | `classes9.dex` `f5/b` (`fee7`, `fee8`, `fee9`); no `fea1` DEX ref | **Tencent / WeChat Sports service** (`0xFEC9` AirSync MAC; `0xFEA1` step/status) | `0xFEA1` 10-byte payload **confirmed opaque**; internal layout **unverified** |
| **`0000d0ff-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[5]`); `0xFFF3`=`0x0014`, `0xFFF1`=`13B` (`icType=0x0B/BB2`, `spec=1`, `mtu=247`), `0xFFE0`=`62B` (`10` images `0x2790..0x279D`), `0xFFF4`=`55B` (`9` sizes), `0xFFE1`/`0xFFF5`=`0B`, `0xFFD3`/`0xFFD4`=`status=10` | `classes13.dex` `com.realsil.sdk.dfu.p.a/b`, `m.o`, `l.a`, `ImageVersionInfoParser`, `image.a`–`d` | **Realtek DFU SDK (`protocolType=0x0014` on `BB2` SoC)** | **Confirmed & Decoded** (`0xFFD1` write / `0xFFD2` MAC remain strictly blocked) |
| **`000001ff-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[2]`); `0xFF04` (`READ, WRITE`, `0B` empty when read), `0xFF02` (`WRITE`), `0xFF03` (`NOTIFY`, `0x2902`) | `classes6.dex` `G4/a` (`ff01`–`ff04`), `H4/e` (`ff03` notify) | **Realtek vendor-specific command / telemetry channel** | `0xFF04` `0B` read **confirmed**; `0xFF02`/`0xFF03` runtime role **hypothesized** |
| **`000002fd-3c17-d293-8e48-14fe2e4da212`** | Present (`SVC[9]`, 10th service); `0xFD03` (`WRITE_NO_RESPONSE, WRITE`), `0xFD04` (`NOTIFY`, `0x2902`) confirmed live; zero `READ` chars | `02fd` (2), `fd03` (1), `fd04` (1) + `020002fd-3c17-...` in `classes13.dex` alongside `com.realsil.sdk.dfu` | **Realtek (`-3c17-d293-8e48-14fe2e4da212`) vendor write/notify service** | Characteristics confirmed; runtime role **unconfirmed** (do not write/subscribe) |
| **Dual-Mode Classic HFP (`HeadsetService`)** | `HeadsetService` connected (`E5:4B:CC:30:84:85`), `A2dpService` disconnected; `[ DUAL ]` link keys (`BR: UNAUTH_COMB`, `LE: LID`) | `BtBluetoothDeviceManager`, `0x111E` (HFP) | Bluetooth calling capability over Classic HFP alongside BLE GATT data link | **Confirmed** |

---

## 2. Key Architectural Implications for FireOS

1. **Chipset Family Confirmed via Realtek `0xD0FF` (`0xFFF3`/`0xFFF1`)**:
   - Reading `0xFFF3` (`0x0014`) and `0xFFF1` (`13` bytes), cross-referenced directly with Da Fit's `com.realsil.sdk.dfu.p.b` and `com.realsil.sdk.dfu.l.a`, confirms **`icType = 0x0B` (`BB2`)**, `specVersion = 1`, `mtu = 247`, running **Realtek OTA protocol `0x0014`** under a **MoYoung / Crrepa (`MOYOUNG-V2`, `MOY-DXC3-2.0.4`)** application image (`1024 KiB` partition at `0x2793`). This cleanly explains `[ DUAL ]` Classic BT HFP + BLE coexistence on a Realtek dual-mode SoC.
2. **Comparison with Gadgetbridge**:
   - Gadgetbridge's `MoYoung` / `DaFit` handler targets service `0xFEEA` (`FEE1` notify, `FEE2` write, `FEE3` notify/write) for proprietary watch commands, sync, and notifications.
   - Unlike older bands that hide battery and device metadata strictly inside proprietary `0xFEEA` frames, the Fire-Boltt 162 **also** exposes standard Bluetooth SIG `0x180F` (Battery Service) and `0x180A` (Device Information).
3. **Diagnostic Relevance to the Faulty Battery-Drain Unit**:
   - Because `E5:4B:CC:30:84:85` keeps **both** a BLE GATT connection (`interval=24, latency=9, timeout=500`, `mtu=247`) and an active Classic Bluetooth **HFP** (`HeadsetService`) link, future power/behavior comparisons between the faulty watch and the untouched working watch should track both BLE activity (Da Fit minute-boundary `writeCharacteristic()` bursts) and Classic HFP state, strictly without modifying firmware or factory-resetting either unit.
4. **Safety Boundaries Confirmed by Stage D**:
   - `0000d0ff-3c17-d293-8e48-14fe2e4da212` is associated with Realtek OTA/DFU control; **never write** to its characteristics (`ffd1`, etc.).
   - `0x2A39` (Heart Rate Control Point) and proprietary `0xFEEA` / `000001ff` write characteristics remain **off-limits** during read-only Phase 0 and initial client prototyping.
5. **Notification, Utility & Companion Control Roadmap (`0xFEEA`)**:
   - Subsequent `dafit-base.apk` (`classes6.dex`–`classes9.dex`) analysis of `com.crrepa.ble.conn.CRPBleConnection`, `NotificationCollectorService`, and `LM4/q` (`0xFE 0xEA` packet framing) is documented in [notification-utility-protocol-and-roadmap.md](../architecture/notification-utility-protocol-and-roadmap.md), alongside Android-side notification/call/music/utility architecture and read-only `OpenGym` integration planning (Phase 2 HR streaming paused).

---

## 3. Public References

- Gadgetbridge project & MoYoung/Da Fit protocol notes: <https://gadgetbridge.org>
- Public Realtek (`-3c17-d293-8e48-14fe2e4da212`) `0xD0FF` / `0x01FF` BLE service documentation (Realtek RTL8762x/RTL8763x GATT profiles)
- Bluetooth SIG Assigned Numbers & GATT Specifications (`0x1800`, `0x1801`, `0x180A`, `0x180D`, `0x180F`)
