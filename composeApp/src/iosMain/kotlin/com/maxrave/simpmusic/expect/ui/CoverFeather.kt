package com.maxrave.simpmusic.expect.ui

@androidx.compose.runtime.Composable
internal actual fun CoverFeather(
    modifier: androidx.compose.ui.Modifier,
    radius: androidx.compose.ui.unit.Dp,
    progressive: Boolean,
    highQuality: Boolean,
    bothEdges: Boolean,
    content: @androidx.compose.runtime.Composable () -> Unit,
) = androidx.compose.foundation.layout.Box(modifier) { content() }

internal actual fun supportsArtworkBlurQuality(): Boolean = false
internal actual fun supportsProgressiveArtworkBlur(): Boolean = false
