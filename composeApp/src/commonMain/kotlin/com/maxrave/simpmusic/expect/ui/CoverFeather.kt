package com.maxrave.simpmusic.expect.ui

import androidx.compose.ui.unit.dp

@androidx.compose.runtime.Composable
internal expect fun CoverFeather(
    modifier: androidx.compose.ui.Modifier,
    radius: androidx.compose.ui.unit.Dp = 24.dp,
    progressive: Boolean = true,
    highQuality: Boolean = true,
    bothEdges: Boolean = false,
    content: @androidx.compose.runtime.Composable () -> Unit,
)

internal expect fun supportsArtworkBlurQuality(): Boolean
internal expect fun supportsProgressiveArtworkBlur(): Boolean
