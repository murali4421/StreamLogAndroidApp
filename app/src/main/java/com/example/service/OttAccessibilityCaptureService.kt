package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.CaptureSource
import com.example.data.model.OttPlatform

class OttAccessibilityCaptureService : AccessibilityService() {

    private var lastScanTimeMillis = 0L
    private var lastScannedSignature = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        OttCaptureCoordinator.setAccessibilityServiceConnected(true)
        OttCaptureCoordinator.refreshPermissionStates(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        OttCaptureCoordinator.setAccessibilityServiceConnected(false)
        OttCaptureCoordinator.refreshPermissionStates(this)
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val knownPlatform = OttPlatform.fromPackageName(pkg)
        val isBrowser = OttPlatform.isBrowserPackage(pkg)
        if (knownPlatform == null && !isBrowser) return

        val now = System.currentTimeMillis()
        if (now - lastScanTimeMillis < 1000L) return
        lastScanTimeMillis = now

        val root = rootInActiveWindow ?: return
        val collectedTexts = mutableListOf<Pair<String, String>>() // viewId -> text
        traverseNodes(root, collectedTexts, depth = 0)
        if (collectedTexts.isEmpty()) return

        val browserUrl = if (isBrowser) extractBrowserUrl(collectedTexts) else ""
        if (browserUrl.isNotBlank()) {
            OttCaptureCoordinator.recordObservedBrowserUrl(browserUrl)
        }

        val extracted = extractPlayerMetadata(collectedTexts, isBrowser) ?: return
        val resolvedPlatform = knownPlatform
            ?: OttPlatform.detectFromText("$browserUrl ${extracted.title}")
        if (isBrowser && resolvedPlatform == OttPlatform.OTHER && extracted.timeDetails == null) {
            return
        }

        val signature = "${resolvedPlatform.name}|${extracted.title}|${extracted.episode}|$browserUrl"
        if (signature == lastScannedSignature && extracted.timeDetails == null) return
        lastScannedSignature = signature

        OttCaptureCoordinator.recordAutoCapture(
            context = this,
            event = CapturedWatchEvent(
                rawTitle = extracted.title,
                rawSubtitle = extracted.episode,
                platform = resolvedPlatform,
                sourcePackage = pkg,
                sourceUrl = browserUrl,
                siteHint = OttMetadataSanitizer.extractHost(browserUrl),
                watchedSeconds = extracted.timeDetails?.watchedSeconds ?: 0L,
                totalSeconds = extracted.timeDetails?.totalSeconds ?: 0L,
                isPlaying = true,
                captureSource = CaptureSource.ACCESSIBILITY,
                notes = if (extracted.timeLabel.isNotBlank()) "Player ${extracted.timeLabel}" else ""
            )
        )
    }

    private fun traverseNodes(
        node: AccessibilityNodeInfo?,
        output: MutableList<Pair<String, String>>,
        depth: Int
    ) {
        if (node == null || depth > 14 || output.size >= 90) return
        val text = node.text?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }

        if (!text.isNullOrBlank()) {
            val viewId = node.viewIdResourceName.orEmpty().lowercase()
            output.add(viewId to text)
        }

        for (i in 0 until node.childCount) {
            traverseNodes(node.getChild(i), output, depth + 1)
        }
    }

    private fun extractBrowserUrl(nodes: List<Pair<String, String>>): String {
        val barCandidate = nodes.firstOrNull { (viewId, text) ->
            (viewId.contains("url_bar") ||
                viewId.contains("location_bar") ||
                viewId.contains("url_view") ||
                viewId.contains("address_bar")) &&
                text.contains(".")
        }?.second

        if (!barCandidate.isNullOrBlank()) {
            val normalized = OttMetadataSanitizer.normalizeUrl(barCandidate)
            if (normalized.isNotBlank()) return normalized
        }

        val directUrl = nodes.map { it.second }.firstOrNull { text ->
            (text.startsWith("http://", true) || text.startsWith("https://", true)) &&
                text.contains(".")
        }
        return directUrl?.let { OttMetadataSanitizer.normalizeUrl(it) }.orEmpty()
    }

    private data class PlayerExtraction(
        val title: String,
        val episode: String,
        val timeDetails: ParsedTimeDetails?,
        val timeLabel: String
    )

    private fun extractPlayerMetadata(
        nodes: List<Pair<String, String>>,
        isBrowser: Boolean
    ): PlayerExtraction? {
        var timeDetails: ParsedTimeDetails? = null
        var timeLabel = ""
        var hasPlayerCue = false

        for ((viewId, text) in nodes) {
            if (viewId.contains("player") ||
                viewId.contains("video") ||
                viewId.contains("seekbar") ||
                viewId.contains("scrubber") ||
                text.equals("Pause", ignoreCase = true) ||
                text.equals("Skip Intro", ignoreCase = true)
            ) {
                hasPlayerCue = true
            }
            if (timeDetails == null) {
                val parsed = OttMetadataSanitizer.parsePlayerTimeDetails(text)
                if (parsed != null) {
                    timeDetails = parsed
                    timeLabel = text
                    hasPlayerCue = true
                }
            }
        }

        val idMatchedTitle = nodes.firstOrNull { (viewId, text) ->
            (viewId.contains("video_title") ||
                viewId.contains("player_title") ||
                viewId.contains("title_text") ||
                viewId.contains("show_title") ||
                viewId.contains("movie_title")) &&
                OttMetadataSanitizer.isValidVideoTitle(text)
        }?.second

        val idMatchedEpisode = nodes.firstOrNull { (viewId, text) ->
            (viewId.contains("episode") || viewId.contains("subtitle")) &&
                text.length in 2..100 &&
                OttMetadataSanitizer.isValidVideoTitle(text)
        }?.second.orEmpty()

        val chosenTitle = idMatchedTitle ?: run {
            if (!hasPlayerCue && isBrowser) return null
            if (!hasPlayerCue) return null
            nodes.filterNot { (viewId, _) ->
                viewId.contains("url_bar") || viewId.contains("location_bar")
            }.map { it.second }
                .firstOrNull { OttMetadataSanitizer.isValidVideoTitle(it) }
        } ?: return null

        val episodeCandidate = idMatchedEpisode.ifBlank {
            nodes.map { it.second }
                .firstOrNull { text ->
                    text != chosenTitle &&
                        Regex("""(?i)\b(S\d{1,2}\s*E\d{1,3}|Season\s*\d+|Episode\s*\d+|Ep\.?\s*\d+)\b""")
                            .containsMatchIn(text)
                }.orEmpty()
        }

        return PlayerExtraction(
            title = chosenTitle,
            episode = episodeCandidate,
            timeDetails = timeDetails,
            timeLabel = timeLabel
        )
    }
}
