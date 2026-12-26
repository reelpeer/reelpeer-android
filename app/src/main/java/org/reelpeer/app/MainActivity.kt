package org.reelpeer.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.reelpeer.app.data.ApiException
import org.reelpeer.app.data.NowPlayingItem
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.Profile
import org.reelpeer.app.data.ServerConfig
import org.reelpeer.app.player.PlayerActivity
import org.reelpeer.app.ui.BrowseScreen
import org.reelpeer.app.ui.ConnectScreen
import org.reelpeer.app.ui.HomeScreen
import org.reelpeer.app.ui.NowStreamingDialog
import org.reelpeer.app.ui.PrefsDialog
import org.reelpeer.app.ui.ProfilesScreen
import org.reelpeer.app.ui.ReelpeerTheme
import org.reelpeer.app.ui.RpColors
import org.reelpeer.app.ui.SearchScreen
import org.reelpeer.app.ui.TitleScreen
import org.reelpeer.app.ui.avatarColor
import org.reelpeer.app.ui.tvFocusRing

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    MOVIES("Movies", Icons.Default.Movie),
    SERIES("TV", Icons.Default.Tv),
    ANIME("Anime", Icons.Default.Animation),
    SEARCH("Search", Icons.Default.Search),
}

private data class TitleRoute(
    val type: String,
    val id: String,
    val season: Int? = null,
    val episode: Int? = null,
)

private enum class AppStage { BOOT, CONNECT, PROFILES, MAIN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as ReelpeerApp
        setContent {
            ReelpeerTheme {
                ReelpeerRoot(app)
            }
        }
    }
}

