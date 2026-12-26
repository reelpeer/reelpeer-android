package org.reelpeer.app.data

import kotlin.math.abs
import kotlin.math.log2

object StreamPicker {
    private val sizeRegex = Regex("""([\d.]+)\s*([KMGT]?)i?B""", RegexOption.IGNORE_CASE)
    private val q4k = Regex("""2160p|\b4k\b|uhd""", RegexOption.IGNORE_CASE)
    private val q1080 = Regex("""1080p""", RegexOption.IGNORE_CASE)
    private val q720 = Regex("""720p""", RegexOption.IGNORE_CASE)
    private val qSd = Regex("""480p|\bsd\b|xvid|dvdrip""", RegexOption.IGNORE_CASE)
    private val engRegex = Regex("""multi|dual|eng""", RegexOption.IGNORE_CASE)
    private val seasonSuffix = Regex(
        """\s*(?:\b(\d+)(?:st|nd|rd|th)\s+season|\bseason\s+(\d+)|\bs(\d+)|\bpart\s+(\d+)|\b(ii|iii|iv))\s*$""",
        RegexOption.IGNORE_CASE,
    )

    fun parseSizeBytes(sizeText: String): Long {
        val m = sizeRegex.find(sizeText) ?: return 0L
        val v = m.groupValues[1].toDoubleOrNull() ?: return 0L
        val mult = when (m.groupValues[2].uppercase()) {
            "K" -> 1_000.0
            "M" -> 1_000_000.0
            "G" -> 1_000_000_000.0
            "T" -> 1_000_000_000_000.0
            else -> 1.0
        }
        return (v * mult).toLong()
    }

    fun detectQuality(stream: StreamItem): String {
        val q = stream.quality.trim()
        if (q.isNotEmpty()) return q
        val t = stream.title
        return when {
            q4k.containsMatchIn(t) -> "4K"
            q1080.containsMatchIn(t) -> "1080p"
            q720.containsMatchIn(t) -> "720p"
            qSd.containsMatchIn(t) -> "SD"
            else -> ""
        }
    }

    fun cleanName(name: String): String =
        name.replace(Regex("""[:'’!?,.&]"""), " ").replace(Regex("""\s+"""), " ").trim()

    fun animeBase(name: String): String =
        name.replace(Regex(""":.*$"""), "").replace(seasonSuffix, "").trim().ifEmpty { name }

    fun progressKey(ctx: PlayContext?): String? {
        if (ctx == null || ctx.type.isEmpty() || ctx.id.isEmpty()) return null
        return when {
            ctx.type == "series" && ctx.season != null && ctx.episode != null ->
                "series:${ctx.id}:${ctx.season}:${ctx.episode}"
            ctx.type == "anime" && ctx.ep != null ->
                "anime:${ctx.id}:${ctx.ep}"
            else -> "${ctx.type}:${ctx.id}"
        }
    }

    fun formatTime(seconds: Double): String {
        val total = seconds.toLong().coerceAtLeast(0L)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    fun pickBest(
        streams: List<StreamItem>,
        kind: String,
        anime: Boolean,
        prefs: PlaybackPrefs = PlaybackPrefs(),
    ): StreamItem? {
        if (streams.isEmpty()) return null
        val maxB = ((if (kind == "movie") prefs.maxMovieGb else prefs.maxEpisodeGb) * 1e9).toLong()
        val groups = prefs.animeGroups.lowercase().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val rank = mapOf("4K" to 4.0, "1080p" to 3.0, "720p" to 2.0, "SD" to 1.0)
        val targetRank = rank[prefs.quality] ?: 3.0

        fun isEng(r: StreamItem): Boolean =
            !prefs.english || r.langs.isEmpty() || r.langs.contains("\uD83C\uDDEC\uD83C\uDDE7") || engRegex.containsMatchIn(r.title)

        fun sizeBytes(r: StreamItem): Long = if (r.bytes > 0) r.bytes else parseSizeBytes(r.size)

        fun ok(r: StreamItem, strict: Boolean): Boolean {
            val qn = detectQuality(r)
            if (prefs.avoidCam && r.cam) return false
            if (!prefs.allow4k && qn == "4K") return false
            if (!prefs.allowHevc && r.hevc) return false
            if (!isEng(r)) return false
            if (strict) {
                val b = sizeBytes(r)
                if (r.seeds < prefs.minSeeds) return false
                if (b > 0 && b > maxB) return false
            }
            return true
        }

        fun score(r: StreamItem): Double {
            val qn = detectQuality(r)
            val rRank = rank[qn] ?: 1.5
            var s = log2((r.seeds.coerceAtLeast(0) + 1).toDouble()) * 10.0 - abs(rRank - targetRank) * 14.0
            if (prefs.preferBrowser && r.mp4) s += 12.0
            if (anime && groups.any { r.title.lowercase().contains(it) }) s += 25.0
            if (r.exact) s += 6.0
            return s
        }

        for (strict in listOf(true, false)) {
            val candidates = streams.filter { ok(it, strict) }
            if (candidates.isNotEmpty()) {
                return candidates.maxByOrNull { score(it) }
            }
        }
        return null
    }
}
