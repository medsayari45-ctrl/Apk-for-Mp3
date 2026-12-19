package com.sayari.mohamed.musicplayer

import android.content.Context
import com.sayari.mohamed.musicplayer.data.local.prefs.SettingsDataStore
import com.sayari.mohamed.musicplayer.util.Tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsInitializer @Inject constructor(
    private val context: Context,
    private val dataStore: SettingsDataStore
) {
    fun init() {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val settings = dataStore.settings.first()
            Tr.lang = settings.language
        }
    }
}
