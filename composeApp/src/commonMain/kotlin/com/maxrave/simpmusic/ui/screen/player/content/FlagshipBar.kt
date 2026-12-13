// Adapted from Mochy-Music 483fca24, FlagshipBottomBar and PagesPill (GPL-3.0).
package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.simpmusic.expect.ui.rememberDeviceVolumeController
import com.maxrave.simpmusic.ui.component.ValueSlider
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*

private val pillTint = Color.White.copy(alpha = 0.15f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FlagshipBar(actions: NowPlayingContentActions, modifier: Modifier, onOutput: () -> Unit) {
    val volume = rememberDeviceVolumeController()
    Column(modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (volume != null) {
            val source = remember { MutableInteractionSource() }
            val held by source.collectIsDraggedAsState()
            val pressed by source.collectIsPressedAsState()
            val active = held || pressed
            val lift by animateFloatAsState(
                if (active) 1f else 0f,
                if (active) spring(0.7f, 500f) else spring(0.8f, 380f),
            )
            val level = volume.volumeFraction.coerceIn(0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(Res.drawable.dino_volume_down), null, Modifier.size(17.dp), tint = Color.LightGray)
                ValueSlider(
                    value = level,
                    onValueChange = volume::setVolumeFraction,
                    interactionSource = source,
                    modifier = Modifier.weight(1f).height(43.dp),
                    thumb = { Spacer(Modifier.size(0.dp)) },
                    track = {
                        Box(Modifier.fillMaxWidth().height((6.5f + lift * 5.5f).dp)
                            .clip(CircleShape).background(Color(0x42FFFFFF))) {
                            Box(Modifier.fillMaxWidth(level).fillMaxHeight().background(Color(0xCCFFFFFF)))
                        }
                    },
                )
                Icon(painterResource(Res.drawable.dino_volume_up), null, Modifier.size(17.dp), tint = Color.LightGray)
            }
        }
        Row(Modifier.fillMaxWidth().height(41.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            PillButton(Modifier.weight(1f, fill = false).widthIn(min = 99.dp, max = 200.dp), onOutput) {
                Row(Modifier.height(23.dp).background(pillTint, CircleShape).padding(horizontal = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(Res.drawable.dino_flagship_output_phone), null,
                        Modifier.size(11.5.dp), tint = Color.White)
                    Text(stringResource(Res.string.audio_output), color = Color.White, fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.width(99.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(23.dp).background(pillTint, CircleShape))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PillButton(Modifier.weight(1f), actions.onShowFullscreenLyrics) {
                        Icon(painterResource(Res.drawable.dino_flagship_lyrics), stringResource(Res.string.lyrics),
                            Modifier.size(12.5.dp), tint = Color.White)
                    }
                    Box(Modifier.width(1.dp).height(15.5.dp).background(Color(0x47FFFFFF)))
                    PillButton(Modifier.weight(1f), actions.onShowQueue) {
                        Icon(painterResource(Res.drawable.dino_flagship_queue), stringResource(Res.string.queue),
                            Modifier.size(12.5.dp), tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun PillButton(modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.9f else 1f, spring(0.5f, 700f))
    Box(modifier.fillMaxHeight().graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
