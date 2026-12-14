package com.maxrave.simpmusic.expect.ui

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity

@androidx.compose.runtime.Composable
internal actual fun CoverFeather(
    modifier: androidx.compose.ui.Modifier,
    radius: androidx.compose.ui.unit.Dp,
    progressive: Boolean,
    highQuality: Boolean,
    bothEdges: Boolean,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    if (radius.value <= 0f || Build.VERSION.SDK_INT < 31) {
        Box(modifier) { content() }
        return
    }
    if (!progressive || Build.VERSION.SDK_INT < 33) {
        Box(modifier) {
            Box(Modifier.fillMaxSize().blur(radius * 0.45f, BlurredEdgeTreatment.Rectangle)) { content() }
        }
        return
    }
    val cover = rememberGraphicsLayer()
    val radiusPx = with(LocalDensity.current) { radius.toPx() }
    val mask = remember { Brush.verticalGradient(0f to Color.Transparent, 0.16f to Color.Black, 1f to Color.Black) }
    val topMask = remember { Brush.verticalGradient(0f to Color.Black, 0.84f to Color.Black, 1f to Color.Transparent) }
    Box(modifier) {
        Box(Modifier.matchParentSize().drawWithContent {
            cover.record { this@drawWithContent.drawContent() }
            drawLayer(cover)
        }) { content() }
        if (bothEdges) {
            ProgressiveBlurBands(
                radius = { radiusPx * 0.72f }, mask = topMask,
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(0.42f),
                offscreen = null, growDown = false, across = false, ramp = 1f, highQuality = highQuality,
            ) { drawLayer(cover) }
        }
        ProgressiveBlurBands(
            radius = { radiusPx }, mask = mask,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.58f),
            offscreen = null, growDown = true, across = false, ramp = 1f, highQuality = highQuality,
        ) { band -> translate(top = band.height - cover.size.height) { drawLayer(cover) } }
    }
}

internal actual fun supportsArtworkBlurQuality(): Boolean = Build.VERSION.SDK_INT >= 34
internal actual fun supportsProgressiveArtworkBlur(): Boolean = Build.VERSION.SDK_INT >= 33
