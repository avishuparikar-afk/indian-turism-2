package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AiTourismRepository
import com.example.data.repository.TourismRepository
import com.example.domain.model.AiRecommendation
import com.example.domain.model.AsyncState
import com.example.domain.model.ChatMessageItem
import com.example.domain.model.SavedChatNote
import com.example.domain.model.TouristPlace
import com.example.domain.model.TripItinerary
import com.example.domain.model.WeatherInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiPlannerViewModel"

enum class AiWorkspaceTab(val label: String) {
    CHAT("AI Guide"),
    ITINERARY("Itinerary"),
    RECOMMENDATIONS("For You")
}

class AiPlannerViewModel(
    private val tourismRepository: TourismRepository,
    private val aiRepository: AiTourismRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AiWorkspaceTab.CHAT)
    val selectedTab: StateFlow<AiWorkspaceTab> = _selectedTab.asStateFlow()

    // Chat State
    val chatHistory: StateFlow<List<ChatMessageItem>> = tourismRepository.observeChatMessages()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _contextPlace = MutableStateFlow<TouristPlace?>(null)
    val contextPlace: StateFlow<TouristPlace?> = _contextPlace.asStateFlow()

    private val _contextWeather = MutableStateFlow<WeatherInfo?>(null)
    val contextWeather: StateFlow<WeatherInfo?> = _contextWeather.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _savedReplyIds = MutableStateFlow<Set<Long>>(emptySet())
    val savedReplyIds: StateFlow<Set<Long>> = _savedReplyIds.asStateFlow()

    private val _chatSaveNotice = MutableStateFlow<String?>(null)
    val chatSaveNotice: StateFlow<String?> = _chatSaveNotice.asStateFlow()

    // Itinerary Builder State
    private val _destinationInput = MutableStateFlow("Jaipur & Agra")
    val destinationInput: StateFlow<String> = _destinationInput.asStateFlow()

    private val _daysCount = MutableStateFlow(3)
    val daysCount: StateFlow<Int> = _daysCount.asStateFlow()

    private val _travelerType = MutableStateFlow("Indian Tourist")
    val travelerType: StateFlow<String> = _travelerType.asStateFlow()

    private val _budgetTier = MutableStateFlow("Comfort")
    val budgetTier: StateFlow<String> = _budgetTier.asStateFlow()

    private val _selectedInterests = MutableStateFlow(setOf("Heritage", "Local Food", "Photography"))
    val selectedInterests: StateFlow<Set<String>> = _selectedInterests.asStateFlow()

    private val _itineraryState = MutableStateFlow<AsyncState<TripItinerary>>(AsyncState.Idle)
    val itineraryState: StateFlow<AsyncState<TripItinerary>> = _itineraryState.asStateFlow()

    private val _isItinerarySaved = MutableStateFlow(false)
    val isItinerarySaved: StateFlow<Boolean> = _isItinerarySaved.asStateFlow()

    // Personalized Recommendations State
    private val _recInterests = MutableStateFlow(setOf("Heritage & Forts", "Spirituality", "Nature & Hills"))
    val recInterests: StateFlow<Set<String>> = _recInterests.asStateFlow()

    private val _recommendationsState =
        MutableStateFlow<AsyncState<List<AiRecommendation>>>(AsyncState.Idle)
    val recommendationsState: StateFlow<AsyncState<List<AiRecommendation>>> =
        _recommendationsState.asStateFlow()

    fun selectTab(tab: AiWorkspaceTab) {
        _selectedTab.value = tab
    }

    fun attachPlaceContext(place: TouristPlace, weather: WeatherInfo?) {
        _contextPlace.value = place
        _contextWeather.value = weather
        _selectedTab.value = AiWorkspaceTab.CHAT
    }

    fun clearPlaceContext() {
        _contextPlace.value = null
        _contextWeather.value = null
    }

    fun sendChatMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _isChatLoading.value) return

        viewModelScope.launch {
            _chatError.value = null
            _isChatLoading.value = true
            _streamingText.value = null

            val historySnapshot = chatHistory.value
            val currentPlace = _contextPlace.value
            val currentWeather = _contextWeather.value

            tourismRepository.saveChatMessage(
                ChatMessageItem(
                    isUser = true,
                    content = trimmed,
                    contextPlaceName = currentPlace?.name
                )
            )

            try {
                val catalogNames = tourismRepository.observeAllPlaces().first().map { "${it.name} (${it.state})" }
                val finalReply = aiRepository.streamChatReply(
                    history = historySnapshot,
                    userMessage = trimmed,
                    contextPlace = currentPlace,
                    contextWeather = currentWeather,
                    curatedCatalogNames = catalogNames,
                    onChunk = { partial ->
                        _streamingText.value = partial
                    }
                )
                if (finalReply.isNotBlank()) {
                    tourismRepository.saveChatMessage(
                        ChatMessageItem(
                            isUser = false,
                            content = finalReply,
                            contextPlaceName = currentPlace?.name
                        )
                    )
                } else {
                    _chatError.value = "The AI guide returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out after failover", e)
                _chatError.value = "Response timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatError.value = e.localizedMessage ?: "Unable to reach the AI travel guide."
            } finally {
                _streamingText.value = null
                _isChatLoading.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            tourismRepository.clearChatHistory()
            _chatError.value = null
            _savedReplyIds.value = emptySet()
        }
    }

    fun dismissChatSaveNotice() {
        _chatSaveNotice.value = null
    }

    fun saveReplyToLocal(message: ChatMessageItem) {
        viewModelScope.launch {
            val firstCleanLine = message.content
                .lineSequence()
                .map { it.trim().trimStart('#', '*', '-', '•', ' ') }
                .firstOrNull { it.isNotBlank() }
                ?.take(52)
                ?: "India Travel Tip"
            val title = message.contextPlaceName?.let { "$it — Travel Guide Note" } ?: firstCleanLine
            tourismRepository.saveChatNote(
                SavedChatNote(
                    id = "reply_${message.id}_${message.timestamp}",
                    title = title,
                    content = message.content,
                    placeName = message.contextPlaceName ?: _contextPlace.value?.name,
                    isFullThread = false
                )
            )
            _savedReplyIds.value = _savedReplyIds.value + message.id
            _chatSaveNotice.value = "Saved reply to your Offline Travel Journal!"
        }
    }

    fun saveFullChatToLocal(customTitle: String) {
        val messages = chatHistory.value
        if (messages.isEmpty()) {
            _chatSaveNotice.value = "Start a chat first before saving the conversation."
            return
        }
        viewModelScope.launch {
            val transcript = buildString {
                messages.forEach { msg ->
                    val speaker = if (msg.isUser) "🧑 You" else "🧭 India Guide"
                    appendLine("$speaker:")
                    appendLine(msg.content.trim())
                    appendLine()
                }
            }.trim()

            val fallbackTitle = _contextPlace.value?.let { "${it.name} Trip Chat" }
                ?: messages.firstOrNull { it.isUser }?.content?.take(48)?.trim()
                ?: "India Trip Chat Plan"

            tourismRepository.saveChatNote(
                SavedChatNote(
                    id = UUID.randomUUID().toString(),
                    title = customTitle.trim().ifBlank { fallbackTitle },
                    content = transcript,
                    placeName = _contextPlace.value?.name,
                    isFullThread = true
                )
            )
            _chatSaveNotice.value = "Full trip chat saved offline in the Saved tab!"
        }
    }

    fun updateDestination(value: String) {
        _destinationInput.value = value
    }

    fun updateDaysCount(days: Int) {
        _daysCount.value = days.coerceIn(1, 7)
    }

    fun updateTravelerType(type: String) {
        _travelerType.value = type
    }

    fun updateBudgetTier(tier: String) {
        _budgetTier.value = tier
    }

    fun toggleItineraryInterest(interest: String) {
        val current = _selectedInterests.value.toMutableSet()
        if (!current.add(interest) && current.size > 1) {
            current.remove(interest)
        }
        _selectedInterests.value = current
    }

    fun generateItinerary() {
        val dest = _destinationInput.value.trim()
        if (dest.isBlank()) {
            _itineraryState.value = AsyncState.Error("Please enter an Indian city, state, or circuit.")
            return
        }
        viewModelScope.launch {
            _isItinerarySaved.value = false
            _itineraryState.value = AsyncState.Loading
            try {
                val curated = tourismRepository.observeAllPlaces().first()
                val itinerary = aiRepository.generateItinerary(
                    destination = dest,
                    daysCount = _daysCount.value,
                    travelerType = _travelerType.value,
                    budgetTier = _budgetTier.value,
                    interests = _selectedInterests.value.toList(),
                    curatedPlaces = curated
                )
                _itineraryState.value = AsyncState.Success(itinerary)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Itinerary generation timed out", e)
                _itineraryState.value = AsyncState.Error("Itinerary generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Itinerary generation failed", e)
                _itineraryState.value = AsyncState.Error(
                    e.localizedMessage ?: "Failed to generate itinerary."
                )
            }
        }
    }

    fun saveCurrentItinerary() {
        val state = _itineraryState.value
        if (state is AsyncState.Success) {
            viewModelScope.launch {
                tourismRepository.saveItinerary(state.data)
                _isItinerarySaved.value = true
            }
        }
    }

    fun toggleRecInterest(interest: String) {
        val current = _recInterests.value.toMutableSet()
        if (!current.add(interest) && current.size > 1) {
            current.remove(interest)
        }
        _recInterests.value = current
    }

    fun fetchPersonalizedRecommendations() {
        viewModelScope.launch {
            _recommendationsState.value = AsyncState.Loading
            try {
                val curated = tourismRepository.observeAllPlaces().first()
                val recs = aiRepository.generateRecommendations(
                    interests = _recInterests.value.toList(),
                    travelerType = _travelerType.value,
                    curatedPlaces = curated
                )
                _recommendationsState.value = AsyncState.Success(recs)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Recommendations timed out", e)
                _recommendationsState.value = AsyncState.Error("Recommendation request timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recommendations failed", e)
                _recommendationsState.value = AsyncState.Error(
                    e.localizedMessage ?: "Failed to generate personalized recommendations."
                )
            }
        }
    }

    class Factory(
        private val tourismRepository: TourismRepository,
        private val aiRepository: AiTourismRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiPlannerViewModel(tourismRepository, aiRepository) as T
        }
    }
}
