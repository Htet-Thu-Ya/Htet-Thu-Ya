package com.example.data.betting

import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.SportMatch
import com.example.data.util.MyanmarTimeUtil
import kotlin.math.roundToLong

data class CashOutQuote(
    val eligible: Boolean,
    val payoutKs: Long = 0L,
    val wonLegCount: Int = 0,
    val pendingLegCount: Int = 0,
    val totalLegs: Int = wonLegCount + pendingLegCount,
    val reason: String = ""
) {
    val wonLegsCount: Int get() = wonLegCount
}

object CashOutCalculator {

    fun evaluateQuote(
        order: BetOrder,
        matchesById: Map<String, SportMatch>,
        bettingConfig: BettingConfig,
        nowMs: Long = MyanmarTimeUtil.nowMs()
    ): CashOutQuote {
        if (!bettingConfig.cashOutEnabled) {
            return CashOutQuote(false, reason = "Cash Out ခေတ္တပိတ်ထားပါသည်")
        }
        if (order.cashedOut || order.status !in listOf("pending", "accepted")) {
            return CashOutQuote(false, reason = "စာရင်းရှင်းပြီးဖြစ်၍ Cash Out မရနိုင်ပါ")
        }
        if (order.orderType !in listOf("parlay", "one_express", "five_five_five") || order.matchIds.size < 2) {
            return CashOutQuote(false, reason = "၂ ပွဲနှင့်အထက် မောင်းစလစ်များသာ Cash Out ရနိုင်ပါသည်")
        }
        if (order.matchIds.size != order.selections.size) {
            return CashOutQuote(false, reason = "ပွဲစဉ်ဒေတာ မပြည့်စုံပါ")
        }

        var accumulatedFactor = 1.0
        var wonLegCount = 0
        var pendingLegCount = 0

        for (i in order.selections.indices) {
            val match = matchesById[order.matchIds[i]]
                ?: return CashOutQuote(false, reason = "ပွဲစဉ်ဒေတာ မရှိပါ")
            if (match.status == "finished") {
                val pickSide = AutoSettleEngine.resolvePickSide(order.pickKeys.getOrNull(i), order.selections[i], match)
                    ?: return CashOutQuote(false, reason = "ရွေးချယ်မှု ဖတ်မရပါ")
                val ratio = when (pickSide) {
                    "w1" -> if (match.homeScore > match.awayScore) 1.0 else -1.0
                    "draw" -> if (match.homeScore == match.awayScore) 1.0 else -1.0
                    "w2" -> if (match.awayScore > match.homeScore) 1.0 else -1.0
                    "home", "away" -> AutoSettleEngine.evaluateHandicapLeg(match, pickSide)
                    "over", "under" -> AutoSettleEngine.evaluateGoalLineLeg(match, pickSide)
                    else -> null
                } ?: return CashOutQuote(false, reason = "ရလဒ်တွက်မရပါ")

                if (ratio <= -0.999) {
                    return CashOutQuote(false, reason = "ရှုံးပွဲပါဝင်နေသဖြင့် Cash Out မရနိုင်ပါ")
                }

                val legOdds = when (pickSide) {
                    "w1" -> match.win1Odds
                    "draw" -> match.drawOdds
                    "w2" -> match.win2Odds
                    "over" -> if (match.boardSource == "one_express") match.overOdds else match.goalOdds
                    "under" -> if (match.boardSource == "one_express") match.underOdds else match.goalOdds
                    "home", "away" -> match.bodyOdds
                    else -> match.goalOdds
                }.coerceAtLeast(1.0)

                val legReturnMult = if (ratio >= 0.0) {
                    1.0 + (legOdds - 1.0) * ratio
                } else {
                    (1.0 + ratio).coerceAtLeast(0.0)
                }
                accumulatedFactor *= legReturnMult
                if (ratio > 0.001) {
                    wonLegCount++
                }
            } else {
                // Remaining match must NOT already be live or started
                if (match.status != "open" || MyanmarTimeUtil.isMatchStartedOrExpired(match, nowMs)) {
                    return CashOutQuote(false, reason = "ကျန်ပွဲစဉ် ကစားနေပြီဖြစ်၍ Cash Out ပိတ်ထားပါသည်")
                }
                pendingLegCount++
            }
        }

        if (wonLegCount <= 0 || pendingLegCount <= 0) {
            return CashOutQuote(
                false,
                wonLegCount = wonLegCount,
                pendingLegCount = pendingLegCount,
                reason = "အနည်းဆုံး ၁ ပွဲနိုင်ပြီး ကျန်ပွဲမစမီမှ Cash Out ပြုလုပ်နိုင်ပါသည်"
            )
        }

        val rawAccruedKs = order.stakeKs.toDouble() * accumulatedFactor
        val marginFactor = (1.0 - (bettingConfig.cashOutMarginPct.coerceIn(0.0, 50.0) / 100.0))
        val offerKs = (rawAccruedKs * marginFactor)
            .roundToLong()
            .coerceIn(100L, order.potentialPayoutKs.coerceAtLeast(100L))

        return if (offerKs >= 100L && offerKs < order.potentialPayoutKs) {
            CashOutQuote(
                eligible = true,
                payoutKs = offerKs,
                wonLegCount = wonLegCount,
                pendingLegCount = pendingLegCount,
                reason = "${wonLegCount} ပွဲနိုင်ပြီး • ကြိုတင်ငွေထုတ်ရန် အသင့်"
            )
        } else {
            CashOutQuote(false, reason = "Cash Out ပမာဏ တွက်ချက်၍ မရနိုင်ပါ")
        }
    }
}
