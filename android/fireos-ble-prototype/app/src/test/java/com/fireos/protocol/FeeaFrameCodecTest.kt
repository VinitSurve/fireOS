package com.fireos.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FeeaFrameCodecTest {

    @Test
    fun emptyPayloadUsesShortHeader() {
        val encoded = FeeaFrameCodec.encode(0x25, ByteArray(0))
        assertArrayEquals(
            byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x05, 0x25),
            encoded
        )

        val decoded = FeeaFrameCodec.decode(encoded)
        assertEquals(0x25, decoded.commandId)
        assertArrayEquals(ByteArray(0), decoded.payload)
        assertEquals(5, decoded.totalLength)
        assertFalse(decoded.isExtended)
    }

    @Test
    fun shortPayloadAnd19ByteBoundary() {
        val payload = ByteArray(14) { (it and 0xFF).toByte() }
        val encoded = FeeaFrameCodec.encode(0x17, payload)
        assertEquals(19, encoded.size)
        assertEquals(0x10, encoded[2].toInt() and 0xFF)
        assertEquals(19, encoded[3].toInt() and 0xFF)

        val decoded = FeeaFrameCodec.decode(encoded)
        assertEquals(0x17, decoded.commandId)
        assertArrayEquals(payload, decoded.payload)
        assertEquals(19, decoded.totalLength)
        assertFalse(decoded.isExtended)
    }

    @Test
    fun twentyByteBoundarySwitchesToExtendedHeader() {
        val payload = ByteArray(15) { 0x41 }
        val encoded = FeeaFrameCodec.encode(0x41, payload)
        assertEquals(20, encoded.size)
        assertEquals(0x20, encoded[2].toInt() and 0xFF)
        assertEquals(20, encoded[3].toInt() and 0xFF)

        val decoded = FeeaFrameCodec.decode(encoded)
        assertEquals(0x41, decoded.commandId)
        assertArrayEquals(payload, decoded.payload)
        assertEquals(20, decoded.totalLength)
        assertTrue(decoded.isExtended)
    }

    @Test
    fun largeAndMaximumSupportedFrameSizes() {
        val payload256 = ByteArray(256) { ((it * 7) and 0xFF).toByte() }
        val encoded256 = FeeaFrameCodec.encode(0x61, payload256)
        assertEquals(261, encoded256.size)
        assertEquals(0x21, encoded256[2].toInt() and 0xFF) // 261 = 0x105 -> 0x20 | 0x01
        assertEquals(0x05, encoded256[3].toInt() and 0xFF)

        val decoded256 = FeeaFrameCodec.decode(encoded256)
        assertEquals(0x61, decoded256.commandId)
        assertArrayEquals(payload256, decoded256.payload)
        assertTrue(decoded256.isExtended)

        val maxPayload = ByteArray(FeeaFrameCodec.MAX_PAYLOAD_LENGTH) { (it and 0xFF).toByte() }
        val encodedMax = FeeaFrameCodec.encode(0xFF, maxPayload)
        assertEquals(FeeaFrameCodec.MAX_FRAME_LENGTH, encodedMax.size)
        assertEquals(0x2F, encodedMax[2].toInt() and 0xFF)
        assertEquals(0xFF, encodedMax[3].toInt() and 0xFF)

        val decodedMax = FeeaFrameCodec.decode(encodedMax)
        assertEquals(0xFF, decodedMax.commandId)
        assertArrayEquals(maxPayload, decodedMax.payload)
        assertEquals(FeeaFrameCodec.MAX_FRAME_LENGTH, decodedMax.totalLength)
        assertTrue(decodedMax.isExtended)
    }

    @Test
    fun roundTripAcrossBoundaryLengths() {
        val sizes = listOf(0, 1, 2, 13, 14, 15, 16, 200, 251, 512, 2048, FeeaFrameCodec.MAX_PAYLOAD_LENGTH)
        for (size in sizes) {
            val cmd = (size * 13 + 5) and 0xFF
            val payload = ByteArray(size) { ((it xor cmd) and 0xFF).toByte() }
            val decoded = FeeaFrameCodec.decode(FeeaFrameCodec.encode(cmd, payload))
            assertEquals(cmd, decoded.commandId)
            assertArrayEquals(payload, decoded.payload)
            assertEquals(5 + size, decoded.totalLength)
            assertEquals(5 + size >= 20, decoded.isExtended)
        }
    }

    @Test
    fun invalidEncodeInputsRejected() {
        assertThrowsCodecException { FeeaFrameCodec.encode(-1, ByteArray(0)) }
        assertThrowsCodecException { FeeaFrameCodec.encode(256, ByteArray(0)) }
        assertThrowsCodecException {
            FeeaFrameCodec.encode(0x10, ByteArray(FeeaFrameCodec.MAX_PAYLOAD_LENGTH + 1))
        }
    }

    @Test
    fun invalidHeadersTruncatedAndMismatchedLengthsRejected() {
        // Truncated header
        assertThrowsCodecException { FeeaFrameCodec.decode(byteArrayOf()) }
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x05))
        }
        // Invalid magic
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEB.toByte(), 0x10, 0x05, 0x25))
        }
        // Invalid length flag byte
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x30, 0x05, 0x25))
        }
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x11, 0x05, 0x25))
        }
        // Short flag with declared length < 5 or >= 20
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x04, 0x25))
        }
        assertThrowsCodecException {
            FeeaFrameCodec.decode(
                byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x14, 0x25) + ByteArray(15)
            )
        }
        // Extended flag with declared length < 20
        assertThrowsCodecException {
            FeeaFrameCodec.decode(
                byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x20, 0x13, 0x25) + ByteArray(14)
            )
        }
        // Truncated payload
        assertThrowsCodecException {
            FeeaFrameCodec.decode(byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x07, 0x25, 0x01))
        }
        // Trailing bytes
        assertThrowsCodecException {
            FeeaFrameCodec.decode(
                byteArrayOf(0xFE.toByte(), 0xEA.toByte(), 0x10, 0x05, 0x25, 0x99.toByte())
            )
        }
    }

    @Test
    fun messageTypePackageMappingUsesPackageNamesOnly() {
        assertEquals(CrrepaMessageType.WHATSAPP, CrrepaMessageType.forPackageName("com.whatsapp"))
        assertEquals(
            CrrepaMessageType.WHATSAPP_BUSINESS,
            CrrepaMessageType.forPackageName("com.whatsapp.w4b")
        )
        assertEquals(
            CrrepaMessageType.TELEGRAM,
            CrrepaMessageType.forPackageName("org.telegram.messenger")
        )
        assertEquals(CrrepaMessageType.SMS, CrrepaMessageType.forPackageName("com.android.mms"))
        assertEquals(CrrepaMessageType.OTHER, CrrepaMessageType.forPackageName("com.example.unknown"))
    }

    private fun assertThrowsCodecException(block: () -> Unit) {
        try {
            block()
            fail("Expected FeeaCodecException")
        } catch (_: FeeaCodecException) {
            // Expected
        }
    }
}
