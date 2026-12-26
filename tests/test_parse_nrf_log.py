"""Unit tests for offline GATT log parsers and the 10-service UUID registry."""

import json
import re
import sys
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(REPO_ROOT / "scripts"))

from parse_nrf_log import (  # noqa: E402
    decode_heart_rate_measurement,
    decode_realtek_device_info_x0014,
    decode_realtek_image_section_sizes,
    decode_realtek_image_versions,
    decode_realtek_protocol_type,
    is_sensitive_uuid,
    normalize_uuid,
    parse_fireosble_logcat,
    parse_nrf_log_text,
)


UUID_RE = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

SAMPLE_NRF_LOG = """
I 20:06:01.100 Services discovered:
- Battery Service (0x180F)
-- Battery Level (0x2A19) [READ | NOTIFY]
--- Client Characteristic Configuration (0x2902)
- Device Information (0x180A)
-- Manufacturer Name String (0x2A29) [READ]
-- Serial Number String (0x2A25) [READ]
-- System ID (0x2A23) [READ]
- Unknown Service (0000d0ff-3c17-d293-8e48-14fe2e4da212)
-- Unknown Characteristic (0000ffd1-3c17-d293-8e48-14fe2e4da212) [WRITE NO RESPONSE]
I 20:06:05.200 Read Response received from 00002a19-0000-1000-8000-00805f9b34fb, value: (0x) 55
I 20:06:06.300 Read Response received from 0x2A25, value: SECRET-SERIAL-12345
I 20:06:07.100 Read Response received from 0x2A23, value: (0x) 01-02-03-04-05-06-07-08
I 20:06:08.500 Notification received from 0x2A19, value: (0x) 54
"""

SAMPLE_FIREOSBLE_LOG = """
12-26 20:35:47.049 19031 19048 I FireOSBle: SVC[2] uuid=000001ff-3c17-d293-8e48-14fe2e4da212 type=0
12-26 20:35:47.049 19031 19048 I FireOSBle:   CHR uuid=0000ff03-0000-1000-8000-00805f9b34fb props=[NOTIFY] descs=[00002902-0000-1000-8000-00805f9b34fb]
12-26 20:35:47.052 19031 19048 I FireOSBle: SVC[9] uuid=000002fd-3c17-d293-8e48-14fe2e4da212 type=0
12-26 20:35:47.053 19031 19048 I FireOSBle:   CHR uuid=0000fd03-0000-1000-8000-00805f9b34fb props=[WRITE_NO_RESPONSE, WRITE] descs=[]
12-26 20:35:47.196 19031 19048 I FireOSBle: Read uuid=00002a19-0000-1000-8000-00805f9b34fb status=0 bytes=1
"""


