package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedContent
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
import com.maxrave.simpmusic.expect.ui.CoverFeather
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*
import kotlin.math.abs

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
        val heart = remember(state.videoId) { HeartFlight() }
        val bars = WindowInsets.systemBars.asPaddingValues()
        val room = maxHeight - bars.calculateTopPadding() - bars.calculateBottomPadding()
        val short = room < 550.dp
        val roomForQuality = !short && maxWidth >= 345.dp
        val style = if (short || (video && motion.style != "video")) IMMERSIVE_STYLE else motion.style
        val disc = style == "turntable"
        val floating = style == FLOAT_STYLE || disc
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val poster = motion.style == POSTER_STYLE || short
        val playerHeight = when {
            floating -> minOf((room - 370.dp) * 0.85f, maxWidth - 36.dp).coerceAtLeast(1.dp)
            style == "video" -> maxWidth / state.videoAspectRatio.coerceAtLeast(1f)
            style == "ipod" -> maxHeight * 0.34f
            poster -> maxHeight
            else -> maxHeight * 0.59f
        }
        val shade = androidx.compose.ui.graphics.lerp(Color.Black, state.startColor.value, if (floating) 0.42f else 0.22f)
        val inset = if (floating) (maxWidth - playerHeight) / 2 else 0.dp
        val top = if (style == "video") (room * 0.3f - playerHeight / 2).coerceAtLeast(0.dp) else if (floating) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 54.dp else 0.dp
        val reveal = Modifier.graphicsLayer { alpha = ((motion.fraction - 0.25f) / 0.75f).coerceIn(0f, 1f) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = motion.fraction }
            .background(Brush.verticalGradient(0f to Color.Black, 0.59f to shade, 1f to Color.Black)))
        Box(
            Modifier.padding(start = inset, end = inset, top = top).fillMaxWidth().height(playerHeight).graphicsLayer {
                val start = motion.cover
                val remaining = 1f - motion.fraction
                transformOrigin = TransformOrigin(0f, 0f)
                if (start != Rect.Zero && size.width > 0f && size.height > 0f) {
                    translationX = (start.left - inset.toPx()) * remaining
                    translationY = (start.top - top.toPx()) * remaining
                    scaleX = 1f + (start.width / size.width - 1f) * remaining
                    scaleY = 1f + (start.height / size.height - 1f) * remaining
                    shape = if (disc) CircleShape else RoundedCornerShape(((if (floating) 26f else 0f) * motion.fraction + 9f * remaining).dp)
                    clip = true
                } else {
                    translationY = motion.height * remaining
                }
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
                    CoverFeather(Modifier.fillMaxSize().then(wipe), cover)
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
                    0f to Color(0x99000000), 0.24f to Color.Transparent,
                    (if (poster) 0.39f else 0.54f) to Color(0x30000000),
                    (if (poster) 0.58f else 0.79f) to Color(0xD9000000),
                    1f to if (poster) Color(0xEC000000) else shade,
                )))
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().then(reveal), horizontalArrangement = Arrangement.SpaceBetween) {
                PhoneAction(onClick = actions.onDismiss) {
                    Icon(SimpIcons.KeyboardArrowDown, stringResource(Res.string.phone_collapse), tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                if (video) {
                    PhoneAction(onClick = { subtitles = !subtitles }) {
                        Icon(if (subtitles) SimpIcons.Subtitles else SimpIcons.SubtitlesOff,
                            stringResource(Res.string.phone_subtitles), tint = Color.White)
                    }
                    PhoneAction(onClick = actions.onEnterFullscreenVideo) {
                        Icon(SimpIcons.Fullscreen, stringResource(Res.string.phone_fullscreen), tint = Color.White)
                    }
                } else {
                    PhoneAction(onClick = actions.onShowComments) {
                        Icon(SimpIcons.CommentOutline, stringResource(Res.string.comments), tint = Color.White)
                    }
                }
                PhoneAction(onClick = { output = true }) {
                    Icon(SimpIcons.MusicCast, stringResource(Res.string.audio_output), tint = Color.White)
                }
                PhoneAction(onClick = actions.onShowMoreSheet) {
                    Icon(SimpIcons.MoreVert, stringResource(Res.string.more), tint = Color.White)
                }
            }
            if (floating) {
                Spacer(Modifier.height(playerHeight + 22.dp))
            } else {
                StyleFace(style, state, actions, Modifier.weight(if (short) 1f else 5f).fillMaxWidth().then(reveal))
            }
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
                        transitionSpec = {
                            (fadeIn(tween(320)) + slideInVertically(tween(350)) { it / 2 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 2 })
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
                    LikeButton(state, actions, heart)
                }
            }
            Box(Modifier.fillMaxWidth().then(reveal)) { SeekLine(state, actions) }
            Spacer(Modifier.weight(1f))
            if (style == "ipod") {
                Box(Modifier.align(Alignment.CenterHorizontally).size(190.dp).background(Color(0xFF252529), CircleShape).then(reveal)) {
                    PhoneAction(actions.onShowQueue, Modifier.align(Alignment.TopCenter)) {
                        Icon(SimpIcons.QueueMusic, stringResource(Res.string.queue), tint = Color.White)
                    }
                    Box(Modifier.align(Alignment.Center).size(72.dp).background(Color.Black, CircleShape))
                    Box(Modifier.align(Alignment.Center)) { PhoneTransportRow(state, actions) }
                    PhoneAction(actions.onShowFullscreenLyrics, Modifier.align(Alignment.BottomCenter)) {
                        Icon(SimpIcons.Lyrics, stringResource(Res.string.lyrics), tint = Color.White)
                    }
                }
            } else PhoneTransportRow(state, actions, motion)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().then(reveal).padding(bottom = if (short) 8.dp else 0.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val control = state.controllerState
                PhoneAction(onClick = { actions.onUIEvent(UIEvent.Shuffle) }) {
                    val turn by animateFloatAsState(if (control.isShuffle) 180f else 0f, spring(0.65f, 380f))
                    Icon(SimpIcons.Shuffle, stringResource(Res.string.shuffle),
                        Modifier.graphicsLayer { rotationX = turn },
                        tint = if (control.isShuffle) Color.White else Color.Gray)
                }
                if (short) {
                    PhoneAction(onClick = actions.onShowFullscreenLyrics) {
                        Icon(SimpIcons.Lyrics, stringResource(Res.string.lyrics), tint = Color.White)
                    }
                }
                PhoneAction(onClick = { audio = true }) {
                    Icon(SimpIcons.GraphicEq, stringResource(Res.string.phone_audio_lab), tint = Color.White)
                }
                if (short) {
                    PhoneAction(onClick = actions.onShowQueue) {
                        Icon(SimpIcons.QueueMusic, stringResource(Res.string.queue), tint = Color.White)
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
                        Icon(if (single) SimpIcons.RepeatOne else SimpIcons.Repeat,
                            stringResource(if (single) Res.string.repeat_one else if (disabled) Res.string.repeat_off else Res.string.repeat_all),
                            tint = if (disabled) Color.Gray else Color.White)
                    }
                }
            }
            if (!short) PlayerPageCards(state, actions, reveal)
        }
        if (heart.active) key(heart) { FlyingHeart(heart) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeekLine(state: NowPlayingContentState, actions: NowPlayingContentActions) {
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
                thumb = { Box(Modifier.size((5f + 9f * lift).dp).background(Color.White, CircleShape)) },
                track = {
                    Box(Modifier.fillMaxWidth().height((4f + 5f * lift).dp).clip(CircleShape).background(Color(0xFF414144))) {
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
private fun LikeButton(state: NowPlayingContentState, actions: NowPlayingContentActions, heart: HeartFlight) {
    val liked = state.controllerState.isLiked
    PhoneAction(modifier = Modifier.onGloballyPositioned { heart.target = it.boundsInRoot().center }, onClick = {
        heart.active = !liked
        actions.onUIEvent(UIEvent.ToggleLike)
    }) {
        Icon(if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder, stringResource(Res.string.like),
            Modifier.graphicsLayer { scaleX = heart.landing.value; scaleY = scaleX },
            tint = if (liked) Color(0xFFFF7094) else Color.White)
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
