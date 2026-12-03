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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import com.example.data.betting.SettlementCalculator
import com.example.data.model.AdminInvite
import com.example.data.model.AdminMember
import com.example.data.model.AdminPermissions
import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.LedgerTransaction
import com.example.data.model.LotteryDraw
import com.example.data.model.SportMatch
import com.example.data.model.UserAccount
import com.example.data.model.WalletRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.platform.LocalContext
import com.example.data.betting.AutoSettleEngine
import com.example.data.betting.KyayFormatter
import com.example.data.util.MyanmarTimeUtil
import com.example.ui.components.FullScreenReceiptDialog
import com.example.ui.components.OnlineStatusDot
import com.example.ui.components.OrderSlipCard
import com.example.ui.components.ReceiptImageThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.encodeUriToReceiptBase64
import com.example.ui.components.formatKs
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchBg
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.DeepPitchSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PitchEmeraldDark

@Composable
fun AddMatchDialog(
    boardMode: String = "standard",
    initialMatchDate: String = MyanmarTimeUtil.todayIsoDate(),
    onDismiss: () -> Unit,
    onSave: (
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        oneExpressKyay: String,
        fiveFiveFiveKyay: String,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?
    ) -> Unit,
    onSaveWithDate: ((
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        oneExpressKyay: String,
        fiveFiveFiveKyay: String,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String
    ) -> Unit)? = null
) {
    val todayIso = remember { MyanmarTimeUtil.todayIsoDate() }
    val tomorrowIso = remember { MyanmarTimeUtil.formatMatchDateIso(MyanmarTimeUtil.nowMs() + 86_400_000L) }
    var matchDate by remember(initialMatchDate) {
        mutableStateOf(initialMatchDate.ifBlank { todayIso })
    }
    var league by remember { mutableStateOf("English Premier League") }
    var home by remember { mutableStateOf("") }
    var away by remember { mutableStateOf("") }
    var kickoff by remember { mutableStateOf("Tonight 21:00") }
    var handicap by remember { mutableStateOf("Home -0.5") }
    var goalLine by remember { mutableStateOf("2.5") }
    var bodyOdds by remember { mutableStateOf("2.00") }
    var goalOdds by remember { mutableStateOf("2.00") }
    var win1Odds by remember { mutableStateOf("1.95") }
    var drawOdds by remember { mutableStateOf("3.45") }
    var win2Odds by remember { mutableStateOf("3.70") }
    var overOdds by remember { mutableStateOf("1.90") }
    var underOdds by remember { mutableStateOf("1.90") }
    var oneExpKyay by remember {
        mutableStateOf(
            if (boardMode == "one_express") KyayFormatter.formatOneExpressKyay("Home -0.5", "2.5") else ""
        )
    }
    var fffKyay by remember {
        mutableStateOf(
            if (boardMode == "five_five_five") KyayFormatter.formatFiveFiveFiveKyay("Home -0.5", "2.5") else ""
        )
    }

    var lastAutoOneExp by remember {
        mutableStateOf(KyayFormatter.formatOneExpressKyay("Home -0.5", "2.5", 2.00, 2.00))
    }
    var lastAutoFff by remember {
        mutableStateOf(KyayFormatter.formatFiveFiveFiveKyay("Home -0.5", "2.5", 2.00, 2.00))
    }
    fun syncKyayLabels(
        nextH: String = handicap,
        nextG: String = goalLine,
        nextBO: Double = bodyOdds.toDoubleOrNull() ?: 2.00,
        nextGO: Double = goalOdds.toDoubleOrNull() ?: 2.00
    ) {
        val nextOne = KyayFormatter.formatOneExpressKyay(nextH, nextG, nextBO, nextGO)
        if (boardMode == "one_express" && (oneExpKyay.isBlank() || oneExpKyay == lastAutoOneExp)) {
            oneExpKyay = nextOne
        }
        lastAutoOneExp = nextOne
        val nextFff = KyayFormatter.formatFiveFiveFiveKyay(nextH, nextG, nextBO, nextGO)
        if (boardMode == "five_five_five" && (fffKyay.isBlank() || fffKyay == lastAutoFff)) {
            fffKyay = nextFff
        }
        lastAutoFff = nextFff
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when (boardMode) {
                    "one_express" -> "1xBET ပွဲစဉ်အသစ် ထည့်ရန်"
                    "five_five_five" -> "555 Mix ပွဲစဉ်အသစ် ထည့်ရန်"
                    else -> "ပွဲစဉ်အသစ် ထည့်သွင်းရန်"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = matchDate == todayIso,
                        onClick = { matchDate = todayIso },
                        label = { Text("ယနေ့") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = matchDate == tomorrowIso,
                        onClick = { matchDate = tomorrowIso },
                        label = { Text("မနက်ဖြန်") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                OutlinedTextField(
                    value = matchDate,
                    onValueChange = { matchDate = it.take(10) },
                    label = { Text("ပွဲကန်မည့်ရက် (YYYY-MM-DD)") },
                    singleLine = true
                )
                OutlinedTextField(value = league, onValueChange = { league = it }, label = { Text("လိဂ်") }, singleLine = true)
                OutlinedTextField(value = home, onValueChange = { home = it }, label = { Text("အိမ်ရှင် အသင်း") }, singleLine = true)
                OutlinedTextField(value = away, onValueChange = { away = it }, label = { Text("ဧည့်သည် အသင်း") }, singleLine = true)
                OutlinedTextField(value = kickoff, onValueChange = { kickoff = it }, label = { Text("ကန်ချိန်") }, singleLine = true)
                OutlinedTextField(
                    value = handicap,
                    onValueChange = {
                        handicap = it
                        syncKyayLabels(nextH = it)
                    },
                    label = { Text("ဘော်ဒီ ကြေး (ဥပမာ Home -0+50)") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_handicap_input")
                )
                MyanmarBodyKyayQuickSelector(
                    handicapLine = handicap,
                    homeTeam = home,
                    awayTeam = away,
                    onSelectHandicap = { next ->
                        handicap = next
                        syncKyayLabels(nextH = next)
                    }
                )
                OutlinedTextField(
                    value = goalLine,
                    onValueChange = {
                        goalLine = it
                        syncKyayLabels(nextG = it)
                    },
                    label = { Text("ဂိုးပေါင်း (ဥပမာ 3=, 3 +50, 2-50, 2.5)") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_goal_line_input")
                )
                MyanmarGoalKyayQuickSelector(
                    goalLine = goalLine,
                    onSelectGoalLine = { next ->
                        goalLine = next
                        syncKyayLabels(nextG = next)
                    }
                )
                if (boardMode == "one_express") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = win1Odds,
                            onValueChange = { win1Odds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("W1") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = drawOdds,
                            onValueChange = { drawOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("သရေ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = win2Odds,
                            onValueChange = { win2Odds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("W2") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = overOdds,
                            onValueChange = { overOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("ဂိုးပေါ် Odds") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = underOdds,
                            onValueChange = { underOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("ဂိုးအောက် Odds") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = oneExpKyay,
                        onValueChange = { oneExpKyay = it },
                        label = { Text("1xBET ကြေး Label") },
                        singleLine = true
                    )
                }
                if (boardMode == "five_five_five") {
                    OutlinedTextField(
                        value = fffKyay,
                        onValueChange = { fffKyay = it },
                        label = { Text("555 Mix ကြေး Label") },
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bodyOdds,
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() || c == '.' }
                            bodyOdds = filtered
                            syncKyayLabels(nextBO = filtered.toDoubleOrNull() ?: 2.00)
                        },
                        label = { Text("Body Odds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalOdds,
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() || c == '.' }
                            goalOdds = filtered
                            syncKyayLabels(nextGO = filtered.toDoubleOrNull() ?: 2.00)
                        },
                        label = { Text("Goal Odds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val xBetSpec = if (boardMode == "one_express") {
                        com.example.data.model.OneXBetOddsSpec(
                            win1Odds = win1Odds.toDoubleOrNull() ?: 1.95,
                            drawOdds = drawOdds.toDoubleOrNull() ?: 3.45,
                            win2Odds = win2Odds.toDoubleOrNull() ?: 3.70,
                            overOdds = overOdds.toDoubleOrNull() ?: 1.90,
                            underOdds = underOdds.toDoubleOrNull() ?: 1.90
                        )
                    } else null
                    if (onSaveWithDate != null) {
                        onSaveWithDate(
                            league,
                            home,
                            away,
                            kickoff,
                            handicap,
                            goalLine,
                            bodyOdds.toDoubleOrNull() ?: 2.00,
                            goalOdds.toDoubleOrNull() ?: 2.00,
                            oneExpKyay,
                            fffKyay,
                            xBetSpec,
                            matchDate.trim()
                        )
                    } else {
                        onSave(
                            league,
                            home,
                            away,
                            kickoff,
                            handicap,
                            goalLine,
                            bodyOdds.toDoubleOrNull() ?: 2.00,
                            goalOdds.toDoubleOrNull() ?: 2.00,
                            oneExpKyay,
                            fffKyay,
                            xBetSpec
                        )
                    }
                },
                enabled = league.isNotBlank() && home.isNotBlank() && away.isNotBlank()
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@Composable
fun EditMatchResultDialog(
    match: SportMatch,
    boardMode: String = match.boardSource,
    onDismiss: () -> Unit,
    onUpdate: (
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        status: String,
        homeScore: Long,
        awayScore: Long,
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?
    ) -> Unit,
    onRequestDelete: () -> Unit,
    onUpdateWithDate: ((
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        status: String,
        homeScore: Long,
        awayScore: Long,
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String
    ) -> Unit)? = null,
    autoPublishOnOddsEdit: Boolean = true,
    onUpdateWithDateAndVisibility: ((
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        status: String,
        homeScore: Long,
        awayScore: Long,
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String,
        visibility: String
    ) -> Unit)? = null
) {
    val todayIso = remember { MyanmarTimeUtil.todayIsoDate() }
    val tomorrowIso = remember { MyanmarTimeUtil.formatMatchDateIso(MyanmarTimeUtil.nowMs() + 86_400_000L) }
    var matchDate by remember(match.id) { mutableStateOf(match.matchDate.ifBlank { todayIso }) }
    var league by remember(match.id) { mutableStateOf(match.league) }
    var homeTeam by remember(match.id) { mutableStateOf(match.homeTeam) }
    var awayTeam by remember(match.id) { mutableStateOf(match.awayTeam) }
    var kickoffLabel by remember(match.id) { mutableStateOf(match.kickoffLabel) }
    var handicapLine by remember(match.id) { mutableStateOf(match.handicapLine) }
    var goalLine by remember(match.id) { mutableStateOf(match.goalLine) }
    var bodyOdds by remember(match.id) { mutableStateOf(match.bodyOdds.toString()) }
    var goalOdds by remember(match.id) { mutableStateOf(match.goalOdds.toString()) }
    var win1Odds by remember(match.id) { mutableStateOf(KyayFormatter.formatOneXBetOdds(match.win1Odds)) }
    var drawOdds by remember(match.id) { mutableStateOf(KyayFormatter.formatOneXBetOdds(match.drawOdds)) }
    var win2Odds by remember(match.id) { mutableStateOf(KyayFormatter.formatOneXBetOdds(match.win2Odds)) }
    var overOdds by remember(match.id) { mutableStateOf(KyayFormatter.formatOneXBetOdds(match.overOdds)) }
    var underOdds by remember(match.id) { mutableStateOf(KyayFormatter.formatOneXBetOdds(match.underOdds)) }
    var status by remember(match.id) { mutableStateOf(match.status) }
    var homeScore by remember(match.id) { mutableStateOf(match.homeScore.toString()) }
    var awayScore by remember(match.id) { mutableStateOf(match.awayScore.toString()) }
    var oneExpKyay by remember(match.id) { mutableStateOf(match.oneExpressKyay) }
    var fffKyay by remember(match.id) { mutableStateOf(match.fiveFiveFiveKyay) }
    var isPublicVisibility by remember(match.id, autoPublishOnOddsEdit) {
        mutableStateOf(
            when {
                match.visibility == "hidden" -> autoPublishOnOddsEdit
                match.status == "closed" -> autoPublishOnOddsEdit
                else -> true
            }
        )
    }
    val isOneExpress = boardMode == "one_express" || match.boardSource == "one_express"
    var lastAutoOneExp by remember(match.id) {
        mutableStateOf(KyayFormatter.formatOneExpressKyay(match.handicapLine, match.goalLine, match.bodyOdds, match.goalOdds))
    }
    var lastAutoFff by remember(match.id) {
        mutableStateOf(KyayFormatter.formatFiveFiveFiveKyay(match.handicapLine, match.goalLine, match.bodyOdds, match.goalOdds))
    }
    fun syncEditKyayLabels(
        nextH: String = handicapLine,
        nextG: String = goalLine,
        nextBO: Double = bodyOdds.toDoubleOrNull() ?: match.bodyOdds,
        nextGO: Double = goalOdds.toDoubleOrNull() ?: match.goalOdds
    ) {
        val nextOne = KyayFormatter.formatOneExpressKyay(nextH, nextG, nextBO, nextGO)
        if (isOneExpress && (oneExpKyay.isBlank() || oneExpKyay == lastAutoOneExp)) {
            oneExpKyay = nextOne
        }
        lastAutoOneExp = nextOne
        val nextFff = KyayFormatter.formatFiveFiveFiveKyay(nextH, nextG, nextBO, nextGO)
        if ((boardMode == "five_five_five" || match.boardSource == "five_five_five") && (fffKyay.isBlank() || fffKyay == lastAutoFff)) {
            fffKyay = nextFff
        }
        lastAutoFff = nextFff
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ပွဲစဉ် ပြင်ဆင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("open" to "ဖွင့်", "closed" to "ပိတ်", "finished" to "ပြီးဆုံး").forEach { (st, label) ->
                        FilterChip(
                            selected = status == st,
                            onClick = {
                                status = st
                                if (st == "open") {
                                    isPublicVisibility = true
                                } else if (st == "closed") {
                                    isPublicVisibility = false
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Customer ထံ ဖွင့်ပြမည် (Public)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isPublicVisibility) {
                                "သိမ်းဆည်းပြီးသည်နှင့် Customer ဘက်တွင် ဖွင့်ပြမည်"
                            } else {
                                "Customer များထံ ပိတ်/ဝှက်ထားမည် (အဖွင့်ခလုပ်နှိပ်မှ ပြမည်)"
                            },
                            color = Color(0xFF64748B),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = isPublicVisibility,
                        onCheckedChange = { checked ->
                            isPublicVisibility = checked
                            if (status != "finished") {
                                status = if (checked) "open" else "closed"
                            }
                        },
                        modifier = Modifier.testTag("dialog_match_visibility_switch")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = homeScore,
                        onValueChange = { homeScore = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("အိမ်ရှင် ဂိုး") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = awayScore,
                        onValueChange = { awayScore = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("ဧည့်သည် ဂိုး") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = matchDate == todayIso,
                        onClick = { matchDate = todayIso },
                        label = { Text("ယနေ့") }
                    )
                    FilterChip(
                        selected = matchDate == tomorrowIso,
                        onClick = { matchDate = tomorrowIso },
                        label = { Text("မနက်ဖြန်") }
                    )
                }
                OutlinedTextField(
                    value = matchDate,
                    onValueChange = { matchDate = it.take(10) },
                    label = { Text("ပွဲကန်မည့်ရက် (YYYY-MM-DD)") },
                    singleLine = true
                )
                OutlinedTextField(value = league, onValueChange = { league = it }, label = { Text("လိဂ်") }, singleLine = true)
                OutlinedTextField(value = homeTeam, onValueChange = { homeTeam = it }, label = { Text("အိမ်ရှင် အသင်း") }, singleLine = true)
                OutlinedTextField(value = awayTeam, onValueChange = { awayTeam = it }, label = { Text("ဧည့်သည် အသင်း") }, singleLine = true)
                OutlinedTextField(value = kickoffLabel, onValueChange = { kickoffLabel = it }, label = { Text("ကန်ချိန်") }, singleLine = true)
                OutlinedTextField(
                    value = handicapLine,
                    onValueChange = {
                        handicapLine = it
                        syncEditKyayLabels(nextH = it)
                    },
                    label = { Text("ဘော်ဒီ ကြေး (ဥပမာ Home -0+50)") },
                    singleLine = true,
                    modifier = Modifier.testTag("edit_dialog_handicap_input")
                )
                MyanmarBodyKyayQuickSelector(
                    handicapLine = handicapLine,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    onSelectHandicap = { next ->
                        handicapLine = next
                        syncEditKyayLabels(nextH = next)
                    }
                )
                OutlinedTextField(
                    value = goalLine,
                    onValueChange = {
                        goalLine = it
                        syncEditKyayLabels(nextG = it)
                    },
                    label = { Text("ဂိုးပေါင်း (ဥပမာ 3=, 3 +50, 2-50, 2.5)") },
                    singleLine = true,
                    modifier = Modifier.testTag("edit_dialog_goal_line_input")
                )
                MyanmarGoalKyayQuickSelector(
                    goalLine = goalLine,
                    onSelectGoalLine = { next ->
                        goalLine = next
                        syncEditKyayLabels(nextG = next)
                    }
                )
                if (isOneExpress) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = win1Odds,
                            onValueChange = { win1Odds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("W1") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = drawOdds,
                            onValueChange = { drawOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("သရေ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = win2Odds,
                            onValueChange = { win2Odds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("W2") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = overOdds,
                            onValueChange = { overOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("ဂိုးပေါ် Odds") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = underOdds,
                            onValueChange = { underOdds = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("ဂိုးအောက် Odds") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = oneExpKyay,
                        onValueChange = { oneExpKyay = it },
                        label = { Text("1xBET ကြေး Label") },
                        singleLine = true
                    )
                }
                if (boardMode == "five_five_five" || match.boardSource == "five_five_five") {
                    OutlinedTextField(
                        value = fffKyay,
                        onValueChange = { fffKyay = it },
                        label = { Text("555 Mix ကြေး Label") },
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bodyOdds,
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() || c == '.' }
                            bodyOdds = filtered
                            syncEditKyayLabels(nextBO = filtered.toDoubleOrNull() ?: match.bodyOdds)
                        },
                        label = { Text("Body Odds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalOdds,
                        onValueChange = {
                            val filtered = it.filter { c -> c.isDigit() || c == '.' }
                            goalOdds = filtered
                            syncEditKyayLabels(nextGO = filtered.toDoubleOrNull() ?: match.goalOdds)
                        },
                        label = { Text("Goal Odds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                TextButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("dialog_delete_match_button")
                ) {
                    Text("ဤပွဲစဉ်ကို ဖျက်မည်", color = AdminCrimson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val xBetSpec = if (isOneExpress) {
                        com.example.data.model.OneXBetOddsSpec(
                            win1Odds = win1Odds.toDoubleOrNull() ?: match.win1Odds,
                            drawOdds = drawOdds.toDoubleOrNull() ?: match.drawOdds,
                            win2Odds = win2Odds.toDoubleOrNull() ?: match.win2Odds,
                            overOdds = overOdds.toDoubleOrNull() ?: match.overOdds,
                            underOdds = underOdds.toDoubleOrNull() ?: match.underOdds
                        )
                    } else null
                    val nextVis = if (isPublicVisibility) "public" else "hidden"
                    if (onUpdateWithDateAndVisibility != null) {
                        onUpdateWithDateAndVisibility(
                            league,
                            homeTeam,
                            awayTeam,
                            kickoffLabel,
                            handicapLine,
                            goalLine,
                            bodyOdds.toDoubleOrNull() ?: match.bodyOdds,
                            goalOdds.toDoubleOrNull() ?: match.goalOdds,
                            status,
                            homeScore.toLongOrNull() ?: 0L,
                            awayScore.toLongOrNull() ?: 0L,
                            if (isOneExpress) oneExpKyay else null,
                            if (boardMode == "five_five_five" || match.boardSource == "five_five_five") fffKyay else null,
                            xBetSpec,
                            matchDate.trim(),
                            nextVis
                        )
                    } else if (onUpdateWithDate != null) {
                        onUpdateWithDate(
                            league,
                            homeTeam,
                            awayTeam,
                            kickoffLabel,
                            handicapLine,
                            goalLine,
                            bodyOdds.toDoubleOrNull() ?: match.bodyOdds,
                            goalOdds.toDoubleOrNull() ?: match.goalOdds,
                            status,
                            homeScore.toLongOrNull() ?: 0L,
                            awayScore.toLongOrNull() ?: 0L,
                            if (isOneExpress) oneExpKyay else null,
                            if (boardMode == "five_five_five" || match.boardSource == "five_five_five") fffKyay else null,
                            xBetSpec,
                            matchDate.trim()
                        )
                    } else {
                        onUpdate(
                            league,
                            homeTeam,
                            awayTeam,
                            kickoffLabel,
                            handicapLine,
                            goalLine,
                            bodyOdds.toDoubleOrNull() ?: match.bodyOdds,
                            goalOdds.toDoubleOrNull() ?: match.goalOdds,
                            status,
                            homeScore.toLongOrNull() ?: 0L,
                            awayScore.toLongOrNull() ?: 0L,
                            if (isOneExpress) oneExpKyay else null,
                            if (boardMode == "five_five_five" || match.boardSource == "five_five_five") fffKyay else null,
                            xBetSpec
                        )
                    }
                },
                enabled = league.isNotBlank() && homeTeam.isNotBlank() && awayTeam.isNotBlank(),
                modifier = Modifier.testTag("dialog_save_match_button")
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyanmarBodyKyayQuickSelector(
    handicapLine: String,
    homeTeam: String,
    awayTeam: String,
    onSelectHandicap: (String) -> Unit
) {
    val cleanLower = handicapLine.trim().lowercase(java.util.Locale.US)
    val isAway = cleanLower.startsWith("away")
    val bodyPart = handicapLine.trim()
        .replace("home", "", ignoreCase = true)
        .replace("away", "", ignoreCase = true)
        .trim()
        .trimStart('-', '+')
        .trim()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !isAway,
                onClick = {
                    val suffix = bodyPart.ifBlank { "0.5" }
                    onSelectHandicap("Home -$suffix")
                },
                label = { Text("အိမ်ရှင် ပေး") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = isAway,
                onClick = {
                    val suffix = bodyPart.ifBlank { "0.5" }
                    onSelectHandicap("Away -$suffix")
                },
                label = { Text("ဧည့်သည် ပေး") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("0=" to "=", "0+50" to "0+50", "0-50" to "0-50", "0.5" to "0.5", "1-50" to "1-50", "1=" to "1=", "1+50" to "1+50", "1.5" to "1.5").forEach { (value, label) ->
                FilterChip(
                    selected = bodyPart.equals(value, ignoreCase = true) || (value == "0=" && (bodyPart == "0" || bodyPart == "=")),
                    onClick = {
                        val side = if (isAway) "Away" else "Home"
                        onSelectHandicap("$side -$value")
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        val preview = remember(handicapLine, homeTeam, awayTeam) {
            KyayFormatter.formatHandicap(
                SportMatch(
                    homeTeam = homeTeam.ifBlank { "အိမ်ရှင်" },
                    awayTeam = awayTeam.ifBlank { "ဧည့်သည်" },
                    handicapLine = handicapLine
                )
            ).summaryText
        }
        Text(
            text = preview,
            color = InkMuted,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyanmarGoalKyayQuickSelector(
    goalLine: String,
    onSelectGoalLine: (String) -> Unit
) {
    val isValid = remember(goalLine) { AutoSettleEngine.isValidKyayLine(goalLine) }
    val normalized = goalLine.trim()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("2=", "2 +50", "2.5", "3-50", "3=", "3 +50", "3.5").forEach { preset ->
                FilterChip(
                    selected = normalized.replace(" ", "").equals(preset.replace(" ", ""), ignoreCase = true),
                    onClick = { onSelectGoalLine(preset) },
                    label = { Text(preset) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("goal_kyay_chip_${preset.replace(" ", "")}")
                )
            }
        }
        Text(
            text = if (isValid) {
                KyayFormatter.formatGoalLine(goalLine)
            } else {
                "ဂိုးပေါင်းကြေး ပုံစံ မမှန်ပါ — ဥပမာ 3=, 3 +50, 2-50, 2.5 ထည့်ပါ"
            },
            color = if (isValid) InkMuted else AdminCrimson,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun AddLotteryDrawDialog(
    onDismiss: () -> Unit,
    onSave: (roundTitle: String, closeTimeLabel: String, multiplier: Double, drawType: String) -> Unit
) {
    var drawType by remember { mutableStateOf("3d") }
    var title by remember { mutableStateOf("3D Round") }
    var closeLabel by remember { mutableStateOf("3:30 PM Close") }
    var mult by remember { mutableStateOf("550") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("၂လုံး / ၃လုံးထီ အကြိမ်သစ် ဖွင့်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = drawType == "2d",
                        onClick = {
                            drawType = "2d"
                            if (title == "3D Round") title = "2D Round"
                            if (mult == "550") mult = "80"
                        },
                        label = { Text("၂လုံးထီ (2D)") }
                    )
                    FilterChip(
                        selected = drawType == "3d",
                        onClick = {
                            drawType = "3d"
                            if (title == "2D Round") title = "3D Round"
                            if (mult == "80") mult = "550"
                        },
                        label = { Text("၃လုံးထီ (3D)") }
                    )
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("အကြိမ်အမည်") }, singleLine = true)
                OutlinedTextField(value = closeLabel, onValueChange = { closeLabel = it }, label = { Text("ပိတ်ချိန်") }, singleLine = true)
                OutlinedTextField(
                    value = mult,
                    onValueChange = { mult = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(if (drawType == "2d") "အဆ (ဥပမာ 80)" else "အဆ (ဥပမာ 550)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, closeLabel, mult.toDoubleOrNull() ?: if (drawType == "2d") 80.0 else 550.0, drawType) },
                enabled = title.isNotBlank()
            ) {
                Text("ဖွင့်လှစ်မည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@Composable
fun PublishLotteryResultDialog(
    draw: LotteryDraw,
    onDismiss: () -> Unit,
    onPublish: (
        roundTitle: String,
        closeTimeLabel: String,
        payoutMultiplier: Double,
        winningNumber: String,
        status: String
    ) -> Unit,
    onRequestDelete: () -> Unit
) {
    val maxDigits = if (draw.drawType == "2d") 2 else 3
    var roundTitle by remember(draw.id) { mutableStateOf(draw.roundTitle) }
    var closeTimeLabel by remember(draw.id) { mutableStateOf(draw.closeTimeLabel) }
    var mult by remember(draw.id) { mutableStateOf(draw.payoutMultiplier.toInt().toString()) }
    var winNum by remember(draw.id) { mutableStateOf(draw.winningNumber) }
    var status by remember(draw.id) { mutableStateOf(draw.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (draw.drawType == "2d") "၂လုံးထီ (2D) ပြင်ဆင်ရန်" else "၃လုံးထီ (3D) ပြင်ဆင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("open" to "ဖွင့်", "closed" to "ပိတ်", "finished" to "ဂဏန်းထွက်").forEach { (st, lbl) ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = roundTitle, onValueChange = { roundTitle = it }, label = { Text("အကြိမ်အမည်") }, singleLine = true)
                OutlinedTextField(value = closeTimeLabel, onValueChange = { closeTimeLabel = it }, label = { Text("ပိတ်ချိန်") }, singleLine = true)
                OutlinedTextField(
                    value = mult,
                    onValueChange = { mult = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("အဆ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = winNum,
                    onValueChange = { winNum = it.filter { c -> c.isDigit() }.take(maxDigits) },
                    label = { Text("ထွက်ဂဏန်း ($maxDigits လုံး)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("dialog_delete_draw_button")
                ) {
                    Text("ဤထီအကြိမ်ကို ဖျက်မည်", color = AdminCrimson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        roundTitle,
                        closeTimeLabel,
                        mult.toDoubleOrNull() ?: draw.payoutMultiplier,
                        winNum,
                        status
                    )
                },
                enabled = roundTitle.isNotBlank()
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AdminCrimson, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text("ဖျက်မည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မဖျက်ပါ") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdjustUserBalanceDialog(
    user: UserAccount,
    matchedAdminMember: AdminMember? = null,
    isOwnerAdmin: Boolean = false,
    onDismiss: () -> Unit,
    onAdjust: (deltaKs: Long, note: String) -> Unit,
    onAdjustFloat: ((deltaKs: Long) -> Unit)? = null,
    onTransferPlayBalanceToFloat: ((amountKs: Long) -> Unit)? = null
) {
    val isSecondAdmin = isOwnerAdmin && matchedAdminMember != null && matchedAdminMember.role != "owner"
    // mode: 0 = Second Admin Float (+/-), 1 = Transfer Play -> Float, 2 = Customer Play Balance (+/-)
    var walletMode by remember(user.userId, isSecondAdmin) {
        mutableIntStateOf(if (isSecondAdmin) 0 else 2)
    }
    var amountInput by remember(user.userId, isSecondAdmin) {
        mutableStateOf(
            if (isSecondAdmin && user.balanceKs > 0L) user.balanceKs.toString() else "5000"
        )
    }
    var isAdd by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("Admin ငွေစာရင်းပြင်ဆင်မှု") }
    val parsedAmount = amountInput.toLongOrNull() ?: 0L
    val transferTooHigh = walletMode == 1 && parsedAmount > user.balanceKs

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isSecondAdmin) "${user.displayName} • ငွေစာရင်း / Second Admin Float"
                else "${user.displayName} လက်ကျန်ငွေ ပြင်ရန်"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (user.email.isNotBlank()) {
                    Text(user.email, style = MaterialTheme.typography.bodyMedium)
                }
                if (isSecondAdmin && matchedAdminMember != null) {
                    Surface(
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, PitchEmeraldDark.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Second Admin Wallet နှစ်မျိုး ခွဲခြားချက်:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PitchEmeraldDark
                            )
                            Text(
                                text = "• Customer Play Balance (ထိုးငွေ): ${formatKs(user.balanceKs)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark
                            )
                            Text(
                                text = "• Second Admin Float (ငွေသွင်း/ထုတ်ရန်): ${formatKs(matchedAdminMember.walletBalanceKs)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0369A1)
                            )
                            Text(
                                text = "Customer ငွေသွင်း/ထုတ် အတည်ပြုရာတွင် Second Admin Float မှသာ လျော့/တိုး ဖြစ်ပါသည်။",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = walletMode == 0,
                            onClick = { walletMode = 0 },
                            label = { Text("Float (+/-)") },
                            modifier = Modifier.testTag("adjust_mode_float")
                        )
                        if (onTransferPlayBalanceToFloat != null && user.balanceKs > 0L) {
                            FilterChip(
                                selected = walletMode == 1,
                                onClick = {
                                    walletMode = 1
                                    amountInput = user.balanceKs.toString()
                                },
                                label = { Text("Play -> Float ပြောင်း") },
                                modifier = Modifier.testTag("adjust_mode_transfer")
                            )
                        }
                        FilterChip(
                            selected = walletMode == 2,
                            onClick = { walletMode = 2 },
                            label = { Text("Play Balance (+/-)") },
                            modifier = Modifier.testTag("adjust_mode_play")
                        )
                    }
                } else {
                    Text(
                        text = "လက်ရှိ Play Balance: ${formatKs(user.balanceKs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (walletMode != 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isAdd, onClick = { isAdd = true }, label = { Text("+ ထည့်မည်") })
                        FilterChip(selected = !isAdd, onClick = { isAdd = false }, label = { Text("- နှုတ်မည်") })
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { c -> c.isDigit() }.take(9) },
                    label = {
                        Text(
                            when (walletMode) {
                                0 -> "Second Admin Float ပမာဏ (Ks)"
                                1 -> "Float သို့ ပြောင်းမည့်ပမာဏ (အများဆုံး ${formatKs(user.balanceKs)})"
                                else -> "Play Balance ပမာဏ (Ks)"
                            }
                        )
                    },
                    isError = transferTooHigh,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("adjust_balance_amount_input")
                )
                if (transferTooHigh) {
                    Text(
                        text = "Play Balance (${formatKs(user.balanceKs)}) ထက် မကျော်နိုင်ပါ",
                        color = AdminCrimson,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (walletMode == 2) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("မှတ်ချက်") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parsedAmount
                    if (amt <= 0L) return@Button
                    when (walletMode) {
                        0 -> onAdjustFloat?.invoke(if (isAdd) amt else -amt)
                        1 -> if (amt <= user.balanceKs) onTransferPlayBalanceToFloat?.invoke(amt)
                        else -> onAdjust(if (isAdd) amt else -amt, note)
                    }
                },
                enabled = parsedAmount > 0L && !transferTooHigh,
                modifier = Modifier.testTag("adjust_balance_confirm_button")
            ) {
                Text(
                    when (walletMode) {
                        0 -> "Float အတည်ပြုမည်"
                        1 -> "Float သို့ ပြောင်းမည်"
                        else -> "အတည်ပြုမည်"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GiftRewardPointsDialog(
    user: UserAccount,
    onDismiss: () -> Unit,
    onGift: (deltaPoints: Long, note: String) -> Unit
) {
    var pointsInput by remember { mutableStateOf("100") }
    var isAdd by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("Admin မှ လက်ဆောင်ပွိုင့်") }
    val parsedPts = pointsInput.toLongOrNull() ?: 0L
    val cannotDeductZero = !isAdd && user.rewardPoints <= 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isAdd) "${user.displayName} ထံ ပွိုင့်လက်ဆောင်ပေးရန်"
                else "${user.displayName} ထံမှ ပွိုင့်ပြန်နှုတ်ရန်"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (user.email.isNotBlank()) {
                    Text(user.email, style = MaterialTheme.typography.bodyMedium)
                }
                Text("လက်ရှိပွိုင့်: ${user.rewardPoints} Pts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isAdd,
                        onClick = {
                            isAdd = true
                            if (note == "Admin မှ ပွိုင့်ပြန်နှုတ်ခြင်း") note = "Admin မှ လက်ဆောင်ပွိုင့်"
                        },
                        label = { Text("+ လက်ဆောင်ပေးမည်") }
                    )
                    FilterChip(
                        selected = !isAdd,
                        onClick = {
                            isAdd = false
                            if (note == "Admin မှ လက်ဆောင်ပွိုင့်") note = "Admin မှ ပွိုင့်ပြန်နှုတ်ခြင်း"
                        },
                        label = { Text("- ပြန်နှုတ်မည်") }
                    )
                }
                if (cannotDeductZero) {
                    Text(
                        "လက်ရှိပွိုင့် 0 Pts ဖြစ်နေသောကြောင့် ပြန်နှုတ်၍ မရနိုင်ပါ",
                        color = AdminCrimson,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(50L, 100L, 500L, 1000L).forEach { preset ->
                        FilterChip(
                            selected = parsedPts == preset,
                            onClick = { pointsInput = preset.toString() },
                            label = { Text("$preset Pts") }
                        )
                    }
                }
                OutlinedTextField(
                    value = pointsInput,
                    onValueChange = { pointsInput = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text("ပွိုင့်ပမာဏ (Pts)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gift_points_amount_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("မှတ်ချက်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gift_points_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedPts > 0L) {
                        val fallback = if (isAdd) "Admin လက်ဆောင်ပွိုင့်" else "Admin မှ ပွိုင့်ပြန်နှုတ်ခြင်း"
                        onGift(if (isAdd) parsedPts else -parsedPts, note.ifBlank { fallback })
                    }
                },
                enabled = parsedPts > 0L && !cannotDeductZero,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAdd) PitchEmeraldDark else AdminCrimson,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_gift_points_button")
            ) {
                Text(if (isAdd) "လက်ဆောင်ပို့မည်" else "ပွိုင့်နှုတ်မည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettleWinDialog(
    order: BetOrder,
    bettingConfig: BettingConfig,
    onDismiss: () -> Unit,
    onConfirm: (commissionPercent: Double, grossPayoutKs: Long, note: String) -> Unit
) {
    val initialPctStr = if (order.netPayoutLocked) {
        "0"
    } else if (bettingConfig.winCommissionPercent % 1.0 == 0.0) {
        bettingConfig.winCommissionPercent.toInt().toString()
    } else {
        bettingConfig.winCommissionPercent.toString()
    }
    var grossInput by remember(order.id) { mutableStateOf(order.potentialPayoutKs.toString()) }
    var commissionPctInput by remember(order.id) { mutableStateOf(initialPctStr) }
    var note by remember(order.id) { mutableStateOf("အနိုင်ရ - ငွေရှင်းပြီး") }

    val grossKs = (grossInput.toLongOrNull() ?: order.potentialPayoutKs).coerceAtLeast(1L)
    val pct = (commissionPctInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
    val (commissionKs, netPayoutKs) = if (order.netPayoutLocked && pct == 0.0) {
        0L to grossKs
    } else {
        bettingConfig.computeCommissionAndNet(order.stakeKs, grossKs, pct)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = PitchEmeraldDark) },
        title = { Text("အနိုင်ငွေရှင်း & အကောက်သတ်မှတ်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "${order.customerName} • ထိုးကြေး: ${formatKs(order.stakeKs)} (${BettingConfig.formatMultiplierLabel(order.multiplier)})",
                    fontWeight = FontWeight.Bold
                )
                if (order.netPayoutLocked) {
                    Surface(
                        color = Color(0xFFDCFCE7),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "အသားတင် တွက်ပြီးသား (Net Locked): ${formatKs(order.potentialPayoutKs)} — ထပ်မံအကောက်မနှုတ်ပါ",
                            color = PitchEmeraldDark,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                order.selections.take(4).forEach { sel ->
                    Text("• $sel", style = MaterialTheme.typography.bodySmall)
                }
                if (order.selections.size > 4) {
                    Text("... +${order.selections.size - 4} ပွဲ", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = grossInput,
                    onValueChange = { grossInput = it.filter { c -> c.isDigit() }.take(9) },
                    label = { Text(if (order.netPayoutLocked) "အသားတင် အနိုင်ရငွေ (Ks)" else "မူလအနိုင်ရငွေ (Ks)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settle_win_gross_input")
                )
                OutlinedTextField(
                    value = commissionPctInput,
                    onValueChange = { commissionPctInput = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = {
                        val basisLabel = if (bettingConfig.winCommissionBasis == "profit") "အမြတ်ငွေပေါ်" else "စုစုပေါင်းအလျော်ငွေပေါ်"
                        Text(if (order.netPayoutLocked) "ထပ်ဆောင်းအကောက် % (ပုံမှန် 0%)" else "အနိုင်အကောက် % ($basisLabel)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settle_win_commission_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.0 to "0%", 5.0 to "5%", 10.0 to "10%", 15.0 to "15%").forEach { (preset, lbl) ->
                        FilterChip(
                            selected = pct == preset,
                            onClick = { commissionPctInput = preset.toInt().toString() },
                            label = { Text(lbl) }
                        )
                    }
                }
                Surface(
                    color = DeepPitchSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("နုတ်ယူမည့် အကောက်: -${formatKs(commissionKs)}", color = Color(0xFFFCA5A5), fontFamily = JetBrainsMonoFontFamily)
                        Text("Customer ရရှိမည့် အသားတင်: ${formatKs(netPayoutKs)}", color = ChampionshipGold, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("မှတ်ချက်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pct, grossKs, note) },
                enabled = grossKs > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_settle_win_button")
            ) {
                Text("အနိုင်ငွေပေးချေမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်ပါ") }
        }
    )
}

@Composable
fun AdminCustomerDetailDialog(
    user: UserAccount,
    customerOrders: List<BetOrder>,
    customerWalletReqs: List<WalletRequest>,
    matchesById: Map<String, SportMatch> = emptyMap(),
    busy: Boolean = false,
    canAdjustBalance: Boolean = true,
    canLockUsers: Boolean = true,
    isOwnerAdmin: Boolean = true,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onAutoSettleCustomer: () -> Unit = {},
    onAutoSettleOrder: (BetOrder) -> Unit = {},
    onOpenAdjustBalance: () -> Unit,
    onOpenGiftPoints: () -> Unit,
    onToggleLockUser: () -> Unit = {},
    onForceLogoutUser: () -> Unit = {},
    onAcceptOrder: (BetOrder) -> Unit,
    onRequestSettleWin: (BetOrder) -> Unit,
    onSettleLoss: (BetOrder) -> Unit,
    onRejectOrder: (BetOrder) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onProcessWalletRequest: (WalletRequest, Boolean, String) -> Unit,
    onDeleteWalletRequest: (String) -> Unit,
    onOpenChat: () -> Unit = {},
    onStartVoiceCall: () -> Unit = {}
) {
    var detailTab by remember { mutableIntStateOf(0) }
    var showAccountSummary by remember { mutableStateOf(true) }
    var previewReceiptBase64 by remember { mutableStateOf<String?>(null) }

    previewReceiptBase64?.let { b64 ->
        FullScreenReceiptDialog(
            base64 = b64,
            title = "${user.displayName} • ငွေလွှဲပြေစာ",
            onDismiss = { previewReceiptBase64 = null }
        )
    }
    val activeOrders = remember(customerOrders) {
        customerOrders.filter { it.status in listOf("pending", "accepted") }
    }
    val settledOrders = remember(customerOrders) {
        customerOrders.filter { it.status in listOf("won", "lost", "rejected") }
    }
    val customerSummary = remember(user, customerOrders) {
        SettlementCalculator.summarizeCustomer(user.userId, user, customerOrders)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = RoundedCornerShape(20.dp),
            color = DeepPitchBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = DeepPitchElevated, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = ChampionshipGold)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = user.displayName.ifBlank { "Member" },
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    OnlineStatusDot(
                                        isOnline = user.isOnline,
                                        lastSeenTs = user.lastSeenAt,
                                        activityStatus = user.activityStatus,
                                        activityLabel = user.currentActivityLabel
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = user.email.ifBlank { "Gmail မရှိသေးပါ" },
                                        color = Color(0xFFC5D7CE),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onStartVoiceCall, modifier = Modifier.testTag("customer_detail_voice_call")) {
                                Icon(Icons.Default.Call, contentDescription = "Voice Call", tint = Color(0xFF34D399))
                            }
                            IconButton(onClick = onRefresh, modifier = Modifier.testTag("customer_detail_refresh")) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ChampionshipGold)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.testTag("customer_detail_close")) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }
                }

                // Account Summary Card (Collapsible)
                Card(
                    colors = CardDefaults.cardColors(containerColor = PearlCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAccountSummary = !showAccountSummary }
                                .testTag("toggle_customer_detail_summary"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showAccountSummary) "အကောင့် & စာရင်းအကျဉ်း"
                                else "လက်ကျန်: ${formatKs(user.balanceKs)} • ${user.rewardPoints} Pts",
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (showAccountSummary) "ဝှက်မည်" else "ပြမည်",
                                    color = PitchEmeraldDark,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (showAccountSummary) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle account summary",
                                    tint = PitchEmeraldDark
                                )
                            }
                        }

                        if (showAccountSummary) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("လက်ကျန်ငွေ", color = InkMuted, style = MaterialTheme.typography.bodySmall)
                                    Text(formatKs(user.balanceKs), color = PitchEmeraldDark, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("ပွိုင့်", color = InkMuted, style = MaterialTheme.typography.bodySmall)
                                    Text("${user.rewardPoints} Pts", color = InkDark, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Active လောင်းငွေ", color = InkMuted, style = MaterialTheme.typography.bodySmall)
                                    Text(formatKs(user.activeStakeKs), color = InkDark, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("နိုင်: ${customerSummary.wonCount} ခု (${formatKs(customerSummary.totalWonPayoutKs)})", color = PitchEmeraldDark, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("ရှုံး: ${customerSummary.lostCount} ခု (${formatKs(customerSummary.totalLostStakeKs)})", color = AdminCrimson, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            val netLabel = when {
                                customerSummary.customerNetKs > 0L -> "Customer အသားတင်: +${formatKs(customerSummary.customerNetKs)} (နိုင်)"
                                customerSummary.customerNetKs < 0L -> "Customer အသားတင်: -${formatKs(kotlin.math.abs(customerSummary.customerNetKs))} (ရှုံး)"
                                else -> "Customer အသားတင်: 0 Ks"
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = netLabel,
                                    color = if (customerSummary.customerNetKs >= 0L) PitchEmeraldDark else AdminCrimson,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("စာရင်းဝင်: ${formatTimestamp(user.createdAt)}", color = InkMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("UID: ${user.userId}", color = InkMuted, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFontFamily)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                if (canAdjustBalance) {
                                    OutlinedButton(onClick = onOpenAdjustBalance, modifier = Modifier.weight(1f)) {
                                        Text("ငွေ (+/-)", color = InkDark, maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = onOpenGiftPoints,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ပွိုင့်", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Button(
                                    onClick = onOpenChat,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White),
                                    modifier = Modifier.weight(1f).testTag("customer_detail_chat_button")
                                ) {
                                    Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Chat", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            if (canLockUsers) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = onToggleLockUser,
                                        modifier = Modifier.weight(1f).testTag("detail_toggle_lock_user")
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = AdminCrimson, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (user.isLocked) "Lock ပြန်ဖွင့်" else "Account ပိတ်", color = AdminCrimson, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onForceLogoutUser,
                                        modifier = Modifier.weight(1f).testTag("detail_force_logout_user")
                                    ) {
                                        Icon(Icons.Default.Logout, contentDescription = null, tint = AdminCrimson, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Force Logout", color = AdminCrimson, maxLines = 1)
                                    }
                                }
                            }
                            Button(
                                onClick = onAutoSettleCustomer,
                                enabled = activeOrders.isNotEmpty() && !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customer_detail_auto_settle_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (activeOrders.isNotEmpty()) "ပွဲစဉ်အားလုံး Auto ရှင်းမည် (${activeOrders.size})"
                                    else "ပွဲစဉ်အားလုံး Auto ရှင်းမည် (0)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = detailTab,
                    containerColor = DeepPitchSurface,
                    contentColor = ChampionshipGold
                ) {
                    Tab(
                        selected = detailTab == 0,
                        onClick = { detailTab = 0 },
                        text = { Text("လက်ရှိလောင်း (${activeOrders.size})") }
                    )
                    Tab(
                        selected = detailTab == 1,
                        onClick = { detailTab = 1 },
                        text = { Text("ပြီးဆုံး (${settledOrders.size})") }
                    )
                    Tab(
                        selected = detailTab == 2,
                        onClick = { detailTab = 2 },
                        text = { Text("ငွေစာရင်း (${customerWalletReqs.size})") }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (detailTab) {
                        0 -> {
                            if (activeOrders.isEmpty()) {
                                item {
                                    Text("လက်ရှိတင်ထားသော လောင်းကြေးမရှိသေးပါ", color = Color(0xFFB4C8BE), modifier = Modifier.padding(16.dp))
                                }
                            } else {
                                items(activeOrders, key = { it.id }) { order ->
                                    OrderSlipCard(
                                        order = order,
                                        isAdminView = true,
                                        busy = busy,
                                        matchesById = matchesById,
                                        onAccept = onAcceptOrder,
                                        onAutoSettleOrder = onAutoSettleOrder,
                                        onSettleWin = onRequestSettleWin,
                                        onSettleLoss = onSettleLoss,
                                        onReject = onRejectOrder
                                    )
                                }
                            }
                        }
                        1 -> {
                            if (settledOrders.isEmpty()) {
                                item {
                                    Text("ပြီးဆုံးပြီးသော လောင်းကြေးမှတ်တမ်း မရှိသေးပါ", color = Color(0xFFB4C8BE), modifier = Modifier.padding(16.dp))
                                }
                            } else {
                                items(settledOrders, key = { it.id }) { order ->
                                    OrderSlipCard(
                                        order = order,
                                        isAdminView = true,
                                        matchesById = matchesById,
                                        onDeleteOrder = { onDeleteOrder(it.id) }
                                    )
                                }
                            }
                        }
                        2 -> {
                            if (customerWalletReqs.isEmpty()) {
                                item {
                                    Text("ငွေသွင်း / ငွေထုတ် မှတ်တမ်း မရှိသေးပါ", color = Color(0xFFB4C8BE), modifier = Modifier.padding(16.dp))
                                }
                            } else {
                                items(customerWalletReqs, key = { it.id }) { req ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = PearlCard),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    if (req.requestType == "topup") "ငွေသွင်း (${req.channel})" else "ငွေထုတ် (${req.channel})",
                                                    color = InkDark,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    StatusBadge(req.status)
                                                    if (req.status != "pending") {
                                                        IconButton(onClick = { onDeleteWalletRequest(req.id) }) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AdminCrimson)
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        formatKs(req.amountKs),
                                                        color = PitchEmeraldDark,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text("Ref: ${req.referenceNote} • ${formatTimestamp(req.createdAt)}", color = InkMuted, style = MaterialTheme.typography.bodySmall)
                                                }
                                                if (req.receiptImageBase64.isNotBlank()) {
                                                    Spacer(Modifier.width(8.dp))
                                                    ReceiptImageThumbnail(
                                                        base64 = req.receiptImageBase64,
                                                        onClick = { previewReceiptBase64 = req.receiptImageBase64 },
                                                        size = 54.dp
                                                    )
                                                }
                                            }
                                            val canActOnReq = req.status == "pending" || (isOwnerAdmin && req.status == "awaiting_main_approval")
                                            if (canActOnReq) {
                                                Spacer(Modifier.height(4.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onProcessWalletRequest(req, true, "အတည်ပြုပြီး") },
                                                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (req.status == "awaiting_main_approval") "Main Admin အတည်ပြု" else "အတည်ပြု")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onProcessWalletRequest(req, false, "ပယ်ဖျက်ပြီး") },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text("ပယ်ဖျက်", color = AdminCrimson)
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
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditOrderDialog(
    order: BetOrder,
    onDismiss: () -> Unit,
    onSave: (
        selections: List<String>,
        drawRound: String,
        stakeKs: Long,
        multiplier: Double,
        actualPayoutKs: Long,
        status: String,
        adminNote: String
    ) -> Unit
) {
    var selectionsText by remember(order.id) { mutableStateOf(order.selections.joinToString("\n")) }
    var drawRound by remember(order.id) { mutableStateOf(order.drawRound) }
    var stakeInput by remember(order.id) { mutableStateOf(order.stakeKs.toString()) }
    var multInput by remember(order.id) { mutableStateOf(order.multiplier.toString()) }
    var payoutInput by remember(order.id) { mutableStateOf(order.actualPayoutKs.toString()) }
    var status by remember(order.id) { mutableStateOf(order.status) }
    var adminNote by remember(order.id) { mutableStateOf(order.adminNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("အော်ဒါအချက်အလက် ပြင်ဆင်ရန် (${order.customerName})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("အခြေအနေ (Status):", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("pending", "accepted", "won", "lost", "rejected").forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) }
                        )
                    }
                }
                OutlinedTextField(
                    value = selectionsText,
                    onValueChange = { selectionsText = it },
                    label = { Text("ရွေးချယ်မှုများ (တစ်ကြောင်းလျှင် ၁ ခု)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_order_selections_input")
                )
                OutlinedTextField(
                    value = drawRound,
                    onValueChange = { drawRound = it },
                    label = { Text("အကြိမ် / Round") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stakeInput,
                        onValueChange = { stakeInput = it.filter { c -> c.isDigit() }.take(9) },
                        label = { Text("ထိုးကြေး (Ks)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = multInput,
                        onValueChange = { multInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        label = { Text("နှုန်း (Mult)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = payoutInput,
                    onValueChange = { payoutInput = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("အမှန်တကယ် ရငွေ (Actual Payout Ks)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it },
                    label = { Text("Admin မှတ်ချက်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sels = selectionsText.lines().map { it.trim() }.filter { it.isNotBlank() }
                        .ifEmpty { order.selections }
                    val stake = (stakeInput.toLongOrNull() ?: order.stakeKs).coerceAtLeast(1L)
                    val mult = (multInput.toDoubleOrNull() ?: order.multiplier).coerceAtLeast(0.1)
                    val actual = (payoutInput.toLongOrNull() ?: order.actualPayoutKs).coerceAtLeast(0L)
                    onSave(sels, drawRound.trim(), stake, mult, actual, status, adminNote.trim())
                },
                modifier = Modifier.testTag("confirm_edit_order_button")
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditWalletRequestDialog(
    req: WalletRequest,
    admins: List<AdminMember> = emptyList(),
    isOwnerAdmin: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (
        amountKs: Long,
        netAmountKs: Long,
        channel: String,
        referenceNote: String,
        status: String,
        adminNote: String,
        isHidden: Boolean,
        receiptImageBase64: String?,
        targetAdminId: String?,
        targetAdminName: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var amountInput by remember(req.id) { mutableStateOf(req.amountKs.toString()) }
    var netInput by remember(req.id) { mutableStateOf(req.netAmountKs.toString()) }
    var channel by remember(req.id) { mutableStateOf(req.channel) }
    var refNote by remember(req.id) { mutableStateOf(req.referenceNote) }
    var status by remember(req.id) { mutableStateOf(req.status) }
    var adminNote by remember(req.id) { mutableStateOf(req.adminNote) }
    var isHidden by remember(req.id) { mutableStateOf(req.isHidden) }
    var receiptBase64 by remember(req.id) { mutableStateOf(req.receiptImageBase64) }
    var targetAdminId by remember(req.id) { mutableStateOf(req.targetAdminId) }
    var targetAdminName by remember(req.id) { mutableStateOf(req.targetAdminName) }
    var showZoomDialog by remember { mutableStateOf(false) }
    val secondAdmins = remember(admins) {
        admins.filter { it.role != "owner" && it.isActiveMember() }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodeUriToReceiptBase64(context, uri)?.let { encoded ->
                receiptBase64 = encoded
            }
        }
    }

    if (showZoomDialog && receiptBase64.isNotBlank()) {
        FullScreenReceiptDialog(
            base64 = receiptBase64,
            title = "${req.customerName} • ငွေလွှဲပြေစာ",
            onDismiss = { showZoomDialog = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ငွေသွင်း/ထုတ် မှတ်တမ်း ပြင်ဆင်ရန် (${req.customerName})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("pending", "awaiting_main_approval", "approved", "rejected").forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { c -> c.isDigit() }.take(9) },
                        label = { Text("ပမာဏ (Ks)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = netInput,
                        onValueChange = { netInput = it.filter { c -> c.isDigit() }.take(9) },
                        label = { Text("အသားတင် (Net Ks)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    label = { Text("နည်းလမ်း (KBZPay / WavePay ...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = refNote,
                    onValueChange = { refNote = it },
                    label = { Text("Reference ID / မှတ်ချက်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it },
                    label = { Text("Admin မှတ်ချက်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text("ပြေစာ ဓာတ်ပုံ (Admin ပြင်/ဖျက်နိုင်)", fontWeight = FontWeight.Bold)
                if (receiptBase64.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReceiptImageThumbnail(
                            base64 = receiptBase64,
                            onClick = { showZoomDialog = true },
                            size = 68.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("admin_replace_receipt_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ပုံအသစ်ပြောင်း")
                            }
                            TextButton(
                                onClick = { receiptBase64 = "" },
                                modifier = Modifier.testTag("admin_clear_receipt_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = AdminCrimson, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ပြေစာပုံ ဖျက်မည်", color = AdminCrimson)
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_attach_receipt_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Device မှ ပြေစာပုံ ထည့်/ပြင်ရန်")
                    }
                }
                if (isOwnerAdmin && secondAdmins.isNotEmpty()) {
                    HorizontalDivider()
                    Text("တာဝန်ခံ Admin (Second Admin Float)", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = targetAdminId.isBlank(),
                            onClick = {
                                targetAdminId = ""
                                targetAdminName = ""
                            },
                            label = { Text("Main Admin") }
                        )
                        secondAdmins.forEach { adm ->
                            FilterChip(
                                selected = targetAdminId == adm.userId,
                                onClick = {
                                    targetAdminId = adm.userId
                                    targetAdminName = adm.displayName.ifBlank { "Second Admin" }
                                },
                                label = { Text("${adm.displayName.ifBlank { "Second Admin" }} (${formatKs(adm.walletBalanceKs)})") }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hide (ဖျောက်ထားမည်)")
                    Switch(checked = isHidden, onCheckedChange = { isHidden = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = (amountInput.toLongOrNull() ?: req.amountKs).coerceAtLeast(1L)
                    val net = (netInput.toLongOrNull() ?: req.netAmountKs).coerceAtLeast(0L)
                    onSave(
                        amt,
                        net,
                        channel.trim(),
                        refNote.trim(),
                        status,
                        adminNote.trim(),
                        isHidden,
                        if (receiptBase64 != req.receiptImageBase64) receiptBase64 else null,
                        targetAdminId.takeIf { it != req.targetAdminId || it.isNotBlank() },
                        targetAdminName.takeIf { targetAdminId != req.targetAdminId || targetAdminId.isNotBlank() }
                    )
                },
                modifier = Modifier.testTag("confirm_edit_wallet_req_button")
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@Composable
fun EditLedgerTransactionDialog(
    tx: LedgerTransaction,
    onDismiss: () -> Unit,
    onSave: (title: String, amountKs: Long, direction: String, isHidden: Boolean) -> Unit
) {
    var title by remember(tx.id) { mutableStateOf(tx.title) }
    var amountInput by remember(tx.id) { mutableStateOf(tx.amountKs.toString()) }
    var direction by remember(tx.id) { mutableStateOf(tx.direction) }
    var isHidden by remember(tx.id) { mutableStateOf(tx.isHidden) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ဘဏ္ဍာရေးစာရင်း ပြင်ဆင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == "credit",
                        onClick = { direction = "credit" },
                        label = { Text("+ Credit (အဝင်)") }
                    )
                    FilterChip(
                        selected = direction == "debit",
                        onClick = { direction = "debit" },
                        label = { Text("- Debit (အထွက်)") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ခေါင်းစဉ် / အကြောင်းအရာ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("ငွေပမာဏ (Ks)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hide (ဖျောက်ထားမည်)")
                    Switch(checked = isHidden, onCheckedChange = { isHidden = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = (amountInput.toLongOrNull() ?: tx.amountKs).coerceAtLeast(0L)
                    onSave(title.trim().ifBlank { tx.title }, amt, direction, isHidden)
                },
                modifier = Modifier.testTag("confirm_edit_tx_button")
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}

@Composable
fun EditAdminInviteDialog(
    invite: AdminInvite,
    onDismiss: () -> Unit,
    onSave: (
        oldCode: String,
        newCode: String,
        label: String,
        active: Boolean,
        assignedEmail: String,
        newPin: String?,
        permissions: AdminPermissions
    ) -> Unit
) {
    var codeInput by remember(invite.code) { mutableStateOf(invite.code) }
    var labelInput by remember(invite.code) { mutableStateOf(invite.label) }
    var emailInput by remember(invite.code) { mutableStateOf(invite.assignedEmail) }
    var pinInput by remember(invite.code) { mutableStateOf("") }
    var clearPin by remember(invite.code) { mutableStateOf(false) }
    var active by remember(invite.code) { mutableStateOf(invite.active) }
    var perms by remember(invite.code) { mutableStateOf(AdminPermissions.fromMap(invite.defaultPermissions)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Second Admin Code ပြင်ဆင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' || c == '_' } },
                    label = { Text("Invite Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_invite_code_input")
                )
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Second Admin အမည် / ရာထူး") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("ကန့်သတ် Gmail (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { c -> c.isDigit() }.take(8)
                        if (pinInput.isNotEmpty()) clearPin = false
                    },
                    label = { Text("2FA PIN အသစ် (Optional, 4-8 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { clearPin = !clearPin },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = clearPin, onCheckedChange = { clearPin = it })
                    Text("PIN ဖယ်ရှားမည် (Clear PIN)")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Code အသုံးပြုခွင့် ဖွင့်မည်")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                HorizontalDivider()
                Text("ခွင့်ပြုချက်များ:", fontWeight = FontWeight.Bold)
                val rows = listOf(
                    Triple("ငွေသွင်း/ထုတ် အတည်ပြုခွင့်", perms.canApproveWallet) { v: Boolean -> perms.copy(canApproveWallet = v) },
                    Triple("အော်ဒါ စီမံခွင့်", perms.canManageOrders) { v: Boolean -> perms.copy(canManageOrders = v) },
                    Triple("Customer စာရင်းကြည့်ခွင့်", perms.canViewUsers) { v: Boolean -> perms.copy(canViewUsers = v) },
                    Triple("Customer Lock ခွင့်", perms.canLockUsers) { v: Boolean -> perms.copy(canLockUsers = v) },
                    Triple("Board စီမံခွင့်", perms.canManageBoard) { v: Boolean -> perms.copy(canManageBoard = v) },
                    Triple("2D/3D ထိန်းချုပ်ခန်း ဝင်ခွင့်", perms.canManage2D3DRoom) { v: Boolean -> perms.copy(canManage2D3DRoom = v) },
                    Triple("Google Sheet ဇယား စီမံခွင့်", perms.canManageBoardSheet) { v: Boolean -> perms.copy(canManageBoardSheet = v) },
                    Triple("Chat/Call ခွင့်", perms.canChat) { v: Boolean -> perms.copy(canChat = v) },
                    Triple("Wallet % ပြင်ခွင့်", perms.canEditWalletRates) { v: Boolean -> perms.copy(canEditWalletRates = v) },
                    Triple("Game Config ပြင်ခွင့်", perms.canEditGameConfig) { v: Boolean -> perms.copy(canEditGameConfig = v) },
                    Triple("All Audit Logs ကြည့်ခွင့်", perms.canViewAllLogs) { v: Boolean -> perms.copy(canViewAllLogs = v) },
                    Triple("Balance (+/-) ပြင်ခွင့်", perms.canAdjustBalance) { v: Boolean -> perms.copy(canAdjustBalance = v) }
                )
                rows.forEach { (lbl, checked, updater) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { perms = updater(!checked) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { perms = updater(it) })
                        Text(lbl, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectivePin: String? = when {
                        clearPin -> ""
                        pinInput.isNotBlank() -> pinInput
                        else -> null
                    }
                    onSave(
                        invite.code,
                        codeInput.trim().ifBlank { invite.code },
                        labelInput.trim().ifBlank { invite.label },
                        active,
                        emailInput.trim(),
                        effectivePin,
                        perms
                    )
                },
                enabled = codeInput.trim().length >= 4,
                modifier = Modifier.testTag("confirm_edit_invite_button")
            ) {
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}


