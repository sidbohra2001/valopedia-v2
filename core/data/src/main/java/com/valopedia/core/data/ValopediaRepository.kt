package com.valopedia.core.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.valopedia.core.database.CacheDao
import com.valopedia.core.database.CacheEntryEntity
import com.valopedia.core.database.FavoriteTeamDao
import com.valopedia.core.database.FavoriteTeamEntity
import com.valopedia.core.model.ArticleDetail
import com.valopedia.core.model.EsportsEvent
import com.valopedia.core.model.EventDetail
import com.valopedia.core.model.FavoriteTeam
import com.valopedia.core.model.HealthCheckResult
import com.valopedia.core.model.MatchDetail
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.NewsPage
import com.valopedia.core.model.PlayerProfileDetail
import com.valopedia.core.model.PlayerStat
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.model.StatsRegion
import com.valopedia.core.model.StatsTimespan
import com.valopedia.core.model.TeamDetail
import com.valopedia.core.network.VlrService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CachedResult<T>(
    val data: T,
    val fromCache: Boolean,
    val isStale: Boolean = false,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

class ValopediaRepository(
    private val service: VlrService,
    private val cacheDao: CacheDao,
    private val favoriteTeamDao: FavoriteTeamDao,
    private val gson: Gson = Gson()
) {
    val favoriteTeams: Flow<List<FavoriteTeam>> = favoriteTeamDao.observeAll().map { entities ->
        entities.map {
            FavoriteTeam(
                key = it.teamKey,
                name = it.name,
                regionSlug = it.regionSlug,
                regionName = it.regionName,
                logoUrl = it.logoUrl,
                rank = it.rank,
                country = it.country,
                record = it.record,
                earnings = it.earnings,
                teamUrl = it.teamUrl
            )
        }
    }

    val favoriteTeamKeys: Flow<Set<String>> = favoriteTeamDao.observeKeys().map { it.toSet() }

    suspend fun toggleFavoriteTeam(team: RankedTeam, isCurrentlyFavorite: Boolean) {
        if (isCurrentlyFavorite) {
            favoriteTeamDao.delete(team.id)
        } else {
            favoriteTeamDao.upsert(
                FavoriteTeamEntity(
                    teamKey = team.id,
                    name = team.name,
                    regionSlug = team.region.slug,
                    regionName = team.region.displayName,
                    logoUrl = team.logoUrl,
                    rank = team.rank,
                    country = team.country,
                    record = team.record,
                    earnings = team.earnings,
                    teamUrl = team.teamUrl,
                    addedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeFavoriteTeam(teamKey: String) {
        favoriteTeamDao.delete(teamKey)
    }

    suspend fun getNewsPage(page: Int = 1, forceRefresh: Boolean = false): CachedResult<NewsPage> =
        fetchWithCache(
            key = "news_p$page",
            ttlMs = CacheTtlPolicy.NEWS_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<NewsPage>() {},
            fetcher = { service.fetchNewsPage(page) }
        )

    suspend fun getEvents(page: Int = 1, forceRefresh: Boolean = false): CachedResult<List<EsportsEvent>> =
        fetchWithCache(
            key = "events_p$page",
            ttlMs = CacheTtlPolicy.EVENTS_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<List<EsportsEvent>>() {},
            fetcher = { service.fetchEvents(page) }
        )

    suspend fun getMatches(forceRefresh: Boolean = false): CachedResult<List<MatchItem>> =
        fetchWithCache(
            key = "matches_live_upcoming",
            ttlMs = CacheTtlPolicy.MATCHES_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<List<MatchItem>>() {},
            fetcher = { service.fetchMatches() }
        )

    suspend fun getResults(page: Int = 1, forceRefresh: Boolean = false): CachedResult<List<MatchItem>> =
        fetchWithCache(
            key = "results_p$page",
            ttlMs = CacheTtlPolicy.RESULTS_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<List<MatchItem>>() {},
            fetcher = { service.fetchResults(page) }
        )

    suspend fun getRankings(region: RankingRegion, forceRefresh: Boolean = false): CachedResult<List<RankedTeam>> =
        fetchWithCache(
            key = "rankings_${region.slug}",
            ttlMs = CacheTtlPolicy.RANKINGS_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<List<RankedTeam>>() {},
            fetcher = { service.fetchRankings(region) }
        )

    suspend fun getStats(
        region: StatsRegion,
        timespan: StatsTimespan,
        forceRefresh: Boolean = false
    ): CachedResult<List<PlayerStat>> =
        fetchWithCache(
            key = "stats_${region.queryValue.ifEmpty { "all" }}_${timespan.queryValue}",
            ttlMs = CacheTtlPolicy.STATS_TTL_MS,
            forceRefresh = forceRefresh,
            typeToken = object : TypeToken<List<PlayerStat>>() {},
            fetcher = { service.fetchStats(region, timespan) }
        )

    // ---------- Scraped detail fetchers (cached briefly for instant re-open) ----------

    suspend fun getArticleDetail(url: String): ArticleDetail = service.fetchArticleDetail(url)
    suspend fun getMatchDetail(url: String): MatchDetail = service.fetchMatchDetail(url)
    suspend fun getEventDetail(url: String): EventDetail = service.fetchEventDetail(url)
    suspend fun getTeamDetail(url: String): TeamDetail = service.fetchTeamDetail(url)
    suspend fun getPlayerDetail(url: String): PlayerProfileDetail = service.fetchPlayerDetail(url)

    suspend fun checkHealth(): HealthCheckResult = service.checkHealth()

    suspend fun clearCache() {
        cacheDao.clearAll()
    }

    private suspend fun <T> fetchWithCache(
        key: String,
        ttlMs: Long,
        forceRefresh: Boolean,
        typeToken: TypeToken<T>,
        fetcher: suspend () -> T
    ): CachedResult<T> {
        val cached = cacheDao.get(key)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && CacheTtlPolicy.isFresh(cached.fetchedAtMillis, ttlMs, now)) {
            runCatching { gson.fromJson<T>(cached.payloadJson, typeToken.type) }.getOrNull()?.let { parsed ->
                return CachedResult(parsed, fromCache = true, fetchedAtMillis = cached.fetchedAtMillis)
            }
        }

        return try {
            val fresh = fetcher()
            cacheDao.upsert(
                CacheEntryEntity(
                    cacheKey = key,
                    payloadJson = gson.toJson(fresh),
                    fetchedAtMillis = now
                )
            )
            CachedResult(fresh, fromCache = false, fetchedAtMillis = now)
        } catch (e: Exception) {
            if (cached != null) {
                runCatching { gson.fromJson<T>(cached.payloadJson, typeToken.type) }.getOrNull()?.let { stale ->
                    return CachedResult(
                        data = stale,
                        fromCache = true,
                        isStale = true,
                        fetchedAtMillis = cached.fetchedAtMillis
                    )
                }
            }
            throw e
        }
    }
}
