package com.valopedia.core.network

import com.valopedia.core.model.ArticleBlock
import com.valopedia.core.model.ArticleDetail
import com.valopedia.core.model.EventDetail
import com.valopedia.core.model.EventRosterPlayer
import com.valopedia.core.model.EventTeamEntry
import com.valopedia.core.model.MapPlayerRow
import com.valopedia.core.model.MapScoreboard
import com.valopedia.core.model.MatchDetail
import com.valopedia.core.model.MiniMatch
import com.valopedia.core.model.PlayerAgentStat
import com.valopedia.core.model.PlayerProfileDetail
import com.valopedia.core.model.PlayerStatSplit
import com.valopedia.core.model.StreamLink
import com.valopedia.core.model.TeamDetail
import com.valopedia.core.model.TeamRosterMember
import com.valopedia.core.model.VlrFormatters
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * Jsoup parsers for full in-app rendering of VLR.gg articles, matches, events, teams, and players.
 * Eliminates all external browser/Custom Tabs redirections.
 */
object VlrDetailParser {

    fun parseNewsTotalPages(html: String): Int {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val nums = doc.select("a[href*=?page=]").mapNotNull { el ->
            val href = el.attr("href")
            Regex("[?&]page=(\\d+)").find(href)?.groupValues?.get(1)?.toIntOrNull()
        }
        return nums.maxOrNull()?.coerceAtLeast(1) ?: 1
    }

    fun parseArticle(html: String): ArticleDetail {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val title = doc.selectFirst("h1.wf-title.mod-article-title, h1.wf-title")?.text()?.trim().orEmpty()
        val author = doc.selectFirst("a.article-meta-author")?.text()?.trim().orEmpty().ifEmpty { "VLR.gg" }
        val timeEl = doc.selectFirst("div.article-meta time")
        val published = timeEl?.attr("title")?.takeIf { it.isNotBlank() }
            ?: timeEl?.text()?.trim().orEmpty()
        val eventName = doc.selectFirst("a.article-event-link div, a.article-event")?.text()?.trim().orEmpty()

        val body = doc.selectFirst("div.article-body")
        val blocks = mutableListOf<ArticleBlock>()
        if (body != null) {
            // Strip hover reference preview cards that clutter inline team/player names
            body.select("span.wf-hover-card, style, script").remove()
            for (child in body.children()) {
                when (child.tagName().lowercase()) {
                    "h1", "h2", "h3", "h4" -> {
                        val txt = child.text().trim()
                        if (txt.isNotEmpty()) blocks.add(ArticleBlock.Heading(txt))
                    }
                    "blockquote" -> {
                        val txt = child.text().trim()
                        if (txt.isNotEmpty()) blocks.add(ArticleBlock.Quote(txt))
                    }
                    "p" -> {
                        val imgs = child.select("img[src]")
                        val txt = child.text().replace(Regex("\\s+"), " ").trim()
                        if (txt.isNotEmpty()) blocks.add(ArticleBlock.Paragraph(txt))
                        imgs.forEach { img ->
                            val url = VlrFormatters.normalizeAssetUrl(img.attr("src"))
                            if (url.isNotEmpty()) blocks.add(ArticleBlock.Image(url, img.attr("alt").trim()))
                        }
                    }
                    "figure" -> {
                        val img = child.selectFirst("img[src]")
                        val url = img?.attr("src")?.let { VlrFormatters.normalizeAssetUrl(it) }.orEmpty()
                        val cap = child.selectFirst("figcaption")?.text()?.trim().orEmpty()
                        if (url.isNotEmpty()) blocks.add(ArticleBlock.Image(url, cap))
                    }
                    "ul", "ol" -> {
                        child.select("li").forEach { li ->
                            val txt = li.text().replace(Regex("\\s+"), " ").trim()
                            if (txt.isNotEmpty()) blocks.add(ArticleBlock.Paragraph("• $txt"))
                        }
                    }
                    else -> {
                        val img = child.selectFirst("img[src]")
                        if (img != null) {
                            val url = VlrFormatters.normalizeAssetUrl(img.attr("src"))
                            if (url.isNotEmpty()) blocks.add(ArticleBlock.Image(url, img.attr("alt").trim()))
                        } else {
                            val txt = child.text().replace(Regex("\\s+"), " ").trim()
                            if (txt.length > 25 && !child.hasClass("wf-card")) {
                                blocks.add(ArticleBlock.Paragraph(txt))
                            }
                        }
                    }
                }
            }
        }

        return ArticleDetail(
            title = title,
            author = author,
            publishedLabel = published,
            eventName = eventName,
            blocks = blocks
        )
    }

