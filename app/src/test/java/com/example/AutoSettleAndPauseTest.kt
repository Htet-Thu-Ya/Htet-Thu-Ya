package com.example

import com.example.data.betting.AutoSettleDecision
import com.example.data.betting.AutoSettleEngine
import com.example.data.betting.KyayFormatter
import com.example.data.betting.MatchSheetCsvCodec
import com.example.data.betting.MiniGameEngine
import com.example.data.model.BetOrder
import com.example.data.model.MiniGameRound
import com.example.data.model.SportMatch
import com.example.data.model.SystemGameConfig
import com.example.data.model.WalletRequest
import com.example.ui.components.formatCountdownPill
import com.example.ui.components.formatRemainingReopenCountdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AutoSettleAndPauseTest {

    @Test
    fun formatOneExpressKyay_formatsMyanmarHandicapAndGoalLines() {
        val homeHalf = KyayFormatter.formatOneExpressKyay(
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 1.92,
            goalOdds = 1.90
        )
        assertTrue(homeHalf.contains("1xBET: H-0.5 (1.92)"))
        assertTrue(homeHalf.contains("G 2.5 (1.90)"))

        val awayQuarter = KyayFormatter.formatOneExpressKyay(
            handicapLine = "Away -0.25",
            goalLine = "3",
            bodyOdds = 1.95,
            goalOdds = 1.88
        )
        assertTrue(awayQuarter.contains("1xBET: A 0+50 (1.95)"))
        assertTrue(awayQuarter.contains("G 3 (1.88)"))
    }

    @Test
    fun formatFiveFiveFiveKyay_formatsMyanmarKyayString() {
        val evenLine = KyayFormatter.formatFiveFiveFiveKyay(
            handicapLine = "Home -0",
            goalLine = "2.5/3",
            bodyOdds = 1.92,
            goalOdds = 1.90
        )
        assertTrue(evenLine.startsWith("555 Mix: H="))
        assertTrue(evenLine.contains("ဂိုး 2.5/3 (1.90)"))
    }

    @Test
    fun kyayFormatter_convertsAmericanAndEspnLiveOddsToDecimal() {
        assertEquals(1.91, KyayFormatter.americanOddsToDecimal(-110.0)!!, 0.01)
        assertEquals(2.50, KyayFormatter.americanOddsToDecimal(150.0)!!, 0.01)
        val (body, goal) = KyayFormatter.deriveRealOddsFromEspn(
            homeSpreadOdds = -115.0,
            awaySpreadOdds = -105.0,
            overOdds = -108.0,
            underOdds = -112.0
        )
        assertEquals(1.91, body, 0.03)
        assertEquals(1.91, goal, 0.03)
    }

    @Test
    fun autoSettleEngine_settlesOneExpressAndFiveFiveFiveOrders() {
        val match = SportMatch(
            id = "m1",
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 1.92,
            goalOdds = 1.90,
            status = "finished",
            homeScore = 2L,
            awayScore = 0L,
            boardSource = "one_express"
        )
        val matchesById = mapOf("m1" to match)

        val oneExpressWinOrder = BetOrder(
            id = "o1",
            orderType = "one_express",
            selections = listOf("Arsenal (-0.5)"),
            matchIds = listOf("m1"),
            pickKeys = listOf("home"),
            stakeKs = 10_000L,
            multiplier = 1.92,
            potentialPayoutKs = 19_200L,
            status = "accepted"
        )
        val winDecision = AutoSettleEngine.evaluate(oneExpressWinOrder, matchesById, emptyList())
        assertTrue(winDecision is AutoSettleDecision.Win)
        assertEquals(19_200L, (winDecision as AutoSettleDecision.Win).grossPayoutKs)

        val fiveFiveFiveLossOrder = BetOrder(
            id = "o2",
            orderType = "five_five_five",
            selections = listOf("Over (2.5)"),
            matchIds = listOf("m1"),
            pickKeys = listOf("over"),
            stakeKs = 10_000L,
            multiplier = 1.90,
            potentialPayoutKs = 19_000L,
            status = "pending"
        )
        val lossDecision = AutoSettleEngine.evaluate(fiveFiveFiveLossOrder, matchesById, emptyList())
        assertTrue(lossDecision is AutoSettleDecision.Loss)

        val match2 = SportMatch(
            id = "m2",
            homeTeam = "Liverpool",
            awayTeam = "Everton",
            handicapLine = "Home -1",
            goalLine = "2.5",
            bodyOdds = 1.90,
            goalOdds = 1.90,
            status = "finished",
            homeScore = 3L,
            awayScore = 1L,
            boardSource = "five_five_five"
        )
        val parlayMatchesById = mapOf("m1" to match, "m2" to match2)

        val oneExpressParlayWin = BetOrder(
            id = "o3",
            orderType = "one_express",
            selections = listOf("Arsenal (-0.5)", "Over (2.5)"),
            matchIds = listOf("m1", "m2"),
            pickKeys = listOf("home", "over"),
            stakeKs = 5_000L,
            multiplier = 3.648,
            potentialPayoutKs = 18_240L,
            status = "accepted"
        )
        val parlayWinDecision = AutoSettleEngine.evaluate(oneExpressParlayWin, parlayMatchesById, emptyList())
        assertTrue(parlayWinDecision is AutoSettleDecision.Win)
        assertEquals(18_240L, (parlayWinDecision as AutoSettleDecision.Win).grossPayoutKs)

        val fiveFiveFiveParlayLoss = BetOrder(
            id = "o4",
            orderType = "five_five_five",
            selections = listOf("Arsenal (-0.5)", "Under (2.5)"),
            matchIds = listOf("m1", "m2"),
            pickKeys = listOf("home", "under"),
            stakeKs = 5_000L,
            multiplier = 3.61,
            potentialPayoutKs = 18_050L,
            status = "accepted"
        )
        val parlayLossDecision = AutoSettleEngine.evaluate(fiveFiveFiveParlayLoss, parlayMatchesById, emptyList())
        assertTrue(parlayLossDecision is AutoSettleDecision.Loss)
    }

    @Test
    fun systemGameConfig_pauseAndScheduledAutoOpenLogic() {
        val now = 1_700_000_000_000L

        // Unpaused by default
        val defaultCfg = SystemGameConfig()
        assertFalse(defaultCfg.isFootballPausedNow(now))
        assertFalse(defaultCfg.isGamesPausedNow(now))

        // Manual indefinite pause (reopenAtMs == 0)
        val indefiniteCfg = SystemGameConfig(
            footballPaused = true,
            footballReopenAtMs = 0L,
            gamesPaused = true,
            gamesReopenAtMs = 0L
        )
        assertTrue(indefiniteCfg.isFootballPausedNow(now))
        assertTrue(indefiniteCfg.isGamesPausedNow(now))

        // Scheduled reopen in future -> still paused
        val futureReopenCfg = SystemGameConfig(
            footballPaused = true,
            footballReopenAtMs = now + 60_000L,
            gamesPaused = true,
            gamesReopenAtMs = now + 120_000L
        )
        assertTrue(futureReopenCfg.isFootballPausedNow(now))
        assertTrue(futureReopenCfg.isGamesPausedNow(now))

        // Scheduled reopen reached or passed -> auto-opens
        assertFalse(futureReopenCfg.isFootballPausedNow(now + 60_000L))
        assertFalse(futureReopenCfg.isFootballPausedNow(now + 90_000L))
        assertTrue(futureReopenCfg.isGamesPausedNow(now + 90_000L))
        assertFalse(futureReopenCfg.isGamesPausedNow(now + 120_000L))
    }

    @Test
    fun betOrderKickoffAndWalletReceiptDefaults() {
        val defaultOrder = BetOrder()
        assertEquals("", defaultOrder.matchKickoffText)
        assertEquals(0L, defaultOrder.matchKickoffMs)

        val kickoffOrder = BetOrder(
            matchKickoffMs = 1_700_003_600_000L,
            matchKickoffText = "2026-11-23 21:30"
        )
        assertEquals("2026-11-23 21:30", kickoffOrder.matchKickoffText)
        assertEquals(1_700_003_600_000L, kickoffOrder.matchKickoffMs)

        val defaultWalletReq = WalletRequest()
        assertEquals("", defaultWalletReq.receiptImageBase64)

        val receiptReq = WalletRequest(receiptImageBase64 = "base64sampledata")
        assertEquals("base64sampledata", receiptReq.receiptImageBase64)
    }

    @Test
    fun miniGameEngine_stealthHouseAdvantageTargetsExpectedWinRateAndNearMisses() {
        val allDice = buildList {
            for (d1 in 1..6) for (d2 in 1..6) for (d3 in 1..6) add(Triple(d1, d2, d3))
        }
        fun bigPayout(d1: Int, d2: Int, d3: Int): Long {
            val isTriple = d1 == d2 && d2 == d3
            val sum = d1 + d2 + d3
            return if (!isTriple && sum in 11..17) 1950L else 0L
        }

        val highStakeProb = MiniGameEngine.computeAdaptiveHouseWinProbability(
            baseWinPct = 78,
            stakeKs = 50_000L,
            recentCustomerRounds = listOf(MiniGameRound(payoutKs = 2000L))
        )
        assertTrue(highStakeProb >= 0.90)

        val rng = Random(42)
        var houseWins = 0
        var nearMisses = 0
        var losses = 0
        val trials = 400
        repeat(trials) {
            val (d1, d2, d3) = MiniGameEngine.selectDiceRoll(
                allCombos = allDice,
                quotaCombos = allDice,
                directive = "stealth_house",
                stealthHouseWinPct = 78,
                betOption = "BIG",
                exactNumber = 11,
                stakeKs = 5_000L,
                recentCustomerRounds = emptyList(),
                computePayout = ::bigPayout,
                random = rng
            )
            val payout = bigPayout(d1, d2, d3)
            if (payout == 0L) {
                houseWins++
                losses++
                if ((d1 + d2 + d3) in 9..10) nearMisses++
            }
        }
        val houseWinRate = houseWins.toDouble() / trials.toDouble()
        assertTrue("Expected house win rate near 78%, got $houseWinRate", houseWinRate in 0.68..0.88)
        assertTrue("Expected noticeable near-miss losses for stealth feel", nearMisses > losses / 2)

        val allAnimals = buildList {
            for (a in 0..5) for (b in 0..5) for (c in 0..5) add(Triple(a, b, c))
        }
        var animalHouseWins = 0
        repeat(trials) {
            val r = MiniGameEngine.selectSixAnimalsRoll(
                allCombos = allAnimals,
                quotaCombos = allAnimals,
                selectedAnimalIndex = 2,
                directive = "stealth_house",
                stealthHouseWinPct = 78,
                stakeKs = 5_000L,
                recentCustomerRounds = emptyList(),
                random = rng
            )
            val matches = listOf(r.first, r.second, r.third).count { it == 2 }
            if (matches == 0) animalHouseWins++
        }
        val animalHouseRate = animalHouseWins.toDouble() / trials.toDouble()
        assertTrue("Expected animal house win rate near 78%, got $animalHouseRate", animalHouseRate in 0.68..0.88)
    }

    @Test
    fun reopenCountdownFormatter_displaysClearHmsAndDays() {
        val now = 1_700_000_000_000L
        assertEquals("01:05:09", formatCountdownPill(now + 3_909_000L, now))
        assertEquals("1ရက် 00:00:05", formatCountdownPill(now + 86_405_000L, now))
        val full = formatRemainingReopenCountdown(now + 3_909_000L, now)
        assertTrue(full.contains("မြန်မာစံတော်ချိန်"))
        assertTrue(full.contains("01:05:09 ကျန်"))
    }

    @Test
    fun oneXBetUrlHelpers_andMarketOutcomeParser_workEndToEnd() {
        val defaultUrl = "https://1xlite-19808.pro/en/live"
        assertEquals(defaultUrl, com.example.data.network.FootballFeedService.normalizeOneXBetLiveUrl(defaultUrl))
        assertEquals("https://1xlite-19808.pro", com.example.data.network.FootballFeedService.extractOrigin(defaultUrl))
        assertEquals("en", com.example.data.network.FootballFeedService.extractLanguageCode(defaultUrl))
        assertEquals(
            "https://1xlite-99999.pro/my/live",
            com.example.data.network.FootballFeedService.normalizeOneXBetLiveUrl("http://1xlite-99999.pro/my/live")
        )
        assertEquals(
            "https://1xlite-99999.pro",
            com.example.data.network.FootballFeedService.extractOrigin("1xlite-99999.pro/my/live")
        )
        assertEquals(
            "my",
            com.example.data.network.FootballFeedService.extractLanguageCode("1xlite-99999.pro/my/live")
        )

        val asianParsed = KyayFormatter.parseOneXBetOutcomesToLines(
            listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 7, param = -0.5, coef = 1.95),
                KyayFormatter.OneXBetMarketOutcome(type = 8, param = 0.5, coef = 1.91),
                KyayFormatter.OneXBetMarketOutcome(type = 9, param = 2.75, coef = 1.88),
                KyayFormatter.OneXBetMarketOutcome(type = 10, param = 2.75, coef = 1.96)
            )
        )
        assertEquals("Home -0.5", asianParsed.handicapLine)
        assertEquals("2.5/3", asianParsed.goalLine)
        assertEquals(2.00, asianParsed.bodyOdds, 0.001)
        assertEquals(2.00, asianParsed.goalOdds, 0.001)

        val awayFavParsed = KyayFormatter.parseOneXBetOutcomesToLines(
            listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 7, param = 0.25, coef = 1.90),
                KyayFormatter.OneXBetMarketOutcome(type = 9, param = 2.5, coef = 1.91)
            )
        )
        assertEquals("Away -0.25", awayFavParsed.handicapLine)
        assertEquals("2.5", awayFavParsed.goalLine)
        assertEquals(2.00, awayFavParsed.bodyOdds, 0.001)
        assertEquals(2.00, awayFavParsed.goalOdds, 0.001)

        val moneylineFallback = KyayFormatter.parseOneXBetOutcomesToLines(
            listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 1, param = null, coef = 1.48),
                KyayFormatter.OneXBetMarketOutcome(type = 3, param = null, coef = 6.20)
            )
        )
        assertEquals("Home -1", moneylineFallback.handicapLine)
        assertEquals("2.5", moneylineFallback.goalLine)
        assertEquals(2.00, moneylineFallback.bodyOdds, 0.001)
        assertEquals(2.00, moneylineFallback.goalOdds, 0.001)

        val nowMs = 1_700_000_000_000L
        val openFix = com.example.data.network.FootballFeedService.buildOneXBetFixture(
            gameId = "55123",
            league = "UEFA Champions League",
            homeTeam = "Arsenal",
            awayTeam = "Inter",
            homeImgFile = "arsenal.png",
            awayImgFile = "inter.png",
            startEpochSec = (nowMs / 1000L) + 7200L,
            homeScore = 0L,
            awayScore = 0L,
            livePeriodClock = "",
            isFinished = false,
            isLiveFeed = false,
            outcomes = listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 7, param = -0.5, coef = 1.94),
                KyayFormatter.OneXBetMarketOutcome(type = 9, param = 2.5, coef = 1.90)
            ),
            origin = "https://1xlite-19808.pro",
            nowMs = nowMs
        )!!
        assertEquals("1xbet_55123", openFix.externalId)
        assertEquals("open", openFix.status)
        assertEquals("https://1xlite-19808.pro/sfiles/logo_teams/arsenal.png", openFix.homeLogoUrl)
        assertEquals("Home -0.5", openFix.handicapLine)
        assertEquals("2.5", openFix.goalLine)
        assertEquals(2.00, openFix.bodyOdds, 0.001)
        assertEquals(2.00, openFix.goalOdds, 0.001)

        val liveFix = com.example.data.network.FootballFeedService.buildOneXBetFixture(
            gameId = "55123",
            league = "UEFA Champions League",
            homeTeam = "Arsenal",
            awayTeam = "Inter",
            homeImgFile = "arsenal.png",
            awayImgFile = "inter.png",
            startEpochSec = (nowMs / 1000L) - 1800L,
            homeScore = 2L,
            awayScore = 1L,
            livePeriodClock = "64'",
            isFinished = false,
            isLiveFeed = true,
            outcomes = listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 7, param = -0.5, coef = 1.94),
                KyayFormatter.OneXBetMarketOutcome(type = 9, param = 2.5, coef = 1.90)
            ),
            origin = "https://1xlite-19808.pro",
            nowMs = nowMs
        )!!
        assertEquals("closed", liveFix.status)
        assertEquals("LIVE 64'", liveFix.liveClock)
        assertEquals(2L, liveFix.homeScore)
        assertEquals(1L, liveFix.awayScore)

        val settledMatch = SportMatch(
            id = "ext_oneexp_1xbet_55123",
            homeTeam = openFix.homeTeam,
            awayTeam = openFix.awayTeam,
            handicapLine = openFix.handicapLine,
            goalLine = openFix.goalLine,
            bodyOdds = openFix.bodyOdds,
            goalOdds = openFix.goalOdds,
            status = "finished",
            homeScore = 2L,
            awayScore = 1L,
            boardSource = "one_express"
        )
        val decision = AutoSettleEngine.evaluate(
            BetOrder(
                id = "ord_1x",
                orderType = "one_express",
                selections = listOf("Arsenal (-0.5)"),
                matchIds = listOf("ext_oneexp_1xbet_55123"),
                pickKeys = listOf("home"),
                stakeKs = 10_000L,
                multiplier = 2.00,
                potentialPayoutKs = 20_000L,
                status = "accepted"
            ),
            mapOf("ext_oneexp_1xbet_55123" to settledMatch),
            emptyList()
        )
        assertTrue(decision is AutoSettleDecision.Win)
        assertEquals(20_000L, (decision as AutoSettleDecision.Win).grossPayoutKs)
    }

    @Test
    fun myanmarTimeUtil_resolvesKickoffEpochAndBettabilityInYangonTimezone() {
        val cal = java.util.Calendar.getInstance(com.example.data.util.MyanmarTimeUtil.YANGON_TZ).apply {
            set(2026, java.util.Calendar.NOVEMBER, 25, 2, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val expectedNov25 = cal.timeInMillis

        val crossMidnightMatch = SportMatch(
            id = "ucl_1",
            kickoffLabel = "25 Nov 02:30 AM",
            matchDate = "2026-11-24",
            status = "open"
        )
        val resolvedMs = com.example.data.util.MyanmarTimeUtil.resolveMatchKickoffEpochMs(
            crossMidnightMatch,
            expectedNov25 - 7_200_000L
        )
        assertEquals(expectedNov25, resolvedMs)
        assertEquals(expectedNov25 + 135L * 60_000L, resolvedMs + 135L * 60_000L)

        // Open before kickoff -> bettable; at or after kickoff -> not bettable
        assertTrue(com.example.data.util.MyanmarTimeUtil.isMatchBettable(crossMidnightMatch, expectedNov25 - 60_000L))
        assertFalse(com.example.data.util.MyanmarTimeUtil.isMatchBettable(crossMidnightMatch, expectedNov25))
        assertFalse(com.example.data.util.MyanmarTimeUtil.isMatchBettable(crossMidnightMatch, expectedNov25 + 60_000L))
        assertFalse(
            com.example.data.util.MyanmarTimeUtil.isMatchBettable(
                crossMidnightMatch.copy(status = "closed"),
                expectedNov25 - 60_000L
            )
        )
        assertFalse(
            com.example.data.util.MyanmarTimeUtil.isMatchBettable(
                crossMidnightMatch.copy(liveClock = "12'"),
                expectedNov25 - 60_000L
            )
        )

        // Dec -> Jan year rollover
        val janCal = java.util.Calendar.getInstance(com.example.data.util.MyanmarTimeUtil.YANGON_TZ).apply {
            set(2027, java.util.Calendar.JANUARY, 1, 2, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val janMatch = SportMatch(
            id = "ny_1",
            kickoffLabel = "01 Jan 02:00 AM",
            matchDate = "2026-12-31",
            status = "open"
        )
        assertEquals(
            janCal.timeInMillis,
            com.example.data.util.MyanmarTimeUtil.resolveMatchKickoffEpochMs(janMatch, janCal.timeInMillis - 7_200_000L)
        )
    }

    @Test
    fun oneXBetFixture_setsKickoffEpochMsAndClosesStartedMatch() {
        val nowMs = 1_700_000_000_000L
        val pastStartSec = (nowMs / 1000L) - 300L
        val pastNonLiveFeedFix = com.example.data.network.FootballFeedService.buildOneXBetFixture(
            gameId = "99100",
            league = "AFC Champions League Elite",
            homeTeam = "Vissel Kobe",
            awayTeam = "Buriram United",
            homeImgFile = "",
            awayImgFile = "",
            startEpochSec = pastStartSec,
            homeScore = 0L,
            awayScore = 0L,
            livePeriodClock = "",
            isFinished = false,
            isLiveFeed = false,
            outcomes = emptyList(),
            origin = "https://1xlite-19808.pro",
            nowMs = nowMs
        )!!
        assertEquals(pastStartSec * 1000L, pastNonLiveFeedFix.kickoffEpochMs)
        assertEquals("closed", pastNonLiveFeedFix.status)
        assertEquals("LIVE", pastNonLiveFeedFix.liveClock)

        val futureStartSec = (nowMs / 1000L) + 7200L
        val futureFix = com.example.data.network.FootballFeedService.buildOneXBetFixture(
            gameId = "99101",
            league = "Thai League 1",
            homeTeam = "BG Pathum",
            awayTeam = "Muangthong",
            homeImgFile = "",
            awayImgFile = "",
            startEpochSec = futureStartSec,
            homeScore = 0L,
            awayScore = 0L,
            livePeriodClock = "",
            isFinished = false,
            isLiveFeed = false,
            outcomes = emptyList(),
            origin = "https://1xlite-19808.pro",
            nowMs = nowMs
        )!!
        assertEquals(futureStartSec * 1000L, futureFix.kickoffEpochMs)
        assertEquals("open", futureFix.status)
        assertEquals(
            com.example.data.util.MyanmarTimeUtil.formatKickoffLabel(futureStartSec * 1000L),
            futureFix.kickoffLabel
        )
        assertEquals(
            com.example.data.util.MyanmarTimeUtil.formatMatchDateIso(futureStartSec * 1000L),
            futureFix.matchDate
        )
    }

    @Test
    fun formatAsianMarketTag_formatsHandicapAndGoalLine() {
        assertEquals("AH H-0.5 • O/U 2.5", KyayFormatter.formatAsianMarketTag("Home -0.5", "2.5"))
        assertEquals("AH A-0.25 • O/U 2.5/3", KyayFormatter.formatAsianMarketTag("Away -0.25", "2.5/3"))
        assertEquals("AH 0 • O/U 2.5", KyayFormatter.formatAsianMarketTag("Home -0", "2.5"))
    }

    @Test
    fun oneXBet1x2AndOverUnder_formatsParsesAndAutoSettlesCorrectly() {
        assertEquals("3.38", KyayFormatter.formatOneXBetOdds(3.38))
        assertEquals("3.74", KyayFormatter.formatOneXBetOdds(3.74))
        assertEquals("1.975", KyayFormatter.formatOneXBetOdds(1.975))
        assertEquals("1.90", KyayFormatter.formatOneXBetOdds(1.9))

        val parsed = KyayFormatter.parseOneXBetOutcomesToLines(
            listOf(
                KyayFormatter.OneXBetMarketOutcome(type = 1, param = null, coef = 3.38),
                KyayFormatter.OneXBetMarketOutcome(type = 2, param = null, coef = 3.74),
                KyayFormatter.OneXBetMarketOutcome(type = 3, param = null, coef = 1.975),
                KyayFormatter.OneXBetMarketOutcome(type = 9, param = 2.5, coef = 1.85),
                KyayFormatter.OneXBetMarketOutcome(type = 10, param = 2.5, coef = 1.96)
            )
        )
        assertEquals(3.38, parsed.win1Odds, 0.001)
        assertEquals(3.74, parsed.drawOdds, 0.001)
        assertEquals(1.975, parsed.win2Odds, 0.001)
        assertEquals(1.85, parsed.overOdds, 0.001)
        assertEquals(1.96, parsed.underOdds, 0.001)

        val homeWinMatch = SportMatch(
            id = "1x_m1",
            homeTeam = "AC Taipei",
            awayTeam = "Hang Yuen",
            goalLine = "2.5",
            win1Odds = 3.38,
            drawOdds = 3.74,
            win2Odds = 1.975,
            overOdds = 1.85,
            underOdds = 1.96,
            status = "finished",
            homeScore = 2L,
            awayScore = 1L,
            boardSource = "one_express"
        )
        val drawMatch = homeWinMatch.copy(id = "1x_m2", homeScore = 1L, awayScore = 1L)
        val awayWinMatch = homeWinMatch.copy(id = "1x_m3", homeScore = 0L, awayScore = 2L)
        val matchMap = mapOf(
            "1x_m1" to homeWinMatch,
            "1x_m2" to drawMatch,
            "1x_m3" to awayWinMatch
        )

        val w1Win = AutoSettleEngine.evaluate(
            BetOrder(
                id = "1x_o1",
                orderType = "one_express",
                selections = listOf("AC Taipei • W1"),
                matchIds = listOf("1x_m1"),
                pickKeys = listOf("w1"),
                stakeKs = 10_000L,
                multiplier = 3.38,
                potentialPayoutKs = 33_800L,
                status = "accepted"
            ),
            matchMap,
            emptyList()
        )
        assertTrue(w1Win is AutoSettleDecision.Win)
        assertEquals(33_800L, (w1Win as AutoSettleDecision.Win).grossPayoutKs)

        val drawWin = AutoSettleEngine.evaluate(
            BetOrder(
                id = "1x_o2",
                orderType = "one_express",
                selections = listOf("AC Taipei vs Hang Yuen • သရေ"),
                matchIds = listOf("1x_m2"),
                pickKeys = listOf("draw"),
                stakeKs = 10_000L,
                multiplier = 3.74,
                potentialPayoutKs = 37_400L,
                status = "accepted"
            ),
            matchMap,
            emptyList()
        )
        assertTrue(drawWin is AutoSettleDecision.Win)
        assertEquals(37_400L, (drawWin as AutoSettleDecision.Win).grossPayoutKs)

        val w2Win = AutoSettleEngine.evaluate(
            BetOrder(
                id = "1x_o3",
                orderType = "one_express",
                selections = listOf("Hang Yuen • W2"),
                matchIds = listOf("1x_m3"),
                pickKeys = listOf("w2"),
                stakeKs = 10_000L,
                multiplier = 1.975,
                potentialPayoutKs = 19_750L,
                status = "accepted"
            ),
            matchMap,
            emptyList()
        )
        assertTrue(w2Win is AutoSettleDecision.Win)
        assertEquals(19_750L, (w2Win as AutoSettleDecision.Win).grossPayoutKs)

        val w1OnDrawLoss = AutoSettleEngine.evaluate(
            BetOrder(
                id = "1x_o4",
                orderType = "one_express",
                selections = listOf("AC Taipei • W1"),
                matchIds = listOf("1x_m2"),
                pickKeys = listOf("w1"),
                stakeKs = 10_000L,
                multiplier = 3.38,
                potentialPayoutKs = 33_800L,
                status = "accepted"
            ),
            matchMap,
            emptyList()
        )
        assertTrue(w1OnDrawLoss is AutoSettleDecision.Loss)

        val mixedParlayWin = AutoSettleEngine.evaluate(
            BetOrder(
                id = "1x_o5",
                orderType = "one_express",
                selections = listOf("AC Taipei • W1", "ဂိုးအောက် 2.5"),
                matchIds = listOf("1x_m1", "1x_m3"),
                pickKeys = listOf("w1", "under"),
                stakeKs = 1_000L,
                multiplier = 6.625,
                potentialPayoutKs = 6_625L,
                status = "accepted"
            ),
            matchMap,
            emptyList()
        )
        assertTrue(mixedParlayWin is AutoSettleDecision.Win)
        assertEquals(6_625L, (mixedParlayWin as AutoSettleDecision.Win).grossPayoutKs)
    }

    @Test
    fun matchSheetCsvCodec_roundTripsCsvAndExcelTsv() {
        val sample = listOf(
            SportMatch(
                id = "m_csv_1",
                league = "French Ligue 1",
                homeTeam = "Troyes",
                awayTeam = "Le Havre",
                kickoffLabel = "24 Nov 02:15",
                handicapLine = "Home -0.5",
                goalLine = "2.5",
                bodyOdds = 1.95,
                goalOdds = 1.90,
                win1Odds = 2.15,
                drawOdds = 3.30,
                win2Odds = 3.45,
                overOdds = 1.92,
                underOdds = 1.88,
                status = "finished",
                homeScore = 3L,
                awayScore = 1L,
                boardSource = "one_express",
                matchDate = "2026-11-24",
                oneExpressKyay = "Home (-0.5) • 2.5"
            )
        )
        val csv = MatchSheetCsvCodec.exportToCsv(sample)
        val parsedCsv = MatchSheetCsvCodec.parseCsvOrTsv(csv, defaultBoardSource = "standard")
        assertEquals(1, parsedCsv.size)
        assertEquals("French Ligue 1", parsedCsv[0].league)
        assertEquals("Troyes", parsedCsv[0].homeTeam)
        assertEquals("Le Havre", parsedCsv[0].awayTeam)
        assertEquals("finished", parsedCsv[0].status)
        assertEquals(3L, parsedCsv[0].homeScore)
        assertEquals(1L, parsedCsv[0].awayScore)
        assertEquals("one_express", parsedCsv[0].boardSource)
        assertEquals(2.15, parsedCsv[0].win1Odds ?: 0.0, 0.001)

        val tsv = "league\thomeTeam\tawayTeam\tscore\tstatus\nPremier League\tArsenal\tChelsea\t2-1\tft"
        val parsedTsv = MatchSheetCsvCodec.parseCsvOrTsv(tsv, defaultBoardSource = "five_five_five")
        assertEquals(1, parsedTsv.size)
        assertEquals("Arsenal", parsedTsv[0].homeTeam)
        assertEquals(2L, parsedTsv[0].homeScore)
        assertEquals(1L, parsedTsv[0].awayScore)
        assertEquals("finished", parsedTsv[0].status)
        assertEquals("five_five_five", parsedTsv[0].boardSource)
    }

    @Test
    fun miniGameEngine_multiPickSixAnimals_dragonTiger_andLuckyWheel() {
        // Multi-pick 6 animals payout: stake 1,000 x {0, 2}, roll has 0 twice and 2 once
        val payout = MiniGameEngine.computeSixAnimalsMultiPickPayout(
            roll = Triple(0, 0, 2),
            selectedAnimalIndices = setOf(0, 2),
            stakePerAnimalKs = 1000L,
            baseBonus = 1.0
        )
        // idx 0 matches twice -> 1000 + 1000*2 = 3000; idx 2 matches once -> 1000 + 1000*1 = 2000
        assertEquals(5000L, payout)

        val allCombos = buildList {
            for (a in 0..5) for (b in 0..5) for (c in 0..5) add(Triple(a, b, c))
        }
        val winRoll = MiniGameEngine.selectSixAnimalsRollMultiPick(
            allCombos = allCombos,
            quotaCombos = allCombos,
            selectedAnimalIndices = setOf(1, 3, 5),
            stakePerAnimalKs = 1000L,
            baseBonus = 1.0,
            directive = "force_win",
            stealthHouseWinPct = 75,
            recentCustomerRounds = emptyList()
        )
        assertTrue(
            MiniGameEngine.computeSixAnimalsMultiPickPayout(winRoll, setOf(1, 3, 5), 1000L, 1.0) > 3000L
        )

        val dtWin = MiniGameEngine.selectDragonTigerOutcome(
            pick = "DRAGON",
            directive = "force_win",
            stealthHouseWinPct = 75,
            stakeKs = 1000L,
            recentCustomerRounds = emptyList()
        )
        assertTrue(dtWin.dragonRank > dtWin.tigerRank)

        val segments = MiniGameEngine.buildLuckyWheelSegments(2.0)
        assertEquals(8, segments.size)
        val wheelWinIdx = MiniGameEngine.selectLuckyWheelSegmentIndex(
            segments = segments,
            directive = "force_win",
            stealthHouseWinPct = 75,
            stakeKs = 1000L,
            recentCustomerRounds = emptyList()
        )
        assertTrue(segments[wheelWinIdx].multiplier > 1.0)
    }

    @Test
    fun fuzzyTeamMatches_handlesCommonPrefixesAndSuffixes() {
        assertTrue(com.example.data.network.FootballFeedService.fuzzyTeamMatches("ESTAC Troyes", "Troyes"))
        assertTrue(com.example.data.network.FootballFeedService.fuzzyTeamMatches("Le Havre AC", "Le Havre"))
        assertFalse(com.example.data.network.FootballFeedService.fuzzyTeamMatches("Arsenal", "Chelsea"))
    }

    @Test
    fun matchSheetCsvCodec_myanmar16ColAtoPRoundTrip_supports1xBet555MixAndTypoHeaders() {
        val tsvAtoP = listOf(
            "\tအိမ်ရှင်ဂိုး\tဧည့်သည်ဂိုး\tလိဂ်\tအိမ်ရှင်အသင်း\tဧည့်သည်အသင်း\tကန်ချိန်\tဘော်ဒီကြေး\tဂိုးပေါင်း\tW1\tသရေ\tW2\tဂိုးပါ်\tဂိုးအောက်\tBody Odds\tGoal Odds",
            "1xBET\t2\t1\tPremier League\tArsenal\tChelsea\t21:30\tHome -0.5\t2.5\t1.92\t3.40\t4.10\t1.88\t1.95\t1.95\t1.90",
            "555 Mix\t0\t0\tLa Liga\tReal Madrid\tBarcelona\t02:30\tHome -1\t3.0\t2.05\t3.50\t3.60\t1.90\t1.90\t1.92\t1.92"
        ).joinToString("\n")

        val parsed = MatchSheetCsvCodec.parseCsvOrTsv(tsvAtoP, defaultBoardSource = "standard")
        assertEquals(2, parsed.size)

        assertEquals("one_express", parsed[0].boardSource)
        assertEquals(2L, parsed[0].homeScore)
        assertEquals(1L, parsed[0].awayScore)
        assertEquals("Premier League", parsed[0].league)
        assertEquals("Arsenal", parsed[0].homeTeam)
        assertEquals("Chelsea", parsed[0].awayTeam)
        assertEquals("21:30", parsed[0].kickoffLabel)
        assertEquals("Home -0.5", parsed[0].handicapLine)
        assertEquals("2.5", parsed[0].goalLine)
        assertEquals(1.92, parsed[0].win1Odds ?: 0.0, 0.001)
        assertEquals(3.40, parsed[0].drawOdds ?: 0.0, 0.001)
        assertEquals(4.10, parsed[0].win2Odds ?: 0.0, 0.001)
        assertEquals(1.88, parsed[0].overOdds ?: 0.0, 0.001)
        assertEquals(1.95, parsed[0].underOdds ?: 0.0, 0.001)
        assertEquals(1.95, parsed[0].bodyOdds, 0.001)
        assertEquals(1.90, parsed[0].goalOdds, 0.001)

        assertEquals("five_five_five", parsed[1].boardSource)
        assertEquals("Real Madrid", parsed[1].homeTeam)
        assertEquals("Barcelona", parsed[1].awayTeam)

        val exportedCsv = MatchSheetCsvCodec.exportToMyanmarSheetCsv(
            listOf(
                SportMatch(
                    id = "s1",
                    league = "Premier League",
                    homeTeam = "Arsenal",
                    awayTeam = "Chelsea",
                    kickoffLabel = "21:30",
                    handicapLine = "Home -0.5",
                    goalLine = "2.5",
                    bodyOdds = 1.95,
                    goalOdds = 1.90,
                    win1Odds = 1.92,
                    drawOdds = 3.40,
                    win2Odds = 4.10,
                    overOdds = 1.88,
                    underOdds = 1.95,
                    homeScore = 2L,
                    awayScore = 1L,
                    boardSource = "one_express"
                )
            )
        )
        assertTrue(exportedCsv.contains("1xBET"))
        assertTrue(exportedCsv.contains("ဂိုးပေါ်"))
        val reParsed = MatchSheetCsvCodec.parseCsvOrTsv(exportedCsv)
        assertEquals(1, reParsed.size)
        assertEquals("one_express", reParsed[0].boardSource)
        assertEquals(1.88, reParsed[0].overOdds ?: 0.0, 0.001)
        assertEquals(1.95, reParsed[0].bodyOdds, 0.001)
    }

    @Test
    fun adminPermissions_andLotteryAndUpdateDefaults_roundTripCleanly() {
        val perms = com.example.data.model.AdminPermissions(
            canApproveWallet = true,
            canManage2D3DRoom = true,
            canManageBoardSheet = true
        )
        val restored = com.example.data.model.AdminPermissions.fromMap(perms.toMap())
        assertTrue(restored.canApproveWallet)
        assertTrue(restored.canManage2D3DRoom)
        assertTrue(restored.canManageBoardSheet)
        assertFalse(restored.canManageOrders)

        val lotteryCfg = com.example.data.model.Lottery2D3DControlConfig()
        assertTrue(lotteryCfg.autoMode)
        assertTrue(lotteryCfg.presentPakokku.isNotBlank())
        assertTrue(lotteryCfg.presentAtakeCard.isNotBlank())

        val updateCfg = com.example.data.model.AppUpdateConfig()
        assertFalse(updateCfg.bannerTitle.contains("Htet Thu Ya", ignoreCase = true))
        assertFalse(updateCfg.bannerSubtitle.contains("Htet Thu Ya", ignoreCase = true))
        assertFalse(updateCfg.dialogTitle.contains("Htet Thu Ya", ignoreCase = true))
        assertTrue(updateCfg.installButtonLabel.isNotBlank())
        assertTrue(updateCfg.laterButtonLabel.isNotBlank())
    }

    @Test
    fun canonical42Leagues_andGoogleSheetEditUrlNormalization_workCorrectly() {
        val leagues = com.example.data.network.FootballFeedService.DEFAULT_LEAGUE_OPTIONS
        assertEquals(42, leagues.size)
        assertEquals("Turkey 1. Lig", leagues.first())
        assertEquals("Argentine Division 1", leagues.last())

        assertEquals(
            "English Premier League",
            com.example.data.network.FootballFeedService.canonicalLeagueName("Premier League")
        )
        assertEquals(
            "Italy Serie A",
            com.example.data.network.FootballFeedService.canonicalLeagueName("Italian Serie A")
        )
        assertEquals(
            "England Championship",
            com.example.data.network.FootballFeedService.canonicalLeagueName("EFL Championship")
        )
        assertTrue(
            com.example.data.network.FootballFeedService.leagueSortOrderIndex("Turkey 1. Lig") <
                com.example.data.network.FootballFeedService.leagueSortOrderIndex("English Premier League")
        )
        assertTrue(
            com.example.data.network.FootballFeedService.leagueSortOrderIndex("English Premier League") <
                com.example.data.network.FootballFeedService.leagueSortOrderIndex("Unknown Friendly Cup")
        )
        assertTrue(
            com.example.data.network.FootballFeedService.matchesAllowedLeague("Spanish La Liga", setOf("spanish la liga"))
        )
        assertFalse(
            com.example.data.network.FootballFeedService.matchesAllowedLeague("Spanish La Liga 2", setOf("spanish la liga"))
        )
        assertFalse(
            com.example.data.network.FootballFeedService.matchesAllowedLeague("German Bundesliga 2", setOf("german bundesliga"))
        )

        val csvUrl = "https://docs.google.com/spreadsheets/d/abc123XYZ/export?format=csv&gid=42"
        val editUrl = com.example.data.network.FootballFeedService.normalizeGoogleSheetEditUrl(csvUrl)
        assertEquals("https://docs.google.com/spreadsheets/d/abc123XYZ/edit#gid=42", editUrl)
        assertEquals(
            "https://docs.google.com/spreadsheets/d/abc123XYZ/export?format=csv&gid=42",
            com.example.data.network.FootballFeedService.normalizeGoogleSheetCsvUrl(editUrl)
        )
    }

    @Test
    fun autoSettleEngine_twoDSessionSplitAndDateIsolation() {
        val cal = java.util.Calendar.getInstance(com.example.data.util.MyanmarTimeUtil.YANGON_TZ).apply {
            set(2026, java.util.Calendar.NOVEMBER, 27, 12, 10, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val noonTodayMs = cal.timeInMillis
        val todayIso = com.example.data.util.MyanmarTimeUtil.todayIsoDate(noonTodayMs)
        val tomorrowIso = com.example.data.util.MyanmarTimeUtil.formatMatchDateIso(noonTodayMs + 86_400_000L)

        val liveStatus = com.example.data.model.Live2DStatus(
            twod = "42",
            morning1201 = "42",
            evening430 = "88"
        )
        val config = com.example.data.model.Lottery2D3DControlConfig(autoMode = true)

        val morningOrderToday = BetOrder(
            id = "2d_m_today",
            orderType = "two_d",
            drawRound = "2D နေ့လည် (12:01 PM) • $todayIso",
            selections = listOf("42 (1,000 Ks)"),
            stakeKs = 1_000L,
            multiplier = 80.0,
            potentialPayoutKs = 80_000L,
            status = "accepted"
        )
        val eveningOrderToday = BetOrder(
            id = "2d_e_today",
            orderType = "two_d",
            drawRound = "2D ညနေ (4:30 PM) • $todayIso",
            selections = listOf("88 (1,000 Ks)"),
            stakeKs = 1_000L,
            multiplier = 80.0,
            potentialPayoutKs = 80_000L,
            status = "accepted"
        )
        val morningOrderTomorrow = morningOrderToday.copy(
            id = "2d_m_tomorrow",
            drawRound = "2D နေ့လည် (12:01 PM) • $tomorrowIso"
        )

        // At 12:10 PM Yangon time: 12:01 PM settles, 4:30 PM does NOT settle yet, tomorrow does NOT settle
        val mDecision = AutoSettleEngine.evaluate(
            order = morningOrderToday,
            matchesById = emptyMap(),
            draws = emptyList(),
            live2DConfig = config,
            live2DStatus = liveStatus,
            nowMs = noonTodayMs
        )
        assertTrue(mDecision is AutoSettleDecision.Win)
        assertEquals(80_000L, (mDecision as AutoSettleDecision.Win).grossPayoutKs)

        val eDecisionBefore430 = AutoSettleEngine.evaluate(
            order = eveningOrderToday,
            matchesById = emptyMap(),
            draws = emptyList(),
            live2DConfig = config,
            live2DStatus = liveStatus,
            nowMs = noonTodayMs
        )
        assertEquals(AutoSettleDecision.NotReady, eDecisionBefore430)

        val tomorrowDecision = AutoSettleEngine.evaluate(
            order = morningOrderTomorrow,
            matchesById = emptyMap(),
            draws = emptyList(),
            live2DConfig = config,
            live2DStatus = liveStatus,
            nowMs = noonTodayMs
        )
        assertEquals(AutoSettleDecision.NotReady, tomorrowDecision)

        // At 16:35 PM Yangon time: 4:30 PM settles cleanly
        val after430Ms = noonTodayMs + (4 * 60 + 25) * 60_000L
        val eDecisionAfter430 = AutoSettleEngine.evaluate(
            order = eveningOrderToday,
            matchesById = emptyMap(),
            draws = emptyList(),
            live2DConfig = config,
            live2DStatus = liveStatus,
            nowMs = after430Ms
        )
        assertTrue(eDecisionAfter430 is AutoSettleDecision.Win)
        assertEquals(80_000L, (eDecisionAfter430 as AutoSettleDecision.Win).grossPayoutKs)
    }

    @Test
    fun systemGameConfig_perGameDisableAndTimerAutoReopen_andExactSearchIsolation() {
        val now = 1_700_000_000_000L
        assertEquals(10, SystemGameConfig.ALL_GAME_KEYS.size)
        assertTrue("one_express" in SystemGameConfig.ALL_GAME_KEYS)
        assertTrue("five_five_five" in SystemGameConfig.ALL_GAME_KEYS)

        val defaultCfg = SystemGameConfig()
        SystemGameConfig.ALL_GAME_KEYS.forEach { key ->
            assertTrue("Expected $key enabled by default", defaultCfg.isGameEnabled(key, now))
        }

        // Disabling ALL 10 games keeps every game disabled (fixes empty enabledGames bug)
        val allDisabledCfg = SystemGameConfig(
            enabledGames = emptyList(),
            disabledGames = SystemGameConfig.ALL_GAME_KEYS
        )
        SystemGameConfig.ALL_GAME_KEYS.forEach { key ->
            assertFalse("Expected $key disabled when all 10 disabled", allDisabledCfg.isGameEnabled(key, now))
        }

        // Timed disable on one_express and dice -> disabled before expiry, auto-reopens at expiry
        val timedCfg = SystemGameConfig(
            disabledGames = listOf("one_express", "dice"),
            perGameReopenAtMs = mapOf(
                "one_express" to now + 60_000L,
                "dice" to now + 120_000L
            )
        )
        assertFalse(timedCfg.isGameEnabled("one_express", now))
        assertFalse(timedCfg.isGameEnabled("dice", now))
        assertTrue(timedCfg.isGameEnabled("five_five_five", now))

        assertTrue(timedCfg.isGameEnabled("one_express", now + 60_000L))
        assertFalse(timedCfg.isGameEnabled("dice", now + 60_000L))
        assertTrue(timedCfg.isGameEnabled("dice", now + 120_000L))

        // Exact canonical league search must NOT bleed into Division 2 leagues
        assertTrue(
            com.example.data.network.FootballFeedService.matchesSearchQuery(
                rawLeague = "Spanish La Liga",
                homeTeam = "Real Madrid",
                awayTeam = "Barcelona",
                rawQuery = "Spanish La Liga"
            )
        )
        assertFalse(
            com.example.data.network.FootballFeedService.matchesSearchQuery(
                rawLeague = "Spanish La Liga 2",
                homeTeam = "Eibar",
                awayTeam = "Levante",
                rawQuery = "Spanish La Liga"
            )
        )
        assertFalse(
            com.example.data.network.FootballFeedService.matchesSearchQuery(
                rawLeague = "German Bundesliga 2",
                homeTeam = "HSV",
                awayTeam = "Schalke",
                rawQuery = "German Bundesliga"
            )
        )
        // Partial query still works for quick search
        assertTrue(
            com.example.data.network.FootballFeedService.matchesSearchQuery(
                rawLeague = "Turkey 1. Lig",
                homeTeam = "Eyupspor",
                awayTeam = "Kocaelispor",
                rawQuery = "Turkey"
            )
        )
    }

    @Test
    fun filterMatchesForBoard_respectsNoneSentinelAndManualMatches() {
        val ffs = com.example.data.network.FootballFeedService
        val feedPl = SportMatch(
            id = "ext_pl_1",
            externalId = "1xbet_1001",
            league = "English Premier League",
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            createdBy = "system_auto"
        )
        val feedTurkey = SportMatch(
            id = "ext_tr_1",
            externalId = "1xbet_1002",
            league = "Turkey 1. Lig",
            homeTeam = "Eyupspor",
            awayTeam = "Kocaelispor",
            createdBy = "system_auto"
        )
        val manualMatch = SportMatch(
            id = "manual_1",
            externalId = "",
            league = "Custom Cup",
            homeTeam = "Yangon Utd",
            awayTeam = "Shan Utd",
            createdBy = "admin_1"
        )
        val all = listOf(feedPl, feedTurkey, manualMatch)

        // When allowedLeagues is NO_LEAGUES_SENTINEL, only manual/sheet matches show; auto feed matches are hidden
        val noneFiltered = ffs.filterMatchesForBoard(all, listOf(ffs.NO_LEAGUES_SENTINEL))
        assertEquals(listOf("manual_1"), noneFiltered.map { it.id })

        // When only Turkey 1. Lig is enabled, Arsenal vs Chelsea (EPL) MUST NOT leak in
        val turkeyFiltered = ffs.filterMatchesForBoard(all, listOf("Turkey 1. Lig"))
        assertEquals(listOf("ext_tr_1", "manual_1"), turkeyFiltered.map { it.id })

        // resolveEffectiveAllowedLeagues keeps NO_LEAGUES_SENTINEL -> emptySet()
        assertTrue(ffs.hasNoLeaguesSentinel(listOf(ffs.NO_LEAGUES_SENTINEL)))
        assertTrue(ffs.resolveEffectiveAllowedLeagues(listOf(ffs.NO_LEAGUES_SENTINEL)).isEmpty())
    }

    @Test
    fun autoSettleEngine_parlaySettlesLossEarlyWhenOneLegLostWhileAnotherIsOpen() {
        val lostMatch = SportMatch(
            id = "m_lost",
            homeTeam = "Team A",
            awayTeam = "Team B",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 1.92,
            goalOdds = 1.90,
            status = "finished",
            homeScore = 0L,
            awayScore = 2L
        )
        val openMatch = SportMatch(
            id = "m_open",
            homeTeam = "Team C",
            awayTeam = "Team D",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 1.92,
            goalOdds = 1.90,
            status = "open",
            homeScore = 0L,
            awayScore = 0L
        )
        val order = BetOrder(
            id = "parlay_early_loss",
            orderType = "parlay",
            selections = listOf("Team A (-0.5)", "Team C (-0.5)"),
            matchIds = listOf("m_lost", "m_open"),
            pickKeys = listOf("home", "home"),
            stakeKs = 10_000L,
            multiplier = 3.68,
            potentialPayoutKs = 36_800L,
            status = "accepted"
        )
        val decision = AutoSettleEngine.evaluate(
            order = order,
            matchesById = mapOf("m_lost" to lostMatch, "m_open" to openMatch),
            draws = emptyList()
        )
        assertTrue(decision is AutoSettleDecision.Loss)
    }

    @Test
    fun footballFeedService_normalizeLiveClockText_deduplicatesTokens() {
        val ffs = com.example.data.network.FootballFeedService
        assertEquals("LIVE", ffs.normalizeLiveClockText("LIVE LIVE"))
        assertEquals("LIVE", ffs.normalizeLiveClockText("live   LIVE"))
        assertEquals("LIVE 45'", ffs.normalizeLiveClockText("45'"))
        assertEquals("LIVE 45'", ffs.normalizeLiveClockText("LIVE LIVE: 45'"))
    }

    @Test
    fun myanmarTimeUtil_isWithin30HourWindow_covers00ToNext06Mmt() {
        val mtu = com.example.data.util.MyanmarTimeUtil
        val window = mtu.yangonDay30HourWindow("2026-11-28")!!
        assertTrue(mtu.isWithin30HourWindow(window.first, "2026-11-28"))
        assertTrue(mtu.isWithin30HourWindow(window.first + 12 * 3_600_000L, "2026-11-28"))
        assertTrue(mtu.isWithin30HourWindow(window.second, "2026-11-28"))
        assertFalse(mtu.isWithin30HourWindow(window.first - 60_000L, "2026-11-28"))
        assertFalse(mtu.isWithin30HourWindow(window.second + 60_000L, "2026-11-28"))
    }

    @Test
    fun cashOutCalculator_evaluatesEligibleAndBlockedQuotes() {
        val nowMs = 1_750_000_000_000L
        val futureKickoffMs = nowMs + 3_600_000L
        val wonMatch = SportMatch(
            id = "m_won",
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 2.0,
            goalOdds = 1.9,
            status = "finished",
            homeScore = 2L,
            awayScore = 0L
        )
        val pendingFutureMatch = SportMatch(
            id = "m_future",
            homeTeam = "Barcelona",
            awayTeam = "Sevilla",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 1.95,
            goalOdds = 1.90,
            status = "open",
            kickoffEpochMs = futureKickoffMs
        )
        val order = BetOrder(
            id = "co_1",
            orderType = "parlay",
            selections = listOf("Arsenal (-0.5)", "Barcelona (-0.5)"),
            matchIds = listOf("m_won", "m_future"),
            pickKeys = listOf("home", "home"),
            stakeKs = 10_000L,
            multiplier = 3.9,
            potentialPayoutKs = 39_000L,
            status = "accepted"
        )
        val cfg = com.example.data.model.BettingConfig(cashOutEnabled = true, cashOutMarginPct = 10.0)
        val quote = com.example.data.betting.CashOutCalculator.evaluateQuote(
            order = order,
            matchesById = mapOf("m_won" to wonMatch, "m_future" to pendingFutureMatch),
            bettingConfig = cfg,
            nowMs = nowMs
        )
        assertTrue(quote.eligible)
        assertEquals(18_000L, quote.payoutKs)
        assertEquals(1, quote.wonLegCount)
        assertEquals(1, quote.pendingLegCount)

        val disabledQuote = com.example.data.betting.CashOutCalculator.evaluateQuote(
            order = order,
            matchesById = mapOf("m_won" to wonMatch, "m_future" to pendingFutureMatch),
            bettingConfig = cfg.copy(cashOutEnabled = false),
            nowMs = nowMs
        )
        assertFalse(disabledQuote.eligible)

        val liveStartedMatch = pendingFutureMatch.copy(kickoffEpochMs = nowMs - 60_000L)
        val blockedLiveQuote = com.example.data.betting.CashOutCalculator.evaluateQuote(
            order = order,
            matchesById = mapOf("m_won" to wonMatch, "m_future" to liveStartedMatch),
            bettingConfig = cfg,
            nowMs = nowMs
        )
        assertFalse(blockedLiveQuote.eligible)
    }

    @Test
    fun referralConfig_pointsForCompletedCount_progressesThroughThreeTiers() {
        val cfg = com.example.data.model.ReferralConfig(
            welcomeBonusPoints = 50L,
            tierPoints = listOf(100L, 150L, 250L),
            minDepositKs = 5_000L
        )
        assertEquals(100L, cfg.pointsForCompletedCount(0))
        assertEquals(100L, cfg.pointsForCompletedCount(3))
        assertEquals(150L, cfg.pointsForCompletedCount(4))
        assertEquals(150L, cfg.pointsForCompletedCount(9))
        assertEquals(250L, cfg.pointsForCompletedCount(10))
        assertEquals(250L, cfg.pointsForCompletedCount(25))
    }

    @Test
    fun googleSheetUrlNormalization_handlesEditAndPublishedLinks() {
        val ffs = com.example.data.network.FootballFeedService
        val editUrl = "https://docs.google.com/spreadsheets/d/1AbCDefGhIjKlMnOpQrStUvWxYz/edit?usp=sharing#gid=123"
        assertEquals(
            "https://docs.google.com/spreadsheets/d/1AbCDefGhIjKlMnOpQrStUvWxYz/export?format=csv&gid=123",
            ffs.normalizeGoogleSheetCsvUrl(editUrl)
        )
        assertEquals(
            "https://docs.google.com/spreadsheets/d/1AbCDefGhIjKlMnOpQrStUvWxYz/edit#gid=123",
            ffs.normalizeGoogleSheetEditUrl(editUrl)
        )

        val pubUrl = "https://docs.google.com/spreadsheets/d/e/2PACX-1vTestPublishedId123/pubhtml?gid=456&single=true"
        assertEquals(
            "https://docs.google.com/spreadsheets/d/e/2PACX-1vTestPublishedId123/pub?output=csv&gid=456&single=true",
            ffs.normalizeGoogleSheetCsvUrl(pubUrl)
        )
        assertEquals(
            "https://docs.google.com/spreadsheets/d/e/2PACX-1vTestPublishedId123/pubhtml?gid=456&single=true",
            ffs.normalizeGoogleSheetEditUrl(pubUrl)
        )
    }

    @Test
    fun matchSheetCsvCodec_parseBoardSource_neverReturnsInvalidAllFallback() {
        val codec = com.example.data.betting.MatchSheetCsvCodec
        assertEquals("standard", codec.parseBoardSource("", "all"))
        assertEquals("one_express", codec.parseBoardSource("1xBET", "all"))
        assertEquals("five_five_five", codec.parseBoardSource("555 Mix", "all"))
    }

    @Test
    fun boardConfig_effectiveCutoffAndOpenWindow_respectsAutoAndManualModes() {
        val autoCfg = com.example.data.model.BoardConfig()
        assertEquals("auto", autoCfg.betCutoffMode)
        assertEquals(5, autoCfg.effectiveCutoffMinutes())
        assertEquals(0, autoCfg.effectiveOpenHoursBefore())
        assertTrue(autoCfg.autoHideUntilOddsEdited)
        assertFalse(autoCfg.autoPublishOnOddsEdit)

        val manualCfg = com.example.data.model.BoardConfig(
            betCutoffMode = "manual",
            betCutoffMinutes = 30,
            betOpenHoursBefore = 12
        )
        assertEquals(30, manualCfg.effectiveCutoffMinutes())
        assertEquals(12, manualCfg.effectiveOpenHoursBefore())

        val clampedCfg = com.example.data.model.BoardConfig(
            betCutoffMode = "manual",
            betCutoffMinutes = 500,
            betOpenHoursBefore = 500
        )
        assertEquals(180, clampedCfg.effectiveCutoffMinutes())
        assertEquals(168, clampedCfg.effectiveOpenHoursBefore())
    }

    @Test
    fun matchBetWindowState_transitionsFromNotYetOpenToOpenToCutoffClosedToStartedAndFinished() {
        val kickoffMs = 1_800_000_000_000L
        val match = com.example.data.model.SportMatch(
            id = "m_window_1",
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            kickoffEpochMs = kickoffMs,
            status = "open",
            visibility = "public"
        )
        val cfg = com.example.data.model.BoardConfig(
            betCutoffMode = "manual",
            betCutoffMinutes = 30,
            betOpenHoursBefore = 12
        )

        // 15 hours before kickoff -> NOT_YET_OPEN (opens 12h before)
        val now15hBefore = kickoffMs - 15L * 3_600_000L
        assertEquals(
            com.example.data.util.MatchBetWindowState.NOT_YET_OPEN,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, now15hBefore, cfg)
        )
        assertFalse(com.example.data.util.MyanmarTimeUtil.isMatchBettable(match, now15hBefore, cfg))

        // 6 hours before kickoff -> OPEN
        val now6hBefore = kickoffMs - 6L * 3_600_000L
        assertEquals(
            com.example.data.util.MatchBetWindowState.OPEN,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, now6hBefore, cfg)
        )
        assertTrue(com.example.data.util.MyanmarTimeUtil.isMatchBettable(match, now6hBefore, cfg))

        // 20 minutes before kickoff -> CUTOFF_CLOSED (closes 30m before)
        val now20mBefore = kickoffMs - 20L * 60_000L
        assertEquals(
            com.example.data.util.MatchBetWindowState.CUTOFF_CLOSED,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, now20mBefore, cfg)
        )
        assertFalse(com.example.data.util.MyanmarTimeUtil.isMatchBettable(match, now20mBefore, cfg))

        // Auto mode (5m cutoff): 10m before kickoff is OPEN, 4m before kickoff is CUTOFF_CLOSED
        val autoCfg = com.example.data.model.BoardConfig(betCutoffMode = "auto")
        val now10mBefore = kickoffMs - 10L * 60_000L
        val now4mBefore = kickoffMs - 4L * 60_000L
        assertEquals(
            com.example.data.util.MatchBetWindowState.OPEN,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, now10mBefore, autoCfg)
        )
        assertEquals(
            com.example.data.util.MatchBetWindowState.CUTOFF_CLOSED,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, now4mBefore, autoCfg)
        )

        // At/after kickoff -> STARTED_OR_CLOSED
        assertEquals(
            com.example.data.util.MatchBetWindowState.STARTED_OR_CLOSED,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(match, kickoffMs + 1_000L, cfg)
        )

        // Finished match -> FINISHED
        val finished = match.copy(status = "finished")
        assertEquals(
            com.example.data.util.MatchBetWindowState.FINISHED,
            com.example.data.util.MyanmarTimeUtil.matchBetWindowState(finished, now6hBefore, cfg)
        )
    }

    @Test
    fun myanmarGoalKyay_formatsValidatesSettlesAndSimulatesAccurately() {
        // Formatting & Validation
        assertTrue(AutoSettleEngine.isValidKyayLine("3="))
        assertTrue(AutoSettleEngine.isValidKyayLine("3 +50"))
        assertTrue(AutoSettleEngine.isValidKyayLine("3+50"))
        assertTrue(AutoSettleEngine.isValidKyayLine("2-50"))
        assertTrue(AutoSettleEngine.isValidKyayLine("2.5"))
        assertFalse(AutoSettleEngine.isValidKyayLine("abc"))

        assertEquals("3=", KyayFormatter.formatGoalKyayCompact("3="))
        assertEquals("3=", KyayFormatter.formatGoalKyayCompact("3 ="))
        assertEquals("3 +50", KyayFormatter.formatGoalKyayCompact("3+50"))
        assertEquals("2 -50", KyayFormatter.formatGoalKyayCompact("2-50"))
        assertTrue(KyayFormatter.formatGoalLine("3=").contains("3="))
        assertTrue(KyayFormatter.formatGoalLine("3 +50").contains("50%"))

        // 3= on total 3 goals -> PushRefund; 4 goals Over -> Win
        val match3EqPush = SportMatch(
            id = "m_3eq_push",
            homeTeam = "TeamA",
            awayTeam = "TeamB",
            goalLine = "3=",
            goalOdds = 1.90,
            status = "finished",
            homeScore = 2L,
            awayScore = 1L
        )
        val pushDecision = AutoSettleEngine.evaluate(
            BetOrder(
                id = "o_3eq_push",
                orderType = "body_goal",
                selections = listOf("Over 3="),
                matchIds = listOf("m_3eq_push"),
                pickKeys = listOf("over"),
                stakeKs = 10_000L,
                multiplier = 1.90,
                potentialPayoutKs = 19_000L,
                status = "accepted"
            ),
            mapOf("m_3eq_push" to match3EqPush),
            emptyList()
        )
        assertTrue(pushDecision is AutoSettleDecision.PushRefund)

        val match3Plus50Exact = match3EqPush.copy(id = "m_3p50", goalLine = "3 +50")
        val overPartial = AutoSettleEngine.evaluate(
            BetOrder(
                id = "o_3p50_over",
                orderType = "body_goal",
                selections = listOf("Over 3 +50"),
                matchIds = listOf("m_3p50"),
                pickKeys = listOf("over"),
                stakeKs = 10_000L,
                multiplier = 1.90,
                potentialPayoutKs = 19_000L,
                status = "accepted"
            ),
            mapOf("m_3p50" to match3Plus50Exact),
            emptyList()
        )
        assertTrue(overPartial is AutoSettleDecision.Win)
        assertEquals(14_500L, (overPartial as AutoSettleDecision.Win).grossPayoutKs)

        val underPartial = AutoSettleEngine.evaluate(
            BetOrder(
                id = "o_3p50_under",
                orderType = "body_goal",
                selections = listOf("Under 3 +50"),
                matchIds = listOf("m_3p50"),
                pickKeys = listOf("under"),
                stakeKs = 10_000L,
                multiplier = 1.90,
                potentialPayoutKs = 19_000L,
                status = "accepted"
            ),
            mapOf("m_3p50" to match3Plus50Exact),
            emptyList()
        )
        assertTrue(underPartial is AutoSettleDecision.PartialReturn)
        assertEquals(5_000L, (underPartial as AutoSettleDecision.PartialReturn).returnKs)

        // 2-50 on 2 total goals: Over loses 50%, Under wins 50%
        val match2Minus50 = match3EqPush.copy(id = "m_2m50", goalLine = "2-50", homeScore = 1L, awayScore = 1L)
        val simUnder = AutoSettleEngine.simulateSingleBet(
            marketType = "goal",
            lineText = "2-50",
            pickSide = "under",
            odds = 1.90,
            stakeKs = 10_000L,
            homeScore = 1L,
            awayScore = 1L,
            bettingConfig = com.example.data.model.BettingConfig(winCommissionPercent = 5.0, winCommissionBasis = "profit")
        )
        assertEquals(com.example.data.betting.LegOutcome.HALF_WON, simUnder.legOutcome)
        assertEquals(14_500L, simUnder.grossReturnKs)
        // Profit = 4,500 * 5% = 225 Ks -> Net = 14,275 Ks
        assertEquals(225L, simUnder.commissionKs)
        assertEquals(14_275L, simUnder.netReturnKs)

        val simOverLoss = AutoSettleEngine.simulateSingleBet(
            marketType = "goal",
            lineText = match2Minus50.goalLine,
            pickSide = "over",
            odds = 1.90,
            stakeKs = 10_000L,
            homeScore = 1L,
            awayScore = 1L
        )
        assertEquals(com.example.data.betting.LegOutcome.HALF_LOST, simOverLoss.legOutcome)
        assertEquals(5_000L, simOverLoss.netReturnKs)

        // Parlay simulator with payout commission basis & per-leg override
        val parlayCfg = com.example.data.model.BettingConfig(
            winCommissionPercent = 3.0,
            winCommissionBasis = "payout",
            parlayCommissionByLegs = mapOf("2" to 5.0)
        )
        val simParlay = AutoSettleEngine.simulateParlayBet(
            legs = listOf(
                com.example.data.betting.ParlaySimLegInput("goal", "3=", "over", 1.90, 3L, 1L),
                com.example.data.betting.ParlaySimLegInput("body", "Home -0+50", "home", 1.90, 1L, 0L)
            ),
            stakeKs = 10_000L,
            bettingConfig = parlayCfg
        )
        assertEquals(com.example.data.betting.LegOutcome.WON, simParlay.legOutcome)
        assertEquals(36_100L, simParlay.grossReturnKs)
        assertEquals(1_805L, simParlay.commissionKs)
        assertEquals(34_295L, simParlay.netReturnKs)
    }

    @Test
    fun sortMatchesForBoardDisplay_prioritizesOpenUpcomingAheadOfFinishedFt() {
        val nowMs = 1_800_000_000_000L
        val finishedOld = SportMatch(
            id = "ft_1",
            status = "finished",
            liveClock = "FT",
            kickoffEpochMs = nowMs - 7_200_000L
        )
        val openLater = SportMatch(
            id = "open_2",
            status = "open",
            visibility = "public",
            kickoffEpochMs = nowMs + 7_200_000L
        )
        val openSooner = SportMatch(
            id = "open_1",
            status = "open",
            visibility = "public",
            kickoffEpochMs = nowMs + 3_600_000L
        )
        val hiddenDraft = SportMatch(
            id = "draft_1",
            status = "open",
            visibility = "hidden",
            kickoffEpochMs = nowMs + 1_800_000L
        )
        val sorted = com.example.data.util.MyanmarTimeUtil.sortMatchesForBoardDisplay(
            listOf(finishedOld, openLater, hiddenDraft, openSooner),
            nowMs
        )
        assertEquals(listOf("open_1", "open_2", "draft_1", "ft_1"), sorted.map { it.id })
    }

    @Test
    fun myanmarKyayAndParlayMultiplierSystem_calculatesAndSettlesWithoutDoubleCommission() {
        val cfg = com.example.data.model.BettingConfig(
            winCommissionPercent = 5.0,
            winCommissionBasis = "profit",
            parlayMultiplierByLegs = com.example.data.model.BettingConfig.myanmarStandardTwentyPctMultipliers()
        )

        // Single body/goal bet with 5% profit commission: 2.0x gross -> 1.95x net -> 10,000 => 19,500; 1,000 => 1,950
        val (sGross, sNet) = cfg.resolveNetSlipMultipliers("body_goal", listOf("home" to 1.90))
        assertEquals(2.0, sGross, 0.001)
        assertEquals(1.95, sNet, 0.001)
        assertEquals(19_500L, cfg.computeNetPayoutKs(10_000L, sNet, isParlay = false))
        assertEquals(1_950L, cfg.computeNetPayoutKs(1_000L, sNet, isParlay = false))
        assertEquals("1.95 ဆ", com.example.data.model.BettingConfig.formatMultiplierLabel(sNet))

        // 3-leg Parlay: 6.4x -> 500 Ks => 3,200 Ks
        val (p3Gross, p3Net) = cfg.resolveNetSlipMultipliers(
            "parlay",
            listOf("home" to 1.90, "away" to 1.90, "over" to 1.90)
        )
        assertEquals(8.0, p3Gross, 0.001)
        assertEquals(6.4, p3Net, 0.001)
        assertEquals(3_200L, cfg.computeNetPayoutKs(500L, p3Net, isParlay = true))
        assertEquals("6.4 ဆ", com.example.data.model.BettingConfig.formatMultiplierLabel(p3Net))

        // 7-leg Parlay: 102.4x -> 500 Ks => 51,200 Ks
        val (_, p7Net) = cfg.resolveNetSlipMultipliers(
            "parlay",
            List(7) { "home" to 2.0 }
        )
        assertEquals(102.4, p7Net, 0.001)
        assertEquals(51_200L, cfg.computeNetPayoutKs(500L, p7Net, isParlay = true))

        // AutoSettleEngine respects netPayoutLocked (no double deduction on full win)
        val m1 = SportMatch(
            id = "m_win1",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 2.0,
            goalOdds = 2.0,
            status = "finished",
            homeScore = 2L,
            awayScore = 0L
        )
        val m2 = SportMatch(
            id = "m_win2",
            handicapLine = "Home -0.5",
            goalLine = "2.5",
            bodyOdds = 2.0,
            goalOdds = 2.0,
            status = "finished",
            homeScore = 1L,
            awayScore = 0L
        )
        val m3Push = SportMatch(
            id = "m_push3",
            handicapLine = "Home -1",
            goalLine = "3=",
            bodyOdds = 2.0,
            goalOdds = 2.0,
            status = "finished",
            homeScore = 2L,
            awayScore = 1L
        )
        val matchMap = mapOf("m_win1" to m1, "m_win2" to m2, "m_push3" to m3Push)

        val lockedSingleOrder = BetOrder(
            id = "ord_locked_single",
            orderType = "body_goal",
            selections = listOf("TeamA (-0.5) vs TeamB"),
            matchIds = listOf("m_win1"),
            pickKeys = listOf("home"),
            stakeKs = 10_000L,
            multiplier = 1.95,
            grossMultiplier = 2.0,
            potentialPayoutKs = 19_500L,
            netPayoutLocked = true,
            status = "accepted"
        )
        val singleRes = AutoSettleEngine.evaluate(lockedSingleOrder, matchMap, emptyList(), bettingConfig = cfg)
        assertTrue(singleRes is AutoSettleDecision.Win)
        assertEquals(19_500L, (singleRes as AutoSettleDecision.Win).grossPayoutKs)
        assertTrue(singleRes.isNetPayout)

        // 3-leg parlay where leg 3 pushes -> active 2-leg net multiplier (3.2x -> 500 * 3.2 = 1,600)
        val lockedParlayWithPush = BetOrder(
            id = "ord_locked_parlay_push",
            orderType = "parlay",
            selections = listOf("TeamA (-0.5)", "TeamC (-0.5)", "Over 3="),
            matchIds = listOf("m_win1", "m_win2", "m_push3"),
            pickKeys = listOf("home", "home", "over"),
            stakeKs = 500L,
            multiplier = 6.4,
            grossMultiplier = 8.0,
            potentialPayoutKs = 3_200L,
            netPayoutLocked = true,
            status = "accepted"
        )
        val parlayPushRes = AutoSettleEngine.evaluate(lockedParlayWithPush, matchMap, emptyList(), bettingConfig = cfg)
        assertTrue(parlayPushRes is AutoSettleDecision.Win)
        assertEquals(1_600L, (parlayPushRes as AutoSettleDecision.Win).grossPayoutKs)
        assertTrue(parlayPushRes.isNetPayout)
    }

    @Test
    fun myanmarPostMidnightSlateDate_includesNextDay00To06MmtAndExcludesLaterMatches() {
        val mtu = com.example.data.util.MyanmarTimeUtil
        val window = mtu.yangonDay30HourWindow("2026-12-03")!!

        val earlyDec3 = SportMatch(
            id = "dec3_early",
            homeTeam = "Newcastle",
            awayTeam = "Man Utd",
            kickoffLabel = "03 Dec 02:45 AM",
            matchDate = "2026-12-03",
            kickoffEpochMs = window.first + 2L * 3_600_000L + 45L * 60_000L
        )
        val postMidnightDec4 = SportMatch(
            id = "dec4_0245",
            homeTeam = "Arsenal",
            awayTeam = "Chelsea",
            kickoffLabel = "04 Dec 02:45 AM",
            matchDate = "2026-12-04",
            kickoffEpochMs = window.first + 26L * 3_600_000L + 45L * 60_000L
        )
        val postMidnightNoEpoch = SportMatch(
            id = "dec4_label_only",
            homeTeam = "Liverpool",
            awayTeam = "Everton",
            kickoffLabel = "04 Dec 01:30 AM",
            matchDate = "2026-12-04",
            kickoffEpochMs = 0L
        )
        val dec4Morning0700 = SportMatch(
            id = "dec4_0700",
            homeTeam = "Boca",
            awayTeam = "River",
            kickoffLabel = "04 Dec 07:00 AM",
            matchDate = "2026-12-04",
            kickoffEpochMs = window.first + 31L * 3_600_000L
        )
        val dec5Match = SportMatch(
            id = "dec5",
            homeTeam = "Cottbus",
            awayTeam = "Osnabruck",
            kickoffLabel = "05 Dec 06:00 PM",
            matchDate = "2026-12-05",
            kickoffEpochMs = window.first + 66L * 3_600_000L
        )

        assertTrue(mtu.isMatchInSlateDate(earlyDec3, "2026-12-03"))
        assertTrue(mtu.isMatchInSlateDate(postMidnightDec4, "2026-12-03"))
        assertTrue(mtu.isMatchInSlateDate(postMidnightNoEpoch, "2026-12-03", nowMs = window.first))
        assertFalse(mtu.isMatchInSlateDate(dec4Morning0700, "2026-12-03"))
        assertFalse(mtu.isMatchInSlateDate(dec5Match, "2026-12-03"))
        assertTrue(mtu.isMatchInAnySlateDate(postMidnightDec4, listOf("2026-12-03", "2026-12-05")))
    }

    @Test
    fun footballFeedTeamAliases_matchCommonAbbreviationsAndAvoidFalsePositives() {
        val ffs = com.example.data.network.FootballFeedService
        assertTrue(ffs.fuzzyTeamMatches("Man Utd", "Manchester United"))
        assertTrue(ffs.fuzzyTeamMatches("Newcastle", "Newcastle United"))
        assertTrue(ffs.fuzzyTeamMatches("Man City", "Manchester City"))
        assertTrue(ffs.fuzzyTeamMatches("Spurs", "Tottenham Hotspur"))
        assertTrue(ffs.fuzzyTeamMatches("Wolves", "Wolverhampton Wanderers"))
        assertTrue(ffs.fuzzyTeamMatches("PSG", "Paris Saint-Germain"))
        assertTrue(ffs.fuzzyTeamMatches("Atlético Madrid", "Atletico Madrid"))
        assertEquals("Manchester United", ffs.canonicalSearchTeamName("Man Utd"))

        assertFalse(ffs.fuzzyTeamMatches("Man Utd", "Man City"))
        assertFalse(ffs.fuzzyTeamMatches("Man Utd", "Leeds United"))
        assertFalse(ffs.fuzzyTeamMatches("AC Milan", "Inter Milan"))
        assertFalse(ffs.fuzzyTeamMatches("Newcastle United", "Manchester United"))

        val cleaned = KyayFormatter.formatHandicap(
            SportMatch(homeTeam = "Cottbus", awayTeam = "Osnabruck", handicapLine = "Home --95")
        )
        assertTrue(cleaned.homeBadge.contains("-95"))
        assertFalse(cleaned.homeBadge.contains("--95"))
    }
}
