package com.fireos.notification

data class CollectionStats(
    val enabled: Boolean,
    val postedCount: Int,
    val updatedCount: Int,
    val removedCount: Int,
    val droppedCount: Int,
    val filteredCount: Int,
    val activeTrackedCount: Int,
)

sealed class CollectionOutcome {
    data class Dispatched(
        val eventType: NotificationEventType,
        val dispatchResult: TransportDispatchResult,
    ) : CollectionOutcome()

    data class Filtered(val reason: String) : CollectionOutcome()
    data class Dropped(val reason: String) : CollectionOutcome()
    data class Skipped(val reason: String) : CollectionOutcome()
}

/**
 * Coordinates the Milestone 3A offline notification pipeline:
 * Normalizer -> Filter -> Transport Interface.
 *
 * Keeps only volatile hashed keys in memory to distinguish POSTED vs UPDATED notifications
 * and never logs or persists notification titles, bodies, OTPs, or authentication codes.
 */
class NotificationCollectionCoordinator(
    private val normalizer: NotificationNormalizer = NotificationNormalizer(),
    private val filter: NotificationFilter = NotificationFilter(),
    private val transport: FireOsNotificationTransport = NoOpNotificationTransport(),
    initiallyEnabled: Boolean = false,
    private val telemetryListener: ((String) -> Unit)? = null,
) {
    private val lock = Any()
    private var enabled: Boolean = initiallyEnabled
    private val activeKeyHashes = linkedSetOf<String>()

    private var postedCount = 0
    private var updatedCount = 0
    private var removedCount = 0
    private var droppedCount = 0
    private var filteredCount = 0

    fun isCollectionEnabled(): Boolean = synchronized(lock) { enabled }

    fun setCollectionEnabled(newEnabled: Boolean) {
        synchronized(lock) {
            enabled = newEnabled
            if (!newEnabled) {
                activeKeyHashes.clear()
            }
            emitTelemetry("COLLECTION_TOGGLED enabled=$newEnabled activeTracked=${activeKeyHashes.size}")
        }
    }

    fun updateFilterConfig(config: NotificationFilterConfig) {
        synchronized(lock) {
            filter.updateConfig(config)
            val current = filter.currentConfig()
            emitTelemetry(
                "FILTER_CONFIG_UPDATED allowAll=${current.allowAllUserPackages} " +
                    "allowlistSize=${current.allowedPackages.size} " +
                    "blocklistSize=${current.blockedPackages.size} ignoreOngoing=${current.ignoreOngoing}"
            )
        }
    }

    fun currentFilterConfig(): NotificationFilterConfig = synchronized(lock) {
        filter.currentConfig()
    }

    fun onNotificationPosted(input: RawNotificationInput): CollectionOutcome {
        return synchronized(lock) {
            if (!enabled) {
                emitTelemetry("SKIPPED event=POSTED pkg=${safePkg(input.packageName)} reason=collection_disabled")
                return@synchronized CollectionOutcome.Skipped("collection_disabled")
            }

            val provisionalEventType = determinePostedOrUpdated(input)
            when (val norm = normalizer.normalize(input, provisionalEventType)) {
                is NormalizationResult.Dropped -> {
                    droppedCount++
                    emitTelemetry("DROPPED event=$provisionalEventType pkg=${safePkg(input.packageName)} reason=${norm.reason}")
                    CollectionOutcome.Dropped(norm.reason)
                }
                is NormalizationResult.Success -> {
                    val notification = norm.notification
                    when (val decision = filter.evaluate(notification)) {
                        is NotificationFilterDecision.Reject -> {
                            filteredCount++
                            emitTelemetry(
                                "FILTERED event=${notification.eventType} pkg=${notification.packageName} " +
                                    "msgType=${notification.messageType} reason=${decision.reason} " +
                                    "keyHash=${notification.notificationKeyHash}"
                            )
                            CollectionOutcome.Filtered(decision.reason)
                        }
                        NotificationFilterDecision.Allow -> {
                            val isUpdate = !activeKeyHashes.add(notification.notificationKeyHash)
                            val finalEventType = if (isUpdate) {
                                NotificationEventType.UPDATED
                            } else {
                                NotificationEventType.POSTED
                            }
                            val finalNotification = notification.copy(eventType = finalEventType)
                            if (finalEventType == NotificationEventType.UPDATED) {
                                updatedCount++
                            } else {
                                postedCount++
                            }
                            val dispatchResult = transport.dispatch(finalNotification)
                            emitTelemetry(
                                "DISPATCHED event=${finalNotification.eventType} pkg=${finalNotification.packageName} " +
                                    "msgType=${finalNotification.messageType} titleLen=${finalNotification.title.length} " +
                                    "bodyLen=${finalNotification.body.length} ongoing=${finalNotification.isOngoing} " +
                                    "keyHash=${finalNotification.notificationKeyHash} status=${dispatchResult.status}"
                            )
                            CollectionOutcome.Dispatched(finalEventType, dispatchResult)
                        }
                    }
                }
            }
        }
    }

    fun onNotificationRemoved(input: RawNotificationInput): CollectionOutcome {
        return synchronized(lock) {
            val candidateKeyHash = computeCandidateKeyHash(input)
            if (candidateKeyHash != null) {
                activeKeyHashes.remove(candidateKeyHash)
            }

            if (!enabled) {
                emitTelemetry("SKIPPED event=REMOVED pkg=${safePkg(input.packageName)} reason=collection_disabled")
                return@synchronized CollectionOutcome.Skipped("collection_disabled")
            }

            when (val norm = normalizer.normalize(input, NotificationEventType.REMOVED)) {
                is NormalizationResult.Dropped -> {
                    droppedCount++
                    emitTelemetry("DROPPED event=REMOVED pkg=${safePkg(input.packageName)} reason=${norm.reason}")
                    CollectionOutcome.Dropped(norm.reason)
                }
                is NormalizationResult.Success -> {
                    val notification = norm.notification
                    activeKeyHashes.remove(notification.notificationKeyHash)
                    when (val decision = filter.evaluate(notification)) {
                        is NotificationFilterDecision.Reject -> {
                            filteredCount++
                            emitTelemetry(
                                "FILTERED event=REMOVED pkg=${notification.packageName} " +
                                    "msgType=${notification.messageType} reason=${decision.reason} " +
                                    "keyHash=${notification.notificationKeyHash}"
                            )
                            CollectionOutcome.Filtered(decision.reason)
                        }
                        NotificationFilterDecision.Allow -> {
                            removedCount++
                            val dispatchResult = transport.dispatch(notification)
                            emitTelemetry(
                                "DISPATCHED event=REMOVED pkg=${notification.packageName} " +
                                    "msgType=${notification.messageType} titleLen=${notification.title.length} " +
                                    "bodyLen=${notification.body.length} keyHash=${notification.notificationKeyHash} " +
                                    "status=${dispatchResult.status}"
                            )
                            CollectionOutcome.Dispatched(NotificationEventType.REMOVED, dispatchResult)
                        }
                    }
                }
            }
        }
    }

    fun clearTransientState() {
        synchronized(lock) {
            activeKeyHashes.clear()
            emitTelemetry("TRANSIENT_STATE_CLEARED activeTracked=0")
        }
    }

    private fun emitTelemetry(line: String) {
        telemetryListener?.invoke(line)
    }

    private fun safePkg(pkg: String?): String = pkg?.trim()?.takeIf { it.isNotEmpty() } ?: "<blank>"

    fun statsSnapshot(): CollectionStats = synchronized(lock) {
        CollectionStats(
            enabled = enabled,
            postedCount = postedCount,
            updatedCount = updatedCount,
            removedCount = removedCount,
            droppedCount = droppedCount,
            filteredCount = filteredCount,
            activeTrackedCount = activeKeyHashes.size,
        )
    }

    private fun determinePostedOrUpdated(input: RawNotificationInput): NotificationEventType {
        val candidateHash = computeCandidateKeyHash(input) ?: return NotificationEventType.POSTED
        return if (activeKeyHashes.contains(candidateHash)) {
            NotificationEventType.UPDATED
        } else {
            NotificationEventType.POSTED
        }
    }

    private fun computeCandidateKeyHash(input: RawNotificationInput): String? {
        val packageName = input.packageName?.trim().orEmpty()
        if (packageName.isEmpty()) return null
        val safeTimestamp = if (input.postTimeMs >= 0L) input.postTimeMs else 0L
        val keySeed = input.key?.takeIf { it.isNotBlank() } ?: "$packageName:$safeTimestamp"
        return NotificationNormalizer.hashKey(keySeed)
    }
}