    fun parseMatchDetail(html: String): MatchDetail {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val eventName = doc.selectFirst("a.match-header-event div > div")?.text()?.trim()
            ?: doc.selectFirst("a.match-header-event")?.text()?.trim().orEmpty()
        val seriesLabel = doc.selectFirst("div.match-header-event-series")?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val statusNote = doc.selectFirst("div.match-header-vs-note")?.text()?.trim().orEmpty()
        val dateLabel = doc.select("div.match-header-date div.moment-tz-convert").joinToString(" • ") { it.text().trim() }
            .ifEmpty { doc.selectFirst("div.match-header-date")?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty() }
        val vetoNote = doc.selectFirst("div.match-header-note")?.text()?.trim().orEmpty()

        val teamLinks = doc.select("div.match-header-vs a.match-header-link")
        val t1El = teamLinks.getOrNull(0)
        val t2El = teamLinks.getOrNull(1)
        val team1Name = t1El?.selectFirst("div.wf-title-med")?.text()?.trim().orEmpty().ifEmpty { "TBD" }
        val team2Name = t2El?.selectFirst("div.wf-title-med")?.text()?.trim().orEmpty().ifEmpty { "TBD" }
        val team1Logo = VlrFormatters.normalizeAssetUrl(t1El?.selectFirst("img")?.attr("src"))
        val team2Logo = VlrFormatters.normalizeAssetUrl(t2El?.selectFirst("img")?.attr("src"))
        val team1Url = t1El?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()
        val team2Url = t2El?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()

        val scoreBox = doc.selectFirst("div.match-header-vs-score div.sp-hide")
            ?: doc.selectFirst("div.match-header-vs-score")
        val scoreSpans = scoreBox?.select("span[class*=match-header-vs-score-]")
            ?.filterNot { it.hasClass("match-header-vs-score-colon") }.orEmpty()
        val team1Score = scoreSpans.getOrNull(0)?.text()?.trim().orEmpty().ifEmpty { "-" }
        val team2Score = scoreSpans.getOrNull(1)?.text()?.trim().orEmpty().ifEmpty { "-" }
        val team1Winner = scoreSpans.getOrNull(0)?.hasClass("match-header-vs-score-winner") == true
        val team2Winner = scoreSpans.getOrNull(1)?.hasClass("match-header-vs-score-winner") == true

        val maps = doc.select("div.vm-stats-game").mapNotNull { gameEl ->
            val gameId = gameEl.attr("data-game-id").trim()
            if (gameId.isEmpty() || gameId.equals("all", ignoreCase = true)) {
                // Keep "all" only if there are no individual maps
                null
            } else {
                parseMapScoreboard(gameEl, gameId, team1Name, team2Name)
            }
        }.ifEmpty {
            doc.select("div.vm-stats-game[data-game-id=all]").mapNotNull { allEl ->
                parseMapScoreboard(allEl, "all", team1Name, team2Name)
            }
        }

        val streams = doc.select("div.match-streams-container div.sm-btn").mapNotNull { btn ->
            val rawUrl = btn.selectFirst("a.sm-ext[href]")?.attr("href")?.trim().orEmpty()
            if (rawUrl.isEmpty() || !rawUrl.startsWith("https://", ignoreCase = true)) return@mapNotNull null
            val name = btn.selectFirst("span.sm-name")?.text()?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            val platform = btn.attr("data-site").trim().lowercase().ifEmpty {
                when {
                    rawUrl.contains("twitch.tv", true) -> "twitch"
                    rawUrl.contains("youtube.com", true) || rawUrl.contains("youtu.be", true) -> "youtube"
                    rawUrl.contains("kick.com", true) -> "kick"
                    else -> "stream"
                }
            }
            val type = btn.attr("data-type").trim().lowercase().ifEmpty { "broadcast" }
            val flagCode = VlrFormatters.extractFlagCode(btn.selectFirst("i.flag")?.className())
            val isOffline = btn.hasClass("mod-offline") || btn.hasClass("sm-off")
            StreamLink(
                name = name,
                platform = platform,
                type = type,
                flagCode = flagCode,
                isOffline = isOffline,
                url = rawUrl
            )
        }

        return MatchDetail(
            eventName = eventName,
            seriesLabel = seriesLabel,
            statusNote = statusNote,
            dateLabel = dateLabel,
            team1Name = team1Name,
            team1LogoUrl = team1Logo,
            team1Url = team1Url,
            team1Score = team1Score,
            team2Name = team2Name,
            team2LogoUrl = team2Logo,
            team2Url = team2Url,
            team2Score = team2Score,
            team1Winner = team1Winner,
            team2Winner = team2Winner,
            vetoNote = vetoNote,
            streams = streams,
            maps = maps
        )
    }

