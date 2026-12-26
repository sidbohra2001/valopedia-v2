package com.valopedia.core.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.valopedia.core.model.ArticleBlock
import com.valopedia.core.model.ArticleDetail
import com.valopedia.core.model.DetailTarget
import com.valopedia.core.model.EventDetail
import com.valopedia.core.model.MatchDetail
import com.valopedia.core.model.MapPlayerRow
import com.valopedia.core.model.MiniMatch
import com.valopedia.core.model.PlayerProfileDetail
import com.valopedia.core.model.PlayerStatSplit
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.StreamLink
import com.valopedia.core.model.TeamDetail
import com.valopedia.core.model.VlrFormatters

data class DetailUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val article: ArticleDetail? = null,
    val match: MatchDetail? = null,
    val event: EventDetail? = null,
    val team: TeamDetail? = null,
    val player: PlayerProfileDetail? = null
)

@Composable
fun DetailPane(
    target: DetailTarget,
    detailState: DetailUiState,
    spoilerFree: Boolean,
    favoriteTeamKeys: Set<String>,
    useCloseButton: Boolean,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavoriteTeam: (RankedTeam) -> Unit,
    onOpenTeamLink: (url: String, label: String) -> Unit,
    onOpenPlayerLink: (url: String, label: String) -> Unit,
    onOpenMatchLink: (url: String, label: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top navigation bar (Back when drilled in, Close on tablet split-pane root)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = if (canNavigateBack) onBack else onClose) {
                Icon(
                    imageVector = if (canNavigateBack || !useCloseButton) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                    contentDescription = if (canNavigateBack || !useCloseButton) "Back" else "Close details",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            val title = when (target) {
                is DetailTarget.Match, is DetailTarget.MatchLink -> "Match Details"
                is DetailTarget.Event -> "Tournament"
                is DetailTarget.News -> "Article"
                is DetailTarget.Team, is DetailTarget.TeamLink -> "Team Profile"
                is DetailTarget.Player, is DetailTarget.PlayerLink -> "Player Profile"
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (canNavigateBack && useCloseButton) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close details", tint = MaterialTheme.colorScheme.onBackground)
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        // Quick favorite toggle for RankedTeam targets
        if (target is DetailTarget.Team) {
            val isFav = favoriteTeamKeys.contains(target.item.id)
            OutlinedButton(
                onClick = { onToggleFavoriteTeam(target.item) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = if (isFav) statusWarningColor() else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isFav) "Remove from Favorite Teams" else "Add to Favorite Teams")
            }
        }

        when {
            detailState.isLoading -> LoadingStateView(message = "Loading full details in-app…")
            detailState.error != null -> ErrorStateView(message = detailState.error, onRetry = onRetry)
            target is DetailTarget.News && detailState.article != null ->
                ArticleBodyView(detailState.article)
            (target is DetailTarget.Match || target is DetailTarget.MatchLink) && detailState.match != null ->
                MatchDetailView(detailState.match, spoilerFree, onOpenTeamLink, onOpenPlayerLink)
            target is DetailTarget.Event && detailState.event != null ->
                EventDetailView(detailState.event, onOpenTeamLink, onOpenPlayerLink)
            (target is DetailTarget.Team || target is DetailTarget.TeamLink) && detailState.team != null ->
                TeamDetailView(detailState.team, spoilerFree, onOpenPlayerLink, onOpenMatchLink)
            (target is DetailTarget.Player || target is DetailTarget.PlayerLink) && detailState.player != null ->
                PlayerDetailView(detailState.player, spoilerFree, onOpenTeamLink, onOpenMatchLink)
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ArticleBodyView(article: ArticleDetail) {
    GlassCard(modifier = Modifier.fillMaxWidth(), emphasized = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (article.eventName.isNotEmpty()) {
                StatusPill(label = article.eventName, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = listOf(article.author, article.publishedLabel).filter { it.isNotEmpty() }.joinToString(" • "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (article.blocks.isEmpty()) {
                Text(
                    text = "No article text found on this page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                article.blocks.forEach { block ->
                    when (block) {
                        is ArticleBlock.Heading -> Text(
                            text = block.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        is ArticleBlock.Paragraph -> Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        is ArticleBlock.Quote -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = block.text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is ArticleBlock.Image -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AsyncImage(
                                model = block.url,
                                contentDescription = block.caption.ifEmpty { "Article image" },
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            if (block.caption.isNotEmpty()) {
                                Text(
                                    text = block.caption,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchDetailView(
    match: MatchDetail,
    spoilerFree: Boolean,
    onOpenTeamLink: (String, String) -> Unit,
    onOpenPlayerLink: (String, String) -> Unit
) {
    val hideScore = spoilerFree && match.statusNote.contains("final", ignoreCase = true)

    GlassCard(modifier = Modifier.fillMaxWidth(), emphasized = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = match.statusNote.ifEmpty { "MATCH" }.uppercase(),
                    color = if (match.statusNote.contains("live", true)) statusLiveColor() else statusInfoColor()
                )
                Text(
                    text = match.dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false)
                )
            }

            if (match.eventName.isNotEmpty()) {
                Text(
                    text = listOf(match.eventName, match.seriesLabel).filter { it.isNotEmpty() }.joinToString(" • "),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = match.team1Url.isNotEmpty()) { onOpenTeamLink(match.team1Url, match.team1Name) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RemoteLogo(url = match.team1LogoUrl, contentDescription = match.team1Name, size = 48.dp)
                    Text(match.team1Name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                }

                Text(
                    text = if (hideScore) "• : •" else "${match.team1Score} : ${match.team2Score}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = match.team2Url.isNotEmpty()) { onOpenTeamLink(match.team2Url, match.team2Name) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RemoteLogo(url = match.team2LogoUrl, contentDescription = match.team2Name, size = 48.dp)
                    Text(match.team2Name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                }
            }

            if (match.vetoNote.isNotEmpty()) {
                Text(
                    text = "Map Veto: ${match.vetoNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (match.streams.isNotEmpty()) {
        MatchStreamsCard(streams = match.streams)
    }

    if (match.maps.isNotEmpty()) {
        var selectedMapIdx by remember(match) { mutableIntStateOf(0) }
        var selectedSide by remember(match) { mutableStateOf("all") }
        val activeMap = match.maps.getOrNull(selectedMapIdx.coerceIn(0, match.maps.lastIndex))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            match.maps.forEachIndexed { idx, map ->
                FilterChip(
                    selected = idx == selectedMapIdx,
                    onClick = { selectedMapIdx = idx },
                    label = {
                        val scorePart = if (hideScore) "" else " (${map.team1Score}-${map.team2Score})"
                        Text("${map.mapName}$scorePart")
                    }
                )
            }
        }

        // Side filter chips (All / Attack / Defense) showing every player's splits
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All Sides", "t" to "Attack", "ct" to "Defense").forEach { (key, label) ->
                FilterChip(
                    selected = selectedSide == key,
                    onClick = { selectedSide = key },
                    label = { Text(label) }
                )
            }
        }

        activeMap?.let { m ->
            // Map summary card (map name, duration, score)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(m.mapName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        if (m.duration.isNotEmpty()) {
                            Text("Duration: ${m.duration}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!hideScore) {
                        Text(
                            text = "${m.team1Score} – ${m.team2Score}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (m.players.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Player scoreboard not available yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                val team1Players = m.players.filter { it.teamSide == 0 }
                val team2Players = m.players.filter { it.teamSide == 1 }

                // Separate full-stats card for Team 1
                if (team1Players.isNotEmpty()) {
                    TeamScoreboardCard(
                        teamName = m.team1Name,
                        teamLogoUrl = match.team1LogoUrl,
                        teamScore = if (hideScore) null else m.team1Score,
                        halfSummary = if (hideScore) "" else m.team1HalfSummary,
                        isWinner = !hideScore && m.team1Winner,
                        players = team1Players,
                        selectedSide = selectedSide,
                        onOpenPlayerLink = onOpenPlayerLink
                    )
                }

                // Separate full-stats card for Team 2
                if (team2Players.isNotEmpty()) {
                    TeamScoreboardCard(
                        teamName = m.team2Name,
                        teamLogoUrl = match.team2LogoUrl,
                        teamScore = if (hideScore) null else m.team2Score,
                        halfSummary = if (hideScore) "" else m.team2HalfSummary,
                        isWinner = !hideScore && m.team2Winner,
                        players = team2Players,
                        selectedSide = selectedSide,
                        onOpenPlayerLink = onOpenPlayerLink
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchStreamsCard(streams: List<StreamLink>) {
    val context = LocalContext.current
    val dark = isDarkMode()
    val official = streams.filter { it.type == "broadcast" }
    val watchParties = streams.filter { it.type != "broadcast" }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Streams (${streams.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            fun openStream(url: String) {
                if (!VlrFormatters.isSafeWebUrl(url)) return
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure {
                    Toast.makeText(context, "No app available to open stream", Toast.LENGTH_SHORT).show()
                }
            }

            if (official.isNotEmpty()) {
                Text(
                    text = "OFFICIAL BROADCASTS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                official.forEachIndexed { idx, stream ->
                    StreamLinkRow(stream = stream, dark = dark, onClick = { openStream(stream.url) })
                    if (idx < official.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }

            if (watchParties.isNotEmpty()) {
                if (official.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Text(
                    text = "WATCH PARTIES",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                watchParties.forEachIndexed { idx, stream ->
                    StreamLinkRow(stream = stream, dark = dark, onClick = { openStream(stream.url) })
                    if (idx < watchParties.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamLinkRow(
    stream: StreamLink,
    dark: Boolean,
    onClick: () -> Unit
) {
    val platformColor = when (stream.platform) {
        "twitch" -> if (dark) Color(0xFFC084FC) else Color(0xFF7C3AED)
        "youtube" -> if (dark) Color(0xFFFF7582) else Color(0xFFDC2626)
        "kick" -> if (dark) Color(0xFF4ADE80) else Color(0xFF15803D)
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusPill(label = stream.platform.uppercase(), color = platformColor)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stream.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (stream.flagCode.isNotEmpty()) {
                    Text(
                        text = stream.flagCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (stream.isOffline) {
            StatusPill(label = "OFFLINE", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            StatusPill(label = "WATCH", color = statusSuccessColor())
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TeamScoreboardCard(
    teamName: String,
    teamLogoUrl: String,
    teamScore: String?,
    halfSummary: String,
    isWinner: Boolean,
    players: List<MapPlayerRow>,
    selectedSide: String,
    onOpenPlayerLink: (String, String) -> Unit
) {
    val dark = isDarkMode()
    val horizontalScroll = rememberScrollState()
    val headerBg = if (dark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val zebraBg = if (dark) Color.White.copy(alpha = 0.04f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Team header with circular white-backed logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    RemoteLogo(url = teamLogoUrl, contentDescription = teamName, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = teamName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (halfSummary.isNotEmpty()) {
                            Text(
                                text = halfSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (teamScore != null) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        label = teamScore,
                        color = if (isWinner) statusSuccessColor() else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // True table layout: pinned Player column + horizontally scrollable numeric stat columns
            Row(modifier = Modifier.fillMaxWidth()) {
                // Pinned Player Column
                Column(modifier = Modifier.width(136.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(headerBg)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "PLAYER",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    players.forEachIndexed { idx, p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(if (idx % 2 == 1) zebraBg else Color.Transparent)
                                .clickable(enabled = p.playerUrl.isNotEmpty()) { onOpenPlayerLink(p.playerUrl, p.name) }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            p.agentIcons.firstOrNull()?.let { icon ->
                                RemoteLogo(url = icon, contentDescription = p.name, size = 24.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (p.flagCode.isNotEmpty()) {
                                    Text(
                                        text = p.flagCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (idx < players.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }

                // Subtle vertical separator between pinned player column and scrollable stats
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height((35 + players.size * 47).dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                // Scrollable Stats Columns: R | ACS | K | D | A | +/- | KAST | ADR | HS% | FK | FD | FK±
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScroll)
                ) {
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .background(headerBg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell("R", 52.dp)
                        TableHeaderCell("ACS", 52.dp)
                        TableHeaderCell("K", 40.dp)
                        TableHeaderCell("D", 40.dp)
                        TableHeaderCell("A", 40.dp)
                        TableHeaderCell("+/−", 48.dp)
                        TableHeaderCell("KAST", 56.dp)
                        TableHeaderCell("ADR", 52.dp)
                        TableHeaderCell("HS%", 52.dp)
                        TableHeaderCell("FK", 40.dp)
                        TableHeaderCell("FD", 40.dp)
                        TableHeaderCell("FK±", 48.dp)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    players.forEachIndexed { idx, p ->
                        val stats: PlayerStatSplit = when (selectedSide) {
                            "t" -> p.attack
                            "ct" -> p.defense
                            else -> PlayerStatSplit(
                                rating = p.rating,
                                acs = p.acs,
                                kills = p.kills,
                                deaths = p.deaths,
                                assists = p.assists,
                                kdDiff = p.kdDiff,
                                kast = p.kast,
                                adr = p.adr,
                                hsPercent = p.hsPercent,
                                firstKills = p.firstKills,
                                firstDeaths = p.firstDeaths,
                                fkDiff = p.fkDiff
                            )
                        }
                        Row(
                            modifier = Modifier
                                .height(46.dp)
                                .background(if (idx % 2 == 1) zebraBg else Color.Transparent)
                                .clickable(enabled = p.playerUrl.isNotEmpty()) { onOpenPlayerLink(p.playerUrl, p.name) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TableValueCell(stats.rating, 52.dp, color = MaterialTheme.colorScheme.primary, bold = true)
                            TableValueCell(stats.acs, 52.dp)
                            TableValueCell(stats.kills, 40.dp)
                            TableValueCell(stats.deaths, 40.dp)
                            TableValueCell(stats.assists, 40.dp)
                            TableValueCell(stats.kdDiff, 48.dp, colorCodeDiff = true)
                            TableValueCell(stats.kast, 56.dp)
                            TableValueCell(stats.adr, 52.dp)
                            TableValueCell(stats.hsPercent, 52.dp)
                            TableValueCell(stats.firstKills, 40.dp)
                            TableValueCell(stats.firstDeaths, 40.dp)
                            TableValueCell(stats.fkDiff, 48.dp, colorCodeDiff = true)
                        }
                        if (idx < players.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(label: String, width: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.width(width),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun TableValueCell(
    value: String,
    width: androidx.compose.ui.unit.Dp,
    color: androidx.compose.ui.graphics.Color? = null,
    bold: Boolean = false,
    colorCodeDiff: Boolean = false
) {
    val resolvedColor = when {
        color != null -> color
        colorCodeDiff && value.startsWith("+") -> statusSuccessColor()
        colorCodeDiff && value.startsWith("-") -> statusLiveColor()
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier.width(width),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (bold || colorCodeDiff) FontWeight.Bold else FontWeight.Medium,
            color = resolvedColor,
            maxLines = 1
        )
    }
}

@Composable
private fun EventDetailView(
    event: EventDetail,
    onOpenTeamLink: (String, String) -> Unit,
    onOpenPlayerLink: (String, String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), emphasized = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteLogo(url = event.thumbnailUrl, contentDescription = event.title, size = 56.dp, shape = RoundedCornerShape(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (event.subtitle.isNotEmpty()) {
                        Text(event.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            StatInfoRow("Dates", event.dates)
            StatInfoRow("Prize Pool", event.prize)
            if (event.location.isNotEmpty()) StatInfoRow("Location", event.location)
        }
    }

    if (event.teams.isNotEmpty()) {
        Text(
            text = "Participating Teams (${event.teams.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        // One card per team, with full-row-height team logo header + one player per row
        event.teams.forEach { team ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = team.teamUrl.isNotEmpty()) { onOpenTeamLink(team.teamUrl, team.name) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RemoteLogo(
                            url = team.logoUrl,
                            contentDescription = team.name,
                            size = 48.dp
                        )
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (team.teamUrl.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (team.players.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                            team.players.forEachIndexed { idx, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = p.playerUrl.isNotEmpty()) { onOpenPlayerLink(p.playerUrl, p.name) }
                                        .padding(horizontal = 4.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (p.flagCode.isNotEmpty()) {
                                        StatusPill(label = p.flagCode, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.playerUrl.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (idx < team.players.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamDetailView(
    team: TeamDetail,
    spoilerFree: Boolean,
    onOpenPlayerLink: (String, String) -> Unit,
    onOpenMatchLink: (String, String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), emphasized = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RemoteLogo(url = team.logoUrl, contentDescription = team.name, size = 58.dp, shape = RoundedCornerShape(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (team.rankLabel.isNotEmpty()) StatusPill(label = team.rankLabel, color = MaterialTheme.colorScheme.primary)
                        if (team.tag.isNotEmpty()) StatusPill(label = team.tag, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(team.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (team.country.isNotEmpty()) {
                        Text(team.country, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (team.ratingLabel.isNotEmpty()) StatInfoRow("VLR Rating", team.ratingLabel)
            StatInfoRow("Total Winnings", team.earnings)
        }
    }

    if (team.roster.isNotEmpty()) {
        Text("Roster (${team.roster.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        team.roster.forEach { member ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = if (member.playerUrl.isNotEmpty()) ({ onOpenPlayerLink(member.playerUrl, member.alias) }) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RemoteLogo(url = member.photoUrl, contentDescription = member.alias, size = 42.dp, shape = RoundedCornerShape(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.alias, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (member.realName.isNotEmpty()) {
                            Text(member.realName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    StatusPill(label = member.role.uppercase(), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (team.matches.isNotEmpty()) {
        Text("Matches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        team.matches.forEach { m -> MiniMatchCard(m, spoilerFree, onOpenMatchLink) }
    }
}

@Composable
private fun PlayerDetailView(
    player: PlayerProfileDetail,
    spoilerFree: Boolean,
    onOpenTeamLink: (String, String) -> Unit,
    onOpenMatchLink: (String, String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), emphasized = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RemoteLogo(url = player.photoUrl, contentDescription = player.handle, size = 60.dp, shape = RoundedCornerShape(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(player.handle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (player.realName.isNotEmpty()) {
                        Text(player.realName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (player.country.isNotEmpty()) {
                        Text(player.country, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (player.currentTeamName.isNotEmpty()) {
                GlassCard(
                    shape = RoundedCornerShape(14.dp),
                    elevation = 0.dp,
                    onClick = if (player.currentTeamUrl.isNotEmpty()) ({ onOpenTeamLink(player.currentTeamUrl, player.currentTeamName) }) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RemoteLogo(url = player.currentTeamLogoUrl, contentDescription = player.currentTeamName, size = 34.dp)
                        Column {
                            Text("Current Team", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(player.currentTeamName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            StatInfoRow("Total Winnings", player.totalWinnings)
        }
    }

    if (player.agentStats.isNotEmpty()) {
        Text("Agent Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        player.agentStats.forEach { a ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RemoteLogo(url = a.iconUrl, contentDescription = a.agentName, size = 34.dp, shape = RoundedCornerShape(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${a.agentName} • ${a.usage}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("ACS ${a.acs} • K:D ${a.kd} • KAST ${a.kast} • ADR ${a.adr}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(label = "R ${a.rating}", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (player.recentMatches.isNotEmpty()) {
        Text("Recent Matches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        player.recentMatches.forEach { m -> MiniMatchCard(m, spoilerFree, onOpenMatchLink) }
    }
}

@Composable
private fun MiniMatchCard(
    m: MiniMatch,
    spoilerFree: Boolean,
    onOpenMatchLink: (String, String) -> Unit
) {
    val badgeColor = when {
        spoilerFree && m.isWin != null -> MaterialTheme.colorScheme.onSurfaceVariant
        m.isWin == true -> statusSuccessColor()
        m.isWin == false -> statusLiveColor()
        else -> statusInfoColor()
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onOpenMatchLink(m.matchUrl, "${m.team1Name} vs ${m.team2Name}") }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${m.team1Name} vs ${m.team2Name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOf(m.eventName, m.stageLabel).filter { it.isNotEmpty() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                label = if (spoilerFree && m.isWin != null) "HIDDEN" else m.resultLabel.ifEmpty { "VIEW" },
                color = badgeColor
            )
        }
    }
}

@Composable
private fun StatInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}
