package com.valopedia.core.network

import com.valopedia.core.model.ArticleBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VlrDetailParserTest {

    @Test
    fun parseNewsTotalPages_findsHighestPageNumber() {
        val html = """
            <div class="action-container-pages">
              <a href="/news/?page=2">2</a>
              <a href="/news/?page=3">3</a>
              <a href="/news/?page=139">139</a>
            </div>
        """.trimIndent()
        assertEquals(139, VlrDetailParser.parseNewsTotalPages(html))
    }

    @Test
    fun parseArticle_stripsHoverCardsAndExtractsParagraphs() {
        val html = """
            <h1 class="wf-title mod-article-title">EMEA Kickoff Recap</h1>
            <div class="article-meta">
              <a class="article-meta-author">4kanders0ny</a>
              <time title="Dec 25, 2026 at 19:49 IST">20 hours ago</time>
            </div>
            <div class="article-body">
              <h2>Summary</h2>
              <p>Here is <span class="team"><a href="/team/1">Barça</a><span class="wf-hover-card">NOISE</span></span> in action.</p>
              <blockquote>Huge upset on Lotus.</blockquote>
            </div>
        """.trimIndent()
        val article = VlrDetailParser.parseArticle(html)
        assertEquals("EMEA Kickoff Recap", article.title)
        assertEquals("4kanders0ny", article.author)
        assertEquals("Dec 25, 2026 at 19:49 IST", article.publishedLabel)
        assertEquals(3, article.blocks.size)
        assertTrue(article.blocks[0] is ArticleBlock.Heading)
        val pText = (article.blocks[1] as ArticleBlock.Paragraph).text
        assertTrue(pText.contains("Barça"))
        assertTrue(!pText.contains("NOISE"))
        assertTrue(article.blocks[2] is ArticleBlock.Quote)
    }

    @Test
    fun parseMatchDetail_extractsVetoMapsAndOvwRows() {
        val html = """
            <a class="match-header-event"><div><div>Turkish Cup</div></div></a>
            <div class="match-header-event-series">Grand Final</div>
            <div class="match-header-vs">
              <a class="match-header-link" href="/team/397/bbl"><div class="wf-title-med">BBL</div><img src="//owcdn.net/img/bbl.png"></a>
              <div class="match-header-vs-score">
                <div class="match-header-vs-note">final</div>
                <div class="sp-hide">
                  <span class="match-header-vs-score-loser">2</span>
                  <span class="match-header-vs-score-colon">:</span>
                  <span class="match-header-vs-score-winner">3</span>
                </div>
              </div>
              <a class="match-header-link" href="/team/100/ef"><div class="wf-title-med">EF</div><img src="//owcdn.net/img/ef.png"></a>
            </div>
            <div class="match-header-note">EF ban Sunset; BBL pick Haven</div>
            <div class="vm-stats-game" data-game-id="301459">
              <div class="vm-stats-game-header">
                <div class="team"><div class="score">12</div><div><div class="team-name">BBL</div><span class="mod-ct">3</span> / <span class="mod-t">9</span></div></div>
                <div class="map"><div class="map-name"><span>Lotus</span></div><div class="map-duration">55:44</div></div>
                <div class="team mod-right"><div><div class="team-name">EF</div><span class="mod-t">9</span> / <span class="mod-ct">3</span></div><div class="score mod-win">14</div></div>
              </div>
              <div class="ovw-table">
                <div class="ovw-row">
                  <div class="ovw-cell mod-player"><div class="ovw-player"><a href="/player/1/oroni"><div class="ovw-player-name">oroni</div><div class="ovw-player-tag">BBL</div></a></div></div>
                  <div class="ovw-cell mod-agents"><div class="ovw-agents"><img src="/img/vlr/game/agents/cypher.png"></div></div>
                  <div class="ovw-cell" data-col="rating2"><span class="stats-sq"><span class="side mod-both">1.46</span><span class="side mod-t">1.44</span><span class="side mod-ct">1.48</span></span></div>
                  <div class="ovw-cell" data-col="acs"><span class="stats-sq"><span class="side mod-both">284</span></span></div>
                  <div class="ovw-cell mod-kda"><span class="ovw-kda-stat" data-col="kills"><span class="side mod-both">26</span></span><span class="ovw-kda-stat" data-col="deaths"><span class="side mod-both">18</span></span><span class="ovw-kda-stat" data-col="assists"><span class="side mod-both">5</span></span></div>
                  <div class="ovw-cell" data-col="kd-diff"><span class="stats-sq"><span class="side mod-both">+8</span></span></div>
                  <div class="ovw-cell" data-col="kast"><span class="stats-sq"><span class="side mod-both">79%</span></span></div>
                  <div class="ovw-cell" data-col="adr"><span class="stats-sq"><span class="side mod-both">182</span></span></div>
                  <div class="ovw-cell" data-col="hsp"><span class="stats-sq"><span class="side mod-both">31%</span></span></div>
                  <div class="ovw-cell" data-col="fb"><span class="stats-sq"><span class="side mod-both">3</span></span></div>
                  <div class="ovw-cell" data-col="fd"><span class="stats-sq"><span class="side mod-both">2</span></span></div>
                  <div class="ovw-cell" data-col="fk-diff"><span class="stats-sq"><span class="side mod-both">+1</span></span></div>
                </div>
              </div>
              <div class="ovw-table">
                <div class="ovw-row">
                  <div class="ovw-cell mod-player"><div class="ovw-player"><a href="/player/2/qw1"><div class="ovw-player-name">qw1</div><div class="ovw-player-tag">EF</div></a></div></div>
                  <div class="ovw-cell mod-agents"><div class="ovw-agents"><img src="/img/vlr/game/agents/jett.png"></div></div>
                  <div class="ovw-cell" data-col="rating2"><span class="stats-sq"><span class="side mod-both">1.32</span></span></div>
                  <div class="ovw-cell" data-col="acs"><span class="stats-sq"><span class="side mod-both">255</span></span></div>
                  <div class="ovw-cell mod-kda"><span class="ovw-kda-stat" data-col="kills"><span class="side mod-both">22</span></span><span class="ovw-kda-stat" data-col="deaths"><span class="side mod-both">17</span></span><span class="ovw-kda-stat" data-col="assists"><span class="side mod-both">4</span></span></div>
                  <div class="ovw-cell" data-col="kd-diff"><span class="stats-sq"><span class="side mod-both">+5</span></span></div>
                  <div class="ovw-cell" data-col="kast"><span class="stats-sq"><span class="side mod-both">74%</span></span></div>
                  <div class="ovw-cell" data-col="adr"><span class="stats-sq"><span class="side mod-both">168</span></span></div>
                  <div class="ovw-cell" data-col="hsp"><span class="stats-sq"><span class="side mod-both">29%</span></span></div>
                  <div class="ovw-cell" data-col="fb"><span class="stats-sq"><span class="side mod-both">4</span></span></div>
                  <div class="ovw-cell" data-col="fd"><span class="stats-sq"><span class="side mod-both">1</span></span></div>
                  <div class="ovw-cell" data-col="fk-diff"><span class="stats-sq"><span class="side mod-both">+3</span></span></div>
                </div>
              </div>
            </div>
        """.trimIndent()
        val detail = VlrDetailParser.parseMatchDetail(html)
        assertEquals("Turkish Cup", detail.eventName)
        assertEquals("BBL", detail.team1Name)
        assertEquals("3", detail.team2Score)
        assertTrue(detail.team2Winner)
        assertEquals(1, detail.maps.size)
        assertEquals("Lotus", detail.maps[0].mapName)
        assertEquals(2, detail.maps[0].players.size)
        val p0 = detail.maps[0].players[0]
        assertEquals("oroni", p0.name)
        assertEquals(0, p0.teamSide)
        assertEquals("1.46", p0.rating)
        assertEquals("1.44", p0.attack.rating)
        assertEquals("1.48", p0.defense.rating)
        assertEquals("26", p0.kills)
        assertEquals("+8", p0.kdDiff)
        assertEquals("31%", p0.hsPercent)
        assertEquals("3", p0.firstKills)
        assertEquals("2", p0.firstDeaths)
        assertEquals("+1", p0.fkDiff)
        assertEquals("qw1", detail.maps[0].players[1].name)
        assertEquals(1, detail.maps[0].players[1].teamSide)
    }

    @Test
    fun parseMatchDetail_extractsBroadcastAndWatchpartyStreams() {
        val html = """
            <div class="match-streams-container js-sm-grid">
              <div class="sm-btn mod-embed" data-type="broadcast" data-site="twitch">
                <div class="sm-body"><i class="flag mod-tr"></i><span class="sm-name">TESFED</span></div>
                <a class="sm-ext" href="https://www.twitch.tv/tesfed"></a>
              </div>
              <div class="sm-btn mod-embed sm-off mod-offline" data-type="broadcast" data-site="youtube">
                <div class="sm-body"><i class="flag mod-tr"></i><span class="sm-name">TESFED YT</span></div>
                <a class="sm-ext" href="https://www.youtube.com/@tesfed/live"></a>
              </div>
              <div class="sm-btn mod-embed" data-type="watchparty" data-site="kick">
                <div class="sm-body"><i class="flag mod-en"></i><span class="sm-name">da1moN</span></div>
                <a class="sm-ext" href="https://kick.com/da1mon"></a>
              </div>
            </div>
        """.trimIndent()
        val detail = VlrDetailParser.parseMatchDetail(html)
        assertEquals(3, detail.streams.size)
        assertEquals("TESFED", detail.streams[0].name)
        assertEquals("twitch", detail.streams[0].platform)
        assertEquals("broadcast", detail.streams[0].type)
        assertEquals("TR", detail.streams[0].flagCode)
        assertEquals(false, detail.streams[0].isOffline)
        assertEquals(true, detail.streams[1].isOffline)
        assertEquals("kick", detail.streams[2].platform)
        assertEquals("watchparty", detail.streams[2].type)
        assertEquals("https://kick.com/da1mon", detail.streams[2].url)
    }

    @Test
    fun parseEventDetail_extractsRealLogoAndSkipsPlaceholder() {
        val html = """
            <h1 class="event-header-main-title">Test Event</h1>
            <div class="event-team">
              <a class="event-team-name" href="/team/1/real">Real Team</a>
              <div class="event-team-players">
                <div class="event-team-players-mask"><img src="//owcdn.net/img/real.png" class="event-team-players-mask-team"></div>
                <a href="/player/10/p1" class="event-team-players-item"><i class="flag mod-us"></i>p1</a>
              </div>
            </div>
            <div class="event-team">
              <a class="event-team-name" href="/team/2/nologo">NoLogo Team</a>
              <div class="event-team-players">
                <div class="event-team-players-mask"><img src="/img/vlr/tmp/vlr.png" class="event-team-players-mask-team"></div>
              </div>
            </div>
        """.trimIndent()
        val ev = VlrDetailParser.parseEventDetail(html)
        assertEquals(2, ev.teams.size)
        assertEquals("https://owcdn.net/img/real.png", ev.teams[0].logoUrl)
        assertEquals("p1", ev.teams[0].players[0].name)
        assertEquals("", ev.teams[1].logoUrl)
    }

    @Test
    fun parseTeamAndPlayerDetails_extractRostersAndAgentStats() {
        val teamHtml = """
            <div class="team-header-name"><h1>LEVIATÁN</h1></div>
            <h2 class="team-header-tag">LEV</h2>
            <div class="team-header-logo"><img src="//owcdn.net/img/lev.png"></div>
            <div class="team-roster-item"><a href="/player/21661/spike"><div class="team-roster-item-img"><img src="//owcdn.net/img/s.png"></div><div class="team-roster-item-name-alias">spike</div><div class="team-roster-item-name-real">Rodrigo</div></a></div>
        """.trimIndent()
        val team = VlrDetailParser.parseTeamDetail(teamHtml)
        assertEquals("LEVIATÁN", team.name)
        assertEquals(1, team.roster.size)
        assertEquals("spike", team.roster[0].alias)

        val playerHtml = """
            <div class="player-header"><h1 class="wf-title">ensag</h1></div>
            <table class="st-table mod-agent-rows"><tbody><tr>
              <td class="mod-agent"><img src="/img/vlr/game/agents/neon.png" alt="neon"></td>
              <td class="mod-use">(7) 78%</td><td>128</td><td>1.66</td><td>361.6</td><td>2.09</td><td>73%</td><td>234.4</td>
            </tr></tbody></table>
        """.trimIndent()
        val player = VlrDetailParser.parsePlayerDetail(playerHtml)
        assertEquals("ensag", player.handle)
        assertEquals(1, player.agentStats.size)
        assertEquals("Neon", player.agentStats[0].agentName)
        assertEquals("1.66", player.agentStats[0].rating)
    }
}
