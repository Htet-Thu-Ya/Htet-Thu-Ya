package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BettingConfig
import com.example.data.model.BoardConfig
import com.example.data.model.H2HMatchSummary
import com.example.data.model.Lottery2D3DControlConfig
import com.example.data.model.LotteryDraw
import com.example.data.model.SportMatch
import com.example.data.model.SystemGameConfig
import com.example.data.model.UiState
import com.example.data.network.FootballFeedService
import com.example.data.util.MatchBetWindowState
import com.example.data.util.MyanmarTimeUtil
import com.example.ui.components.BetConfirmationTableDialog
import com.example.ui.components.BoardGreenAccent
import com.example.ui.components.BoardMatchInfoDialog
import com.example.ui.components.BoardTopBarBg
import com.example.ui.components.H2HMatchAnalysisDialog
import com.example.ui.components.HideBarSectionHeader
import com.example.ui.components.LeagueHideBarHeader
import com.example.ui.components.LeagueQuickSearchSuggestionsRow
import com.example.ui.components.MatchPick
import com.example.ui.components.PauseStatusBannerCard
import com.example.ui.components.ScreenshotMatchRowCard
import com.example.ui.components.SportsBetBottomBar
import com.example.ui.components.SportsLeagueFilterDialog
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.buildBetConfirmLegItems
import com.example.ui.components.buildOrderKickoffSummaryText
import com.example.ui.components.formatKs
import com.example.ui.components.parseMatchKickoffEpochMs
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchBg
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PearlCardBorder
import com.example.ui.theme.PitchEmeraldDark
import kotlinx.coroutines.delay
import kotlin.math.roundToLong



