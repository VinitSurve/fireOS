package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class GattParsersTest {
    @Test
    fun parsesBatteryPercentWithinBounds() {
        assertEquals(72, GattParsers.parseBatteryLevel(byteArrayOf(72)))
        assertEquals(100, GattParsers.parseBatteryLevel(byteArrayOf(120)))
        assertNull(GattParsers.parseBatteryLevel(byteArrayOf()))
    }

    @Test
    fun parsesUtf8TrimmingNullPadding() {
        val raw = "Fire-Boltt\u0000\u0000".toByteArray(StandardCharsets.UTF_8)
        assertEquals("Fire-Boltt", GattParsers.parseUtf8String(raw))
    }

    @Test
    fun parsesBodySensorLocation() {
        assertEquals("Wrist", GattParsers.parseBodySensorLocation(byteArrayOf(2)))
        assertEquals("Unknown", GattParsers.parseBodySensorLocation(byteArrayOf()))
    }

    @Test
    fun formatsCharacteristicPropertyBitmasks() {
        val mask = BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_NOTIFY
        assertEquals("READ, NOTIFY", GattParsers.formatProperties(mask))
        assertEquals("NONE", GattParsers.formatProperties(0))
    }

    @Test
    fun decodesLittleEndianIntegersWithBoundsChecks() {
        val bytes = byteArrayOf(0x34, 0x12, 0x78, 0x56)
        assertEquals(0x1234, GattParsers.decodeUInt16LE(bytes, 0))
        assertEquals(0x56781234L, GattParsers.decodeUInt32LE(bytes, 0))
        assertNull(GattParsers.decodeUInt16LE(bytes, 3))
        assertNull(GattParsers.decodeUInt32LE(bytes, 1))
        assertNull(GattParsers.decodeUInt16LE(byteArrayOf(), 0))
    }

    @Test
    fun redactsMatchingMacAddressBytesForwardAndReversed() {
        val mac = "AA:BB:CC:DD:EE:FF"
        val forward = byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte())
        val reversed = forward.reversedArray()
        val benign = byteArrayOf(0x01, 0x02, 0x03, 0x04)

        assertTrue(GattParsers.containsMacAddressBytes(forward, mac))
        assertTrue(GattParsers.containsMacAddressBytes(reversed, mac))
        assertFalse(GattParsers.containsMacAddressBytes(benign, mac))

        val redacted = GattParsers.summarizeProprietaryPayload(reversed, mac)
        assertTrue(redacted.redacted)
        assertEquals("[REDACTED_MATCHING_MAC]", redacted.hex)

        val safe = GattParsers.summarizeProprietaryPayload(byteArrayOf(0x4F, 0x4B, 0x00), mac)
        assertFalse(safe.redacted)
        assertEquals("4F 4B 00", safe.hex)
        assertEquals("OK", safe.ascii)
    }

    @Test
    fun parsesVerifiedRealtekX0014PayloadsWithBoundsChecks() {
        assertEquals(0x0014, GattParsers.parseRealtekProtocolType(byteArrayOf(0x14, 0x00)))
        assertNull(GattParsers.parseRealtekProtocolType(byteArrayOf(0x14)))

        val fff1 = byteArrayOf(
            0x0B, 0x01, 0x1D, 0x00, 0x59, 0x01, 0x00, 0xF7.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x00,
        )
        val info = GattParsers.parseRealtekDeviceInfoX0014(fff1)!!
        assertEquals("BB2", info.icFamily)
        assertEquals(1, info.specVersion)
        assertEquals(0x1D, info.featureFlags)
        assertEquals(0x0159, info.otaTempBufferSize)
        assertEquals(247, info.mtu)
        assertNull(GattParsers.parseRealtekDeviceInfoX0014(byteArrayOf(0x0B, 0x01, 0x1D)))

        val ffe0 = byteArrayOf(
            0x00, 0x02,
            0x90.toByte(), 0x27, 0x01, 0x00, 0x00, 0x00,
            0x93.toByte(), 0x27, 0x40, 0x10, 0x80.toByte(), 0x66,
        )
        val versions = GattParsers.parseRealtekImageVersions(ffe0)!!
        assertEquals(0, versions.bankIndicator)
        assertEquals(2, versions.entries.size)
        assertEquals("OTA Header", versions.entries[0].imageName)
        assertEquals("App", versions.entries[1].imageName)
        assertEquals(0x66801040L, versions.entries[1].versionRaw)
        // Truncated record rejected cleanly
        assertNull(GattParsers.parseRealtekImageVersions(byteArrayOf(0x00, 0x02, 0x90.toByte(), 0x27)))

        val fff4 = byteArrayOf(
            0x02,
            0x91.toByte(), 0x27, 0x00, 0x20, 0x00, 0x00,
            0x93.toByte(), 0x27, 0x00, 0x00, 0x10, 0x00,
        )
        val sizes = GattParsers.parseRealtekImageSectionSizes(fff4)!!
        assertEquals(2, sizes.entries.size)
        assertEquals("Secure Boot Loader", sizes.entries[0].imageName)
        assertEquals(8192L, sizes.entries[0].sizeBytes)
        assertEquals("App", sizes.entries[1].imageName)
        assertEquals(1_048_576L, sizes.entries[1].sizeBytes)
        assertNull(GattParsers.parseRealtekImageSectionSizes(byteArrayOf(0x02, 0x91.toByte())))
    }

    @Test
    fun parsesStandardGapGattDisAndCccdPayloads() {
        assertEquals("Smartwatch (0x00C2)", GattParsers.parseAppearance(byteArrayOf(0xC2.toByte(), 0x00)))
        assertNull(GattParsers.parseAppearance(byteArrayOf(0x00)))

        val ppcp = byteArrayOf(0x18, 0x00, 0x28, 0x00, 0x00, 0x00, 0xF4.toByte(), 0x01)
        assertEquals(
            "min=30.00ms, max=50.00ms, latency=0, timeout=5000ms",
            GattParsers.parsePreferredConnectionParams(ppcp),
        )
        assertEquals(
            "Unpopulated (all zeros)",
            GattParsers.parsePreferredConnectionParams(ByteArray(8)),
        )
        assertNull(GattParsers.parsePreferredConnectionParams(byteArrayOf(0x18, 0x00)))

        assertEquals("Supported (1)", GattParsers.parseCentralAddressResolution(byteArrayOf(1)))
        assertEquals("EATT (01)", GattParsers.parseServerSupportedFeatures(byteArrayOf(0x01)))

        val pnp = byteArrayOf(0x01, 0x5D, 0x00, 0x62, 0x87.toByte(), 0x01, 0x00)
        assertEquals("BT_SIG VID=0x005D PID=0x8762 ver=0x0001", GattParsers.parsePnpId(pnp))
        assertNull(GattParsers.parsePnpId(byteArrayOf(0x01, 0x5D)))

        assertEquals("Disabled (0x0000)", GattParsers.parseCccdState(byteArrayOf(0x00, 0x00)))
        assertEquals("Notify Enabled (0x0001)", GattParsers.parseCccdState(byteArrayOf(0x01, 0x00)))
        assertNull(GattParsers.parseCccdState(byteArrayOf()))
    }

    @Test
    fun parsesHeartRateMeasurement8Bit16BitAndBounds() {
        // 8-bit BPM = 74, sensor contact supported & detected (flags = 0x06)
        val hr8 = GattParsers.parseHeartRateMeasurement(byteArrayOf(0x06, 74))!!
        assertEquals(74, hr8.bpm)
        assertFalse(hr8.is16Bit)
        assertEquals("detected", hr8.sensorContact)
        assertNull(hr8.energyExpendedKj)
        assertTrue(hr8.rrIntervalsRaw.isEmpty())

        // 16-bit BPM = 260 (0x04, 0x01), energy = 50 kJ (0x32, 0x00), 1 RR = 800 (0x20, 0x03) -> flags = 0x19
        val hr16 = GattParsers.parseHeartRateMeasurement(
            byteArrayOf(0x19, 0x04, 0x01, 0x32, 0x00, 0x20, 0x03),
        )!!
        assertEquals(260, hr16.bpm)
        assertTrue(hr16.is16Bit)
        assertEquals("not_supported", hr16.sensorContact)
        assertEquals(50, hr16.energyExpendedKj)
        assertEquals(listOf(800), hr16.rrIntervalsRaw)

        // Bounds checks on truncated buffers
        assertNull(GattParsers.parseHeartRateMeasurement(byteArrayOf(0x00)))
        assertNull(GattParsers.parseHeartRateMeasurement(byteArrayOf(0x01, 0x48)))
        assertNull(GattParsers.parseHeartRateMeasurement(byteArrayOf(0x08, 0x48, 0x01)))
        assertNull(GattParsers.parseHeartRateMeasurement(byteArrayOf(0x10, 0x48, 0x01)))
    }
}
