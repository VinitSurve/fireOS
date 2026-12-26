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
    "0000fee4-0000-1000-8000-00805f9b34fb": "[REDACTED_MATCHING_MAC]",
}

REALTEK_IC_TYPES = {
    0x03: "Bee1",
    0x04: "BBPro",
    0x05: "Bee2",
    0x06: "BBLite ANC",
    0x07: "BBPro2",
    0x08: "BBLite",
    0x09: "SBee2",
    0x0A: "BBPro3",
    0x0B: "BB2",
    0x0C: "Bee3",
}

REALTEK_IMAGE_NAMES = {
    0x2790: "OTA Header",
    0x2791: "Secure Boot Loader",
    0x2792: "ROM Patch",
    0x2793: "App",
    0x2794: "DSP System",
    0x2795: "DSP App",
    0x2796: "App Config",
    0x2797: "DSP Config",
    0x2798: "Ext Image 0",
    0x2799: "Ext Image 1",
    0x279A: "Ext Image 2",
    0x279B: "Ext Image 3",
    0x279C: "Sys Patch",
    0x279D: "Stack Patch",
    0x279F: "Framework",
    0x27A1: "Platform Ext",
    0x27A3: "Upper Stack",
    0x27A4: "Voice Prompt Data",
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

FIREOS_SVC_RE = re.compile(r"FireOSBle(?:\(\d+\))?:\s+SVC\[\d+\]\s+uuid=(?P<uuid>[0-9a-fA-F-]+)")
FIREOS_CHR_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+CHR\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+props=\[(?P<props>[^\]]*)\]\s+descs=\[(?P<descs>[^\]]*)\]"
)
FIREOS_READ_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+Read\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+status=(?P<status>-?\d+)\s+bytes=(?P<bytes>\d+)"
)
FIREOS_PROP_READ_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+PropRead\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+status=(?P<status>-?\d+)\s+"
    r"bytes=(?P<bytes>\d+)\s+hex=\[(?P<hex>\[[^\]]+\]|[^\]]+)\]"
)
FIREOS_STD_READ_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+StdRead\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+status=(?P<status>-?\d+)\s+"
    r"bytes=(?P<bytes>\d+)\s+hex=\[(?P<hex>[^\]]+)\]"
)
FIREOS_DESC_READ_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+DescRead\s+char=(?P<char_uuid>[0-9a-fA-F-]+)\s+"
    r"desc=(?P<desc_uuid>[0-9a-fA-F-]+)\s+status=(?P<status>-?\d+)\s+bytes=(?P<bytes>\d+)\s+"
    r"hex=\[(?P<hex>[^\]]+)\]\s+state=\"(?P<state>[^\"]*)\""
)
FIREOS_NOTIFY_RE = re.compile(
    r"FireOSBle(?:\(\d+\))?:\s+Notify\s+uuid=(?P<uuid>[0-9a-fA-F-]+)\s+bytes=(?P<bytes>\d+)"
    r"(?:\s+hex=\[(?P<hex>[^\]]+)\])?"
)


def parse_hex_bytes(hex_text: str) -> bytes | None:
    """Convert space-separated hex bytes to raw bytes, returning None for sentinel text."""
    cleaned = hex_text.strip()
    if not cleaned or cleaned.startswith("(") or cleaned.startswith("[") or "REDACTED" in cleaned:
        return None
    parts = cleaned.split()
    try:
        return bytes(int(part, 16) for part in parts)
    except ValueError:
        return None


def decode_realtek_protocol_type(payload: bytes) -> dict[str, Any] | None:
    """Decode Realtek 0xFFF3 uint16 LE protocol type."""
    if len(payload) < 2:
        return None
    protocol_type = int.from_bytes(payload[:2], "little")
    return {"protocol_type": protocol_type, "protocol_type_hex": f"0x{protocol_type:04X}"}


def decode_realtek_device_info_x0014(payload: bytes) -> dict[str, Any] | None:
    """Decode Realtek 0xFFF1 X0014 DeviceInfo header with bounds checks."""
    if len(payload) < 9:
        return None
    ic_type = payload[0]
    spec_version = payload[1] & 0x0F
    flags = payload[2]
    temp_buf_size = int.from_bytes(payload[4:6], "little")
    bank_indicator = payload[6]
    mtu = int.from_bytes(payload[7:9], "little")
    return {
        "ic_type": ic_type,
        "ic_family": REALTEK_IC_TYPES.get(ic_type, f"Unknown(0x{ic_type:02X})"),
        "spec_version": spec_version,
        "feature_flags": f"0x{flags:02X}",
        "ota_temp_buffer_size": temp_buf_size,
        "update_bank_indicator": bank_indicator,
        "mtu": mtu,
    }


def decode_realtek_image_versions(payload: bytes) -> dict[str, Any] | None:
    """Decode Realtek 0xFFE0 active image version table with bounds checks."""
    if len(payload) < 2:
        return None
    bank_indicator = payload[0]
    count = payload[1]
    if len(payload) < 2 + count * 6:
        return None
    entries = []
    for idx in range(count):
        off = 2 + idx * 6
        img_id = int.from_bytes(payload[off : off + 2], "little")
        ver_raw = int.from_bytes(payload[off + 2 : off + 6], "little")
        entries.append(
            {
                "image_id": f"0x{img_id:04X}",
                "name": REALTEK_IMAGE_NAMES.get(img_id, f"Image(0x{img_id:04X})"),
                "version_raw": f"0x{ver_raw:08X}",
            }
        )
    return {"bank_indicator": bank_indicator, "count": count, "entries": entries}


