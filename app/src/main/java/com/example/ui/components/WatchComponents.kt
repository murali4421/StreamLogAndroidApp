package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.OttPlatform
import com.example.ui.WatchItemUi
import com.example.ui.WatchTimeFilter
import java.util.Locale

@Composable
fun HeroWatchBanner(
    totalTitles: Int,
    totalWatchedSeconds: Long,
    platformsCount: Int,
    isCaptureActive: Boolean,
    onOpenSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_cinema_hero_1796890473899),
                contentDescription = "Cinema stream hero artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xF20B0E14),
                                Color(0xC70B0E14),
                                Color(0x4D0B0E14)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF8FAFC)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatBadge(value = totalTitles.toString(), label = "Captured")
                        StatBadge(value = formatHeroWatchedTime(totalWatchedSeconds), label = "Watched")
                        StatBadge(value = platformsCount.toString(), label = "Apps")
                    }
                    Surface(
                        onClick = onOpenSetup,
                        color = if (isCaptureActive) Color(0xFF0A3631) else Color(0xFF421518),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCaptureActive) Color(0xFF2DD4BF) else Color(0xFFFF5A5F)
                        ),
                        modifier = Modifier.testTag("hero_status_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isCaptureActive) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (isCaptureActive) Color(0xFF2DD4BF) else Color(0xFFFF5A5F),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isCaptureActive) "Auto-Capture ON" else "Setup Needed",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC)
                            )
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configure auto-capture",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFFF5B731),
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8)
        )
    }
}

