package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
internal fun PhonePlayButton(playing: Boolean, mini: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.82f else 1f, spring(0.54f, 720f))
    val morph by animateFloatAsState(if (playing) 1f else 0f, spring(0.82f, 700f))
    val label = stringResource(if (playing) Res.string.transport_pause else Res.string.transport_play)
    IconButton(onClick = onClick, interactionSource = source, modifier = modifier.size(if (mini) 48.dp else 76.dp)) {
        Canvas(
            Modifier.size(if (mini) 23.dp else 38.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .semantics { contentDescription = label },
        ) {
            val t = morph.coerceIn(0f, 1f)
            val w = size.width
            // Two trapezoids share an edge in the triangle and separate into pause bars.
            fun segment(left: Float, right: Float, start: Float, end: Float) {
                val path = Path().apply {
                    moveTo(left * w, start * w)
                    lineTo(right * w, end * w)
                    lineTo(right * w, (1f - end) * w)
                    lineTo(left * w, (1f - start) * w)
                    close()
                }
                drawPath(path, Color.White)
                drawPath(path, Color.White, style = Stroke(width = w * 0.07f, join = StrokeJoin.Round))
            }
            segment(0.17f, 0.53f - 0.12f * t, 0.09f, 0.295f - 0.205f * t)
            segment(0.53f + 0.06f * t, 0.89f - 0.06f * t, 0.295f - 0.205f * t, 0.5f - 0.41f * t)
        }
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
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.54f, 720f))
    val label = stringResource(if (next) Res.string.transport_next else Res.string.transport_previous)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactions,
        modifier = modifier.size(if (mini) 48.dp else 64.dp),
    ) {
        Canvas(
            Modifier.size(if (mini) 23.dp else 42.dp).semantics { contentDescription = label }
                .graphicsLayer {
                    val direction = if (next) 1f else -1f
                    scaleY = 1f - press * 0.18f
                    scaleX = direction * scaleY
                    translationX = direction * size.width * 0.12f * press
                },
        ) {
            val ink = if (enabled) Color.White else Color.Gray
            val w = size.width
            repeat(2) { index ->
                val x = (0.08f + index * 0.42f) * w
                val triangle = Path().apply {
                    moveTo(x, w * 0.2f)
                    lineTo(x + 0.42f * w, w * 0.5f)
                    lineTo(x, w * 0.8f)
                    close()
                }
                drawPath(triangle, ink)
                drawPath(triangle, ink, style = Stroke(width = w * 0.1f, join = StrokeJoin.Round))
            }
        }
    }
}
