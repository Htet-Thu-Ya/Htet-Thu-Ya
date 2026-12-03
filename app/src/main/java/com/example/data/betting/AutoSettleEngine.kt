package com.example.data.betting

import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.Live2DStatus
import com.example.data.model.Lottery2D3DControlConfig
import com.example.data.model.LotteryDraw
import com.example.data.model.SportMatch
import com.example.data.util.MyanmarTimeUtil
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

sealed interface AutoSettleDecision {
    data class Win(val grossPayoutKs: Long, val note: String, val isNetPayout: Boolean = false) : AutoSettleDecision
    data class PushRefund(val note: String) : AutoSettleDecision
    data class PartialReturn(val returnKs: Long, val note: String) : AutoSettleDecision
    data class Loss(val note: String) : AutoSettleDecision
    data object NotReady : AutoSettleDecision
}

enum class LegOutcome {
    WON, HALF_WON, PUSH, HALF_LOST, LOST, PENDING
}

data class AutoSettleSummary(
    val settledCount: Int = 0,
    val wonCount: Int = 0,
    val lostCount: Int = 0,
    val pushCount: Int = 0
)

data class PayoutSimulationResult(
    val legOutcome: LegOutcome,
    val ratio: Double,
    val stakeKs: Long,
    val grossReturnKs: Long,
    val commissionKs: Long,
    val netReturnKs: Long,
    val customerNetProfitKs: Long,
    val houseProfitLossKs: Long,
    val outcomeLabelMm: String
)

data class ParlaySimLegInput(
    val marketType: String, // "body", "goal", "1x2"
    val lineText: String,
    val pickSide: String, // "home","away","over","under","w1","draw","w2"
    val odds: Double,
    val homeScore: Long,
    val awayScore: Long
)

object AutoSettleEngine {

    private data class LineSpec(
        val baseGoal: Double,
        val kyaySignedPct: Double? // e.g. +0.50 for "-0+50", -0.30 for "3-30"
    )

    fun evaluate(
        order: BetOrder,
        matchesById: Map<String, SportMatch>,
        draws: List<LotteryDraw>,
        bettingConfig: BettingConfig = BettingConfig(),
        live2DConfig: Lottery2D3DControlConfig? = null,
        live2DStatus: Live2DStatus? = null,
        nowMs: Long = MyanmarTimeUtil.nowMs()
    ): AutoSettleDecision {
        if (order.status !in listOf("pending", "accepted")) return AutoSettleDecision.NotReady
        return when (order.orderType) {
            "three_d" -> evaluateLottery(order, draws, digitCount = 3, label = "3D", live2DConfig = null, live2DStatus = null, nowMs = nowMs)
            "two_d" -> evaluateLottery(order, draws, digitCount = 2, label = "2D", live2DConfig = live2DConfig, live2DStatus = live2DStatus, nowMs = nowMs)
            "body_goal", "parlay", "one_express", "five_five_five" -> evaluateSports(order, matchesById, bettingConfig)
            else -> AutoSettleDecision.NotReady
        }
    }

