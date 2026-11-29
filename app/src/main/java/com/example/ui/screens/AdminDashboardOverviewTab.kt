package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminMember
import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.UserAccount
import com.example.data.model.WalletRequest
import com.example.data.util.MyanmarTimeUtil
import com.example.ui.components.formatKs
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.DeepPitchSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PitchEmeraldDark
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardOverviewTab(
    orders: List<BetOrder>,
    walletRequests: List<WalletRequest>,
    users: List<UserAccount>,
    admins: List<AdminMember>,
    bettingConfig: BettingConfig,
    isOwnerAdmin: Boolean,
    busy: Boolean,
    onToggleAutoAcceptOrders: (Boolean) -> Unit,
    onAutoSettleAll: () -> Unit,
    onJumpToOrders: () -> Unit,
    onJumpToWallet: () -> Unit,
    onJumpToBoards: () -> Unit,
    onJumpToLottery: () -> Unit,
    onJumpToChat: () -> Unit
) {
    val todayStats = remember(orders) {
        val tz = TimeZone.getTimeZone("Asia/Yangon")
        val cal = Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = cal.timeInMillis
        val todayOrders = orders.filter { (it.createdAt?.toDate()?.time ?: 0L) >= todayStartMs }
        val totalStake = todayOrders.filter { it.status != "rejected" }.sumOf { it.stakeKs }
        val totalPayout = todayOrders.filter { it.status == "won" }.sumOf { it.actualPayoutKs }
        val houseNet = totalStake - totalPayout
        Triple(todayOrders.size, totalStake, houseNet)
    }

    val pendingOrderCount = remember(orders) { orders.count { it.status == "pending" } }
    val acceptedOrderCount = remember(orders) { orders.count { it.status == "accepted" } }
    val pendingWalletCount = remember(walletRequests, isOwnerAdmin) {
        walletRequests.count {
            it.status == "pending" || (isOwnerAdmin && it.status == "awaiting_main_approval")
        }
    }
    val onlineCount = remember(users) { users.count { it.isOnline } }
    val playingCount = remember(users) { users.count { it.isOnline && it.activityStatus == "playing" } }

    val secondAdmins = remember(admins) {
        admins.filter { it.role != "owner" && it.isActiveMember() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview Hero KPI Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Dashboard, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ယနေ့ အခြေအနေ အနှစ်ချုပ် (${MyanmarTimeUtil.todayIsoDate()})",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "စနစ်တစ်ခုလုံး၏ လုပ်ဆောင်ချက်များကို တစ်နေရာတည်းမှ စောင့်ကြည့်နိုင်ပါသည်",
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val (_, todayStake, todayNet) = todayStats
                        OverviewKpiTile(
                            label = "ယနေ့ House Net",
                            value = if (todayNet >= 0L) "+${formatKs(todayNet)}" else "-${formatKs(abs(todayNet))}",
                            valueColor = if (todayNet >= 0L) Color(0xFF34D399) else Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                        OverviewKpiTile(
                            label = "ယနေ့ ထိုးကြေးစုစုပေါင်း",
                            value = formatKs(todayStake),
                            valueColor = ChampionshipGold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OverviewKpiTile(
                            label = "Pending အော်ဒါ",
                            value = "$pendingOrderCount (Open $acceptedOrderCount)",
                            valueColor = if (pendingOrderCount > 0) ChampionshipGold else Color(0xFFE2E8F0),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onJumpToOrders() }
                                .testTag("overview_kpi_pending_orders")
                        )
                        OverviewKpiTile(
                            label = "ငွေသွင်း/ထုတ် စောင့်ဆိုင်း",
                            value = "$pendingWalletCount ခု",
                            valueColor = if (pendingWalletCount > 0) Color(0xFF38BDF8) else Color(0xFFE2E8F0),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onJumpToWallet() }
                                .testTag("overview_kpi_pending_wallet")
                        )
                    }

                    OverviewKpiTile(
                        label = "Online / ဂိမ်းကစားနေသူများ",
                        value = "Online $onlineCount ဦး • ကစားနေသူ $playingCount ဦး (စုစုပေါင်း ${users.size})",
                        valueColor = Color(0xFF34D399),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Quick Actions & Auto-Accept / Auto-Settle
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "အမြန်ထိန်းချုပ်မှု & လမ်းကြောင်းများ",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "အော်ဒါ အလိုအလျောက် လက်ခံစနစ် (Auto-Accept)",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (bettingConfig.autoAcceptOrders) "ဖွင့်ထားသည် — ဝင်လာသမျှ အော်ဒါ ချက်ချင်း Accept ဖြစ်မည်" else "ပိတ်ထားသည် — Admin မှ စစ်ဆေးလက်ခံရမည်",
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = bettingConfig.autoAcceptOrders,
                            onCheckedChange = onToggleAutoAcceptOrders,
                            enabled = !busy,
                            modifier = Modifier.testTag("overview_auto_accept_switch")
                        )
                    }
                    Button(
                        onClick = onAutoSettleAll,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("overview_auto_settle_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ပြီးဆုံးပွဲစဉ် အော်ဒါအားလုံး Auto ရှင်းလင်းမည်", fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = onJumpToOrders,
                            leadingIcon = { Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp)) },
                            label = { Text("အော်ဒါ ($pendingOrderCount)", color = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DeepPitchSurface),
                            modifier = Modifier.testTag("overview_jump_orders")
                        )
                        AssistChip(
                            onClick = onJumpToWallet,
                            leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp)) },
                            label = { Text("ငွေသွင်း/ထုတ် ($pendingWalletCount)", color = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DeepPitchSurface),
                            modifier = Modifier.testTag("overview_jump_wallet")
                        )
                        AssistChip(
                            onClick = onJumpToBoards,
                            leadingIcon = { Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp)) },
                            label = { Text("ဘောလုံး & Sheet", color = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DeepPitchSurface),
                            modifier = Modifier.testTag("overview_jump_boards")
                        )
                        AssistChip(
                            onClick = onJumpToLottery,
                            leadingIcon = { Icon(Icons.Default.TrendingUp, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp)) },
                            label = { Text("2D/3D အခန်း", color = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DeepPitchSurface),
                            modifier = Modifier.testTag("overview_jump_lottery")
                        )
                        AssistChip(
                            onClick = onJumpToChat,
                            leadingIcon = { Icon(Icons.Default.Forum, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp)) },
                            label = { Text("Chat & Support", color = Color.White) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DeepPitchSurface),
                            modifier = Modifier.testTag("overview_jump_chat")
                        )
                    }
                }
            }
        }

        // Second Admin Floats Summary (Owner Admin only)
        if (isOwnerAdmin) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PearlCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = PitchEmeraldDark)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Second Admin Float & ငွေစာရင်း (${secondAdmins.size} ဦး)",
                                color = InkDark,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (secondAdmins.isEmpty()) {
                            Text(
                                text = "လက်ရှိ Active Second Admin မရှိသေးပါ",
                                color = InkMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            secondAdmins.forEach { sec ->
                                val secPendingCount = walletRequests.count {
                                    (it.status == "pending" || it.status == "awaiting_main_approval") &&
                                        it.targetAdminId == sec.userId
                                }
                                Surface(
                                    color = Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = sec.displayName.ifBlank { sec.email.ifBlank { "Second Admin" } },
                                                color = InkDark,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Float: ${formatKs(sec.walletBalanceKs)}",
                                                color = if (sec.walletBalanceKs > 0L) PitchEmeraldDark else AdminCrimson,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Main မှပေး: ${formatKs(sec.totalAllocatedKs)} • ထည့်ပေး: ${formatKs(sec.totalTopupsGivenKs)} • ထုတ်ယူ: ${formatKs(sec.totalWithdrawalsTakenKs)} • Pending: $secPendingCount",
                                            color = InkMuted,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepPitchSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                color = Color(0xFFB4C8BE),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = value,
                color = valueColor,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
