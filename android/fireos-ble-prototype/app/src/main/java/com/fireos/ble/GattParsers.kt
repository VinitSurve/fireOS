package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import java.nio.charset.StandardCharsets

data class ProprietaryReadSummary(
    val bytes: Int,
    val hex: String,
    val ascii: String?,
    val redacted: Boolean,
)

data class RealtekDeviceInfoX0014(
    val icType: Int,
    val icFamily: String,
    val specVersion: Int,
    val featureFlags: Int,
    val otaTempBufferSize: Int,
    val updateBankIndicator: Int,
    val mtu: Int,
)

data class RealtekImageVersionEntry(
    val imageId: Int,
    val imageName: String,
    val versionRaw: Long,
)

data class RealtekImageVersionsX0014(
    val bankIndicator: Int,
    val entries: List<RealtekImageVersionEntry>,
)

data class RealtekImageSectionSizeEntry(
    val imageId: Int,
    val imageName: String,
    val sizeBytes: Long,
)

data class RealtekImageSectionSizesX0014(
    val entries: List<RealtekImageSectionSizeEntry>,
)

data class HeartRateMeasurement(
    val bpm: Int,
    val is16Bit: Boolean,
    val sensorContact: String,
    val energyExpendedKj: Int?,
    val rrIntervalsRaw: List<Int>,
)

/** Pure bounds-checked parsers and formatters for standard and vetted proprietary GATT payloads. */
object GattParsers {
    private val REALTEK_IMAGE_NAMES: Map<Int, String> = mapOf(
        0x2790 to "OTA Header",
        0x2791 to "Secure Boot Loader",
        0x2792 to "ROM Patch",
        0x2793 to "App",
        0x2794 to "DSP System",
        0x2795 to "DSP App",
        0x2796 to "App Config",
        0x2797 to "DSP Config",
        0x2798 to "Ext Image 0",
        0x2799 to "Ext Image 1",
        0x279A to "Ext Image 2",
        0x279B to "Ext Image 3",
        0x279C to "Sys Patch",
        0x279D to "Stack Patch",
        0x279F to "Framework",
        0x27A1 to "Platform Ext",
        0x27A3 to "Upper Stack",
        0x27A4 to "Voice Prompt Data",
    )

    fun realtekIcName(icType: Int): String = when (icType) {
        0x03 -> "Bee1"
        0x04 -> "BBPro"
        0x05 -> "Bee2"
        0x06 -> "BBLite ANC"
        0x07 -> "BBPro2"
        0x08 -> "BBLite"
        0x09 -> "SBee2"
        0x0A -> "BBPro3"
        0x0B -> "BB2"
        0x0C -> "Bee3"
        else -> "Unknown(0x%02X)".format(icType)
    }

    fun realtekImageName(imageId: Int): String =
        REALTEK_IMAGE_NAMES[imageId] ?: "Image(0x%04X)".format(imageId)

    /** Parse 0xFFF3 (`protocolType`, uint16 LE). */
    fun parseRealtekProtocolType(payload: ByteArray): Int? = decodeUInt16LE(payload, 0)

    /**
     * Parse 0xFFF1 (Realtek X0014 DeviceInfo header, minimum 9 bytes for fields up to MTU).
     * Field mapping verified against Da Fit's `com.realsil.sdk.dfu.p.b` (`icType`, `specVersion`,
     * `featureFlags`, `otaTempBufferSize`, `updateBankIndicator`, `mtu`).
     */
    fun parseRealtekDeviceInfoX0014(payload: ByteArray): RealtekDeviceInfoX0014? {
        if (payload.size < 9) return null
        val icType = payload[0].toInt() and 0xFF
        val specVersion = payload[1].toInt() and 0x0F
        val featureFlags = payload[2].toInt() and 0xFF
        val tempBufSize = decodeUInt16LE(payload, 4) ?: return null
        val bankIndicator = payload[6].toInt() and 0xFF
        val mtu = decodeUInt16LE(payload, 7) ?: return null
        return RealtekDeviceInfoX0014(
            icType = icType,
            icFamily = realtekIcName(icType),
            specVersion = specVersion,
            featureFlags = featureFlags,
            otaTempBufferSize = tempBufSize,
            updateBankIndicator = bankIndicator,
            mtu = mtu,
        )
    }

    /** Parse 0xFFE0 (`[bankIndicator:u8, count:u8, (imageId:u16LE, versionRaw:u32LE)...]`). */
    fun parseRealtekImageVersions(payload: ByteArray): RealtekImageVersionsX0014? {
        if (payload.size < 2) return null
        val bankIndicator = payload[0].toInt() and 0xFF
        val count = payload[1].toInt() and 0xFF
        val expectedLength = 2 + count * 6
        if (payload.size < expectedLength) return null
        val entries = buildList(count) {
            for (idx in 0 until count) {
                val offset = 2 + idx * 6
                val imageId = decodeUInt16LE(payload, offset) ?: return null
                val versionRaw = decodeUInt32LE(payload, offset + 2) ?: return null
                add(
                    RealtekImageVersionEntry(
                        imageId = imageId,
                        imageName = realtekImageName(imageId),
                        versionRaw = versionRaw,
                    ),
                )
            }
        }
        return RealtekImageVersionsX0014(bankIndicator = bankIndicator, entries = entries)
    }

