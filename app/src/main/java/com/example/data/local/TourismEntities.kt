package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val city: String,
    val state: String,
    val region: String,
    val categoryKey: String,
    val latitude: Double,
    val longitude: Double,
    val shortSummary: String,
    val historicalDescription: String,
    val timings: String,
    val entryFeeIndian: String,
    val entryFeeForeign: String,
    val bestTimeToVisit: String,
    val wikiTitle: String,
    val highlightsPipeSeparated: String,
    val rating: Double,
    val isCurated: Boolean = true,
    val cachedThumbnailUrl: String? = null
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val placeId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_itineraries")
data class SavedItineraryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val destination: String,
    val daysCount: Int,
    val travelerType: String,
    val budgetTier: String,
    val overview: String,
    val estimatedBudgetInr: String,
    val daysJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val locationKey: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val forecastJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val content: String,
    val contextPlaceName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_chat_notes")
data class SavedChatNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val placeName: String? = null,
    val isFullThread: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

