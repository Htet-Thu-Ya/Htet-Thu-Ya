package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AvailableApkUpdate
import com.example.data.model.ReferralConfig
import com.example.data.model.ReferralRecord
import com.example.data.model.UserAccount
import com.example.data.network.ApkDownloadHelper
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatKs
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.DeepPitchSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchEmeraldDark
import kotlinx.coroutines.launch

@Composable
fun CustomerReferralScreen(
    account: UserAccount?,
    referralConfig: ReferralConfig,
    referrals: List<ReferralRecord>,
    appName: String,
    isAdmin: Boolean = false,
    availableApkUpdate: AvailableApkUpdate? = null,
    apkDownloadUrl: String = AppUpdateConfig.DEFAULT_APK_DOWNLOAD_URL,
    busy: Boolean,
    onRedeemReferralCode: (String, () -> Unit) -> Unit,
    onOpenUpdateDialog: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var friendCodeInput by remember { mutableStateOf("") }
    var directDownloading by remember { mutableStateOf(false) }
    var directDownloadProgress by remember { mutableIntStateOf(0) }
    var directDownloadError by remember { mutableStateOf<String?>(null) }

    val myCode = account?.referralCode.orEmpty()
    val completedCount = remember(referrals) { referrals.count { it.status == "completed" } }
    val pendingCount = remember(referrals) { referrals.count { it.status != "completed" } }
    val nextTierPoints = remember(referralConfig, completedCount) {
        referralConfig.pointsForCompletedCount(completedCount)
    }
    val tiers = referralConfig.tierPoints.ifEmpty { listOf(100L, 150L, 250L) }
    val resolvedApkUrl = remember(availableApkUpdate, apkDownloadUrl) {
        ApkDownloadHelper.toDirectDownloadUrl(
            availableApkUpdate?.downloadUrl?.ifBlank { apkDownloadUrl } ?: apkDownloadUrl
        ).ifBlank { AppUpdateConfig.DEFAULT_APK_DOWNLOAD_URL }
    }
    val displayAppName = appName.ifBlank { "လိုတရ" }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. My Referral Code Hero Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                    border = BorderStroke(1.2.dp, ChampionshipGold.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("referral_hero_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, tint = ChampionshipGold)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "သူငယ်ချင်းမိတ်ဆက် Code စနစ်",
                                    color = ChampionshipGold,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "နှစ်ဦးနှစ်ဖက် လက်ဆောင်ပွိုင့် ရယူပါ",
                                    color = Color(0xFFB4C8BE),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Surface(
                                color = PitchEmeraldDark,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "ပြီးဆုံး $completedCount",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            color = DeepPitchSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "မိမိ၏ မိတ်ဆက် Code",
                                    color = Color(0xFFB4C8BE),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = myCode.ifBlank { "သတ်မှတ်နေဆဲ..." },
                                    color = ChampionshipGold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "လက်ရှိပွိုင့်: ${account?.rewardPoints ?: 0L} Pts • နောက်တစ်ဦးအတွက် +${nextTierPoints} Pts",
                                    color = Color(0xFF6EE7B7),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = myCode.isNotBlank(),
                                onClick = {
                                    clipboard.setText(AnnotatedString(myCode))
                                    Toast.makeText(context, "မိတ်ဆက် Code ($myCode) ကူးယူပြီးပါပြီ", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, ChampionshipGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_copy_code_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Code ကူးမည်", color = ChampionshipGold, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                enabled = myCode.isNotBlank(),
                                onClick = {
                                    val shareBody = buildString {
                                        append("$displayAppName App တွင် ကျွန်ုပ်၏ မိတ်ဆက် Code ($myCode) ဖြင့် ဝင်ရောက်ကစားပါ!\n")
                                        append("ပထမဆုံးအကြိမ် ${formatKs(referralConfig.minDepositKs)} နှင့်အထက် ငွေသွင်းပြီးသည်နှင့် ")
                                        append("${referralConfig.welcomeBonusPoints} Pts ကြိုဆိုဆုကြေး ရရှိပါမည်။\n")
                                        append("Download: $resolvedApkUrl")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "$displayAppName Referral Code: $myCode")
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "မိတ်ဆက် Code မျှဝေမည်"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_share_code_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ဖိတ်ခေါ်မည်", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2. Redeem Friend Code
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PearlCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = PitchEmeraldDark)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "သူငယ်ချင်း Code ထည့်သွင်းရန်",
                                color = InkDark,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val alreadyLinkedCode = account?.referredByCode.orEmpty()
                        if (alreadyLinkedCode.isNotBlank()) {
                            Surface(
                                color = if (account?.referralRewardGranted == true) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (account?.referralRewardGranted == true) PitchEmeraldDark else Color(0xFFB45309)
                                    )
                                    Column {
                                        Text(
                                            text = "ချိတ်ဆက်ပြီး Code: $alreadyLinkedCode",
                                            color = InkDark,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (account?.referralRewardGranted == true) {
                                                "ဆုကြေးပွိုင့် +${referralConfig.welcomeBonusPoints} Pts ရရှိပြီးပါပြီ"
                                            } else {
                                                "ပထမဆုံးအကြိမ် ${formatKs(referralConfig.minDepositKs)} နှင့်အထက် ငွေသွင်းအတည်ပြုပြီးပါက ဆုကြေးပွိုင့် ရရှိပါမည်"
                                            },
                                            color = InkMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "သူငယ်ချင်းပေးပို့သော Code ကို ထည့်သွင်းပြီး ပထမဆုံး ${formatKs(referralConfig.minDepositKs)} ငွေသွင်းပါက နှစ်ဦးစလုံး ပွိုင့်ရရှိပါမည်။",
                                color = InkMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { friendCodeInput = it.uppercase().take(16) },
                                    label = { Text("မိတ်ဆက် Code (ဥပမာ LTY-1234)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = InkDark,
                                        unfocusedTextColor = InkDark
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("referral_redeem_input")
                                )
                                Button(
                                    onClick = {
                                        onRedeemReferralCode(friendCodeInput.trim()) {
                                            friendCodeInput = ""
                                        }
                                    },
                                    enabled = !busy && friendCodeInput.trim().length >= 4,
                                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("referral_redeem_submit_button")
                                ) {
                                    Text("အတည်ပြု", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Tiered Reward Structure & Rules
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "အဆင့်အလိုက် ဆုကြေးပွိုင့်စနစ် (Tier Rewards)",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val t1 = tiers.getOrElse(0) { 100L }
                            val t2 = tiers.getOrElse(1) { t1 }
                            val t3 = tiers.getOrElse(2) { t2 }
                            ReferralTierBadge("၁ - ၄ ဦး", "+$t1 Pts", Modifier.weight(1f), completedCount < 4)
                            ReferralTierBadge("၅ - ၁၀ ဦး", "+$t2 Pts", Modifier.weight(1f), completedCount in 4..9)
                            ReferralTierBadge("၁၁ ဦး+", "+$t3 Pts", Modifier.weight(1f), completedCount >= 10)
                        }
                        Text(
                            text = "• မိတ်ဆက်ခံသူ (သူငယ်ချင်း) ကြိုဆိုဆုကြေး: +${referralConfig.welcomeBonusPoints} Pts (အနည်းဆုံးငွေသွင်း ${formatKs(referralConfig.minDepositKs)})",
                            color = Color(0xFF6EE7B7),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (referralConfig.termsText.isNotBlank()) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            Text(
                                text = referralConfig.termsText,
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // 4. Invited Friends History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "မိတ်ဆက်ထားသော သူငယ်ချင်းများ (${referrals.size})",
                        color = ChampionshipGold,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "စောင့်ဆိုင်း $pendingCount • ရရှိပြီး $completedCount",
                        color = Color(0xFFB4C8BE),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (referrals.isEmpty()) {
                item {
                    Surface(
                        color = DeepPitchSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "မိတ်ဆက်ထားသော သူငယ်ချင်းစာရင်း မရှိသေးပါ — မိမိ Code ကို မျှဝေ၍ ပွိုင့်များ စုဆောင်းလိုက်ပါ။",
                            color = Color(0xFFB4C8BE),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(referrals, key = { it.id }) { rec ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PearlCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.refereeName.ifBlank { "Member" },
                                    color = InkDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Code: ${rec.referrerCode} • ${formatTimestamp(rec.createdAt)}",
                                    color = InkMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusBadge(if (rec.status == "completed") "won" else "pending")
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (rec.status == "completed") "+${rec.rewardPointsReferrer} Pts" else "ငွေသွင်းစောင့်ဆိုင်း",
                                    color = if (rec.status == "completed") PitchEmeraldDark else Color(0xFFB45309),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 5. APK Direct Download & Share Hub (moved from Home)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("referral_direct_apk_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "APK တိုက်ရိုက်ဒေါင်းရန် & မျှဝေရန်",
                            color = ChampionshipGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Link နှိပ်၍ တိုက်ရိုက်ဒေါင်းနိုင်သလို ဖုန်းထဲမှ APK ဖိုင်ကိုပါ တိုက်ရိုက် ရှယ်ပို့နိုင်ပါသည်။",
                            color = Color(0xFFB4C8BE),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (directDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (directDownloadProgress > 0) {
                                    LinearProgressIndicator(
                                        progress = { directDownloadProgress / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "APK ဒေါင်းလုဒ်ဆွဲနေသည်... $directDownloadProgress%",
                                        color = Color(0xFF34D399),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                        if (directDownloadError != null) {
                            Text(
                                text = directDownloadError!!,
                                color = Color(0xFFFCA5A5),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                enabled = !directDownloading,
                                onClick = {
                                    if (availableApkUpdate != null) {
                                        onOpenUpdateDialog()
                                    } else {
                                        directDownloading = true
                                        directDownloadProgress = 0
                                        directDownloadError = null
                                        scope.launch {
                                            ApkDownloadHelper.downloadApkToCache(
                                                context = context,
                                                rawUrl = resolvedApkUrl,
                                                onProgress = { pct -> directDownloadProgress = pct }
                                            ).onSuccess { file ->
                                                directDownloading = false
                                                ApkDownloadHelper.installApkFile(context, file)
                                                    .onFailure { err ->
                                                        directDownloadError = err.localizedMessage
                                                    }
                                            }.onFailure { err ->
                                                directDownloading = false
                                                directDownloadError = err.localizedMessage ?: "APK တိုက်ရိုက်ဒေါင်း၍မရပါ"
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_direct_apk_download_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("APK ဒေါင်းမည်", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareText = ApkDownloadHelper.buildApkShareText(
                                        appName = displayAppName,
                                        rawUrl = resolvedApkUrl,
                                        versionLabel = availableApkUpdate?.versionLabel.orEmpty()
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "$displayAppName APK Direct Download")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Direct APK Link မျှဝေမည်"))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_share_direct_link_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Link ရှယ်မည်", color = Color(0xFF34D399), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val shareText = ApkDownloadHelper.buildApkShareText(
                                    appName = displayAppName,
                                    rawUrl = resolvedApkUrl,
                                    versionLabel = availableApkUpdate?.versionLabel.orEmpty()
                                )
                                clipboard.setText(AnnotatedString(shareText))
                                Toast.makeText(context, "Customer Share Link ကူးယူပြီးပါပြီ", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("referral_copy_share_link_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFFD7EAE1), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Link ကူးယူမည် (${ApkDownloadHelper.CUSTOMER_SHARE_DEEP_LINK})", color = Color(0xFFD7EAE1), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ApkDownloadHelper.shareInstalledApkFile(context, displayAppName)
                                        .onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.localizedMessage ?: "APK ဖိုင်တိုက်ရိုက်ရှယ်၍မရပါ",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("referral_share_apk_file_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("APK ဖိုင်တိုက်ရိုက်ပို့မည် (Install Ready .apk)", color = ChampionshipGold, maxLines = 1)
                        }
                        if (isAdmin) {
                            HorizontalDivider(color = Color(0xFF1F473A))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val adminLink = ApkDownloadHelper.buildAdminPortalLink()
                                        clipboard.setText(AnnotatedString(adminLink))
                                        Toast.makeText(context, "Admin Link ကူးယူပြီး: $adminLink", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("referral_copy_admin_link_button")
                                ) {
                                    Icon(Icons.Default.Link, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Admin Link ကူး", color = ChampionshipGold, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val adminLink = ApkDownloadHelper.buildAdminPortalLink()
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "$displayAppName Admin Portal Link")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "$displayAppName Admin Link: $adminLink\nApp Download: $resolvedApkUrl"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Admin Link မျှဝေမည်"))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("referral_share_admin_link_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Admin Link ရှယ်", color = Color(0xFF34D399), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReferralTierBadge(
    tierRange: String,
    rewardLabel: String,
    modifier: Modifier = Modifier,
    active: Boolean
) {
    Surface(
        color = if (active) PitchEmeraldDark else DeepPitchSurface,
        border = BorderStroke(1.dp, if (active) ChampionshipGold else Color(0xFF284236)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tierRange,
                color = if (active) Color.White else Color(0xFFB4C8BE),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = rewardLabel,
                color = ChampionshipGold,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
