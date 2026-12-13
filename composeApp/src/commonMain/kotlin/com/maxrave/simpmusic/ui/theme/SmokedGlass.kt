package com.maxrave.simpmusic.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.maxrave.simpmusic.ui.component.rememberGlassInteraction

internal val GlassSecondary = Color(0xFFF0F3F8)
internal val GlassAccent = Color(0xFFC6EDFF)
internal val GlassSelection = Color(0xEA394F63)

// Keep the lightest stop dark enough for small white labels even over a white cover.
private val smoke =
    Brush.verticalGradient(
        listOf(
            Color(0xFF080C12).copy(alpha = 0.62f),
            Color.Black.copy(alpha = 0.65f),
        ),
    )

// Larger panels already sit above a dimmed backdrop, so let more of the cover show through.
private val panelSmoke =
    Brush.verticalGradient(
        listOf(Color(0xFF171D27).copy(alpha = 0.45f), Color(0xFF05080E).copy(alpha = 0.54f)),
    )

internal fun Modifier.smokedPanel(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    smokedGlass(shape, panelSmoke)

/** Draw over the optional backdrop and behind the content, including on devices without blur. */
internal fun Modifier.smokedGlass(
    shape: Shape = CircleShape,
    tint: Brush = smoke,
): Modifier =
    clip(shape)
        .background(tint)
        .border(1.dp, Color.White.copy(alpha = 0.12f), shape)

/** Observe presses without taking gestures away from the controls or the draggable track. */
@Composable
internal fun Modifier.glassPress(): Modifier {
    val interaction = rememberGlassInteraction()
    return graphicsLayer {
        val scale = 1f - 0.025f * interaction.pressProgress
        scaleX = scale
        scaleY = scale
    }.pointerInput(interaction) { interaction.detectPress(this) }
}
