package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class OttPlatform(
    val displayName: String,
    val shortBadge: String,
    val packageName: String?,
    val accentColor: Color,
    val domains: List<String>
) {
    NETFLIX(
        displayName = "Netflix",
        shortBadge = "NFX",
        packageName = "com.netflix.mediaclient",
        accentColor = Color(0xFFE50914),
        domains = listOf("netflix.com")
    ),
    YOUTUBE(
        displayName = "YouTube",
        shortBadge = "YT",
        packageName = "com.google.android.youtube",
        accentColor = Color(0xFFFF0033),
        domains = listOf("youtube.com", "youtu.be")
    ),
    PRIME_VIDEO(
        displayName = "Prime Video",
        shortBadge = "PRV",
        packageName = "com.amazon.avod.thirdpartyclient",
        accentColor = Color(0xFF00A8E1),
        domains = listOf("primevideo.com", "amazon.com/gp/video", "watch.amazon")
    ),
    DISNEY_PLUS(
        displayName = "Disney+",
        shortBadge = "D+",
        packageName = "com.disney.disneyplus",
        accentColor = Color(0xFF1D4ED8),
        domains = listOf("disneyplus.com")
    ),
    HOTSTAR(
        displayName = "JioHotstar",
        shortBadge = "JHS",
        packageName = "in.startv.hotstar",
        accentColor = Color(0xFF0EA5E9),
        domains = listOf("hotstar.com")
    ),
    MAX(
        displayName = "Max",
        shortBadge = "MAX",
        packageName = "com.wbd.stream",
        accentColor = Color(0xFF6366F1),
        domains = listOf("max.com", "hbomax.com")
    ),
    HULU(
        displayName = "Hulu",
        shortBadge = "HLU",
        packageName = "com.hulu.plus",
        accentColor = Color(0xFF1CE783),
        domains = listOf("hulu.com")
    ),
    CRUNCHYROLL(
        displayName = "Crunchyroll",
        shortBadge = "CR",
        packageName = "com.crunchyroll.crunchyroid",
        accentColor = Color(0xFFF47521),
        domains = listOf("crunchyroll.com")
    ),
    APPLE_TV(
        displayName = "Apple TV+",
        shortBadge = "ATV",
        packageName = "com.apple.atve.androidtv.appletv",
        accentColor = Color(0xFF94A3B8),
        domains = listOf("tv.apple.com")
    ),
    JIOCINEMA(
        displayName = "JioCinema",
        shortBadge = "JIO",
        packageName = "com.jio.media.ondemand",
        accentColor = Color(0xFFD946EF),
        domains = listOf("jiocinema.com")
    ),
    SONYLIV(
        displayName = "SonyLIV",
        shortBadge = "LIV",
        packageName = "com.sonyliv",
        accentColor = Color(0xFF38BDF8),
        domains = listOf("sonyliv.com")
    ),
    ZEE5(
        displayName = "ZEE5",
        shortBadge = "Z5",
        packageName = "com.graymatrix.did",
        accentColor = Color(0xFFA855F7),
        domains = listOf("zee5.com")
    ),
    PLEX(
        displayName = "Plex",
        shortBadge = "PLX",
        packageName = "com.plexapp.android",
        accentColor = Color(0xFFE5A00D),
        domains = listOf("plex.tv")
    ),
    TWITCH(
        displayName = "Twitch",
        shortBadge = "TW",
        packageName = "tv.twitch.android.app",
        accentColor = Color(0xFF9146FF),
        domains = listOf("twitch.tv")
    ),
    OTHER(
        displayName = "Other OTT",
        shortBadge = "OTT",
        packageName = null,
        accentColor = Color(0xFF64748B),
        domains = emptyList()
    );

    companion object {
        fun fromName(raw: String): OttPlatform {
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.name.equals(normalized, ignoreCase = true) ||
                    it.displayName.equals(normalized, ignoreCase = true)
            } ?: detectFromText(normalized)
        }

        fun fromPackageName(packageName: String?): OttPlatform? {
            if (packageName.isNullOrBlank()) return null
            val pkg = packageName.trim().lowercase()
            return entries.firstOrNull { it.packageName?.equals(pkg, ignoreCase = true) == true }
                ?: when {
                    pkg == "com.hbo.hbonow" || pkg.contains("hbomax") -> MAX
                    pkg.contains("youtube") -> YOUTUBE
                    pkg.contains("netflix") -> NETFLIX
                    pkg.contains("amazon.avod") || pkg.contains("primevideo") -> PRIME_VIDEO
                    pkg.contains("disney") -> DISNEY_PLUS
                    pkg.contains("hotstar") -> HOTSTAR
                    pkg.contains("crunchyroll") -> CRUNCHYROLL
                    pkg.contains("hulu") -> HULU
                    pkg.contains("sonyliv") -> SONYLIV
                    pkg.contains("zee5") || pkg == "com.graymatrix.did" -> ZEE5
                    pkg.contains("jiocinema") || pkg == "com.jio.media.ondemand" -> JIOCINEMA
                    pkg.contains("plex") -> PLEX
                    pkg.contains("twitch") -> TWITCH
                    pkg.contains("appletv") -> APPLE_TV
                    else -> null
                }
        }

        private val browserPackages = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.android.browser",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser",
            "com.opera.browser"
        )

        fun isBrowserPackage(packageName: String?): Boolean =
            !packageName.isNullOrBlank() && packageName.trim().lowercase() in browserPackages

        fun detectFromText(text: String): OttPlatform {
            val lower = text.lowercase()
            return entries.firstOrNull { platform ->
                platform.domains.any { domain -> lower.contains(domain) }
            } ?: when {
                lower.contains("netflix") -> NETFLIX
                lower.contains("youtube") || lower.contains("youtu.be") -> YOUTUBE
                lower.contains("prime video") || lower.contains("amazon video") -> PRIME_VIDEO
                lower.contains("hotstar") -> HOTSTAR
                lower.contains("disney+") || lower.contains("disney plus") -> DISNEY_PLUS
                lower.contains("hbo") || lower.contains("watch on max") -> MAX
                lower.contains("hulu") -> HULU
                lower.contains("crunchyroll") -> CRUNCHYROLL
                lower.contains("apple tv") -> APPLE_TV
                lower.contains("jiocinema") -> JIOCINEMA
                lower.contains("sonyliv") -> SONYLIV
                lower.contains("zee5") -> ZEE5
                lower.contains("plex") -> PLEX
                lower.contains("twitch") -> TWITCH
                else -> OTHER
            }
        }
    }
}

enum class WatchStatus(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PAUSED("Paused");

    companion object {
        fun fromName(raw: String): WatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WATCHING
    }
}

enum class CaptureSource(val label: String) {
    MEDIA_SESSION("Media Session"),
    NOTIFICATION("Notification"),
    ACCESSIBILITY("Accessibility");

    companion object {
        fun fromName(raw: String): CaptureSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIA_SESSION
    }
}
