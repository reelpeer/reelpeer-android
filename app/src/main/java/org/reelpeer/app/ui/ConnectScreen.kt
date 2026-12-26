package org.reelpeer.app.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ConnectScreen(
    initialUrl: String,
    recentServers: List<String>,
    busy: Boolean,
    error: String,
    onConnect: (String) -> Unit,
) {
    val isEmulator = remember {
        Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("sdk_gphone", ignoreCase = true) ||
            Build.PRODUCT.contains("sdk", ignoreCase = true)
    }
    var url by remember { mutableStateOf(initialUrl.ifBlank { if (isEmulator) "http://10.0.2.2:8772" else "" }) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RpColors.Bg)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(RpColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF04121F),
                    modifier = Modifier.size(38.dp),
                )
            }
            Text("Connect to Reelpeer", color = RpColors.Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Enter your Reelpeer server address (LAN IP, Tailscale IP, or HTTPS URL).",
                color = RpColors.Mute,
                fontSize = 14.sp,
            )

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("Server URL") },
                placeholder = { Text("http://192.168.1.50:8772") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { if (url.isNotBlank()) onConnect(url) }),
                modifier = Modifier.fillMaxWidth(),
            )

            if (error.isNotBlank()) {
                Text(error, color = RpColors.Bad, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
            }

            Button(
                onClick = { onConnect(url) },
                enabled = !busy && url.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color(0xFF04121F))
                } else {
                    Text("Connect", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            if (recentServers.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Recent servers", color = RpColors.Mute, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    recentServers.forEach { s ->
                        val shape = RoundedCornerShape(10.dp)
                        Surface(
                            color = RpColors.Card,
                            shape = shape,
                            border = BorderStroke(1.dp, RpColors.Line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusRing(shape)
                                .clickable(enabled = !busy) {
                                    url = s
                                    onConnect(s)
                                },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(s, color = RpColors.Ink, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
