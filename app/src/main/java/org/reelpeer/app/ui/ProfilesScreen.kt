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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.reelpeer.app.data.Profile

@Composable
fun ProfilesScreen(
    serverName: String,
    profiles: List<Profile>,
    currentId: String?,
    busy: Boolean,
    error: String,
    onPick: (Profile, String?) -> Unit,
    onCreateFirst: (String) -> Unit,
    onChangeServer: () -> Unit,
) {
    var pinTarget by remember { mutableStateOf<Profile?>(null) }
    var firstName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RpColors.Bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (profiles.isEmpty()) "Welcome to $serverName" else "Who's watching?",
                color = RpColors.Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )

            if (profiles.isEmpty()) {
                Text(
                    "Create your first profile to start (becomes Admin).",
                    color = RpColors.Mute,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { if (it.length <= 24) firstName = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotBlank()) {
                    Text(error, color = RpColors.Bad, fontSize = 13.sp)
                }
                Button(
                    onClick = { onCreateFirst(firstName) },
                    enabled = !busy && firstName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Create profile", fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    "Each profile has its own Continue watching, watchlist, and playback preferences.",
                    color = RpColors.Mute,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                if (error.isNotBlank() && pinTarget == null) {
                    Text(error, color = RpColors.Bad, fontSize = 13.sp)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(116.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                ) {
                    items(profiles, key = { it.id }) { u ->
                        val isCur = currentId == u.id
                        val shape = RoundedCornerShape(16.dp)
                        Surface(
                            color = Color.Transparent,
                            shape = shape,
                            modifier = Modifier
                                .tvFocusRing(shape)
                                .clickable(enabled = !busy) {
                                    if (u.hasPin && !isCur) {
                                        pinTarget = u
                                    } else {
                                        onPick(u, null)
                                    }
                                }
                                .padding(8.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(modifier = Modifier.size(76.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(avatarColor(u.name))
                                            .then(
                                                if (isCur) Modifier.border(3.dp, RpColors.Accent, RoundedCornerShape(20.dp))
                                                else Modifier
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = u.name.trim().take(1).uppercase().ifEmpty { "?" },
                                            color = Color.White,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (u.hasPin) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(RpColors.Bg)
                                                .border(1.dp, RpColors.Line, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "PIN protected",
                                                tint = RpColors.Ink,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = u.name,
                                    color = RpColors.Ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                val meta = listOfNotNull(
                                    if (u.role == "admin") "Admin" else null,
                                    when (u.maturity) {
                                        "kids" -> "Kids"
                                        "teen" -> "Teen"
                                        else -> null
                                    },
                                ).joinToString(" · ")
                                if (meta.isNotEmpty()) {
                                    Text(meta, color = RpColors.Mute, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onChangeServer,
                border = BorderStroke(1.dp, RpColors.Line),
            ) {
                Text("Change server", color = RpColors.Mute)
            }
        }
    }

    val target = pinTarget
    if (target != null) {
        PinKeypadDialog(
            title = "Enter PIN for ${target.name}",
            error = error,
            busy = busy,
            onDismiss = { pinTarget = null },
            onSubmit = { pin -> onPick(target, pin) },
        )
    }
}
