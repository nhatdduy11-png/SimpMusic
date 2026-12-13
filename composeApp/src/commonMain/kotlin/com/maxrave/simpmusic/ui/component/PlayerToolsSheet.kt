package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import simpmusic.composeapp.generated.resources.phone_floating
import simpmusic.composeapp.generated.resources.phone_poster
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.expect.ui.openEqResult
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.icon.GraphicEq
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PauseCircle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.icon.SkipPrevious
import com.maxrave.simpmusic.ui.icon.Tune
import com.maxrave.simpmusic.ui.screen.home.DelaySection
import com.maxrave.simpmusic.ui.screen.home.EightDSection
import com.maxrave.simpmusic.ui.screen.home.EqualizerSection
import com.maxrave.simpmusic.ui.screen.home.ReverbSection
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.theme.GlassAccent
import com.maxrave.simpmusic.ui.theme.GlassSelection
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.ui.theme.smokedGlass
import com.maxrave.simpmusic.ui.theme.smokedPanel
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SettingsViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.audio
import simpmusic.composeapp.generated.resources.audio_delay
import simpmusic.composeapp.generated.resources.audio_eight_d
import simpmusic.composeapp.generated.resources.audio_reverb
import simpmusic.composeapp.generated.resources.equalizer
import simpmusic.composeapp.generated.resources.eight_d_unavailable
import simpmusic.composeapp.generated.resources.not_available_while_casting
import simpmusic.composeapp.generated.resources.open_system_equalizer
import simpmusic.composeapp.generated.resources.now_playing_style
import simpmusic.composeapp.generated.resources.now_playing_style_apple_music
import simpmusic.composeapp.generated.resources.now_playing_style_m3_expressive
import simpmusic.composeapp.generated.resources.now_playing_style_soundcloud
import simpmusic.composeapp.generated.resources.now_playing_style_spotify
import simpmusic.composeapp.generated.resources.player_art_radius
import simpmusic.composeapp.generated.resources.player_backdrop_blur
import simpmusic.composeapp.generated.resources.player_plain_controls
import simpmusic.composeapp.generated.resources.phone_immersive
import simpmusic.composeapp.generated.resources.player_reset_appearance
import simpmusic.composeapp.generated.resources.requires_android_12
import kotlin.math.roundToInt

internal enum class PlayerTools { Style, Audio }

private const val RADIUS = "player_cover_radius_dp"
private const val BLUR = "player_backdrop_blur_dp"
private const val PLAIN = "player_plain_transport"
private const val DEFAULT_RADIUS = 20
private const val DEFAULT_BLUR = 64

@Composable
internal fun playerPreference(key: String, fallback: Int): Int {
    val store = koinInject<DataStoreManager>()
    val raw by remember(store, key) { store.getString(key) }.collectAsStateWithLifecycle(null)
    return raw?.toIntOrNull() ?: fallback
}

@Composable
internal fun playerCoverRadius() = playerPreference(RADIUS, DEFAULT_RADIUS).coerceIn(0, 48)

@Composable
internal fun playerBlurRadius() = playerPreference(BLUR, DEFAULT_BLUR).coerceIn(12, 96)

@Composable
internal fun plainTransport() = playerPreference(PLAIN, 1) == 1

@Composable
internal fun PlayerToolsRow(onOpen: (PlayerTools) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayerTools.entries.forEach { tool ->
            if (tool == PlayerTools.Audio && getPlatform() == Platform.iOS) return@forEach
            val style = tool == PlayerTools.Style
            Row(
                Modifier.weight(1f).glassPress().smokedGlass().clickable { onOpen(tool) }
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (style) SimpIcons.Tune else SimpIcons.GraphicEq, null, Modifier.size(20.dp), tint = GlassAccent)
                Text(stringResource(if (style) Res.string.now_playing_style else Res.string.audio), style = typo().labelLarge, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerToolsSheet(tool: PlayerTools, artwork: String?, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xF511151D),
    ) {
        ForceDarkContent {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(if (tool == PlayerTools.Style) Res.string.now_playing_style else Res.string.audio),
                    style = typo().headlineMedium,
                    color = Color.White,
                )
                when (tool) {
                    PlayerTools.Style -> PlayerStyleEditor(artwork)
                    PlayerTools.Audio -> AudioControls()
                }
            }
        }
    }
}

