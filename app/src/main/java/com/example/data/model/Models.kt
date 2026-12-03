package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val label: String) {
    MY("my", "မြန်မာ"),
    EN("en", "English")
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val balanceKs: Long = 0L,
    val rewardPoints: Long = 0L,
    val activeStakeKs: Long = 0L,
    val totalWonKs: Long = 0L,
    @get:PropertyName("isOnline") @PropertyName("isOnline")
    val isOnline: Boolean = false,
    val lastSeenAt: Timestamp? = null,
    @get:PropertyName("isLocked") @PropertyName("isLocked")
    val isLocked: Boolean = false,
    @get:PropertyName("isHidden") @PropertyName("isHidden")
    val isHidden: Boolean = false,
    val forceLogoutAtMs: Long = 0L,
    val securityPinHash: String = "",
    val lastRoundId: String = "",
    val lastCashOutOrderId: String = "",
    val referralCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val referralRewardGranted: Boolean = false,
    val deviceId: String = "",
    val activityStatus: String = "online", // "online", "playing", "offline"
    val currentActivityLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val refereeUid: String = "",
    val refereeName: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val deviceHash: String = "",
    val status: String = "pending", // "pending", "completed"
    val rewardPointsReferrer: Long = 0L,
    val rewardPointsReferee: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val completedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralConfig(
    val welcomeBonusPoints: Long = 50L,
    val tierPoints: List<Long> = listOf(100L, 150L, 250L),
    val minDepositKs: Long = 5_000L,
    val termsText: String = DEFAULT_REFERRAL_TERMS,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun pointsForCompletedCount(existingCompletedCount: Int): Long {
        val tiers = tierPoints.ifEmpty { listOf(100L, 150L, 250L) }
        return when {
            existingCompletedCount >= 10 && tiers.size >= 3 -> tiers[2]
            existingCompletedCount >= 4 && tiers.size >= 2 -> tiers[1]
            else -> tiers.first()
        }.coerceAtLeast(0L)
    }

    companion object {
        const val DEFAULT_REFERRAL_TERMS =
            "၁။ မိတ်ဆက် Code ဖြင့် စာရင်းသွင်းပြီး ပထမဆုံးအကြိမ် အနည်းဆုံးသတ်မှတ်ငွေပမာဏ ငွေသွင်းအတည်ပြုပြီးမှသာ နှစ်ဦးနှစ်ဖက် ဆုကြေးပွိုင့်များ ရရှိပါမည်။\n" +
            "၂။ စက်တစ်လုံး (Device) လျှင် အကောင့်တစ်ခုသာ မိတ်ဆက်ဆုကြေး ခံစားခွင့်ရှိပါသည်။\n" +
            "၃။ မိမိ၏ ကိုယ်ပိုင် Code ကို မိမိကိုယ်တိုင် ပြန်လည်အသုံးပြုခွင့်မရှိပါ။"
    }
}

@Keep
@IgnoreExtraProperties
data class DeviceClaim(
    @DocumentId val id: String = "",
    val deviceHash: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class H2HPastMatch(
    val dateLabel: String,
    val league: String,
    val homeName: String,
    val awayName: String,
    val homeScore: Int,
    val awayScore: Int
)

data class H2HMatchSummary(
    val homeTeam: String,
    val awayTeam: String,
    val headToHead: List<H2HPastMatch> = emptyList(),
    val homeRecentForm: List<String> = emptyList(),
    val awayRecentForm: List<String> = emptyList(),
    val summaryNote: String = ""
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val rewardPoints: Long = 0L,
    val totalWonKs: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminPermissions(
    val canApproveWallet: Boolean = false,
    val canManageOrders: Boolean = false,
    val canViewUsers: Boolean = true,
    val canLockUsers: Boolean = false,
    val canManageBoard: Boolean = false,
    val canChat: Boolean = true,
    val canEditWalletRates: Boolean = false,
    val canEditGameConfig: Boolean = false,
    val canViewAllLogs: Boolean = false,
    val canAdjustBalance: Boolean = false,
    val canManage2D3DRoom: Boolean = false,
    val canManageBoardSheet: Boolean = false
) {
    fun toMap(): Map<String, Boolean> = mapOf(
        "canApproveWallet" to canApproveWallet,
        "canManageOrders" to canManageOrders,
        "canViewUsers" to canViewUsers,
        "canLockUsers" to canLockUsers,
        "canManageBoard" to canManageBoard,
        "canChat" to canChat,
        "canEditWalletRates" to canEditWalletRates,
        "canEditGameConfig" to canEditGameConfig,
        "canViewAllLogs" to canViewAllLogs,
        "canAdjustBalance" to canAdjustBalance,
        "canManage2D3DRoom" to canManage2D3DRoom,
        "canManageBoardSheet" to canManageBoardSheet
    )

    companion object {
        val ALL_GRANTED = AdminPermissions(
            canApproveWallet = true,
            canManageOrders = true,
            canViewUsers = true,
            canLockUsers = true,
            canManageBoard = true,
            canChat = true,
            canEditWalletRates = true,
            canEditGameConfig = true,
            canViewAllLogs = true,
            canAdjustBalance = true,
            canManage2D3DRoom = true,
            canManageBoardSheet = true
        )

        val PRESET_WALLET_CASHIER = AdminPermissions(
            canApproveWallet = true,
            canViewUsers = true,
            canChat = true
        )

        val PRESET_ORDER_OPERATOR = AdminPermissions(
            canManageOrders = true,
            canManageBoard = true,
            canViewUsers = true,
            canChat = true,
            canManageBoardSheet = true
        )

        val PRESET_SUPPORT_ONLY = AdminPermissions(
            canViewUsers = true,
            canLockUsers = true,
            canChat = true
        )

        fun fromMap(map: Map<String, Boolean>?): AdminPermissions {
            if (map == null) return AdminPermissions()
            return AdminPermissions(
                canApproveWallet = map["canApproveWallet"] == true,
                canManageOrders = map["canManageOrders"] == true,
                canViewUsers = map["canViewUsers"] == true,
                canLockUsers = map["canLockUsers"] == true,
                canManageBoard = map["canManageBoard"] == true,
                canChat = map["canChat"] == true,
                canEditWalletRates = map["canEditWalletRates"] == true,
                canEditGameConfig = map["canEditGameConfig"] == true,
                canViewAllLogs = map["canViewAllLogs"] == true,
                canAdjustBalance = map["canAdjustBalance"] == true,
                canManage2D3DRoom = map["canManage2D3DRoom"] == true,
                canManageBoardSheet = map["canManageBoardSheet"] == true
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "admin", // "owner" or "admin"
    val status: String = "active", // "active" or "suspended"
    val addedBy: String = "",
    val inviteCodeUsed: String = "",
    val pinHash: String = "",
    val forceLogoutAtMs: Long = 0L,
    val contactPhone: String = "",
    val contactMessaging: String = "",
    val contactNote: String = "",
    val permissions: Map<String, Boolean> = emptyMap(),
    val walletBalanceKs: Long = 0L,
    val totalAllocatedKs: Long = 0L,
    val totalTopupsGivenKs: Long = 0L,
    val totalWithdrawalsTakenKs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPermissions(isOwner: Boolean): AdminPermissions {
        return if (isOwner || role == "owner") AdminPermissions.ALL_GRANTED
        else AdminPermissions.fromMap(permissions)
    }

    fun isActiveMember(): Boolean = status != "suspended"
}

@Keep
@IgnoreExtraProperties
data class AdminInvite(
    @DocumentId val id: String = "",
    val code: String = "",
    val label: String = "",
    val active: Boolean = true,
    val assignedEmail: String = "",
    val initialPinHash: String = "",
    val defaultPermissions: Map<String, Boolean> = emptyMap(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SportMatch(
    @DocumentId val id: String = "",
    val league: String = "",
    val homeTeam: String = "",
    val awayTeam: String = "",
    val homeLogoUrl: String = "",
    val awayLogoUrl: String = "",
    val kickoffLabel: String = "",
    val handicapLine: String = "",
    val goalLine: String = "",
    val bodyOdds: Double = 2.00,
    val goalOdds: Double = 2.00,
    val win1Odds: Double = 1.90,
    val drawOdds: Double = 3.20,
    val win2Odds: Double = 1.90,
    val overOdds: Double = 1.90,
    val underOdds: Double = 1.90,
    val status: String = "open",
    val homeScore: Long = 0L,
    val awayScore: Long = 0L,
    val visibility: String = "public",
    val externalId: String = "",
    val matchDate: String = "",
    val kickoffEpochMs: Long = 0L,
    val liveClock: String = "",
    val boardSource: String = "standard", // "standard", "one_express", "five_five_five"
    val oneExpressKyay: String = "",
    val fiveFiveFiveKyay: String = "",
    val autoUpdatedAtMs: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class OneXBetOddsSpec(
    val win1Odds: Double = 1.90,
    val drawOdds: Double = 3.20,
    val win2Odds: Double = 1.90,
    val overOdds: Double = 1.90,
    val underOdds: Double = 1.90
)

@Keep
@IgnoreExtraProperties
data class LotteryDraw(
    @DocumentId val id: String = "",
    val drawType: String = "3d", // "2d" or "3d"
    val roundTitle: String = "",
    val closeTimeLabel: String = "",
    val winningNumber: String = "",
    val payoutMultiplier: Double = 550.0,
    val status: String = "open",
    val visibility: String = "public",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BetOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val orderType: String = "body_goal", // "parlay", "body_goal", "one_express", "five_five_five", "three_d", "two_d"
    val selections: List<String> = emptyList(),
    val matchIds: List<String> = emptyList(),
    val pickKeys: List<String> = emptyList(),
    val drawRound: String = "",
    val stakeKs: Long = 0L,
    val multiplier: Double = 1.0,
    val grossMultiplier: Double = 0.0,
    val netPayoutLocked: Boolean = false,
    val potentialPayoutKs: Long = 0L,
    val actualPayoutKs: Long = 0L,
    val commissionPercent: Double = 0.0,
    val commissionKs: Long = 0L,
    val status: String = "pending",
    val adminNote: String = "",
    val settledBy: String = "",
    val cashedOut: Boolean = false,
    @get:PropertyName("isHidden") @PropertyName("isHidden")
    val isHidden: Boolean = false,
    val matchKickoffMs: Long = 0L,
    val matchKickoffText: String = "",
    val scanAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MiniGameRound(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val gameType: String = "dice", // "dice", "six_animals", "dragon_tiger", or "lucky_wheel"
    val betLabel: String = "",
    val outcomeLabel: String = "",
    val stakeKs: Long = 0L,
    val payoutKs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val requestType: String = "topup",
    val amountKs: Long = 0L,
    val channel: String = "",
    val referenceNote: String = "",
    val status: String = "pending", // "pending", "awaiting_main_approval", "approved", "rejected"
    val adminNote: String = "",
    val processedBy: String = "",
    val targetAdminId: String = "",
    val targetAdminName: String = "",
    val paymentAccountId: String = "",
    val ratePercent: Double = 0.0,
    val rateMode: String = "none",
    val netAmountKs: Long = 0L,
    val receiptImageBase64: String = "",
    @get:PropertyName("isHidden") @PropertyName("isHidden")
    val isHidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentAccount(
    @DocumentId val id: String = "",
    val providerName: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val note: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    val ownerAdminId: String = "",
    val ownerAdminName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportAgentProfile(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val displayName: String = "",
    val role: String = "admin",
    val phone: String = "",
    val messagingHandle: String = "",
    val paymentSummary: String = "",
    val note: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "admin",
    val action: String = "",
    val category: String = "order",
    val targetId: String = "",
    val targetName: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "order_stake",
    val direction: String = "debit",
    val amountKs: Long = 0L,
    val title: String = "",
    val balanceAfterKs: Long = 0L,
    @get:PropertyName("isHidden") @PropertyName("isHidden")
    val isHidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletConfig(
    val depositPercent: Double = 0.0,
    val depositMode: String = "bonus",
    val withdrawPercent: Double = 0.0,
    val withdrawMode: String = "fee",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computeNetTopup(requestedKs: Long): Long {
        if (depositPercent <= 0.0 || depositMode == "none") return requestedKs
        val delta = ((requestedKs * depositPercent) / 100.0).toLong()
        return when (depositMode) {
            "bonus" -> (requestedKs + delta).coerceAtLeast(0L)
            "fee" -> (requestedKs - delta).coerceAtLeast(0L)
            else -> requestedKs
        }
    }

    fun computeNetWithdraw(requestedKs: Long): Long {
        if (withdrawPercent <= 0.0 || withdrawMode == "none") return requestedKs
        val delta = ((requestedKs * withdrawPercent) / 100.0).toLong()
        return when (withdrawMode) {
            "fee" -> (requestedKs - delta).coerceAtLeast(0L)
            "bonus" -> (requestedKs + delta).coerceAtLeast(0L)
            else -> requestedKs
        }
    }
}

@Keep
@IgnoreExtraProperties
data class BoardConfig(
    val autoSyncDailyMatches: Boolean = false,
    val autoSyncLiveResults: Boolean = false,
    val autoSyncOneExpress: Boolean = false,
    val autoSyncFiveFiveFive: Boolean = false,
    val lastSyncedDate: String = "",
    val allowedLeagues: List<String> = emptyList(),
    val googleSheetCsvUrl: String = "",
    val googleSheetEditUrl: String = "",
    val googleSheetWebhookUrl: String = "",
    val autoTwoWaySheetSync: Boolean = true,
    val activeMatchDateFilter: String = "",
    val activeMatchDates: List<String> = emptyList(),
    val betCutoffMode: String = "auto", // "auto" (5 mins before kickoff) | "manual"
    val betCutoffMinutes: Int = 5, // 0..180 mins before kickoff
    val betOpenHoursBefore: Int = 0, // 0 = open anytime once published; 1..168 hours before kickoff
    val autoHideUntilOddsEdited: Boolean = true,
    val autoPublishOnOddsEdit: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveCutoffMinutes(): Int =
        if (betCutoffMode == "manual") betCutoffMinutes.coerceIn(0, 180) else 5

    fun effectiveOpenHoursBefore(): Int =
        betOpenHoursBefore.coerceIn(0, 168)
}

@Keep
@IgnoreExtraProperties
data class BettingConfig(
    val winCommissionPercent: Double = 0.0,
    val winCommissionBasis: String = "payout",
    val autoSettleOrders: Boolean = false,
    val autoAcceptOrders: Boolean = false,
    val minParlayLegs: Int = 2,
    val maxParlayLegs: Int = 12,
    val minParlayStakeKs: Long = 500L,
    val maxParlayStakeKs: Long = 5_000_000L,
    val maxParlayPayoutKs: Long = 50_000_000L,
    val parlayCommissionByLegs: Map<String, Double> = emptyMap(),
    val parlayMultiplierByLegs: Map<String, Double> = emptyMap(),
    val cashOutEnabled: Boolean = true,
    val cashOutMarginPct: Double = 10.0,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveCommissionPercent(orderType: String, legCount: Int): Double {
        if (orderType in listOf("parlay", "one_express", "five_five_five") && legCount >= 2) {
            val legPct = parlayCommissionByLegs[legCount.toString()]
            if (legPct != null) return legPct.coerceIn(0.0, 50.0)
        }
        return winCommissionPercent.coerceIn(0.0, 50.0)
    }

    fun isMyanmarKyayLeg(orderType: String, pickKey: String): Boolean {
        return orderType in listOf("body_goal", "parlay", "five_five_five") ||
            pickKey in listOf("home", "away")
    }

    fun resolveLegGrossOdds(orderType: String, pickKey: String, matchOdds: Double): Double {
        return if (orderType == "one_express" && pickKey in listOf("w1", "draw", "w2", "over", "under")) {
            matchOdds.coerceIn(1.01, 100.0)
        } else {
            2.0
        }
    }

    private fun applyPercentToMultiplier(grossMult: Double, pct: Double): Double {
        val cleanPct = pct.coerceIn(0.0, 50.0)
        if (cleanPct <= 0.0 || grossMult <= 1.0) return grossMult
        return if (winCommissionBasis == "profit") {
            1.0 + (grossMult - 1.0) * (1.0 - cleanPct / 100.0)
        } else {
            grossMult * (1.0 - cleanPct / 100.0)
        }
    }

    private fun roundMult(value: Double): Double =
        kotlin.math.round(value.coerceIn(1.0, 10000.0) * 10000.0) / 10000.0

    /**
     * Returns Pair(grossMultiplier, netMultiplier) for a customer bet slip.
     * Myanmar Body/Goal & 555 Mix legs start at 2.0x per leg, then apply either
     * Admin's per-leg multiplier (`parlayMultiplierByLegs`) or commission % (`winCommissionPercent`).
     */
    fun resolveNetSlipMultipliers(
        orderType: String,
        picks: List<Pair<String, Double>>
    ): Pair<Double, Double> {
        if (picks.isEmpty()) return 1.0 to 1.0
        val legCount = picks.size
        val allMyanmar = picks.all { isMyanmarKyayLeg(orderType, it.first) } ||
            orderType in listOf("body_goal", "parlay", "five_five_five")
        if (allMyanmar) {
            var gross = 1.0
            repeat(legCount) { gross *= 2.0 }
            gross = gross.coerceAtMost(10000.0)
            val explicitMult = parlayMultiplierByLegs[legCount.toString()]
            if (explicitMult != null && explicitMult >= 1.0) {
                return roundMult(gross) to roundMult(explicitMult)
            }
            val pct = resolveCommissionPercent(orderType, legCount)
            val net = applyPercentToMultiplier(gross, pct)
            return roundMult(gross) to roundMult(net)
        }
        val gross = picks.fold(1.0) { acc, (pk, o) ->
            acc * resolveLegGrossOdds(orderType, pk, o)
        }.coerceIn(1.0, 10000.0)
        val explicitMult = if (legCount >= 2) parlayMultiplierByLegs[legCount.toString()] else null
        val net = if (explicitMult != null && explicitMult >= 1.0 && picks.none { it.first in listOf("w1", "draw", "w2") }) {
            explicitMult
        } else {
            val pct = resolveCommissionPercent(orderType, legCount)
            applyPercentToMultiplier(gross, pct)
        }
        return roundMult(gross) to roundMult(net)
    }

    fun computeNetPayoutKs(
        stakeKs: Long,
        netMultiplier: Double,
        isParlay: Boolean
    ): Long {
        if (stakeKs <= 0L) return 0L
        val raw = (stakeKs * netMultiplier).roundToLong().coerceAtLeast(stakeKs)
        return if (isParlay && maxParlayPayoutKs > 0L) {
            raw.coerceAtMost(maxParlayPayoutKs).coerceAtLeast(stakeKs)
        } else {
            raw
        }
    }

    fun computeCommissionAndNet(
        stakeKs: Long,
        grossPayoutKs: Long,
        overridePercent: Double? = null
    ): Pair<Long, Long> {
        val pct = (overridePercent ?: winCommissionPercent).coerceIn(0.0, 50.0)
        if (pct <= 0.0 || grossPayoutKs <= 0L) return 0L to grossPayoutKs
        val baseKs = if (winCommissionBasis == "profit") {
            (grossPayoutKs - stakeKs).coerceAtLeast(0L)
        } else {
            grossPayoutKs
        }
        val commissionKs = ((baseKs * pct) / 100.0).roundToLong().coerceIn(0L, grossPayoutKs)
        val netPayoutKs = (grossPayoutKs - commissionKs).coerceAtLeast(0L)
        return commissionKs to netPayoutKs
    }

    companion object {
        fun formatMultiplierLabel(multiplier: Double): String {
            val roundedInt = multiplier.roundToLong()
            return if (kotlin.math.abs(multiplier - roundedInt.toDouble()) < 0.005) {
                "$roundedInt ဆ"
            } else {
                val formatted = String.format(java.util.Locale.US, "%.2f", multiplier)
                    .trimEnd('0')
                    .trimEnd('.')
                "$formatted ဆ"
            }
        }

        fun myanmarStandardTwentyPctMultipliers(): Map<String, Double> = mapOf(
            "1" to 1.95,
            "2" to 3.2,
            "3" to 6.4,
            "4" to 12.8,
            "5" to 25.6,
            "6" to 51.2,
            "7" to 102.4,
            "8" to 204.8,
            "9" to 409.6,
            "10" to 819.2,
            "11" to 1638.4,
            "12" to 3276.8
        )

        fun myanmarFullTwoXMultipliers(): Map<String, Double> = mapOf(
            "1" to 2.0,
            "2" to 4.0,
            "3" to 8.0,
            "4" to 16.0,
            "5" to 32.0,
            "6" to 64.0,
            "7" to 128.0,
            "8" to 256.0,
            "9" to 512.0,
            "10" to 1024.0,
            "11" to 2048.0,
            "12" to 4096.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SystemGameConfig(
    val enabledGames: List<String> = ALL_GAME_KEYS,
    val disabledGames: List<String> = emptyList(),
    val perGameReopenAtMs: Map<String, Long> = emptyMap(),
    val dualApprovalThresholdKs: Long = 300_000L,
    val minStakeKs: Long = 500L,
    val maxStakeKs: Long = 5_000_000L,
    val twoDPayoutMultiplier: Double = 80.0,
    val threeDPayoutMultiplier: Double = 550.0,
    val dicePayoutMultiplier: Double = 1.95,
    val sixAnimalsPayoutMultiplier: Double = 2.0,
    val bonusPromoText: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "စနစ်ပြုပြင်ထိန်းသိမ်းမှု ပြုလုပ်နေပါသည် — ခေတ္တစောင့်ဆိုင်းပေးပါ။",
    val hideTwoD: Boolean = false,
    val hideThreeD: Boolean = false,
    val footballPaused: Boolean = false,
    val footballReopenAtMs: Long = 0L,
    val gamesPaused: Boolean = false,
    val gamesReopenAtMs: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun gameReopenAtMs(gameKey: String): Long = perGameReopenAtMs[gameKey] ?: 0L

    fun isGameEnabled(gameKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val reopenAt = perGameReopenAtMs[gameKey] ?: 0L
        if (disabledGames.contains(gameKey)) {
            return reopenAt > 0L && nowMs >= reopenAt
        }
        if (gameKey in LEGACY_DEFAULT_KEYS && enabledGames.isNotEmpty() && !enabledGames.contains(gameKey)) {
            return false
        }
        return true
    }

    fun isFootballPausedNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        return footballPaused && (footballReopenAtMs <= 0L || nowMs < footballReopenAtMs)
    }

    fun isGamesPausedNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        return gamesPaused && (gamesReopenAtMs <= 0L || nowMs < gamesReopenAtMs)
    }

    companion object {
        val LEGACY_DEFAULT_KEYS = listOf(
            "parlay", "body_goal", "two_d", "three_d", "dice", "six_animals", "dragon_tiger", "lucky_wheel"
        )
        val ALL_GAME_KEYS = listOf(
            "one_express", "five_five_five", "parlay", "body_goal",
            "two_d", "three_d", "dice", "six_animals", "dragon_tiger", "lucky_wheel"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SecurityConfig(
    val requireAdminPin: Boolean = false,
    val ipWhitelistEnabled: Boolean = false,
    val allowedIps: List<String> = emptyList(),
    val globalForceLogoutAtMs: Long = 0L,
    val hidePublicIpDisplay: Boolean = false,
    val maskCustomerPiiForSubAdmins: Boolean = false,
    val screenshotProtectionEnabled: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandingConfig(
    val appName: String = "လိုတရ",
    val logoVariant: String = "crest", // "crest", "gold_badge", "emerald_shield", "custom_url", "custom_upload"
    val customLogoUrl: String = "",
    val customLogoBase64: String = "",
    val themePreset: String = "emerald_gold", // "emerald_gold", "royal_blue", "crimson_gold", "obsidian_amber"
    val showRulesOnStartup: Boolean = true,
    val rulesText: String = DEFAULT_RULES_TEXT,
    val maxContactMainAdminKs: Long = 500_000L,
    val mainAdminContactNote: String = "သတ်မှတ်ငွေပမာဏထက် ကျော်လွန်သော ငွေသွင်း/ငွေထုတ်/လောင်းကြေးများအတွက် Main Admin နှင့် တိုက်ရိုက်ဆက်သွယ်ပေးပါ။",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_RULES_TEXT =
            "၁။ လောင်းကြေးအော်ဒါများကို ပွဲမစမီ အတည်ပြုပေးမည်ဖြစ်ပြီး ပွဲစပြီးနောက် စနစ်မှ အလိုအလျောက် စကန်ဖတ် စစ်ဆေးပါမည်။\n" +
            "၂။ ငွေသွင်း/ငွေထုတ် ပြုလုပ်ရာတွင် မှန်ကန်သော Reference ID နှင့် ငွေပမာဏကိုသာ တင်သွင်းပါ။\n" +
            "၃။ သတ်မှတ်ထားသော အများဆုံးငွေပမာဏထက် ကျော်လွန်ပါက Main Admin ထံ တိုက်ရိုက်ဆက်သွယ်၍ အတည်ပြုချက် ရယူရပါမည်။"
    }
}

@Keep
@IgnoreExtraProperties
data class MiniGameControlConfig(
    val diceStandardMult: Double = 1.95,
    val diceTripleMult: Double = 24.0,
    val diceExactMult: Double = 6.0,
    val sixAnimalsMult: Double = 2.0,
    val dragonTigerMult: Double = 2.0,
    val luckyWheelMult: Double = 2.0,
    val diceAllowedTotals: List<Int> = emptyList(),
    val diceMaxBigPerDay: Long = 0L,
    val diceMaxSmallPerDay: Long = 0L,
    val diceMaxOddPerDay: Long = 0L,
    val diceMaxEvenPerDay: Long = 0L,
    val diceTotalDailyQuotas: Map<String, Long> = emptyMap(),
    val animalDailyQuotas: Map<String, Long> = emptyMap(),
    val globalDirective: String = "auto", // "auto", "stealth_house", "force_win", "force_loss"
    val stealthHouseWinPct: Int = 78,
    val userDirectives: Map<String, String> = emptyMap(), // userId -> "auto" | "stealth_house" | "force_win" | "force_loss"
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LiveFootballFixture(
    val externalId: String,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogoUrl: String = "",
    val awayLogoUrl: String = "",
    val kickoffLabel: String,
    val matchDate: String,
    val kickoffEpochMs: Long = 0L,
    val handicapLine: String,
    val goalLine: String,
    val bodyOdds: Double,
    val goalOdds: Double,
    val win1Odds: Double = 1.90,
    val drawOdds: Double = 3.20,
    val win2Odds: Double = 1.90,
    val overOdds: Double = 1.90,
    val underOdds: Double = 1.90,
    val status: String,
    val liveClock: String,
    val homeScore: Long,
    val awayScore: Long
)

data class Live2DStatus(
    val twod: String = "--",
    val setText: String = "--",
    val valueText: String = "--",
    val liveTime: String = "",
    val morning1201: String = "--",
    val evening430: String = "--",
    val m1201Set: String = "--",
    val m1201Val: String = "--",
    val e430Set: String = "--",
    val e430Val: String = "--",
    val am930Modern: String = "--",
    val am930Internet: String = "--",
    val pm200Modern: String = "--",
    val pm200Internet: String = "--",
    val updatedAtText: String = "",
    val dayLabel: String = "",
    val dateLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class Lottery2D3DControlConfig(
    val autoMode: Boolean = true,
    val autoNotifyOnResult: Boolean = true,
    val liveTwod: String = "--",
    val liveSet: String = "--",
    val liveVal: String = "--",
    val liveUpdatedText: String = "",
    val m1201Set: String = "--",
    val m1201Val: String = "--",
    val m1201Twod: String = "--",
    val e430Set: String = "--",
    val e430Val: String = "--",
    val e430Twod: String = "--",
    val am930Modern: String = "--",
    val am930Internet: String = "--",
    val pm200Modern: String = "--",
    val pm200Internet: String = "--",
    val presentPakokku: String = "ပခုက္ကူ ရွှေစွန်ညို • ယနေ့ အထူးဂဏန်းများကို Admin ထိန်းချုပ်ခန်းမှ အချိန်နှင့်တပြေးညီ တင်ဆက်ပေးနေပါသည်။",
    val presentDailyCard: String = "နေ့တိုက်ကဒ် • မနက်ပိုင်း 12:01 နှင့် ညနေပိုင်း 4:30 အတွက် အထူးတွက်ချက်ထားသော နေ့တိုက်ဂဏန်းများ။",
    val presentWeeklyCard: String = "တစ်ပတ်စာကဒ် • တစ်ပတ်လုံးအတွက် အားထားရသော အထူးပတ်သီးနှင့် ဘရိတ်ဂဏန်းစဉ်များ။",
    val presentThaiCard: String = "Thai Cards (နေ့တိုက်ထိုင်းကဒ်) • ထိုင်းစတော့အိတ်ချိန်း (SET) နှင့် ချိတ်ဆက်တွက်ချက်ထားသော နေ့တိုက်ဂဏန်းများ။",
    val presentAtakeCard: String = "Atake Cards (အတိတ်စာရွက်) • ယနေ့ 2D နှင့် လစဉ် 3D အတွက် ရွေးချယ်ထားသော အတိတ်နိမိတ်ကဒ်များ။",
    val morningCutoffMinutes: Int = 15,
    val eveningCutoffMinutes: Int = 15,
    val hotNumbers2D: List<String> = emptyList(),
    val hotNumbers3D: List<String> = emptyList(),
    val breakLimit2DKs: Long = 0L,
    val breakLimit3DKs: Long = 0L,
    val secondAdminCommissionPct: Double = 0.0,
    val autoAcceptLotteryOrders: Boolean = false,
    val presentPakokkuImageBase64: String = "",
    val presentDailyImageBase64: String = "",
    val presentWeeklyImageBase64: String = "",
    val presentThaiImageBase64: String = "",
    val presentAtakeImageBase64: String = "",
    val lastNotificationTitle: String = "",
    val lastNotificationBody: String = "",
    val lastNotificationNonce: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class Lottery2DDayRecord(
    val m1201Set: String = "--",
    val m1201Val: String = "--",
    val m1201Twod: String = "--",
    val e430Set: String = "--",
    val e430Val: String = "--",
    val e430Twod: String = "--",
    val am930Modern: String = "--",
    val am930Internet: String = "--",
    val pm200Modern: String = "--",
    val pm200Internet: String = "--"
) {
    fun toMap(): Map<String, String> = mapOf(
        "m1201Set" to m1201Set,
        "m1201Val" to m1201Val,
        "m1201Twod" to m1201Twod,
        "e430Set" to e430Set,
        "e430Val" to e430Val,
        "e430Twod" to e430Twod,
        "am930Modern" to am930Modern,
        "am930Internet" to am930Internet,
        "pm200Modern" to pm200Modern,
        "pm200Internet" to pm200Internet
    )

    companion object {
        fun fromMap(map: Map<*, *>?): Lottery2DDayRecord {
            if (map == null) return Lottery2DDayRecord()
            return Lottery2DDayRecord(
                m1201Set = (map["m1201Set"] as? String).orEmpty().ifBlank { "--" },
                m1201Val = (map["m1201Val"] as? String).orEmpty().ifBlank { "--" },
                m1201Twod = (map["m1201Twod"] as? String).orEmpty().ifBlank { "--" },
                e430Set = (map["e430Set"] as? String).orEmpty().ifBlank { "--" },
                e430Val = (map["e430Val"] as? String).orEmpty().ifBlank { "--" },
                e430Twod = (map["e430Twod"] as? String).orEmpty().ifBlank { "--" },
                am930Modern = (map["am930Modern"] as? String).orEmpty().ifBlank { "--" },
                am930Internet = (map["am930Internet"] as? String).orEmpty().ifBlank { "--" },
                pm200Modern = (map["pm200Modern"] as? String).orEmpty().ifBlank { "--" },
                pm200Internet = (map["pm200Internet"] as? String).orEmpty().ifBlank { "--" }
            )
        }
    }
}

data class Lottery3DMonthEntry(
    val firstDay: String = "01",
    val firstNum: String = "---",
    val secondDay: String = "16",
    val secondNum: String = "---"
) {
    fun toMap(): Map<String, String> = mapOf(
        "firstDay" to firstDay,
        "firstNum" to firstNum,
        "secondDay" to secondDay,
        "secondNum" to secondNum
    )

    companion object {
        fun fromMap(map: Map<*, *>?): Lottery3DMonthEntry {
            if (map == null) return Lottery3DMonthEntry()
            return Lottery3DMonthEntry(
                firstDay = (map["firstDay"] as? String).orEmpty().ifBlank { "01" },
                firstNum = (map["firstNum"] as? String).orEmpty().ifBlank { "---" },
                secondDay = (map["secondDay"] as? String).orEmpty().ifBlank { "16" },
                secondNum = (map["secondNum"] as? String).orEmpty().ifBlank { "---" }
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LotteryCalendarDoc(
    @DocumentId val id: String = "",
    val docType: String = "2d_month", // "2d_month" or "3d_year"
    val year: Int = 2026,
    val month: Int = 1,
    val days: Map<String, Map<String, String>> = emptyMap(),
    val months: Map<String, Map<String, String>> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    val latestVersionCode: Int = 5,
    val latestVersionName: String = "5.0",
    val downloadUrl: String = DEFAULT_APK_DOWNLOAD_URL,
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false,
    val bannerTitle: String = DEFAULT_BANNER_TITLE,
    val bannerSubtitle: String = DEFAULT_BANNER_SUBTITLE,
    val dialogTitle: String = DEFAULT_DIALOG_TITLE,
    val installButtonLabel: String = DEFAULT_INSTALL_BUTTON_LABEL,
    val laterButtonLabel: String = DEFAULT_LATER_BUTTON_LABEL,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_APK_DOWNLOAD_URL =
            "https://github.com/Htet-Thu-Ya/Htet-Thu-Ya/releases/download/latest/LoTaYa.apk"
        const val DEFAULT_BANNER_TITLE = "✨ စနစ်သစ် အဆင်သင့်ဖြစ်ပါပြီ!"
        const val DEFAULT_BANNER_SUBTITLE = "1xBET နှင့် 555 Mix တိုက်ရိုက်ကြေး + Live ရလဒ် မြန်နှုန်းမြှင့်တင်ပြီး • နှိပ်၍ ချက်ချင်း Update ရယူပါ"
        const val DEFAULT_DIALOG_TITLE = "🔥 လိုတရ ဗားရှင်းအသစ်"
        const val DEFAULT_INSTALL_BUTTON_LABEL = "တိုက်ရိုက် Download & Install"
        const val DEFAULT_LATER_BUTTON_LABEL = "နောက်မှ"
    }
}

@Keep
@IgnoreExtraProperties
data class DirectChatMessage(
    @DocumentId val id: String = "",
    val threadUserId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val text: String = "",
    val messageType: String = "text", // "text" | "audio"
    val audioBase64: String = "",
    val audioDurationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val text: String = "",
    val messageType: String = "text", // "text" | "audio"
    val audioBase64: String = "",
    val audioDurationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppQualityReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val stars: Int = 5,
    val qualityTier: String = "အထူးကောင်းမွန်",
    val comment: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GitHubReleaseInfo(
    val tagName: String,
    val updatedAtEpochMs: Long,
    val downloadUrl: String,
    val releaseNotes: String
)

data class AvailableApkUpdate(
    val versionLabel: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val forceUpdate: Boolean,
    val source: String,
    val bannerTitle: String = AppUpdateConfig.DEFAULT_BANNER_TITLE,
    val bannerSubtitle: String = AppUpdateConfig.DEFAULT_BANNER_SUBTITLE,
    val dialogTitle: String = AppUpdateConfig.DEFAULT_DIALOG_TITLE,
    val installButtonLabel: String = AppUpdateConfig.DEFAULT_INSTALL_BUTTON_LABEL,
    val laterButtonLabel: String = AppUpdateConfig.DEFAULT_LATER_BUTTON_LABEL
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val threadUserId: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerRole: String = "customer",
    val calleeName: String = "",
    val callType: String = "voice",
    val status: String = "ringing",
    val offerSdp: String = "",
    val answerSdp: String = "",
    val answeredBy: String = "",
    val answeredByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallIceCandidate(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ActiveCallUiState(
    val callId: String,
    val threadUserId: String,
    val callType: String,
    val peerName: String,
    val peerRole: String,
    val isOutgoing: Boolean,
    val status: String,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isCameraEnabled: Boolean = true,
    val isFrontCamera: Boolean = true,
    val connectedAtEpochMs: Long? = null,
    val hasRemoteVideo: Boolean = false
)
