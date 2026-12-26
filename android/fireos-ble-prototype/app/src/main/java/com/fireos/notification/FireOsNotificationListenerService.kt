package com.fireos.notification

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NotificationFilterPreset(val label: String) {
    ALL_USER_APPS("All User Apps"),
    WHATSAPP_SMS_ALLOWLIST("Allowlist: WhatsApp + SMS"),
    BLOCK_WHATSAPP("Blocklist: Block WhatsApp"),
    ;

    fun toConfig(): NotificationFilterConfig = when (this) {
        ALL_USER_APPS -> NotificationFilterConfig(
            allowAllUserPackages = true,
            allowedPackages = emptySet(),
            blockedPackages = NotificationFilterConfig.DEFAULT_BLOCKED_PACKAGES,
            ignoreOngoing = true,
        )
        WHATSAPP_SMS_ALLOWLIST -> NotificationFilterConfig(
            allowAllUserPackages = false,
            allowedPackages = setOf(
                "com.whatsapp",
                "com.whatsapp.w4b",
                "com.google.android.apps.messaging",
                "com.android.mms",
                "com.android.messaging",
            ),
            blockedPackages = NotificationFilterConfig.DEFAULT_BLOCKED_PACKAGES,
            ignoreOngoing = true,
        )
        BLOCK_WHATSAPP -> NotificationFilterConfig(
            allowAllUserPackages = true,
            allowedPackages = emptySet(),
            blockedPackages = NotificationFilterConfig.DEFAULT_BLOCKED_PACKAGES + setOf(
                "com.whatsapp",
                "com.whatsapp.w4b",
            ),
            ignoreOngoing = true,
        )
    }
}

data class NotificationCollectorUiState(
    val accessState: NotificationAccessState = NotificationAccessState.UNKNOWN,
    val listenerBound: Boolean = false,
    val collectionEnabled: Boolean = false,
    val filterPreset: NotificationFilterPreset = NotificationFilterPreset.ALL_USER_APPS,
    val stats: CollectionStats = CollectionStats(false, 0, 0, 0, 0, 0, 0),
    val recentTelemetry: List<String> = emptyList(),
)

/**
 * In-memory coordinator holder for the Milestone 3A notification collector.
 *
 * Uses [NoOpNotificationTransport] exclusively so zero notifications are ever written to BLE
 * or persisted to disk. Only redacted metadata telemetry is logged.
 */
object FireOsNotificationCollector {
    private const val TAG = "FireOSNotify"
    private const val MAX_RECENT_EVENTS = 12

    val noOpTransport: NoOpNotificationTransport = NoOpNotificationTransport()

    private val _uiState = MutableStateFlow(NotificationCollectorUiState())
    val uiState: StateFlow<NotificationCollectorUiState> = _uiState.asStateFlow()

    val coordinator: NotificationCollectionCoordinator = NotificationCollectionCoordinator(
        normalizer = NotificationNormalizer(),
        filter = NotificationFilter(),
        transport = noOpTransport,
        initiallyEnabled = false,
        telemetryListener = ::recordTelemetry,
    )

    fun refreshAccessState(state: NotificationAccessState) {
        _uiState.update { it.copy(accessState = state) }
        recordTelemetry("ACCESS_CHECK state=$state")
    }

    fun setListenerBound(bound: Boolean) {
        _uiState.update { it.copy(listenerBound = bound) }
        recordTelemetry(if (bound) "LISTENER_CONNECTED" else "LISTENER_DISCONNECTED")
    }

    fun isCollectionEnabled(): Boolean = coordinator.isCollectionEnabled()

    fun setCollectionEnabled(enabled: Boolean) {
        coordinator.setCollectionEnabled(enabled)
        syncUiStats()
    }

    fun setFilterPreset(preset: NotificationFilterPreset) {
        coordinator.updateFilterConfig(preset.toConfig())
        _uiState.update { it.copy(filterPreset = preset, stats = coordinator.statsSnapshot()) }
    }

    fun cycleFilterPreset(): NotificationFilterPreset {
        val presets = NotificationFilterPreset.entries
        val current = _uiState.value.filterPreset
        val next = presets[(current.ordinal + 1) % presets.size]
        setFilterPreset(next)
        return next
    }

    fun statsSnapshot(): CollectionStats = coordinator.statsSnapshot()

    fun syncUiStats() {
        _uiState.update {
            it.copy(
                collectionEnabled = coordinator.isCollectionEnabled(),
                stats = coordinator.statsSnapshot(),
            )
        }
    }

    private fun recordTelemetry(line: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val stamped = "[$timestamp] $line"
        try {
            Log.i(TAG, line)
        } catch (_: Throwable) {
            // Ignore in pure JVM tests where android.util.Log is stubbed/unavailable
        }
        _uiState.update { current ->
            val updated = (listOf(stamped) + current.recentTelemetry).take(MAX_RECENT_EVENTS)
            current.copy(
                collectionEnabled = coordinator.isCollectionEnabled(),
                stats = coordinator.statsSnapshot(),
                recentTelemetry = updated,
            )
        }
    }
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
        FireOsNotificationCollector.setListenerBound(true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        FireOsNotificationCollector.setListenerBound(false)
        FireOsNotificationCollector.coordinator.clearTransientState()
        FireOsNotificationCollector.syncUiStats()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val input = extractInputSafely(sbn) ?: return
        FireOsNotificationCollector.coordinator.onNotificationPosted(input)
        FireOsNotificationCollector.syncUiStats()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val input = extractInputSafely(sbn) ?: return
        FireOsNotificationCollector.coordinator.onNotificationRemoved(input)
        FireOsNotificationCollector.syncUiStats()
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
