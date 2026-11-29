package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BetOrder
import com.example.data.model.Live2DStatus
import com.example.data.model.Lottery2D3DControlConfig
import com.example.data.model.Lottery2DDayRecord
import com.example.data.model.Lottery3DMonthEntry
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
import java.io.ByteArrayOutputStream
import kotlin.math.abs

private fun isMorning2DRound(drawRound: String): Boolean {
    val lower = drawRound.lowercase()
    return lower.contains("12:01") || lower.contains("morning") || drawRound.contains("မနက်")
}

private fun isEvening2DRound(drawRound: String): Boolean {
    val lower = drawRound.lowercase()
    return lower.contains("4:30") || lower.contains("16:30") || lower.contains("evening") || drawRound.contains("ညနေ")
}

private fun encodeGiftImageUriToBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        val maxDim = 640f
        val scale = minOf(maxDim / raw.width.toFloat(), maxDim / raw.height.toFloat(), 1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else raw
        var quality = 82
        var b64 = ""
        while (quality >= 25) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= 150_000) break
            quality -= 12
        }
        if (scaled != raw) scaled.recycle()
        raw.recycle()
        b64.takeIf { it.isNotBlank() && it.length <= 150_000 }
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun rememberGiftThumb(base64: String) = remember(base64) {
    if (base64.isBlank()) null
    else runCatching {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLotteryMorningEveningTab(
    orders: List<BetOrder>,
    config: Lottery2D3DControlConfig,
    live2DStatus: Live2DStatus?,
    busy: Boolean,
    onAcceptOrder: (String, String) -> Unit,
    onRequestSettleWin: (BetOrder) -> Unit,
    onSettleLoss: (BetOrder, String) -> Unit,
    onRejectOrder: (BetOrder, String) -> Unit,
    onSyncFromApiNow: () -> Unit,
    onSaveConfig: (Lottery2D3DControlConfig) -> Unit,
    onTriggerManualNoti: (String, String) -> Unit,
    onSave2DCalendarDay: (Int, Int, String, Lottery2DDayRecord) -> Unit,
    onSave3DCalendarMonth: (Int, String, Lottery3DMonthEntry) -> Unit
) {
    val context = LocalContext.current
    var sectionIdx by remember { mutableIntStateOf(0) } // 0 = Morning 12:01, 1 = Evening 4:30, 2 = Rules & Gift Images + Control Room

    val twoDOrders = remember(orders) { orders.filter { it.orderType == "two_d" && !it.isHidden } }
    val threeDOrders = remember(orders) { orders.filter { it.orderType == "three_d" && !it.isHidden } }
    val morningOrders = remember(twoDOrders) { twoDOrders.filter { isMorning2DRound(it.drawRound) } }
    val eveningOrders = remember(twoDOrders) {
        twoDOrders.filter { isEvening2DRound(it.drawRound) || !isMorning2DRound(it.drawRound) }
    }

    var morningCutoff by remember(config) { mutableStateOf(config.morningCutoffMinutes.toString()) }
    var eveningCutoff by remember(config) { mutableStateOf(config.eveningCutoffMinutes.toString()) }
    var hot2DCsv by remember(config) { mutableStateOf(config.hotNumbers2D.joinToString(", ")) }
    var hot3DCsv by remember(config) { mutableStateOf(config.hotNumbers3D.joinToString(", ")) }
    var breakLimit2D by remember(config) { mutableStateOf(config.breakLimit2DKs.toString()) }
    var breakLimit3D by remember(config) { mutableStateOf(config.breakLimit3DKs.toString()) }
    var secAdminComm by remember(config) { mutableStateOf(config.secondAdminCommissionPct.toString()) }
    var autoAcceptLottery by remember(config) { mutableStateOf(config.autoAcceptLotteryOrders) }

    var pakokkuImg by remember(config) { mutableStateOf(config.presentPakokkuImageBase64) }
    var dailyImg by remember(config) { mutableStateOf(config.presentDailyImageBase64) }
    var weeklyImg by remember(config) { mutableStateOf(config.presentWeeklyImageBase64) }
    var thaiImg by remember(config) { mutableStateOf(config.presentThaiImageBase64) }
    var atakeImg by remember(config) { mutableStateOf(config.presentAtakeImageBase64) }

    LaunchedEffect(config) {
        morningCutoff = config.morningCutoffMinutes.toString()
        eveningCutoff = config.eveningCutoffMinutes.toString()
        hot2DCsv = config.hotNumbers2D.joinToString(", ")
        hot3DCsv = config.hotNumbers3D.joinToString(", ")
        breakLimit2D = config.breakLimit2DKs.toString()
        breakLimit3D = config.breakLimit3DKs.toString()
        secAdminComm = config.secondAdminCommissionPct.toString()
        autoAcceptLottery = config.autoAcceptLotteryOrders
        pakokkuImg = config.presentPakokkuImageBase64
        dailyImg = config.presentDailyImageBase64
        weeklyImg = config.presentWeeklyImageBase64
        thaiImg = config.presentThaiImageBase64
        atakeImg = config.presentAtakeImageBase64
    }

    var activeGiftSlot by remember { mutableIntStateOf(0) }
    val giftImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeGiftImageUriToBase64(context, uri)
            if (encoded != null) {
                when (activeGiftSlot) {
                    0 -> pakokkuImg = encoded
                    1 -> dailyImg = encoded
                    2 -> weeklyImg = encoded
                    3 -> thaiImg = encoded
                    4 -> atakeImg = encoded
                }
                Toast.makeText(context, "ပုံထည့်ပြီးပါပြီ (သိမ်းဆည်းရန် Save နှိပ်ပါ)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "ပုံအရွယ်အစား ကြီးလွန်းနေပါသည်", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun saveRulesAndGifts() {
        val h2 = hot2DCsv.split(',', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val h3 = hot3DCsv.split(',', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        onSaveConfig(
            config.copy(
                morningCutoffMinutes = (morningCutoff.toIntOrNull() ?: config.morningCutoffMinutes).coerceIn(0, 180),
                eveningCutoffMinutes = (eveningCutoff.toIntOrNull() ?: config.eveningCutoffMinutes).coerceIn(0, 180),
                hotNumbers2D = h2,
                hotNumbers3D = h3,
                breakLimit2DKs = (breakLimit2D.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                breakLimit3DKs = (breakLimit3D.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                secondAdminCommissionPct = (secAdminComm.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0),
                autoAcceptLotteryOrders = autoAcceptLottery,
                presentPakokkuImageBase64 = pakokkuImg,
                presentDailyImageBase64 = dailyImg,
                presentWeeklyImageBase64 = weeklyImg,
                presentThaiImageBase64 = thaiImg,
                presentAtakeImageBase64 = atakeImg
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = sectionIdx == 0,
                onClick = { sectionIdx = 0 },
                leadingIcon = { Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("မနက် 12:01 (${morningOrders.size})") },
                modifier = Modifier.testTag("lottery_room_tab_morning")
            )
            FilterChip(
                selected = sectionIdx == 1,
                onClick = { sectionIdx = 1 },
                leadingIcon = { Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("ညနေ 4:30 (${eveningOrders.size})") },
                modifier = Modifier.testTag("lottery_room_tab_evening")
            )
            FilterChip(
                selected = sectionIdx == 2,
                onClick = { sectionIdx = 2 },
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("စည်းကမ်း/ကဒ်ပုံ & Live ထိန်းချုပ်") },
                modifier = Modifier.testTag("lottery_room_tab_control")
            )
        }

        if (sectionIdx == 0 || sectionIdx == 1) {
            val activeList = if (sectionIdx == 0) morningOrders else eveningOrders
            val sessionTitle = if (sectionIdx == 0) "မနက် 12:01 (2D ငွေကြေး စာရင်းရှင်းခန်း)" else "ညနေ 4:30 (2D/3D ငွေကြေး စာရင်းရှင်းခန်း)"
            val stakeTotal = activeList.filter { it.status != "rejected" }.sumOf { it.stakeKs }
            val payoutTotal = activeList.filter { it.status == "won" }.sumOf { it.actualPayoutKs }
            val netHouse = stakeTotal - payoutTotal

            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = sessionTitle,
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SessionNetPill("စုစုပေါင်းထိုးကြေး", formatKs(stakeTotal), ChampionshipGold, Modifier.weight(1f))
                                SessionNetPill("လျော်ကြေးပေး", formatKs(payoutTotal), Color(0xFFFCA5A5), Modifier.weight(1f))
                                SessionNetPill(
                                    "House Net",
                                    if (netHouse >= 0L) "+${formatKs(netHouse)}" else "-${formatKs(abs(netHouse))}",
                                    if (netHouse >= 0L) Color(0xFF34D399) else Color(0xFFFCA5A5),
                                    Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2D/3D အော်ဒါ အလိုအလျောက် လက်ခံမည်",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Switch(
                                    checked = autoAcceptLottery,
                                    onCheckedChange = { next ->
                                        autoAcceptLottery = next
                                        onSaveConfig(config.copy(autoAcceptLotteryOrders = next))
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.testTag("lottery_auto_accept_switch")
                                )
                            }
                        }
                    }
                }

                if (activeList.isEmpty()) {
                    item {
                        Text(
                            text = "ဤအချိန်ပိုင်းအတွက် 2D အော်ဒါ မရှိသေးပါ",
                            color = Color(0xFFB4C8BE),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    items(activeList, key = { it.id }) { order ->
                        LotteryOrderRoomCard(
                            order = order,
                            busy = busy,
                            onAccept = { onAcceptOrder(order.id, "Admin လက်ခံပြီး") },
                            onWin = { onRequestSettleWin(order) },
                            onLoss = { onSettleLoss(order, "စာရင်းပိတ်ပြီး") },
                            onReject = { onRejectOrder(order, "ပယ်ဖျက်ပြီး - ငွေပြန်အမ်းပြီး") }
                        )
                    }
                }

                if (sectionIdx == 1 && threeDOrders.isNotEmpty()) {
                    item {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "3D ထီ အော်ဒါများ (${threeDOrders.size})",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(threeDOrders, key = { "3d_${it.id}" }) { order ->
                        LotteryOrderRoomCard(
                            order = order,
                            busy = busy,
                            onAccept = { onAcceptOrder(order.id, "Admin လက်ခံပြီး") },
                            onWin = { onRequestSettleWin(order) },
                            onLoss = { onSettleLoss(order, "စာရင်းပိတ်ပြီး") },
                            onReject = { onRejectOrder(order, "ပယ်ဖျက်ပြီး - ငွေပြန်အမ်းပြီး") }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cutoff, Hot numbers, Break Limits & Auto-Accept Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "2D/3D ပိတ်ချိန်၊ ဟော့ဂဏန်း & ဘရိတ်ကန့်သတ်ချက်",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = ChampionshipGold,
                                unfocusedLabelColor = Color(0xFFB4C8BE)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = morningCutoff,
                                    onValueChange = { morningCutoff = it.filter { c -> c.isDigit() }.take(3) },
                                    label = { Text("မနက်ပိတ်ကြို (မိနစ်)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("lottery_morning_cutoff_input")
                                )
                                OutlinedTextField(
                                    value = eveningCutoff,
                                    onValueChange = { eveningCutoff = it.filter { c -> c.isDigit() }.take(3) },
                                    label = { Text("ညနေပိတ်ကြို (မိနစ်)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("lottery_evening_cutoff_input")
                                )
                            }
                            OutlinedTextField(
                                value = hot2DCsv,
                                onValueChange = { hot2DCsv = it },
                                label = { Text("2D ဟော့/ပိတ်ဂဏန်းများ (ကော်မာခံထည့်ပါ ဥပမာ 12, 59)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("lottery_hot_2d_input")
                            )
                            OutlinedTextField(
                                value = hot3DCsv,
                                onValueChange = { hot3DCsv = it },
                                label = { Text("3D ဟော့/ပိတ်ဂဏန်းများ (ဥပမာ 123, 888)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("lottery_hot_3d_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = breakLimit2D,
                                    onValueChange = { breakLimit2D = it.filter { c -> c.isDigit() } },
                                    label = { Text("2D Break Limit (Ks)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("lottery_break_2d_input")
                                )
                                OutlinedTextField(
                                    value = breakLimit3D,
                                    onValueChange = { breakLimit3D = it.filter { c -> c.isDigit() } },
                                    label = { Text("3D Break Limit (Ks)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("lottery_break_3d_input")
                                )
                            }
                            OutlinedTextField(
                                value = secAdminComm,
                                onValueChange = { secAdminComm = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                                label = { Text("Second Admin 2D/3D ကော်မရှင် (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("lottery_sec_admin_comm_input")
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                            Text(
                                text = "လက်ဆောင်ကဒ် ၅ မျိုး ဓာတ်ပုံများ (Device မှ ရွေးချယ်ရန်)",
                                color = ChampionshipGold,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            val giftSlots = listOf(
                                Triple(0, "ပခုက္ကူ ရွှေစွန်ညို", pakokkuImg),
                                Triple(1, "နေ့တိုက်ကဒ်", dailyImg),
                                Triple(2, "တစ်ပတ်စာကဒ်", weeklyImg),
                                Triple(3, "Thai Cards (နေ့တိုက်ထိုင်းကဒ်)", thaiImg),
                                Triple(4, "Atake Cards (အတိတ်စာရွက်)", atakeImg)
                            )
                            giftSlots.forEach { (slotIdx, title, b64) ->
                                val thumb = rememberGiftThumb(b64)
                                Surface(
                                    color = DeepPitchSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (b64.isBlank()) "ပုံမထည့်ရသေးပါ" else "ပုံထည့်ထားပြီး",
                                                color = if (b64.isBlank()) Color(0xFF94A3B8) else Color(0xFF34D399),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                activeGiftSlot = slotIdx
                                                giftImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("gift_pick_image_$slotIdx")
                                        ) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ပုံရွေး", color = ChampionshipGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (b64.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    when (slotIdx) {
                                                        0 -> pakokkuImg = ""
                                                        1 -> dailyImg = ""
                                                        2 -> weeklyImg = ""
                                                        3 -> thaiImg = ""
                                                        4 -> atakeImg = ""
                                                    }
                                                },
                                                modifier = Modifier.size(40.dp).testTag("gift_clear_image_$slotIdx")
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Clear", tint = AdminCrimson)
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { saveRulesAndGifts() },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("lottery_save_rules_gifts_button")
                            ) {
                                Text("စည်းကမ်း & လက်ဆောင်ကဒ်ပုံများ သိမ်းမည်", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Embedded 2D/3D Live, Calendar & Notification Control Room
                item {
                    Surface(
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().height(920.dp)
                    ) {
                        Admin2D3DControlRoomTab(
                            config = config,
                            live2DStatus = live2DStatus,
                            busy = busy,
                            onSyncFromApiNow = onSyncFromApiNow,
                            onSaveConfig = { updated ->
                                onSaveConfig(
                                    updated.copy(
                                        morningCutoffMinutes = (morningCutoff.toIntOrNull() ?: updated.morningCutoffMinutes).coerceIn(0, 180),
                                        eveningCutoffMinutes = (eveningCutoff.toIntOrNull() ?: updated.eveningCutoffMinutes).coerceIn(0, 180),
                                        hotNumbers2D = hot2DCsv.split(',', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                                        hotNumbers3D = hot3DCsv.split(',', ' ', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                                        breakLimit2DKs = (breakLimit2D.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                                        breakLimit3DKs = (breakLimit3D.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                                        secondAdminCommissionPct = (secAdminComm.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0),
                                        autoAcceptLotteryOrders = autoAcceptLottery,
                                        presentPakokkuImageBase64 = pakokkuImg,
                                        presentDailyImageBase64 = dailyImg,
                                        presentWeeklyImageBase64 = weeklyImg,
                                        presentThaiImageBase64 = thaiImg,
                                        presentAtakeImageBase64 = atakeImg
                                    )
                                )
                            },
                            onTriggerManualNoti = onTriggerManualNoti,
                            onSave2DCalendarDay = onSave2DCalendarDay,
                            onSave3DCalendarMonth = onSave3DCalendarMonth
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionNetPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepPitchSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = Color(0xFFB4C8BE), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            Text(value, color = color, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun LotteryOrderRoomCard(
    order: BetOrder,
    busy: Boolean,
    onAccept: () -> Unit,
    onWin: () -> Unit,
    onLoss: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PearlCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.customerName.ifBlank { "Member" }} • ${order.drawRound}",
                        color = InkDark,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimestamp(order.createdAt),
                        color = InkMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                StatusBadge(order.status)
            }
            Text(
                text = "ဂဏန်း: ${order.selections.joinToString(", ")}",
                color = PitchEmeraldDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "ထိုးကြေး: ${formatKs(order.stakeKs)} • ရနိုင်ချေ: ${formatKs(order.potentialPayoutKs)}",
                color = InkMuted,
                style = MaterialTheme.typography.bodySmall
            )
            if (order.status in listOf("pending", "accepted")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (order.status == "pending") {
                        Button(
                            onClick = onAccept,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).testTag("lottery_accept_${order.id}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("လက်ခံ", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = onWin,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).testTag("lottery_win_${order.id}")
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("အနိုင်", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onLoss,
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).testTag("lottery_loss_${order.id}")
                    ) {
                        Text("အရှုံး", color = AdminCrimson, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    if (order.status == "pending") {
                        IconButton(
                            onClick = onReject,
                            enabled = !busy,
                            modifier = Modifier.size(40.dp).testTag("lottery_reject_${order.id}")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Reject", tint = AdminCrimson)
                        }
                    }
                }
            }
        }
    }
}
