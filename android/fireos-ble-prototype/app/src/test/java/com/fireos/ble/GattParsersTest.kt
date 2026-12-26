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
}
