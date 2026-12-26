# License Decision Record

- **Status**: Pending repository owner decision
- **Date**: 2026-12-26

## Context

FireOS is a clean-room, software-only reverse-engineering project documenting the Fire-Boltt 162 BLE interface and building companion software. During Phase 0 (Stage D), public documentation and open-source companion ecosystems—including [Gadgetbridge](https://codeberg.org/Freeyourgadget/Gadgetbridge) (GPL-3.0-or-later)—are consulted strictly as reference material to compare observed GATT UUIDs and packet behaviors.

## Options Under Consideration

| License | Pros | Considerations |
| --- | --- | --- |
| **MIT / Apache-2.0** | Permissive; easy integration with personal/mobile apps | Cannot copy GPL-3.0 code from Gadgetbridge; must remain strictly independent clean-room implementation |
| **GPL-3.0-or-later** | Strong copyleft; compatible if future work adapts Gadgetbridge protocol handlers | Requires derivative distributions to remain GPL-3.0 |

## Decision

No `LICENSE` file has been added yet. Until a final license is chosen by the project owner, no third-party GPL code will be copied into this repository; all Phase 0 documentation reflects original observations and attributed public references only.
