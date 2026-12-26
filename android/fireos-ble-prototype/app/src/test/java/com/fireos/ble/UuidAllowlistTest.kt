package com.fireos.ble

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidAllowlistTest {
    @Test
    fun allowsSafeReadOnlyCharacteristics() {
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.BATTERY_LEVEL))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.MANUFACTURER_NAME))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.MODEL_NUMBER))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.BODY_SENSOR_LOCATION))
    }

    @Test
    fun blocksSerialNumberControlPointsAndOta() {
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.SERIAL_NUMBER_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.HEART_RATE_CONTROL_POINT_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.REALTEK_OTA_SERVICE_BLOCKED))
    }
}
