package com.example.data.notifications

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationChannelSettings(
    val chatNotiEnabled: Boolean = true,
    val chatSoundEnabled: Boolean = true,
    val walletNotiEnabled: Boolean = true,
    val walletSoundEnabled: Boolean = true,
    val ordersNotiEnabled: Boolean = true,
    val ordersSoundEnabled: Boolean = true,
    val callsNotiEnabled: Boolean = true,
    val callsSoundEnabled: Boolean = true
)

class NotificationPreferencesStore(appContext: Context) {

    private val prefs = appContext.getSharedPreferences("lotaya_notification_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<NotificationChannelSettings> = _settings.asStateFlow()

    private fun load(): NotificationChannelSettings {
        return NotificationChannelSettings(
            chatNotiEnabled = prefs.getBoolean(KEY_CHAT_NOTI, true),
            chatSoundEnabled = prefs.getBoolean(KEY_CHAT_SOUND, true),
            walletNotiEnabled = prefs.getBoolean(KEY_WALLET_NOTI, true),
            walletSoundEnabled = prefs.getBoolean(KEY_WALLET_SOUND, true),
            ordersNotiEnabled = prefs.getBoolean(KEY_ORDERS_NOTI, true),
            ordersSoundEnabled = prefs.getBoolean(KEY_ORDERS_SOUND, true),
            callsNotiEnabled = prefs.getBoolean(KEY_CALLS_NOTI, true),
            callsSoundEnabled = prefs.getBoolean(KEY_CALLS_SOUND, true)
        )
    }

    fun update(transform: (NotificationChannelSettings) -> NotificationChannelSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean(KEY_CHAT_NOTI, next.chatNotiEnabled)
            .putBoolean(KEY_CHAT_SOUND, next.chatSoundEnabled)
            .putBoolean(KEY_WALLET_NOTI, next.walletNotiEnabled)
            .putBoolean(KEY_WALLET_SOUND, next.walletSoundEnabled)
            .putBoolean(KEY_ORDERS_NOTI, next.ordersNotiEnabled)
            .putBoolean(KEY_ORDERS_SOUND, next.ordersSoundEnabled)
            .putBoolean(KEY_CALLS_NOTI, next.callsNotiEnabled)
            .putBoolean(KEY_CALLS_SOUND, next.callsSoundEnabled)
            .apply()
    }

    companion object {
        private const val KEY_CHAT_NOTI = "chat_noti_enabled"
        private const val KEY_CHAT_SOUND = "chat_sound_enabled"
        private const val KEY_WALLET_NOTI = "wallet_noti_enabled"
        private const val KEY_WALLET_SOUND = "wallet_sound_enabled"
        private const val KEY_ORDERS_NOTI = "orders_noti_enabled"
        private const val KEY_ORDERS_SOUND = "orders_sound_enabled"
        private const val KEY_CALLS_NOTI = "calls_noti_enabled"
        private const val KEY_CALLS_SOUND = "calls_sound_enabled"
    }
}
