package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.notifications.NotificationChannelSettings
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated

@Composable
fun NotificationChannelPreferencesCard(
    settings: NotificationChannelSettings,
    onUpdate: ((NotificationChannelSettings) -> NotificationChannelSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("notification_preferences_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = ChampionshipGold)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "အသိပေးချက် (Noti) နှင့် အသံ (Sound) ဆက်တင်",
                        color = ChampionshipGold,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ကဏ္ဍ ၄ ခုလုံးအတွက် Noti နှင့် အသံကို သီးခြားစီ အဖွင့်/အပိတ် ပြုလုပ်နိုင်ပါသည်",
                        color = Color(0xFFB4C8BE),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            NotificationPreferenceRow(
                icon = Icons.Default.Forum,
                title = "Chatbox မက်ဆေ့ချ်",
                subtitle = "1:1 နှင့် Group Chat မက်ဆေ့ချ်များ",
                notiEnabled = settings.chatNotiEnabled,
                soundEnabled = settings.chatSoundEnabled,
                testTagPrefix = "noti_pref_chat",
                onToggleNoti = { checked -> onUpdate { it.copy(chatNotiEnabled = checked) } },
                onToggleSound = { checked -> onUpdate { it.copy(chatSoundEnabled = checked) } }
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            NotificationPreferenceRow(
                icon = Icons.Default.AccountBalanceWallet,
                title = "ငွေသွင်း / ငွေထုတ် (Wallet)",
                subtitle = "ငွေလွှဲတောင်းဆိုမှုနှင့် အတည်ပြုချက်များ",
                notiEnabled = settings.walletNotiEnabled,
                soundEnabled = settings.walletSoundEnabled,
                testTagPrefix = "noti_pref_wallet",
                onToggleNoti = { checked -> onUpdate { it.copy(walletNotiEnabled = checked) } },
                onToggleSound = { checked -> onUpdate { it.copy(walletSoundEnabled = checked) } }
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            NotificationPreferenceRow(
                icon = Icons.Default.ReceiptLong,
                title = "အော်ဒါ / ရလဒ် (Orders & Results)",
                subtitle = "ဘောလုံး / 2D / 3D စလစ်နှင့် ရလဒ်များ",
                notiEnabled = settings.ordersNotiEnabled,
                soundEnabled = settings.ordersSoundEnabled,
                testTagPrefix = "noti_pref_orders",
                onToggleNoti = { checked -> onUpdate { it.copy(ordersNotiEnabled = checked) } },
                onToggleSound = { checked -> onUpdate { it.copy(ordersSoundEnabled = checked) } }
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            NotificationPreferenceRow(
                icon = Icons.Default.Call,
                title = "Voice Call ခေါ်ဆိုမှု (Calls)",
                subtitle = "Admin / Customer အဝင်ဖုန်းခေါ်ဆိုသံ",
                notiEnabled = settings.callsNotiEnabled,
                soundEnabled = settings.callsSoundEnabled,
                testTagPrefix = "noti_pref_calls",
                onToggleNoti = { checked -> onUpdate { it.copy(callsNotiEnabled = checked) } },
                onToggleSound = { checked -> onUpdate { it.copy(callsSoundEnabled = checked) } }
            )
        }
    }
}

@Composable
private fun NotificationPreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    notiEnabled: Boolean,
    soundEnabled: Boolean,
    testTagPrefix: String,
    onToggleNoti: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Color(0xFF9FB4A9), style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Noti ပြမည်", color = Color(0xFFD5E3DC), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = notiEnabled,
                    onCheckedChange = onToggleNoti,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_noti_switch")
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("အသံ (Sound)", color = Color(0xFFD5E3DC), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = onToggleSound,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_sound_switch")
                )
            }
        }
    }
}
