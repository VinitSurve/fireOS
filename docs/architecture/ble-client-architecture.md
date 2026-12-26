# FireOS Multi-Platform BLE Client Architecture

- **Status**: Phase 0 Architecture Design (Priority 3)
- **Scope**: Read-only, clean-room Fire-Boltt 162 companion architecture — no undocumented proprietary writes implemented.

---

## 1. System Architecture Diagram

```mermaid
flowchart TB
    Watch["Fire-Boltt 162 (Dual-Mode BLE + Classic HFP)"]
    DaFit["Da Fit Companion App (com.crrepa.band.dafit)"]
    GattMgr["Android Bluetooth GattService (Multi-Client)"]

    subgraph AndroidClient["Android Client (Kotlin + Android BLE APIs)"]
        AndBond["BondedDeviceResolver (E5:4B:CC:30:84:85)"]
        AndGatt["ReadOnlyGattSession (connectGatt, discoverServices)"]
        AndUI["Status & Telemetry View"]
    end

    subgraph MacClient["macOS Client (Swift + CoreBluetooth)"]
        MacScan["CBCentralManager (Peripheral Discovery / Connect)"]
        MacGatt["CBPeripheral Read-Only Reader"]
    end

    subgraph SharedCore["Shared Protocol & Analysis Layer"]
        Registry["shared/uuid-registry.json"]
        Docs["docs/reverse-engineering/ (ble-services, protocol-research)"]
        PyTools["scripts/parse_nrf_log.py (Offline Sanitized Analyzer)"]
    end

    Watch <-->|"BLE GATT (MTU 247) + Classic HFP"| GattMgr
    GattMgr <-->|"Client AppIf 8 (Preserved)"| DaFit
    GattMgr <-->|"Secondary Read-Only Client"| AndGatt
    AndBond --> AndGatt
    AndGatt --> AndUI
    Watch <-.->|"BLE Only (When Advertising / Unconnected)"| MacScan
    MacScan --> MacGatt

    Registry --> AndroidClient
    Registry --> MacClient
    Registry --> PyTools
    Docs --> Registry
```

---

## 2. Layer Responsibilities

### 1. Android Client (`Kotlin` + Android BLE APIs)

- **Role**: Primary companion & diagnostic client running alongside Da Fit without removing bonds or disconnecting Da Fit.
- **Connection Strategy**:
  - Uses `BluetoothAdapter.getBondedDevices()` to locate `FireBoltt 162` (`E5:4B:CC:30:84:85`) directly, bypassing passive advertising suppression when Da Fit is connected.
  - Opens a secondary `BluetoothGatt` client (`autoConnect = false`) coexisting with Da Fit inside Android's `GattService`.
- **Safety Enforcement**:
  - Strict allowlist loaded from `shared/uuid-registry.json` (`safety_policy == "read_only_safe"`).
  - Blocks writes to `0x2A39`, `0000d0ff-3c17-d293-8e48-14fe2e4da212` (OTA risk), `000001ff-3c17-d293-8e48-14fe2e4da212`, `0xFEE7`, `0xFEEA`, and blocks reading/logging `0x2A25` (Serial Number).

### 2. macOS Client (`Swift` + `CoreBluetooth`)

- **Role**: Desktop diagnostic/companion reader on Apple Silicon macOS.
- **Key Platform Difference**:
  - `CoreBluetooth` identifies peripherals via per-host `NSUUID` rather than raw MAC addresses and can only connect when the watch is advertising (i.e., not exclusively held in a single-link connection by the phone).
  - Shares the exact same service/characteristic UUID contracts from `shared/uuid-registry.json`.

### 3. Shared Protocol Documentation & UUID Registry

- `shared/uuid-registry.json`: Single source of truth for service/characteristic UUIDs, verification state (`confirmed_visual`, `pending_expansion`, `logcat_notify_registration_only`), and per-characteristic safety policies.
- `docs/reverse-engineering/`: Evidence-backed protocol specifications separating verified behavior from hypotheses.

### 4. Python Offline Analysis Tooling

- `scripts/parse_nrf_log.py` + `tests/test_parse_nrf_log.py`: Parses exported nRF Connect logs and `BluetoothGatt` traces offline, validates against the UUID registry, and automatically redacts sensitive fields (`0x2A25`).
