package org.reelpeer.app.tv

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.reelpeer.app.data.ProgressItem
import java.net.URLDecoder
import java.net.URLEncoder

data class TitleDeepLink(
    val type: String,
    val id: String,
    val season: Int? = null,
    val episode: Int? = null,
)

object TvWatchNext {
    private const val ID_PREFIX = "reelpeer:"

    fun buildDeepLink(type: String, id: String, season: Int? = null, episode: Int? = null): String {
        val encType = URLEncoder.encode(type, "UTF-8")
        val encId = URLEncoder.encode(id, "UTF-8")
        val params = buildList {
            if (season != null) add("s=$season")
            if (episode != null) add("e=$episode")
        }
        return if (params.isEmpty()) {
            "reelpeer://title/$encType/$encId"
        } else {
            "reelpeer://title/$encType/$encId?${params.joinToString("&")}"
        }
    }

    fun parseDeepLink(raw: String?): TitleDeepLink? {
        if (raw.isNullOrBlank()) return null
        val noScheme = raw.removePrefix("reelpeer://")
        if (noScheme == raw) return null
        val qIdx = noScheme.indexOf('?')
        val pathPart = if (qIdx >= 0) noScheme.substring(0, qIdx) else noScheme
        val queryPart = if (qIdx >= 0) noScheme.substring(qIdx + 1) else ""
        val segs = pathPart.split('/').filter { it.isNotEmpty() }
        if (segs.size < 3 || segs[0] != "title") return null
        val type = URLDecoder.decode(segs[1], "UTF-8")
        val id = URLDecoder.decode(segs[2], "UTF-8")
        if (type !in setOf("movie", "series", "anime") || id.isBlank()) return null
        var s: Int? = null
        var e: Int? = null
        if (queryPart.isNotEmpty()) {
            for (pair in queryPart.split('&')) {
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                val k = pair.substring(0, eq)
                val v = pair.substring(eq + 1).toIntOrNull() ?: continue
                if (k == "s") s = v
                if (k == "e") e = v
            }
        }
        return TitleDeepLink(type = type, id = id, season = s, episode = e)
    }

    @SuppressLint("RestrictedApi")
    suspend fun sync(context: Context, items: List<ProgressItem>) = withContext(Dispatchers.IO) {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) return@withContext
        runCatching {
            val cr = context.contentResolver
            val existing = mutableMapOf<String, Long>()
            val projection = arrayOf(
                TvContractCompat.WatchNextPrograms._ID,
                TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID,
            )
            cr.query(TvContractCompat.WatchNextPrograms.CONTENT_URI, projection, null, null, null)?.use { c ->
                val idCol = c.getColumnIndex(TvContractCompat.WatchNextPrograms._ID)
                val keyCol = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID)
                while (c.moveToNext()) {
                    if (idCol < 0 || keyCol < 0) continue
                    val provId = c.getString(keyCol) ?: continue
                    if (provId.startsWith(ID_PREFIX)) {
                        existing[provId] = c.getLong(idCol)
                    }
                }
            }

            val desired = items
                .filter { it.ctx.type.isNotBlank() && it.ctx.id.isNotBlank() && it.ctx.name.isNotBlank() }
                .take(8)
            val keptKeys = mutableSetOf<String>()

            desired.forEach { p ->
                val c = p.ctx
                val provId = ID_PREFIX + p.key.ifBlank { "${c.type}:${c.id}" }
                keptKeys.add(provId)
                val s = if (c.type == "series") c.season else c.ep
                val e = if (c.type == "series") c.episode else null
                val deepLink = buildDeepLink(c.type, c.id, s, e)
                val art = c.background.ifBlank { c.poster }
                val programType = if (c.type == "movie") {
                    TvContractCompat.WatchNextPrograms.TYPE_MOVIE
                } else {
                    TvContractCompat.WatchNextPrograms.TYPE_TV_EPISODE
                }
                val wnType = if (p.upNext) {
                    TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_NEXT
                } else {
                    TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE
                }

                val b = WatchNextProgram.Builder()
                    .setType(programType)
                    .setWatchNextType(wnType)
                    .setTitle(c.name)
                    .setDescription(c.label)
                    .setIntentUri(Uri.parse(deepLink))
                    .setInternalProviderId(provId)
                    .setLastEngagementTimeUtcMillis(
                        if (p.updated > 0) (p.updated * 1000.0).toLong() else System.currentTimeMillis(),
                    )
                if (art.startsWith("https://")) {
                    b.setPosterArtUri(Uri.parse(art))
                    b.setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_16_9)
                }
                if (!p.upNext && p.dur > 0) {
                    b.setDurationMillis((p.dur * 1000.0).toInt())
                    b.setLastPlaybackPositionMillis((p.pos * 1000.0).toInt().coerceAtLeast(0))
                }
                if (c.type == "series") {
                    c.season?.let { b.setSeasonNumber(it) }
                    c.episode?.let { b.setEpisodeNumber(it) }
                } else if (c.type == "anime") {
                    c.ep?.let { b.setEpisodeNumber(it) }
                }

                val values = b.build().toContentValues()
                val rowId = existing[provId]
                if (rowId != null) {
                    cr.update(TvContractCompat.buildWatchNextProgramUri(rowId), values, null, null)
                } else {
                    cr.insert(TvContractCompat.WatchNextPrograms.CONTENT_URI, values)
                }
            }

            for ((provId, rowId) in existing) {
                if (provId !in keptKeys) {
                    cr.delete(TvContractCompat.buildWatchNextProgramUri(rowId), null, null)
                }
            }
        }
    }
}
