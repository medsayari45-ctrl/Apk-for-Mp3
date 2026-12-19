package com.sayari.mohamed.musicplayer.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by
    preferencesDataStore(name = "sayari_settings")

data class Settings(
    val eqPreset: Int = -1,
    val bass: Int = 0,
    val speed: Float = 1f,
    val fade: Boolean = false,
    val rgain: Boolean = true,
    val language: String = "ar",
    val dynamicTheme: Boolean = true,
    val sleepAt: Long = 0L,
    val ytQuality: String = "MEDIUM"
)

@Singleton
class SettingsDataStore @Inject constructor(private val context: Context) {

    private object Keys {
        val eqPreset = intPreferencesKey("eq")
        val bass = intPreferencesKey("bass")
        val speed = floatPreferencesKey("speed")
        val fade = booleanPreferencesKey("fade")
        val rgain = booleanPreferencesKey("rgain")
        val language = stringPreferencesKey("lang")
        val dynamicTheme = booleanPreferencesKey("dyn")
        val sleepAt = longPreferencesKey("sleep")
        val ytQuality = stringPreferencesKey("ytq")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            eqPreset = p[Keys.eqPreset] ?: -1,
            bass = p[Keys.bass] ?: 0,
            speed = p[Keys.speed] ?: 1f,
            fade = p[Keys.fade] ?: false,
            rgain = p[Keys.rgain] ?: true,
            language = p[Keys.language] ?: "ar",
            dynamicTheme = p[Keys.dynamicTheme] ?: true,
            sleepAt = p[Keys.sleepAt] ?: 0L,
            ytQuality = p[Keys.ytQuality] ?: "MEDIUM"
        )
    }

    suspend fun setEqPreset(v: Int) { context.dataStore.edit { it[Keys.eqPreset] = v } }
    suspend fun setBass(v: Int) { context.dataStore.edit { it[Keys.bass] = v } }
    suspend fun setSpeed(v: Float) { context.dataStore.edit { it[Keys.speed] = v } }
    suspend fun setFade(v: Boolean) { context.dataStore.edit { it[Keys.fade] = v } }
    suspend fun setRgain(v: Boolean) { context.dataStore.edit { it[Keys.rgain] = v } }
    suspend fun setLanguage(v: String) { context.dataStore.edit { it[Keys.language] = v } }
    suspend fun setDynamicTheme(v: Boolean) { context.dataStore.edit { it[Keys.dynamicTheme] = v } }
    suspend fun setSleepAt(v: Long) { context.dataStore.edit { it[Keys.sleepAt] = v } }
    suspend fun setYtQuality(v: String) { context.dataStore.edit { it[Keys.ytQuality] = v } }
}
