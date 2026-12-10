package com.example.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager
import com.example.data.local.StreamLogDatabase
import com.example.data.local.WatchEntryEntity
import com.example.data.model.CaptureSource
import com.example.data.model.OttPlatform
import com.example.data.model.WatchStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

data class CapturedWatchEvent(
    val rawTitle: String,
    val rawSubtitle: String = "",
    val platform: OttPlatform,
    val sourcePackage: String,
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val siteHint: String = "",
    val watchedSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val isPlaying: Boolean = true,
    val captureSource: CaptureSource,
    val notes: String = ""
)

data class CaptureEngineStatus(
    val isNotificationServiceConnected: Boolean = false,
    val isAccessibilityServiceConnected: Boolean = false,
    val isNotificationPermissionEnabled: Boolean = false,
    val isAccessibilityPermissionEnabled: Boolean = false,
    val lastCapturedTitle: String? = null,
    val lastCapturedPlatform: OttPlatform? = null,
    val lastCapturedAtMillis: Long? = null
)

data class ParsedTimeDetails(
    val watchedSeconds: Long,
    val totalSeconds: Long,
    val durationMinutes: Int,
    val progressPercent: Int
)

object OttMetadataSanitizer {

    private val seasonEpisodeRegex = Regex(
        """(?i)\b(?:S(\d{1,2})[\s:._-]*E(?:P)?(\d{1,3})|Season\s*(\d{1,2})\s*[,:\-·]?\s*(?:Episode|Ep\.?)\s*(\d{1,3})|(?:Episode|Ep\.?)\s*(\d{1,3}))\b"""
    )

    private val blockedUiLabels = setOf(
        "play", "pause", "stop", "skip intro", "skip recap", "next episode", "watch credits",
        "subtitles", "audio", "episodes", "more like this", "home", "search", "downloads",
        "my list", "coming soon", "new & hot", "settings", "back", "close", "cast", "share",
        "like", "dislike", "subscribe", "subscribed", "comments", "live", "shorts",
        "downloading", "download complete", "buffering", "loading", "upgrade", "sign in",
        "netflix", "youtube", "prime video", "disney+", "jiohotstar", "hotstar", "max",
        "hulu", "crunchyroll", "apple tv+", "jiocinema", "sonyliv", "zee5", "plex", "twitch",
        "chrome", "new tab", "tabs"
    )

    private val durationPairRegex = Regex(
        """(?:(\d{1,2}):)?(\d{1,2}):(\d{2})\s*/\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})"""
    )

    private val youtubeIdRegex = Regex(
        """(?:youtube\.com/(?:watch\?(?:.*&)?v=|shorts/|embed/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})"""
    )

    fun isValidVideoTitle(candidate: String): Boolean {
        val trimmed = candidate.trim()
        if (trimmed.length < 2 || trimmed.length > 180) return false
        val lower = trimmed.lowercase()
        if (lower in blockedUiLabels) return false
        if (lower.startsWith("downloading ") || lower.startsWith("cast to ")) return false
        if (lower.startsWith("http://") || lower.startsWith("https://")) return false
        if (Regex("""^\d{1,2}:\d{2}(:\d{2})?(\s*/\s*\d{1,2}:\d{2}(:\d{2})?)?$""").matches(trimmed)) {
            return false
        }
        return trimmed.any { it.isLetterOrDigit() }
    }

    fun cleanTitleAndEpisode(rawTitle: String, rawSubtitle: String): Pair<String, String> {
        val cleanedRaw = rawTitle
            .replace(Regex("""(?i)\s*[-|–—]\s*YouTube$"""), "")
            .trim()
        val combined = "$cleanedRaw $rawSubtitle".trim()
        val match = seasonEpisodeRegex.find(combined)
        val formattedEpisode = formatEpisodeMatch(match)

        var title = cleanedRaw
        if (match != null && title.contains(match.value)) {
            title = title.replace(match.value, "").trim(' ', '-', ':', '|', '·')
        }
        val subtitle = if (formattedEpisode.isNotBlank()) {
            formattedEpisode
        } else {
            rawSubtitle.trim().take(80)
        }
        return title.ifBlank { cleanedRaw } to subtitle
    }

