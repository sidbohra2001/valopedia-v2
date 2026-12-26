package com.valopedia.core.network

import com.valopedia.core.model.AgentPick
import com.valopedia.core.model.EsportsEvent
import com.valopedia.core.model.EventStatus
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.model.NewsArticle
import com.valopedia.core.model.PlayerStat
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.model.StatsRegion
import com.valopedia.core.model.VlrFormatters
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Pure Jsoup HTML parsers matched against live https://www.vlr.gg DOM (verified Dec 2026).
 * Easily unit-tested with HTML fixtures without hitting the network.
 */
object VlrHtmlParser {

    fun parseNews(html: String): List<NewsArticle> {
        val doc: Document = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val items = doc.select("div.wf-card a.wf-module-item[href]")
        return items.mapNotNull { el ->
            val href = el.attr("href").trim()
            if (href.isEmpty() || href.startsWith("#")) return@mapNotNull null

            val titleEl = el.selectFirst("div[style*=font-weight: 700]")
                ?: el.selectFirst("div > div")
            val title = titleEl?.text()?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null

            val contentDivs = el.selectFirst("div")?.children()?.filter { it.tagName() == "div" }.orEmpty()
            val description = contentDivs.getOrNull(1)?.text()?.trim().orEmpty()
            val metaText = el.selectFirst("div.ge-text-light")?.text()?.replace('\u00A0', ' ')?.trim().orEmpty()
            val parts = metaText.split("•").map { it.trim() }.filter { it.isNotEmpty() }
            val date = parts.firstOrNull { !it.startsWith("by ", ignoreCase = true) }.orEmpty()
            val author = parts.firstOrNull { it.startsWith("by ", ignoreCase = true) }
                ?.removePrefix("by ")?.removePrefix("BY ")?.trim().orEmpty()
            val flagClass = el.selectFirst("i.flag")?.className()

            NewsArticle(
                id = href,
                title = title,
                description = description,
                date = date,
                author = author.ifEmpty { "VLR.gg" },
                regionCode = VlrFormatters.extractFlagCode(flagClass),
                url = VlrFormatters.normalizeVlrUrl(href)
            )
        }
    }

    fun parseEvents(html: String): List<EsportsEvent> {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val cards = doc.select("a.event-item[href]")
        return cards.mapNotNull { el ->
            val href = el.attr("href").trim()
            val title = el.selectFirst("div.event-item-title")?.text()?.trim().orEmpty()
            if (href.isEmpty() || title.isEmpty()) return@mapNotNull null

            val statusRaw = el.selectFirst("span.event-item-desc-item-status")?.text()?.trim()?.lowercase().orEmpty()
            val status = when {
                statusRaw.contains("ongoing") || statusRaw.contains("live") -> EventStatus.ONGOING
                statusRaw.contains("completed") -> EventStatus.COMPLETED
                else -> EventStatus.UPCOMING
            }

            val prize = el.selectFirst("div.event-item-desc-item.mod-prize")?.ownText()?.trim().orEmpty()
            val dates = el.selectFirst("div.event-item-desc-item.mod-dates")?.ownText()?.trim().orEmpty()
            val flagClass = el.selectFirst("div.event-item-desc-item.mod-location i.flag")?.className()
            val thumb = el.selectFirst("div.event-item-thumb img")?.attr("src").orEmpty()

            EsportsEvent(
                id = href,
                title = title,
                status = status,
                prize = prize.ifEmpty { "TBA" },
                dates = dates.ifEmpty { "TBA" },
                regionCode = VlrFormatters.extractFlagCode(flagClass),
                thumbnailUrl = VlrFormatters.normalizeAssetUrl(thumb),
                url = VlrFormatters.normalizeVlrUrl(href)
            )
        }
    }

    fun parseMatches(html: String, defaultStatus: MatchStatus): List<MatchItem> {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val result = mutableListOf<MatchItem>()

        var currentDate = ""
        val children = doc.select("div.wf-label.mod-large, div.wf-card")
        for (el in children) {
            if (el.hasClass("wf-label")) {
                val label = el.ownText().trim()
                if (label.isNotEmpty() && !label.contains("events", ignoreCase = true)) {
                    currentDate = label
                }
                continue
            }
            val matchLinks = el.select("a.match-item[href]")
            if (matchLinks.isEmpty()) continue
            for (card in matchLinks) {
                parseMatchCard(card, currentDate, defaultStatus)?.let(result::add)
            }
        }

        // Fallback if layout omits sibling wf-card grouping
        if (result.isEmpty()) {
            doc.select("a.match-item[href]").forEach { card ->
                parseMatchCard(card, "", defaultStatus)?.let(result::add)
            }
        }
        return result
    }

