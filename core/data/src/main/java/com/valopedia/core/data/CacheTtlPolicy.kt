package com.valopedia.core.data

/**
 * Pure TTL helper so cache expiration logic is cleanly unit-testable.
 */
object CacheTtlPolicy {
    const val MATCHES_TTL_MS = 2 * 60 * 1000L          // 2 min
    const val RESULTS_TTL_MS = 10 * 60 * 1000L         // 10 min
    const val NEWS_TTL_MS = 30 * 60 * 1000L            // 30 min
    const val EVENTS_TTL_MS = 6 * 60 * 60 * 1000L      // 6 hr
    const val RANKINGS_TTL_MS = 12 * 60 * 60 * 1000L   // 12 hr
    const val STATS_TTL_MS = 60 * 60 * 1000L           // 1 hr

    fun isFresh(fetchedAtMillis: Long, ttlMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (fetchedAtMillis <= 0L || ttlMillis <= 0L) return false
        val age = nowMillis - fetchedAtMillis
        return age in 0..ttlMillis
    }
}
