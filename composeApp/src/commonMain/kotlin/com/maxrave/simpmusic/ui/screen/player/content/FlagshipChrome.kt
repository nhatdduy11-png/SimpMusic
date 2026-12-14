// Player handle and chevron menu adapted from Mochy Music (GPL-3.0).
package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.maxrave.simpmusic.expect.ui.toImageBitmap
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.component.lyricsViewportFade
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.*

@Composable
internal fun FlagshipHandle(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.phone_collapse)
    Box(
        modifier.fillMaxWidth().height(40.dp).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClickLabel = label,
            onClick = onDismiss,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(92.dp).height(4.dp).background(Color(0x70FFFFFF), CircleShape))
    }
}

@Composable
internal fun FlagshipLyricsHeader(state: NowPlayingContentState, actions: NowPlayingContentActions, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AsyncImage(
            model = state.screenData.thumbnailURL,
            onSuccess = { actions.onArtworkBitmap(it.result.image.toImageBitmap()) },
            contentDescription = null,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.weight(1f)) {
            Text(state.screenData.nowPlayingTitle, color = Color.White, style = typo().titleMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(state.screenData.artistName, Modifier.clickable(onClick = actions.onNavigateToArtist),
                color = Color(0xFFD3D3D6), style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun FlagshipLyrics(state: NowPlayingContentState, actions: NowPlayingContentActions, modifier: Modifier = Modifier) {
    val lyrics = state.screenData.lyricsData
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        if (lyrics != null) {
            LyricsView(
                lyricsData = lyrics,
                timeLine = state.timelineFlow,
                onLineClick = { actions.onUIEvent(UIEvent.UpdateProgress(it)) },
                modifier = Modifier.fillMaxSize().lyricsViewportFade(),
                embedded = true,
            )
        } else {
            Text(
                stringResource(Res.string.lyrics),
                modifier = Modifier.glassPress().clickable(onClick = actions.onShowFullscreenLyrics).padding(vertical = 10.dp),
                style = typo().titleMedium,
                color = Color.White,
            )
        }
    }
}

internal data class FlagshipMenuItem(val label: String, val icon: ImageVector, val action: () -> Unit)

@Composable
internal fun FlagshipQuickMenu(
    visible: Boolean,
    items: List<FlagshipMenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = fadeIn(tween(350, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))),
        exit = fadeOut(spring(1f, 480f)),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f))) {
            Box(Modifier.matchParentSize().clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClickLabel = stringResource(Res.string.phone_collapse), onClick = onDismiss,
            ))
            Column(
                Modifier.align(Alignment.CenterEnd).statusBarsPadding().navigationBarsPadding()
                    .padding(end = 32.dp, start = 24.dp).heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .animateEnterExit(
                        enter = slideInVertically(spring(dampingRatio = 0.54f, stiffness = 320f)) { it / 5 },
                        exit = slideOutVertically(spring(dampingRatio = 0.90f, stiffness = 420f)) { it / 6 },
                    ),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items.forEach { item ->
                    FlagshipMenuRow(item.label, item.icon) {
                        onDismiss()
                        item.action()
                    }
                }
                FlagshipMenuRow(stringResource(Res.string.phone_collapse), SimpIcons.KeyboardArrowDown, onDismiss)
            }
        }
    }
}

@Composable
private fun FlagshipMenuRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.glassPress().clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, maxLines = 2, modifier = Modifier.widthIn(max = 200.dp))
        Box(Modifier.size(36.dp).background(Color(0x43FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
        }
    }
}