class ParseNrfLogTests(unittest.TestCase):
    """Tests for UUID normalization, nRF/FireOSBle parsing, and PII redaction."""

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
        self.assertTrue(is_sensitive_uuid("0x2A23"))
        self.assertTrue(is_sensitive_uuid("0xFFD2"))
        self.assertTrue(is_sensitive_uuid("0xFEC9"))
        self.assertTrue(is_sensitive_uuid("0xFEE4"))
        self.assertFalse(is_sensitive_uuid("0x2A19"))

    def test_parse_services_descriptors_and_redacts_identifiers(self) -> None:
        result = parse_nrf_log_text(SAMPLE_NRF_LOG)
        self.assertEqual(result["service_count"], 3)

        battery_char = result["services"][0]["characteristics"][0]
        self.assertEqual(battery_char["properties"], ["READ", "NOTIFY"])
        self.assertEqual(
            battery_char["descriptors"][0]["uuid"],
            "00002902-0000-1000-8000-00805f9b34fb",
        )

        ota_char = result["services"][2]["characteristics"][0]
        self.assertEqual(ota_char["properties"], ["WRITE NO RESPONSE"])

        self.assertEqual(
            result["read_values"]["00002a19-0000-1000-8000-00805f9b34fb"],
            "(0x) 54",
        )
        self.assertEqual(
            result["read_values"]["00002a25-0000-1000-8000-00805f9b34fb"],
            "[REDACTED_SERIAL_NUMBER]",
        )
        self.assertEqual(
            result["read_values"]["00002a23-0000-1000-8000-00805f9b34fb"],
            "[REDACTED_SYSTEM_ID]",
        )

    def test_parse_fireosble_logcat_inventory_and_reads(self) -> None:
        parsed = parse_fireosble_logcat(SAMPLE_FIREOSBLE_LOG)
        self.assertEqual(parsed["service_count"], 2)
        self.assertEqual(parsed["characteristic_count"], 2)
        self.assertEqual(parsed["services"][0]["characteristics"][0]["properties"], ["NOTIFY"])
        self.assertEqual(
            parsed["services"][1]["characteristics"][0]["properties"],
            ["WRITE_NO_RESPONSE", "WRITE"],
        )
        self.assertEqual(parsed["reads"][0]["bytes"], 1)
        self.assertFalse(parsed["reads"][0]["sensitive"])

    def test_shared_uuid_registry_ten_services_and_42_characteristics(self) -> None:
        registry_path = REPO_ROOT / "shared" / "uuid-registry.json"
        data = json.loads(registry_path.read_text(encoding="utf-8"))
        self.assertEqual(len(data["services"]), 10)
        total_chars = sum(len(s["characteristics"]) for s in data["services"])
        self.assertEqual(total_chars, 42)
        for svc in data["services"]:
            self.assertRegex(svc["uuid"], UUID_RE)
            for ch in svc["characteristics"]:
                self.assertRegex(ch["uuid"], UUID_RE)
                if "pii_excluded" in ch.get("safety_policy", ""):
                    self.assertFalse(ch.get("value_read", False))
                    self.assertNotIn("observed_value", ch)
        svc_10 = data["services"][9]
        self.assertEqual(svc_10["uuid"], "000002fd-3c17-d293-8e48-14fe2e4da212")
        self.assertEqual(len(svc_10["characteristics"]), 2)

    def test_parse_prop_read_and_realtek_x0014_decoders(self) -> None:
        log = """
12-26 20:46:20.172 I/FireOSBle(23102): PropRead uuid=0000fff1-0000-1000-8000-00805f9b34fb status=0 bytes=13 hex=[0B 01 1D 00 59 01 00 F7 00 00 00 00 00]
12-26 20:46:21.157 I/FireOSBle(23102): PropRead uuid=0000fff3-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[14 00]
12-26 20:46:22.537 I/FireOSBle(23102): PropRead uuid=0000fee4-0000-1000-8000-00805f9b34fb status=0 bytes=6 hex=[11 22 33 44 55 66]
"""
        parsed = parse_fireosble_logcat(log)
        prop_reads = parsed["proprietary_reads"]
        self.assertEqual(len(prop_reads), 3)
        self.assertEqual(prop_reads[0]["decoded"]["ic_family"], "BB2")
        self.assertEqual(prop_reads[0]["decoded"]["mtu"], 247)
        self.assertEqual(prop_reads[1]["decoded"]["protocol_type_hex"], "0x0014")
        # Sensitive 0xFEE4 payload must always be redacted regardless of raw input.
        self.assertTrue(prop_reads[2]["sensitive"])
        self.assertEqual(prop_reads[2]["hex"], "[REDACTED_MATCHING_MAC]")
        self.assertIsNone(prop_reads[2]["decoded"])

        # Bounds checks on truncated buffers
        self.assertIsNone(decode_realtek_protocol_type(b"\x14"))
        self.assertIsNone(decode_realtek_device_info_x0014(b"\x0b\x01\x1d"))
        self.assertIsNone(decode_realtek_image_versions(b"\x00\x02\x90\x27"))
        self.assertIsNone(decode_realtek_image_section_sizes(b"\x02\x91\x27"))

        ffe0 = decode_realtek_image_versions(
            bytes.fromhex("00 02 90 27 01 00 00 00 93 27 40 10 80 66")
        )
        self.assertIsNotNone(ffe0)
        self.assertEqual(ffe0["entries"][1]["name"], "App")
        fff4 = decode_realtek_image_section_sizes(
            bytes.fromhex("02 91 27 00 20 00 00 93 27 00 00 10 00")
        )
        self.assertIsNotNone(fff4)
        self.assertEqual(fff4["entries"][1]["size_bytes"], 1048576)

    def test_parse_std_read_desc_read_and_notify_logcat(self) -> None:
        log = """
12-26 21:07:12.883 I/FireOSBle(29359): StdRead uuid=00002a50-0000-1000-8000-00805f9b34fb status=0 bytes=7 hex=[01 5D 00 00 00 00 01]
12-26 21:07:16.182 I/FireOSBle(29359): DescRead char=00002a19-0000-1000-8000-00805f9b34fb desc=00002902-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[01 00] state="Notify Enabled (0x0001)"
12-26 21:07:16.510 I/FireOSBle(29359): DescRead char=00002a37-0000-1000-8000-00805f9b34fb desc=00002902-0000-1000-8000-00805f9b34fb status=0 bytes=2 hex=[01 00] state="Notify Enabled (0x0001)"
"""
        parsed = parse_fireosble_logcat(log)
        self.assertEqual(len(parsed["standard_reads"]), 1)
        self.assertEqual(parsed["standard_reads"][0]["hex"], "01 5D 00 00 00 00 01")
        self.assertEqual(len(parsed["descriptor_reads"]), 2)
        self.assertEqual(parsed["descriptor_reads"][0]["state"], "Notify Enabled (0x0001)")
        self.assertEqual(parsed["notifications"], [])

    def test_decode_heart_rate_measurement_and_notify_line(self) -> None:
        hr8 = decode_heart_rate_measurement(bytes([0x06, 74]))
        self.assertIsNotNone(hr8)
        self.assertEqual(hr8["bpm"], 74)
        self.assertFalse(hr8["is_16bit"])
        self.assertEqual(hr8["sensor_contact"], "detected")

        hr16 = decode_heart_rate_measurement(bytes.fromhex("19 04 01 32 00 20 03"))
        self.assertIsNotNone(hr16)
        self.assertEqual(hr16["bpm"], 260)
        self.assertTrue(hr16["is_16bit"])
        self.assertEqual(hr16["energy_expended_kj"], 50)
        self.assertEqual(hr16["rr_intervals_raw"], [800])

        self.assertIsNone(decode_heart_rate_measurement(b"\x00"))
        self.assertIsNone(decode_heart_rate_measurement(b"\x01\x48"))

        notify_log = (
            "12-26 21:15:01.100 I/FireOSBle(30001): Notify uuid=00002a37-0000-1000-8000-00805f9b34fb "
            "bytes=2 hex=[06 4B] bpm=75 details=\"8b contact=detected\"\n"
        )
        parsed = parse_fireosble_logcat(notify_log)
        self.assertEqual(len(parsed["notifications"]), 1)
        self.assertEqual(parsed["notifications"][0]["decoded"]["bpm"], 75)


if __name__ == "__main__":
    unittest.main()
