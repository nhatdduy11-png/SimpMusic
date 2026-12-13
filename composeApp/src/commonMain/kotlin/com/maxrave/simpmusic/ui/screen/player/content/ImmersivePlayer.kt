package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.ui.screen.player.content.applemusic.AudioOutputSheetHost
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.ui.component.*
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun ImmersivePlayer(state: NowPlayingContentState, actions: NowPlayingContentActions, motion: PhoneMotion) {
    if (state.isInPipMode) {
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - motion.fraction) * size.height }.background(Color.Black)) {
            NowPlayingContentSpotify(state, actions)
        }
        return
    }
    val video = state.screenData.canvasData == null && state.screenData.isVideo && state.shouldShowVideo
    var subtitles by remember { mutableStateOf(true) }
    var output by remember { mutableStateOf(false) }
    if (output) AudioOutputSheetHost(castState = state.castState, onDismiss = { output = false })
    var audio by remember { mutableStateOf(false) }
    if (audio) PlayerToolsSheet(PlayerTools.Audio, state.screenData.thumbnailURL) { audio = false }
    BoxWithConstraints(
        Modifier.fillMaxSize().playerDrag(motion, fromMini = false),
    ) {
        val short = maxHeight < 600.dp
        val roomForQuality = !short && maxWidth >= 345.dp
        val playerHeight = if (short) maxHeight else maxHeight * 0.59f
        val shade = androidx.compose.ui.graphics.lerp(Color.Black, state.startColor.value, 0.12f)
        val reveal = Modifier.graphicsLayer { alpha = ((motion.fraction - 0.25f) / 0.75f).coerceIn(0f, 1f) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = motion.fraction }
            .background(Brush.verticalGradient(0f to Color.Black, 0.59f to shade, 1f to Color.Black)))
        Box(
            Modifier.fillMaxWidth().height(playerHeight).graphicsLayer {
                val start = motion.cover
                val remaining = 1f - motion.fraction
                transformOrigin = TransformOrigin(0f, 0f)
                if (start != Rect.Zero && size.width > 0f && size.height > 0f) {
                    translationX = start.left * remaining
                    translationY = start.top * remaining
                    scaleX = 1f + (start.width / size.width - 1f) * remaining
                    scaleY = 1f + (start.height / size.height - 1f) * remaining
                    shape = RoundedCornerShape((remaining * 18).toInt())
                    clip = true
                } else {
                    translationY = motion.height * remaining
                }
            },
        ) {
            val pager = state.artworkPagerState
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                key = { idx -> "immersive_" + state.artworkQueue.getOrNull(idx)?.videoId.orEmpty() + "_" + idx },
                userScrollEnabled = state.controllerState.repeatState !is RepeatState.One && state.artworkQueue.size > 1,
            ) { index ->
                PlayerCoverPage(
                    state = state,
                    actions = actions,
                    page = index,
                    showVideo = video,
                    showSubtitle = subtitles,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val gap = abs(index - pager.currentPage - pager.currentPageOffsetFraction).coerceAtMost(1f)
                        alpha = 1f - 0.6f * gap
                        scaleX = 1f + gap * 0.07f
                        scaleY = scaleX
                    },
                )
            }
            Box(Modifier.fillMaxSize().then(reveal).background(Brush.verticalGradient(
                0f to Color(0x88000000), 0.24f to Color.Transparent,
                0.54f to Color(0x30000000), 0.75f to Color(0xCD000000), 1f to shade,
            )))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().then(reveal), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = actions.onDismiss) {
                    Icon(SimpIcons.KeyboardArrowDown, stringResource(Res.string.phone_collapse), tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (video) {
                    IconButton(onClick = { subtitles = !subtitles }) {
                        Icon(if (subtitles) SimpIcons.Subtitles else SimpIcons.SubtitlesOff,
                            stringResource(Res.string.phone_subtitles), tint = Color.White)
                    }
                    IconButton(onClick = actions.onEnterFullscreenVideo) {
                        Icon(SimpIcons.Fullscreen, stringResource(Res.string.phone_fullscreen), tint = Color.White)
                    }
                } else {
                    IconButton(onClick = actions.onShowComments) {
                        Icon(SimpIcons.CommentOutline, stringResource(Res.string.comments), tint = Color.White)
                    }
                }
                IconButton(onClick = { output = true }) {
                    Icon(SimpIcons.MusicCast, stringResource(Res.string.audio_output), tint = Color.White)
                }
                IconButton(onClick = actions.onShowMoreSheet) {
                    Icon(SimpIcons.MoreVert, stringResource(Res.string.more), tint = Color.White)
                }
            }
            Spacer(Modifier.weight(if (short) 0.5f else 3.2f))
            Row(
                Modifier.fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f * motion.fraction), Color.Transparent)),
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                var anchor by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.weight(1f).onGloballyPositioned { anchor = it.positionInRoot() }) {
                    AnimatedContent(
                        targetState = state.screenData.nowPlayingTitle to state.screenData.artistName,
                        modifier = Modifier.graphicsLayer {
                            val from = motion.info
                            val t = 1f - motion.fraction
                            if (from != Rect.Zero && anchor != Offset.Zero) {
                                transformOrigin = TransformOrigin(0f, 0f)
                                translationX = (from.left - anchor.x) * t
                                translationY = (from.top - anchor.y) * t
                                scaleX = 1f - 0.28f * t
                                scaleY = scaleX
                            } else alpha = motion.fraction
                        },
                        label = "track change",
                    ) { (title, artist) ->
                        Column(Modifier.fillMaxWidth()) {
                            Text(title, color = Color.White, style = typo().titleLarge, fontWeight = FontWeight.Bold,
                                maxLines = if (short) 1 else 2, overflow = TextOverflow.Ellipsis)
                            Text(artist, modifier = Modifier.clickable(onClick = actions.onNavigateToArtist).padding(vertical = 3.dp),
                                color = Color(0xFFDFDFE3), style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Row(reveal, verticalAlignment = Alignment.CenterVertically) {
                    if (roomForQuality) state.audioQualityLabel?.let { label ->
                        Text(
                            label.substringBefore(" · "), color = Color.White, fontSize = 11.sp,
                            modifier = Modifier.clip(CircleShape).background(Color(0x99000000))
                                .border(1.dp, Color(0x66FFFFFF), CircleShape).clickable(onClick = actions.onShowInfo)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    LikeButton(state, actions)
                }
            }
            Box(Modifier.fillMaxWidth().then(reveal)) { SeekLine(state, actions) }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().then(reveal), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                val control = state.controllerState
                IconButton(
                    onClick = { actions.onUIEvent(UIEvent.Previous) },
                    enabled = control.isPreviousAvailable, modifier = Modifier.size(64.dp).glassPress(),
                ) {
                    Icon(SimpIcons.FastRewind, stringResource(Res.string.transport_previous), Modifier.size(42.dp),
                        tint = if (control.isPreviousAvailable) Color.White else Color.Gray)
                }
                PhonePlayButton(control.isPlaying, false) { actions.onUIEvent(UIEvent.PlayPause) }
                IconButton(
                    onClick = { actions.onUIEvent(UIEvent.Next) },
                    enabled = control.isNextAvailable, modifier = Modifier.size(64.dp).glassPress(),
                ) {
                    Icon(SimpIcons.FastForward, stringResource(Res.string.transport_next), Modifier.size(42.dp),
                        tint = if (control.isNextAvailable) Color.White else Color.Gray)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().then(reveal).padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(22.dp)).background(Color(0xFF18181B)).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val control = state.controllerState
                IconButton(onClick = { actions.onUIEvent(UIEvent.Shuffle) }) {
                    Icon(SimpIcons.Shuffle, stringResource(Res.string.shuffle), tint = if (control.isShuffle) Color.White else Color.Gray)
                }
                IconButton(onClick = actions.onShowFullscreenLyrics) {
                    Icon(SimpIcons.Lyrics, stringResource(Res.string.lyrics), tint = Color.White)
                }
                IconButton(onClick = { audio = true }) {
                    Icon(SimpIcons.GraphicEq, stringResource(Res.string.phone_audio_lab), tint = Color.White)
                }
                IconButton(onClick = actions.onShowQueue) {
                    Icon(SimpIcons.QueueMusic, stringResource(Res.string.queue), tint = Color.White)
                }
                IconButton(onClick = { actions.onUIEvent(UIEvent.Repeat) }) {
                    val one = control.repeatState is RepeatState.One
                    val off = control.repeatState is RepeatState.None
                    Icon(if (one) SimpIcons.RepeatOne else SimpIcons.Repeat,
                        stringResource(if (one) Res.string.repeat_one else if (off) Res.string.repeat_off else Res.string.repeat_all),
                        tint = if (off) Color.Gray else Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekLine(state: NowPlayingContentState, actions: NowPlayingContentActions) {
    val timeline = state.timelineState
    val fraction = (state.sliderValue / 100f).coerceIn(0f, 1f)
    Column {
        if (timeline.isLive) {
            Text(stringResource(Res.string.phone_live), color = Color.White, style = typo().labelMedium)
        } else {
            ValueSlider(
                value = fraction,
                onValueChange = { if (timeline.total > 0) actions.onSliderChange(it * 100f) },
                onValueChangeFinished = { if (timeline.total > 0) actions.onSliderChangeFinished() },
                modifier = Modifier.fillMaxWidth().height(40.dp),
                thumb = { Box(Modifier.size(10.dp).background(Color.White, CircleShape)) },
                track = {
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0xFF414144))) {
                        Box(Modifier.fillMaxWidth((timeline.bufferedPercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(Color.Gray))
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color.White))
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(timeline.elapsedLabel(fraction), style = typo().labelMedium, color = Color.LightGray)
                Text(timeline.lengthLabel(), style = typo().labelMedium, color = Color.LightGray)
            }
        }
    }
}

@Composable
private fun LikeButton(state: NowPlayingContentState, actions: NowPlayingContentActions) {
    val liked = state.controllerState.isLiked
    // Pulse and particle timing adapted from Mochy Music's LikeBurst (realidkroo/Mochy-Music, GPL-3.0).
    val burst = remember(state.videoId) { Animatable(1f) }
    val pulse = remember(state.videoId) { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = burst.value
            if (t < 1f) repeat(10) { i ->
                val angle = i * 0.6283185f
                val distance = size.width * (0.15f + 0.6f * t)
                drawCircle(Color(0xFFFF7094), 3.dp.toPx() * (1f - t), center + Offset(cos(angle), sin(angle)) * distance)
            }
        }
        IconButton(onClick = {
            if (!liked) {
                scope.launch {
                    burst.snapTo(0f)
                    burst.animateTo(1f, tween(620, easing = LinearOutSlowInEasing))
                }
                scope.launch {
                    pulse.animateTo(1.32f, tween(110))
                    pulse.animateTo(1f, spring(0.3f, 360f))
                }
            }
            actions.onUIEvent(UIEvent.ToggleLike)
        }) {
            Icon(if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder, stringResource(Res.string.like),
                Modifier.graphicsLayer { scaleX = pulse.value; scaleY = scaleX },
                tint = if (liked) Color(0xFFFF7094) else Color.White)
        }
    }
}
