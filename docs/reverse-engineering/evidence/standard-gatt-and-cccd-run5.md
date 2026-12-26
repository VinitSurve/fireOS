# Phase 1 — Standard GATT Completion & Passive Sensor / CCCD Investigation (Run 5)

- **Timestamp**: `2026-12-26 21:07:09.438` – `21:08:59` (Redmi 10 Prime local time)
- **ADB Serial**: `124c3bf00603` (USB transport)
- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain watch
- **Android Client**: `com.fireos.ble.prototype` (`PID 29359`, `appId=11` in `dumpsys bluetooth_manager`)
- **Coexistence Check**: Da Fit (`com.crrepa.band.dafit`, `appId=8`) and nRF Connect (`no.nordicsemi.android.mcp`, `appId=9`/`10`) remained connected concurrently throughout the test.
- **No-Write Compliance**: Zero `writeCharacteristic` or `writeDescriptor` calls exist or ran.

---

## 1. Authoritative Sanitized `FireOSBle` Logcat Trace (`PID 29359`)

```text
12-26 21:07:09.489 D/BluetoothGatt(29359): setCharacteristicNotification() - uuid: 00002a19-0000-1000-8000-00805f9b34fb enable: true
12-26 21:07:09.492 I/FireOSBle(29359): PassiveNotifyLocal uuid=00002a19-0000-1000-8000-00805f9b34fb enabled=true cccdWrite=false
12-26 21:07:09.494 I/FireOSBle(29359): Services discovered=10, queuedReads=22 (chars=20, descs=2)
12-26 21:07:09.587 I/FireOSBle(29359): StdRead uuid=00002b3a-0000-1000-8000-00805f9b34fb status=0 bytes=1 hex=[00]
12-26 21:07:09.916 I/FireOSBle(29359): StdRead uuid=00002a00-0000-1000-8000-00805f9b34fb status=0 bytes=14 hex=[46 69 72 65 42 6F 6C 74 74 20 31 36 32 00]
12-26 21:07:10.240 I/FireOSBle(29359): StdRead uuid=00002a01-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[C1 00]
12-26 21:07:10.571 I/FireOSBle(29359): StdRead uuid=00002a04-0000-1000-8000-00805f9b34fb status=0 bytes=8 hex=[00 00 00 00 00 00 00 00]
12-26 21:07:10.901 I/FireOSBle(29359): StdRead uuid=00002aa6-0000-1000-8000-00805f9b34fb status=0 bytes=1 hex=[00]
12-26 21:07:11.232 I/FireOSBle(29359): PropRead uuid=0000ff04-0000-1000-8000-00805f9b34fb status=0 bytes=0 hex=[(empty)]
12-26 21:07:11.561 I/FireOSBle(29359): StdRead uuid=00002a19-0000-1000-8000-00805f9b34fb status=0 bytes=1 hex=[46]
12-26 21:07:11.891 I/FireOSBle(29359): StdRead uuid=00002a29-0000-1000-8000-00805f9b34fb status=0 bytes=10 hex=[4D 4F 59 4F 55 4E 47 2D 56 32]
12-26 21:07:12.224 I/FireOSBle(29359): StdRead uuid=00002a28-0000-1000-8000-00805f9b34fb status=0 bytes=14 hex=[4D 4F 59 2D 44 58 43 33 2D 32 2E 30 2E 34]
12-26 21:07:12.552 I/FireOSBle(29359): StdRead uuid=00002a2a-0000-1000-8000-00805f9b34fb status=0 bytes=14 hex=[FE 00 65 78 70 65 72 69 6D 65 6E 74 61 6C]
12-26 21:07:12.883 I/FireOSBle(29359): StdRead uuid=00002a50-0000-1000-8000-00805f9b34fb status=0 bytes=7 hex=[01 5D 00 00 00 00 01]
12-26 21:07:15.851 I/FireOSBle(29359): StdRead uuid=00002a38-0000-1000-8000-00805f9b34fb status=0 bytes=1 hex=[00]
12-26 21:07:16.182 I/FireOSBle(29359): DescRead char=00002a19-0000-1000-8000-00805f9b34fb desc=00002902-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[01 00] state="Notify Enabled (0x0001)"
12-26 21:07:16.510 I/FireOSBle(29359): DescRead char=00002a37-0000-1000-8000-00805f9b34fb desc=00002902-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[01 00] state="Notify Enabled (0x0001)"
```

---

## 2. Verified Newly Read Standard SIG Characteristics (`7` Completed)

| Service | UUID | Characteristic | Status | Bytes | Raw Hex | Decoded Value / Notes |
|---|---|---|---:|---:|---|---|
| `0x1800` | `0x2A00` | Device Name | `0` | `14` | `46 69 72 65 42 6F 6C 74 74 20 31 36 32 00` | **`FireBoltt 162`** (UTF-8, trailing NUL) |
| `0x1800` | `0x2A01` | Appearance | `0` | `2` | `C1 00` | `0x00C1` LE = **`Sports Watch`** |
| `0x1800` | `0x2A04` | Peripheral Preferred Connection Parameters | `0` | `8` | `00 00 00 00 00 00 00 00` | All zeros (**unpopulated** in firmware GAP table) |
| `0x1800` | `0x2AA6` | Central Address Resolution | `0` | `1` | `00` | **`Not Supported (0)`** |
| `0x1801` | `0x2B3A` | Server Supported Features | `0` | `1` | `00` | **`None (00)`** (EATT bit 0 = 0) |
| `0x180A` | `0x2A2A` | IEEE 11073-20601 Regulatory Cert. Data List | `0` | `14` | `FE 00 65 78 70 65 72 69 6D 65 6E 74 61 6C` | **`0xFE 0x00` + `"experimental"`** (Realtek SDK placeholder) |
| `0x180A` | `0x2A50` | PnP ID | `0` | `7` | `01 5D 00 00 00 00 01` | `Vendor ID Source=0x01 (Bluetooth SIG)`, **`Vendor ID=0x005D` (Realtek Semiconductor Corp.)**, `PID=0x0000`, `ver=0x0100` |

