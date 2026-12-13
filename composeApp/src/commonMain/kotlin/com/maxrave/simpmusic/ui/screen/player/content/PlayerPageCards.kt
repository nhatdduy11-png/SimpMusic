package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.lyrics
import simpmusic.composeapp.generated.resources.queue
import kotlin.math.abs

@Composable
internal fun PlayerPageCards(state: NowPlayingContentState, actions: NowPlayingContentActions, modifier: Modifier) {
    val pager = rememberPagerState { 2 }
    val travel = with(LocalDensity.current) { 80.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(pull, spring(0.8f, 640f))
    val current = state.screenData.lyricsData?.lyrics?.lines?.getOrNull(state.currentLyricLineIndex)
    val lyric = remember(current) { current?.words?.stripRichSyncTimestamps()?.takeIf { it.isNotBlank() } }
    val next = if (state.currentOrderIndex >= 0 && state.controllerState.isNextAvailable) {
        state.artworkQueue.getOrNull(state.currentOrderIndex + 1)
    } else null
    val openLyrics by rememberUpdatedState(actions.onShowFullscreenLyrics)
    val openQueue by rememberUpdatedState(actions.onShowQueue)
    Box(modifier.fillMaxWidth().height(64.dp)) {
        Box(
            Modifier.fillMaxWidth(0.94f).align(Alignment.TopCenter).height(34.dp)
                .background(Color(0xFF29292D), RoundedCornerShape(18.dp)),
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(52.dp)
                .graphicsLayer { translationY = offset }
                .clip(RoundedCornerShape(18.dp)).background(Color(0xFF202024))
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { pull = (pull + it).coerceIn(-travel, 0f) },
                    onDragStopped = { velocity ->
                        if (-pull - velocity * 0.14f > travel * 0.38f) {
                            if (pager.currentPage == 0) openLyrics() else openQueue()
                        }
                        pull = 0f
                    },
                ),
        ) { page ->
            val lyrics = page == 0
            val label = stringResource(if (lyrics) Res.string.lyrics else Res.string.queue)
            val preview = if (lyrics) lyric else next?.title
            Row(
                Modifier.fillMaxSize().graphicsLayer {
                    val gap = abs(page - pager.currentPage - pager.currentPageOffsetFraction).coerceAtMost(1f)
                    alpha = 1f - gap
                    scaleX = 1f - gap * 0.06f
                    scaleY = scaleX
                }.clickable(onClick = if (lyrics) openLyrics else openQueue).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (lyrics) SimpIcons.Lyrics else SimpIcons.QueueMusic, label, Modifier.size(20.dp), tint = Color.White)
                AnimatedContent(
                    targetState = preview ?: label,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (slideInVertically(tween(360)) { it } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(300)) { -it } + fadeOut(tween(240)))
                    },
                    label = "player preview",
                ) { text ->
                    Text(text, color = Color.White, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = if (lyrics) openQueue else openLyrics) {
                    Icon(
                        if (lyrics) SimpIcons.QueueMusic else SimpIcons.Lyrics,
                        stringResource(if (lyrics) Res.string.queue else Res.string.lyrics),
                        tint = Color.LightGray,
                    )
                }
            }
        }
    }
}
