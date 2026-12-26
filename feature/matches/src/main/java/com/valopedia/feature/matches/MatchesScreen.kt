package com.valopedia.feature.matches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.ui.components.EmptyStateView
import com.valopedia.core.ui.components.ErrorStateView
import com.valopedia.core.ui.components.FullHeightLogo
import com.valopedia.core.ui.components.GlassCard
import com.valopedia.core.ui.components.LoadingStateView
import com.valopedia.core.ui.components.ScreenHeader
import com.valopedia.core.ui.components.StaleCacheBanner
import com.valopedia.core.ui.components.StatusPill
import com.valopedia.core.ui.components.statusInfoColor
import com.valopedia.core.ui.components.statusLiveColor
import com.valopedia.core.ui.components.statusSuccessColor

enum class MatchTab(val label: String) {
    LIVE("Live"),
    UPCOMING("Upcoming"),
    RESULTS("Results")
}

data class MatchesUiState(
    val selectedTab: MatchTab = MatchTab.UPCOMING,
    val isLoading: Boolean = false,
    val upcomingMatches: List<MatchItem> = emptyList(),
    val results: List<MatchItem> = emptyList(),
    val isStale: Boolean = false,
    val error: String? = null
)

@Composable
fun MatchesScreen(
    state: MatchesUiState,
    spoilerFree: Boolean,
    onSelectTab: (MatchTab) -> Unit,
    onRefresh: () -> Unit,
    onMatchClick: (MatchItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleItems = when (state.selectedTab) {
        MatchTab.LIVE -> state.upcomingMatches.filter { it.status == MatchStatus.LIVE }
        MatchTab.UPCOMING -> state.upcomingMatches.filter { it.status != MatchStatus.LIVE }
        MatchTab.RESULTS -> state.results
    }
    val grouped = visibleItems.groupBy { it.dateHeader }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Matches",
                subtitle = if (spoilerFree) "Spoiler-free mode active" else "Live scores, schedules & results",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh matches", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MatchTab.entries.forEach { tab ->
                    FilterChip(
                        selected = state.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = {
                            val liveCount = if (tab == MatchTab.LIVE) {
                                state.upcomingMatches.count { it.status == MatchStatus.LIVE }
                            } else 0
                            Text(if (liveCount > 0) "${tab.label} ($liveCount)" else tab.label)
                        }
                    )
                }
            }
        }

        if (state.isStale) {
            item {
                StaleCacheBanner(onRetry = onRefresh, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }

        if (state.isLoading && visibleItems.isEmpty()) {
            item { LoadingStateView() }
            return@LazyColumn
        }

        if (state.error != null && visibleItems.isEmpty()) {
            item { ErrorStateView(message = state.error, onRetry = onRefresh) }
            return@LazyColumn
        }

        if (visibleItems.isEmpty()) {
            item {
                EmptyStateView(
                    title = if (state.selectedTab == MatchTab.LIVE) "No live matches right now" else "No matches found",
                    subtitle = "Pull to refresh or switch between Live, Upcoming, and Results."
                )
            }
            return@LazyColumn
        }

        grouped.forEach { (dateLabel, matches) ->
            item(key = "hdr_$dateLabel") {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
                )
            }
            items(matches, key = { it.id }) { match ->
                MatchRowCard(
                    match = match,
                    spoilerFree = spoilerFree,
                    onClick = { onMatchClick(match) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun MatchRowCard(
    match: MatchItem,
    spoilerFree: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (match.status) {
        MatchStatus.LIVE -> statusLiveColor()
        MatchStatus.COMPLETED -> statusSuccessColor()
        MatchStatus.UPCOMING -> statusInfoColor()
    }
    val hideScore = spoilerFree && match.status == MatchStatus.COMPLETED

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        emphasized = match.status == MatchStatus.LIVE,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FullHeightLogo(
                url = match.eventIconUrl,
                contentDescription = match.eventName,
                width = 58.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = match.eventName.ifEmpty { "Match" },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (match.seriesLabel.isNotEmpty()) {
                            Text(
                                text = match.seriesLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        label = when (match.status) {
                            MatchStatus.LIVE -> "LIVE"
                            MatchStatus.COMPLETED -> if (match.etaLabel.isNotEmpty()) "${match.etaLabel} ago" else "DONE"
                            MatchStatus.UPCOMING -> match.etaLabel.ifEmpty { match.timeLabel.ifEmpty { "SOON" } }
                        },
                        color = badgeColor
                    )
                }

                // Always show score column cleanly for LIVE/COMPLETED, hide dash clutter on UPCOMING
                TeamScoreLine(
                    name = match.team1Name,
                    flag = match.team1Flag,
                    score = if (match.status == MatchStatus.UPCOMING) null else if (hideScore) "•" else match.team1Score,
                    isWinner = !hideScore && match.team1Winner,
                    accent = badgeColor
                )
                TeamScoreLine(
                    name = match.team2Name,
                    flag = match.team2Flag,
                    score = if (match.status == MatchStatus.UPCOMING) null else if (hideScore) "•" else match.team2Score,
                    isWinner = !hideScore && match.team2Winner,
                    accent = badgeColor
                )

                if (match.status == MatchStatus.UPCOMING && match.timeLabel.isNotEmpty()) {
                    Text(
                        text = "Scheduled • ${match.timeLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamScoreLine(
    name: String,
    flag: String,
    score: String?,
    isWinner: Boolean,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (flag.isNotEmpty()) "[$flag] $name" else name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (score != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = score,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isWinner) accent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
