# FireOS — MoYoung (`0xFEEA`) Notification, Control & OpenGym Architecture & Revised Roadmap

- **Date**: `2026-12-26`
- **Target Hardware**: `FireBoltt 162` (`E5:4B:CC:30:84:85`, `MOYOUNG-V2`, `MOY-DXC3-2.0.4`, Realtek `BB2` / `0x0B` Dual-Mode SoC)
- **DEX Reference**: Installed companion APK `com.crrepa.band.dafit` `2.9.28-24-gf2611b7c4f` (`classes6.dex`–`classes9.dex`)
- **Policy Guardrail**: Phase 2 heart-rate streaming (`0x2A37`) is **paused** (existing parser, tests, and read-only architecture preserved intact). **No undocumented BLE writes or CCCD writes** have been or will be issued without explicit approval.

---

## 1. Confirmed Da Fit (`com.crrepa.ble`) Communication Architecture

Static inspection of `com.crrepa.band.dafit` (`classes6.dex`–`classes9.dex`) establishes how Da Fit drives MoYoung-V2 watches over GATT service `0xFEEA`:

1. **Packet Framing (`classes6.dex` `LM4/q.a(int cmdId, byte[] payload)` & `classes9.dex` `Lf5/b.c2(byte[])`)**:
   - Outbound commands use a 5-byte `0xFE 0xEA` header before `System.arraycopy(payload, 0, out, 5, payload.length)`:
     - `out[0] = 0xFE`, `out[1] = 0xEA`
     - `totalLen = 5 + payload.length`:
       - if `totalLen < 20`: `out[2] = 0x10`, `out[3] = totalLen & 0xFF`
       - if `totalLen >= 20`: `out[2] = 0x20 | ((totalLen >> 8) & 0xFF)`, `out[3] = totalLen & 0xFF`
     - `out[4] = cmdId & 0xFF`, followed by `payload` at `out[5..]`
   - Inbound packets on `0xFEE1` / `0xFEE3` are validated by `Lf5/b.c2` against the `0xFE 0xEA` header and declared payload length before dispatch to listeners.
2. **GATT Transport Channels (`classes9.dex` `Lm5/b`, `Lf5/g`)**:
   - `0xFEE2` (`WRITE_NO_RESPONSE`): primary command TX channel.
   - `0xFEE1` (`READ, NOTIFY`): primary RX/notify channel.
   - `0xFEE3` (`NOTIFY`) / `0xFEE5` / `0xFEE6` (`WRITE_NO_RESPONSE`): secondary streaming, bulk file/watchface transfer, and extended message writes (`Lf5/g.c` vs `Lf5/g.a`).
   - Standard Bluetooth SIG services (`0x180F` Battery, `0x180A` DIS, `0x1800` GAP, `0x1801` GATT, `0x180D` HR) and Classic BR/EDR HFP (`HeadsetService`, `0x111E`) coexist alongside `0xFEEA`.
3. **DEX-Confirmed Command IDs (`com.crrepa.i.a` implementing `CRPBleConnection`)**:
   - `0x25` (`[0xFF]`): `queryDeviceSupportFunction` (queries firmware capability bitmap)
   - `0x17`: `sendTimeSystem` (`12h`/`24h`)
   - `0x1A`: `sendMetricSystem` (metric/imperial units)
   - `0x41`: `sendCallContactName(name, ...)` and `sendCall0ffHook()` (`[0xFF]` hangup/cancel alert)
   - `0x53` / `0x66`: `exitCameraView()` (`0x53 [0x0E, 0x00]`) / `enterCameraView()` (`0x66`)
   - `0x61`: `findDevice()` (watch vibrate/ring alert)
   - `0x7B`: `setMusicPlayerState(state)`
   - Plus multi-byte encoders for `sendMessage` (`LV4/a` -> `filterEmoji`, UTF-8 byte-length cap per watch model), `syncTime` (`LM4/C0.b`), `sendNewAlarm` (`x.a`), `sendTodayWeather` (`n.a`), `sendSongTitle`/`sendLyrics` (`LM4/g0.a`), `queryQuickResponsesCount` (`G.a`), and `queryReplyAppConfig`/`sendReplyAppMessage` (`Lg5/f`, `t0.a`).