    private fun evaluateLottery(
        order: BetOrder,
        draws: List<LotteryDraw>,
        digitCount: Int,
        label: String,
        live2DConfig: Lottery2D3DControlConfig?,
        live2DStatus: Live2DStatus?,
        nowMs: Long
    ): AutoSettleDecision {
        val round = order.drawRound.trim()
        val isMorningRound = round.contains("12:01") || round.contains("နေ့လည်") || round.contains("မနက်")
        val isEveningRound = round.contains("4:30") || round.contains("16:30") || round.contains("ညနေ")

        val draw = draws.firstOrNull { d ->
            d.status == "finished" &&
                d.winningNumber.trim().length == digitCount &&
                (round.isBlank() ||
                    d.roundTitle.equals(round, ignoreCase = true) ||
                    (isMorningRound && d.roundTitle.contains("12:01")) ||
                    (isEveningRound && (d.roundTitle.contains("4:30") || d.roundTitle.contains("16:30"))))
        }

        val resolvedWinNum: String
        val resolvedMultiplier: Double
        val sessionTag: String
        if (draw != null) {
            resolvedWinNum = draw.winningNumber.trim()
            resolvedMultiplier = draw.payoutMultiplier
            sessionTag = draw.roundTitle.ifBlank { label }
        } else if (digitCount == 2) {
            val todayIso = MyanmarTimeUtil.todayIsoDate(nowMs)
            val embeddedDate = Regex("""\d{4}-\d{2}-\d{2}""").find(round)?.value
            val createdDate = order.createdAt?.toDate()?.time?.let { MyanmarTimeUtil.formatMatchDateIso(it) }
            val targetDate = embeddedDate ?: createdDate ?: todayIso
            // Only auto-settle from today's live feed if targetDate matches today
            if (targetDate > todayIso) return AutoSettleDecision.NotReady
            val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Yangon")).apply { timeInMillis = nowMs }
            val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val twoDigitRegex = Regex("""^\d{2}$""")
            val isManualRoom = live2DConfig != null && !live2DConfig.autoMode

            val candidate = when {
                isMorningRound -> {
                    val mVal = if (isManualRoom) {
                        live2DConfig?.m1201Twod?.trim().orEmpty()
                    } else {
                        live2DStatus?.morning1201?.trim().orEmpty()
                            .ifBlank { live2DConfig?.m1201Twod?.trim().orEmpty() }
                    }
                    val timePassed = isManualRoom || targetDate < todayIso || minutesOfDay >= (12 * 60 + 1)
                    if (timePassed && targetDate == todayIso && twoDigitRegex.matches(mVal)) mVal else ""
                }
                isEveningRound -> {
                    val eVal = if (isManualRoom) {
                        live2DConfig?.e430Twod?.trim().orEmpty()
                    } else {
                        live2DStatus?.evening430?.trim().orEmpty()
                            .ifBlank { live2DConfig?.e430Twod?.trim().orEmpty() }
                    }
                    val timePassed = isManualRoom || targetDate < todayIso || minutesOfDay >= (16 * 60 + 30)
                    if (timePassed && targetDate == todayIso && twoDigitRegex.matches(eVal)) eVal else ""
                }
                else -> {
                    if (isManualRoom && targetDate == todayIso) {
                        val lVal = live2DConfig?.liveTwod?.trim().orEmpty()
                        if (twoDigitRegex.matches(lVal)) lVal else ""
                    } else ""
                }
            }
            if (!twoDigitRegex.matches(candidate)) return AutoSettleDecision.NotReady
            resolvedWinNum = candidate
            resolvedMultiplier = order.multiplier.takeIf { it > 1.0 } ?: 80.0
            sessionTag = if (isMorningRound) "2D 12:01 PM" else if (isEveningRound) "2D 4:30 PM" else label
        } else {
            return AutoSettleDecision.NotReady
        }

        val regex = Regex("""(\d{$digitCount})""")
        val stakeRegex = Regex("""\((\d[\d,]*)\s*Ks\)""")

        var matchedCount = 0
        var matchedGrossKs = 0.0
        val defaultStakePerPick = if (order.selections.isNotEmpty()) {
            order.stakeKs.toDouble() / order.selections.size.toDouble()
        } else {
            order.stakeKs.toDouble()
        }

        order.selections.forEach { sel ->
            val pickedNum = regex.find(sel)?.groupValues?.get(1) ?: return@forEach
            val pickStake = stakeRegex.find(sel)?.groupValues?.get(1)
                ?.replace(",", "")?.toDoubleOrNull() ?: defaultStakePerPick
            if (pickedNum == resolvedWinNum) {
                matchedCount++
                matchedGrossKs += pickStake * resolvedMultiplier
            }
        }

        return if (matchedCount > 0) {
            val gross = matchedGrossKs.roundToLong().coerceAtLeast(order.stakeKs)
            AutoSettleDecision.Win(
                grossPayoutKs = gross,
                note = "အလိုအလျောက် $sessionTag ထွက်ဂဏန်း $resolvedWinNum အနိုင်"
            )
        } else {
            AutoSettleDecision.Loss(
                note = "အလိုအလျောက် $sessionTag ထွက်ဂဏန်း $resolvedWinNum ရှုံး"
            )
        }
    }