    private fun parseMapScoreboard(
        gameEl: Element,
        gameId: String,
        fallbackT1: String,
        fallbackT2: String
    ): MapScoreboard? {
        val header = gameEl.selectFirst("div.vm-stats-game-header")
        val mapName = header?.selectFirst("div.map-name span")?.ownText()?.trim()
            ?: if (gameId == "all") "Overall" else ""
        if (mapName.isEmpty()) return null
        val duration = header?.selectFirst("div.map-duration")?.text()?.trim().orEmpty()

        val teams = header?.select("div.team").orEmpty()
        val t1El = teams.getOrNull(0)
        val t2El = teams.getOrNull(1)
        val t1Name = t1El?.selectFirst("div.team-name")?.text()?.trim().orEmpty().ifEmpty { fallbackT1 }
        val t2Name = t2El?.selectFirst("div.team-name")?.text()?.trim().orEmpty().ifEmpty { fallbackT2 }
        val t1ScoreEl = t1El?.selectFirst("div.score")
        val t2ScoreEl = t2El?.selectFirst("div.score")
        val t1Score = t1ScoreEl?.text()?.trim().orEmpty().ifEmpty { "-" }
        val t2Score = t2ScoreEl?.text()?.trim().orEmpty().ifEmpty { "-" }

        fun halves(el: Element?): String {
            if (el == null) return ""
            val ct = el.selectFirst("span.mod-ct")?.text()?.trim()
            val t = el.selectFirst("span.mod-t")?.text()?.trim()
            val ot = el.selectFirst("span.mod-ot")?.text()?.trim()
            return listOfNotNull(
                t?.let { "T $it" },
                ct?.let { "CT $it" },
                ot?.takeIf { it != "0" }?.let { "OT $it" }
            ).joinToString(" • ")
        }

        val tables = gameEl.select("div.ovw-table")
        val players = if (tables.isNotEmpty()) {
            tables.flatMapIndexed { tableIdx, table ->
                table.select("div.ovw-row").mapNotNull { row ->
                    parseMapPlayerRow(row, teamSide = tableIdx.coerceAtMost(1))
                }
            }
        } else {
            val allRows = gameEl.select("div.ovw-row").mapNotNull { parseMapPlayerRow(it, 0) }
            val half = allRows.size / 2
            allRows.mapIndexed { idx, row ->
                row.copy(teamSide = if (idx < half) 0 else 1)
            }
        }

        return MapScoreboard(
            gameId = gameId,
            mapName = mapName,
            duration = duration,
            team1Name = t1Name,
            team1Score = t1Score,
            team1HalfSummary = halves(t1El),
            team2Name = t2Name,
            team2Score = t2Score,
            team2HalfSummary = halves(t2El),
            team1Winner = t1ScoreEl?.hasClass("mod-win") == true,
            team2Winner = t2ScoreEl?.hasClass("mod-win") == true,
            players = players
        )
    }

