package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.zIndex
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import simpmusic.composeapp.generated.resources.transport_next
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.dino_flagship_lyrics
import simpmusic.composeapp.generated.resources.dino_flagship_queue
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.lyrics
import simpmusic.composeapp.generated.resources.queue

@Composable
internal fun PlayerPageCards(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    modifier: Modifier,
    startOnQueue: Boolean = false,
) {
    val travel = with(LocalDensity.current) { 70.dp.toPx() }
    var queueFront by remember(startOnQueue) { mutableStateOf(startOnQueue) }
    var pull by remember { mutableFloatStateOf(0f) }
    val settled = remember(startOnQueue) { androidx.compose.animation.core.Animatable(if (startOnQueue) 1f else 0f) }
    LaunchedEffect(queueFront) {
        settled.animateTo(if (queueFront) 1f else 0f, spring(0.78f, 340f))
    }
    val progress = remember(travel, settled) { {
        val fraction = (pull / travel).coerceIn(0f, 1f)
        if (queueFront) settled.value * (1f - fraction) else settled.value + (1f - settled.value) * fraction
    } }
    val showQueue by remember(progress) { derivedStateOf { progress() >= 0.5f } }
    val current = state.screenData.lyricsData?.lyrics?.lines?.getOrNull(state.currentLyricLineIndex)
    val lyric = remember(current) { current?.words?.stripRichSyncTimestamps()?.takeIf { it.isNotBlank() } }
    val next = if (state.currentOrderIndex >= 0 && state.controllerState.isNextAvailable) {
        state.artworkQueue.getOrNull(state.currentOrderIndex + 1)
    } else null
    val openLyrics by rememberUpdatedState(actions.onShowFullscreenLyrics)
    val openQueue by rememberUpdatedState(actions.onShowQueue)
    Box(modifier.fillMaxWidth().height(64.dp).draggable(
        orientation = Orientation.Vertical,
        state = rememberDraggableState { pull = (pull - it).coerceIn(0f, travel) },
        onDragStopped = { velocity ->
            val flip = pull >= travel * 0.35f || -velocity / travel > 1.8f
            settled.snapTo(progress())
            pull = 0f
            if (flip) queueFront = !queueFront
            else settled.animateTo(if (queueFront) 1f else 0f, spring(0.78f, 340f))
        },
    )) {
        repeat(2) { page ->
            val lyrics = page == 0
            val front = showQueue != lyrics
            val label = stringResource(if (lyrics) Res.string.lyrics else Res.string.queue)
            val preview = if (lyrics) lyric else next?.title
            Row(
                Modifier.fillMaxWidth().height(52.dp).zIndex(if (front) 1f else 0f).graphicsLayer {
                    val f = if (lyrics) 1f - progress() else progress()
                    val arc = 4f * f * (1f - f)
                    translationY = (6f * f - (if (lyrics) 1f else -1f) * 12f * arc).dp.toPx()
                    scaleX = 0.94f + 0.06f * f
                    scaleY = scaleX
                    rotationX = arc * if (lyrics) -9f else 9f
                }.clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(
                    listOf(Color(0x30FFFFFF), Color(0x0FFFFFFF)),
                )).border(1.dp, Color(0x19FFFFFF), RoundedCornerShape(20.dp))
                    .clickable(enabled = front, onClick = if (lyrics) openLyrics else openQueue).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!front) return@Row
                val image = next?.thumbnails?.lastOrNull()?.url
                if (!lyrics && image != null) {
                    AsyncImage(image, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)))
                } else {
                    Icon(painterResource(if (lyrics) Res.drawable.dino_flagship_lyrics else Res.drawable.dino_flagship_queue),
                        label, Modifier.size(20.dp), tint = Color.White)
                }
                AnimatedContent(
                    targetState = preview ?: label,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (slideInVertically(spring(0.86f, Spring.StiffnessLow)) { it } + fadeIn(spring(1f, Spring.StiffnessMediumLow))) togetherWith
                            (slideOutVertically(spring(0.86f, Spring.StiffnessLow)) { -it } + fadeOut(spring(1f, Spring.StiffnessMediumLow)))
                    },
                    label = "player preview",
                ) { text ->
                    Column {
                        if (!lyrics && next != null) {
                            Text(stringResource(Res.string.transport_next), color = Color(0xC0FFFFFF),
                                style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(text, color = Color.White, style = typo().titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                PhoneAction(onClick = { queueFront = !queueFront }) {
                    Icon(
                        painterResource(if (lyrics) Res.drawable.dino_flagship_queue else Res.drawable.dino_flagship_lyrics),
                        stringResource(if (lyrics) Res.string.queue else Res.string.lyrics),
                        modifier = Modifier.size(19.dp), tint = Color.LightGray,
                    )
                }
            }
        }
    }
}