    fun evaluateLegOutcome(
        pickKey: String?,
        selection: String,
        match: SportMatch?
    ): LegOutcome {
        if (match == null || match.status != "finished") return LegOutcome.PENDING
        val pickSide = resolvePickSide(pickKey, selection, match) ?: return LegOutcome.PENDING
        val ratio = when (pickSide) {
            "w1" -> if (match.homeScore > match.awayScore) 1.0 else -1.0
            "draw" -> if (match.homeScore == match.awayScore) 1.0 else -1.0
            "w2" -> if (match.awayScore > match.homeScore) 1.0 else -1.0
            "home", "away" -> evaluateHandicapLeg(match, pickSide)
            "over", "under" -> evaluateGoalLineLeg(match, pickSide)
            else -> null
        } ?: return LegOutcome.PENDING

        return when {
            ratio >= 0.999 -> LegOutcome.WON
            ratio > 0.001 -> LegOutcome.HALF_WON
            ratio in -0.001..0.001 -> LegOutcome.PUSH
            ratio > -0.999 -> LegOutcome.HALF_LOST
            else -> LegOutcome.LOST
        }
    }

    private fun evaluateSports(
        order: BetOrder,
        matchesById: Map<String, SportMatch>,
        bettingConfig: BettingConfig = BettingConfig()
    ): AutoSettleDecision {
        if (order.matchIds.isEmpty() || order.selections.isEmpty()) return AutoSettleDecision.NotReady
        if (order.matchIds.size != order.selections.size) return AutoSettleDecision.NotReady

        var combinedReturnFactor = 1.0
        var activeNonPushLegs = 0
        var allActiveFullWins = true
        var hasLoss = false
        var hasUnfinishedLeg = false
        val finishedLossSummaries = mutableListOf<String>()
        val legSummaries = mutableListOf<String>()
        val useMyanmarBase = order.orderType in listOf("body_goal", "parlay", "five_five_five")

        for (i in order.selections.indices) {
            val matchId = order.matchIds[i]
            val match = matchesById[matchId]
            if (match == null || match.status != "finished") {
                hasUnfinishedLeg = true
                continue
            }

            val pickSide = resolvePickSide(order.pickKeys.getOrNull(i), order.selections[i], match)
            if (pickSide == null) {
                hasUnfinishedLeg = true
                continue
            }

            val legScoreRatio = when (pickSide) {
                "w1" -> if (match.homeScore > match.awayScore) 1.0 else -1.0
                "draw" -> if (match.homeScore == match.awayScore) 1.0 else -1.0
                "w2" -> if (match.awayScore > match.homeScore) 1.0 else -1.0
                "home", "away" -> evaluateHandicapLeg(match, pickSide)
                "over", "under" -> evaluateGoalLineLeg(match, pickSide)
                else -> null
            }
            if (legScoreRatio == null) {
                hasUnfinishedLeg = true
                continue
            }

            val scoreTag = "${match.homeTeam} ${match.homeScore}-${match.awayScore} ${match.awayTeam}"
            legSummaries.add(scoreTag)

            if (legScoreRatio <= -0.999) {
                hasLoss = true
                finishedLossSummaries.add(scoreTag)
                combinedReturnFactor = 0.0
                break
            } else {
                val legOdds = if (order.netPayoutLocked && (useMyanmarBase || pickSide in listOf("home", "away"))) {
                    2.0
                } else {
                    when (pickSide) {
                        "w1" -> match.win1Odds
                        "draw" -> match.drawOdds
                        "w2" -> match.win2Odds
                        "over" -> match.overOdds
                        "under" -> match.underOdds
                        "home", "away" -> match.bodyOdds
                        else -> match.goalOdds
                    }.coerceAtLeast(1.0)
                }
                if (abs(legScoreRatio) > 0.001) {
                    activeNonPushLegs++
                    if (legScoreRatio < 0.999) allActiveFullWins = false
                }
                // Convert leg score ratio (-1..+1) into cash return multiplier
                // +1.0 -> legOdds, +0.5 -> 1 + (legOdds - 1)*0.5, 0.0 -> 1.0, -0.5 -> 0.5
                val legReturnMult = if (legScoreRatio >= 0.0) {
                    1.0 + (legOdds - 1.0) * legScoreRatio
                } else {
                    (1.0 + legScoreRatio).coerceAtLeast(0.0)
                }
                combinedReturnFactor *= legReturnMult
            }
        }

        if (hasLoss) {
            val lossTag = (if (finishedLossSummaries.isNotEmpty()) finishedLossSummaries else legSummaries)
                .joinToString(", ")
                .take(110)
            return AutoSettleDecision.Loss("အလိုအလျောက် စာရင်းပိတ် ($lossTag)")
        }

        if (hasUnfinishedLeg) {
            return AutoSettleDecision.NotReady
        }

        val summaryTag = legSummaries.joinToString(", ").take(110)

        if (combinedReturnFactor <= 0.001) {
            return AutoSettleDecision.Loss("အလိုအလျောက် စာရင်းပိတ် ($summaryTag)")
        }

        // If netPayoutLocked (placed with Myanmar 2.0x / parlayMultiplierByLegs), return net payout directly (isNetPayout = true)
        if (order.netPayoutLocked) {
            val isFullWinAllLegs = allActiveFullWins && activeNonPushLegs == order.selections.size && combinedReturnFactor > 1.0
            val netPayout = when {
                isFullWinAllLegs -> order.potentialPayoutKs
                activeNonPushLegs == 0 -> order.stakeKs
                allActiveFullWins -> {
                    val effectivePicks = List(activeNonPushLegs) { "home" to 2.0 }
                    val (_, effectiveNetMult) = bettingConfig.resolveNetSlipMultipliers(
                        if (activeNonPushLegs == 1) "body_goal" else order.orderType,
                        effectivePicks
                    )
                    bettingConfig.computeNetPayoutKs(order.stakeKs, effectiveNetMult, activeNonPushLegs >= 2)
                }
                combinedReturnFactor > 1.0 -> {
                    val explicitMult = bettingConfig.parlayMultiplierByLegs[activeNonPushLegs.coerceAtLeast(1).toString()]
                    val grossAtActive = if (activeNonPushLegs > 0) {
                        var g = 1.0
                        repeat(activeNonPushLegs) { g *= 2.0 }
                        g
                    } else 1.0
                    val adjustedNetFactor = if (explicitMult != null && explicitMult >= 1.0 && grossAtActive > 1.0) {
                        combinedReturnFactor * (explicitMult / grossAtActive)
                    } else {
                        val pct = bettingConfig.resolveCommissionPercent(order.orderType, activeNonPushLegs.coerceAtLeast(1))
                        val grossReturn = (order.stakeKs * combinedReturnFactor).roundToLong()
                        val (_, net) = bettingConfig.computeCommissionAndNet(order.stakeKs, grossReturn, pct)
                        net.toDouble() / order.stakeKs.coerceAtLeast(1L).toDouble()
                    }
                    (order.stakeKs * adjustedNetFactor).roundToLong()
                }
                else -> (order.stakeKs * combinedReturnFactor).roundToLong()
            }
            return when {
                netPayout > order.stakeKs -> AutoSettleDecision.Win(
                    grossPayoutKs = netPayout,
                    note = "အလိုအလျောက် အနိုင် ($summaryTag)",
                    isNetPayout = true
                )
                netPayout == order.stakeKs -> AutoSettleDecision.PushRefund(
                    note = "အလိုအလျောက် သရေ (Push) ငွေပြန်အမ်း ($summaryTag)"
                )
                netPayout > 0L -> AutoSettleDecision.PartialReturn(
                    returnKs = netPayout,
                    note = "အလိုအလျောက် တစ်ဝက်ရှုံး ပြန်အမ်းငွေ ($summaryTag)"
                )
                else -> AutoSettleDecision.Loss("အလိုအလျောက် စာရင်းပိတ် ($summaryTag)")
            }
        }

        // Preserve exact potentialPayoutKs when all legs are full wins so manual & auto match 1:1
        val fullWinTolerance = abs(combinedReturnFactor - order.multiplier) <= 0.02
        val grossPayout = if (fullWinTolerance && combinedReturnFactor > 1.0) {
            order.potentialPayoutKs
        } else {
            (order.stakeKs * combinedReturnFactor).roundToLong()
        }

        return when {
            grossPayout > order.stakeKs -> AutoSettleDecision.Win(
                grossPayoutKs = grossPayout,
                note = "အလိုအလျောက် အနိုင် ($summaryTag)"
            )
            grossPayout == order.stakeKs -> AutoSettleDecision.PushRefund(
                note = "အလိုအလျောက် သရေ (Push) ငွေပြန်အမ်း ($summaryTag)"
            )
            grossPayout > 0L -> AutoSettleDecision.PartialReturn(
                returnKs = grossPayout,
                note = "အလိုအလျောက် တစ်ဝက်ရှုံး ပြန်အမ်းငွေ ($summaryTag)"
            )
            else -> AutoSettleDecision.Loss("အလိုအလျောက် စာရင်းပိတ် ($summaryTag)")
        }
    }

