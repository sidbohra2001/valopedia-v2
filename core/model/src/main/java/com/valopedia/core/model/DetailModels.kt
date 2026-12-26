package com.valopedia.core.model

data class NewsPage(
    val page: Int,
    val totalPages: Int,
    val articles: List<NewsArticle>
)

sealed class ArticleBlock {
    data class Paragraph(val text: String) : ArticleBlock()
    data class Heading(val text: String) : ArticleBlock()
    data class Quote(val text: String) : ArticleBlock()
    data class Image(val url: String, val caption: String = "") : ArticleBlock()
}

data class ArticleDetail(
    val title: String,
    val author: String,
    val publishedLabel: String,
    val eventName: String,
    val blocks: List<ArticleBlock>
)

data class PlayerStatSplit(
    val rating: String = "—",
    val acs: String = "—",
    val kills: String = "—",
    val deaths: String = "—",
    val assists: String = "—",
    val kdDiff: String = "—",
    val kast: String = "—",
    val adr: String = "—",
    val hsPercent: String = "—",
    val firstKills: String = "—",
    val firstDeaths: String = "—",
    val fkDiff: String = "—"
)

data class MapPlayerRow(
    val name: String,
    val teamTag: String,
    val teamSide: Int = 0,
    val flagCode: String = "",
    val agentIcons: List<String>,
    val rating: String,
    val acs: String,
    val kills: String,
    val deaths: String,
    val assists: String,
    val kdDiff: String = "—",
    val kast: String,
    val adr: String,
    val hsPercent: String,
    val firstKills: String = "—",
    val firstDeaths: String = "—",
    val fkDiff: String = "—",
    val attack: PlayerStatSplit = PlayerStatSplit(),
    val defense: PlayerStatSplit = PlayerStatSplit(),
    val playerUrl: String
)

data class MapScoreboard(
    val gameId: String,
    val mapName: String,
    val duration: String,
    val team1Name: String,
    val team1Score: String,
    val team1HalfSummary: String,
    val team2Name: String,
    val team2Score: String,
    val team2HalfSummary: String,
    val team1Winner: Boolean,
    val team2Winner: Boolean,
    val players: List<MapPlayerRow>
)

data class StreamLink(
    val name: String,
    val platform: String,
    val type: String,
    val flagCode: String,
    val isOffline: Boolean,
    val url: String
)

data class MatchDetail(
    val eventName: String,
    val seriesLabel: String,
    val statusNote: String,
    val dateLabel: String,
    val team1Name: String,
    val team1LogoUrl: String,
    val team1Url: String,
    val team1Score: String,
    val team2Name: String,
    val team2LogoUrl: String,
    val team2Url: String,
    val team2Score: String,
    val team1Winner: Boolean,
    val team2Winner: Boolean,
    val vetoNote: String,
    val streams: List<StreamLink> = emptyList(),
    val maps: List<MapScoreboard>
)

data class EventRosterPlayer(
    val name: String,
    val flagCode: String,
    val playerUrl: String
)

data class EventTeamEntry(
    val name: String,
    val logoUrl: String = "",
    val teamUrl: String,
    val players: List<EventRosterPlayer>
)

data class EventDetail(
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val prize: String,
    val dates: String,
    val location: String,
    val teams: List<EventTeamEntry>
)

data class TeamRosterMember(
    val alias: String,
    val realName: String,
    val flagCode: String,
    val photoUrl: String,
    val role: String,
    val playerUrl: String
)

data class MiniMatch(
    val eventName: String,
    val stageLabel: String,
    val team1Name: String,
    val team1LogoUrl: String,
    val team2Name: String,
    val team2LogoUrl: String,
    val resultLabel: String,
    val isWin: Boolean?,
    val matchUrl: String
)

data class TeamDetail(
    val name: String,
    val tag: String,
    val logoUrl: String,
    val country: String,
    val rankLabel: String,
    val ratingLabel: String,
    val earnings: String,
    val roster: List<TeamRosterMember>,
    val matches: List<MiniMatch>
)

data class PlayerAgentStat(
    val agentName: String,
    val iconUrl: String,
    val usage: String,
    val rounds: String,
    val rating: String,
    val acs: String,
    val kd: String,
    val kast: String,
    val adr: String
)

data class PlayerProfileDetail(
    val handle: String,
    val realName: String,
    val country: String,
    val photoUrl: String,
    val currentTeamName: String,
    val currentTeamUrl: String,
    val currentTeamLogoUrl: String,
    val totalWinnings: String,
    val agentStats: List<PlayerAgentStat>,
    val recentMatches: List<MiniMatch>
)
