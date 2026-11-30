package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ContentType
import com.example.data.model.EpisodeItem
import com.example.data.model.LinkCheckResult
import com.example.data.model.MovieItem
import com.example.data.model.MovieUpsertPayload
import com.example.data.model.SeasonItem
import com.example.data.repository.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ContentUiState {
    data object Loading : ContentUiState
    data class Success(val items: List<MovieItem>) : ContentUiState
    data class Error(val message: String) : ContentUiState
}

class ContentViewModel(
    private val contentRepository: ContentRepository
) : ViewModel() {

    private val _rawState = MutableStateFlow<ContentUiState>(ContentUiState.Loading)
    val rawState: StateFlow<ContentUiState> = _rawState.asStateFlow()

    private val _selectedType = MutableStateFlow<ContentType?>(null)
    val selectedType: StateFlow<ContentType?> = _selectedType.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _linkCheckResult = MutableStateFlow<LinkCheckResult?>(null)
    val linkCheckResult: StateFlow<LinkCheckResult?> = _linkCheckResult.asStateFlow()

    private val _isCheckingLink = MutableStateFlow(false)
    val isCheckingLink: StateFlow<Boolean> = _isCheckingLink.asStateFlow()

    private val _seasons = MutableStateFlow<List<SeasonItem>>(emptyList())
    val seasons: StateFlow<List<SeasonItem>> = _seasons.asStateFlow()

    private val _episodes = MutableStateFlow<List<EpisodeItem>>(emptyList())
    val episodes: StateFlow<List<EpisodeItem>> = _episodes.asStateFlow()

    val filteredContent: StateFlow<List<MovieItem>> = combine(
        _rawState,
        _selectedType,
        _searchQuery
    ) { state, type, query ->
        val list = (state as? ContentUiState.Success)?.items ?: emptyList()
        val q = query.trim().lowercase()
        list.filter { item ->
            val matchesType = type == null || ContentType.fromApi(item.contentType) == type
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                (item.genre?.lowercase()?.contains(q) == true)
            matchesType && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadContent() {
        viewModelScope.launch {
            if (_rawState.value !is ContentUiState.Success) {
                _rawState.value = ContentUiState.Loading
            }
            val res = contentRepository.fetchMovies()
            _rawState.value = res.fold(
                onSuccess = { ContentUiState.Success(it) },
                onFailure = { ContentUiState.Error(it.localizedMessage ?: "هەڵە لە بارکردنی ناوەڕۆک") }
            )
        }
    }

    fun setTypeFilter(type: ContentType?) {
        _selectedType.value = type
    }

    fun setSearch(query: String) {
        _searchQuery.value = query
    }

    fun saveMovie(
        existingId: String?,
        payload: MovieUpsertPayload,
        adminEmail: String?,
        onSaved: (MovieItem) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = contentRepository.saveMovie(existingId, payload, adminEmail)
            _isBusy.value = false
            res.fold(
                onSuccess = { saved ->
                    _actionMessage.value = "ناوەڕۆک بە سەرکەوتوویی پاشەکەوتکرا"
                    loadContent()
                    onSaved(saved)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteMovie(movie: MovieItem, adminEmail: String?, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = contentRepository.deleteMovie(movie, adminEmail)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "ناوەڕۆک سڕایەوە"
                    loadContent()
                    onDeleted()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun uploadPoster(bytes: ByteArray, mimeType: String, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = contentRepository.uploadPoster(bytes, mimeType)
            _isBusy.value = false
            res.fold(
                onSuccess = { url ->
                    _actionMessage.value = "پۆستەر بارکرا"
                    onUploaded(url)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun checkVideoLink(url: String) {
        viewModelScope.launch {
            _isCheckingLink.value = true
            _linkCheckResult.value = contentRepository.checkVideoLink(url)
            _isCheckingLink.value = false
        }
    }

    fun clearLinkCheck() {
        _linkCheckResult.value = null
    }

    fun loadSeasons(movieId: String) {
        viewModelScope.launch {
            contentRepository.fetchSeasons(movieId).onSuccess { list ->
                _seasons.value = list
                list.firstOrNull()?.id?.let { loadEpisodes(it) } ?: run { _episodes.value = emptyList() }
            }.onFailure {
                _actionMessage.value = it.localizedMessage
            }
        }
    }

    fun addSeason(movieId: String, seasonNumber: Int, title: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = contentRepository.addSeason(movieId, seasonNumber, title)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "وەرزی نوێ زیادکرا"
                    loadSeasons(movieId)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteSeason(movieId: String, seasonId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            contentRepository.deleteSeason(seasonId).fold(
                onSuccess = {
                    _actionMessage.value = "وەرز سڕایەوە"
                    loadSeasons(movieId)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun loadEpisodes(seasonId: String) {
        viewModelScope.launch {
            contentRepository.fetchEpisodes(seasonId).onSuccess {
                _episodes.value = it
            }.onFailure {
                _actionMessage.value = it.localizedMessage
            }
        }
    }

    fun addEpisode(
        seasonId: String,
        episodeNumber: Int,
        title: String,
        videoUrl: String,
        durationMinutes: Int?,
        description: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            contentRepository.addEpisode(seasonId, episodeNumber, title, videoUrl, durationMinutes, description)
                .fold(
                    onSuccess = {
                        _actionMessage.value = "ئەڵقە زیادکرا"
                        loadEpisodes(seasonId)
                    },
                    onFailure = { _actionMessage.value = it.localizedMessage }
                )
            _isBusy.value = false
        }
    }

    fun deleteEpisode(seasonId: String, episodeId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            contentRepository.deleteEpisode(episodeId).fold(
                onSuccess = {
                    _actionMessage.value = "ئەڵقە سڕایەوە"
                    loadEpisodes(seasonId)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    class Factory(private val repo: ContentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ContentViewModel(repo) as T
    }
}
