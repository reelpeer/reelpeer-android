package org.reelpeer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.reelpeer.app.data.CatalogItem
import org.reelpeer.app.data.PlayContext
import org.reelpeer.app.data.ProgressItem
import org.reelpeer.app.data.ReelpeerApi
import org.reelpeer.app.data.StreamItem
import org.reelpeer.app.data.TitleMeta
import org.reelpeer.app.data.WatchlistItem
import java.util.Calendar

private data class HomeRowDef(val title: String, val type: String, val cat: String, val genre: String = "")

@Composable
fun HomeScreen(
    api: ReelpeerApi,
    profileId: String,
    refreshTick: Int,
    showSpotlight: Boolean = false,
    onOpenTitle: (String, String, Int?, Int?) -> Unit,
    onSeeAll: (String, String) -> Unit,
) {
    val yearNow = remember { Calendar.getInstance().get(Calendar.YEAR).toString() }
    val rowDefs = remember(yearNow) {
        listOf(
            HomeRowDef("Popular movies", "movie", "top"),
            HomeRowDef("Popular TV shows", "series", "top"),
            HomeRowDef("Trending anime", "anime", "trending"),
            HomeRowDef("Featured movies", "movie", "imdbRating"),
            HomeRowDef("New movies of $yearNow", "movie", "year", yearNow),
            HomeRowDef("Top rated anime", "anime", "rating"),
        )
    }

    var upNext by remember { mutableStateOf<List<ProgressItem>>(emptyList()) }
    var watchlist by remember { mutableStateOf<List<WatchlistItem>>(emptyList()) }
    val rows = remember { mutableStateMapOf<String, List<CatalogItem>>() }
    var loadingMine by remember { mutableStateOf(true) }
    var spotlight by remember { mutableStateOf<CatalogItem?>(null) }
    val metaCache = remember { mutableStateMapOf<String, TitleMeta>() }

    LaunchedEffect(profileId, refreshTick) {
        loadingMine = true
        launch { upNext = runCatching { api.getUpNext() }.getOrDefault(emptyList()); loadingMine = false }
        launch { watchlist = runCatching { api.getWatchlist() }.getOrDefault(emptyList()) }
        rowDefs.forEach { def ->
            launch {
                val got = runCatching { api.getCatalog(def.type, def.cat, def.genre) }.getOrDefault(emptyList())
                val slice = got.take(20)
                rows[def.title] = slice
                if (spotlight == null && slice.isNotEmpty()) spotlight = slice.first()
            }
        }
    }

    // Debounced meta fetch only when a focused item lacks blurb/cert/background (e.g. Watchlist / Continue watching)
    LaunchedEffect(showSpotlight, spotlight?.type, spotlight?.id) {
        val it = spotlight ?: return@LaunchedEffect
        if (!showSpotlight) return@LaunchedEffect
        val key = "${it.type}:${it.id}"
        if (it.blurb.isNotBlank() || key in metaCache) return@LaunchedEffect
        delay(320)
        runCatching { api.getMeta(it.type, it.id) }.onSuccess { metaCache[key] = it }
    }

    val screenH = LocalConfiguration.current.screenHeightDp
    val spotlightH = if (screenH < 460) 96.dp else 124.dp
    val cardW = if (showSpotlight) 108.dp else 122.dp

    Column(Modifier.fillMaxSize()) {
        if (showSpotlight) {
            val sp = spotlight
            val m = sp?.let { metaCache["${it.type}:${it.id}"] }
            SpotlightBanner(
                item = sp,
                extraSummary = m?.description.orEmpty(),
                extraCert = m?.cert.orEmpty(),
                extraGenres = m?.genres.orEmpty(),
                extraBackdrop = m?.background.orEmpty(),
                height = spotlightH,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (upNext.isNotEmpty()) {
                item(key = "continue") {
                    SectionHeader("Continue watching")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(upNext, key = { it.key }) { p ->
                            val c = p.ctx
                            ContinueWatchingCard(
                                item = p,
                                onFocused = if (showSpotlight) {
                                    {
                                        spotlight = CatalogItem(
                                            type = c.type,
                                            id = c.id,
                                            name = c.name,
                                            poster = c.poster,
                                            background = c.background,
                                            blurb = c.label,
                                        )
                                    }
                                } else null,
                            ) {
                                val s = if (c.type == "series") c.season else c.ep
                                val e = if (c.type == "series") c.episode else null
                                onOpenTitle(c.type, c.id, s, e)
                            }
                        }
                    }
                }
            }
            if (watchlist.isNotEmpty()) {
                item(key = "watchlist") {
                    SectionHeader("My watchlist", count = "${watchlist.size}")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(watchlist, key = { it.key }) { w ->
                            val catItem = CatalogItem(type = w.type, id = w.id, name = w.name, poster = w.poster, year = w.year)
                            PosterCard(
                                item = catItem,
                                width = cardW,
                                onFocused = if (showSpotlight) { { spotlight = catItem } } else null,
                                onClick = { onOpenTitle(w.type, w.id, null, null) },
                            )
                        }
                    }
                }
            }

            rowDefs.forEach { def ->
                val itemsList = rows[def.title]
                if (itemsList == null || itemsList.isNotEmpty()) {
                    item(key = def.title) {
                        SectionHeader(def.title, actionLabel = "See all ›") { onSeeAll(def.type, def.cat) }
                        Spacer(Modifier.height(6.dp))
                        if (itemsList == null) {
                            Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(itemsList, key = { "${it.type}:${it.id}" }) { it ->
                                    PosterCard(
                                        item = it,
                                        width = cardW,
                                        onFocused = if (showSpotlight) { { spotlight = it } } else null,
                                        onClick = { onOpenTitle(it.type, it.id, null, null) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!loadingMine && upNext.isEmpty() && watchlist.isEmpty() && rows.values.all { it.isEmpty() } && rows.size == rowDefs.size) {
                item {
                    Text("Nothing to show yet. Check your server connection.", color = RpColors.Mute)
                }
            }
        }
    }
}

@Composable
internal fun SectionHeader(title: String, count: String = "", actionLabel: String = "", onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = RpColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (actionLabel.isNotBlank() && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text(actionLabel, color = RpColors.Accent, fontSize = 13.sp)
            }
        } else if (count.isNotBlank()) {
            Text(count, color = RpColors.Mute, fontSize = 12.sp)
        }
    }
}

@Composable
fun BrowseScreen(
    api: ReelpeerApi,
    type: String,
    initialCat: String = "",
    showSpotlight: Boolean = false,
    onOpenTitle: (String, String, Int?, Int?) -> Unit,
) {
    val cats = remember(type) {
        if (type == "anime") {
            listOf("trending" to "Trending", "airing" to "Airing now", "popular" to "Popular", "rating" to "Top rated")
        } else {
            listOf("top" to "Popular", "imdbRating" to "Featured", "year" to "By year")
        }
    }
    var cat by remember(type, initialCat) {
        mutableStateOf(if (cats.any { it.first == initialCat }) initialCat else cats.first().first)
    }
    var genre by remember(type, cat) { mutableStateOf("") }
    var options by remember { mutableStateOf<Map<String, Map<String, List<String>>>>(emptyMap()) }
    val items = remember { mutableStateListOf<CatalogItem>() }
    var spotlight by remember(type) { mutableStateOf<CatalogItem?>(null) }
    var loading by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var skip by remember { mutableStateOf(0) }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(type) {
        options = runCatching { api.getOptions() }.getOrDefault(emptyMap())
    }

    val genreChoices = options[type]?.get(cat).orEmpty()

    suspend fun load(reset: Boolean) {
        if (loading) return
        loading = true
        err = ""
        val nextSkip = if (reset) 0 else skip
        val useGenre = if (cat == "year" && genre.isEmpty()) genreChoices.firstOrNull().orEmpty() else genre
        try {
            val got = api.getCatalog(type, cat, useGenre, nextSkip)
            if (reset) {
                items.clear()
                spotlight = got.firstOrNull()
            }
            val seen = items.map { it.id }.toSet()
            val fresh = got.filter { it.id !in seen }
            items.addAll(fresh)
            skip = nextSkip + got.size
            hasMore = got.size >= 20 && fresh.isNotEmpty()
        } catch (e: Exception) {
            err = e.message ?: "Failed to load catalogue"
        }
        loading = false
    }

    LaunchedEffect(type, cat, genre, options) {
        load(reset = true)
    }

    val screenH = LocalConfiguration.current.screenHeightDp
    val spotlightH = if (screenH < 460) 96.dp else 124.dp
    val gridMinW = if (showSpotlight) 106.dp else 116.dp

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        if (showSpotlight) {
            SpotlightBanner(item = spotlight, height = spotlightH, modifier = Modifier.padding(bottom = 8.dp))
        }
        // Single sleek filter row: categories + divider + genres/years
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(cats) { (k, label) ->
                CompactPill(
                    label = label,
                    selected = cat == k,
                    onClick = {
                        cat = k
                        genre = ""
                    },
                )
            }
            if (genreChoices.isNotEmpty()) {
                item {
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(RpColors.Line),
                    )
                }
                if (cat != "year") {
                    item {
                        CompactPill(
                            label = "All genres",
                            selected = genre.isEmpty(),
                            onClick = { genre = "" },
                        )
                    }
                }
                items(genreChoices) { g ->
                    val effective = if (cat == "year" && genre.isEmpty()) genreChoices.firstOrNull().orEmpty() else genre
                    CompactPill(
                        label = g,
                        selected = effective == g,
                        onClick = { genre = g },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (err.isNotBlank() && items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(err, color = RpColors.Bad)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(gridMinW),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items, key = { "${it.type}:${it.id}" }) { it ->
                    PosterCard(
                        item = it,
                        onFocused = if (showSpotlight) { { spotlight = it } } else null,
                        onClick = { onOpenTitle(it.type, it.id, null, null) },
                        width = gridMinW,
                    )
                }
                if (hasMore || loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            if (loading) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            } else {
                                OutlinedButton(onClick = { scope.launch { load(reset = false) } }) {
                                    Text("Load more")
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
fun SearchScreen(
    api: ReelpeerApi,
    isKids: Boolean,
    onOpenTitle: (String, String, Int?, Int?) -> Unit,
    onPlayStream: (StreamItem, PlayContext?) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var recent by remember { mutableStateOf<List<String>>(emptyList()) }
    var titles by remember { mutableStateOf<List<CatalogItem>>(emptyList()) }
    var streams by remember { mutableStateOf<List<StreamItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchedQ by remember { mutableStateOf("") }
    var streamErr by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        recent = runCatching { api.getRecent() }.getOrDefault(emptyList())
    }

    fun run(qRaw: String) {
        val q = qRaw.trim()
        if (q.isEmpty()) return
        query = q
        searchedQ = q
        searching = true
        streamErr = ""
        titles = emptyList()
        streams = emptyList()
        val nextRecent = (listOf(q) + recent.filterNot { it.equals(q, ignoreCase = true) }).take(8)
        recent = nextRecent
        scope.launch {
            launch { runCatching { api.setRecent(nextRecent) } }
            val mDef = async { runCatching { api.getCatalog("movie", search = q) }.getOrDefault(emptyList()) }
            val sDef = async { runCatching { api.getCatalog("series", search = q) }.getOrDefault(emptyList()) }
            val aDef = async { runCatching { api.getCatalog("anime", search = q) }.getOrDefault(emptyList()) }
            val stDef = if (!isKids) {
                async { runCatching { api.searchStreams(q) } }
            } else null

            val merged = mDef.await().take(12) + sDef.await().take(8) + aDef.await().take(8)
            titles = merged
            if (stDef != null) {
                stDef.await()
                    .onSuccess { streams = it }
                    .onFailure { streamErr = it.message ?: "Stream search failed" }
            }
            searching = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(if (isKids) "Search kid-friendly titles" else "Search movies, shows, anime or releases")
                },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            searchedQ = ""
                            titles = emptyList()
                            streams = emptyList()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { run(query) }),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { run(query) }, modifier = Modifier.height(52.dp)) {
                Text("Search")
            }
        }

        if (recent.isNotEmpty() && searchedQ.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recent) { r ->
                    Surface(
                        color = RpColors.Card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, RpColors.Line),
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(16.dp))
                            .clickable { run(r) },
                    ) {
                        Text(r, color = RpColors.Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (searching && titles.isEmpty() && streams.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (searchedQ.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Search a title, or browse Movies, TV shows and Anime.", color = RpColors.Mute)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (titles.isNotEmpty()) {
                    item {
                        SectionHeader("Titles", count = "${titles.size}")
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(titles, key = { "${it.type}:${it.id}" }) { it ->
                                PosterCard(it, onClick = { onOpenTitle(it.type, it.id, null, null) })
                            }
                        }
                    }
                } else if (isKids && !searching) {
                    item {
                        Text("No kid-friendly titles found for \"$searchedQ\".", color = RpColors.Mute)
                    }
                }

                if (!isKids) {
                    item {
                        SectionHeader("All streams", count = if (searching) "Searching…" else "${streams.size}")
                    }
                    if (streamErr.isNotBlank()) {
                        item { Text(streamErr, color = RpColors.Bad, fontSize = 13.sp) }
                    } else if (!searching && streams.isEmpty()) {
                        item { Text("No torrent streams found.", color = RpColors.Mute, fontSize = 13.sp) }
                    } else {
                        items(streams.take(40), key = { it.hash.ifBlank { it.title } }) { st ->
                            StreamRow(st) { onPlayStream(st, null) }
                        }
                    }
                }
            }
        }
    }
}
