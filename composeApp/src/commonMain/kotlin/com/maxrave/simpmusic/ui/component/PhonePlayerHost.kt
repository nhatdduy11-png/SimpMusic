package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.ui.icon.KeyboardArrowDown
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.NowPlayingScreenContent
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.viewModel.SharedViewModel
import org.koin.compose.koinInject

internal const val IMMERSIVE_STYLE = "immersive"
internal const val POSTER_STYLE = "poster"
internal const val FLOAT_STYLE = "floating"
internal val phoneStyles = listOf(
    IMMERSIVE_STYLE to "Flagship", POSTER_STYLE to "Poster", FLOAT_STYLE to "Floating",
    "turntable" to "Turntable", "timeline" to "Timeline", "lyrics" to "Lyrics",
    "ipod" to "iPod", "video" to "Video", "bedside" to "Bedside",
    "bedside_tiles" to "Bedside Tiles", "module" to "Module",
)
internal val LocalPhonePlayer = staticCompositionLocalOf<PhoneMotion?> { null }

@Stable
internal class PhoneMotion(val setOpen: (Boolean) -> Unit) {
    var height by mutableIntStateOf(1)
    var pendingCover: Pair<String, Rect>? = null
    var cover by mutableStateOf(Rect.Zero)
    var fraction by mutableFloatStateOf(0f)
    var dragging by mutableStateOf(false)
    var release by mutableIntStateOf(0)
    var style by mutableStateOf(IMMERSIVE_STYLE)
    var playButton by mutableStateOf(Rect.Zero)
    var releaseVelocity: Float? = null
}

@Composable
internal fun currentPlayerStyle(shared: SharedViewModel): String {
    LocalPhonePlayer.current?.let { return it.style }
    val style by remember(shared) { shared.getNowPlayingStyle() }
        .collectAsStateWithLifecycle(DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY)
    return style
}

// The mini and full player share one coordinate space and one drag fraction. No second
// window or independent artwork animation to catch up when a drag reverses direction.
@Composable
internal fun Modifier.playerDrag(motion: PhoneMotion, fromMini: Boolean, onStop: () -> Unit = {}): Modifier {
    val density = LocalDensity.current
    val dismissDistance = with(density) { 48.dp.toPx() }
    val travel = with(density) { 36.dp.toPx() }
    val releaseSpeed = with(density) { 300.dp.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    var origin by remember { mutableFloatStateOf(0f) }
    return draggable(
        orientation = Orientation.Vertical,
        state = rememberDraggableState { delta ->
            drag += delta
            motion.fraction = (origin - drag / motion.height).coerceIn(0f, 1f)
        },
        onDragStarted = {
            drag = 0f
            origin = motion.fraction
            motion.dragging = true
        },
        onDragStopped = { velocity ->
            motion.releaseVelocity = -velocity / motion.height
            when {
                fromMini && origin == 0f && drag > dismissDistance -> onStop()
                velocity < -releaseSpeed -> motion.setOpen(true)
                velocity > releaseSpeed -> motion.setOpen(false)
                drag < -travel -> motion.setOpen(true)
                drag > travel -> motion.setOpen(false)
                else -> motion.setOpen(origin >= 0.5f)
            }
            motion.dragging = false
            motion.release++
        },
    )
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun PhonePlayerHost(
    enabled: Boolean,
    expanded: Boolean,
    navController: NavController,
    viewModel: SharedViewModel,
    setOpen: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val latestOpen by rememberUpdatedState(setOpen)
    val motion = remember { PhoneMotion { latestOpen(it) } }
    val store = koinInject<DataStoreManager>()
    val saved by remember(store) { store.getString("now_playing_style") }.collectAsStateWithLifecycle(null)
    SideEffect {
        motion.style = phoneStyles.firstOrNull { it.first == saved }?.first ?: IMMERSIVE_STYLE
    }
    val halfDp = with(LocalDensity.current) { 0.5.dp.toPx() }
    LaunchedEffect(expanded, motion.dragging, motion.release) {
        if (!motion.dragging) {
            val velocity = motion.releaseVelocity
            motion.releaseVelocity = null
            val target = if (expanded) 1f else 0f
            val distance = target - motion.fraction
            if (distance == 0f) return@LaunchedEffect
            // Mochy BottomSheet.release, in fractions of the host height instead of dp.
            val spec = if (velocity == null) {
                spring<Float>(dampingRatio = 0.94f, stiffness = 240f, visibilityThreshold = 0.0005f)
            } else {
                val rate = if (kotlin.math.abs(distance) * motion.height > halfDp) velocity / distance else 0f
                val omega = rate.coerceIn(15.5f, 42f)
                spring<Float>(dampingRatio = 1f, stiffness = omega * omega, visibilityThreshold = 0.0005f)
            }
            animate(motion.fraction, target, initialVelocity = velocity ?: 0f, animationSpec = spec) { frame, _ ->
                motion.fraction = frame.coerceIn(0f, 1f)
            }
        }
    }
    val showing by remember { derivedStateOf { motion.fraction > 0f } }
    CompositionLocalProvider(LocalPhonePlayer provides motion) {
        Box(Modifier.fillMaxSize().onSizeChanged { motion.height = it.height.coerceAtLeast(1) }) {
            content()
            if (showing || expanded) {
                PlatformBackHandler(enabled = true) { setOpen(false) }
                ForceDarkContent {
                    NowPlayingScreenContent(
                        navController = navController,
                        sharedViewModel = viewModel,
                        isExpanded = expanded,
                        dismissIcon = SimpIcons.KeyboardArrowDown,
                        onDismiss = { setOpen(false) },
                    )
                }
            }
        }
    }
}