    internal fun resolvePickSide(pickKey: String?, selection: String, match: SportMatch): String? {
        if (!pickKey.isNullOrBlank() && pickKey in listOf("home", "away", "over", "under", "w1", "draw", "w2")) {
            return pickKey
        }
        val lower = selection.lowercase()
        return when {
            lower.contains("ဂိုးပေါ်") || lower.contains("over (") || lower.contains("ဂိုးပေါင်း over") -> "over"
            lower.contains("ဂိုးအောက်") || lower.contains("under (") || lower.contains("ဂိုးပေါင်း under") -> "under"
            lower.contains("(w1)") -> "w1"
            lower.contains("(သရေ)") || lower.contains("(draw)") -> "draw"
            lower.contains("(w2)") -> "w2"
            selection.startsWith("${match.homeTeam} (") -> "home"
            selection.startsWith("${match.awayTeam} (") -> "away"
            lower.contains(match.homeTeam.lowercase()) && !lower.contains("vs ${match.homeTeam.lowercase()}") -> "home"
            lower.contains(match.awayTeam.lowercase()) && !lower.contains("vs ${match.awayTeam.lowercase()}") -> "away"
            else -> null
        }
    }

    internal fun evaluateHandicapLeg(match: SportMatch, pickSide: String): Double? {
        val raw = KyayFormatter.normalizeLegacyHandicap(match)
        val lower = raw.lowercase()
        val cleanedForSide = lower.replace("=", "0")
        val hasLeadingPlus = Regex("""^(?:home|away)?\s*\+\s*\d""").containsMatchIn(cleanedForSide)
        val favIsHome = when {
            lower.startsWith("away") -> hasLeadingPlus
            lower.startsWith("home") -> !hasLeadingPlus
            else -> !raw.trimStart().startsWith("+")
        }

        val cleanedNumber = raw
            .replace("home", "", ignoreCase = true)
            .replace("away", "", ignoreCase = true)
            .replace("draw", "", ignoreCase = true)
            .replace("even", "0", ignoreCase = true)
            .replace("(", "")
            .replace(")", "")
            .trim()
            .removePrefix("-")
            .removePrefix("+")
            .trim()

        val spec = parseLineSpec(cleanedNumber) ?: return null
        val favDiff = if (favIsHome) {
            (match.homeScore - match.awayScore).toDouble()
        } else {
            (match.awayScore - match.homeScore).toDouble()
        }

        val favOutcome = evaluateGoalDifference(favDiff, spec)
        val pickedFav = (pickSide == "home" && favIsHome) || (pickSide == "away" && !favIsHome)
        return if (pickedFav) favOutcome else -favOutcome
    }

