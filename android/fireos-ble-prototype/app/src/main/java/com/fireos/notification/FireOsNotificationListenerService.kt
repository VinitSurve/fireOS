package com.fireos.notification

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * In-memory coordinator holder for the Milestone 3A notification collector.
 *
 * Uses [NoOpNotificationTransport] exclusively so zero notifications are ever written to BLE
 * or persisted to disk.
 */
object FireOsNotificationCollector {
    val noOpTransport: NoOpNotificationTransport = NoOpNotificationTransport()

    val coordinator: NotificationCollectionCoordinator = NotificationCollectionCoordinator(
        normalizer = NotificationNormalizer(),
        filter = NotificationFilter(),
        transport = noOpTransport,
        initiallyEnabled = false,
    )

    fun isCollectionEnabled(): Boolean = coordinator.isCollectionEnabled()

    fun setCollectionEnabled(enabled: Boolean) {
        coordinator.setCollectionEnabled(enabled)
    }

    fun updateFilterConfig(config: NotificationFilterConfig) {
        coordinator.updateFilterConfig(config)
    }

    fun statsSnapshot(): CollectionStats = coordinator.statsSnapshot()
}

/**
 * Android [NotificationListenerService] bridge for Milestone 3A.
 *
 * Reads only minimal notification fields in memory, forwards them into
 * [FireOsNotificationCollector.coordinator] (`Normalizer -> Filter -> NoOpTransport`),
 * and performs zero BLE writes, zero disk persistence, and zero content logging.
 */
class FireOsNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        FireOsNotificationCollector.coordinator.clearTransientState()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val input = extractInputSafely(sbn) ?: return
        FireOsNotificationCollector.coordinator.onNotificationPosted(input)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val input = extractInputSafely(sbn) ?: return
        FireOsNotificationCollector.coordinator.onNotificationRemoved(input)
    }

    internal fun extractInputSafely(sbn: StatusBarNotification?): RawNotificationInput? {
        if (sbn == null) return null
        return try {
            val notification: Notification? = sbn.notification
            val extras: Bundle? = notification?.extras
            RawNotificationInput(
                key = sbn.key,
                packageName = sbn.packageName,
                postTimeMs = sbn.postTime,
                title = extras?.readCharSequenceSafely(Notification.EXTRA_TITLE),
                text = extras?.readCharSequenceSafely(Notification.EXTRA_TEXT),
                bigText = extras?.readCharSequenceSafely(Notification.EXTRA_BIG_TEXT),
                subText = extras?.readCharSequenceSafely(Notification.EXTRA_SUB_TEXT),
                isOngoing = sbn.isOngoing ||
                    ((notification?.flags ?: 0) and Notification.FLAG_ONGOING_EVENT) != 0,
                category = notification?.category,
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun Bundle.readCharSequenceSafely(key: String): String? {
        return try {
            @Suppress("DEPRECATION")
            val rawValue = get(key) ?: return null
            rawValue.toString()
        } catch (_: Throwable) {
            null
        }
    }
}
