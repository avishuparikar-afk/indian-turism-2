package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.GeoUtils
import com.example.domain.model.SavedChatNote
import com.example.domain.model.TouristPlace
import com.example.domain.model.TripItinerary
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CleanFormattedChatText
import com.example.ui.components.DestinationPhoto
import com.example.ui.viewmodel.ExplorerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    viewModel: ExplorerViewModel,
    onOpenPlaceDetail: (String) -> Unit,
    onShowOnMap: (TouristPlace) -> Unit,
    onGoToPlanner: () -> Unit,
    onGoToAiChat: () -> Unit,
    onGoToDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favoritePlaces.collectAsStateWithLifecycle()
    val savedTrips by viewModel.savedItineraries.collectAsStateWithLifecycle()
    val savedChats by viewModel.savedChatNotes.collectAsStateWithLifecycle()

    var selectedSegment by remember { mutableIntStateOf(0) }
    val segments = listOf(
        "Places (${favorites.size})",
        "Trips (${savedTrips.size})",
        "Chats (${savedChats.size})"
    )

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "Offline Travel Journal",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Saved locally on this device — readable anytime without internet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    segments.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedSegment == idx,
                            onClick = { selectedSegment = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = segments.size),
                            modifier = Modifier.testTag("saved_segment_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (selectedSegment) {
                0 -> {
                    if (favorites.isEmpty()) {
                        SavedEmptyState(
                            title = stringResource(R.string.empty_favorites_title),
                            subtitle = stringResource(R.string.empty_favorites_subtitle),
                            ctaLabel = "Discover India",
                            onCtaClick = onGoToDiscover
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(favorites, key = { it.id }) { place ->
                                SavedFavoriteCard(
                                    place = place,
                                    onOpenDetail = { onOpenPlaceDetail(place.id) },
                                    onShowOnMap = { onShowOnMap(place) },
                                    onRemoveFavorite = { viewModel.toggleFavorite(place.id) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (savedTrips.isEmpty()) {
                        SavedEmptyState(
                            title = stringResource(R.string.empty_trips_title),
                            subtitle = stringResource(R.string.empty_trips_subtitle),
                            ctaLabel = "Open AI Planner",
                            onCtaClick = onGoToPlanner
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(savedTrips, key = { it.id }) { trip ->
                                SavedItineraryExpandableCard(
                                    itinerary = trip,
                                    onDelete = { viewModel.deleteItinerary(trip.id) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (savedChats.isEmpty()) {
                        SavedEmptyState(
                            title = "No Saved AI Chats Yet",
                            subtitle = "Bookmark any helpful AI reply or save an entire trip conversation to read it offline anytime.",
                            ctaLabel = "Chat with AI Guide",
                            onCtaClick = onGoToAiChat
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(savedChats, key = { it.id }) { note ->
                                SavedChatNoteCard(
                                    note = note,
                                    onDelete = { viewModel.deleteChatNote(note.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedEmptyState(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_saved),
            contentDescription = "Vintage India travel journal illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onCtaClick,
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(ctaLabel)
        }
    }
}

@Composable
private fun SavedFavoriteCard(
    place: TouristPlace,
    onOpenDetail: () -> Unit,
    onShowOnMap: () -> Unit,
    onRemoveFavorite: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DestinationPhoto(
                imageUrl = place.thumbnailUrl,
                contentDescription = place.name,
                category = place.category,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                CategoryBadge(category = place.category)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${place.city}, ${place.state}" +
                        (place.distanceKm?.let { " · ${GeoUtils.formatDistance(it)}" }.orEmpty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onRemoveFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.cd_toggle_favorite),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onShowOnMap) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = "Show on map",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedItineraryExpandableCard(
    itinerary: TripItinerary,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = itinerary.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${itinerary.destination} · ${itinerary.daysCount} Days · ${itinerary.travelerType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Est. Budget: ${itinerary.estimatedBudgetInr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse itinerary" else "Expand itinerary"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_trip_${itinerary.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_trip),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (itinerary.overview.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = itinerary.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itinerary.days.forEach { day ->
                        ItineraryDayCard(day = day)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedChatNoteCard(
    note: SavedChatNote,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val dateLabel = remember(note.savedAt) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(note.savedAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (note.isFullThread) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                        ) {
                            Text(
                                text = if (note.isFullThread) "💬 Full Trip Chat" else "✨ Saved AI Tip",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (note.isFullThread) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (!note.placeName.isNullOrBlank()) {
                            Text(
                                text = "📍 ${note.placeName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Saved locally · $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (expanded) "Collapse saved chat" else "Expand saved chat"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_chat_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete saved chat",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (!expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = note.content.replace("#", "").replace("**", ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    CleanFormattedChatText(
                        text = note.content,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
