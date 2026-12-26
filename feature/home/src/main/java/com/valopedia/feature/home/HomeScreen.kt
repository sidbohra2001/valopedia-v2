package com.valopedia.feature.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valopedia.core.model.EsportsEvent
import com.valopedia.core.model.FavoriteTeam
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.model.NewsArticle
import com.valopedia.core.ui.components.EmptyStateView
import com.valopedia.core.ui.components.ErrorStateView
import com.valopedia.core.ui.components.FullHeightLogo
import com.valopedia.core.ui.components.GlassCard
import com.valopedia.core.ui.components.LoadingStateView
import com.valopedia.core.ui.components.RemoteLogo
import com.valopedia.core.ui.components.ScreenHeader
import com.valopedia.core.ui.components.StaleCacheBanner
import com.valopedia.core.ui.components.StatusPill
import com.valopedia.core.ui.components.statusInfoColor
import com.valopedia.core.ui.components.statusLiveColor
import com.valopedia.core.ui.components.statusSuccessColor
import com.valopedia.core.ui.components.statusWarningColor

data class HomeUiState(
    val isLoading: Boolean = false,
    val isNewsLoading: Boolean = false,
    val matches: List<MatchItem> = emptyList(),
    val news: List<NewsArticle> = emptyList(),
    val newsPage: Int = 1,
    val newsTotalPages: Int = 1,
    val events: List<EsportsEvent> = emptyList(),
    val isStale: Boolean = false,
    val error: String? = null
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    favoriteTeams: List<FavoriteTeam>,
    spoilerFree: Boolean,
    onRefresh: () -> Unit,
    onSelectNewsPage: (Int) -> Unit,
    onOpenMatches: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenRankings: () -> Unit,
    onMatchClick: (MatchItem) -> Unit,
    onNewsClick: (NewsArticle) -> Unit,
    onEventClick: (EsportsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val liveMatches = state.matches.filter { it.status == MatchStatus.LIVE }
    val featuredMatches = (if (liveMatches.isNotEmpty()) liveMatches else state.matches).take(8)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Valopedia",
                subtitle = if (liveMatches.isNotEmpty()) "${liveMatches.size} live match(es) right now" else "Live Valorant esports feed",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
        }

        if (state.isStale) {
            item {
                StaleCacheBanner(
                    onRetry = onRefresh,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (state.isLoading && state.matches.isEmpty() && state.news.isEmpty()) {
            item { LoadingStateView() }
            return@LazyColumn
        }

        if (state.error != null && state.matches.isEmpty() && state.news.isEmpty()) {
            item { ErrorStateView(message = state.error, onRetry = onRefresh) }
            return@LazyColumn
        }

        // Favorite Teams Carousel (completing V1's unfinished TODO!)
        item {
            SectionRow(
                title = "Favorite Teams",
                actionLabel = "Rankings",
                onAction = onOpenRankings
            )
            if (favoriteTeams.isEmpty()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    onClick = onOpenRankings
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = statusWarningColor())
                        Column {
                            Text("Track your favorite teams", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Open Rankings and star any team to pin it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(favoriteTeams, key = { it.key }) { team ->
                        GlassCard(
                            modifier = Modifier.width(196.dp),
                            onClick = onOpenRankings
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    RemoteLogo(url = team.logoUrl, contentDescription = team.name, size = 38.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(team.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("#${team.rank} • ${team.regionName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(team.record, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text(team.earnings, style = MaterialTheme.typography.labelMedium, color = statusSuccessColor())
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured / Live Matches
        item {
            SectionRow(
                title = if (liveMatches.isNotEmpty()) "Live Now" else "Upcoming Matches",
                actionLabel = "See all",
                onAction = onOpenMatches
            )
            if (featuredMatches.isEmpty()) {
                EmptyStateView(
                    title = "No matches right now",
                    subtitle = "Check back soon or browse completed results in Matches."
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(featuredMatches, key = { it.id }) { m ->
                        val badgeColor = when (m.status) {
                            MatchStatus.LIVE -> statusLiveColor()
                            MatchStatus.COMPLETED -> statusSuccessColor()
                            MatchStatus.UPCOMING -> statusInfoColor()
                        }
                        GlassCard(
                            modifier = Modifier.width(248.dp),
                            emphasized = m.status == MatchStatus.LIVE,
                            onClick = { onMatchClick(m) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        label = if (m.status == MatchStatus.LIVE) "LIVE" else m.etaLabel.ifEmpty { m.timeLabel.ifEmpty { "SOON" } },
                                        color = badgeColor
                                    )
                                    Text(
                                        text = m.eventName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false)
                                    )
                                }
                                MatchTeamRow(m.team1Name, m.team1Score, m.team1Winner, spoilerFree && m.status == MatchStatus.COMPLETED, badgeColor)
                                MatchTeamRow(m.team2Name, m.team2Score, m.team2Winner, spoilerFree && m.status == MatchStatus.COMPLETED, badgeColor)
                            }
                        }
                    }
                }
            }
        }

        // Ongoing / Upcoming Events strip
        if (state.events.isNotEmpty()) {
            item {
                SectionRow(title = "Featured Events", actionLabel = "See all", onAction = onOpenEvents)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.events.take(8), key = { it.id }) { event ->
                        GlassCard(
                            modifier = Modifier.width(268.dp),
                            onClick = { onEventClick(event) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FullHeightLogo(
                                    url = event.thumbnailUrl,
                                    contentDescription = event.title,
                                    width = 54.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${event.prize} • ${event.dates}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Latest News feed (shows ALL news titles on the selected page + pagination)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latest News (${state.news.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Page ${state.newsPage} of ${state.newsTotalPages}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (state.isNewsLoading) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Loading page ${state.newsPage}…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(state.news, key = { "${state.newsPage}_${it.id}" }) { article ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    onClick = { onNewsClick(article) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (article.description.isNotEmpty()) {
                            Text(
                                text = article.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = listOf(article.author, article.date, article.regionCode).filter { it.isNotEmpty() }.joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Pagination controls (Previous / Page numbers / Next)
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { onSelectNewsPage((state.newsPage - 1).coerceAtLeast(1)) },
                        enabled = state.newsPage > 1 && !state.isNewsLoading,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prev")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        val start = (state.newsPage - 1).coerceAtLeast(1)
                        val end = (start + 2).coerceAtMost(state.newsTotalPages)
                        (start..end).forEach { p ->
                            val isCurrent = p == state.newsPage
                            TextButton(
                                onClick = { if (!isCurrent) onSelectNewsPage(p) },
                                enabled = !state.isNewsLoading,
                                colors = if (isCurrent) {
                                    ButtonDefaults.textButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                } else ButtonDefaults.textButtonColors(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(p.toString(), fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { onSelectNewsPage((state.newsPage + 1).coerceAtMost(state.newsTotalPages)) },
                        enabled = state.newsPage < state.newsTotalPages && !state.isNewsLoading,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Next")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionRow(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun MatchTeamRow(
    name: String,
    score: String,
    isWinner: Boolean,
    hideScore: Boolean,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isWinner && !hideScore) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (hideScore) "•" else score,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (!hideScore && isWinner) accent else MaterialTheme.colorScheme.onSurface
        )
    }
}
