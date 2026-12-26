package com.fireos.notification

import com.fireos.protocol.CrrepaMessageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPipelineTest {

    private class RecordingTransport : FireOsNotificationTransport {
        val recorded = mutableListOf<FireOsNotification>()

        override fun dispatch(notification: FireOsNotification): TransportDispatchResult {
            recorded.add(notification)
            return TransportDispatchResult(
                status = TransportDispatchStatus.NO_OP_OFFLINE_ONLY,
                reason = "recorded offline-only",
            )
        }
    }

    @Test
    fun collectionDefaultsDisabledAndTogglesCleanlyClearingTransientState() {
        val transport = RecordingTransport()
        val coordinator = NotificationCollectionCoordinator(transport = transport)
        assertFalse(coordinator.isCollectionEnabled())

        val input = RawNotificationInput(
            key = "0|com.whatsapp|1|null|100",
            packageName = "com.whatsapp",
            postTimeMs = 1_700_000_000_000L,
            title = "Alex",
            text = "Are we still on?",
        )

        val disabledOutcome = coordinator.onNotificationPosted(input)
        assertTrue(disabledOutcome is CollectionOutcome.Skipped)
        assertTrue(transport.recorded.isEmpty())

        coordinator.setCollectionEnabled(true)
        assertTrue(coordinator.isCollectionEnabled())

        val enabledOutcome = coordinator.onNotificationPosted(input)
        assertTrue(enabledOutcome is CollectionOutcome.Dispatched)
        assertEquals(1, coordinator.statsSnapshot().activeTrackedCount)
        assertEquals(1, transport.recorded.size)

        coordinator.setCollectionEnabled(false)
        assertFalse(coordinator.isCollectionEnabled())
        assertEquals(0, coordinator.statsSnapshot().activeTrackedCount)
    }

    @Test
    fun postedUpdatedAndRemovedLifecycleTransitionsWork() {
        val transport = RecordingTransport()
        val coordinator = NotificationCollectionCoordinator(
            transport = transport,
            initiallyEnabled = true,
        )

        val first = RawNotificationInput(
            key = "0|com.whatsapp|42|chat1|101",
            packageName = "com.whatsapp",
            postTimeMs = 1_000L,
            title = "Sam",
            text = "Message 1",
        )
        val second = first.copy(
            postTimeMs = 2_000L,
            bigText = "Message 1\nMessage 2",
        )

        val posted = coordinator.onNotificationPosted(first)
        assertEquals(
            CollectionOutcome.Dispatched(
                NotificationEventType.POSTED,
                TransportDispatchResult(TransportDispatchStatus.NO_OP_OFFLINE_ONLY, "recorded offline-only"),
            ),
            posted,
        )

        val updated = coordinator.onNotificationPosted(second)
        assertEquals(
            CollectionOutcome.Dispatched(
                NotificationEventType.UPDATED,
                TransportDispatchResult(TransportDispatchStatus.NO_OP_OFFLINE_ONLY, "recorded offline-only"),
            ),
            updated,
        )

        val removed = coordinator.onNotificationRemoved(second)
        assertEquals(
            CollectionOutcome.Dispatched(
                NotificationEventType.REMOVED,
                TransportDispatchResult(TransportDispatchStatus.NO_OP_OFFLINE_ONLY, "recorded offline-only"),
            ),
            removed,
        )

        assertEquals(3, transport.recorded.size)
        assertEquals(NotificationEventType.POSTED, transport.recorded[0].eventType)
        assertEquals(NotificationEventType.UPDATED, transport.recorded[1].eventType)
        assertEquals("Message 1 Message 2", transport.recorded[1].body)
        assertEquals(CrrepaMessageType.WHATSAPP, transport.recorded[1].messageType)
        assertEquals(NotificationEventType.REMOVED, transport.recorded[2].eventType)

        val stats = coordinator.statsSnapshot()
        assertEquals(1, stats.postedCount)
        assertEquals(1, stats.updatedCount)
        assertEquals(1, stats.removedCount)
        assertEquals(0, stats.activeTrackedCount)
    }

    @Test
    fun malformedMissingAndControlCharactersHandledDefensively() {
        val normalizer = NotificationNormalizer(maxTitleLength = 12, maxBodyLength = 20)

        val missingPkg = normalizer.normalize(
            RawNotificationInput(
                key = null,
                packageName = "   ",
                postTimeMs = -5L,
                title = "Hello",
                text = "World",
            ),
            NotificationEventType.POSTED,
        )
        assertEquals(NormalizationResult.Dropped("blank_package_name"), missingPkg)

        val emptyContent = normalizer.normalize(
            RawNotificationInput(
                key = null,
                packageName = "com.example.app",
                postTimeMs = 100L,
                title = "\u0000\u0007   ",
                text = null,
                bigText = "",
                subText = "   ",
            ),
            NotificationEventType.POSTED,
        )
        assertEquals(NormalizationResult.Dropped("empty_title_and_body"), emptyContent)

        val sanitized = normalizer.normalize(
            RawNotificationInput(
                key = null,
                packageName = " com.example.app ",
                postTimeMs = -99L,
                title = "  Alert\u0000Title   Overflow ",
                text = "short",
                bigText = "Line1\nLine2\tExtraWordsBeyondTwenty",
            ),
            NotificationEventType.POSTED,
        )
        assertTrue(sanitized is NormalizationResult.Success)
        val model = (sanitized as NormalizationResult.Success).notification
        assertEquals("com.example.app", model.packageName)
        assertEquals("AlertTitle O", model.title)
        assertEquals("Line1 Line2 ExtraWor", model.body)
        assertEquals(0L, model.timestampMs)
        assertEquals(CrrepaMessageType.OTHER, model.messageType)

        // Removed events can still be normalized when Android clears text/extras
        val removedWithoutBody = normalizer.normalize(
            RawNotificationInput(
                key = "0|com.whatsapp|9|null|100",
                packageName = "com.whatsapp",
                postTimeMs = 500L,
                title = null,
                text = null,
            ),
            NotificationEventType.REMOVED,
        )
        assertTrue(removedWithoutBody is NormalizationResult.Success)
    }

    @Test
    fun configurablePackageAndOngoingFilteringWorks() {
        val noOp = NoOpNotificationTransport()
        val coordinator = NotificationCollectionCoordinator(
            filter = NotificationFilter(
                NotificationFilterConfig(
                    allowAllUserPackages = false,
                    allowedPackages = setOf("com.whatsapp", "com.android.mms"),
                    ignoreOngoing = true,
                )
            ),
            transport = noOp,
            initiallyEnabled = true,
        )

        val selfBlocked = coordinator.onNotificationPosted(
            RawNotificationInput("k1", "com.fireos.ble.prototype", 10L, "Self", "Should block")
        )
        assertEquals(CollectionOutcome.Filtered("blocked_package"), selfBlocked)

        val ongoingFiltered = coordinator.onNotificationPosted(
            RawNotificationInput(
                key = "k2",
                packageName = "com.whatsapp",
                postTimeMs = 11L,
                title = "Backup",
                text = "Uploading media",
                isOngoing = true,
            )
        )
        assertEquals(CollectionOutcome.Filtered("ongoing_notification"), ongoingFiltered)

        val unlistedApp = coordinator.onNotificationPosted(
            RawNotificationInput("k3", "com.example.game", 12L, "Game", "Daily reward")
        )
        assertEquals(CollectionOutcome.Filtered("package_not_allowlisted"), unlistedApp)

        val allowedSms = coordinator.onNotificationPosted(
            RawNotificationInput("k4", "com.android.mms", 13L, "Bank", "Alert")
        )
        assertTrue(allowedSms is CollectionOutcome.Dispatched)
        assertEquals(1, noOp.totalHandledCount())
        assertEquals(3, coordinator.statsSnapshot().filteredCount)

        // Update filter dynamically to allow com.example.game
        coordinator.updateFilterConfig(
            NotificationFilterConfig(
                allowAllUserPackages = false,
                allowedPackages = setOf("com.whatsapp", "com.android.mms", "com.example.game"),
                ignoreOngoing = true,
            )
        )
        val nowAllowed = coordinator.onNotificationPosted(
            RawNotificationInput("k5", "com.example.game", 14L, "Game", "Daily reward")
        )
        assertTrue(nowAllowed is CollectionOutcome.Dispatched)
        assertEquals(2, noOp.totalHandledCount())
    }

    @Test
    fun privacyRedactionNeverExposesContentOrOtpsInStringSummaries() {
        val secretOtp = "849201"
        val secretBody = "Your verification code is $secretOtp do not share"
        val secretTitle = "PrivateBankAuth"
        val rawKey = "0|com.bank|123|+15551234567|99"

        val input = RawNotificationInput(
            key = rawKey,
            packageName = "com.bank",
            postTimeMs = 12345L,
            title = secretTitle,
            text = secretBody,
        )
        val norm = NotificationNormalizer().normalize(input, NotificationEventType.POSTED)
        val model = (norm as NormalizationResult.Success).notification

        val inputStr = input.toString()
        val modelStr = model.toString()
        assertFalse(inputStr.contains(secretOtp))
        assertFalse(inputStr.contains(secretTitle))
        assertFalse(inputStr.contains("+15551234567"))
        assertFalse(modelStr.contains(secretOtp))
        assertFalse(modelStr.contains(secretBody))
        assertFalse(modelStr.contains(secretTitle))
        assertFalse(modelStr.contains("+15551234567"))
        assertTrue(modelStr.contains("titleLen=${secretTitle.length}"))
        assertTrue(modelStr.contains("bodyLen=${secretBody.length}"))
    }

    @Test
    fun telemetryLogsAndFilterPresetsNeverExposeContentOrOtps() {
        val telemetry = mutableListOf<String>()
        val coordinator = NotificationCollectionCoordinator(
            initiallyEnabled = true,
            telemetryListener = { telemetry.add(it) },
        )

        val secretOtp = "731904"
        val secretBody = "OTP $secretOtp for login"
        val secretTitle = "SecretSenderName"
        val rawKey = "0|com.whatsapp|555|private-jid|100"

        coordinator.updateFilterConfig(NotificationFilterPreset.WHATSAPP_SMS_ALLOWLIST.toConfig())
        coordinator.onNotificationPosted(
            RawNotificationInput(rawKey, "com.whatsapp", 1_000L, secretTitle, secretBody)
        )
        coordinator.onNotificationPosted(
            RawNotificationInput("k-other", "com.example.noise", 1_001L, "Promo", "Sale")
        )
        coordinator.updateFilterConfig(NotificationFilterPreset.BLOCK_WHATSAPP.toConfig())
        coordinator.onNotificationPosted(
            RawNotificationInput(rawKey, "com.whatsapp", 1_002L, secretTitle, secretBody)
        )
        coordinator.setCollectionEnabled(false)

        assertTrue(telemetry.size >= 5)
        telemetry.forEach { line ->
            assertFalse(line.contains(secretOtp))
            assertFalse(line.contains(secretBody))
            assertFalse(line.contains(secretTitle))
            assertFalse(line.contains("private-jid"))
        }
        assertTrue(telemetry.any { it.contains("DISPATCHED event=POSTED pkg=com.whatsapp") })
        assertTrue(
            telemetry.any {
                it.contains(
                    "FILTERED event=POSTED pkg=com.example.noise msgType=${CrrepaMessageType.OTHER} reason=package_not_allowlisted"
                )
            }
        )
        assertTrue(
            telemetry.any {
                it.contains(
                    "FILTERED event=UPDATED pkg=com.whatsapp msgType=${CrrepaMessageType.WHATSAPP} reason=blocked_package"
                )
            }
        )
    }
}
