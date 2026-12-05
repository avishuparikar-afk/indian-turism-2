package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.remote.NetworkModule
import com.example.domain.model.PlaceCategory

fun categoryIcon(category: PlaceCategory): ImageVector = when (category) {
    PlaceCategory.ALL -> Icons.Filled.Explore
    PlaceCategory.HISTORICAL -> Icons.Filled.AccountBalance
    PlaceCategory.FORTS -> Icons.Filled.Castle
    PlaceCategory.RELIGIOUS -> Icons.Filled.TempleHindu
    PlaceCategory.NATURE -> Icons.Filled.Forest
    PlaceCategory.BEACHES -> Icons.Filled.BeachAccess
    PlaceCategory.MUSEUMS -> Icons.Filled.Museum
    PlaceCategory.HILL_STATIONS -> Icons.Filled.Landscape
    PlaceCategory.WILDLIFE -> Icons.Filled.Pets
}

fun weatherIconForCode(code: Int, isDay: Boolean = true): ImageVector = when (code) {
    0 -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
    1, 2, 3, 45, 48 -> Icons.Filled.Cloud
    51, 53, 55, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Filled.WaterDrop
    71, 73, 75, 77 -> Icons.Filled.AcUnit
    95, 96, 99 -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.WbSunny
}

private fun categoryGradientPalette(category: PlaceCategory, seedKey: String): List<Color> {
    val shift = (seedKey.hashCode() and 0x7FFFFFFF) % 3
    return when (category) {
        PlaceCategory.HISTORICAL -> when (shift) {
            0 -> listOf(Color(0xFFC85A34), Color(0xFF7D2A15))
            1 -> listOf(Color(0xFFB54A2B), Color(0xFF5D2A24))
            else -> listOf(Color(0xFFD17A38), Color(0xFF8A381C))
        }
        PlaceCategory.FORTS -> when (shift) {
            0 -> listOf(Color(0xFFA64226), Color(0xFF4F1E14))
            1 -> listOf(Color(0xFFC26D32), Color(0xFF6B2D17))
            else -> listOf(Color(0xFF9C3D24), Color(0xFF42221B))
        }
        PlaceCategory.RELIGIOUS -> when (shift) {
            0 -> listOf(Color(0xFFE0922F), Color(0xFF8C4612))
            1 -> listOf(Color(0xFFD47B2A), Color(0xFF733315))
            else -> listOf(Color(0xFFC9872C), Color(0xFF5F3810))
        }
        PlaceCategory.NATURE -> when (shift) {
            0 -> listOf(Color(0xFF2E7D52), Color(0xFF14422D))
            1 -> listOf(Color(0xFF3E8C62), Color(0xFF1A4F3C))
            else -> listOf(Color(0xFF28695B), Color(0xFF123632))
        }
        PlaceCategory.BEACHES -> when (shift) {
            0 -> listOf(Color(0xFF197A82), Color(0xFF0A3D45))
            1 -> listOf(Color(0xFF288996), Color(0xFF124659))
            else -> listOf(Color(0xFF145C63), Color(0xFF0C2E3D))
        }
        PlaceCategory.MUSEUMS -> when (shift) {
            0 -> listOf(Color(0xFF75529E), Color(0xFF3A2457))
            1 -> listOf(Color(0xFF62498F), Color(0xFF2D224D))
            else -> listOf(Color(0xFF875888), Color(0xFF422347))
        }
        PlaceCategory.HILL_STATIONS -> when (shift) {
            0 -> listOf(Color(0xFF2E72B5), Color(0xFF15375C))
            1 -> listOf(Color(0xFF3B7F9E), Color(0xFF183C52))
            else -> listOf(Color(0xFF446BA8), Color(0xFF1E3259))
        }
        PlaceCategory.WILDLIFE -> when (shift) {
            0 -> listOf(Color(0xFF6B7B2E), Color(0xFF2E3A14))
            1 -> listOf(Color(0xFF556E2A), Color(0xFF233315))
            else -> listOf(Color(0xFF7D6B2A), Color(0xFF3B3212))
        }
        PlaceCategory.ALL -> listOf(Color(0xFFB54A2B), Color(0xFF145C63))
    }
}

