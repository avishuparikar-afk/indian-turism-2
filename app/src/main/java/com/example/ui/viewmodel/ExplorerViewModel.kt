package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.GeoUtils
import com.example.data.repository.TourismRepository
import com.example.domain.model.NominatimPlace
import com.example.domain.model.PlaceCategory
import com.example.domain.model.RouteInfo
import com.example.domain.model.SavedChatNote
import com.example.domain.model.TouristPlace
import com.example.domain.model.TripItinerary
import com.example.domain.model.WeatherInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ExplorerViewModel"

data class MapCameraCommand(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    val id: Long = System.nanoTime()
)

data class SearchUiState(
    val query: String = "",
    val isActive: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val remoteResults: List<NominatimPlace> = emptyList(),
    val remoteError: String? = null
)

data class UserLocationState(
    val latitude: Double = GeoUtils.DEFAULT_ORIGIN_LAT,
    val longitude: Double = GeoUtils.DEFAULT_ORIGIN_LNG,
    val label: String = GeoUtils.DEFAULT_ORIGIN_LABEL,
    val isLiveGps: Boolean = false
)

class ExplorerViewModel(
    private val repository: TourismRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(PlaceCategory.ALL)
    val selectedCategory: StateFlow<PlaceCategory> = _selectedCategory.asStateFlow()

    private val _selectedRegion = MutableStateFlow("All Regions")
    val selectedRegion: StateFlow<String> = _selectedRegion.asStateFlow()

    private val _userLocation = MutableStateFlow(UserLocationState())
    val userLocation: StateFlow<UserLocationState> = _userLocation.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _selectedMapPlaceId = MutableStateFlow<String?>(null)

    private val _selectedPlaceWeather = MutableStateFlow<WeatherInfo?>(null)
    val selectedPlaceWeather: StateFlow<WeatherInfo?> = _selectedPlaceWeather.asStateFlow()

    private val _activeRoute = MutableStateFlow<RouteInfo?>(null)
    val activeRoute: StateFlow<RouteInfo?> = _activeRoute.asStateFlow()

    private val _isRouting = MutableStateFlow(false)
    val isRouting: StateFlow<Boolean> = _isRouting.asStateFlow()

    private val _routeError = MutableStateFlow<String?>(null)
    val routeError: StateFlow<String?> = _routeError.asStateFlow()

    private val _cameraCommand = MutableStateFlow<MapCameraCommand?>(null)
    val cameraCommand: StateFlow<MapCameraCommand?> = _cameraCommand.asStateFlow()

    private var remoteSearchJob: Job? = null
    private var thumbnailPrefetchStarted = false

    val allPlacesWithDistance: StateFlow<List<TouristPlace>> = combine(
        repository.observeAllPlaces(),
        _userLocation
    ) { places, loc ->
        places.map { place ->
            place.copy(
                distanceKm = GeoUtils.distanceKm(
                    loc.latitude,
                    loc.longitude,
                    place.latitude,
                    place.longitude
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val filteredPlaces: StateFlow<List<TouristPlace>> = combine(
        allPlacesWithDistance,
        _selectedCategory,
        _selectedRegion
    ) { places, category, region ->
        places.filter { place ->
            val catOk = category == PlaceCategory.ALL || place.category == category
            val regionOk = region == "All Regions" ||
                place.region.equals(region, ignoreCase = true) ||
                place.state.equals(region, ignoreCase = true)
            catOk && regionOk
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val nearbyPlaces: StateFlow<List<TouristPlace>> = allPlacesWithDistance.combine(_selectedCategory) { places, cat ->
        places
            .filter { cat == PlaceCategory.ALL || it.category == cat }
            .sortedBy { it.distanceKm ?: Double.MAX_VALUE }
            .take(10)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val selectedMapPlace: StateFlow<TouristPlace?> = combine(
        allPlacesWithDistance,
        _selectedMapPlaceId
    ) { places, id ->
        if (id == null) null else places.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val favoritePlaces: StateFlow<List<TouristPlace>> = combine(
        repository.observeFavoritePlaces(),
        _userLocation
    ) { places, loc ->
        places.map { p ->
            p.copy(distanceKm = GeoUtils.distanceKm(loc.latitude, loc.longitude, p.latitude, p.longitude))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val savedItineraries: StateFlow<List<TripItinerary>> = repository.observeSavedItineraries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedChatNotes: StateFlow<List<SavedChatNote>> = repository.observeSavedChatNotes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            allPlacesWithDistance.collect { places ->
                if (!thumbnailPrefetchStarted && places.isNotEmpty()) {
                    thumbnailPrefetchStarted = true
                    prefetchThumbnails(places)
                }
            }
        }
    }

    private fun prefetchThumbnails(places: List<TouristPlace>) {
        viewModelScope.launch {
            val missing = places.filter { it.thumbnailUrl.isNullOrBlank() }
            missing.chunked(4).forEach { batch ->
                coroutineScope {
                    batch.map { place ->
                        async { runCatching { repository.fetchThumbnailIfMissing(place) } }
                    }.awaitAll()
                }
                delay(120)
            }
        }
    }

    fun selectCategory(category: PlaceCategory) {
        _selectedCategory.value = category
    }

    fun selectRegion(region: String) {
        _selectedRegion.value = region
    }

    fun updateUserLocation(latitude: Double, longitude: Double, label: String, isLiveGps: Boolean) {
        // Clamp or confirm location is within reasonable India distance; still record real GPS
        _userLocation.value = UserLocationState(
            latitude = latitude,
            longitude = longitude,
            label = label,
            isLiveGps = isLiveGps
        )
        if (isLiveGps) {
            _cameraCommand.value = MapCameraCommand(latitude, longitude, 10.5)
        }
    }

    fun resetIndiaCamera() {
        _cameraCommand.value = MapCameraCommand(
            GeoUtils.INDIA_CENTER_LAT,
            GeoUtils.INDIA_CENTER_LNG,
            GeoUtils.INDIA_DEFAULT_ZOOM
        )
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchState.value = _searchState.value.copy(
            query = newQuery,
            isActive = true,
            remoteError = null
        )
        remoteSearchJob?.cancel()
        if (newQuery.trim().length < 3) {
            _searchState.value = _searchState.value.copy(
                remoteResults = emptyList(),
                isSearchingRemote = false
            )
            return
        }
        remoteSearchJob = viewModelScope.launch {
            delay(450)
            _searchState.value = _searchState.value.copy(isSearchingRemote = true, remoteError = null)
            val result = repository.searchIndiaRemote(newQuery)
            result.onSuccess { list ->
                _searchState.value = _searchState.value.copy(
                    isSearchingRemote = false,
                    remoteResults = list,
                    remoteError = null
                )
            }.onFailure { err ->
                _searchState.value = _searchState.value.copy(
                    isSearchingRemote = false,
                    remoteError = err.localizedMessage ?: "Live India search unavailable offline."
                )
            }
        }
    }

    fun setSearchActive(active: Boolean) {
        _searchState.value = _searchState.value.copy(isActive = active)
    }

    fun clearSearch() {
        remoteSearchJob?.cancel()
        _searchState.value = SearchUiState()
    }

    fun selectPlaceOnMap(place: TouristPlace, zoom: Double = 11.5) {
        _selectedMapPlaceId.value = place.id
        _searchState.value = _searchState.value.copy(isActive = false)
        _cameraCommand.value = MapCameraCommand(place.latitude, place.longitude, zoom)
        fetchPreviewWeatherAndThumb(place)
    }

    fun dismissSelectedMapPlace() {
        _selectedMapPlaceId.value = null
        _selectedPlaceWeather.value = null
    }

    fun selectNominatimPlace(nominatim: NominatimPlace) {
        viewModelScope.launch {
            val saved = repository.upsertSearchedPlace(nominatim)
            clearSearch()
            selectPlaceOnMap(saved, zoom = 11.5)
        }
    }

    private fun fetchPreviewWeatherAndThumb(place: TouristPlace) {
        _selectedPlaceWeather.value = null
        viewModelScope.launch {
            repository.fetchWeather(place.latitude, place.longitude)
                .onSuccess { _selectedPlaceWeather.value = it }
            if (place.thumbnailUrl.isNullOrBlank()) {
                repository.fetchThumbnailIfMissing(place)
            }
        }
    }

    fun requestDirectionsTo(place: TouristPlace) {
        _selectedMapPlaceId.value = place.id
        _routeError.value = null
        _isRouting.value = true
        val origin = _userLocation.value
        viewModelScope.launch {
            try {
                val result = repository.fetchDrivingRoute(
                    originLat = origin.latitude,
                    originLng = origin.longitude,
                    originLabel = origin.label,
                    destination = place
                )
                result.onSuccess { route ->
                    _activeRoute.value = route
                    _isRouting.value = false
                    val midLat = (origin.latitude + place.latitude) / 2.0
                    val midLng = (origin.longitude + place.longitude) / 2.0
                    val dist = route.distanceKm
                    val zoom = when {
                        dist < 25 -> 11.5
                        dist < 120 -> 9.0
                        dist < 400 -> 7.2
                        dist < 1000 -> 6.0
                        else -> 5.2
                    }
                    _cameraCommand.value = MapCameraCommand(midLat, midLng, zoom)
                }.onFailure { err ->
                    Log.e(TAG, "Directions failed", err)
                    _isRouting.value = false
                    _routeError.value = err.localizedMessage ?: "Could not calculate road route."
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun clearRoute() {
        _activeRoute.value = null
        _routeError.value = null
    }

    fun toggleFavorite(placeId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(placeId)
        }
    }

    fun deleteItinerary(id: String) {
        viewModelScope.launch {
            repository.deleteItinerary(id)
        }
    }

    fun deleteChatNote(id: String) {
        viewModelScope.launch {
            repository.deleteChatNote(id)
        }
    }

    class Factory(private val repository: TourismRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExplorerViewModel(repository) as T
        }
    }
}
