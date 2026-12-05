package com.example.data.repository

import android.util.Log
import com.example.core.GeoUtils
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.IndiaCuratedSeedData
import com.example.data.local.PlaceEntity
import com.example.data.local.SavedChatNoteEntity
import com.example.data.local.SavedItineraryEntity
import com.example.data.local.TourismDao
import com.example.data.local.WeatherCacheEntity
import com.example.data.remote.NominatimService
import com.example.data.remote.OpenMeteoService
import com.example.data.remote.OsrmService
import com.example.data.remote.WikipediaService
import com.example.domain.model.ChatMessageItem
import com.example.domain.model.DailyForecastItem
import com.example.domain.model.ItineraryDayPlan
import com.example.domain.model.NominatimPlace
import com.example.domain.model.PlaceCategory
import com.example.domain.model.RouteInfo
import com.example.domain.model.SavedChatNote
import com.example.domain.model.TouristPlace
import com.example.domain.model.TripItinerary
import com.example.domain.model.WeatherInfo
import com.example.domain.model.WikiEnrichment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "TourismRepository"
private const val WEATHER_CACHE_TTL_MS = 30 * 60 * 1000L // 30 minutes

class TourismRepository(
    private val dao: TourismDao,
    private val openMeteoService: OpenMeteoService,
    private val nominatimService: NominatimService,
    private val osrmService: OsrmService,
    private val wikipediaService: WikipediaService
) {
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getPlacesCount() == 0) {
            dao.insertPlaces(IndiaCuratedSeedData.places)
        }
    }

    fun observeAllPlaces(): Flow<List<TouristPlace>> {
        return combine(
            dao.observeAllPlaces(),
            dao.observeFavoriteIds()
        ) { entities, favIds ->
            val favSet = favIds.toSet()
            entities.map { it.toDomain(isFavorite = it.id in favSet) }
        }
    }

    fun observePlaceById(placeId: String): Flow<TouristPlace?> {
        return combine(
            dao.observePlaceById(placeId),
            dao.observeFavoriteIds()
        ) { entity, favIds ->
            entity?.toDomain(isFavorite = entity.id in favIds)
        }
    }

    fun observeFavoritePlaces(): Flow<List<TouristPlace>> {
        return dao.observeFavoritePlaces().map { list ->
            list.map { it.toDomain(isFavorite = true) }
        }
    }

    suspend fun toggleFavorite(placeId: String) = withContext(Dispatchers.IO) {
        if (dao.isFavorite(placeId)) {
            dao.removeFavorite(placeId)
        } else {
            dao.addFavorite(FavoriteEntity(placeId = placeId))
        }
    }

    suspend fun upsertSearchedPlace(nominatim: NominatimPlace): TouristPlace =
        withContext(Dispatchers.IO) {
            val safeId = "live_${nominatim.shortName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "_")}_${(nominatim.latitude * 100).roundToInt()}"
            val existing = dao.getPlaceById(safeId)
            val entity = existing ?: PlaceEntity(
                id = safeId,
                name = nominatim.shortName,
                city = nominatim.shortName,
                state = nominatim.stateOrDistrict.ifBlank { "India" },
                region = "India",
                categoryKey = PlaceCategory.HISTORICAL.name,
                latitude = nominatim.latitude,
                longitude = nominatim.longitude,
                shortSummary = nominatim.displayName,
                historicalDescription = "Live destination discovered via OpenStreetMap India (${nominatim.displayName}). Live weather, nearby curated attractions, and Wikimedia details are enriched dynamically.",
                timings = "Varies by site — check local visitor hours",
                entryFeeIndian = "Varies by attraction",
                entryFeeForeign = "Varies by attraction",
                bestTimeToVisit = "October to March (check live weather above)",
                wikiTitle = nominatim.shortName.replace(" ", "_"),
                highlightsPipeSeparated = "Live India Location|Nearby Attractions|Live Weather Forecast",
                rating = 4.5,
                isCurated = false
            )
            dao.insertPlace(entity)
            entity.toDomain(isFavorite = dao.isFavorite(safeId))
        }

    suspend fun searchIndiaRemote(query: String): Result<List<NominatimPlace>> =
        withContext(Dispatchers.IO) {
            try {
                val results = nominatimService.searchIndia(query = query.trim())
                val mapped = results.mapNotNull { dto ->
                    val lat = dto.lat?.toDoubleOrNull() ?: return@mapNotNull null
                    val lon = dto.lon?.toDoubleOrNull() ?: return@mapNotNull null
                    val display = dto.displayName ?: return@mapNotNull null
                    val short = dto.name?.takeIf { it.isNotBlank() }
                        ?: display.substringBefore(",").trim()
                    val state = dto.address?.state
                        ?: dto.address?.stateDistrict
                        ?: dto.address?.city
                        ?: "India"
                    NominatimPlace(
                        displayName = display,
                        shortName = short,
                        stateOrDistrict = state,
                        latitude = lat,
                        longitude = lon,
                        osmType = dto.type ?: "place"
                    )
                }
                Result.success(mapped)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nominatim search failed for '$query'", e)
                Result.failure(e)
            }
        }

    suspend fun fetchWeather(latitude: Double, longitude: Double): Result<WeatherInfo> =
        withContext(Dispatchers.IO) {
            val key = String.format(Locale.US, "%.2f_%.2f", latitude, longitude)
            val cached = dao.getCachedWeather(key)
            val now = System.currentTimeMillis()
            if (cached != null && (now - cached.fetchedAtMillis) < WEATHER_CACHE_TTL_MS) {
                return@withContext Result.success(cached.toDomain())
            }
            try {
                val response = openMeteoService.getForecast(
                    latitude = latitude,
                    longitude = longitude
                )
                val current = response.current
                    ?: return@withContext Result.failure(IllegalStateException("Weather payload missing current block"))

                val dailyList = mutableListOf<DailyForecastItem>()
                val times = response.daily?.time.orEmpty()
                val codes = response.daily?.weatherCode.orEmpty()
                val maxTemps = response.daily?.temperatureMax.orEmpty()
                val minTemps = response.daily?.temperatureMin.orEmpty()
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val dayFmt = SimpleDateFormat("EEE", Locale.US)

                for (i in times.indices) {
                    val iso = times[i]
                    val label = if (i == 0) {
                        "Today"
                    } else {
                        runCatching { parser.parse(iso)?.let { dayFmt.format(it) } }.getOrNull() ?: iso
                    }
                    dailyList.add(
                        DailyForecastItem(
                            dateIso = iso,
                            dayLabel = label,
                            minTempC = minTemps.getOrElse(i) { 20.0 },
                            maxTempC = maxTemps.getOrElse(i) { 30.0 },
                            weatherCode = codes.getOrElse(i) { 0 }
                        )
                    )
                }

                val weather = WeatherInfo(
                    temperatureC = current.temperature2m ?: 26.0,
                    feelsLikeC = current.apparentTemperature ?: (current.temperature2m ?: 26.0),
                    humidityPercent = current.relativeHumidity2m ?: 50,
                    windKmh = current.windSpeed10m ?: 10.0,
                    weatherCode = current.weatherCode ?: 0,
                    isDay = (current.isDay ?: 1) == 1,
                    dailyForecast = dailyList,
                    fetchedAtMillis = now
                )
                dao.upsertWeatherCache(weather.toEntity(key))
                Result.success(weather)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Open-Meteo weather fetch failed", e)
                if (cached != null) {
                    Result.success(cached.toDomain())
                } else {
                    Result.failure(e)
                }
            }
        }

    suspend fun fetchWikiEnrichment(placeId: String, wikiTitle: String): Result<WikiEnrichment> =
        withContext(Dispatchers.IO) {
            if (wikiTitle.isBlank()) {
                return@withContext Result.success(WikiEnrichment(null, emptyList()))
            }
            try {
                val summary = runCatching { wikipediaService.getPageSummary(wikiTitle) }.getOrNull()
                val mediaList = runCatching { wikipediaService.getPageMediaList(wikiTitle) }.getOrNull()

                val photos = linkedSetOf<String>()
                summary?.originalImage?.source?.let { if (isValidPhotoUrl(it)) photos.add(it) }
                summary?.thumbnail?.source?.let { if (isValidPhotoUrl(it)) photos.add(it) }

                mediaList?.items.orEmpty()
                    .filter { it.type == "image" }
                    .forEach { item ->
                        val candidate = item.srcset?.lastOrNull()?.src ?: item.srcset?.firstOrNull()?.src
                        if (!candidate.isNullOrBlank()) {
                            val normalized = if (candidate.startsWith("//")) "https:$candidate" else candidate
                            if (isValidPhotoUrl(normalized)) {
                                photos.add(normalized)
                            }
                        }
                    }

                val finalPhotos = photos.take(6)
                val primaryThumb = summary?.thumbnail?.source ?: finalPhotos.firstOrNull()
                if (!primaryThumb.isNullOrBlank()) {
                    dao.updateThumbnail(placeId, primaryThumb)
                }

                Result.success(
                    WikiEnrichment(
                        extract = summary?.extract?.takeIf { it.isNotBlank() },
                        photoUrls = finalPhotos
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Wikipedia enrichment failed for $wikiTitle", e)
                Result.failure(e)
            }
        }

    suspend fun fetchThumbnailIfMissing(place: TouristPlace): String? = withContext(Dispatchers.IO) {
        if (!place.thumbnailUrl.isNullOrBlank()) return@withContext place.thumbnailUrl
        if (place.wikiTitle.isBlank()) return@withContext null
        return@withContext try {
            val summary = wikipediaService.getPageSummary(place.wikiTitle)
            val thumb = summary.thumbnail?.source ?: summary.originalImage?.source
            if (!thumb.isNullOrBlank() && isValidPhotoUrl(thumb)) {
                dao.updateThumbnail(place.id, thumb)
                thumb
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchDrivingRoute(
        originLat: Double,
        originLng: Double,
        originLabel: String,
        destination: TouristPlace
    ): Result<RouteInfo> = withContext(Dispatchers.IO) {
        try {
            val coords = String.format(
                Locale.US,
                "%.5f,%.5f;%.5f,%.5f",
                originLng,
                originLat,
                destination.longitude,
                destination.latitude
            )
            val response = osrmService.getDrivingRoute(coords)
            val route = response.routes?.firstOrNull()
            val rawPoints = route?.geometry?.coordinates.orEmpty()
            if (route != null && rawPoints.isNotEmpty()) {
                val latLngPoints = rawPoints.mapNotNull { pair ->
                    if (pair.size >= 2) pair[1] to pair[0] else null
                }
                Result.success(
                    RouteInfo(
                        points = latLngPoints,
                        distanceKm = (route.distance ?: 0.0) / 1000.0,
                        durationMinutes = ((route.duration ?: 0.0) / 60.0).roundToInt().coerceAtLeast(1),
                        originLabel = originLabel,
                        destinationName = destination.name,
                        destinationLat = destination.latitude,
                        destinationLng = destination.longitude
                    )
                )
            } else {
                // Direct geodesic estimate if road routing has no path (e.g., island/high mountain pass)
                val straightKm = GeoUtils.distanceKm(originLat, originLng, destination.latitude, destination.longitude)
                Result.success(
                    RouteInfo(
                        points = listOf(originLat to originLng, destination.latitude to destination.longitude),
                        distanceKm = straightKm,
                        durationMinutes = ((straightKm / 55.0) * 60.0).roundToInt().coerceAtLeast(5),
                        originLabel = originLabel,
                        destinationName = destination.name,
                        destinationLat = destination.latitude,
                        destinationLng = destination.longitude
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OSRM route fetch failed", e)
            Result.failure(e)
        }
    }

    // Saved Itineraries
    fun observeSavedItineraries(): Flow<List<TripItinerary>> {
        return dao.observeSavedItineraries().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveItinerary(itinerary: TripItinerary) = withContext(Dispatchers.IO) {
        dao.saveItinerary(itinerary.toEntity())
    }

    suspend fun deleteItinerary(id: String) = withContext(Dispatchers.IO) {
        dao.deleteItinerary(id)
    }

    // Chat History
    fun observeChatMessages(): Flow<List<ChatMessageItem>> {
        return dao.observeChatMessages().map { list ->
            list.map {
                ChatMessageItem(
                    id = it.id,
                    isUser = it.isUser,
                    content = it.content,
                    contextPlaceName = it.contextPlaceName,
                    timestamp = it.timestamp
                )
            }
        }
    }

    suspend fun saveChatMessage(item: ChatMessageItem) = withContext(Dispatchers.IO) {
        dao.insertChatMessage(
            ChatMessageEntity(
                isUser = item.isUser,
                content = item.content,
                contextPlaceName = item.contextPlaceName,
                timestamp = item.timestamp
            )
        )
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        dao.clearChatHistory()
    }

    // Saved AI Chat Notes & Trip Conversations (Local Room Storage)
    fun observeSavedChatNotes(): Flow<List<SavedChatNote>> {
        return dao.observeSavedChatNotes().map { list ->
            list.map { entity ->
                SavedChatNote(
                    id = entity.id,
                    title = entity.title,
                    content = entity.content,
                    placeName = entity.placeName,
                    isFullThread = entity.isFullThread,
                    savedAt = entity.savedAt
                )
            }
        }
    }

    suspend fun saveChatNote(note: SavedChatNote) = withContext(Dispatchers.IO) {
        dao.saveChatNote(
            SavedChatNoteEntity(
                id = note.id,
                title = note.title,
                content = note.content,
                placeName = note.placeName,
                isFullThread = note.isFullThread,
                savedAt = note.savedAt
            )
        )
    }

    suspend fun deleteChatNote(id: String) = withContext(Dispatchers.IO) {
        dao.deleteChatNote(id)
    }

    private fun isValidPhotoUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        val hasGoodExt = lower.contains(".jpg") || lower.contains(".jpeg") || lower.contains(".png") || lower.contains(".webp")
        val isMapOrIcon = lower.contains("map") || lower.contains("locator") || lower.contains("flag") ||
            lower.contains("symbol") || lower.contains("logo") || lower.contains(".svg")
        return hasGoodExt && !isMapOrIcon
    }
}

private fun PlaceEntity.toDomain(isFavorite: Boolean): TouristPlace = TouristPlace(
    id = id,
    name = name,
    city = city,
    state = state,
    region = region,
    category = PlaceCategory.fromKey(categoryKey),
    latitude = latitude,
    longitude = longitude,
    shortSummary = shortSummary,
    historicalDescription = historicalDescription,
    timings = timings,
    entryFeeIndian = entryFeeIndian,
    entryFeeForeign = entryFeeForeign,
    bestTimeToVisit = bestTimeToVisit,
    wikiTitle = wikiTitle,
    highlights = highlightsPipeSeparated.split("|").filter { it.isNotBlank() },
    rating = rating,
    isFavorite = isFavorite,
    isCurated = isCurated,
    thumbnailUrl = cachedThumbnailUrl
)

private fun WeatherInfo.toEntity(key: String): WeatherCacheEntity {
    val arr = JSONArray()
    dailyForecast.forEach { d ->
        arr.put(
            JSONObject().apply {
                put("dateIso", d.dateIso)
                put("dayLabel", d.dayLabel)
                put("minTempC", d.minTempC)
                put("maxTempC", d.maxTempC)
                put("weatherCode", d.weatherCode)
            }
        )
    }
    return WeatherCacheEntity(
        locationKey = key,
        temperatureC = temperatureC,
        feelsLikeC = feelsLikeC,
        humidityPercent = humidityPercent,
        windKmh = windKmh,
        weatherCode = weatherCode,
        isDay = isDay,
        forecastJson = arr.toString(),
        fetchedAtMillis = fetchedAtMillis
    )
}

private fun WeatherCacheEntity.toDomain(): WeatherInfo {
    val list = mutableListOf<DailyForecastItem>()
    runCatching {
        val arr = JSONArray(forecastJson)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                DailyForecastItem(
                    dateIso = obj.optString("dateIso"),
                    dayLabel = obj.optString("dayLabel"),
                    minTempC = obj.optDouble("minTempC", 20.0),
                    maxTempC = obj.optDouble("maxTempC", 30.0),
                    weatherCode = obj.optInt("weatherCode", 0)
                )
            )
        }
    }
    return WeatherInfo(
        temperatureC = temperatureC,
        feelsLikeC = feelsLikeC,
        humidityPercent = humidityPercent,
        windKmh = windKmh,
        weatherCode = weatherCode,
        isDay = isDay,
        dailyForecast = list,
        fetchedAtMillis = fetchedAtMillis
    )
}

private fun TripItinerary.toEntity(): SavedItineraryEntity {
    val arr = JSONArray()
    days.forEach { day ->
        arr.put(
            JSONObject().apply {
                put("dayNumber", day.dayNumber)
                put("title", day.title)
                put("morning", day.morning)
                put("afternoon", day.afternoon)
                put("evening", day.evening)
                put("foodTip", day.foodTip)
                put("localTip", day.localTip)
            }
        )
    }
    return SavedItineraryEntity(
        id = id,
        title = title,
        destination = destination,
        daysCount = daysCount,
        travelerType = travelerType,
        budgetTier = budgetTier,
        overview = overview,
        estimatedBudgetInr = estimatedBudgetInr,
        daysJson = arr.toString(),
        createdAt = createdAt
    )
}

private fun SavedItineraryEntity.toDomain(): TripItinerary {
    val days = mutableListOf<ItineraryDayPlan>()
    runCatching {
        val arr = JSONArray(daysJson)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            days.add(
                ItineraryDayPlan(
                    dayNumber = obj.optInt("dayNumber", i + 1),
                    title = obj.optString("title", "Day ${i + 1}"),
                    morning = obj.optString("morning"),
                    afternoon = obj.optString("afternoon"),
                    evening = obj.optString("evening"),
                    foodTip = obj.optString("foodTip"),
                    localTip = obj.optString("localTip")
                )
            )
        }
    }
    return TripItinerary(
        id = id,
        title = title,
        destination = destination,
        daysCount = daysCount,
        travelerType = travelerType,
        budgetTier = budgetTier,
        overview = overview,
        estimatedBudgetInr = estimatedBudgetInr,
        days = days,
        createdAt = createdAt
    )
}