    private fun parseMapPlayerRow(row: Element, teamSide: Int): MapPlayerRow? {
        val pLink = row.selectFirst("div.ovw-player a[href]")
        val pName = row.selectFirst("div.ovw-player-name")?.text()?.trim().orEmpty()
        if (pName.isEmpty()) return null
        val pTag = row.selectFirst("div.ovw-player-tag")?.text()?.trim().orEmpty()
        val flagCode = VlrFormatters.extractFlagCode(row.selectFirst("div.ovw-player i.flag")?.className())
        val pUrl = pLink?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()
        val agents = row.select("div.ovw-agents img[src]").map { VlrFormatters.normalizeAssetUrl(it.attr("src")) }

        fun stat(selector: String, sideClass: String): String =
            row.selectFirst("$selector span.side.$sideClass")?.text()?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (sideClass == "mod-both") {
                    row.selectFirst(selector)?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
                } else "—"

        fun split(sideClass: String): PlayerStatSplit = PlayerStatSplit(
            rating = stat("div.ovw-cell[data-col=rating2]", sideClass)
                .takeIf { it != "—" } ?: stat("div.ovw-cell[data-col=rating]", sideClass),
            acs = stat("div.ovw-cell[data-col=acs]", sideClass),
            kills = stat("span.ovw-kda-stat[data-col=kills]", sideClass),
            deaths = stat("span.ovw-kda-stat[data-col=deaths]", sideClass),
            assists = stat("span.ovw-kda-stat[data-col=assists]", sideClass),
            kdDiff = stat("div.ovw-cell[data-col=kd-diff]", sideClass),
            kast = stat("div.ovw-cell[data-col=kast]", sideClass),
            adr = stat("div.ovw-cell[data-col=adr]", sideClass),
            hsPercent = stat("div.ovw-cell[data-col=hsp]", sideClass)
                .takeIf { it != "—" } ?: stat("div.ovw-cell[data-col=hs]", sideClass),
            firstKills = stat("div.ovw-cell[data-col=fb]", sideClass),
            firstDeaths = stat("div.ovw-cell[data-col=fd]", sideClass),
            fkDiff = stat("div.ovw-cell[data-col=fk-diff]", sideClass)
        )

        val both = split("mod-both")
        return MapPlayerRow(
            name = pName,
            teamTag = pTag,
            teamSide = teamSide,
            flagCode = flagCode,
            agentIcons = agents,
            rating = both.rating,
            acs = both.acs,
            kills = both.kills,
            deaths = both.deaths,
            assists = both.assists,
            kdDiff = both.kdDiff,
            kast = both.kast,
            adr = both.adr,
            hsPercent = both.hsPercent,
            firstKills = both.firstKills,
            firstDeaths = both.firstDeaths,
            fkDiff = both.fkDiff,
            attack = split("mod-t"),
            defense = split("mod-ct"),
            playerUrl = pUrl
        )
    }

