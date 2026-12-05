package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AiRecommendation
import com.example.domain.model.AsyncState
import com.example.domain.model.ChatMessageItem
import com.example.domain.model.ItineraryDayPlan
import com.example.domain.model.TripItinerary
import com.example.ui.components.CleanFormattedChatText
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.HeritageSectionHeader
import com.example.ui.viewmodel.AiPlannerViewModel
import com.example.ui.viewmodel.AiWorkspaceTab
import kotlin.math.roundToInt

private val STARTER_PROMPTS = listOf(
    "🏛️ Best 3-day Golden Triangle tips",
    "🎒 Student budget trip to Hampi",
    "🛡️ Safe solo places in Rajasthan",
    "🌧️ Monsoon travel guide for Kerala"
)

private val PRESET_DESTINATIONS = listOf(
    "Jaipur & Agra",
    "Kerala Backwaters & Munnar",
    "Varanasi & Rishikesh",
    "Goa & Hampi",
    "Ladakh & Pangong"
)

private val TRAVELER_TYPES = listOf(
    "Indian Tourist",
    "Student",
    "Family",
    "Solo Traveler",
    "Foreign Visitor"
)

private val BUDGET_TIERS = listOf("Budget", "Comfort", "Heritage Luxury")

private val PLANNER_INTERESTS = listOf(
    "Heritage",
    "Forts",
    "Spirituality",
    "Beaches",
    "Nature",
    "Local Food",
    "Photography",
    "Wildlife"
)

