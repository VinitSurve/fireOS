#!/usr/bin/env python3
"""Offline parser for nRF Connect text logs and FireOSBle Android logcat traces."""

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from typing import Any

REDACTED_VALUE_MAP = {
    "00002a25-0000-1000-8000-00805f9b34fb": "[REDACTED_SERIAL_NUMBER]",
    "00002a23-0000-1000-8000-00805f9b34fb": "[REDACTED_SYSTEM_ID]",
    "0000ffd2-0000-1000-8000-00805f9b34fb": "[REDACTED_OTA_MAC]",
    "0000fec9-0000-1000-8000-00805f9b34fb": "[REDACTED_AIRSYNC_MAC]",
}

SERVICE_LINE_RE = re.compile(
    r"^\s*-\s*(?P<name>.+?)\s*\((?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4})\)\s*$"
)
CHAR_LINE_RE = re.compile(
    r"^\s*--\s*(?P<name>.+?)\s*\((?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4})\)"
    r"(?:\s*\[(?P<props>[^\]]+)\])?\s*$"
)
DESC_LINE_RE = re.compile(
    r"^\s*---\s*(?P<name>.+?)\s*\((?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4})\)\s*$"
)
VALUE_LINE_RE = re.compile(
    r"(?:Read Response|Notification|Indication)\s+received\s+from\s+"
    r"(?P<uuid>[0-9a-fA-F-]{4,36}|0x[0-9a-fA-F]{4}),\s*value:\s*(?P<value>.+)$",
    re.IGNORECASE,
)

FIREOS_SVC_RE = re.compile(r"FireOSBle:\s+SVC\[\d+\]\s+uuid=(?P<uuid>[0-9a-fA-F-]+)")
FIREOS_CHR_RE = re.compile(
    r"FireOSBle:\s+CHR\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+props=\[(?P<props>[^\]]*)\]\s+descs=\[(?P<descs>[^\]]*)\]"
)
FIREOS_READ_RE = re.compile(
    r"FireOSBle:\s+Read\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+status=(?P<status>-?\d+)\s+bytes=(?P<bytes>\d+)"
)


def normalize_uuid(raw_uuid: str) -> str:
    """Normalize a 16-bit or 128-bit UUID string to lowercase canonical form."""
    cleaned = raw_uuid.strip().lower()
    if cleaned.startswith("0x"):
        cleaned = cleaned[2:]
    if len(cleaned) == 4 and all(c in "0123456789abcdef" for c in cleaned):
        return f"0000{cleaned}-0000-1000-8000-00805f9b34fb"
    return cleaned


def redaction_label(raw_uuid: str) -> str | None:
    """Return a redaction placeholder if the UUID holds sensitive device identity data."""
    return REDACTED_VALUE_MAP.get(normalize_uuid(raw_uuid))


def is_sensitive_uuid(raw_uuid: str) -> bool:
    """Return True for characteristics whose read values must not enter public logs."""
    return redaction_label(raw_uuid) is not None


def _parse_properties(props_raw: str) -> list[str]:
    """Split comma- or pipe-delimited characteristic properties."""
    tokens = re.split(r"[,|]+", props_raw)
    return [token.strip().upper() for token in tokens if token.strip()]


def parse_nrf_log_text(content: str) -> dict[str, Any]:
    """Parse nRF Connect exported text log lines into structured GATT findings."""
    services: list[dict[str, Any]] = []
    read_values: dict[str, str] = {}
    current_service: dict[str, Any] | None = None
    current_char: dict[str, Any] | None = None

    for line in content.splitlines():
        desc_match = DESC_LINE_RE.match(line)
        if desc_match and current_char is not None:
            raw_uuid = desc_match.group("uuid").strip()
            current_char["descriptors"].append(
                {
                    "name": desc_match.group("name").strip(),
                    "raw_uuid": raw_uuid,
                    "uuid": normalize_uuid(raw_uuid),
                }
            )
            continue

        char_match = CHAR_LINE_RE.match(line)
        if char_match and current_service is not None:
            props = _parse_properties(char_match.group("props") or "")
            raw_uuid = char_match.group("uuid").strip()
            current_char = {
                "name": char_match.group("name").strip(),
                "raw_uuid": raw_uuid,
                "uuid": normalize_uuid(raw_uuid),
                "properties": props,
                "descriptors": [],
            }
            current_service["characteristics"].append(current_char)
            continue

        svc_match = SERVICE_LINE_RE.match(line)
        if svc_match:
            raw_uuid = svc_match.group("uuid").strip()
            current_char = None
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
            placeholder = redaction_label(raw_uuid)
            read_values[norm_uuid] = placeholder if placeholder else val_match.group("value").strip()

    return {
        "service_count": len(services),
        "services": services,
        "read_values": read_values,
    }


def parse_fireosble_logcat(content: str) -> dict[str, Any]:
    """Parse FireOSBle logcat inventory and read telemetry lines into structured JSON."""
    services: list[dict[str, Any]] = []
    reads: list[dict[str, Any]] = []
    current_service: dict[str, Any] | None = None

    for line in content.splitlines():
        svc_match = FIREOS_SVC_RE.search(line)
        if svc_match:
            current_service = {
                "uuid": normalize_uuid(svc_match.group("uuid")),
                "characteristics": [],
            }
            services.append(current_service)
            continue

        chr_match = FIREOS_CHR_RE.search(line)
        if chr_match and current_service is not None:
            descs = [
                normalize_uuid(d)
                for d in chr_match.group("descs").split(",")
                if d.strip()
            ]
            current_service["characteristics"].append(
                {
                    "uuid": normalize_uuid(chr_match.group("uuid")),
                    "properties": _parse_properties(chr_match.group("props")),
                    "descriptors": descs,
                }
            )
            continue

        read_match = FIREOS_READ_RE.search(line)
        if read_match:
            uuid = normalize_uuid(read_match.group("uuid"))
            reads.append(
                {
                    "uuid": uuid,
                    "status": int(read_match.group("status")),
                    "bytes": int(read_match.group("bytes")),
                    "sensitive": is_sensitive_uuid(uuid),
                }
            )

    return {
        "service_count": len(services),
        "characteristic_count": sum(len(s["characteristics"]) for s in services),
        "services": services,
        "reads": reads,
    }


def main() -> int:
    """CLI entrypoint for parsing nRF Connect logs or FireOSBle logcat traces."""
    parser = argparse.ArgumentParser(
        description="Parse an nRF Connect log or FireOSBle logcat trace into sanitized JSON."
    )
    parser.add_argument("input_path", type=Path, help="Path to log file")
    parser.add_argument(
        "--format",
        choices=("nrf", "fireosble"),
        default="nrf",
        help="Input log format (default: nrf)",
    )
    args = parser.parse_args()

    text = args.input_path.read_text(encoding="utf-8")
    parsed = parse_fireosble_logcat(text) if args.format == "fireosble" else parse_nrf_log_text(text)
    print(json.dumps(parsed, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
