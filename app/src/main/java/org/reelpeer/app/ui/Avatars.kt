package org.reelpeer.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

data class AvatarPreset(
    val id: String,
    val label: String,
    val gradStart: Color?,
    val gradEnd: Color?,
)

val AVATAR_PRESETS: List<AvatarPreset> = listOf(
    AvatarPreset("", "Initial", null, null),
    AvatarPreset("cat", "Cat", Color(0xFFFF7A3D), Color(0xFFE63946)),
    AvatarPreset("fox", "Fox", Color(0xFFFF9F1C), Color(0xFFD62828)),
    AvatarPreset("panda", "Panda", Color(0xFF2EC4B6), Color(0xFF0F766E)),
    AvatarPreset("owl", "Owl", Color(0xFF6366F1), Color(0xFF4338CA)),
    AvatarPreset("bunny", "Bunny", Color(0xFFFB7185), Color(0xFFDB2777)),
    AvatarPreset("bear", "Bear", Color(0xFFD97706), Color(0xFF92400E)),
    AvatarPreset("alien", "Alien", Color(0xFF34D399), Color(0xFF059669)),
    AvatarPreset("robot", "Robot", Color(0xFF38BDF8), Color(0xFF2563EB)),
    AvatarPreset("ghost", "Ghost", Color(0xFFA78BFA), Color(0xFF6D28D9)),
    AvatarPreset("astro", "Astro", Color(0xFF3B82F6), Color(0xFF1E1B4B)),
    AvatarPreset("crown", "Royal", Color(0xFFFBBF24), Color(0xFFD97706)),
    AvatarPreset("cinema", "Cinema", Color(0xFFF43F5E), Color(0xFF9F1239)),
    AvatarPreset("gamepad", "Gamer", Color(0xFFC084FC), Color(0xFF9333EA)),
    AvatarPreset("rocket", "Rocket", Color(0xFF60A5FA), Color(0xFF1D4ED8)),
    AvatarPreset("music", "Music", Color(0xFF2DD4BF), Color(0xFF0F766E)),
    AvatarPreset("star", "Star", Color(0xFFF59E0B), Color(0xFFEF4444)),
)

val AVATAR_MAP: Map<String, AvatarPreset> = AVATAR_PRESETS.associateBy { it.id }

