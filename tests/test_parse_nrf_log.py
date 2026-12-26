"""Unit tests for the offline nRF Connect log parser and shared UUID registry."""

import json
import sys
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(REPO_ROOT / "scripts"))

from parse_nrf_log import is_sensitive_uuid, normalize_uuid, parse_nrf_log_text  # noqa: E402


SAMPLE_NRF_LOG = """
I 20:06:01.100 Services discovered:
- Battery Service (0x180F)
-- Battery Level (0x2A19) [READ, NOTIFY]
- Device Information (0x180A)
-- Manufacturer Name String (0x2A29) [READ]
-- Serial Number String (0x2A25) [READ]
- Unknown Service (0000d0ff-3c17-d293-8e48-14fe2e4da212)
-- Unknown Characteristic (0000ffd1-3c17-d293-8e48-14fe2e4da212) [WRITE]
I 20:06:05.200 Read Response received from 00002a19-0000-1000-8000-00805f9b34fb, value: (0x) 55
I 20:06:06.300 Read Response received from 0x2A25, value: SECRET-SERIAL-12345
"""


class ParseNrfLogTests(unittest.TestCase):
    """Tests for UUID normalization, parsing, and serial-number redaction."""

    def test_normalize_uuid(self) -> None:
        self.assertEqual(
            normalize_uuid("0x180F"),
            "0000180f-0000-1000-8000-00805f9b34fb",
        )
        self.assertEqual(
            normalize_uuid("0000D0FF-3C17-D293-8E48-14FE2E4DA212"),
            "0000d0ff-3c17-d293-8e48-14fe2e4da212",
        )

    def test_sensitive_uuid_detection(self) -> None:
        self.assertTrue(is_sensitive_uuid("0x2A25"))
        self.assertTrue(is_sensitive_uuid("00002a25-0000-1000-8000-00805f9b34fb"))
        self.assertFalse(is_sensitive_uuid("0x2A19"))

    def test_parse_services_characteristics_and_redacts_serial(self) -> None:
        result = parse_nrf_log_text(SAMPLE_NRF_LOG)
        self.assertEqual(result["service_count"], 3)
        self.assertEqual(result["services"][0]["characteristics"][0]["properties"], ["READ", "NOTIFY"])
        self.assertEqual(
            result["read_values"]["00002a19-0000-1000-8000-00805f9b34fb"],
            "(0x) 55",
        )
        self.assertEqual(
            result["read_values"]["00002a25-0000-1000-8000-00805f9b34fb"],
            "[REDACTED_SERIAL_NUMBER]",
        )

    def test_shared_uuid_registry_is_valid_json_and_excludes_serial_reads(self) -> None:
        registry_path = REPO_ROOT / "shared" / "uuid-registry.json"
        data = json.loads(registry_path.read_text(encoding="utf-8"))
        self.assertEqual(len(data["services"]), 9)
        dev_info = next(s for s in data["services"] if s["short_uuid"] == "0x180A")
        serial = next(c for c in dev_info["characteristics"] if c["short_uuid"] == "0x2A25")
        self.assertEqual(serial["safety_policy"], "pii_excluded_do_not_read_or_publish")


if __name__ == "__main__":
    unittest.main()
