package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import java.nio.charset.StandardCharsets

/** Pure parsers and property formatters for standard Bluetooth SIG GATT data. */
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
}
