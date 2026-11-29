package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ChatNotificationHelper {
    private const val CHANNEL_ID_CHAT = "lotaya_chat_messages"
    private const val CHANNEL_ID_CHAT_SILENT = "lotaya_chat_messages_silent"
    private const val CHANNEL_NAME_CHAT = "လိုတရ Chat မက်ဆေ့ချ်များ"
    private const val CHANNEL_NAME_CHAT_SILENT = "လိုတရ Chat (အသံပိတ်)"

    private const val CHANNEL_ID_WALLET = "lotaya_wallet_updates"
    private const val CHANNEL_ID_WALLET_SILENT = "lotaya_wallet_updates_silent"
    private const val CHANNEL_NAME_WALLET = "လိုတရ ငွေသွင်း/ငွေထုတ် Noti"
    private const val CHANNEL_NAME_WALLET_SILENT = "လိုတရ ငွေကြေး (အသံပိတ်)"

    private const val CHANNEL_ID_ORDERS = "lotaya_order_updates"
    private const val CHANNEL_ID_ORDERS_SILENT = "lotaya_order_updates_silent"
    private const val CHANNEL_NAME_ORDERS = "လိုတရ အော်ဒါ/ဘောင်ချာ ရလဒ် Noti"
    private const val CHANNEL_NAME_ORDERS_SILENT = "လိုတရ အော်ဒါ (အသံပိတ်)"

    private const val CHANNEL_ID_CALLS = "lotaya_voice_calls"
    private const val CHANNEL_ID_CALLS_SILENT = "lotaya_voice_calls_silent"
    private const val CHANNEL_NAME_CALLS = "လိုတရ Voice Call အဝင် Noti"
    private const val CHANNEL_NAME_CALLS_SILENT = "လိုတရ Voice Call (အသံပိတ်)"

    private const val CHANNEL_ID_2D3D = "lotaya_2d3d_results"
    private const val CHANNEL_NAME_2D3D = "လိုတရ 2D / 3D ထီရလဒ် Noti"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val defaultNotiUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notiAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            fun createChannelIfMissing(
                id: String,
                name: String,
                desc: String,
                silent: Boolean,
                importance: Int = NotificationManager.IMPORTANCE_HIGH
            ) {
                if (mgr.getNotificationChannel(id) != null) return
                val ch = NotificationChannel(id, name, importance).apply {
                    description = desc
                    if (silent) {
                        setSound(null, null)
                        enableVibration(false)
                    } else {
                        setSound(defaultNotiUri, notiAttrs)
                        enableVibration(true)
                    }
                }
                mgr.createNotificationChannel(ch)
            }

            createChannelIfMissing(
                CHANNEL_ID_CHAT,
                CHANNEL_NAME_CHAT,
                "Admin နှင့် Customer စကားပြောခန်း မက်ဆေ့ချ် အသိပေးချက်များ",
                silent = false
            )
            createChannelIfMissing(
                CHANNEL_ID_CHAT_SILENT,
                CHANNEL_NAME_CHAT_SILENT,
                "Admin နှင့် Customer စကားပြောခန်း (အသံပိတ်)",
                silent = true,
                importance = NotificationManager.IMPORTANCE_DEFAULT
            )

            createChannelIfMissing(
                CHANNEL_ID_WALLET,
                CHANNEL_NAME_WALLET,
                "ငွေသွင်း / ငွေထုတ် အတည်ပြုမှုနှင့် တောင်းဆိုမှုများ",
                silent = false
            )
            createChannelIfMissing(
                CHANNEL_ID_WALLET_SILENT,
                CHANNEL_NAME_WALLET_SILENT,
                "ငွေသွင်း / ငွေထုတ် (အသံပိတ်)",
                silent = true,
                importance = NotificationManager.IMPORTANCE_DEFAULT
            )

            createChannelIfMissing(
                CHANNEL_ID_ORDERS,
                CHANNEL_NAME_ORDERS,
                "မောင်း / ဘော်ဒီ / 2D / 3D အော်ဒါ ရလဒ် အသိပေးချက်များ",
                silent = false
            )
            createChannelIfMissing(
                CHANNEL_ID_ORDERS_SILENT,
                CHANNEL_NAME_ORDERS_SILENT,
                "အော်ဒါ ရလဒ် (အသံပိတ်)",
                silent = true,
                importance = NotificationManager.IMPORTANCE_DEFAULT
            )

            createChannelIfMissing(
                CHANNEL_ID_CALLS,
                CHANNEL_NAME_CALLS,
                "Voice Call ခေါ်ဆိုမှု အဝင် အသိပေးချက်များ",
                silent = false
            )
            createChannelIfMissing(
                CHANNEL_ID_CALLS_SILENT,
                CHANNEL_NAME_CALLS_SILENT,
                "Voice Call ခေါ်ဆိုမှု (အသံပိတ်)",
                silent = true,
                importance = NotificationManager.IMPORTANCE_DEFAULT
            )

            createChannelIfMissing(
                CHANNEL_ID_2D3D,
                CHANNEL_NAME_2D3D,
                "2D (12:01 / 4:30 / Modern & Internet) နှင့် 3D ထီရလဒ် သီးသန့်အသိပေးချက်များ",
                silent = false
            )
        }
    }

    fun showIncomingChatNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
        settings: NotificationChannelSettings = NotificationChannelSettings()
    ) {
        if (!settings.chatNotiEnabled) return
        showNotificationOnChannel(
            context = context,
            channelId = if (settings.chatSoundEnabled) CHANNEL_ID_CHAT else CHANNEL_ID_CHAT_SILENT,
            title = title,
            body = body,
            notificationId = notificationId,
            silent = !settings.chatSoundEnabled
        )
    }

    fun showWalletNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
        settings: NotificationChannelSettings = NotificationChannelSettings()
    ) {
        if (!settings.walletNotiEnabled) return
        showNotificationOnChannel(
            context = context,
            channelId = if (settings.walletSoundEnabled) CHANNEL_ID_WALLET else CHANNEL_ID_WALLET_SILENT,
            title = title,
            body = body,
            notificationId = notificationId,
            silent = !settings.walletSoundEnabled
        )
    }

    fun showOrderNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
        settings: NotificationChannelSettings = NotificationChannelSettings()
    ) {
        if (!settings.ordersNotiEnabled) return
        showNotificationOnChannel(
            context = context,
            channelId = if (settings.ordersSoundEnabled) CHANNEL_ID_ORDERS else CHANNEL_ID_ORDERS_SILENT,
            title = title,
            body = body,
            notificationId = notificationId,
            silent = !settings.ordersSoundEnabled
        )
    }

    fun showIncomingCallNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int,
        settings: NotificationChannelSettings = NotificationChannelSettings()
    ) {
        if (!settings.callsNotiEnabled) return
        showNotificationOnChannel(
            context = context,
            channelId = if (settings.callsSoundEnabled) CHANNEL_ID_CALLS else CHANNEL_ID_CALLS_SILENT,
            title = title,
            body = body,
            notificationId = notificationId,
            silent = !settings.callsSoundEnabled
        )
    }

    fun show2D3DNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int
    ) {
        showNotificationOnChannel(
            context = context,
            channelId = CHANNEL_ID_2D3D,
            title = title,
            body = body,
            notificationId = notificationId,
            silent = false
        )
    }

    private fun showNotificationOnChannel(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        notificationId: Int,
        silent: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (silent) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
