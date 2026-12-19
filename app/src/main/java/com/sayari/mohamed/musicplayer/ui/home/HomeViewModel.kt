package com.sayari.mohamed.musicplayer.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sayari.mohamed.musicplayer.data.model.Song
import com.sayari.mohamed.musicplayer.data.repository.SongRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class HomeUiState {
    object Loading : HomeUiState()
    data class Error(val message: String) : HomeUiState()
    data class Success(
        val songs: List<Song> = emptyList(),
        val folders: List<Pair<String, Int>> = emptyList(),
        val recent: List<Song> = emptyList(),
        val top: List<Song> = emptyList(),
        val recentAdded: List<Song> = emptyList(),
        val totalCount: Int = 0
    ) : HomeUiState()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val songRepo: SongRepository
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()
    init { load() }
    fun load() {
        viewModelScope.launch {
            _state.value = HomeUiState.Loading
            try {
                val songs = songRepo.loadSongs()
                val folders = songs.groupingBy { it.genre }.eachCount().toList()
                val recent = songRepo.recent()
                    .mapNotNull { id -> songs.find { it.id == id } }.take(5)
                val top = songs.filter { songRepo.plays(it.id) > 0 }
                    .sortedByDescending { songRepo.plays(it.id) }.take(5)
                val recentAdded = songs.sortedByDescending { it.added }.take(5)
                _state.value = HomeUiState.Success(
                    songs = songs, folders = folders, recent = recent,
                    top = top, recentAdded = recentAdded, totalCount = songs.size
                )
            } catch (e: Exception) {
                _state.value = HomeUiState.Error(e.message ?: "خطأ")
            }
        }
    }
    fun refresh() = load()
}
