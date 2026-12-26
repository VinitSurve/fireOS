package com.fireos.ble

import android.bluetooth.BluetoothGattCharacteristic
import java.util.ArrayDeque
import java.util.UUID

/**
 * Serializes read-only GATT characteristic requests because Android BluetoothGatt
 * supports only one active operation at a time.
 */
class GattOperationQueue(
    private val dispatchRead: (BluetoothGattCharacteristic) -> Boolean,
) {
    private val pending = ArrayDeque<BluetoothGattCharacteristic>()
    private var inFlightUuid: UUID? = null

    @Synchronized
    fun enqueueRead(characteristic: BluetoothGattCharacteristic): Boolean {
        if (!UuidAllowlist.isReadAllowed(characteristic.uuid)) {
            return false
        }
        pending.addLast(characteristic)
        drainNextLocked()
        return true
    }

    @Synchronized
    fun onReadCompleted(uuid: UUID) {
        if (inFlightUuid == uuid) {
            inFlightUuid = null
            drainNextLocked()
        }
    }

    @Synchronized
    fun clear() {
        pending.clear()
        inFlightUuid = null
    }

    private fun drainNextLocked() {
        if (inFlightUuid != null) return
        while (pending.isNotEmpty()) {
            val next = pending.removeFirst()
            inFlightUuid = next.uuid
            if (dispatchRead(next)) {
                return
            }
            inFlightUuid = null
        }
    }
}