4. **DEX-Confirmed Type Constants (`classes7.dex`)**:
   - `CRPBleMessageType`: `PHONE=0`, `SMS=1`, `WHATSAPP=4`, `EMAIL=11`, `TELEGRAM=14`, `GMAIL=17`, `CALENDAR_GOOGLE=18`, `PHONEPE=23`, `MISS_CALL=45`, `WHATSAPP_BUSINESS=46`, `CALENDAR_DEFAULT=57`, `OTHER=128`.
   - `CRPPhoneOperationType`: `MUSIC_PLAY_OR_PAUSE=0`, `MUSIC_PREVIOUS=1`, `MUSIC_NEXT=2`, `REJECT_INCOMING=3`, `VOLUME_UP=4`, `VOLUME_DOWN=5`, `MUSIC_PLAY=6`, `MUSIC_PAUSE=7`.

> [!IMPORTANT]
> **Static DEX Presence != Guaranteed Watch Firmware Support**
> The `com.crrepa.ble` SDK supports multiple MCU vendors (Realtek, Jieli, Sifli, HiSilicon, Bluetrum). Which commands `MOY-DXC3-2.0.4` actually implements must be determined via safe firmware capability queries (`queryDeviceSupportFunction`, `queryMessageList`, `queryMessageLength`, `queryQuickResponsesCount`, `queryReplyAppConfig`) once controlled `0xFEEA` experimentation is approved.

---

## 2. Priority Capabilities: Watch Firmware vs. Android-Side Responsibility

