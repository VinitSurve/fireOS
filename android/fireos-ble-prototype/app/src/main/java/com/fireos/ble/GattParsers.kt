package com.fireos.ble

import java.nio.charset.StandardCharsets

/** Pure parsers for standard Bluetooth SIG read-only characteristics. */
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
}
