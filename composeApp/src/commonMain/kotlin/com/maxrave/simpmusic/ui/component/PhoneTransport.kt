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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.launch

@Composable
private fun TransportButton(
    label: String,
    size: Dp,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (down) 0.86f else 1f, spring(0.54f, 720f))
    Box(
        modifier.size(size).semantics { contentDescription = label }
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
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
    onClick: () -> Unit,
) {
    val cycle = remember { SkipCycleState() }
    val scope = rememberCoroutineScope()
    val label = stringResource(if (next) Res.string.transport_next else Res.string.transport_previous)
    TransportButton(label, if (mini) 48.dp else 64.dp, enabled, modifier, {
        onClick()
        scope.launch { cycle.step() }
    }) {
        AnimatedSkipGlyph(cycle, !next, if (enabled) Color.White else Color.Gray, if (mini) 19.dp else 42.dp)
    }
}
