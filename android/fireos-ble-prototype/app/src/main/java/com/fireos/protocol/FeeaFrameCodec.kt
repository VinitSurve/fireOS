package com.fireos.protocol

/**
 * Exception thrown when encoding or decoding a `0xFE 0xEA` protocol frame fails validation.
 */
class FeeaCodecException(message: String) : IllegalArgumentException(message)

/**
 * Decoded `0xFE 0xEA` frame representation.
 */
data class FeeaFrame(
    val commandId: Int,
    val payload: ByteArray,
    val totalLength: Int,
    val isExtended: Boolean,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FeeaFrame) return false
        return commandId == other.commandId &&
            totalLength == other.totalLength &&
            isExtended == other.isExtended &&
            payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = commandId
        result = 31 * result + payload.contentHashCode()
        result = 31 * result + totalLength
        result = 31 * result + isExtended.hashCode()
        return result
    }
}

/**
 * Pure offline encoder and decoder for the Da Fit / MoYoung `0xFE 0xEA` command frame format
 * (`LM4/q.a` and `Lf5/b.c2`).
 *
 * Frame layout:
 * - Byte 0: `0xFE`
 * - Byte 1: `0xEA`
 * - Bytes 2..3: canonical total length encoding:
 *   - `totalLen < 20`: `byte[2] = 0x10`, `byte[3] = totalLen & 0xFF`
 *   - `totalLen >= 20`: `byte[2] = 0x20 | ((totalLen >> 8) & 0x0F)`, `byte[3] = totalLen & 0xFF`
 * - Byte 4: `commandId & 0xFF`
 * - Bytes `5..totalLen-1`: payload bytes
 *
 * This codec performs purely in-memory byte encoding/decoding and performs zero BLE I/O.
 */
object FeeaFrameCodec {
    const val FRAME_MAGIC_0: Int = 0xFE
    const val FRAME_MAGIC_1: Int = 0xEA
    const val HEADER_SIZE: Int = 5
    const val SHORT_FRAME_THRESHOLD: Int = 20
    const val SHORT_LEN_FLAG: Int = 0x10
    const val EXTENDED_LEN_FLAG: Int = 0x20

    /**
     * Maximum unambiguously representable frame length using high-nibble `0x20` (`0x20..0x2F`):
     * 12-bit length = `0x0FFF` (4095 total bytes, 4090 payload bytes).
     */
    const val MAX_FRAME_LENGTH: Int = 0x0FFF
    const val MAX_PAYLOAD_LENGTH: Int = MAX_FRAME_LENGTH - HEADER_SIZE

    /**
     * Encodes [commandId] (0..255) and [payload] into a valid `0xFE 0xEA` frame.
     */
    fun encode(commandId: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        if (commandId !in 0..0xFF) {
            throw FeeaCodecException("commandId out of byte range (0..255): $commandId")
        }
        if (payload.size > MAX_PAYLOAD_LENGTH) {
            throw FeeaCodecException(
                "payload length ${payload.size} exceeds max supported $MAX_PAYLOAD_LENGTH bytes"
            )
        }

        val totalLen = HEADER_SIZE + payload.size
        val lenHi: Int
        val lenLo: Int = totalLen and 0xFF
        if (totalLen < SHORT_FRAME_THRESHOLD) {
            lenHi = SHORT_LEN_FLAG
        } else {
            lenHi = EXTENDED_LEN_FLAG or ((totalLen ushr 8) and 0x0F)
        }

        val out = ByteArray(totalLen)
        out[0] = FRAME_MAGIC_0.toByte()
        out[1] = FRAME_MAGIC_1.toByte()
        out[2] = lenHi.toByte()
        out[3] = lenLo.toByte()
        out[4] = commandId.toByte()
        if (payload.isNotEmpty()) {
            payload.copyInto(out, destinationOffset = HEADER_SIZE)
        }
        return out
    }

    /**
     * Decodes and strictly validates a raw `0xFE 0xEA` frame, returning a defensive payload copy.
     */
    fun decode(raw: ByteArray): FeeaFrame {
        if (raw.size < HEADER_SIZE) {
            throw FeeaCodecException(
                "truncated frame: expected at least $HEADER_SIZE header bytes, got ${raw.size}"
            )
        }

        val b0 = raw[0].toInt() and 0xFF
        val b1 = raw[1].toInt() and 0xFF
        if (b0 != FRAME_MAGIC_0 || b1 != FRAME_MAGIC_1) {
            throw FeeaCodecException(
                "invalid frame magic: expected FE EA, got %02X %02X".format(b0, b1)
            )
        }

        val flagByte = raw[2].toInt() and 0xFF
        val lowLen = raw[3].toInt() and 0xFF
        val modeNibble = flagByte and 0xF0

        val totalLen: Int
        val isExtended: Boolean
        when {
            flagByte == SHORT_LEN_FLAG -> {
                totalLen = lowLen
                if (totalLen < HEADER_SIZE || totalLen >= SHORT_FRAME_THRESHOLD) {
                    throw FeeaCodecException(
                        "invalid short-frame declared length $totalLen for 0x10 header"
                    )
                }
                isExtended = false
            }
            modeNibble == EXTENDED_LEN_FLAG -> {
                totalLen = ((flagByte and 0x0F) shl 8) or lowLen
                if (totalLen < SHORT_FRAME_THRESHOLD || totalLen > MAX_FRAME_LENGTH) {
                    throw FeeaCodecException(
                        "invalid extended-frame declared length $totalLen for 0x2x header"
                    )
                }
                isExtended = true
            }
            else -> {
                throw FeeaCodecException(
                    "invalid length flag byte 0x%02X: expected 0x10 or 0x20..0x2F".format(flagByte)
                )
            }
        }

        if (raw.size < totalLen) {
            throw FeeaCodecException(
                "truncated frame payload: declared $totalLen bytes, got ${raw.size}"
            )
        }
        if (raw.size > totalLen) {
            throw FeeaCodecException(
                "trailing bytes after frame: declared $totalLen bytes, got ${raw.size}"
            )
        }

        val commandId = raw[4].toInt() and 0xFF
        val payload = raw.copyOfRange(HEADER_SIZE, totalLen)
        return FeeaFrame(
            commandId = commandId,
            payload = payload,
            totalLength = totalLen,
            isExtended = isExtended,
        )
    }
}
