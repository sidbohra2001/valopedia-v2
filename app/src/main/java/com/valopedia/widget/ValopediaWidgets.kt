package com.valopedia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.valopedia.MainActivity
import com.valopedia.R
import com.valopedia.ValopediaApp
import com.valopedia.core.model.MatchItem
import com.valopedia.core.model.MatchStatus
import com.valopedia.core.model.NewsArticle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WidgetIntents {
    const val EXTRA_TAB = "extra_open_tab"
    const val EXTRA_MATCH_URL = "extra_open_match_url"
    const val EXTRA_MATCH_LABEL = "extra_open_match_label"
    const val EXTRA_NEWS_URL = "extra_open_news_url"
    const val EXTRA_NEWS_TITLE = "extra_open_news_title"

    const val ACTION_REFRESH_MATCHES = "com.valopedia.widget.ACTION_REFRESH_MATCHES"
    const val ACTION_REFRESH_FAV = "com.valopedia.widget.ACTION_REFRESH_FAV"
    const val ACTION_REFRESH_NEWS = "com.valopedia.widget.ACTION_REFRESH_NEWS"

    fun openAppPendingIntent(
        context: Context,
        requestCode: Int,
        tab: String? = null,
        matchUrl: String? = null,
        matchLabel: String? = null,
        newsUrl: String? = null,
        newsTitle: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            tab?.let { putExtra(EXTRA_TAB, it) }
            matchUrl?.let { putExtra(EXTRA_MATCH_URL, it) }
            matchLabel?.let { putExtra(EXTRA_MATCH_LABEL, it) }
            newsUrl?.let { putExtra(EXTRA_NEWS_URL, it) }
            newsTitle?.let { putExtra(EXTRA_NEWS_TITLE, it) }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun refreshBroadcastPendingIntent(
        context: Context,
        requestCode: Int,
        receiverClass: Class<*>,
        action: String
    ): PendingIntent {
        val intent = Intent(context, receiverClass).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

object WidgetUpdateHelper {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context, forceNetwork: Boolean = false) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        scope.launch {
            runCatching { updateMatchWidgets(appContext, manager, forceNetwork) }
            runCatching { updateFavoriteWidgets(appContext, manager, forceNetwork) }
            runCatching { updateNewsWidgets(appContext, manager, forceNetwork) }
        }
    }

    private fun timeStamp(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    suspend fun updateMatchWidgets(context: Context, manager: AppWidgetManager, forceNetwork: Boolean) {
        val ids = manager.getAppWidgetIds(ComponentName(context, MatchTickerWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as ValopediaApp
        val settings = app.container.settingsStore.settings.first()
        val matches = runCatching { app.container.repository.getMatches(forceNetwork).data }.getOrDefault(emptyList())
        val ordered = matches.sortedBy {
            when (it.status) {
                MatchStatus.LIVE -> 0
                MatchStatus.UPCOMING -> 1
                MatchStatus.COMPLETED -> 2
            }
        }.take(3)
        val liveCount = ordered.count { it.status == MatchStatus.LIVE }

        val views = RemoteViews(context.packageName, R.layout.widget_match_ticker).apply {
            setOnClickPendingIntent(
                R.id.widget_root,
                WidgetIntents.openAppPendingIntent(context, 100, tab = "MATCHES")
            )
            setOnClickPendingIntent(
                R.id.widget_refresh_btn,
                WidgetIntents.refreshBroadcastPendingIntent(
                    context,
                    101,
                    MatchTickerWidgetProvider::class.java,
                    WidgetIntents.ACTION_REFRESH_MATCHES
                )
            )
            setTextViewText(R.id.widget_match_badge, if (liveCount > 0) "$liveCount LIVE" else "NEXT")
            setTextViewText(R.id.widget_match_updated, timeStamp())

            val rows = listOf(
                Triple(R.id.match_row_1, Triple(R.id.match_1_teams, R.id.match_1_event, R.id.match_1_meta), 110),
                Triple(R.id.match_row_2, Triple(R.id.match_2_teams, R.id.match_2_event, R.id.match_2_meta), 111),
                Triple(R.id.match_row_3, Triple(R.id.match_3_teams, R.id.match_3_event, R.id.match_3_meta), 112)
            )

            if (ordered.isEmpty()) {
                setViewVisibility(R.id.match_row_1, View.VISIBLE)
                setTextViewText(R.id.match_1_teams, "No live or upcoming matches")
                setTextViewText(R.id.match_1_event, "Tap refresh or open Valopedia")
                setTextViewText(R.id.match_1_meta, "—")
                setViewVisibility(R.id.match_row_2, View.GONE)
                setViewVisibility(R.id.match_row_3, View.GONE)
            } else {
                rows.forEachIndexed { idx, (rowId, textIds, reqCode) ->
                    val item: MatchItem? = ordered.getOrNull(idx)
                    if (item == null) {
                        setViewVisibility(rowId, View.GONE)
                    } else {
                        setViewVisibility(rowId, View.VISIBLE)
                        val hideScore = settings.spoilerFree && item.status == MatchStatus.COMPLETED
                        val title = if (item.status == MatchStatus.UPCOMING || hideScore) {
                            "${item.team1Name} vs ${item.team2Name}"
                        } else {
                            "${item.team1Name}  ${item.team1Score}–${item.team2Score}  ${item.team2Name}"
                        }
                        setTextViewText(textIds.first, title)
                        setTextViewText(
                            textIds.second,
                            listOf(item.eventName, item.seriesLabel).filter { it.isNotEmpty() }.joinToString(" • ")
                                .ifEmpty { "VALORANT Match" }
                        )
                        val pillText = when (item.status) {
                            MatchStatus.LIVE -> "LIVE"
                            MatchStatus.COMPLETED -> if (hideScore) "DONE" else "FINAL"
                            MatchStatus.UPCOMING -> item.etaLabel.ifEmpty { item.timeLabel.ifEmpty { "SOON" } }
                        }
                        setTextViewText(textIds.third, pillText)
                        setInt(
                            textIds.third,
                            "setBackgroundResource",
                            if (item.status == MatchStatus.LIVE) R.drawable.widget_pill_crimson else R.drawable.widget_pill_teal
                        )
                        setOnClickPendingIntent(
                            rowId,
                            WidgetIntents.openAppPendingIntent(
                                context,
                                reqCode,
                                tab = "MATCHES",
                                matchUrl = item.url,
                                matchLabel = "${item.team1Name} vs ${item.team2Name}"
                            )
                        )
                    }
                }
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    suspend fun updateFavoriteWidgets(context: Context, manager: AppWidgetManager, forceNetwork: Boolean) {
        val ids = manager.getAppWidgetIds(ComponentName(context, FavoriteTeamWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as ValopediaApp
        val fav = app.container.repository.favoriteTeams.first().firstOrNull()
        val matches = runCatching { app.container.repository.getMatches(forceNetwork).data }.getOrDefault(emptyList())

        val views = RemoteViews(context.packageName, R.layout.widget_favorite_team).apply {
            setOnClickPendingIntent(
                R.id.fav_refresh_btn,
                WidgetIntents.refreshBroadcastPendingIntent(
                    context,
                    201,
                    FavoriteTeamWidgetProvider::class.java,
                    WidgetIntents.ACTION_REFRESH_FAV
                )
            )
            if (fav == null) {
                setOnClickPendingIntent(
                    R.id.fav_widget_root,
                    WidgetIntents.openAppPendingIntent(context, 200, tab = "RANKINGS")
                )
                setTextViewText(R.id.fav_team_name, "No team pinned yet")
                setTextViewText(R.id.fav_team_meta, "Tap to star a team in Rankings")
                setTextViewText(R.id.fav_team_rank_pill, "PIN")
                setTextViewText(R.id.fav_next_match_text, "Live & upcoming matches appear here")
                setTextViewText(R.id.fav_earnings_text, "")
            } else {
                val teamMatch = matches.firstOrNull { m ->
                    m.team1Name.equals(fav.name, ignoreCase = true) ||
                        m.team2Name.equals(fav.name, ignoreCase = true) ||
                        m.team1Name.contains(fav.name, ignoreCase = true) ||
                        m.team2Name.contains(fav.name, ignoreCase = true)
                }
                setTextViewText(R.id.fav_team_name, fav.name)
                setTextViewText(
                    R.id.fav_team_meta,
                    listOf(fav.regionName, fav.country, "Rec ${fav.record}").filter { it.isNotEmpty() }.joinToString(" • ")
                )
                setTextViewText(R.id.fav_team_rank_pill, "#${fav.rank}")
                setTextViewText(R.id.fav_earnings_text, fav.earnings)
                if (teamMatch != null) {
                    val opp = if (teamMatch.team1Name.contains(fav.name, ignoreCase = true)) teamMatch.team2Name else teamMatch.team1Name
                    val status = if (teamMatch.status == MatchStatus.LIVE) "LIVE" else teamMatch.etaLabel.ifEmpty { teamMatch.timeLabel }
                    setTextViewText(R.id.fav_next_match_text, "vs $opp  •  $status")
                    setOnClickPendingIntent(
                        R.id.fav_widget_root,
                        WidgetIntents.openAppPendingIntent(
                            context,
                            202,
                            tab = "MATCHES",
                            matchUrl = teamMatch.url,
                            matchLabel = "${teamMatch.team1Name} vs ${teamMatch.team2Name}"
                        )
                    )
                } else {
                    setTextViewText(R.id.fav_next_match_text, "No upcoming match scheduled")
                    setOnClickPendingIntent(
                        R.id.fav_widget_root,
                        WidgetIntents.openAppPendingIntent(context, 200, tab = "RANKINGS")
                    )
                }
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    suspend fun updateNewsWidgets(context: Context, manager: AppWidgetManager, forceNetwork: Boolean) {
        val ids = manager.getAppWidgetIds(ComponentName(context, NewsPulseWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val app = context.applicationContext as ValopediaApp
        val articles = runCatching { app.container.repository.getNewsPage(1, forceNetwork).data.articles }.getOrDefault(emptyList()).take(3)

        val views = RemoteViews(context.packageName, R.layout.widget_news_pulse).apply {
            setOnClickPendingIntent(
                R.id.news_widget_root,
                WidgetIntents.openAppPendingIntent(context, 300, tab = "HOME")
            )
            setOnClickPendingIntent(
                R.id.news_refresh_btn,
                WidgetIntents.refreshBroadcastPendingIntent(
                    context,
                    301,
                    NewsPulseWidgetProvider::class.java,
                    WidgetIntents.ACTION_REFRESH_NEWS
                )
            )
            setTextViewText(R.id.news_widget_updated, timeStamp())

            val rows = listOf(
                Triple(R.id.news_row_1, R.id.news_1_title to R.id.news_1_meta, 310),
                Triple(R.id.news_row_2, R.id.news_2_title to R.id.news_2_meta, 311),
                Triple(R.id.news_row_3, R.id.news_3_title to R.id.news_3_meta, 312)
            )

            if (articles.isEmpty()) {
                setViewVisibility(R.id.news_row_1, View.VISIBLE)
                setTextViewText(R.id.news_1_title, "No headlines cached yet")
                setTextViewText(R.id.news_1_meta, "Tap refresh to fetch from VLR.gg")
                setViewVisibility(R.id.news_row_2, View.GONE)
                setViewVisibility(R.id.news_row_3, View.GONE)
            } else {
                rows.forEachIndexed { idx, (rowId, textIds, reqCode) ->
                    val article: NewsArticle? = articles.getOrNull(idx)
                    if (article == null) {
                        setViewVisibility(rowId, View.GONE)
                    } else {
                        setViewVisibility(rowId, View.VISIBLE)
                        setTextViewText(textIds.first, article.title)
                        setTextViewText(
                            textIds.second,
                            listOf(article.author, article.date, article.regionCode).filter { it.isNotEmpty() }.joinToString(" • ")
                        )
                        setOnClickPendingIntent(
                            rowId,
                            WidgetIntents.openAppPendingIntent(
                                context,
                                reqCode,
                                tab = "HOME",
                                newsUrl = article.url,
                                newsTitle = article.title
                            )
                        )
                    }
                }
            }
        }
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}

class MatchTickerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdateHelper.updateMatchWidgets(context, manager, forceNetwork = false)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetIntents.ACTION_REFRESH_MATCHES) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetUpdateHelper.updateMatchWidgets(context, AppWidgetManager.getInstance(context), forceNetwork = true)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class FavoriteTeamWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdateHelper.updateFavoriteWidgets(context, manager, forceNetwork = false)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetIntents.ACTION_REFRESH_FAV) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetUpdateHelper.updateFavoriteWidgets(context, AppWidgetManager.getInstance(context), forceNetwork = true)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class NewsPulseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdateHelper.updateNewsWidgets(context, manager, forceNetwork = false)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetIntents.ACTION_REFRESH_NEWS) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    WidgetUpdateHelper.updateNewsWidgets(context, AppWidgetManager.getInstance(context), forceNetwork = true)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
