package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.betting.KyayFormatter
import com.example.data.model.BettingConfig
import com.example.data.model.SportMatch
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.NumberFormat
import java.util.Locale

data class BetConfirmLegItem(
    val matchId: String,
    val homeTeam: String,
    val awayTeam: String,
    val kyayBadgeText: String,
    val kyayAnchor: String, // "top", "bottom", "center"
    val selectedChoiceText: String
)

fun buildBetConfirmLegItems(
    picks: List<MatchPick>,
    matchesById: Map<String, SportMatch>,
    orderType: String
): List<BetConfirmLegItem> {
    return picks.map { pick ->
        val m = matchesById[pick.matchId]
        if (m == null) {
            BetConfirmLegItem(
                matchId = pick.matchId,
                homeTeam = pick.label,
                awayTeam = "",
                kyayBadgeText = BettingConfig.formatMultiplierLabel(pick.odds),
                kyayAnchor = "center",
                selectedChoiceText = pick.label
            )
        } else {
            val handicapInfo = KyayFormatter.formatHandicap(m)
            val bodyKyay = formatFiveFiveFiveYellowKyay(handicapInfo.normalizedLine)
            val goalKyay = formatFiveFiveFiveYellowKyay(m.goalLine.ifBlank { "2.5" })
            val isGoalPick = pick.pickKey == "over" || pick.pickKey == "under"
            val is1x2Pick = pick.pickKey in listOf("w1", "draw", "w2")
            val badgeText = when {
                is1x2Pick -> BettingConfig.formatMultiplierLabel(pick.odds)
                isGoalPick -> "( $goalKyay )"
                else -> "( $bodyKyay )"
            }
            val anchor = when {
                isGoalPick || is1x2Pick -> "center"
                handicapInfo.favIsHome -> "top"
                else -> "bottom"
            }
            val choiceText = when (pick.pickKey) {
                "home" -> m.homeTeam
                "away" -> m.awayTeam
                "over" -> "ဂိုးပေါ်"
                "under" -> "ဂိုးအောက်"
                "w1" -> m.homeTeam
                "draw" -> "သရေ"
                "w2" -> m.awayTeam
                else -> pick.label
            }
            BetConfirmLegItem(
                matchId = m.id,
                homeTeam = m.homeTeam,
                awayTeam = m.awayTeam,
                kyayBadgeText = badgeText,
                kyayAnchor = anchor,
                selectedChoiceText = choiceText
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetConfirmationTableDialog(
    items: List<BetConfirmLegItem>,
    stakeKs: Long,
    estimatedNetPayoutKs: Long,
    netMultiplier: Double,
    isParlay: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmSubmit: () -> Unit
) {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    val tableHeaderDark = Color(0xFF4F5451)
    val topBarDark = Color(0xFF2D312E)
    val gridBorder = Color(0xFFD1D5DB)
    val summaryGray = Color(0xFF9EA3A1)
    val kyayBlue = Color(0xFF1976D2)

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = Color(0xFFF3F4F6),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isParlay) "မောင်းအတည်ပြု (${items.size} ပွဲ)" else "ဘော်ဒီ/ဂိုးပေါင်း အတည်ပြု",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!busy) onDismiss() },
                            modifier = Modifier.testTag("confirm_bet_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarDark,
                        titleContentColor = Color.White
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .widthIn(max = 640.dp)
                ) {
                    // Header row: စဉ် | ပွဲစဉ်များ | ရွေးထားသောပွဲများ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .background(tableHeaderDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.14f)
                                .fillMaxHeight()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "စဉ်",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        VerticalDivider(thickness = 1.dp, color = gridBorder)
                        Box(
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxHeight()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ပွဲစဉ်များ",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        VerticalDivider(thickness = 1.dp, color = gridBorder)
                        Box(
                            modifier = Modifier
                                .weight(0.31f)
                                .fillMaxHeight()
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ရွေးထားသောပွဲများ",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Table Rows
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.White)
                    ) {
                        itemsIndexed(items) { idx, item ->
                            val rowBg = if (idx % 2 == 0) Color(0xFFF6F6F6) else Color.White
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .background(rowBg)
                            ) {
                                // Column 1: စဉ်
                                Box(
                                    modifier = Modifier
                                        .weight(0.14f)
                                        .fillMaxHeight()
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = Color(0xFF111827),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                VerticalDivider(thickness = 1.dp, color = gridBorder)

                                // Column 2: ပွဲစဉ်များ (Home Vs Away + Blue Myanmar Kyay)
                                Row(
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = item.homeTeam,
                                            color = Color(0xFF111827),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Normal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Vs",
                                            color = Color(0xFF374151),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (item.awayTeam.isNotBlank()) {
                                            Text(
                                                text = item.awayTeam,
                                                color = Color(0xFF111827),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Normal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    val badgeAlign = when (item.kyayAnchor) {
                                        "top" -> Alignment.Top
                                        "bottom" -> Alignment.Bottom
                                        else -> Alignment.CenterVertically
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(vertical = 2.dp),
                                        contentAlignment = when (badgeAlign) {
                                            Alignment.Top -> Alignment.TopEnd
                                            Alignment.Bottom -> Alignment.BottomEnd
                                            else -> Alignment.CenterEnd
                                        }
                                    ) {
                                        Text(
                                            text = item.kyayBadgeText,
                                            color = kyayBlue,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            maxLines = 2
                                        )
                                    }
                                }

                                VerticalDivider(thickness = 1.dp, color = gridBorder)

                                // Column 3: ရွေးထားသောပွဲများ
                                Box(
                                    modifier = Modifier
                                        .weight(0.31f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item.selectedChoiceText,
                                        color = Color(0xFF111827),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = gridBorder)
                        }

                        // Summary & Buttons footer inside scroll so even long parlays look clean
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF3F4F6))
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Summary row 1: လောင်းငွေ
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.38f)
                                            .heightIn(min = 44.dp)
                                            .background(summaryGray)
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "လောင်းငွေ",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(0.62f)
                                            .heightIn(min = 44.dp)
                                            .background(summaryGray)
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${formatter.format(stakeKs)} Ks",
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Summary row 2: ခန့်မှန်း နိုင်ငွေ
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.38f)
                                            .heightIn(min = 44.dp)
                                            .background(summaryGray)
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "ခန့်မှန်း နိုင်ငွေ",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(0.62f)
                                            .heightIn(min = 44.dp)
                                            .background(summaryGray)
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${formatter.format(estimatedNetPayoutKs)} Ks (${BettingConfig.formatMultiplierLabel(netMultiplier)})",
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                // Two pill buttons: Red မလုပ်တော့ပါ | Green အတည်ပြုမည်။
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = onDismiss,
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFF44336),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(28.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .testTag("confirm_bet_cancel_button")
                                    ) {
                                        Text(
                                            text = "မလုပ်တော့ပါ",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = onConfirmSubmit,
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4CAF50),
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(28.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .testTag("confirm_bet_submit_button")
                                    ) {
                                        if (busy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.height(20.dp).width(20.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(
                                                text = "အတည်ပြုမည်။",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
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
}
