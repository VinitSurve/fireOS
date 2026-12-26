package com.fireos.ble

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidAllowlistTest {
    @Test
    fun allowsStandardAndVettedProprietaryReadPairs() {
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.BATTERY_SERVICE, UuidAllowlist.BATTERY_LEVEL))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.MANUFACTURER_NAME))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.BODY_SENSOR_LOCATION))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.GENERIC_ACCESS_SERVICE, UuidAllowlist.DEVICE_NAME))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.GENERIC_ACCESS_SERVICE, UuidAllowlist.APPEARANCE))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.GENERIC_ACCESS_SERVICE, UuidAllowlist.PPCP))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.GENERIC_ACCESS_SERVICE, UuidAllowlist.CENTRAL_ADDRESS_RESOLUTION))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.GENERIC_ATTRIBUTE_SERVICE, UuidAllowlist.SERVER_SUPPORTED_FEATURES))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.REGULATORY_CERT_LIST))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.PNP_ID))

        assertTrue(UuidAllowlist.isDescriptorReadAllowed(UuidAllowlist.BATTERY_SERVICE, UuidAllowlist.BATTERY_LEVEL, UuidAllowlist.CCCD_DESCRIPTOR))
        assertTrue(UuidAllowlist.isDescriptorReadAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.HEART_RATE_MEASUREMENT, UuidAllowlist.CCCD_DESCRIPTOR))
        assertTrue(UuidAllowlist.isLocalNotifyAllowed(UuidAllowlist.BATTERY_SERVICE, UuidAllowlist.BATTERY_LEVEL))
        assertTrue(UuidAllowlist.isLocalNotifyAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.HEART_RATE_MEASUREMENT))

        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFD3_PATCH_VERSION))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFD4_APP_VERSION))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFF1_DEVICE_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFE0_DFU_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFE1_DFU_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFF3_DFU_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFF4_DFU_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFF5_DFU_INFO))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.REALTEK_01FF_SERVICE, UuidAllowlist.FF04_VENDOR_READ))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.FEE7_SERVICE, UuidAllowlist.FEA1_VENDOR_READ))
        assertTrue(UuidAllowlist.isReadAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FEE1_VENDOR_READ))
    }

    @Test
    fun blocksIdentifiersMacCharsWritesAndWrongServicePairs() {
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.SERIAL_NUMBER_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.SYSTEM_ID_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.HEART_RATE_CONTROL_POINT_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFD1_OTA_CONTROL_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.D0FF_SERVICE, UuidAllowlist.FFD2_MAC_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.FEE7_SERVICE, UuidAllowlist.FEC9_MAC_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FEE4_MAC_EXCLUDED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FEE2_WRITE_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.REALTEK_02FD_SERVICE_BLOCKED, UuidAllowlist.FD03_WRITE_BLOCKED))
        assertFalse(UuidAllowlist.isReadAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FFD3_PATCH_VERSION))
        assertFalse(UuidAllowlist.isReadAllowed(null, UuidAllowlist.BATTERY_LEVEL))
        assertFalse(UuidAllowlist.isDescriptorReadAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FEE1_VENDOR_READ, UuidAllowlist.CCCD_DESCRIPTOR))
        assertFalse(UuidAllowlist.isDescriptorReadAllowed(UuidAllowlist.GENERIC_ATTRIBUTE_SERVICE, UuidAllowlist.SERVER_SUPPORTED_FEATURES, UuidAllowlist.CCCD_DESCRIPTOR))
        assertFalse(UuidAllowlist.isLocalNotifyAllowed(UuidAllowlist.FEEA_SERVICE, UuidAllowlist.FEE1_VENDOR_READ))
        assertFalse(UuidAllowlist.isLocalNotifyAllowed(UuidAllowlist.REALTEK_02FD_SERVICE_BLOCKED, UuidAllowlist.FD03_WRITE_BLOCKED))
    }
}
