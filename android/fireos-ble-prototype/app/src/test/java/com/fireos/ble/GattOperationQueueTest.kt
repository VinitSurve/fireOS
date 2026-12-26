package com.fireos.ble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class GattOperationQueueTest {
    private data class FakeChar(val serviceUuid: UUID?, val charUuid: UUID)

    @Test
    fun dispatchesSequentiallyAndAdvancesOnCompletion() {
        val dispatched = mutableListOf<UUID>()
        val queue = GattOperationQueue<FakeChar>(
            serviceUuidOf = { it.serviceUuid },
            charUuidOf = { it.charUuid },
            dispatchRead = {
                dispatched.add(it.charUuid)
                true
            },
        )

        assertTrue(queue.enqueueRead(FakeChar(UuidAllowlist.BATTERY_SERVICE, UuidAllowlist.BATTERY_LEVEL)))
        assertTrue(queue.enqueueRead(FakeChar(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.MANUFACTURER_NAME)))
        assertEquals(listOf(UuidAllowlist.BATTERY_LEVEL), dispatched)

        queue.onReadCompleted(UuidAllowlist.BATTERY_LEVEL)
        assertEquals(listOf(UuidAllowlist.BATTERY_LEVEL, UuidAllowlist.MANUFACTURER_NAME), dispatched)
    }

    @Test
    fun rejectsDisallowedReadsAndSkipsFailedDispatch() {
        val dispatched = mutableListOf<UUID>()
        val queue = GattOperationQueue<FakeChar>(
            serviceUuidOf = { it.serviceUuid },
            charUuidOf = { it.charUuid },
            dispatchRead = { item ->
                dispatched.add(item.charUuid)
                item.charUuid != UuidAllowlist.MODEL_NUMBER
            },
        )

        assertFalse(queue.enqueueRead(FakeChar(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.SERIAL_NUMBER_EXCLUDED)))
        assertFalse(queue.enqueueRead(FakeChar(UuidAllowlist.HEART_RATE_SERVICE, UuidAllowlist.HEART_RATE_CONTROL_POINT_BLOCKED)))

        assertTrue(queue.enqueueRead(FakeChar(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.MODEL_NUMBER)))
        assertTrue(queue.enqueueRead(FakeChar(UuidAllowlist.DEVICE_INFO_SERVICE, UuidAllowlist.FIRMWARE_REVISION)))
        assertEquals(listOf(UuidAllowlist.MODEL_NUMBER, UuidAllowlist.FIRMWARE_REVISION), dispatched)
    }
}
