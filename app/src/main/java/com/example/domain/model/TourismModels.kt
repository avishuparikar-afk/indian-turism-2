package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CategoryBeachColor
import com.example.ui.theme.CategoryFortColor
import com.example.ui.theme.CategoryHillStationColor
import com.example.ui.theme.CategoryHistoricalColor
import com.example.ui.theme.CategoryMuseumColor
import com.example.ui.theme.CategoryNatureColor
import com.example.ui.theme.CategoryReligiousColor
import com.example.ui.theme.CategoryWildlifeColor

enum class PlaceCategory(val displayName: String, val accentColor: Color) {
    ALL("All India", CategoryHistoricalColor),
    HISTORICAL("Historical", CategoryHistoricalColor),
    FORTS("Forts & Palaces", CategoryFortColor),
    RELIGIOUS("Religious", CategoryReligiousColor),
    NATURE("Nature", CategoryNatureColor),
    BEACHES("Beaches", CategoryBeachColor),
    MUSEUMS("Museums", CategoryMuseumColor),
    HILL_STATIONS("Hill Stations", CategoryHillStationColor),
    WILDLIFE("Wildlife", CategoryWildlifeColor);

    companion object {
        fun fromKey(key: String): PlaceCategory {
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) ||
                    it.displayName.equals(key, ignoreCase = true)
            } ?: HISTORICAL
        }
    }
}

data class TouristPlace(
    val id: String,
    val name: String,
    val city: String,
    val state: String,
    val region: String,
    val category: PlaceCategory,
    val latitude: Double,
    val longitude: Double,
    val shortSummary: String,
    val historicalDescription: String,
    val timings: String,
    val entryFeeIndian: String,
    val entryFeeForeign: String,
    val bestTimeToVisit: String,
    val wikiTitle: String,
    val highlights: List<String>,
    val rating: Double,
    val isFavorite: Boolean = false,
    val isCurated: Boolean = true,
    val thumbnailUrl: String? = null,
    val distanceKm: Double? = null
)

data class WeatherInfo(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val dailyForecast: List<DailyForecastItem>,
    val fetchedAtMillis: Long
) {
    val conditionLabel: String
        get() = WmoWeatherMapper.labelFor(weatherCode)
}

data class DailyForecastItem(
    val dateIso: String,
    val dayLabel: String,
    val minTempC: Double,
    val maxTempC: Double,
    val weatherCode: Int
)

object WmoWeatherMapper {
    fun labelFor(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Misty / Foggy"
        51, 53, 55 -> "Light Drizzle"
        61, 63, 65 -> "Rain Showers"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snowfall"
        80, 81, 82 -> "Monsoon Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Pleasant"
    }
}

data class RouteInfo(
    val points: List<Pair<Double, Double>>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val originLabel: String,
    val destinationName: String,
    val destinationLat: Double,
    val destinationLng: Double
)

data class NominatimPlace(
    val displayName: String,
    val shortName: String,
    val stateOrDistrict: String,
    val latitude: Double,
    val longitude: Double,
    val osmType: String
)

data class WikiEnrichment(
    val extract: String?,
    val photoUrls: List<String>
)

data class ItineraryDayPlan(
    val dayNumber: Int,
    val title: String,
    val morning: String,
    val afternoon: String,
    val evening: String,
    val foodTip: String,
    val localTip: String
)

data class TripItinerary(
    val id: String,
    val title: String,
    val destination: String,
    val daysCount: Int,
    val travelerType: String,
    val budgetTier: String,
    val overview: String,
    val estimatedBudgetInr: String,
    val days: List<ItineraryDayPlan>,
    val createdAt: Long = System.currentTimeMillis()
)

data class AiRecommendation(
    val placeName: String,
    val state: String,
    val category: String,
    val matchReason: String,
    val idealDuration: String,
    val bestSeason: String,
    val linkedPlaceId: String? = null
)

data class ChatMessageItem(
    val id: Long = 0,
    val isUser: Boolean,
    val content: String,
    val contextPlaceName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class SavedChatNote(
    val id: String,
    val title: String,
    val content: String,
    val placeName: String? = null,
    val isFullThread: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

sealed interface AsyncState<out T> {
    data object Idle : AsyncState<Nothing>
    data object Loading : AsyncState<Nothing>
    data class Success<T>(val data: T) : AsyncState<T>
    data class Error(val message: String) : AsyncState<Nothing>
}
