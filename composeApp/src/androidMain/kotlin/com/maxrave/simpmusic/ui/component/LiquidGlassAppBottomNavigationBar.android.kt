package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.maxrave.domain.data.player.GenericMediaItem
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.ui.navigation.destination.home.*
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.ui.theme.press3D
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*
import kotlin.reflect.KClass

@Composable
actual fun LiquidGlassAppBottomNavigationBar(
    startDestination: Any,
    navController: NavController,
    backdrop: PlatformBackdrop,
    viewModel: SharedViewModel,
    isScrolledToTop: Boolean,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    onOpenNowPlaying: () -> Unit,
    liquidGlass: Boolean,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit,
) {
    val now by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val visible = now?.mediaItem?.let { it != GenericMediaItem.EMPTY } == true
    val entry by navController.currentBackStackEntryAsState()
    val destinations = listOf(HomeDestination, SearchDestination, LibraryDestination, ProfileDestination)
    val labels = listOf(Res.string.home, Res.string.search, Res.string.library, Res.string.phone_profile)
    var lastTab by rememberSaveable { mutableIntStateOf(0) }
    val current = entry?.destination
    val tab = destinations.indexOfFirst { current?.hasRoute(it::class) == true }
    val selected = when {
        tab >= 0 -> tab
        current?.hasRoute(SettingsDestination::class) == true || current?.hasRoute(AudioLabDestination::class) == true ||
            current?.hasRoute(AnalyticsDestination::class) == true || current?.hasRoute(MixForYouDestination::class) == true -> 3
        else -> lastTab
    }
    var movingRight by remember { mutableStateOf(true) }
    LaunchedEffect(selected) {
        if (selected != lastTab) movingRight = selected > lastTab
        lastTab = selected
    }
    val pickTab: (Int) -> Unit = { index ->
        val destination = destinations[index]
        if (tab == index) {
            reloadDestinationIfNeeded(destination::class)
        } else {
            navController.navigate(destination) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val pick by rememberUpdatedState(pickTab)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var dragged by remember { mutableStateOf<Float?>(null) }
    var tapped by remember { mutableStateOf(false) }
    LaunchedEffect(selected) {
        tapped = true
        kotlinx.coroutines.delay(450L)
        tapped = false
    }
    val raised = tapped || dragged != null
    val lift by animateFloatAsState(if (raised) 1f else 0f, if (raised) spring(0.55f, 420f) else spring(0.7f, 300f))
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible) {
            DockPlayer(viewModel, onOpenNowPlaying, backdrop, liquidGlass)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(62.dp).dockGlass(backdrop, CircleShape, liquidGlass)
                .padding(horizontal = 6.dp, vertical = 8.dp)
                .pointerInput(rtl) {
                    fun position(x: Float): Float {
                        val fraction = x / size.width.coerceAtLeast(1)
                        return ((if (rtl) 1f - fraction else fraction) * 4f - 0.5f).coerceIn(0f, 3f)
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = position(it.x) },
                        onDragCancel = { dragged = null },
                        onDragEnd = {
                            val target = dragged?.roundToInt()
                            dragged = null
                            if (target != null) pick(target)
                        },
                    ) { change, _ ->
                        change.consume()
                        dragged = position(change.position.x)
                    }
                },
        ) {
            val cell = maxWidth / 4
            val target = dragged ?: selected.toFloat()
            val goingRight = if (dragged != null) target > selected else if (selected == lastTab) movingRight else selected > lastTab
            val start by animateFloatAsState(target, spring(0.82f, if (goingRight) 320f else 700f))
            val end by animateFloatAsState(target + 1f, spring(0.82f, if (goingRight) 700f else 320f))
            Box(
                Modifier.offset(x = cell * start + 2.dp)
                    .width((cell * (end - start) - 4.dp).coerceAtLeast(1.dp))
                    .fillMaxHeight().graphicsLayer {
                        scaleX = 1f + lift * 0.07f
                        scaleY = 1f + lift * 0.12f
                    }.background(Color.White.copy(alpha = 0.1f + 0.07f * lift), CircleShape),
            )
            Row(Modifier.fillMaxSize()) {
                labels.forEachIndexed { index, label ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(selected == index, role = Role.Tab) { pick(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        DockIcon(index, target.roundToInt() == index, stringResource(label))
                    }
                }
            }
        }
    }
}

