package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.data.betting.KyayFormatter
import com.example.data.betting.MatchSheetCsvCodec
import com.example.data.model.BettingConfig
import com.example.data.model.BoardConfig
import com.example.data.model.H2HMatchSummary
import com.example.data.model.SportMatch
import com.example.data.model.SystemGameConfig
import com.example.data.model.UiState
import com.example.data.network.FootballFeedService
import com.example.data.util.MatchBetWindowState
import com.example.data.util.MyanmarTimeUtil
import com.example.ui.components.AdminCalendarDateBar
import com.example.ui.components.AdminFootballCutoffAndVisibilityCard
import com.example.ui.components.AdminLeagueHideBarSection
import com.example.ui.components.BetConfirmationTableDialog
import com.example.ui.components.BoardGreenAccent
import com.example.ui.components.BoardMatchInfoDialog
import com.example.ui.components.BoardTopBarBg
import com.example.ui.components.ConfirmAutoSyncDialog
import com.example.ui.components.H2HMatchAnalysisDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FiveFiveFiveDarkCanvas
import com.example.ui.components.FiveFiveFiveLeagueHeaderStrip
import com.example.ui.components.FiveFiveFiveScreenshotCard
import com.example.ui.components.FiveFiveFiveTopBarBg
import com.example.ui.components.HideBarSectionHeader
import com.example.ui.components.LeagueHideBarHeader
import com.example.ui.components.LeagueQuickSearchSuggestionsRow
import com.example.ui.components.MatchPick
import com.example.ui.components.OneXBetCanvasBg
import com.example.ui.components.OneXBetHeaderBlue
import com.example.ui.components.OneXBetLeagueHideBarHeader
import com.example.ui.components.OneXBetRoyalBlue
import com.example.ui.components.OneXBetScreenshotMatchCard
import com.example.ui.components.OneXBetSectionHeader
import com.example.ui.components.OneXBetSlateInk
import com.example.ui.components.OneXBetStripBlue
import com.example.ui.components.PauseStatusBannerCard
import com.example.ui.components.ScreenshotMatchRowCard
import com.example.ui.components.SportsBetBottomBar
import com.example.ui.components.SportsLeagueFilterDialog
import com.example.ui.components.SportsModeSwitchStrip
import com.example.ui.components.StatusBadge
import com.example.ui.components.TeamLogoAvatar
import com.example.ui.components.buildBetConfirmLegItems
import com.example.ui.components.buildOrderKickoffSummaryText
import com.example.ui.components.formatEpochDateTime
import com.example.ui.components.parseMatchKickoffEpochMs
import com.example.ui.theme.AdminCrimson
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DeepPitchElevated
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PearlCard
import com.example.ui.theme.PitchEmeraldDark
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressOddsOrderScreen(
    boardMode: String, // "one_express" or "five_five_five"
    initialIsParlay: Boolean = false,
    matchesState: UiState<List<SportMatch>>,
    balanceKs: Long,
    systemGameConfig: SystemGameConfig,
    boardConfig: BoardConfig,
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
    val isOneExpress = boardMode == "one_express"
    val boardName = if (isOneExpress) "1xBET" else "555 Mix"

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    var isParlay by remember(boardMode, initialIsParlay) { mutableStateOf(initialIsParlay) }
    val selectedPicks = remember(boardMode) { mutableStateMapOf<String, MatchPick>() }
    var stakeInput by remember(boardMode) { mutableStateOf("1000") }
    var selectedLeaguesFilter by remember(boardMode) { mutableStateOf<Set<String>?>(null) }
    var searchQuery by remember(boardMode) { mutableStateOf("") }
    var showSearchBar by remember(boardMode) { mutableStateOf(false) }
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
    var showConfirmDialog by remember(boardMode) { mutableStateOf(false) }
    var infoMatch by remember { mutableStateOf<SportMatch?>(null) }
    var h2hMatch by remember { mutableStateOf<SportMatch?>(null) }
    var showBoardTable by remember { mutableStateOf(true) }
    val expandedLeagues = remember(boardMode) { mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(selectedPicks.size) {
        if (selectedPicks.isEmpty()) showConfirmDialog = false
    }

    val isIndividuallyDisabled = !systemGameConfig.isGameEnabled(boardMode, nowMs)
    val isFootballPaused = systemGameConfig.maintenanceMode ||
        systemGameConfig.isFootballPausedNow(nowMs) ||
        isIndividuallyDisabled
    val timeBucket = nowMs / 10_000L

    val openMatches = remember(
        matchesState,
        boardMode,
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
                val boardOk = m.boardSource == boardMode &&
                    m.visibility == "public" &&
                    (st == MatchBetWindowState.OPEN || st == MatchBetWindowState.CUTOFF_CLOSED)
                if (!boardOk) return@filter false
                if (adminActiveDates.isEmpty()) true
                else MyanmarTimeUtil.isMatchInAnySlateDate(m, adminActiveDates, nowMs)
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
            val searchOk = q.isBlank() ||
                FootballFeedService.matchesSearchQuery(m.league, m.homeTeam, m.awayTeam, q)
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
        boardMode,
        isParlay,
        bettingConfig.winCommissionPercent,
        bettingConfig.winCommissionBasis,
        bettingConfig.parlayCommissionByLegs,
        bettingConfig.parlayMultiplierByLegs
    ) {
        val picksList = selectedPicks.values.map { it.pickKey to it.odds }
        bettingConfig.resolveNetSlipMultipliers(boardMode, picksList).second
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

    val accentColor = if (isOneExpress) OneXBetRoyalBlue else BoardGreenAccent
    val topBarBg = if (isOneExpress) OneXBetHeaderBlue else FiveFiveFiveTopBarBg
    val stripBg = if (isOneExpress) OneXBetStripBlue else FiveFiveFiveTopBarBg
    val screenBg = if (isOneExpress) OneXBetCanvasBg else FiveFiveFiveDarkCanvas

    Scaffold(
        containerColor = screenBg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (!isOneExpress) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clickable {
                                        val nextParlay = !isParlay
                                        isParlay = nextParlay
                                        if (!nextParlay && selectedPicks.size > 1) {
                                            val keepEntry = selectedPicks.entries.lastOrNull()
                                            selectedPicks.clear()
                                            if (keepEntry != null) {
                                                selectedPicks[keepEntry.key] = keepEntry.value
                                            }
                                        }
                                    }
                                    .testTag("express_five_five_five_mode_toggle")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "555",
                                        color = BoardGreenAccent,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Mix",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = if (isParlay) "မောင်း" else "ဘော်ဒီ/ဂိုးပေါင်း",
                                    color = Color(0xFFE5E7EB),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = if (isParlay) "$boardName • မောင်း" else "$boardName • ဘောလုံး",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                            modifier = Modifier.testTag("express_${boardMode}_search_button")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search teams or leagues",
                                tint = if (searchQuery.isNotBlank()) ChampionshipGold else Color.White
                            )
                        }
                        IconButton(
                            onClick = { showLeagueFilterDialog = true },
                            modifier = Modifier.testTag("express_${boardMode}_filter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "League Filter",
                                tint = if (selectedLeaguesFilter != null) ChampionshipGold else Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarBg,
                        titleContentColor = Color.White
                    )
                )
                SportsModeSwitchStrip(
                    isParlay = isParlay,
                    accentColor = accentColor,
                    containerColor = stripBg,
                    onSelectMode = { targetParlay ->
                        isParlay = targetParlay
                        if (!targetParlay && selectedPicks.size > 1) {
                            val keepEntry = selectedPicks.entries.lastOrNull()
                            selectedPicks.clear()
                            if (keepEntry != null) {
                                selectedPicks[keepEntry.key] = keepEntry.value
                            }
                        }
                    },
                    testTagPrefix = "express_${boardMode}_mode"
                )
            }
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
                stakeTestTag = "express_${boardMode}_stake_input",
                submitTestTag = "submit_${boardMode}_order_button",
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
                                        .testTag("express_${boardMode}_search_input")
                                )
                                if (searchQuery.isNotBlank()) {
                                    LeagueQuickSearchSuggestionsRow(
                                        query = searchQuery,
                                        leagueMatchCounts = leagueMatchCounts,
                                        accentColor = accentColor,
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
                                val gameReopen = systemGameConfig.gameReopenAtMs(boardMode)
                                PauseStatusBannerCard(
                                    title = when {
                                        systemGameConfig.maintenanceMode ->
                                            systemGameConfig.maintenanceMessage.ifBlank { "စနစ်ပြုပြင်နေပါသည်" }
                                        isIndividuallyDisabled ->
                                            "$boardName စနစ် ခေတ္တပိတ်ထားပါသည်"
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
                                Icon(
                                    Icons.Default.SportsSoccer,
                                    contentDescription = null,
                                    tint = if (isOneExpress) PitchEmeraldDark else BoardGreenAccent,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (selectedLeaguesFilter != null || searchQuery.isNotBlank()) {
                                        "ရွေးချယ်ထားသော လိဂ်/ရှာဖွေမှုတွင် ပွဲစဉ်မရှိပါ"
                                    } else {
                                        "လက်ရှိ $boardName ပွဲစဉ် မရှိသေးပါ"
                                    },
                                    color = if (isOneExpress) InkDark else Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (selectedLeaguesFilter != null || searchQuery.isNotBlank()) {
                                        "အခြားလိဂ် ရွေးချယ်ရန် သို့မဟုတ် လိဂ်အားလုံး ပြန်ပြရန် နှိပ်ပါ။"
                                    } else {
                                        "Admin မှ $boardName ပွဲစဉ်များ ထည့်သွင်း/Auto-Sync လုပ်ပေးပါက ဤနေရာတွင် ချက်ချင်း ပေါ်လာပါမည်။"
                                    },
                                    color = if (isOneExpress) InkMuted else Color(0xFFD1D5DB),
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
                                        border = BorderStroke(1.dp, accentColor)
                                    ) {
                                        Text("လိဂ်အားလုံး ပြန်ပြမည်", color = accentColor, fontWeight = FontWeight.Bold)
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
                            item(key = "hide_bar_express_table") {
                                val cutoffMins = boardConfig.effectiveCutoffMinutes()
                                val openHrs = boardConfig.effectiveOpenHoursBefore()
                                val windowSuffix = buildString {
                                    if (cutoffMins > 0) append(" • ပိတ်: ${cutoffMins}m")
                                    if (openHrs > 0) append(" • ဖွင့်: ${openHrs}h")
                                }
                                if (isOneExpress) {
                                    Column {
                                        OneXBetSectionHeader(
                                            isVisible = showBoardTable,
                                            matchCount = filteredMatches.size,
                                            onToggle = { showBoardTable = !showBoardTable },
                                            testTag = "hide_bar_express_${boardMode}_list"
                                        )
                                        if (cutoffMins > 0 || openHrs > 0) {
                                            Text(
                                                text = "MMT$windowSuffix",
                                                color = OneXBetSlateInk,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(FiveFiveFiveTopBarBg)
                                            .clickable { showBoardTable = !showBoardTable }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("hide_bar_express_${boardMode}_list"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "ပွဲစဉ် (${filteredMatches.size}) • MMT$windowSuffix",
                                            color = Color(0xFFD1D5DB),
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                onClick = { groupedByLeague.keys.forEach { expandedLeagues[it] = true } },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("အားလုံးဖွင့်", color = BoardGreenAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                            TextButton(
                                                onClick = { groupedByLeague.keys.forEach { expandedLeagues[it] = false } },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("အားလုံးဝှက်", color = Color(0xFF9CA3AF), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                            if (showBoardTable) {
                                val singleLeagueMode = !isOneExpress || groupedByLeague.size == 1 || selectedLeaguesFilter != null || searchQuery.isNotBlank()
                                groupedByLeague.forEach { (leagueName, leagueMatches) ->
                                    val isExpanded = if (searchQuery.isNotBlank()) true else (expandedLeagues[leagueName] ?: singleLeagueMode)
                                    item(key = "express_league_hdr_$leagueName") {
                                        if (isOneExpress) {
                                            OneXBetLeagueHideBarHeader(
                                                leagueName = leagueName,
                                                matchCount = leagueMatches.size,
                                                isExpanded = isExpanded,
                                                onToggle = { expandedLeagues[leagueName] = !isExpanded }
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { expandedLeagues[leagueName] = !isExpanded }
                                            ) {
                                                FiveFiveFiveLeagueHeaderStrip(leagueName = leagueName)
                                            }
                                        }
                                    }

                                    if (isExpanded) {
                                        items(leagueMatches, key = { it.id }) { match ->
                                            val currentPick = selectedPicks[match.id]
                                            val handleSelect: (String, Double, String) -> Unit = { label, odds, pickKey ->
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
                                            if (isOneExpress) {
                                                OneXBetScreenshotMatchCard(
                                                    match = match,
                                                    selectedPickKey = currentPick?.pickKey,
                                                    onShowInfo = { infoMatch = match },
                                                    nowMs = nowMs,
                                                    boardConfig = boardConfig,
                                                    onShowH2H = {
                                                        h2hMatch = match
                                                        onFetchH2H(match)
                                                    },
                                                    onSelect = handleSelect
                                                )
                                            } else {
                                                FiveFiveFiveScreenshotCard(
                                                    match = match,
                                                    selectedPickKey = currentPick?.pickKey,
                                                    onShowInfo = { infoMatch = match },
                                                    nowMs = nowMs,
                                                    boardConfig = boardConfig,
                                                    onShowH2H = {
                                                        h2hMatch = match
                                                        onFetchH2H(match)
                                                    },
                                                    onSelect = handleSelect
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
            boardSourceLabel = if (isOneExpress) "1xBET" else "555 Mix",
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
            orderType = boardMode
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
                val roundTitle = if (isParlay) {
                    "$boardName မောင်း (${ordered.size} ပွဲ)"
                } else {
                    "$boardName ဘော်ဒီ/ဂိုးပေါင်း"
                }
                showConfirmDialog = false
                onSubmitOrder(
                    boardMode,
                    ordered.map { it.label },
                    ordered.map { it.matchId },
                    ordered.map { it.pickKey },
                    roundTitle.take(60),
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
fun AdminExpressBoardTab(
    boardMode: String, // "one_express" or "five_five_five"
    matches: List<SportMatch>,
    boardConfig: BoardConfig,
    busy: Boolean,
    onSyncNow: (String?) -> Unit,
    onSyncLiveResultsNow: () -> Unit,
    onAutoSettleNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleAutoLiveResults: (Boolean) -> Unit,
    onSaveAllowedLeagues: (List<String>) -> Unit,
    onSeedSampleBoard: () -> Unit,
    onSaveNewMatch: (
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        boardSource: String,
        oneExpressKyay: String,
        fiveFiveFiveKyay: String,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?
    ) -> Unit,
    onUpdateMatchDetails: (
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
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?
    ) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onSaveSheetUrl: (String) -> Unit = {},
    onSyncMatchesFromSheet: (String, String) -> Unit = { _, _ -> },
    onImportCsvText: (String, String) -> Unit = { _, _ -> },
    onOpenSheetTable: (() -> Unit)? = null,
    onSaveActiveMatchDateFilter: (String) -> Unit = {},
    onSaveActiveMatchDates: (List<String>) -> Unit = {},
    onPushToWebhook: () -> Unit = {},
    onSaveNewMatchWithDate: ((
        league: String,
        homeTeam: String,
        awayTeam: String,
        kickoffLabel: String,
        handicapLine: String,
        goalLine: String,
        bodyOdds: Double,
        goalOdds: Double,
        boardSource: String,
        oneExpressKyay: String,
        fiveFiveFiveKyay: String,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String
    ) -> Unit)? = null,
    onUpdateMatchDetailsWithDate: ((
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
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String
    ) -> Unit)? = null,
    onSaveFootballBettingWindowSettings: (
        betCutoffMode: String,
        betCutoffMinutes: Int,
        betOpenHoursBefore: Int,
        autoHideUntilOddsEdited: Boolean,
        autoPublishOnOddsEdit: Boolean
    ) -> Unit = { _, _, _, _, _ -> },
    onSetMatchVisibility: (matchId: String, isPublic: Boolean) -> Unit = { _, _ -> },
    onPublishHiddenMatches: (boardSource: String?) -> Unit = {},
    onHideAllBoardMatches: (boardSource: String?) -> Unit = {},
    onUpdateMatchDetailsWithDateAndVisibility: ((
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
        oneExpressKyay: String?,
        fiveFiveFiveKyay: String?,
        oneXBetOdds: com.example.data.model.OneXBetOddsSpec?,
        matchDate: String,
        visibility: String
    ) -> Unit)? = null
) {
    val isOneExpress = boardMode == "one_express"
    val boardTitle = if (isOneExpress) "1xBET ဘောလုံးပွဲကြေး" else "555 Mix ဘောလုံးပွဲကြေး"
    val accent = if (isOneExpress) Color(0xFF38BDF8) else ChampionshipGold
    val autoEnabled = if (isOneExpress) boardConfig.autoSyncOneExpress else boardConfig.autoSyncFiveFiveFive
    var adminSearchQuery by remember(boardMode) { mutableStateOf("") }
    var selectedAdminLeagues by remember(boardMode) { mutableStateOf<Set<String>?>(null) }
    var showLeagueFilterDialog by remember(boardMode) { mutableStateOf(false) }
    val todayIsoInit = remember { MyanmarTimeUtil.todayIsoDate() }
    var adminDateFilter by remember(boardMode, boardConfig.activeMatchDateFilter) {
        val raw = boardConfig.activeMatchDateFilter.trim()
        mutableStateOf(if (raw.isNotBlank() && raw < todayIsoInit) "" else raw)
    }
    LaunchedEffect(boardConfig.activeMatchDateFilter) {
        val raw = boardConfig.activeMatchDateFilter.trim()
        val currentToday = MyanmarTimeUtil.todayIsoDate()
        adminDateFilter = if (raw.isNotBlank() && raw < currentToday) "" else raw
    }
    val isNoLeaguesSentinel = remember(boardConfig.allowedLeagues) {
        FootballFeedService.hasNoLeaguesSentinel(boardConfig.allowedLeagues)
    }
    val validAllowedLeagues = remember(boardConfig.allowedLeagues, isNoLeaguesSentinel) {
        if (isNoLeaguesSentinel) emptySet()
        else FootballFeedService.resolveEffectiveAllowedLeagues(boardConfig.allowedLeagues)
            .map { it.lowercase(java.util.Locale.US) }
            .toSet()
    }
    val boardMatches = remember(matches, boardMode, boardConfig.allowedLeagues) {
        val rawBoard = matches.filter { it.boardSource == boardMode }
        FootballFeedService.filterMatchesForBoard(rawBoard, boardConfig.allowedLeagues)
    }
    val adminLeagueCounts = remember(boardMatches, adminDateFilter) {
        boardMatches
            .filter { adminDateFilter.isBlank() || MyanmarTimeUtil.isMatchInSlateDate(it, adminDateFilter) }
            .groupingBy { FootballFeedService.canonicalLeagueName(it.league) }
            .eachCount()
    }
    val filteredMatches = remember(boardMatches, adminSearchQuery, adminDateFilter, selectedAdminLeagues) {
        val q = adminSearchQuery.trim()
        val localFilterLower = selectedAdminLeagues?.map { it.trim().lowercase(java.util.Locale.US) }?.toSet()
        boardMatches.filter { m ->
            val leagueOk = q.isNotBlank() ||
                localFilterLower == null ||
                (localFilterLower.isNotEmpty() && FootballFeedService.matchesAllowedLeague(m.league, localFilterLower))
            val dateOk = adminDateFilter.isBlank() || MyanmarTimeUtil.isMatchInSlateDate(m, adminDateFilter)
            val qOk = q.isBlank() || FootballFeedService.matchesSearchQuery(m.league, m.homeTeam, m.awayTeam, q)
            leagueOk && dateOk && qOk
        }
    }

    var showAutoSyncCard by remember(boardMode) { mutableStateOf(true) }
    var showSyncConfirm by remember(boardMode) { mutableStateOf(false) }
    var showSheetDialog by remember(boardMode) { mutableStateOf(false) }
    var showMatchesTable by remember(boardMode) { mutableStateOf(true) }
    val adminExpandedLeagues = remember(boardMode) { mutableStateMapOf<String, Boolean>() }
    var adminNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            adminNowMs = System.currentTimeMillis()
        }
    }
    val groupedAdminMatches = remember(filteredMatches, adminNowMs) {
        val sortedMatches = MyanmarTimeUtil.sortMatchesForBoardDisplay(filteredMatches, adminNowMs)
        val rawGroups = sortedMatches.groupBy { FootballFeedService.canonicalLeagueName(it.league) }
        val activeLeagues = rawGroups.filterValues { list -> list.any { it.status != "finished" } }.keys
        rawGroups.toSortedMap(
            compareBy(
                { it !in activeLeagues },
                { FootballFeedService.leagueSortOrderIndex(it) },
                { it }
            )
        )
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMatch by remember { mutableStateOf<SportMatch?>(null) }
    var deleteConfirmMatch by remember { mutableStateOf<SportMatch?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dedicated Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isOneExpress) Icons.Default.Bolt else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = boardTitle,
                                color = accent,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isOneExpress) {
                                    "ပွဲစဉ်နှင့် လောင်းကြေးတိုက်ရိုက်ထည့်သွင်းမှု • မြန်မာကြေးစနစ် (2 ဆ အခြေခံ)"
                                } else {
                                    "သီးသန့်ပွဲကြေး & ပထမစနစ် အလိုအလျောက်စီမံခန့်ခွဲမှု"
                                },
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${filteredMatches.count { it.status == "open" }} ဖွင့်",
                            color = accent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Collapsible Automation Card mirroring primary AdminBoardTab
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAutoSyncCard = !showAutoSyncCard }
                            .testTag("toggle_auto_sync_${boardMode}_card"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, tint = accent)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "နေ့စဉ်ပွဲစဉ် & တိုက်ရိုက်ရလဒ် အလိုအလျောက်စနစ်",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Auto ပွဲ: ${if (autoEnabled) "ON" else "OFF"} • Live ရလဒ်: ${if (boardConfig.autoSyncLiveResults) "ON" else "OFF"}",
                                    color = Color(0xFFB4C8BE),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (showAutoSyncCard) "ဝှက်မည်" else "ပြမည်",
                                color = accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = if (showAutoSyncCard) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle auto sync card",
                                tint = accent
                            )
                        }
                    }

                    if (showAutoSyncCard) {
                        Button(
                            onClick = { showSyncConfirm = true },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sync_now_$boardMode")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val dateTag = if (adminDateFilter.isBlank()) "ယနေ့" else adminDateFilter
                            Text(
                                text = if (isOneExpress) "$dateTag 1xBET ပွဲစဉ်များ အလိုအလျောက်ထည့်မည်" else "$dateTag 555 Mix ပွဲစဉ်များ အလိုအလျောက်ထည့်မည်",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onSyncLiveResultsNow,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sync_live_results_$boardMode")
                        ) {
                            Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("တိုက်ရိုက်ရလဒ်များ ချိတ်ဆက်မည်", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onAutoSettleNow,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E), contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auto_settle_$boardMode")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ပွဲပြီး အော်ဒါများ Auto ရှင်းမည်", fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("ပွဲရှိသည့်နေ့တိုင်း အလိုအလျောက်ထည့်မည်", color = Color.White, fontWeight = FontWeight.SemiBold)
                                if (boardConfig.lastSyncedDate.isNotBlank()) {
                                    Text(
                                        text = "နောက်ဆုံးထည့်ပြီးရက်: ${boardConfig.lastSyncedDate}",
                                        color = Color(0xFFB4C8BE),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Switch(
                                checked = autoEnabled,
                                onCheckedChange = onToggleAutoSync,
                                modifier = Modifier.testTag("toggle_auto_sync_$boardMode")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "တိုက်ရိုက်ရလဒ် အလိုအလျောက်ချိတ်ဆက်မည်",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(
                                checked = boardConfig.autoSyncLiveResults,
                                onCheckedChange = onToggleAutoLiveResults,
                                modifier = Modifier.testTag("toggle_auto_live_$boardMode")
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        AdminLeagueHideBarSection(
                            selectedLeagues = boardConfig.allowedLeagues,
                            busy = busy,
                            accentColor = accent,
                            testTagPrefix = "admin_leagues_$boardMode",
                            onSaveAllowedLeagues = onSaveAllowedLeagues
                        )
                        OutlinedButton(
                            onClick = onSeedSampleBoard,
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("seed_sample_$boardMode")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampionshipGold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isOneExpress) "နမူနာ 1xBET ပွဲစဉ်များ အလိုအလျောက်ထည့်မည်" else "နမူနာ 555 Mix ပွဲစဉ်များ အလိုအလျောက်ထည့်မည်",
                                color = ChampionshipGold
                            )
                        }
                    }
                }
            }
        }

        // Cutoff Time & Customer Auto-Hide Settings Card
        item {
            AdminFootballCutoffAndVisibilityCard(
                boardConfig = boardConfig,
                busy = busy,
                accentColor = accent,
                testTagPrefix = "express_${boardMode}",
                onSaveSettings = onSaveFootballBettingWindowSettings
            )
        }

        val hiddenExpressCount = boardMatches.count { it.status != "finished" && (it.visibility == "hidden" || it.status == "closed") }
        val publicOpenExpressCount = boardMatches.count { it.status == "open" && it.visibility != "hidden" }
        if (hiddenExpressCount > 0 || publicOpenExpressCount > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (hiddenExpressCount > 0) Color(0xFF3B1D1D) else DeepPitchElevated
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (hiddenExpressCount > 0) Color(0xFFFCA5A5).copy(alpha = 0.55f)
                        else accent.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (publicOpenExpressCount > 0) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = if (hiddenExpressCount > 0) Color(0xFFFCA5A5) else accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$boardTitle — Customer ပြ/ဖွင့်ထား: $publicOpenExpressCount ပွဲ • ပိတ်/ဝှက်ထား: $hiddenExpressCount ပွဲ",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (publicOpenExpressCount > 0) {
                                OutlinedButton(
                                    onClick = { onHideAllBoardMatches(boardMode) },
                                    enabled = !busy,
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("hide_all_public_$boardMode")
                                ) {
                                    Text("အားလုံးပိတ်/ဝှက်မည်", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            if (hiddenExpressCount > 0) {
                                Button(
                                    onClick = { onPublishHiddenMatches(boardMode) },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InkDark),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("publish_all_hidden_$boardMode")
                                ) {
                                    Text("အားလုံးဖွင့်မည်", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual Add Match + Sheet/Excel Sync Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAddDialog = true },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InkDark),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_match_$boardMode")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isOneExpress) "1xBET ပွဲသစ်" else "555 Mix ပွဲသစ်",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { showSheetDialog = true },
                    enabled = !busy,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_sync_button_$boardMode")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Google Sheet / Excel", color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            if (onOpenSheetTable != null) {
                OutlinedButton(
                    onClick = onOpenSheetTable,
                    enabled = !busy,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_sheet_table_from_$boardMode")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("App အတွင်း A–P Sheet ဇယားဖြင့် ပြင်ရန်", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Matches List Hide Bar + Search + Date Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HideBarSectionHeader(
                    title = if (isOneExpress) "1xBET ပွဲစဉ်များ ဇယား" else "555 Mix ပွဲစဉ်များ ဇယား",
                    countBadge = "${filteredMatches.size} ပွဲ",
                    isVisible = showMatchesTable,
                    onToggle = { showMatchesTable = !showMatchesTable },
                    testTag = "hide_bar_admin_${boardMode}_table",
                    accentColor = accent
                )
                if (showMatchesTable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = adminSearchQuery,
                            onValueChange = { adminSearchQuery = it },
                            placeholder = { Text("အသင်း / လိဂ် ရှာရန်...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (adminSearchQuery.isNotBlank()) {
                                    IconButton(onClick = { adminSearchQuery = "" }) {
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
                                .weight(1f)
                                .testTag("admin_search_$boardMode")
                        )
                        Surface(
                            color = if (selectedAdminLeagues != null) accent else DeepPitchElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selectedAdminLeagues != null) accent else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { showLeagueFilterDialog = true }
                                .testTag("admin_filter_$boardMode")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "42 လိဂ် ရွေးရန်",
                                    tint = if (selectedAdminLeagues != null) InkDark else accent
                                )
                            }
                        }
                    }
                    if (selectedAdminLeagues != null || isNoLeaguesSentinel || validAllowedLeagues.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeNames = selectedAdminLeagues?.toList()
                                ?: FootballFeedService.resolveEffectiveAllowedLeagues(boardConfig.allowedLeagues)
                            val labelText = when {
                                selectedAdminLeagues == null && isNoLeaguesSentinel -> "လိဂ် 0 ခု (အားလုံးပိတ်ထား)"
                                activeNames.isEmpty() -> "လိဂ် 0 ခု"
                                activeNames.size == 1 -> "ရွေးထားသောလိဂ်: ${activeNames.first()}"
                                else -> "ရွေးထားသောလိဂ် (${activeNames.size})"
                            }
                            Text(
                                text = labelText,
                                color = accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (selectedAdminLeagues != null) {
                                        selectedAdminLeagues = null
                                    } else {
                                        onSaveAllowedLeagues(emptyList())
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("အားလုံးပြန်ကြည့်", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (adminSearchQuery.isNotBlank()) {
                        LeagueQuickSearchSuggestionsRow(
                            query = adminSearchQuery,
                            leagueMatchCounts = adminLeagueCounts,
                            accentColor = accent,
                            onPickLeague = { picked ->
                                selectedAdminLeagues = setOf(picked)
                                adminExpandedLeagues[picked] = true
                                if (adminDateFilter.isNotBlank()) {
                                    val hasOnDate = boardMatches.any {
                                        MyanmarTimeUtil.isMatchInSlateDate(it, adminDateFilter) &&
                                            FootballFeedService.canonicalLeagueName(it.league)
                                                .equals(picked, ignoreCase = true)
                                    }
                                    if (!hasOnDate && boardMatches.any {
                                            FootballFeedService.canonicalLeagueName(it.league)
                                                .equals(picked, ignoreCase = true)
                                        }
                                    ) {
                                        adminDateFilter = ""
                                    }
                                }
                                adminSearchQuery = ""
                            }
                        )
                    }
                    AdminCalendarDateBar(
                        selectedDateIso = adminDateFilter,
                        pinnedDateIso = boardConfig.activeMatchDateFilter,
                        busy = busy,
                        accentColor = accent,
                        testTagPrefix = "${boardMode}_date",
                        activeMatchDates = boardConfig.activeMatchDates,
                        onToggleActiveMatchDates = onSaveActiveMatchDates,
                        onSelectDate = { adminDateFilter = it },
                        onPinDate = onSaveActiveMatchDateFilter
                    )
                }
            }
        }

        if (showMatchesTable) {
            if (filteredMatches.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepPitchElevated),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (boardMatches.isNotEmpty() && adminDateFilter.isNotBlank()) {
                                    "$adminDateFilter ရက်စွဲတွင် ပွဲစဉ်မရှိသေးပါ (အခြားရက်များတွင် ${boardMatches.size} ပွဲရှိ)"
                                } else {
                                    "$boardTitle တွင် ပွဲစဉ်မရှိသေးပါ — 'အလိုအလျောက်ထည့်မည်' သို့မဟုတ် 'ပွဲစဉ်သစ် ထည့်မည်' ကို နှိပ်ပါ။"
                                },
                                color = Color(0xFFB4C8BE),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (selectedAdminLeagues != null || adminSearchQuery.isNotBlank() || adminDateFilter.isNotBlank()) {
                                TextButton(onClick = {
                                    selectedAdminLeagues = null
                                    adminSearchQuery = ""
                                    adminDateFilter = ""
                                }) {
                                    Text("အားလုံးပြန်ကြည့်မည်", color = accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ဖလား/လိဂ် (${groupedAdminMatches.size}) • MMT",
                            color = Color(0xFFB4C8BE),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                groupedAdminMatches.keys.forEach { adminExpandedLeagues[it] = true }
                            }) {
                                Text("အားလုံးဖွင့်", color = accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = {
                                groupedAdminMatches.keys.forEach { adminExpandedLeagues[it] = false }
                            }) {
                                Text("အားလုံးဝှက်", color = Color(0xFFB4C8BE), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                val defaultExpand = groupedAdminMatches.size <= 3 || selectedAdminLeagues != null || validAllowedLeagues.isNotEmpty()
                groupedAdminMatches.forEach { (leagueName, leagueMatches) ->
                    val hasActiveMatches = leagueMatches.any { it.status != "finished" }
                    val isExpanded = if (adminSearchQuery.isNotBlank() || selectedAdminLeagues != null || adminDateFilter.isNotBlank()) {
                        true
                    } else {
                        adminExpandedLeagues[leagueName] ?: (defaultExpand || hasActiveMatches)
                    }
                    item(key = "admin_exp_league_$leagueName") {
                        LeagueHideBarHeader(
                            leagueName = leagueName,
                            matchCount = leagueMatches.size,
                            isExpanded = isExpanded,
                            onToggle = { adminExpandedLeagues[leagueName] = !isExpanded }
                        )
                    }
                    if (isExpanded) {
                        items(leagueMatches, key = { it.id }) { m ->
                            val kyay = if (isOneExpress) {
                                m.oneExpressKyay.ifBlank { KyayFormatter.formatOneExpressKyay(m.handicapLine, m.goalLine) }
                            } else {
                                m.fiveFiveFiveKyay.ifBlank { KyayFormatter.formatFiveFiveFiveKyay(m.handicapLine, m.goalLine) }
                            }
                            val resolvedKickoff = MyanmarTimeUtil.resolveMatchKickoffEpochMs(m, adminNowMs)
                            val isExpiredOpen = m.status == "open" && resolvedKickoff in 1L..adminNowMs
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingMatch = m },
                                colors = CardDefaults.cardColors(containerColor = PearlCard),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${m.league} • ${m.kickoffLabel} (MMT)",
                                            color = InkMuted,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (m.visibility == "hidden") {
                                                Surface(
                                                    color = Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Customer ဝှက်",
                                                        color = Color(0xFF92400E),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            StatusBadge(status = m.status)
                                        }
                                    }
                                    if (isExpiredOpen) {
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            color = Color(0xFFFEE2E2),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "အချိန်ကျော်/ပိတ်သင့် (MMT)",
                                                color = Color(0xFFB91C1C),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TeamLogoAvatar(logoUrl = m.homeLogoUrl, teamName = m.homeTeam, size = 22.dp)
                                        Text(
                                            text = "${m.homeTeam} vs ${m.awayTeam} (${m.homeScore}-${m.awayScore}${if (m.liveClock.isNotBlank()) " ${m.liveClock}" else ""})",
                                            color = InkDark,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f, fill = false),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TeamLogoAvatar(logoUrl = m.awayLogoUrl, teamName = m.awayTeam, size = 22.dp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = kyay,
                                        color = PitchEmeraldDark,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = if (isOneExpress) {
                                            "W1: ${KyayFormatter.formatOneXBetOdds(m.win1Odds)} • သရေ: ${KyayFormatter.formatOneXBetOdds(m.drawOdds)} • W2: ${KyayFormatter.formatOneXBetOdds(m.win2Odds)} • ဂိုး(${m.goalLine}): ${KyayFormatter.formatOneXBetOdds(m.overOdds)}/${KyayFormatter.formatOneXBetOdds(m.underOdds)}"
                                        } else {
                                            "Body: ${m.handicapLine} (${m.bodyOdds}x) • Goal: ${m.goalLine} (${m.goalOdds}x)" +
                                                if (m.autoUpdatedAtMs > 0L) " • Update (MMT): ${formatEpochDateTime(m.autoUpdatedAtMs)}" else ""
                                        },
                                        color = InkMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    val isPublishedAndOpen = m.status == "open" && m.visibility != "hidden"
                                    val toggleExpressOpenAndVisible: (Boolean) -> Unit = { shouldOpen ->
                                        val nextSt = if (shouldOpen) "open" else "closed"
                                        val nextVis = if (shouldOpen) "public" else "hidden"
                                        if (onUpdateMatchDetailsWithDateAndVisibility != null) {
                                            onUpdateMatchDetailsWithDateAndVisibility(
                                                m.id, m.league, m.homeTeam, m.awayTeam, m.kickoffLabel,
                                                m.handicapLine, m.goalLine, m.bodyOdds, m.goalOdds,
                                                nextSt, m.homeScore, m.awayScore, null, null, null,
                                                m.matchDate, nextVis
                                            )
                                        } else {
                                            onSetMatchVisibility(m.id, shouldOpen)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (m.status != "finished") {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Switch(
                                                    checked = isPublishedAndOpen,
                                                    enabled = !busy,
                                                    onCheckedChange = toggleExpressOpenAndVisible,
                                                    modifier = Modifier.testTag("toggle_express_match_${m.id}")
                                                )
                                                Surface(
                                                    color = if (isPublishedAndOpen) Color(0xFFD1FAE5) else Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .clickable(enabled = !busy) { toggleExpressOpenAndVisible(!isPublishedAndOpen) }
                                                        .testTag("vis_express_match_${m.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isPublishedAndOpen) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                            contentDescription = null,
                                                            tint = if (isPublishedAndOpen) Color(0xFF065F46) else Color(0xFF92400E),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = if (isPublishedAndOpen) "ဖွင့် • Customer ပြ" else "ပိတ် • ဝှက်ထား",
                                                            color = if (isPublishedAndOpen) Color(0xFF065F46) else Color(0xFF92400E),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            StatusBadge(status = m.status)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { editingMatch = m },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("edit_express_match_${m.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("ပြုပြင် / ရလဒ်ထည့်")
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { deleteConfirmMatch = m },
                                            modifier = Modifier.testTag("delete_express_match_${m.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Match", tint = Color(0xFFB91C1C))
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

    if (showAddDialog) {
        AddMatchDialog(
            boardMode = boardMode,
            initialMatchDate = adminDateFilter.ifBlank { MyanmarTimeUtil.todayIsoDate() },
            onDismiss = { showAddDialog = false },
            onSave = { league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds, oneExpKyay, fffKyay, xBetOdds ->
                onSaveNewMatch(
                    league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                    boardMode, oneExpKyay, fffKyay, xBetOdds
                )
                showAddDialog = false
            },
            onSaveWithDate = { league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds, oneExpKyay, fffKyay, xBetOdds, mDate ->
                if (onSaveNewMatchWithDate != null) {
                    onSaveNewMatchWithDate(
                        league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        boardMode, oneExpKyay, fffKyay, xBetOdds, mDate
                    )
                } else {
                    onSaveNewMatch(
                        league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        boardMode, oneExpKyay, fffKyay, xBetOdds
                    )
                }
                showAddDialog = false
            }
        )
    }

    editingMatch?.let { match ->
        EditMatchResultDialog(
            match = match,
            boardMode = boardMode,
            autoPublishOnOddsEdit = boardConfig.autoPublishOnOddsEdit,
            onDismiss = { editingMatch = null },
            onUpdate = { league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds, status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds ->
                onUpdateMatchDetails(
                    match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                    status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds
                )
                editingMatch = null
            },
            onUpdateWithDate = { league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds, status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds, mDate ->
                if (onUpdateMatchDetailsWithDate != null) {
                    onUpdateMatchDetailsWithDate(
                        match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds, mDate
                    )
                } else {
                    onUpdateMatchDetails(
                        match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds
                    )
                }
                editingMatch = null
            },
            onUpdateWithDateAndVisibility = { league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds, status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds, mDate, vis ->
                if (onUpdateMatchDetailsWithDateAndVisibility != null) {
                    onUpdateMatchDetailsWithDateAndVisibility(
                        match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds, mDate, vis
                    )
                } else if (onUpdateMatchDetailsWithDate != null) {
                    onUpdateMatchDetailsWithDate(
                        match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds, mDate
                    )
                    onSetMatchVisibility(match.id, vis == "public")
                } else {
                    onUpdateMatchDetails(
                        match.id, league, home, away, kickoff, handicap, goalLine, bodyOdds, goalOdds,
                        status, hScore, aScore, oneExpKyay, fffKyay, xBetOdds
                    )
                    onSetMatchVisibility(match.id, vis == "public")
                }
                editingMatch = null
            },
            onRequestDelete = {
                deleteConfirmMatch = match
                editingMatch = null
            }
        )
    }

    deleteConfirmMatch?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmMatch = null },
            title = { Text("ပွဲစဉ် ဖျက်သိမ်းမည်လား?") },
            text = { Text("${target.homeTeam} vs ${target.awayTeam} ကို ဖျက်သိမ်းမည်ဖြစ်ပါသည်။") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMatch(target.id)
                        deleteConfirmMatch = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                ) {
                    Text("ဖျက်မည်")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmMatch = null }) { Text("မဖျက်တော့ပါ") }
            }
        )
    }

    if (showSyncConfirm) {
        ConfirmAutoSyncDialog(
            boardTitle = boardTitle,
            targetDateIso = adminDateFilter.ifBlank { null },
            onDismiss = { showSyncConfirm = false },
            onConfirm = {
                showSyncConfirm = false
                onSyncNow(adminDateFilter.ifBlank { null })
            }
        )
    }

    if (showSheetDialog) {
        MatchSheetSyncDialog(
            boardMode = boardMode,
            boardConfig = boardConfig,
            matchesToExport = filteredMatches,
            busy = busy,
            onDismiss = { showSheetDialog = false },
            onSaveSheetUrl = onSaveSheetUrl,
            onSyncFromSheetUrl = { url ->
                onSyncMatchesFromSheet(boardMode, url)
                showSheetDialog = false
            },
            onImportCsvText = { csvText ->
                onImportCsvText(boardMode, csvText)
                showSheetDialog = false
            },
            onPushToWebhook = onPushToWebhook
        )
    }
    if (showLeagueFilterDialog) {
        val allDefaults = FootballFeedService.DEFAULT_LEAGUE_OPTIONS
        SportsLeagueFilterDialog(
            totalCount = boardMatches.size,
            availableLeagues = boardMatches.map { FootballFeedService.canonicalLeagueName(it.league) }.distinct(),
            selectedLeague = null,
            onSelectLeague = { lg ->
                selectedAdminLeagues = if (lg == null) null else setOf(lg)
            },
            selectedLeagues = selectedAdminLeagues ?: allDefaults.toSet(),
            onSelectLeagues = { nextSet ->
                selectedAdminLeagues = if (nextSet.size >= allDefaults.size) null else nextSet
            },
            onDismiss = { showLeagueFilterDialog = false }
        )
    }
}

@Composable
fun MatchSheetSyncDialog(
    boardMode: String,
    boardConfig: BoardConfig,
    matchesToExport: List<SportMatch>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSaveSheetUrl: (String) -> Unit,
    onSyncFromSheetUrl: (String) -> Unit,
    onImportCsvText: (String) -> Unit,
    onPushToWebhook: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var sheetUrlInput by remember(boardConfig.googleSheetCsvUrl) { mutableStateOf(boardConfig.googleSheetCsvUrl) }
    var csvTextInput by remember(boardMode) { mutableStateOf("") }
    val exportedCsv = remember(matchesToExport) { MatchSheetCsvCodec.exportToCsv(matchesToExport) }
    val exportedMyanmarSheetCsv = remember(matchesToExport) { MatchSheetCsvCodec.exportToMyanmarSheetCsv(matchesToExport) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Google Sheet / ကွန်ပျူတာ Excel ဖြင့် ပြင်ဆင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "၁) လက်ရှိပွဲစဉ် A–P 16-Col CSV ကို Copy ကူး၍ Google Sheet / Excel ထဲ Paste လုပ်ပြီး လွယ်ကူစွာ ပြင်ဆင်နိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(exportedMyanmarSheetCsv))
                            Toast.makeText(context, "A–P ဇယား (${matchesToExport.size} ပွဲ) CSV Copy ကူးပြီးပါပြီ", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).testTag("sheet_copy_ap_csv_$boardMode")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("A–P Copy (${matchesToExport.size})", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { csvTextInput = exportedMyanmarSheetCsv },
                        modifier = Modifier.weight(1f).testTag("sheet_load_current_csv_$boardMode")
                    ) {
                        Text("A–P ထည့်", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(exportedCsv))
                        Toast.makeText(context, "Standard CSV (${matchesToExport.size} ပွဲ) Copy ကူးပြီးပါပြီ", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sheet_copy_export_csv_$boardMode")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Standard CSV Copy (${matchesToExport.size})", maxLines = 1)
                }

                HorizontalDivider()

                Text(
                    text = "၂) Google Sheet Link မှ တိုက်ရိုက်ဆွဲယူရန် (Published CSV / Share Link):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = sheetUrlInput,
                    onValueChange = { sheetUrlInput = it },
                    label = { Text("Google Sheet CSV URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sheet_url_input_$boardMode")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveSheetUrl(sheetUrlInput) },
                        enabled = !busy && sheetUrlInput.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("sheet_save_url_$boardMode")
                    ) {
                        Text("Link သိမ်း", maxLines = 1)
                    }
                    Button(
                        onClick = { onSyncFromSheetUrl(sheetUrlInput) },
                        enabled = !busy && sheetUrlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark),
                        modifier = Modifier.weight(1f).testTag("sheet_pull_url_$boardMode")
                    ) {
                        Text("Sheet မှ ဆွဲယူ", maxLines = 1)
                    }
                }
                val directSheetUrl = boardConfig.googleSheetEditUrl.ifBlank {
                    FootballFeedService.normalizeGoogleSheetEditUrl(sheetUrlInput)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (directSheetUrl.isNotBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(directSheetUrl)))
                                }.onFailure {
                                    Toast.makeText(context, "Google Sheet ဖွင့်၍မရပါ", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Google Sheet Link အရင်ထည့်ပါ", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !busy && directSheetUrl.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("sheet_dialog_open_google_$boardMode")
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Google Sheet ဖွင့်", maxLines = 1)
                    }
                    if (onPushToWebhook != null && boardConfig.googleSheetWebhookUrl.isNotBlank()) {
                        Button(
                            onClick = onPushToWebhook,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = InkDark),
                            modifier = Modifier.weight(1f).testTag("sheet_dialog_push_webhook_$boardMode")
                        ) {
                            Text("Sheet သို့ Push", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "၃) Excel / Google Sheet မှ Copy ကူးထားသော ဇယား (CSV / TSV) ကို Paste ထည့်သွင်းရန်:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = csvTextInput,
                    onValueChange = { csvTextInput = it },
                    label = { Text("CSV / Excel Data Paste ထည့်ပါ") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("sheet_csv_paste_input_$boardMode")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportCsvText(csvTextInput) },
                enabled = !busy && csvTextInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmeraldDark),
                modifier = Modifier.testTag("sheet_import_csv_confirm_$boardMode")
            ) {
                Text("CSV/Excel ထည့်သွင်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်မည်") }
        }
    )
}
