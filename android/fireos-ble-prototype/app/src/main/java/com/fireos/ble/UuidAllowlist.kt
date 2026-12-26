package com.fireos.ble

import java.util.UUID

/**
 * Strict read-only allowlist synchronized with shared/uuid-registry.json.
 * Allows only standard non-PII reads and explicitly vetted proprietary READs.
 * Blocks serial numbers (0x2A25), System ID (0x2A23), MAC-risk characteristics
 * (0xFFD2, 0xFEC9, and 0xFEE4 confirmed MAC-matching in Run 4), control points (0x2A39),
 * and all write/OTA/DFU characteristics.
 */
object UuidAllowlist {
    val GENERIC_ATTRIBUTE_SERVICE: UUID = UUID.fromString("00001801-0000-1000-8000-00805f9b34fb")
    val GENERIC_ACCESS_SERVICE: UUID = UUID.fromString("00001800-0000-1000-8000-00805f9b34fb")
    val BATTERY_SERVICE: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val DEVICE_INFO_SERVICE: UUID = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")

    val D0FF_SERVICE: UUID = UUID.fromString("0000d0ff-3c17-d293-8e48-14fe2e4da212")
    val REALTEK_01FF_SERVICE: UUID = UUID.fromString("000001ff-3c17-d293-8e48-14fe2e4da212")
    val FEE7_SERVICE: UUID = UUID.fromString("0000fee7-0000-1000-8000-00805f9b34fb")
    val FEEA_SERVICE: UUID = UUID.fromString("0000feea-0000-1000-8000-00805f9b34fb")
    val REALTEK_02FD_SERVICE_BLOCKED: UUID = UUID.fromString("000002fd-3c17-d293-8e48-14fe2e4da212")

    // Standard SIG allowlisted READ characteristics
    val SERVER_SUPPORTED_FEATURES: UUID = UUID.fromString("00002b3a-0000-1000-8000-00805f9b34fb")
    val DEVICE_NAME: UUID = UUID.fromString("00002a00-0000-1000-8000-00805f9b34fb")
    val APPEARANCE: UUID = UUID.fromString("00002a01-0000-1000-8000-00805f9b34fb")
    val PPCP: UUID = UUID.fromString("00002a04-0000-1000-8000-00805f9b34fb")
    val CENTRAL_ADDRESS_RESOLUTION: UUID = UUID.fromString("00002aa6-0000-1000-8000-00805f9b34fb")
    val BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    val MANUFACTURER_NAME: UUID = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")
    val MODEL_NUMBER: UUID = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
    val HARDWARE_REVISION: UUID = UUID.fromString("00002a27-0000-1000-8000-00805f9b34fb")
    val FIRMWARE_REVISION: UUID = UUID.fromString("00002a26-0000-1000-8000-00805f9b34fb")
    val SOFTWARE_REVISION: UUID = UUID.fromString("00002a28-0000-1000-8000-00805f9b34fb")
    val REGULATORY_CERT_LIST: UUID = UUID.fromString("00002a2a-0000-1000-8000-00805f9b34fb")
    val PNP_ID: UUID = UUID.fromString("00002a50-0000-1000-8000-00805f9b34fb")
    val BODY_SENSOR_LOCATION: UUID = UUID.fromString("00002a38-0000-1000-8000-00805f9b34fb")

    // Standard SIG notify characteristics & CCCD descriptor (for read-only inspection)
    val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    val CCCD_DESCRIPTOR: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // Phase 0.5 vetted proprietary READ characteristics
    val FFD3_PATCH_VERSION: UUID = UUID.fromString("0000ffd3-0000-1000-8000-00805f9b34fb")
    val FFD4_APP_VERSION: UUID = UUID.fromString("0000ffd4-0000-1000-8000-00805f9b34fb")
    val FFF1_DEVICE_INFO: UUID = UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
    val FFE0_DFU_INFO: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
    val FFE1_DFU_INFO: UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")
    val FFF3_DFU_INFO: UUID = UUID.fromString("0000fff3-0000-1000-8000-00805f9b34fb")
    val FFF4_DFU_INFO: UUID = UUID.fromString("0000fff4-0000-1000-8000-00805f9b34fb")
    val FFF5_DFU_INFO: UUID = UUID.fromString("0000fff5-0000-1000-8000-00805f9b34fb")
    val FF04_VENDOR_READ: UUID = UUID.fromString("0000ff04-0000-1000-8000-00805f9b34fb")
    val FEA1_VENDOR_READ: UUID = UUID.fromString("0000fea1-0000-1000-8000-00805f9b34fb")
    val FEE1_VENDOR_READ: UUID = UUID.fromString("0000fee1-0000-1000-8000-00805f9b34fb")
    val FEE4_MAC_EXCLUDED: UUID = UUID.fromString("0000fee4-0000-1000-8000-00805f9b34fb")