@Composable
private fun ReelpeerRoot(app: ReelpeerApp) {
    val api = app.api
    val prefsStore = app.prefs
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var stage by remember { mutableStateOf(AppStage.BOOT) }
    var serverCfg by remember { mutableStateOf(ServerConfig()) }
    var profiles by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var me by remember { mutableStateOf<Profile?>(null) }
    var playbackPrefs by remember { mutableStateOf(PlaybackPrefs()) }
    var nowList by remember { mutableStateOf<List<NowPlayingItem>>(emptyList()) }

    var busy by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf("") }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var previewTab by remember { mutableStateOf<MainTab?>(null) }
    var browseInitCat by remember { mutableStateOf("") }
    var titleRoute by remember { mutableStateOf<TitleRoute?>(null) }

    LaunchedEffect(previewTab, titleRoute) {
        val target = previewTab ?: return@LaunchedEffect
        if (titleRoute != null || target == activeTab) return@LaunchedEffect
        delay(180)
        browseInitCat = ""
        activeTab = target
    }
    var showNowDialog by remember { mutableStateOf(false) }
    var showPrefsDialog by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    suspend fun enterSession() {
        val cfg = api.getConfig()
        serverCfg = cfg
        if ("users" in cfg.features) {
            val meResp = api.getMe()
            if (meResp.user != null) {
                me = meResp.user
                playbackPrefs = runCatching { api.getSettings().prefs }.getOrDefault(PlaybackPrefs())
                nowList = runCatching { api.getNowPlaying() }.getOrDefault(emptyList())
                stage = AppStage.MAIN
            } else {
                profiles = api.getProfiles()
                stage = AppStage.PROFILES
            }
        } else {
            me = Profile(id = "default", name = "Default", role = "admin")
            playbackPrefs = runCatching { api.getSettings().prefs }.getOrDefault(PlaybackPrefs())
            stage = AppStage.MAIN
        }
    }

    // Boot check
    LaunchedEffect(Unit) {
        if (prefsStore.serverUrl.isEmpty()) {
            stage = AppStage.CONNECT
            return@LaunchedEffect
        }
        try {
            enterSession()
        } catch (e: Exception) {
            errMsg = e.message ?: "Could not connect to ${prefsStore.serverUrl}"
            stage = AppStage.CONNECT
        }
    }

    // Background Now Streaming poll while on main screen
    LaunchedEffect(stage, me?.id) {
        if (stage != AppStage.MAIN) return@LaunchedEffect
        while (true) {
            runCatching { api.getNowPlaying() }
                .onSuccess { nowList = it }
                .onFailure { e ->
                    if (e is ApiException && e.authRequired) {
                        me = null
                        profiles = runCatching { api.getProfiles() }.getOrDefault(emptyList())
                        stage = AppStage.PROFILES
                    }
                }
            delay(6000)
        }
    }

    when (stage) {
        AppStage.BOOT -> {
            Box(Modifier.fillMaxSize().background(RpColors.Bg), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RpColors.Accent)
            }
        }

        AppStage.CONNECT -> {
            ConnectScreen(
                initialUrl = prefsStore.serverUrl,
                recentServers = prefsStore.recentServers,
                busy = busy,
                error = errMsg,
                onConnect = { rawUrl ->
                    scope.launch {
                        busy = true
                        errMsg = ""
                        val clean = org.reelpeer.app.data.AppPrefs.normalizeUrl(rawUrl)
                        try {
                            api.getConfig(clean)
                            prefsStore.serverUrl = clean
                            enterSession()
                        } catch (e: Exception) {
                            errMsg = e.message ?: "Can't reach Reelpeer at $clean"
                        }
                        busy = false
                    }
                },
            )
        }

        AppStage.PROFILES -> {
            ProfilesScreen(
                serverName = serverCfg.name,
                profiles = profiles,
                currentId = me?.id,
                busy = busy,
                error = errMsg,
                onPick = { profile, pin ->
                    if (me?.id == profile.id && pin == null) {
                        stage = AppStage.MAIN
                        return@ProfilesScreen
                    }
                    scope.launch {
                        busy = true
                        errMsg = ""
                        try {
                            me = api.selectProfile(profile.id, pin)
                            playbackPrefs = runCatching { api.getSettings().prefs }.getOrDefault(PlaybackPrefs())
                            nowList = runCatching { api.getNowPlaying() }.getOrDefault(emptyList())
                            titleRoute = null
                            activeTab = MainTab.HOME
                            refreshTick++
                            stage = AppStage.MAIN
                        } catch (e: Exception) {
                            errMsg = e.message ?: "Could not sign in"
                        }
                        busy = false
                    }
                },
                onCreateFirst = { name ->
                    scope.launch {
                        busy = true
                        errMsg = ""
                        try {
                            me = api.createFirstProfile(name)
                            stage = AppStage.MAIN
                        } catch (e: Exception) {
                            errMsg = e.message ?: "Could not create profile"
                        }
                        busy = false
                    }
                },
                onChangeServer = {
                    errMsg = ""
                    stage = AppStage.CONNECT
                },
            )
        }

        AppStage.MAIN -> {
            BackHandler(enabled = titleRoute != null) {
                titleRoute = null
                refreshTick++
            }

            val config = LocalConfiguration.current
            val isTvOrWide = (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION ||
                config.screenWidthDp >= 720
            val activeCount = nowList.count { it.active }

            val topBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RpColors.Bg)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        serverCfg.name.ifBlank { "Reelpeer" },
                        color = RpColors.Ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.weight(1f))
                    if (nowList.isNotEmpty()) {
                        Surface(
                            color = RpColors.Card,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .tvFocusRing(RoundedCornerShape(18.dp))
                                .clickable { showNowDialog = true },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (activeCount > 0) RpColors.Good else RpColors.Mute),
                                )
                                Text(
                                    text = if (activeCount > 0) "Streaming ($activeCount)" else "Paused (${nowList.size})",
                                    color = RpColors.Ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showPrefsDialog = true },
                        modifier = Modifier.size(36.dp).tvFocusRing(CircleShape),
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = RpColors.Ink)
                    }
                    val cur = me
                    if (cur != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(avatarColor(cur.name))
                                .tvFocusRing(CircleShape)
                                .clickable {
                                    scope.launch {
                                        errMsg = ""
                                        profiles = runCatching { api.getProfiles() }.getOrDefault(profiles)
                                        stage = AppStage.PROFILES
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                cur.name.trim().take(1).uppercase().ifEmpty { "?" },
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }

            val bodyContent: @Composable (Modifier) -> Unit = { mod ->
                Box(mod.fillMaxSize().background(RpColors.Bg)) {
                    val tr = titleRoute
                    if (tr != null) {
                        TitleScreen(
                            api = api,
                            type = tr.type,
                            id = tr.id,
                            initialSeason = tr.season,
                            initialEpisode = tr.episode,
                            prefs = playbackPrefs,
                            onBack = {
                                titleRoute = null
                                refreshTick++
                            },
                            onPlayStream = { st, hint, ctx ->
                                PlayerActivity.launchStream(context, st.magnet, hint, st.fileIdx, st.file, ctx)
                            },
                        )
                    } else {
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                api = api,
                                profileId = me?.id ?: "default",
                                refreshTick = refreshTick,
                                showSpotlight = isTvOrWide,
                                onOpenTitle = { t, id, s, e -> titleRoute = TitleRoute(t, id, s, e) },
                                onSeeAll = { t, cat ->
                                    browseInitCat = cat
                                    activeTab = when (t) {
                                        "series" -> MainTab.SERIES
                                        "anime" -> MainTab.ANIME
                                        else -> MainTab.MOVIES
                                    }
                                },
                            )
                            MainTab.MOVIES -> BrowseScreen(
                                api = api,
                                type = "movie",
                                initialCat = browseInitCat,
                                showSpotlight = isTvOrWide,
                                onOpenTitle = { t, id, s, e -> titleRoute = TitleRoute(t, id, s, e) },
                            )
                            MainTab.SERIES -> BrowseScreen(
                                api = api,
                                type = "series",
                                initialCat = browseInitCat,
                                showSpotlight = isTvOrWide,
                                onOpenTitle = { t, id, s, e -> titleRoute = TitleRoute(t, id, s, e) },
                            )
                            MainTab.ANIME -> BrowseScreen(
                                api = api,
                                type = "anime",
                                initialCat = browseInitCat,
                                showSpotlight = isTvOrWide,
                                onOpenTitle = { t, id, s, e -> titleRoute = TitleRoute(t, id, s, e) },
                            )
                            MainTab.SEARCH -> SearchScreen(
                                api = api,
                                isKids = me?.maturity == "kids",
                                onOpenTitle = { t, id, s, e -> titleRoute = TitleRoute(t, id, s, e) },
                                onPlayStream = { st, ctx ->
                                    PlayerActivity.launchStream(context, st.magnet, null, st.fileIdx, st.file, ctx)
                                },
                            )
                        }
                    }
                }
            }

            if (isTvOrWide) {
                val compactRail = config.screenHeightDp < 460
                Scaffold(
                    containerColor = RpColors.Bg,
                    snackbarHost = { SnackbarHost(snackbar) },
                ) { pad ->
                    Row(Modifier.fillMaxSize().padding(pad)) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .width(if (compactRail) 68.dp else 78.dp)
                                .fillMaxHeight()
                                .background(RpColors.Bg2),
                        ) {
                            val railMinH = maxHeight
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .heightIn(min = railMinH)
                                    .padding(horizontal = 6.dp, vertical = if (compactRail) 8.dp else 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (compactRail) 3.dp else 6.dp),
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = titleRoute == null && activeTab == tab
                                        val shape = remember { RoundedCornerShape(12.dp) }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .tvFocusRing(shape, onFocused = { previewTab = tab })
                                                .pointerInput(tab) {
                                                    awaitPointerEventScope {
                                                        while (true) {
                                                            val ev = awaitPointerEvent()
                                                            if (ev.type == PointerEventType.Enter) previewTab = tab
                                                        }
                                                    }
                                                }
                                                .background(if (selected) RpColors.AccentSoft else Color.Transparent, shape)
                                                .clickable {
                                                    previewTab = null
                                                    titleRoute = null
                                                    browseInitCat = ""
                                                    activeTab = tab
                                                }
                                                .padding(vertical = if (compactRail) 6.dp else 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) RpColors.Accent else RpColors.Mute,
                                                modifier = Modifier.size(if (compactRail) 18.dp else 20.dp),
                                            )
                                            Text(
                                                tab.label,
                                                color = if (selected) RpColors.Ink else RpColors.Mute,
                                                fontSize = if (compactRail) 9.sp else 10.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.padding(top = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (nowList.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .tvFocusRing(CircleShape)
                                                .background(RpColors.Card, CircleShape)
                                                .clickable { showNowDialog = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.PlayArrow,
                                                contentDescription = "Now streaming",
                                                tint = if (activeCount > 0) RpColors.Good else RpColors.Mute,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .tvFocusRing(CircleShape)
                                            .background(RpColors.Card, CircleShape)
                                            .clickable { showPrefsDialog = true },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.Settings,
                                            contentDescription = "Settings",
                                            tint = RpColors.Ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    val cur = me
                                    if (cur != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .tvFocusRing(CircleShape)
                                                .background(avatarColor(cur.name), CircleShape)
                                                .clickable {
                                                    scope.launch {
                                                        errMsg = ""
                                                        profiles = runCatching { api.getProfiles() }.getOrDefault(profiles)
                                                        stage = AppStage.PROFILES
                                                    }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                cur.name.trim().take(1).uppercase().ifEmpty { "?" },
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        bodyContent(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                Scaffold(
                    containerColor = RpColors.Bg,
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = topBar,
                    bottomBar = {
                        NavigationBar(containerColor = RpColors.Bg2) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = titleRoute == null && activeTab == tab,
                                    onClick = {
                                        titleRoute = null
                                        browseInitCat = ""
                                        activeTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, fontSize = 11.sp) },
                                )
                            }
                        }
                    },
                ) { pad ->
                    bodyContent(Modifier.padding(pad))
                }
            }

            if (showNowDialog) {
                NowStreamingDialog(
                    items = nowList,
                    onPlay = { t ->
                        showNowDialog = false
                        PlayerActivity.launchDirect(context, t.id, t.url, t.file.ifBlank { t.name }, t.ctx.takeIf { it.id.isNotEmpty() })
                    },
                    onStop = { id ->
                        scope.launch {
                            runCatching { api.stopStream(id) }
                            nowList = runCatching { api.getNowPlaying() }.getOrDefault(nowList.filterNot { it.id == id })
                        }
                    },
                    onClearPaused = {
                        scope.launch {
                            nowList.filter { !it.active }.forEach { runCatching { api.stopStream(it.id) } }
                            nowList = runCatching { api.getNowPlaying() }.getOrDefault(emptyList())
                        }
                    },
                    onDismiss = { showNowDialog = false },
                )
            }

            if (showPrefsDialog) {
                PrefsDialog(
                    serverUrl = api.baseUrl,
                    engineLabel = serverCfg.engine,
                    profileName = me?.name ?: "Profile",
                    initial = playbackPrefs,
                    onSave = { updated ->
                        showPrefsDialog = false
                        scope.launch {
                            runCatching { api.savePrefs(updated) }
                                .onSuccess {
                                    playbackPrefs = it.prefs
                                    snackbar.showSnackbar("Preferences saved")
                                }
                                .onFailure { snackbar.showSnackbar(it.message ?: "Failed to save preferences") }
                        }
                    },
                    onSwitchProfile = {
                        showPrefsDialog = false
                        scope.launch {
                            errMsg = ""
                            profiles = runCatching { api.getProfiles() }.getOrDefault(profiles)
                            stage = AppStage.PROFILES
                        }
                    },
                    onChangeServer = {
                        showPrefsDialog = false
                        errMsg = ""
                        stage = AppStage.CONNECT
                    },
                    onDismiss = { showPrefsDialog = false },
                )
            }
        }
    }
}