    private fun parseMatchCard(card: Element, dateHeader: String, defaultStatus: MatchStatus): MatchItem? {
        val href = card.attr("href").trim()
        if (href.isEmpty()) return null

        val teams = card.select("div.match-item-vs-team")
        if (teams.size < 2) return null

        val t1 = teams[0]
        val t2 = teams[1]

        val team1Name = t1.selectFirst("div.text-of")?.text()?.trim().orEmpty().ifEmpty { "TBD" }
        val team2Name = t2.selectFirst("div.text-of")?.text()?.trim().orEmpty().ifEmpty { "TBD" }
        val team1Flag = VlrFormatters.extractFlagCode(t1.selectFirst("span.flag")?.className())
        val team2Flag = VlrFormatters.extractFlagCode(t2.selectFirst("span.flag")?.className())
        val rawScore1 = t1.selectFirst("div.match-item-vs-team-score")?.text()?.trim().orEmpty()
        val rawScore2 = t2.selectFirst("div.match-item-vs-team-score")?.text()?.trim().orEmpty()
        val score1 = rawScore1.replace("–", "-").ifEmpty { "-" }
        val score2 = rawScore2.replace("–", "-").ifEmpty { "-" }

        val mlStatus = card.selectFirst("div.ml-status")?.text()?.trim().orEmpty()
        val mlEta = card.selectFirst("div.ml-eta")?.text()?.trim().orEmpty()
        val status = when {
            mlStatus.equals("LIVE", ignoreCase = true) -> MatchStatus.LIVE
            mlStatus.equals("Completed", ignoreCase = true) -> MatchStatus.COMPLETED
            mlStatus.equals("Upcoming", ignoreCase = true) -> MatchStatus.UPCOMING
            else -> defaultStatus
        }

        val eventEl = card.selectFirst("div.match-item-event")
        val seriesLabel = eventEl?.selectFirst("div.match-item-event-series")?.text()?.trim().orEmpty()
        val eventName = eventEl?.ownText()?.trim().orEmpty()
        val iconSrc = card.selectFirst("div.match-item-icon img")?.attr("src").orEmpty()
        val timeLabel = card.selectFirst("div.match-item-time")?.text()?.trim().orEmpty()

        return MatchItem(
            id = href,
            dateHeader = dateHeader.ifEmpty { "Matches" },
            timeLabel = timeLabel,
            team1Name = team1Name,
            team2Name = team2Name,
            team1Flag = team1Flag,
            team2Flag = team2Flag,
            team1Score = score1,
            team2Score = score2,
            team1Winner = t1.hasClass("mod-winner"),
            team2Winner = t2.hasClass("mod-winner"),
            status = status,
            statusLabel = mlStatus.ifEmpty { status.name },
            etaLabel = mlEta,
            eventName = eventName,
            seriesLabel = seriesLabel,
            eventIconUrl = VlrFormatters.normalizeAssetUrl(iconSrc),
            url = VlrFormatters.normalizeVlrUrl(href)
        )
    }

