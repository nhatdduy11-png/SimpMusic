package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.expect.ui.supportsArtworkBlurQuality
import com.maxrave.simpmusic.expect.ui.supportsProgressiveArtworkBlur
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.viewModel.SharedViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.*
import kotlin.math.roundToInt

private const val HOME_COMPACT = "phone_home_compact"
private const val PROGRESSIVE = "phone_art_progressive_blur"
private const val BLUR_HIGH = "phone_art_high_quality"
private val appearanceShape = RoundedCornerShape(24.dp)
private val panel = Color(0xFF1C1C1E)

@Composable
internal fun compactHomeBanner() = playerPreference(HOME_COMPACT, 0) == 1

@Composable
internal fun progressiveArtworkBlur() = playerPreference(PROGRESSIVE, 1) == 1

@Composable
internal fun highQualityArtworkBlur() = playerPreference(BLUR_HIGH, 0) == 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneAppearance(shared: SharedViewModel) {
    val store = koinInject<DataStoreManager>()
    val scope = rememberCoroutineScope()
    val style = currentPlayerStyle(shared)
    val compact = compactHomeBanner()
    val progressive = progressiveArtworkBlur()
    val high = highQualityArtworkBlur()
    val radius = playerBlurRadius()
    var draft by remember(radius) { mutableIntStateOf(radius) }

    fun save(key: String, value: Int) {
        scope.launch { store.putString(key, value.toString()) }
    }

    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val playerLabel = stringResource(Res.string.now_playing_style)
        if (settingShown(playerLabel)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                phoneStyles.forEach { (id, label) ->
                    AppearanceTile(playerLabel, label, style == id, compact = false) {
                        shared.setNowPlayingStyle(id)
                    }
                }
            }
        }
        val homeLabel = stringResource(Res.string.phone_home_layout)
        if (settingShown(homeLabel)) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppearanceTile(homeLabel, stringResource(Res.string.phone_home_full), !compact, false) {
                    save(HOME_COMPACT, 0)
                }
                AppearanceTile(homeLabel, stringResource(Res.string.phone_home_compact), compact, true) {
                    save(HOME_COMPACT, 1)
                }
            }
        }
        val blurLabel = stringResource(Res.string.player_backdrop_blur)
        val progressiveLabel = stringResource(Res.string.phone_progressive_blur)
        val qualityLabel = stringResource(Res.string.phone_blur_quality)
        if (isLyricsBlurSupported() && settingShown(blurLabel, progressiveLabel, qualityLabel)) {
            Column(
                Modifier.fillMaxWidth().clip(appearanceShape).background(panel).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(blurLabel, Modifier.weight(1f), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    BlurSwitch(radius > 0) { save(PLAYER_BLUR_KEY, if (it) 64 else 0) }
                }
                if (radius > 0) {
                    if (supportsProgressiveArtworkBlur()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(progressiveLabel, Modifier.weight(1f), color = Color.White, fontSize = 15.sp)
                            BlurSwitch(progressive) { save(PROGRESSIVE, if (it) 1 else 0) }
                        }
                    }
                    if (progressive && supportsArtworkBlurQuality()) {
                        Text(qualityLabel, color = Color.LightGray, fontSize = 14.sp)
                        Row(Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF101011))) {
                            listOf(false, true).forEach { quality ->
                                val active = quality == high
                                Box(
                                    Modifier.weight(1f).height(40.dp).clip(CircleShape)
                                        .background(if (active) Color.White else Color.Transparent)
                                        .selectable(active, role = Role.RadioButton) { save(BLUR_HIGH, if (quality) 1 else 0) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        stringResource(if (quality) Res.string.phone_blur_high else Res.string.phone_blur_low),
                                        color = if (active) Color.Black else Color.White,
                                    )
                                }
                            }
                        }
                    }
                    Text("$draft dp", color = Color.LightGray, fontSize = 13.sp)
                    ValueSlider(
                        value = ((draft - 12) / 84f).coerceIn(0f, 1f),
                        onValueChange = { draft = 12 + (it * 84f).roundToInt() },
                        onValueChangeFinished = { save(PLAYER_BLUR_KEY, draft) },
                        thumb = { Spacer(Modifier.size(0.dp)) },
                        track = {
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0xFF555557))) {
                                Box(Modifier.fillMaxWidth(((draft - 12) / 84f).coerceIn(0f, 1f)).fillMaxHeight().background(Color.White))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlurSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Color(0xFF757577),
            checkedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFF303032),
            uncheckedThumbColor = Color(0xFFB8B8BA),
        ),
    )
}

@Composable
private fun AppearanceTile(label: String, title: String, selected: Boolean, compact: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.width(278.dp).height(146.dp).glassPress().clip(appearanceShape).background(panel)
            .border(1.5.dp, if (selected) Color.White else Color.Transparent, appearanceShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = Color.LightGray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.width(94.dp).fillMaxHeight().clip(RoundedCornerShape(13.dp)).background(Color(0xFF272729)),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(if (compact) 0.44f else 0.64f)
                .background(Brush.verticalGradient(listOf(Color(0xFF69696B), Color(0xFF28282A)))))
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.width(40.dp).height(4.dp).background(Color.White, CircleShape))
                Box(Modifier.width(27.dp).height(3.dp).background(Color.LightGray, CircleShape))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) {
                        Box(Modifier.weight(1f).height(13.dp).background(Color(0xFF444446), RoundedCornerShape(4.dp)))
                    }
                }
            }
        }
    }
}
