package org.reelpeer.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiException(
    val code: Int,
    override val message: String,
    val authRequired: Boolean = false,
    val needPin: Boolean = false,
) : IOException(message)

class ReelpeerApi(private val prefs: AppPrefs) {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val hostKey = "${url.host}:${url.port}"
            for (c in cookies) {
                if (c.name == "rp_user") {
                    if (c.value.isEmpty() || c.expiresAt <= System.currentTimeMillis()) {
                        prefs.setCookie(hostKey, "")
                    } else {
                        prefs.setCookie(hostKey, c.value)
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val hostKey = "${url.host}:${url.port}"
            val v = prefs.getCookie(hostKey)
            if (v.isEmpty()) return emptyList()
            return listOf(
                Cookie.Builder()
                    .name("rp_user")
                    .value(v)
                    .domain(url.host)
                    .path("/")
                    .build()
            )
        }
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val streamClient: OkHttpClient = httpClient.newBuilder()
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val baseUrl: String
        get() = prefs.serverUrl

    fun resolveUrl(urlOrPath: String): String {
        if (urlOrPath.startsWith("http://") || urlOrPath.startsWith("https://")) {
            // Re-anchor to our configured baseUrl if server used a different internal Host
            val base = baseUrl.toHttpUrlOrNull() ?: return urlOrPath
            val parsed = urlOrPath.toHttpUrlOrNull() ?: return urlOrPath
            return parsed.newBuilder()
                .scheme(base.scheme)
                .host(base.host)
                .port(base.port)
                .build()
                .toString()
        }
        return baseUrl + (if (urlOrPath.startsWith("/")) urlOrPath else "/$urlOrPath")
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private suspend inline fun <reified T> get(path: String, overrideBase: String? = null): T =
        withContext(Dispatchers.IO) {
            val root = (overrideBase ?: baseUrl).trimEnd('/')
            if (root.isEmpty()) throw ApiException(0, "No server configured")
            val req = Request.Builder().url(root + path).get().build()
            execute(req)
        }

    private suspend inline fun <reified T> post(path: String, body: JsonObject): T =
        withContext(Dispatchers.IO) {
            val root = baseUrl.trimEnd('/')
            if (root.isEmpty()) throw ApiException(0, "No server configured")
            val req = Request.Builder()
                .url(root + path)
                .post(body.toString().toRequestBody(jsonMedia))
                .build()
            execute(req)
        }

    private inline fun <reified T> execute(req: Request): T {
        try {
            httpClient.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val err = runCatching { json.decodeFromString<ApiErrorBody>(text) }.getOrNull()
                    throw ApiException(
                        code = resp.code,
                        message = err?.error?.ifBlank { null } ?: resp.message.ifBlank { "HTTP ${resp.code}" },
                        authRequired = err?.auth == true || resp.code == 401,
                        needPin = err?.needPin == true,
                    )
                }
                return json.decodeFromString(text)
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(0, e.message ?: "Can't reach the Reelpeer server")
        }
    }

    // ---- Server & Profiles ----

    suspend fun getConfig(overrideBase: String? = null): ServerConfig =
        get("/api/config", overrideBase)

    suspend fun getMe(): MeResponse = get("/api/me")

    suspend fun getProfiles(): List<Profile> = get("/api/profiles")

    suspend fun selectProfile(id: String, pin: String? = null): Profile {
        val body = buildJsonObject {
            put("id", id)
            if (!pin.isNullOrBlank()) put("pin", pin)
        }
        return post<SessionResponse>("/api/session", body).user
    }

    suspend fun createFirstProfile(name: String): Profile {
        val body = buildJsonObject {
            put("name", name)
            put("role", "admin")
        }
        return post("/api/users", body)
    }

    // ---- Catalogue & Search ----

    suspend fun getOptions(): Map<String, Map<String, List<String>>> = get("/api/options")

    suspend fun getCatalog(
        type: String,
        cat: String = "top",
        genre: String = "",
        skip: Int = 0,
        search: String = "",
    ): List<CatalogItem> {
        val q = buildString {
            append("/api/catalog?type=").append(enc(type))
            append("&cat=").append(enc(cat))
            if (genre.isNotEmpty()) append("&genre=").append(enc(genre))
            if (skip > 0) append("&skip=").append(skip)
            if (search.isNotEmpty()) append("&search=").append(enc(search))
        }
        return get(q)
    }

    suspend fun getMeta(type: String, id: String): TitleMeta =
        get("/api/meta?type=${enc(type)}&id=${enc(id)}")

    suspend fun searchStreams(q: String): List<StreamItem> =
        get("/api/search?q=${enc(q)}")

    suspend fun getStreams(
        type: String,
        id: String,
        q: String,
        season: Int? = null,
        episode: Int? = null,
    ): StreamsResponse {
        val sb = StringBuilder("/api/streams?type=${enc(type)}&id=${enc(id)}&q=${enc(q)}")
        if (season != null) sb.append("&season=").append(season)
        if (episode != null) sb.append("&episode=").append(episode)
        return get(sb.toString())
    }

    // ---- Playback, Prebuffer, Packs, Progress ----

    suspend fun play(
        magnet: String,
        hint: NextEpisodeHint? = null,
        fileIdx: Int? = null,
        fileName: String? = null,
        ctx: PlayContext? = null,
    ): PlayResponse {
        val body = buildJsonObject {
            put("magnet", magnet)
            hint?.season?.let { put("season", it) }
            hint?.episode?.let { put("episode", it) }
            hint?.ep?.let { put("ep", it) }
            hint?.abs?.let { put("abs", it) }
            if (fileIdx != null) put("file_idx", fileIdx)
            if (!fileName.isNullOrBlank()) put("file", fileName)
            if (ctx != null) put("ctx", json.encodeToJsonElement(ctx))
        }
        return post("/api/play", body)
    }

    suspend fun startPrebuffer(id: String): PrebufferStatus =
        post("/api/prebuffer", buildJsonObject { put("id", id) })

    suspend fun prebufferStatus(id: String): PrebufferStatus =
        get("/api/prebuffer?id=${enc(id)}")

    suspend fun getNowPlaying(): List<NowPlayingItem> = get("/api/now")

    suspend fun stopStream(id: String) {
        post<JsonObject>("/api/stop", buildJsonObject { put("id", id) })
    }

    suspend fun getFiles(id: String): TorrentFilesResponse =
        get("/api/files?id=${enc(id)}")

    suspend fun switchFile(
        id: String,
        idx: Int? = null,
        hint: NextEpisodeHint? = null,
        ctx: PlayContext? = null,
    ): SwitchResponse {
        val body = buildJsonObject {
            put("id", id)
            if (idx != null) put("idx", idx)
            if (hint != null) put("hint", json.encodeToJsonElement(hint))
            if (ctx != null) put("ctx", json.encodeToJsonElement(ctx))
        }
        return post("/api/switch", body)
    }

    suspend fun getNextEpisode(
        type: String,
        id: String,
        season: Int? = null,
        episode: Int? = null,
        ep: Int? = null,
    ): NextEpisode? {
        val sb = StringBuilder("/api/next?type=${enc(type)}&id=${enc(id)}")
        if (season != null) sb.append("&season=").append(season)
        if (episode != null) sb.append("&episode=").append(episode)
        if (ep != null) sb.append("&ep=").append(ep)
        return get<NextEpisodeResponse>(sb.toString()).next
    }

    // ---- Personal state ----

    suspend fun getUpNext(): List<ProgressItem> = get("/api/upnext")

    suspend fun getProgress(): List<ProgressItem> = get("/api/progress")

    suspend fun saveProgress(ctx: PlayContext, posSec: Double, durSec: Double): ProgressItem {
        val body = buildJsonObject {
            put("ctx", json.encodeToJsonElement(ctx))
            put("pos", posSec)
            put("dur", durSec)
        }
        return post("/api/progress", body)
    }

    suspend fun getWatchlist(): List<WatchlistItem> = get("/api/watchlist")

    suspend fun setWatchlist(item: CatalogItem, on: Boolean): List<WatchlistItem> {
        val body = buildJsonObject {
            put("item", buildJsonObject {
                put("type", item.type)
                put("id", item.id)
                put("name", item.name)
                put("poster", item.poster)
                put("year", item.year)
            })
            put("on", on)
        }
        return post("/api/watchlist", body)
    }

    suspend fun getRecent(): List<String> = get("/api/recent")

    suspend fun setRecent(items: List<String>): List<String> {
        val arr = kotlinx.serialization.json.JsonArray(items.map { JsonPrimitive(it) })
        return post("/api/recent", buildJsonObject { put("items", arr) })
    }

    suspend fun getSettings(): SettingsResponse = get("/api/settings")

    suspend fun savePrefs(prefsObj: PlaybackPrefs): SettingsResponse {
        val elem = json.encodeToJsonElement(prefsObj) as JsonObject
        return post("/api/prefs", elem)
    }
}
