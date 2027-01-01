package com.nova.aiassistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nova.aiassistant.ui.theme.NovaAmber
import com.nova.aiassistant.ui.theme.NovaBg
import com.nova.aiassistant.ui.theme.NovaBorder
import com.nova.aiassistant.ui.theme.NovaCyan
import com.nova.aiassistant.ui.theme.NovaEmerald
import com.nova.aiassistant.ui.theme.NovaSurface
import com.nova.aiassistant.ui.theme.NovaSurfaceHigh
import com.nova.aiassistant.ui.theme.NovaTextPrimary
import com.nova.aiassistant.ui.theme.NovaTextSecondary
import com.nova.aiassistant.ui.theme.NovaViolet

private data class QuickActionTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val actionType: String,
    val payload: Map<String, Any> = emptyMap()
)

@Composable
fun ActionsScreen(
    onRunAction: (String, Map<String, Any>) -> Unit
) {
    val tiles = listOf(
        QuickActionTile("Torch ON", "Flashlight chalu", Icons.Rounded.FlashlightOn, NovaAmber, "torch", mapOf("state" to "on")),
        QuickActionTile("Torch OFF", "Flashlight band", Icons.Rounded.FlashlightOff, NovaTextSecondary, "torch", mapOf("state" to "off")),
        QuickActionTile("Morning Alarm", "07:00 AM set", Icons.Rounded.Alarm, NovaCyan, "alarm", mapOf("hour" to 7, "minute" to 0, "label" to "Morning Alarm")),
        QuickActionTile("Dialer", "Call lagao", Icons.Rounded.Call, NovaEmerald, "dial", mapOf("number" to "")),
        QuickActionTile("Volume Up", "Audio badhao", Icons.Rounded.VolumeUp, NovaCyan, "volume", mapOf("level" to "up")),
        QuickActionTile("Volume Down", "Audio kam karo", Icons.Rounded.VolumeDown, NovaViolet, "volume", mapOf("level" to "down")),
        QuickActionTile("Mute Media", "Volume 0 karo", Icons.Rounded.VolumeMute, NovaAmber, "volume", mapOf("level" to "mute")),
        QuickActionTile("Google Search", "Web kholo", Icons.Rounded.Search, NovaCyan, "search", mapOf("query" to "today news")),
        QuickActionTile("Maps", "Nearby places", Icons.Rounded.Map, NovaEmerald, "maps", mapOf("query" to "coffee shop")),
        QuickActionTile("Phone Settings", "System open", Icons.Rounded.Settings, NovaViolet, "open_app", mapOf("app" to "settings"))
    )

    val examples = listOf(
        "\"YouTube kholo\"",
        "\"WhatsApp pe Rahul ko hi bhejo\"",
        "\"Subah 6:30 baje ka alarm lagao\"",
        "\"5 minute ka timer lagao\"",
        "\"Note: Kal assignment submit karna hai\"",
        "\"Yaad rakhna mujhe Hinglish pasand hai\""
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NovaSurface)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text("Quick Actions", color = NovaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("One-tap phone controls & voice shortcuts", color = NovaTextSecondary, fontSize = 12.sp)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tiles) { tile ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurfaceHigh)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .clickable { onRunAction(tile.actionType, tile.payload) }
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(tile.title, color = NovaTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(tile.subtitle, color = NovaTextSecondary, fontSize = 12.sp)
                }
            }

            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NovaSurface)
                        .border(1.dp, NovaBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text("Voice Commands Try Karo", color = NovaCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    examples.forEach { cmd ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", color = NovaViolet, fontSize = 13.sp)
                            Text(cmd, color = NovaTextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
