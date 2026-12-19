package com.sayari.mohamed.musicplayer.ui.lyrics

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.data.repository.LyricsRepository
import com.sayari.mohamed.musicplayer.util.Lyrics
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LyricsUiState(
    val lines: List<Lyrics.Line> = emptyList(),
    val currentIndex: Int = -1,
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LyricsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: LyricsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(LyricsUiState())
    val state: StateFlow<LyricsUiState> = _state.asStateFlow()

    fun load(song: Song) {
        viewModelScope.launch {
            _state.value = LyricsUiState(isLoading = true)
            try {
                val lines = repo.load(song)
                _state.value = LyricsUiState(lines = lines)
            } catch (e: Exception) {
                _state.value = LyricsUiState(error = e.message)
            }
        }
    }
    fun updatePosition(pos: Long) {
        val lines = _state.value.lines
        if (lines.isEmpty() || lines.none { it.t >= 0 }) return
        var idx = -1
        for (i in lines.indices) { if (lines[i].t <= pos) idx = i else break }
        if (idx != _state.value.currentIndex) {
            _state.value = _state.value.copy(currentIndex = idx)
        }
    }
    fun importLrc(uri: Uri, song: Song) {
        viewModelScope.launch {
            try {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (Lyrics.parse(text).isEmpty()) {
                    _state.value = _state.value.copy(error = "الملف لا يحتوي كلمات")
                    return@launch
                }
                repo.save(song.id, text)
                load(song)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "تعذّر قراءة الملف")
            }
        }
    }
}
