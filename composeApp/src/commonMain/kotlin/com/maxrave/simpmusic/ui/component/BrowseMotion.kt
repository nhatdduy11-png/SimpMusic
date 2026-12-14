package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

@Composable
internal fun <T> BrowseSwitch(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    if (LocalPhonePlayer.current == null) {
        Crossfade(targetState, modifier, content = content)
        return
    }
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 24 } +
                scaleIn(tween(320), initialScale = 0.975f)) togetherWith fadeOut(tween(150))
        },
        label = "browse results",
    ) { content(it) }
}

// Capture only the tapped tile, even when several shelves contain the same album.
internal class CoverOrigin(private val motion: PhoneMotion?, private val id: String?) {
    private var bounds = Rect.Zero
    val modifier = if (motion == null || id == null) Modifier else Modifier.onGloballyPositioned {
        bounds = it.boundsInRoot()
    }

    fun capture() {
        if (motion != null && id != null && bounds != Rect.Zero) motion.pendingCover = id to bounds
    }
}

@Composable
internal fun rememberCoverOrigin(id: String?): CoverOrigin {
    val motion = LocalPhonePlayer.current
    return remember(motion, id) { CoverOrigin(motion, id) }
}

@Composable
internal fun CoverPage(id: String, content: @Composable () -> Unit) {
    val motion = LocalPhonePlayer.current
    val from = remember(motion, id) { motion?.pendingCover?.takeIf { it.first == id }?.second }
    if (motion == null || from == null) {
        content()
        return
    }
    val progress = remember(id) { Animatable(0f) }
    LaunchedEffect(id) {
        motion.pendingCover = null
        progress.animateTo(1f, spring(0.94f, 320f))
    }
    Box(Modifier.fillMaxSize().graphicsLayer {
        val remaining = 1f - progress.value.coerceIn(0f, 1f)
        translationX = (from.center.x - size.width / 2) * remaining
        translationY = (from.center.y - size.height / 2) * remaining
        scaleX = 1f - (1f - from.width / size.width.coerceAtLeast(1f)) * remaining
        scaleY = 1f - (1f - from.height / size.height.coerceAtLeast(1f)) * remaining
        shape = RoundedCornerShape((12 * remaining).toInt())
        clip = remaining > 0f
    }) { content() }
}
