package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.GeoUtils
import com.example.data.repository.TourismRepository
import com.example.domain.model.AsyncState
import com.example.domain.model.TouristPlace
import com.example.domain.model.WeatherInfo
import com.example.domain.model.WikiEnrichment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaceDetailViewModel(
    private val placeId: String,
    private val repository: TourismRepository
) : ViewModel() {

    val place: StateFlow<TouristPlace?> = repository.observePlaceById(placeId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val nearbyAttractions: StateFlow<List<TouristPlace>> = combine(
        place,
        repository.observeAllPlaces()
    ) { current, all ->
        if (current == null) {
            emptyList()
        } else {
            all.filter { it.id != current.id }
                .map { other ->
                    other.copy(
                        distanceKm = GeoUtils.distanceKm(
                            current.latitude,
                            current.longitude,
                            other.latitude,
                            other.longitude
                        )
                    )
                }
                .sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                .take(5)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _weatherState = MutableStateFlow<AsyncState<WeatherInfo>>(AsyncState.Loading)
    val weatherState: StateFlow<AsyncState<WeatherInfo>> = _weatherState.asStateFlow()

    private val _wikiState = MutableStateFlow<AsyncState<WikiEnrichment>>(AsyncState.Loading)
    val wikiState: StateFlow<AsyncState<WikiEnrichment>> = _wikiState.asStateFlow()

    init {
        loadLiveEnrichment()
    }

    fun loadLiveEnrichment() {
        viewModelScope.launch {
            val target = repository.observePlaceById(placeId).filterNotNull().first()

            launch {
                _weatherState.value = AsyncState.Loading
                repository.fetchWeather(target.latitude, target.longitude)
                    .onSuccess { _weatherState.value = AsyncState.Success(it) }
                    .onFailure {
                        _weatherState.value = AsyncState.Error(
                            it.localizedMessage ?: "Live weather currently unavailable."
                        )
                    }
            }

            launch {
                _wikiState.value = AsyncState.Loading
                repository.fetchWikiEnrichment(target.id, target.wikiTitle)
                    .onSuccess { _wikiState.value = AsyncState.Success(it) }
                    .onFailure {
                        _wikiState.value = AsyncState.Error(
                            it.localizedMessage ?: "Live gallery unavailable offline."
                        )
                    }
            }
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            repository.toggleFavorite(placeId)
        }
    }

    class Factory(
        private val placeId: String,
        private val repository: TourismRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlaceDetailViewModel(placeId, repository) as T
        }
    }
}