    internal fun evaluateGoalLineLeg(match: SportMatch, pickSide: String): Double? {
        val spec = parseLineSpec(match.goalLine.trim()) ?: return null
        val totalGoals = (match.homeScore + match.awayScore).toDouble()
        val overOutcome = evaluateGoalDifference(totalGoals, spec)
        return if (pickSide == "over") overOutcome else -overOutcome
    }

    private fun evaluateGoalDifference(actual: Double, spec: LineSpec): Double {
        if (spec.kyaySignedPct != null) {
            return when {
                actual > spec.baseGoal + 0.001 -> 1.0
                actual < spec.baseGoal - 0.001 -> -1.0
                else -> spec.kyaySignedPct
            }
        }
        val margin = actual - spec.baseGoal
        return when {
            margin >= 0.49 -> 1.0
            margin >= 0.20 -> 0.5
            margin > -0.20 -> 0.0
            margin > -0.49 -> -0.5
            else -> -1.0
        }
    }

    private fun parseLineSpec(raw: String): LineSpec? {
        val rawTrimmed = raw.trim()
        if (rawTrimmed.isBlank()) return null

        // Normalize Myanmar "=" notation:
        // "=" or "0=" -> "0"
        // "= +50" / "=+50" -> "0+50"
        // "3=" / "3 =" -> base 3.0 with push (pct = 0.0)
        // "3=+50" / "3= +50" -> base 3.0 with +50%
        val equalsOnlyRegex = Regex("""^(\d+(?:\.\d+)?)\s*=$""")
        val equalsOnlyMatch = equalsOnlyRegex.find(rawTrimmed)
        if (equalsOnlyMatch != null) {
            val base = equalsOnlyMatch.groupValues[1].toDoubleOrNull() ?: return null
            return LineSpec(baseGoal = base, kyaySignedPct = 0.0)
        }
        val text = when {
            rawTrimmed == "=" -> "0="
            rawTrimmed.startsWith("=") -> "0" + rawTrimmed.removePrefix("=").trim()
            else -> rawTrimmed
        }
        if (text == "0=") {
            return LineSpec(baseGoal = 0.0, kyaySignedPct = 0.0)
        }

        // Split ball format e.g. "2.5/3" or "0.5/1"
        if (text.contains("/")) {
            val parts = text.split("/").mapNotNull { it.trim().toDoubleOrNull() }
            if (parts.size == 2) {
                return LineSpec(baseGoal = (parts[0] + parts[1]) / 2.0, kyaySignedPct = null)
            }
        }

        // Myanmar Kyay format e.g. "0+50", "1-30", "3 +50", "3+50", "2-50", "3=+50"
        val kyayRegex = Regex("""^(\d+(?:\.\d+)?)\s*=?\s*([+-])\s*(\d{1,2})$""")
        val kyayMatch = kyayRegex.find(text)
        if (kyayMatch != null) {
            val base = kyayMatch.groupValues[1].toDoubleOrNull() ?: return null
            val sign = if (kyayMatch.groupValues[2] == "-") -1.0 else 1.0
            val pct = (kyayMatch.groupValues[3].toDoubleOrNull() ?: return null) / 100.0
            return LineSpec(baseGoal = base, kyaySignedPct = (sign * pct).coerceIn(-0.95, 0.95))
        }

        val plain = text.toDoubleOrNull() ?: return null
        return LineSpec(baseGoal = plain, kyaySignedPct = null)
    }

