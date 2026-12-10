package com.example

import com.example.data.model.OttPlatform
import com.example.service.OttMetadataSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ParserUnitTest {

    @Test
    fun fromPackageName_mapsMajorOttApps() {
        assertEquals(OttPlatform.NETFLIX, OttPlatform.fromPackageName("com.netflix.mediaclient"))
        assertEquals(OttPlatform.YOUTUBE, OttPlatform.fromPackageName("com.google.android.youtube"))
        assertEquals(OttPlatform.PRIME_VIDEO, OttPlatform.fromPackageName("com.amazon.avod.thirdpartyclient"))
        assertEquals(OttPlatform.HOTSTAR, OttPlatform.fromPackageName("in.startv.hotstar"))
        assertTrue(OttPlatform.isBrowserPackage("com.android.chrome"))
        assertNull(OttPlatform.fromPackageName("com.android.settings"))
    }

    @Test
    fun cleanTitleAndEpisode_extractsSeasonAndEpisode() {
        val (title, episode) = OttMetadataSanitizer.cleanTitleAndEpisode(
            rawTitle = "Stranger Things S04E09",
            rawSubtitle = ""
        )
        assertEquals("Stranger Things", title)
        assertEquals("S04 · E09", episode)
    }

    @Test
    fun parsePlayerTimeDetails_extractsWatchedAndTotalSeconds() {
        val parsed = OttMetadataSanitizer.parsePlayerTimeDetails("22:30 / 45:00")
        assertEquals(1350L, parsed?.watchedSeconds)
        assertEquals(2700L, parsed?.totalSeconds)
        assertEquals(50, parsed?.progressPercent)
        assertEquals("22:30", OttMetadataSanitizer.formatDurationSeconds(1350L))
    }

    @Test
    fun extractHostAndYoutubeThumbnail_extractsSiteAndThumb() {
        val url = OttMetadataSanitizer.normalizeUrl("m.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals("https://m.youtube.com/watch?v=dQw4w9WgXcQ", url)
        assertEquals("m.youtube.com", OttMetadataSanitizer.extractHost(url))
        assertEquals(
            "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            OttMetadataSanitizer.deriveYoutubeThumbnail(url)
        )
    }

    @Test
    fun isValidVideoTitle_rejectsUiControlsAndTimecodes() {
        assertFalse(OttMetadataSanitizer.isValidVideoTitle("Skip Intro"))
        assertFalse(OttMetadataSanitizer.isValidVideoTitle("12:34 / 45:00"))
        assertTrue(OttMetadataSanitizer.isValidVideoTitle("The Bear"))
    }
}
