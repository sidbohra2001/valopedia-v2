package com.valopedia.core.network

import com.valopedia.core.model.ArticleDetail
import com.valopedia.core.model.EsportsEvent
import com.valopedia.core.model.EventDetail
import com.valopedia.core.model.HealthCheckResult
import com.valopedia.core.model.MatchDetail
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.model.NewsPage
import com.valopedia.core.model.PlayerProfileDetail
import com.valopedia.core.model.PlayerStat
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.model.StatsRegion
import com.valopedia.core.model.StatsTimespan
import com.valopedia.core.model.TeamDetail
import com.valopedia.core.model.VlrFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Thread-safe in-memory CookieJar so OkHttp persists vlr.gg's `abok=1` cookie.
 * Fixes `Too many follow-up requests: 21` on https://www.vlr.gg/stats.
 */
private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val list = store.getOrPut(url.host) { mutableListOf() }
        synchronized(list) {
            for (cookie in cookies) {
                list.removeAll { it.name == cookie.name && it.path == cookie.path }
                list.add(cookie)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val list = store[url.host] ?: return emptyList()
        return synchronized(list) {
            list.removeAll { it.expiresAt < now }
            list.toList()
        }
    }

    fun hasCookie(host: String, name: String): Boolean {
        val now = System.currentTimeMillis()
        val list = store[host] ?: return false
        return synchronized(list) {
            list.any { it.name == name && it.expiresAt >= now }
        }
    }
}

/**
 * Standalone singleton-backed HTTP client fetching live Valorant esports data directly from vlr.gg.
 * Fixes V1's dead vlrggapi.vercel.app (HTTP 402), per-call RequestQueue leak, redirect loop, and unbounded retry recursion.
 */
class VlrService(
    private val cookieJar: CookieJar = InMemoryCookieJar(),
    private val client: OkHttpClient = defaultClient(cookieJar)
) {
    companion object {
        private const val MAX_RETRIES = 2
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

        fun defaultClient(cookieJar: CookieJar = InMemoryCookieJar()): OkHttpClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun fetchNewsPage(page: Int = 1): NewsPage = withContext(Dispatchers.IO) {
        val safePage = page.coerceAtLeast(1)
        val url = if (safePage == 1) {
            "${VlrFormatters.VLR_BASE_URL}/news"
        } else {
            "${VlrFormatters.VLR_BASE_URL}/news/?page=$safePage"
        }
        val html = executeWithRetry(url)
        val articles = VlrHtmlParser.parseNews(html)
        val totalPages = VlrDetailParser.parseNewsTotalPages(html).coerceAtLeast(safePage)
        NewsPage(page = safePage, totalPages = totalPages, articles = articles)
    }

    suspend fun fetchEvents(page: Int = 1): List<EsportsEvent> = withContext(Dispatchers.IO) {
        val url = if (page <= 1) "${VlrFormatters.VLR_BASE_URL}/events" else "${VlrFormatters.VLR_BASE_URL}/events?page=$page"
        val html = executeWithRetry(url)
        VlrHtmlParser.parseEvents(html)
    }

    suspend fun fetchMatches(): List<MatchItem> = withContext(Dispatchers.IO) {
        val html = executeWithRetry("${VlrFormatters.VLR_BASE_URL}/matches")
        VlrHtmlParser.parseMatches(html, defaultStatus = MatchStatus.UPCOMING)
    }

    suspend fun fetchResults(page: Int = 1): List<MatchItem> = withContext(Dispatchers.IO) {
        val url = if (page <= 1) "${VlrFormatters.VLR_BASE_URL}/matches/results" else "${VlrFormatters.VLR_BASE_URL}/matches/results?page=$page"
        val html = executeWithRetry(url)
        VlrHtmlParser.parseMatches(html, defaultStatus = MatchStatus.COMPLETED)
    }

    suspend fun fetchRankings(region: RankingRegion): List<RankedTeam> = withContext(Dispatchers.IO) {
        val html = executeWithRetry("${VlrFormatters.VLR_BASE_URL}/rankings/${region.slug}")
        VlrHtmlParser.parseRankings(html, region)
    }

    suspend fun fetchStats(
        region: StatsRegion,
        timespan: StatsTimespan,
        minRounds: Int = 100
    ): List<PlayerStat> = withContext(Dispatchers.IO) {
        // Warm up vlr.gg's `abok=1` cookie once so the first filtered request never loses its query params on redirect
        if (cookieJar is InMemoryCookieJar && !cookieJar.hasCookie("www.vlr.gg", "abok")) {
            runCatching { executeWithRetry("${VlrFormatters.VLR_BASE_URL}/stats") }
        }
        val regionParam = if (region.queryValue.isNotEmpty()) "&region[]=${region.queryValue}" else ""
        val url = "${VlrFormatters.VLR_BASE_URL}/stats?tier=all&span=${timespan.queryValue}&min_rounds=$minRounds$regionParam"
        val html = executeWithRetry(url)
        VlrHtmlParser.parseStats(html, region)
    }

    // ---------- In-app scraped detail endpoints (zero external redirections) ----------

    suspend fun fetchArticleDetail(url: String): ArticleDetail = withContext(Dispatchers.IO) {
        VlrDetailParser.parseArticle(executeWithRetry(VlrFormatters.normalizeVlrUrl(url)))
    }

    suspend fun fetchMatchDetail(url: String): MatchDetail = withContext(Dispatchers.IO) {
        VlrDetailParser.parseMatchDetail(executeWithRetry(VlrFormatters.normalizeVlrUrl(url)))
    }

    suspend fun fetchEventDetail(url: String): EventDetail = withContext(Dispatchers.IO) {
        VlrDetailParser.parseEventDetail(executeWithRetry(VlrFormatters.normalizeVlrUrl(url)))
    }

    suspend fun fetchTeamDetail(url: String): TeamDetail = withContext(Dispatchers.IO) {
        VlrDetailParser.parseTeamDetail(executeWithRetry(VlrFormatters.normalizeVlrUrl(url)))
    }

    suspend fun fetchPlayerDetail(url: String): PlayerProfileDetail = withContext(Dispatchers.IO) {
        VlrDetailParser.parsePlayerDetail(executeWithRetry(VlrFormatters.normalizeVlrUrl(url)))
    }

    suspend fun checkHealth(): HealthCheckResult = withContext(Dispatchers.IO) {
        val targetUrl = VlrFormatters.VLR_BASE_URL
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            client.newCall(request).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                HealthCheckResult(
                    targetName = "VLR.gg Live Feed",
                    url = targetUrl,
                    isHealthy = resp.isSuccessful,
                    statusCode = resp.code,
                    latencyMs = latency,
                    message = if (resp.isSuccessful) "Reachable and serving live esports data" else "HTTP ${resp.code}: ${resp.message}",
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
        } catch (e: Exception) {
            HealthCheckResult(
                targetName = "VLR.gg Live Feed",
                url = targetUrl,
                isHealthy = false,
                statusCode = null,
                latencyMs = System.currentTimeMillis() - start,
                message = e.localizedMessage ?: "Connection failed",
                checkedAtMillis = System.currentTimeMillis()
            )
        }
    }

    private suspend fun executeWithRetry(url: String): String {
        var lastError: Exception? = null
        repeat(MAX_RETRIES + 1) { attempt ->
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code} loading $url")
                    }
                    return response.body?.string()
                        ?: throw IOException("Empty response body from $url")
                }
            } catch (e: Exception) {
                lastError = e
                if (attempt < MAX_RETRIES) {
                    delay(400L * (attempt + 1))
                }
            }
        }
        throw lastError ?: IOException("Failed to load $url")
    }
}