*(Plus all previously verified reads remained consistent: `0x2A19` = `70%` (`0x46`), `0x2A29` = `MOYOUNG-V2`, `0x2A28` = `MOY-DXC3-2.0.4`, `0x2A38` = `Other`, and the 9 non-excluded proprietary reads (`0xFFD3`/`0xFFD4` & `0xFEE4` cleanly skipped/blocked); all `22` queued operations completed with `status=0`.)*

---

## 3. CCCD (`0x2902`) & Notification Investigation

### Observed State
- `0x2A19 / 0x2902`: `status=0`, `bytes=2`, `hex=[01 00]` -> **`Notify Enabled (0x0001)`**
- `0x2A37 / 0x2902`: `status=0`, `bytes=2`, `hex=[01 00]` -> **`Notify Enabled (0x0001)`**
- `0x2A19` local Android registration: `setCharacteristicNotification(2A19, true)` succeeded (`cccdWrite=false`); **`batteryNotifyCount = 0`** between `21:07:09` and `21:08:59`.
- `0x2A37` local Android registration: **NOT enabled** (`setCharacteristicNotification` not called; zero descriptor writes).

### Why Both Remote CCCDs Report `0x0001` Without FireOS Writing Them
1. **Remote CCCD State Is Shared Per Bonded Phone MAC, Not Isolated Per Android App**:
   Android multiplexes `com.crrepa.band.dafit` (`appId=8`), `no.nordicsemi.android.mcp` (`appId=9`/`10`), and `com.fireos.ble.prototype` (`appId=11`) over the same physical bonded LE link (`E5:4B:CC:30:84:85`). Under Bluetooth Core Spec GATT rules, the watch's `0x2902` CCCD attribute stores configuration **for that bonded central device**, not per Android `clientIf`.
2. **Corroborated in Da Fit APK (`classes9.dex`)**:
   `Lm5/b` binds both `2a19` and `2a37`, and `Lf5/h.a()` calls `setCharacteristicNotification` + `writeDescriptor` to write `0x0001` to `0x2902`.
3. **Important Android Dispatch Distinction**:
   - Reading `0x0001` from the watch's `0x2902` does **not** prove FireOS is receiving notifications or that the watch is actively streaming Heart Rate packets.
   - Android's `BluetoothGatt` stack filters incoming `Handle Value Notification` PDUs **per app (`clientIf`)** and delivers `onCharacteristicChanged()` only if *that specific app* called `setCharacteristicNotification(ch, true)`.
   - Therefore:
     - **Battery (`0x2A19`)**: FireOS **is** locally registered (`registered=true`), and the watch's `0x2902` is already `0x0001`, so passive `0x2A19` notifications will be captured automatically if the watch emits a battery-level change event (`count=0` during the steady `70%` window). No CCCD write is needed unless testing an unshared link later.
     - **Heart Rate (`0x2A37`)**: FireOS is **NOT** locally registered, **zero** notifications were observed, and smartwatches normally keep the optical PPG sensor off unless worn/triggered.

---

## 4. Proposed Controlled Heart Rate (`0x2A37`) Notification Experiment (Pending Approval)

To validate live `0x2A37` Heart Rate Measurement parsing safely without disrupting Da Fit:

1. **Stage 1 (Zero-Write Passive Test — Lowest Risk, Can Run First if Approved)**:
   - Register **only** `gatt.setCharacteristicNotification(hrChar, true)` locally in FireOS (`cccdWrite=false`), relying on the observed `0x2902 = 0x0001` on the shared bonded link.
   - Do **not** write `0x2902` or `0x2A39` (Heart Rate Control Point).
   - Wear/trigger a manual HR measurement directly on the watch UI (or via normal watch operation) for 30–60s and check whether standard SIG `0x2A37` `onCharacteristicChanged` frames arrive at `appId=11` alongside Da Fit.
2. **Stage 2 (Conditional `0x2902` CCCD Write — Only If Explicitly Approved & Needed)**:
   - Only if Stage 1 receives zero `0x2A37` packets during an active on-watch HR measurement AND you explicitly approve a single `writeDescriptor(0x2902, ENABLE_NOTIFICATION_VALUE)` on `0x2A37` (while verifying Da Fit `appId=8` stays unaffected; never write `0x2A39` or proprietary `0xFEE2`).
3. **Bounds-Checked Standard `0x2A37` Decoder**:
   - Parse SIG Heart Rate Measurement flags (`bit 0`: `0` = `uint8` BPM, `1` = `uint16 LE` BPM; optional sensor-contact bits, energy expended, RR intervals) with strict length guards.
