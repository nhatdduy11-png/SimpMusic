package com.maxrave.simpmusic.expect.ui

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@androidx.compose.runtime.Composable
internal actual fun CoverFeather(
    modifier: androidx.compose.ui.Modifier,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    if (Build.VERSION.SDK_INT < 33) {
        Box(modifier) { content() }
        return
    }
    val cover = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 24.dp.toPx() }
    val mask = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black, Color.Black)) }
    Box(modifier) {
        Box(Modifier.fillMaxSize().drawWithContent {
            cover.record { this@drawWithContent.drawContent() }
            drawLayer(cover)
        }) { content() }
        ProgressiveBlurBands(
            radius = { radius }, mask = mask, modifier = Modifier.fillMaxSize(),
            offscreen = null, growDown = true, across = false, ramp = 1f,
        ) { drawLayer(cover) }
    }
}
