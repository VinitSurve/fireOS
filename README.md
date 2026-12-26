# FireOS × Fire-Boltt 162

A software-only reverse-engineering and interoperability project for the **Fire-Boltt 162** smartwatch, investigated via an Android companion device (**Redmi 10 Prime**) running the official **Da Fit** application from an Apple Silicon macOS workstation.

## Project Goals

- Safely inspect and document the Fire-Boltt 162 Bluetooth Low Energy (BLE) GATT profile, service UUIDs, characteristics, and protocol behavior without modifying firmware or hardware.
- Compare observed device behavior between a working Fire-Boltt 162 unit and a faulty unit experiencing excessive battery drain.
- Build an independent, read-only FireOS companion client (starting on Android Kotlin and macOS Swift) grounded strictly in verified evidence.

## Non-Negotiable Constraints

1. **Software-only investigation** — no opening either watch, no soldering, and no hardware modifications.
2. **No hardware purchases** — use only existing devices (MacBook Air M5, Redmi 10 Prime, Fire-Boltt 162 units).
3. **No firmware flashing or OTA experiments**.
4. **Preserve existing pairing and data** — do not factory-reset, unpair the watch, or disrupt the existing Da Fit configuration.
5. **Privacy first** — never commit or log private notifications, message contents, serial numbers (`0x2A25`), authentication tokens, credentials, or unrelated device identifiers.
6. **Workspace isolation** — do not modify unrelated projects (such as `OpenGym`).

## Repository Structure

```text
fireOS/
├── android/
│   └── fireos-ble-prototype/             (Structural Kotlin read-only BLE client scaffold)
├── docs/
│   ├── LICENSE-DECISION.md
│   ├── architecture/
│   │   ├── android-readonly-prototype-plan.md
│   │   ├── ble-client-architecture.md
│   │   ├── notification-utility-protocol-and-roadmap.md
│   │   └── phase-1-implementation-plan.md
│   └── reverse-engineering/
│       ├── adb-setup.md
│       ├── ble-services.md
│       ├── device-discovery.md
│       ├── protocol-research.md
│       ├── scope-and-constraints.md
│       └── evidence/
├── scripts/
│   └── parse_nrf_log.py                  (Offline nRF log parser with PII redaction)
├── shared/
│   └── uuid-registry.json                (Shared BLE UUID registry & safety policies)
├── tests/
│   └── test_parse_nrf_log.py             (Python unit test suite)
├── .gitignore
└── README.md
```

## Current Status

- **Completed**: Phase 0 & 0.5 ADB/BLE discovery + Realtek X0014 analysis; Phase 1 read-only standard SIG prototype (`10` services, `42` chars, standard GAP/GATT/DIS/Battery/HR descriptor checks verified live).
- **Paused**: Phase 2 heart-rate (`0x2A37`) streaming (existing parser & tests preserved; zero CCCD/characteristic writes performed).
- **Active Focus**: MoYoung `0xFEEA` notification forwarding, WhatsApp/SMS/call/music/utility protocol research & revised roadmap ([notification-utility-protocol-and-roadmap.md](docs/architecture/notification-utility-protocol-and-roadmap.md)) on `phase-0/adb-ble-discovery` (`main` untouched).
