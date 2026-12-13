package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import simpmusic.composeapp.generated.resources.transport_next
import simpmusic.composeapp.generated.resources.transport_previous
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.transport_pause
import simpmusic.composeapp.generated.resources.transport_play

import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import com.maxrave.domain.mediaservice.player.MediaPlayerInterface
import com.maxrave.domain.data.player.GenericPlaybackParameters
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch

// Adapted from Mochy Music PlayerControls and FlagshipTransport (GPL-3.0).
internal class HoldSpeed(private val player: MediaPlayerInterface) {
    private var base: GenericPlaybackParameters? = null
    private var applied: GenericPlaybackParameters? = null
    private var owner: Any? = null

    fun start(key: Any, factor: Float) {
        val original = base ?: player.playbackParameters
        base = original
        owner = key
        val temporary = original.copy(speed = (original.speed * factor).coerceIn(0.25f, 4f))
        player.playbackParameters = temporary
        applied = player.playbackParameters
    }

    fun end(key: Any) {
        if (owner !== key) return
        val restore = base
        if (restore != null && player.playbackParameters == applied) player.playbackParameters = restore
        base = null
        owner = null
        applied = null
    }
}

@Composable
private fun TransportButton(
    label: String,
    size: Dp,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onHold: (() -> Unit)? = null,
    onRelease: () -> Unit = {},
    glyph: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val release by rememberUpdatedState(onRelease)
    LaunchedEffect(down, enabled) { if (!down || !enabled) release() }
    DisposableEffect(source) { onDispose { release() } }
    val longPress: (() -> Unit)? = onHold?.let { hold -> { if (down) hold() } }
    val press by animateFloatAsState(if (down) 0.86f else 1f, spring(0.54f, 720f))
    Box(
        modifier.size(size).semantics { contentDescription = label }
            .combinedClickable(
                interactionSource = source, indication = null, enabled = enabled,
                role = Role.Button, onLongClick = longPress, onClick = onClick,
            )
            .graphicsLayer { scaleX = press; scaleY = press },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

@Composable
internal fun PhonePlayButton(playing: Boolean, mini: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val label = stringResource(if (playing) Res.string.transport_pause else Res.string.transport_play)
    TransportButton(label, if (mini) 48.dp else 76.dp, true, modifier, onClick) {
        AnimatedPlayGlyph(playing, Color.White, if (mini) 19.dp else 38.dp)
    }
}

@Composable
internal fun PhoneSkipButton(
    next: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    mini: Boolean = false,
    speed: HoldSpeed? = null,
    onClick: () -> Unit,
) {
    var holding by remember { mutableStateOf(false) }
    val key = remember(speed) { Any() }
    DisposableEffect(key) { onDispose { speed?.end(key) } }
    val cycle = remember { SkipCycleState() }
    LaunchedEffect(holding) {
        while (holding) {
            launch { cycle.step() }
            delay(if (next) 420L else 900L)
        }
    }
    val scope = rememberCoroutineScope()
    val label = stringResource(if (next) Res.string.transport_next else Res.string.transport_previous)
    TransportButton(label, if (mini) 48.dp else 64.dp, enabled, modifier, {
        onClick()
        scope.launch { cycle.step() }
    }, onHold = if (speed == null) null else ({
        holding = true
        speed.start(key, if (next) 2f else 0.5f)
    }), onRelease = {
        holding = false
        speed?.end(key)
    }) {
        AnimatedSkipGlyph(cycle, !next, if (enabled) Color.White else Color.Gray, if (mini) 19.dp else 42.dp)
        val badge by animateFloatAsState(if (holding) 1f else 0f, spring(0.6f, 520f))
        if (badge > 0.01f) Text(if (next) "2×" else "0.5×", color = Color.White, fontSize = 12.sp,
            modifier = Modifier.graphicsLayer {
                translationY = -24.dp.toPx()
                scaleX = badge
                scaleY = badge
            })
    }
}
