package com.valopedia.core.network

import com.valopedia.core.model.EventStatus
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.model.StatsRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VlrHtmlParserTest {

    @Test
    fun parseNews_extractsTitleAuthorDateAndUrl() {
        val html = """
            <div class="wf-card">
              <a class="wf-module-item mod-first" href="/805237/emea-kickoff">
                <div>
                  <div style="font-weight: 700; font-size: 15px;">EMEA Kickoff Recap</div>
                  <div>New teams join the party.</div>
                  <div class="ge-text-light"><i class="flag mod-eu"></i> <span>•</span> December 25, 2026 <span>•</span> by 4kanders0ny</div>
                </div>
              </a>
            </div>
        """.trimIndent()
        val list = VlrHtmlParser.parseNews(html)
        assertEquals(1, list.size)
        assertEquals("EMEA Kickoff Recap", list[0].title)
        assertEquals("New teams join the party.", list[0].description)
        assertEquals("December 25, 2026", list[0].date)
        assertEquals("4kanders0ny", list[0].author)
        assertEquals("EU", list[0].regionCode)
        assertEquals("https://www.vlr.gg/805237/emea-kickoff", list[0].url)
    }

    @Test
    fun parseEvents_handlesProtocolRelativeThumbnailAndStatus() {
        val html = """
            <a class="wf-card mod-flex event-item" href="/event/3269/test-cup">
              <div class="event-item-inner">
                <div class="event-item-title">Test Cup 2026</div>
                <div>
                  <div class="event-item-desc-item"><span class="event-item-desc-item-status mod-ongoing">ongoing</span></div>
                  <div class="event-item-desc-item mod-prize">${'$'}50,000<div>Prize</div></div>
                  <div class="event-item-desc-item mod-dates">Dec 18-19<div>Dates</div></div>
                  <div class="event-item-desc-item mod-location"><i class="flag mod-us"></i></div>
                </div>
              </div>
              <div class="event-item-thumb"><img src="//owcdn.net/img/event.png"></div>
            </a>
        """.trimIndent()
        val events = VlrHtmlParser.parseEvents(html)
        assertEquals(1, events.size)
        assertEquals(EventStatus.ONGOING, events[0].status)
        assertEquals("\$50,000", events[0].prize)
        assertEquals("US", events[0].regionCode)
        assertEquals("https://owcdn.net/img/event.png", events[0].thumbnailUrl)
    }

    @Test
    fun parseMatches_extractsWinnerScoresDateAndEvent() {
        val html = """
            <div class="wf-label mod-large">Sun, December 27, 2026</div>
            <div class="wf-card">
              <a href="/802312/bbl-vs-ef" class="wf-module-item match-item">
                <div class="match-item-time">8:30 PM</div>
                <div class="match-item-vs">
                  <div class="match-item-vs-team">
                    <div class="match-item-vs-team-name"><div class="text-of"><span class="flag mod-tr"></span> BBL</div></div>
                    <div class="match-item-vs-team-score">2</div>
                  </div>
                  <div class="match-item-vs-team mod-winner">
                    <div class="match-item-vs-team-name"><div class="text-of"><span class="flag mod-tr"></span> EF</div></div>
                    <div class="match-item-vs-team-score">3</div>
                  </div>
                </div>
                <div class="match-item-eta"><div class="ml"><div class="ml-status">Completed</div><div class="ml-eta">3d</div></div></div>
                <div class="match-item-event"><div class="match-item-event-series">Grand Final</div>Turkish Cup</div>
                <div class="match-item-icon"><img src="//owcdn.net/img/cup.png"></div>
              </a>
            </div>
        """.trimIndent()
        val matches = VlrHtmlParser.parseMatches(html, MatchStatus.UPCOMING)
        assertEquals(1, matches.size)
        assertEquals(MatchStatus.COMPLETED, matches[0].status)
        assertEquals("Sun, December 27, 2026", matches[0].dateHeader)
        assertEquals("BBL", matches[0].team1Name)
        assertEquals("2", matches[0].team1Score)
        assertTrue(matches[0].team2Winner)
        assertEquals("Turkish Cup", matches[0].eventName)
        assertEquals("Grand Final", matches[0].seriesLabel)
        assertEquals("https://owcdn.net/img/cup.png", matches[0].eventIconUrl)
    }

    @Test
    fun parseRankings_extractsTeamMetadataAndOwcdnLogo() {
        val html = """
            <div class="rank-item wf-card">
              <div class="rank-item-rank"><div class="rank-item-rank-num">1</div></div>
              <a href="/team/2359/lev" class="rank-item-team">
                <img src="//owcdn.net/img/lev.png" alt="LEVIATÁN">
                <div class="ge-text">LEVIATÁN <span class="rank-item-team-core">#W1Z5</span>
                  <div class="rank-item-team-country">Argentina</div>
                </div>
              </a>
              <div class="rank-item-rating">2000</div>
              <a class="rank-item-last" href="/797974/lev-vs-ag">
                <div class="rank-item-last-when">14d ago</div>
                <img src="//owcdn.net/img/ag.png">
                <span class="rank-item-last-name">All Gamers</span>
              </a>
              <div class="rank-item-streak"><span>7W</span></div>
              <div class="rank-item-record">32–12</div>
              <div class="rank-item-earnings">${'$'}388,266</div>
            </div>
        """.trimIndent()
        val teams = VlrHtmlParser.parseRankings(html, RankingRegion.NORTH_AMERICA)
        assertEquals(1, teams.size)
        assertEquals(1, teams[0].rank)
        assertEquals("LEVIATÁN", teams[0].name)
        assertEquals("https://owcdn.net/img/lev.png", teams[0].logoUrl)
        assertEquals("2000", teams[0].rating)
        assertEquals("7W", teams[0].streak)
        assertEquals("All Gamers", teams[0].lastOpponentName)
    }

    @Test
    fun parseStats_readsLiveStTableColumnsAndAgents() {
        val html = """
            <table id="st-table" class="st-table">
              <tbody>
                <tr>
                  <td class="mod-player"><a href="/player/49254/ensag"><i class="flag mod-br"></i>
                    <div class="st-pl-meta"><div class="st-pl-name">ensag</div><div class="st-pl-country">BRE</div></div>
                  </a></td>
                  <td class="mod-agents"><span class="st-agent"><img src="/img/vlr/game/agents/neon.png"><span class="st-agent-n">78%</span></span></td>
                  <td data-col="maps">9</td><td data-col="rnd">172</td>
                  <td data-col="rating">1.68</td><td data-col="acs">362</td>
                  <td data-col="kd">2.06</td><td data-col="kast">75%</td>
                  <td data-col="adr">233.8</td><td data-col="kpr">1.33</td><td data-col="apr">0.16</td>
                  <td data-col="fkfd">1.12</td><td data-col="fkpr">16%</td><td data-col="fdpr">15%</td>
                  <td data-col="hsp">42%</td><td data-col="clp">25%</td><td data-col="cl">2/8</td>
                  <td data-col="kmax">33</td><td data-col="k">229</td><td data-col="d">111</td><td data-col="a">28</td>
                </tr>
              </tbody>
            </table>
        """.trimIndent()
        val stats = VlrHtmlParser.parseStats(html, StatsRegion.AMERICAS)
        assertEquals(1, stats.size)
        assertEquals("ensag", stats[0].playerName)
        assertEquals("BRE", stats[0].org)
        assertEquals("1.68", stats[0].rating)
        assertEquals("25%", stats[0].clutchPercent)
        assertEquals("Neon", stats[0].agents[0].name)
        assertEquals("78%", stats[0].agents[0].pickPercent)
        assertEquals("https://www.vlr.gg/img/vlr/game/agents/neon.png", stats[0].agents[0].iconUrl)
    }
}