@Composable
fun ProfileAvatar(
    name: String,
    avatar: String = "",
    size: Dp = 40.dp,
    cornerRadius: Dp = size / 2,
    borderColor: Color? = null,
    borderWidth: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val preset = AVATAR_MAP[avatar]?.takeIf { it.id.isNotEmpty() && it.gradStart != null && it.gradEnd != null }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgMod = if (preset != null) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(preset.gradStart!!, preset.gradEnd!!),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            ),
            shape,
        )
    } else {
        Modifier.background(avatarColor(name), shape)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(bgMod)
            .then(if (borderColor != null && borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (preset != null) {
            Canvas(modifier = Modifier.fillMaxSize(0.76f)) {
                drawAvatarGlyph(preset.id)
            }
        } else {
            val fontSize = (size.value * 0.44f).coerceIn(12f, 36f).sp
            Text(
                text = name.trim().take(1).uppercase().ifEmpty { "?" },
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun DrawScope.drawAvatarGlyph(id: String) {
    val s = size.minDimension / 32f
    fun x(v: Float) = v * s
    fun y(v: Float) = v * s

    when (id) {
        "cat" -> {
            val head = Path().apply {
                moveTo(x(7f), y(13f))
                lineTo(x(9f), y(6f))
                lineTo(x(14f), y(10f))
                lineTo(x(18f), y(10f))
                lineTo(x(23f), y(6f))
                lineTo(x(25f), y(13f))
                cubicTo(x(26f), y(16f), x(26f), y(21f), x(23f), y(24f))
                cubicTo(x(21f), y(26f), x(18f), y(27f), x(16f), y(27f))
                cubicTo(x(14f), y(27f), x(11f), y(26f), x(9f), y(24f))
                cubicTo(x(6f), y(21f), x(6f), y(16f), x(7f), y(13f))
                close()
            }
            drawPath(head, Color.White)
            drawCircle(Color(0xFF2B1919), radius = x(1.7f), center = Offset(x(12.5f), y(17f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.7f), center = Offset(x(19.5f), y(17f)))
            val nose = Path().apply {
                moveTo(x(14.5f), y(20.5f))
                lineTo(x(16f), y(22f))
                lineTo(x(17.5f), y(20.5f))
            }
            drawPath(nose, Color(0xFFE63946), style = Stroke(width = x(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        "fox" -> {
            val head = Path().apply {
                moveTo(x(6f), y(7f))
                lineTo(x(12f), y(12f))
                lineTo(x(20f), y(12f))
                lineTo(x(26f), y(7f))
                lineTo(x(25f), y(18f))
                lineTo(x(16f), y(26f))
                lineTo(x(7f), y(18f))
                close()
            }
            drawPath(head, Color.White)
            val muzzle = Path().apply {
                moveTo(x(9f), y(18f))
                lineTo(x(16f), y(26f))
                lineTo(x(23f), y(18f))
                lineTo(x(19f), y(16f))
                lineTo(x(13f), y(16f))
                close()
            }
            drawPath(muzzle, Color(0xFFFFE8D6))
            drawCircle(Color(0xFF2B1919), radius = x(1.6f), center = Offset(x(12.5f), y(16f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.6f), center = Offset(x(19.5f), y(16f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.8f), center = Offset(x(16f), y(21.5f)))
        }

        "panda" -> {
            val dark = Color(0xFF1B2430)
            drawCircle(dark, radius = x(3.6f), center = Offset(x(9.5f), y(9.5f)))
            drawCircle(dark, radius = x(3.6f), center = Offset(x(22.5f), y(9.5f)))
            drawCircle(Color.White, radius = x(9.5f), center = Offset(x(16f), y(17.5f)))
            rotate(-14f, pivot = Offset(x(12.2f), y(16.8f))) {
                drawOval(dark, topLeft = Offset(x(9.6f), y(13.7f)), size = Size(x(5.2f), y(6.2f)))
            }
            rotate(14f, pivot = Offset(x(19.8f), y(16.8f))) {
                drawOval(dark, topLeft = Offset(x(17.2f), y(13.7f)), size = Size(x(5.2f), y(6.2f)))
            }
            drawCircle(Color.White, radius = x(1.0f), center = Offset(x(12.6f), y(16.3f)))
            drawCircle(Color.White, radius = x(1.0f), center = Offset(x(19.4f), y(16.3f)))
            drawOval(dark, topLeft = Offset(x(14.2f), y(19.4f)), size = Size(x(3.6f), y(2.4f)))
        }

        "owl" -> {
            val body = Path().apply {
                moveTo(x(8f), y(9f))
                lineTo(x(12f), y(12f))
                lineTo(x(20f), y(12f))
                lineTo(x(24f), y(9f))
                lineTo(x(24f), y(18f))
                arcTo(Rect(x(8f), y(10f), x(24f), y(26f)), 0f, 180f, false)
                close()
            }
            drawPath(body, Color.White)
            drawCircle(Color(0xFF312E81), radius = x(3.4f), center = Offset(x(12.5f), y(16.5f)))
            drawCircle(Color(0xFF312E81), radius = x(3.4f), center = Offset(x(19.5f), y(16.5f)))
            drawCircle(Color(0xFFFDE047), radius = x(1.5f), center = Offset(x(12.5f), y(16.5f)))
            drawCircle(Color(0xFFFDE047), radius = x(1.5f), center = Offset(x(19.5f), y(16.5f)))
            val beak = Path().apply {
                moveTo(x(14.5f), y(20.5f))
                lineTo(x(16f), y(23f))
                lineTo(x(17.5f), y(20.5f))
                close()
            }
            drawPath(beak, Color(0xFFF59E0B))
        }

        "bunny" -> {
            drawOval(Color.White, topLeft = Offset(x(9.7f), y(3.5f)), size = Size(x(5f), y(12f)))
            drawOval(Color.White, topLeft = Offset(x(17.3f), y(3.5f)), size = Size(x(5f), y(12f)))
            drawCircle(Color.White, radius = x(8f), center = Offset(x(16f), y(19.5f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.5f), center = Offset(x(13f), y(18.5f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.5f), center = Offset(x(19f), y(18.5f)))
            drawCircle(Color(0xFFF43F5E), radius = x(1.3f), center = Offset(x(16f), y(21f)))
        }

        "bear" -> {
            drawCircle(Color.White, radius = x(3.6f), center = Offset(x(9.5f), y(10f)))
            drawCircle(Color.White, radius = x(3.6f), center = Offset(x(22.5f), y(10f)))
            drawCircle(Color.White, radius = x(9.2f), center = Offset(x(16f), y(18f)))
            drawOval(Color(0xFFFDE68A), topLeft = Offset(x(11.8f), y(17.3f)), size = Size(x(8.4f), y(6.4f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.5f), center = Offset(x(12.5f), y(16f)))
            drawCircle(Color(0xFF2B1919), radius = x(1.5f), center = Offset(x(19.5f), y(16f)))
            drawOval(Color(0xFF2B1919), topLeft = Offset(x(14.3f), y(18.1f)), size = Size(x(3.4f), y(2.4f)))
        }

        "alien" -> {
            val head = Path().apply {
                moveTo(x(16f), y(6f))
                cubicTo(x(22f), y(6f), x(26f), y(10.5f), x(26f), y(16.2f))
                cubicTo(x(26f), y(21.5f), x(20.8f), y(27f), x(16f), y(27f))
                cubicTo(x(11.2f), y(27f), x(6f), y(21.5f), x(6f), y(16.2f))
                cubicTo(x(6f), y(10.5f), x(10f), y(6f), x(16f), y(6f))
                close()
            }
            drawPath(head, Color.White)
            val deep = Color(0xFF064E3B)
            rotate(24f, pivot = Offset(x(12.2f), y(16.8f))) {
                drawOval(deep, topLeft = Offset(x(9.2f), y(14.8f)), size = Size(x(6f), y(4f)))
            }
            rotate(-24f, pivot = Offset(x(19.8f), y(16.8f))) {
                drawOval(deep, topLeft = Offset(x(16.8f), y(14.8f)), size = Size(x(6f), y(4f)))
            }
            val smile = Path().apply {
                moveTo(x(13.5f), y(22f))
                cubicTo(x(15.1f), y(23f), x(16.9f), y(23f), x(18.5f), y(22f))
            }
            drawPath(smile, deep, style = Stroke(width = x(1.6f), cap = StrokeCap.Round))
        }

        "robot" -> {
            drawLine(Color.White, start = Offset(x(16f), y(5f)), end = Offset(x(16f), y(10f)), strokeWidth = x(2.2f), cap = StrokeCap.Round)
            drawCircle(Color(0xFFFDE047), radius = x(2f), center = Offset(x(16f), y(5f)))
            drawRoundRect(Color.White, topLeft = Offset(x(7f), y(10f)), size = Size(x(18f), y(15f)), cornerRadius = CornerRadius(x(4.5f), y(4.5f)))
            val blue = Color(0xFF1D4ED8)
            drawCircle(blue, radius = x(2f), center = Offset(x(12.5f), y(16.8f)))
            drawCircle(blue, radius = x(2f), center = Offset(x(19.5f), y(16.8f)))
            drawRoundRect(blue, topLeft = Offset(x(12f), y(21f)), size = Size(x(8f), y(2f)), cornerRadius = CornerRadius(x(1f), y(1f)))
        }

        "ghost" -> {
            val body = Path().apply {
                moveTo(x(8f), y(26f))
                lineTo(x(8f), y(15f))
                arcTo(Rect(x(8f), y(7f), x(24f), y(23f)), 180f, 180f, false)
                lineTo(x(24f), y(26f))
                lineTo(x(20.8f), y(23.6f))
                lineTo(x(18.4f), y(26f))
                lineTo(x(16f), y(23.6f))
                lineTo(x(13.6f), y(26f))
                lineTo(x(11.2f), y(23.6f))
                close()
            }
            drawPath(body, Color.White)
            val eye = Color(0xFF4C1D95)
            drawCircle(eye, radius = x(1.8f), center = Offset(x(13f), y(15.5f)))
            drawCircle(eye, radius = x(1.8f), center = Offset(x(19f), y(15.5f)))
        }

        "astro" -> {
            drawCircle(Color.White, radius = x(10f), center = Offset(x(16f), y(16f)))
            drawRoundRect(Color(0xFF0F172A), topLeft = Offset(x(9.5f), y(11f)), size = Size(x(13f), y(9.5f)), cornerRadius = CornerRadius(x(4.7f), y(4.7f)))
            val glint = Path().apply {
                moveTo(x(12.5f), y(14f))
                cubicTo(x(13.7f), y(13f), x(15.3f), y(12.8f), x(16.7f), y(13.2f))
            }
            drawPath(glint, Color(0xFF60A5FA), style = Stroke(width = x(1.8f), cap = StrokeCap.Round))
        }

        "crown" -> {
            val crown = Path().apply {
                moveTo(x(5f), y(23f))
                lineTo(x(7.5f), y(10f))
                lineTo(x(12.5f), y(15.5f))
                lineTo(x(16f), y(8f))
                lineTo(x(19.5f), y(15.5f))
                lineTo(x(24.5f), y(10f))
                lineTo(x(27f), y(23f))
                close()
            }
            drawPath(crown, Color.White)
            drawRoundRect(Color.White, topLeft = Offset(x(6f), y(24f)), size = Size(x(20f), y(2.4f)), cornerRadius = CornerRadius(x(1.2f), y(1.2f)))
        }

        "cinema" -> {
            drawRoundRect(Color.White, topLeft = Offset(x(6f), y(12f)), size = Size(x(20f), y(13f)), cornerRadius = CornerRadius(x(2.5f), y(2.5f)))
            val clap = Path().apply {
                moveTo(x(6f), y(12f))
                lineTo(x(26f), y(8.5f))
                lineTo(x(25f), y(5f))
                lineTo(x(5.2f), y(8.5f))
                close()
            }
            drawPath(clap, Color(0xFFFFE4E6))
            val play = Path().apply {
                moveTo(x(14f), y(15.5f))
                lineTo(x(20f), y(19f))
                lineTo(x(14f), y(22.5f))
                close()
            }
            drawPath(play, Color(0xFFBE123C))
        }

        "gamepad" -> {
            val pad = Path().apply {
                moveTo(x(9f), y(11f))
                lineTo(x(23f), y(11f))
                cubicTo(x(26.5f), y(11f), x(28.5f), y(14.3f), x(27.8f), y(17.3f))
                lineTo(x(26.6f), y(21.7f))
                cubicTo(x(25.8f), y(24.2f), x(23f), y(24.6f), x(21.5f), y(22.9f))
                lineTo(x(19.5f), y(21f))
                lineTo(x(12.5f), y(21f))
                lineTo(x(10.5f), y(22.9f))
                cubicTo(x(9f), y(24.6f), x(6.2f), y(24.2f), x(5.4f), y(21.7f))
                lineTo(x(4.2f), y(17.3f))
                cubicTo(x(3.5f), y(14.3f), x(5.5f), y(11f), x(9f), y(11f))
                close()
            }
            drawPath(pad, Color.White)
            val accent = Color(0xFF7E22CE)
            drawLine(accent, Offset(x(10.5f), y(14.5f)), Offset(x(10.5f), y(18.5f)), strokeWidth = x(2f), cap = StrokeCap.Round)
            drawLine(accent, Offset(x(8.5f), y(16.5f)), Offset(x(12.5f), y(16.5f)), strokeWidth = x(2f), cap = StrokeCap.Round)
            drawCircle(accent, radius = x(1.2f), center = Offset(x(20.5f), y(15.5f)))
            drawCircle(accent, radius = x(1.2f), center = Offset(x(22.8f), y(17.5f)))
        }

        "rocket" -> {
            val fins = Path().apply {
                moveTo(x(9f), y(18f)); lineTo(x(6f), y(22f)); lineTo(x(10f), y(23f)); close()
                moveTo(x(23f), y(18f)); lineTo(x(26f), y(22f)); lineTo(x(22f), y(23f)); close()
                moveTo(x(14f), y(23f)); lineTo(x(16f), y(27f)); lineTo(x(18f), y(23f)); close()
            }
            drawPath(fins, Color(0xFFFDE047))
            val ship = Path().apply {
                moveTo(x(16f), y(5f))
                cubicTo(x(20.5f), y(7.5f), x(23f), y(12.5f), x(23f), y(18f))
                lineTo(x(20f), y(21f))
                lineTo(x(12f), y(21f))
                lineTo(x(9f), y(18f))
                cubicTo(x(9f), y(12.5f), x(11.5f), y(7.5f), x(16f), y(5f))
                close()
            }
            drawPath(ship, Color.White)
            drawCircle(Color(0xFF1D4ED8), radius = x(2.6f), center = Offset(x(16f), y(14f)))
        }

        "music" -> {
            val band = Path().apply {
                moveTo(x(7f), y(18f))
                lineTo(x(7f), y(16f))
                arcTo(Rect(x(7f), y(7f), x(25f), y(25f)), 180f, 180f, false)
                lineTo(x(25f), y(18f))
            }
            drawPath(band, Color.White, style = Stroke(width = x(2.8f), cap = StrokeCap.Round))
            drawRoundRect(Color.White, topLeft = Offset(x(5f), y(16f)), size = Size(x(4.5f), y(8f)), cornerRadius = CornerRadius(x(2.2f), y(2.2f)))
            drawRoundRect(Color.White, topLeft = Offset(x(22.5f), y(16f)), size = Size(x(4.5f), y(8f)), cornerRadius = CornerRadius(x(2.2f), y(2.2f)))
        }

        "star" -> {
            val star = Path().apply {
                moveTo(x(16f), y(5f))
                lineTo(x(19.2f), y(11.8f))
                lineTo(x(26.7f), y(12.8f))
                lineTo(x(21.2f), y(18f))
                lineTo(x(22.6f), y(25.4f))
                lineTo(x(16f), y(21.8f))
                lineTo(x(9.4f), y(25.4f))
                lineTo(x(10.8f), y(18f))
                lineTo(x(5.3f), y(12.8f))
                lineTo(x(12.8f), y(11.8f))
                close()
            }
            drawPath(star, Color.White)
        }
    }
}

@Composable
fun AvatarPickerDialog(
    profileName: String,
    currentAvatar: String,
    busy: Boolean = false,
    error: String = "",
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RpColors.Card,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RpColors.Line),
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Choose avatar · $profileName",
                        color = RpColors.Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.tvFocusRing(RoundedCornerShape(10.dp))) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = RpColors.Mute)
                    }
                }
                Text(
                    "Pick a character or keep your initial letter.",
                    color = RpColors.Mute,
                    fontSize = 12.sp,
                )
                if (error.isNotBlank()) {
                    Text(error, color = RpColors.Bad, fontSize = 12.sp)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(74.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                ) {
                    items(AVATAR_PRESETS, key = { it.id }) { preset ->
                        val selected = currentAvatar == preset.id
                        val shape = remember { RoundedCornerShape(14.dp) }
                        Surface(
                            color = if (selected) RpColors.AccentSoft else RpColors.Bg2,
                            shape = shape,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) RpColors.Accent else RpColors.Line),
                            modifier = Modifier
                                .tvFocusRing(shape)
                                .clickable(enabled = !busy) { onPick(preset.id) },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                ProfileAvatar(
                                    name = profileName,
                                    avatar = preset.id,
                                    size = 46.dp,
                                    cornerRadius = 14.dp,
                                )
                                Text(
                                    text = preset.label,
                                    color = if (selected) RpColors.Ink else RpColors.Mute,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
