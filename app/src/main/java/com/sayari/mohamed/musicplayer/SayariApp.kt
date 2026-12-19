package com.sayari.mohamed.musicplayer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SayariApp : Application() {
    @Inject lateinit var settingsInitializer: SettingsInitializer
    override fun onCreate() {
        super.onCreate()
        settingsInitializer.init()
    }
}
