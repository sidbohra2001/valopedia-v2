package com.valopedia.feature.rankings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.ui.components.EmptyStateView
import com.valopedia.core.ui.components.ErrorStateView
import com.valopedia.core.ui.components.GlassCard
import com.valopedia.core.ui.components.LoadingStateView
import com.valopedia.core.ui.components.RemoteLogo
import com.valopedia.core.ui.components.ScreenHeader
import com.valopedia.core.ui.components.StaleCacheBanner
import com.valopedia.core.ui.components.statusSuccessColor
import com.valopedia.core.ui.components.statusWarningColor

data class RankingsUiState(
    val selectedRegion: RankingRegion = RankingRegion.NORTH_AMERICA,
    val isLoading: Boolean = false,
    val teams: List<RankedTeam> = emptyList(),
    val isStale: Boolean = false,
    val error: String? = null
)

@Composable
fun RankingsScreen(
    state: RankingsUiState,
    favoriteTeamKeys: Set<String>,
    onSelectRegion: (RankingRegion) -> Unit,
    onRefresh: () -> Unit,
    onTeamClick: (RankedTeam) -> Unit,
    onToggleFavorite: (RankedTeam) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Rankings",
                subtitle = "${state.selectedRegion.displayName} • ${state.teams.size} teams",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh rankings", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RankingRegion.entries, key = { it.slug }) { region ->
                    FilterChip(
                        selected = state.selectedRegion == region,
                        onClick = { onSelectRegion(region) },
                        label = { Text(region.displayName) }
                    )
                }
            }
        }

        if (state.isStale) {
            item { StaleCacheBanner(onRetry = onRefresh, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.isLoading && state.teams.isEmpty()) {
            item { LoadingStateView() }
            return@LazyColumn
        }
        if (state.error != null && state.teams.isEmpty()) {
            item { ErrorStateView(message = state.error, onRetry = onRefresh) }
            return@LazyColumn
        }
        if (state.teams.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No rankings available",
                    subtitle = "VLR.gg didn't list ranked teams for ${state.selectedRegion.displayName}."
                )
            }
            return@LazyColumn
        }

        items(state.teams, key = { it.id }) { team ->
            val isFav = favoriteTeamKeys.contains(team.id)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                onClick = { onTeamClick(team) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "#${team.rank}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (team.rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(min = 34.dp)
                    )
                    RemoteLogo(url = team.logoUrl, contentDescription = team.name, size = 40.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOf(team.country, team.record, team.streak).filter { it.isNotEmpty() }.joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = team.rating,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = team.earnings,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusSuccessColor()
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(team) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFav) "Unfavorite ${team.name}" else "Favorite ${team.name}",
                            tint = if (isFav) statusWarningColor() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
