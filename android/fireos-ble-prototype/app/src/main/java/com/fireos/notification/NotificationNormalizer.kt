package com.fireos.notification

import com.fireos.protocol.CrrepaMessageType
import java.security.MessageDigest

sealed class NormalizationResult {
    data class Success(val notification: FireOsNotification) : NormalizationResult()
    data class Dropped(val reason: String) : NormalizationResult()
}

/**
 * Validates, sanitizes, and normalizes raw Android notification inputs into [FireOsNotification].
 * Stateless and free of Android framework dependencies.
 */
class NotificationNormalizer(
    private val maxTitleLength: Int = DEFAULT_MAX_TITLE_LENGTH,
    private val maxBodyLength: Int = DEFAULT_MAX_BODY_LENGTH,
) {
    init {
        require(maxTitleLength > 0) { "maxTitleLength must be positive" }
        require(maxBodyLength > 0) { "maxBodyLength must be positive" }
    }

    fun normalize(
        input: RawNotificationInput,
        eventType: NotificationEventType,
    ): NormalizationResult {
        val packageName = input.packageName?.trim().orEmpty()
        if (packageName.isEmpty()) {
            return NormalizationResult.Dropped("blank_package_name")
        }

        val cleanTitle = sanitizeText(input.title, maxTitleLength)
        val rawBodyCandidate = listOf(input.bigText, input.text, input.subText)
            .firstOrNull { !it.isNullOrBlank() }
        val cleanBody = sanitizeText(rawBodyCandidate, maxBodyLength)

        if (eventType != NotificationEventType.REMOVED && cleanTitle.isEmpty() && cleanBody.isEmpty()) {
            return NormalizationResult.Dropped("empty_title_and_body")
        }

        val cleanCategory = input.category
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.take(MAX_CATEGORY_LENGTH)

        val safeTimestampMs = if (input.postTimeMs >= 0L) input.postTimeMs else 0L
        val keySeed = input.key?.takeIf { it.isNotBlank() } ?: "$packageName:$safeTimestampMs"

        return NormalizationResult.Success(
            FireOsNotification(
                eventType = eventType,
                packageName = packageName,
                messageType = CrrepaMessageType.forPackageName(packageName),
                title = cleanTitle,
                body = cleanBody,
                timestampMs = safeTimestampMs,
                isOngoing = input.isOngoing,
                category = cleanCategory,
                notificationKeyHash = hashKey(keySeed),
            )
        )
    }

    companion object {
        const val DEFAULT_MAX_TITLE_LENGTH = 64
        const val DEFAULT_MAX_BODY_LENGTH = 256
        private const val MAX_CATEGORY_LENGTH = 32
        private val WHITESPACE_RUN = Regex("\\s+")

        internal fun sanitizeText(raw: String?, maxLength: Int): String {
            if (raw.isNullOrBlank()) return ""
            val sb = StringBuilder(raw.length)
            for (ch in raw) {
                when {
                    ch == '\n' || ch == '\t' -> sb.append(' ')
                    ch == '\r' -> Unit
                    ch.code < 0x20 || ch.code == 0x7F -> Unit
                    else -> sb.append(ch)
                }
            }
            val collapsed = WHITESPACE_RUN.replace(sb.toString().trim(), " ")
            return if (collapsed.length <= maxLength) collapsed else collapsed.substring(0, maxLength).trimEnd()
        }

        internal fun hashKey(rawKey: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(rawKey.toByteArray(Charsets.UTF_8))
            return buildString(12) {
                for (i in 0 until 6) {
                    append("%02x".format(digest[i].toInt() and 0xFF))
                }
            }
        }
    }
}