    /** Parse 0xFFF4 (`[count:u8, (imageId:u16LE, sizeBytes:u32LE)...]`). */
    fun parseRealtekImageSectionSizes(payload: ByteArray): RealtekImageSectionSizesX0014? {
        if (payload.isEmpty()) return null
        val count = payload[0].toInt() and 0xFF
        val expectedLength = 1 + count * 6
        if (payload.size < expectedLength) return null
        val entries = buildList(count) {
            for (idx in 0 until count) {
                val offset = 1 + idx * 6
                val imageId = decodeUInt16LE(payload, offset) ?: return null
                val sizeBytes = decodeUInt32LE(payload, offset + 2) ?: return null
                add(
                    RealtekImageSectionSizeEntry(
                        imageId = imageId,
                        imageName = realtekImageName(imageId),
                        sizeBytes = sizeBytes,
                    ),
                )
            }
        }
        return RealtekImageSectionSizesX0014(entries = entries)
    }
    fun parseBatteryLevel(payload: ByteArray): Int? {
        if (payload.isEmpty()) return null
        val level = payload[0].toInt() and 0xFF
        return level.coerceIn(0, 100)
    }

    fun parseUtf8String(payload: ByteArray): String =
        payload.toString(StandardCharsets.UTF_8).trimEnd('\u0000', ' ')

    fun parseBodySensorLocation(payload: ByteArray): String {
        if (payload.isEmpty()) return "Unknown"
        return when (payload[0].toInt() and 0xFF) {
            0 -> "Other"
            1 -> "Chest"
            2 -> "Wrist"
            3 -> "Finger"
            4 -> "Hand"
            5 -> "Ear Lobe"
            6 -> "Foot"
            else -> "Reserved"
        }
    }

    /** Parse 0x2A01 Appearance (uint16 LE). */
    fun parseAppearance(payload: ByteArray): String? {
        val code = decodeUInt16LE(payload, 0) ?: return null
        val label = when (code) {
            0x0000 -> "Unknown"
            0x00C0 -> "Generic Watch"
            0x00C1 -> "Sports Watch"
            0x00C2 -> "Smartwatch"
            else -> "Code"
        }
        return "%s (0x%04X)".format(label, code)
    }

    /** Parse 0x2A04 Peripheral Preferred Connection Parameters (8 bytes LE). */
    fun parsePreferredConnectionParams(payload: ByteArray): String? {
        if (payload.size < 8) return null
        val minRaw = decodeUInt16LE(payload, 0) ?: return null
        val maxRaw = decodeUInt16LE(payload, 2) ?: return null
        val latency = decodeUInt16LE(payload, 4) ?: return null
        val timeoutRaw = decodeUInt16LE(payload, 6) ?: return null
        if (minRaw == 0 && maxRaw == 0 && latency == 0 && timeoutRaw == 0) {
            return "Unpopulated (all zeros)"
        }
        val minStr = if (minRaw == 0xFFFF) "none" else "%.2fms".format(minRaw * 1.25)
        val maxStr = if (maxRaw == 0xFFFF) "none" else "%.2fms".format(maxRaw * 1.25)
        val timeoutStr = if (timeoutRaw == 0xFFFF) "none" else "${timeoutRaw * 10}ms"
        return "min=$minStr, max=$maxStr, latency=$latency, timeout=$timeoutStr"
    }

    /** Parse 0x2AA6 Central Address Resolution (1 byte). */
    fun parseCentralAddressResolution(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        return when (val v = payload[0].toInt() and 0xFF) {
            0 -> "Not Supported (0)"
            1 -> "Supported (1)"
            else -> "Reserved ($v)"
        }
    }

    /** Parse 0x2B3A Server Supported Features bitmask. */
    fun parseServerSupportedFeatures(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        val bits = payload[0].toInt() and 0xFF
        val flags = if ((bits and 0x01) != 0) "EATT" else "None"
        return "$flags (${formatHexBytes(payload)})"
    }

    /** Parse 0x2A50 PnP ID (7 bytes LE; format matches Realtek DisInfo.fromBytes). */
    fun parsePnpId(payload: ByteArray): String? {
        if (payload.size < 7) return null
        val source = payload[0].toInt() and 0xFF
        val vendorId = decodeUInt16LE(payload, 1) ?: return null
        val productId = decodeUInt16LE(payload, 3) ?: return null
        val version = decodeUInt16LE(payload, 5) ?: return null
        val srcLabel = when (source) {
            1 -> "BT_SIG"
            2 -> "USB_IF"
            else -> "Src($source)"
        }
        return "%s VID=0x%04X PID=0x%04X ver=0x%04X".format(srcLabel, vendorId, productId, version)
    }

