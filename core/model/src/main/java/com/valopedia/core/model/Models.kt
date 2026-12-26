package com.valopedia.core.model

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dynamicColor: Boolean = false,
    val spoilerFree: Boolean = false
)

enum class MatchStatus {
    LIVE,
    UPCOMING,
    COMPLETED
}

enum class EventStatus {
    ONGOING,
    UPCOMING,
    COMPLETED
}

enum class RankingRegion(val displayName: String, val slug: String, val shortCode: String) {
    NORTH_AMERICA("North America", "north-america", "NA"),
    EMEA("EMEA", "europe", "EMEA"),
    APAC("Asia-Pacific", "asia-pacific", "APAC"),
    CHINA("China", "china", "CN"),
    KOREA("Korea", "korea", "KR"),
    JAPAN("Japan", "japan", "JP"),
    BRAZIL("Brazil", "brazil", "BR"),
    LA_NORTH("LATAM North", "la-n", "LA-N"),
    LA_SOUTH("LATAM South", "la-s", "LA-S"),
    OCEANIA("Oceania", "oceania", "OCE"),
    MENA("MENA", "mena", "MENA"),
    GAME_CHANGERS("Game Changers", "gc", "GC"),
    COLLEGIATE("Collegiate", "collegiate", "COL")
}

enum class StatsRegion(val displayName: String, val queryValue: String, val shortCode: String) {
    ALL("All Regions", "", "ALL"),
    AMERICAS("Americas", "americas", "AMER"),
    EMEA("EMEA", "emea", "EMEA"),
    PACIFIC("Pacific", "pacific", "PAC"),
    CHINA("China", "china", "CN"),
    INTERNATIONAL("International", "intl", "INTL")
}

enum class StatsTimespan(val displayName: String, val queryValue: String) {
    DAYS_30("30d", "30d"),
    DAYS_60("60d", "60d"),
    DAYS_90("90d", "90d"),
    YEAR_2026("2026", "2026"),
    YEAR_2025("2025", "2025"),
    ALL_TIME("All", "all")
}

enum class StatsSortField(val label: String) {
    RATING("Rating"),
    ACS("ACS"),
    KD("K:D"),
    KAST("KAST"),
    ADR("ADR"),
    HS("HS%"),
    CLUTCH("Clutch%")
}

data class NewsArticle(
    val id: String,
    val title: String,
    val description: String,
    val date: String,
    val author: String,
    val regionCode: String,
    val url: String
)

data class EsportsEvent(
    val id: String,
    val title: String,
    val status: EventStatus,
    val prize: String,
    val dates: String,
    val regionCode: String,
    val thumbnailUrl: String,
    val url: String
)

data class MatchItem(
    val id: String,
    val dateHeader: String,
    val timeLabel: String,
    val team1Name: String,
    val team2Name: String,
    val team1Flag: String,
    val team2Flag: String,
    val team1Score: String,
    val team2Score: String,
    val team1Winner: Boolean,
    val team2Winner: Boolean,
    val status: MatchStatus,
    val statusLabel: String,
    val etaLabel: String,
    val eventName: String,
    val seriesLabel: String,
    val eventIconUrl: String,
    val url: String
)

data class RankedTeam(
    val id: String,
    val rank: Int,
    val name: String,
    val region: RankingRegion,
    val country: String,
    val logoUrl: String,
    val rating: String,
    val record: String,
    val streak: String,
    val earnings: String,
    val lastPlayedWhen: String,
    val lastOpponentName: String,
    val lastOpponentLogoUrl: String,
    val lastMatchUrl: String,
    val teamUrl: String
)

data class AgentPick(
    val name: String,
    val iconUrl: String,
    val pickPercent: String
)

data class PlayerStat(
    val id: String,
    val playerName: String,
    val org: String,
    val flagCode: String,
    val region: StatsRegion,
    val profileUrl: String,
    val agents: List<AgentPick>,
    val maps: String,
    val rounds: String,
    val rating: String,
    val acs: String,
    val kd: String,
    val kast: String,
    val adr: String,
    val kpr: String,
    val apr: String,
    val fkfd: String,
    val fkPercent: String,
    val fdPercent: String,
    val hsPercent: String,
    val clutchPercent: String,
    val clutchesWonTotal: String,
    val kMax: String,
    val kills: String,
    val deaths: String,
    val assists: String
)

data class HealthCheckResult(
    val targetName: String,
    val url: String,
    val isHealthy: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val message: String,
    val checkedAtMillis: Long
)

data class FavoriteTeam(
    val key: String,
    val name: String,
    val regionSlug: String,
    val regionName: String,
    val logoUrl: String,
    val rank: Int,
    val country: String,
    val record: String,
    val earnings: String,
    val teamUrl: String
)

sealed class DetailTarget {
    data class Match(val item: MatchItem) : DetailTarget()
    data class MatchLink(val url: String, val label: String) : DetailTarget()
    data class Event(val item: EsportsEvent) : DetailTarget()
    data class News(val item: NewsArticle) : DetailTarget()
    data class Team(val item: RankedTeam) : DetailTarget()
    data class TeamLink(val url: String, val label: String) : DetailTarget()
    data class Player(val item: PlayerStat) : DetailTarget()
    data class PlayerLink(val url: String, val label: String) : DetailTarget()
}