| Priority | Feature Area | Da Fit DEX References (`classes7`–`9`) | Watch Firmware Capability Needed | Android-Side Component (`FireOS`) | Feasibility on `FireBoltt 162` |
|---|---|---|---|---|---|
| **1. Notifications** | Forward Android status-bar notifications to watch | `NotificationCollectorService` (`onNotificationPosted`), `CRPBleMessageType`, `LV4/a.a`, `sendMessage` | Support for `0xFEEA` message frames, app-type icon IDs (`CRPBleMessageType`), and UTF-8 byte limit | `NotificationListenerService`, app filter, emoji transliteration/stripping, rate limiter & privacy scrubber | **High** (core smartwatch capability present in all Da Fit watches; framing known in DEX) |
| **2. WhatsApp / SMS Display & Replies** | Display WA/SMS; trigger replies from watch | **Display**: `MESSAGE_WHATSAPP`, `MESSAGE_SMS`. **SMS Reply**: `queryQuickResponsesCount`, `CRPQuickResponsesChangeListener.onSendSms`. **App Reply**: `CRPReplyAppType` (`WHATSAPP`, `TELEGRAM`, `INSTAGRAM`), `CRPReplyAppListener` | **Display**: standard notification support. **Reply**: watch firmware must support quick-reply UI & return reply events on `0xFEE1`/`0xFEE3` (many budget Realtek firmwares only support display or SMS canned replies) | `NotificationListenerService` captures `StatusBarNotification` + `Notification.Action` / `RemoteInput` cache (`WhatsApp`) or `SmsManager` / Telecom SMS; dispatches reply on watch trigger | **Display: High**. **Watch-Triggered Reply: Medium/Low (Firmware-Gated)** — verify via `queryQuickResponsesCount` & `queryReplyAppConfig`; Android `RemoteInput` execution is fully feasible |
| **3. Calls & Call Controls** | Incoming caller alert, answer/reject, audio | **Classic BT**: `HeadsetService` (HFP `0x111E`, already `Connected`!). **BLE**: `sendCallContactName` (`0x41`), `sendCall0ffHook` (`0x41 [0xFF]`), `CRPPhoneOperationType.REJECT_INCOMING`, `CRPCallNumberListener` | **HFP**: already active on `BB2` (`inbandRinging=true`, `CLCC` observed in `dumpsys`). **BLE**: `0x41` caller name + reject notification on `0xFEE1` | `CallScreeningService` / `TelephonyManager` / `InCallService` (or Telecom reject `endCall()`) + `HeadsetService` audio routing | **High** (Classic HFP call link already verified live on `E5:4B:CC:30:84:85`; BLE `0x41` push straightforward once verified) |
| **4. Music Controls** | Track metadata & Play/Pause/Next/Prev/Vol | `CRPPhoneOperationType` (`MUSIC_PLAY`, `MUSIC_PAUSE`, `MUSIC_PLAY_OR_PAUSE`, `MUSIC_PREVIOUS`, `MUSIC_NEXT`, `VOLUME_UP`, `VOLUME_DOWN`), `sendSongTitle`, `sendLyrics`, `setMusicPlayerState` (`0x7B`) | Watch music player screen & `CRPPhoneOperationType` notifies over `0xFEE1` (note: Classic `A2dpService` is currently `Disconnected` unless media audio enabled) | `MediaSessionManager` / `MediaController.TransportControls` (for active Spotify/YT/local player) + `AudioManager` volume & metadata listener | **High** (inbound `CRPPhoneOperationType` notify events + Android `MediaSessionManager`) |
| **5. Phone Utilities** | Find phone, find watch, camera remote, weather | `CRPFindPhoneListener`, `findDevice` (`0x61`), `enterCameraView` (`0x66`), `exitCameraView` (`0x53`), `CRPCameraOperationListener.onTakePhoto`, `sendTodayWeather` | Watch UI screens for Find Phone, Shutter, Weather | Foreground audio/vibration alarm for Find Phone; CameraX / Accessibility / `KEYCODE_VOLUME_UP` / in-app shutter hook; Open-Meteo or Android location weather provider | **High** (utility commands are compact single-packet opcodes) |
| **6. Watch Settings & Customization** | Time, 12/24h, units, DND, raise-to-wake, alarms, watchfaces | `syncTime`, `sendTimeSystem` (`0x17`), `sendMetricSystem` (`0x1A`), `sendQuickView`, `sendDoNotDistrubTime`, `sendNewAlarm`, `queryDeviceSupportFunction` (`0x25`), `sendWatchFace` (`0xFEE5`) | Settings storage on watch; custom watchface binary format depends on Realtek UI layout version (`queryDisplayWatchFace`, `queryWatchFaceLayout`) | Local settings UI + Room/DataStore persistence; avoid `0xFEE5` watchface uploads until layout & flash safety are verified | **Time/Units/Settings: High**. **Custom Watchfaces: Medium/Deferred** (flash/UI-asset risk) |
| **7. OpenGym Integration** | Sync workouts, rest timers, or routine steps without modifying `OpenGym` | Uses FireOS Notification Forwarding (#1) + OpenGym's documented Scoped API Token routes (`/api/token/me`, `/api/token/data`, `/api/token/data/rev`, `PUT /api/token/data`) | None beyond notification display (`0xFEEA`) and optional step/battery context on phone | Android FireOS client polls OpenGym's official `Bearer ogt_...` API (strictly read-only or user-approved writes) and mirrors rest-timer/set alerts to the watch as FireOS notifications | **High** (zero changes to `OpenGym`; reuses Priority 1 notification pipeline) |

---

## 3. Dependency Graph & Recommended Implementation Order

```mermaid
flowchart LR
    P1["1. BLE Session, CCCD & 0xFEEA Read/Notify Observer"] --> P2["2. Capability Query Probing (0x25, Msg/QuickReply Config)"]
    P2 --> P3["3. Watch Settings: Time, Units, DND, Alarms"]
    P2 --> P4["4. NotificationListenerService -> 0xFEEA SendMessage Pipeline"]
    P4 --> P5["5. WhatsApp / SMS Reply Support (if firmware reports supported)"]
    P1 --> P6["6. Inbound Control Dispatcher: Music & Find-Phone & Camera"]
    P4 --> P7["7. Incoming Call Alerts & HFP/BLE Call Controls"]
    P4 --> P8["8. OpenGym Read-Only Integration via Scoped API Tokens"]
```

### Recommended Sequencing

1. **Milestone 3A — Controlled `0xFEEA` Passive Listener & Protocol Encoder Library (Pure Code + Tests First)**:
   - Implement clean Kotlin encoder/decoder structs for `0xFE 0xEA` frames (`LM4/q` / `Lf5/b.c2`) and `CRPBleMessageType` / `CRPPhoneOperationType`, strictly offline-tested first.
   - Keep `0xFEE2` writes gated behind an explicit feature flag / approval step (same discipline as Phase 1/2).
2. **Milestone 3B — Watch Capability Query Probe (With User Approval, Non-Destructive)**:
   - Enable `0xFEE1` notify listener and issue **read-like query commands only** (`0x25` `queryDeviceSupportFunction`, `queryMessageList`, `queryMessageLength`, `queryQuickResponsesCount`, `queryReplyAppConfig`, `queryTimeSystem`, `queryMetricSystem`) while keeping Da Fit undisturbed or in controlled single-client comparison.
   - Record exact confirmed vs unsupported features of `MOY-DXC3-2.0.4` (especially SMS quick-reply and WhatsApp reply capabilities).
3. **Milestone 3C — Android Notification Forwarding Pipeline (Priority 1 + 2a Display)**:
   - Build `FireOsNotificationListenerService` with strict privacy hygiene (no raw message persistence/logging), app package mapping -> `CRPBleMessageType`, UTF-8 chunking/emoji stripping, and rate-limited `0xFEE2` notification dispatch.
4. **Milestone 3D — Bidirectional Phone Controls: Music, Calls & Find-Phone (Priorities 3, 4, 5)**:
   - Subscribe `0xFEE1` inbound events for `CRPPhoneOperationType` (`MUSIC_*`, `VOLUME_*`, `REJECT_INCOMING`) and `CRPFindPhoneListener` / `CRPCameraOperationListener`.
   - Wire Android `MediaSessionManager`, `AudioManager`, `TelecomManager` / Classic HFP state, and Find-Phone alert service.
5. **Milestone 3E — Watch Settings & Conditional WhatsApp/SMS Replies (Priorities 2b & 6)**:
   - Implement time/12-24h/metric/alarm/DND sync (`0x17`, `0x1A`, etc.).
   - Enable watch-triggered SMS (`CRPQuickResponsesChangeListener`) or WhatsApp `RemoteInput` replies **only** if Milestone 3B confirms firmware support; otherwise document phone-side limitation cleanly.
6. **Milestone 3F — OpenGym Companion Integration (Priority 7)**:
   - Integrate FireOS with `OpenGym`'s existing Scoped API Token endpoints (`GET /api/token/me`, `GET /api/token/data`, `GET /api/token/data/rev`) using a user-supplied `ogt_...` token to display active routine info on Android and forward workout rest/interval alerts to the watch over Priority 1 notifications. **Zero modifications to `OpenGym`.**
   - *(Deferred)*: Custom watchface binary uploads (`0xFEE5`), firmware/OTA (`0xD0FF`), and `0x2A37` heart-rate streaming remain deferred/paused.

---

## 4. Key Safety & Risk Boundaries

- **Coexistence with Da Fit**: If both FireOS and Da Fit write commands or `0x2902` CCCDs to `0xFEEA` on the same bonded ACL simultaneously, watch state updates and `0xFEE1` responses can interleave. Passive observation works side-by-side; active `0xFEE2` command testing should be clearly isolated or explicitly coordinated with Da Fit paused only upon user approval.
- **No Sensitive Message Logging**: Notification titles, message bodies, caller numbers, WhatsApp sender names, and OpenGym `ogt_...` API tokens must stay strictly in volatile memory (Android `EncryptedSharedPreferences` for user tokens) and never enter `Logcat` or committed files.
- **Watch Flash Safety**: Do **not** experiment with `0xFEE5` watchface/music file transfers or `0xD0FF` (`0xFFD1`) OTA characteristics.

---

## 5. Milestone 3A Implementation Summary (Offline Codec & Notification Collector)

Milestone 3A implemented the offline `0xFE 0xEA` protocol codec and modular Android notification collector without altering any existing BLE/HR code or performing any watch writes.

### 5.1 Offline `0xFE 0xEA` Protocol Codec

- **Python**: `scripts/feea_codec.py` (`FeeaFrame`, `FeeaCodecError`, `encode_frame`, `decode_frame`) with tests in `tests/test_feea_codec.py`.
- **Android / Kotlin**: `com.fireos.protocol.FeeaFrameCodec` (`FeeaFrame`, `FeeaCodecException`, `encode`, `decode`) and `CrrepaMessageType` / `CrrepaPhoneOperationType` in `CrrepaProtocolConstants.kt`, with JVM tests in `FeeaFrameCodecTest.kt`.
- **Canonical Framing Rules**:
  - Header length = `5` bytes (`[0xFE, 0xEA, lenFlags, lenLow, cmdId]`).
  - Short frames (`5..19` total bytes / `0..14` payload bytes): `byte[2] = 0x10`, `byte[3] = totalLen & 0xFF`.
  - Extended frames (`20..4095` total bytes / `15..4090` payload bytes): `byte[2] = 0x20 | ((totalLen >> 8) & 0x0F)`, `byte[3] = totalLen & 0xFF`.
  - Non-canonical length encodings (e.g., `0x10` with `len >= 20`, or `0x20` with `len < 20`), bad magic bytes, truncated payloads, trailing bytes, out-of-range command IDs, and oversized payloads (> `4090` bytes) are rejected cleanly.

### 5.2 Android Notification Collector Architecture

```text
FireOsNotificationListenerService (Android framework bridge)
    -> NotificationNormalizer (control-char strip, bigText/text resolution, length caps, SHA-256 key hash)
    -> NotificationFilter (collection toggle, self/system blocklist, allowlist/all-apps mode, ongoing filter)
    -> FireOsNotification (immutable model with redacted toString())
    -> FireOsNotificationTransport (Milestone 3A wires NoOpNotificationTransport only)
```

- `FireOsNotificationListenerService` and `NotificationAccessHelper` isolate Android API calls (`StatusBarNotification`, `Bundle`, `NotificationManagerCompat`) so pure pipeline components run cleanly under JVM unit tests and handle missing extras or `SecurityException` / denied notification access gracefully without crashing.
- Manifest declaration (`app/src/main/AndroidManifest.xml`) registers `com.fireos.notification.FireOsNotificationListenerService` with `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE`. Enabling access requires explicit user consent in Android OS Settings (`Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`).

### 5.3 Privacy Behavior & Safety Guarantees

- **Disabled by default**: `FireOsNotificationCollector.coordinator` starts with `collectionEnabled = false`. Turning collection off immediately clears all tracked notification key hashes via `clearTransientState()`.
- **Zero default persistence**: Notifications are processed strictly in volatile memory; no Room database, SQLite table, file log, or `SharedPreferences` storage is written.
- **Zero content logging**: `RawNotificationInput.toString()` and `FireOsNotification.toString()` emit only package name, lengths, timestamps, and a 12-hex-char SHA-256 hash of Android's notification key — never message titles, bodies, OTPs, sender identifiers, or auth codes.
- **Zero BLE or watch writes**: `NoOpNotificationTransport` counts dispatched events in memory and performs zero GATT writes, zero CCCD writes, and zero interactions with `ReadOnlyGattClient`, `com.fireos.ble`, or Da Fit.

### 5.4 Verified Facts vs. Unverified Scope in Milestone 3A

- **Verified offline**: Static DEX `0xFE 0xEA` frame layout & constants from `com.crrepa.band.dafit`; Python unit suite (`15/15` tests passed); Kotlin JVM unit suite (`26/26` tests passed across `com.fireos.ble`, `com.fireos.protocol`, and `com.fireos.notification`); debug APK build (`./gradlew assembleDebug`).
- **Unverified / deferred to later milestones**: Which notification icons (`CRPBleMessageType`), UTF-8 payload limits, or capability queries `MOY-DXC3-2.0.4` honors on the watch; physical on-device `NotificationListenerService` binding/UI permission flow on the Redmi 10 Prime (not exercised in Milestone 3A).
