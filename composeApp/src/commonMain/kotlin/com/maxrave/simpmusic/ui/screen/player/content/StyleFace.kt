package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.saveable.rememberSaveable
import com.maxrave.simpmusic.ui.component.Chip
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.edit
import simpmusic.composeapp.generated.resources.save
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
import kotlinx.coroutines.launch
import com.maxrave.simpmusic.ui.component.playerPreference
import com.maxrave.domain.manager.DataStoreManager
import org.koin.compose.koinInject

@Composable
internal fun StyleFace(style: String, state: NowPlayingContentState, actions: NowPlayingContentActions, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        when (style) {
            "ipod" -> AlbumFlow(state, actions)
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
                var touch by remember { mutableIntStateOf(0) }
                var resting by remember { mutableStateOf(false) }
                var dx by remember { mutableFloatStateOf(0f) }
                var dy by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(touch) {
                    resting = false
                    dx = 0f
                    dy = 0f
                    delay(15000)
                    resting = true
                    while (true) {
                        delay(60000)
                        dx = kotlin.random.Random.nextFloat() * 16f - 8f
                        dy = kotlin.random.Random.nextFloat() * 16f - 8f
                    }
                }
                val dim by animateFloatAsState(if (resting) 0.5f else 1f, tween(if (resting) 2400 else 260))
                val x by animateFloatAsState(dx, tween(if (resting) 4000 else 260))
                val y by animateFloatAsState(dy, tween(if (resting) 4000 else 260))
                Row(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any { it.pressed && !it.previousPressed }) touch++
                            }
                        }
                    }.graphicsLayer {
                        alpha = dim
                        translationX = x.dp.toPx()
                        translationY = y.dp.toPx()
                    },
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
                val module = style == "module"
                var editing by rememberSaveable { mutableStateOf(false) }
                val savedWidth = playerPreference("module_card_width", 132).coerceIn(96, 164)
                val savedTitles = playerPreference("module_titles", 1) == 1
                var titles by remember(savedTitles) { mutableStateOf(savedTitles) }
                var width by remember(savedWidth) { mutableIntStateOf(savedWidth) }
                val store = koinInject<DataStoreManager>()
                val scope = rememberCoroutineScope()
                if (module) {
                    Row(Modifier.align(Alignment.TopCenter).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip(text = stringResource(if (editing) Res.string.save else Res.string.edit), isSelected = editing) {
                            if (editing) scope.launch {
                                store.putString("module_card_width", width.toString())
                                store.putString("module_titles", if (titles) "1" else "0")
                            }
                            editing = !editing
                        }
                        if (editing) {
                            Chip(text = "Aa", isSelected = titles) { titles = !titles }
                            Chip(text = "$width dp") { width = when (width) { 132 -> 96; 96 -> 164; else -> 132 } }
                        }
                    }
                }
                val queue = state.artworkQueue
                val list = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(state.currentOrderIndex, queue.size) {
                    if (state.currentOrderIndex in queue.indices) list.animateScrollToItem(state.currentOrderIndex)
                }
                LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    items(queue.size) { index ->
                        val item = queue[index]
                        Column(
                            Modifier.width(if (module) width.dp else 76.dp).glassPress().clip(RoundedCornerShape(14.dp))
                                .background(Color(0xDD161619)).clickable { actions.onSeekToQueueIndex(index) },
                        ) {
                            AsyncImage(item.thumbnails?.lastOrNull()?.url, item.title, Modifier.fillMaxWidth().aspectRatio(1f),
                                contentScale = ContentScale.Crop)
                            if (module && titles) Text(item.title, Modifier.padding(8.dp), color = Color.White, maxLines = 1)
                            Box(Modifier.fillMaxWidth(if (index == state.currentOrderIndex) state.sliderValue.coerceIn(0f, 100f) / 100f else 0f)
                                .height(3.dp).background(Color.White))
                        }
                    }
                }
            }
        }
    }
}
