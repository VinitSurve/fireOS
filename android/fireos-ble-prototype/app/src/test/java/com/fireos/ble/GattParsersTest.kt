package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
