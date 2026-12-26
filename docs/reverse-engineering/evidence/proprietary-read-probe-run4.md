# Phase 0.5 — Proprietary Read Probe Evidence (Run 4)

- **Timestamp**: `2026-12-26 20:46:17.852` – `20:46:22.866` (Redmi 10 Prime local time)
- **ADB Serial**: `124c3bf00603` (USB transport)
- **Target Device**: `FIREBOLTT 162` (`E5:4B:CC:30:84:85`) — faulty battery-drain watch
- **Android Client**: `com.fireos.ble.prototype` (`PID 23102`, `appId=11` in `dumpsys bluetooth_manager`)
- **Coexistence Check**: Da Fit (`com.crrepa.band.dafit`, `appId=8`) and nRF Connect (`no.nordicsemi.android.mcp`, `appId=9`/`10`) remained connected concurrently throughout the probe.
- **Excluded / Never Read**: `0x2A25` (Serial Number), `0x2A23` (System ID), `0xFFD2` (Realtek OTA MAC), `0xFEC9` (WeChat AirSync MAC); zero characteristic writes or CCCD descriptor writes performed.

---

## 1. Authoritative Sanitized `FireOSBle` Logcat Trace (`PID 23102`)

```text
12-26 20:46:17.893 I/FireOSBle(23102): Services discovered=10, queuedReads=16
12-26 20:46:18.191 I/FireOSBle(23102): Read uuid=0000ff04-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:46:18.195 I/FireOSBle(23102): PropRead uuid=0000ff04-0000-1000-8000-00805f9b34fb status=0 bytes=0 hex=[(empty)]
12-26 20:46:18.516 I/FireOSBle(23102): Read uuid=00002a19-0000-1000-8000-00805f9b34fb status=0 bytes=1
12-26 20:46:18.845 I/FireOSBle(23102): Read uuid=00002a29-0000-1000-8000-00805f9b34fb status=0 bytes=10
12-26 20:46:19.176 I/FireOSBle(23102): Read uuid=00002a28-0000-1000-8000-00805f9b34fb status=0 bytes=14
12-26 20:46:19.506 I/FireOSBle(23102): Read uuid=0000ffd3-0000-1000-8000-00805f9b34fb status=10 bytes=1
12-26 20:46:19.506 I/FireOSBle(23102): PropRead uuid=0000ffd3-0000-1000-8000-00805f9b34fb status=10 bytes=0 hex=[(err=10)]
12-26 20:46:19.836 I/FireOSBle(23102): Read uuid=0000ffd4-0000-1000-8000-00805f9b34fb status=10 bytes=1
12-26 20:46:19.836 I/FireOSBle(23102): PropRead uuid=0000ffd4-0000-1000-8000-00805f9b34fb status=10 bytes=0 hex=[(err=10)]
12-26 20:46:20.166 I/FireOSBle(23102): Read uuid=0000fff1-0000-1000-8000-00805f9b34fb status=0 bytes=13
12-26 20:46:20.172 I/FireOSBle(23102): PropRead uuid=0000fff1-0000-1000-8000-00805f9b34fb status=0 bytes=13 hex=[0B 01 1D 00 59 01 00 F7 00 00 00 00 00]
12-26 20:46:20.496 I/FireOSBle(23102): Read uuid=0000ffe0-0000-1000-8000-00805f9b34fb status=0 bytes=62
12-26 20:46:20.500 I/FireOSBle(23102): PropRead uuid=0000ffe0-0000-1000-8000-00805f9b34fb status=0 bytes=62 hex=[00 0A 90 27 01 00 00 00 91 27 02 D0 1C 00 93 27 40 10 80 66 94 27 1C 01 00 01 95 27 1C 01 00 01 97 27 01 3D 68 00 96 27 00 00 00 00 98 27 00 00 00 00 9C 27 02 E0 1C 00 9D 27 02 F0 13 00]
12-26 20:46:20.825 I/FireOSBle(23102): Read uuid=0000ffe1-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:46:20.826 I/FireOSBle(23102): PropRead uuid=0000ffe1-0000-1000-8000-00805f9b34fb status=0 bytes=0 hex=[(empty)]
12-26 20:46:21.156 I/FireOSBle(23102): Read uuid=0000fff3-0000-1000-8000-00805f9b34fb status=0 bytes=2
12-26 20:46:21.157 I/FireOSBle(23102): PropRead uuid=0000fff3-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[14 00]
12-26 20:46:21.217 I/FireOSBle(23102): Read uuid=0000fff4-0000-1000-8000-00805f9b34fb status=0 bytes=55
12-26 20:46:21.221 I/FireOSBle(23102): PropRead uuid=0000fff4-0000-1000-8000-00805f9b34fb status=0 bytes=55 hex=[09 91 27 00 20 00 00 93 27 00 00 10 00 94 27 00 00 02 00 95 27 00 00 06 00 97 27 00 A0 00 00 96 27 00 20 00 00 98 27 00 20 03 00 9C 27 00 A0 01 00 9D 27 00 90 02 00]
12-26 20:46:21.546 I/FireOSBle(23102): Read uuid=0000fff5-0000-1000-8000-00805f9b34fb status=0 bytes=0
12-26 20:46:21.546 I/FireOSBle(23102): PropRead uuid=0000fff5-0000-1000-8000-00805f9b34fb status=0 bytes=0 hex=[(empty)]
12-26 20:46:21.876 I/FireOSBle(23102): Read uuid=0000fea1-0000-1000-8000-00805f9b34fb status=0 bytes=10
12-26 20:46:21.877 I/FireOSBle(23102): PropRead uuid=0000fea1-0000-1000-8000-00805f9b34fb status=0 bytes=10 hex=[07 00 00 00 00 00 00 00 00 00]
12-26 20:46:22.206 I/FireOSBle(23102): Read uuid=0000fee1-0000-1000-8000-00805f9b34fb status=0 bytes=9
12-26 20:46:22.207 I/FireOSBle(23102): PropRead uuid=0000fee1-0000-1000-8000-00805f9b34fb status=0 bytes=9 hex=[00 00 00 00 00 00 00 00 00]
12-26 20:46:22.536 I/FireOSBle(23102): Read uuid=0000fee4-0000-1000-8000-00805f9b34fb status=0 bytes=6
12-26 20:46:22.537 I/FireOSBle(23102): PropRead uuid=0000fee4-0000-1000-8000-00805f9b34fb status=0 bytes=6 hex=[[REDACTED_MATCHING_MAC]]
12-26 20:46:22.866 I/FireOSBle(23102): Read uuid=00002a38-0000-1000-8000-00805f9b34fb status=0 bytes=1
```

