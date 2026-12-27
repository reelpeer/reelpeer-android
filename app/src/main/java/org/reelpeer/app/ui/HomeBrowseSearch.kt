package org.reelpeer.app.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
import org.reelpeer.app.tv.TvWatchNext
import java.util.Calendar

private data class HomeRowDef(val title: String, val type: String, val cat: String, val genre: String = "")

class SearchState {
    var query by mutableStateOf("")
    var searchedQ by mutableStateOf("")
    var titles by mutableStateOf<List<CatalogItem>>(emptyList())
    var streams by mutableStateOf<List<StreamItem>>(emptyList())
    var searching by mutableStateOf(false)
    var streamErr by mutableStateOf("")
    var recent by mutableStateOf<List<String>>(emptyList())
    var activeJob: Job? = null

    val isActive: Boolean
        get() = query.isNotBlank() || searchedQ.isNotBlank() || searching

    fun clear() {
        activeJob?.cancel()
        activeJob = null
        query = ""
        searchedQ = ""
        titles = emptyList()
        streams = emptyList()
        searching = false
        streamErr = ""
    }
}

@Composable
fun HomeScreen(
    api: ReelpeerApi,
    profileId: String,
    refreshTick: Int,
    showSpotlight: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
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

    var upNext by remember(profileId) { mutableStateOf(api.peekUpNext().orEmpty()) }
    var watchlist by remember(profileId) { mutableStateOf(api.peekWatchlist().orEmpty()) }
    val rows = remember(profileId) {
        mutableStateMapOf<String, List<CatalogItem>>().apply {
            rowDefs.forEach { def ->
                api.peekCatalog(def.type, def.cat, def.genre)?.let { put(def.title, it.take(20)) }
            }
        }
    }
    var loadingMine by remember(profileId) { mutableStateOf(api.peekUpNext() == null) }
    var spotlight by remember(profileId) {
        mutableStateOf(
            rowDefs.firstNotNullOfOrNull { def -> rows[def.title]?.firstOrNull() }
        )
    }
    val metaCache = remember(profileId) { mutableStateMapOf<String, TitleMeta>() }

    LaunchedEffect(profileId, refreshTick) {
        if (upNext.isEmpty()) loadingMine = true
        launch {
            runCatching { api.getUpNext() }.onSuccess { upNext = it }
            loadingMine = false
        }
        launch {
            runCatching { api.getWatchlist() }.onSuccess { watchlist = it }
        }
        rowDefs.forEach { def ->
            launch {
                val got = runCatching { api.getCatalog(def.type, def.cat, def.genre) }.getOrNull() ?: return@launch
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
        api.peekMeta(it.type, it.id)?.let { cached ->
            metaCache[key] = cached
            return@LaunchedEffect
        }
        delay(320)
        runCatching { api.getMeta(it.type, it.id) }.onSuccess { metaCache[key] = it }
    }

    val screenH = LocalConfiguration.current.screenHeightDp
    val context = LocalContext.current

    // Sync Continue Watching / Up Next into Android TV's home-screen Play Next row
    LaunchedEffect(upNext) {
        TvWatchNext.sync(context, upNext)
    }
    val spotlightH = if (screenH < 460) 96.dp else 124.dp
    val cardW = if (showSpotlight) 108.dp else 122.dp

    Column(Modifier.fillMaxSize()) {
        if (showSpotlight) {
            val sp = spotlight
            val m = sp?.let { metaCache["${it.type}:${it.id}"] ?: api.peekMeta(it.type, it.id) }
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
            state = listState,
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
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.tvFocusRing(RoundedCornerShape(8.dp)),
            ) {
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
    gridState: LazyGridState = rememberLazyGridState(),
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
    var options by remember { mutableStateOf(api.peekOptions().orEmpty()) }
    val genreChoices = options[type]?.get(cat).orEmpty()
    val effectiveGenre = if (cat == "year" && genre.isEmpty()) genreChoices.firstOrNull().orEmpty() else genre

    val initialCached = remember(type, cat, effectiveGenre) {
        api.peekCatalog(type, cat, effectiveGenre, 0).orEmpty()
    }
    val items = remember(type) { mutableStateListOf<CatalogItem>().apply { addAll(initialCached) } }
    var spotlight by remember(type) { mutableStateOf(initialCached.firstOrNull()) }
    var loading by remember(type) { mutableStateOf(false) }
    var hasMore by remember(type) { mutableStateOf(initialCached.isEmpty() || initialCached.size >= 20) }
    var skip by remember(type) { mutableStateOf(initialCached.size) }
    var err by remember(type) { mutableStateOf("") }
    var loadVersion by remember(type) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(type) {
        if (options.isEmpty()) {
            options = runCatching { api.getOptions() }.getOrDefault(emptyMap())
        }
    }

    suspend fun load(reset: Boolean) {
        if (!reset && loading) return
        val ver = ++loadVersion
        val nextSkip = if (reset) 0 else skip
        val useGenre = if (cat == "year" && genre.isEmpty()) genreChoices.firstOrNull().orEmpty() else genre
        if (reset) {
            api.peekCatalog(type, cat, useGenre, 0)?.let { cached ->
                items.clear()
                items.addAll(cached)
                if (spotlight == null || cached.none { it.id == spotlight?.id }) {
                    spotlight = cached.firstOrNull()
                }
                skip = cached.size
                hasMore = cached.size >= 20
                err = ""
                loading = false
                return
            }
            items.clear()
        }
        loading = true
        err = ""
        try {
            val got = api.getCatalog(type, cat, useGenre, nextSkip)
            if (ver != loadVersion) return
            if (reset) {
                items.clear()
                spotlight = got.firstOrNull()
            }
            val seen = items.map { it.id }.toSet()
            val fresh = got.filter { it.id !in seen }
            items.addAll(fresh)
            skip = nextSkip + got.size
            hasMore = got.size >= 20 && fresh.isNotEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (ver == loadVersion) err = e.message ?: "Failed to load catalogue"
        } finally {
            if (ver == loadVersion) loading = false
        }
    }

    LaunchedEffect(type, cat, effectiveGenre) {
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
                    CompactPill(
                        label = g,
                        selected = effectiveGenre == g,
                        onClick = { genre = g },
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (err.isNotBlank() && items.isEmpty() && !loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(err, color = RpColors.Bad)
            }
        } else if (loading && items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RpColors.Accent)
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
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
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    modifier = Modifier.tvFocusRing(RoundedCornerShape(20.dp)),
                                ) {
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
    state: SearchState,
    searchScope: CoroutineScope,
    initialQuery: String? = null,
    onConsumedInitialQuery: () -> Unit = {},
    onOpenTitle: (String, String, Int?, Int?) -> Unit,
    onPlayStream: (StreamItem, PlayContext?) -> Unit,
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val inputFocus = remember { FocusRequester() }
    val searchBtnFocus = remember { FocusRequester() }
    val voiceAvailable = remember(context) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        context.packageManager.resolveActivity(intent, 0) != null
    }

    LaunchedEffect(Unit) {
        api.peekRecent()?.let { if (state.recent.isEmpty()) state.recent = it }
        runCatching { api.getRecent() }.onSuccess { state.recent = it }
    }

    // Re-anchor focus inside Search after TV on-screen keyboard finishes dismissing
    LaunchedEffect(state.searchedQ) {
        if (state.searchedQ.isNotBlank()) {
            delay(100)
            runCatching { searchBtnFocus.requestFocus() }
        }
    }

    fun run(qRaw: String) {
        val q = qRaw.trim()
        if (q.isEmpty()) return
        // Anchor focus inside Search BEFORE hiding recent chips / switching to loading state
        // so Android TV never drops focus back to the Home icon on the left rail.
        keyboard?.hide()
        runCatching { searchBtnFocus.requestFocus() }

        state.activeJob?.cancel()
        state.query = q
        state.searchedQ = q
        state.searching = true
        state.streamErr = ""
        state.titles = emptyList()
        state.streams = emptyList()
        val nextRecent = (listOf(q) + state.recent.filterNot { it.equals(q, ignoreCase = true) }).take(8)
        state.recent = nextRecent
        state.activeJob = searchScope.launch {
            launch { runCatching { api.setRecent(nextRecent) } }
            val mDef = async {
                try { api.getCatalog("movie", search = q) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { emptyList() }
            }
            val sDef = async {
                try { api.getCatalog("series", search = q) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { emptyList() }
            }
            val aDef = async {
                try { api.getCatalog("anime", search = q) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { emptyList() }
            }
            val stDef = if (!isKids) {
                async<Result<List<StreamItem>>> {
                    try { Result.success(api.searchStreams(q)) }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { Result.failure(e) }
                }
            } else null

            val merged = mDef.await().take(12) + sDef.await().take(8) + aDef.await().take(8)
            // Ignore stale responses if the user started another search or cleared
            if (state.searchedQ != q) return@launch
            state.titles = merged
            if (stDef != null) {
                stDef.await()
                    .onSuccess { if (state.searchedQ == q) state.streams = it }
                    .onFailure {
                        if (it is CancellationException) throw it
                        if (state.searchedQ == q) state.streamErr = it.message ?: "Stream search failed"
                    }
            }
            if (state.searchedQ == q) state.searching = false
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().trim()
            if (spoken.isNotEmpty()) run(spoken)
        }
    }

    LaunchedEffect(initialQuery) {
        val q = initialQuery?.trim().orEmpty()
        if (q.isNotEmpty()) {
            onConsumedInitialQuery()
            run(q)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { state.query = it },
                placeholder = {
                    Text(if (isKids) "Search kid-friendly titles" else "Search movies, shows, anime or releases")
                },
                singleLine = true,
                leadingIcon = {
                    IconButton(
                        onClick = { run(state.query) },
                        modifier = Modifier.tvFocusRing(CircleShape),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                state.clear()
                                runCatching { inputFocus.requestFocus() }
                            },
                            modifier = Modifier.tvFocusRing(CircleShape),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { run(state.query) }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(inputFocus)
                    .onPreviewKeyEvent { ev ->
                        val isSubmit = ev.key == Key.Enter || ev.key == Key.NumPadEnter || ev.key == Key.Search
                        if (isSubmit) {
                            if (ev.type == KeyEventType.KeyUp) run(state.query)
                            true
                        } else {
                            false
                        }
                    },
            )
            val btnShape = remember { RoundedCornerShape(12.dp) }
            Button(
                onClick = { run(state.query) },
                shape = btnShape,
                modifier = Modifier
                    .height(52.dp)
                    .focusRequester(searchBtnFocus)
                    .tvFocusRing(btnShape),
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Search", fontWeight = FontWeight.SemiBold)
            }
            if (voiceAvailable) {
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a movie, show, or anime title")
                        }
                        runCatching { voiceLauncher.launch(intent) }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .background(RpColors.Card, CircleShape)
                        .tvFocusRing(CircleShape),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice search", tint = RpColors.Accent)
                }
            }
        }

        if (state.recent.isNotEmpty() && state.searchedQ.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.recent, key = { it }) { r ->
                    val chipShape = remember { RoundedCornerShape(16.dp) }
                    Surface(
                        color = RpColors.Card,
                        shape = chipShape,
                        border = BorderStroke(1.dp, RpColors.Line),
                        modifier = Modifier
                            .tvFocusRing(chipShape)
                            .clickable { run(r) },
                    ) {
                        Text(r, color = RpColors.Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (state.searching && state.titles.isEmpty() && state.streams.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = RpColors.Accent)
                    Text("Searching for \"${state.searchedQ}\"…", color = RpColors.Mute, fontSize = 13.sp)
                }
            }
        } else if (state.searchedQ.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Search a title, or browse Movies, TV shows and Anime.", color = RpColors.Mute)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (state.titles.isNotEmpty()) {
                    item {
                        SectionHeader("Titles", count = "${state.titles.size}")
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.titles, key = { "${it.type}:${it.id}" }) { it ->
                                PosterCard(it, onClick = { onOpenTitle(it.type, it.id, null, null) })
                            }
                        }
                    }
                } else if (isKids && !state.searching) {
                    item {
                        Text("No kid-friendly titles found for \"${state.searchedQ}\".", color = RpColors.Mute)
                    }
                }

                if (!isKids) {
                    item {
                        SectionHeader("All streams", count = if (state.searching) "Searching…" else "${state.streams.size}")
                    }
                    if (state.streamErr.isNotBlank()) {
                        item { Text(state.streamErr, color = RpColors.Bad, fontSize = 13.sp) }
                    } else if (!state.searching && state.streams.isEmpty()) {
                        item { Text("No torrent streams found.", color = RpColors.Mute, fontSize = 13.sp) }
                    } else {
                        items(state.streams.take(40), key = { it.hash.ifBlank { it.title } }) { st ->
                            StreamRow(st) { onPlayStream(st, null) }
                        }
                    }
                }
            }
        }
    }
}
