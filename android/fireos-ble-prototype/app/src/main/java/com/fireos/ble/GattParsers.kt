package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import java.nio.charset.StandardCharsets

data class ProprietaryReadSummary(
    val bytes: Int,
    val hex: String,
    val ascii: String?,
    val redacted: Boolean,
)

/** Pure bounds-checked parsers and formatters for standard and vetted proprietary GATT payloads. */
object GattParsers {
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
