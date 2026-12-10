package com.example.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WatchHistoryRepository
import com.example.data.local.WatchEntryEntity
import com.example.data.model.OttPlatform
import com.example.data.parser.DetectedOttApp
import com.example.data.parser.InstalledOttDetector
import com.example.service.CaptureEngineStatus
import com.example.service.OttCaptureCoordinator
import com.example.service.OttMetadataSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WatchTimeFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_WEEK("7 Days"),
    THIS_MONTH("30 Days")
}

@Immutable
data class WatchItemUi(
    val entity: WatchEntryEntity,
    val platform: OttPlatform,
    val statusLabel: String,
    val captureLabel: String,
    val watchedTimeText: String,
    val totalTimeText: String,
    val loggedDateText: String,
    val dateGroupLabel: String,
    val sourceAppText: String,
    val siteText: String,
    val isBrowser: Boolean
)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class DeletedWithUndo(val entry: WatchEntryEntity) : UiEvent
}

@Immutable
data class WatchUiState(
    val allEntriesCount: Int = 0,
    val filteredCount: Int = 0,
    val pagedGroups: List<Pair<String, List<WatchItemUi>>> = emptyList(),
    val availablePlatforms: List<OttPlatform> = emptyList(),
    val selectedPlatform: OttPlatform? = null,
    val selectedTimeFilter: WatchTimeFilter = WatchTimeFilter.ALL,
    val searchQuery: String = "",
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val pageSize: Int = PAGE_SIZE,
    val isCompactMode: Boolean = false,
    val totalWatchedSeconds: Long = 0L,
    val activePlatformsCount: Int = 0,
    val installedOttApps: List<DetectedOttApp> = emptyList(),
    val engineStatus: CaptureEngineStatus = CaptureEngineStatus(),
    val isDarkTheme: Boolean = true
) {
    val totalTitles: Int get() = allEntriesCount
    val isAnyCaptureActive: Boolean
        get() = engineStatus.isNotificationPermissionEnabled ||
            engineStatus.isAccessibilityPermissionEnabled ||
            engineStatus.isNotificationServiceConnected ||
            engineStatus.isAccessibilityServiceConnected
    val isMandatoryAccessGranted: Boolean
        get() = engineStatus.isNotificationPermissionEnabled &&
            engineStatus.isAccessibilityPermissionEnabled

    companion object {
        const val PAGE_SIZE = 8
    }
}

