package com.example

import android.app.Application
import com.example.audio.NovaEqualizerController
import com.example.audio.NovaPlaybackController
import com.example.data.db.NovaDatabase
import com.example.data.local.NovaRepository
import com.example.data.prefs.NovaPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class NovaApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: NovaDatabase by lazy { NovaDatabase.getInstance(this) }
    val repository: NovaRepository by lazy { NovaRepository(this, database.novaDao()) }
    val preferencesRepository: NovaPreferencesRepository by lazy { NovaPreferencesRepository(this) }
    val equalizerController: NovaEqualizerController by lazy { NovaEqualizerController() }
    val playbackController: NovaPlaybackController by lazy { NovaPlaybackController(this, appScope) }

    override fun onCreate() {
        super.onCreate()
    }
}
