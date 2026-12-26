# Phase 1 Implementation Plan — Read-Only FireOS Companion Prototype

- **Prerequisite Gate**: Phase 1 execution begins **only after Phase 0 is 100% complete** (Stage C read-only values confirmed, remaining 6 services expanded/exported, `ble-services.md` & `shared/uuid-registry.json` finalized, and Phase 0 sign-off complete).

---

## Milestone 1.1 — Build & Verify Android Prototype Scaffold

- **Location**: `android/fireos-ble-prototype/` (currently structural Kotlin source; not yet compiled locally as Gradle/kotlinc are not yet configured in the CLI environment).
- **Tasks**:
  1. Generate Gradle wrapper (`8.x`) and verify `./gradlew testDebugUnitTest` passes `UuidAllowlistTest` and `GattParsersTest`.
  2. Add `activity-ktx` dependency (`1.9.x`) if needed for `ComponentActivity` / `registerForActivityResult` compatibility checks during build.
  3. Confirm APK compiles cleanly against Android SDK 34 (`/Users/vinit/Library/Android/sdk/platforms/android-34`).

## Milestone 1.2 — Safe On-Device Read-Only Verification (Faulty Watch Only)

- **Constraints**: Keep Da Fit connected; never unpair, write characteristics, enable unapproved CCCDs, or read/log `0x2A25` Serial Number.
- **Tasks**:
  1. Install and run the debug build on Redmi 10 Prime (`124c3bf00603`).
  2. Connect via `BondedWatchRepository` → `ReadOnlyGattClient` to `FireBoltt 162` (`E5:4B:CC:30:84:85`).
  3. Verify `dumpsys bluetooth_manager` shows simultaneous `com.crrepa.band.dafit` + `com.fireos.ble.prototype` connections.
  4. Confirm sequential read-only display of Battery Level (`0x2A19`), Manufacturer (`0x2A29`), Model (`0x2A24`), Hardware/Firmware/Software Revisions (`0x2A27`/`0x2A26`/`0x2A28`), and Body Sensor Location (`0x2A38`).
  5. Tap **Disconnect** and confirm `GattService` releases the prototype `clientIf` cleanly.

## Milestone 1.3 — Offline Diagnostic Telemetry & Battery-Drain Comparison Plan

- Using `scripts/parse_nrf_log.py` and passive `dumpsys` / `logcat` timing analysis, baseline Da Fit's minute-boundary BLE bursts and HFP state on the faulty unit before any future non-destructive comparison with the working watch.

## Milestone 1.4 — macOS Swift CoreBluetooth Skeleton (Optional Next)

- Scaffold a read-only Swift `CoreBluetooth` CLI/app consuming `shared/uuid-registry.json` for unconnected advertising/read-only tests when the watch is not held by a phone.