    fun parseEventDetail(html: String): EventDetail {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val title = doc.selectFirst("h1.event-header-main-title")?.text()?.trim().orEmpty()
        val subtitle = doc.selectFirst("h2.event-header-main-desc")?.text()?.trim().orEmpty()
        val thumb = VlrFormatters.normalizeAssetUrl(doc.selectFirst("div.event-header-thumb img")?.attr("src"))

        val descItems = doc.select("div.event-desc-item")
        fun descValue(labelContains: String): String =
            descItems.firstOrNull {
                it.selectFirst("div.event-desc-item-label")?.text()?.contains(labelContains, ignoreCase = true) == true
            }?.selectFirst("div.event-desc-item-value")?.text()?.trim().orEmpty()

        val teams = doc.select("div.event-team").mapNotNull { el ->
            val nameEl = el.selectFirst("a.event-team-name")
            val name = nameEl?.text()?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            val teamUrl = nameEl?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()
            val rawLogo = el.selectFirst("div.event-team-players-mask img.event-team-players-mask-team, img")?.attr("src").orEmpty()
            val logoUrl = if (rawLogo.isBlank() || rawLogo.contains("/tmp/vlr.png", ignoreCase = true)) {
                ""
            } else {
                VlrFormatters.normalizeAssetUrl(rawLogo)
            }
            val players = el.select("a.event-team-players-item[href]").mapNotNull { pEl ->
                val pName = pEl.text().trim()
                if (pName.isEmpty()) return@mapNotNull null
                EventRosterPlayer(
                    name = pName,
                    flagCode = VlrFormatters.extractFlagCode(pEl.selectFirst("i.flag")?.className()),
                    playerUrl = VlrFormatters.normalizeVlrUrl(pEl.attr("href"))
                )
            }
            EventTeamEntry(name = name, logoUrl = logoUrl, teamUrl = teamUrl, players = players)
        }

        return EventDetail(
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumb,
            prize = descValue("prize").ifEmpty { "TBA" },
            dates = descValue("date").ifEmpty { "TBA" },
            location = descValue("location"),
            teams = teams
        )
    }

    fun parseTeamDetail(html: String): TeamDetail {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val name = doc.selectFirst("div.team-header-name h1")?.text()?.trim().orEmpty()
        val tag = doc.selectFirst("h2.team-header-tag")?.text()?.trim().orEmpty()
        val logoUrl = VlrFormatters.normalizeAssetUrl(doc.selectFirst("div.team-header-logo img")?.attr("src"))
        val country = doc.selectFirst("div.team-header-country")?.text()?.trim().orEmpty()
        val rank = doc.selectFirst("div.rank-num")?.text()?.trim().orEmpty()
        val rating = doc.selectFirst("div.rating-num")?.text()?.trim().orEmpty()
        val earnings = doc.selectFirst("div.team-summary-container-1 div.wf-module-item span")?.text()?.trim()
            ?: Regex("\\$[\\d,]+").find(doc.selectFirst("div.team-summary-container-1")?.text().orEmpty())?.value.orEmpty()

        val roster = doc.select("div.team-roster-item").mapNotNull { el ->
            val link = el.selectFirst("a[href]")
            val alias = el.selectFirst("div.team-roster-item-name-alias")?.text()?.trim().orEmpty()
            if (alias.isEmpty()) return@mapNotNull null
            val real = el.selectFirst("div.team-roster-item-name-real")?.text()?.trim().orEmpty()
            val role = el.selectFirst("div.team-roster-item-name-role")?.text()?.trim().orEmpty()
            val flag = VlrFormatters.extractFlagCode(el.selectFirst("i.flag")?.className())
            val photo = VlrFormatters.normalizeAssetUrl(el.selectFirst("div.team-roster-item-img img")?.attr("src"))
            TeamRosterMember(
                alias = alias,
                realName = real,
                flagCode = flag,
                photoUrl = photo,
                role = role.ifEmpty { "Player" },
                playerUrl = link?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()
            )
        }

        val matches = doc.select("a.m-item[href]").take(15).mapNotNull { parseMiniMatch(it) }

        return TeamDetail(
            name = name,
            tag = tag,
            logoUrl = logoUrl,
            country = country,
            rankLabel = if (rank.isNotEmpty()) "#$rank" else "",
            ratingLabel = rating,
            earnings = earnings.ifEmpty { "—" },
            roster = roster,
            matches = matches
        )
    }

