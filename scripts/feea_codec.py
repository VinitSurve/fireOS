#!/usr/bin/env python3
"""Offline encoder/decoder for the Da Fit / MoYoung 0xFE 0xEA BLE frame protocol."""

from __future__ import annotations

from dataclasses import dataclass

FRAME_MAGIC_0 = 0xFE
FRAME_MAGIC_1 = 0xEA
HEADER_SIZE = 5
SHORT_FRAME_THRESHOLD = 20
SHORT_LEN_FLAG = 0x10
EXTENDED_LEN_FLAG = 0x20
MAX_FRAME_LENGTH = 0x0FFF  # 4095 bytes: low 4 bits in byte[2] + 8 bits in byte[3]
MAX_PAYLOAD_LENGTH = MAX_FRAME_LENGTH - HEADER_SIZE  # 4090 bytes


class FeeaCodecError(ValueError):
    """Raised when encoding or decoding a 0xFE 0xEA frame fails validation."""


@dataclass(frozen=True)
class FeeaFrame:
    """Decoded 0xFE 0xEA command frame."""

    command_id: int
    payload: bytes
    total_length: int
    is_extended: bool


def encode_frame(command_id: int, payload: bytes | bytearray = b"") -> bytes:
    """Encode a command ID and payload into a 0xFE 0xEA protocol frame."""
    if not isinstance(command_id, int) or isinstance(command_id, bool):
        raise FeeaCodecError("command_id must be an integer in 0..255")
    if not (0 <= command_id <= 0xFF):
        raise FeeaCodecError(f"command_id out of byte range (0..255): {command_id}")
    if not isinstance(payload, (bytes, bytearray)):
        raise FeeaCodecError("payload must be bytes or bytearray")

    payload_bytes = bytes(payload)
    if len(payload_bytes) > MAX_PAYLOAD_LENGTH:
        raise FeeaCodecError(
            f"payload length {len(payload_bytes)} exceeds max supported {MAX_PAYLOAD_LENGTH} bytes"
        )

    total_len = HEADER_SIZE + len(payload_bytes)
    if total_len < SHORT_FRAME_THRESHOLD:
        len_hi = SHORT_LEN_FLAG
        len_lo = total_len & 0xFF
    else:
        len_hi = EXTENDED_LEN_FLAG | ((total_len >> 8) & 0xFF)
        len_lo = total_len & 0xFF

    return bytes([FRAME_MAGIC_0, FRAME_MAGIC_1, len_hi, len_lo, command_id]) + payload_bytes


def decode_frame(raw: bytes | bytearray) -> FeeaFrame:
    """Decode and strictly validate a raw 0xFE 0xEA protocol frame."""
    if not isinstance(raw, (bytes, bytearray)):
        raise FeeaCodecError("raw frame must be bytes or bytearray")

    frame = bytes(raw)
    if len(frame) < HEADER_SIZE:
        raise FeeaCodecError(
            f"truncated frame: expected at least {HEADER_SIZE} header bytes, got {len(frame)}"
        )

    if frame[0] != FRAME_MAGIC_0 or frame[1] != FRAME_MAGIC_1:
        raise FeeaCodecError(
            f"invalid frame magic: expected FE EA, got {frame[0]:02X} {frame[1]:02X}"
        )

    flag_byte = frame[2]
    low_len = frame[3]
    mode_nibble = flag_byte & 0xF0

    if flag_byte == SHORT_LEN_FLAG:
        total_len = low_len
        if total_len < HEADER_SIZE or total_len >= SHORT_FRAME_THRESHOLD:
            raise FeeaCodecError(
                f"invalid short-frame declared length {total_len} for 0x10 header"
            )
        is_extended = False
    elif mode_nibble == EXTENDED_LEN_FLAG:
        total_len = ((flag_byte & 0x0F) << 8) | low_len
        if total_len < SHORT_FRAME_THRESHOLD or total_len > MAX_FRAME_LENGTH:
            raise FeeaCodecError(
                f"invalid extended-frame declared length {total_len} for 0x2x header"
            )
        is_extended = True
    else:
        raise FeeaCodecError(
            f"invalid length flag byte 0x{flag_byte:02X}: expected 0x10 or 0x20..0x2F"
        )

    if len(frame) < total_len:
        raise FeeaCodecError(
            f"truncated frame payload: declared {total_len} bytes, got {len(frame)}"
        )
    if len(frame) > total_len:
        raise FeeaCodecError(
            f"frame length mismatch: declared {total_len} bytes, got {len(frame)} (trailing bytes)"
        )

    command_id = frame[4]
    payload = frame[HEADER_SIZE:]
    return FeeaFrame(
        command_id=command_id,
        payload=payload,
        total_length=total_len,
        is_extended=is_extended,
    )