@OptIn(FlowPreview::class)
class StreamLogViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WatchHistoryRepository.create(application)

    private val selectedPlatformFlow = MutableStateFlow<OttPlatform?>(null)
    private val selectedTimeFilterFlow = MutableStateFlow(WatchTimeFilter.ALL)
    private val searchQueryFlow = MutableStateFlow("")
    private val debouncedSearchFlow = searchQueryFlow.debounce(150L)
    private val currentPageFlow = MutableStateFlow(0)
    private val isCompactModeFlow = MutableStateFlow(false)
    private val installedAppsFlow = MutableStateFlow<List<DetectedOttApp>>(emptyList())
    private val isDarkThemeFlow = MutableStateFlow(true)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private data class FilterParams(
        val platform: OttPlatform?,
        val timeFilter: WatchTimeFilter,
        val debouncedQuery: String,
        val rawQuery: String,
        val page: Int,
        val isCompact: Boolean
    )

    private val queryAndFilterFlow = combine(
        selectedPlatformFlow,
        selectedTimeFilterFlow,
        debouncedSearchFlow,
        searchQueryFlow
    ) { platform, timeFilter, debouncedQuery, rawQuery ->
        FilterParams(
            platform = platform,
            timeFilter = timeFilter,
            debouncedQuery = debouncedQuery,
            rawQuery = rawQuery,
            page = 0,
            isCompact = false
        )
    }

    private val filterParamsFlow = combine(
        queryAndFilterFlow,
        currentPageFlow,
        isCompactModeFlow
    ) { base, page, isCompact ->
        base.copy(page = page, isCompact = isCompact)
    }

    val uiState: StateFlow<WatchUiState> = combine(
        repository.allEntries,
        filterParamsFlow,
        installedAppsFlow,
        OttCaptureCoordinator.status,
        isDarkThemeFlow
    ) { entries, params, installedApps, engineStatus, isDark ->
        val now = System.currentTimeMillis()
        val startOfToday = startOfDayMillis(now)
        val startOfYesterday = startOfToday - DAY_MS
        val sevenDaysAgo = now - 7 * DAY_MS
        val thirtyDaysAgo = now - 30 * DAY_MS

        val trimmedQuery = params.debouncedQuery.trim()
        val filtered = entries.filter { item ->
            val matchesPlatform = params.platform == null || item.ottPlatform() == params.platform
            val matchesTime = when (params.timeFilter) {
                WatchTimeFilter.ALL -> true
                WatchTimeFilter.TODAY -> item.watchedAtMillis >= startOfToday
                WatchTimeFilter.THIS_WEEK -> item.watchedAtMillis >= sevenDaysAgo
                WatchTimeFilter.THIS_MONTH -> item.watchedAtMillis >= thirtyDaysAgo
            }
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.title.contains(trimmedQuery, ignoreCase = true) ||
                item.episodeInfo.contains(trimmedQuery, ignoreCase = true) ||
                item.ottPlatform().displayName.contains(trimmedQuery, ignoreCase = true) ||
                item.siteDomain.contains(trimmedQuery, ignoreCase = true) ||
                item.sourceAppName.contains(trimmedQuery, ignoreCase = true) ||
                item.notes.contains(trimmedQuery, ignoreCase = true)
            matchesPlatform && matchesTime && matchesQuery
        }

        val pageSize = WatchUiState.PAGE_SIZE
        val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        val safePage = params.page.coerceIn(0, totalPages - 1)
        val fromIndex = safePage * pageSize
        val toIndex = (fromIndex + pageSize).coerceAtMost(filtered.size)
        val pageSlice = if (fromIndex < toIndex) filtered.subList(fromIndex, toIndex) else emptyList()

        val dateFormatter = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
        val uiItems = pageSlice.map { entry ->
            toUiItem(entry, dateFormatter, startOfToday, startOfYesterday, sevenDaysAgo)
        }
        val groupedPage = uiItems.groupBy { it.dateGroupLabel }.toList()

        val totalWatchedSeconds = entries.sumOf { entry ->
            if (entry.watchedSeconds > 0L) entry.watchedSeconds
            else entry.durationMinutes.toLong() * 60L
        }
        val availablePlatforms = entries.map { it.ottPlatform() }.distinct()

        WatchUiState(
            allEntriesCount = entries.size,
            filteredCount = filtered.size,
            pagedGroups = groupedPage,
            availablePlatforms = availablePlatforms,
            selectedPlatform = params.platform,
            selectedTimeFilter = params.timeFilter,
            searchQuery = params.rawQuery,
            currentPage = safePage,
            totalPages = totalPages,
            pageSize = pageSize,
            isCompactMode = params.isCompact,
            totalWatchedSeconds = totalWatchedSeconds,
            activePlatformsCount = availablePlatforms.size,
            installedOttApps = installedApps,
            engineStatus = engineStatus,
            isDarkTheme = isDark
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WatchUiState()
        )

    init {
        refreshSystemState(application)
    }

    fun refreshSystemState(context: Context) {
        installedAppsFlow.value = InstalledOttDetector.detectInstalledPlatforms(context)
        OttCaptureCoordinator.refreshPermissionStates(context)
    }

    fun toggleTheme() {
        isDarkThemeFlow.value = !isDarkThemeFlow.value
    }

    fun toggleCompactMode() {
        isCompactModeFlow.value = !isCompactModeFlow.value
    }

    fun setPlatformFilter(platform: OttPlatform?) {
        selectedPlatformFlow.value = platform
        currentPageFlow.value = 0
    }

    fun setTimeFilter(filter: WatchTimeFilter) {
        selectedTimeFilterFlow.value = filter
        currentPageFlow.value = 0
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
        currentPageFlow.value = 0
    }

    fun goToPage(page: Int) {
        currentPageFlow.value = page.coerceAtLeast(0)
    }

    fun nextPage() {
        val total = uiState.value.totalPages
        if (currentPageFlow.value + 1 < total) {
            currentPageFlow.value += 1
        }
    }

    fun previousPage() {
        if (currentPageFlow.value > 0) {
            currentPageFlow.value -= 1
        }
    }

    fun deleteEntry(entry: WatchEntryEntity) {
        viewModelScope.launch {
            repository.deleteEntry(entry.id)
            _events.emit(UiEvent.DeletedWithUndo(entry))
        }
    }

    fun restoreEntry(entry: WatchEntryEntity) {
        viewModelScope.launch {
            repository.restoreEntry(entry)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
            currentPageFlow.value = 0
            _events.emit(UiEvent.Message("Cleared local watch log"))
        }
    }

    private fun toUiItem(
        entry: WatchEntryEntity,
        dateFormatter: SimpleDateFormat,
        startOfToday: Long,
        startOfYesterday: Long,
        sevenDaysAgo: Long
    ): WatchItemUi {
        val platform = entry.ottPlatform()
        val effectiveTotalSec = if (entry.totalSeconds > 0L) {
            entry.totalSeconds
        } else {
            entry.durationMinutes.toLong() * 60L
        }
        val groupLabel = when {
            entry.watchedAtMillis >= startOfToday -> "Today"
            entry.watchedAtMillis >= startOfYesterday -> "Yesterday"
            entry.watchedAtMillis >= sevenDaysAgo -> "This Week"
            else -> "Earlier"
        }

        return WatchItemUi(
            entity = entry,
            platform = platform,
            statusLabel = entry.watchStatus().label,
            captureLabel = entry.sourceType().label,
            watchedTimeText = OttMetadataSanitizer.formatDurationSeconds(entry.watchedSeconds),
            totalTimeText = if (effectiveTotalSec > 0L) {
                OttMetadataSanitizer.formatDurationSeconds(effectiveTotalSec)
            } else {
                "--:--"
            },
            loggedDateText = dateFormatter.format(Date(entry.watchedAtMillis)),
            dateGroupLabel = groupLabel,
            sourceAppText = entry.sourceAppName.ifBlank { platform.displayName },
            siteText = entry.siteDomain.ifBlank { platform.domains.firstOrNull().orEmpty() },
            isBrowser = entry.sourceTypeLabel.equals("Browser", ignoreCase = true)
        )
    }

    private fun startOfDayMillis(now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    companion object {
        private const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}
