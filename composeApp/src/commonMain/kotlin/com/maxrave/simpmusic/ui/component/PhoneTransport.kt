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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.transport_pause
import simpmusic.composeapp.generated.resources.transport_play

@Composable
internal fun PhonePlayButton(playing: Boolean, mini: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.82f else 1f, spring(0.54f, 720f))
    val morph by animateFloatAsState(if (playing) 1f else 0f, spring(0.82f, 700f))
    val label = stringResource(if (playing) Res.string.transport_pause else Res.string.transport_play)
    IconButton(onClick = onClick, interactionSource = source, modifier = Modifier.size(if (mini) 48.dp else 76.dp)) {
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
            }
            segment(0.17f, 0.53f - 0.12f * t, 0.09f, 0.295f - 0.205f * t)
            segment(0.53f + 0.06f * t, 0.89f - 0.06f * t, 0.295f - 0.205f * t, 0.5f - 0.41f * t)
        }
    }
}
