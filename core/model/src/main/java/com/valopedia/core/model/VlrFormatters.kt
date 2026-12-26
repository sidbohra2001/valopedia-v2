package com.valopedia.core.model

import java.net.URI

/**
 * Safe URL normalization & numeric stat parsing utilities.
 * Fixes V1's double-prefix bug ("https://www.vlr.gghttps://vlr.gg/...") and broken clutch sort.
 */
object VlrFormatters {
    const val VLR_BASE_URL = "https://www.vlr.gg"

    fun normalizeVlrUrl(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return VLR_BASE_URL
        return when {
            value.startsWith("https://", ignoreCase = true) -> value
            value.startsWith("http://", ignoreCase = true) -> "https://" + value.removePrefix("http://")
            value.startsWith("//") -> "https:$value"
            value.startsWith("/") -> "$VLR_BASE_URL$value"
            else -> "$VLR_BASE_URL/$value"
        }
    }

    fun normalizeAssetUrl(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return ""
        return when {
            value.startsWith("https://", ignoreCase = true) -> value
            value.startsWith("http://", ignoreCase = true) -> "https://" + value.removePrefix("http://")
            value.startsWith("//") -> "https:$value"
            value.startsWith("/") -> "$VLR_BASE_URL$value"
            else -> "$VLR_BASE_URL/$value"
        }
    }

    fun isSafeWebUrl(raw: String?): Boolean {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return false
        return try {
            val uri = URI(value)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Parses numeric stats like "1.42", "75%", "0%", "—", "" safely without crashing or corrupting digits.
     * Fixes V1's `.replace("", "0")` bug.
     */
    fun parseStatNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("%", "")
            .replace(",", "")
            .replace("—", "")
            .replace("–", "")
            .trim()
        if (cleaned.isEmpty() || cleaned == "-") return null
        return cleaned.toDoubleOrNull()
    }

    fun extractFlagCode(classAttr: String?): String {
        if (classAttr.isNullOrBlank()) return ""
        val token = classAttr.split(" ")
            .firstOrNull { it.startsWith("mod-") && it.length > 4 }
            ?: return ""
        return token.removePrefix("mod-").uppercase()
    }

    fun sortPlayerStats(
        stats: List<PlayerStat>,
        field: StatsSortField,
        descending: Boolean
    ): List<PlayerStat> {
        val valueOf: (PlayerStat) -> Double? = { stat ->
            when (field) {
                StatsSortField.RATING -> parseStatNumber(stat.rating)
                StatsSortField.ACS -> parseStatNumber(stat.acs)
                StatsSortField.KD -> parseStatNumber(stat.kd)
                StatsSortField.KAST -> parseStatNumber(stat.kast)
                StatsSortField.ADR -> parseStatNumber(stat.adr)
                StatsSortField.HS -> parseStatNumber(stat.hsPercent)
                StatsSortField.CLUTCH -> parseStatNumber(stat.clutchPercent)
            }
        }
        return stats.sortedWith { a, b ->
            val av = valueOf(a)
            val bv = valueOf(b)
            when {
                av == null && bv == null -> 0
                av == null -> 1 // Always keep missing values at the bottom
                bv == null -> -1
                descending -> bv.compareTo(av)
                else -> av.compareTo(bv)
            }
        }
    }
}
