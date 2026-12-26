package com.fireos.ble

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidAllowlistTest {
    @Test
    fun allowsSafeServiceAndCharacteristicPairs() {
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.BATTERY_SERVICE, UuidAllowlist.BATTERY_LEVEL))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.MANUFACTURER_NAME))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.MODEL_NUMBER))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.BODY_SENSOR_LOCATION))
    }

    @Test
    fun blocksSerialSystemIdControlPointsAndProprietaryServices() {
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.SERIAL_NUMBER_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.SYSTEM_ID_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.HEART_RATE_CONTROL_POINT_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.REALTEK_OTA_SERVICE_BLOCKED, UuidAllowlist.BATTERY_LEVEL))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.REALTEK_VENDOR_SERVICE_BLOCKED, UuidAllowlist.BATTERY_LEVEL))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.MOYOUNG_SERVICE_BLOCKED, UuidAllowlist.BATTERY_LEVEL))
        assertFalse(UuidAllowlist.isReadAllowed(null, UuidAllowlist.BATTERY_LEVEL))
    }
}
