package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdItem
import com.example.data.model.AdPlacement
import com.example.data.model.AdUpsertPayload
import com.example.data.repository.AdRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdsUiState {
    data object Loading : AdsUiState
    data class Success(val items: List<AdItem>) : AdsUiState
    data class Error(val message: String) : AdsUiState
}

class AdsViewModel(
    private val adRepository: AdRepository
) : ViewModel() {

    private val _rawState = MutableStateFlow<AdsUiState>(AdsUiState.Loading)
    val rawState: StateFlow<AdsUiState> = _rawState.asStateFlow()

    private val _selectedPlacement = MutableStateFlow<AdPlacement?>(null)
    val selectedPlacement: StateFlow<AdPlacement?> = _selectedPlacement.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val filteredAds: StateFlow<List<AdItem>> = combine(
        _rawState,
        _selectedPlacement
    ) { state, placement ->
        val list = (state as? AdsUiState.Success)?.items ?: emptyList()
        if (placement == null) list else list.filter { it.placement == placement.apiValue }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadAds() {
        viewModelScope.launch {
            if (_rawState.value !is AdsUiState.Success) {
                _rawState.value = AdsUiState.Loading
            }
            val res = adRepository.fetchAds()
            _rawState.value = res.fold(
                onSuccess = { AdsUiState.Success(it) },
                onFailure = { AdsUiState.Error(it.localizedMessage ?: "هەڵە لە بارکردنی ڕێکلامەکان") }
            )
        }
    }

    fun setPlacementFilter(placement: AdPlacement?) {
        _selectedPlacement.value = placement
    }

    fun saveAd(
        existingId: String?,
        payload: AdUpsertPayload,
        adminEmail: String?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adRepository.saveAd(existingId, payload, adminEmail)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "ڕێکلام پاشەکەوتکرا"
                    loadAds()
                    onSaved()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
        }
    }

    fun toggleAdActive(ad: AdItem, active: Boolean, adminEmail: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            adRepository.toggleAdActive(ad, active, adminEmail).fold(
                onSuccess = {
                    _actionMessage.value = if (active) "ڕێکلام چالاک کرا" else "ڕێکلام ناچالاک کرا"
                    loadAds()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun deleteAd(ad: AdItem, adminEmail: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            adRepository.deleteAd(ad, adminEmail).fold(
                onSuccess = {
                    _actionMessage.value = "ڕێکلام سڕایەوە"
                    loadAds()
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun uploadMedia(bytes: ByteArray, mimeType: String, isVideo: Boolean, onUrl: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            adRepository.uploadMedia(bytes, mimeType, isVideo).fold(
                onSuccess = { url ->
                    _actionMessage.value = if (isVideo) "ڤیدیۆی ڕێکلام بارکرا" else "وێنەی ڕێکلام بارکرا"
                    onUrl(url)
                },
                onFailure = { _actionMessage.value = it.localizedMessage }
            )
            _isBusy.value = false
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    class Factory(private val repo: AdRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AdsViewModel(repo) as T
    }
}