*(Note on byte-count reporting: `Logcat` and `uiautomator dump` both verify exact decimal lengths `13B` for `0xFFF1`, `62B` for `0xFFE0`, and `55B` for `0xFFF4`. Note that interpreting the decimal literals `13`, `62`, `55` as hex yields `0x13=19`, `0x62=98`, `0x55=85`, which explains the earlier transcription; the authoritative on-device byte counts are `13`, `62`, and `55`.)*

---

## 2. All 16 Sequential Reads Verified (`PID 23102`)

| # | Service | Char | Status | Bytes | Observed Output | Interpretation Tier |
|---:|---|---|---:|---:|---|---|
| 1 | `0x01FF` | `0xFF04` | `0` | `0` | `(empty)` | **Confirmed**: zero-byte idle response (`G4/a` in DEX) |
| 2 | `0x180F` | `0x2A19` | `0` | `1` | `70%` | **Confirmed SIG**: Battery Level |
| 3 | `0x180A` | `0x2A29` | `0` | `10` | `MOYOUNG-V2` | **Confirmed SIG**: Manufacturer Name |
| 4 | `0x180A` | `0x2A28` | `0` | `14` | `MOY-DXC3-2.0.4` | **Confirmed SIG**: Software Revision |
| 5 | `0xD0FF` | `0xFFD3` | `10` | `0` | `(err=10)` | **Confirmed GATT Error**: ATT `0x0A` (`ATT_ERR_ATTR_NOT_FOUND` on `protocolType=0x0014`) |
| 6 | `0xD0FF` | `0xFFD4` | `10` | `0` | `(err=10)` | **Confirmed GATT Error**: ATT `0x0A` (`ATT_ERR_ATTR_NOT_FOUND` on `protocolType=0x0014`) |
| 7 | `0xD0FF` | `0xFFF1` | `0` | `13` | `0B 01 1D 00 59 01 00 F7 00 00 00 00 00` | **Decoded (DEX-verified `p/b`)**: Realtek X0014 `DeviceInfo` |
| 8 | `0xD0FF` | `0xFFE0` | `0` | `62` | `00 0A` + `10 × 6B` entries | **Decoded (DEX-verified `ImageVersionInfoParser`)**: Active Image Version Table |
| 9 | `0xD0FF` | `0xFFE1` | `0` | `0` | `(empty)` | **Confirmed**: secondary image-version bank empty |
| 10 | `0xD0FF` | `0xFFF3` | `0` | `2` | `14 00` | **Decoded (DEX-verified `m/o`)**: `protocolType = 0x0014` (`20`) |
| 11 | `0xD0FF` | `0xFFF4` | `0` | `55` | `09` + `9 × 6B` entries | **Decoded (DEX-verified `ImageVersionInfoParser`)**: Image Section Size Table |
| 12 | `0xD0FF` | `0xFFF5` | `0` | `0` | `(empty)` | **Confirmed**: secondary section-size bank empty |
| 13 | `0xFEE7` | `0xFEA1` | `0` | `10` | `07 00 00 00 00 00 00 00 00 00` | **Observed non-zero opaque payload** (internal fields unverified) |
| 14 | `0xFEEA` | `0xFEE1` | `0` | `9` | `00 00 00 00 00 00 00 00 00` | **Observed idle zero-filled buffer** (`m5/b;j` RX/Notify char) |
| 15 | `0xFEEA` | `0xFEE4` | `0` | `6` | `[REDACTED_MATCHING_MAC]` | **Security Finding**: matched `E5:4B:CC:30:84:85`; redacted pre-log & now blocked |
| 16 | `0x180D` | `0x2A38` | `0` | `1` | `Other` | **Confirmed SIG**: Body Sensor Location (`0`) |

