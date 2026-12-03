package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.betting.AutoSettleDecision
import com.example.data.betting.AutoSettleEngine
import com.example.data.betting.AutoSettleSummary
import com.example.data.betting.CashOutQuote
import com.example.data.model.AdminInvite
import com.example.data.model.AdminMember
import com.example.data.model.AdminPermissions
import com.example.data.model.AppQualityReview
import com.example.data.model.AppUpdateConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.BetOrder
import com.example.data.model.BettingConfig
import com.example.data.model.BoardConfig
import com.example.data.model.BrandingConfig
import com.example.data.model.CallIceCandidate
import com.example.data.model.CallSession
import com.example.data.model.DirectChatMessage
import com.example.data.model.GroupChatMessage
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LedgerTransaction
import com.example.data.model.Live2DStatus
import com.example.data.model.LiveFootballFixture
import com.example.data.model.Lottery2D3DControlConfig
import com.example.data.model.Lottery2DDayRecord
import com.example.data.model.Lottery3DMonthEntry
import com.example.data.model.LotteryCalendarDoc
import com.example.data.model.LotteryDraw
import com.example.data.model.MiniGameControlConfig
import com.example.data.model.MiniGameRound
import com.example.data.model.PaymentAccount
import com.example.data.model.ReferralConfig
import com.example.data.model.ReferralRecord
import com.example.data.model.SecurityConfig
import com.example.data.model.SportMatch
import com.example.data.model.SupportAgentProfile
import com.example.data.model.SystemGameConfig
import com.example.data.model.UserAccount
import com.example.data.model.WalletConfig
import com.example.data.model.WalletRequest
import com.example.data.network.FootballFeedService
import com.example.data.util.MyanmarTimeUtil
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.roundToLong

class HtetThuYaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "onimusha.033310@gmail.com"
        private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.wrapFirestoreCatch(operationType: OperationType, path: String, expectedUid: String): Flow<T> {
        return catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(exceptionToLog, operationType, path)
            }
            throw error
        }
    }

    private fun buildDeterministicReferralCode(uid: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder("LTY")
        for (i in 0 until 6) {
            val idx = (digest[i].toInt() and 0xFF) % alphabet.length
            sb.append(alphabet[idx])
        }
        return sb.toString()
    }

    suspend fun ensureUserInitialized(
        userId: String,
        rawDisplayName: String,
        rawEmail: String = "",
        deviceIdHash: String = ""
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = rawDisplayName.trim().ifBlank { "Member" }.take(60)
            val safeEmail = rawEmail.trim().take(120)
            val cleanDeviceId = deviceIdHash.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(128)
            val defaultRefCode = buildDeterministicReferralCode(uid)
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val userSnap = userRef.get().await()
            val resolvedCode: String
            if (!userSnap.exists()) {
                resolvedCode = defaultRefCode
                val batch = db.batch()
                val newUserPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "balanceKs" to 0L,
                    "rewardPoints" to 0L,
                    "activeStakeKs" to 0L,
                    "totalWonKs" to 0L,
                    "isOnline" to true,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "isLocked" to false,
                    "forceLogoutAtMs" to 0L,
                    "securityPinHash" to "",
                    "referralCode" to resolvedCode,
                    "activityStatus" to "online",
                    "currentActivityLabel" to "ပင်မစာမျက်နှာ",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanDeviceId.isNotBlank()) {
                    newUserPayload["deviceId"] = cleanDeviceId
                }
                batch.set(userRef, newUserPayload)
                batch.set(
                    lbRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "rewardPoints" to 0L,
                        "totalWonKs" to 0L,
                        "visibility" to "public",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                val existingEmail = userSnap.getString("email").orEmpty()
                val existingRefCode = userSnap.getString("referralCode").orEmpty().trim()
                val existingDeviceId = userSnap.getString("deviceId").orEmpty().trim()
                resolvedCode = existingRefCode.ifBlank { defaultRefCode }
                val updateMap = mutableMapOf<String, Any>(
                    "isOnline" to true,
                    "activityStatus" to "online",
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail.isNotBlank() && existingEmail != safeEmail) {
                    updateMap["email"] = safeEmail
                }
                userRef.update(updateMap).await()

                if (existingRefCode.isBlank() || (existingDeviceId.isBlank() && cleanDeviceId.isNotBlank())) {
                    val refPatch = mutableMapOf<String, Any>(
                        "referralCode" to resolvedCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (existingDeviceId.isBlank() && cleanDeviceId.isNotBlank()) {
                        refPatch["deviceId"] = cleanDeviceId
                    } else if (existingDeviceId.isNotBlank()) {
                        refPatch["deviceId"] = existingDeviceId
                    }
                    runCatching { userRef.update(refPatch).await() }
                }

                val lbSnap = lbRef.get().await()
                if (!lbSnap.exists()) {
                    val pts = userSnap.getLong("rewardPoints") ?: 0L
                    val won = userSnap.getLong("totalWonKs") ?: 0L
                    lbRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "rewardPoints" to pts,
                            "totalWonKs" to won,
                            "visibility" to "public",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Ensure referral_codes/{code} index exists for O(1) non-PII lookup
            if (resolvedCode.isNotBlank()) {
                val codeRef = db.collection("referral_codes").document(resolvedCode)
                runCatching {
                    val codeSnap = codeRef.get().await()
                    if (!codeSnap.exists()) {
                        codeRef.set(
                            mapOf(
                                "code" to resolvedCode,
                                "ownerUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            // Auto-register bootstrapped owner into admins collection if applicable
            val current = auth.currentUser
            if (current != null && current.isEmailVerified && current.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                val adminRef = db.collection("admins").document(uid)
                val adminSnap = adminRef.get().await()
                if (!adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "email" to safeEmail,
                            "role" to "owner",
                            "status" to "active",
                            "addedBy" to uid,
                            "inviteCodeUsed" to "OWNER",
                            "pinHash" to "",
                            "forceLogoutAtMs" to 0L,
                            "permissions" to AdminPermissions.ALL_GRANTED.toMap(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeAdminMember(userId: String): Flow<AdminMember?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "admins/$uid"
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observePublicMatches(userId: String): Flow<List<SportMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SportMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeAllMatches(userId: String): Flow<List<SportMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SportMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observePublicLotteryDraws(userId: String): Flow<List<LotteryDraw>> = flow {
        val path = "lottery_draws"
        emitAll(
            db.collection("lottery_draws")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LotteryDraw::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeUserOrders(userId: String): Flow<List<BetOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BetOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeUserWalletRequests(userId: String): Flow<List<WalletRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "wallet_requests"
        emitAll(
            db.collection("wallet_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeUserTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LeaderboardEntry> { it.totalWonKs }.thenByDescending { it.rewardPoints })
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeWalletConfig(userId: String): Flow<WalletConfig> = flow {
        val path = "app_settings/wallet_config"
        emitAll(
            db.collection("app_settings").document("wallet_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WalletConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: WalletConfig()
                    } else WalletConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeBoardConfig(userId: String): Flow<BoardConfig> = flow {
        val path = "app_settings/board_config"
        emitAll(
            db.collection("app_settings").document("board_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BoardConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: BoardConfig()
                    } else BoardConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeBettingConfig(userId: String): Flow<BettingConfig> = flow {
        val path = "app_settings/betting_config"
        emitAll(
            db.collection("app_settings").document("betting_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BettingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: BettingConfig()
                    } else BettingConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeAppUpdateConfig(userId: String): Flow<AppUpdateConfig?> = flow {
        val path = "app_settings/app_update"
        emitAll(
            db.collection("app_settings").document("app_update")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppUpdateConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeLottery2D3DConfig(userId: String): Flow<Lottery2D3DControlConfig> = flow {
        val path = "app_settings/lottery_2d3d_config"
        emitAll(
            db.collection("app_settings").document("lottery_2d3d_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Lottery2D3DControlConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: Lottery2D3DControlConfig()
                    } else Lottery2D3DControlConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeLotteryCalendars(userId: String): Flow<List<LotteryCalendarDoc>> = flow {
        val path = "lottery_calendar"
        emitAll(
            db.collection("lottery_calendar")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LotteryCalendarDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeDirectMessagesForUser(userId: String): Flow<List<DirectChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "direct_messages"
        emitAll(
            db.collection("direct_messages")
                .whereEqualTo("threadUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeAllDirectMessages(userId: String): Flow<List<DirectChatMessage>> = flow {
        val path = "direct_messages"
        emitAll(
            db.collection("direct_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeGroupMessages(userId: String): Flow<List<GroupChatMessage>> = flow {
        val path = "group_messages"
        emitAll(
            db.collection("group_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeAppReviews(userId: String): Flow<List<AppQualityReview>> = flow {
        val path = "app_reviews"
        emitAll(
            db.collection("app_reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppQualityReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    // --- ADMIN STREAMS ---
    fun observeAllOrders(userId: String): Flow<List<BetOrder>> = flow {
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BetOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "orders", userId)
        )
    }

    fun observeAllWalletRequests(userId: String): Flow<List<WalletRequest>> = flow {
        emitAll(
            db.collection("wallet_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "wallet_requests", userId)
        )
    }

    fun observeAllUsers(userId: String): Flow<List<UserAccount>> = flow {
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "users", userId)
        )
    }

    fun observeAdminMembers(userId: String): Flow<List<AdminMember>> = flow {
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.role != "owner" }
                }
                .wrapFirestoreCatch(OperationType.LIST, "admins", userId)
        )
    }

    fun observeAdminInvites(userId: String): Flow<List<AdminInvite>> = flow {
        emitAll(
            db.collection("admin_invites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "admin_invites", userId)
        )
    }

    fun observePaymentAccounts(userId: String, isAdminViewer: Boolean): Flow<List<PaymentAccount>> = flow {
        val query = if (isAdminViewer) {
            db.collection("payment_accounts")
        } else {
            db.collection("payment_accounts").whereEqualTo("active", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PaymentAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.providerName }
                }
                .wrapFirestoreCatch(OperationType.LIST, "payment_accounts", userId)
        )
    }

    fun observeAuditLogs(userId: String, canViewAll: Boolean): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        val query = if (canViewAll) {
            db.collection("audit_logs")
        } else {
            db.collection("audit_logs").whereEqualTo("actorId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "audit_logs", userId)
        )
    }

    fun observeSystemGameConfig(userId: String): Flow<SystemGameConfig> = flow {
        val path = "app_settings/system_config"
        emitAll(
            db.collection("app_settings").document("system_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SystemGameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SystemGameConfig()
                    } else SystemGameConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeSecurityConfig(userId: String): Flow<SecurityConfig> = flow {
        val path = "app_settings/security_config"
        emitAll(
            db.collection("app_settings").document("security_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SecurityConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SecurityConfig()
                    } else SecurityConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeUserMiniGameRounds(userId: String): Flow<List<MiniGameRound>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("mini_game_rounds")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MiniGameRound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "mini_game_rounds", uid)
        )
    }

    fun observeAllMiniGameRounds(userId: String): Flow<List<MiniGameRound>> = flow {
        emitAll(
            db.collection("mini_game_rounds")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MiniGameRound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "mini_game_rounds", userId)
        )
    }

    fun observeAllTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "transactions", userId)
        )
    }

    fun observeBrandingConfig(userId: String): Flow<BrandingConfig> = flow {
        val path = "app_settings/branding_config"
        emitAll(
            db.collection("app_settings").document("branding_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BrandingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: BrandingConfig()
                    } else BrandingConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeMiniGameControlConfig(userId: String): Flow<MiniGameControlConfig> = flow {
        val path = "app_settings/mini_game_control"
        emitAll(
            db.collection("app_settings").document("mini_game_control")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(MiniGameControlConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: MiniGameControlConfig()
                    } else MiniGameControlConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeSupportAgents(userId: String): Flow<List<SupportAgentProfile>> = flow {
        emitAll(
            db.collection("support_agents")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportAgentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SupportAgentProfile> { it.role != "owner" }.thenBy { it.displayName })
                }
                .wrapFirestoreCatch(OperationType.LIST, "support_agents", userId)
        )
    }

    fun observeReferralConfig(userId: String): Flow<ReferralConfig> = flow {
        val path = "app_settings/referral_config"
        emitAll(
            db.collection("app_settings").document("referral_config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ReferralConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: ReferralConfig()
                    } else ReferralConfig()
                }
                .wrapFirestoreCatch(OperationType.GET, path, userId)
        )
    }

    fun observeReferrals(userId: String, isAdminViewer: Boolean): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val query = if (isAdminViewer) {
            db.collection("referrals")
        } else {
            db.collection("referrals").whereEqualTo("referrerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, "referrals", uid)
        )
    }

    // --- CUSTOMER MUTATIONS ---

    suspend fun placeOrder(
        customerName: String,
        orderType: String,
        selections: List<String>,
        matchIds: List<String>,
        drawRound: String,
        stakeKs: Long,
        multiplier: Double,
        pickKeys: List<String> = emptyList(),
        autoAccept: Boolean = false,
        matchKickoffMs: Long = 0L,
        scanAtMs: Long = 0L,
        matchKickoffText: String = "",
        bettingConfig: BettingConfig? = null,
        lotteryConfig: Lottery2D3DControlConfig? = null,
        grossMultiplier: Double = 0.0,
        netPayoutLocked: Boolean = false
    ): Result<String> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val orderPath = "orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderType in listOf("parlay", "body_goal", "one_express", "five_five_five", "three_d", "two_d")) { "Invalid order type" }
            require(selections.isNotEmpty() && selections.size <= 30) { "Select 1 to 30 picks" }
            require(stakeKs in 100L..10_000_000L) { "Stake must be between 100 and 10,000,000 Ks" }
            require(multiplier in 1.0..10000.0) { "Invalid multiplier" }

            if (orderType == "parlay" && bettingConfig != null) {
                val legCount = matchIds.size.coerceAtLeast(selections.size)
                if (legCount < bettingConfig.minParlayLegs) {
                    throw IllegalStateException("မောင်းအနည်းဆုံး ${bettingConfig.minParlayLegs} ပွဲ ရွေးချယ်ရပါမည်")
                }
                if (legCount > bettingConfig.maxParlayLegs) {
                    throw IllegalStateException("မောင်းအများဆုံး ${bettingConfig.maxParlayLegs} ပွဲသာ ရွေးချယ်နိုင်ပါသည်")
                }
                if (stakeKs < bettingConfig.minParlayStakeKs) {
                    throw IllegalStateException("မောင်းအနည်းဆုံး လောင်းငွေ ${bettingConfig.minParlayStakeKs} Ks ဖြစ်ပါသည်")
                }
                if (stakeKs > bettingConfig.maxParlayStakeKs) {
                    throw IllegalStateException("မောင်းအများဆုံး လောင်းငွေ ${bettingConfig.maxParlayStakeKs} Ks ထက် မကျော်ရပါ")
                }
            }

            if (orderType in listOf("two_d", "three_d") && lotteryConfig != null) {
                val blockedList = if (orderType == "two_d") lotteryConfig.hotNumbers2D else lotteryConfig.hotNumbers3D
                val cleanBlocked = blockedList.map { it.trim() }.filter { it.isNotBlank() }.toSet()
                if (cleanBlocked.isNotEmpty()) {
                    val hitHot = selections.firstOrNull { sel ->
                        val digits = sel.substringBefore(" ").trim()
                        digits in cleanBlocked || sel.trim() in cleanBlocked
                    }
                    if (hitHot != null) {
                        throw IllegalStateException("ဟော့ဂဏန်း/ပိတ်ဂဏန်း ($hitHot) ဖြစ်သဖြင့် ထိုး၍မရပါ")
                    }
                }
                val breakLimit = if (orderType == "two_d") lotteryConfig.breakLimit2DKs else lotteryConfig.breakLimit3DKs
                if (breakLimit > 0L) {
                    val userExistingRoundOrders = db.collection("orders")
                        .whereEqualTo("userId", uid)
                        .get()
                        .await()
                        .toObjects(BetOrder::class.java)
                        .filter {
                            it.orderType == orderType &&
                                it.drawRound == drawRound &&
                                it.status in listOf("pending", "accepted")
                        }
                    val perNumberStake = (stakeKs / selections.size.coerceAtLeast(1)).coerceAtLeast(1L)
                    for (sel in selections) {
                        val numKey = sel.substringBefore(" ").trim()
                        val prevNumStake = userExistingRoundOrders
                            .filter { ord -> ord.selections.any { it.substringBefore(" ").trim() == numKey } }
                            .sumOf { ord -> ord.stakeKs / ord.selections.size.coerceAtLeast(1) }
                        if (prevNumStake + perNumberStake > breakLimit) {
                            throw IllegalStateException("ဂဏန်း $numKey သည် ဘရိတ်ကန့်သတ်ချက် (${breakLimit} Ks) ကျော်လွန်နေပါသည်")
                        }
                    }
                }
            }

            val safeName = customerName.trim().ifBlank { "Member" }.take(60)
            val safeSelections = selections.map { it.take(120) }
            val safeMatchIds = matchIds.take(15).map { it.take(128) }
            val safePickKeys = pickKeys.take(15).map { it.take(20) }
            val safeRound = drawRound.take(60)
            val safeKickoffText = matchKickoffText.trim().take(160)
            val rawPotentialPayout = (stakeKs * multiplier).roundToLong().coerceAtLeast(stakeKs)
            val potentialPayout = if (orderType == "parlay" && bettingConfig != null && bettingConfig.maxParlayPayoutKs > 0L) {
                rawPotentialPayout.coerceAtMost(bettingConfig.maxParlayPayoutKs).coerceAtLeast(stakeKs)
            } else {
                rawPotentialPayout
            }
            val effectiveAutoAccept = if (orderType in listOf("two_d", "three_d") && lotteryConfig != null) {
                autoAccept || lotteryConfig.autoAcceptLotteryOrders
            } else {
                autoAccept
            }

            val userRef = db.collection("users").document(uid)
            val orderRef = db.collection("orders").document(orderId)
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txRef = db.collection("transactions").document(txId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val nowMs = MyanmarTimeUtil.nowMs()
                val isFootballOrder = orderType in listOf("parlay", "body_goal", "one_express", "five_five_five")
                if (isFootballOrder && safeMatchIds.isNotEmpty()) {
                    safeMatchIds.distinct().forEach { mId ->
                        val mSnap = tx.get(db.collection("matches").document(mId))
                        if (!mSnap.exists()) {
                            throw IllegalStateException("ရွေးချယ်ထားသော ပွဲစဉ်ကို မတွေ့ရှိပါ")
                        }
                        val mStatus = mSnap.getString("status").orEmpty()
                        val mLiveClock = mSnap.getString("liveClock").orEmpty().trim()
                        val mKickoffLabel = mSnap.getString("kickoffLabel").orEmpty()
                        val mDate = mSnap.getString("matchDate").orEmpty()
                        val mKickoffEpoch = mSnap.getLong("kickoffEpochMs") ?: 0L
                        val mObj = SportMatch(
                            id = mId,
                            kickoffLabel = mKickoffLabel,
                            matchDate = mDate,
                            kickoffEpochMs = mKickoffEpoch,
                            status = mStatus,
                            liveClock = mLiveClock
                        )
                        val resolvedMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(mObj, nowMs)
                        if (mStatus != "open" || mLiveClock.isNotBlank() || (resolvedMs in 1L..nowMs)) {
                            throw IllegalStateException("ပွဲစတင်ပြီး သို့မဟုတ် ပြီးဆုံးပြီး ဖြစ်သဖြင့် လောင်းကြေးတင်၍မရပါ")
                        }
                    }
                }
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                if (curBalance < stakeKs) {
                    throw IllegalStateException("လက်ကျန်ငွေ မလုံလောက်ပါ (လိုအပ်ငွေ: $stakeKs Ks)")
                }
                val newBalance = curBalance - stakeKs
                val newActive = curActive + stakeKs

                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "activeStakeKs" to newActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to uid,
                        "customerName" to safeName,
                        "orderType" to orderType,
                        "selections" to safeSelections,
                        "matchIds" to safeMatchIds,
                        "pickKeys" to safePickKeys,
                        "drawRound" to safeRound,
                        "stakeKs" to stakeKs,
                        "multiplier" to multiplier,
                        "grossMultiplier" to grossMultiplier.coerceIn(0.0, 10000.0),
                        "netPayoutLocked" to netPayoutLocked,
                        "potentialPayoutKs" to potentialPayout,
                        "actualPayoutKs" to 0L,
                        "commissionPercent" to 0.0,
                        "commissionKs" to 0L,
                        "status" to if (effectiveAutoAccept) "accepted" else "pending",
                        "adminNote" to "",
                        "settledBy" to "",
                        "cashedOut" to false,
                        "isHidden" to false,
                        "matchKickoffMs" to matchKickoffMs.coerceAtLeast(0L),
                        "matchKickoffText" to safeKickoffText,
                        "scanAtMs" to scanAtMs.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "order_stake",
                        "direction" to "debit",
                        "amountKs" to stakeKs,
                        "title" to "${orderTypeLabel(orderType)} အော်ဒါတင်ခြင်း (${safeSelections.first()})",
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                orderId
            }.await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderPath)
            Result.failure(e)
        }
    }

    suspend fun submitWalletRequest(
        customerName: String,
        requestType: String,
        amountKs: Long,
        channel: String,
        referenceNote: String,
        walletConfig: WalletConfig = WalletConfig(),
        receiptImageBase64: String = "",
        targetAdminId: String = "",
        targetAdminName: String = "",
        paymentAccountId: String = ""
    ): Result<Unit> {
        val reqId = "wr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val reqPath = "wallet_requests/$reqId"
        return try {
            val uid = requireUserId()
            require(requestType in listOf("topup", "withdraw")) { "Invalid request type" }
            require(amountKs in 500L..10_000_000L) { "ပမာဏသည် 500 Ks မှ 10,000,000 Ks အတွင်း ဖြစ်ရပါမည်" }
            val safeChannel = channel.trim().take(40)
            val safeRef = referenceNote.trim().take(120)
            require(safeChannel.isNotBlank()) { "ငွေပေးချေမှုနည်းလမ်း ရွေးချယ်ပါ" }
            require(safeRef.isNotBlank()) { "အထောက်အထား / ဖုန်းနံပါတ် ထည့်သွင်းပါ" }
            val safeName = customerName.trim().ifBlank { "Member" }.take(60)
            val safeReceipt = receiptImageBase64.trim().take(180_000)
            val safeTargetAdminId = targetAdminId.trim().take(128)
            val safeTargetAdminName = targetAdminName.trim().take(60)
            val safePaymentAccountId = paymentAccountId.trim().take(128)

            val ratePercent = if (requestType == "topup") walletConfig.depositPercent else walletConfig.withdrawPercent
            val rateMode = if (ratePercent <= 0.0) "none" else if (requestType == "topup") walletConfig.depositMode else walletConfig.withdrawMode
            val netAmountKs = if (requestType == "topup") walletConfig.computeNetTopup(amountKs) else walletConfig.computeNetWithdraw(amountKs)

            val reqRef = db.collection("wallet_requests").document(reqId)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "customerName" to safeName,
                "requestType" to requestType,
                "amountKs" to amountKs,
                "channel" to safeChannel,
                "referenceNote" to safeRef,
                "receiptImageBase64" to safeReceipt,
                "status" to "pending",
                "adminNote" to "",
                "processedBy" to "",
                "ratePercent" to ratePercent.coerceIn(0.0, 100.0),
                "rateMode" to if (rateMode in listOf("none", "bonus", "fee")) rateMode else "none",
                "netAmountKs" to netAmountKs.coerceIn(0L, 100_000_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeTargetAdminId.isNotBlank()) payload["targetAdminId"] = safeTargetAdminId
            if (safeTargetAdminName.isNotBlank()) payload["targetAdminName"] = safeTargetAdminName
            if (safePaymentAccountId.isNotBlank()) payload["paymentAccountId"] = safePaymentAccountId

            if (requestType == "withdraw") {
                val userRef = db.collection("users").document(uid)
                val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
                db.runTransaction { tx ->
                    val userSnap = tx.get(userRef)
                    val curBalance = userSnap.getLong("balanceKs") ?: 0L
                    if (curBalance < amountKs) {
                        throw IllegalStateException("လက်ကျန်ငွေ မလုံလောက်ပါ")
                    }
                    val newBalance = curBalance - amountKs
                    tx.update(
                        userRef,
                        mapOf(
                            "balanceKs" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(reqRef, payload)
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "txType" to "withdraw",
                            "direction" to "debit",
                            "amountKs" to amountKs,
                            "title" to "ငွေထုတ်တောင်းဆိုခြင်း ($safeChannel • ရမည့်ငွေ ${netAmountKs} Ks)",
                            "balanceAfterKs" to newBalance,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } else {
                reqRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reqPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank() && ID_REGEX.matches(orderId)) { "Invalid order ID" }
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCompletedOrders(orderIds: List<String>): Result<Int> {
        val path = "orders"
        return try {
            requireUserId()
            val validIds = orderIds.filter { it.isNotBlank() && ID_REGEX.matches(it) }
            if (validIds.isEmpty()) return Result.success(0)
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(db.collection("orders").document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun exchangePoints(pointsToExchange: Long): Result<Long> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(pointsToExchange >= 10L) { "အနည်းဆုံး 10 ပွိုင့်မှ စတင်လဲလှယ်နိုင်ပါသည်" }
            val creditKs = pointsToExchange * 10L

            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val curPoints = userSnap.getLong("rewardPoints") ?: 0L
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                if (curPoints < pointsToExchange) {
                    throw IllegalStateException("ပွိုင့် မလုံလောက်ပါ (လက်ရှိ: $curPoints Pts)")
                }
                val newPoints = curPoints - pointsToExchange
                val newBalance = curBalance + creditKs

                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "rewardPoints" to newPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "rewardPoints" to newPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "point_exchange",
                        "direction" to "credit",
                        "amountKs" to creditKs,
                        "title" to "ပွိုင့် $pointsToExchange Pts ကို $creditKs Ks သို့ လဲလှယ်ခြင်း",
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                creditKs
            }.await()
            Result.success(creditKs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOnlinePresence(
        isOnline: Boolean,
        activityStatus: String? = null,
        currentActivityLabel: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val payload = mutableMapOf<String, Any>(
                "isOnline" to isOnline,
                "activityStatus" to (activityStatus?.takeIf { it in listOf("online", "playing", "offline") }
                    ?: if (isOnline) "online" else "offline"),
                "lastSeenAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentActivityLabel != null) {
                payload["currentActivityLabel"] = currentActivityLabel.trim().take(60)
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCustomerSecurityPin(pinHash: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val verifiedUid = requireUserId()
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "securityPinHash" to pinHash.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun playMiniGameRound(
        customerName: String,
        gameType: String,
        betLabel: String,
        outcomeLabel: String,
        stakeKs: Long,
        payoutKs: Long
    ): Result<MiniGameRound> {
        val roundId = "rnd_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "mini_game_rounds/$roundId"
        return try {
            val uid = requireUserId()
            require(gameType in listOf("dice", "six_animals", "dragon_tiger", "lucky_wheel")) { "Invalid game type" }
            require(stakeKs in 100L..1_000_000L) { "လောင်းကြေးသည် 100 Ks မှ 1,000,000 Ks အတွင်း ဖြစ်ရပါမည်" }
            require(payoutKs in 0L..(stakeKs * 100L)) { "Invalid payout" }

            val userRef = db.collection("users").document(uid)
            val roundRef = db.collection("mini_game_rounds").document(roundId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            val userSnap = userRef.get().await()
            val curBalance = userSnap.getLong("balanceKs") ?: 0L
            val curWon = userSnap.getLong("totalWonKs") ?: 0L
            val locked = userSnap.getBoolean("isLocked") == true
            if (locked) throw IllegalStateException("သင့်အကောင့် ယာယီပိတ်ထားပါသည်")
            if (curBalance < stakeKs) {
                throw IllegalStateException("လက်ကျန်ငွေ မလုံလောက်ပါ (လိုအပ်ငွေ: $stakeKs Ks)")
            }

            val newBalance = (curBalance - stakeKs + payoutKs).coerceAtLeast(0L)
            val newWon = curWon + payoutKs
            val safeName = customerName.trim().ifBlank { "Member" }.take(60)
            val safeBet = betLabel.trim().ifBlank { gameType }.take(200)
            val safeOutcome = outcomeLabel.trim().ifBlank { "-" }.take(200)

            val batch = db.batch()
            batch.set(
                roundRef,
                mapOf(
                    "userId" to uid,
                    "customerName" to safeName,
                    "gameType" to gameType,
                    "betLabel" to safeBet,
                    "outcomeLabel" to safeOutcome,
                    "stakeKs" to stakeKs,
                    "payoutKs" to payoutKs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "balanceKs" to newBalance,
                    "totalWonKs" to newWon,
                    "lastRoundId" to roundId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val gameLabel = when (gameType) {
                "dice" -> "အံစာတုံး"
                "six_animals" -> "၆ကောင်ဂျင်"
                "dragon_tiger" -> "နဂါး vs ကျား"
                "lucky_wheel" -> "ကံစမ်းဘီးလှည့်"
                else -> "ဂိမ်း"
            }
            if (payoutKs > 0L) {
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "mini_game_win",
                        "direction" to "credit",
                        "amountKs" to payoutKs,
                        "title" to "$gameLabel အနိုင် ($safeBet • $safeOutcome)".take(120),
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "mini_game_stake",
                        "direction" to "debit",
                        "amountKs" to stakeKs,
                        "title" to "$gameLabel ($safeBet • $safeOutcome)".take(120),
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(
                MiniGameRound(
                    id = roundId,
                    userId = uid,
                    customerName = safeName,
                    gameType = gameType,
                    betLabel = safeBet,
                    outcomeLabel = safeOutcome,
                    stakeKs = stakeKs,
                    payoutKs = payoutKs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemAdminInvite(displayName: String, rawCode: String): Result<Unit> {
        val code = rawCode.trim().uppercase()
        val invitePath = "admin_invites/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..32 && ID_REGEX.matches(code)) { "Invite Code ပုံစံ မမှန်ကန်ပါ" }

            val inviteSnap = db.collection("admin_invites").document(code).get().await()
            if (!inviteSnap.exists() || inviteSnap.getBoolean("active") != true) {
                throw IllegalArgumentException("Invite Code မရှိပါ သို့မဟုတ် ပိတ်ထားပါသည်")
            }
            val assignedEmail = inviteSnap.getString("assignedEmail").orEmpty().trim()
            val curEmail = auth.currentUser?.email.orEmpty().trim()
            if (assignedEmail.isNotBlank() && !curEmail.equals(assignedEmail, ignoreCase = true)) {
                throw IllegalArgumentException("ဤ Invite Code သည် $assignedEmail အတွက်သာ ဖြစ်ပါသည်")
            }

            val addedBy = inviteSnap.getString("createdBy") ?: uid
            val safeName = displayName.trim().ifBlank { "Second Admin" }.take(60)
            val initialPinHash = inviteSnap.getString("initialPinHash").orEmpty()
            @Suppress("UNCHECKED_CAST")
            val defaultPerms = (inviteSnap.get("defaultPermissions") as? Map<String, Boolean>)
                ?: AdminPermissions.PRESET_WALLET_CASHIER.toMap()

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "email" to curEmail.take(120),
                "role" to "admin",
                "status" to "active",
                "addedBy" to addedBy,
                "inviteCodeUsed" to code,
                "pinHash" to initialPinHash.take(128),
                "forceLogoutAtMs" to 0L,
                "permissions" to defaultPerms,
                "walletBalanceKs" to 0L,
                "totalAllocatedKs" to 0L,
                "totalTopupsGivenKs" to 0L,
                "totalWithdrawalsTakenKs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, invitePath)
            Result.failure(e)
        }
    }

    // --- ADMIN ACTIONS ---

    suspend fun acceptOrder(orderId: String, adminNote: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val adminUid = requireUserId()
            require(orderId.isNotBlank() && ID_REGEX.matches(orderId))
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to "accepted",
                    "adminNote" to adminNote.trim().take(200),
                    "settledBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleOrderWon(
        order: BetOrder,
        adminNote: String,
        bettingConfig: BettingConfig = BettingConfig(),
        customCommissionPercent: Double? = null,
        customGrossPayoutKs: Long? = null,
        isNetPayoutOverride: Boolean = false
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.id.isNotBlank())
            val orderRef = db.collection("orders").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val lbRef = db.collection("leaderboard").document(order.userId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            val useLockedNet = isNetPayoutOverride || (order.netPayoutLocked && customCommissionPercent == null)
            val (appliedPct, commissionKs, payout) = if (useLockedNet) {
                val netPay = (customGrossPayoutKs ?: order.potentialPayoutKs).coerceIn(1L, 1_000_000_000L)
                val grossRef = if (order.grossMultiplier > order.multiplier) {
                    (order.stakeKs * order.grossMultiplier).roundToLong().coerceAtLeast(netPay)
                } else {
                    netPay
                }
                val infoComm = (grossRef - netPay).coerceAtLeast(0L)
                val infoPct = if (infoComm > 0L) bettingConfig.resolveCommissionPercent(order.orderType, order.matchIds.size) else 0.0
                Triple(infoPct, infoComm, netPay)
            } else {
                val grossPayout = (customGrossPayoutKs ?: order.potentialPayoutKs).coerceIn(1L, 1_000_000_000L)
                val resolvedDefaultPct = bettingConfig.resolveCommissionPercent(order.orderType, order.matchIds.size)
                val pct = (customCommissionPercent ?: resolvedDefaultPct).coerceIn(0.0, 50.0)
                val (cKs, pKs) = bettingConfig.computeCommissionAndNet(order.stakeKs, grossPayout, pct)
                Triple(pct, cKs, pKs)
            }
            val bonusPts = (order.stakeKs / 100L).coerceAtLeast(10L)
            val noteSuffix = if (commissionKs > 0L) " (အကောက် ${appliedPct}% -${commissionKs} Ks)" else ""
            val finalNote = (adminNote.trim().ifBlank { "အနိုင်ရ - ငွေရှင်းပြီး" } + noteSuffix).take(200)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                val curWon = userSnap.getLong("totalWonKs") ?: 0L
                val curPts = userSnap.getLong("rewardPoints") ?: 0L

                val newBalance = curBalance + payout
                val newActive = (curActive - order.stakeKs).coerceAtLeast(0L)
                val newWon = curWon + payout
                val newPts = curPts + bonusPts

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "won",
                        "actualPayoutKs" to payout,
                        "commissionPercent" to appliedPct,
                        "commissionKs" to commissionKs,
                        "adminNote" to finalNote,
                        "settledBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "activeStakeKs" to newActive,
                        "totalWonKs" to newWon,
                        "rewardPoints" to newPts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "rewardPoints" to newPts,
                            "totalWonKs" to newWon,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        lbRef,
                        mapOf(
                            "userId" to order.userId,
                            "displayName" to order.customerName.ifBlank { "Member" }.take(60),
                            "rewardPoints" to newPts,
                            "totalWonKs" to newWon,
                            "visibility" to "public",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val txTitle = if (commissionKs > 0L) {
                    "${orderTypeLabel(order.orderType)} အနိုင်ရရှိငွေ (အကောက် -${commissionKs} Ks)"
                } else {
                    "${orderTypeLabel(order.orderType)} အနိုင်ရရှိငွေ"
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to order.userId,
                        "txType" to "order_win",
                        "direction" to "credit",
                        "amountKs" to payout,
                        "title" to txTitle.take(120),
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleOrderPartialReturn(order: BetOrder, returnKs: Long, adminNote: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.id.isNotBlank())
            val safeReturn = returnKs.coerceIn(0L, order.stakeKs)
            val orderRef = db.collection("orders").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                val newBalance = curBalance + safeReturn
                val newActive = (curActive - order.stakeKs).coerceAtLeast(0L)

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "lost",
                        "actualPayoutKs" to safeReturn,
                        "commissionPercent" to 0.0,
                        "commissionKs" to 0L,
                        "adminNote" to adminNote.trim().ifBlank { "တစ်ဝက်ရှုံး ပြန်အမ်းငွေ" }.take(200),
                        "settledBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "activeStakeKs" to newActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (safeReturn > 0L) {
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to order.userId,
                            "txType" to "order_refund",
                            "direction" to "credit",
                            "amountKs" to safeReturn,
                            "title" to "${orderTypeLabel(order.orderType)} ပြန်အမ်းငွေ",
                            "balanceAfterKs" to newBalance,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleOrderLost(order: BetOrder, adminNote: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.id.isNotBlank())
            val orderRef = db.collection("orders").document(order.id)
            val userRef = db.collection("users").document(order.userId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                val newActive = (curActive - order.stakeKs).coerceAtLeast(0L)

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "lost",
                        "actualPayoutKs" to 0L,
                        "adminNote" to adminNote.trim().ifBlank { "စာရင်းပိတ်ပြီး" }.take(200),
                        "settledBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "activeStakeKs" to newActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectOrder(order: BetOrder, adminNote: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val adminUid = requireUserId()
            require(order.id.isNotBlank())
            val orderRef = db.collection("orders").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                val newBalance = curBalance + order.stakeKs
                val newActive = (curActive - order.stakeKs).coerceAtLeast(0L)

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "rejected",
                        "actualPayoutKs" to 0L,
                        "adminNote" to adminNote.trim().ifBlank { "ပယ်ဖျက်ပြီး - ငွေပြန်အမ်းပြီး" }.take(200),
                        "settledBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "activeStakeKs" to newActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to order.userId,
                        "txType" to "order_refund",
                        "direction" to "credit",
                        "amountKs" to order.stakeKs,
                        "title" to "အော်ဒါပယ်ဖျက် ငွေပြန်အမ်းခြင်း",
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cashOutParlayOrder(
        order: BetOrder,
        quote: CashOutQuote
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.userId == uid) { "ကိုယ်ပိုင်အော်ဒါသာ Cash Out လုပ်နိုင်ပါသည်" }
            require(quote.eligible && quote.payoutKs >= 100L && quote.payoutKs <= order.potentialPayoutKs) {
                quote.reason.ifBlank { "Cash Out လုပ်၍မရသေးပါ" }
            }
            val orderRef = db.collection("orders").document(order.id)
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
            db.runTransaction { tx ->
                val ordSnap = tx.get(orderRef)
                val userSnap = tx.get(userRef)
                val curStatus = ordSnap.getString("status").orEmpty()
                val alreadyCashedOut = ordSnap.getBoolean("cashedOut") ?: false
                if (curStatus !in listOf("pending", "accepted") || alreadyCashedOut) {
                    throw IllegalStateException("ဤအော်ဒါကို စာရင်းရှင်းပြီးသား ဖြစ်ပါသည်")
                }
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curActive = userSnap.getLong("activeStakeKs") ?: 0L
                val curWon = userSnap.getLong("totalWonKs") ?: 0L
                val newBalance = curBalance + quote.payoutKs
                val newActive = (curActive - order.stakeKs).coerceAtLeast(0L)
                val newWon = curWon + quote.payoutKs
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "won",
                        "cashedOut" to true,
                        "actualPayoutKs" to quote.payoutKs,
                        "adminNote" to "Cash Out ထုတ်ယူပြီး (${quote.wonLegsCount}/${quote.totalLegs} ပွဲနိုင်)".take(200),
                        "settledBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to newBalance,
                        "activeStakeKs" to newActive,
                        "totalWonKs" to newWon,
                        "lastCashOutOrderId" to order.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "order_win",
                        "direction" to "credit",
                        "amountKs" to quote.payoutKs,
                        "title" to "${orderTypeLabel(order.orderType)} Cash Out ထုတ်ယူငွေ (${quote.wonLegsCount}/${quote.totalLegs} ပွဲနိုင်)".take(120),
                        "balanceAfterKs" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun processWalletRequest(
        req: WalletRequest,
        approve: Boolean,
        adminNote: String,
        walletConfig: WalletConfig = WalletConfig(),
        isOwner: Boolean = true,
        dualApprovalThresholdKs: Long = 300_000L,
        overrideTargetAdminId: String = "",
        overrideTargetAdminName: String = ""
    ): Result<Unit> {
        val path = "wallet_requests/${req.id}"
        return try {
            val adminUid = requireUserId()
            require(req.id.isNotBlank())
            val reqRef = db.collection("wallet_requests").document(req.id)
            val userRef = db.collection("users").document(req.userId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            val needsDualApproval = approve &&
                !isOwner &&
                req.status == "pending" &&
                req.requestType == "withdraw" &&
                dualApprovalThresholdKs > 0L &&
                req.amountKs >= dualApprovalThresholdKs

            val nextStatus = when {
                needsDualApproval -> "awaiting_main_approval"
                approve -> "approved"
                else -> "rejected"
            }

            val authoritativeNetKs = if (req.requestType == "topup") {
                walletConfig.computeNetTopup(req.amountKs)
            } else {
                walletConfig.computeNetWithdraw(req.amountKs)
            }

            val cleanOverrideId = overrideTargetAdminId.trim().take(128)
            val cleanOverrideName = overrideTargetAdminName.trim().take(60)

            // Pre-check referral eligibility outside transaction so collection query stays read-only before tx writes
            var preReferredByUid = ""
            var preReferrerCompletedCount = 0
            if (nextStatus == "approved" && req.requestType == "topup") {
                val preUserSnap = runCatching { userRef.get().await() }.getOrNull()
                val refUid = preUserSnap?.getString("referredByUid").orEmpty().trim()
                val alreadyGranted = preUserSnap?.getBoolean("referralRewardGranted") ?: false
                if (refUid.isNotBlank() && refUid != req.userId && !alreadyGranted) {
                    preReferredByUid = refUid
                    preReferrerCompletedCount = runCatching {
                        db.collection("referrals")
                            .whereEqualTo("referrerUid", refUid)
                            .whereEqualTo("status", "completed")
                            .get()
                            .await()
                            .size()
                    }.getOrDefault(0)
                }
            }

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val curReqStatus = reqSnap.getString("status") ?: req.status
                if (curReqStatus !in listOf("pending", "awaiting_main_approval")) {
                    throw IllegalStateException("ဤတောင်းဆိုမှုကို စာရင်းရှင်းပြီးသား ဖြစ်ပါသည်")
                }
                if (curReqStatus == "awaiting_main_approval" && !isOwner) {
                    throw IllegalStateException("Main Admin ၏ အတည်ပြုချက်သာ လိုအပ်ပါသည်")
                }

                val userSnap = tx.get(userRef)
                val curBalance = userSnap.getLong("balanceKs") ?: 0L
                val curRefereePts = userSnap.getLong("rewardPoints") ?: 0L
                val userReferredByUid = userSnap.getString("referredByUid").orEmpty().trim()
                val userReferralRewardGranted = userSnap.getBoolean("referralRewardGranted") ?: false

                val existingTargetId = reqSnap.getString("targetAdminId").orEmpty().ifBlank { req.targetAdminId }.trim()
                val existingTargetName = reqSnap.getString("targetAdminName").orEmpty().ifBlank { req.targetAdminName }.trim()
                val existingPayAccId = reqSnap.getString("paymentAccountId").orEmpty().ifBlank { req.paymentAccountId }.trim()
                val existingProcessedBy = reqSnap.getString("processedBy").orEmpty().ifBlank { req.processedBy }.trim()

                var resolvedTargetAdminId = when {
                    !isOwner -> adminUid
                    cleanOverrideId.isNotBlank() -> cleanOverrideId
                    existingTargetId.isNotBlank() -> existingTargetId
                    curReqStatus == "awaiting_main_approval" &&
                        existingProcessedBy.isNotBlank() &&
                        existingProcessedBy != adminUid -> existingProcessedBy
                    else -> ""
                }
                var resolvedTargetAdminName = when {
                    !isOwner -> ""
                    cleanOverrideId.isNotBlank() -> cleanOverrideName
                    existingTargetId.isNotBlank() -> existingTargetName
                    else -> ""
                }

                if (isOwner && resolvedTargetAdminId.isBlank() && existingPayAccId.isNotBlank()) {
                    val paySnap = tx.get(db.collection("payment_accounts").document(existingPayAccId))
                    val ownerId = paySnap.getString("ownerAdminId").orEmpty().trim()
                    if (ownerId.isNotBlank()) {
                        resolvedTargetAdminId = ownerId
                        resolvedTargetAdminName = paySnap.getString("ownerAdminName").orEmpty().trim()
                    }
                }

                val settleAdminRef = if (nextStatus == "approved" && resolvedTargetAdminId.isNotBlank()) {
                    db.collection("admins").document(resolvedTargetAdminId)
                } else null
                val settleAdminSnap = settleAdminRef?.let { tx.get(it) }
                val isSecondAdminDoc = settleAdminSnap != null &&
                    settleAdminSnap.exists() &&
                    settleAdminSnap.getString("role") != "owner"

                // Pre-read referral docs BEFORE any writes inside transaction
                val shouldCheckReferral = nextStatus == "approved" &&
                    req.requestType == "topup" &&
                    userReferredByUid.isNotBlank() &&
                    userReferredByUid == preReferredByUid &&
                    !userReferralRewardGranted
                val refCfgSnap = if (shouldCheckReferral) tx.get(db.collection("app_settings").document("referral_config")) else null
                val referrerRef = if (shouldCheckReferral) db.collection("users").document(userReferredByUid) else null
                val referrerSnap = referrerRef?.let { tx.get(it) }
                val referralRecRef = if (shouldCheckReferral) db.collection("referrals").document(req.userId) else null
                val referralRecSnap = referralRecRef?.let { tx.get(it) }
                val refereeLbRef = if (shouldCheckReferral) db.collection("leaderboard").document(req.userId) else null
                val refereeLbSnap = refereeLbRef?.let { tx.get(it) }
                val referrerLbRef = if (shouldCheckReferral) db.collection("leaderboard").document(userReferredByUid) else null
                val referrerLbSnap = referrerLbRef?.let { tx.get(it) }

                val noteText = when {
                    needsDualApproval -> adminNote.trim().ifBlank { "ပမာဏကြီးသဖြင့် Main Admin အတည်ပြုချက် တင်ပြထားသည်" }
                    approve -> adminNote.trim().ifBlank { "အတည်ပြုပြီး" }
                    else -> adminNote.trim().ifBlank { "ပယ်ဖျက်ပြီး" }
                }.take(200)

                if (settleAdminRef != null && isSecondAdminDoc) {
                    val curAdminFloat = settleAdminSnap.getLong("walletBalanceKs") ?: 0L
                    val curTopupsGiven = settleAdminSnap.getLong("totalTopupsGivenKs") ?: 0L
                    val curWithdrawalsTaken = settleAdminSnap.getLong("totalWithdrawalsTakenKs") ?: 0L
                    if (req.requestType == "topup") {
                        val creditKs = authoritativeNetKs.coerceAtLeast(0L)
                        if (curAdminFloat < creditKs) {
                            throw IllegalStateException(
                                "Second Admin လက်ကျန်ငွေ ($curAdminFloat Ks) မလုံလောက်ပါ — ငွေဖြည့်ပေးရန် Main Admin ထံ တောင်းဆိုပါ"
                            )
                        }
                        tx.update(
                            settleAdminRef,
                            mapOf(
                                "walletBalanceKs" to (curAdminFloat - creditKs),
                                "totalTopupsGivenKs" to (curTopupsGiven + creditKs),
                                "totalWithdrawalsTakenKs" to curWithdrawalsTaken,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (req.requestType == "withdraw") {
                        val addFloatKs = req.amountKs.coerceAtLeast(0L)
                        val nextFloat = curAdminFloat + addFloatKs
                        require(nextFloat <= 1_000_000_000L) { "Second Admin Float ပမာဏ ကျော်လွန်နေပါသည်" }
                        tx.update(
                            settleAdminRef,
                            mapOf(
                                "walletBalanceKs" to nextFloat,
                                "totalTopupsGivenKs" to curTopupsGiven,
                                "totalWithdrawalsTakenKs" to (curWithdrawalsTaken + addFloatKs),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (resolvedTargetAdminName.isBlank()) {
                        resolvedTargetAdminName = settleAdminSnap.getString("displayName").orEmpty().take(60)
                    }
                }

                val reqUpdateMap = mutableMapOf<String, Any>(
                    "status" to nextStatus,
                    "netAmountKs" to authoritativeNetKs.coerceIn(0L, 100_000_000L),
                    "adminNote" to noteText,
                    "processedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isSecondAdminDoc && resolvedTargetAdminId.isNotBlank()) {
                    reqUpdateMap["targetAdminId"] = resolvedTargetAdminId
                    if (resolvedTargetAdminName.isNotBlank()) {
                        reqUpdateMap["targetAdminName"] = resolvedTargetAdminName
                    }
                }
                tx.update(reqRef, reqUpdateMap)

                if (nextStatus == "approved" && req.requestType == "topup") {
                    val creditKs = authoritativeNetKs
                    val newBalance = curBalance + creditKs
                    val rateText = if (walletConfig.depositPercent > 0.0 && walletConfig.depositMode != "none") {
                        val sign = if (walletConfig.depositMode == "bonus") "+" else "-"
                        " ($sign${walletConfig.depositPercent}%)"
                    } else ""

                    val refCfg = refCfgSnap?.takeIf { it.exists() }?.toObject(ReferralConfig::class.java) ?: ReferralConfig()
                    val grantReferralNow = shouldCheckReferral &&
                        req.amountKs >= refCfg.minDepositKs &&
                        referrerSnap != null && referrerSnap.exists() &&
                        referralRecSnap != null && referralRecSnap.exists() &&
                        referralRecSnap.getString("status") == "pending"

                    if (grantReferralNow) {
                        val refereeBonusPts = refCfg.welcomeBonusPoints.coerceIn(0L, 10_000L)
                        val referrerBonusPts = refCfg.pointsForCompletedCount(preReferrerCompletedCount + 1).coerceIn(0L, 10_000L)
                        val nextRefereePts = (curRefereePts + refereeBonusPts).coerceIn(0L, 100_000_000L)
                        val curReferrerPts = referrerSnap!!.getLong("rewardPoints") ?: 0L
                        val curReferrerBal = referrerSnap.getLong("balanceKs") ?: 0L
                        val nextReferrerPts = (curReferrerPts + referrerBonusPts).coerceIn(0L, 100_000_000L)

                        tx.update(
                            userRef,
                            mapOf(
                                "balanceKs" to newBalance,
                                "rewardPoints" to nextRefereePts,
                                "referralRewardGranted" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            referrerRef!!,
                            mapOf(
                                "rewardPoints" to nextReferrerPts,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            referralRecRef!!,
                            mapOf(
                                "status" to "completed",
                                "rewardPointsReferrer" to referrerBonusPts,
                                "rewardPointsReferee" to refereeBonusPts,
                                "completedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (refereeLbSnap != null && refereeLbSnap.exists()) {
                            tx.update(refereeLbRef!!, mapOf("rewardPoints" to nextRefereePts, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                        if (referrerLbSnap != null && referrerLbSnap.exists()) {
                            tx.update(referrerLbRef!!, mapOf("rewardPoints" to nextReferrerPts, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                        val refTxRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
                        tx.set(
                            refTxRef,
                            mapOf(
                                "userId" to userReferredByUid,
                                "txType" to "point_gift",
                                "direction" to "credit",
                                "amountKs" to 0L,
                                "title" to "သူငယ်ချင်းမိတ်ဆက် ဆုပွိုင့် (+$referrerBonusPts Pts)".take(120),
                                "balanceAfterKs" to curReferrerBal,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.update(
                            userRef,
                            mapOf(
                                "balanceKs" to newBalance,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to req.userId,
                            "txType" to "topup",
                            "direction" to "credit",
                            "amountKs" to creditKs,
                            "title" to "ငွေသွင်းအတည်ပြုပြီး (${req.channel}$rateText)",
                            "balanceAfterKs" to newBalance,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (nextStatus == "rejected" && req.requestType == "withdraw") {
                    val newBalance = curBalance + req.amountKs
                    tx.update(
                        userRef,
                        mapOf(
                            "balanceKs" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to req.userId,
                            "txType" to "order_refund",
                            "direction" to "credit",
                            "amountKs" to req.amountKs,
                            "title" to "ငွေထုတ်ပယ်ဖျက် - လက်ကျန်ငွေပြန်အမ်းပြီး",
                            "balanceAfterKs" to newBalance,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNewMatch(
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        boardSource: String = "standard",
        oneExpressKyay: String = "",
        fiveFiveFiveKyay: String = "",
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec? = null,
        matchDate: String = ""
    ): Result<Unit> {
        val matchId = "m_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "matches/$matchId"
        return try {
            val adminUid = requireUserId()
            require(league.isNotBlank() && homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "အသင်းနှင့် လိဂ်အမည် ဖြည့်စွက်ပါ" }
            val safeSource = boardSource.takeIf { it in listOf("standard", "one_express", "five_five_five") } ?: "standard"
            val safeHandicap = handicapLine.trim().ifBlank { "Home -0.5" }.take(40)
            val safeGoal = goalLine.trim().ifBlank { "2.5" }.take(20)
            val cleanKickoff = kickoffLabel.trim().ifBlank { "Tonight 21:00" }.take(40)
            val nowMs = MyanmarTimeUtil.nowMs()
            val explicitDate = matchDate.trim().takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
            val baseDateIso = explicitDate ?: MyanmarTimeUtil.todayIsoDate(nowMs)
            val resolvedKickoffMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(
                SportMatch(kickoffLabel = cleanKickoff, matchDate = baseDateIso, status = "open"),
                nowMs
            )
            val computedMatchDate = explicitDate ?: if (resolvedKickoffMs > 0L) {
                MyanmarTimeUtil.formatMatchDateIso(resolvedKickoffMs)
            } else {
                baseDateIso
            }
            val resolvedOneExp = oneExpressKyay.trim().ifBlank {
                if (safeSource == "one_express") com.example.data.betting.KyayFormatter.formatOneExpressKyay(safeHandicap, safeGoal) else ""
            }.take(60)
            val resolved555 = fiveFiveFiveKyay.trim().ifBlank {
                if (safeSource == "five_five_five") com.example.data.betting.KyayFormatter.formatFiveFiveFiveKyay(safeHandicap, safeGoal) else ""
            }.take(60)
            val est1x2 = com.example.data.betting.KyayFormatter.estimate1x2FromHandicap(safeHandicap)
            val win1 = (oneXBetOdds?.win1Odds ?: est1x2.first).coerceIn(1.01, 99.0)
            val draw = (oneXBetOdds?.drawOdds ?: est1x2.second).coerceIn(1.01, 99.0)
            val win2 = (oneXBetOdds?.win2Odds ?: est1x2.third).coerceIn(1.01, 99.0)
            val over = (oneXBetOdds?.overOdds ?: goalOdds).coerceIn(1.01, 99.0)
            val under = (oneXBetOdds?.underOdds ?: goalOdds).coerceIn(1.01, 99.0)
            val matchDoc = mutableMapOf<String, Any>(
                "league" to league.trim().take(60),
                "homeTeam" to homeTeam.trim().take(60),
                "awayTeam" to awayTeam.trim().take(60),
                "kickoffLabel" to cleanKickoff,
                "matchDate" to computedMatchDate,
                "kickoffEpochMs" to resolvedKickoffMs.coerceAtLeast(0L),
                "handicapLine" to safeHandicap,
                "goalLine" to safeGoal,
                "bodyOdds" to bodyOdds.coerceIn(1.05, 50.0),
                "goalOdds" to goalOdds.coerceIn(1.05, 50.0),
                "win1Odds" to win1,
                "drawOdds" to draw,
                "win2Odds" to win2,
                "overOdds" to over,
                "underOdds" to under,
                "status" to "open",
                "homeScore" to 0L,
                "awayScore" to 0L,
                "visibility" to "public",
                "boardSource" to safeSource,
                "oneExpressKyay" to resolvedOneExp,
                "fiveFiveFiveKyay" to resolved555,
                "autoUpdatedAtMs" to nowMs,
                "createdBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("matches").document(matchId).set(matchDoc).await()
            ensureMatchDateActiveWhenPublishing(computedMatchDate)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchDetails(
        matchId: String,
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
        oneExpressKyay: String? = null,
        fiveFiveFiveKyay: String? = null,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec? = null,
        matchDate: String? = null,
        visibility: String? = null
    ): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank() && ID_REGEX.matches(matchId)) { "Invalid match ID" }
            require(league.isNotBlank() && homeTeam.isNotBlank() && awayTeam.isNotBlank()) { "အသင်းနှင့် လိဂ်အမည် ဖြည့်စွက်ပါ" }
            require(status in listOf("open", "closed", "finished"))
            val cleanKickoff = kickoffLabel.trim().ifBlank { "Tonight 21:00" }.take(40)
            val explicitDate = matchDate?.trim()?.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
            val nowMs = MyanmarTimeUtil.nowMs()
            val resolvedKickoffMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(
                SportMatch(kickoffLabel = cleanKickoff, matchDate = explicitDate.orEmpty(), status = status),
                nowMs
            )
            val fields = mutableMapOf<String, Any>(
                "league" to league.trim().take(60),
                "homeTeam" to homeTeam.trim().take(60),
                "awayTeam" to awayTeam.trim().take(60),
                "kickoffLabel" to cleanKickoff,
                "handicapLine" to handicapLine.trim().ifBlank { "Home -0.5" }.take(40),
                "goalLine" to goalLine.trim().ifBlank { "2.5" }.take(20),
                "bodyOdds" to bodyOdds.coerceIn(1.0, 50.0),
                "goalOdds" to goalOdds.coerceIn(1.0, 50.0),
                "status" to status,
                "homeScore" to homeScore.coerceIn(0L, 99L),
                "awayScore" to awayScore.coerceIn(0L, 99L),
                "autoUpdatedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedKickoffMs > 0L) {
                fields["kickoffEpochMs"] = resolvedKickoffMs
                fields["matchDate"] = explicitDate ?: MyanmarTimeUtil.formatMatchDateIso(resolvedKickoffMs)
            } else if (explicitDate != null) {
                fields["matchDate"] = explicitDate
            }
            if (status == "finished") {
                fields["liveClock"] = "FT"
            }
            if (visibility != null && visibility in listOf("public", "hidden")) {
                fields["visibility"] = visibility
            }
            if (oneExpressKyay != null) {
                fields["oneExpressKyay"] = oneExpressKyay.trim().take(60)
            }
            if (fiveFiveFiveKyay != null) {
                fields["fiveFiveFiveKyay"] = fiveFiveFiveKyay.trim().take(60)
            }
            if (oneXBetOdds != null) {
                fields["win1Odds"] = oneXBetOdds.win1Odds.coerceIn(1.01, 99.0)
                fields["drawOdds"] = oneXBetOdds.drawOdds.coerceIn(1.01, 99.0)
                fields["win2Odds"] = oneXBetOdds.win2Odds.coerceIn(1.01, 99.0)
                fields["overOdds"] = oneXBetOdds.overOdds.coerceIn(1.01, 99.0)
                fields["underOdds"] = oneXBetOdds.underOdds.coerceIn(1.01, 99.0)
            }
            db.collection("matches").document(matchId).update(fields).await()
            if (visibility == "public" && status != "finished") {
                val targetDate = (fields["matchDate"] as? String)?.trim().orEmpty()
                if (targetDate.isNotBlank()) {
                    ensureMatchDateActiveWhenPublishing(targetDate)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMatchVisibility(matchId: String, visibility: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank() && ID_REGEX.matches(matchId)) { "Invalid match ID" }
            require(visibility in listOf("public", "hidden")) { "Invalid visibility" }
            val docRef = db.collection("matches").document(matchId)
            val snap = docRef.get().await()
            val curStatus = snap.getString("status").orEmpty()
            val matchDate = snap.getString("matchDate").orEmpty().trim()
            val updates = mutableMapOf<String, Any>(
                "visibility" to visibility,
                "autoUpdatedAtMs" to MyanmarTimeUtil.nowMs(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (curStatus != "finished") {
                if (visibility == "public" && curStatus != "open") {
                    updates["status"] = "open"
                } else if (visibility == "hidden" && curStatus == "open") {
                    updates["status"] = "closed"
                }
            }
            docRef.update(updates).await()
            if (visibility == "public" && curStatus != "finished" && matchDate.isNotBlank()) {
                ensureMatchDateActiveWhenPublishing(matchDate)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureMatchDateActiveWhenPublishing(matchDate: String) {
        val cleanDate = matchDate.trim().takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) } ?: return
        val cfgRef = db.collection("app_settings").document("board_config")
        val cfgSnap = runCatching { cfgRef.get().await() }.getOrNull() ?: return
        if (!cfgSnap.exists()) return
        val cfg = cfgSnap.toObject(BoardConfig::class.java) ?: return
        val todayIso = MyanmarTimeUtil.todayIsoDate()
        val existingDates = cfg.activeMatchDates
            .map { it.trim() }
            .filter { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) && it >= todayIso }
        val activeFilter = cfg.activeMatchDateFilter.trim().takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) && it >= todayIso }
        val hasDateRestriction = existingDates.isNotEmpty() || activeFilter != null
        if (!hasDateRestriction) return
        val mergedDates = (existingDates + listOfNotNull(activeFilter) + cleanDate)
            .distinct()
            .sorted()
            .take(14)
        if (mergedDates != cfg.activeMatchDates) {
            runCatching {
                cfgRef.update("activeMatchDates", mergedDates).await()
            }
        }
    }

    suspend fun publishAllHiddenMatches(boardSource: String? = null): Result<Int> {
        val path = "matches/bulk_publish"
        return try {
            requireUserId()
            val snap = db.collection("matches").get().await()
            val targets = snap.documents.filter { doc ->
                val boardMatch = boardSource.isNullOrBlank() ||
                    (boardSource == "standard" && (doc.getString("boardSource").isNullOrBlank() || doc.getString("boardSource") == "standard")) ||
                    doc.getString("boardSource") == boardSource
                val vis = doc.getString("visibility").orEmpty()
                val st = doc.getString("status").orEmpty()
                boardMatch && st != "finished" && (vis == "hidden" || st == "closed")
            }
            if (targets.isEmpty()) return Result.success(0)
            val nowMs = MyanmarTimeUtil.nowMs()
            targets.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "visibility" to "public",
                            "status" to "open",
                            "autoUpdatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            targets.mapNotNull { it.getString("matchDate")?.trim()?.takeIf { d -> d.isNotBlank() } }
                .distinct()
                .forEach { ensureMatchDateActiveWhenPublishing(it) }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun hideAllPublicMatches(boardSource: String? = null): Result<Int> {
        val path = "matches/bulk_hide"
        return try {
            requireUserId()
            val snap = db.collection("matches").get().await()
            val targets = snap.documents.filter { doc ->
                val boardMatch = boardSource.isNullOrBlank() ||
                    (boardSource == "standard" && (doc.getString("boardSource").isNullOrBlank() || doc.getString("boardSource") == "standard")) ||
                    doc.getString("boardSource") == boardSource
                val vis = doc.getString("visibility").orEmpty()
                val st = doc.getString("status").orEmpty()
                boardMatch && st != "finished" && (vis != "hidden" || st == "open")
            }
            if (targets.isEmpty()) return Result.success(0)
            val nowMs = MyanmarTimeUtil.nowMs()
            targets.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "visibility" to "hidden",
                            "status" to "closed",
                            "autoUpdatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            require(matchId.isNotBlank() && ID_REGEX.matches(matchId)) { "Invalid match ID" }
            db.collection("matches").document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNewLotteryDraw(
        roundTitle: String,
        closeTimeLabel: String,
        payoutMultiplier: Double,
        drawType: String = "3d"
    ): Result<Unit> {
        val drawId = "d_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "lottery_draws/$drawId"
        return try {
            val adminUid = requireUserId()
            require(roundTitle.isNotBlank()) { "ထီအကြိမ်အမည် ဖြည့်စွက်ပါ" }
            require(drawType in listOf("2d", "3d"))
            db.collection("lottery_draws").document(drawId).set(
                mapOf(
                    "drawType" to drawType,
                    "roundTitle" to roundTitle.trim().take(80),
                    "closeTimeLabel" to closeTimeLabel.trim().ifBlank { "3:30 PM" }.take(40),
                    "winningNumber" to "",
                    "payoutMultiplier" to payoutMultiplier.coerceIn(1.0, 1000.0),
                    "status" to "open",
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLotteryDraw(
        drawId: String,
        roundTitle: String,
        closeTimeLabel: String,
        payoutMultiplier: Double,
        winningNumber: String,
        status: String
    ): Result<Unit> {
        val path = "lottery_draws/$drawId"
        return try {
            requireUserId()
            require(drawId.isNotBlank() && ID_REGEX.matches(drawId)) { "Invalid draw ID" }
            require(roundTitle.isNotBlank()) { "ထီအကြိမ်အမည် ဖြည့်စွက်ပါ" }
            require(status in listOf("open", "closed", "finished"))
            val clean = winningNumber.trim().take(10)
            db.collection("lottery_draws").document(drawId).update(
                mapOf(
                    "roundTitle" to roundTitle.trim().take(80),
                    "closeTimeLabel" to closeTimeLabel.trim().ifBlank { "3:30 PM" }.take(40),
                    "payoutMultiplier" to payoutMultiplier.coerceIn(1.0, 1000.0),
                    "winningNumber" to clean,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLotteryDraw(drawId: String): Result<Unit> {
        val path = "lottery_draws/$drawId"
        return try {
            requireUserId()
            require(drawId.isNotBlank() && ID_REGEX.matches(drawId)) { "Invalid draw ID" }
            db.collection("lottery_draws").document(drawId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWalletRequest(requestId: String): Result<Unit> {
        val path = "wallet_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank() && ID_REGEX.matches(requestId)) { "Invalid request ID" }
            db.collection("wallet_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearProcessedWalletRequests(requestIds: List<String>): Result<Int> {
        val path = "wallet_requests"
        return try {
            requireUserId()
            val validIds = requestIds.filter { it.isNotBlank() && ID_REGEX.matches(it) }
            if (validIds.isEmpty()) return Result.success(0)
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(db.collection("wallet_requests").document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAdminInvite(
        label: String,
        assignedEmail: String = "",
        initialPinHash: String = "",
        permissions: AdminPermissions = AdminPermissions.PRESET_WALLET_CASHIER
    ): Result<String> {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        val code = "LTR-$suffix"
        val path = "admin_invites/$code"
        return try {
            val adminUid = requireUserId()
            val safeLabel = label.trim().ifBlank { "Second Admin" }.take(60)
            val payload = mutableMapOf<String, Any>(
                "code" to code,
                "label" to safeLabel,
                "active" to true,
                "assignedEmail" to assignedEmail.trim().take(120),
                "initialPinHash" to initialPinHash.take(128),
                "defaultPermissions" to permissions.toMap(),
                "createdBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("admin_invites").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAdminInvite(code: String, active: Boolean): Result<Unit> {
        val path = "admin_invites/$code"
        return try {
            requireUserId()
            db.collection("admin_invites").document(code).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdminMemberPermissions(adminUid: String, permissions: AdminPermissions): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            db.collection("admins").document(adminUid).update(
                mapOf(
                    "permissions" to permissions.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminMemberStatus(adminUid: String, status: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            require(status in listOf("active", "suspended"))
            db.collection("admins").document(adminUid).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAdminMemberPin(adminUid: String, pinHash: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            db.collection("admins").document(adminUid).update(
                mapOf(
                    "pinHash" to pinHash.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerForceLogoutAdmin(adminUid: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            db.collection("admins").document(adminUid).update(
                mapOf(
                    "forceLogoutAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerForceLogoutUser(userUid: String): Result<Unit> {
        val path = "users/$userUid"
        return try {
            requireUserId()
            db.collection("users").document(userUid).update(
                mapOf(
                    "forceLogoutAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCustomerLocked(userUid: String, locked: Boolean): Result<Unit> {
        val path = "users/$userUid"
        return try {
            requireUserId()
            db.collection("users").document(userUid).update(
                mapOf(
                    "isLocked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdminMember(adminUid: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            db.collection("admins").document(adminUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun allocateAdminFloat(targetAdminUid: String, deltaKs: Long): Result<Long> {
        val path = "admins/$targetAdminUid"
        return try {
            requireUserId()
            require(targetAdminUid.isNotBlank() && ID_REGEX.matches(targetAdminUid)) { "Invalid admin UID" }
            require(deltaKs != 0L) { "ငွေပမာဏ ထည့်သွင်းပါ" }
            val ref = db.collection("admins").document(targetAdminUid)
            val newBal = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Admin အကောင့် မတွေ့ပါ")
                val curBal = snap.getLong("walletBalanceKs") ?: 0L
                val curAlloc = snap.getLong("totalAllocatedKs") ?: 0L
                val nextBal = curBal + deltaKs
                if (nextBal < 0L) {
                    throw IllegalStateException("လက်ကျန်ငွေ ($curBal Ks) ထက် ပိုနှုတ်၍ မရပါ")
                }
                val safeBal = nextBal.coerceAtMost(1_000_000_000L)
                val safeAlloc = (curAlloc + deltaKs).coerceIn(0L, 1_000_000_000L)
                tx.update(
                    ref,
                    mapOf(
                        "walletBalanceKs" to safeBal,
                        "totalAllocatedKs" to safeAlloc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                safeBal
            }.await()
            Result.success(newBal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentAccount(
        accountId: String?,
        providerName: String,
        accountName: String,
        accountNumber: String,
        note: String,
        active: Boolean,
        ownerAdminId: String = "",
        ownerAdminName: String = ""
    ): Result<Unit> {
        val id = accountId?.takeIf { it.isNotBlank() && ID_REGEX.matches(it) }
            ?: "pay_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "payment_accounts/$id"
        return try {
            val adminUid = requireUserId()
            require(providerName.isNotBlank() && accountName.isNotBlank() && accountNumber.isNotBlank()) {
                "ဘဏ်/Pay အမည်၊ အကောင့်အမည် နှင့် နံပါတ် ဖြည့်စွက်ပါ"
            }
            val ref = db.collection("payment_accounts").document(id)
            val snap = ref.get().await()
            val safeOwnerId = ownerAdminId.trim().take(128)
            val safeOwnerName = ownerAdminName.trim().take(60)
            if (snap.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "providerName" to providerName.trim().take(40),
                    "accountName" to accountName.trim().take(80),
                    "accountNumber" to accountNumber.trim().take(60),
                    "note" to note.trim().take(120),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeOwnerId.isNotBlank()) updateMap["ownerAdminId"] = safeOwnerId
                if (safeOwnerName.isNotBlank()) updateMap["ownerAdminName"] = safeOwnerName
                ref.update(updateMap).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "providerName" to providerName.trim().take(40),
                    "accountName" to accountName.trim().take(80),
                    "accountNumber" to accountNumber.trim().take(60),
                    "note" to note.trim().take(120),
                    "active" to active,
                    "createdBy" to adminUid,
                    "ownerAdminId" to safeOwnerId,
                    "ownerAdminName" to safeOwnerName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentAccount(accountId: String): Result<Unit> {
        val path = "payment_accounts/$accountId"
        return try {
            requireUserId()
            require(accountId.isNotBlank() && ID_REGEX.matches(accountId))
            db.collection("payment_accounts").document(accountId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSystemGameConfig(config: SystemGameConfig): Result<Unit> {
        val path = "app_settings/system_config"
        return try {
            val adminUid = requireUserId()
            val minStake = config.minStakeKs.coerceIn(100L, 1_000_000L)
            val maxStake = config.maxStakeKs.coerceIn(minStake, 50_000_000L)
            db.collection("app_settings").document("system_config").set(
                mapOf(
                    "enabledGames" to config.enabledGames.take(20),
                    "disabledGames" to config.disabledGames.take(20),
                    "perGameReopenAtMs" to config.perGameReopenAtMs
                        .filterKeys { it.isNotBlank() }
                        .entries
                        .take(20)
                        .associate { it.key.take(30) to it.value.coerceAtLeast(0L) },
                    "dualApprovalThresholdKs" to config.dualApprovalThresholdKs.coerceIn(0L, 100_000_000L),
                    "minStakeKs" to minStake,
                    "maxStakeKs" to maxStake,
                    "twoDPayoutMultiplier" to config.twoDPayoutMultiplier.coerceIn(1.0, 200.0),
                    "threeDPayoutMultiplier" to config.threeDPayoutMultiplier.coerceIn(1.0, 1000.0),
                    "dicePayoutMultiplier" to config.dicePayoutMultiplier.coerceIn(1.0, 100.0),
                    "sixAnimalsPayoutMultiplier" to config.sixAnimalsPayoutMultiplier.coerceIn(1.0, 100.0),
                    "bonusPromoText" to config.bonusPromoText.trim().take(200),
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.trim().take(300),
                    "hideTwoD" to config.hideTwoD,
                    "hideThreeD" to config.hideThreeD,
                    "footballPaused" to config.footballPaused,
                    "footballReopenAtMs" to config.footballReopenAtMs.coerceAtLeast(0L),
                    "gamesPaused" to config.gamesPaused,
                    "gamesReopenAtMs" to config.gamesReopenAtMs.coerceAtLeast(0L),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSecurityConfig(config: SecurityConfig): Result<Unit> {
        val path = "app_settings/security_config"
        return try {
            val adminUid = requireUserId()
            db.collection("app_settings").document("security_config").set(
                mapOf(
                    "requireAdminPin" to config.requireAdminPin,
                    "ipWhitelistEnabled" to config.ipWhitelistEnabled,
                    "allowedIps" to config.allowedIps.map { it.trim() }.filter { it.isNotBlank() }.take(50),
                    "globalForceLogoutAtMs" to config.globalForceLogoutAtMs.coerceAtLeast(0L),
                    "hidePublicIpDisplay" to config.hidePublicIpDisplay,
                    "maskCustomerPiiForSubAdmins" to config.maskCustomerPiiForSubAdmins,
                    "screenshotProtectionEnabled" to config.screenshotProtectionEnabled,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordAuditLog(
        actorName: String,
        actorRole: String,
        action: String,
        category: String,
        targetId: String = "",
        targetName: String = "",
        details: String = ""
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            db.collection("audit_logs").document(logId).set(
                mapOf(
                    "actorId" to uid,
                    "actorName" to actorName.trim().ifBlank { "Admin" }.take(60),
                    "actorRole" to if (actorRole == "owner") "owner" else "admin",
                    "action" to action.trim().ifBlank { "Action" }.take(80),
                    "category" to if (category in listOf("wallet", "order", "user", "admin", "board", "settings", "security")) category else "order",
                    "targetId" to targetId.trim().take(128),
                    "targetName" to targetName.trim().take(80),
                    "details" to details.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun adjustUserBalance(
        targetUid: String,
        deltaKs: Long,
        note: String,
        isOwner: Boolean = true
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val adminUid = requireUserId()
            val userRef = db.collection("users").document(targetUid)
            val adminRef = db.collection("admins").document(adminUid)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val adminSnap = if (!isOwner) tx.get(adminRef) else null
                val cur = snap.getLong("balanceKs") ?: 0L
                val next = (cur + deltaKs).coerceAtLeast(0L)
                val actualDelta = next - cur
                if (!isOwner && actualDelta != 0L && adminSnap != null) {
                    val curAdminFloat = adminSnap.getLong("walletBalanceKs") ?: 0L
                    val curTopupsGiven = adminSnap.getLong("totalTopupsGivenKs") ?: 0L
                    val curWithdrawalsTaken = adminSnap.getLong("totalWithdrawalsTakenKs") ?: 0L
                    if (actualDelta > 0L) {
                        if (curAdminFloat < actualDelta) {
                            throw IllegalStateException(
                                "Second Admin လက်ကျန်ငွေ ($curAdminFloat Ks) မလုံလောက်ပါ — Main Admin ထံ ငွေတောင်းခံပါ"
                            )
                        }
                        tx.update(
                            adminRef,
                            mapOf(
                                "walletBalanceKs" to (curAdminFloat - actualDelta).coerceAtLeast(0L),
                                "totalTopupsGivenKs" to (curTopupsGiven + actualDelta),
                                "totalWithdrawalsTakenKs" to curWithdrawalsTaken,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val absDeduct = kotlin.math.abs(actualDelta)
                        tx.update(
                            adminRef,
                            mapOf(
                                "walletBalanceKs" to (curAdminFloat + absDeduct).coerceAtMost(1_000_000_000L),
                                "totalTopupsGivenKs" to curTopupsGiven,
                                "totalWithdrawalsTakenKs" to (curWithdrawalsTaken + absDeduct),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUid,
                        "txType" to "admin_adjust",
                        "direction" to if (deltaKs >= 0) "credit" else "debit",
                        "amountKs" to kotlin.math.abs(deltaKs),
                        "title" to note.trim().ifBlank { "Admin ငွေစာရင်းပြင်ဆင်မှု" }.take(120),
                        "balanceAfterKs" to next,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferUserBalanceToAdminFloat(
        targetUid: String,
        amountKs: Long
    ): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank() && ID_REGEX.matches(targetUid)) { "Invalid target user ID" }
            require(amountKs > 0L) { "ပြောင်းရွှေ့မည့် ပမာဏ ထည့်သွင်းပါ" }
            val userRef = db.collection("users").document(targetUid)
            val adminRef = db.collection("admins").document(targetUid)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val adminSnap = tx.get(adminRef)
                if (!userSnap.exists()) throw IllegalStateException("Customer အကောင့် မတွေ့ပါ")
                if (!adminSnap.exists()) throw IllegalStateException("Second Admin အကောင့် မတွေ့ပါ")
                if (adminSnap.getString("role") == "owner") {
                    throw IllegalStateException("Owner Admin Float သို့ ပြောင်း၍မရပါ")
                }
                val curUserBal = userSnap.getLong("balanceKs") ?: 0L
                if (curUserBal < amountKs) {
                    throw IllegalStateException("Play Balance ($curUserBal Ks) မလုံလောက်ပါ")
                }
                val nextUserBal = (curUserBal - amountKs).coerceAtLeast(0L)
                val curFloat = adminSnap.getLong("walletBalanceKs") ?: 0L
                val curAllocated = adminSnap.getLong("totalAllocatedKs") ?: 0L
                val nextFloat = (curFloat + amountKs).coerceAtMost(1_000_000_000L)
                val nextAllocated = (curAllocated + amountKs).coerceAtMost(1_000_000_000L)
                tx.update(
                    userRef,
                    mapOf(
                        "balanceKs" to nextUserBal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    adminRef,
                    mapOf(
                        "walletBalanceKs" to nextFloat,
                        "totalAllocatedKs" to nextAllocated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUid,
                        "txType" to "admin_adjust",
                        "direction" to "debit",
                        "amountKs" to amountKs,
                        "title" to "Play Balance -> Second Admin Float ပြောင်းလဲမှု",
                        "balanceAfterKs" to nextUserBal,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun giftRewardPoints(
        targetUid: String,
        displayName: String,
        deltaPoints: Long,
        note: String
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank() && ID_REGEX.matches(targetUid)) { "Invalid target user ID" }
            require(deltaPoints != 0L) { "ပွိုင့်ပမာဏ ထည့်သွင်းပါ" }
            val userRef = db.collection("users").document(targetUid)
            val lbRef = db.collection("leaderboard").document(targetUid)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lbSnap = tx.get(lbRef)
                val curPts = snap.getLong("rewardPoints") ?: 0L
                val curBalance = snap.getLong("balanceKs") ?: 0L
                val curWon = snap.getLong("totalWonKs") ?: 0L
                if (deltaPoints < 0L && curPts <= 0L) {
                    throw IllegalStateException("Customer တွင် ပြန်နှုတ်စရာ ပွိုင့် 0 Pts သာ ရှိပါသည်")
                }
                val nextPts = (curPts + deltaPoints).coerceIn(0L, 100_000_000L)
                val actualDelta = nextPts - curPts
                tx.update(
                    userRef,
                    mapOf(
                        "rewardPoints" to nextPts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    tx.update(
                        lbRef,
                        mapOf(
                            "rewardPoints" to nextPts,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        lbRef,
                        mapOf(
                            "userId" to targetUid,
                            "displayName" to displayName.ifBlank { "Member" }.take(60),
                            "rewardPoints" to nextPts,
                            "totalWonKs" to curWon,
                            "visibility" to "public",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val sign = if (actualDelta >= 0) "+" else ""
                val defaultNote = if (actualDelta >= 0) "Admin လက်ဆောင်ပွိုင့်" else "Admin မှ ပွိုင့်ပြန်နှုတ်ခြင်း"
                val cleanNote = note.trim().ifBlank { defaultNote }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUid,
                        "txType" to "point_gift",
                        "direction" to if (actualDelta >= 0) "credit" else "debit",
                        "amountKs" to 0L,
                        "title" to "$cleanNote ($sign$actualDelta Pts)".take(120),
                        "balanceAfterKs" to curBalance,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWalletConfig(
        depositPercent: Double,
        depositMode: String,
        withdrawPercent: Double,
        withdrawMode: String
    ): Result<Unit> {
        val path = "app_settings/wallet_config"
        return try {
            val adminUid = requireUserId()
            require(depositMode in listOf("none", "bonus", "fee"))
            require(withdrawMode in listOf("none", "bonus", "fee"))
            db.collection("app_settings").document("wallet_config").set(
                mapOf(
                    "depositPercent" to depositPercent.coerceIn(0.0, 100.0),
                    "depositMode" to depositMode,
                    "withdrawPercent" to withdrawPercent.coerceIn(0.0, 100.0),
                    "withdrawMode" to withdrawMode,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBoardConfig(
        autoSyncDailyMatches: Boolean,
        autoSyncLiveResults: Boolean,
        lastSyncedDate: String,
        allowedLeagues: List<String> = emptyList(),
        autoSyncOneExpress: Boolean = false,
        autoSyncFiveFiveFive: Boolean = false,
        googleSheetCsvUrl: String = "",
        googleSheetEditUrl: String = "",
        googleSheetWebhookUrl: String = "",
        autoTwoWaySheetSync: Boolean = true,
        activeMatchDateFilter: String = "",
        activeMatchDates: List<String> = emptyList(),
        betCutoffMode: String = "auto",
        betCutoffMinutes: Int = 5,
        betOpenHoursBefore: Int = 0,
        autoHideUntilOddsEdited: Boolean = true,
        autoPublishOnOddsEdit: Boolean = false
    ): Result<Unit> {
        val path = "app_settings/board_config"
        return try {
            val adminUid = requireUserId()
            val cleanDates = activeMatchDates.map { it.trim() }
                .filter { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
                .distinct()
                .take(14)
            val safeCutoffMode = if (betCutoffMode == "manual") "manual" else "auto"
            val safeCutoffMins = betCutoffMinutes.coerceIn(0, 180)
            val safeOpenHours = betOpenHoursBefore.coerceIn(0, 168)
            db.collection("app_settings").document("board_config").set(
                mapOf(
                    "autoSyncDailyMatches" to autoSyncDailyMatches,
                    "autoSyncLiveResults" to autoSyncLiveResults,
                    "lastSyncedDate" to lastSyncedDate.take(20),
                    "allowedLeagues" to allowedLeagues.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(80),
                    "autoSyncOneExpress" to autoSyncOneExpress,
                    "autoSyncFiveFiveFive" to autoSyncFiveFiveFive,
                    "googleSheetCsvUrl" to googleSheetCsvUrl.trim().take(500),
                    "googleSheetEditUrl" to googleSheetEditUrl.trim().take(500),
                    "googleSheetWebhookUrl" to googleSheetWebhookUrl.trim().take(500),
                    "autoTwoWaySheetSync" to autoTwoWaySheetSync,
                    "activeMatchDateFilter" to activeMatchDateFilter.trim().take(20),
                    "activeMatchDates" to cleanDates,
                    "betCutoffMode" to safeCutoffMode,
                    "betCutoffMinutes" to safeCutoffMins,
                    "betOpenHoursBefore" to safeOpenHours,
                    "autoHideUntilOddsEdited" to autoHideUntilOddsEdited,
                    "autoPublishOnOddsEdit" to autoPublishOnOddsEdit,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBettingConfig(
        winCommissionPercent: Double,
        winCommissionBasis: String,
        autoSettleOrders: Boolean,
        autoAcceptOrders: Boolean = false,
        minParlayLegs: Int = 2,
        maxParlayLegs: Int = 15,
        minParlayStakeKs: Long = 500L,
        maxParlayStakeKs: Long = 5_000_000L,
        maxParlayPayoutKs: Long = 100_000_000L,
        parlayCommissionByLegs: Map<String, Double> = emptyMap(),
        cashOutEnabled: Boolean = true,
        cashOutMarginPct: Double = 10.0,
        parlayMultiplierByLegs: Map<String, Double> = emptyMap()
    ): Result<Unit> {
        val path = "app_settings/betting_config"
        return try {
            val adminUid = requireUserId()
            require(winCommissionBasis in listOf("payout", "profit"))
            val safeMinLegs = minParlayLegs.coerceIn(2, 15)
            val safeMaxLegs = maxParlayLegs.coerceIn(safeMinLegs, 20)
            val safeMinStake = minParlayStakeKs.coerceIn(100L, 1_000_000L)
            val safeMaxStake = maxParlayStakeKs.coerceIn(safeMinStake, 50_000_000L)
            val safeMaxPayout = maxParlayPayoutKs.coerceIn(1_000L, 1_000_000_000L)
            val cleanLegComm = parlayCommissionByLegs.entries
                .filter { it.key.trim().isNotBlank() }
                .take(20)
                .associate { (k, v) -> k.trim().take(8) to v.coerceIn(0.0, 50.0) }
            val cleanLegMult = parlayMultiplierByLegs.entries
                .filter { it.key.trim().isNotBlank() && it.value >= 1.0 }
                .take(20)
                .associate { (k, v) -> k.trim().take(8) to v.coerceIn(1.0, 10000.0) }
            db.collection("app_settings").document("betting_config").set(
                mapOf(
                    "winCommissionPercent" to winCommissionPercent.coerceIn(0.0, 50.0),
                    "winCommissionBasis" to winCommissionBasis,
                    "autoSettleOrders" to autoSettleOrders,
                    "autoAcceptOrders" to autoAcceptOrders,
                    "minParlayLegs" to safeMinLegs,
                    "maxParlayLegs" to safeMaxLegs,
                    "minParlayStakeKs" to safeMinStake,
                    "maxParlayStakeKs" to safeMaxStake,
                    "maxParlayPayoutKs" to safeMaxPayout,
                    "parlayCommissionByLegs" to cleanLegComm,
                    "parlayMultiplierByLegs" to cleanLegMult,
                    "cashOutEnabled" to cashOutEnabled,
                    "cashOutMarginPct" to cashOutMarginPct.coerceIn(0.0, 50.0),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBrandingConfig(config: BrandingConfig): Result<Unit> {
        val path = "app_settings/branding_config"
        return try {
            val adminUid = requireUserId()
            val safeName = config.appName.trim().ifBlank { "လိုတရ" }.take(40)
            val safeVariant = config.logoVariant.takeIf { it in listOf("crest", "gold_badge", "emerald_shield", "custom_url", "custom_upload") } ?: "crest"
            val safeTheme = config.themePreset.takeIf { it in listOf("emerald_gold", "royal_blue", "crimson_gold", "obsidian_amber") } ?: "emerald_gold"
            db.collection("app_settings").document("branding_config").set(
                mapOf(
                    "appName" to safeName,
                    "logoVariant" to safeVariant,
                    "customLogoUrl" to config.customLogoUrl.trim().take(300),
                    "customLogoBase64" to config.customLogoBase64.trim().take(240_000),
                    "themePreset" to safeTheme,
                    "showRulesOnStartup" to config.showRulesOnStartup,
                    "rulesText" to config.rulesText.trim().take(3000),
                    "maxContactMainAdminKs" to config.maxContactMainAdminKs.coerceIn(0L, 100_000_000L),
                    "mainAdminContactNote" to config.mainAdminContactNote.trim().take(300),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMiniGameControlConfig(config: MiniGameControlConfig): Result<Unit> {
        val path = "app_settings/mini_game_control"
        return try {
            val adminUid = requireUserId()
            val cleanAllowedTotals = config.diceAllowedTotals.filter { it in 3..18 }.distinct().take(20)
            val cleanTotalQuotas = config.diceTotalDailyQuotas.mapValues { (_, v) -> v.coerceIn(0L, 100_000L) }
            val cleanAnimalQuotas = config.animalDailyQuotas.mapValues { (_, v) -> v.coerceIn(0L, 100_000L) }
            val allowedDirectives = listOf("auto", "stealth_house", "force_win", "force_loss")
            val cleanGlobalDirective = config.globalDirective.takeIf { it in allowedDirectives } ?: "auto"
            val cleanStealthPct = config.stealthHouseWinPct.coerceIn(50, 95)
            val cleanUserDirectives = config.userDirectives.mapValues { (_, v) ->
                v.takeIf { it in allowedDirectives } ?: "auto"
            }.filterValues { it != "auto" }

            db.collection("app_settings").document("mini_game_control").set(
                mapOf(
                    "diceStandardMult" to config.diceStandardMult.coerceIn(1.0, 50.0),
                    "diceTripleMult" to config.diceTripleMult.coerceIn(1.0, 100.0),
                    "diceExactMult" to config.diceExactMult.coerceIn(1.0, 100.0),
                    "sixAnimalsMult" to config.sixAnimalsMult.coerceIn(1.0, 30.0),
                    "dragonTigerMult" to config.dragonTigerMult.coerceIn(1.0, 50.0),
                    "luckyWheelMult" to config.luckyWheelMult.coerceIn(1.0, 50.0),
                    "diceAllowedTotals" to cleanAllowedTotals,
                    "diceMaxBigPerDay" to config.diceMaxBigPerDay.coerceIn(0L, 100_000L),
                    "diceMaxSmallPerDay" to config.diceMaxSmallPerDay.coerceIn(0L, 100_000L),
                    "diceMaxOddPerDay" to config.diceMaxOddPerDay.coerceIn(0L, 100_000L),
                    "diceMaxEvenPerDay" to config.diceMaxEvenPerDay.coerceIn(0L, 100_000L),
                    "diceTotalDailyQuotas" to cleanTotalQuotas,
                    "animalDailyQuotas" to cleanAnimalQuotas,
                    "globalDirective" to cleanGlobalDirective,
                    "stealthHouseWinPct" to cleanStealthPct,
                    "userDirectives" to cleanUserDirectives,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSupportAgentProfile(profile: SupportAgentProfile): Result<Unit> {
        val targetUid = profile.adminUid.trim()
        val path = "support_agents/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank() && ID_REGEX.matches(targetUid)) { "Invalid admin UID" }
            val safeRole = if (profile.role == "owner") "owner" else "admin"
            val safePhone = profile.phone.trim().take(40)
            val safeMsg = profile.messagingHandle.trim().take(80)
            val safeNote = profile.note.trim().take(200)
            db.collection("support_agents").document(targetUid).set(
                mapOf(
                    "adminUid" to targetUid,
                    "displayName" to profile.displayName.trim().ifBlank { "Admin" }.take(60),
                    "role" to safeRole,
                    "phone" to safePhone,
                    "messagingHandle" to safeMsg,
                    "paymentSummary" to profile.paymentSummary.trim().take(160),
                    "note" to safeNote,
                    "active" to profile.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val adminDoc = db.collection("admins").document(targetUid).get().await()
                if (adminDoc.exists()) {
                    db.collection("admins").document(targetUid).update(
                        mapOf(
                            "contactPhone" to safePhone,
                            "contactMessaging" to safeMsg,
                            "contactNote" to safeNote.take(160),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminInviteEdit(
        oldCode: String,
        newCode: String,
        label: String,
        active: Boolean,
        assignedEmail: String,
        initialPinHash: String?,
        permissions: AdminPermissions
    ): Result<Unit> {
        val cleanOld = oldCode.trim().uppercase()
        val cleanNew = newCode.trim().uppercase()
        val path = "admin_invites/$cleanNew"
        return try {
            val adminUid = requireUserId()
            require(cleanOld.isNotBlank() && ID_REGEX.matches(cleanOld)) { "Invalid existing invite code" }
            require(cleanNew.length in 4..32 && ID_REGEX.matches(cleanNew)) { "Invite Code သည် အက္ခရာ/ဂဏန်း 4-32 လုံး ဖြစ်ရပါမည်" }
            val safeLabel = label.trim().ifBlank { "Second Admin" }.take(60)
            val safeEmail = assignedEmail.trim().take(120)

            val oldRef = db.collection("admin_invites").document(cleanOld)
            val oldSnap = oldRef.get().await()
            val preservedPinHash = initialPinHash?.take(128) ?: oldSnap.getString("initialPinHash").orEmpty()
            val preservedCreator = oldSnap.getString("createdBy").orEmpty().ifBlank { adminUid }

            if (cleanOld == cleanNew) {
                oldRef.update(
                    mapOf(
                        "label" to safeLabel,
                        "active" to active,
                        "assignedEmail" to safeEmail,
                        "initialPinHash" to preservedPinHash,
                        "defaultPermissions" to permissions.toMap(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val newRef = db.collection("admin_invites").document(cleanNew)
                val newSnap = newRef.get().await()
                require(!newSnap.exists()) { "Code '$cleanNew' ရှိနှင့်ပြီးသား ဖြစ်နေပါသည်" }
                val batch = db.batch()
                batch.set(
                    newRef,
                    mapOf(
                        "code" to cleanNew,
                        "label" to safeLabel,
                        "active" to active,
                        "assignedEmail" to safeEmail,
                        "initialPinHash" to preservedPinHash,
                        "defaultPermissions" to permissions.toMap(),
                        "createdBy" to preservedCreator,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(oldRef)
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminInvite(code: String): Result<Unit> {
        val clean = code.trim().uppercase()
        val path = "admin_invites/$clean"
        return try {
            requireUserId()
            require(clean.isNotBlank() && ID_REGEX.matches(clean))
            db.collection("admin_invites").document(clean).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserHidden(userUid: String, hidden: Boolean): Result<Unit> {
        val path = "users/$userUid"
        return try {
            requireUserId()
            require(userUid.isNotBlank() && ID_REGEX.matches(userUid))
            db.collection("users").document(userUid).update(
                mapOf(
                    "isHidden" to hidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setOrderHidden(orderId: String, hidden: Boolean): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank() && ID_REGEX.matches(orderId))
            db.collection("orders").document(orderId).update(
                mapOf(
                    "isHidden" to hidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editOrderDetails(
        orderId: String,
        selections: List<String>,
        drawRound: String,
        stakeKs: Long,
        multiplier: Double,
        actualPayoutKs: Long,
        status: String,
        adminNote: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val adminUid = requireUserId()
            require(orderId.isNotBlank() && ID_REGEX.matches(orderId))
            require(status in listOf("pending", "accepted", "won", "lost", "rejected"))
            val safeStake = stakeKs.coerceIn(100L, 10_000_000L)
            val safeMult = multiplier.coerceIn(1.0, 1000.0)
            val safePot = (safeStake * safeMult).roundToLong().coerceIn(safeStake, 1_000_000_000L)
            val safeActual = actualPayoutKs.coerceIn(0L, 1_000_000_000L)
            val safeSelections = selections.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(30)
            require(safeSelections.isNotEmpty()) { "ရွေးချယ်ချက် အနည်းဆုံး ၁ ခု ရှိရပါမည်" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "selections" to safeSelections,
                    "drawRound" to drawRound.trim().take(60),
                    "stakeKs" to safeStake,
                    "multiplier" to safeMult,
                    "potentialPayoutKs" to safePot,
                    "actualPayoutKs" to safeActual,
                    "status" to status,
                    "adminNote" to adminNote.trim().take(200),
                    "settledBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editWalletRequest(
        reqId: String,
        amountKs: Long,
        netAmountKs: Long,
        channel: String,
        referenceNote: String,
        status: String,
        adminNote: String,
        isHidden: Boolean,
        receiptImageBase64: String? = null,
        targetAdminId: String? = null,
        targetAdminName: String? = null
    ): Result<Unit> {
        val path = "wallet_requests/$reqId"
        return try {
            val adminUid = requireUserId()
            require(reqId.isNotBlank() && ID_REGEX.matches(reqId))
            require(status in listOf("pending", "awaiting_main_approval", "approved", "rejected"))
            val safeAmount = amountKs.coerceIn(500L, 10_000_000L)
            val safeNet = netAmountKs.coerceIn(0L, 100_000_000L)
            val safeChannel = channel.trim().ifBlank { "Wallet" }.take(40)
            val safeRef = referenceNote.trim().ifBlank { "-" }.take(120)
            val reqRef = db.collection("wallet_requests").document(reqId)
            val txRef = db.collection("transactions").document("tx_${UUID.randomUUID().toString().replace("-", "").take(16)}")

            // Pre-check referral eligibility if status changes to approved on a topup
            var preReferredByUid = ""
            var preReferrerCompletedCount = 0
            if (status == "approved") {
                val preReqSnap = runCatching { reqRef.get().await() }.getOrNull()
                val preReqUser = preReqSnap?.getString("userId").orEmpty()
                val preReqType = preReqSnap?.getString("requestType").orEmpty()
                if (preReqType == "topup" && preReqUser.isNotBlank()) {
                    val preUserSnap = runCatching { db.collection("users").document(preReqUser).get().await() }.getOrNull()
                    val refUid = preUserSnap?.getString("referredByUid").orEmpty().trim()
                    val granted = preUserSnap?.getBoolean("referralRewardGranted") ?: false
                    if (refUid.isNotBlank() && refUid != preReqUser && !granted) {
                        preReferredByUid = refUid
                        preReferrerCompletedCount = runCatching {
                            db.collection("referrals")
                                .whereEqualTo("referrerUid", refUid)
                                .whereEqualTo("status", "completed")
                                .get()
                                .await()
                                .size()
                        }.getOrDefault(0)
                    }
                }
            }

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val userId = reqSnap.getString("userId").orEmpty()
                val reqType = reqSnap.getString("requestType").orEmpty()
                val prevStatus = reqSnap.getString("status").orEmpty()
                val prevAmount = reqSnap.getLong("amountKs") ?: safeAmount
                val prevNet = reqSnap.getLong("netAmountKs") ?: prevAmount
                val existingTargetId = reqSnap.getString("targetAdminId").orEmpty().trim()
                val existingPayAccId = reqSnap.getString("paymentAccountId").orEmpty().trim()
                val existingProcessedBy = reqSnap.getString("processedBy").orEmpty().trim()

                val userRef = if (userId.isNotBlank()) db.collection("users").document(userId) else null
                val userSnap = userRef?.let { tx.get(it) }

                var resolvedTargetId = (targetAdminId?.trim() ?: existingTargetId).take(128)
                var resolvedTargetName = (targetAdminName?.trim() ?: reqSnap.getString("targetAdminName").orEmpty().trim()).take(60)
                if (resolvedTargetId.isBlank() && targetAdminId == null && existingPayAccId.isNotBlank()) {
                    val paySnap = tx.get(db.collection("payment_accounts").document(existingPayAccId))
                    val ownerId = paySnap.getString("ownerAdminId").orEmpty().trim()
                    if (ownerId.isNotBlank()) {
                        resolvedTargetId = ownerId
                        resolvedTargetName = paySnap.getString("ownerAdminName").orEmpty().trim()
                    }
                }
                if (resolvedTargetId.isBlank() && targetAdminId == null && existingProcessedBy.isNotBlank() && existingProcessedBy != adminUid) {
                    resolvedTargetId = existingProcessedBy
                }

                val secAdminRef = if (resolvedTargetId.isNotBlank()) db.collection("admins").document(resolvedTargetId) else null
                val secAdminSnap = secAdminRef?.let { tx.get(it) }
                val isSecondAdminTarget = secAdminSnap != null &&
                    secAdminSnap.exists() &&
                    secAdminSnap.getString("role") != "owner"

                val userReferredByUid = userSnap?.getString("referredByUid").orEmpty().trim()
                val userReferralRewardGranted = userSnap?.getBoolean("referralRewardGranted") ?: false
                val shouldCheckReferral = reqType == "topup" &&
                    status == "approved" &&
                    prevStatus != "approved" &&
                    userRef != null && userSnap != null &&
                    userReferredByUid.isNotBlank() &&
                    userReferredByUid == preReferredByUid &&
                    !userReferralRewardGranted
                val refCfgSnap = if (shouldCheckReferral) tx.get(db.collection("app_settings").document("referral_config")) else null
                val referrerRef = if (shouldCheckReferral) db.collection("users").document(userReferredByUid) else null
                val referrerSnap = referrerRef?.let { tx.get(it) }
                val referralRecRef = if (shouldCheckReferral) db.collection("referrals").document(userId) else null
                val referralRecSnap = referralRecRef?.let { tx.get(it) }
                val refereeLbRef = if (shouldCheckReferral) db.collection("leaderboard").document(userId) else null
                val refereeLbSnap = refereeLbRef?.let { tx.get(it) }
                val referrerLbRef = if (shouldCheckReferral) db.collection("leaderboard").document(userReferredByUid) else null
                val referrerLbSnap = referrerLbRef?.let { tx.get(it) }

                val statusChanged = prevStatus != status
                val newlyAssignedOnApproved = !statusChanged &&
                    status == "approved" &&
                    existingTargetId.isBlank() &&
                    resolvedTargetId.isNotBlank() &&
                    isSecondAdminTarget

                var userDelta = 0L
                var ledgerTxType = ""
                var ledgerDirection = ""
                var ledgerAmount = 0L
                var ledgerTitle = ""

                var adminFloatDelta = 0L
                var adminTopupDelta = 0L
                var adminWithdrawDelta = 0L

                if (statusChanged) {
                    if (reqType == "topup") {
                        if (prevStatus != "approved" && status == "approved") {
                            userDelta = safeNet
                            ledgerTxType = "topup"
                            ledgerDirection = "credit"
                            ledgerAmount = safeNet
                            ledgerTitle = "ငွေသွင်းအတည်ပြုပြီး ($safeChannel)"
                            if (isSecondAdminTarget) {
                                adminFloatDelta = -safeNet
                                adminTopupDelta = safeNet
                            }
                        } else if (prevStatus == "approved" && status != "approved") {
                            userDelta = -prevNet
                            ledgerTxType = "order_refund"
                            ledgerDirection = "debit"
                            ledgerAmount = prevNet
                            ledgerTitle = "ငွေသွင်းပြန်လည်ပြင်ဆင် ($safeChannel)"
                            if (isSecondAdminTarget) {
                                adminFloatDelta = prevNet
                                adminTopupDelta = -prevNet
                            }
                        }
                    } else if (reqType == "withdraw") {
                        val wasUserDeducted = prevStatus in listOf("pending", "awaiting_main_approval", "approved")
                        val willBeUserDeducted = status in listOf("pending", "awaiting_main_approval", "approved")
                        if (wasUserDeducted && !willBeUserDeducted) {
                            userDelta = prevAmount
                            ledgerTxType = "order_refund"
                            ledgerDirection = "credit"
                            ledgerAmount = prevAmount
                            ledgerTitle = "ငွေထုတ်ပယ်ဖျက် - လက်ကျန်ငွေပြန်အမ်းပြီး"
                        } else if (!wasUserDeducted && willBeUserDeducted) {
                            userDelta = -safeAmount
                            ledgerTxType = "withdraw"
                            ledgerDirection = "debit"
                            ledgerAmount = safeAmount
                            ledgerTitle = "ငွေထုတ်ပြန်လည်အတည်ပြု ($safeChannel)"
                        }
                        val wasApproved = prevStatus == "approved"
                        val willBeApproved = status == "approved"
                        if (!wasApproved && willBeApproved && isSecondAdminTarget) {
                            adminFloatDelta = safeAmount
                            adminWithdrawDelta = safeAmount
                        } else if (wasApproved && !willBeApproved && isSecondAdminTarget) {
                            adminFloatDelta = -prevAmount
                            adminWithdrawDelta = -prevAmount
                        }
                    }
                } else if (newlyAssignedOnApproved) {
                    if (reqType == "topup") {
                        adminFloatDelta = -safeNet
                        adminTopupDelta = safeNet
                    } else if (reqType == "withdraw") {
                        adminFloatDelta = safeAmount
                        adminWithdrawDelta = safeAmount
                    }
                }

                if (secAdminRef != null && isSecondAdminTarget &&
                    (adminFloatDelta != 0L || adminTopupDelta != 0L || adminWithdrawDelta != 0L)
                ) {
                    val curFloat = secAdminSnap.getLong("walletBalanceKs") ?: 0L
                    val curTopups = secAdminSnap.getLong("totalTopupsGivenKs") ?: 0L
                    val curWithdraws = secAdminSnap.getLong("totalWithdrawalsTakenKs") ?: 0L
                    val nextFloat = curFloat + adminFloatDelta
                    if (nextFloat < 0L) {
                        throw IllegalStateException("Second Admin လက်ကျန်ငွေ ($curFloat Ks) မလုံလောက်ပါ")
                    }
                    require(nextFloat <= 1_000_000_000L) { "Second Admin Float ပမာဏ ကျော်လွန်နေပါသည်" }
                    tx.update(
                        secAdminRef,
                        mapOf(
                            "walletBalanceKs" to nextFloat,
                            "totalTopupsGivenKs" to (curTopups + adminTopupDelta).coerceAtLeast(0L),
                            "totalWithdrawalsTakenKs" to (curWithdraws + adminWithdrawDelta).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (resolvedTargetName.isBlank()) {
                        resolvedTargetName = secAdminSnap.getString("displayName").orEmpty().take(60)
                    }
                }

                if (userRef != null && userSnap != null && userDelta != 0L) {
                    val curBal = userSnap.getLong("balanceKs") ?: 0L
                    val nextBal = (curBal + userDelta).coerceAtLeast(0L)
                    val refCfg = refCfgSnap?.takeIf { it.exists() }?.toObject(ReferralConfig::class.java) ?: ReferralConfig()
                    val grantReferralNow = shouldCheckReferral &&
                        safeAmount >= refCfg.minDepositKs &&
                        referrerSnap != null && referrerSnap.exists() &&
                        referralRecSnap != null && referralRecSnap.exists() &&
                        referralRecSnap.getString("status") == "pending"

                    if (grantReferralNow) {
                        val curRefereePts = userSnap.getLong("rewardPoints") ?: 0L
                        val refereeBonusPts = refCfg.welcomeBonusPoints.coerceIn(0L, 10_000L)
                        val referrerBonusPts = refCfg.pointsForCompletedCount(preReferrerCompletedCount + 1).coerceIn(0L, 10_000L)
                        val nextRefereePts = (curRefereePts + refereeBonusPts).coerceIn(0L, 100_000_000L)
                        val curReferrerPts = referrerSnap!!.getLong("rewardPoints") ?: 0L
                        val nextReferrerPts = (curReferrerPts + referrerBonusPts).coerceIn(0L, 100_000_000L)
                        tx.update(
                            userRef,
                            mapOf(
                                "balanceKs" to nextBal,
                                "rewardPoints" to nextRefereePts,
                                "referralRewardGranted" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(referrerRef!!, mapOf("rewardPoints" to nextReferrerPts, "updatedAt" to FieldValue.serverTimestamp()))
                        tx.update(
                            referralRecRef!!,
                            mapOf(
                                "status" to "completed",
                                "rewardPointsReferrer" to referrerBonusPts,
                                "rewardPointsReferee" to refereeBonusPts,
                                "completedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (refereeLbSnap != null && refereeLbSnap.exists()) {
                            tx.update(refereeLbRef!!, mapOf("rewardPoints" to nextRefereePts, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                        if (referrerLbSnap != null && referrerLbSnap.exists()) {
                            tx.update(referrerLbRef!!, mapOf("rewardPoints" to nextReferrerPts, "updatedAt" to FieldValue.serverTimestamp()))
                        }
                    } else {
                        tx.update(
                            userRef,
                            mapOf(
                                "balanceKs" to nextBal,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (ledgerAmount > 0L && ledgerTxType.isNotBlank()) {
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to userId,
                                "txType" to ledgerTxType,
                                "direction" to ledgerDirection,
                                "amountKs" to ledgerAmount,
                                "title" to ledgerTitle,
                                "balanceAfterKs" to nextBal,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val fields = mutableMapOf<String, Any>(
                    "amountKs" to safeAmount,
                    "netAmountKs" to safeNet,
                    "channel" to safeChannel,
                    "referenceNote" to safeRef,
                    "status" to status,
                    "adminNote" to adminNote.trim().take(200),
                    "processedBy" to adminUid,
                    "isHidden" to isHidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (receiptImageBase64 != null) {
                    fields["receiptImageBase64"] = receiptImageBase64.trim().take(180_000)
                }
                if (targetAdminId != null || resolvedTargetId.isNotBlank()) {
                    fields["targetAdminId"] = resolvedTargetId
                    fields["targetAdminName"] = resolvedTargetName
                }
                tx.update(reqRef, fields)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editTransaction(
        txId: String,
        title: String,
        amountKs: Long,
        direction: String,
        isHidden: Boolean
    ): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            require(txId.isNotBlank() && ID_REGEX.matches(txId))
            require(direction in listOf("credit", "debit"))
            val safeTitle = title.trim().ifBlank { "Transaction" }.take(120)
            val safeAmount = amountKs.coerceIn(0L, 100_000_000L)
            db.collection("transactions").document(txId).update(
                mapOf(
                    "title" to safeTitle,
                    "amountKs" to safeAmount,
                    "direction" to direction,
                    "isHidden" to isHidden,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> {
        val path = "transactions/$txId"
        return try {
            requireUserId()
            require(txId.isNotBlank() && ID_REGEX.matches(txId))
            db.collection("transactions").document(txId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllTransactions(txIds: List<String>): Result<Int> {
        val path = "transactions"
        return try {
            requireUserId()
            val validIds = txIds.filter { it.isNotBlank() && ID_REGEX.matches(it) }
            if (validIds.isEmpty()) return Result.success(0)
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(db.collection("transactions").document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAuditLog(logId: String): Result<Unit> {
        val path = "audit_logs/$logId"
        return try {
            requireUserId()
            require(logId.isNotBlank() && ID_REGEX.matches(logId))
            db.collection("audit_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllAuditLogs(logIds: List<String>): Result<Int> {
        val path = "audit_logs"
        return try {
            requireUserId()
            val validIds = logIds.filter { it.isNotBlank() && ID_REGEX.matches(it) }
            if (validIds.isEmpty()) return Result.success(0)
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(db.collection("audit_logs").document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun isMatchOverdueForFinish(m: SportMatch, nowMs: Long): Boolean {
        if (m.status == "finished") return false
        val kickoffMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
        if (kickoffMs > 0L && kickoffMs <= nowMs - 105L * 60_000L) return true
        val todayIso = MyanmarTimeUtil.todayIsoDate(nowMs)
        return m.matchDate.isNotBlank() && m.matchDate < todayIso
    }

    suspend fun autoSettleFinishedOrders(
        bettingConfig: BettingConfig,
        targetUserId: String? = null,
        feedService: FootballFeedService? = null,
        live2DStatus: Live2DStatus? = null
    ): Result<AutoSettleSummary> {
        val path = if (targetUserId != null) "orders/auto_settle_$targetUserId" else "orders/auto_settle"
        return try {
            requireUserId()
            val pendingOrders = if (targetUserId != null) {
                db.collection("orders")
                    .whereEqualTo("userId", targetUserId)
                    .get()
                    .await()
                    .toObjects(BetOrder::class.java)
                    .filter { it.status in listOf("pending", "accepted") }
            } else {
                db.collection("orders")
                    .whereIn("status", listOf("pending", "accepted"))
                    .get()
                    .await()
                    .toObjects(BetOrder::class.java)
            }
            if (pendingOrders.isEmpty()) {
                return Result.success(AutoSettleSummary())
            }

            var matches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
            var matchesById = matches.associateBy { it.id }
            if (feedService != null) {
                val nowMs = MyanmarTimeUtil.nowMs()
                val needsSync = pendingOrders.any { ord ->
                    ord.matchIds.any { mid ->
                        val m = matchesById[mid]
                        m != null && isMatchOverdueForFinish(m, nowMs)
                    }
                }
                if (needsSync) {
                    runCatching { syncLiveMatchResults(feedService) }
                    matches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
                    matchesById = matches.associateBy { it.id }
                }
            }
            val draws = db.collection("lottery_draws").get().await().toObjects(LotteryDraw::class.java)
            val has2DOrders = pendingOrders.any { it.orderType == "two_d" }
            val live2DConfig = if (has2DOrders) {
                runCatching {
                    db.collection("app_settings").document("lottery_2d3d_config").get().await()
                        .toObject(Lottery2D3DControlConfig::class.java)
                }.getOrNull()
            } else null
            val resolvedLive2D = if (has2DOrders && live2DStatus == null && feedService != null) {
                runCatching { feedService.fetchLive2DResult() }.getOrNull()
            } else live2DStatus

            var wonCount = 0
            var lostCount = 0
            var pushCount = 0

            for (order in pendingOrders) {
                when (
                    val decision = AutoSettleEngine.evaluate(
                        order = order,
                        matchesById = matchesById,
                        draws = draws,
                        bettingConfig = bettingConfig,
                        live2DConfig = live2DConfig,
                        live2DStatus = resolvedLive2D
                    )
                ) {
                    is AutoSettleDecision.Win -> {
                        val res = settleOrderWon(
                            order = order,
                            adminNote = decision.note,
                            bettingConfig = bettingConfig,
                            customGrossPayoutKs = decision.grossPayoutKs,
                            isNetPayoutOverride = decision.isNetPayout
                        )
                        if (res.isSuccess) wonCount++
                    }
                    is AutoSettleDecision.Loss -> {
                        val res = settleOrderLost(order, decision.note)
                        if (res.isSuccess) lostCount++
                    }
                    is AutoSettleDecision.PushRefund -> {
                        val res = rejectOrder(order, decision.note)
                        if (res.isSuccess) pushCount++
                    }
                    is AutoSettleDecision.PartialReturn -> {
                        val res = settleOrderPartialReturn(order, decision.returnKs, decision.note)
                        if (res.isSuccess) lostCount++
                    }
                    AutoSettleDecision.NotReady -> Unit
                }
            }

            Result.success(
                AutoSettleSummary(
                    settledCount = wonCount + lostCount + pushCount,
                    wonCount = wonCount,
                    lostCount = lostCount,
                    pushCount = pushCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun autoSettleSingleOrder(
        order: BetOrder,
        bettingConfig: BettingConfig,
        feedService: FootballFeedService? = null,
        live2DStatus: Live2DStatus? = null
    ): Result<String> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            if (order.status !in listOf("pending", "accepted")) {
                return Result.success("ဤအော်ဒါသည် စာရင်းရှင်းလင်းပြီးသား ဖြစ်ပါသည်")
            }
            var matches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
            var matchesById = matches.associateBy { it.id }
            if (feedService != null && order.matchIds.isNotEmpty()) {
                val nowMs = MyanmarTimeUtil.nowMs()
                val hasUnfinished = order.matchIds.any { id ->
                    val m = matchesById[id]
                    m != null && m.status != "finished"
                }
                val hasOverdue = order.matchIds.any { id ->
                    val m = matchesById[id]
                    m != null && isMatchOverdueForFinish(m, nowMs)
                }
                if (hasUnfinished && (hasOverdue || order.matchKickoffMs in 1L..nowMs)) {
                    runCatching { syncLiveMatchResults(feedService) }
                    matches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
                    matchesById = matches.associateBy { it.id }
                }
            }
            val draws = db.collection("lottery_draws").get().await().toObjects(LotteryDraw::class.java)
            val live2DConfig = if (order.orderType == "two_d") {
                runCatching {
                    db.collection("app_settings").document("lottery_2d3d_config").get().await()
                        .toObject(Lottery2D3DControlConfig::class.java)
                }.getOrNull()
            } else null
            val resolvedLive2D = if (order.orderType == "two_d" && live2DStatus == null && feedService != null) {
                runCatching { feedService.fetchLive2DResult() }.getOrNull()
            } else live2DStatus

            when (
                val decision = AutoSettleEngine.evaluate(
                    order = order,
                    matchesById = matchesById,
                    draws = draws,
                    bettingConfig = bettingConfig,
                    live2DConfig = live2DConfig,
                    live2DStatus = resolvedLive2D
                )
            ) {
                is AutoSettleDecision.Win -> {
                    val res = settleOrderWon(
                        order = order,
                        adminNote = decision.note,
                        bettingConfig = bettingConfig,
                        customGrossPayoutKs = decision.grossPayoutKs,
                        isNetPayoutOverride = decision.isNetPayout
                    )
                    res.getOrElse { throw it }
                    Result.success("${order.customerName} (${orderTypeLabel(order.orderType)}) အလိုအလျောက် အနိုင်ရှင်းပြီးပါပြီ")
                }
                is AutoSettleDecision.Loss -> {
                    val res = settleOrderLost(order, decision.note)
                    res.getOrElse { throw it }
                    Result.success("${order.customerName} (${orderTypeLabel(order.orderType)}) အလိုအလျောက် အရှုံးစာရင်းပိတ်ပြီးပါပြီ")
                }
                is AutoSettleDecision.PushRefund -> {
                    val res = rejectOrder(order, decision.note)
                    res.getOrElse { throw it }
                    Result.success("${order.customerName} (${orderTypeLabel(order.orderType)}) သရေ (Push) ငွေပြန်အမ်းပြီးပါပြီ")
                }
                is AutoSettleDecision.PartialReturn -> {
                    val res = settleOrderPartialReturn(order, decision.returnKs, decision.note)
                    res.getOrElse { throw it }
                    Result.success("${order.customerName} (${orderTypeLabel(order.orderType)}) တစ်ဝက်ရှုံး ${decision.returnKs} Ks ပြန်အမ်းပြီးပါပြီ")
                }
                AutoSettleDecision.NotReady -> {
                    val reason = if (order.orderType == "three_d" || order.orderType == "two_d") {
                        "ထွက်ဂဏန်း (${order.drawRound.ifBlank { "လက်ရှိအကြိမ်" }}) ရလဒ် 'ပြီးဆုံး' မဖြစ်သေးပါ"
                    } else {
                        val pendingMatchNames = order.matchIds.mapNotNull { id ->
                            val m = matchesById[id]
                            when {
                                m == null -> null
                                m.status != "finished" -> "${m.homeTeam} vs ${m.awayTeam}"
                                else -> null
                            }
                        }.distinct()
                        if (pendingMatchNames.isNotEmpty()) {
                            "${pendingMatchNames.joinToString(", ")} ပွဲစဉ် ရလဒ် 'ပြီးဆုံး' မဖြစ်သေးပါ (ရှင်းလင်းရေးခန်း / ပွဲစဉ် Tab မှ ရလဒ်ထည့်ပါ)"
                        } else {
                            "ပွဲစဉ်ရလဒ် အချက်အလက် မပြည့်စုံသေးပါ — Live ရလဒ်ဆွဲယူပါ သို့မဟုတ် ကိုယ်တိုင် နိုင်/ရှုံး ရှင်းပေးပါ"
                        }
                    }
                    Result.success(reason)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncDailyMatchesFromFeed(
        feedService: FootballFeedService,
        dayOffsets: List<Int> = listOf(0, 1),
        currentConfig: BoardConfig? = null,
        targetDateIso: String? = null
    ): Result<Int> {
        val path = "matches/daily_sync"
        return try {
            val adminUid = requireUserId()
            val allowedLeagues = currentConfig?.allowedLeagues.orEmpty()
            if (FootballFeedService.hasNoLeaguesSentinel(allowedLeagues)) {
                return Result.success(0)
            }
            val cleanTargetDate = targetDateIso?.trim()?.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
            val feedResult = feedService.fetchOneXBetFixtures(
                allowedLeagues = allowedLeagues,
                dayOffsets = dayOffsets,
                targetDateIso = cleanTargetDate,
                preferBaseFixtures = true
            )
            val fixtures = feedResult.getOrElse { throw it }.fixtures
            if (fixtures.isEmpty()) {
                if (currentConfig != null && cleanTargetDate != null) {
                    persistBoardSyncActiveDate(adminUid, currentConfig, feedService.todayDateIso(), cleanTargetDate)
                }
                return Result.success(0)
            }
            val existingSnap = db.collection("matches").get().await()
            val existingById = existingSnap.documents.associateBy { it.id }

            val nowMs = System.currentTimeMillis()
            val shouldAutoHide = currentConfig?.autoHideUntilOddsEdited ?: true
            val initialVisibility = if (shouldAutoHide) "hidden" else "public"
            var syncedCount = 0
            fixtures.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { fix ->
                    val docId = "ext_${fix.externalId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
                    val docRef = db.collection("matches").document(docId)
                    val prev = existingById[docId]
                    val initialStatus = if (shouldAutoHide && fix.status == "open") "closed" else fix.status
                    if (prev == null || !prev.exists()) {
                        batch.set(
                            docRef,
                            mapOf(
                                "league" to fix.league,
                                "homeTeam" to fix.homeTeam,
                                "awayTeam" to fix.awayTeam,
                                "homeLogoUrl" to fix.homeLogoUrl,
                                "awayLogoUrl" to fix.awayLogoUrl,
                                "kickoffLabel" to fix.kickoffLabel,
                                "handicapLine" to fix.handicapLine,
                                "goalLine" to fix.goalLine,
                                "bodyOdds" to fix.bodyOdds,
                                "goalOdds" to fix.goalOdds,
                                "status" to initialStatus,
                                "homeScore" to fix.homeScore,
                                "awayScore" to fix.awayScore,
                                "visibility" to initialVisibility,
                                "externalId" to fix.externalId,
                                "matchDate" to fix.matchDate,
                                "kickoffEpochMs" to fix.kickoffEpochMs.coerceAtLeast(0L),
                                "liveClock" to fix.liveClock,
                                "boardSource" to "standard",
                                "oneExpressKyay" to "",
                                "fiveFiveFiveKyay" to "",
                                "autoUpdatedAtMs" to nowMs,
                                "createdBy" to adminUid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        syncedCount++
                    } else {
                        val prevStatus = prev.getString("status").orEmpty()
                        val prevRank = when (prevStatus) { "finished" -> 3; "closed" -> 2; else -> 1 }
                        val fixRank = when (fix.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                        val updateFields = mutableMapOf<String, Any>(
                            "homeLogoUrl" to fix.homeLogoUrl,
                            "awayLogoUrl" to fix.awayLogoUrl,
                            "kickoffLabel" to fix.kickoffLabel,
                            "homeScore" to fix.homeScore,
                            "awayScore" to fix.awayScore,
                            "liveClock" to fix.liveClock,
                            "matchDate" to fix.matchDate,
                            "kickoffEpochMs" to fix.kickoffEpochMs.coerceAtLeast(0L),
                            "autoUpdatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (prev.getString("visibility").isNullOrBlank()) {
                            updateFields["visibility"] = initialVisibility
                        }
                        if (fixRank >= prevRank) {
                            updateFields["status"] = fix.status
                        }
                        batch.update(docRef, updateFields)
                        syncedCount++
                    }
                }
                batch.commit().await()
            }

            if (currentConfig != null) {
                persistBoardSyncActiveDate(adminUid, currentConfig, feedService.todayDateIso(), cleanTargetDate)
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun persistBoardSyncActiveDate(
        adminUid: String,
        currentConfig: BoardConfig,
        todayIso: String,
        cleanTargetDate: String?
    ) {
        val nextActiveFilter = when {
            cleanTargetDate != null -> cleanTargetDate
            currentConfig.activeMatchDateFilter.isNotBlank() && currentConfig.activeMatchDateFilter < todayIso -> ""
            else -> currentConfig.activeMatchDateFilter.trim().take(20)
        }
        val cleanedExistingDates = currentConfig.activeMatchDates
            .map { it.trim() }
            .filter { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) && it >= todayIso }
        val nextActiveDates = when {
            cleanTargetDate != null -> (cleanedExistingDates + cleanTargetDate).distinct().sorted().take(14)
            cleanedExistingDates.isNotEmpty() -> cleanedExistingDates.distinct().sorted().take(14)
            nextActiveFilter.isNotBlank() -> listOf(nextActiveFilter)
            else -> emptyList()
        }
        db.collection("app_settings").document("board_config").set(
            mapOf(
                "autoSyncDailyMatches" to currentConfig.autoSyncDailyMatches,
                "autoSyncLiveResults" to currentConfig.autoSyncLiveResults,
                "lastSyncedDate" to todayIso,
                "allowedLeagues" to currentConfig.allowedLeagues.take(80),
                "autoSyncOneExpress" to currentConfig.autoSyncOneExpress,
                "autoSyncFiveFiveFive" to currentConfig.autoSyncFiveFiveFive,
                "googleSheetCsvUrl" to currentConfig.googleSheetCsvUrl.trim().take(500),
                "googleSheetEditUrl" to currentConfig.googleSheetEditUrl.trim().take(500),
                "googleSheetWebhookUrl" to currentConfig.googleSheetWebhookUrl.trim().take(500),
                "autoTwoWaySheetSync" to currentConfig.autoTwoWaySheetSync,
                "activeMatchDateFilter" to nextActiveFilter,
                "activeMatchDates" to nextActiveDates,
                "betCutoffMode" to (if (currentConfig.betCutoffMode == "manual") "manual" else "auto"),
                "betCutoffMinutes" to currentConfig.betCutoffMinutes.coerceIn(0, 180),
                "betOpenHoursBefore" to currentConfig.betOpenHoursBefore.coerceIn(0, 168),
                "autoHideUntilOddsEdited" to currentConfig.autoHideUntilOddsEdited,
                "autoPublishOnOddsEdit" to currentConfig.autoPublishOnOddsEdit,
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    data class BoardSyncOutcome(
        val syncedCount: Int = 0
    )

    suspend fun syncBoardMatchesFromFeed(
        boardSource: String,
        feedService: FootballFeedService,
        dayOffsets: List<Int> = listOf(0, 1),
        currentConfig: BoardConfig? = null,
        targetDateIso: String? = null
    ): Result<BoardSyncOutcome> {
        val path = "matches/sync_$boardSource"
        return try {
            val adminUid = requireUserId()
            require(boardSource in listOf("one_express", "five_five_five")) { "Unsupported board source" }
            val allowedLeagues = currentConfig?.allowedLeagues.orEmpty()
            if (FootballFeedService.hasNoLeaguesSentinel(allowedLeagues)) {
                return Result.success(BoardSyncOutcome(0))
            }
            val cleanTargetDate = targetDateIso?.trim()?.takeIf { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
            val fixtures = if (boardSource == "one_express") {
                feedService.fetchOneXBetFixtures(
                    allowedLeagues = allowedLeagues,
                    dayOffsets = dayOffsets,
                    targetDateIso = cleanTargetDate,
                    preferBaseFixtures = false
                ).getOrElse { throw it }.fixtures
            } else {
                feedService.fetchOneXBetFixtures(
                    allowedLeagues = allowedLeagues,
                    dayOffsets = dayOffsets,
                    targetDateIso = cleanTargetDate,
                    preferBaseFixtures = true
                ).getOrElse { throw it }.fixtures
            }
            if (fixtures.isEmpty()) {
                if (currentConfig != null && cleanTargetDate != null) {
                    persistBoardSyncActiveDate(adminUid, currentConfig, feedService.todayDateIso(), cleanTargetDate)
                }
                return Result.success(BoardSyncOutcome(0))
            }
            val existingSnap = db.collection("matches").get().await()
            val existingById = existingSnap.documents.associateBy { it.id }

            val docPrefix = if (boardSource == "one_express") "ext_oneexp_" else "ext_555_"
            val nowMs = System.currentTimeMillis()
            val shouldAutoHide = currentConfig?.autoHideUntilOddsEdited ?: true
            val initialVisibility = if (shouldAutoHide) "hidden" else "public"
            var syncedCount = 0
            fixtures.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { fix ->
                    val docId = "${docPrefix}${fix.externalId}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
                    val docRef = db.collection("matches").document(docId)
                    val prev = existingById[docId]
                    val initialStatus = if (shouldAutoHide && fix.status == "open") "closed" else fix.status
                    // Always enforce LoTaYa APK standard 1.90 payout odds on synced 1xBET lines
                    val appliedBodyOdds = if (boardSource == "one_express") {
                        com.example.data.betting.KyayFormatter.LOTAYA_STANDARD_BODY_ODDS
                    } else {
                        fix.bodyOdds
                    }
                    val appliedGoalOdds = if (boardSource == "one_express") {
                        com.example.data.betting.KyayFormatter.LOTAYA_STANDARD_GOAL_ODDS
                    } else {
                        fix.goalOdds
                    }
                    val oneExpKyay = if (boardSource == "one_express") {
                        com.example.data.betting.KyayFormatter.formatOneExpressKyay(
                            handicapLine = fix.handicapLine,
                            goalLine = fix.goalLine,
                            bodyOdds = appliedBodyOdds,
                            goalOdds = appliedGoalOdds
                        )
                    } else ""
                    val fffKyay = if (boardSource == "five_five_five") {
                        com.example.data.betting.KyayFormatter.formatFiveFiveFiveKyay(
                            handicapLine = fix.handicapLine,
                            goalLine = fix.goalLine,
                            bodyOdds = appliedBodyOdds,
                            goalOdds = appliedGoalOdds
                        )
                    } else ""
                    if (prev == null || !prev.exists()) {
                        batch.set(
                            docRef,
                            mapOf(
                                "league" to fix.league,
                                "homeTeam" to fix.homeTeam,
                                "awayTeam" to fix.awayTeam,
                                "homeLogoUrl" to fix.homeLogoUrl,
                                "awayLogoUrl" to fix.awayLogoUrl,
                                "kickoffLabel" to fix.kickoffLabel,
                                "handicapLine" to fix.handicapLine,
                                "goalLine" to fix.goalLine,
                                "bodyOdds" to appliedBodyOdds,
                                "goalOdds" to appliedGoalOdds,
                                "win1Odds" to fix.win1Odds.coerceIn(1.01, 99.0),
                                "drawOdds" to fix.drawOdds.coerceIn(1.01, 99.0),
                                "win2Odds" to fix.win2Odds.coerceIn(1.01, 99.0),
                                "overOdds" to fix.overOdds.coerceIn(1.01, 99.0),
                                "underOdds" to fix.underOdds.coerceIn(1.01, 99.0),
                                "status" to initialStatus,
                                "homeScore" to fix.homeScore,
                                "awayScore" to fix.awayScore,
                                "visibility" to initialVisibility,
                                "externalId" to fix.externalId,
                                "matchDate" to fix.matchDate,
                                "kickoffEpochMs" to fix.kickoffEpochMs.coerceAtLeast(0L),
                                "liveClock" to fix.liveClock,
                                "boardSource" to boardSource,
                                "oneExpressKyay" to oneExpKyay,
                                "fiveFiveFiveKyay" to fffKyay,
                                "autoUpdatedAtMs" to nowMs,
                                "createdBy" to adminUid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        syncedCount++
                    } else {
                        // Preserve Admin's custom odds/handicap/goal lines; never re-open closed or finished matches
                        val prevStatus = prev.getString("status").orEmpty()
                        val prevRank = when (prevStatus) { "finished" -> 3; "closed" -> 2; else -> 1 }
                        val fixRank = when (fix.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                        val updateFields = mutableMapOf<String, Any>(
                            "homeLogoUrl" to fix.homeLogoUrl,
                            "awayLogoUrl" to fix.awayLogoUrl,
                            "kickoffLabel" to fix.kickoffLabel,
                            "homeScore" to fix.homeScore,
                            "awayScore" to fix.awayScore,
                            "liveClock" to fix.liveClock,
                            "matchDate" to fix.matchDate,
                            "kickoffEpochMs" to fix.kickoffEpochMs.coerceAtLeast(0L),
                            "autoUpdatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (prev.getString("visibility").isNullOrBlank()) {
                            updateFields["visibility"] = initialVisibility
                        }
                        if (fixRank >= prevRank) {
                            updateFields["status"] = fix.status
                        }
                        if (prev.getString("handicapLine").isNullOrBlank()) {
                            updateFields["handicapLine"] = fix.handicapLine
                        }
                        if (prev.getString("goalLine").isNullOrBlank()) {
                            updateFields["goalLine"] = fix.goalLine
                        }
                        if ((prev.getDouble("bodyOdds") ?: 0.0) <= 1.0) {
                            updateFields["bodyOdds"] = appliedBodyOdds
                        }
                        if ((prev.getDouble("goalOdds") ?: 0.0) <= 1.0) {
                            updateFields["goalOdds"] = appliedGoalOdds
                        }
                        if ((prev.getDouble("win1Odds") ?: 0.0) <= 1.0) {
                            updateFields["win1Odds"] = fix.win1Odds.coerceIn(1.01, 99.0)
                        }
                        if ((prev.getDouble("drawOdds") ?: 0.0) <= 1.0) {
                            updateFields["drawOdds"] = fix.drawOdds.coerceIn(1.01, 99.0)
                        }
                        if ((prev.getDouble("win2Odds") ?: 0.0) <= 1.0) {
                            updateFields["win2Odds"] = fix.win2Odds.coerceIn(1.01, 99.0)
                        }
                        if ((prev.getDouble("overOdds") ?: 0.0) <= 1.0) {
                            updateFields["overOdds"] = fix.overOdds.coerceIn(1.01, 99.0)
                        }
                        if ((prev.getDouble("underOdds") ?: 0.0) <= 1.0) {
                            updateFields["underOdds"] = fix.underOdds.coerceIn(1.01, 99.0)
                        }
                        if (boardSource == "one_express" && prev.getString("oneExpressKyay").isNullOrBlank()) {
                            updateFields["oneExpressKyay"] = oneExpKyay
                        }
                        if (boardSource == "five_five_five" && prev.getString("fiveFiveFiveKyay").isNullOrBlank()) {
                            updateFields["fiveFiveFiveKyay"] = fffKyay
                        }
                        batch.update(docRef, updateFields)
                        syncedCount++
                    }
                }
                batch.commit().await()
            }

            if (currentConfig != null) {
                persistBoardSyncActiveDate(adminUid, currentConfig, feedService.todayDateIso(), cleanTargetDate)
            }
            Result.success(BoardSyncOutcome(syncedCount))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun extractTeamCategoryTag(name: String): String {
        val low = name.lowercase(java.util.Locale.US)
        return when {
            low.contains("women") || low.contains("(w)") || low.endsWith(" w") -> "W"
            low.contains("u23") -> "U23"
            low.contains("u21") -> "U21"
            low.contains("u20") -> "U20"
            low.contains("u19") -> "U19"
            low.contains("u18") -> "U18"
            low.contains("reserve") || low.contains("ii") -> "RES"
            else -> "SR"
        }
    }

    suspend fun syncLiveMatchResults(
        feedService: FootballFeedService
    ): Result<Int> {
        val path = "matches/live_sync"
        return try {
            requireUserId()
            val nowMs = MyanmarTimeUtil.nowMs()
            val existingMatches = db.collection("matches").get().await()
                .toObjects(SportMatch::class.java)

            val recentWindow = (-5..1).map { MyanmarTimeUtil.isoDateForOffset(it, nowMs) }
            val unfinishedLeagues = existingMatches
                .filter { it.status != "finished" }
                .map { FootballFeedService.canonicalLeagueName(it.league) }
                .filter { it.isNotBlank() }
                .distinct()
            val syncLeagues = (FootballFeedService.DEFAULT_LEAGUE_OPTIONS + unfinishedLeagues).distinct()
            val extraUnfinishedDates = existingMatches
                .filter { it.status != "finished" && it.matchDate.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
                .map { it.matchDate }
                .filter { it !in recentWindow }
                .distinct()
                .take(8)

            val espnFixtures = feedService.fetchFixturesForDays(
                dayOffsets = listOf(-3, -2, -1, 0, 1),
                allowedLeagues = syncLeagues
            ).getOrDefault(emptyList())
            val extraTsdbFixtures = if (extraUnfinishedDates.isNotEmpty()) {
                feedService.fetchTheSportsDbDates(extraUnfinishedDates + listOf(
                    MyanmarTimeUtil.isoDateForOffset(-4, nowMs),
                    MyanmarTimeUtil.isoDateForOffset(-5, nowMs)
                ))
            } else {
                emptyList()
            }
            val oneXBetLiveFixtures = feedService.fetchOneXBetLiveUpdates()
            val baseFixtures = espnFixtures + extraTsdbFixtures + oneXBetLiveFixtures

            val byExternalId = linkedMapOf<String, LiveFootballFixture>()
            baseFixtures.forEach { fix ->
                val cur = byExternalId[fix.externalId]
                val curRank = when (cur?.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                val newRank = when (fix.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                if (cur == null || newRank >= curRank) {
                    byExternalId[fix.externalId] = fix
                }
            }

            fun statusRank(s: String): Int = when (s) { "finished" -> 3; "closed" -> 2; else -> 1 }

            fun pickBestStatus(a: LiveFootballFixture?, b: LiveFootballFixture?): LiveFootballFixture? {
                if (a == null) return b
                if (b == null) return a
                val ra = statusRank(a.status)
                val rb = statusRank(b.status)
                return if (rb > ra) b else a
            }

            fun isDateCompatible(m: SportMatch, fix: LiveFootballFixture): Boolean {
                val mKick = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                if (mKick > 0L && fix.kickoffEpochMs > 0L) {
                    return kotlin.math.abs(mKick - fix.kickoffEpochMs) <= 36L * 3_600_000L
                }
                val mDate = m.matchDate.trim()
                val fDate = fix.matchDate.trim()
                if (mDate.matches(Regex("""\d{4}-\d{2}-\d{2}""")) && fDate.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
                    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    val t1 = runCatching { fmt.parse(mDate)?.time }.getOrNull()
                    val t2 = runCatching { fmt.parse(fDate)?.time }.getOrNull()
                    if (t1 != null && t2 != null) {
                        return kotlin.math.abs(t1 - t2) <= 2L * 86_400_000L
                    }
                }
                return true
            }

            fun findBestFromPool(m: SportMatch, pool: List<LiveFootballFixture>): LiveFootballFixture? {
                val extCandidate = m.externalId.takeIf { it.isNotBlank() }?.let { byExternalId[it] }
                    ?.takeIf { isDateCompatible(m, it) }
                val catTag = extractTeamCategoryTag(m.homeTeam)
                val mKick = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                val teamCandidate = pool
                    .filter { fix ->
                        extractTeamCategoryTag(fix.homeTeam) == catTag &&
                            FootballFeedService.fuzzyTeamMatches(fix.homeTeam, m.homeTeam) &&
                            FootballFeedService.fuzzyTeamMatches(fix.awayTeam, m.awayTeam) &&
                            isDateCompatible(m, fix)
                    }
                    .maxWithOrNull(
                        compareBy<LiveFootballFixture>(
                            { statusRank(it.status) },
                            { if (mKick > 0L && it.kickoffEpochMs > 0L) -kotlin.math.abs(mKick - it.kickoffEpochMs) else 0L }
                        )
                    )
                return pickBestStatus(extCandidate, teamCandidate)
            }

            val matchedById = linkedMapOf<String, LiveFootballFixture>()
            existingMatches.forEach { m ->
                findBestFromPool(m, baseFixtures)?.let { matchedById[m.id] = it }
            }

            // Targeted search fallback ONLY for matches that have already started/are overdue — never waste budget on future hidden fixtures
            val targetedCandidates = existingMatches
                .filter { m ->
                    if (m.status == "finished") return@filter false
                    val alreadyMatched = matchedById[m.id]
                    if (alreadyMatched?.status == "finished") return@filter false
                    val resolvedMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                    val overdue = isMatchOverdueForFinish(m, nowMs)
                    val activeLiveStuck = m.status == "closed" &&
                        m.visibility != "hidden" &&
                        (resolvedMs <= 0L || resolvedMs <= nowMs - 90L * 60_000L)
                    overdue || activeLiveStuck
                }
                .sortedWith(
                    compareByDescending<SportMatch> { it.visibility != "hidden" }
                        .thenByDescending { it.status == "closed" }
                        .thenByDescending { MyanmarTimeUtil.resolveMatchKickoffEpochMs(it, nowMs) }
                )
                .take(20)

            targetedCandidates.forEach { m ->
                val foundList = runCatching {
                    feedService.searchTheSportsDbMatch(m.homeTeam, m.awayTeam, nowMs)
                }.getOrDefault(emptyList())
                val bestFound = foundList
                    .filter { isDateCompatible(m, it) }
                    .maxByOrNull { statusRank(it.status) }
                if (bestFound != null) {
                    matchedById[m.id] = pickBestStatus(matchedById[m.id], bestFound)!!
                }
            }

            val fixtureUpdates = mutableListOf<Pair<String, LiveFootballFixture>>()
            val autoCloseIds = mutableListOf<Pair<String, Long>>()

            existingMatches.forEach { m ->
                val matched = matchedById[m.id]
                if (matched != null) {
                    val existingRank = statusRank(m.status)
                    val newRank = statusRank(matched.status)
                    if (newRank < existingRank) {
                        return@forEach
                    }
                    val changed = m.homeScore != matched.homeScore ||
                        m.awayScore != matched.awayScore ||
                        m.status != matched.status ||
                        m.liveClock != matched.liveClock ||
                        m.kickoffLabel != matched.kickoffLabel ||
                        (matched.kickoffEpochMs > 0L && m.kickoffEpochMs != matched.kickoffEpochMs) ||
                        (matched.homeLogoUrl.isNotBlank() && m.homeLogoUrl != matched.homeLogoUrl) ||
                        (matched.awayLogoUrl.isNotBlank() && m.awayLogoUrl != matched.awayLogoUrl)
                    if (changed) {
                        fixtureUpdates.add(m.id to matched)
                    }
                } else if (m.status == "open") {
                    val resolvedMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                    if (resolvedMs in 1L..nowMs) {
                        autoCloseIds.add(m.id to resolvedMs)
                    }
                }
            }

            fixtureUpdates.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, fix) ->
                    val map = mutableMapOf<String, Any>(
                        "homeLogoUrl" to fix.homeLogoUrl,
                        "awayLogoUrl" to fix.awayLogoUrl,
                        "status" to fix.status,
                        "homeScore" to fix.homeScore,
                        "awayScore" to fix.awayScore,
                        "liveClock" to fix.liveClock,
                        "kickoffLabel" to fix.kickoffLabel,
                        "matchDate" to fix.matchDate,
                        "externalId" to fix.externalId,
                        "autoUpdatedAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (fix.kickoffEpochMs > 0L) {
                        map["kickoffEpochMs"] = fix.kickoffEpochMs
                    }
                    batch.update(db.collection("matches").document(docId), map)
                }
                batch.commit().await()
            }
            autoCloseIds.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, resolvedMs) ->
                    batch.update(
                        db.collection("matches").document(docId),
                        mapOf(
                            "status" to "closed",
                            "liveClock" to "LIVE",
                            "kickoffEpochMs" to resolvedMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(fixtureUpdates.size + autoCloseIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMatchesFromSheet(
        rows: List<com.example.data.betting.SheetMatchRow>,
        defaultBoardSource: String = "standard"
    ): Result<Int> {
        val path = "matches/sheet_sync"
        return try {
            val adminUid = requireUserId()
            if (rows.isEmpty()) return Result.success(0)
            val existingMatches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
            val existingByTeamBoard = existingMatches.associateBy { m ->
                "${FootballFeedService.normalizeTeam(m.homeTeam)}_${FootballFeedService.normalizeTeam(m.awayTeam)}_${m.boardSource.ifBlank { "standard" }}"
            }

            val safeDefault = defaultBoardSource.takeIf { it in listOf("standard", "one_express", "five_five_five") } ?: "standard"
            val nowMs = MyanmarTimeUtil.nowMs()
            var count = 0
            rows.chunked(180).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { row ->
                    val src = row.boardSource.takeIf { it in listOf("standard", "one_express", "five_five_five") }
                        ?: safeDefault
                    val key = "${FootballFeedService.normalizeTeam(row.homeTeam)}_${FootballFeedService.normalizeTeam(row.awayTeam)}_$src"
                    val existing = existingByTeamBoard[key]
                    val cleanKickoff = row.kickoffLabel.ifBlank {
                        if (row.status == "finished") "FT" else "Tonight 21:00"
                    }.take(40)
                    val resolvedKickoffMs = if (row.status == "open") {
                        MyanmarTimeUtil.resolveMatchKickoffEpochMs(
                            SportMatch(kickoffLabel = cleanKickoff, matchDate = row.matchDate, status = row.status),
                            nowMs
                        )
                    } else 0L
                    val est1x2 = com.example.data.betting.KyayFormatter.estimate1x2FromHandicap(row.handicapLine)
                    val oneExp = row.oneExpressKyay.ifBlank {
                        if (src == "one_express") com.example.data.betting.KyayFormatter.formatOneExpressKyay(
                            row.handicapLine, row.goalLine, row.bodyOdds, row.goalOdds
                        ) else ""
                    }.take(60)
                    val fffKyay = row.fiveFiveFiveKyay.ifBlank {
                        if (src == "five_five_five") com.example.data.betting.KyayFormatter.formatFiveFiveFiveKyay(
                            row.handicapLine, row.goalLine, row.bodyOdds, row.goalOdds
                        ) else ""
                    }.take(60)

                    if (existing != null) {
                        val fields = mutableMapOf<String, Any>(
                            "league" to row.league,
                            "homeTeam" to row.homeTeam,
                            "awayTeam" to row.awayTeam,
                            "kickoffLabel" to cleanKickoff,
                            "handicapLine" to row.handicapLine,
                            "goalLine" to row.goalLine,
                            "bodyOdds" to row.bodyOdds,
                            "goalOdds" to row.goalOdds,
                            "win1Odds" to (row.win1Odds ?: existing.win1Odds.takeIf { it > 1.0 } ?: est1x2.first),
                            "drawOdds" to (row.drawOdds ?: existing.drawOdds.takeIf { it > 1.0 } ?: est1x2.second),
                            "win2Odds" to (row.win2Odds ?: existing.win2Odds.takeIf { it > 1.0 } ?: est1x2.third),
                            "overOdds" to (row.overOdds ?: row.goalOdds),
                            "underOdds" to (row.underOdds ?: row.goalOdds),
                            "status" to row.status,
                            "homeScore" to row.homeScore,
                            "awayScore" to row.awayScore,
                            "boardSource" to src,
                            "oneExpressKyay" to oneExp,
                            "fiveFiveFiveKyay" to fffKyay,
                            "matchDate" to row.matchDate,
                            "autoUpdatedAtMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (row.status == "finished") fields["liveClock"] = "FT"
                        if (resolvedKickoffMs > 0L) fields["kickoffEpochMs"] = resolvedKickoffMs
                        batch.update(db.collection("matches").document(existing.id), fields)
                    } else {
                        val matchId = "sh_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                        batch.set(
                            db.collection("matches").document(matchId),
                            mapOf(
                                "league" to row.league,
                                "homeTeam" to row.homeTeam,
                                "awayTeam" to row.awayTeam,
                                "kickoffLabel" to cleanKickoff,
                                "matchDate" to row.matchDate,
                                "kickoffEpochMs" to resolvedKickoffMs.coerceAtLeast(0L),
                                "handicapLine" to row.handicapLine,
                                "goalLine" to row.goalLine,
                                "bodyOdds" to row.bodyOdds,
                                "goalOdds" to row.goalOdds,
                                "win1Odds" to (row.win1Odds ?: est1x2.first),
                                "drawOdds" to (row.drawOdds ?: est1x2.second),
                                "win2Odds" to (row.win2Odds ?: est1x2.third),
                                "overOdds" to (row.overOdds ?: row.goalOdds),
                                "underOdds" to (row.underOdds ?: row.goalOdds),
                                "status" to row.status,
                                "liveClock" to if (row.status == "finished") "FT" else "",
                                "homeScore" to row.homeScore,
                                "awayScore" to row.awayScore,
                                "visibility" to "public",
                                "boardSource" to src,
                                "oneExpressKyay" to oneExp,
                                "fiveFiveFiveKyay" to fffKyay,
                                "autoUpdatedAtMs" to nowMs,
                                "createdBy" to adminUid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatchesBatch(matchIds: List<String>): Result<Int> {
        val path = "matches"
        return try {
            requireUserId()
            val validIds = matchIds.filter { it.isNotBlank() && ID_REGEX.matches(it) }
            if (validIds.isEmpty()) return Result.success(0)
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.delete(db.collection("matches").document(id))
                }
                batch.commit().await()
            }
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleBoard(): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val nowMs = MyanmarTimeUtil.nowMs()
            val k1 = nowMs + 2L * 3_600_000L
            val k2 = nowMs + 4L * 3_600_000L
            val k3 = nowMs + 6L * 3_600_000L
            val batch = db.batch()
            val sampleMatches = listOf(
                mapOf(
                    "league" to "Premier League",
                    "homeTeam" to "Arsenal",
                    "awayTeam" to "Chelsea",
                    "kickoffLabel" to MyanmarTimeUtil.formatKickoffLabel(k1),
                    "matchDate" to MyanmarTimeUtil.formatMatchDateIso(k1),
                    "kickoffEpochMs" to k1,
                    "handicapLine" to "Home -0.5",
                    "goalLine" to "2.5/3",
                    "bodyOdds" to 2.00,
                    "goalOdds" to 2.00,
                    "status" to "open",
                    "homeScore" to 0L,
                    "awayScore" to 0L,
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "league" to "Thai League 1",
                    "homeTeam" to "Buriram United",
                    "awayTeam" to "BG Pathum",
                    "kickoffLabel" to MyanmarTimeUtil.formatKickoffLabel(k2),
                    "matchDate" to MyanmarTimeUtil.formatMatchDateIso(k2),
                    "kickoffEpochMs" to k2,
                    "handicapLine" to "Home -0+50",
                    "goalLine" to "3.0",
                    "bodyOdds" to 2.00,
                    "goalOdds" to 2.00,
                    "status" to "open",
                    "homeScore" to 0L,
                    "awayScore" to 0L,
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "league" to "La Liga",
                    "homeTeam" to "Real Madrid",
                    "awayTeam" to "Barcelona",
                    "kickoffLabel" to MyanmarTimeUtil.formatKickoffLabel(k3),
                    "matchDate" to MyanmarTimeUtil.formatMatchDateIso(k3),
                    "kickoffEpochMs" to k3,
                    "handicapLine" to "Home -0.5",
                    "goalLine" to "3-30",
                    "bodyOdds" to 2.00,
                    "goalOdds" to 2.00,
                    "status" to "open",
                    "homeScore" to 0L,
                    "awayScore" to 0L,
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "league" to "Serie A",
                    "homeTeam" to "Inter Milan",
                    "awayTeam" to "AC Milan",
                    "kickoffLabel" to "Finished",
                    "matchDate" to MyanmarTimeUtil.todayIsoDate(nowMs),
                    "kickoffEpochMs" to 0L,
                    "handicapLine" to "Home -0.5",
                    "goalLine" to "2.5",
                    "bodyOdds" to 2.00,
                    "goalOdds" to 2.00,
                    "status" to "finished",
                    "homeScore" to 2L,
                    "awayScore" to 1L,
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            sampleMatches.forEachIndexed { idx, data ->
                batch.set(db.collection("matches").document("sample_match_${idx + 1}"), data)
            }
            batch.set(
                db.collection("lottery_draws").document("sample_draw_open"),
                mapOf(
                    "roundTitle" to "3D Round - Nov 16",
                    "closeTimeLabel" to "3:30 PM Close",
                    "winningNumber" to "",
                    "payoutMultiplier" to 550.0,
                    "status" to "open",
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("lottery_draws").document("sample_draw_prev"),
                mapOf(
                    "roundTitle" to "3D Round - Nov 01",
                    "closeTimeLabel" to "Closed",
                    "winningNumber" to "555",
                    "payoutMultiplier" to 550.0,
                    "status" to "finished",
                    "visibility" to "public",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches/sample_board")
            Result.failure(e)
        }
    }

    suspend fun seedSampleBoardForSource(boardSource: String): Result<Int> {
        val path = "matches/sample_$boardSource"
        return try {
            val adminUid = requireUserId()
            require(boardSource in listOf("one_express", "five_five_five")) { "Unsupported board source" }
            val nowMs = MyanmarTimeUtil.nowMs()
            val today = MyanmarTimeUtil.todayIsoDate(nowMs)
            val docPrefix = if (boardSource == "one_express") "sample_1x_" else "sample_555_"
            val specs = listOf(
                Triple("UEFA Champions League", "Arsenal" to "Inter Milan", Triple(nowMs + 2L * 3_600_000L, "Home -1-20", "3+45")),
                Triple("AFC Champions League Elite", "Vissel Kobe" to "Ulsan HD", Triple(nowMs + 4L * 3_600_000L, "Home -0.75", "3-20")),
                Triple("Thai League 1", "Buriram United" to "Port FC", Triple(nowMs + 6L * 3_600_000L, "Home -0.5", "2.5/3")),
                Triple("Serie A", "Inter Milan" to "AC Milan", Triple(0L, "Home -0.5", "2.5"))
            )
            val batch = db.batch()
            specs.forEachIndexed { idx, (league, teams, info) ->
                val (kickoffMs, handicap, goalLine) = info
                val isFinished = kickoffMs <= 0L
                val kickoffLabel = if (isFinished) "Finished" else MyanmarTimeUtil.formatKickoffLabel(kickoffMs)
                val matchDateStr = if (isFinished) today else MyanmarTimeUtil.formatMatchDateIso(kickoffMs)
                val bodyOdds = com.example.data.betting.KyayFormatter.LOTAYA_STANDARD_BODY_ODDS
                val goalOdds = com.example.data.betting.KyayFormatter.LOTAYA_STANDARD_GOAL_ODDS
                val oneExpKyay = if (boardSource == "one_express") {
                    com.example.data.betting.KyayFormatter.formatOneExpressKyay(handicap, goalLine, bodyOdds, goalOdds).take(60)
                } else ""
                val fffKyay = if (boardSource == "five_five_five") {
                    com.example.data.betting.KyayFormatter.formatFiveFiveFiveKyay(handicap, goalLine, bodyOdds, goalOdds).take(60)
                } else ""
                val est1x2 = com.example.data.betting.KyayFormatter.estimate1x2FromHandicap(handicap)
                val docId = "${docPrefix}${idx + 1}"
                batch.set(
                    db.collection("matches").document(docId),
                    mapOf(
                        "league" to league,
                        "homeTeam" to teams.first,
                        "awayTeam" to teams.second,
                        "kickoffLabel" to kickoffLabel,
                        "handicapLine" to handicap,
                        "goalLine" to goalLine,
                        "bodyOdds" to bodyOdds,
                        "goalOdds" to goalOdds,
                        "win1Odds" to est1x2.first,
                        "drawOdds" to est1x2.second,
                        "win2Odds" to est1x2.third,
                        "overOdds" to goalOdds,
                        "underOdds" to goalOdds,
                        "status" to if (isFinished) "finished" else "open",
                        "homeScore" to if (isFinished) 2L else 0L,
                        "awayScore" to if (isFinished) 1L else 0L,
                        "visibility" to "public",
                        "matchDate" to matchDateStr,
                        "kickoffEpochMs" to kickoffMs.coerceAtLeast(0L),
                        "boardSource" to boardSource,
                        "oneExpressKyay" to oneExpKyay,
                        "fiveFiveFiveKyay" to fffKyay,
                        "autoUpdatedAtMs" to nowMs,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(specs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatchFromSheetRow(
        match: SportMatch,
        boardSource: String,
        homeScore: Long,
        awayScore: Long,
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        win1Odds: Double,
        drawOdds: Double,
        win2Odds: Double,
        overOdds: Double,
        underOdds: Double,
        bodyOdds: Double,
        goalOdds: Double,
        visibility: String? = null
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            require(match.id.isNotBlank() && ID_REGEX.matches(match.id)) { "Invalid match ID" }
            val safeSource = boardSource.takeIf { it in listOf("standard", "one_express", "five_five_five") } ?: "standard"
            val cleanLeague = league.trim().ifBlank { match.league }.take(60)
            val cleanHome = homeTeam.trim().ifBlank { match.homeTeam }.take(60)
            val cleanAway = awayTeam.trim().ifBlank { match.awayTeam }.take(60)
            val cleanKickoff = kickoffLabel.trim().ifBlank { match.kickoffLabel.ifBlank { "Tonight 21:00" } }.take(40)
            val cleanHandicap = handicapLine.trim().ifBlank { "Home -0.5" }.take(40)
            val cleanGoal = goalLine.trim().ifBlank { "2.5" }.take(20)
            val cleanBody = bodyOdds.coerceIn(1.05, 50.0)
            val cleanGoalOdds = goalOdds.coerceIn(1.05, 50.0)
            val nowMs = MyanmarTimeUtil.nowMs()
            val mappedStatus = when {
                cleanKickoff.equals("FT", ignoreCase = true) || cleanKickoff.equals("Finished", ignoreCase = true) -> "finished"
                cleanKickoff.startsWith("LIVE", ignoreCase = true) -> "closed"
                visibility == "public" && match.status != "finished" -> "open"
                visibility == "hidden" && match.status == "open" -> "closed"
                else -> match.status.ifBlank { "open" }
            }
            val oneExpKyay = if (safeSource == "one_express") {
                com.example.data.betting.KyayFormatter.formatOneExpressKyay(cleanHandicap, cleanGoal, cleanBody, cleanGoalOdds).take(60)
            } else match.oneExpressKyay
            val fffKyay = if (safeSource == "five_five_five") {
                com.example.data.betting.KyayFormatter.formatFiveFiveFiveKyay(cleanHandicap, cleanGoal, cleanBody, cleanGoalOdds).take(60)
            } else match.fiveFiveFiveKyay

            val updateFields = mutableMapOf<String, Any>(
                "boardSource" to safeSource,
                "homeScore" to homeScore.coerceIn(0L, 99L),
                "awayScore" to awayScore.coerceIn(0L, 99L),
                "league" to cleanLeague,
                "homeTeam" to cleanHome,
                "awayTeam" to cleanAway,
                "kickoffLabel" to cleanKickoff,
                "handicapLine" to cleanHandicap,
                "goalLine" to cleanGoal,
                "win1Odds" to win1Odds.coerceIn(1.01, 99.0),
                "drawOdds" to drawOdds.coerceIn(1.01, 99.0),
                "win2Odds" to win2Odds.coerceIn(1.01, 99.0),
                "overOdds" to overOdds.coerceIn(1.01, 99.0),
                "underOdds" to underOdds.coerceIn(1.01, 99.0),
                "bodyOdds" to cleanBody,
                "goalOdds" to cleanGoalOdds,
                "oneExpressKyay" to oneExpKyay,
                "fiveFiveFiveKyay" to fffKyay,
                "status" to mappedStatus,
                "autoUpdatedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (visibility != null && visibility in listOf("public", "hidden")) {
                updateFields["visibility"] = visibility
            }
            db.collection("matches").document(match.id).update(updateFields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLottery2D3DConfig(config: Lottery2D3DControlConfig): Result<Unit> {
        val path = "app_settings/lottery_2d3d_config"
        return try {
            val adminUid = requireUserId()
            db.collection("app_settings").document("lottery_2d3d_config").set(
                mapOf(
                    "autoMode" to config.autoMode,
                    "autoNotifyOnResult" to config.autoNotifyOnResult,
                    "liveTwod" to config.liveTwod.trim().take(12),
                    "liveSet" to config.liveSet.trim().take(32),
                    "liveVal" to config.liveVal.trim().take(32),
                    "liveUpdatedText" to config.liveUpdatedText.trim().take(80),
                    "m1201Set" to config.m1201Set.trim().take(32),
                    "m1201Val" to config.m1201Val.trim().take(32),
                    "m1201Twod" to config.m1201Twod.trim().take(12),
                    "e430Set" to config.e430Set.trim().take(32),
                    "e430Val" to config.e430Val.trim().take(32),
                    "e430Twod" to config.e430Twod.trim().take(12),
                    "am930Modern" to config.am930Modern.trim().take(16),
                    "am930Internet" to config.am930Internet.trim().take(16),
                    "pm200Modern" to config.pm200Modern.trim().take(16),
                    "pm200Internet" to config.pm200Internet.trim().take(16),
                    "presentPakokku" to config.presentPakokku.trim().take(1500),
                    "presentDailyCard" to config.presentDailyCard.trim().take(1500),
                    "presentWeeklyCard" to config.presentWeeklyCard.trim().take(1500),
                    "presentThaiCard" to config.presentThaiCard.trim().take(1500),
                    "presentAtakeCard" to config.presentAtakeCard.trim().take(1500),
                    "morningCutoffMinutes" to config.morningCutoffMinutes.coerceIn(0, 180),
                    "eveningCutoffMinutes" to config.eveningCutoffMinutes.coerceIn(0, 180),
                    "hotNumbers2D" to config.hotNumbers2D.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(100),
                    "hotNumbers3D" to config.hotNumbers3D.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(200),
                    "breakLimit2DKs" to config.breakLimit2DKs.coerceIn(0L, 100_000_000L),
                    "breakLimit3DKs" to config.breakLimit3DKs.coerceIn(0L, 100_000_000L),
                    "secondAdminCommissionPct" to config.secondAdminCommissionPct.coerceIn(0.0, 50.0),
                    "autoAcceptLotteryOrders" to config.autoAcceptLotteryOrders,
                    "presentPakokkuImageBase64" to config.presentPakokkuImageBase64.trim().take(120_000),
                    "presentDailyImageBase64" to config.presentDailyImageBase64.trim().take(120_000),
                    "presentWeeklyImageBase64" to config.presentWeeklyImageBase64.trim().take(120_000),
                    "presentThaiImageBase64" to config.presentThaiImageBase64.trim().take(120_000),
                    "presentAtakeImageBase64" to config.presentAtakeImageBase64.trim().take(120_000),
                    "lastNotificationTitle" to config.lastNotificationTitle.trim().take(120),
                    "lastNotificationBody" to config.lastNotificationBody.trim().take(400),
                    "lastNotificationNonce" to config.lastNotificationNonce.coerceAtLeast(0L),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLottery2DMonthDay(
        year: Int,
        month: Int,
        dayKey: String,
        record: Lottery2DDayRecord
    ): Result<Unit> {
        val safeYear = year.coerceIn(2020, 2040)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = dayKey.filter { it.isDigit() }.padStart(2, '0').take(2)
        val docId = "2d_${safeYear}_${safeMonth.toString().padStart(2, '0')}"
        val path = "lottery_calendar/$docId"
        return try {
            val adminUid = requireUserId()
            require(safeDay.length == 2 && safeDay.toInt() in 1..31) { "ရက်စွဲ 01-31 အတွင်း ထည့်ပါ" }
            val docRef = db.collection("lottery_calendar").document(docId)
            val snap = docRef.get().await()
            val existingDays = (snap.get("days") as? Map<*, *>)?.entries
                ?.associate { (k, v) ->
                    k.toString() to Lottery2DDayRecord.fromMap(v as? Map<*, *>).toMap()
                }
                ?.toMutableMap()
                ?: mutableMapOf()
            existingDays[safeDay] = record.toMap()
            docRef.set(
                mapOf(
                    "docType" to "2d_month",
                    "year" to safeYear,
                    "month" to safeMonth,
                    "days" to existingDays,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLottery3DYearMonth(
        year: Int,
        monthKey: String,
        entry: Lottery3DMonthEntry
    ): Result<Unit> {
        val safeYear = year.coerceIn(2020, 2040)
        val safeMonth = monthKey.filter { it.isDigit() }.padStart(2, '0').take(2)
        val docId = "3d_$safeYear"
        val path = "lottery_calendar/$docId"
        return try {
            val adminUid = requireUserId()
            require(safeMonth.length == 2 && safeMonth.toInt() in 1..12) { "လ 01-12 အတွင်း ရွေးချယ်ပါ" }
            val docRef = db.collection("lottery_calendar").document(docId)
            val snap = docRef.get().await()
            val existingMonths = (snap.get("months") as? Map<*, *>)?.entries
                ?.associate { (k, v) ->
                    k.toString() to Lottery3DMonthEntry.fromMap(v as? Map<*, *>).toMap()
                }
                ?.toMutableMap()
                ?: mutableMapOf()
            existingMonths[safeMonth] = entry.toMap()
            docRef.set(
                mapOf(
                    "docType" to "3d_year",
                    "year" to safeYear,
                    "months" to existingMonths,
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppUpdateConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        downloadUrl: String,
        releaseNotes: String,
        forceUpdate: Boolean,
        bannerTitle: String = AppUpdateConfig.DEFAULT_BANNER_TITLE,
        bannerSubtitle: String = AppUpdateConfig.DEFAULT_BANNER_SUBTITLE,
        dialogTitle: String = AppUpdateConfig.DEFAULT_DIALOG_TITLE,
        installButtonLabel: String = AppUpdateConfig.DEFAULT_INSTALL_BUTTON_LABEL,
        laterButtonLabel: String = AppUpdateConfig.DEFAULT_LATER_BUTTON_LABEL
    ): Result<Unit> {
        val path = "app_settings/app_update"
        return try {
            val adminUid = requireUserId()
            val normalizedUrl = com.example.data.network.ApkDownloadHelper.toDirectDownloadUrl(
                downloadUrl.trim().ifBlank { AppUpdateConfig.DEFAULT_APK_DOWNLOAD_URL }
            )
            val safeUrl = normalizedUrl.ifBlank { AppUpdateConfig.DEFAULT_APK_DOWNLOAD_URL }.take(300)
            require(safeUrl.startsWith("https://")) { "Download URL သည် https:// ဖြင့် စတင်ရပါမည်" }
            val safeName = latestVersionName.trim().ifBlank { "2.0" }.take(30)
            val safeCode = latestVersionCode.coerceIn(1, 1_000_000)
            db.collection("app_settings").document("app_update").set(
                mapOf(
                    "latestVersionCode" to safeCode,
                    "latestVersionName" to safeName,
                    "downloadUrl" to safeUrl,
                    "releaseNotes" to releaseNotes.trim().take(500),
                    "forceUpdate" to forceUpdate,
                    "bannerTitle" to bannerTitle.trim().ifBlank { AppUpdateConfig.DEFAULT_BANNER_TITLE }.take(120),
                    "bannerSubtitle" to bannerSubtitle.trim().ifBlank { AppUpdateConfig.DEFAULT_BANNER_SUBTITLE }.take(240),
                    "dialogTitle" to dialogTitle.trim().ifBlank { AppUpdateConfig.DEFAULT_DIALOG_TITLE }.take(120),
                    "installButtonLabel" to installButtonLabel.trim().ifBlank { AppUpdateConfig.DEFAULT_INSTALL_BUTTON_LABEL }.take(60),
                    "laterButtonLabel" to laterButtonLabel.trim().ifBlank { AppUpdateConfig.DEFAULT_LATER_BUTTON_LABEL }.take(40),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        threadUserId: String,
        senderName: String,
        senderRole: String,
        text: String
    ): Result<Unit> {
        val msgId = "dm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "direct_messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "မက်ဆေ့ချ် စာသား ထည့်သွင်းပါ" }
            require(senderRole in listOf("customer", "admin"))
            require(threadUserId.isNotBlank() && ID_REGEX.matches(threadUserId))
            val safeName = senderName.trim().ifBlank { "Member" }.take(60)
            db.collection("direct_messages").document(msgId).set(
                mapOf(
                    "threadUserId" to threadUserId,
                    "senderId" to uid,
                    "senderName" to safeName,
                    "senderRole" to senderRole,
                    "text" to cleanText,
                    "messageType" to "text",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectAudioMessage(
        threadUserId: String,
        senderName: String,
        senderRole: String,
        audioBase64: String,
        durationSec: Int
    ): Result<Unit> {
        val msgId = "dm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "direct_messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanAudio = audioBase64.trim()
            require(cleanAudio.isNotEmpty() && cleanAudio.length <= 180_000) { "အသံဖိုင် အရွယ်အစား မမှန်ကန်ပါ" }
            require(senderRole in listOf("customer", "admin"))
            require(threadUserId.isNotBlank() && ID_REGEX.matches(threadUserId))
            val safeSec = durationSec.coerceIn(1, 60)
            val safeName = senderName.trim().ifBlank { "Member" }.take(60)
            db.collection("direct_messages").document(msgId).set(
                mapOf(
                    "threadUserId" to threadUserId,
                    "senderId" to uid,
                    "senderName" to safeName,
                    "senderRole" to senderRole,
                    "text" to "🎤 အသံဖိုင် (${safeSec}s)",
                    "messageType" to "audio",
                    "audioBase64" to cleanAudio,
                    "audioDurationSec" to safeSec,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(msgId: String): Result<Unit> {
        val path = "direct_messages/$msgId"
        return try {
            requireUserId()
            require(msgId.isNotBlank() && ID_REGEX.matches(msgId))
            db.collection("direct_messages").document(msgId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        senderName: String,
        senderRole: String,
        text: String
    ): Result<Unit> {
        val msgId = "gm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "group_messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "မက်ဆေ့ချ် စာသား ထည့်သွင်းပါ" }
            require(senderRole in listOf("customer", "admin"))
            val safeName = senderName.trim().ifBlank { "Member" }.take(60)
            db.collection("group_messages").document(msgId).set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to safeName,
                    "senderRole" to senderRole,
                    "text" to cleanText,
                    "messageType" to "text",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupAudioMessage(
        senderName: String,
        senderRole: String,
        audioBase64: String,
        durationSec: Int
    ): Result<Unit> {
        val msgId = "gm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "group_messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanAudio = audioBase64.trim()
            require(cleanAudio.isNotEmpty() && cleanAudio.length <= 180_000) { "အသံဖိုင် အရွယ်အစား မမှန်ကန်ပါ" }
            require(senderRole in listOf("customer", "admin"))
            val safeSec = durationSec.coerceIn(1, 60)
            val safeName = senderName.trim().ifBlank { "Member" }.take(60)
            db.collection("group_messages").document(msgId).set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to safeName,
                    "senderRole" to senderRole,
                    "text" to "🎤 အသံဖိုင် (${safeSec}s)",
                    "messageType" to "audio",
                    "audioBase64" to cleanAudio,
                    "audioDurationSec" to safeSec,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReferralConfig(config: ReferralConfig): Result<Unit> {
        val path = "app_settings/referral_config"
        return try {
            val adminUid = requireUserId()
            val tiers = config.tierPoints.map { it.coerceIn(0L, 10_000L) }.ifEmpty { listOf(100L, 150L, 250L) }.take(5)
            db.collection("app_settings").document("referral_config").set(
                mapOf(
                    "welcomeBonusPoints" to config.welcomeBonusPoints.coerceIn(0L, 10_000L),
                    "tierPoints" to tiers,
                    "minDepositKs" to config.minDepositKs.coerceIn(500L, 10_000_000L),
                    "termsText" to config.termsText.trim().take(2000),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemReferralCode(
        rawCode: String,
        userName: String,
        deviceHash: String
    ): Result<String> {
        val cleanCode = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(24)
        val cleanDeviceHash = deviceHash.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(128)
        val path = "referral_codes/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.length in 3..24) { "မိတ်ဆက် Code ပုံစံ မမှန်ကန်ပါ" }
            require(cleanDeviceHash.isNotBlank()) { "စက်ပစ္စည်း ID စစ်ဆေး၍မရပါ" }
            val codeRef = db.collection("referral_codes").document(cleanCode)
            val deviceClaimRef = db.collection("device_claims").document(cleanDeviceHash)
            val userRef = db.collection("users").document(uid)
            val referralRef = db.collection("referrals").document(uid)

            db.runTransaction { tx ->
                val codeSnap = tx.get(codeRef)
                if (!codeSnap.exists()) {
                    throw IllegalStateException("မိတ်ဆက် Code ($cleanCode) မတွေ့ရှိပါ")
                }
                val ownerUid = codeSnap.getString("ownerUid").orEmpty().trim()
                if (ownerUid.isBlank() || ownerUid == uid) {
                    throw IllegalStateException("မိမိကိုယ်တိုင်၏ Code ကို ပြန်လည်အသုံးပြု၍မရပါ")
                }
                val userSnap = tx.get(userRef)
                val alreadyReferred = userSnap.getString("referredByUid").orEmpty().trim()
                if (alreadyReferred.isNotBlank()) {
                    throw IllegalStateException("မိတ်ဆက် Code ချိတ်ဆက်ပြီးသား ဖြစ်ပါသည်")
                }
                val existingReferralSnap = tx.get(referralRef)
                if (existingReferralSnap.exists()) {
                    throw IllegalStateException("မိတ်ဆက်စာရင်း ထည့်သွင်းပြီးသား ဖြစ်ပါသည်")
                }
                val deviceClaimSnap = tx.get(deviceClaimRef)
                if (deviceClaimSnap.exists() && deviceClaimSnap.getString("userId") != uid) {
                    throw IllegalStateException("ဤစက်ပစ္စည်းဖြင့် မိတ်ဆက် Code အသုံးပြုပြီးသား ဖြစ်ပါသည်")
                }
                if (!deviceClaimSnap.exists()) {
                    tx.set(
                        deviceClaimRef,
                        mapOf(
                            "deviceHash" to cleanDeviceHash,
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    referralRef,
                    mapOf(
                        "refereeUid" to uid,
                        "refereeName" to userName.trim().ifBlank { "Member" }.take(60),
                        "referrerUid" to ownerUid,
                        "referrerCode" to cleanCode,
                        "deviceHash" to cleanDeviceHash,
                        "status" to "pending",
                        "rewardPointsReferrer" to 0L,
                        "rewardPointsReferee" to 0L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "referredByUid" to ownerUid,
                        "referredByCode" to cleanCode,
                        "deviceId" to cleanDeviceHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                cleanCode
            }.await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reconcileStaleMatches(feedService: FootballFeedService): Result<Int> {
        val path = "matches/reconcile_stale"
        return try {
            requireUserId()
            val nowMs = MyanmarTimeUtil.nowMs()
            val existingMatches = db.collection("matches").get().await().toObjects(SportMatch::class.java)
            val staleMatches = existingMatches.filter { m ->
                if (m.status == "finished") return@filter false
                val kickoffMs = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                val overdueByKickoff = kickoffMs in 1L..(nowMs - 105L * 60_000L)
                val overdueByDate = isMatchOverdueForFinish(m, nowMs)
                val stuckLive = m.status == "closed" && m.visibility != "hidden" && kickoffMs <= 0L
                overdueByKickoff || overdueByDate || stuckLive
            }.sortedWith(
                compareByDescending<SportMatch> { it.visibility != "hidden" }
                    .thenByDescending { MyanmarTimeUtil.resolveMatchKickoffEpochMs(it, nowMs) }
            )
            if (staleMatches.isEmpty()) return Result.success(0)
            val resolved = feedService.reconcileStaleMatches(staleMatches)
            if (resolved.isEmpty()) return Result.success(0)

            val updates = mutableListOf<Pair<String, LiveFootballFixture>>()
            staleMatches.forEach { m ->
                val catTag = extractTeamCategoryTag(m.homeTeam)
                val mKick = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                val matched = resolved
                    .filter { fix ->
                        val teamOk = (m.externalId.isNotBlank() && fix.externalId == m.externalId) ||
                            (extractTeamCategoryTag(fix.homeTeam) == catTag &&
                                FootballFeedService.fuzzyTeamMatches(fix.homeTeam, m.homeTeam) &&
                                FootballFeedService.fuzzyTeamMatches(fix.awayTeam, m.awayTeam))
                        if (!teamOk) return@filter false
                        if (mKick > 0L && fix.kickoffEpochMs > 0L) {
                            kotlin.math.abs(mKick - fix.kickoffEpochMs) <= 36L * 3_600_000L
                        } else true
                    }
                    .maxWithOrNull(
                        compareBy<LiveFootballFixture>(
                            { when (it.status) { "finished" -> 3; "closed" -> 2; else -> 1 } },
                            { if (mKick > 0L && it.kickoffEpochMs > 0L) -kotlin.math.abs(mKick - it.kickoffEpochMs) else 0L }
                        )
                    ) ?: return@forEach
                val existingRank = when (m.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                val newRank = when (matched.status) { "finished" -> 3; "closed" -> 2; else -> 1 }
                if (newRank < existingRank) return@forEach
                val changed = m.homeScore != matched.homeScore ||
                    m.awayScore != matched.awayScore ||
                    m.status != matched.status ||
                    m.liveClock != matched.liveClock ||
                    (matched.kickoffLabel.isNotBlank() && m.kickoffLabel != matched.kickoffLabel)
                if (changed) {
                    updates.add(m.id to matched)
                }
            }
            if (updates.isEmpty()) return Result.success(0)

            updates.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, fix) ->
                    val fields = mutableMapOf<String, Any>(
                        "status" to fix.status,
                        "homeScore" to fix.homeScore.coerceIn(0L, 99L),
                        "awayScore" to fix.awayScore.coerceIn(0L, 99L),
                        "liveClock" to fix.liveClock.take(24),
                        "autoUpdatedAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (fix.kickoffLabel.isNotBlank()) {
                        fields["kickoffLabel"] = fix.kickoffLabel.take(40)
                    }
                    if (fix.kickoffEpochMs > 0L) {
                        fields["kickoffEpochMs"] = fix.kickoffEpochMs
                    }
                    batch.update(db.collection("matches").document(docId), fields)
                }
                batch.commit().await()
            }
            Result.success(updates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroupMessage(msgId: String): Result<Unit> {
        val path = "group_messages/$msgId"
        return try {
            requireUserId()
            require(msgId.isNotBlank() && ID_REGEX.matches(msgId))
            db.collection("group_messages").document(msgId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitQualityReview(
        displayName: String,
        stars: Int,
        qualityTier: String,
        comment: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "app_reviews/$uid"
        return try {
            val verifiedUid = requireUserId()
            val clampedStars = stars.coerceIn(1, 5)
            val safeTier = qualityTier.trim().ifBlank { qualityTierLabelForStars(clampedStars) }.take(40)
            val safeName = displayName.trim().ifBlank { "Member" }.take(60)
            val safeComment = comment.trim().take(300)
            db.collection("app_reviews").document(verifiedUid).set(
                mapOf(
                    "userId" to verifiedUid,
                    "displayName" to safeName,
                    "stars" to clampedStars,
                    "qualityTier" to safeTier,
                    "comment" to safeComment,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQualityReview(targetUserId: String): Result<Unit> {
        val path = "app_reviews/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank() && ID_REGEX.matches(targetUserId))
            db.collection("app_reviews").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun qualityTierLabelForStars(stars: Int): String = when (stars) {
        5 -> "အထူးကောင်းမွန် (5★)"
        4 -> "ကောင်းမွန် (4★)"
        3 -> "သင့်တင့် (3★)"
        2 -> "တိုးတက်ရန်လို (2★)"
        else -> "အားနည်း (1★)"
    }

    // --- VOICE & VIDEO CALL SIGNALING ---

    fun observeCallSessionsForUser(userId: String): Flow<List<CallSession>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "call_sessions"
        emitAll(
            db.collection("call_sessions")
                .whereEqualTo("threadUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeAllCallSessions(userId: String): Flow<List<CallSession>> = flow {
        val path = "call_sessions"
        emitAll(
            db.collection("call_sessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, userId)
        )
    }

    fun observeCallSession(callId: String): Flow<CallSession?> = flow {
        require(callId.isNotBlank() && ID_REGEX.matches(callId))
        val uid = requireUserId()
        val path = "call_sessions/$callId"
        emitAll(
            db.collection("call_sessions").document(callId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observeCallCandidates(callId: String): Flow<List<CallIceCandidate>> = flow {
        require(callId.isNotBlank() && ID_REGEX.matches(callId))
        val uid = requireUserId()
        val path = "call_sessions/$callId/candidates"
        emitAll(
            db.collection("call_sessions").document(callId)
                .collection("candidates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallIceCandidate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    suspend fun createCallSession(
        callId: String,
        threadUserId: String,
        callerName: String,
        callerRole: String,
        calleeName: String,
        callType: String,
        offerSdp: String
    ): Result<Unit> {
        val path = "call_sessions/$callId"
        return try {
            val uid = requireUserId()
            require(callId.isNotBlank() && ID_REGEX.matches(callId))
            require(threadUserId.isNotBlank() && ID_REGEX.matches(threadUserId))
            require(callerRole in listOf("customer", "admin"))
            require(callType in listOf("voice", "video"))
            require(offerSdp.isNotBlank() && offerSdp.length <= 30_000) { "Call offer SDP invalid" }

            db.collection("call_sessions").document(callId).set(
                mapOf(
                    "threadUserId" to threadUserId,
                    "callerId" to uid,
                    "callerName" to callerName.trim().ifBlank { "Member" }.take(60),
                    "callerRole" to callerRole,
                    "calleeName" to calleeName.trim().take(60),
                    "callType" to callType,
                    "status" to "ringing",
                    "offerSdp" to offerSdp,
                    "answerSdp" to "",
                    "answeredBy" to "",
                    "answeredByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun answerCallSession(
        callId: String,
        answerSdp: String,
        answeredByName: String
    ): Result<Unit> {
        val path = "call_sessions/$callId"
        return try {
            val uid = requireUserId()
            require(callId.isNotBlank() && ID_REGEX.matches(callId))
            require(answerSdp.isNotBlank() && answerSdp.length <= 30_000) { "Call answer SDP invalid" }
            db.collection("call_sessions").document(callId).update(
                mapOf(
                    "status" to "accepted",
                    "answerSdp" to answerSdp,
                    "answeredBy" to uid,
                    "answeredByName" to answeredByName.trim().ifBlank { "Member" }.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        val path = "call_sessions/$callId"
        return try {
            requireUserId()
            require(callId.isNotBlank() && ID_REGEX.matches(callId))
            require(status in listOf("rejected", "ended"))
            db.collection("call_sessions").document(callId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCallIceCandidate(
        callId: String,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        val candId = "cand_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "call_sessions/$callId/candidates/$candId"
        return try {
            val uid = requireUserId()
            require(callId.isNotBlank() && ID_REGEX.matches(callId))
            require(candidate.isNotBlank() && candidate.length <= 2048)
            db.collection("call_sessions").document(callId)
                .collection("candidates").document(candId)
                .set(
                    mapOf(
                        "senderId" to uid,
                        "sdpMid" to sdpMid.take(64),
                        "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                        "candidate" to candidate,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun orderTypeLabel(orderType: String): String = when (orderType) {
        "parlay" -> "မောင်း"
        "body_goal" -> "ဘော်ဒီ/ဂိုးပေါင်း"
        "one_express" -> "1xBET ကြေး"
        "five_five_five" -> "555 Mix ကြေး"
        "two_d" -> "၂လုံးထီ"
        "three_d" -> "သုံးလုံးထီ"
        else -> orderType
    }
}