    fun parsePlayerTimeDetails(text: String): ParsedTimeDetails? {
        val match = durationPairRegex.find(text) ?: return null
        val curH = match.groupValues[1].toLongOrNull() ?: 0L
        val curM = match.groupValues[2].toLongOrNull() ?: 0L
        val curS = match.groupValues[3].toLongOrNull() ?: 0L
        val totH = match.groupValues[4].toLongOrNull() ?: 0L
        val totM = match.groupValues[5].toLongOrNull() ?: 0L
        val totS = match.groupValues[6].toLongOrNull() ?: 0L

        val watchedSeconds = curH * 3600L + curM * 60L + curS
        val totalSeconds = totH * 3600L + totM * 60L + totS
        if (totalSeconds <= 0L) return null

        val durationMinutes = max(1, ((totalSeconds + 30L) / 60L).toInt())
        val progressPercent = ((watchedSeconds.toDouble() / totalSeconds.toDouble()) * 100.0)
            .toInt()
            .coerceIn(1, 100)
        return ParsedTimeDetails(
            watchedSeconds = watchedSeconds,
            totalSeconds = totalSeconds,
            durationMinutes = durationMinutes,
            progressPercent = progressPercent
        )
    }

    fun parsePlayerTimePair(text: String): Pair<Int, Int>? {
        val details = parsePlayerTimeDetails(text) ?: return null
        return details.durationMinutes to details.progressPercent
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> ""
        }
    }

    fun extractHost(urlOrHint: String): String {
        val normalized = normalizeUrl(urlOrHint)
        if (normalized.isNotBlank()) {
            val host = Uri.parse(normalized).host
            if (!host.isNullOrBlank()) {
                return host.removePrefix("www.")
            }
        }
        val cleaned = urlOrHint.trim().lowercase()
        return if (cleaned.contains(".") && !cleaned.contains(" ")) {
            cleaned.substringBefore("/").removePrefix("www.")
        } else {
            ""
        }
    }

    fun deriveYoutubeThumbnail(url: String): String {
        val match = youtubeIdRegex.find(url) ?: return ""
        val videoId = match.groupValues.getOrNull(1).orEmpty()
        return if (videoId.isNotBlank()) {
            "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
        } else {
            ""
        }
    }

    fun formatDurationSeconds(seconds: Long): String {
        if (seconds <= 0L) return "00:00"
        val hrs = seconds / 3600L
        val mins = (seconds % 3600L) / 60L
        val secs = seconds % 60L
        return if (hrs > 0L) {
            String.format("%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    private fun formatEpisodeMatch(match: MatchResult?): String {
        if (match == null) return ""
        val s1 = match.groupValues.getOrNull(1).orEmpty()
        val e1 = match.groupValues.getOrNull(2).orEmpty()
        val s2 = match.groupValues.getOrNull(3).orEmpty()
        val e2 = match.groupValues.getOrNull(4).orEmpty()
        val eOnly = match.groupValues.getOrNull(5).orEmpty()
        return when {
            s1.isNotEmpty() && e1.isNotEmpty() -> "S${s1.padStart(2, '0')} · E${e1.padStart(2, '0')}"
            s2.isNotEmpty() && e2.isNotEmpty() -> "S${s2.padStart(2, '0')} · E${e2.padStart(2, '0')}"
            eOnly.isNotEmpty() -> "Ep. $eOnly"
            else -> match.value.trim()
        }
    }
}

object OttCaptureCoordinator {

    private const val SESSION_MERGE_WINDOW_MS = 4 * 60 * 60 * 1000L
    private const val MIN_REDUNDANT_WRITE_INTERVAL_MS = 4_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appLabelCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val _status = MutableStateFlow(CaptureEngineStatus())
    val status: StateFlow<CaptureEngineStatus> = _status.asStateFlow()

    @Volatile
    private var lastKnownBrowserUrl: Pair<String, Long>? = null

    fun recordObservedBrowserUrl(url: String) {
        val normalized = OttMetadataSanitizer.normalizeUrl(url)
        if (normalized.isNotBlank()) {
            lastKnownBrowserUrl = normalized to System.currentTimeMillis()
        }
    }

    fun saveThumbnailBitmap(context: Context, key: String, bitmap: Bitmap?): String {
        if (bitmap == null || bitmap.isRecycled) return ""
        return try {
            val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            val safeName = "thumb_${key.hashCode().toUInt()}.jpg"
            val file = File(dir, safeName)
            if (!file.exists() || file.length() == 0L) {
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            }
            Uri.fromFile(file).toString()
        } catch (_: Exception) {
            ""
        }
    }

    fun refreshPermissionStates(context: Context) {
        val notifEnabled = ServicePermissionHelper.isNotificationListenerEnabled(context)
        val accessEnabled = ServicePermissionHelper.isAccessibilityServiceEnabled(context)
        _status.update {
            it.copy(
                isNotificationPermissionEnabled = notifEnabled,
                isAccessibilityPermissionEnabled = accessEnabled
            )
        }
    }

    fun setNotificationServiceConnected(connected: Boolean) {
        _status.update { it.copy(isNotificationServiceConnected = connected) }
    }

    fun setAccessibilityServiceConnected(connected: Boolean) {
        _status.update { it.copy(isAccessibilityServiceConnected = connected) }
    }

    fun recordAutoCapture(context: Context, event: CapturedWatchEvent) {
        val (cleanTitle, episodeInfo) = OttMetadataSanitizer.cleanTitleAndEpisode(
            event.rawTitle,
            event.rawSubtitle
        )
        if (!OttMetadataSanitizer.isValidVideoTitle(cleanTitle)) return

        val now = System.currentTimeMillis()
        val isBrowser = OttPlatform.isBrowserPackage(event.sourcePackage)

        // Attach recent browser URL if event came from a browser MediaSession without direct URI
        val recentBrowserUrl = lastKnownBrowserUrl?.let { (url, ts) ->
            if (isBrowser && (now - ts) < 60_000L) url else ""
        }.orEmpty()
        val resolvedUrl = event.sourceUrl.ifBlank { recentBrowserUrl }

        val resolvedSite = OttMetadataSanitizer.extractHost(resolvedUrl)
            .ifBlank { OttMetadataSanitizer.extractHost(event.siteHint) }
            .ifBlank { event.platform.domains.firstOrNull().orEmpty() }

        val resolvedPlatform = if (event.platform == OttPlatform.OTHER && resolvedSite.isNotBlank()) {
            OttPlatform.detectFromText("$resolvedSite $resolvedUrl $cleanTitle")
        } else {
            event.platform
        }

        val resolvedThumb = event.thumbnailUrl.ifBlank {
            OttMetadataSanitizer.deriveYoutubeThumbnail(resolvedUrl)
        }

        val resolvedAppName = resolveAppLabel(context, event.sourcePackage)
            .ifBlank { resolvedPlatform.displayName }

        val durationMinutes = if (event.totalSeconds > 0L) {
            max(1, ((event.totalSeconds + 30L) / 60L).toInt())
        } else {
            0
        }
        val progressPercent = if (event.totalSeconds > 0L && event.watchedSeconds > 0L) {
            ((event.watchedSeconds.toDouble() / event.totalSeconds.toDouble()) * 100.0)
                .toInt()
                .coerceIn(1, 100)
        } else {
            0
        }

        _status.update {
            it.copy(
                lastCapturedTitle = cleanTitle,
                lastCapturedPlatform = resolvedPlatform,
                lastCapturedAtMillis = now
            )
        }

        val appContext = context.applicationContext
        scope.launch {
            val dao = StreamLogDatabase.getInstance(appContext).watchEntryDao()
            val existing = dao.findLatestMatch(cleanTitle, resolvedPlatform.name)
            val resolvedStatus = when {
                progressPercent >= 92 -> WatchStatus.COMPLETED
                event.isPlaying -> WatchStatus.WATCHING
                else -> WatchStatus.PAUSED
            }

            if (existing != null && (now - existing.watchedAtMillis) < SESSION_MERGE_WINDOW_MS) {
                val mergedWatched = max(existing.watchedSeconds, event.watchedSeconds)
                val mergedTotal = max(existing.totalSeconds, event.totalSeconds)
                val mergedUrl = resolvedUrl.ifBlank { existing.sourceUrl }
                val mergedThumb = resolvedThumb.ifBlank { existing.thumbnailUrl }
                val mergedEpisode = episodeInfo.ifBlank { existing.episodeInfo }
                val mergedStatusName = if (
                    (mergedTotal > 0L && ((mergedWatched.toDouble() / mergedTotal.toDouble()) * 100.0) >= 92.0)
                ) {
                    WatchStatus.COMPLETED.name
                } else {
                    resolvedStatus.name
                }

                // Skip redundant SQLite write if nothing meaningful changed within throttle window
                val unchanged = (now - existing.watchedAtMillis) < MIN_REDUNDANT_WRITE_INTERVAL_MS &&
                    mergedWatched == existing.watchedSeconds &&
                    mergedTotal == existing.totalSeconds &&
                    mergedUrl == existing.sourceUrl &&
                    mergedThumb == existing.thumbnailUrl &&
                    mergedEpisode == existing.episodeInfo &&
                    mergedStatusName == existing.status
                if (unchanged) return@launch

                val mergedProgress = if (mergedTotal > 0L && mergedWatched > 0L) {
                    ((mergedWatched.toDouble() / mergedTotal.toDouble()) * 100.0).toInt().coerceIn(1, 100)
                } else {
                    max(existing.progressPercent, progressPercent)
                }
                val mergedDurationMin = if (mergedTotal > 0L) {
                    max(1, ((mergedTotal + 30L) / 60L).toInt())
                } else {
                    max(existing.durationMinutes, durationMinutes)
                }
                dao.updateEntry(
                    existing.copy(
                        episodeInfo = mergedEpisode,
                        sourceUrl = mergedUrl,
                        thumbnailUrl = mergedThumb,
                        sourcePackage = event.sourcePackage.ifBlank { existing.sourcePackage },
                        sourceAppName = resolvedAppName.ifBlank { existing.sourceAppName },
                        sourceTypeLabel = if (isBrowser) "Browser" else existing.sourceTypeLabel.ifBlank { "App" },
                        siteDomain = resolvedSite.ifBlank { existing.siteDomain },
                        watchedSeconds = mergedWatched,
                        totalSeconds = mergedTotal,
                        durationMinutes = mergedDurationMin,
                        progressPercent = mergedProgress,
                        status = mergedStatusName,
                        captureSource = event.captureSource.name,
                        notes = event.notes.ifBlank { existing.notes },
                        watchedAtMillis = now
                    )
                )
            } else {
                dao.insertEntry(
                    WatchEntryEntity(
                        title = cleanTitle,
                        platform = resolvedPlatform.name,
                        episodeInfo = episodeInfo,
                        sourceUrl = resolvedUrl,
                        thumbnailUrl = resolvedThumb,
                        sourcePackage = event.sourcePackage,
                        sourceAppName = resolvedAppName,
                        sourceTypeLabel = if (isBrowser) "Browser" else "App",
                        siteDomain = resolvedSite,
                        watchedSeconds = event.watchedSeconds,
                        totalSeconds = event.totalSeconds,
                        durationMinutes = durationMinutes,
                        progressPercent = progressPercent,
                        status = resolvedStatus.name,
                        captureSource = event.captureSource.name,
                        notes = event.notes,
                        watchedAtMillis = now
                    )
                )
            }
        }
    }

    private fun resolveAppLabel(context: Context, packageName: String): String {
        if (packageName.isBlank()) return ""
        appLabelCache[packageName]?.let { return it }
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString().also { label ->
                appLabelCache[packageName] = label
            }
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        } catch (_: Exception) {
            ""
        }
    }
}

object ServicePermissionHelper {

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val target = ComponentName(context, OttMediaNotificationListenerService::class.java)
            .flattenToString()
        return flat.split(":").any { component ->
            component.equals(target, ignoreCase = true) ||
                ComponentName.unflattenFromString(component) ==
                ComponentName(context, OttMediaNotificationListenerService::class.java)
        }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabledServices = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .orEmpty()
        val expectedId = "${context.packageName}/${OttAccessibilityCaptureService::class.java.name}"
        val shortId = "${context.packageName}/.service.OttAccessibilityCaptureService"
        if (enabledServices.any {
                it.id.equals(expectedId, ignoreCase = true) ||
                    it.id.equals(shortId, ignoreCase = true) ||
                    it.resolveInfo?.serviceInfo?.name == OttAccessibilityCaptureService::class.java.name
            }
        ) {
            return true
        }

        val settingValue = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(settingValue)
        while (splitter.hasNext()) {
            val component = splitter.next()
            if (component.equals(expectedId, ignoreCase = true) ||
                component.equals(shortId, ignoreCase = true)
            ) {
                return true
            }
        }
        return false
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