@Composable
fun TimeAndDensityRow(
    selectedTimeFilter: WatchTimeFilter,
    isCompactMode: Boolean,
    onSelectTimeFilter: (WatchTimeFilter) -> Unit,
    onToggleCompactMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(WatchTimeFilter.entries, key = { it.name }) { filter ->
                FilterChip(
                    selected = selectedTimeFilter == filter,
                    onClick = { onSelectTimeFilter(filter) },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("time_filter_${filter.name.lowercase()}")
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
            onClick = onToggleCompactMode,
            modifier = Modifier.testTag("toggle_compact_mode_button")
        ) {
            Icon(
                imageVector = if (isCompactMode) Icons.Default.ViewAgenda else Icons.Default.ViewStream,
                contentDescription = if (isCompactMode) "Switch to detailed cards" else "Switch to compact cards",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun PlatformFilterRow(
    selectedPlatform: OttPlatform?,
    availablePlatforms: List<OttPlatform>,
    onSelectPlatform: (OttPlatform?) -> Unit,
    modifier: Modifier = Modifier
) {
    val chips = if (availablePlatforms.isNotEmpty()) availablePlatforms else listOf(
        OttPlatform.NETFLIX,
        OttPlatform.YOUTUBE,
        OttPlatform.PRIME_VIDEO,
        OttPlatform.DISNEY_PLUS,
        OttPlatform.HOTSTAR,
        OttPlatform.MAX
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        item {
            FilterChip(
                selected = selectedPlatform == null,
                onClick = { onSelectPlatform(null) },
                label = { Text(stringResource(R.string.filter_all)) },
                modifier = Modifier.testTag("filter_chip_all")
            )
        }
        items(chips, key = { it.name }) { platform ->
            FilterChip(
                selected = selectedPlatform == platform,
                onClick = {
                    onSelectPlatform(if (selectedPlatform == platform) null else platform)
                },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(platform.accentColor)
                    )
                },
                label = { Text(platform.displayName) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = platform.accentColor.copy(alpha = 0.22f)
                ),
                modifier = Modifier.testTag("filter_chip_${platform.name.lowercase()}")
            )
        }
    }
}

@Composable
fun DateGroupHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableWatchEntryCard(
    item: WatchItemUi,
    isCompactMode: Boolean,
    onOpenVideo: () -> Unit,
    onSwipedDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entity
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                onSwipedDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .testTag("swipe_watch_row_${entry.id}"),
        backgroundContent = {
            val isDeleting = dismissState.targetValue != SwipeToDismissBoxValue.Settled
            val bgColor by animateColorAsState(
                targetValue = if (isDeleting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                label = "swipe_delete_bg"
            )
            val alignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                Alignment.CenterStart
            } else {
                Alignment.CenterEnd
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = alignment
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Swipe to delete",
                        tint = Color.White
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    ) {
        if (isCompactMode) {
            CompactWatchEntryCard(item = item, onOpenVideo = onOpenVideo)
        } else {
            WatchEntryCard(item = item, onOpenVideo = onOpenVideo)
        }
    }
}

@Composable
private fun CompactWatchEntryCard(
    item: WatchItemUi,
    onOpenVideo: () -> Unit
) {
    val entry = item.entity
    val platform = item.platform

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenVideo)
            .testTag("watch_card_${entry.id}"),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnailBox(
                thumbnailUrl = entry.thumbnailUrl,
                platform = platform,
                modifier = Modifier
                    .width(84.dp)
                    .height(52.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val siteSuffix = if (item.siteText.isNotBlank()) " · ${item.siteText}" else ""
                Text(
                    text = "${entry.sourceTypeLabel} (${item.sourceAppText})$siteSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.watchedTimeText} / ${item.totalTimeText} · ${entry.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = platform.accentColor
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open video",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun WatchEntryCard(
    item: WatchItemUi,
    onOpenVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entity
    val platform = item.platform

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenVideo)
            .testTag("watch_card_${entry.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                VideoThumbnailBox(
                    thumbnailUrl = entry.thumbnailUrl,
                    platform = platform,
                    modifier = Modifier
                        .width(120.dp)
                        .height(74.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = platform.accentColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = platform.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = platform.accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open video",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (entry.episodeInfo.isNotBlank()) {
                        Text(
                            text = entry.episodeInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isBrowser) Icons.Default.Language else Icons.Default.Smartphone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${entry.sourceTypeLabel} · ${item.sourceAppText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (item.siteText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.siteText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = item.captureLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entry.sourceUrl.isNotBlank()) {
                Text(
                    text = entry.sourceUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LinearProgressIndicator(
                    progress = {
                        if (entry.progressPercent > 0) (entry.progressPercent / 100f).coerceIn(0f, 1f)
                        else 0f
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = platform.accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Text(
                    text = "Watched ${item.watchedTimeText} / Total ${item.totalTimeText} · ${entry.progressPercent}% (${item.statusLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Logged ${item.loggedDateText} · Swipe row to delete",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    totalItems: Int,
    pageSize: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val startIdx = currentPage * pageSize + 1
    val endIdx = ((currentPage + 1) * pageSize).coerceAtMost(totalItems)
    val pageWindow = remember(currentPage, totalPages) {
        val start = (currentPage - 2).coerceAtLeast(0)
        val end = (start + 4).coerceAtMost(totalPages - 1)
        val adjustedStart = (end - 4).coerceAtLeast(0)
        (adjustedStart..end).toList()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pagination_bar"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Showing $startIdx–$endIdx of $totalItems · Page ${currentPage + 1} of $totalPages",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = currentPage > 0,
                    modifier = Modifier.testTag("pagination_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous page"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pageWindow.forEach { pageIndex ->
                        val selected = pageIndex == currentPage
                        Surface(
                            onClick = { onSelectPage(pageIndex) },
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("pagination_page_${pageIndex + 1}")
                        ) {
                            Text(
                                text = (pageIndex + 1).toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onNext,
                    enabled = currentPage + 1 < totalPages,
                    modifier = Modifier.testTag("pagination_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next page"
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoThumbnailBox(
    thumbnailUrl: String,
    platform: OttPlatform,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(thumbnailUrl) {
        if (thumbnailUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(thumbnailUrl)
            .crossfade(true)
            .size(240, 148)
            .build()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(platform.accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        if (imageRequest != null) {
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = "Watched video thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { ThumbnailFallback(platform = platform) },
                loading = { ThumbnailFallback(platform = platform) }
            )
        } else {
            ThumbnailFallback(platform = platform)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xCC0B0E14)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Reopen video",
                tint = Color(0xFFF5B731),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ThumbnailFallback(platform: OttPlatform) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        platform.accentColor.copy(alpha = 0.42f),
                        Color(0xFF131822)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = platform.shortBadge,
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFF8FAFC),
            fontWeight = FontWeight.Bold
        )
    }
}

private fun formatHeroWatchedTime(seconds: Long): String {
    if (seconds <= 0L) return "0m"
    val totalMinutes = (seconds / 60L).toInt()
    if (totalMinutes < 1) return "${seconds}s"
    if (totalMinutes < 60) return "${totalMinutes}m"
    val hrs = totalMinutes / 60
    val rem = totalMinutes % 60
    return if (rem == 0) "${hrs}h" else "${hrs}h ${rem}m"
}
