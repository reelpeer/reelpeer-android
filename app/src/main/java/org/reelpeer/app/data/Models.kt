package org.reelpeer.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ServerConfig(
    val name: String = "Reelpeer",
    val version: String = "",
    val accent: String = "#2f9bff",
    val features: List<String> = emptyList(),
    val engine: String = "",
    @SerialName("engine_mode") val engineMode: String = "memory",
    val note: String = "",
)

@Serializable
data class Profile(
    val id: String,
    val name: String,
    val role: String = "member",
    val maturity: String = "all",
    @SerialName("has_pin") val hasPin: Boolean = false,
    val avatar: String = "",
)

@Serializable
data class MeResponse(
    val user: Profile? = null,
    @SerialName("has_users") val hasUsers: Boolean = false,
)

@Serializable
data class SessionResponse(
    val user: Profile,
)

@Serializable
data class CatalogItem(
    val type: String = "movie",
    val id: String,
    val name: String,
    val poster: String = "",
    val background: String = "",
    val year: String = "",
    val rating: String = "",
    val blurb: String = "",
    val genres: List<String> = emptyList(),
    val cert: String = "",
    val maturity: String = "",
)

@Serializable
data class Episode(
    val s: Int = 1,
    val e: Int = 1,
    val name: String = "",
    val overview: String = "",
    val released: String = "",
    val abs: Int? = null,
    val imdbS: Int? = null,
    val imdbE: Int? = null,
)

@Serializable
data class Season(
    val season: Int = 1,
    val episodes: List<Episode> = emptyList(),
)

@Serializable
data class TitleMeta(
    val type: String = "movie",
    val id: String,
    val name: String,
    @SerialName("imdb_id") val imdbId: String = "",
    @SerialName("tmdb_id") val tmdbId: Int? = null,
    val poster: String = "",
    val background: String = "",
    val year: String = "",
    val runtime: String = "",
    val rating: String = "",
    val cert: String = "",
    val maturity: String = "",
    val genres: List<String> = emptyList(),
    val description: String = "",
    val cast: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val trailer: String = "",
    val aliases: List<String> = emptyList(),
    val animeType: String = "",
    val seasons: List<Season> = emptyList(),
)

@Serializable
data class StreamItem(
    val title: String,
    val magnet: String = "",
    val hash: String = "",
    val seeds: Int = 0,
    val peers: Int = 0,
    val size: String = "",
    val bytes: Long = 0L,
    val quality: String = "",
    val providers: List<String> = emptyList(),
    val cam: Boolean = false,
    val hevc: Boolean = false,
    val mp4: Boolean = false,
    val exact: Boolean = false,
    val langs: List<String> = emptyList(),
    @SerialName("file_idx") val fileIdx: Int? = null,
    val file: String? = null,
)

@Serializable
data class StreamsResponse(
    val results: List<StreamItem> = emptyList(),
    val failed: List<String> = emptyList(),
    @SerialName("no_sources") val noSources: Boolean = false,
    val message: String = "",
)

@Serializable
data class PlayContext(
    val type: String = "",
    val id: String = "",
    val name: String = "",
    val poster: String = "",
    val background: String = "",
    val label: String = "",
    val season: Int? = null,
    val episode: Int? = null,
    val ep: Int? = null,
)

@Serializable
data class PlayResponse(
    val id: String,
    val file: String = "",
    val url: String = "",
    val hls: String? = null,
    @SerialName("hls_subs") val hlsSubs: String? = null,
    val remux: String? = null,
    val ctx: PlayContext = PlayContext(),
)

@Serializable
data class PrebufferStatus(
    val pct: Int = 0,
    val finished: Boolean = false,
    val error: String? = null,
)

@Serializable
data class NowPlayingItem(
    val id: String,
    val name: String = "",
    val file: String = "",
    val url: String = "",
    val hls: String? = null,
    val remux: String? = null,
    val progress: Double = 0.0,
    val rate: Int = 0,
    val seeds: Int = 0,
    val size: String = "",
    val buffered: String = "",
    val active: Boolean = true,
    val mode: String = "memory",
    val ctx: PlayContext = PlayContext(),
)

@Serializable
data class TorrentFileItem(
    val idx: Int,
    val name: String,
    val path: String = "",
    val size: String = "",
    val bytes: Long = 0L,
)

@Serializable
data class TorrentFilesResponse(
    val id: String,
    val active: Int? = null,
    val files: List<TorrentFileItem> = emptyList(),
)

@Serializable
data class SwitchResponse(
    val matched: Boolean = false,
    val id: String = "",
    val file: String = "",
    val url: String = "",
    val hls: String? = null,
    val remux: String? = null,
    val ctx: PlayContext = PlayContext(),
)

@Serializable
data class NextEpisodeHint(
    val season: Int? = null,
    val episode: Int? = null,
    val ep: Int? = null,
    val abs: Int? = null,
)

@Serializable
data class NextEpisode(
    val label: String = "",
    val short: String = "",
    val ctx: PlayContext = PlayContext(),
    val hint: NextEpisodeHint = NextEpisodeHint(),
)

@Serializable
data class NextEpisodeResponse(
    val next: NextEpisode? = null,
)

@Serializable
data class ProgressItem(
    val key: String = "",
    val pos: Double = 0.0,
    val dur: Double = 0.0,
    val pct: Double = 0.0,
    val watched: Boolean = false,
    val updated: Double = 0.0,
    val ctx: PlayContext = PlayContext(),
    @SerialName("up_next") val upNext: Boolean = false,
)

@Serializable
data class WatchlistItem(
    val key: String = "",
    val type: String = "movie",
    val id: String = "",
    val name: String = "",
    val poster: String = "",
    val year: String = "",
)

@Serializable
data class PlaybackPrefs(
    val quality: String = "1080p",
    @SerialName("allow_4k") val allow4k: Boolean = false,
    @SerialName("max_movie_gb") val maxMovieGb: Double = 8.0,
    @SerialName("max_episode_gb") val maxEpisodeGb: Double = 3.0,
    @SerialName("allow_hevc") val allowHevc: Boolean = true,
    @SerialName("avoid_cam") val avoidCam: Boolean = true,
    @SerialName("min_seeds") val minSeeds: Int = 3,
    @SerialName("prefer_browser") val preferBrowser: Boolean = true,
    val english: Boolean = true,
    @SerialName("anime_groups") val animeGroups: String = "",
)

@Serializable
data class SettingsResponse(
    val prefs: PlaybackPrefs = PlaybackPrefs(),
)

@Serializable
data class ApiErrorBody(
    val error: String = "",
    val auth: Boolean = false,
    @SerialName("need_pin") val needPin: Boolean = false,
)