    fun isValidKyayLine(raw: String): Boolean {
        val cleaned = raw
            .replace("home", "", ignoreCase = true)
            .replace("away", "", ignoreCase = true)
            .replace("draw", "", ignoreCase = true)
            .replace("even", "0", ignoreCase = true)
            .replace("(", "")
            .replace(")", "")
            .trim()
            .removePrefix("-")
            .removePrefix("+")
            .trim()
        return parseLineSpec(cleaned) != null
    }

    private fun outcomeLabelForRatio(ratio: Double): Pair<LegOutcome, String> = when {
        ratio >= 0.999 -> LegOutcome.WON to "အပြည့်နိုင် (+100%)"
        ratio > 0.001 -> {
            val pct = kotlin.math.round(ratio * 100.0).toInt()
            LegOutcome.HALF_WON to "${pct}% နိုင် (+${pct}%)"
        }
        ratio in -0.001..0.001 -> LegOutcome.PUSH to "သရေ ငွေပြန် (Push)"
        ratio > -0.999 -> {
            val pct = kotlin.math.round(abs(ratio) * 100.0).toInt()
            LegOutcome.HALF_LOST to "${pct}% ရှုံး (-${pct}%)"
        }
        else -> LegOutcome.LOST to "အပြည့်ရှုံး (-100%)"
    }

