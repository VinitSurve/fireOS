package com.fireos.ble

import java.util.ArrayDeque
import java.util.UUID

/**
 * Serializes read-only GATT characteristic requests because Android BluetoothGatt
 * supports only one active operation at a time.
 */
class GattOperationQueue<T>(
    private val serviceUuidOf: (T) -> UUID?,
    private val charUuidOf: (T) -> UUID,
    private val dispatchRead: (T) -> Boolean,
    private val canEnqueue: (T) -> Boolean = { item ->
        UuidAllowlist.isReadAllowed(serviceUuidOf(item), charUuidOf(item))
    },
) {
    private val pending = ArrayDeque<T>()
    private var inFlightUuid: UUID? = null

    @Synchronized
    fun enqueueRead(item: T): Boolean {
        if (!canEnqueue(item)) {
            return false
        }
        pending.addLast(item)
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
            inFlightUuid = charUuidOf(next)
            if (dispatchRead(next)) {
                return
            }
            inFlightUuid = null
        }
    }
}
