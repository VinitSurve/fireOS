"""Unit tests for the offline 0xFE 0xEA protocol encoder/decoder."""

import sys
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(REPO_ROOT / "scripts"))

from feea_codec import (  # noqa: E402
    EXTENDED_LEN_FLAG,
    HEADER_SIZE,
    MAX_FRAME_LENGTH,
    MAX_PAYLOAD_LENGTH,
    SHORT_LEN_FLAG,
    FeeaCodecError,
    decode_frame,
    encode_frame,
)


class FeeaCodecTests(unittest.TestCase):
    """Comprehensive boundary, validation, and round-trip tests for feea_codec."""

    def test_empty_payload_encoding_and_decoding(self) -> None:
        encoded = encode_frame(0x61)
        self.assertEqual(encoded, bytes([0xFE, 0xEA, 0x10, 0x05, 0x61]))
        decoded = decode_frame(encoded)
        self.assertEqual(decoded.command_id, 0x61)
        self.assertEqual(decoded.payload, b"")
        self.assertEqual(decoded.total_length, 5)
        self.assertFalse(decoded.is_extended)

    def test_short_payload_and_19_byte_boundary(self) -> None:
        payload_14 = bytes(range(14))
        encoded = encode_frame(0x17, payload_14)
        self.assertEqual(encoded[:5], bytes([0xFE, 0xEA, SHORT_LEN_FLAG, 19, 0x17]))
        decoded = decode_frame(encoded)
        self.assertEqual(decoded.total_length, 19)
        self.assertFalse(decoded.is_extended)
        self.assertEqual(decoded.payload, payload_14)

    def test_20_byte_boundary_uses_extended_header(self) -> None:
        payload_15 = bytes([0xAB] * 15)
        encoded = encode_frame(0x41, payload_15)
        self.assertEqual(encoded[:5], bytes([0xFE, 0xEA, EXTENDED_LEN_FLAG, 20, 0x41]))
        decoded = decode_frame(encoded)
        self.assertEqual(decoded.total_length, 20)
        self.assertTrue(decoded.is_extended)
        self.assertEqual(decoded.payload, payload_15)

    def test_extended_and_maximum_supported_frame_sizes(self) -> None:
        payload_256 = bytes([i % 256 for i in range(256)])
        encoded_261 = encode_frame(0x7B, payload_256)
        # 5 + 256 = 261 = 0x0105 -> byte2 = 0x21, byte3 = 0x05
        self.assertEqual(encoded_261[:5], bytes([0xFE, 0xEA, 0x21, 0x05, 0x7B]))
        self.assertEqual(decode_frame(encoded_261).payload, payload_256)

        max_payload = bytes([0x5A] * MAX_PAYLOAD_LENGTH)
        encoded_max = encode_frame(0xFF, max_payload)
        self.assertEqual(len(encoded_max), MAX_FRAME_LENGTH)
        self.assertEqual(encoded_max[:5], bytes([0xFE, 0xEA, 0x2F, 0xFF, 0xFF]))
        decoded_max = decode_frame(encoded_max)
        self.assertEqual(decoded_max.total_length, MAX_FRAME_LENGTH)
        self.assertEqual(decoded_max.payload, max_payload)
        self.assertTrue(decoded_max.is_extended)

    def test_round_trip_across_lengths(self) -> None:
        for size in (0, 1, 5, 14, 15, 16, 250, 251, 512, 1024, MAX_PAYLOAD_LENGTH):
            cmd = (size * 7 + 3) & 0xFF
            payload = bytes((i + size) & 0xFF for i in range(size))
            frame = encode_frame(cmd, payload)
            decoded = decode_frame(frame)
            self.assertEqual(decoded.command_id, cmd)
            self.assertEqual(decoded.payload, payload)
            self.assertEqual(decoded.total_length, HEADER_SIZE + size)

    def test_invalid_inputs_rejected(self) -> None:
        for bad_cmd in (-1, 256, 999, True, "61"):  # type: ignore[arg-type]
            with self.assertRaises(FeeaCodecError):
                encode_frame(bad_cmd)  # type: ignore[arg-type]

        with self.assertRaises(FeeaCodecError):
            encode_frame(0x25, "abc")  # type: ignore[arg-type]

        with self.assertRaises(FeeaCodecError):
            encode_frame(0x25, bytes(MAX_PAYLOAD_LENGTH + 1))

    def test_invalid_headers_truncated_and_mismatched_lengths_rejected(self) -> None:
        # Wrong magic bytes
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEB, 0x10, 0x05, 0x25]))
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFF, 0xEA, 0x10, 0x05, 0x25]))

        # Invalid length flag byte
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x30, 0x05, 0x25]))
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x11, 0x05, 0x25]))

        # Non-canonical mode/length pairings
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x10, 0x04, 0x25]))
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x10, 20, 0x25]) + bytes(15))
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x20, 19, 0x25]) + bytes(14))

        # Truncated frames
        for short_len in range(5):
            with self.assertRaises(FeeaCodecError):
                decode_frame(bytes([0xFE, 0xEA, 0x10, 0x05, 0x25][:short_len]))
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x10, 0x08, 0x25, 0x01, 0x02]))

        # Trailing extra bytes
        with self.assertRaises(FeeaCodecError):
            decode_frame(bytes([0xFE, 0xEA, 0x10, 0x05, 0x25, 0x99]))


if __name__ == "__main__":
    unittest.main()