    private fun legRatioToMultiplier(ratio: Double, odds: Double): Double {
        val safeOdds = odds.coerceAtLeast(1.0)
        return when {
            ratio <= -0.999 -> 0.0
            ratio >= 0.0 -> 1.0 + (safeOdds - 1.0) * ratio
            else -> (1.0 + ratio).coerceAtLeast(0.0)
        }
    }

    fun simulateSingleBet(
        marketType: String, // "body", "goal", "1x2"
        lineText: String,
        pickSide: String, // "home","away","over","under","w1","draw","w2"
        odds: Double,
        stakeKs: Long,
        homeScore: Long,
        awayScore: Long,
        bettingConfig: BettingConfig = BettingConfig(),
        overrideCommPct: Double? = null
    ): PayoutSimulationResult {
        val safeStake = stakeKs.coerceAtLeast(0L)
        val simMatch = SportMatch(
            homeTeam = "Home",
            awayTeam = "Away",
            handicapLine = if (marketType == "body") lineText else "Home -0.5",
            goalLine = if (marketType == "goal") lineText else "2.5",
            bodyOdds = odds,
            goalOdds = odds,
            win1Odds = odds,
            drawOdds = odds,
            win2Odds = odds,
            overOdds = odds,
            underOdds = odds,
            status = "finished",
            homeScore = homeScore,
            awayScore = awayScore
        )
        val ratio = when (pickSide) {
            "w1" -> if (homeScore > awayScore) 1.0 else -1.0
            "draw" -> if (homeScore == awayScore) 1.0 else -1.0
            "w2" -> if (awayScore > homeScore) 1.0 else -1.0
            "home", "away" -> evaluateHandicapLeg(simMatch, pickSide) ?: 0.0
            "over", "under" -> evaluateGoalLineLeg(simMatch, pickSide) ?: 0.0
            else -> 0.0
        }
        val (legOutcome, labelMm) = outcomeLabelForRatio(ratio)
        val returnMult = legRatioToMultiplier(ratio, odds)
        val grossReturnKs = (safeStake * returnMult).roundToLong()
        val applyComm = grossReturnKs > safeStake
        val (commKs, netReturnKs) = if (applyComm) {
            bettingConfig.computeCommissionAndNet(safeStake, grossReturnKs, overrideCommPct)
        } else {
            0L to grossReturnKs
        }
        return PayoutSimulationResult(
            legOutcome = legOutcome,
            ratio = ratio,
            stakeKs = safeStake,
            grossReturnKs = grossReturnKs,
            commissionKs = commKs,
            netReturnKs = netReturnKs,
            customerNetProfitKs = netReturnKs - safeStake,
            houseProfitLossKs = safeStake - netReturnKs,
            outcomeLabelMm = labelMm
        )
    }

