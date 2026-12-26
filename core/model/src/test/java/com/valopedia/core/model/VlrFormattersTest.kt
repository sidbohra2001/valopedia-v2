package com.valopedia.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VlrFormattersTest {

    @Test
    fun normalizeVlrUrl_preventsDoublePrefixAndHandlesProtocolRelative() {
        assertEquals("https://www.vlr.gg/802310/match", VlrFormatters.normalizeVlrUrl("/802310/match"))
        assertEquals("https://vlr.gg/802310/match", VlrFormatters.normalizeVlrUrl("https://vlr.gg/802310/match"))
        assertEquals("https://www.vlr.gg/802310/match", VlrFormatters.normalizeVlrUrl("http://www.vlr.gg/802310/match"))
        assertEquals("https://owcdn.net/img/logo.png", VlrFormatters.normalizeAssetUrl("//owcdn.net/img/logo.png"))
        assertEquals("https://www.vlr.gg/img/vlr/game/agents/neon.png", VlrFormatters.normalizeAssetUrl("/img/vlr/game/agents/neon.png"))
        assertEquals("https://www.vlr.gg", VlrFormatters.normalizeVlrUrl("   "))
    }

    @Test
    fun isSafeWebUrl_onlyAllowsHttps() {
        assertTrue(VlrFormatters.isSafeWebUrl("https://www.vlr.gg/news"))
        assertFalse(VlrFormatters.isSafeWebUrl("http://www.vlr.gg/news"))
        assertFalse(VlrFormatters.isSafeWebUrl("javascript:alert(1)"))
        assertFalse(VlrFormatters.isSafeWebUrl(""))
    }

    @Test
    fun parseStatNumber_handlesPercentagesDashesAndBlanks() {
        assertEquals(25.0, VlrFormatters.parseStatNumber("25%")!!, 0.001)
        assertEquals(1.68, VlrFormatters.parseStatNumber("1.68")!!, 0.001)
        assertEquals(0.0, VlrFormatters.parseStatNumber("0%")!!, 0.001)
        assertNull(VlrFormatters.parseStatNumber("—"))
        assertNull(VlrFormatters.parseStatNumber(""))
        assertNull(VlrFormatters.parseStatNumber(null))
    }

    @Test
    fun sortPlayerStats_sortsClutchPercentCorrectlyAndPutsMissingLast() {
        val mk: (String, String) -> PlayerStat = { name, clutch ->
            PlayerStat(
                id = name, playerName = name, org = "ORG", flagCode = "US",
                region = StatsRegion.AMERICAS, profileUrl = "", agents = emptyList(),
                maps = "5", rounds = "100", rating = "1.0", acs = "200", kd = "1.0",
                kast = "70%", adr = "130", kpr = "0.7", apr = "0.2", fkfd = "1.0",
                fkPercent = "10%", fdPercent = "10%", hsPercent = "30%",
                clutchPercent = clutch, clutchesWonTotal = "1/4", kMax = "25",
                kills = "70", deaths = "70", assists = "20"
            )
        }
        val players = listOf(mk("A", "9%"), mk("B", "25%"), mk("C", "—"), mk("D", "100%"), mk("E", "0%"))

        val desc = VlrFormatters.sortPlayerStats(players, StatsSortField.CLUTCH, descending = true).map { it.playerName }
        assertEquals(listOf("D", "B", "A", "E", "C"), desc)

        val asc = VlrFormatters.sortPlayerStats(players, StatsSortField.CLUTCH, descending = false).map { it.playerName }
        assertEquals(listOf("E", "A", "B", "D", "C"), asc)
    }

    @Test
    fun extractFlagCode_parsesRegionToken() {
        assertEquals("EU", VlrFormatters.extractFlagCode("flag mod-eu"))
        assertEquals("TR", VlrFormatters.extractFlagCode("flag mod-tr"))
        assertEquals("", VlrFormatters.extractFlagCode("flag"))
    }
}
