package org.reelpeer.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

object RpColors {
    val Bg = Color(0xFF0B0F14)
    val Bg2 = Color(0xFF10161D)
    val Card = Color(0xFF131A22)
    val Card2 = Color(0xFF1A232E)
    val Line = Color(0xFF233040)
    val Ink = Color(0xFFE9EEF5)
    val Mute = Color(0xFF8B9BB0)
    val Accent = Color(0xFF2F9BFF)
    val AccentSoft = Color(0x282F9BFF)
    val Good = Color(0xFF2ECC71)
    val Mid = Color(0xFFF1C40F)
    val Bad = Color(0xFFE74C3C)
}

private val ReelpeerColorScheme = darkColorScheme(
    primary = RpColors.Accent,
    onPrimary = Color(0xFF04121F),
    primaryContainer = Color(0xFF18314A),
    onPrimaryContainer = RpColors.Ink,
    secondary = RpColors.Accent,
    onSecondary = Color(0xFF04121F),
    secondaryContainer = Color(0xFF1C2A3A),
    onSecondaryContainer = RpColors.Ink,
    background = RpColors.Bg,
    onBackground = RpColors.Ink,
    surface = RpColors.Card,
    onSurface = RpColors.Ink,
    surfaceVariant = RpColors.Card2,
    onSurfaceVariant = RpColors.Mute,
    outline = RpColors.Line,
    error = RpColors.Bad,
    onError = Color.White,
)

@Composable
fun ReelpeerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReelpeerColorScheme,
        content = content,
    )
}

/**
 * Clean rounded focus ring clipped to [shape] so rectangular ripple/focus scrims never bleed outside
 * curved corners. Must be placed BEFORE .clickable() on clickable containers.
 */
fun Modifier.tvFocusRing(
    shape: Shape = RoundedCornerShape(12.dp),
    onFocused: (() -> Unit)? = null,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .clip(shape)
        .then(if (focused) Modifier.border(2.dp, RpColors.Accent, shape) else Modifier)
        .onFocusChanged {
            val now = it.isFocused || it.hasFocus
            if (now && !focused) onFocused?.invoke()
            focused = now
        }
}

fun avatarColor(name: String): Color {
    var h = 0
    for (c in name.ifEmpty { "?" }) {
        h = (h * 31 + c.code) % 360
    }
    return Color.hsl(h.toFloat(), 0.55f, 0.42f)
}

fun seedColor(seeds: Int): Color = when {
    seeds >= 50 -> RpColors.Good
    seeds >= 8 -> RpColors.Mid
    else -> RpColors.Bad
}
