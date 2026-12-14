package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported

internal val PlayerScrim =
    Brush.verticalGradient(
        0f to Color.Black.copy(alpha = 0.58f),
        0.28f to Color.Black.copy(alpha = 0.36f),
        0.55f to Color(0xFF080B10).copy(alpha = 0.54f),
        0.82f to Color(0xFF06080C).copy(alpha = 0.74f),
        1f to Color(0xFF050609).copy(alpha = 0.86f),
    )

/** A viewport-sized sibling of the scrollable UI. Only the decoded cover enters the blur layer. */
@Composable
internal fun PlayerArtworkBackdrop(
    artwork: ImageBitmap?,
    palette: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(palette)) {
        if (artwork != null && isLyricsBlurSupported()) {
            Image(
                bitmap = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().blur(playerBlurRadius().dp, BlurredEdgeTreatment.Rectangle),
            )
        }
        Box(Modifier.matchParentSize().background(PlayerScrim))
    }
}