// The screen is recorded by App, outside the dock. Only the sampled pixels are blurred.
private fun Modifier.dockGlass(backdrop: PlatformBackdrop, shape: Shape, liquid: Boolean): Modifier {
    val base = clip(shape).border(0.8.dp, Color.White.copy(alpha = 0.06f), shape)
    if (!isLyricsBlurSupported()) return base.background(Color(0xEA141416))
    return base.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = { blur(36.dp.toPx()) },
        onDrawSurface = {
            drawRect(Brush.verticalGradient(
                if (liquid) listOf(Color(0xBA1C1C1E), Color(0xCB101012))
                else listOf(Color(0xD11C1C1E), Color(0xE0121214)),
            ))
        },
    )
}

@Composable
private fun DockIcon(index: Int, active: Boolean, label: String) {
    val lit by animateFloatAsState(if (active) 1f else 0f, spring(0.75f, 520f))
    Canvas(Modifier.size(if (index < 2) 22.dp else 24.dp).semantics { contentDescription = label }) {
        val unit = size.width / 24f
        val ink = Color.White.copy(alpha = 0.7f + 0.3f * lit.coerceIn(0f, 1f))
        val fill = Color.White.copy(alpha = lit.coerceIn(0f, 1f))
        val stroke = Stroke(2.1f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        when (index) {
            0 -> {
                val home = Path().apply {
                    moveTo(1.8f * unit, 10f * unit)
                    lineTo(12f * unit, 2f * unit)
                    lineTo(22.2f * unit, 10f * unit)
                    lineTo(22.2f * unit, 22f * unit)
                    lineTo(15.2f * unit, 22f * unit)
                    lineTo(15.2f * unit, 14f * unit)
                    lineTo(8.8f * unit, 14f * unit)
                    lineTo(8.8f * unit, 22f * unit)
                    lineTo(1.8f * unit, 22f * unit)
                    close()
                }
                drawPath(home, fill)
                drawPath(home, ink, style = stroke)
            }
            1 -> {
                drawCircle(fill, 8f * unit, point(10f, 10f))
                drawCircle(ink, 8f * unit, point(10f, 10f), style = stroke)
                drawLine(ink, point(16f, 16f), point(22.5f, 22.5f), stroke.width, StrokeCap.Round)
            }
            2 -> {
                val radius = CornerRadius(3f * unit)
                val bounds = Size(17f * unit, 18f * unit)
                drawLine(ink, point(2f, 6f), point(2f, 19f), stroke.width, StrokeCap.Round)
                drawRoundRect(fill, point(5f, 3f), bounds, radius)
                drawRoundRect(ink, point(5f, 3f), bounds, radius, style = stroke)
                val note = androidx.compose.ui.graphics.lerp(ink, Color.Black, lit.coerceIn(0f, 1f))
                drawCircle(note, 2.5f * unit, point(12f, 15f))
                drawLine(note, point(13.5f, 15f), point(13.5f, 9f), stroke.width)
                drawLine(note, point(12.5f, 9f), point(17f, 9f), stroke.width)
            }
            else -> {
                val mark = Path().apply {
                    moveTo(4f * unit, 5f * unit)
                    cubicTo(4f * unit, 2f * unit, 6f * unit, 1f * unit, 9f * unit, 3f * unit)
                    lineTo(20f * unit, 10f * unit)
                    quadraticTo(23f * unit, 12f * unit, 20f * unit, 14f * unit)
                    lineTo(9f * unit, 21f * unit)
                    cubicTo(6f * unit, 23f * unit, 4f * unit, 22f * unit, 4f * unit, 19f * unit)
                    close()
                }
                drawPath(mark, fill)
                drawPath(mark, ink, style = stroke)
                val accent = androidx.compose.ui.graphics.lerp(ink, Color.Black, lit.coerceIn(0f, 1f))
                drawCircle(accent, 2f * unit, point(10f, 10f))
                drawLine(accent, point(8f, 15f), point(13f, 15f), stroke.width, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun DockPlayer(viewModel: SharedViewModel, open: () -> Unit, backdrop: PlatformBackdrop, liquid: Boolean) {
    val motion = LocalPhonePlayer.current ?: return
    androidx.compose.runtime.DisposableEffect(motion) {
        onDispose {
            motion.cover = androidx.compose.ui.geometry.Rect.Zero
            motion.playButton = androidx.compose.ui.geometry.Rect.Zero
        }
    }
    val data by viewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val state by viewModel.controllerState.collectAsStateWithLifecycle()
    val timeline = viewModel.timeline.collectAsStateWithLifecycle()
    val latest by rememberUpdatedState(state)
    val swipe = remember { mutableFloatStateOf(0f) }
    val translation by animateFloatAsState(swipe.floatValue, spring(0.8f, 720f))
    Box(
        Modifier.fillMaxWidth().height(64.dp)
            .graphicsLayer { alpha = (1f - motion.fraction / 0.24f).coerceIn(0f, 1f) }
            .press3D(maxTilt = 6f, pressedScale = 0.97f)
            .dockGlass(backdrop, RoundedCornerShape(20.dp), liquid)
            .playerDrag(motion, fromMini = true) {
                viewModel.stopPlayer()
                viewModel.isServiceRunning = false
            }.clickable(onClick = open)
            .drawBehind {
                val time = timeline.value
                if (!time.isLive && time.total > 0L) {
                    val completed = (time.current.toFloat() / time.total).coerceIn(0f, 1f)
                    val inset = 11.dp.toPx()
                    val y = size.height - 1.5.dp.toPx()
                    val width = (size.width - 2f * inset).coerceAtLeast(0f)
                    drawLine(Color.White.copy(alpha = 0.13f), Offset(inset, y), Offset(inset + width, y))
                    drawLine(Color.White.copy(alpha = 0.68f), Offset(inset, y), Offset(inset + width * completed, y))
                }
            },
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                    .pointerInput(viewModel) {
                        val threshold = 52.dp.toPx()
                        detectHorizontalDragGestures(
                            onDragCancel = { swipe.floatValue = 0f },
                            onDragEnd = {
                                when {
                                    swipe.floatValue < -threshold && latest.isNextAvailable -> viewModel.onUIEvent(UIEvent.Next)
                                    swipe.floatValue > threshold && latest.isPreviousAvailable -> viewModel.onUIEvent(UIEvent.Previous)
                                }
                                swipe.floatValue = 0f
                            },
                        ) { change, dx ->
                            change.consume()
                            swipe.floatValue += dx
                        }
                    }.graphicsLayer { translationX = translation },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Crossfade(
                    targetState = data.thumbnailURL,
                    modifier = Modifier.width(if (data.isVideo) 85.dp else 48.dp).height(48.dp).onGloballyPositioned { motion.cover = it.boundsInRoot() }
                        .clip(RoundedCornerShape(9.dp)),
                    animationSpec = tween(350),
                ) { cover ->
                    AsyncImage(
                        model = cover, contentDescription = null, modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop, fallback = rememberHolderPainter(),
                    )
                }
                Spacer(Modifier.width(12.dp))
                AnimatedContent(
                    targetState = data.nowPlayingTitle to data.artistName,
                    transitionSpec = {
                        (androidx.compose.animation.fadeIn(tween(180)) +
                            androidx.compose.animation.slideInVertically(tween(240)) { it / 4 })
                            .togetherWith(androidx.compose.animation.fadeOut(tween(120)))
                    },
                    modifier = Modifier.weight(1f).padding(end = 3.dp),
                    label = "dock metadata",
                ) { (title, artist) ->
                    Column {
                        Text(title, style = typo().titleSmall, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = typo().bodySmall, fontSize = 13.sp, lineHeight = 16.sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            PhonePlayButton(state.isPlaying, true, Modifier.onGloballyPositioned { motion.playButton = it.boundsInRoot() }) { viewModel.onUIEvent(UIEvent.PlayPause) }
            PhoneSkipButton(next = true, enabled = state.isNextAvailable, mini = true) {
                viewModel.onUIEvent(UIEvent.Next)
            }
        }
    }
}