@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SportsOrderScreen(
    isParlay: Boolean,
    matchesState: UiState<List<SportMatch>>,
    balanceKs: Long,
    systemGameConfig: SystemGameConfig = SystemGameConfig(),
    boardConfig: BoardConfig = BoardConfig(),
    bettingConfig: BettingConfig = BettingConfig(),
    h2hSummaryState: UiState<H2HMatchSummary>? = null,
    onFetchH2H: (SportMatch) -> Unit = {},
    onClearH2H: () -> Unit = {},
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitOrder: (
        orderType: String,
        selections: List<String>,
        matchIds: List<String>,
        pickKeys: List<String>,
        drawRound: String,
        stakeKs: Long,
        multiplier: Double,
        matchKickoffMs: Long,
        scanAtMs: Long,
        matchKickoffText: String
    ) -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val gameKey = if (isParlay) "parlay" else "body_goal"
    val isIndividuallyDisabled = !systemGameConfig.isGameEnabled(gameKey, nowMs)
    val isFootballPaused = systemGameConfig.maintenanceMode ||
        systemGameConfig.isFootballPausedNow(nowMs) ||
        isIndividuallyDisabled

    val selectedPicks = remember { mutableStateMapOf<String, MatchPick>() }
    var stakeInput by remember { mutableStateOf("1000") }
    var selectedLeaguesFilter by remember { mutableStateOf<Set<String>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(showSearchBar) {
        if (showSearchBar) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    val adminActiveDates = remember(boardConfig.activeMatchDates, boardConfig.activeMatchDateFilter) {
        val multi = boardConfig.activeMatchDates
            .map { it.trim() }
            .filter { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
            .distinct()
        when {
            multi.isNotEmpty() -> multi
            boardConfig.activeMatchDateFilter.trim().matches(Regex("""\d{4}-\d{2}-\d{2}""")) ->
                listOf(boardConfig.activeMatchDateFilter.trim())
            else -> emptyList()
        }
    }
    var showLeagueFilterDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var infoMatch by remember { mutableStateOf<SportMatch?>(null) }
    var h2hMatch by remember { mutableStateOf<SportMatch?>(null) }
    var showSportsTable by remember { mutableStateOf(true) }
    val expandedLeagues = remember { mutableStateMapOf<String, Boolean>() }
    val timeBucket = nowMs / 10_000L
    LaunchedEffect(selectedPicks.size) {
        if (selectedPicks.isEmpty()) showConfirmDialog = false
    }

    val openMatches = remember(
        matchesState,
        boardConfig.allowedLeagues,
        boardConfig.betCutoffMode,
        boardConfig.betCutoffMinutes,
        boardConfig.betOpenHoursBefore,
        adminActiveDates,
        timeBucket
    ) {
        val allOpen = when (matchesState) {
            is UiState.Success -> matchesState.data.filter { m ->
                val st = MyanmarTimeUtil.matchBetWindowState(m, nowMs, boardConfig)
                val boardOk = (m.boardSource.isBlank() || m.boardSource == "standard") &&
                    m.visibility == "public" &&
                    (st == MatchBetWindowState.OPEN || st == MatchBetWindowState.CUTOFF_CLOSED)
                if (!boardOk) return@filter false
                if (adminActiveDates.isEmpty()) true
                else {
                    val kickoff = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, nowMs)
                    m.matchDate in adminActiveDates ||
                        adminActiveDates.any { d -> MyanmarTimeUtil.isWithin30HourWindow(kickoff, d) }
                }
            }
            else -> emptyList()
        }
        FootballFeedService.filterMatchesForBoard(allOpen, boardConfig.allowedLeagues)
    }

    LaunchedEffect(openMatches, timeBucket, boardConfig) {
        val validBettableIds = openMatches
            .filter { MyanmarTimeUtil.isMatchBettable(it, nowMs, boardConfig) }
            .map { it.id }
            .toSet()
        val staleKeys = selectedPicks.keys.filter { it !in validBettableIds }
        staleKeys.forEach { selectedPicks.remove(it) }
    }

    val availableLeagues = remember(openMatches) {
        openMatches.map { FootballFeedService.canonicalLeagueName(it.league) }
            .distinct()
            .sortedWith(compareBy({ FootballFeedService.leagueSortOrderIndex(it) }, { it }))
    }

    val leagueMatchCounts = remember(openMatches) {
        openMatches
            .groupingBy { FootballFeedService.canonicalLeagueName(it.league) }
            .eachCount()
    }

    val filteredMatches = remember(openMatches, selectedLeaguesFilter, searchQuery) {
        val q = searchQuery.trim()
        val filterSet = selectedLeaguesFilter
        val filterLower = filterSet?.map { it.trim().lowercase(java.util.Locale.US) }?.toSet()
        openMatches.filter { m ->
            val leagueOk = q.isNotBlank() ||
                filterLower == null ||
                (filterLower.isNotEmpty() && FootballFeedService.matchesAllowedLeague(m.league, filterLower))
            val searchOk = q.isBlank() || FootballFeedService.matchesSearchQuery(m.league, m.homeTeam, m.awayTeam, q)
            leagueOk && searchOk
        }
    }

    val groupedByLeague = remember(filteredMatches, timeBucket) {
        MyanmarTimeUtil.sortMatchesForBoardDisplay(filteredMatches, nowMs)
            .groupBy { FootballFeedService.canonicalLeagueName(it.league) }
            .toSortedMap(compareBy({ FootballFeedService.leagueSortOrderIndex(it) }, { it }))
    }

    val combinedMultiplier = remember(
        selectedPicks.values.toList(),
        isParlay,
        bettingConfig.winCommissionPercent,
        bettingConfig.winCommissionBasis,
        bettingConfig.parlayCommissionByLegs,
        bettingConfig.parlayMultiplierByLegs
    ) {
        val picksList = selectedPicks.values.map { it.pickKey to it.odds }
        bettingConfig.resolveNetSlipMultipliers(if (isParlay) "parlay" else "body_goal", picksList).second
    }

    val parsedStake = stakeInput.toLongOrNull() ?: 0L
    val potentialGross = if (selectedPicks.isEmpty()) 0L else bettingConfig.computeNetPayoutKs(parsedStake, combinedMultiplier, isParlay)
    val potentialProfit = (potentialGross - parsedStake).coerceAtLeast(0L)
    val earliestKickoffMs = remember(selectedPicks.keys.toList(), openMatches) {
        val pickedIds = selectedPicks.keys
        openMatches.filter { it.id in pickedIds }
            .map { parseMatchKickoffEpochMs(it) }
            .filter { it > 0L }
            .minOrNull() ?: 0L
    }
    val scheduledScanAtMs = remember(earliestKickoffMs) {
        if (earliestKickoffMs > 0L) earliestKickoffMs + (135L * 60_000L) else 0L
    }
    val hasExpiredPick = selectedPicks.keys.any { pickId ->
        val m = openMatches.firstOrNull { it.id == pickId }
        m == null || !MyanmarTimeUtil.isMatchBettable(m, nowMs, boardConfig)
    }
    val minSelections = if (isParlay) bettingConfig.minParlayLegs.coerceIn(2, 12) else 1
    val maxSelections = if (isParlay) bettingConfig.maxParlayLegs.coerceIn(minSelections, 20) else 1
    val minAllowedStake = if (isParlay) {
        maxOf(systemGameConfig.minStakeKs, bettingConfig.minParlayStakeKs).coerceAtLeast(100L)
    } else {
        systemGameConfig.minStakeKs.coerceAtLeast(100L)
    }
    val maxAllowedStake = if (isParlay) {
        minOf(systemGameConfig.maxStakeKs, bettingConfig.maxParlayStakeKs).coerceAtLeast(minAllowedStake)
    } else {
        systemGameConfig.maxStakeKs.coerceAtLeast(minAllowedStake)
    }
    val payoutWithinCap = !isParlay || bettingConfig.maxParlayPayoutKs <= 0L || potentialGross <= bettingConfig.maxParlayPayoutKs
    val canSubmit = !busy &&
        !isFootballPaused &&
        !hasExpiredPick &&
        selectedPicks.size in minSelections..maxSelections &&
        parsedStake in minAllowedStake..maxAllowedStake &&
        payoutWithinCap &&
        parsedStake <= balanceKs

    Scaffold(
        containerColor = Color(0xFFEBEFED),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isParlay) "မောင်း" else "ဘော်ဒီ/ဂိုးပေါင်း",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    val activeFilter = selectedLeaguesFilter
                    if (activeFilter != null) {
                        Surface(
                            color = BoardGreenAccent.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clickable { selectedLeaguesFilter = null }
                        ) {
                            Text(
                                text = if (activeFilter.size == 1) "${activeFilter.first().take(14)} ×" else "${activeFilter.size} လိဂ် ×",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("sports_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search teams or leagues",
                            tint = if (searchQuery.isNotBlank()) ChampionshipGold else Color.White
                        )
                    }
                    IconButton(
                        onClick = { showLeagueFilterDialog = true },
                        modifier = Modifier.testTag("league_filter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "League Filter",
                            tint = if (selectedLeaguesFilter != null) ChampionshipGold else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BoardTopBarBg,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            SportsBetBottomBar(
                isParlay = isParlay,
                selectedCount = selectedPicks.size,
                combinedMultiplier = combinedMultiplier,
                balanceKs = balanceKs,
                potentialProfit = potentialProfit,
                parsedStake = parsedStake,
                earliestKickoffMs = earliestKickoffMs,
                scheduledScanAtMs = scheduledScanAtMs,
                stakeInput = stakeInput,
                onStakeChange = { stakeInput = it },
                canSubmit = canSubmit,
                busy = busy,
                nowMs = nowMs,
                onSubmit = {
                    if (selectedPicks.isNotEmpty()) {
                        showConfirmDialog = true
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (matchesState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BoardGreenAccent)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(matchesState.message, color = Color(0xFFB91C1C))
                    }
                }
                is UiState.Success -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showSearchBar) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 620.dp)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("အသင်း / လိဂ် ရှာရန်...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotBlank()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedTextColor = InkDark,
                                        unfocusedTextColor = InkDark
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                        .testTag("sports_team_search_input")
                                )
                                if (searchQuery.isNotBlank()) {
                                    LeagueQuickSearchSuggestionsRow(
                                        query = searchQuery,
                                        leagueMatchCounts = leagueMatchCounts,
                                        accentColor = PitchEmeraldDark,
                                        onPickLeague = { pickedLeague ->
                                            selectedLeaguesFilter = setOf(pickedLeague)
                                            expandedLeagues[pickedLeague] = true
                                            searchQuery = ""
                                            showSearchBar = false
                                        }
                                    )
                                }
                            }
                        }
                        if (isFootballPaused) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 620.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                val gameReopen = systemGameConfig.gameReopenAtMs(gameKey)
                                PauseStatusBannerCard(
                                    title = when {
                                        systemGameConfig.maintenanceMode ->
                                            systemGameConfig.maintenanceMessage.ifBlank { "စနစ်ပြုပြင်နေပါသည်" }
                                        isIndividuallyDisabled ->
                                            if (isParlay) "မောင်း (Parlay) စနစ် ခေတ္တပိတ်ထားပါသည်"
                                            else "ဘော်ဒီ/ဂိုးပေါင်း စနစ် ခေတ္တပိတ်ထားပါသည်"
                                        else ->
                                            "ဘောလုံးပွဲ လောင်းကြေးတင်ခွင့် ခေတ္တပိတ်ထားပါသည်"
                                    },
                                    reopenAtMs = when {
                                        isIndividuallyDisabled && gameReopen > nowMs -> gameReopen
                                        systemGameConfig.footballReopenAtMs > nowMs -> systemGameConfig.footballReopenAtMs
                                        else -> gameReopen
                                    },
                                    nowMs = nowMs
                                )
                            }
                        }
                        if (filteredMatches.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = PitchEmeraldDark, modifier = Modifier.size(56.dp))
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (selectedLeaguesFilter != null || searchQuery.isNotBlank()) {
                                        "ရွေးချယ်ထားသော လိဂ်/ရှာဖွေမှုတွင် ပွဲစဉ်မရှိပါ"
                                    } else {
                                        "လက်ရှိ ဖွင့်ထားသော ပွဲစဉ် မရှိသေးပါ"
                                    },
                                    color = InkDark,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (selectedLeaguesFilter != null || searchQuery.isNotBlank()) {
                                        "အခြားလိဂ် ရွေးချယ်ရန် သို့မဟုတ် လိဂ်အားလုံး ပြန်ပြရန် နှိပ်ပါ။"
                                    } else {
                                        "Admin မှ ပွဲစဉ်အသစ်များ ထည့်သွင်းပေးပါက ဤနေရာတွင် ချက်ချင်း ပေါ်လာပါမည်။"
                                    },
                                    color = InkMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                if (selectedLeaguesFilter != null || searchQuery.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = {
                                            selectedLeaguesFilter = null
                                            searchQuery = ""
                                        },
                                        border = BorderStroke(1.dp, PitchEmeraldDark)
                                    ) {
                                        Text("လိဂ်အားလုံး ပြန်ပြမည်", color = PitchEmeraldDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .widthIn(max = 620.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                            item(key = "hide_bar_sports_table") {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HideBarSectionHeader(
                                        title = if (isParlay) "မောင်း ပွဲစဉ်ဇယား" else "ဘော်ဒီ/ဂိုးပေါင်း ပွဲစဉ်ဇယား",
                                        countBadge = "${filteredMatches.size} ပွဲ",
                                        isVisible = showSportsTable,
                                        onToggle = { showSportsTable = !showSportsTable },
                                        testTag = "hide_bar_sports_matches_table"
                                    )
                                    if (showSportsTable) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val cutoffMins = boardConfig.effectiveCutoffMinutes()
                                            val openHrs = boardConfig.effectiveOpenHoursBefore()
                                            val windowHint = buildString {
                                                append("မြန်မာစံတော်ချိန် (MMT)")
                                                if (cutoffMins > 0) append(" • ပိတ်ချိန်: ပွဲမစမီ ${cutoffMins}m")
                                                if (openHrs > 0) append(" • ဖွင့်ချိန်: ${openHrs}h အလို")
                                            }
                                            Text(
                                                text = windowHint,
                                                color = InkMuted,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                androidx.compose.material3.TextButton(
                                                    onClick = {
                                                        groupedByLeague.keys.forEach { expandedLeagues[it] = true }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("အားလုံးဖွင့်", color = PitchEmeraldDark, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                                androidx.compose.material3.TextButton(
                                                    onClick = {
                                                        groupedByLeague.keys.forEach { expandedLeagues[it] = false }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("အားလုံးဝှက်", color = InkMuted, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (showSportsTable) {
                                val singleLeagueMode = groupedByLeague.size == 1 || selectedLeaguesFilter != null || searchQuery.isNotBlank()
                                groupedByLeague.forEach { (leagueName, leagueMatches) ->
                                    val isExpanded = if (searchQuery.isNotBlank()) true else (expandedLeagues[leagueName] ?: singleLeagueMode)
                                    item(key = "league_hdr_$leagueName") {
                                        LeagueHideBarHeader(
                                            leagueName = leagueName,
                                            matchCount = leagueMatches.size,
                                            isExpanded = isExpanded,
                                            onToggle = { expandedLeagues[leagueName] = !isExpanded }
                                        )
                                    }

                                    if (isExpanded) {
                                        items(leagueMatches, key = { it.id }) { match ->
                                            val currentPick = selectedPicks[match.id]
                                            ScreenshotMatchRowCard(
                                                match = match,
                                                selectedPickKey = currentPick?.pickKey,
                                                onShowInfo = { infoMatch = match },
                                                nowMs = nowMs,
                                                boardConfig = boardConfig,
                                                onShowH2H = {
                                                    h2hMatch = match
                                                    onFetchH2H(match)
                                                },
                                                onSelect = { label, odds, pickKey ->
                                                    if (!isFootballPaused && MyanmarTimeUtil.isMatchBettable(match, nowMs, boardConfig)) {
                                                        if (currentPick?.pickKey == pickKey) {
                                                            selectedPicks.remove(match.id)
                                                        } else {
                                                            if (!isParlay) {
                                                                selectedPicks.clear()
                                                                selectedPicks[match.id] = MatchPick(match.id, label, odds, pickKey)
                                                            } else if (selectedPicks.size < maxSelections) {
                                                                selectedPicks[match.id] = MatchPick(match.id, label, odds, pickKey)
                                                            }
                                                        }
                                                    }
                                                }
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

    if (showLeagueFilterDialog) {
        val allDefaults = FootballFeedService.DEFAULT_LEAGUE_OPTIONS
        SportsLeagueFilterDialog(
            totalCount = openMatches.size,
            availableLeagues = availableLeagues,
            selectedLeague = null,
            onSelectLeague = { lg ->
                selectedLeaguesFilter = if (lg == null) null else setOf(lg)
            },
            selectedLeagues = selectedLeaguesFilter ?: allDefaults.toSet(),
            onSelectLeagues = { nextSet ->
                selectedLeaguesFilter = if (nextSet.size >= allDefaults.size) null else nextSet
            },
            onDismiss = { showLeagueFilterDialog = false }
        )
    }

    infoMatch?.let { m ->
        BoardMatchInfoDialog(
            match = m,
            onDismiss = { infoMatch = null }
        )
    }

    h2hMatch?.let { m ->
        H2HMatchAnalysisDialog(
            match = m,
            summaryState = h2hSummaryState,
            onDismiss = {
                h2hMatch = null
                onClearH2H()
            }
        )
    }

    if (showConfirmDialog && selectedPicks.isNotEmpty()) {
        val ordered = selectedPicks.values.toList()
        val openMatchesMap = openMatches.associateBy { it.id }
        val confirmItems = buildBetConfirmLegItems(
            picks = ordered,
            matchesById = openMatchesMap,
            orderType = if (isParlay) "parlay" else "body_goal"
        )
        BetConfirmationTableDialog(
            items = confirmItems,
            stakeKs = parsedStake,
            estimatedNetPayoutKs = potentialGross,
            netMultiplier = combinedMultiplier,
            isParlay = isParlay,
            busy = busy,
            onDismiss = { showConfirmDialog = false },
            onConfirmSubmit = {
                val pickedMatches = openMatches.filter { it.id in selectedPicks.keys }
                val kickoffSummary = buildOrderKickoffSummaryText(pickedMatches)
                showConfirmDialog = false
                onSubmitOrder(
                    if (isParlay) "parlay" else "body_goal",
                    ordered.map { it.label },
                    ordered.map { it.matchId },
                    ordered.map { it.pickKey },
                    if (isParlay) "မောင်း (${ordered.size} ပွဲ)" else "ဘော်ဒီ/ဂိုးပေါင်း",
                    parsedStake,
                    combinedMultiplier,
                    earliestKickoffMs,
                    scheduledScanAtMs,
                    kickoffSummary
                )
                selectedPicks.clear()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDLotteryScreen(
    drawsState: UiState<List<LotteryDraw>>,
    balanceKs: Long,
    systemGameConfig: SystemGameConfig = SystemGameConfig(),
    lottery2D3DConfig: Lottery2D3DControlConfig = Lottery2D3DControlConfig(),
    busy: Boolean,
    embeddedInHub: Boolean = false,
    onBack: () -> Unit,
    onSubmit3DOrder: (
        selections: List<String>,
        drawRound: String,
        stakeKs: Long,
        multiplier: Double
    ) -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val isThreeDDisabled = !systemGameConfig.isGameEnabled("three_d", nowMs)
    val isGamesPaused = systemGameConfig.maintenanceMode ||
        systemGameConfig.isGamesPausedNow(nowMs) ||
        isThreeDDisabled

    var digitsInput by remember { mutableStateOf("") }
    var includeReverse by remember { mutableStateOf(false) }
    var stakePerNumberInput by remember { mutableStateOf("500") }

    val openDraw = when (drawsState) {
        is UiState.Success -> drawsState.data.firstOrNull { it.status == "open" && it.drawType != "2d" }
        else -> null
    }

    val numbersToBet = remember(digitsInput, includeReverse) {
        if (digitsInput.length != 3) emptyList()
        else if (!includeReverse) listOf(digitsInput)
        else generate3DPermutations(digitsInput)
    }

    val hot3DSet = remember(lottery2D3DConfig.hotNumbers3D) {
        lottery2D3DConfig.hotNumbers3D.map { it.trim().padStart(3, '0') }.filter { it.length == 3 }.toSet()
    }
    val blocked3DNums = numbersToBet.filter { it in hot3DSet }
    val breakLimit3D = lottery2D3DConfig.breakLimit3DKs.coerceAtLeast(0L)

    val stakePerNumber = stakePerNumberInput.toLongOrNull() ?: 0L
    val totalStake = stakePerNumber * numbersToBet.size
    val drawMultiplier = openDraw?.payoutMultiplier ?: systemGameConfig.threeDPayoutMultiplier
    val minAllowedStake = systemGameConfig.minStakeKs.coerceAtLeast(100L)
    val maxAllowedStake = systemGameConfig.maxStakeKs.coerceAtLeast(minAllowedStake)
    val withinBreakLimit = breakLimit3D <= 0L || stakePerNumber <= breakLimit3D
    val canSubmit = !busy &&
        !isGamesPaused &&
        openDraw != null &&
        numbersToBet.isNotEmpty() &&
        blocked3DNums.isEmpty() &&
        withinBreakLimit &&
        stakePerNumber >= 100L &&
        totalStake in minAllowedStake..maxAllowedStake &&
        totalStake <= balanceKs

    val contentBody: @Composable (Modifier) -> Unit = { containerMod ->
        LazyColumn(
            modifier = containerMod.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isGamesPaused) {
                item {
                    val gameReopen = systemGameConfig.gameReopenAtMs("three_d")
                    PauseStatusBannerCard(
                        title = when {
                            systemGameConfig.maintenanceMode ->
                                systemGameConfig.maintenanceMessage.ifBlank { "စနစ်ပြုပြင်နေပါသည်" }
                            isThreeDDisabled ->
                                "၃လုံးထီ (3D) ခေတ္တပိတ်ထားပါသည်"
                            else ->
                                "ဂိမ်းနှင့် ထီကစားခြင်း ခေတ္တရပ်နားထားပါသည်"
                        },
                        reopenAtMs = when {
                            isThreeDDisabled && gameReopen > nowMs -> gameReopen
                            systemGameConfig.gamesReopenAtMs > nowMs -> systemGameConfig.gamesReopenAtMs
                            else -> gameReopen
                        },
                        nowMs = nowMs
                    )
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                    border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Casino, contentDescription = null, tint = ChampionshipGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = openDraw?.roundTitle ?: "လက်ရှိ ၃လုံးထီ အကြိမ် မဖွင့်သေးပါ",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (openDraw != null) {
                                Surface(color = PitchEmeraldDark, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "${openDraw.payoutMultiplier.toInt()}x",
                                        color = Color.White,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (openDraw != null) "ပိတ်ချိန်: ${openDraw.closeTimeLabel} • လက်ကျန်: ${formatKs(balanceKs)}"
                            else "Admin မှ ၃လုံးထီ အကြိမ်သစ် ဖွင့်လှစ်ပေးရန် စောင့်ဆိုင်းပါ။",
                            color = Color(0xFFB4C8BE),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    colors = CardDefaults.cardColors(containerColor = PearlCard),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ဂဏန်း ၃ လုံး ထည့်သွင်းပါ (000 - 999)",
                            color = InkDark,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = digitsInput,
                            onValueChange = { digitsInput = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("3D ဂဏန်း") },
                            placeholder = { Text("ဥပမာ 555") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = InkDark,
                                unfocusedTextColor = InkDark,
                                focusedBorderColor = PitchEmeraldDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("three_d_number_input")
                        )

                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { includeReverse = !includeReverse }
                        ) {
                            Checkbox(
                                checked = includeReverse,
                                onCheckedChange = { includeReverse = it }
                            )
                            Text("R (အကွက်ပတ် အားလုံးတွဲထိုးမည်)", color = InkDark)
                        }

                        if (hot3DSet.isNotEmpty() || breakLimit3D > 0L) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (hot3DSet.isNotEmpty()) {
                                        Text(
                                            text = "ပိတ်ဂဏန်း (3D): ${hot3DSet.sorted().joinToString(", ")}",
                                            color = Color(0xFFB45309),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (breakLimit3D > 0L) {
                                        Text(
                                            text = "၁ ကွက် အများဆုံး Limit: ${formatKs(breakLimit3D)}",
                                            color = Color(0xFF92400E),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (blocked3DNums.isNotEmpty()) {
                                        Text(
                                            text = "ရွေးထားသော ${blocked3DNums.joinToString(", ")} သည် ပိတ်ဂဏန်းဖြစ်နေပါသည်",
                                            color = Color(0xFFB91C1C),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (numbersToBet.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                numbersToBet.forEach { n ->
                                    val isBlocked = n in hot3DSet
                                    Surface(
                                        color = if (isBlocked) Color(0xFFB91C1C) else PitchEmeraldDark,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (isBlocked) "× $n" else n,
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("တစ်ကွက် ထိုးကြေး (Ks)", color = InkMuted, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(100L, 500L, 1000L, 3000L, 5000L).forEach { amt ->
                                FilterChip(
                                    selected = stakePerNumber == amt,
                                    onClick = { stakePerNumberInput = amt.toString() },
                                    label = { Text("$amt") }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = stakePerNumberInput,
                            onValueChange = { stakePerNumberInput = it.filter { c -> c.isDigit() }.take(7) },
                            label = { Text("တစ်ကွက် ထိုးကြေး") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = InkDark,
                                unfocusedTextColor = InkDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("three_d_stake_input")
                        )

                        Spacer(Modifier.height(14.dp))
                        val winGross = (stakePerNumber * drawMultiplier).roundToLong()
                        val winNet = (winGross - totalStake).coerceAtLeast(0L)
                        Surface(
                            color = Color(0xFFF3F7F4),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PearlCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("လောင်းကြေးငွေစုစုပေါင်း:", color = InkMuted)
                                    Text(
                                        formatKs(totalStake),
                                        color = InkDark,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("နိုင်ရင် ရရှိမည် (၁ ကွက်ပေါက်):", color = PitchEmeraldDark)
                                    Text(
                                        "${formatKs(winGross)} (အမြတ် +${formatKs(winNet)})",
                                        color = PitchEmeraldDark,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("ရှုံးရင် ရှုံးမည်:", color = Color(0xFFB91C1C))
                                    Text(
                                        "-${formatKs(totalStake)}",
                                        color = Color(0xFFB91C1C),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val round = openDraw?.roundTitle ?: "3D"
                                val selections = numbersToBet.map { num ->
                                    "3D: $num (${formatKs(stakePerNumber)})"
                                }
                                val effectiveMult = if (numbersToBet.isEmpty()) drawMultiplier
                                else (drawMultiplier / numbersToBet.size.toDouble()).coerceAtLeast(1.0)
                                onSubmit3DOrder(selections, round, totalStake, effectiveMult)
                            },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PitchEmeraldDark,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_three_d_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                            } else {
                                Text("၃လုံးထီ အော်ဒါတင်မည်", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (embeddedInHub) {
        contentBody(Modifier)
    } else {
        Scaffold(
            containerColor = DeepPitchBg,
            topBar = {
                SubScreenTopBar(title = "သုံးလုံးထီ (3D)", onBack = onBack)
            }
        ) { padding ->
            contentBody(Modifier.padding(padding))
        }
    }
}

private fun generate3DPermutations(num: String): List<String> {
    if (num.length != 3) return emptyList()
    val chars = num.toCharArray()
    val set = linkedSetOf<String>()
    for (i in 0..2) {
        for (j in 0..2) {
            for (k in 0..2) {
                if (i != j && j != k && i != k) {
                    set.add("${chars[i]}${chars[j]}${chars[k]}")
                }
            }
        }
    }
    return set.toList()
}