@Composable
fun CategoryFilterRow(
    selectedCategory: PlaceCategory,
    onCategorySelected: (PlaceCategory) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp)
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(PlaceCategory.entries, key = { it.name }) { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category) },
                modifier = Modifier.testTag("category_chip_${category.name.lowercase()}"),
                label = {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = category.accentColor,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun DestinationPhoto(
    imageUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    category: PlaceCategory = PlaceCategory.HISTORICAL
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { NetworkModule.getImageLoader(context) }

    if (imageUrl.isNullOrBlank()) {
        CategoryArtworkFallback(
            category = category,
            seedKey = contentDescription,
            modifier = modifier
        )
    } else {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = {
                CategoryArtworkFallback(
                    category = category,
                    seedKey = contentDescription,
                    modifier = Modifier.fillMaxSize()
                )
            },
            error = {
                CategoryArtworkFallback(
                    category = category,
                    seedKey = contentDescription,
                    modifier = Modifier.fillMaxSize()
                )
            }
        )
    }
}

@Composable
private fun CategoryArtworkFallback(
    category: PlaceCategory,
    seedKey: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(category, seedKey) { categoryGradientPalette(category, seedKey) }
    Box(
        modifier = modifier.background(
            Brush.linearGradient(colors = palette)
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.18f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.12f),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.12f, size.height * 0.92f)
            )
        }
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(30.dp)
        )
    }
}

/**
 * Formats AI chat text cleanly for everyday users:
 * - Removes raw markdown heading hashes (#, ##, ###) and renders those headings in crisp bold.
 * - Replaces leading markdown bullet dashes/asterisks with tidy '•' bullets.
 * - Converts **bold** / __bold__ markers into true bold SpanStyle with zero visible asterisks.
 */
fun formatFriendlyChatText(raw: String): AnnotatedString {
    val lines = raw.replace("\r\n", "\n").lines()
    return buildAnnotatedString {
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                return@forEachIndexed
            }

            if (index > 0 && length > 0) {
                append("\n")
            }

            // Detect and strip leading '#' headings -> render clean bold
            val headingMatch = Regex("^#{1,6}\\s*(.+)$").find(trimmed)
            if (headingMatch != null) {
                val cleanHeading = headingMatch.groupValues[1].replace("**", "").replace("__", "").trim()
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(cleanHeading)
                }
                return@forEachIndexed
            }

            // Normalize bullet prefixes (* or -) into a clean bullet dot
            val normalizedLine = when {
                trimmed.startsWith("* ") -> "• " + trimmed.removePrefix("* ")
                trimmed.startsWith("- ") -> "• " + trimmed.removePrefix("- ")
                else -> rawLine
            }

            // Parse **bold** inline segments cleanly without showing asterisks
            var cursor = 0
            val boldRegex = Regex("\\*\\*(.+?)\\*\\*|__(.+?)__")
            for (match in boldRegex.findAll(normalizedLine)) {
                if (match.range.first > cursor) {
                    append(normalizedLine.substring(cursor, match.range.first).replace("#", ""))
                }
                val boldContent = match.groupValues[1].ifEmpty { match.groupValues[2] }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(boldContent)
                }
                cursor = match.range.last + 1
            }
            if (cursor < normalizedLine.length) {
                append(normalizedLine.substring(cursor).replace("**", "").replace("#", ""))
            }
        }
    }
}

@Composable
fun CleanFormattedChatText(
    text: String,
    color: Color,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier
) {
    val formatted = remember(text) { formatFriendlyChatText(text) }
    Text(
        text = formatted,
        color = color,
        style = style,
        modifier = modifier
    )
}

@Composable
fun HeritageSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun CategoryBadge(
    category: PlaceCategory,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = category.accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, category.accentColor.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = category.accentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = category.accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun RatingPill(
    rating: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = String.format("%.1f", rating),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
fun ErrorBannerCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("error_retry_button")
                ) {
                    Text("Retry", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
