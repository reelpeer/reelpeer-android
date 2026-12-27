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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private data class CacheEntry<T>(val value: T, val storedAtMs: Long) {
    fun isFresh(ttlMs: Long): Boolean = System.currentTimeMillis() - storedAtMs < ttlMs
}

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

    private val cacheTtlMs = 5L * 60L * 1000L
    private val catalogCache = ConcurrentHashMap<String, CacheEntry<List<CatalogItem>>>()
    private val metaCache = ConcurrentHashMap<String, CacheEntry<TitleMeta>>()
    @Volatile private var optionsCache: CacheEntry<Map<String, Map<String, List<String>>>>? = null
    @Volatile private var upNextCache: List<ProgressItem>? = null
    @Volatile private var watchlistCache: List<WatchlistItem>? = null
    @Volatile private var recentCache: List<String>? = null

    private fun catalogKey(type: String, cat: String, genre: String, skip: Int, search: String): String =
        "$type|$cat|$genre|$skip|$search"

    fun clearCache() {
        catalogCache.clear()
        metaCache.clear()
        optionsCache = null
        upNextCache = null
        watchlistCache = null
        recentCache = null
    }

    fun peekCatalog(
        type: String,
        cat: String = "top",
        genre: String = "",
        skip: Int = 0,
        search: String = "",
    ): List<CatalogItem>? =
        catalogCache[catalogKey(type, cat, genre, skip, search)]
            ?.takeIf { it.isFresh(cacheTtlMs) }
            ?.value

    fun peekMeta(type: String, id: String): TitleMeta? =
        metaCache["$type:$id"]?.takeIf { it.isFresh(cacheTtlMs) }?.value

    fun peekOptions(): Map<String, Map<String, List<String>>>? =
        optionsCache?.takeIf { it.isFresh(cacheTtlMs) }?.value

    fun peekUpNext(): List<ProgressItem>? = upNextCache

    fun peekWatchlist(): List<WatchlistItem>? = watchlistCache

    fun peekRecent(): List<String>? = recentCache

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
        val user = post<SessionResponse>("/api/session", body).user
        clearCache()
        return user
    }

    suspend fun createFirstProfile(name: String): Profile {
        val body = buildJsonObject {
            put("name", name)
            put("role", "admin")
        }
        val user = post<Profile>("/api/users", body)
        clearCache()
        return user
    }

    suspend fun updateMyAvatar(avatar: String): Profile =
        post("/api/me/avatar", buildJsonObject { put("avatar", avatar) })

    // ---- Catalogue & Search ----

    suspend fun getOptions(force: Boolean = false): Map<String, Map<String, List<String>>> {
        if (!force) {
            peekOptions()?.let { return it }
        }
        val got = get<Map<String, Map<String, List<String>>>>("/api/options")
        optionsCache = CacheEntry(got, System.currentTimeMillis())
        return got
    }

    suspend fun getCatalog(
        type: String,
        cat: String = "top",
        genre: String = "",
        skip: Int = 0,
        search: String = "",
        force: Boolean = false,
    ): List<CatalogItem> {
        val key = catalogKey(type, cat, genre, skip, search)
        if (!force && search.isEmpty()) {
            catalogCache[key]?.takeIf { it.isFresh(cacheTtlMs) }?.let { return it.value }
        }
        val q = buildString {
            append("/api/catalog?type=").append(enc(type))
            append("&cat=").append(enc(cat))
            if (genre.isNotEmpty()) append("&genre=").append(enc(genre))
            if (skip > 0) append("&skip=").append(skip)
            if (search.isNotEmpty()) append("&search=").append(enc(search))
        }
        val got = get<List<CatalogItem>>(q)
        if (search.isEmpty()) {
            catalogCache[key] = CacheEntry(got, System.currentTimeMillis())
        }
        return got
    }

    suspend fun getMeta(type: String, id: String, force: Boolean = false): TitleMeta {
        val key = "$type:$id"
        if (!force) {
            metaCache[key]?.takeIf { it.isFresh(cacheTtlMs) }?.let { return it.value }
        }
        val got = get<TitleMeta>("/api/meta?type=${enc(type)}&id=${enc(id)}")
        metaCache[key] = CacheEntry(got, System.currentTimeMillis())
        return got
    }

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

    suspend fun getUpNext(): List<ProgressItem> {
        val got = get<List<ProgressItem>>("/api/upnext")
        upNextCache = got
        return got
    }

    suspend fun getProgress(): List<ProgressItem> = get("/api/progress")

    suspend fun saveProgress(ctx: PlayContext, posSec: Double, durSec: Double): ProgressItem {
        val body = buildJsonObject {
            put("ctx", json.encodeToJsonElement(ctx))
            put("pos", posSec)
            put("dur", durSec)
        }
        return post("/api/progress", body)
    }

    suspend fun getWatchlist(): List<WatchlistItem> {
        val got = get<List<WatchlistItem>>("/api/watchlist")
        watchlistCache = got
        return got
    }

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
        val got = post<List<WatchlistItem>>("/api/watchlist", body)
        watchlistCache = got
        return got
    }

    suspend fun getRecent(): List<String> {
        val got = get<List<String>>("/api/recent")
        recentCache = got
        return got
    }

    suspend fun setRecent(items: List<String>): List<String> {
        val arr = kotlinx.serialization.json.JsonArray(items.map { JsonPrimitive(it) })
        val got = post<List<String>>("/api/recent", buildJsonObject { put("items", arr) })
        recentCache = got
        return got
    }

    suspend fun getSettings(): SettingsResponse = get("/api/settings")

    suspend fun savePrefs(prefsObj: PlaybackPrefs): SettingsResponse {
        val elem = json.encodeToJsonElement(prefsObj) as JsonObject
        return post("/api/prefs", elem)
    }
}
