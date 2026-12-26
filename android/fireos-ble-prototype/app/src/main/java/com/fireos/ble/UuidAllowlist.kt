package com.fireos.ble

import java.util.UUID

/**
 * Strict read-only allowlist synchronized with shared/uuid-registry.json.
 * Requires matching (serviceUuid, characteristicUuid) pairs and blocks serial numbers (0x2A25),
 * System ID (0x2A23), control points (0x2A39), and all proprietary/OTA services.
 */
object UuidAllowlist {
    val BATTERY_SERVICE: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val DEVICE_INFO_SERVICE: UUID = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")

    val BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    val MANUFACTURER_NAME: UUID = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")
    val MODEL_NUMBER: UUID = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
    val HARDWARE_REVISION: UUID = UUID.fromString("00002a27-0000-1000-8000-00805f9b34fb")
    val FIRMWARE_REVISION: UUID = UUID.fromString("00002a26-0000-1000-8000-00805f9b34fb")
    val SOFTWARE_REVISION: UUID = UUID.fromString("00002a28-0000-1000-8000-00805f9b34fb")
    val BODY_SENSOR_LOCATION: UUID = UUID.fromString("00002a38-0000-1000-8000-00805f9b34fb")

    val SYSTEM_ID_EXCLUDED: UUID = UUID.fromString("00002a23-0000-1000-8000-00805f9b34fb")
    val SERIAL_NUMBER_EXCLUDED: UUID = UUID.fromString("00002a25-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_CONTROL_POINT_BLOCKED: UUID = UUID.fromString("00002a39-0000-1000-8000-00805f9b34fb")
    val REALTEK_OTA_SERVICE_BLOCKED: UUID = UUID.fromString("0000d0ff-3c17-d293-8e48-14fe2e4da212")
    val REALTEK_VENDOR_SERVICE_BLOCKED: UUID = UUID.fromString("000001ff-3c17-d293-8e48-14fe2e4da212")
    val MOYOUNG_SERVICE_BLOCKED: UUID = UUID.fromString("0000feea-0000-1000-8000-00805f9b34fb")

    private val ALLOWED_SERVICE_CHAR_PAIRS: Map<UUID, Set<UUID>> = mapOf(
        BATTERY_SERVICE to setOf(BATTERY_LEVEL),
        DEVICE_INFO_SERVICE to setOf(
            MANUFACTURER_NAME,
            MODEL_NUMBER,
            HARDWARE_REVISION,
            FIRMWARE_REVISION,
            SOFTWARE_REVISION,
        ),
        HEART_RATE_SERVICE to setOf(BODY_SENSOR_LOCATION),
    )

    val READ_ONLY_CHARACTERISTICS: List<UUID> =
        ALLOWED_SERVICE_CHAR_PAIRS.values.flatten()

    fun isReadAllowed(characteristicUuid: UUID): Boolean =
        characteristicUuid in READ_ONLY_CHARACTERISTICS

    fun isReadAllowed(serviceUuid: UUID?, characteristicUuid: UUID): Boolean {
        if (serviceUuid == null) return false
        return ALLOWED_SERVICE_CHAR_PAIRS[serviceUuid]?.contains(characteristicUuid) == true
    }
}
