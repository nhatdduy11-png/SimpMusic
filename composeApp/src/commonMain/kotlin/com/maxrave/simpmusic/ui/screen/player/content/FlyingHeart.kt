// Adapted from realidkroo/Mochy-Music LikeBurst.kt (GPL-3.0).
package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.SimpIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

internal class HeartFlight {
    var active by mutableStateOf(false)
    var target by mutableStateOf(Offset.Zero)
    val landing = Animatable(1f)
}

private fun arc(start: Offset, control: Offset, end: Offset, t: Float): Offset =
    start * ((1f - t) * (1f - t)) + control * (2f * (1f - t) * t) + end * (t * t)

@Composable
internal fun FlyingHeart(heart: HeartFlight) {
    val travel = remember { Animatable(0f) }
    val scale = remember { Animatable(0.23f) }
    val burst = remember { Animatable(0f) }
    val bob = remember { Animatable(0f) }
    val home = remember { Animatable(0f) }
    val red = remember { Animatable(0f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var middle by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(heart) {
        try {
            val pop = launch { scale.animateTo(1f, tween(460, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f))) }
            travel.animateTo(1f, tween(460, easing = CubicBezierEasing(0.3f, 1.22f, 0.5f, 1f)))
            pop.join()
            launch {
                red.animateTo(1f, tween(110))
                delay(160)
                red.animateTo(0f, tween(520))
            }
            launch { burst.animateTo(1f, tween(620, easing = LinearOutSlowInEasing)) }
            scale.animateTo(1.32f, tween(110, easing = LinearOutSlowInEasing))
            launch { scale.animateTo(1f, spring(0.3f, 360f)) }
            bob.animateTo(1f, tween(640, easing = LinearEasing))
            home.animateTo(1f, tween(540, easing = CubicBezierEasing(0.5f, -0.18f, 0.7f, 1f)))
            heart.landing.animateTo(1.3f, tween(90, easing = LinearOutSlowInEasing))
            heart.landing.animateTo(1f, spring(0.35f, 520f))
        } finally {
            heart.active = false
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {
        offset = it.positionInRoot()
        middle = Offset(it.size.width / 2f, it.size.height * 0.44f)
    }) {
        repeat(8) { i ->
            val a = i * 0.7853982f
            Icon(SimpIcons.Favorite, null, Modifier.size(14.dp).graphicsLayer {
                val t = burst.value
                val pos = middle + Offset(cos(a), sin(a)) * ((34f + 68f * t).dp.toPx())
                translationX = pos.x - size.width / 2
                translationY = pos.y - size.height / 2
                alpha = if (t == 0f) 0f else 1f - t
            }, tint = if (i % 3 == 0) Color.White else Color(0xFFFF5074))
        }
        Icon(SimpIcons.Favorite, null, Modifier.size(104.dp).graphicsLayer {
            val target = heart.target - offset
            val f = bob.value
            val h = home.value
            val position = when {
                h != 0f -> arc(middle + Offset(7.dp.toPx(), -16.dp.toPx()),
                    Offset(middle.x * 0.75f + target.x * 0.25f, middle.y - 106.dp.toPx()), target, h)
                f > 0f -> middle + Offset(sin(f * 7.854f) * 7.dp.toPx(), -sin(f * 6.283f) * 9.dp.toPx() - f * 16.dp.toPx())
                else -> arc(target, Offset((target.x + middle.x) / 2f + 48.dp.toPx(),
                    minOf(target.y, middle.y) - 110.dp.toPx()), middle, travel.value)
            }
            translationX = position.x - size.width / 2f
            translationY = position.y - size.height / 2f
            rotationZ = sin(f * 9.425f) * 8f
            scaleX = scale.value * (1f - 0.77f * h * h)
            scaleY = scaleX
            alpha = ((1f - h) / 0.16f).coerceIn(0f, 1f)
        }, tint = androidx.compose.ui.graphics.lerp(Color.White, Color(0xFFFF305F), red.value))
    }
}
