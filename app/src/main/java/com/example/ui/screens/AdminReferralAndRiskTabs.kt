package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.ReferralConfig
import com.example.data.model.ReferralRecord
import com.example.data.model.SportMatch
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatKs
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.DeepPitchSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PitchEmeraldDark

@Composable
fun AdminReferralControlTab(
    referralConfig: ReferralConfig,
    referrals: List<ReferralRecord>,
    busy: Boolean,
    onSaveReferralConfig: (ReferralConfig) -> Unit
) {
    var welcomeBonus by remember(referralConfig) { mutableStateOf(referralConfig.welcomeBonusPoints.toString()) }
    var tier1 by remember(referralConfig) { mutableStateOf((referralConfig.tierPoints.getOrNull(0) ?: 100L).toString()) }
    var tier2 by remember(referralConfig) { mutableStateOf((referralConfig.tierPoints.getOrNull(1) ?: 150L).toString()) }
    var tier3 by remember(referralConfig) { mutableStateOf((referralConfig.tierPoints.getOrNull(2) ?: 250L).toString()) }
    var minDeposit by remember(referralConfig) { mutableStateOf(referralConfig.minDepositKs.toString()) }
    var termsText by remember(referralConfig) { mutableStateOf(referralConfig.termsText) }

    LaunchedEffect(referralConfig) {
        welcomeBonus = referralConfig.welcomeBonusPoints.toString()
        tier1 = (referralConfig.tierPoints.getOrNull(0) ?: 100L).toString()
        tier2 = (referralConfig.tierPoints.getOrNull(1) ?: 150L).toString()
        tier3 = (referralConfig.tierPoints.getOrNull(2) ?: 250L).toString()
        minDeposit = referralConfig.minDepositKs.toString()
        termsText = referralConfig.termsText
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = ChampionshipGold,
        unfocusedLabelColor = Color(0xFFB4C8BE)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "သူငယ်ချင်းမိတ်ဆက် (Referral) ဆုကြေးစနစ်",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = welcomeBonus,
                            onValueChange = { welcomeBonus = it.filter { c -> c.isDigit() } },
                            label = { Text("မိတ်ဆွေသစ် Bonus (Pts)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("admin_referral_welcome_input")
                        )
                        OutlinedTextField(
                            value = minDeposit,
                            onValueChange = { minDeposit = it.filter { c -> c.isDigit() } },
                            label = { Text("အနည်းဆုံး ငွေသွင်း (Ks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("admin_referral_min_deposit_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = tier1,
                            onValueChange = { tier1 = it.filter { c -> c.isDigit() } },
                            label = { Text("Tier 1 (0-3 ဦး)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("admin_referral_tier1_input")
                        )
                        OutlinedTextField(
                            value = tier2,
                            onValueChange = { tier2 = it.filter { c -> c.isDigit() } },
                            label = { Text("Tier 2 (4-9 ဦး)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("admin_referral_tier2_input")
                        )
                        OutlinedTextField(
                            value = tier3,
                            onValueChange = { tier3 = it.filter { c -> c.isDigit() } },
                            label = { Text("Tier 3 (10+ ဦး)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("admin_referral_tier3_input")
                        )
                    }
                    OutlinedTextField(
                        value = termsText,
                        onValueChange = { termsText = it },
                        label = { Text("စည်းကမ်းချက် စာသား") },
                        minLines = 3,
                        maxLines = 6,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("admin_referral_terms_input")
                    )
                    Button(
                        onClick = {
                            onSaveReferralConfig(
                                referralConfig.copy(
                                    welcomeBonusPoints = (welcomeBonus.toLongOrNull() ?: 50L).coerceAtLeast(0L),
                                    tierPoints = listOf(
                                        (tier1.toLongOrNull() ?: 100L).coerceAtLeast(0L),
                                        (tier2.toLongOrNull() ?: 150L).coerceAtLeast(0L),
                                        (tier3.toLongOrNull() ?: 250L).coerceAtLeast(0L)
                                    ),
                                    minDepositKs = (minDeposit.toLongOrNull() ?: 5000L).coerceAtLeast(0L),
                                    termsText = termsText.trim().ifBlank { ReferralConfig.DEFAULT_REFERRAL_TERMS }
                                )
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_referral_config_button")
                    ) {
                        Text("Referral ဆုကြေးစနစ် သိမ်းဆည်းမည်", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            val completed = referrals.count { it.status == "completed" }
            val pending = referrals.count { it.status == "pending" }
            Text(
                text = "မိတ်ဆက် မှတ်တမ်းများ (${referrals.size} • ပြီးမြောက် $completed • စောင့်ဆိုင်း $pending)",
                color = ChampionshipGold,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (referrals.isEmpty()) {
            item {
                Text("မိတ်ဆက်မှတ်တမ်း မရှိသေးပါ", color = Color(0xFFB4C8BE))
            }
        } else {
            items(referrals.take(80), key = { it.id }) { rec ->
                Card(colors = CardDefaults.cardColors(containerColor = PearlCard), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rec.refereeName.ifBlank { rec.refereeUid }} • Code: ${rec.referrerCode}",
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(rec.status)
                        }
                        Text(
                            text = "မိတ်ဆက်သူ +${rec.rewardPointsReferrer} Pts • မိတ်ဆွေသစ် +${rec.rewardPointsReferee} Pts • ${formatTimestamp(rec.createdAt)}",
                            color = InkMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

private data class RiskExposureRow(
    val matchId: String,
    val matchTitle: String,
    val pickBreakdowns: List<Triple<String, Long, Long>>, // label, totalStake, maxPayout
    val totalMatchStake: Long,
    val maxMatchPayout: Long
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFootballRiskTab(
    orders: List<BetOrder>,
    matches: List<SportMatch>,
    bettingConfig: BettingConfig,
    busy: Boolean,
    onSaveBettingConfigFull: (
        winCommissionPercent: Double,
        winCommissionBasis: String,
        autoSettleOrders: Boolean,
        autoAcceptOrders: Boolean,
        minParlayLegs: Int,
        maxParlayLegs: Int,
        minParlayStakeKs: Long,
        maxParlayStakeKs: Long,
        maxParlayPayoutKs: Long,
        parlayCommissionByLegs: Map<String, Double>,
        cashOutEnabled: Boolean,
        cashOutMarginPct: Double,
        parlayMultiplierByLegs: Map<String, Double>
    ) -> Unit
) {
    val matchesById = remember(matches) { matches.associateBy { it.id } }
    val riskRows = remember(orders, matchesById) {
        val activeSports = orders.filter {
            it.status in listOf("pending", "accepted") &&
                it.orderType in listOf("body_goal", "parlay", "one_express", "five_five_five")
        }
        val byMatch = linkedMapOf<String, MutableMap<String, Pair<Long, Long>>>()
        activeSports.forEach { order ->
            order.matchIds.forEachIndexed { idx, mId ->
                val pickLabel = order.pickKeys.getOrNull(idx)?.takeIf { it.isNotBlank() }
                    ?: order.selections.getOrNull(idx)
                    ?: "Pick"
                val sideMap = byMatch.getOrPut(mId) { linkedMapOf() }
                val prev = sideMap[pickLabel] ?: (0L to 0L)
                sideMap[pickLabel] = (prev.first + order.stakeKs) to (prev.second + order.potentialPayoutKs)
            }
        }
        byMatch.map { (mId, sides) ->
            val m = matchesById[mId]
            val title = if (m != null) "${m.homeTeam} vs ${m.awayTeam}" else mId
            val breakdown = sides.entries.map { Triple(it.key, it.value.first, it.value.second) }
            RiskExposureRow(
                matchId = mId,
                matchTitle = title,
                pickBreakdowns = breakdown,
                totalMatchStake = breakdown.sumOf { it.second },
                maxMatchPayout = breakdown.maxOfOrNull { it.third } ?: 0L
            )
        }.sortedByDescending { it.maxMatchPayout }
    }

    var winCommPct by remember(bettingConfig) { mutableStateOf(bettingConfig.winCommissionPercent.toString()) }
    var winCommBasis by remember(bettingConfig) { mutableStateOf(bettingConfig.winCommissionBasis) }
    var autoSettle by remember(bettingConfig) { mutableStateOf(bettingConfig.autoSettleOrders) }
    var autoAccept by remember(bettingConfig) { mutableStateOf(bettingConfig.autoAcceptOrders) }
    var minLegs by remember(bettingConfig) { mutableStateOf(bettingConfig.minParlayLegs.toString()) }
    var maxLegs by remember(bettingConfig) { mutableStateOf(bettingConfig.maxParlayLegs.toString()) }
    var minStake by remember(bettingConfig) { mutableStateOf(bettingConfig.minParlayStakeKs.toString()) }
    var maxStake by remember(bettingConfig) { mutableStateOf(bettingConfig.maxParlayStakeKs.toString()) }
    var maxPayout by remember(bettingConfig) { mutableStateOf(bettingConfig.maxParlayPayoutKs.toString()) }
    var cashOutEnabled by remember(bettingConfig) { mutableStateOf(bettingConfig.cashOutEnabled) }
    var cashOutMargin by remember(bettingConfig) { mutableStateOf(bettingConfig.cashOutMarginPct.toString()) }
    val legMultMap = remember { mutableStateMapOf<Int, String>() }

    LaunchedEffect(bettingConfig) {
        winCommPct = bettingConfig.winCommissionPercent.toString()
        winCommBasis = bettingConfig.winCommissionBasis
        autoSettle = bettingConfig.autoSettleOrders
        autoAccept = bettingConfig.autoAcceptOrders
        minLegs = bettingConfig.minParlayLegs.toString()
        maxLegs = bettingConfig.maxParlayLegs.toString()
        minStake = bettingConfig.minParlayStakeKs.toString()
        maxStake = bettingConfig.maxParlayStakeKs.toString()
        maxPayout = bettingConfig.maxParlayPayoutKs.toString()
        cashOutEnabled = bettingConfig.cashOutEnabled
        cashOutMargin = bettingConfig.cashOutMarginPct.toString()
        legMultMap.clear()
        (1..12).forEach { legs ->
            val v = bettingConfig.parlayMultiplierByLegs[legs.toString()]
            legMultMap[legs] = if (v != null) {
                if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
            } else ""
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = ChampionshipGold,
        unfocusedLabelColor = Color(0xFFB4C8BE)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Parlay Caps, Per-Leg Commission & Cash Out Control Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "မောင်းကန့်သတ်ချက်၊ အကောက်(%) & Cash Out ထိန်းချုပ်မှု",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minLegs,
                            onValueChange = { minLegs = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("အနည်းဆုံး ပွဲ (Min Legs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_min_legs_input")
                        )
                        OutlinedTextField(
                            value = maxLegs,
                            onValueChange = { maxLegs = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("အများဆုံး ပွဲ (Max Legs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_max_legs_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minStake,
                            onValueChange = { minStake = it.filter { c -> c.isDigit() } },
                            label = { Text("အနည်းဆုံး မောင်းကြေး (Ks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_min_stake_input")
                        )
                        OutlinedTextField(
                            value = maxStake,
                            onValueChange = { maxStake = it.filter { c -> c.isDigit() } },
                            label = { Text("အများဆုံး မောင်းကြေး (Ks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_max_stake_input")
                        )
                    }
                    OutlinedTextField(
                        value = maxPayout,
                        onValueChange = { maxPayout = it.filter { c -> c.isDigit() } },
                        label = { Text("အများဆုံး လျော်ကြေးကန့်သတ် (Max Parlay Payout Ks)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("risk_max_payout_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = winCommPct,
                            onValueChange = { winCommPct = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("အခြေခံ Win အကောက် (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_win_comm_input")
                        )
                        OutlinedTextField(
                            value = cashOutMargin,
                            onValueChange = { cashOutMargin = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Cash Out Margin (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("risk_cashout_margin_input")
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = winCommBasis == "payout",
                            onClick = { winCommBasis = "payout" },
                            label = { Text("လျော်ကြေးအပြည့်ပေါ်မှ ကောက်") }
                        )
                        FilterChip(
                            selected = winCommBasis == "profit",
                            onClick = { winCommBasis = "profit" },
                            label = { Text("အမြတ်ပေါ်မှသာ ကောက်") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("စောစီးစွာ ငွေထုတ်ယူမှု (Cash Out) ဖွင့်မည်", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(checked = cashOutEnabled, onCheckedChange = { cashOutEnabled = it }, modifier = Modifier.testTag("risk_cashout_switch"))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Accept (အော်ဒါ အလိုအလျောက်လက်ခံ)", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(checked = autoAccept, onCheckedChange = { autoAccept = it }, modifier = Modifier.testTag("risk_auto_accept_switch"))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Settle (ပွဲပြီးလျှင် အလိုအလျောက်ရှင်း)", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(checked = autoSettle, onCheckedChange = { autoSettle = it }, modifier = Modifier.testTag("risk_auto_settle_switch"))
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Text("မောင်းကြေး အဆ (1..12 သင်း → …ဆ):", color = ChampionshipGold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    (1..12).chunked(3).forEach { chunk ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            chunk.forEach { legs ->
                                OutlinedTextField(
                                    value = legMultMap[legs] ?: "",
                                    onValueChange = { legMultMap[legs] = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                                    label = { Text(if (legs == 1) "1သင်း (ဆ)" else "${legs}သင်း (ဆ)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("risk_leg_mult_$legs")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val parsedMults = (1..12).mapNotNull { legs ->
                                val m = legMultMap[legs]?.toDoubleOrNull()
                                if (m != null && m >= 1.0) legs.toString() to m.coerceIn(1.0, 10000.0) else null
                            }.toMap()
                            val safeMinLegs = (minLegs.toIntOrNull() ?: 2).coerceIn(2, 12)
                            val safeMaxLegs = (maxLegs.toIntOrNull() ?: 12).coerceIn(safeMinLegs, 20)
                            val safeMinStake = (minStake.toLongOrNull() ?: 500L).coerceAtLeast(100L)
                            val safeMaxStake = (maxStake.toLongOrNull() ?: 5_000_000L).coerceAtLeast(safeMinStake)
                            val safeMaxPayout = (maxPayout.toLongOrNull() ?: 50_000_000L).coerceAtLeast(safeMaxStake)
                            onSaveBettingConfigFull(
                                (winCommPct.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0),
                                winCommBasis,
                                autoSettle,
                                autoAccept,
                                safeMinLegs,
                                safeMaxLegs,
                                safeMinStake,
                                safeMaxStake,
                                safeMaxPayout,
                                bettingConfig.parlayCommissionByLegs,
                                cashOutEnabled,
                                (cashOutMargin.toDoubleOrNull() ?: 10.0).coerceIn(0.0, 50.0),
                                parsedMults
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("risk_save_betting_config_button")
                    ) {
                        Text("မောင်းစည်းကမ်းနှင့် အဆများ သိမ်းမည်", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live Risk Exposure Table
        item {
            Text(
                text = "တိုက်ရိုက် ဘောလုံး Risk Exposure ဇယား (${riskRows.size} ပွဲ)",
                color = ChampionshipGold,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (riskRows.isEmpty()) {
            item {
                Text("လက်ရှိ Pending/Accepted ဘောလုံးအော်ဒါ မရှိသေးပါ", color = Color(0xFFB4C8BE))
            }
        } else {
            items(riskRows, key = { it.matchId }) { row ->
                val isHighRisk = row.maxMatchPayout >= 1_000_000L
                Card(
                    colors = CardDefaults.cardColors(containerColor = PearlCard),
                    border = if (isHighRisk) BorderStroke(1.5.dp, AdminCrimson) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.matchTitle,
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Max Payout: ${formatKs(row.maxMatchPayout)}",
                                color = if (isHighRisk) AdminCrimson else PitchEmeraldDark,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        row.pickBreakdowns.forEach { (pick, stake, maxPay) ->
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pick, color = InkDark, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(
                                        text = "ထိုး ${formatKs(stake)} → ${formatKs(maxPay)}",
                                        color = InkMuted,
                                        fontFamily = JetBrainsMonoFontFamily,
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
