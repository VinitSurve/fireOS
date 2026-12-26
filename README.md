# FireOS × Fire-Boltt 162

A software-only reverse-engineering and interoperability project for the **Fire-Boltt 162** smartwatch, investigated via an Android companion device (**Redmi 10 Prime**) running the official **Da Fit** application from an Apple Silicon macOS workstation.

## Project Goals

- Safely inspect and document the Fire-Boltt 162 Bluetooth Low Energy (BLE) GATT profile, service UUIDs, characteristics, and protocol behavior without modifying firmware or hardware.
- Compare observed device behavior between a working Fire-Boltt 162 unit and a faulty unit experiencing excessive battery drain.
- Establish a clean, evidence-backed protocol specification before building higher-level FireOS companion tooling.

## Non-Negotiable Constraints

1. **Software-only investigation** — no opening either watch, no soldering, and no hardware modifications.
2. **No hardware purchases** — use only existing devices (MacBook Air M5, Redmi 10 Prime, Fire-Boltt 162 units).
3. **No firmware flashing or OTA experiments**.
4. **Preserve existing pairing and data** — do not factory-reset, unpair the watch, or disrupt the existing Da Fit configuration.
5. **Privacy first** — never commit or log private notifications, message contents, authentication tokens, credentials, or device-identifying personal data.
6. **Workspace isolation** — do not modify unrelated projects (such as `OpenGym`).

## Repository Structure

```text
fireOS/
├── docs/
│   ├── LICENSE-DECISION.md
│   └── reverse-engineering/
│       ├── adb-setup.md
│       ├── ble-services.md        (Phase 0 Stage C/D)
│       ├── device-discovery.md    (Phase 0 Stage A/B)
│       └── scope-and-constraints.md
├── .gitignore
└── README.md
```

## Current Status

- **Active Phase**: Phase 0 — Android ADB and Bluetooth Discovery
- **Branch Strategy**: `main` holds stable project documentation and verified milestones; active Phase 0 discovery work proceeds on `phase-0/adb-ble-discovery` prior to review.