@Composable
private fun PlayerStyleEditor(artwork: String?) {
    val shared = koinInject<SharedViewModel>()
    val store = koinInject<DataStoreManager>()
    val scope = rememberCoroutineScope()
    val style = currentPlayerStyle(shared)
    if (LocalPhonePlayer.current != null) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            phoneStyles.forEach { (id, label) ->
                val selected = style == id
                val zoom by animateFloatAsState(if (selected) 1f else 0.91f, spring(0.65f, 450f))
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.width(110.dp).graphicsLayer { scaleX = zoom; scaleY = zoom }
                        .clip(shape).background(Color(0xFF242427))
                        .border(1.dp, if (selected) Color.White else Color.Transparent, shape)
                        .selectable(selected, role = Role.RadioButton) { shared.setNowPlayingStyle(id) }
                        .padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().height(142.dp)) {
                        val inset = if (id == FLOAT_STYLE || id == "turntable") 10.dp else 0.dp
                        AsyncImage(
                            artwork, null, contentScale = ContentScale.Crop,
                            fallback = rememberHolderPainter(), error = rememberHolderPainter(),
                            modifier = Modifier.fillMaxWidth().height(if (id == POSTER_STYLE) 142.dp else 94.dp)
                                .padding(inset).clip(if (id == "turntable") androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(inset)),
                        )
                        Column(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF242427))))
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                listOf(SimpIcons.SkipPrevious, SimpIcons.Pause, SimpIcons.SkipNext).forEach {
                                    Icon(it, null, Modifier.size(15.dp), tint = Color.White)
                                }
                            }
                        }
                    }
                    Text(label, color = Color.White, style = typo().labelMedium)
                }
            }
        }
        return
    }
    val choices = listOf(
        DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY to Res.string.now_playing_style_spotify,
        DataStoreManager.NOW_PLAYING_STYLE_M3_EXPRESSIVE to Res.string.now_playing_style_m3_expressive,
        DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC to Res.string.now_playing_style_apple_music,
        DataStoreManager.NOW_PLAYING_STYLE_SOUNDCLOUD to Res.string.now_playing_style_soundcloud,
    )
    choices.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { (id, label) ->
                val selected = id == style
                val available = id != DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC || isLyricsBlurSupported()
                Box(
                    Modifier.weight(1f).smokedPanel(RoundedCornerShape(16.dp))
                        .background(if (selected) GlassSelection else Color.Transparent)
                        .selectable(selected, enabled = available, role = Role.RadioButton) { shared.setNowPlayingStyle(id) }
                        .heightIn(min = 56.dp).padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (available) stringResource(label) else stringResource(label) + " · " + stringResource(Res.string.requires_android_12),
                        style = typo().labelLarge,
                        color = if (!available) Color.Gray else if (selected) GlassAccent else Color.White,
                    )
                }
            }
        }
    }
    val classic = style == DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY
    if (!classic && style != DataStoreManager.NOW_PLAYING_STYLE_M3_EXPRESSIVE) return

    val radius = playerCoverRadius()
    val blur = playerBlurRadius()
    val plain = plainTransport()
    var cornerDraft by remember(radius) { mutableStateOf(radius) }
    var blurDraft by remember(blur) { mutableStateOf(blur) }
    fun save(key: String, value: Int) {
        scope.launch { store.putString(key, value.toString()) }
    }
    // This preview is independent of the running player. Only commit on release.
    Box(Modifier.fillMaxWidth().smokedPanel()) {
        if (isLyricsBlurSupported()) {
            AsyncImage(
                model = artwork, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().blur(blurDraft.dp, BlurredEdgeTreatment.Rectangle),
            )
        }
        Row(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            AsyncImage(
                model = artwork, contentDescription = null, contentScale = ContentScale.Crop,
                fallback = rememberHolderPainter(), error = rememberHolderPainter(),
                modifier = Modifier.size(82.dp).clip(RoundedCornerShape((cornerDraft / 3f).dp)),
            )
            Icon(SimpIcons.SkipPrevious, null, tint = Color.White)
            Icon(if (classic && plain) SimpIcons.Pause else SimpIcons.PauseCircle, null, Modifier.size(40.dp), tint = Color.White)
            Icon(SimpIcons.SkipNext, null, tint = Color.White)
        }
    }
    EditorSlider(stringResource(Res.string.player_art_radius), cornerDraft, 0..48, { cornerDraft = it }) { save(RADIUS, cornerDraft) }
    if (isLyricsBlurSupported()) {
        EditorSlider(stringResource(Res.string.player_backdrop_blur), blurDraft, 12..96, { blurDraft = it }) { save(BLUR, blurDraft) }
    }
    if (classic) {
        ToolSwitch(stringResource(Res.string.player_plain_controls), plain) { save(PLAIN, if (it) 1 else 0) }
    }
    TextButton(onClick = {
        cornerDraft = DEFAULT_RADIUS
        blurDraft = DEFAULT_BLUR
        save(RADIUS, DEFAULT_RADIUS)
        save(BLUR, DEFAULT_BLUR)
        if (classic) save(PLAIN, 1)
    }) {
        Text(stringResource(Res.string.player_reset_appearance), color = GlassAccent)
    }
}

