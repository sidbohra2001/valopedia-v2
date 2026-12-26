package com.valopedia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.valopedia.core.data.SettingsStore
import com.valopedia.core.data.ValopediaRepository
import com.valopedia.core.model.AppSettings
import com.valopedia.core.model.DetailTarget
import com.valopedia.core.model.FavoriteTeam
import com.valopedia.core.model.RankedTeam
import com.valopedia.core.model.RankingRegion
import com.valopedia.core.model.StatsRegion
import com.valopedia.core.model.StatsSortField
import com.valopedia.core.model.StatsTimespan
import com.valopedia.core.model.ThemeMode
import com.valopedia.core.ui.components.DetailUiState
import com.valopedia.feature.events.EventFilter
import com.valopedia.feature.events.EventsUiState
import com.valopedia.feature.home.HomeUiState
import com.valopedia.feature.matches.MatchTab
import com.valopedia.feature.matches.MatchesUiState
import com.valopedia.feature.rankings.RankingsUiState
import com.valopedia.feature.settings.HealthUiState
import com.valopedia.feature.stats.StatsUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: ValopediaRepository,
    private val settingsStore: SettingsStore,
    private val onSyncWidgets: () -> Unit = {}
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val favoriteTeams: StateFlow<List<FavoriteTeam>> = repository.favoriteTeams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteTeamKeys: StateFlow<Set<String>> = repository.favoriteTeamKeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _homeState = MutableStateFlow(HomeUiState(isLoading = true))
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _matchesState = MutableStateFlow(MatchesUiState(isLoading = true))
    val matchesState: StateFlow<MatchesUiState> = _matchesState.asStateFlow()

    private val _eventsState = MutableStateFlow(EventsUiState(isLoading = true))
    val eventsState: StateFlow<EventsUiState> = _eventsState.asStateFlow()

    private val _rankingsState = MutableStateFlow(RankingsUiState(isLoading = true))
    val rankingsState: StateFlow<RankingsUiState> = _rankingsState.asStateFlow()

    private val _statsState = MutableStateFlow(StatsUiState(isLoading = true))
    val statsState: StateFlow<StatsUiState> = _statsState.asStateFlow()

    private val _healthState = MutableStateFlow(HealthUiState())
    val healthState: StateFlow<HealthUiState> = _healthState.asStateFlow()

    private val _cacheMessage = MutableStateFlow<String?>(null)
    val cacheMessage: StateFlow<String?> = _cacheMessage.asStateFlow()

    // In-app detail navigation stack (supports drilling Match -> Team -> Player -> Match with zero external redirects)
    private val _detailStack = MutableStateFlow<List<DetailTarget>>(emptyList())
    val detailStack: StateFlow<List<DetailTarget>> = _detailStack.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    init {
        loadHome(forceRefresh = false)
        loadMatches(forceRefresh = false)
        loadEvents(forceRefresh = false)
        loadRankings(_rankingsState.value.selectedRegion, forceRefresh = false)
        loadStats(_statsState.value.selectedRegion, _statsState.value.selectedTimespan, forceRefresh = false)
    }

    fun openDetail(target: DetailTarget) {
        _detailStack.update { it + target }
        fetchDetailFor(target)
    }

    fun popDetail() {
        val current = _detailStack.value
        if (current.size <= 1) {
            closeDetail()
        } else {
            val next = current.dropLast(1)
            _detailStack.value = next
            fetchDetailFor(next.last())
        }
    }

    fun closeDetail() {
        _detailStack.value = emptyList()
        _detailState.value = DetailUiState()
    }

    fun retryCurrentDetail() {
        _detailStack.value.lastOrNull()?.let { fetchDetailFor(it) }
    }

    private fun fetchDetailFor(target: DetailTarget) {
        viewModelScope.launch {
            _detailState.value = DetailUiState(isLoading = true)
            try {
                when (target) {
                    is DetailTarget.News -> {
                        val article = repository.getArticleDetail(target.item.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(article = article)
                        }
                    }
                    is DetailTarget.Match -> {
                        val detail = repository.getMatchDetail(target.item.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(match = detail)
                        }
                    }
                    is DetailTarget.MatchLink -> {
                        val detail = repository.getMatchDetail(target.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(match = detail)
                        }
                    }
                    is DetailTarget.Event -> {
                        val detail = repository.getEventDetail(target.item.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(event = detail)
                        }
                    }
                    is DetailTarget.Team -> {
                        val detail = repository.getTeamDetail(target.item.teamUrl)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(team = detail)
                        }
                    }
                    is DetailTarget.TeamLink -> {
                        val detail = repository.getTeamDetail(target.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(team = detail)
                        }
                    }
                    is DetailTarget.Player -> {
                        val detail = repository.getPlayerDetail(target.item.profileUrl)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(player = detail)
                        }
                    }
                    is DetailTarget.PlayerLink -> {
                        val detail = repository.getPlayerDetail(target.url)
                        if (_detailStack.value.lastOrNull() == target) {
                            _detailState.value = DetailUiState(player = detail)
                        }
                    }
                }
            } catch (e: Exception) {
                if (_detailStack.value.lastOrNull() == target) {
                    _detailState.value = DetailUiState(error = e.localizedMessage ?: "Failed to load details")
                }
            }
        }
    }

    fun loadHome(forceRefresh: Boolean = false) {
        val currentPage = _homeState.value.newsPage
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, error = null) }
            try {
                val matchesDeferred = async { runCatching { repository.getMatches(forceRefresh) } }
                val newsDeferred = async { runCatching { repository.getNewsPage(currentPage, forceRefresh) } }
                val eventsDeferred = async { runCatching { repository.getEvents(1, forceRefresh) } }

                val mRes = matchesDeferred.await()
                val nRes = newsDeferred.await()
                val eRes = eventsDeferred.await()

                val matches = mRes.getOrNull()?.data.orEmpty()
                val newsPage = nRes.getOrNull()?.data
                val news = newsPage?.articles.orEmpty()
                val events = eRes.getOrNull()?.data.orEmpty()
                val isStale = (mRes.getOrNull()?.isStale == true) ||
                    (nRes.getOrNull()?.isStale == true) ||
                    (eRes.getOrNull()?.isStale == true)
                val firstErr = listOfNotNull(
                    mRes.exceptionOrNull()?.localizedMessage,
                    nRes.exceptionOrNull()?.localizedMessage,
                    eRes.exceptionOrNull()?.localizedMessage
                ).firstOrNull()

                _homeState.update {
                    it.copy(
                        isLoading = false,
                        matches = if (matches.isNotEmpty()) matches else it.matches,
                        news = if (news.isNotEmpty()) news else it.news,
                        newsPage = newsPage?.page ?: it.newsPage,
                        newsTotalPages = newsPage?.totalPages ?: it.newsTotalPages,
                        events = if (events.isNotEmpty()) events else it.events,
                        isStale = isStale,
                        error = if (matches.isEmpty() && news.isEmpty()) firstErr else null
                    )
                }
                onSyncWidgets()
            } catch (e: Exception) {
                _homeState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load feed") }
            }
        }
    }

    fun selectNewsPage(page: Int) {
        viewModelScope.launch {
            _homeState.update { it.copy(isNewsLoading = true, newsPage = page) }
            try {
                val res = repository.getNewsPage(page, forceRefresh = false)
                _homeState.update {
                    it.copy(
                        isNewsLoading = false,
                        news = res.data.articles,
                        newsPage = res.data.page,
                        newsTotalPages = res.data.totalPages,
                        isStale = res.isStale
                    )
                }
            } catch (e: Exception) {
                _homeState.update {
                    it.copy(
                        isNewsLoading = false,
                        error = e.localizedMessage ?: "Failed to load news page $page"
                    )
                }
            }
        }
    }

    fun selectMatchTab(tab: MatchTab) {
        _matchesState.update { it.copy(selectedTab = tab) }
        if (tab == MatchTab.RESULTS && _matchesState.value.results.isEmpty()) {
            loadMatches(forceRefresh = false)
        }
    }

    fun loadMatches(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _matchesState.update { it.copy(isLoading = true, error = null) }
            try {
                val upDef = async { runCatching { repository.getMatches(forceRefresh) } }
                val resDef = async { runCatching { repository.getResults(1, forceRefresh) } }
                val up = upDef.await()
                val res = resDef.await()

                val upData = up.getOrNull()?.data.orEmpty()
                val resData = res.getOrNull()?.data.orEmpty()
                val stale = (up.getOrNull()?.isStale == true) || (res.getOrNull()?.isStale == true)
                val err = up.exceptionOrNull()?.localizedMessage ?: res.exceptionOrNull()?.localizedMessage

                _matchesState.update {
                    it.copy(
                        isLoading = false,
                        upcomingMatches = if (upData.isNotEmpty()) upData else it.upcomingMatches,
                        results = if (resData.isNotEmpty()) resData else it.results,
                        isStale = stale,
                        error = if (upData.isEmpty() && resData.isEmpty()) err else null
                    )
                }
            } catch (e: Exception) {
                _matchesState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load matches") }
            }
        }
    }

    fun selectEventFilter(filter: EventFilter) {
        _eventsState.update { it.copy(selectedFilter = filter) }
    }

    fun loadEvents(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _eventsState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = repository.getEvents(1, forceRefresh)
                _eventsState.update {
                    it.copy(
                        isLoading = false,
                        events = result.data,
                        isStale = result.isStale,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _eventsState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load events") }
            }
        }
    }

    fun selectRankingRegion(region: RankingRegion) {
        _rankingsState.update { it.copy(selectedRegion = region) }
        loadRankings(region, forceRefresh = false)
    }

    fun loadRankings(region: RankingRegion = _rankingsState.value.selectedRegion, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _rankingsState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = repository.getRankings(region, forceRefresh)
                _rankingsState.update {
                    it.copy(
                        isLoading = false,
                        teams = result.data,
                        isStale = result.isStale,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _rankingsState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load rankings") }
            }
        }
    }

    fun toggleFavoriteTeam(team: RankedTeam) {
        viewModelScope.launch {
            val isFav = favoriteTeamKeys.value.contains(team.id)
            repository.toggleFavoriteTeam(team, isFav)
            onSyncWidgets()
        }
    }

    fun removeFavoriteTeam(teamKey: String) {
        viewModelScope.launch {
            repository.removeFavoriteTeam(teamKey)
            onSyncWidgets()
        }
    }

    fun selectStatsRegion(region: StatsRegion) {
        _statsState.update { it.copy(selectedRegion = region, selectedOrg = null) }
        loadStats(region, _statsState.value.selectedTimespan, forceRefresh = false)
    }

    fun selectStatsTimespan(span: StatsTimespan) {
        _statsState.update { it.copy(selectedTimespan = span, selectedOrg = null) }
        loadStats(_statsState.value.selectedRegion, span, forceRefresh = false)
    }

    fun onStatsSearchChange(query: String) {
        _statsState.update { it.copy(searchQuery = query) }
    }

    fun selectStatsOrg(org: String?) {
        _statsState.update { it.copy(selectedOrg = org) }
    }

    fun toggleStatsSort(field: StatsSortField) {
        _statsState.update { current ->
            if (current.sortField == field) {
                current.copy(sortDescending = !current.sortDescending)
            } else {
                current.copy(sortField = field, sortDescending = true)
            }
        }
    }

    fun loadStats(
        region: StatsRegion = _statsState.value.selectedRegion,
        timespan: StatsTimespan = _statsState.value.selectedTimespan,
        forceRefresh: Boolean = false
    ) {
        viewModelScope.launch {
            _statsState.update { it.copy(isLoading = true, error = null) }
            try {
                val result = repository.getStats(region, timespan, forceRefresh)
                _statsState.update {
                    it.copy(
                        isLoading = false,
                        players = result.data,
                        isStale = result.isStale,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _statsState.update { it.copy(isLoading = false, error = e.localizedMessage ?: "Failed to load stats") }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDynamicColor(enabled) }
    }

    fun setSpoilerFree(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setSpoilerFree(enabled)
            onSyncWidgets()
        }
    }

    fun runHealthCheck() {
        viewModelScope.launch {
            _healthState.update { it.copy(isChecking = true) }
            val result = repository.checkHealth()
            _healthState.update { it.copy(isChecking = false, result = result) }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearCache()
            _cacheMessage.value = "Cache cleared — pull to refresh any tab."
            delay(3_000)
            _cacheMessage.value = null
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container.repository, container.settingsStore, container::refreshWidgets) as T
        }
    }
}