    fun parsePlayerDetail(html: String): PlayerProfileDetail {
        val doc = Jsoup.parse(html, VlrFormatters.VLR_BASE_URL)
        val handle = doc.selectFirst("div.player-header h1.wf-title")?.text()?.trim().orEmpty()
        val realName = doc.selectFirst("h2.player-real-name")?.text()?.trim().orEmpty()
        val photo = VlrFormatters.normalizeAssetUrl(doc.selectFirst("div.player-header div.wf-avatar img")?.attr("src"))
        val country = doc.select("div.player-header div.ge-text-light").lastOrNull()?.text()?.trim().orEmpty()

        val teamCard = doc.selectFirst("div.player-summary-container-1 a.wf-module-item[href*=/team/]")
        val currentTeamName = teamCard?.selectFirst("div[style*=font-weight: 500], div > div")?.text()?.trim()
            ?: teamCard?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val currentTeamUrl = teamCard?.attr("href")?.takeIf { it.isNotBlank() }?.let { VlrFormatters.normalizeVlrUrl(it) }.orEmpty()
        val currentTeamLogo = VlrFormatters.normalizeAssetUrl(teamCard?.selectFirst("img")?.attr("src"))
        val winnings = Regex("\\$[\\d,]+").find(doc.selectFirst("div.player-summary-container-1")?.text().orEmpty())?.value.orEmpty()

        val agentStats = doc.select("table.st-table.mod-agent-rows tbody tr").mapNotNull { row ->
            val tds = row.select("td")
            if (tds.size < 8) return@mapNotNull null
            val img = tds[0].selectFirst("img")
            val iconUrl = VlrFormatters.normalizeAssetUrl(img?.attr("src"))
            val agentName = img?.attr("alt")?.trim()?.replaceFirstChar { it.uppercase() }.orEmpty()
            PlayerAgentStat(
                agentName = agentName,
                iconUrl = iconUrl,
                usage = tds[1].text().trim(),
                rounds = tds[2].text().trim(),
                rating = tds[3].text().trim(),
                acs = tds[4].text().trim(),
                kd = tds[5].text().trim(),
                kast = tds[6].text().trim(),
                adr = tds[7].text().trim()
            )
        }

        val matches = doc.select("a.m-item[href]").take(15).mapNotNull { parseMiniMatch(it) }

        return PlayerProfileDetail(
            handle = handle,
            realName = realName,
            country = country,
            photoUrl = photo,
            currentTeamName = currentTeamName,
            currentTeamUrl = currentTeamUrl,
            currentTeamLogoUrl = currentTeamLogo,
            totalWinnings = winnings.ifEmpty { "—" },
            agentStats = agentStats,
            recentMatches = matches
        )
    }

    private fun parseMiniMatch(el: Element): MiniMatch? {
        val href = el.attr("href").trim()
        if (href.isEmpty()) return null
        val eventName = el.selectFirst("div.m-item-event div")?.text()?.trim().orEmpty()
        val stageLabel = el.selectFirst("div.m-item-event")?.ownText()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val teamNames = el.select("span.m-item-team-name")
        val logos = el.select("div.m-item-logo img")
        val resultEl = el.selectFirst("div.m-item-result")
        val resultText = resultEl?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        val isWin = when {
            resultEl?.hasClass("mod-win") == true -> true
            resultEl?.hasClass("mod-loss") == true -> false
            else -> null
        }

        return MiniMatch(
            eventName = eventName,
            stageLabel = stageLabel,
            team1Name = teamNames.getOrNull(0)?.text()?.trim().orEmpty().ifEmpty { "TBD" },
            team1LogoUrl = VlrFormatters.normalizeAssetUrl(logos.getOrNull(0)?.attr("src")),
            team2Name = teamNames.getOrNull(1)?.text()?.trim().orEmpty().ifEmpty { "TBD" },
            team2LogoUrl = VlrFormatters.normalizeAssetUrl(logos.getOrNull(1)?.attr("src")),
            resultLabel = resultText,
            isWin = isWin,
            matchUrl = VlrFormatters.normalizeVlrUrl(href)
        )
    }
}