    /** Parse 0x2902 Client Characteristic Configuration Descriptor (uint16 LE). */
    fun parseCccdState(payload: ByteArray): String? {
        val value = decodeUInt16LE(payload, 0) ?: return null
        return when (value) {
            0x0000 -> "Disabled (0x0000)"
            0x0001 -> "Notify Enabled (0x0001)"
            0x0002 -> "Indicate Enabled (0x0002)"
            0x0003 -> "Notify+Indicate (0x0003)"
            else -> "0x%04X".format(value)
        }
    }

    /**
     * Decode standard SIG 0x2A37 Heart Rate Measurement payload (8-bit and 16-bit formats)
     * with strict bounds validation on flags, optional energy expended, and RR intervals.
     */
    fun parseHeartRateMeasurement(payload: ByteArray): HeartRateMeasurement? {
        if (payload.size < 2) return null
        val flags = payload[0].toInt() and 0xFF
        val is16Bit = (flags and 0x01) != 0
        val bpm: Int
        var offset: Int
        if (is16Bit) {
            bpm = decodeUInt16LE(payload, 1) ?: return null
            offset = 3
        } else {
            bpm = payload[1].toInt() and 0xFF
            offset = 2
        }
        val sensorContact = when ((flags shr 1) and 0x03) {
            2 -> "not_detected"
            3 -> "detected"
            else -> "not_supported"
        }
        val energyExpendedKj = if ((flags and 0x08) != 0) {
            val kj = decodeUInt16LE(payload, offset) ?: return null
            offset += 2
            kj
        } else {
            null
        }
        val rrIntervals = mutableListOf<Int>()
        if ((flags and 0x10) != 0) {
            if ((payload.size - offset) % 2 != 0) return null
            while (offset + 2 <= payload.size) {
                val rr = decodeUInt16LE(payload, offset) ?: return null
                rrIntervals.add(rr)
                offset += 2
            }
        }
        return HeartRateMeasurement(
            bpm = bpm,
            is16Bit = is16Bit,
            sensorContact = sensorContact,
            energyExpendedKj = energyExpendedKj,
            rrIntervalsRaw = rrIntervals,
        )
    }

    fun formatProperties(properties: Int): String {
        val names = mutableListOf<String>()
        if ((properties and BluetoothGattCharacteristic.PROPERTY_BROADCAST) != 0) names.add("BROADCAST")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_READ) != 0) names.add("READ")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) names.add("WRITE_NO_RESPONSE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) names.add("WRITE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) names.add("NOTIFY")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) names.add("INDICATE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE) != 0) names.add("SIGNED_WRITE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_EXTENDED_PROPS) != 0) names.add("EXTENDED_PROPS")
        return if (names.isEmpty()) "NONE" else names.joinToString(", ")
    }

    fun formatHexBytes(payload: ByteArray): String {
        if (payload.isEmpty()) return "(empty)"
        return payload.joinToString(" ") { b -> "%02X".format(b.toInt() and 0xFF) }
    }

    fun extractPrintableAscii(payload: ByteArray): String? {
        if (payload.isEmpty()) return null
        val trimmed = payload.dropLastWhile { it == 0.toByte() }
        if (trimmed.isEmpty()) return null
        val allPrintable = trimmed.all { b ->
            val v = b.toInt() and 0xFF
            v in 0x20..0x7E
        }
        return if (allPrintable) {
            String(trimmed.toByteArray(), StandardCharsets.US_ASCII)
        } else {
            null
        }
    }

    fun decodeUInt16LE(payload: ByteArray, offset: Int = 0): Int? {
        if (offset < 0 || offset + 2 > payload.size) return null
        val lo = payload[offset].toInt() and 0xFF
        val hi = payload[offset + 1].toInt() and 0xFF
        return lo or (hi shl 8)
    }

    fun decodeUInt32LE(payload: ByteArray, offset: Int = 0): Long? {
        if (offset < 0 || offset + 4 > payload.size) return null
        val b0 = payload[offset].toLong() and 0xFF
        val b1 = payload[offset + 1].toLong() and 0xFF
        val b2 = payload[offset + 2].toLong() and 0xFF
        val b3 = payload[offset + 3].toLong() and 0xFF
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    fun containsMacAddressBytes(payload: ByteArray, macAddress: String?): Boolean {
        if (macAddress.isNullOrBlank() || payload.size < 6) return false
        val parts = macAddress.split(":")
        if (parts.size != 6) return false
        val macBytes = parts.mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
        if (macBytes.size != 6) return false
        val reversedMac = macBytes.reversedArray()
        for (i in 0..(payload.size - 6)) {
            val slice = payload.sliceArray(i until (i + 6))
            if (slice.contentEquals(macBytes) || slice.contentEquals(reversedMac)) {
                return true
            }
        }
        return false
    }

    fun summarizeProprietaryPayload(
        payload: ByteArray,
        macAddress: String? = null,
    ): ProprietaryReadSummary {
        if (containsMacAddressBytes(payload, macAddress)) {
            return ProprietaryReadSummary(
                bytes = payload.size,
                hex = "[REDACTED_MATCHING_MAC]",
                ascii = null,
                redacted = true,
            )
        }
        return ProprietaryReadSummary(
            bytes = payload.size,
            hex = formatHexBytes(payload),
            ascii = extractPrintableAscii(payload),
            redacted = false,
        )
    }
}
