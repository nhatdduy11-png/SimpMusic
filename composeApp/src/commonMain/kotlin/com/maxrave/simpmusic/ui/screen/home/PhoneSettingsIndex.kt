// Settings categories and grouped cards adapted from Mochy Music (GPL-3.0).
package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.theme.glassPress
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*

internal enum class PhoneSettingsPage(val label: StringResource, val keys: Set<String>) {
    AUDIO(Res.string.audio, setOf("audio")),
    PLAYBACK(Res.string.playback, setOf("playback", "listening_history")),
    APPEARANCE(Res.string.user_interface, setOf("user_interface")),
    LYRICS(Res.string.lyrics, setOf("lyrics")),
    CONTENT(Res.string.content, setOf("content", "sponsor_block")),
    SERVICES(Res.string.phone_settings_integrations, setOf("spotify", "discord", "lastfm", "listenbrainz", "AI")),
    DEVICES(Res.string.login_sync_section, setOf("devices")),
    STORAGE(Res.string.storage, setOf("storage", "backup")),
    ABOUT(Res.string.about_us, setOf("about_us", "developer_option")),
}

@Composable
internal fun PhoneSettingsIndex(onOpen: (PhoneSettingsPage) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PhoneSettingsPage.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { page ->
                    PhoneSettingsCard(
                        label = stringResource(page.label),
                        icon = when (page) {
                            PhoneSettingsPage.AUDIO -> SimpIcons.GraphicEq
                            PhoneSettingsPage.PLAYBACK -> SimpIcons.PlayArrow
                            PhoneSettingsPage.APPEARANCE -> SimpIcons.Tune
                            PhoneSettingsPage.LYRICS -> SimpIcons.Lyrics
                            PhoneSettingsPage.CONTENT -> SimpIcons.LibraryMusic
                            PhoneSettingsPage.SERVICES -> SimpIcons.Sensors
                            PhoneSettingsPage.DEVICES -> SimpIcons.Smartphone
                            PhoneSettingsPage.STORAGE -> SimpIcons.DownloadForOffline
                            PhoneSettingsPage.ABOUT -> SimpIcons.Info
                        },
                        modifier = Modifier.weight(1f),
                        onClick = { onOpen(page) },
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun PhoneSettingsCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.heightIn(min = 116.dp).glassPress()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1C1C1E))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp)
                .size(62.dp).graphicsLayer { rotationZ = -14f },
            tint = Color.White.copy(alpha = 0.11f),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
            Text(label, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
