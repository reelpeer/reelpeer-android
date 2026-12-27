package org.reelpeer.app.player

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Rational
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import org.reelpeer.app.ReelpeerApp
import org.reelpeer.app.data.NextEpisode
import org.reelpeer.app.data.NextEpisodeHint
import org.reelpeer.app.data.PlayContext
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.StreamPicker
import org.reelpeer.app.data.TitleMeta
import org.reelpeer.app.data.TorrentFileItem
import org.reelpeer.app.ui.ReelpeerTheme
import org.reelpeer.app.ui.RpColors
import org.reelpeer.app.ui.tvFocusRing
import java.util.Locale

data class TrackOption(
    val label: String,
    val group: TrackGroup?,
    val trackIndex: Int,
    val selected: Boolean,
)

class PlayerActivity : ComponentActivity() {
    private var inPip by mutableStateOf(false)
    private var keyTrigger by mutableIntStateOf(0)
    private var lastKeyCode: Int = 0
    private var controlsShownState: Boolean = true
    private var overlayModalOpen: Boolean = false
    private var playerLoading: Boolean = true

    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        val app = application as ReelpeerApp
        val api = app.api
        val magnet = intent.getStringExtra(EXTRA_MAGNET).orEmpty()
        val directId = intent.getStringExtra(EXTRA_TORRENT_ID).orEmpty()
        val directUrl = intent.getStringExtra(EXTRA_STREAM_URL).orEmpty()
        val directFile = intent.getStringExtra(EXTRA_FILE_NAME).orEmpty()
        val fileIdx = if (intent.hasExtra(EXTRA_FILE_IDX)) intent.getIntExtra(EXTRA_FILE_IDX, -1).takeIf { it >= 0 } else null
        val hint = intent.getStringExtra(EXTRA_HINT_JSON)?.let {
            runCatching { api.json.decodeFromString<NextEpisodeHint>(it) }.getOrNull()
        }
        val initialCtx = intent.getStringExtra(EXTRA_CTX_JSON)?.let {
            runCatching { api.json.decodeFromString<PlayContext>(it) }.getOrNull()
        }

        val canPip = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

