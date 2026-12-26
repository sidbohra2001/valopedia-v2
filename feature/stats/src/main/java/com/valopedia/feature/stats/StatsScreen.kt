package com.valopedia.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.valopedia.core.model.PlayerStat
import com.valopedia.core.model.StatsRegion
import com.valopedia.core.model.StatsSortField
import com.valopedia.core.model.StatsTimespan
import com.valopedia.core.model.VlrFormatters
import com.valopedia.core.ui.components.EmptyStateView
import com.valopedia.core.ui.components.ErrorStateView
import com.valopedia.core.ui.components.GlassCard
import com.valopedia.core.ui.components.LoadingStateView
import com.valopedia.core.ui.components.RemoteLogo
import com.valopedia.core.ui.components.ScreenHeader
import com.valopedia.core.ui.components.StaleCacheBanner
import com.valopedia.core.ui.components.StatusPill

data class StatsUiState(
    val selectedRegion: StatsRegion = StatsRegion.AMERICAS,
    val selectedTimespan: StatsTimespan = StatsTimespan.DAYS_60,
    val searchQuery: String = "",
    val selectedOrg: String? = null,
    val sortField: StatsSortField = StatsSortField.RATING,
    val sortDescending: Boolean = true,
    val isLoading: Boolean = false,
    val players: List<PlayerStat> = emptyList(),
    val isStale: Boolean = false,
    val error: String? = null
)

@Composable
fun StatsScreen(
    state: StatsUiState,
    onSelectRegion: (StatsRegion) -> Unit,
    onSelectTimespan: (StatsTimespan) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectOrg: (String?) -> Unit,
    onToggleSort: (StatsSortField) -> Unit,
    onRefresh: () -> Unit,
    onPlayerClick: (PlayerStat) -> Unit,
    modifier: Modifier = Modifier
) {
    val orgs = state.players.map { it.org }.distinct().sorted().take(25)
    val filtered = state.players.filter { p ->
        val matchesOrg = state.selectedOrg == null || p.org == state.selectedOrg
        val q = state.searchQuery.trim()
        val matchesQuery = q.isEmpty() ||
            p.playerName.contains(q, ignoreCase = true) ||
            p.org.contains(q, ignoreCase = true)
        matchesOrg && matchesQuery
    }
    val sorted = VlrFormatters.sortPlayerStats(filtered, state.sortField, state.sortDescending)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Player Stats",
                subtitle = "${state.selectedRegion.displayName} • ${state.selectedTimespan.displayName} • ${sorted.size} players",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh stats", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Search box (fixes V1's blank search bug — filters reactively with zero network delay!)
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search player or team tag…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (state.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                // Region chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StatsRegion.entries, key = { it.name }) { region ->
                        FilterChip(
                            selected = state.selectedRegion == region,
                            onClick = { onSelectRegion(region) },
                            label = { Text(region.displayName) }
                        )
                    }
                }

                // Timespan chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StatsTimespan.entries, key = { it.name }) { span ->
                        FilterChip(
                            selected = state.selectedTimespan == span,
                            onClick = { onSelectTimespan(span) },
                            label = { Text(span.displayName) }
                        )
                    }
                }

                // Sort chips (with fixed clutch% sorting!)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StatsSortField.entries, key = { it.name }) { field ->
                        val active = state.sortField == field
                        FilterChip(
                            selected = active,
                            onClick = { onToggleSort(field) },
                            label = { Text(field.label) },
                            trailingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = if (state.sortDescending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }

                // Org filter chips
                if (orgs.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = state.selectedOrg == null,
                                onClick = { onSelectOrg(null) },
                                label = { Text("All Orgs") }
                            )
                        }
                        items(orgs, key = { it }) { org ->
                            FilterChip(
                                selected = state.selectedOrg == org,
                                onClick = { onSelectOrg(if (state.selectedOrg == org) null else org) },
                                label = { Text(org) }
                            )
                        }
                    }
                }
            }
        }

        if (state.isStale) {
            item { StaleCacheBanner(onRetry = onRefresh, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.isLoading && state.players.isEmpty()) {
            item { LoadingStateView() }
            return@LazyColumn
        }
        if (state.error != null && state.players.isEmpty()) {
            item { ErrorStateView(message = state.error, onRetry = onRefresh) }
            return@LazyColumn
        }
        if (sorted.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No matching players",
                    subtitle = "Clear your search or org filter, or pick another region."
                )
            }
            return@LazyColumn
        }

        items(sorted, key = { it.id }) { player ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                onClick = { onPlayerClick(player) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = player.playerName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = player.org,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ACS ${player.acs}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("K:D ${player.kd}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("HS ${player.hsPercent}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("CL ${player.clutchPercent}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (player.agents.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            player.agents.take(2).forEach { agent ->
                                RemoteLogo(
                                    url = agent.iconUrl,
                                    contentDescription = agent.name,
                                    size = 26.dp,
                                    shape = RoundedCornerShape(7.dp)
                                )
                            }
                        }
                    }
                    StatusPill(label = player.rating, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
