package com.valopedia

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.valopedia.core.model.DetailTarget
import com.valopedia.core.model.NewsArticle
import com.valopedia.core.model.ThemeMode
import com.valopedia.widget.WidgetIntents
import com.valopedia.core.ui.components.AmbientGlassBackdrop
import com.valopedia.core.ui.components.DetailPane
import com.valopedia.core.ui.components.glassBorderStroke
import com.valopedia.core.ui.components.glassFillBrush
import com.valopedia.core.ui.components.glassFrostSheenBrush
import com.valopedia.core.ui.components.isDarkMode
import com.valopedia.core.ui.theme.ValopediaTheme
import com.valopedia.feature.events.EventsScreen
import com.valopedia.feature.home.HomeScreen
import com.valopedia.feature.matches.MatchesScreen
import com.valopedia.feature.rankings.RankingsScreen
import com.valopedia.feature.settings.SettingsScreen
import com.valopedia.feature.stats.StatsScreen

enum class ValTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    MATCHES("Matches", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    EVENTS("Events", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    RANKINGS("Ranks", Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard),
    STATS("Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    SETTINGS("More", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    private val pendingWidgetIntent = androidx.compose.runtime.mutableStateOf<Intent?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()
        pendingWidgetIntent.value = intent
        val app = application as ValopediaApp
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container))
            val widgetIntent by pendingWidgetIntent
            val settings by vm.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }

            // Keep system status bar & navigation bar icons legible in both Light and true #000000 Dark mode
            LaunchedEffect(useDark) {
                val style = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            ValopediaTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                ValopediaRoot(
                    viewModel = vm,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    widgetIntent = widgetIntent,
                    onConsumeWidgetIntent = { pendingWidgetIntent.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingWidgetIntent.value = intent
    }

    override fun onResume() {
        super.onResume()
        requestHighestRefreshRate()
    }

    /**
     * Requests the highest refresh rate supported at the display's native resolution (e.g. 90Hz / 120Hz / 144Hz).
     */
    private fun requestHighestRefreshRate() {
        val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val currentMode = currentDisplay.mode ?: return
        val bestMode = currentDisplay.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return

        val params = window.attributes
        if (params.preferredDisplayModeId != bestMode.modeId) {
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }
}

@Composable
private fun ValopediaRoot(
    viewModel: MainViewModel,
    widthSizeClass: WindowWidthSizeClass,
    widgetIntent: Intent? = null,
    onConsumeWidgetIntent: () -> Unit = {}
) {
    var activeTab by rememberSaveable { mutableStateOf(ValTab.HOME) }

    // Handle deep links tapped from home-screen widgets
    LaunchedEffect(widgetIntent) {
        val intent = widgetIntent ?: return@LaunchedEffect
        val tabName = intent.getStringExtra(WidgetIntents.EXTRA_TAB)
        val matchUrl = intent.getStringExtra(WidgetIntents.EXTRA_MATCH_URL)
        val matchLabel = intent.getStringExtra(WidgetIntents.EXTRA_MATCH_LABEL)
        val newsUrl = intent.getStringExtra(WidgetIntents.EXTRA_NEWS_URL)
        val newsTitle = intent.getStringExtra(WidgetIntents.EXTRA_NEWS_TITLE)

        if (!tabName.isNullOrBlank()) {
            runCatching { ValTab.valueOf(tabName) }.getOrNull()?.let { activeTab = it }
        }
        if (!matchUrl.isNullOrBlank()) {
            viewModel.openDetail(DetailTarget.MatchLink(matchUrl, matchLabel ?: "Match"))
        } else if (!newsUrl.isNullOrBlank()) {
            viewModel.openDetail(
                DetailTarget.News(
                    NewsArticle(
                        id = newsUrl,
                        title = newsTitle ?: "Article",
                        description = "",
                        date = "",
                        author = "",
                        regionCode = "",
                        url = newsUrl
                    )
                )
            )
        }
        if (tabName != null || matchUrl != null || newsUrl != null) {
            onConsumeWidgetIntent()
        }
    }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val detailTarget = detailStack.lastOrNull()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val favoriteTeams by viewModel.favoriteTeams.collectAsStateWithLifecycle()
    val favoriteTeamKeys by viewModel.favoriteTeamKeys.collectAsStateWithLifecycle()

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val isTwoPane = widthSizeClass == WindowWidthSizeClass.Expanded

    BackHandler(enabled = detailTarget != null) {
        viewModel.popDetail()
    }

    AmbientGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
                        ) {
                            Spacer(Modifier.weight(1f))
                            ValTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = tab
                                        if (!isTwoPane) viewModel.closeDetail()
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    if (isTwoPane && activeTab != ValTab.SETTINGS) {
                        val showSplit = detailTarget != null
                        val splitWeight by animateFloatAsState(
                            targetValue = if (showSplit) 0.5f else 0.0001f,
                            animationSpec = tween(durationMillis = 280),
                            label = "splitWeight"
                        )
                        val primaryWeight = (1f - splitWeight).coerceAtLeast(0.5f)

                        Box(
                            modifier = Modifier
                                .weight(primaryWeight)
                                .fillMaxHeight()
                        ) {
                            ActiveTabContent(
                                activeTab = activeTab,
                                viewModel = viewModel,
                                spoilerFree = settings.spoilerFree,
                                favoriteTeams = favoriteTeams,
                                favoriteTeamKeys = favoriteTeamKeys,
                                onNavigateTab = { activeTab = it }
                            )
                        }

                        AnimatedVisibility(
                            visible = showSplit,
                            enter = expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(280)) + fadeIn(tween(220)),
                            exit = shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(240)) + fadeOut(tween(180)),
                            modifier = Modifier
                                .weight(splitWeight)
                                .fillMaxHeight()
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                detailTarget?.let { target ->
                                    DetailPane(
                                        target = target,
                                        detailState = detailState,
                                        spoilerFree = settings.spoilerFree,
                                        favoriteTeamKeys = favoriteTeamKeys,
                                        useCloseButton = true,
                                        canNavigateBack = detailStack.size > 1,
                                        onBack = viewModel::popDetail,
                                        onClose = viewModel::closeDetail,
                                        onRetry = viewModel::retryCurrentDetail,
                                        onToggleFavoriteTeam = viewModel::toggleFavoriteTeam,
                                        onOpenTeamLink = { url, label -> viewModel.openDetail(DetailTarget.TeamLink(url, label)) },
                                        onOpenPlayerLink = { url, label -> viewModel.openDetail(DetailTarget.PlayerLink(url, label)) },
                                        onOpenMatchLink = { url, label -> viewModel.openDetail(DetailTarget.MatchLink(url, label)) },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                            }
                        }
                    } else if (detailTarget != null) {
                        DetailPane(
                            target = detailTarget,
                            detailState = detailState,
                            spoilerFree = settings.spoilerFree,
                            favoriteTeamKeys = favoriteTeamKeys,
                            useCloseButton = false,
                            canNavigateBack = detailStack.size > 1,
                            onBack = viewModel::popDetail,
                            onClose = viewModel::closeDetail,
                            onRetry = viewModel::retryCurrentDetail,
                            onToggleFavoriteTeam = viewModel::toggleFavoriteTeam,
                            onOpenTeamLink = { url, label -> viewModel.openDetail(DetailTarget.TeamLink(url, label)) },
                            onOpenPlayerLink = { url, label -> viewModel.openDetail(DetailTarget.PlayerLink(url, label)) },
                            onOpenMatchLink = { url, label -> viewModel.openDetail(DetailTarget.MatchLink(url, label)) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ActiveTabContent(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            spoilerFree = settings.spoilerFree,
                            favoriteTeams = favoriteTeams,
                            favoriteTeamKeys = favoriteTeamKeys,
                            onNavigateTab = { activeTab = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Floating frosted-glass capsule bottom navigation bar on phones
                if (!useRail && detailTarget == null) {
                    FloatingGlassCapsuleNavBar(
                        activeTab = activeTab,
                        onSelectTab = { tab ->
                            activeTab = tab
                            viewModel.closeDetail()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTabContent(
    activeTab: ValTab,
    viewModel: MainViewModel,
    spoilerFree: Boolean,
    favoriteTeams: List<com.valopedia.core.model.FavoriteTeam>,
    favoriteTeamKeys: Set<String>,
    onNavigateTab: (ValTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val rankingsState by viewModel.rankingsState.collectAsStateWithLifecycle()
    val statsState by viewModel.statsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val healthState by viewModel.healthState.collectAsStateWithLifecycle()
    val cacheMessage by viewModel.cacheMessage.collectAsStateWithLifecycle()

    when (activeTab) {
        ValTab.HOME -> HomeScreen(
            state = homeState,
            favoriteTeams = favoriteTeams,
            spoilerFree = spoilerFree,
            onRefresh = { viewModel.loadHome(forceRefresh = true) },
            onSelectNewsPage = viewModel::selectNewsPage,
            onOpenMatches = { onNavigateTab(ValTab.MATCHES) },
            onOpenEvents = { onNavigateTab(ValTab.EVENTS) },
            onOpenRankings = { onNavigateTab(ValTab.RANKINGS) },
            onMatchClick = { viewModel.openDetail(DetailTarget.Match(it)) },
            onNewsClick = { viewModel.openDetail(DetailTarget.News(it)) },
            onEventClick = { viewModel.openDetail(DetailTarget.Event(it)) },
            modifier = modifier
        )

        ValTab.MATCHES -> MatchesScreen(
            state = matchesState,
            spoilerFree = spoilerFree,
            onSelectTab = viewModel::selectMatchTab,
            onRefresh = { viewModel.loadMatches(forceRefresh = true) },
            onMatchClick = { viewModel.openDetail(DetailTarget.Match(it)) },
            modifier = modifier
        )

        ValTab.EVENTS -> EventsScreen(
            state = eventsState,
            onSelectFilter = viewModel::selectEventFilter,
            onRefresh = { viewModel.loadEvents(forceRefresh = true) },
            onEventClick = { viewModel.openDetail(DetailTarget.Event(it)) },
            modifier = modifier
        )

        ValTab.RANKINGS -> RankingsScreen(
            state = rankingsState,
            favoriteTeamKeys = favoriteTeamKeys,
            onSelectRegion = viewModel::selectRankingRegion,
            onRefresh = { viewModel.loadRankings(forceRefresh = true) },
            onTeamClick = { viewModel.openDetail(DetailTarget.Team(it)) },
            onToggleFavorite = viewModel::toggleFavoriteTeam,
            modifier = modifier
        )

        ValTab.STATS -> StatsScreen(
            state = statsState,
            onSelectRegion = viewModel::selectStatsRegion,
            onSelectTimespan = viewModel::selectStatsTimespan,
            onSearchQueryChange = viewModel::onStatsSearchChange,
            onSelectOrg = viewModel::selectStatsOrg,
            onToggleSort = viewModel::toggleStatsSort,
            onRefresh = { viewModel.loadStats(forceRefresh = true) },
            onPlayerClick = { viewModel.openDetail(DetailTarget.Player(it)) },
            modifier = modifier
        )

        ValTab.SETTINGS -> SettingsScreen(
            settings = settings,
            healthState = healthState,
            favoriteTeams = favoriteTeams,
            cacheClearedMessage = cacheMessage,
            onThemeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColor,
            onSpoilerFreeChange = viewModel::setSpoilerFree,
            onRunHealthCheck = viewModel::runHealthCheck,
            onClearCache = viewModel::clearCache,
            onRemoveFavoriteTeam = viewModel::removeFavoriteTeam,
            modifier = modifier
        )
    }
}

@Composable
private fun FloatingGlassCapsuleNavBar(
    activeTab: ValTab,
    onSelectTab: (ValTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val capsuleShape = RoundedCornerShape(32.dp)
    val dark = isDarkMode()
    val shadowColor = if (dark) Color(0xFFFF4655).copy(alpha = 0.28f) else Color(0xFF1F1221).copy(alpha = 0.20f)
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(26.dp) else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .shadow(20.dp, capsuleShape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(capsuleShape)
    ) {
        Box(modifier = Modifier.matchParentSize().then(blurModifier).background(glassFillBrush(emphasized = true)))
        Box(modifier = Modifier.matchParentSize().background(glassFrostSheenBrush()))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ValTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val pillColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.24f else 0.14f)
                    } else Color.Transparent,
                    label = "navPill"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) {
                        if (dark) Color(0xFFFFB8BF) else MaterialTheme.colorScheme.primary
                    } else {
                        if (dark) Color(0xFFD5DAE8) else MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "navTint"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 0.96f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "navScale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp).scale(iconScale)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.matchParentSize().border(glassBorderStroke(emphasized = true, width = 1.25.dp), capsuleShape))
    }
}