    // Explicitly blocked characteristics (PII, MAC risk, write/OTA control)
    val SYSTEM_ID_EXCLUDED: UUID = UUID.fromString("00002a23-0000-1000-8000-00805f9b34fb")
    val SERIAL_NUMBER_EXCLUDED: UUID = UUID.fromString("00002a25-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_CONTROL_POINT_BLOCKED: UUID = UUID.fromString("00002a39-0000-1000-8000-00805f9b34fb")
    val FFD1_OTA_CONTROL_BLOCKED: UUID = UUID.fromString("0000ffd1-0000-1000-8000-00805f9b34fb")
    val FFD2_MAC_EXCLUDED: UUID = UUID.fromString("0000ffd2-0000-1000-8000-00805f9b34fb")
    val FEC9_MAC_EXCLUDED: UUID = UUID.fromString("0000fec9-0000-1000-8000-00805f9b34fb")
    val FEE2_WRITE_BLOCKED: UUID = UUID.fromString("0000fee2-0000-1000-8000-00805f9b34fb")
    val FD03_WRITE_BLOCKED: UUID = UUID.fromString("0000fd03-0000-1000-8000-00805f9b34fb")

    private val STANDARD_SERVICE_CHAR_PAIRS: Map<UUID, Set<UUID>> = mapOf(
        GENERIC_ATTRIBUTE_SERVICE to setOf(SERVER_SUPPORTED_FEATURES),
        GENERIC_ACCESS_SERVICE to setOf(
            DEVICE_NAME,
            APPEARANCE,
            PPCP,
            CENTRAL_ADDRESS_RESOLUTION,
        ),
        BATTERY_SERVICE to setOf(BATTERY_LEVEL),
        DEVICE_INFO_SERVICE to setOf(
            MANUFACTURER_NAME,
            MODEL_NUMBER,
            HARDWARE_REVISION,
            FIRMWARE_REVISION,
            SOFTWARE_REVISION,
            REGULATORY_CERT_LIST,
            PNP_ID,
        ),
        HEART_RATE_SERVICE to setOf(BODY_SENSOR_LOCATION),
    )

    private val ALLOWED_CCCD_READ_PAIRS: Map<UUID, Set<UUID>> = mapOf(
        BATTERY_SERVICE to setOf(BATTERY_LEVEL),
        HEART_RATE_SERVICE to setOf(HEART_RATE_MEASUREMENT),
    )

    private val ALLOWED_LOCAL_NOTIFY_PAIRS: Map<UUID, Set<UUID>> = mapOf(
        BATTERY_SERVICE to setOf(BATTERY_LEVEL),
        HEART_RATE_SERVICE to setOf(HEART_RATE_MEASUREMENT),
    )

    private val VETTED_PROPRIETARY_READ_PAIRS: Map<UUID, Set<UUID>> = mapOf(
        D0FF_SERVICE to setOf(
            FFD3_PATCH_VERSION,
            FFD4_APP_VERSION,
            FFF1_DEVICE_INFO,
            FFE0_DFU_INFO,
            FFE1_DFU_INFO,
            FFF3_DFU_INFO,
            FFF4_DFU_INFO,
            FFF5_DFU_INFO,
        ),
        REALTEK_01FF_SERVICE to setOf(FF04_VENDOR_READ),
        FEE7_SERVICE to setOf(FEA1_VENDOR_READ),
        // FEE4 excluded after Run 4 confirmed 6-byte MAC-matching payload (pre-log redacted).
        FEEA_SERVICE to setOf(FEE1_VENDOR_READ),
    )

    val VETTED_PROPRIETARY_CHARACTERISTICS: Set<UUID> =
        VETTED_PROPRIETARY_READ_PAIRS.values.flatten().toSet()

    val READ_ONLY_CHARACTERISTICS: List<UUID> =
        STANDARD_SERVICE_CHAR_PAIRS.values.flatten() + VETTED_PROPRIETARY_CHARACTERISTICS

    fun isStandardReadAllowed(serviceUuid: UUID?, characteristicUuid: UUID): Boolean {
        if (serviceUuid == null) return false
        return STANDARD_SERVICE_CHAR_PAIRS[serviceUuid]?.contains(characteristicUuid) == true
    }

    fun isProprietaryReadAllowed(serviceUuid: UUID?, characteristicUuid: UUID): Boolean {
        if (serviceUuid == null) return false
        return VETTED_PROPRIETARY_READ_PAIRS[serviceUuid]?.contains(characteristicUuid) == true
    }

    fun isReadAllowed(characteristicUuid: UUID): Boolean =
        characteristicUuid in READ_ONLY_CHARACTERISTICS

    fun isReadAllowed(serviceUuid: UUID?, characteristicUuid: UUID): Boolean =
        isStandardReadAllowed(serviceUuid, characteristicUuid) ||
            isProprietaryReadAllowed(serviceUuid, characteristicUuid)

    /** Read-only CCCD inspection is allowed solely on Battery (0x2A19) and Heart Rate (0x2A37). */
    fun isDescriptorReadAllowed(
        serviceUuid: UUID?,
        characteristicUuid: UUID?,
        descriptorUuid: UUID?,
    ): Boolean {
        if (serviceUuid == null || characteristicUuid == null || descriptorUuid != CCCD_DESCRIPTOR) {
            return false
        }
        return ALLOWED_CCCD_READ_PAIRS[serviceUuid]?.contains(characteristicUuid) == true
    }

    /** Local Android notification registration (no CCCD writes) is allowed only for 0x2A19 & 0x2A37. */
    fun isLocalNotifyAllowed(serviceUuid: UUID?, characteristicUuid: UUID?): Boolean {
        if (serviceUuid == null || characteristicUuid == null) return false
        return ALLOWED_LOCAL_NOTIFY_PAIRS[serviceUuid]?.contains(characteristicUuid) == true
    }
}
