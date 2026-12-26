package com.valopedia.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheTtlPolicyTest {
    @Test
    fun isFresh_respectsExpirationAndRejectsFutureTimestamps() {
        val now = 1_000_000L
        assertTrue(CacheTtlPolicy.isFresh(fetchedAtMillis = now - 60_000L, ttlMillis = CacheTtlPolicy.MATCHES_TTL_MS, nowMillis = now))
        assertFalse(CacheTtlPolicy.isFresh(fetchedAtMillis = now - CacheTtlPolicy.MATCHES_TTL_MS - 1L, ttlMillis = CacheTtlPolicy.MATCHES_TTL_MS, nowMillis = now))
        assertFalse(CacheTtlPolicy.isFresh(fetchedAtMillis = now + 10_000L, ttlMillis = CacheTtlPolicy.MATCHES_TTL_MS, nowMillis = now))
        assertFalse(CacheTtlPolicy.isFresh(fetchedAtMillis = 0L, ttlMillis = CacheTtlPolicy.MATCHES_TTL_MS, nowMillis = now))
    }
}