private val REC_INTERESTS = listOf(
    "Heritage & Forts",
    "Spirituality",
    "Beaches & Coast",
    "Nature & Hills",
    "Wildlife Safaris",
    "Museums & Art",
    "Photography",
    "Local Cuisine"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPlannerScreen(
    viewModel: AiPlannerViewModel,
    onOpenPlaceDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val contextPlace by viewModel.contextPlace.collectAsStateWithLifecycle()

    var showSaveChatDialog by remember { mutableStateOf(false) }
    var saveChatTitle by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
        ) {
            // Header & Segmented Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Travel Concierge",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Simple friendly tips grounded in verified Indian places",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedTab == AiWorkspaceTab.CHAT) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                enabled = chatHistory.isNotEmpty(),
                                onClick = {
                                    saveChatTitle = contextPlace?.let { "${it.name} Trip Chat" }
                                        ?: chatHistory.firstOrNull { it.isUser }?.content?.take(40)?.trim()
                                        ?: "My India Trip Chat"
                                    showSaveChatDialog = true
                                },
                                modifier = Modifier.testTag("save_full_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BookmarkAdd,
                                    contentDescription = "Save full chat locally",
                                    tint = if (chatHistory.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    }
                                )
                            }
                            IconButton(
                                onClick = viewModel::clearChatHistory,
                                modifier = Modifier.testTag("clear_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear chat history",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AiWorkspaceTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = AiWorkspaceTab.entries.size
                            ),
                            modifier = Modifier.testTag("ai_tab_${tab.name.lowercase()}")
                        ) {
                            Text(tab.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            when (selectedTab) {
                AiWorkspaceTab.CHAT -> AiChatTabContent(
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )

                AiWorkspaceTab.ITINERARY -> ItineraryBuilderTabContent(
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )

                AiWorkspaceTab.RECOMMENDATIONS -> RecommendationsTabContent(
                    viewModel = viewModel,
                    onOpenPlaceDetail = onOpenPlaceDetail,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showSaveChatDialog) {
        AlertDialog(
            onDismissRequest = { showSaveChatDialog = false },
            title = { Text("Save Trip Chat Offline", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Give this chat a short name so you can read it anytime inside the Saved tab without internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = saveChatTitle,
                        onValueChange = { saveChatTitle = it },
                        label = { Text("Trip Chat Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_chat_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveFullChatToLocal(saveChatTitle)
                        showSaveChatDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_chat_button")
                ) {
                    Text("Save Locally")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveChatDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AiChatTabContent(
    viewModel: AiPlannerViewModel,
    modifier: Modifier = Modifier
) {
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val contextPlace by viewModel.contextPlace.collectAsStateWithLifecycle()
    val contextWeather by viewModel.contextWeather.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val isLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val savedReplyIds by viewModel.savedReplyIds.collectAsStateWithLifecycle()
    val saveNotice by viewModel.chatSaveNotice.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(chatHistory.size, streamingText?.length) {
        val totalItems = chatHistory.size + if (streamingText != null || isLoading) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Save Confirmation Banner
        AnimatedVisibility(visible = saveNotice != null) {
            saveNotice?.let { notice ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = viewModel::dismissChatSaveNotice,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Attached Place Context Pill
        AnimatedVisibility(visible = contextPlace != null) {
            contextPlace?.let { place ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Asking about ${place.name}, ${place.state}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            contextWeather?.let { w ->
                                Text(
                                    text = "Live weather included: ${w.temperatureC.toInt()}°C · ${w.conditionLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        IconButton(
                            onClick = viewModel::clearPlaceContext,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove place context",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chatHistory.isEmpty() && !isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Namaste! 🇮🇳 Ask me anything",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Text(
                                text = "Ask about timings 🕒, food 🍛, routes 🚆, or budgets 💰 across India. You can bookmark any helpful reply or save the whole chat offline!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(STARTER_PROMPTS) { prompt ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.sendChatMessage(prompt) },
                                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(chatHistory, key = { "msg_${it.id}_${it.timestamp}" }) { msg ->
                ChatBubble(
                    message = msg,
                    isSavedLocally = msg.id in savedReplyIds,
                    onSaveReply = if (!msg.isUser) {
                        { viewModel.saveReplyToLocal(msg) }
                    } else null
                )
            }

            if (isLoading) {
                item(key = "streaming_bubble") {
                    if (!streamingText.isNullOrBlank()) {
                        ChatBubble(
                            message = ChatMessageItem(
                                isUser = false,
                                content = streamingText.orEmpty()
                            ),
                            isSavedLocally = false,
                            onSaveReply = null
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Finding helpful India tips… 🧭",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (chatError != null) {
                item {
                    ErrorBannerCard(
                        message = chatError.orEmpty(),
                        onRetry = null
                    )
                }
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask about cities, food, timings, routes…") },
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Surface(
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isLoading) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        enabled = inputText.isNotBlank() && !isLoading,
                        onClick = {
                            val toSend = inputText
                            inputText = ""
                            viewModel.sendChatMessage(toSend)
                        },
                        modifier = Modifier.testTag("ai_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (inputText.isNotBlank() && !isLoading) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageItem,
    isSavedLocally: Boolean,
    onSaveReply: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!message.isUser && !message.contextPlaceName.isNullOrBlank()) {
                    Text(
                        text = "📍 ${message.contextPlaceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                }
                if (message.isUser) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    CleanFormattedChatText(
                        text = message.content,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (!message.isUser && onSaveReply != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSavedLocally) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSavedLocally) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isSavedLocally, onClick = onSaveReply)
                                .testTag("save_reply_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSavedLocally) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (isSavedLocally) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isSavedLocally) "Saved Offline" else "Save Reply",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSavedLocally) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItineraryBuilderTabContent(
    viewModel: AiPlannerViewModel,
    modifier: Modifier = Modifier
) {
    val destination by viewModel.destinationInput.collectAsStateWithLifecycle()
    val daysCount by viewModel.daysCount.collectAsStateWithLifecycle()
    val travelerType by viewModel.travelerType.collectAsStateWithLifecycle()
    val budgetTier by viewModel.budgetTier.collectAsStateWithLifecycle()
    val selectedInterests by viewModel.selectedInterests.collectAsStateWithLifecycle()
    val itineraryState by viewModel.itineraryState.collectAsStateWithLifecycle()
    val isSaved by viewModel.isItinerarySaved.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Where in India are you heading?", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = destination,
                        onValueChange = viewModel::updateDestination,
                        label = { Text("City, State, or Circuit") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("itinerary_destination_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PRESET_DESTINATIONS) { preset ->
                            FilterChip(
                                selected = destination.equals(preset, ignoreCase = true),
                                onClick = { viewModel.updateDestination(preset) },
                                label = { Text(preset, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Trip Duration", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "$daysCount ${if (daysCount == 1) "Day" else "Days"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = daysCount.toFloat(),
                        onValueChange = { viewModel.updateDaysCount(it.roundToInt()) },
                        valueRange = 1f..7f,
                        steps = 5
                    )

                    Text("Traveler Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TRAVELER_TYPES.forEach { type ->
                            FilterChip(
                                selected = travelerType == type,
                                onClick = { viewModel.updateTravelerType(type) },
                                label = { Text(type, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Text("Budget Tier", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BUDGET_TIERS.forEach { tier ->
                            FilterChip(
                                selected = budgetTier == tier,
                                onClick = { viewModel.updateBudgetTier(tier) },
                                label = { Text(tier, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Text("Interests", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PLANNER_INTERESTS.forEach { interest ->
                            FilterChip(
                                selected = interest in selectedInterests,
                                onClick = { viewModel.toggleItineraryInterest(interest) },
                                label = { Text(interest, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }

                    Button(
                        onClick = viewModel::generateItinerary,
                        enabled = itineraryState !is AsyncState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("generate_itinerary_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Day-Wise Itinerary")
                    }
                }
            }
        }

        when (val state = itineraryState) {
            AsyncState.Idle -> Unit
            AsyncState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Crafting your $daysCount-day $destination plan…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is AsyncState.Error -> {
                item {
                    ErrorBannerCard(
                        message = state.message,
                        onRetry = viewModel::generateItinerary
                    )
                }
            }

            is AsyncState.Success -> {
                item {
                    GeneratedItineraryHeaderCard(
                        itinerary = state.data,
                        isSaved = isSaved,
                        onSave = viewModel::saveCurrentItinerary
                    )
                }
                items(state.data.days, key = { "day_${it.dayNumber}" }) { day ->
                    ItineraryDayCard(day = day)
                }
            }
        }
    }
}

@Composable
private fun GeneratedItineraryHeaderCard(
    itinerary: TripItinerary,
    isSaved: Boolean,
    onSave: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = itinerary.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "${itinerary.daysCount} Days · ${itinerary.travelerType} · Est. ${itinerary.estimatedBudgetInr}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (itinerary.overview.isNotBlank()) {
                Text(
                    text = itinerary.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(
                onClick = onSave,
                enabled = !isSaved,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_itinerary_button")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isSaved) "Saved Offline in Saved Tab" else stringResource(R.string.action_save_trip))
            }
        }
    }
}

@Composable
fun ItineraryDayCard(day: ItineraryDayPlan) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "DAY ${day.dayNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = day.title,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            TimeSlotRow("🌅 Morning", day.morning)
            TimeSlotRow("☀️ Afternoon", day.afternoon)
            TimeSlotRow("🌇 Evening", day.evening)

            if (day.foodTip.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = day.foodTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (day.localTip.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = day.localTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSlotRow(label: String, text: String) {
    if (text.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendationsTabContent(
    viewModel: AiPlannerViewModel,
    onOpenPlaceDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val recInterests by viewModel.recInterests.collectAsStateWithLifecycle()
    val travelerType by viewModel.travelerType.collectAsStateWithLifecycle()
    val recState by viewModel.recommendationsState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeritageSectionHeader(
                        title = "Tailored India Picks",
                        subtitle = "Select what inspires you most"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        REC_INTERESTS.forEach { interest ->
                            FilterChip(
                                selected = interest in recInterests,
                                onClick = { viewModel.toggleRecInterest(interest) },
                                label = { Text(interest, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Text("Traveling As", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TRAVELER_TYPES.forEach { type ->
                            FilterChip(
                                selected = travelerType == type,
                                onClick = { viewModel.updateTravelerType(type) },
                                label = { Text(type, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                )
                            )
                        }
                    }
                    Button(
                        onClick = viewModel::fetchPersonalizedRecommendations,
                        enabled = recState !is AsyncState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("fetch_recommendations_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Find Personalized Destinations")
                    }
                }
            }
        }

        when (val state = recState) {
            AsyncState.Idle -> Unit
            AsyncState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Matching your interests across India…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is AsyncState.Error -> {
                item {
                    ErrorBannerCard(
                        message = state.message,
                        onRetry = viewModel::fetchPersonalizedRecommendations
                    )
                }
            }

            is AsyncState.Success -> {
                items(state.data, key = { "${it.placeName}_${it.state}" }) { rec ->
                    RecommendationCard(
                        recommendation = rec,
                        onOpenLinkedPlace = rec.linkedPlaceId?.let { id -> { onOpenPlaceDetail(id) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: AiRecommendation,
    onOpenLinkedPlace: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (onOpenLinkedPlace != null) Modifier.clickable(onClick = onOpenLinkedPlace)
                else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = recommendation.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${recommendation.idealDuration} · ${recommendation.bestSeason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = recommendation.placeName,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = recommendation.state,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = recommendation.matchReason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (onOpenLinkedPlace != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Open Place Guide & Weather",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
