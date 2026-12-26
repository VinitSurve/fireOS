package com.fireos.notification

import java.util.concurrent.atomic.AtomicInteger

/**
 * Lifecycle classification for normalized notifications.
 */
enum class NotificationEventType {
    POSTED,
    UPDATED,
    REMOVED,
}

/**
 * Raw fields extracted defensively from an Android notification without Android framework types,
 * keeping business logic testable in pure JVM unit tests.
 */
data class RawNotificationInput(
    val key: String?,
    val packageName: String?,
    val postTimeMs: Long,
    val title: String?,
    val text: String?,
    val bigText: String? = null,
    val subText: String? = null,
    val isOngoing: Boolean = false,
    val category: String? = null,
) {
    /** Redacted representation guaranteed never to expose title, message body, OTPs, or raw keys. */
    override fun toString(): String =
        "RawNotificationInput(package=${packageName ?: "<null>"}, postTimeMs=$postTimeMs, isOngoing=$isOngoing)"
}

/**
 * Normalized FireOS internal notification representation.
 */
data class FireOsNotification(
    val eventType: NotificationEventType,
    val packageName: String,
    val messageType: Int,
    val title: String,
    val body: String,
    val timestampMs: Long,
    val isOngoing: Boolean,
    val category: String?,
    val notificationKeyHash: String,
) {
    /** Redacted summary guaranteed never to leak message titles, bodies, OTPs, or raw keys. */
    override fun toString(): String =
        "FireOsNotification(eventType=$eventType, packageName=$packageName, messageType=$messageType, " +
            "titleLen=${title.length}, bodyLen=${body.length}, timestampMs=$timestampMs, " +
            "isOngoing=$isOngoing, keyHash=$notificationKeyHash)"
}

/**
 * Result of passing a normalized notification into the future transport boundary.
 */
enum class TransportDispatchStatus {
    NO_OP_OFFLINE_ONLY,
    DELIVERED,
    REJECTED,
}

data class TransportDispatchResult(
    val status: TransportDispatchStatus,
    val reason: String,
)

/**
 * Boundary between notification collection and any future BLE/protocol sender.
 * In Milestone 3A only [NoOpNotificationTransport] is wired so zero watch writes happen.
 */
interface FireOsNotificationTransport {
    fun dispatch(notification: FireOsNotification): TransportDispatchResult
}

/**
 * Milestone 3A transport stub that performs zero BLE writes and zero content persistence.
 * Tracks only aggregate event counts in volatile memory.
 */
class NoOpNotificationTransport : FireOsNotificationTransport {
    private val receivedCount = AtomicInteger(0)

    override fun dispatch(notification: FireOsNotification): TransportDispatchResult {
        receivedCount.incrementAndGet()
        return TransportDispatchResult(
            status = TransportDispatchStatus.NO_OP_OFFLINE_ONLY,
            reason = "Milestone 3A offline-only mode: zero BLE writes performed",
        )
    }

    fun totalHandledCount(): Int = receivedCount.get()

    fun resetCount() {
        receivedCount.set(0)
    }
}
