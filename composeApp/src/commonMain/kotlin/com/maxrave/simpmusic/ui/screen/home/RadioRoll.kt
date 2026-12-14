// Adapted from Mochy Music HeroCarousel (GPL-3.0), using Dino Music radio candidates.
package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.home.Content
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.dino_shuffle
import com.maxrave.simpmusic.ui.theme.glassPress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.shuffle

@Composable
internal fun RadioRoll(pool: List<Content>, rolling: Boolean, setRolling: (Boolean) -> Unit, play: (Content) -> Unit) {
    val label = stringResource(Res.string.shuffle)
    Box(Modifier.padding(start = 8.dp).size(36.dp).glassPress().clip(CircleShape).background(Color(0x33FFFFFF)).clickable { setRolling(true) }, contentAlignment = Alignment.Center) {
        Icon(painterResource(Res.drawable.dino_shuffle), label, Modifier.size(18.dp), tint = Color.White)
    }
    if (!rolling) return
    val candidates = remember { pool.shuffled().take(10) }
    val reel = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    val kick = remember { Animatable(0f) }
    val index by remember { derivedStateOf { reel.value.roundToInt() } }
    val picked = candidates[index.mod(candidates.size)]
    DisposableEffect(Unit) { onDispose { setRolling(false) } }
    Dialog(onDismissRequest = { setRolling(false) }) {
        LaunchedEffect(index) {
            kick.snapTo(1f)
            kick.animateTo(0f, spring(0.4f, 900f))
        }
        LaunchedEffect(Unit) {
            val winner = Random.nextInt(candidates.size)
            val duration = Random.nextInt(3500, 9001)
            val landing = candidates.size * (2 + duration / 2500) + winner
            reel.animateTo(landing.toFloat(), tween(duration, easing = CubicBezierEasing(0.15f, 0.45f, 0.2f, 1f)))
            launch {
                pop.animateTo(1.1f, tween(120))
                pop.animateTo(1f, spring(0.35f, 320f))
            }
            play(candidates[winner])
            delay(1100)
            setRolling(false)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Color(0xF0141418)).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(Res.drawable.dino_shuffle), label, Modifier.graphicsLayer { rotationZ = kick.value * 22f }, tint = Color.White)
            Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
                for (slot in index - 1..index + 1) {
                    val item = candidates[slot.mod(candidates.size)]
                    key(slot) {
                        AsyncImage(item.thumbnails.lastOrNull()?.url, null, Modifier.size(168.dp).graphicsLayer {
                            val d = slot - reel.value
                            translationX = d * size.width * 1.12f
                            scaleX = (1f - 0.16f * abs(d)) * pop.value
                            scaleY = scaleX
                        }.clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Crop)
                    }
                }
            }
            Text(picked.title, Modifier.padding(horizontal = 20.dp), color = Color.White, maxLines = 1)
        }
    }
}
