package org.reelpeer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.reelpeer.app.data.CatalogItem
import org.reelpeer.app.data.Episode
import org.reelpeer.app.data.NextEpisodeHint
import org.reelpeer.app.data.PlayContext
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.ProgressItem
import org.reelpeer.app.data.ReelpeerApi
import org.reelpeer.app.data.StreamItem
import org.reelpeer.app.data.StreamPicker
import org.reelpeer.app.data.TitleMeta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TitleScreen(
    api: ReelpeerApi,
    type: String,
    id: String,
    initialSeason: Int?,
    initialEpisode: Int?,
    prefs: PlaybackPrefs,
    onBack: () -> Unit,
    onPlayStream: (StreamItem, NextEpisodeHint?, PlayContext?) -> Unit,
) {
    var meta by remember(type, id) { mutableStateOf(api.peekMeta(type, id)) }
    var err by remember(type, id) { mutableStateOf("") }
    var inWatchlist by remember(type, id) {
        mutableStateOf(api.peekWatchlist()?.any { it.key == "$type:$id" } == true)
    }
    var progressMap by remember(type, id) { mutableStateOf<Map<String, ProgressItem>>(emptyMap()) }
    var selectedSeason by remember(type, id, initialSeason) {
        mutableStateOf(initialSeason ?: api.peekMeta(type, id)?.seasons?.firstOrNull()?.season)
    }

    // Movie streams
    var movieStreams by remember(type, id) { mutableStateOf<List<StreamItem>?>(null) }
    var movieMsg by remember(type, id) { mutableStateOf("") }
    var showOtherMovieStreams by remember(type, id) { mutableStateOf(false) }

    // Focused Episode Sheet
    var pickedEp by remember { mutableStateOf<Episode?>(null) }
    var epStreams by remember { mutableStateOf<List<StreamItem>?>(null) }
    var epMsg by remember { mutableStateOf("") }
    var showOtherEpStreams by remember { mutableStateOf(false) }
    var epHint by remember { mutableStateOf<NextEpisodeHint?>(null) }
    var epCtx by remember { mutableStateOf<PlayContext?>(null) }

    val scope = rememberCoroutineScope()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val primaryFocus = remember { FocusRequester() }
    val epPlayFocus = remember { FocusRequester() }
    var focusedTitleOnce by remember(type, id) { mutableStateOf(false) }

    fun openEpisode(m: TitleMeta, ep: Episode, packMode: Boolean = false) {
        pickedEp = ep
        epStreams = null
        epMsg = ""
        showOtherEpStreams = packMode
        val isAnime = type == "anime"
        val baseCtx = PlayContext(
            type = type,
            id = m.id,
            name = m.name,
            poster = m.poster,
            background = m.background,
        )
        val lookupId = m.imdbId.ifBlank { m.id }
        val hint = if (isAnime) {
            NextEpisodeHint(season = ep.imdbS, episode = ep.imdbE, ep = ep.e, abs = ep.abs)
        } else {
            NextEpisodeHint(season = ep.s, episode = ep.e)
        }
        val label = if (isAnime) "Episode ${ep.e} · ${ep.name}" else "S%02dE%02d · %s".format(ep.s, ep.e, ep.name)
        val ctx = if (isAnime) {
            baseCtx.copy(ep = ep.e, label = label)
        } else {
            baseCtx.copy(season = ep.s, episode = ep.e, label = label)
        }
        epHint = hint
        epCtx = ctx

        scope.launch {
            try {
                val res = if (packMode) {
                    val q = if (isAnime) "${StreamPicker.cleanName(StreamPicker.animeBase(m.name))} batch"
                    else "${StreamPicker.cleanName(m.name)} S%02d".format(ep.s)
                    api.searchStreams(q)
                } else {
                    val q = if (isAnime) "${StreamPicker.cleanName(StreamPicker.animeBase(m.name))} %02d".format(ep.e)
                    else "${StreamPicker.cleanName(m.name)} S%02dE%02d".format(ep.s, ep.e)
                    val sr = api.getStreams(
                        type = type,
                        id = lookupId,
                        q = q,
                        season = if (isAnime) null else ep.s,
                        episode = ep.e,
                    )
                    if (sr.noSources) {
                        epMsg = sr.message.ifBlank { "No sources configured on the server." }
                        epStreams = emptyList()
                        return@launch
                    }
                    sr.results
                }
                epStreams = res
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                epMsg = e.message ?: "Failed to load streams"
                epStreams = emptyList()
            }
        }
    }

    LaunchedEffect(type, id) {
        err = ""
        movieStreams = null
        try {
            val m = api.getMeta(type, id)
            meta = m
            if (selectedSeason == null && m.seasons.isNotEmpty()) {
                selectedSeason = m.seasons.first().season
            }
            launch {
                val wl = runCatching { api.getWatchlist() }.getOrDefault(emptyList())
                inWatchlist = wl.any { it.key == "$type:${m.id}" }
            }
            launch {
                val pr = runCatching { api.getProgress() }.getOrDefault(emptyList())
                progressMap = pr.associateBy { it.key }
            }
            if (type == "movie" || (type == "anime" && m.seasons.firstOrNull()?.episodes.isNullOrEmpty())) {
                launch {
                    try {
                        val lookupId = m.imdbId.ifBlank { m.id }
                        val q = if (type == "anime") StreamPicker.cleanName(StreamPicker.animeBase(m.name))
                        else "${StreamPicker.cleanName(m.name)} ${m.year.take(4)}".trim()
                        val sr = api.getStreams(type, lookupId, q)
                        if (sr.noSources) {
                            movieMsg = sr.message.ifBlank { "No sources configured on the server." }
                            movieStreams = emptyList()
                        } else {
                            movieStreams = sr.results
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        movieMsg = e.message ?: "Failed to load streams"
                        movieStreams = emptyList()
                    }
                }
            } else if (initialEpisode != null || (type == "anime" && initialSeason != null)) {
                val targetS = if (type == "series") (initialSeason ?: m.seasons.firstOrNull()?.season) else null
                val targetE = if (type == "series") initialEpisode else initialSeason
                val seasonObj = if (targetS != null) m.seasons.find { it.season == targetS } else m.seasons.firstOrNull()
                val epObj = seasonObj?.episodes?.find { it.e == targetE }
                if (epObj != null) {
                    openEpisode(m, epObj)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            err = e.message ?: "Failed to load title"
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.tvFocusRing(RoundedCornerShape(10.dp))) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RpColors.Ink)
            }
            Text(
                text = meta?.name ?: "",
                color = RpColors.Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (err.isNotBlank()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(err, color = RpColors.Bad)
            }
            return
        }

        val m = meta
        if (m == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        val baseCtx = PlayContext(type = type, id = m.id, name = m.name, poster = m.poster, background = m.background)

        // Move focus into the Title page once content/streams arrive (so TV focus follows your click)
        val isMovieLikeCheck = type == "movie" || (type == "anime" && m.seasons.firstOrNull()?.episodes.isNullOrEmpty())
        val readyToFocus = if (isMovieLikeCheck) movieStreams != null else m.seasons.isNotEmpty()
        LaunchedEffect(readyToFocus) {
            if (readyToFocus && !focusedTitleOnce && pickedEp == null) {
                focusedTitleOnce = true
                kotlinx.coroutines.delay(60)
                runCatching { primaryFocus.requestFocus() }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RpColors.Card)
                        .border(1.dp, RpColors.Line, RoundedCornerShape(16.dp)),
                ) {
                    if (m.background.startsWith("https://")) {
                        AsyncImage(
                            model = m.background,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.32f),
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, RpColors.Card))),
                        )
                    }
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(108.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RpColors.Card2)
                                .border(1.dp, RpColors.Line, RoundedCornerShape(10.dp)),
                        ) {
                            if (m.poster.startsWith("https://")) {
                                AsyncImage(
                                    model = m.poster,
                                    contentDescription = m.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(m.name, color = RpColors.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (m.rating.isNotBlank()) {
                                    Text("★ ${m.rating}", color = RpColors.Mid, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                if (m.cert.isNotBlank()) {
                                    Text(
                                        m.cert,
                                        color = RpColors.Ink,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .border(1.dp, RpColors.Line, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                                listOf(m.year, m.runtime).filter { it.isNotBlank() }.forEach { f ->
                                    Text(f, color = RpColors.Mute, fontSize = 13.sp)
                                }
                            }
                            if (m.genres.isNotEmpty()) {
                                Text(m.genres.joinToString(", "), color = RpColors.Mute, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val next = !inWatchlist
                                    inWatchlist = next
                                    scope.launch {
                                        runCatching {
                                            api.setWatchlist(
                                                CatalogItem(type = type, id = m.id, name = m.name, poster = m.poster, year = m.year),
                                                next,
                                            )
                                        }.onFailure { inWatchlist = !next }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    if (inWatchlist) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (inWatchlist) "In watchlist" else "Watchlist", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            if (m.description.isNotBlank()) {
                item { Text(m.description, color = RpColors.Ink, fontSize = 14.sp, lineHeight = 20.sp) }
            }
            val people = listOfNotNull(
                if (m.director.isNotEmpty()) "Director: ${m.director.joinToString(", ")}" else null,
                if (m.cast.isNotEmpty()) "Cast: ${m.cast.take(6).joinToString(", ")}" else null,
            ).joinToString(" · ")
            if (people.isNotBlank()) {
                item { Text(people, color = RpColors.Mute, fontSize = 12.sp) }
            }

            // Movie auto-play + streams
            val isMovieLike = type == "movie" || (type == "anime" && m.seasons.firstOrNull()?.episodes.isNullOrEmpty())
            if (isMovieLike) {
                val movieCtx = baseCtx.copy(label = m.year)
                val list = movieStreams
                if (list == null) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Finding streams…", color = RpColors.Mute)
                        }
                    }
                } else if (list.isEmpty()) {
                    item { Text(movieMsg.ifBlank { "No streams found." }, color = RpColors.Mute) }
                } else {
                    val best = StreamPicker.pickBest(list, "movie", type == "anime", prefs)
                    val prog = StreamPicker.progressKey(movieCtx)?.let { progressMap[it] }
                    val resume = prog != null && !prog.watched && prog.pos > 30
                    if (best != null) {
                        item {
                            AutoPlayBar(
                                best = best,
                                label = if (resume) "Resume ${StreamPicker.formatTime(prog!!.pos)}" else "Play",
                                focusRequester = primaryFocus,
                                onClick = { onPlayStream(best, null, movieCtx) },
                            )
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { showOtherMovieStreams = !showOtherMovieStreams },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (showOtherMovieStreams) "Hide other streams" else "Other streams (${list.size})")
                        }
                    }
                    if (showOtherMovieStreams) {
                        items(list.take(30), key = { it.hash.ifBlank { it.title } }) { st ->
                            StreamRow(st, recommended = st == best) { onPlayStream(st, null, movieCtx) }
                        }
                    }
                }
            } else {
                // Series / Anime seasons & episodes
                if (m.seasons.size > 1) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(m.seasons, key = { it.season }) { s ->
                                FilterChip(
                                    selected = selectedSeason == s.season,
                                    onClick = { selectedSeason = s.season },
                                    label = { Text(if (s.season == 0) "Specials" else "Season ${s.season}") },
                                )
                            }
                        }
                    }
                }
                val curSeason = m.seasons.find { it.season == selectedSeason } ?: m.seasons.firstOrNull()
                val eps = curSeason?.episodes.orEmpty()
                item {
                    SectionHeader(
                        title = if (type == "anime") "Episodes"
                        else if ((curSeason?.season ?: 1) == 0) "Specials" else "Season ${curSeason?.season ?: 1}",
                        count = "${eps.size} episodes",
                    )
                }
                items(eps.indices.toList(), key = { "${eps[it].s}:${eps[it].e}" }) { idx ->
                    val ep = eps[idx]
                    val pKey = if (type == "anime") "anime:${m.id}:${ep.e}" else "series:${m.id}:${ep.s}:${ep.e}"
                    val prog = progressMap[pKey]
                    val upcoming = ep.released.isNotBlank() && ep.released > today
                    val shape = remember { RoundedCornerShape(12.dp) }
                    Surface(
                        color = RpColors.Card,
                        shape = shape,
                        border = BorderStroke(1.dp, RpColors.Line),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier.focusRequester(primaryFocus) else Modifier)
                            .tvFocusRing(shape)
                            .clickable(enabled = !upcoming) { openEpisode(m, ep) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("E%02d".format(ep.e), color = RpColors.Mute, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Column(Modifier.weight(1f)) {
                                Text(ep.name.ifBlank { "Episode ${ep.e}" }, color = RpColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        ep.overview,
                                        color = RpColors.Mute,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            val statusText = when {
                                prog?.watched == true -> "✓ Watched"
                                prog != null && prog.pct >= 1 -> "${prog.pct.toInt()}%"
                                upcoming -> "Upcoming"
                                else -> ep.released
                            }
                            val statusColor = if (prog != null && (prog.watched || prog.pct >= 1)) RpColors.Good else RpColors.Mute
                            if (statusText.isNotBlank()) {
                                Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }

        // Focused Episode stream dialog
        val ep = pickedEp
        if (ep != null) {
            val isAnime = type == "anime"
            val titleTxt = if (isAnime) "Episode ${ep.e} · ${ep.name}" else "S%02dE%02d · %s".format(ep.s, ep.e, ep.name)
            Dialog(onDismissRequest = { pickedEp = null }) {
                Surface(
                    color = RpColors.Card,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, RpColors.Line),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                titleTxt,
                                color = RpColors.Ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { pickedEp = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                            }
                        }

                        val list = epStreams
                        if (list == null) {
                            Row(
                                Modifier.padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text("Checking sources…", color = RpColors.Mute)
                            }
                        } else if (list.isEmpty()) {
                            Text(epMsg.ifBlank { "No streams found for this episode." }, color = RpColors.Mute, fontSize = 13.sp)
                            TextButton(onClick = { openEpisode(m, ep, packMode = true) }) {
                                Text(if (isAnime) "Look for season batches" else "Look for Season ${ep.s} packs")
                            }
                        } else {
                            val best = StreamPicker.pickBest(list, "episode", isAnime, prefs)
                            val prog = StreamPicker.progressKey(epCtx)?.let { progressMap[it] }
                            val resume = prog != null && !prog.watched && prog.pos > 30
                            LaunchedEffect(best) {
                                if (best != null) {
                                    kotlinx.coroutines.delay(50)
                                    runCatching { epPlayFocus.requestFocus() }
                                }
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (best != null) {
                                    item {
                                        AutoPlayBar(
                                            best = best,
                                            label = if (resume) "Resume ${StreamPicker.formatTime(prog!!.pos)}" else "Play",
                                            focusRequester = epPlayFocus,
                                            onClick = {
                                                pickedEp = null
                                                onPlayStream(best, epHint, epCtx)
                                            },
                                        )
                                    }
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { showOtherEpStreams = !showOtherEpStreams },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(if (showOtherEpStreams) "Hide streams" else "Other (${list.size})", fontSize = 12.sp)
                                        }
                                        if (list.size < 8) {
                                            OutlinedButton(
                                                onClick = { openEpisode(m, ep, packMode = true) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(if (isAnime) "Batches" else "Season packs", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                                if (showOtherEpStreams) {
                                    items(list.take(30), key = { it.hash.ifBlank { it.title } }) { st ->
                                        StreamRow(st, recommended = st == best) {
                                            pickedEp = null
                                            onPlayStream(st, epHint, epCtx)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoPlayBar(
    best: StreamItem,
    label: String,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val qn = StreamPicker.detectQuality(best)
    val shape = remember { RoundedCornerShape(14.dp) }
    Surface(
        color = Color(0xFF152A40),
        shape = shape,
        border = BorderStroke(1.dp, RpColors.Accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .tvFocusRing(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(RpColors.Accent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color(0xFF04121F), modifier = Modifier.size(18.dp))
                    Text(label, color = Color(0xFF04121F), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    best.title,
                    color = RpColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val info = listOf(qn, best.size, "${best.seeds} seeds", if (best.hevc) "HEVC" else "")
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Text(info, color = RpColors.Mute, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
