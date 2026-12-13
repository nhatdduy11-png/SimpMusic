package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.maxrave.domain.extension.now
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.delay

@Composable
internal fun StyleFace(style: String, state: NowPlayingContentState, actions: NowPlayingContentActions, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        when (style) {
            "lyrics" -> state.screenData.lyricsData?.let {
                LyricsView(it, state.timelineFlow, { position -> actions.onUIEvent(UIEvent.UpdateProgress(position)) },
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.64f)))
            }
            "bedside", "bedside_tiles" -> {
                val time by produceState(now().time) {
                    while (true) {
                        val current = now().time
                        value = current
                        delay((60 - current.second) * 1000L)
                    }
                }
                val tiles = style == "bedside_tiles"
                Row(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    listOf(time.hour, time.minute).forEachIndexed { index, number ->
                        if (index == 1) Text(":", color = Color.White, fontSize = 42.sp)
                        Crossfade(number, animationSpec = tween(350)) { n ->
                            Text(n.toString().padStart(2, '0'),
                                Modifier.background(if (tiles) Color(0xFF232328) else Color.Transparent, RoundedCornerShape(20.dp))
                                    .padding(10.dp),
                                fontWeight = FontWeight.Bold, fontSize = 66.sp, lineHeight = 74.sp, color = Color.White)
                        }
                    }
                }
            }
            "timeline", "module" -> {
                val queue = state.artworkQueue
                val list = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(state.currentOrderIndex, queue.size) {
                    if (state.currentOrderIndex in queue.indices) list.animateScrollToItem(state.currentOrderIndex)
                }
                LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    items(queue.size) { index ->
                        val item = queue[index]
                        val module = style == "module"
                        Column(
                            Modifier.width(if (module) 132.dp else 76.dp).glassPress().clip(RoundedCornerShape(14.dp))
                                .background(Color(0xDD161619)).clickable { actions.onSeekToQueueIndex(index) },
                        ) {
                            AsyncImage(item.thumbnails?.lastOrNull()?.url, item.title, Modifier.fillMaxWidth().aspectRatio(1f),
                                contentScale = ContentScale.Crop)
                            if (module) Text(item.title, Modifier.padding(8.dp), color = Color.White, maxLines = 1)
                            Box(Modifier.fillMaxWidth(if (index == state.currentOrderIndex) state.sliderValue.coerceIn(0f, 100f) / 100f else 0f)
                                .height(3.dp).background(Color.White))
                        }
                    }
                }
            }
        }
    }
}
