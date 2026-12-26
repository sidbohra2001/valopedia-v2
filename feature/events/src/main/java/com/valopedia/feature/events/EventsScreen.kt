package com.valopedia.feature.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.valopedia.core.model.EsportsEvent
import com.valopedia.core.model.EventStatus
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

enum class EventFilter(val label: String) {
    ALL("All"),
    ONGOING("Ongoing"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

data class EventsUiState(
    val selectedFilter: EventFilter = EventFilter.ALL,
    val isLoading: Boolean = false,
    val events: List<EsportsEvent> = emptyList(),
    val isStale: Boolean = false,
    val error: String? = null
)

@Composable
fun EventsScreen(
    state: EventsUiState,
    onSelectFilter: (EventFilter) -> Unit,
    onRefresh: () -> Unit,
    onEventClick: (EsportsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = when (state.selectedFilter) {
        EventFilter.ALL -> state.events
        EventFilter.ONGOING -> state.events.filter { it.status == EventStatus.ONGOING }
        EventFilter.UPCOMING -> state.events.filter { it.status == EventStatus.UPCOMING }
        EventFilter.COMPLETED -> state.events.filter { it.status == EventStatus.COMPLETED }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Events",
                subtitle = "VCT, Challengers, Game Changers & Off-season",
                trailing = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh events", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EventFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        if (state.isStale) {
            item { StaleCacheBanner(onRetry = onRefresh, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.isLoading && state.events.isEmpty()) {
            item { LoadingStateView() }
            return@LazyColumn
        }
        if (state.error != null && state.events.isEmpty()) {
            item { ErrorStateView(message = state.error, onRetry = onRefresh) }
            return@LazyColumn
        }
        if (visible.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No matching tournaments",
                    subtitle = "Try switching the status filter or refresh."
                )
            }
            return@LazyColumn
        }

        items(visible, key = { it.id }) { event ->
            val color = when (event.status) {
                EventStatus.ONGOING -> statusLiveColor()
                EventStatus.UPCOMING -> statusInfoColor()
                EventStatus.COMPLETED -> statusSuccessColor()
            }
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                onClick = { onEventClick(event) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FullHeightLogo(
                        url = event.thumbnailUrl,
                        contentDescription = event.title,
                        width = 60.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = event.status.name, color = color)
                            if (event.regionCode.isNotEmpty()) {
                                Text(event.regionCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(event.prize, style = MaterialTheme.typography.labelLarge, color = statusSuccessColor())
                            Text(event.dates, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