@Composable
private fun EditorSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, onFinish: () -> Unit) {
    val span = range.last - range.first
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), style = typo().bodyMedium, color = Color.White)
            Text("$value dp", style = typo().bodyMedium, color = GlassAccent)
        }
        Slider(
            value = (value - range.first).toFloat() / span,
            onValueChange = { onChange(range.first + (it * span).roundToInt()) },
            onValueChangeFinished = onFinish,
        )
    }
}

@Composable
private fun ToolSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val phone = LocalPhonePlayer.current != null
    val tint by animateColorAsState(if (checked) Color(0xFF31353A) else Color(0xFF18181B))
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth()
            .then(if (phone) Modifier.glassPress().clip(shape).background(tint) else Modifier.smokedPanel(shape))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (phone) {
            val amplitude by animateFloatAsState(if (checked) 1f else 0.18f, spring(0.5f, 380f))
            Row(
                Modifier.padding(end = 14.dp).height(44.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(12, 24, 34, 18, 27).forEach { bar ->
                    Box(Modifier.size(3.dp, bar.dp).graphicsLayer { scaleY = amplitude }
                        .background(if (checked) Color.White else Color.Gray, RoundedCornerShape(2.dp)))
                }
            }
        }
        Text(label, Modifier.weight(1f), style = typo().titleMedium, color = Color.White)
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun AudioControls(viewModel: SettingsViewModel = koinViewModel()) {
    LaunchedEffect(viewModel) {
        viewModel.getEqualizer()
        viewModel.getAudioEffects()
    }
    val cast by viewModel.castState.collectAsStateWithLifecycle()
    if (cast.isRemote) {
        Text(stringResource(Res.string.not_available_while_casting), color = GlassAccent)
        return
    }
    val available by viewModel.eightDAvailable.collectAsStateWithLifecycle()
    val eqType by viewModel.equalizerType.collectAsStateWithLifecycle()
    val eq by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val delay by viewModel.delayEnabled.collectAsStateWithLifecycle()
    val reverb by viewModel.reverbEnabled.collectAsStateWithLifecycle()
    val spatial by viewModel.eightDEnabled.collectAsStateWithLifecycle()
    if (getPlatform() == Platform.Android && eqType == DataStoreManager.EQUALIZER_TYPE_SYSTEM) {
        val launcher = openEqResult(viewModel.getAudioSessionId())
        val scope = rememberCoroutineScope()
        Text(
            stringResource(Res.string.open_system_equalizer),
            modifier = Modifier.fillMaxWidth().smokedPanel().clickable { scope.launch { launcher.launch() } }.padding(16.dp),
            color = GlassAccent,
        )
    } else {
        ToolSwitch(stringResource(Res.string.equalizer), eq, viewModel::setEqualizerEnabled)
        AnimatedVisibility(eq) { EqualizerSection(viewModel) }
    }
    ToolSwitch(stringResource(Res.string.audio_reverb), reverb, viewModel::setReverbEnabled)
    AnimatedVisibility(reverb) { ReverbSection(viewModel) }
    ToolSwitch(stringResource(Res.string.audio_delay), delay, viewModel::setDelayEnabled)
    AnimatedVisibility(delay) { DelaySection(viewModel) }
    if (available || spatial) {
        ToolSwitch(stringResource(Res.string.audio_eight_d), spatial, viewModel::setEightDEnabled)
    }
    if (!available) Text(stringResource(Res.string.eight_d_unavailable), color = GlassAccent)
    AnimatedVisibility(available && spatial) { EightDSection(viewModel) }
}
