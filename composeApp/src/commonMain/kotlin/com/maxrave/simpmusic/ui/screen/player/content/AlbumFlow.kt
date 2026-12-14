// Album browsing adapted from Mochy Music IpodCoverFlow (GPL-3.0).
package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun AlbumFlow(state: NowPlayingContentState, actions: NowPlayingContentActions) {
    val queue = state.artworkQueue
    if (queue.isEmpty()) return
    val albums = remember(queue) {
        queue.indices.groupBy { i -> queue[i].album?.id?.takeIf { it.isNotBlank() } ?: queue[i].videoId }.values.toList()
    }
    val active = remember(albums, state.currentOrderIndex) {
        albums.indexOfFirst { state.currentOrderIndex in it }.coerceAtLeast(0)
    }
    var selected by remember(albums, active) { mutableIntStateOf(active) }
    var flipped by remember(albums, active) { mutableStateOf(false) }
    val glide by animateFloatAsState(selected.toFloat(), spring(0.85f, 280f))
    val flip by animateFloatAsState(if (flipped) 1f else 0f, spring(0.92f, 140f))
    val step = with(LocalDensity.current) { 64.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    val tracks = albums[selected]
    val album = queue[tracks.first()]
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Color(0xF009090B)),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().draggable(
            orientation = Orientation.Horizontal, enabled = !flipped,
            state = rememberDraggableState { delta ->
                drag -= delta
                val steps = (drag / step).toInt()
                if (steps != 0) {
                    selected = (selected + steps).coerceIn(albums.indices)
                    drag -= step * steps
                }
            },
            onDragStarted = { drag = 0f },
            onDragStopped = { v ->
                selected = (selected + ((drag - v * 0.065f) / step).roundToInt()).coerceIn(albums.indices)
                drag = 0f
            },
        ), contentAlignment = Alignment.Center) {
            if (flip < 0.5f) {
                for (i in maxOf(0, selected - 3)..minOf(albums.lastIndex, selected + 3)) {
                    val track = queue[albums[i].first()]
                    key(i) {
                        AsyncImage(track.thumbnails?.lastOrNull()?.url, track.album?.name ?: track.title,
                            Modifier.zIndex(-abs(i - selected).toFloat()).fillMaxHeight(0.94f).aspectRatio(1f)
                                .graphicsLayer {
                                    val d = i - glide
                                    val turn = d.coerceIn(-1f, 1f)
                                    translationX = size.width * (0.36f * turn + 0.32f * d)
                                    rotationY = -70f * turn + 180f * flip
                                    cameraDistance = size.width.coerceAtLeast(1f) * 3.2f
                                    scaleX = 1f - 0.16f * abs(turn)
                                    scaleY = scaleX
                                }.clip(RoundedCornerShape(10.dp)).clickable {
                                    if (i == selected) flipped = true else selected = i
                                }, contentScale = ContentScale.Crop)
                    }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().graphicsLayer { rotationY = (flip - 1f) * 180f }) {
                    items(tracks.size) { row ->
                        val index = tracks[row]
                        Text(queue[index].title, Modifier.fillMaxWidth().clickable {
                            flipped = false
                            actions.onSeekToQueueIndex(index)
                        }.padding(14.dp), color = if (index == state.currentOrderIndex) Color(0xFFB9FF84) else Color.White,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Text((if (flipped) "‹  " else "") + (album.album?.name ?: album.title),
            Modifier.clickable { flipped = !flipped }.padding(10.dp), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
