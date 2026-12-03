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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.example.data.betting.AutoSettleEngine
import com.example.data.betting.KyayFormatter
import com.example.data.betting.LegOutcome
import com.example.data.betting.ParlaySimLegInput
import com.example.data.model.BettingConfig
import com.example.ui.components.formatKs
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.DeepPitchSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PitchEmerald
import kotlin.math.roundToLong

private data class SimLegUiState(
    val marketType: String = "goal",
    val lineText: String = "3 +50",
    val pickSide: String = "over",
    val oddsText: String = "2.00",
    val homeScore: Long = 2L,
    val awayScore: Long = 1L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPayoutCommissionTab(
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
    var winCommPct by remember(bettingConfig) { mutableStateOf(bettingConfig.winCommissionPercent.toString()) }
    var winCommBasis by remember(bettingConfig) { mutableStateOf(bettingConfig.winCommissionBasis) }
    var autoSettle by remember(bettingConfig) { mutableStateOf(bettingConfig.autoSettleOrders) }
    var cashOutMargin by remember(bettingConfig) { mutableStateOf(bettingConfig.cashOutMarginPct.toString()) }
    val legMultMap = remember { mutableStateMapOf<Int, String>() }

    LaunchedEffect(bettingConfig) {
        winCommPct = bettingConfig.winCommissionPercent.toString()
        winCommBasis = bettingConfig.winCommissionBasis
        autoSettle = bettingConfig.autoSettleOrders
        cashOutMargin = bettingConfig.cashOutMarginPct.toString()
        legMultMap.clear()
        (1..12).forEach { legs ->
            val v = bettingConfig.parlayMultiplierByLegs[legs.toString()]
            legMultMap[legs] = if (v != null) {
                if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
            } else ""
        }
    }

    // Simulator State
    var simIsParlay by remember { mutableStateOf(false) }
    var simStakeText by remember { mutableStateOf("10000") }
    var simOverrideComm by remember { mutableStateOf<Double?>(null) }

    // Single simulator state
    var singleMarket by remember { mutableStateOf("goal") }
    var singleLine by remember { mutableStateOf("3 +50") }
    var singlePick by remember { mutableStateOf("over") }
    var singleOddsText by remember { mutableStateOf("2.00") }
    var singleHomeScore by remember { mutableLongStateOf(2L) }
    var singleAwayScore by remember { mutableLongStateOf(1L) }

    // Parlay simulator legs (2..5 editable legs)
    val parlayLegs = remember {
        mutableStateListOf(
            SimLegUiState(marketType = "body", lineText = "Home -0+50", pickSide = "home", oddsText = "2.00", homeScore = 2L, awayScore = 1L),
            SimLegUiState(marketType = "goal", lineText = "3=", pickSide = "over", oddsText = "2.00", homeScore = 3L, awayScore = 1L)
        )
    }

    val liveDraftConfig = remember(
        bettingConfig, winCommPct, winCommBasis, autoSettle, cashOutMargin, legMultMap.toMap()
    ) {
        val parsedMults = (1..12).mapNotNull { legs ->
            val m = legMultMap[legs]?.toDoubleOrNull()
            if (m != null && m >= 1.0) legs.toString() to m.coerceIn(1.0, 10000.0) else null
        }.toMap()
        bettingConfig.copy(
            winCommissionPercent = (winCommPct.toDoubleOrNull() ?: bettingConfig.winCommissionPercent).coerceIn(0.0, 50.0),
            winCommissionBasis = winCommBasis,
            autoSettleOrders = autoSettle,
            parlayMultiplierByLegs = parsedMults,
            cashOutMarginPct = (cashOutMargin.toDoubleOrNull() ?: bettingConfig.cashOutMarginPct).coerceIn(0.0, 50.0)
        )
    }

    val simStake = (simStakeText.toLongOrNull() ?: 0L).coerceAtLeast(0L)
    val simResult = remember(
        simIsParlay,
        simStake,
        simOverrideComm,
        singleMarket,
        singleLine,
        singlePick,
        singleOddsText,
        singleHomeScore,
        singleAwayScore,
        parlayLegs.toList(),
        liveDraftConfig
    ) {
        if (!simIsParlay) {
            AutoSettleEngine.simulateSingleBet(
                marketType = singleMarket,
                lineText = singleLine,
                pickSide = singlePick,
                odds = (singleOddsText.toDoubleOrNull() ?: 2.00).coerceIn(1.01, 25.0),
                stakeKs = simStake,
                homeScore = singleHomeScore,
                awayScore = singleAwayScore,
                bettingConfig = liveDraftConfig,
                overrideCommPct = simOverrideComm
            )
        } else {
            val baseSim = AutoSettleEngine.simulateParlayBet(
                legs = parlayLegs.map { leg ->
                    ParlaySimLegInput(
                        marketType = leg.marketType,
                        lineText = leg.lineText,
                        pickSide = leg.pickSide,
                        odds = (leg.oddsText.toDoubleOrNull() ?: 2.00).coerceIn(1.01, 25.0),
                        homeScore = leg.homeScore,
                        awayScore = leg.awayScore
                    )
                },
                stakeKs = simStake,
                bettingConfig = liveDraftConfig,
                overrideCommPct = simOverrideComm
            )
            val explicitMult = if (simOverrideComm == null) {
                liveDraftConfig.parlayMultiplierByLegs[parlayLegs.size.toString()]
            } else null
            if (explicitMult != null && explicitMult >= 1.0 && baseSim.legOutcome == LegOutcome.WON && baseSim.grossReturnKs > simStake) {
                val netRet = (simStake * explicitMult).roundToLong()
                val commKs = (baseSim.grossReturnKs - netRet).coerceAtLeast(0L)
                baseSim.copy(
                    commissionKs = commKs,
                    netReturnKs = netRet,
                    customerNetProfitKs = netRet - simStake,
                    houseProfitLossKs = simStake - netRet,
                    outcomeLabelMm = "မောင်းအောင် (${BettingConfig.formatMultiplierLabel(explicitMult)})"
                )
            } else baseSim
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = ChampionshipGold,
        unfocusedLabelColor = Color(0xFFB4C8BE)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Commission & Payout Settings Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Percent, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "အလျော်အစား & အကောက် (%) စီမံခန့်ခွဲမှု",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "အနိုင်ရအော်ဒါများအတွက် အကောက် %၊ ကောက်ခံပုံနှင့် မောင်းအလိုက် % ကို သတ်မှတ်ပါ",
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = winCommPct,
                            onValueChange = { winCommPct = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Win အကောက် (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("payout_win_comm_input")
                        )
                        OutlinedTextField(
                            value = cashOutMargin,
                            onValueChange = { cashOutMargin = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Cash Out Margin (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("payout_cashout_margin_input")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("0", "3", "5", "10").forEach { preset ->
                            FilterChip(
                                selected = (winCommPct.toDoubleOrNull() ?: -1.0) == preset.toDouble(),
                                onClick = { winCommPct = preset },
                                label = { Text("${preset}%") },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("payout_comm_chip_$preset")
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = winCommBasis == "payout",
                            onClick = { winCommBasis = "payout" },
                            label = { Text("လျော်ကြေးအပြည့်ပေါ်မှ ကောက် (Payout)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("payout_basis_payout_chip")
                        )
                        FilterChip(
                            selected = winCommBasis == "profit",
                            onClick = { winCommBasis = "profit" },
                            label = { Text("အမြတ်ပေါ်မှသာ ကောက် (Profit)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("payout_basis_profit_chip")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ပွဲပြီးလျှင် အလိုအလျောက်ရှင်း (Auto-Settle)", color = Color.White, modifier = Modifier.weight(1f))
                        Switch(
                            checked = autoSettle,
                            onCheckedChange = { autoSettle = it },
                            modifier = Modifier.testTag("payout_auto_settle_switch")
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Text(
                        text = "မြန်မာကြေး & မောင်းကြေး အဆ (1..12 သင်း → …ဆ) သတ်မှတ်ချက်",
                        color = ChampionshipGold,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ရာခိုင်နှုန်းအစား အသင်းအရေအတွက်အလိုက် ပြန်ရမည့် အဆ (ဥပမာ 3သင်း=6.4ဆ, 7သင်း=102.4ဆ) တိုက်ရိုက်သတ်မှတ်ပါ။ မထည့်ထားလျှင် 2x အခြေခံ + Win အကောက်% ဖြင့် တွက်မည်။",
                        color = Color(0xFFB4C8BE),
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                BettingConfig.myanmarStandardTwentyPctMultipliers().forEach { (k, v) ->
                                    legMultMap[k.toInt()] = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
                                }
                            },
                            label = { Text("မြန်မာ စံနှုန်း (1.95 / 3.2 / 6.4 / 102.4ဆ)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("payout_preset_myanmar_mult")
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                BettingConfig.myanmarFullTwoXMultipliers().forEach { (k, v) ->
                                    legMultMap[k.toInt()] = v.toInt().toString()
                                }
                            },
                            label = { Text("2x အပြည့် (2 / 4 / 8 / 128ဆ)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("payout_preset_2x_mult")
                        )
                        FilterChip(
                            selected = legMultMap.values.all { it.isBlank() },
                            onClick = { legMultMap.clear() },
                            label = { Text("Auto (အကောက် %)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("payout_preset_clear_mult")
                        )
                    }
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
                                    modifier = Modifier.weight(1f).testTag("payout_leg_mult_$legs")
                                )
                            }
                        }
                    }
                    val (_, sample1) = liveDraftConfig.resolveNetSlipMultipliers("body_goal", listOf("home" to 2.0))
                    val (_, sample3) = liveDraftConfig.resolveNetSlipMultipliers("parlay", List(3) { "home" to 2.0 })
                    val (_, sample7) = liveDraftConfig.resolveNetSlipMultipliers("parlay", List(7) { "home" to 2.0 })
                    Surface(
                        color = DeepPitchSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Customer မြင်ရမည့် နမူနာ → 1သင်း (1,000): ${formatKs((1000 * sample1).roundToLong())} (${BettingConfig.formatMultiplierLabel(sample1)}) • 3သင်း (500): ${formatKs((500 * sample3).roundToLong())} (${BettingConfig.formatMultiplierLabel(sample3)}) • 7သင်း (500): ${formatKs((500 * sample7).roundToLong())} (${BettingConfig.formatMultiplierLabel(sample7)})",
                            color = Color(0xFF6EE7B7),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Button(
                        onClick = {
                            onSaveBettingConfigFull(
                                liveDraftConfig.winCommissionPercent,
                                liveDraftConfig.winCommissionBasis,
                                liveDraftConfig.autoSettleOrders,
                                bettingConfig.autoAcceptOrders,
                                bettingConfig.minParlayLegs,
                                bettingConfig.maxParlayLegs,
                                bettingConfig.minParlayStakeKs,
                                bettingConfig.maxParlayStakeKs,
                                bettingConfig.maxParlayPayoutKs,
                                bettingConfig.parlayCommissionByLegs,
                                bettingConfig.cashOutEnabled,
                                liveDraftConfig.cashOutMarginPct,
                                liveDraftConfig.parlayMultiplierByLegs
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("payout_save_config_button")
                    ) {
                        Text("အလျော်အစား & မောင်းအဆများ သိမ်းဆည်းမည်", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Interactive Payout & Commission Simulator Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchSurface),
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Calculate, contentDescription = null, tint = PitchEmerald)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "အလျော်အစား တွက်ချက်စမ်းသပ်ခန်း (Simulator)",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "မြန်မာကြေး (3=, 3 +50, 2-50, 0+50) နှင့် အကောက် % ကို လက်တွေ့တွက်ကြည့်ပါ",
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !simIsParlay,
                            onClick = { simIsParlay = false },
                            label = { Text("တစ်ပွဲချင်း (Single)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sim_mode_single")
                        )
                        FilterChip(
                            selected = simIsParlay,
                            onClick = { simIsParlay = true },
                            label = { Text("မောင်း (Parlay)") },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sim_mode_parlay")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = simStakeText,
                            onValueChange = { simStakeText = it.filter { c -> c.isDigit() }.take(9) },
                            label = { Text("ထိုးကြေး (Ks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("sim_stake_input")
                        )
                        if (!simIsParlay) {
                            OutlinedTextField(
                                value = singleOddsText,
                                onValueChange = { singleOddsText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                                label = { Text("Odds (ဆ)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f).testTag("sim_odds_input")
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1_000L, 10_000L, 50_000L, 100_000L).forEach { amt ->
                            FilterChip(
                                selected = simStake == amt,
                                onClick = { simStakeText = amt.toString() },
                                label = { Text(formatKs(amt)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("စမ်းသပ် အကောက် %:", color = Color(0xFFB4C8BE), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = simOverrideComm == null,
                            onClick = { simOverrideComm = null },
                            label = { Text("Config (${liveDraftConfig.resolveCommissionPercent(if (simIsParlay) "parlay" else "body_goal", parlayLegs.size)}%)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        listOf(0.0, 3.0, 5.0, 10.0).forEach { pct ->
                            FilterChip(
                                selected = simOverrideComm == pct,
                                onClick = { simOverrideComm = pct },
                                label = { Text("${pct.toInt()}%") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (!simIsParlay) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("body" to "ဘော်ဒီ Body", "goal" to "ဂိုးပေါင်း Goal", "1x2" to "1x2").forEach { (mk, lbl) ->
                                FilterChip(
                                    selected = singleMarket == mk,
                                    onClick = {
                                        singleMarket = mk
                                        when (mk) {
                                            "body" -> {
                                                singleLine = "Home -0+50"
                                                singlePick = "home"
                                                singleOddsText = "2.00"
                                            }
                                            "goal" -> {
                                                singleLine = "3 +50"
                                                singlePick = "over"
                                                singleOddsText = "2.00"
                                            }
                                            else -> {
                                                singlePick = "w1"
                                                singleOddsText = "2.15"
                                            }
                                        }
                                    },
                                    label = { Text(lbl) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        if (singleMarket != "1x2") {
                            OutlinedTextField(
                                value = singleLine,
                                onValueChange = { singleLine = it },
                                label = { Text(if (singleMarket == "body") "ဘော်ဒီကြေး (ဥပမာ Home -0+50)" else "ဂိုးပေါင်းကြေး (ဥပမာ 3=, 3 +50, 2-50)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("sim_line_input")
                            )
                            val lineValid = if (singleMarket == "goal") AutoSettleEngine.isValidKyayLine(singleLine) else true
                            Text(
                                text = if (!lineValid) {
                                    "ကြေးပုံစံ မမှန်ပါ — 3=, 3 +50, 2-50, 2.5 ကဲ့သို့ ထည့်ပါ"
                                } else if (singleMarket == "goal") {
                                    KyayFormatter.formatGoalLine(singleLine)
                                } else {
                                    "ကြေး: $singleLine"
                                },
                                color = if (!lineValid) AdminCrimson else Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.labelSmall
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val presets = if (singleMarket == "goal") {
                                    listOf("2=", "2+50", "2.5", "3-50", "3=", "3 +50", "3.5")
                                } else {
                                    listOf("Home -0=", "Home -0+50", "Home -0.5", "Home -1-50", "Home -1=", "Away -0+50")
                                }
                                presets.forEach { preset ->
                                    FilterChip(
                                        selected = singleLine.equals(preset, ignoreCase = true),
                                        onClick = { singleLine = preset },
                                        label = { Text(preset.removePrefix("Home -").replace("Away -", "A ")) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        val pickOptions = when (singleMarket) {
                            "body" -> listOf("home" to "အိမ်ရှင် (Home)", "away" to "ဧည့်သည် (Away)")
                            "goal" -> listOf("over" to "ဂိုးပေါ် (Over)", "under" to "ဂိုးအောက် (Under)")
                            else -> listOf("w1" to "W1", "draw" to "သရေ (Draw)", "w2" to "W2")
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pickOptions.forEach { (k, lbl) ->
                                FilterChip(
                                    selected = singlePick == k,
                                    onClick = { singlePick = k },
                                    label = { Text(lbl) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        ScoreStepperRow(
                            homeScore = singleHomeScore,
                            awayScore = singleAwayScore,
                            onHomeChange = { singleHomeScore = it },
                            onAwayChange = { singleAwayScore = it }
                        )
                    } else {
                        parlayLegs.forEachIndexed { idx, leg ->
                            Surface(
                                color = DeepPitchElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("ပွဲ #${idx + 1}", color = ChampionshipGold, fontWeight = FontWeight.Bold)
                                        if (parlayLegs.size > 2) {
                                            OutlinedButton(
                                                onClick = { parlayLegs.removeAt(idx) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("ဖယ်မည်", color = AdminCrimson)
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = leg.lineText,
                                            onValueChange = { parlayLegs[idx] = leg.copy(lineText = it) },
                                            label = { Text("ကြေး") },
                                            singleLine = true,
                                            colors = fieldColors,
                                            modifier = Modifier.weight(1.3f)
                                        )
                                        OutlinedTextField(
                                            value = leg.oddsText,
                                            onValueChange = { parlayLegs[idx] = leg.copy(oddsText = it.filter { c -> c.isDigit() || c == '.' }.take(5)) },
                                            label = { Text("Odds") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = fieldColors,
                                            modifier = Modifier.weight(0.7f)
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("body" to "Body", "goal" to "Goal").forEach { (mk, lbl) ->
                                            FilterChip(
                                                selected = leg.marketType == mk,
                                                onClick = {
                                                    parlayLegs[idx] = leg.copy(
                                                        marketType = mk,
                                                        lineText = if (mk == "goal") "3 +50" else "Home -0+50",
                                                        pickSide = if (mk == "goal") "over" else "home"
                                                    )
                                                },
                                                label = { Text(lbl) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                        val legSides = if (leg.marketType == "goal") {
                                            listOf("over" to "Over", "under" to "Under")
                                        } else {
                                            listOf("home" to "Home", "away" to "Away")
                                        }
                                        legSides.forEach { (sk, slbl) ->
                                            FilterChip(
                                                selected = leg.pickSide == sk,
                                                onClick = { parlayLegs[idx] = leg.copy(pickSide = sk) },
                                                label = { Text(slbl) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    ScoreStepperRow(
                                        homeScore = leg.homeScore,
                                        awayScore = leg.awayScore,
                                        onHomeChange = { parlayLegs[idx] = leg.copy(homeScore = it) },
                                        onAwayChange = { parlayLegs[idx] = leg.copy(awayScore = it) }
                                    )
                                }
                            }
                        }
                        if (parlayLegs.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    parlayLegs.add(
                                        SimLegUiState(
                                            marketType = "goal",
                                            lineText = "2-50",
                                            pickSide = "under",
                                            oddsText = "2.00",
                                            homeScore = 1L,
                                            awayScore = 1L
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("မောင်းပွဲ ထပ်ထည့်မည် (${parlayLegs.size}/5)")
                            }
                        }
                    }

                    // Live Simulation Result Box
                    val badgeColor = when (simResult.legOutcome) {
                        LegOutcome.WON, LegOutcome.HALF_WON -> PitchEmerald
                        LegOutcome.PUSH -> ChampionshipGold
                        else -> AdminCrimson
                    }
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("sim_result_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ရလဒ်: ${simResult.outcomeLabelMm}",
                                color = badgeColor,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            SimSummaryRow("ထိုးကြေး (Stake)", formatKs(simResult.stakeKs), Color.White)
                            SimSummaryRow("မူလပြန်ရငွေ (Gross)", formatKs(simResult.grossReturnKs), Color.White)
                            SimSummaryRow("အကောက်ဖြတ် (Commission)", "-${formatKs(simResult.commissionKs)}", ChampionshipGold)
                            SimSummaryRow("Customer ရရှိငွေ (Net Payout)", formatKs(simResult.netReturnKs), PitchEmerald)
                            SimSummaryRow(
                                "Customer အမြတ်/အရှုံး",
                                "${if (simResult.customerNetProfitKs >= 0) "+" else ""}${formatKs(simResult.customerNetProfitKs)}",
                                if (simResult.customerNetProfitKs >= 0) PitchEmerald else AdminCrimson
                            )
                            SimSummaryRow(
                                "ဒိုင် အမြတ်/အရှုံး (House P/L)",
                                "${if (simResult.houseProfitLossKs >= 0) "+" else ""}${formatKs(simResult.houseProfitLossKs)}",
                                if (simResult.houseProfitLossKs >= 0) ChampionshipGold else AdminCrimson
                            )
                        }
                    }
                }
            }
        }

        // 3. Myanmar Body & Goal Kyay Reference Table
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "မြန်မာကြေး (Body / ဂိုးပေါင်း) ရှင်းလင်းချက်ဇယား",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    listOf(
                        "= (0=)" to "သရေ — အနိုင်ရအသင်း ၁၀၀% နိုင် / သရေကျ ငွေပြန် (Push)",
                        "0 +50" to "သရေဆို ပေးအသင်း ၅၀% နိုင် / စားအသင်း ၅၀% ရှုံး",
                        "1 -50" to "၁ ဂိုးတိတိနိုင်လျှင် ပေးအသင်း ၅၀% ရှုံး / ၂ ဂိုး+ အပြည့်နိုင်",
                        "2 +50" to "စုစုပေါင်း ၂ ဂိုးတိတိ Over ၅၀% နိုင် / ၃ ဂိုး+ Over အပြည့်နိုင်",
                        "3=" to "စုစုပေါင်း ၃ ဂိုးတိတိ ငွေပြန် / ၄ ဂိုး+ Over အပြည့်နိုင်",
                        "3 +50" to "စုစုပေါင်း ၃ ဂိုးတိတိ Over ၅၀% နိုင် / Under ၅၀% ရှုံး",
                        "2.5" to "၃ ဂိုး+ Over ၁၀၀% နိုင် / ၂ ဂိုးနှင့်အောက် Under ၁၀၀% နိုင်"
                    ).forEach { (code, desc) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                color = ChampionshipGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = code,
                                    color = ChampionshipGold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = desc,
                                color = Color(0xFFD6E5DD),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreStepperRow(
    homeScore: Long,
    awayScore: Long,
    onHomeChange: (Long) -> Unit,
    onAwayChange: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SingleScoreStepper(
            label = "အိမ်ရှင်ဂိုး",
            score = homeScore,
            onChange = onHomeChange,
            modifier = Modifier.weight(1f)
        )
        SingleScoreStepper(
            label = "ဧည့်သည်ဂိုး",
            score = awayScore,
            onChange = onAwayChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SingleScoreStepper(
    label: String,
    score: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onChange((score - 1L).coerceAtLeast(0L)) },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "$label လျှော့", tint = Color.White)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, color = Color(0xFFB4C8BE), style = MaterialTheme.typography.labelSmall)
                Text(
                    text = score.toString(),
                    color = ChampionshipGold,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            OutlinedButton(
                onClick = { onChange((score + 1L).coerceAtMost(20L)) },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "$label တိုး", tint = Color.White)
            }
        }
    }
}

@Composable
private fun SimSummaryRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFD6E5DD), style = MaterialTheme.typography.bodySmall)
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
