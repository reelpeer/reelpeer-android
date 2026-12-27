package org.reelpeer.app

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.reelpeer.app.data.AppPrefs
import org.reelpeer.app.data.PlayContext
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.Profile
import org.reelpeer.app.data.StreamItem
import org.reelpeer.app.data.StreamPicker
import org.reelpeer.app.tv.TvWatchNext
import org.reelpeer.app.ui.AVATAR_MAP
import org.reelpeer.app.ui.AVATAR_PRESETS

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
    fun pickBestPrefersTarget1080pOverHighSeed720pMp4() {
        val fhdMkv = StreamItem(title = "Movie 2025 1080p WEB-DL", hash = "fhd", seeds = 20, size = "2.5 GB", quality = "1080p", mp4 = false)
        val hdMp4 = StreamItem(title = "Movie 2025 720p WEB-DL MP4", hash = "hd", seeds = 200, size = "1.1 GB", quality = "720p", mp4 = true)
        val picked = StreamPicker.pickBest(listOf(hdMp4, fhdMkv), kind = "movie", anime = false, prefs = PlaybackPrefs(quality = "1080p", preferBrowser = true))
        assertEquals("fhd", picked?.hash)

        // Still falls back to healthy 720p when 1080p has 0 seeds
        val deadFhd = fhdMkv.copy(seeds = 0)
        val fallback = StreamPicker.pickBest(listOf(hdMp4, deadFhd), kind = "movie", anime = false, prefs = PlaybackPrefs(quality = "1080p", minSeeds = 1))
        assertEquals("hd", fallback?.hash)
    }

    @Test
    fun animeBaseStripsSeasonSuffix() {
        assertEquals("Frieren", StreamPicker.animeBase("Frieren 2nd Season: Beyond"))
        assertEquals("Demo Show", StreamPicker.animeBase("Demo Show S2"))
    }

    @Test
    fun profileAvatarDeserializesAndPresetsAreUnique() {
        val json = Json { ignoreUnknownKeys = true }
        val withAv = json.decodeFromString<Profile>("""{"id":"u1","name":"Alice","role":"admin","avatar":"fox"}""")
        assertEquals("fox", withAv.avatar)
        val withoutAv = json.decodeFromString<Profile>("""{"id":"u2","name":"Bob"}""")
        assertEquals("", withoutAv.avatar)
        assertEquals(17, AVATAR_PRESETS.size)
        assertEquals(17, AVATAR_MAP.size)
        assertNotNull(AVATAR_MAP["fox"])
        assertNotNull(AVATAR_MAP[""])
    }

    @Test
    fun tvWatchNextDeepLinkRoundTrip() {
        val movieUrl = TvWatchNext.buildDeepLink("movie", "tt0133093")
        assertEquals("reelpeer://title/movie/tt0133093", movieUrl)
        val parsedMovie = TvWatchNext.parseDeepLink(movieUrl)
        assertNotNull(parsedMovie)
        assertEquals("movie", parsedMovie!!.type)
        assertEquals("tt0133093", parsedMovie.id)
        assertNull(parsedMovie.season)

        val epUrl = TvWatchNext.buildDeepLink("series", "tt0903747", 2, 5)
        val parsedEp = TvWatchNext.parseDeepLink(epUrl)
        assertNotNull(parsedEp)
        assertEquals(2, parsedEp!!.season)
        assertEquals(5, parsedEp.episode)

        val animeUrl = TvWatchNext.buildDeepLink("anime", "kitsu:42", 7, null)
        val parsedAnime = TvWatchNext.parseDeepLink(animeUrl)
        assertNotNull(parsedAnime)
        assertEquals("anime", parsedAnime!!.type)
        assertEquals("kitsu:42", parsedAnime.id)
        assertEquals(7, parsedAnime.season)

        assertNull(TvWatchNext.parseDeepLink("https://example.com/title/movie/tt1"))
        assertNull(TvWatchNext.parseDeepLink("reelpeer://title/bogus/tt1"))
    }
}
