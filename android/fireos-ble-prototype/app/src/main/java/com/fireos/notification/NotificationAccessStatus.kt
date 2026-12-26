package com.fireos.notification

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

enum class NotificationAccessState {
    GRANTED,
    DENIED,
    UNKNOWN,
}

/**
 * Safely checks Android notification listener access without crashing if permission
 * is denied or restricted by the OS.
 */
object NotificationAccessHelper {
    fun checkAccess(context: Context): NotificationAccessState {
        return try {
            val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
            if (enabledPackages.contains(context.packageName)) {
                NotificationAccessState.GRANTED
            } else {
                NotificationAccessState.DENIED
            }
        } catch (_: SecurityException) {
            NotificationAccessState.DENIED
        } catch (_: Throwable) {
            NotificationAccessState.UNKNOWN
        }
    }

    fun createNotificationListenerSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