---

## 3. Realtek X0014 (`0xD0FF`) Decoded Payloads (Verified Against Da Fit `classes13.dex`)

### 3.1 `0xFFF3` — Protocol Type (`2` bytes)
- Raw: `14 00` -> uint16 LE **`0x0014`** (`20`), matching `com.realsil.sdk.dfu.m.o` (`PROTOCOL_TYPE_CHARACTERISTIC_UUID`) and `DeviceInfo.parseX0014`.

### 3.2 Why `0xFFD3` and `0xFFD4` Returned `status=10`
- In Bluetooth ATT, `status=10` is **`0x0A` (`ATT_ERR_ATTR_NOT_FOUND`)**.
- Da Fit's `com.realsil.sdk.dfu.p.a` (the `protocolType=0x0014` DFU client) **does not read `0xFFD3` or `0xFFD4`**; those legacy characteristics belong to older Realtek OTA revisions (`com.realsil.sdk.dfu.o.e`) and are superseded by `0xFFE0..0xFFEF` and `0xFFF4..0xFFF6` on `protocolType=0x0014`. `ReadOnlyGattClient.kt` now skips `0xFFD3`/`0xFFD4` so they are never repeatedly retried.

### 3.3 `0xFFF1` — Realtek X0014 `DeviceInfo` (`13` bytes: `0B 01 1D 00 59 01 00 F7 00 00 00 00 00`)
Parsed according to `com.realsil.sdk.dfu.p.b.a([B, int)` and `DeviceInfo.parseX0014`:
- `[0] = 0x0B` -> `icType = 0x0B`, mapped by `com.realsil.sdk.dfu.l.a.a(0x0B)` to **`"BB2"`** (Realtek dual-mode BT+BLE wearable SoC family, consistent with `[ DUAL ]` BR/EDR + BLE).
- `[1] = 0x01` -> `specVersion = 1` (`payload[1] & 0x0F`).
- `[2] = 0x1D` (`0001_1101b`) -> feature flags:
  - bit 0 (`1`): `bufferCheckEnabled = true`
  - bit 1 (`0`): `aesEncryptEnabled = false`
  - bit 2 (`1`): `aesEncryptMode = 1`
  - bit 3 (`1`): `updateImageFlag / copyImage = 1`
  - bit 4 (`1`): `leNormalModeSupported = true`
  - bits 5–7 (`0`): `nandFlashSupported = false`, `compressSupported = false`, `longImageVersionSupported = false`.
