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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.MiniGameControlConfig
import com.example.data.model.MiniGameRound
import com.example.data.model.UserAccount
import com.example.ui.components.HideBarSectionHeader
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

private val ANIMAL_QUOTA_ENTRIES = listOf(
    "deer" to "သမင် (Deer)",
    "tiger" to "ကျား (Tiger)",
    "elephant" to "ဆင် (Elephant)",
    "rooster" to "ကြက် (Rooster)",
    "prawn" to "ပုစွန် (Prawn)",
    "fish" to "ငါး (Fish)"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMiniGameControlTab(
    config: MiniGameControlConfig,
    rounds: List<MiniGameRound>,
    users: List<UserAccount>,
    busy: Boolean,
    onSaveConfig: (MiniGameControlConfig) -> Unit,
    onSetCustomerDirective: (userId: String, customerName: String, directive: String) -> Unit
) {
    var globalDirective by remember { mutableStateOf(config.globalDirective) }
    var stealthHouseWinPct by remember { mutableIntStateOf(config.stealthHouseWinPct.coerceIn(50, 95)) }
    var diceStdMult by remember { mutableStateOf(config.diceStandardMult.toString()) }
    var diceTripleMult by remember { mutableStateOf(config.diceTripleMult.toString()) }
    var diceExactMult by remember { mutableStateOf(config.diceExactMult.toString()) }
    var sixAnimalsMult by remember { mutableStateOf(config.sixAnimalsMult.toString()) }
    var dragonTigerMult by remember { mutableStateOf(config.dragonTigerMult.toString()) }
    var luckyWheelMult by remember { mutableStateOf(config.luckyWheelMult.toString()) }

    var allowedTotals by remember { mutableStateOf(config.diceAllowedTotals.toSet()) }
    var maxBig by remember { mutableStateOf(config.diceMaxBigPerDay.toString()) }
    var maxSmall by remember { mutableStateOf(config.diceMaxSmallPerDay.toString()) }
    var maxOdd by remember { mutableStateOf(config.diceMaxOddPerDay.toString()) }
    var maxEven by remember { mutableStateOf(config.diceMaxEvenPerDay.toString()) }

    val totalQuotas = remember { mutableStateMapOf<String, Long>() }
    var selectedQuotaSum by remember { mutableIntStateOf(11) }
    var selectedQuotaCap by remember { mutableStateOf("5") }

    val animalQuotaInputs = remember { mutableStateMapOf<String, String>() }

    var showDiceQuotaSection by remember { mutableStateOf(true) }
    var showAnimalQuotaSection by remember { mutableStateOf(true) }
    var showUserDirectivesSection by remember { mutableStateOf(true) }
    var showRecentRoundsSection by remember { mutableStateOf(true) }
    var customerSearch by remember { mutableStateOf("") }

    LaunchedEffect(config) {
        globalDirective = config.globalDirective
        stealthHouseWinPct = config.stealthHouseWinPct.coerceIn(50, 95)
        diceStdMult = config.diceStandardMult.toString()
        diceTripleMult = config.diceTripleMult.toString()
        diceExactMult = config.diceExactMult.toString()
        sixAnimalsMult = config.sixAnimalsMult.toString()
        dragonTigerMult = config.dragonTigerMult.toString()
        luckyWheelMult = config.luckyWheelMult.toString()
        allowedTotals = config.diceAllowedTotals.toSet()
        maxBig = config.diceMaxBigPerDay.toString()
        maxSmall = config.diceMaxSmallPerDay.toString()
        maxOdd = config.diceMaxOddPerDay.toString()
        maxEven = config.diceMaxEvenPerDay.toString()
        totalQuotas.clear()
        totalQuotas.putAll(config.diceTotalDailyQuotas)
        animalQuotaInputs.clear()
        ANIMAL_QUOTA_ENTRIES.forEach { (key, _) ->
            animalQuotaInputs[key] = (config.animalDailyQuotas[key] ?: 0L).toString()
        }
    }

    val filteredUsers = remember(users, customerSearch) {
        val q = customerSearch.trim().lowercase()
        if (q.isBlank()) users else users.filter {
            it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
        }
    }

    fun buildAndSaveConfig() {
        val parsedAnimalQuotas = ANIMAL_QUOTA_ENTRIES.mapNotNull { (key, _) ->
            val v = (animalQuotaInputs[key]?.toLongOrNull() ?: 0L).coerceAtLeast(0L)
            if (v > 0L) key to v else null
        }.toMap()
        onSaveConfig(
            config.copy(
                diceStandardMult = (diceStdMult.toDoubleOrNull() ?: config.diceStandardMult).coerceIn(1.1, 50.0),
                diceTripleMult = (diceTripleMult.toDoubleOrNull() ?: config.diceTripleMult).coerceIn(1.1, 100.0),
                diceExactMult = (diceExactMult.toDoubleOrNull() ?: config.diceExactMult).coerceIn(1.1, 100.0),
                sixAnimalsMult = (sixAnimalsMult.toDoubleOrNull() ?: config.sixAnimalsMult).coerceIn(1.1, 30.0),
                dragonTigerMult = (dragonTigerMult.toDoubleOrNull() ?: config.dragonTigerMult).coerceIn(1.1, 50.0),
                luckyWheelMult = (luckyWheelMult.toDoubleOrNull() ?: config.luckyWheelMult).coerceIn(1.1, 50.0),
                diceAllowedTotals = allowedTotals.sorted(),
                diceMaxBigPerDay = (maxBig.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                diceMaxSmallPerDay = (maxSmall.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                diceMaxOddPerDay = (maxOdd.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                diceMaxEvenPerDay = (maxEven.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                diceTotalDailyQuotas = totalQuotas.filterValues { it > 0L }.toMap(),
                animalDailyQuotas = parsedAnimalQuotas,
                globalDirective = globalDirective,
                stealthHouseWinPct = stealthHouseWinPct.coerceIn(50, 95)
            )
        )
    }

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
                        Icon(Icons.Default.Casino, contentDescription = null, tint = ChampionshipGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "ဂိမ်းခန်း အဆနှင့် ထိန်းချုပ်မှု (Dice, 6 Animals, Dragon Tiger & Wheel)",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text("ပင်မရလဒ် ထိန်းချုပ်မှု (Global Directive):", color = Color.White, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "auto" to "ပုံမှန် (Auto)",
                            "stealth_house" to "ဒိုင်အနိုင် (Stealth Auto)",
                            "force_win" to "အနိုင်ပေး (Win)",
                            "force_loss" to "အရှုံးပေး (Loss)"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = globalDirective == key,
                                onClick = { globalDirective = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("mini_game_global_dir_$key")
                            )
                        }
                    }

                    Surface(
                        color = DeepPitchSurface,
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ဒိုင်အနိုင်နှုန်း (Stealth House Edge): $stealthHouseWinPct%",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ကစားသမား သတိမထားမိစေဘဲ ကပ်ရှုံး/သဘာဝကျသော ရလဒ်များဖြင့် ဒိုင်အသာစီးရစေသည် (လောင်းကြေးကြီး/နိုင်ကြိမ်များလျှင် အလိုအလျောက် ထိန်းပေးသည်)",
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(65, 75, 78, 85, 90).forEach { pct ->
                                    FilterChip(
                                        selected = stealthHouseWinPct == pct,
                                        onClick = { stealthHouseWinPct = pct },
                                        label = { Text("$pct%") },
                                        modifier = Modifier.testTag("stealth_house_pct_$pct")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = diceStdMult,
                            onValueChange = { diceStdMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("ကြီး/သေး/စုံ/မ အဆ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("dice_std_mult_input")
                        )
                        OutlinedTextField(
                            value = diceTripleMult,
                            onValueChange = { diceTripleMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("၃လုံးတူ (Triple) အဆ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("dice_triple_mult_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = diceExactMult,
                            onValueChange = { diceExactMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("ပေါင်းလဒ်တိကျ (Exact)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("dice_exact_mult_input")
                        )
                        OutlinedTextField(
                            value = sixAnimalsMult,
                            onValueChange = { sixAnimalsMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("၆ကောင်ဂျင် အဆ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("six_animals_mult_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dragonTigerMult,
                            onValueChange = { dragonTigerMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("နဂါး vs ကျား အဆ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("dragon_tiger_mult_input")
                        )
                        OutlinedTextField(
                            value = luckyWheelMult,
                            onValueChange = { luckyWheelMult = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("ကံစမ်းဘီး အခြေခံအဆ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("lucky_wheel_mult_input")
                        )
                    }

                    Button(
                        onClick = { buildAndSaveConfig() },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                        modifier = Modifier.fillMaxWidth().testTag("save_mini_game_control_top_button")
                    ) {
                        Text("အဆနှင့် ထိန်းချုပ်မှု သိမ်းဆည်းမည်", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showDiceQuotaSection = !showDiceQuotaSection },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "အံစာတုံး နေ့စဉ် နံပါတ်/စုံမ/ကြီးသေး ကန့်သတ်ချက်",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showDiceQuotaSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle dice quotas",
                            tint = ChampionshipGold
                        )
                    }

                    if (showDiceQuotaSection) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (allowedTotals.isEmpty()) "ခွင့်ပြုပေါင်းလဒ်: အားလုံး (3-18)"
                                else "ခွင့်ပြုပေါင်းလဒ်: ${allowedTotals.sorted().joinToString(", ")}",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (allowedTotals.isNotEmpty()) {
                                TextButton(onClick = { allowedTotals = emptySet() }) {
                                    Text("အားလုံးဖွင့်", color = ChampionshipGold)
                                }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (3..18).forEach { sumVal ->
                                val selected = allowedTotals.contains(sumVal)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        allowedTotals = if (selected) allowedTotals - sumVal else allowedTotals + sumVal
                                    },
                                    label = { Text("$sumVal") }
                                )
                            }
                        }

                        Text("တစ်နေ့ အများဆုံးကျနိုင်ကြိမ် (0 = အကန့်အသတ်မရှိ):", color = Color(0xFFB4C8BE), style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = maxBig,
                                onValueChange = { maxBig = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("အကြီး (11-17)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxSmall,
                                onValueChange = { maxSmall = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("အသေး (4-10)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = maxOdd,
                                onValueChange = { maxOdd = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("မ (Odd)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxEven,
                                onValueChange = { maxEven = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("စုံ (Even)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Text("နံပါတ်အလိုက် (Sum 3..18) နေ့စဉ် ကျနိုင်ကြိမ် သတ်မှတ်ရန်:", color = ChampionshipGold, style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (3..18).forEach { s ->
                                FilterChip(
                                    selected = selectedQuotaSum == s,
                                    onClick = { selectedQuotaSum = s },
                                    label = { Text("$s") }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = selectedQuotaCap,
                                onValueChange = { selectedQuotaCap = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("Sum $selectedQuotaSum အကြိမ်") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val cap = selectedQuotaCap.toLongOrNull() ?: 0L
                                    if (cap > 0L) totalQuotas["$selectedQuotaSum"] = cap
                                    else totalQuotas.remove("$selectedQuotaSum")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark)
                            ) {
                                Text("ထည့်မည်")
                            }
                        }

                        if (totalQuotas.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                totalQuotas.entries.sortedBy { it.key.toIntOrNull() ?: 0 }.forEach { (sumKey, cap) ->
                                    Surface(
                                        color = DeepPitchSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
                                        modifier = Modifier.clickable { totalQuotas.remove(sumKey) }
                                    ) {
                                        Text(
                                            text = "Sum $sumKey: ${cap}x ×",
                                            color = ChampionshipGold,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showAnimalQuotaSection = !showAnimalQuotaSection },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "၆ကောင်ဂျင် တစ်ကောင်ချင်း နေ့စဉ် ကျနိုင်ကြိမ် (0 = Unlimited)",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (showAnimalQuotaSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle 6 animals quotas",
                            tint = ChampionshipGold
                        )
                    }

                    if (showAnimalQuotaSection) {
                        ANIMAL_QUOTA_ENTRIES.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (key, label) ->
                                    OutlinedTextField(
                                        value = animalQuotaInputs[key] ?: "0",
                                        onValueChange = { v ->
                                            animalQuotaInputs[key] = v.filter { c -> c.isDigit() }.take(4)
                                        },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { buildAndSaveConfig() },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                            modifier = Modifier.fillMaxWidth().testTag("save_mini_game_control_all_button")
                        ) {
                            Text("ဂိမ်းခန်း ကန့်သတ်ချက်အားလုံး သိမ်းဆည်းမည်", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            HideBarSectionHeader(
                title = "Customer တစ်ဦးချင်း ဂိမ်းထိန်းချုပ်မှု ဇယား",
                countBadge = "${users.size} ဦး",
                isVisible = showUserDirectivesSection,
                onToggle = { showUserDirectivesSection = !showUserDirectivesSection },
                testTag = "hide_bar_minigame_user_directives"
            )
            if (showUserDirectivesSection) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = customerSearch,
                    onValueChange = { customerSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ChampionshipGold) },
                    label = { Text("Customer ရှာရန်") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showUserDirectivesSection) {
            items(filteredUsers.take(30), key = { it.userId }) { user ->
                val currentDir = config.userDirectives[user.userId] ?: "auto"
                val custName = user.displayName.ifBlank { "Member" }
                Card(colors = CardDefaults.cardColors(containerColor = PearlCard), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = PitchEmeraldDark)
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(custName, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (user.email.isNotBlank()) {
                                        Text(user.email, color = InkMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Text(formatKs(user.balanceKs), color = PitchEmeraldDark, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                "auto" to "Auto",
                                "stealth_house" to "ဒိုင်သာ",
                                "force_win" to "Win",
                                "force_loss" to "Loss"
                            ).forEach { (dirKey, lbl) ->
                                FilterChip(
                                    selected = currentDir == dirKey,
                                    onClick = { onSetCustomerDirective(user.userId, custName, dirKey) },
                                    label = { Text(lbl, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("user_dir_${user.userId}_$dirKey")
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Spacer(Modifier.height(4.dp))
            HideBarSectionHeader(
                title = "လတ်တလော ဂိမ်းကစားမှု မှတ်တမ်းဇယား",
                countBadge = "${rounds.size} ကြိမ်",
                isVisible = showRecentRoundsSection,
                onToggle = { showRecentRoundsSection = !showRecentRoundsSection },
                testTag = "hide_bar_minigame_recent_rounds"
            )
        }

        if (showRecentRoundsSection) {
            if (rounds.isEmpty()) {
                item {
                    Text("ဂိမ်းကစားမှု မှတ်တမ်း မရှိသေးပါ", color = Color(0xFFB4C8BE))
                }
            } else {
                items(rounds.take(25), key = { it.id }) { round ->
                    val isWin = round.payoutKs > 0L
                    val custName = round.customerName.ifBlank { "Member" }
                    Card(colors = CardDefaults.cardColors(containerColor = PearlCard), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val gameLabel = when (round.gameType) {
                                    "dice" -> "အံစာတုံး"
                                    "six_animals" -> "၆ကောင်ဂျင်"
                                    "dragon_tiger" -> "နဂါး vs ကျား"
                                    "lucky_wheel" -> "ကံစမ်းဘီး"
                                    else -> round.gameType
                                }
                                Text(
                                    text = "$custName • $gameLabel",
                                    color = InkDark,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (isWin) "+${formatKs(round.payoutKs)}" else "-${formatKs(round.stakeKs)}",
                                    color = if (isWin) PitchEmeraldDark else AdminCrimson,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("ရွေးချယ်: ${round.betLabel} -> ရလဒ်: ${round.outcomeLabel}", color = InkDark, style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ထိုး: ${formatKs(round.stakeKs)} • ${formatTimestamp(round.createdAt)}", color = InkMuted, style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    TextButton(onClick = { onSetCustomerDirective(round.userId, custName, "stealth_house") }) {
                                        Text("ဒိုင်သာ", color = Color(0xFFB45309), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = { onSetCustomerDirective(round.userId, custName, "force_win") }) {
                                        Text("Win ပေး", color = PitchEmeraldDark, style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onSetCustomerDirective(round.userId, custName, "force_loss") }) {
                                        Text("Loss ပေး", color = AdminCrimson, style = MaterialTheme.typography.labelSmall)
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