    fun simulateParlayBet(
        legs: List<ParlaySimLegInput>,
        stakeKs: Long,
        bettingConfig: BettingConfig = BettingConfig(),
        overrideCommPct: Double? = null
    ): PayoutSimulationResult {
        val safeStake = stakeKs.coerceAtLeast(0L)
        if (legs.isEmpty()) {
            return PayoutSimulationResult(
                legOutcome = LegOutcome.PENDING,
                ratio = 0.0,
                stakeKs = safeStake,
                grossReturnKs = 0L,
                commissionKs = 0L,
                netReturnKs = 0L,
                customerNetProfitKs = -safeStake,
                houseProfitLossKs = safeStake,
                outcomeLabelMm = "ပွဲစဉ် မရွေးရသေးပါ"
            )
        }
        var combinedMult = 1.0
        var hasLoss = false
        legs.forEach { leg ->
            val single = simulateSingleBet(
                marketType = leg.marketType,
                lineText = leg.lineText,
                pickSide = leg.pickSide,
                odds = leg.odds,
                stakeKs = 1000L,
                homeScore = leg.homeScore,
                awayScore = leg.awayScore,
                bettingConfig = bettingConfig,
                overrideCommPct = 0.0
            )
            if (single.ratio <= -0.999) {
                hasLoss = true
                combinedMult = 0.0
                return@forEach
            }
            combinedMult *= legRatioToMultiplier(single.ratio, leg.odds)
        }
        if (hasLoss || combinedMult <= 0.001) {
            return PayoutSimulationResult(
                legOutcome = LegOutcome.LOST,
                ratio = -1.0,
                stakeKs = safeStake,
                grossReturnKs = 0L,
                commissionKs = 0L,
                netReturnKs = 0L,
                customerNetProfitKs = -safeStake,
                houseProfitLossKs = safeStake,
                outcomeLabelMm = "မောင်းပြုတ် (-100%)"
            )
        }
        val grossReturnKs = (safeStake * combinedMult).roundToLong()
        val effectivePct = overrideCommPct ?: bettingConfig.resolveCommissionPercent("parlay", legs.size)
        val (commKs, netReturnKs) = if (grossReturnKs > safeStake) {
            bettingConfig.computeCommissionAndNet(safeStake, grossReturnKs, effectivePct)
        } else {
            0L to grossReturnKs
        }
        val outcome = when {
            grossReturnKs > safeStake -> LegOutcome.WON
            grossReturnKs == safeStake -> LegOutcome.PUSH
            else -> LegOutcome.HALF_LOST
        }
        val labelMm = when (outcome) {
            LegOutcome.WON -> "မောင်းအောင် (+x${String.format(java.util.Locale.US, "%.2f", combinedMult)})"
            LegOutcome.PUSH -> "မောင်းသရေ ငွေပြန် (Push)"
            else -> "တစ်ဝက်ရှုံး ပြန်အမ်းငွေ"
        }
        return PayoutSimulationResult(
            legOutcome = outcome,
            ratio = if (outcome == LegOutcome.WON) 1.0 else if (outcome == LegOutcome.PUSH) 0.0 else -0.5,
            stakeKs = safeStake,
            grossReturnKs = grossReturnKs,
            commissionKs = commKs,
            netReturnKs = netReturnKs,
            customerNetProfitKs = netReturnKs - safeStake,
            houseProfitLossKs = safeStake - netReturnKs,
            outcomeLabelMm = labelMm
        )
    }
}