        setContent {
            ReelpeerTheme {
                PlayerScreen(
                    api = api,
                    initialMagnet = magnet,
                    initialTorrentId = directId,
                    initialStreamUrl = directUrl,
                    initialFileName = directFile,
                    initialFileIdx = fileIdx,
                    initialHint = hint,
                    initialCtx = initialCtx,
                    inPip = inPip,
                    canPip = canPip,
                    keyTick = keyTrigger,
                    keyCode = lastKeyCode,
                    onUiStateSync = { shown, modal, loading ->
                        controlsShownState = shown
                        overlayModalOpen = modal
                        playerLoading = loading
                    },
                    onEnterPip = { enterPip() },
                    onOpenExternal = { url -> openExternalPlayer(url) },
                    onExit = { finish() },
                )
            }
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !inPip) hideSystemBars()
    }

    private fun enterPip() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPip = isInPictureInPictureMode
    }

    private fun openExternalPlayer(url: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), "video/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching {
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(Intent.createChooser(intent, "Open stream with"))
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(this, "No external video player installed (e.g. VLC or MX Player)", Toast.LENGTH_LONG).show()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val code = event.keyCode
            // Always handle dedicated media keys
            if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                code == KeyEvent.KEYCODE_MEDIA_PLAY ||
                code == KeyEvent.KEYCODE_MEDIA_PAUSE ||
                code == KeyEvent.KEYCODE_SPACE ||
                code == KeyEvent.KEYCODE_MEDIA_REWIND ||
                code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            ) {
                lastKeyCode = code
                keyTrigger++
                return true
            }
            // When controls are hidden during playback, D-pad wakes controls (Left/Right also seek +-10s)
            if (!playerLoading && !overlayModalOpen && !controlsShownState) {
                if (code == KeyEvent.KEYCODE_DPAD_CENTER ||
                    code == KeyEvent.KEYCODE_ENTER ||
                    code == KeyEvent.KEYCODE_DPAD_UP ||
                    code == KeyEvent.KEYCODE_DPAD_DOWN ||
                    code == KeyEvent.KEYCODE_DPAD_LEFT ||
                    code == KeyEvent.KEYCODE_DPAD_RIGHT
                ) {
                    lastKeyCode = code
                    keyTrigger++
                    return true
                }
            }
            // When controls are visible (and no dialog is open), Back hides controls first; other D-pad keys reset auto-hide
            if (!playerLoading && !overlayModalOpen && controlsShownState) {
                if (code == KeyEvent.KEYCODE_BACK) {
                    lastKeyCode = KeyEvent.KEYCODE_BACK
                    keyTrigger++
                    return true
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP ||
                    code == KeyEvent.KEYCODE_DPAD_DOWN ||
                    code == KeyEvent.KEYCODE_DPAD_LEFT ||
                    code == KeyEvent.KEYCODE_DPAD_RIGHT ||
                    code == KeyEvent.KEYCODE_DPAD_CENTER ||
                    code == KeyEvent.KEYCODE_ENTER
                ) {
                    lastKeyCode = 0 // wake timer only; let Compose navigate focus!
                    keyTrigger++
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    companion object {
        private const val EXTRA_MAGNET = "magnet"
        private const val EXTRA_TORRENT_ID = "torrent_id"
        private const val EXTRA_STREAM_URL = "stream_url"
        private const val EXTRA_FILE_NAME = "file_name"
        private const val EXTRA_FILE_IDX = "file_idx"
        private const val EXTRA_HINT_JSON = "hint_json"
        private const val EXTRA_CTX_JSON = "ctx_json"

        fun launchStream(
            context: Context,
            magnet: String,
            hint: NextEpisodeHint? = null,
            fileIdx: Int? = null,
            fileName: String? = null,
            ctx: PlayContext? = null,
        ) {
            val api = (context.applicationContext as ReelpeerApp).api
            val i = Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MAGNET, magnet)
                if (fileIdx != null) putExtra(EXTRA_FILE_IDX, fileIdx)
                if (!fileName.isNullOrBlank()) putExtra(EXTRA_FILE_NAME, fileName)
                if (hint != null) putExtra(EXTRA_HINT_JSON, api.json.encodeToString(hint))
                if (ctx != null) putExtra(EXTRA_CTX_JSON, api.json.encodeToString(ctx))
            }
            context.startActivity(i)
        }

        fun launchDirect(
            context: Context,
            torrentId: String,
            streamUrl: String,
            fileName: String,
            ctx: PlayContext? = null,
        ) {
            val api = (context.applicationContext as ReelpeerApp).api
            val i = Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_TORRENT_ID, torrentId)
                putExtra(EXTRA_STREAM_URL, streamUrl)
                putExtra(EXTRA_FILE_NAME, fileName)
                if (ctx != null) putExtra(EXTRA_CTX_JSON, api.json.encodeToString(ctx))
            }
            context.startActivity(i)
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerScreen(
    api: org.reelpeer.app.data.ReelpeerApi,
    initialMagnet: String,
    initialTorrentId: String,
    initialStreamUrl: String,
    initialFileName: String,
    initialFileIdx: Int?,
    initialHint: NextEpisodeHint?,
    initialCtx: PlayContext?,
    inPip: Boolean,
    canPip: Boolean,
    keyTick: Int,
    keyCode: Int,
    onUiStateSync: (shown: Boolean, modal: Boolean, loading: Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onOpenExternal: (String) -> Unit,
    onExit: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var stageText by remember { mutableStateOf("Preparing stream…") }
    var prebufPct by remember { mutableIntStateOf(0) }
    var skipPrebuf by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf("") }

    var torrentId by remember { mutableStateOf(initialTorrentId) }
    var streamUrl by remember { mutableStateOf(initialStreamUrl) }
    var titleText by remember { mutableStateOf(initialCtx?.label?.ifBlank { initialCtx.name } ?: initialFileName) }
    var currentCtx by remember { mutableStateOf(initialCtx) }
    var loadingMeta by remember(currentCtx?.type, currentCtx?.id) {
        mutableStateOf(
            currentCtx?.takeIf { it.type.isNotBlank() && it.id.isNotBlank() }
                ?.let { api.peekMeta(it.type, it.id) },
        )
    }

    LaunchedEffect(currentCtx?.type, currentCtx?.id) {
        val c = currentCtx ?: return@LaunchedEffect
        if (c.type.isBlank() || c.id.isBlank()) return@LaunchedEffect
        if (loadingMeta != null && loadingMeta?.id == c.id) return@LaunchedEffect
        runCatching { api.getMeta(c.type, c.id) }.onSuccess { loadingMeta = it }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragPosMs by remember { mutableLongStateOf(0L) }

    var showControls by remember { mutableStateOf(true) }
    var wakeTick by remember { mutableIntStateOf(0) }
    val playBtnFocus = remember { FocusRequester() }
    val skipBtnFocus = remember { FocusRequester() }
    val backErrFocus = remember { FocusRequester() }

    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var trackDialogKind by remember { mutableStateOf<String?>(null) }
    var extSubName by remember { mutableStateOf("") }

    var packFiles by remember { mutableStateOf<List<TorrentFileItem>>(emptyList()) }
    var activePackIdx by remember { mutableStateOf<Int?>(null) }
    var showPackDialog by remember { mutableStateOf(false) }

    var nextEp by remember { mutableStateOf<NextEpisode?>(null) }
    var nextCountdown by remember { mutableIntStateOf(-1) }
    var prefs by remember { mutableStateOf(PlaybackPrefs()) }

    var pendingResumeMs by remember { mutableLongStateOf(0L) }
    var lastProgressReport by remember { mutableLongStateOf(0L) }

    val exoPlayer = remember {
        val httpFactory = OkHttpDataSource.Factory(api.streamClient)
        val dsFactory = DefaultDataSource.Factory(context, httpFactory)
        val renderers = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setExceedVideoConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .build()
        }
        ExoPlayer.Builder(context, renderers)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dsFactory))
            .setTrackSelector(trackSelector)
            .build()
    }

    fun applyExternalSubtitle(uri: Uri?) {
        if (streamUrl.isBlank()) return
        val curPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exoPlayer.playWhenReady
        if (uri == null) {
            extSubName = ""
            exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl), curPos)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = wasPlaying
            return
        }
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "External subtitle"
        val mime = if (displayName.lowercase(Locale.US).endsWith(".vtt")) {
            MimeTypes.TEXT_VTT
        } else {
            MimeTypes.APPLICATION_SUBRIP
        }
        extSubName = displayName
        val subCfg = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(mime)
            .setLanguage("und")
            .setLabel(displayName)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val item = MediaItem.Builder()
            .setUri(streamUrl)
            .setSubtitleConfigurations(listOf(subCfg))
            .build()
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        exoPlayer.setMediaItem(item, curPos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
        Toast.makeText(context, "Loaded subtitle: $displayName", Toast.LENGTH_SHORT).show()
    }

    val subFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            applyExternalSubtitle(uri)
            trackDialogKind = null
        }
    }

    fun reportProgress(forceEnd: Boolean = false) {
        val ctx = currentCtx ?: return
        if (ctx.type.isEmpty() || ctx.id.isEmpty()) return
        val dur = exoPlayer.duration.takeIf { it > 0 } ?: return
        val pos = if (forceEnd) dur else exoPlayer.currentPosition.coerceAtLeast(0L)
        lastProgressReport = System.currentTimeMillis()
        scope.launch {
            runCatching { api.saveProgress(ctx, pos / 1000.0, dur / 1000.0) }
        }
    }

    fun extractTracks(tracks: Tracks) {
        val auds = mutableListOf<TrackOption>()
        val subs = mutableListOf<TrackOption>()
        for (group in tracks.groups) {
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        if (!group.isTrackSupported(i)) continue
                        val fmt = group.getTrackFormat(i)
                        val lang = fmt.language?.let { Locale(it).displayLanguage }?.ifBlank { null }
                        val lbl = listOfNotNull(fmt.label, lang, fmt.sampleMimeType?.substringAfter("/")?.uppercase())
                            .distinct()
                            .joinToString(" · ")
                            .ifBlank { "Audio ${auds.size + 1}" }
                        auds.add(TrackOption(lbl, group.mediaTrackGroup, i, group.isTrackSelected(i)))
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        if (!group.isTrackSupported(i)) continue
                        val fmt = group.getTrackFormat(i)
                        val lang = fmt.language?.let { Locale(it).displayLanguage }?.ifBlank { null }
                        val lbl = listOfNotNull(fmt.label, lang)
                            .distinct()
                            .joinToString(" · ")
                            .ifBlank { "Subtitle ${subs.size + 1}" }
                        subs.add(TrackOption(lbl, group.mediaTrackGroup, i, group.isTrackSelected(i)))
                    }
                }
            }
        }
        audioTracks = auds
        subTracks = subs
    }

    fun startMedia(url: String, ih: String, file: String, ctx: PlayContext?) {
        val resolved = api.resolveUrl(url)
        streamUrl = resolved
        torrentId = ih
        currentCtx = ctx
        titleText = ctx?.label?.ifBlank { ctx.name } ?: file.ifBlank { "Playing" }
        loading = false
        errorMsg = ""
        extSubName = ""
        nextCountdown = -1
        nextEp = null

        scope.launch {
            // Check saved resume position
            val key = StreamPicker.progressKey(ctx)
            if (key != null) {
                val prog = runCatching { api.getProgress() }.getOrDefault(emptyList()).find { it.key == key }
                pendingResumeMs = if (prog != null && !prog.watched && prog.pos > 30 && (prog.dur <= 0 || prog.pos < prog.dur - 30)) {
                    ((prog.pos - 3.0) * 1000.0).toLong().coerceAtLeast(0L)
                } else 0L
            }
            // Fetch season-pack files
            if (ih.isNotBlank()) {
                runCatching { api.getFiles(ih) }.onSuccess { fr ->
                    packFiles = fr.files
                    activePackIdx = fr.active
                }
            }
            // Fetch next episode
            if (ctx != null && (ctx.type == "series" || ctx.type == "anime")) {
                nextEp = runCatching {
                    api.getNextEpisode(ctx.type, ctx.id, ctx.season, ctx.episode, ctx.ep)
                }.getOrNull()
            }
        }

        exoPlayer.setMediaItem(MediaItem.fromUri(resolved))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    suspend fun waitPrebuffer(ih: String) {
        skipPrebuf = false
        prebufPct = 0
        stageText = "Buffering stream…"
        runCatching { api.startPrebuffer(ih) }
        for (i in 0 until 240) {
            if (skipPrebuf) break
            val st = runCatching { api.prebufferStatus(ih) }.getOrNull() ?: break
            prebufPct = st.pct
            if (st.finished || st.error != null) break
            delay(1000)
        }
    }

    fun playMagnet(magnet: String, hint: NextEpisodeHint?, fIdx: Int?, fName: String?, ctx: PlayContext?) {
        scope.launch {
            loading = true
            errorMsg = ""
            stageText = "Adding torrent & finding peers…"
            exoPlayer.stop()
            try {
                val res = api.play(magnet, hint, fIdx, fName, ctx)
                waitPrebuffer(res.id)
                startMedia(res.url, res.id, res.file, res.ctx.takeIf { it.id.isNotEmpty() } ?: ctx)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loading = false
                errorMsg = e.message ?: "Failed to start stream"
            }
        }
    }

    fun playNextEpisode(nxt: NextEpisode) {
        nextCountdown = -1
        scope.launch {
            loading = true
            errorMsg = ""
            stageText = "Loading ${nxt.short.ifBlank { nxt.label }}…"
            exoPlayer.stop()
            try {
                if (torrentId.isNotBlank()) {
                    val sw = runCatching { api.switchFile(torrentId, hint = nxt.hint, ctx = nxt.ctx) }.getOrNull()
                    if (sw != null && sw.matched && sw.url.isNotBlank()) {
                        waitPrebuffer(sw.id)
                        startMedia(sw.url, sw.id, sw.file, sw.ctx.takeIf { it.id.isNotEmpty() } ?: nxt.ctx)
                        return@launch
                    }
                }
                val c = nxt.ctx
                val anime = c.type == "anime"
                val q = if (anime) "${StreamPicker.cleanName(StreamPicker.animeBase(c.name))} %02d".format(c.ep ?: 1)
                else "${StreamPicker.cleanName(c.name)} S%02dE%02d".format(c.season ?: 1, c.episode ?: 1)
                val sr = api.getStreams(c.type, c.id, q, if (anime) null else c.season, if (anime) c.ep else c.episode)
                val best = StreamPicker.pickBest(sr.results, "episode", anime, prefs)
                if (best == null) {
                    loading = false
                    errorMsg = "No matching stream found for ${nxt.label}"
                    return@launch
                }
                val prev = torrentId
                if (prev.isNotBlank()) launch { runCatching { api.stopStream(prev) } }
                val res = api.play(best.magnet, nxt.hint, best.fileIdx, best.file, c)
                waitPrebuffer(res.id)
                startMedia(res.url, res.id, res.file, res.ctx.takeIf { it.id.isNotEmpty() } ?: c)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loading = false
                errorMsg = e.message ?: "Could not start next episode"
            }
        }
    }

    // Initial bootstrap
    LaunchedEffect(Unit) {
        launch { prefs = runCatching { api.getSettings().prefs }.getOrDefault(PlaybackPrefs()) }
        if (initialStreamUrl.isNotBlank()) {
            startMedia(initialStreamUrl, initialTorrentId, initialFileName, initialCtx)
        } else if (initialMagnet.isNotBlank()) {
            playMagnet(initialMagnet, initialHint, initialFileIdx, initialFileName.ifBlank { null }, initialCtx)
        } else {
            loading = false
            errorMsg = "Nothing to play"
        }
    }

    // ExoPlayer listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) reportProgress()
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    if (pendingResumeMs > 0) {
                        val target = pendingResumeMs
                        pendingResumeMs = 0L
                        exoPlayer.seekTo(target)
                    }
                    extractTracks(exoPlayer.currentTracks)
                }
                if (state == Player.STATE_ENDED) {
                    reportProgress(forceEnd = true)
                    if (nextEp != null) nextCountdown = 10
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                extractTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                val raw = error.localizedMessage ?: "Playback error"
                errorMsg = if (raw.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) || raw.contains("video/hevc", ignoreCase = true)) {
                    "This device can't decode this HEVC/10-bit video stream. Pick an H.264 release, disable 'Allow HEVC' in Settings, or open in VLC.\n\n($raw)"
                } else {
                    "$raw — try Open in external player."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            reportProgress()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Position ticker + periodic progress sync
    LaunchedEffect(exoPlayer) {
        while (true) {
            if (!dragging && exoPlayer.duration > 0) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration
                if (isPlaying && positionMs > 5000L && System.currentTimeMillis() - lastProgressReport > 10_000L) {
                    reportProgress()
                }
            }
            delay(500)
        }
    }

    // Keep Activity informed of overlay state for TV remote key routing
    LaunchedEffect(showControls, trackDialogKind, showPackDialog, loading, errorMsg) {
        onUiStateSync(showControls && errorMsg.isEmpty(), trackDialogKind != null || showPackDialog, loading || errorMsg.isNotEmpty())
    }

    // Auto-focus Play/Pause when controls appear so TV D-pad works immediately
    LaunchedEffect(showControls, loading, errorMsg, inPip) {
        if (showControls && !loading && errorMsg.isEmpty() && !inPip) {
            delay(40)
            runCatching { playBtnFocus.requestFocus() }
        } else if (loading) {
            delay(40)
            runCatching { skipBtnFocus.requestFocus() }
        } else if (errorMsg.isNotEmpty()) {
            delay(40)
            runCatching { backErrFocus.requestFocus() }
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(showControls, isPlaying, wakeTick, trackDialogKind, showPackDialog) {
        if (showControls && isPlaying && trackDialogKind == null && !showPackDialog && nextCountdown < 0) {
            delay(5000)
            showControls = false
        }
    }

    // Next episode countdown
    LaunchedEffect(nextCountdown) {
        if (nextCountdown > 0) {
            delay(1000)
            nextCountdown--
        } else if (nextCountdown == 0) {
            nextEp?.let { playNextEpisode(it) }
        }
    }

    // Hardware media/keyboard/TV D-pad shortcuts
    LaunchedEffect(keyTick) {
        if (keyTick == 0) return@LaunchedEffect
        wakeTick++
        when (keyCode) {
            0 -> { /* focus navigation inside visible controls: timer already bumped */ }
            KeyEvent.KEYCODE_BACK -> showControls = false
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                showControls = true
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                showControls = true
                exoPlayer.play()
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                showControls = true
                exoPlayer.pause()
            }
            KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_LEFT -> {
                showControls = true
                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                showControls = true
                exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                showControls = true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(loading, errorMsg) {
                detectTapGestures {
                    if (!loading && errorMsg.isEmpty()) {
                        showControls = !showControls
                        wakeTick++
                    }
                }
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Buffering spinner
        if (isBuffering && !loading && errorMsg.isEmpty()) {
            CircularProgressIndicator(
                color = RpColors.Accent,
                modifier = Modifier.align(Alignment.Center).size(48.dp),
            )
        }

        // Pre-buffering screen (rich cinema backdrop + title info/summary + progress bar)
        if (loading) {
            val c = currentCtx
            val m = loadingMeta
            val backdropUrl = m?.background.orEmpty()
                .ifBlank { c?.background.orEmpty() }
                .ifBlank { m?.poster.orEmpty() }
                .ifBlank { c?.poster.orEmpty() }
            val posterUrl = m?.poster.orEmpty().ifBlank { c?.poster.orEmpty() }
            val displayTitle = m?.name.orEmpty().ifBlank { c?.name.orEmpty() }.ifBlank { titleText }
            val epLabel = c?.label?.takeIf { it.isNotBlank() && it != displayTitle && it != m?.year }.orEmpty()
            val epOverview = remember(m, c?.season, c?.episode, c?.ep) {
                if (m == null || c == null) ""
                else when (c.type) {
                    "series" -> m.seasons.find { it.season == c.season }
                        ?.episodes?.find { it.e == c.episode }?.overview.orEmpty()
                    "anime" -> m.seasons.firstOrNull()
                        ?.episodes?.find { it.e == c.ep }?.overview.orEmpty()
                    else -> ""
                }
            }
            val summaryText = epOverview.ifBlank { m?.description.orEmpty() }

            Box(
                Modifier.fillMaxSize().background(RpColors.Bg),
                contentAlignment = Alignment.Center,
            ) {
                if (backdropUrl.startsWith("https://")) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(0.36f),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to RpColors.Bg.copy(alpha = 0.94f),
                                    0.55f to RpColors.Bg.copy(alpha = 0.78f),
                                    1.0f to RpColors.Bg.copy(alpha = 0.55f),
                                ),
                            ),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to RpColors.Bg.copy(alpha = 0.55f),
                                    0.5f to Color.Transparent,
                                    1.0f to RpColors.Bg.copy(alpha = 0.96f),
                                ),
                            ),
                    )
                }

                Row(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (posterUrl.startsWith("https://")) {
                        Box(
                            modifier = Modifier
                                .width(132.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RpColors.Card2)
                                .border(1.dp, RpColors.Line, RoundedCornerShape(14.dp)),
                        ) {
                            AsyncImage(
                                model = posterUrl,
                                contentDescription = displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = displayTitle,
                            color = RpColors.Ink,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (epLabel.isNotBlank()) {
                            Text(
                                text = epLabel,
                                color = RpColors.Accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (m != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (m.rating.isNotBlank()) {
                                    Text("★ ${m.rating}", color = RpColors.Mid, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                    Text(f, color = RpColors.Mute, fontSize = 12.sp)
                                }
                                if (m.genres.isNotEmpty()) {
                                    Text(
                                        m.genres.take(3).joinToString(" · "),
                                        color = RpColors.Mute,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (summaryText.isNotBlank()) {
                            Text(
                                text = summaryText,
                                color = Color(0xFFD2DCE8),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stageText,
                                color = RpColors.Mute,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (prebufPct > 0) {
                                Text(
                                    text = "$prebufPct%",
                                    color = RpColors.Accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (prebufPct > 0) {
                            LinearProgressIndicator(
                                progress = { (prebufPct / 100f).coerceIn(0.02f, 1f) },
                                color = RpColors.Accent,
                                trackColor = RpColors.Line,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = RpColors.Accent,
                                trackColor = RpColors.Line,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { skipPrebuf = true },
                                modifier = Modifier
                                    .focusRequester(skipBtnFocus)
                                    .tvFocusRing(RoundedCornerShape(20.dp)),
                            ) {
                                Text("Skip waiting")
                            }
                            OutlinedButton(
                                onClick = onExit,
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(20.dp)),
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // Error overlay
        if (errorMsg.isNotBlank() && !loading) {
            Box(
                Modifier.fillMaxSize().background(Color(0xE60B0F14)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Playback error", color = RpColors.Bad, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(errorMsg, color = RpColors.Ink, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (streamUrl.isNotBlank()) {
                            Button(onClick = { onOpenExternal(streamUrl) }) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Open in external player")
                            }
                        }
                        OutlinedButton(onClick = onExit, modifier = Modifier.focusRequester(backErrFocus)) { Text("Back") }
                    }
                }
            }
        }

        // Unified Touch + TV D-pad Controls Overlay
        if (showControls && !inPip && !loading && errorMsg.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xB8000000), Color.Transparent, Color.Transparent, Color(0xCC000000)),
                        ),
                    ),
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onExit, modifier = Modifier.tvFocusRing(CircleShape)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = titleText,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (packFiles.size > 1) {
                        IconButton(onClick = { showPackDialog = true }, modifier = Modifier.tvFocusRing(CircleShape)) {
                            Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "Files in pack", tint = Color.White)
                        }
                    }
                    if (audioTracks.size > 1) {
                        IconButton(onClick = { trackDialogKind = "audio" }, modifier = Modifier.tvFocusRing(CircleShape)) {
                            Icon(Icons.Default.Audiotrack, contentDescription = "Audio track", tint = Color.White)
                        }
                    }
                    if (subTracks.isNotEmpty()) {
                        val subOn = subTracks.any { it.selected }
                        IconButton(onClick = { trackDialogKind = "subs" }, modifier = Modifier.tvFocusRing(CircleShape)) {
                            Icon(
                                Icons.Default.Subtitles,
                                contentDescription = "Subtitles",
                                tint = if (subOn) RpColors.Accent else Color.White,
                            )
                        }
                    }
                    if (streamUrl.isNotBlank()) {
                        IconButton(onClick = { onOpenExternal(streamUrl) }, modifier = Modifier.tvFocusRing(CircleShape)) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in VLC / external", tint = Color.White)
                        }
                    }
                    if (canPip) {
                        IconButton(onClick = onEnterPip, modifier = Modifier.tvFocusRing(CircleShape)) {
                            Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                        }
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            wakeTick++
                        },
                        modifier = Modifier.size(52.dp).tvFocusRing(CircleShape),
                    ) {
                        Icon(Icons.Default.Replay10, contentDescription = "Back 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Surface(
                        color = Color(0x99000000),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(68.dp)
                            .focusRequester(playBtnFocus)
                            .tvFocusRing(CircleShape)
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                wakeTick++
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                            wakeTick++
                        },
                        modifier = Modifier.size(52.dp).tvFocusRing(CircleShape),
                    ) {
                        Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    val nxt = nextEp
                    if (nxt != null) {
                        IconButton(
                            onClick = { playNextEpisode(nxt) },
                            modifier = Modifier.size(52.dp).tvFocusRing(CircleShape),
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next: ${nxt.label}", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }

                // Bottom seekbar (touch-draggable AND Android TV D-pad focusable & scrubbable!)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    val shownPos = if (dragging) dragPosMs else positionMs
                    val maxDur = durationMs.coerceAtLeast(1L)
                    TvSeekBar(
                        positionMs = shownPos,
                        durationMs = maxDur,
                        onPreview = { pos ->
                            dragging = true
                            dragPosMs = pos
                            wakeTick++
                        },
                        onCommit = { pos ->
                            dragging = false
                            exoPlayer.seekTo(pos)
                            positionMs = pos
                            wakeTick++
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            StreamPicker.formatTime(shownPos / 1000.0) + if (dragging) "  (scrubbing)" else "",
                            color = if (dragging) RpColors.Accent else Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (dragging) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text(
                            if (durationMs > 0) StreamPicker.formatTime(durationMs / 1000.0) else "—",
                            color = Color(0xCCFFFFFF),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Next-episode 10s auto-advance popup
        val nxt = nextEp
        if (nxt != null && nextCountdown >= 0 && !inPip) {
            Surface(
                color = Color(0xF00B0F14),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RpColors.Line),
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Up next · ${nxt.label}", color = RpColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Playing in ${nextCountdown}s…", color = RpColors.Mute, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { playNextEpisode(nxt) }) { Text("▶ Play now") }
                        OutlinedButton(onClick = { nextCountdown = -1 }) { Text("Cancel") }
                    }
                }
            }
        }

        // Native Audio / Subtitle Track Picker Dialog
        val tk = trackDialogKind
        if (tk != null) {
            val list = if (tk == "audio") audioTracks else subTracks
            Dialog(onDismissRequest = { trackDialogKind = null }) {
                Surface(
                    color = RpColors.Card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RpColors.Line),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (tk == "audio") "Audio track" else "Subtitles",
                                color = RpColors.Ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { trackDialogKind = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (tk == "subs") {
                                item {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    subFilePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*"))
                                                }.onFailure {
                                                    Toast.makeText(context, "No file picker available on this device", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).tvFocusRing(RoundedCornerShape(20.dp)),
                                        ) {
                                            Text(
                                                if (extSubName.isBlank()) "Load .srt / .vtt file" else "Change subtitle file",
                                                fontSize = 12.sp,
                                            )
                                        }
                                        if (extSubName.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    applyExternalSubtitle(null)
                                                    trackDialogKind = null
                                                },
                                                modifier = Modifier.tvFocusRing(RoundedCornerShape(20.dp)),
                                            ) {
                                                Text("Remove", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                                val noneSelected = list.none { it.selected }
                                item {
                                    TrackChoiceRow("Off", noneSelected) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        trackDialogKind = null
                                    }
                                }
                            }
                            itemsIndexed(list) { _, opt ->
                                TrackChoiceRow(opt.label, opt.selected) {
                                    val g = opt.group ?: return@TrackChoiceRow
                                    val b = exoPlayer.trackSelectionParameters.buildUpon()
                                    if (tk == "subs") b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    b.setOverrideForType(TrackSelectionOverride(g, opt.trackIndex))
                                    exoPlayer.trackSelectionParameters = b.build()
                                    trackDialogKind = null
                                }
                            }
                        }
                    }
                }
            }
        }

        // Season-pack file picker (nested overlay — closing returns to active playback!)
        if (showPackDialog) {
            Dialog(onDismissRequest = { showPackDialog = false }) {
                Surface(
                    color = RpColors.Card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RpColors.Line),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Files (${packFiles.size})", color = RpColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { showPackDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(packFiles) { idx, f ->
                                val isCur = f.idx == activePackIdx
                                TrackChoiceRow("#${idx + 1}  ${f.name} (${f.size})", isCur) {
                                    showPackDialog = false
                                    if (isCur) return@TrackChoiceRow
                                    scope.launch {
                                        loading = true
                                        stageText = "Switching to ${f.name}…"
                                        exoPlayer.stop()
                                        try {
                                            val sw = api.switchFile(torrentId, idx = f.idx, ctx = currentCtx)
                                            waitPrebuffer(sw.id)
                                            startMedia(sw.url, sw.id, sw.file, sw.ctx.takeIf { it.id.isNotEmpty() } ?: currentCtx)
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            loading = false
                                            errorMsg = e.message ?: "Failed to switch file"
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
private fun TvSeekBar(
    positionMs: Long,
    durationMs: Long,
    onPreview: (Long) -> Unit,
    onCommit: (Long) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    var barWidthPx by remember { mutableIntStateOf(1) }
    var pendingMs by remember { mutableStateOf<Long?>(null) }
    var scrubTick by remember { mutableIntStateOf(0) }

    // Commit debounced D-pad scrub after 650ms idle (avoids torrent thrashing on rapid taps)
    LaunchedEffect(scrubTick) {
        val target = pendingMs ?: return@LaunchedEffect
        delay(650)
        if (pendingMs == target) {
            pendingMs = null
            onCommit(target)
        }
    }

    val frac = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val trackHeight = if (focused) 8.dp else 5.dp
    val thumbSize = if (focused) 20.dp else 14.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (focused) Modifier.border(2.dp, RpColors.Accent, RoundedCornerShape(10.dp)).background(Color(0x332F9BFF)) else Modifier)
            .padding(horizontal = 10.dp)
            .onFocusChanged {
                focused = it.isFocused
                if (!it.isFocused && pendingMs != null) {
                    val t = pendingMs!!
                    pendingMs = null
                    onCommit(t)
                }
            }
            .onPreviewKeyEvent { ev ->
                if (!focused || ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val step = if (ev.nativeKeyEvent.repeatCount >= 4) 30_000L else 15_000L
                when (ev.key) {
                    Key.DirectionLeft -> {
                        val next = ((pendingMs ?: positionMs) - step).coerceIn(0L, durationMs)
                        pendingMs = next
                        scrubTick++
                        onPreview(next)
                        true
                    }
                    Key.DirectionRight -> {
                        val next = ((pendingMs ?: positionMs) + step).coerceIn(0L, durationMs)
                        pendingMs = next
                        scrubTick++
                        onPreview(next)
                        true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        val t = pendingMs
                        if (t != null) {
                            pendingMs = null
                            onCommit(t)
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val target = ((offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f) * durationMs).toLong()
                    pendingMs = null
                    onCommit(target)
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        pendingMs?.let {
                            pendingMs = null
                            onCommit(it)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val target = ((change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f) * durationMs).toLong()
                        pendingMs = target
                        onPreview(target)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Inactive track
        Box(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0x55FFFFFF)),
        )
        // Active track
        Box(
            Modifier
                .fillMaxWidth(frac)
                .height(trackHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(RpColors.Accent),
        )
        // Thumb
        val thumbOffsetDp = with(androidx.compose.ui.platform.LocalDensity.current) {
            ((barWidthPx * frac) - (thumbSize.toPx() / 2f)).coerceIn(0f, (barWidthPx - thumbSize.toPx()).coerceAtLeast(0f)).toDp()
        }
        Box(
            Modifier
                .padding(start = thumbOffsetDp)
                .size(thumbSize)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, RpColors.Accent, CircleShape),
        )
    }
}

@Composable
private fun TrackChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        color = if (selected) Color(0x262F9BFF) else RpColors.Bg2,
        shape = shape,
        border = BorderStroke(1.dp, if (selected) RpColors.Accent else RpColors.Line),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                color = if (selected) RpColors.Accent else RpColors.Ink,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.Check, contentDescription = null, tint = RpColors.Accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