def decode_realtek_image_section_sizes(payload: bytes) -> dict[str, Any] | None:
    """Decode Realtek 0xFFF4 image section size table with bounds checks."""
    if len(payload) < 1:
        return None
    count = payload[0]
    if len(payload) < 1 + count * 6:
        return None
    entries = []
    for idx in range(count):
        off = 1 + idx * 6
        img_id = int.from_bytes(payload[off : off + 2], "little")
        size_bytes = int.from_bytes(payload[off + 2 : off + 6], "little")
        entries.append(
            {
                "image_id": f"0x{img_id:04X}",
                "name": REALTEK_IMAGE_NAMES.get(img_id, f"Image(0x{img_id:04X})"),
                "size_bytes": size_bytes,
            }
        )
    return {"count": count, "entries": entries}


def decode_proprietary_payload(uuid: str, payload: bytes) -> dict[str, Any] | None:
    """Decode a verified proprietary payload format if applicable."""
    norm = normalize_uuid(uuid)
    if norm == "0000fff3-0000-1000-8000-00805f9b34fb":
        return decode_realtek_protocol_type(payload)
    if norm == "0000fff1-0000-1000-8000-00805f9b34fb":
        return decode_realtek_device_info_x0014(payload)
    if norm == "0000ffe0-0000-1000-8000-00805f9b34fb":
        return decode_realtek_image_versions(payload)
    if norm == "0000fff4-0000-1000-8000-00805f9b34fb":
        return decode_realtek_image_section_sizes(payload)
    return None


def decode_heart_rate_measurement(payload: bytes) -> dict[str, Any] | None:
    """Decode Bluetooth SIG 0x2A37 Heart Rate Measurement (8-bit and 16-bit) with bounds checks."""
    if len(payload) < 2:
        return None
    flags = payload[0]
    is_16bit = bool(flags & 0x01)
    if is_16bit:
        if len(payload) < 3:
            return None
        bpm = int.from_bytes(payload[1:3], "little")
        offset = 3
    else:
        bpm = payload[1]
        offset = 2
    contact_bits = (flags >> 1) & 0x03
    contact = {2: "not_detected", 3: "detected"}.get(contact_bits, "not_supported")
    energy_kj = None
    if flags & 0x08:
        if offset + 2 > len(payload):
            return None
        energy_kj = int.from_bytes(payload[offset : offset + 2], "little")
        offset += 2
    rr_intervals_raw: list[int] = []
    if flags & 0x10:
        if (len(payload) - offset) % 2 != 0:
            return None
        while offset + 2 <= len(payload):
            rr_intervals_raw.append(int.from_bytes(payload[offset : offset + 2], "little"))
            offset += 2
    return {
        "bpm": bpm,
        "is_16bit": is_16bit,
        "sensor_contact": contact,
        "energy_expended_kj": energy_kj,
        "rr_intervals_raw": rr_intervals_raw,
    }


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
    standard_reads: list[dict[str, Any]] = []
    descriptor_reads: list[dict[str, Any]] = []
    proprietary_reads: list[dict[str, Any]] = []
    notifications: list[dict[str, Any]] = []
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

        prop_match = FIREOS_PROP_READ_RE.search(line)
        if prop_match:
            uuid = normalize_uuid(prop_match.group("uuid"))
            status = int(prop_match.group("status"))
            byte_count = int(prop_match.group("bytes"))
            placeholder = redaction_label(uuid)
            raw_hex = placeholder if placeholder else prop_match.group("hex").strip()
            payload = None if (placeholder or status != 0) else parse_hex_bytes(raw_hex)
            proprietary_reads.append(
                {
                    "uuid": uuid,
                    "status": status,
                    "bytes": byte_count,
                    "hex": raw_hex,
                    "sensitive": is_sensitive_uuid(uuid) or "REDACTED" in raw_hex,
                    "decoded": decode_proprietary_payload(uuid, payload) if payload is not None else None,
                }
            )
            continue

        std_match = FIREOS_STD_READ_RE.search(line)
        if std_match:
            uuid = normalize_uuid(std_match.group("uuid"))
            placeholder = redaction_label(uuid)
            standard_reads.append(
                {
                    "uuid": uuid,
                    "status": int(std_match.group("status")),
                    "bytes": int(std_match.group("bytes")),
                    "hex": placeholder if placeholder else std_match.group("hex").strip(),
                    "sensitive": is_sensitive_uuid(uuid),
                }
            )
            continue

        desc_match = FIREOS_DESC_READ_RE.search(line)
        if desc_match:
            descriptor_reads.append(
                {
                    "char_uuid": normalize_uuid(desc_match.group("char_uuid")),
                    "desc_uuid": normalize_uuid(desc_match.group("desc_uuid")),
                    "status": int(desc_match.group("status")),
                    "bytes": int(desc_match.group("bytes")),
                    "hex": desc_match.group("hex").strip(),
                    "state": desc_match.group("state"),
                }
            )
            continue

        notify_match = FIREOS_NOTIFY_RE.search(line)
        if notify_match:
            uuid = normalize_uuid(notify_match.group("uuid"))
            raw_hex = (notify_match.group("hex") or "").strip()
            payload = parse_hex_bytes(raw_hex) if raw_hex else None
            decoded_hr = (
                decode_heart_rate_measurement(payload)
                if (payload is not None and uuid == "00002a37-0000-1000-8000-00805f9b34fb")
                else None
            )
            notifications.append(
                {
                    "uuid": uuid,
                    "bytes": int(notify_match.group("bytes")),
                    "hex": raw_hex or None,
                    "sensitive": is_sensitive_uuid(uuid),
                    "decoded": decoded_hr,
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
        "standard_reads": standard_reads,
        "descriptor_reads": descriptor_reads,
        "proprietary_reads": proprietary_reads,
        "notifications": notifications,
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
