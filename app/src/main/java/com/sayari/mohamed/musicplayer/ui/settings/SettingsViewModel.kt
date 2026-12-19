package com.sayari.mohamed.musicplayer.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sayari.mohamed.musicplayer.data.local.prefs.SettingsDataStore
import com.sayari.mohamed.musicplayer.util.Tr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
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

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: SettingsDataStore
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()
    init {
        viewModelScope.launch {
            val s = dataStore.settings.first()
            _state.value = SettingsUiState(
                eqPreset = s.eqPreset, bass = s.bass, speed = s.speed,
                fade = s.fade, rgain = s.rgain, language = s.language,
                dynamicTheme = s.dynamicTheme, sleepAt = s.sleepAt,
                ytQuality = s.ytQuality
            )
        }
    }
    fun setEqPreset(v: Int) = viewModelScope.launch {
        dataStore.setEqPreset(v); _state.value = _state.value.copy(eqPreset = v)
    }
    fun setBass(v: Int) = viewModelScope.launch {
        dataStore.setBass(v); _state.value = _state.value.copy(bass = v)
    }
    fun setSpeed(v: Float) = viewModelScope.launch {
        dataStore.setSpeed(v); _state.value = _state.value.copy(speed = v)
    }
    fun setFade(v: Boolean) = viewModelScope.launch {
        dataStore.setFade(v); _state.value = _state.value.copy(fade = v)
    }
    fun setRgain(v: Boolean) = viewModelScope.launch {
        dataStore.setRgain(v); _state.value = _state.value.copy(rgain = v)
    }
    fun setLanguage(v: String) = viewModelScope.launch {
        dataStore.setLanguage(v); Tr.lang = v
        _state.value = _state.value.copy(language = v)
    }
    fun setDynamicTheme(v: Boolean) = viewModelScope.launch {
        dataStore.setDynamicTheme(v)
        _state.value = _state.value.copy(dynamicTheme = v)
    }
    fun setSleepAt(v: Long) = viewModelScope.launch {
        dataStore.setSleepAt(v); _state.value = _state.value.copy(sleepAt = v)
    }
    fun setYtQuality(v: String) = viewModelScope.launch {
        dataStore.setYtQuality(v); _state.value = _state.value.copy(ytQuality = v)
    }
}
