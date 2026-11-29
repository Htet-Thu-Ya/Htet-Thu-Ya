package com.example.data.network

import com.example.data.model.H2HMatchSummary
import com.example.data.model.H2HPastMatch
import com.example.data.model.SportMatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class H2HMatchAnalyzer(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchH2HAndForm(
        match: SportMatch,
        localMatches: List<SportMatch>
    ): H2HMatchSummary = withContext(Dispatchers.IO) {
        val h2hList = mutableListOf<H2HPastMatch>()
        val homeForm = mutableListOf<String>()
        val awayForm = mutableListOf<String>()

        coroutineScope {
            val h2hJob = async { queryH2HEvents(match.homeTeam, match.awayTeam) }
            val homeJob = async { queryTeamLast5Form(match.homeTeam) }
            val awayJob = async { queryTeamLast5Form(match.awayTeam) }

            h2hList.addAll(h2hJob.await())
            homeForm.addAll(homeJob.await())
            awayForm.addAll(awayJob.await())
        }

        // Supplement from local finished matches if remote H2H / form is empty
        val finishedLocal = localMatches
            .filter { it.status == "finished" }
            .sortedByDescending { it.kickoffEpochMs }

        if (h2hList.isEmpty()) {
            finishedLocal.filter { lm ->
                (FootballFeedService.fuzzyTeamMatches(lm.homeTeam, match.homeTeam) &&
                    FootballFeedService.fuzzyTeamMatches(lm.awayTeam, match.awayTeam)) ||
                    (FootballFeedService.fuzzyTeamMatches(lm.homeTeam, match.awayTeam) &&
                        FootballFeedService.fuzzyTeamMatches(lm.awayTeam, match.homeTeam))
            }.take(5).forEach { lm ->
                h2hList.add(
                    H2HPastMatch(
                        dateLabel = lm.matchDate.ifBlank { lm.kickoffLabel },
                        league = lm.league,
                        homeName = lm.homeTeam,
                        awayName = lm.awayTeam,
                        homeScore = lm.homeScore.toInt(),
                        awayScore = lm.awayScore.toInt()
                    )
                )
            }
        }

        if (homeForm.isEmpty()) {
            extractLocalForm(match.homeTeam, finishedLocal, homeForm)
        }
        if (awayForm.isEmpty()) {
            extractLocalForm(match.awayTeam, finishedLocal, awayForm)
        }

        val summaryNote = if (h2hList.isEmpty() && homeForm.isEmpty() && awayForm.isEmpty()) {
            "ယခင်တွေ့ဆုံမှု မှတ်တမ်း မရှိသေးပါ (သို့) တိုက်ရိုက် API မှ ဒေတာ မရရှိသေးပါ"
        } else {
            "နောက်ဆုံး တွေ့ဆုံမှု ${h2hList.size} ပွဲနှင့် လတ်တလော ခြေစွမ်းမှတ်တမ်း"
        }

        H2HMatchSummary(
            homeTeam = match.homeTeam,
            awayTeam = match.awayTeam,
            headToHead = h2hList.take(6),
            homeRecentForm = homeForm.take(5),
            awayRecentForm = awayForm.take(5),
            summaryNote = summaryNote
        )
    }

    private fun extractLocalForm(
        teamName: String,
        finishedLocal: List<SportMatch>,
        out: MutableList<String>
    ) {
        finishedLocal.filter { lm ->
            FootballFeedService.fuzzyTeamMatches(lm.homeTeam, teamName) ||
                FootballFeedService.fuzzyTeamMatches(lm.awayTeam, teamName)
        }.take(5).forEach { lm ->
            val isHome = FootballFeedService.fuzzyTeamMatches(lm.homeTeam, teamName)
            val diff = if (isHome) lm.homeScore - lm.awayScore else lm.awayScore - lm.homeScore
            out.add(
                when {
                    diff > 0 -> "W"
                    diff < 0 -> "L"
                    else -> "D"
                }
            )
        }
    }

    private fun queryH2HEvents(homeTeam: String, awayTeam: String): List<H2HPastMatch> {
        val queries = listOf("${homeTeam}_vs_${awayTeam}", "${awayTeam}_vs_${homeTeam}")
        val seenIds = hashSetOf<String>()
        val results = mutableListOf<H2HPastMatch>()
        for (q in queries) {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val body = httpGet("https://www.thesportsdb.com/api/v1/json/3/searchevents.php?e=$encoded") ?: continue
            val events = runCatching { JSONObject(body).optJSONArray("event") ?: JSONObject(body).optJSONArray("events") }.getOrNull()
                ?: continue
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val id = ev.optString("idEvent").trim()
                if (id.isNotBlank() && !seenIds.add(id)) continue
                val hsStr = ev.optString("intHomeScore").trim()
                val asStr = ev.optString("intAwayScore").trim()
                val hs = hsStr.toIntOrNull() ?: continue
                val aws = asStr.toIntOrNull() ?: continue
                val hName = ev.optString("strHomeTeam").trim()
                val aName = ev.optString("strAwayTeam").trim()
                if (hName.isBlank() || aName.isBlank()) continue
                results.add(
                    H2HPastMatch(
                        dateLabel = ev.optString("dateEvent").trim().ifBlank { "-" },
                        league = ev.optString("strLeague").trim().ifBlank { "Football" },
                        homeName = hName,
                        awayName = aName,
                        homeScore = hs,
                        awayScore = aws
                    )
                )
            }
        }
        return results.sortedByDescending { it.dateLabel }.take(6)
    }

    private fun queryTeamLast5Form(teamName: String): List<String> {
        val encoded = URLEncoder.encode(teamName.trim(), "UTF-8")
        val searchBody = httpGet("https://www.thesportsdb.com/api/v1/json/3/searchteams.php?t=$encoded")
            ?: return emptyList()
        val teams = runCatching { JSONObject(searchBody).optJSONArray("teams") }.getOrNull() ?: return emptyList()
        var teamId = ""
        for (i in 0 until teams.length()) {
            val t = teams.optJSONObject(i) ?: continue
            val sport = t.optString("strSport")
            if (sport.equals("Soccer", ignoreCase = true) || sport.equals("Football", ignoreCase = true)) {
                teamId = t.optString("idTeam").trim()
                break
            }
        }
        if (teamId.isBlank()) return emptyList()

        val lastBody = httpGet("https://www.thesportsdb.com/api/v1/json/3/eventslast.php?id=$teamId")
            ?: return emptyList()
        val results = runCatching { JSONObject(lastBody).optJSONArray("results") }.getOrNull() ?: return emptyList()
        val form = mutableListOf<String>()
        for (i in 0 until results.length().coerceAtMost(5)) {
            val ev = results.optJSONObject(i) ?: continue
            val hs = ev.optString("intHomeScore").trim().toIntOrNull() ?: continue
            val aws = ev.optString("intAwayScore").trim().toIntOrNull() ?: continue
            val isHome = ev.optString("idHomeTeam").trim() == teamId ||
                FootballFeedService.fuzzyTeamMatches(ev.optString("strHomeTeam"), teamName)
            val diff = if (isHome) hs - aws else aws - hs
            form.add(
                when {
                    diff > 0 -> "W"
                    diff < 0 -> "L"
                    else -> "D"
                }
            )
        }
        return form
    }

    private fun httpGet(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "LoTaYa-Android/5.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
