package dev.paw.launcher

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Upcoming football matches from TheSportsDB (free key). Small, cache-friendly, no account needed. */
internal object Soccer {
    data class League(val id: String, val name: String)

    data class Match(
        val league: String,
        val home: String,
        val away: String,
        val utcMillis: Long,
        val homeScore: String?,
        val awayScore: String?,
        val status: String, // NS, LIVE/1H/2H/HT, FT, PST, etc.
    )

    // Curated catalog. IDs are TheSportsDB league IDs.
    val CATALOG = listOf(
        League("4497", "Liga BetPlay"),
        League("4350", "Liga MX"),
        League("4501", "Copa Libertadores"),
        League("4480", "Champions League"),
        League("4481", "Europa League"),
        League("4335", "LaLiga"),
        League("4328", "Premier League"),
        League("4332", "Serie A"),
        League("4331", "Bundesliga"),
        League("4334", "Ligue 1"),
    )
    val DEFAULT = linkedSetOf("4497")
    private const val KEY = "123" // TheSportsDB public test key

    fun leagueName(id: String) = CATALOG.firstOrNull { it.id == id }?.name ?: id

    /** Fetch next + recent past matches for the given league IDs, sorted by kickoff time. */
    fun nextMatches(leagueIds: Collection<String>, limit: Int = 10): List<Match> {
        val out = ArrayList<Match>()
        for (id in leagueIds) {
            val league = leagueName(id)
            try {
                val json = getJson("https://www.thesportsdb.com/api/v1/json/$KEY/eventsnextleague.php?id=$id")
                val arr = json.optJSONArray("events")
                if (arr != null) for (i in 0 until arr.length()) {
                    parse(arr.getJSONObject(i), league)?.let { out.add(it) }
                }
            } catch (_: Exception) { }
            try {
                val json = getJson("https://www.thesportsdb.com/api/v1/json/$KEY/eventspastleague.php?id=$id")
                val arr = json.optJSONArray("events")
                if (arr != null) for (i in 0 until arr.length()) {
                    parse(arr.getJSONObject(i), league)?.let { out.add(it) }
                }
            } catch (_: Exception) { }
        }
        return out.distinctBy { "${it.home}|${it.away}|${it.utcMillis}" }.sortedBy { it.utcMillis }.takeLast(limit * 2).take(limit)
    }

    private fun parse(e: JSONObject, leagueFallback: String): Match? {
        val home = e.optString("strHomeTeam").takeIf { it.isNotBlank() } ?: return null
        val away = e.optString("strAwayTeam").takeIf { it.isNotBlank() } ?: return null
        val league = e.optString("strLeague").takeIf { it.isNotBlank() }?.let { niceLeague(it, leagueFallback) } ?: leagueFallback
        val utcMillis = parseUtcMillis(e) ?: return null
        val status = e.optString("strStatus").ifBlank { "NS" }
        val hs = e.optString("intHomeScore").takeIf { it.isNotBlank() && it != "null" }
        val as_ = e.optString("intAwayScore").takeIf { it.isNotBlank() && it != "null" }
        return Match(league, home, away, utcMillis, hs, as_, status)
    }

    private fun niceLeague(api: String, fallback: String): String {
        // Prefer our curated short name when it matches the league we asked for.
        return fallback.ifBlank { api }
    }

    private fun parseUtcMillis(e: JSONObject): Long? {
        // Prefer strTimestamp (UTC). Format: "2026-12-05T21:00:00" or with Z.
        val ts = e.optString("strTimestamp").takeIf { it.isNotBlank() && it != "null" }
        if (ts != null) {
            try {
                val clean = if (ts.endsWith("Z")) ts else ts + "Z"
                return Instant.parse(clean).toEpochMilli()
            } catch (_: Exception) { }
        }
        // Fallback: dateEvent + strTime (UTC)
        val date = e.optString("dateEvent").takeIf { it.isNotBlank() && it != "null" } ?: return null
        val time = e.optString("strTime").takeIf { it.isNotBlank() && it != "null" } ?: "00:00:00"
        return try {
            val clean = if (time.count { it == ':' } == 1) "$time:00" else time
            Instant.parse("${date}T${clean}Z").toEpochMilli()
        } catch (_: Exception) { null }
    }

    private fun getJson(url: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("User-Agent", "PawLauncher/1.0")
        }
        return conn.inputStream.use { JSONObject(it.readBytes().decodeToString()) }
    }

    fun formatLine(match: Match, nowMillis: Long, zone: ZoneId, locale: Locale, todayLabel: String, tomorrowLabel: String, liveLabel: String, finalLabel: String): String {
        val zdt = Instant.ofEpochMilli(match.utcMillis).atZone(zone)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val day = when (zdt.toLocalDate()) {
            now.toLocalDate() -> todayLabel
            now.toLocalDate().plusDays(1) -> tomorrowLabel
            else -> zdt.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))
        }
        val time = zdt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
        val status = match.status.uppercase(Locale.US)
        val live = status in setOf("1H", "2H", "HT", "LIVE", "IN PLAY", "BT", "ET", "P")
        val finished = status in setOf("FT", "AET", "PEN", "FINISHED")
        val middle = when {
            live && match.homeScore != null && match.awayScore != null -> "${match.homeScore}-${match.awayScore} · $liveLabel"
            live -> liveLabel
            finished && match.homeScore != null && match.awayScore != null -> "${match.homeScore}-${match.awayScore} · $finalLabel"
            else -> "$day $time"
        }
        return "${match.league}: ${match.home} vs ${match.away} · $middle"
    }

    private fun isLive(m: Match) = m.status.uppercase(Locale.US) in setOf("1H", "2H", "HT", "LIVE", "IN PLAY", "BT", "ET", "P")
    private fun isFinished(m: Match) = m.status.uppercase(Locale.US) in setOf("FT", "AET", "PEN", "FINISHED")

    /** Pick matches to show now: live, finished within 2h, then nearest upcoming. */
    fun pick(matches: List<Match>, nowMillis: Long): Match? = pickAll(matches, nowMillis).firstOrNull()

    fun pickAll(matches: List<Match>, nowMillis: Long): List<Match> {
        if (matches.isEmpty()) return emptyList()
        val live = matches.filter { isLive(it) }.sortedBy { it.utcMillis }
        val finishedRecent = matches.filter { isFinished(it) && it.utcMillis >= nowMillis - 4 * 3600_000L }.sortedByDescending { it.utcMillis }
        val upcoming = matches.filter { !isLive(it) && !isFinished(it) && it.utcMillis >= nowMillis - 30 * 60_000L }.sortedBy { it.utcMillis }
        val out = (live + finishedRecent + upcoming).distinct()
        return out.ifEmpty { matches.sortedByDescending { it.utcMillis }.take(1) }
    }

    /** Serialize/deserialize selected league IDs as a comma string. */
    fun encode(ids: Set<String>): String = ids.joinToString(",")
    fun decode(s: String?): Set<String> {
        val raw = s?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
        return raw.ifEmpty { DEFAULT }
    }
}
