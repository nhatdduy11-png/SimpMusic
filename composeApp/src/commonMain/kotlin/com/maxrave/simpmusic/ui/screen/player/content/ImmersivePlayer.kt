package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.maxrave.simpmusic.ui.screen.home.heroWipe
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.RoundRect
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
import com.maxrave.simpmusic.expect.ui.CoverFeather
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.viewModel.NowPlayingBottomSheetViewModel
import com.maxrave.simpmusic.viewModel.NowPlayingBottomSheetUIEvent
import org.koin.compose.viewmodel.koinViewModel
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.*
import kotlin.math.abs

private class CoverFrame(val frame: RoundRect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(frame)
}

@Composable
internal fun ImmersivePlayer(state: NowPlayingContentState, actions: NowPlayingContentActions, motion: PhoneMotion) {
    val video = state.screenData.canvasData == null && state.screenData.isVideo && state.shouldShowVideo
    var subtitles by remember { mutableStateOf(true) }
    if (state.isInPipMode) {
        PlayerCoverPage(state, actions, showVideo = video, showSubtitle = subtitles)
        return
    }
    var output by remember { mutableStateOf(false) }
    var quickMenu by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showStyle by remember { mutableStateOf(false) }
    PlatformBackHandler(enabled = quickMenu) { quickMenu = false }
    if (showTimer) {
        val timerViewModel: NowPlayingBottomSheetViewModel = koinViewModel()
        SleepTimerBottomSheet(onDismiss = { showTimer = false }) {
            timerViewModel.onUIEvent(NowPlayingBottomSheetUIEvent.SetSleepTimer(it))
        }
    }
    if (showStyle) PlayerToolsSheet(PlayerTools.Style, state.screenData.thumbnailURL) { showStyle = false }
    if (output) AudioOutputSheetHost(castState = state.castState, onDismiss = { output = false })
    var audio by remember { mutableStateOf(false) }
    if (audio) PlayerToolsSheet(PlayerTools.Audio, state.screenData.thumbnailURL) { audio = false }
    BoxWithConstraints(
        Modifier.fillMaxSize().playerDrag(motion, fromMini = false),
    ) {
        val artBlurRadius = playerBlurRadius().dp
        val progressive = progressiveArtworkBlur()
        val highQuality = highQualityArtworkBlur()
        val heart = remember(state.videoId) { HeartFlight() }
        val bars = WindowInsets.systemBars.asPaddingValues()
        val room = maxHeight - bars.calculateTopPadding() - bars.calculateBottomPadding()
        val short = room < 550.dp
        val roomForQuality = !short && maxWidth >= 345.dp
        val style = if (short || (video && motion.style != "video")) IMMERSIVE_STYLE else motion.style
        val lyricStyle = style == "lyrics"
        val flagship = !short && (style == IMMERSIVE_STYLE || style == POSTER_STYLE || lyricStyle)
        val disc = style == "turntable"
        val floating = style == FLOAT_STYLE || disc
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val poster = motion.style == POSTER_STYLE || short
        val playerHeight = when {
            floating -> minOf((room - 370.dp) * 0.85f, maxWidth - 36.dp).coerceAtLeast(1.dp)
            style == "video" -> maxWidth / state.videoAspectRatio.coerceAtLeast(1f)
            style == "ipod" -> maxHeight * 0.34f
            flagship -> maxHeight * if (poster) 0.86f else 0.74f
            poster -> maxHeight
            else -> maxHeight * 0.59f
        }
        val shade by animateColorAsState(
            androidx.compose.ui.graphics.lerp(
                Color(0xFF111116), state.startColor.value,
                if (lyricStyle) 0.48f else if (floating) 0.32f else 0.20f,
            ),
            tween(420),
            label = "player backdrop",
        )
        val inset = if (floating) (maxWidth - playerHeight) / 2 else 0.dp
        val top = if (style == "video") (room * 0.3f - playerHeight / 2).coerceAtLeast(0.dp) else if (floating) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 54.dp else 0.dp
        val reveal = Modifier.graphicsLayer { alpha = ((motion.fraction - 0.25f) / 0.75f).coerceIn(0f, 1f) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = motion.fraction }
            .background(Brush.verticalGradient(
                0f to (if (lyricStyle) shade else Color.Black),
                0.54f to shade,
                1f to androidx.compose.ui.graphics.lerp(shade, Color(0xFF101016), if (lyricStyle) 0.4f else 0.18f),
            )))
        if (!lyricStyle) Box(
            Modifier.padding(start = inset, end = inset, top = top).fillMaxWidth().height(playerHeight).graphicsLayer {
                val start = motion.cover
                val progress = motion.fraction
                val remaining = 1f - progress
                // Keep one decoded image and one scale. Crop the excess around the centre
                // as the frame changes from a portrait cover to the dock thumbnail.
                if (start.width > 0f && start.height > 0f && size.width > 0f && size.height > 0f) {
                    val w = size.width * progress + start.width * remaining
                    val h = size.height * progress + start.height * remaining
                    val zoom = maxOf(w / size.width, h / size.height)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = (start.center.x - inset.toPx() - size.width / 2f) * remaining
                    translationY = (start.center.y - top.toPx() - size.height / 2f) * remaining
                    val dx = (size.width - w / zoom) / 2f
                    val dy = (size.height - h / zoom) / 2f
                    val frame = Rect(dx, dy, size.width - dx, size.height - dy)
                    val endRadius = if (disc) size.minDimension / 2f else if (floating) 26.dp.toPx() else 0f
                    val radius = (endRadius * progress + 9.dp.toPx() * remaining) / zoom
                    shape = CoverFrame(RoundRect(frame, CornerRadius(radius)))
                    clip = true
                } else {
                    translationY = motion.height * remaining
                }
                alpha = (progress / 0.14f).coerceIn(0f, 1f)
            },
        ) {
            val pager = state.artworkPagerState
            val spin = remember { Animatable(0f) }
            LaunchedEffect(disc, state.controllerState.isPlaying) {
                while (disc && state.controllerState.isPlaying) {
                    spin.animateTo(spin.value + 360f, tween(12000, easing = androidx.compose.animation.core.LinearEasing))
                    withFrameNanos { }
                    spin.snapTo(spin.value % 360f)
                }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                key = { idx -> "immersive_" + state.artworkQueue.getOrNull(idx)?.videoId.orEmpty() + "_" + idx },
                userScrollEnabled = state.controllerState.repeatState !is RepeatState.One && state.artworkQueue.size > 1,
            ) { index ->
                val direction = if (rtl) -1f else 1f
                val offset = { (index - pager.currentPage - pager.currentPageOffsetFraction).coerceIn(-1f, 1f) }
                val wipe = if (video) Modifier else Modifier.heroWipe(direction, offset) { 1f }
                val cover: @Composable () -> Unit = {
                    PlayerCoverPage(
                        state = state,
                        actions = actions,
                        page = index,
                        showVideo = video,
                        showSubtitle = subtitles,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            if (!video) {
                                translationX = direction * offset() * size.width * 0.18f
                                scaleX = 1f + abs(offset()) * 0.36f
                                scaleY = scaleX
                                if (disc) rotationZ = spin.value
                            }
                        },
                    )
                }
                if (!video && !floating && style != "video" && state.screenData.canvasData == null) {
                    CoverFeather(
                        modifier = Modifier.fillMaxSize().then(wipe),
                        radius = artBlurRadius,
                        progressive = progressive,
                        highQuality = highQuality,
                        bothEdges = true,
                        content = cover,
                    )
                } else Box(Modifier.fillMaxSize().then(wipe)) { cover() }
            }
            if (disc) {
                Canvas(Modifier.fillMaxSize().clip(CircleShape)) {
                    repeat(24) {
                        drawCircle(Color.Black.copy(alpha = 0.24f), size.minDimension * (0.26f + it * 0.01f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                    }
                    drawCircle(Color.Black, 10.dp.toPx())
                    drawCircle(Color.LightGray, 3.dp.toPx())
                }
            }
            if (!floating && style != "video") {
                Box(Modifier.fillMaxSize().then(reveal).background(Brush.verticalGradient(
                    0f to Color(0x66000000), 0.29f to Color.Transparent,
                    0.53f to Color(0x1F000000),
                    0.79f to shade.copy(alpha = 0.82f), 1f to shade,
                )))
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = if (flagship && maxWidth >= 350.dp) 30.dp else 18.dp)) {
            if (flagship) {
                FlagshipHandle(actions.onDismiss, reveal)
            } else Row(Modifier.fillMaxWidth().padding(top = 6.dp).then(reveal), horizontalArrangement = Arrangement.SpaceBetween) {
                HeaderAction(onClick = actions.onDismiss) {
                    Icon(painterResource(Res.drawable.dino_expand_more), stringResource(Res.string.phone_collapse), tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (video) {
                    HeaderAction(onClick = { subtitles = !subtitles }) {
                        Icon(if (subtitles) SimpIcons.Subtitles else SimpIcons.SubtitlesOff,
                            stringResource(Res.string.phone_subtitles), tint = Color.White)
                    }
                    HeaderAction(onClick = actions.onEnterFullscreenVideo) {
                        Icon(SimpIcons.Fullscreen, stringResource(Res.string.phone_fullscreen), tint = Color.White)
                    }
                } else {
                    HeaderAction(onClick = actions.onShowComments) {
                        Icon(painterResource(Res.drawable.dino_chat_msg), stringResource(Res.string.comments), tint = Color.White)
                    }
                }
                if (!flagship) {
                    HeaderAction(onClick = { output = true }) {
                        Icon(painterResource(Res.drawable.dino_flagship_output_phone),
                            stringResource(Res.string.audio_output), Modifier.size(20.dp), tint = Color.White)
                    }
                }
                HeaderAction(onClick = actions.onShowMoreSheet) {
                    Icon(painterResource(Res.drawable.dino_more_horiz), stringResource(Res.string.more), tint = Color.White)
                }
            }
            if (lyricStyle) {
                FlagshipLyricsHeader(state, actions, reveal)
                Row(Modifier.weight(5f).fillMaxWidth().then(reveal), verticalAlignment = Alignment.Bottom) {
                    FlagshipLyrics(state, actions, Modifier.weight(1f).fillMaxHeight())
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FlagshipChevron { quickMenu = true }
                        LikeButton(state, actions, heart, glass = true)
                    }
                }
            } else if (floating) {
                Spacer(Modifier.height(playerHeight + 22.dp))
            } else {
                StyleFace(style, state, actions, Modifier.weight(if (short) 1f else 5f).fillMaxWidth().then(reveal))
            }
            if (!lyricStyle) Row(
                Modifier.fillMaxWidth().graphicsLayer {
                    alpha = ((motion.fraction - 0.24f) / 0.52f).coerceIn(0f, 1f)
                    translationY = (1f - motion.fraction) * size.height
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = state.screenData.nowPlayingTitle to state.screenData.artistName,
                        transitionSpec = {
                            (fadeIn(tween(320)) + slideInVertically(tween(350)) { it / 2 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 2 })
                        },
                        label = "track change",
                    ) { (title, artist) ->
                        Column(Modifier.fillMaxWidth()) {
                            Text(title, color = Color.White, style = typo().titleLarge, fontWeight = FontWeight.Bold,
                                maxLines = if (flagship || short) 1 else 2, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(artist, modifier = Modifier.weight(1f, fill = false)
                                    .clickable(onClick = actions.onNavigateToArtist).padding(vertical = 5.dp),
                                    color = Color(0xFFDFDFE3), style = typo().bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (!flagship && roomForQuality) state.audioQualityLabel?.let { label ->
                                    Text("  ·  " + label.substringBefore(" · "), color = Color.LightGray,
                                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable(onClick = actions.onShowInfo).padding(vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
                if (flagship && roomForQuality) state.audioCodec?.let { codec ->
                    val shape = RoundedCornerShape(6.dp)
                    Text(codec, color = Color.White, fontSize = 10.sp, maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp).clip(shape).border(1.dp, Color(0x66FFFFFF), shape)
                            .clickable(onClick = actions.onShowInfo).padding(horizontal = 5.dp, vertical = 3.dp))
                }
                LikeButton(state, actions, heart, glass = flagship)
                if (flagship) FlagshipChevron { quickMenu = true }
            }
            Box(Modifier.fillMaxWidth().then(reveal)) { SeekLine(state, actions, thick = flagship) }
            Spacer(Modifier.weight(1f))
            if (style == "ipod") {
                Box(Modifier.align(Alignment.CenterHorizontally).size(190.dp).background(Color(0xFF252529), CircleShape).then(reveal)) {
                    PhoneAction(actions.onShowQueue, Modifier.align(Alignment.TopCenter)) {
                        Icon(painterResource(Res.drawable.dino_flagship_queue), stringResource(Res.string.queue), Modifier.size(21.dp), tint = Color.White)
                    }
                    Box(Modifier.align(Alignment.Center).size(72.dp).background(Color.Black, CircleShape))
                    Box(Modifier.align(Alignment.Center)) { PhoneTransportRow(state, actions) }
                    PhoneAction(actions.onShowFullscreenLyrics, Modifier.align(Alignment.BottomCenter)) {
                        Icon(painterResource(Res.drawable.dino_flagship_lyrics), stringResource(Res.string.lyrics), Modifier.size(21.dp), tint = Color.White)
                    }
                }
            } else PhoneTransportRow(state, actions, motion)
            Spacer(Modifier.weight(1f))
            if (!flagship) Row(
                Modifier.fillMaxWidth().then(reveal).padding(bottom = if (short) 8.dp else 0.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val control = state.controllerState
                PhoneAction(onClick = { actions.onUIEvent(UIEvent.Shuffle) }) {
                    val turn by animateFloatAsState(if (control.isShuffle) 180f else 0f, spring(0.65f, 380f))
                    Icon(painterResource(Res.drawable.dino_shuffle), stringResource(Res.string.shuffle),
                        Modifier.graphicsLayer { rotationX = turn },
                        tint = if (control.isShuffle) Color.White else Color.Gray)
                }
                if (short) {
                    PhoneAction(onClick = actions.onShowFullscreenLyrics) {
                        Icon(painterResource(Res.drawable.dino_flagship_lyrics), stringResource(Res.string.lyrics), Modifier.size(21.dp), tint = Color.White)
                    }
                }
                PhoneAction(onClick = { audio = true }) {
                    Icon(painterResource(Res.drawable.dino_mochy_equalizer), stringResource(Res.string.phone_audio_lab), tint = Color.White)
                }
                if (short) {
                    PhoneAction(onClick = actions.onShowQueue) {
                        Icon(painterResource(Res.drawable.dino_flagship_queue), stringResource(Res.string.queue), Modifier.size(21.dp), tint = Color.White)
                    }
                }
                val spinRepeat = remember { Animatable(0f) }
                val repeatScope = rememberCoroutineScope()
                PhoneAction(onClick = {
                    actions.onUIEvent(UIEvent.Repeat)
                    repeatScope.launch {
                        spinRepeat.animateTo(1f, tween(120))
                        spinRepeat.animateTo(0f, spring(0.4f, 260f))
                    }
                }, modifier = Modifier.graphicsLayer { rotationZ = spinRepeat.value * 28f }) {
                    val one = control.repeatState is RepeatState.One
                    val off = control.repeatState is RepeatState.None
                    AnimatedContent(targetState = one to off, label = "repeat mode") { (single, disabled) ->
                        Icon(painterResource(if (single) Res.drawable.dino_repeat_one else Res.drawable.dino_repeat),
                            stringResource(if (single) Res.string.repeat_one else if (disabled) Res.string.repeat_off else Res.string.repeat_all),
                            modifier = Modifier.size(22.dp), tint = if (disabled) Color.Gray else Color.White)
                    }
                }
            }
            if (!short) PlayerPageCards(state, actions, reveal, startOnQueue = lyricStyle)
        }
        if (heart.active) key(heart) { FlyingHeart(heart) }
        if (flagship) {
            val items = buildList {
                add(FlagshipMenuItem(stringResource(Res.string.more), SimpIcons.MoreVert, actions.onShowMoreSheet))
                add(FlagshipMenuItem(stringResource(Res.string.sleep_timer_off), SimpIcons.AccessAlarm) { showTimer = true })
                if (state.screenData.isVideo) {
                    add(FlagshipMenuItem(stringResource(Res.string.music_video), SimpIcons.PlayCircle, actions.onEnterFullscreenVideo))
                }
                val repeatLabel = when (state.controllerState.repeatState) {
                    is RepeatState.One -> Res.string.repeat_one
                    is RepeatState.None -> Res.string.repeat_off
                    else -> Res.string.repeat_all
                }
                add(FlagshipMenuItem(stringResource(repeatLabel), SimpIcons.Repeat) { actions.onUIEvent(UIEvent.Repeat) })
                add(FlagshipMenuItem(stringResource(Res.string.shuffle), SimpIcons.Shuffle) { actions.onUIEvent(UIEvent.Shuffle) })
                add(FlagshipMenuItem(stringResource(Res.string.audio_output), SimpIcons.MusicCast) { output = true })
                add(FlagshipMenuItem(stringResource(Res.string.phone_audio_lab), SimpIcons.GraphicEq) { audio = true })
                add(FlagshipMenuItem(stringResource(Res.string.comments), SimpIcons.CommentOutline, actions.onShowComments))
                add(FlagshipMenuItem(stringResource(Res.string.now_playing_style), SimpIcons.Tune) { showStyle = true })
            }
            FlagshipQuickMenu(quickMenu, items, onDismiss = { quickMenu = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeekLine(state: NowPlayingContentState, actions: NowPlayingContentActions, thick: Boolean = false) {
    val timeline = state.timelineState
    val fraction = (state.sliderValue / 100f).coerceIn(0f, 1f)
    Column {
        if (timeline.isLive) {
            Text(stringResource(Res.string.phone_live), color = Color.White, style = typo().labelMedium)
        } else {
            val touch = remember { MutableInteractionSource() }
            val dragging by touch.collectIsDraggedAsState()
            val pressed by touch.collectIsPressedAsState()
            val lift by animateFloatAsState(if (dragging || pressed) 1f else 0f, spring(0.7f, 600f))
            ValueSlider(
                value = fraction,
                interactionSource = touch,
                onValueChange = { if (timeline.total > 0) actions.onSliderChange(it * 100f) },
                onValueChangeFinished = { if (timeline.total > 0) actions.onSliderChangeFinished() },
                modifier = Modifier.fillMaxWidth().height(40.dp),
                thumb = { Spacer(Modifier.size(0.dp)) },
                track = {
                    Box(Modifier.fillMaxWidth().height(((if (thick) 7f else 4f) + 5f * lift).dp).clip(CircleShape).background(Color(0x42FFFFFF))) {
                        Box(Modifier.fillMaxWidth((timeline.bufferedPercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(Color.Gray))
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color.White))
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(timeline.elapsedLabel(fraction), fontSize = 12.sp, style = typo().bodySmall, color = Color.LightGray)
                Text(timeline.lengthLabel(), fontSize = 12.sp, style = typo().bodySmall, color = Color.LightGray)
            }
        }
    }
}

@Composable
private fun LikeButton(state: NowPlayingContentState, actions: NowPlayingContentActions, heart: HeartFlight, glass: Boolean = false) {
    val liked = state.controllerState.isLiked
    PhoneAction(modifier = Modifier.onGloballyPositioned { heart.target = it.boundsInRoot().center }, onClick = {
        heart.active = !liked
        actions.onUIEvent(UIEvent.ToggleLike)
    }) {
        Box(
            Modifier.size(34.dp).background(if (glass) Color(0x45FFFFFF) else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder, stringResource(Res.string.like),
                Modifier.size(if (glass) 20.dp else 24.dp).graphicsLayer { scaleX = heart.landing.value; scaleY = scaleX },
                tint = if (liked && !glass) Color(0xFFFF7094) else Color.White)
        }
    }
}

@Composable
internal fun PhoneTransportRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    motion: PhoneMotion? = null,
) {
    val reveal = if (motion == null) Modifier else Modifier.graphicsLayer {
        alpha = ((motion.fraction - 0.25f) / 0.75f).coerceIn(0f, 1f)
    }
    val fullWidth = com.maxrave.simpmusic.extension.getScreenSizeInfo().wDP
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically) {
        val control = state.controllerState
        val skipTime = fullWidth >= 340 && motion?.style == "video" && !state.timelineState.isLive && state.timelineState.total > 0
        if (skipTime) JumpTen(state, actions, false, reveal)
        val speed = remember(actions.player) { HoldSpeed(actions.player) }
        PhoneSkipButton(next = false, speed = speed, enabled = control.isPreviousAvailable, modifier = reveal) {
            actions.onUIEvent(UIEvent.Previous)
        }
        var target by remember { mutableStateOf(Rect.Zero) }
        val play = if (motion == null) Modifier else Modifier
            .onGloballyPositioned { target = it.boundsInRoot() }
            .graphicsLayer {
                val from = motion.playButton
                val remaining = 1f - motion.fraction
                if (target != Rect.Zero && from != Rect.Zero) {
                    alpha = (motion.fraction / 0.22f).coerceIn(0f, 1f)
                    translationX = (from.center.x - target.center.x) * remaining
                    translationY = (from.center.y - target.center.y) * remaining
                    scaleX = 1f - 0.395f * remaining
                    scaleY = scaleX
                } else {
                    alpha = motion.fraction
                }
            }
        PhonePlayButton(control.isPlaying, false, play) { actions.onUIEvent(UIEvent.PlayPause) }
        PhoneSkipButton(next = true, speed = speed, enabled = control.isNextAvailable, modifier = reveal) {
            actions.onUIEvent(UIEvent.Next)
        }
        if (skipTime) JumpTen(state, actions, true, reveal)
    }
}

@Composable
private fun JumpTen(state: NowPlayingContentState, actions: NowPlayingContentActions, forward: Boolean, modifier: Modifier) {
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val direction = if (forward) 1 else -1
    PhoneAction(onClick = {
        val time = state.timelineFlow.value
        if (time.total > 0L && !time.isLive) {
            val target = (time.current + direction * 10000L).coerceIn(0L, time.total)
            actions.onUIEvent(UIEvent.UpdateProgress(target * 100f / time.total))
            scope.launch {
                rotation.animateTo(1f, tween(120))
                rotation.animateTo(0f, spring(0.4f, 260f))
            }
        }
    }, modifier = modifier) {
        Text(if (forward) "+10 s" else "−10 s",
            Modifier.graphicsLayer { rotationZ = direction * 32f * rotation.value },
            color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FlagshipChevron(onClick: () -> Unit) {
    PhoneAction(onClick) {
        Box(Modifier.size(34.dp).background(Color(0x45FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(Res.drawable.dino_expand_more), stringResource(Res.string.more),
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = 180f }, tint = Color.White)
        }
    }
}

@Composable
private fun HeaderAction(onClick: () -> Unit, content: @Composable () -> Unit) {
    PhoneAction(onClick) {
        Box(Modifier.size(36.dp).background(Color(0x45000000), CircleShape),
            contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
internal fun PhoneAction(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (down) 0.86f else 1f, spring(0.54f, 720f))
    Box(
        modifier.size(48.dp).graphicsLayer { scaleX = press; scaleY = press }
            .clickable(interactionSource = source, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
