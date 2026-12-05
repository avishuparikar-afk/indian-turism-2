package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TourismDao {
    @Query("SELECT * FROM places ORDER BY rating DESC, name ASC")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE id = :placeId LIMIT 1")
    fun observePlaceById(placeId: String): Flow<PlaceEntity?>

    @Query("SELECT * FROM places WHERE id = :placeId LIMIT 1")
    suspend fun getPlaceById(placeId: String): PlaceEntity?

    @Query("SELECT COUNT(*) FROM places")
    suspend fun getPlacesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaces(places: List<PlaceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlace(place: PlaceEntity)

    @Query("UPDATE places SET cachedThumbnailUrl = :url WHERE id = :placeId")
    suspend fun updateThumbnail(placeId: String, url: String)

    // Favorites
    @Query("SELECT placeId FROM favorites ORDER BY savedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query(
        """
        SELECT p.* FROM places p
        INNER JOIN favorites f ON p.id = f.placeId
        ORDER BY f.savedAt DESC
        """
    )
    fun observeFavoritePlaces(): Flow<List<PlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE placeId = :placeId")
    suspend fun removeFavorite(placeId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE placeId = :placeId)")
    suspend fun isFavorite(placeId: String): Boolean

    // Saved Itineraries
    @Query("SELECT * FROM saved_itineraries ORDER BY createdAt DESC")
    fun observeSavedItineraries(): Flow<List<SavedItineraryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveItinerary(itinerary: SavedItineraryEntity)

    @Query("DELETE FROM saved_itineraries WHERE id = :id")
    suspend fun deleteItinerary(id: String)

    // Weather Cache
    @Query("SELECT * FROM weather_cache WHERE locationKey = :key LIMIT 1")
    suspend fun getCachedWeather(key: String): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeatherCache(cache: WeatherCacheEntity)

    // Chat Messages
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()

    // Saved AI Chat Replies & Full Trip Conversations
    @Query("SELECT * FROM saved_chat_notes ORDER BY savedAt DESC")
    fun observeSavedChatNotes(): Flow<List<SavedChatNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveChatNote(note: SavedChatNoteEntity)

    @Query("DELETE FROM saved_chat_notes WHERE id = :id")
    suspend fun deleteChatNote(id: String)
}
