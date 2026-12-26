package org.reelpeer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.reelpeer.app.data.AppPrefs
import org.reelpeer.app.data.PlayContext
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.StreamItem
import org.reelpeer.app.data.StreamPicker

class StreamPickerTest {
    @Test
    fun normalizeUrlAddsHttpAndTrimsSlash() {
        assertEquals("http://192.168.1.50:8772", AppPrefs.normalizeUrl("192.168.1.50:8772/"))
        assertEquals("https://reelpeer.example.com", AppPrefs.normalizeUrl("https://reelpeer.example.com///"))
        assertEquals("", AppPrefs.normalizeUrl("   "))
    }

    @Test
    fun parseSizesAndFormatTime() {
        assertEquals(1_500_000_000L, StreamPicker.parseSizeBytes("1.5 GB"))
        assertEquals(700_000_000L, StreamPicker.parseSizeBytes("700 MiB"))
        assertEquals("1:05", StreamPicker.formatTime(65.0))
        assertEquals("1:01:05", StreamPicker.formatTime(3665.0))
    }

    @Test
    fun progressKeysMatchServerFormat() {
        assertEquals("movie:tt1234567", StreamPicker.progressKey(PlayContext(type = "movie", id = "tt1234567")))
        assertEquals(
            "series:tt1234567:2:5",
            StreamPicker.progressKey(PlayContext(type = "series", id = "tt1234567", season = 2, episode = 5)),
        )
        assertEquals(
            "anime:kitsu:42:7",
            StreamPicker.progressKey(PlayContext(type = "anime", id = "kitsu:42", ep = 7)),
        )
    }

    @Test
    fun pickBestRespectsPrefsAndAvoidsCamAnd4k() {
        val cam = StreamItem(title = "Movie 2025 HDCAM", hash = "1", seeds = 500, size = "1.2 GB", cam = true)
        val uhd = StreamItem(title = "Movie 2025 2160p WEB", hash = "2", seeds = 100, size = "15 GB", quality = "4K")
        val fhd = StreamItem(title = "Movie 2025 1080p WEB", hash = "3", seeds = 45, size = "2.8 GB", quality = "1080p")
        val hd = StreamItem(title = "Movie 2025 720p WEB", hash = "4", seeds = 80, size = "1.1 GB", quality = "720p")

        val picked = StreamPicker.pickBest(listOf(cam, uhd, fhd, hd), kind = "movie", anime = false, prefs = PlaybackPrefs())
        assertNotNull(picked)
        assertEquals("3", picked!!.hash)

        val picked4k = StreamPicker.pickBest(
            listOf(cam, uhd, fhd),
            kind = "movie",
            anime = false,
            prefs = PlaybackPrefs(quality = "4K", allow4k = true, maxMovieGb = 20.0),
        )
        assertEquals("2", picked4k!!.hash)

        assertNull(StreamPicker.pickBest(listOf(cam), kind = "movie", anime = false, prefs = PlaybackPrefs(avoidCam = true)))
    }

    @Test
    fun animeBaseStripsSeasonSuffix() {
        assertEquals("Frieren", StreamPicker.animeBase("Frieren 2nd Season: Beyond"))
        assertEquals("Demo Show", StreamPicker.animeBase("Demo Show S2"))
    }
}
