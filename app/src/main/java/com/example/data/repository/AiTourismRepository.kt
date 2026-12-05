package com.example.data.repository

import android.util.Log
import com.example.domain.model.AiRecommendation
import com.example.domain.model.ChatMessageItem
import com.example.domain.model.ItineraryDayPlan
import com.example.domain.model.TouristPlace
import com.example.domain.model.TripItinerary
import com.example.domain.model.WeatherInfo
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiTourismRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiTourismRepository {

    private val tourismSystemInstruction = content {
        text(
            """
            You are a warm, friendly local travel guide inside India Tourism Explorer.
            Style & Formatting Rules (VERY IMPORTANT):
            - Write in very simple, natural, everyday English that any traveler can understand quickly.
            - NEVER use #, ##, ### headings, --- dividers, or complicated markdown tables.
            - Use helpful travel emojis naturally to make replies fun and easy to scan (for example: 📍 Place, 🏛️ Heritage, 🕒 Timings, 💰 Budget, 🍛 Food, 🚆 Getting There, 🌤️ Weather, 💡 Quick Tip).
            - Keep paragraphs short (2 to 3 lines max) and use simple bullet points (•) for lists.
            - Focus strictly on travel, culture, heritage, safety, transport, food, and destinations within India.
            - Ground your answers in the verified place details and live weather supplied with the prompt whenever present, and include realistic Indian Rupee (₹) estimates.
            - If a user asks about destinations outside India, kindly remind them that India Explorer is dedicated exclusively to travel across India 🇮🇳.
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tourismSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    // Structured JSON schema for Day-Wise Itinerary Generation
    private val itinerarySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy editorial title for the India trip"),
            "overview" to Schema.string(description = "2-sentence overview of the route and vibe"),
            "estimatedBudgetInr" to Schema.string(description = "Realistic per-person budget range in INR, e.g. ₹12,000 – ₹18,000"),
            "days" to Schema.array(
                description = "Sequential day-wise schedule",
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                        "title" to Schema.string(description = "Theme of the day"),
                        "morning" to Schema.string(description = "Morning sightseeing & logistics"),
                        "afternoon" to Schema.string(description = "Afternoon attractions & pacing"),
                        "evening" to Schema.string(description = "Evening cultural experience or sunset"),
                        "foodTip" to Schema.string(description = "Authentic regional dish or food area to try"),
                        "localTip" to Schema.string(description = "Safety, dress code, or ticket timing tip")
                    )
                )
            )
        )
    )

    private fun createItineraryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tourismSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = itinerarySchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryItineraryModel by lazy {
        createItineraryModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackItineraryModel by lazy {
        createItineraryModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    // Structured JSON schema for Personalized Recommendations
    private val recommendationsSchema = Schema.obj(
        properties = mapOf(
            "recommendations" to Schema.array(
                description = "5 personalized Indian travel recommendations",
                items = Schema.obj(
                    properties = mapOf(
                        "placeName" to Schema.string(description = "Exact name of the Indian destination"),
                        "state" to Schema.string(description = "Indian state or union territory"),
                        "category" to Schema.string(description = "Category like Historical, Forts, Beaches, Nature, Religious, Hill Stations, Wildlife, Museums"),
                        "matchReason" to Schema.string(description = "Why this fits the traveler's chosen interests"),
                        "idealDuration" to Schema.string(description = "Recommended visit duration e.g. 2–3 days"),
                        "bestSeason" to Schema.string(description = "Best months to visit")
                    )
                )
            )
        )
    )

    private fun createRecModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tourismSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recommendationsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryRecModel by lazy {
        createRecModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackRecModel by lazy {
        createRecModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<ChatMessageItem>,
        userMessage: String,
        contextPlace: TouristPlace?,
        contextWeather: WeatherInfo?,
        curatedCatalogNames: List<String>,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(10).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.content)
            }
        }

        val groundedPrompt = buildString {
            if (contextPlace != null) {
                appendLine("[Verified Place Context]")
                appendLine("Name: ${contextPlace.name} (${contextPlace.city}, ${contextPlace.state})")
                appendLine("Category: ${contextPlace.category.displayName} | Rating: ${contextPlace.rating}")
                appendLine("Timings: ${contextPlace.timings}")
                appendLine("Entry Fees: Indian ${contextPlace.entryFeeIndian}, Foreign ${contextPlace.entryFeeForeign}")
                appendLine("Best Season: ${contextPlace.bestTimeToVisit}")
                appendLine("History: ${contextPlace.historicalDescription}")
            }
            if (contextWeather != null) {
                appendLine("[Live Weather Context]")
                appendLine(
                    "Current: ${contextWeather.temperatureC.toInt()}°C (${contextWeather.conditionLabel}), " +
                        "Humidity ${contextWeather.humidityPercent}%, Wind ${contextWeather.windKmh.toInt()} km/h"
                )
            }
            if (curatedCatalogNames.isNotEmpty()) {
                appendLine("[App Verified Destinations Available]: ${curatedCatalogNames.take(20).joinToString(", ")}")
            }
            appendLine()
            appendLine("Traveler Question: $userMessage")
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(groundedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateItinerary(
        destination: String,
        daysCount: Int,
        travelerType: String,
        budgetTier: String,
        interests: List<String>,
        curatedPlaces: List<TouristPlace>
    ): TripItinerary {
        val matchingPlaces = curatedPlaces.filter { place ->
            place.name.contains(destination, ignoreCase = true) ||
                place.city.contains(destination, ignoreCase = true) ||
                place.state.contains(destination, ignoreCase = true) ||
                place.region.contains(destination, ignoreCase = true)
        }

        val prompt = buildString {
            appendLine("Create a practical, realistic $daysCount-day travel itinerary in India for: $destination.")
            appendLine("Traveler profile: $travelerType.")
            appendLine("Budget preference: $budgetTier.")
            appendLine("Interests: ${interests.ifEmpty { listOf("Culture", "Heritage", "Local Food") }.joinToString(", ")}.")
            if (matchingPlaces.isNotEmpty()) {
                appendLine("Incorporate relevant verified attractions from our database when geographically sensible:")
                matchingPlaces.take(8).forEach {
                    appendLine("- ${it.name} (${it.city}, ${it.state}): ${it.timings} | Fee: ${it.entryFeeIndian}")
                }
            }
            appendLine("Ensure realistic travel pacing between sights and strictly India-only locations.")
        }

        val jsonString = runWithFallback(primaryItineraryModel, fallbackItineraryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty itinerary response.")
        }

        val root = JSONObject(jsonString)
        val daysArr = root.getJSONArray("days")
        val dayPlans = (0 until daysArr.length()).map { idx ->
            val d = daysArr.getJSONObject(idx)
            ItineraryDayPlan(
                dayNumber = d.optInt("dayNumber", idx + 1),
                title = d.optString("title", "Day ${idx + 1}"),
                morning = d.optString("morning"),
                afternoon = d.optString("afternoon"),
                evening = d.optString("evening"),
                foodTip = d.optString("foodTip"),
                localTip = d.optString("localTip")
            )
        }

        return TripItinerary(
            id = UUID.randomUUID().toString(),
            title = root.optString("title", "$daysCount-Day $destination Explorer"),
            destination = destination,
            daysCount = dayPlans.size.coerceAtLeast(daysCount),
            travelerType = travelerType,
            budgetTier = budgetTier,
            overview = root.optString("overview"),
            estimatedBudgetInr = root.optString("estimatedBudgetInr", "₹10,000 – ₹18,000"),
            days = dayPlans
        )
    }

    suspend fun generateRecommendations(
        interests: List<String>,
        travelerType: String,
        curatedPlaces: List<TouristPlace>
    ): List<AiRecommendation> {
        val catalogContext = curatedPlaces.joinToString("\n") {
            "- ${it.name} | ${it.city}, ${it.state} | ${it.category.displayName} | Best: ${it.bestTimeToVisit}"
        }
        val prompt = buildString {
            appendLine("Recommend 5 unforgettable tourist places in India tailored to:")
            appendLine("Interests: ${interests.joinToString(", ")}")
            appendLine("Traveler type: $travelerType")
            appendLine("Prefer picking from our verified India database below when matching interests so users can open details immediately:")
            appendLine(catalogContext)
        }

        val jsonString = runWithFallback(primaryRecModel, fallbackRecModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned empty recommendations.")
        }

        val root = JSONObject(jsonString)
        val arr = root.getJSONArray("recommendations")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val name = obj.optString("placeName")
            val matched = curatedPlaces.firstOrNull {
                it.name.equals(name, ignoreCase = true) ||
                    it.name.contains(name, ignoreCase = true) ||
                    name.contains(it.name, ignoreCase = true)
            }
            AiRecommendation(
                placeName = name,
                state = obj.optString("state", matched?.state ?: "India"),
                category = obj.optString("category", matched?.category?.displayName ?: "Heritage"),
                matchReason = obj.optString("matchReason"),
                idealDuration = obj.optString("idealDuration", "2–3 days"),
                bestSeason = obj.optString("bestSeason", matched?.bestTimeToVisit ?: "Oct–Mar"),
                linkedPlaceId = matched?.id
            )
        }
    }
}
