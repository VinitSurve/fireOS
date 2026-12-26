# Project Scope & Software-Only Constraints

## Available Hardware & Software Inventory

| Component | Role | Notes |
| --- | --- | --- |
| **MacBook Air M5** | Workstation | macOS on Apple Silicon (`arm64`), running Android Debug Bridge (`adb`) |
| **Redmi 10 Prime** | Android Companion Host | Paired to the smartwatch via Bluetooth |
| **Fire-Boltt 162 (Working)** | Reference Target | Healthy baseline unit |
| **Fire-Boltt 162 (Faulty)** | Diagnostic Target | Powers on, connects to Da Fit, experiences excessive battery drain |
| **Da Fit** | Official Companion App | Existing installation on Redmi 10 Prime |

## Non-Negotiable Restrictions

1. **Software-only investigation** — no physical disassembly.
2. **No opening either watch**.
3. **No soldering or hardware modifications**.
4. **No hardware purchases**.
5. **No firmware flashing or OTA experiments**.
6. **Do not factory-reset or unpair the watch**.
7. **Do not disrupt the existing Da Fit configuration**.
8. **Do not expose private notifications, messages, credentials, or personal data in logs or commits**.
9. **Do not modify unrelated existing `OpenGym` functionality**.

## Phase 0 Scope & Acceptance Criteria

Phase 0 covers **Android ADB and Bluetooth Discovery** across five stages:

- **Stage A — Establish ADB connectivity**: Verify Redmi 10 Prime authorization, Android version/SDK, model, build fingerprint, Bluetooth state, and Da Fit package/permissions using read-only commands.
- **Stage B — Inspect Da Fit**: Confirm pairing status, active BLE connection, Android Bluetooth system visibility, relevant connection logs (sanitized), and standard vs. proprietary BLE usage.
- **Stage C — Bluetooth discovery**: Identify advertised name, BLE connection status, service/characteristic UUIDs, readable characteristics, notification/indication properties, Battery/Device Information services, and manufacturer data without issuing undocumented writes.
- **Stage D — Protocol research**: Compare discovered UUIDs and behavior against Gadgetbridge, existing Da Fit reverse-engineering projects, and public BLE specifications, separating confirmed facts from hypotheses.
- **Stage E — Deliverables**: Complete `device-discovery.md`, `ble-services.md`, `adb-setup.md`, architecture diagram, confirmed capabilities, unknowns/limitations, and next milestone recommendation.

Phase 0 is complete **only when all findings are supported by actual observed device evidence** (no simulated data).