    fun parseRankings(html: String, region: RankingRegion): List<RankedTeam> {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val rows = doc.select("div.rank-item")
        return rows.mapIndexedNotNull { idx, row ->
            val rankText = row.selectFirst("div.rank-item-rank-num")?.text()?.trim().orEmpty()
            val rank = rankText.toIntOrNull() ?: (idx + 1)
            val teamLink = row.selectFirst("a.rank-item-team[href]")
            val teamHref = teamLink?.attr("href")?.trim().orEmpty()
            val nameEl = teamLink?.selectFirst("div.ge-text")
            val teamName = nameEl?.ownText()?.trim().orEmpty()
            if (teamName.isEmpty()) return@mapIndexedNotNull null

            val country = teamLink?.selectFirst("div.rank-item-team-country")?.text()?.trim().orEmpty()
            val logoSrc = teamLink?.selectFirst("img")?.attr("src").orEmpty()
            val rating = row.selectFirst("div.rank-item-rating")?.text()?.trim().orEmpty()
            val lastLink = row.selectFirst("a.rank-item-last")
            val lastWhen = lastLink?.selectFirst("div.rank-item-last-when")?.text()?.trim().orEmpty()
            val lastOppName = lastLink?.selectFirst("span.rank-item-last-name")?.text()?.trim().orEmpty()
            val lastOppLogo = lastLink?.selectFirst("img")?.attr("src").orEmpty()
            val lastMatchHref = lastLink?.attr("href")?.trim().orEmpty()
            val streak = row.selectFirst("div.rank-item-streak")?.text()?.trim().orEmpty()
            val record = row.selectFirst("div.rank-item-record")?.text()?.trim().orEmpty()
            val earnings = row.selectFirst("div.rank-item-earnings")?.text()?.trim().orEmpty()

            RankedTeam(
                id = "${region.slug}_${teamHref.ifEmpty { teamName }}",
                rank = rank,
                name = teamName,
                region = region,
                country = country,
                logoUrl = VlrFormatters.normalizeAssetUrl(logoSrc),
                rating = rating.ifEmpty { "—" },
                record = record.ifEmpty { "—" },
                streak = streak,
                earnings = earnings.ifEmpty { "—" },
                lastPlayedWhen = lastWhen,
                lastOpponentName = lastOppName,
                lastOpponentLogoUrl = VlrFormatters.normalizeAssetUrl(lastOppLogo),
                lastMatchUrl = if (lastMatchHref.isNotEmpty()) VlrFormatters.normalizeVlrUrl(lastMatchHref) else "",
                teamUrl = VlrFormatters.normalizeVlrUrl(teamHref)
            )
        }
    }

    fun parseStats(html: String, region: StatsRegion): List<PlayerStat> {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val rows = doc.select("table#st-table tbody tr")
        return rows.mapNotNull { row ->
            val playerLink = row.selectFirst("td.mod-player a[href]")
            val playerName = row.selectFirst("div.st-pl-name")?.text()?.trim().orEmpty()
            if (playerName.isEmpty()) return@mapNotNull null

            val profileHref = playerLink?.attr("href")?.trim().orEmpty()
            val org = row.selectFirst("div.st-pl-country")?.text()?.trim().orEmpty()
            val flagClass = row.selectFirst("td.mod-player i.flag")?.className()

            val agents = row.select("td.mod-agents span.st-agent").mapNotNull { agentEl ->
                val src = agentEl.selectFirst("img")?.attr("src").orEmpty()
                val pct = agentEl.selectFirst("span.st-agent-n")?.text()?.trim().orEmpty()
                if (src.isEmpty()) return@mapNotNull null
                val name = src.substringAfterLast("/").substringBeforeLast(".")
                    .replaceFirstChar { it.uppercase() }
                AgentPick(
                    name = name,
                    iconUrl = VlrFormatters.normalizeAssetUrl(src),
                    pickPercent = pct
                )
            }

            fun col(name: String): String = row.selectFirst("td[data-col=$name]")?.text()?.trim().orEmpty().ifEmpty { "—" }

            PlayerStat(
                id = "${region.queryValue}_${profileHref.ifEmpty { playerName }}",
                playerName = playerName,
                org = org.ifEmpty { "FA" },
                flagCode = VlrFormatters.extractFlagCode(flagClass),
                region = region,
                profileUrl = VlrFormatters.normalizeVlrUrl(profileHref),
                agents = agents,
                maps = col("maps"),
                rounds = col("rnd"),
                rating = col("rating"),
                acs = col("acs"),
                kd = col("kd"),
                kast = col("kast"),
                adr = col("adr"),
                kpr = col("kpr"),
                apr = col("apr"),
                fkfd = col("fkfd"),
                fkPercent = col("fkpr"),
                fdPercent = col("fdpr"),
                hsPercent = col("hsp"),
                clutchPercent = col("clp"),
                clutchesWonTotal = col("cl"),
                kMax = col("kmax"),
                kills = col("k"),
                deaths = col("d"),
                assists = col("a")
            )
        }
    }
}
