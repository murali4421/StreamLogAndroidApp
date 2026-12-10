package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WatchEntryEntity
import com.example.data.model.OttPlatform
import com.example.ui.WatchTimeFilter
import com.example.ui.WatchUiState
import com.example.ui.components.DateGroupHeader
import com.example.ui.components.HeroWatchBanner
import com.example.ui.components.PaginationBar
import com.example.ui.components.PlatformFilterRow
import com.example.ui.components.SwipeableWatchEntryCard
import com.example.ui.components.TimeAndDensityRow
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    uiState: WatchUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectPlatform: (OttPlatform?) -> Unit,
    onSelectTimeFilter: (WatchTimeFilter) -> Unit,
    onToggleCompactMode: () -> Unit,
    onPreviousPage: () -> Unit,
    onNextPage: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onOpenVideo: (WatchEntryEntity) -> Unit,
    onDeleteEntry: (WatchEntryEntity) -> Unit,
    onNavigateToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }

    LaunchedEffect(uiState.currentPage) {
        if (listState.firstVisibleItemIndex > 0) {
            listState.animateScrollToItem(0)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hero_banner", contentType = "hero") {
                HeroWatchBanner(
                    totalTitles = uiState.totalTitles,
                    totalWatchedSeconds = uiState.totalWatchedSeconds,
                    platformsCount = uiState.activePlatformsCount,
                    isCaptureActive = uiState.isAnyCaptureActive,
                    onOpenSetup = onNavigateToSetup
                )
            }

            item(key = "search_field", contentType = "search") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search watch log")
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_history_input")
                )
            }

            item(key = "time_and_density", contentType = "time_row") {
                TimeAndDensityRow(
                    selectedTimeFilter = uiState.selectedTimeFilter,
                    isCompactMode = uiState.isCompactMode,
                    onSelectTimeFilter = onSelectTimeFilter,
                    onToggleCompactMode = onToggleCompactMode
                )
            }

            item(key = "platform_filter_row", contentType = "platform_row") {
                PlatformFilterRow(
                    selectedPlatform = uiState.selectedPlatform,
                    availablePlatforms = uiState.availablePlatforms,
                    onSelectPlatform = onSelectPlatform
                )
            }

            if (uiState.pagedGroups.isEmpty()) {
                item(key = "empty_card", contentType = "empty") {
                    EmptyHistoryCard(
                        hasAnyEntries = uiState.allEntriesCount > 0,
                        onOpenSetup = onNavigateToSetup,
                        onClearFilters = {
                            onSearchQueryChange("")
                            onSelectPlatform(null)
                            onSelectTimeFilter(WatchTimeFilter.ALL)
                        }
                    )
                }
            } else {
                uiState.pagedGroups.forEach { (groupLabel, groupItems) ->
                    item(key = "header_$groupLabel", contentType = "date_header") {
                        DateGroupHeader(title = groupLabel, count = groupItems.size)
                    }
                    items(
                        items = groupItems,
                        key = { it.entity.id },
                        contentType = { if (uiState.isCompactMode) "compact_card" else "full_card" }
                    ) { item ->
                        SwipeableWatchEntryCard(
                            item = item,
                            isCompactMode = uiState.isCompactMode,
                            onOpenVideo = { onOpenVideo(item.entity) },
                            onSwipedDelete = { onDeleteEntry(item.entity) }
                        )
                    }
                }

                if (uiState.filteredCount > uiState.pageSize) {
                    item(key = "pagination_footer", contentType = "pagination") {
                        PaginationBar(
                            currentPage = uiState.currentPage,
                            totalPages = uiState.totalPages,
                            totalItems = uiState.filteredCount,
                            pageSize = uiState.pageSize,
                            onPrevious = onPreviousPage,
                            onNext = onNextPage,
                            onSelectPage = onSelectPage
                        )
                    }
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch { listState.animateScrollToItem(0) }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("scroll_to_top_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = "Scroll to top"
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(
    hasAnyEntries: Boolean,
    onOpenSetup: () -> Unit,
    onClearFilters: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LiveTv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (hasAnyEntries) "No matching titles" else stringResource(R.string.empty_history_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasAnyEntries) {
                    "Try clearing your timeframe, platform filter, or search keywords."
                } else {
                    stringResource(R.string.empty_history_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = if (hasAnyEntries) onClearFilters else onOpenSetup,
                modifier = Modifier.testTag("empty_state_cta_button")
            ) {
                Text(
                    text = if (hasAnyEntries) "Reset Filters" else stringResource(R.string.action_open_setup)
                )
            }
        }
    }
}