- `[4..5] = 59 01` -> `otaTempBufferSize = 0x0159` (`345`, uint16 LE).
- `[6] = 0x00` -> `updateBankIndicator = 0x00` (single/active bank 0).
- `[7..8] = F7 00` -> `mtu = 0x00F7` (**`247` bytes**, uint16 LE — corroborates observed BLE MTU `247`).
- `[9..12] = 00 00 00 00` -> trailing bank/extension fields (`0`).

### 3.4 `0xFFE0` (Active Image Versions, `62` bytes) & `0xFFF4` (Partition Section Sizes, `55` bytes)
- `0xFFE0` header: `bankIndicator = 0x00`, `count = 0x0A` (`10`), followed by 10 × 6-byte `(imageId: u16LE, versionRaw: u32LE)` records (`2 + 60 = 62` bytes).
- `0xFFF4` header: `count = 0x09` (`9`), followed by 9 × 6-byte `(imageId: u16LE, sizeBytes: u32LE)` records (`1 + 54 = 55` bytes).
- Image names verified from `com.realsil.sdk.dfu.image.a`–`d` in `classes13.dex`:

| Image ID | Realtek `BinIndicator` Name | `0xFFE0` Raw Bytes | `0xFFE0` `versionRaw` (u32 LE) | `0xFFF4` Section Size |
|---|---|---|---:|---:|
| `0x2790` | `OTA Header` | `01 00 00 00` | `0x00000001` | *(not listed in `0xFFF4`)* |
| `0x2791` | `Secure Boot Loader` | `02 D0 1C 00` | `0x001CD002` | `8,192 B` (`8 KiB`) |
| `0x2793` | `App` | `40 10 80 66` | `0x66801040` | `1,048,576 B` (`1024 KiB`) |
| `0x2794` | `DSP System` | `1C 01 00 01` | `0x0100011C` | `131,072 B` (`128 KiB`) |
| `0x2795` | `DSP App` | `1C 01 00 01` | `0x0100011C` | `393,216 B` (`384 KiB`) |
| `0x2797` | `DSP Config` | `01 3D 68 00` | `0x00683D01` | `40,960 B` (`40 KiB`) |
| `0x2796` | `App Config` | `00 00 00 00` | `0x00000000` | `8,192 B` (`8 KiB`) |
| `0x2798` | `Ext Image 0` | `00 00 00 00` | `0x00000000` | `204,800 B` (`200 KiB`) |
| `0x279C` | `Sys Patch` | `02 E0 1C 00` | `0x001CE002` | `106,496 B` (`104 KiB`) |
| `0x279D` | `Stack Patch` | `02 F0 13 00` | `0x0013F002` | `167,936 B` (`164 KiB`) |

*(Note: Individual `versionRaw` bitfield layouts differ per `imageId`/`VersionFormat` inside `SocImageWrapper`; raw `uint32` values are preserved here without inventing unverified version strings.)*

---

## 4. Security & Privacy Finding (`0xFEE4`)

- During Run 4, `0xFEE4` (`0000feea-...`) returned a 6-byte payload that matched the watch BLE MAC address (`E5:4B:CC:30:84:85` forward or byte-reversed).
- `GattParsers.summarizeProprietaryPayload` detected the MAC match **before** logging or updating Android UI state, replacing it with `[REDACTED_MATCHING_MAC]`.
- `0xFEE4` has now been moved to the excluded MAC-exposure blocklist in `UuidAllowlist.kt`, `shared/uuid-registry.json`, and `scripts/parse_nrf_log.py` alongside `0xFFD2` and `0xFEC9`.
