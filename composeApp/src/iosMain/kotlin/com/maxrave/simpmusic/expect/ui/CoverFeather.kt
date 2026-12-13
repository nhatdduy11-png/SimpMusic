package com.maxrave.simpmusic.expect.ui

@androidx.compose.runtime.Composable
internal actual fun CoverFeather(
    modifier: androidx.compose.ui.Modifier,
    content: @androidx.compose.runtime.Composable () -> Unit,
) = androidx.compose.foundation.layout.Box(modifier) { content() }
