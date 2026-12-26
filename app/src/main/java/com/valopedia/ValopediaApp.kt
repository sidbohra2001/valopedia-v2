package com.valopedia

import android.app.Application
import com.valopedia.core.data.SettingsStore
import com.valopedia.core.data.ValopediaRepository
import com.valopedia.core.database.ValopediaDatabase
import com.valopedia.core.network.VlrService
import com.valopedia.widget.WidgetUpdateHelper

class AppContainer(private val app: Application) {
    private val database = ValopediaDatabase.getInstance(app)
    private val vlrService = VlrService()
    val settingsStore = SettingsStore(app)
    val repository = ValopediaRepository(
        service = vlrService,
        cacheDao = database.cacheDao(),
        favoriteTeamDao = database.favoriteTeamDao()
    )

    fun refreshWidgets() {
        WidgetUpdateHelper.refreshAll(app, forceNetwork = false)
    }
}

class ValopediaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
