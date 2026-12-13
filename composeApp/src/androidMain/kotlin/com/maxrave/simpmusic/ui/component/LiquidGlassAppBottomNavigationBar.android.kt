package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.navigation.destination.home.*
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.theme.typo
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
    val icons = listOf(SimpIcons.Home, SimpIcons.Search, SimpIcons.LibraryMusic, SimpIcons.Person)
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
    Column(
        Modifier.fillMaxWidth().background(Color.Black).navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnimatedVisibility(visible) {
            DockPlayer(viewModel, onOpenNowPlaying)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(56.dp).clip(CircleShape)
                .background(Color(0xFF141416)).padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            val cell = maxWidth / 4
            // Lead/trail spring tuning follows Mochy Music's NavPill (realidkroo/Mochy-Music, GPL-3.0).
            val goingRight = if (selected == lastTab) movingRight else selected > lastTab
            val start by animateFloatAsState(selected.toFloat(), spring(0.82f, if (goingRight) 320f else 700f))
            val end by animateFloatAsState(selected + 1f, spring(0.82f, if (goingRight) 700f else 320f))
            Box(
                Modifier.offset(x = cell * start + 4.dp)
                    .width((cell * (end - start) - 8.dp).coerceAtLeast(1.dp))
                    .fillMaxHeight().background(Color(0xFF353539), CircleShape),
            )
            Row(Modifier.fillMaxSize()) {
                destinations.forEachIndexed { index, destination ->
                    val active = selected == index
                    val scale by animateFloatAsState(if (active) 1.13f else 1f, spring(0.55f, 420f))
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(active, role = Role.Tab) {
                                if (tab == index) {
                                    reloadDestinationIfNeeded(destination::class)
                                } else {
                                    navController.navigate(destination) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icons[index], stringResource(labels[index]),
                            Modifier.size(23.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                            tint = if (active) Color.White else Color(0xFFB4B4B9))
                    }
                }
            }
        }
    }
}

@Composable
private fun DockPlayer(viewModel: SharedViewModel, open: () -> Unit) {
    val motion = LocalPhonePlayer.current ?: return
    val data by viewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val state by viewModel.controllerState.collectAsStateWithLifecycle()
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val latest by rememberUpdatedState(state)
    val swipe = remember { mutableFloatStateOf(0f) }
    val translation by animateFloatAsState(swipe.floatValue, spring(0.8f, 720f))
    Box(
        Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(15.dp))
            .graphicsLayer { alpha = (1f - motion.fraction * 5f).coerceIn(0f, 1f) }
            .background(Color(0xFF1A1A1D))
            .playerDrag(motion, fromMini = true) {
                viewModel.stopPlayer()
                viewModel.isServiceRunning = false
            }.clickable(onClick = open),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.size(48.dp).onGloballyPositioned { motion.cover = it.boundsInRoot() }
                        .clip(RoundedCornerShape(9.dp)),
                    animationSpec = tween(350),
                ) { cover ->
                    AsyncImage(
                        model = cover, contentDescription = null, modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop, fallback = rememberHolderPainter(),
                    )
                }
                Spacer(Modifier.width(10.dp))
                AnimatedContent(
                    targetState = data.nowPlayingTitle to data.artistName,
                    modifier = Modifier.weight(1f).onGloballyPositioned { motion.info = it.boundsInRoot() },
                    label = "dock metadata",
                ) { (title, artist) ->
                    Column {
                        Text(title, style = typo().titleSmall, fontSize = 14.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist, style = typo().bodySmall, fontSize = 12.sp, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            PhonePlayButton(state.isPlaying, true, Modifier.onGloballyPositioned { motion.playButton = it.boundsInRoot() }) { viewModel.onUIEvent(UIEvent.PlayPause) }
            PhoneSkipButton(next = true, enabled = state.isNextAvailable, mini = true) {
                viewModel.onUIEvent(UIEvent.Next)
            }
        }
        if (timeline.total > 0 && !timeline.isLive) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp).background(Color.DarkGray)) {
                Box(Modifier.fillMaxWidth((timeline.current.toFloat() / timeline.total).coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
            }
        }
    }
}
