package org.reelpeer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import org.reelpeer.app.data.CatalogItem
import org.reelpeer.app.data.NowPlayingItem
import org.reelpeer.app.data.PlaybackPrefs
import org.reelpeer.app.data.ProgressItem
import org.reelpeer.app.data.StreamItem
import org.reelpeer.app.data.StreamPicker

@Composable
fun PosterCard(
    item: CatalogItem,
    onClick: () -> Unit,
    width: Dp = 122.dp,
    onFocused: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = remember { RoundedCornerShape(12.dp) }
    val imgShape = remember { RoundedCornerShape(10.dp) }
    val req = remember(item.poster) {
        if (item.poster.startsWith("https://")) {
            ImageRequest.Builder(context)
                .data(item.poster)
                .size(240, 360)
                .crossfade(false)
                .build()
        } else null
    }
    Column(
        modifier = modifier
            .width(width)
            .tvFocusRing(shape = shape, onFocused = onFocused)
            .then(
                if (onFocused != null) {
                    Modifier.pointerInput(item.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.type == PointerEventType.Enter) onFocused()
                            }
                        }
                    }
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(imgShape)
                .background(RpColors.Card2)
                .border(1.dp, RpColors.Line, imgShape),
        ) {
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = item.name,
                        color = RpColors.Mute,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (item.rating.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xC2090D12))
                        .border(0.5.dp, Color(0x28FFFFFF), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("★", color = RpColors.Mid, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(item.rating, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = item.name,
            color = RpColors.Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
        )
        Text(
            text = item.year.ifBlank { " " },
            color = RpColors.Mute,
            fontSize = 11.sp,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ContinueWatchingCard(
    item: ProgressItem,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val c = item.ctx
    val img = c.background.ifBlank { c.poster }
    val shape = remember { RoundedCornerShape(12.dp) }
    val imgShape = remember { RoundedCornerShape(10.dp) }
    val req = remember(img) {
        if (img.startsWith("https://")) {
            ImageRequest.Builder(context)
                .data(img)
                .size(420, 236)
                .crossfade(false)
                .build()
        } else null
    }
    Column(
        modifier = Modifier
            .width(210.dp)
            .tvFocusRing(shape = shape, onFocused = onFocused)
            .then(
                if (onFocused != null) {
                    Modifier.pointerInput(item.key) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.type == PointerEventType.Enter) onFocused()
                            }
                        }
                    }
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(imgShape)
                .background(RpColors.Card2)
                .border(1.dp, RpColors.Line, imgShape),
        ) {
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = c.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1.0f to Color(0x99000000),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xA60B0F14))
                    .border(1.dp, Color(0x40FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (item.upNext) {
                Text(
                    text = "Up next",
                    color = Color(0xFF04121F),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(RpColors.Accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            } else {
                val frac = (item.pct / 100.0).toFloat().coerceIn(0.03f, 1f)
                LinearProgressIndicator(
                    progress = { frac },
                    color = RpColors.Accent,
                    trackColor = Color(0x80000000),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = c.name,
            color = RpColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val sub = if (item.upNext) {
            listOf(c.label, "Up next").filter { it.isNotBlank() }.joinToString(" · ")
        } else {
            val left = if (item.dur > 0) "${StreamPicker.formatTime(item.dur - item.pos)} left" else ""
            listOf(c.label, left).filter { it.isNotBlank() }.joinToString(" · ")
        }
        Text(
            text = sub.ifBlank { " " },
            color = RpColors.Mute,
            fontSize = 11.sp,
            minLines = 1,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SpotlightBanner(
    item: CatalogItem?,
    extraSummary: String = "",
    extraCert: String = "",
    extraGenres: List<String> = emptyList(),
    extraBackdrop: String = "",
    height: Dp = 126.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val shape = remember { RoundedCornerShape(14.dp) }
    val compact = height <= 104.dp
    val bgUrl = extraBackdrop.ifBlank { item?.background.orEmpty().ifBlank { item?.poster.orEmpty() } }
    val bgReq = remember(bgUrl) {
        if (bgUrl.startsWith("https://")) {
            ImageRequest.Builder(context)
                .data(bgUrl)
                .size(840, 320)
                .crossfade(false)
                .build()
        } else null
    }
    val summary = extraSummary.ifBlank { item?.blurb.orEmpty() }
    val cert = extraCert.ifBlank { item?.cert.orEmpty() }
    val genres = extraGenres.ifEmpty { item?.genres.orEmpty() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(RpColors.Card)
            .border(1.dp, RpColors.Line, shape),
    ) {
        if (item == null) return
        if (bgReq != null) {
            AsyncImage(
                model = bgReq,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.66f)
                    .fillMaxSize()
                    .alpha(0.68f),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to RpColors.Card,
                            0.42f to RpColors.Card,
                            0.72f to RpColors.Card.copy(alpha = 0.62f),
                            1.0f to Color.Transparent,
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(0.64f)
                .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
        ) {
            Text(
                text = item.name,
                color = RpColors.Ink,
                fontSize = if (compact) 16.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.rating.isNotBlank()) {
                    Text("★ ${item.rating}", color = RpColors.Mid, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (cert.isNotBlank()) {
                    Text(
                        cert,
                        color = RpColors.Ink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .border(1.dp, RpColors.Line, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                if (item.year.isNotBlank()) {
                    Text(item.year, color = RpColors.Mute, fontSize = 11.sp)
                }
                val typeTag = when (item.type) {
                    "series" -> "TV"
                    "anime" -> "Anime"
                    else -> "Movie"
                }
                Text(typeTag, color = RpColors.Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (genres.isNotEmpty()) {
                    Text(
                        genres.take(3).joinToString(" · "),
                        color = RpColors.Mute,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    color = Color(0xFFD2DCE8),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = if (compact) 2 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = "Press OK to view details and streams.",
                    color = RpColors.Mute,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CompactPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = remember { RoundedCornerShape(16.dp) }
    Surface(
        color = if (selected) RpColors.AccentSoft else RpColors.Card,
        shape = shape,
        border = BorderStroke(1.dp, if (selected) RpColors.Accent else RpColors.Line),
        modifier = Modifier
            .height(30.dp)
            .tvFocusRing(shape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 11.dp),
        ) {
            Text(
                text = label,
                color = if (selected) RpColors.Ink else RpColors.Mute,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StreamRow(
    stream: StreamItem,
    recommended: Boolean = false,
    onClick: () -> Unit,
) {
    val qn = StreamPicker.detectQuality(stream)
    val shape = remember { RoundedCornerShape(12.dp) }
    Surface(
        color = RpColors.Card,
        shape = shape,
        border = BorderStroke(1.dp, if (recommended) RpColors.Accent else RpColors.Line),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(shape = shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stream.title,
                    color = RpColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (qn.isNotBlank()) {
                        Text(
                            text = qn,
                            color = RpColors.Accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (stream.size.isNotBlank()) {
                        Text(stream.size, color = RpColors.Mute, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(seedColor(stream.seeds)))
                        Spacer(Modifier.width(4.dp))
                        Text("${stream.seeds} seeds", color = RpColors.Mute, fontSize = 11.sp)
                    }
                    if (stream.hevc) {
                        Text("HEVC", color = RpColors.Mute, fontSize = 10.sp)
                    }
                    if (stream.providers.isNotEmpty()) {
                        Text(
                            stream.providers.joinToString(", "),
                            color = RpColors.Mute,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = RpColors.Accent)
        }
    }
}

@Composable
fun PinKeypadDialog(
    title: String,
    subtitle: String = "Enter your 4–8 digit PIN.",
    error: String = "",
    busy: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RpColors.Card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RpColors.Line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, color = RpColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                    }
                }
                Text(subtitle, color = RpColors.Mute, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())

                // PIN dot display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RpColors.Bg2)
                        .border(1.dp, RpColors.Line, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pin.isEmpty()) {
                        Text("4–8 digits", color = RpColors.Mute, fontSize = 13.sp)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(pin.length) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(RpColors.Accent))
                            }
                        }
                    }
                }

                if (error.isNotBlank()) {
                    Text(error, color = RpColors.Bad, fontSize = 13.sp, textAlign = TextAlign.Center)
                }

                // 3x4 keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("Clear", "0", "⌫"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { r ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            r.forEach { key ->
                                val isFn = key == "Clear" || key == "⌫"
                                Surface(
                                    color = RpColors.Bg2,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, RpColors.Line),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .tvFocusRing(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !busy) {
                                            when (key) {
                                                "Clear" -> pin = ""
                                                "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                else -> if (pin.length < 8) pin += key
                                            }
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            color = if (isFn) RpColors.Mute else RpColors.Ink,
                                            fontSize = if (isFn) 14.sp else 20.sp,
                                            fontWeight = if (isFn) FontWeight.SemiBold else FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val v = pin
                        pin = ""
                        onSubmit(v)
                    },
                    enabled = !busy && pin.length >= 4,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (busy) "Checking…" else "Unlock", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NowStreamingDialog(
    items: List<NowPlayingItem>,
    onPlay: (NowPlayingItem) -> Unit,
    onStop: (String) -> Unit,
    onClearPaused: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sorted = items.sortedByDescending { it.active }
    val pausedCount = sorted.count { !it.active }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RpColors.Card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RpColors.Line),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Now streaming (${sorted.size})", color = RpColors.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (pausedCount > 0) {
                            TextButton(onClick = onClearPaused) {
                                Text("Clear paused ($pausedCount)", fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                        }
                    }
                }
                if (sorted.isEmpty()) {
                    Text("No active streams.", color = RpColors.Mute, modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sorted, key = { it.id }) { t ->
                            Surface(
                                color = RpColors.Bg2,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RpColors.Line),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            t.file.ifBlank { t.name },
                                            color = RpColors.Ink,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val meta = buildList {
                                            if (t.mode == "memory") {
                                                add(if (t.active) "RAM ${t.buffered.ifBlank { "0 B" }}" else "Paused")
                                                if (t.active && t.rate > 0) add("${t.rate} kB/s")
                                            } else {
                                                add("${t.progress.toInt()}%")
                                                if (t.rate > 0) add("${t.rate} kB/s")
                                            }
                                            if (t.size.isNotBlank()) add(t.size)
                                            if (t.active) add("${t.seeds} peers")
                                        }.joinToString(" · ")
                                        Text(meta, color = RpColors.Mute, fontSize = 11.sp)
                                    }
                                    if (t.url.isNotBlank()) {
                                        IconButton(onClick = { onPlay(t) }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "Watch", tint = RpColors.Accent)
                                        }
                                    }
                                    IconButton(onClick = { onStop(t.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Stop", tint = RpColors.Mute)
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
fun PrefsDialog(
    serverUrl: String,
    engineLabel: String,
    profileName: String,
    profileAvatar: String = "",
    canChangeAvatar: Boolean = false,
    initial: PlaybackPrefs,
    onChangeAvatar: () -> Unit = {},
    onSave: (PlaybackPrefs) -> Unit,
    onSwitchProfile: () -> Unit,
    onChangeServer: () -> Unit,
    onDismiss: () -> Unit,
) {
    var quality by remember { mutableStateOf(initial.quality) }
    var allow4k by remember { mutableStateOf(initial.allow4k) }
    var allowHevc by remember { mutableStateOf(initial.allowHevc) }
    var avoidCam by remember { mutableStateOf(initial.avoidCam) }
    var english by remember { mutableStateOf(initial.english) }
    var maxMovie by remember { mutableStateOf(initial.maxMovieGb.toString()) }
    var maxEp by remember { mutableStateOf(initial.maxEpisodeGb.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RpColors.Card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RpColors.Line),
            modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            ProfileAvatar(
                                name = profileName,
                                avatar = profileAvatar,
                                size = 34.dp,
                                cornerRadius = 11.dp,
                            )
                            Text(
                                "Settings · $profileName",
                                color = RpColors.Ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.tvFocusRing(RoundedCornerShape(10.dp))) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                        }
                    }
                    Text(
                        "Server: $serverUrl" + if (engineLabel.isNotBlank()) " ($engineLabel)" else "",
                        color = RpColors.Mute,
                        fontSize = 12.sp,
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canChangeAvatar) {
                            OutlinedButton(
                                onClick = onChangeAvatar,
                                modifier = Modifier.fillMaxWidth().tvFocusRing(RoundedCornerShape(20.dp)),
                            ) {
                                Text("Change avatar", fontSize = 12.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSwitchProfile,
                                modifier = Modifier.weight(1f).tvFocusRing(RoundedCornerShape(20.dp)),
                            ) {
                                Text("Switch profile", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onChangeServer,
                                modifier = Modifier.weight(1f).tvFocusRing(RoundedCornerShape(20.dp)),
                            ) {
                                Text("Change server", fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Text("Auto-play quality", color = RpColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("4K", "1080p", "720p", "SD").forEach { q ->
                            FilterChip(
                                selected = quality == q,
                                onClick = { quality = q },
                                label = { Text(q, fontSize = 12.sp) },
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = maxMovie,
                            onValueChange = { maxMovie = it },
                            label = { Text("Max movie GB") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = maxEp,
                            onValueChange = { maxEp = it },
                            label = { Text("Max ep GB") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    PrefCheck("Allow 4K", allow4k) { allow4k = it }
                    PrefCheck("Allow HEVC (x265)", allowHevc) { allowHevc = it }
                    PrefCheck("Avoid CAM / telesync", avoidCam) { avoidCam = it }
                    PrefCheck("English releases only", english) { english = it }
                }
                item {
                    Button(
                        onClick = {
                            onSave(
                                initial.copy(
                                    quality = quality,
                                    allow4k = allow4k,
                                    allowHevc = allowHevc,
                                    avoidCam = avoidCam,
                                    english = english,
                                    maxMovieGb = maxMovie.toDoubleOrNull() ?: initial.maxMovieGb,
                                    maxEpisodeGb = maxEp.toDoubleOrNull() ?: initial.maxEpisodeGb,
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RpColors.Accent),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Text("Save preferences", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = RpColors.Ink, fontSize = 14.sp)
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}
