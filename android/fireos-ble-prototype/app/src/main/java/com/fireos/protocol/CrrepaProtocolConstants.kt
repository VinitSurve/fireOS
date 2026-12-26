package com.fireos.protocol

/**
 * Verified Da Fit / MoYoung (`com.crrepa.ble`) DEX constants for offline protocol encoding/decoding.
 *
 * These constants were extracted statically from `com.crrepa.band.dafit` (`classes6.dex`–`classes9.dex`).
 * Static DEX presence does not guarantee every command or message category is implemented by the
 * `FireBoltt 162` (`MOY-DXC3-2.0.4`) firmware.
 */
object CrrepaMessageType {
    const val PHONE = 0
    const val SMS = 1
    const val WHATSAPP = 4
    const val EMAIL = 11
    const val TELEGRAM = 14
    const val GMAIL = 17
    const val CALENDAR_GOOGLE = 18
    const val PHONEPE = 23
    const val MISS_CALL = 45
    const val WHATSAPP_BUSINESS = 46
    const val CALENDAR_DEFAULT = 57
    const val OTHER = 128

    /**
     * Best-effort mapping from Android package name to Da Fit DEX `CRPBleMessageType`.
     * Defaults to [OTHER] for unknown user apps without inspecting notification content.
     */
    fun forPackageName(packageName: String): Int = when (packageName.lowercase()) {
        "com.whatsapp" -> WHATSAPP
        "com.whatsapp.w4b" -> WHATSAPP_BUSINESS
        "org.telegram.messenger", "org.telegram.messenger.web" -> TELEGRAM
        "com.google.android.gm" -> GMAIL
        "com.google.android.calendar" -> CALENDAR_GOOGLE
        "com.android.calendar", "com.xiaomi.calendar" -> CALENDAR_DEFAULT
        "com.phonepe.app" -> PHONEPE
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.android.messaging" -> SMS
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom" -> PHONE
        "com.android.email",
        "com.microsoft.office.outlook" -> EMAIL
        else -> OTHER
    }
}

object CrrepaPhoneOperationType {
    const val MUSIC_PLAY_OR_PAUSE = 0
    const val MUSIC_PREVIOUS = 1
    const val MUSIC_NEXT = 2
    const val REJECT_INCOMING = 3
    const val VOLUME_UP = 4
    const val VOLUME_DOWN = 5
    const val MUSIC_PLAY = 6
    const val MUSIC_PAUSE = 7
}
