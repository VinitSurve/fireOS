#!/usr/bin/env python3
"""Offline parser for nRF Connect text logs and sanitized GATT summaries."""

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from typing import Any

REDACTED_UUIDS = {
    "00002a25-0000-1000-8000-00805f9b34fb",
    "2a25",
    "0x2a25",
}

SERVICE_LINE_RE = re.compile(
    r"^\s*-\s*(?P<name>.+?)\s*\((?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4})\)\s*$"
)
CHAR_LINE_RE = re.compile(
    r"^\s*--\s*(?P<name>.+?)\s*\((?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4})\)"
    r"(?:\s*\[(?P<props>[^\]]+)\])?\s*$"
)
VALUE_LINE_RE = re.compile(
    r"Read Response received from\s+(?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4}),\s*value:\s*(?P<value>.+)$",
    re.IGNORECASE,
)


def normalize_uuid(raw_uuid: str) -> str:
    """Normalize a 16-bit or 128-bit UUID string to lowercase."""
    cleaned = raw_uuid.strip().lower()
    if cleaned.startswith("0x"):
        cleaned = cleaned[2:]
    if len(cleaned) == 4 and all(c in "0123456789abcdef" for c in cleaned):
        return f"0000{cleaned}-0000-1000-8000-00805f9b34fb"
    return cleaned


def is_sensitive_uuid(raw_uuid: str) -> bool:
    """Return True for characteristics whose read values must never be exposed."""
    norm = normalize_uuid(raw_uuid)
    return raw_uuid.strip().lower() in REDACTED_UUIDS or norm in REDACTED_UUIDS


def parse_nrf_log_text(content: str) -> dict[str, Any]:
    """Parse nRF Connect exported text log lines into structured GATT findings."""
    services: list[dict[str, Any]] = []
    read_values: dict[str, str] = {}
    current_service: dict[str, Any] | None = None

    for line in content.splitlines():
        char_match = CHAR_LINE_RE.match(line)
        if char_match and current_service is not None:
            props_raw = char_match.group("props") or ""
            props = [p.strip().upper() for p in props_raw.split(",") if p.strip()]
            raw_uuid = char_match.group("uuid").strip()
            current_service["characteristics"].append(
                {
                    "name": char_match.group("name").strip(),
                    "raw_uuid": raw_uuid,
                    "uuid": normalize_uuid(raw_uuid),
                    "properties": props,
                }
            )
            continue

        svc_match = SERVICE_LINE_RE.match(line)
        if svc_match:
            raw_uuid = svc_match.group("uuid").strip()
            current_service = {
                "name": svc_match.group("name").strip(),
                "raw_uuid": raw_uuid,
                "uuid": normalize_uuid(raw_uuid),
                "characteristics": [],
            }
            services.append(current_service)
            continue

        val_match = VALUE_LINE_RE.search(line)
        if val_match:
            raw_uuid = val_match.group("uuid").strip()
            norm_uuid = normalize_uuid(raw_uuid)
            value = (
                "[REDACTED_SERIAL_NUMBER]"
                if is_sensitive_uuid(raw_uuid)
                else val_match.group("value").strip()
            )
            read_values[norm_uuid] = value

    return {
        "service_count": len(services),
        "services": services,
        "read_values": read_values,
    }


def main() -> int:
    """CLI entrypoint for parsing an exported nRF Connect text log."""
    parser = argparse.ArgumentParser(
        description="Parse an exported nRF Connect text log into sanitized JSON."
    )
    parser.add_argument("input_path", type=Path, help="Path to nRF Connect log file")
    args = parser.parse_args()

    parsed = parse_nrf_log_text(args.input_path.read_text(encoding="utf-8"))
    print(json.dumps(parsed, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
