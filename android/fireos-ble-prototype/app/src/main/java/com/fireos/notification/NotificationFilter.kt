package com.fireos.notification

/**
 * Configurable filtering policy for Android notifications.
 * Default settings enforce strict package hygiene without touching any message content.
 */
data class NotificationFilterConfig(
    val collectionEnabled: Boolean = true,
    val allowAllUserPackages: Boolean = true,
    val allowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = DEFAULT_BLOCKED_PACKAGES,
    val ignoreOngoing: Boolean = true,
) {
    companion object {
        val DEFAULT_BLOCKED_PACKAGES: Set<String> = setOf(
            "com.fireos.ble.prototype",
            "com.android.systemui",
        )
    }
}

sealed class NotificationFilterDecision {
    object Allow : NotificationFilterDecision()
    data class Reject(val reason: String) : NotificationFilterDecision()
}

/**
 * Evaluates whether a normalized [FireOsNotification] is eligible to enter the transport boundary.
 */
class NotificationFilter(
    initialConfig: NotificationFilterConfig = NotificationFilterConfig(),
) {
    @Volatile
    private var config: NotificationFilterConfig = normalizeConfig(initialConfig)

    fun currentConfig(): NotificationFilterConfig = config

    fun updateConfig(newConfig: NotificationFilterConfig) {
        config = normalizeConfig(newConfig)
    }

    fun evaluate(notification: FireOsNotification): NotificationFilterDecision {
        val current = config
        if (!current.collectionEnabled) {
            return NotificationFilterDecision.Reject("collection_disabled")
        }

        val normalizedPackage = notification.packageName.lowercase()
        if (normalizedPackage in current.blockedPackages) {
            return NotificationFilterDecision.Reject("blocked_package")
        }

        if (current.ignoreOngoing &&
            notification.isOngoing &&
            notification.eventType != NotificationEventType.REMOVED
        ) {
            return NotificationFilterDecision.Reject("ongoing_notification")
        }

        if (!current.allowAllUserPackages && normalizedPackage !in current.allowedPackages) {
            return NotificationFilterDecision.Reject("package_not_allowlisted")
        }

        return NotificationFilterDecision.Allow
    }

    private fun normalizeConfig(cfg: NotificationFilterConfig): NotificationFilterConfig = cfg.copy(
        allowedPackages = cfg.allowedPackages.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet(),
        blockedPackages = (cfg.blockedPackages + NotificationFilterConfig.DEFAULT_BLOCKED_PACKAGES)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet(),
    )
}
