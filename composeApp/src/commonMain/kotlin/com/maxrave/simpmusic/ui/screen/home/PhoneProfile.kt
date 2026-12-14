package com.maxrave.simpmusic.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.common.QUALITY
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.ui.navigation.graph.LocalDockHeight
import com.maxrave.simpmusic.ui.component.AudioControls
import com.maxrave.simpmusic.ui.component.PlayerTools
import com.maxrave.simpmusic.ui.component.PlayerToolsSheet
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.navigation.destination.home.*
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.*

@Composable
internal fun PhoneProfile(nav: NavController) {
    val store = koinInject<DataStoreManager>()
    val signedIn by store.loggedIn.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val tracking by store.localTrackingEnabled.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val name by remember(store) { store.getString("AccountName") }.collectAsStateWithLifecycle(null)
    val avatar by remember(store) { store.getString("AccountThumbUrl") }.collectAsStateWithLifecycle(null)
    val logged = signedIn == DataStoreManager.TRUE
    var editor by remember { mutableStateOf(false) }
    if (editor) {
        val current by koinInject<SharedViewModel>().nowPlayingScreenData.collectAsStateWithLifecycle()
        PlayerToolsSheet(PlayerTools.Style, current.thumbnailURL) { editor = false }
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(bottom = LocalDockHeight.current).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFF29292D)), contentAlignment = Alignment.Center) {
                Icon(SimpIcons.Person, null, tint = Color.White)
                if (logged) AsyncImage(avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(stringResource(Res.string.phone_profile), style = typo().bodyMedium, color = Color.LightGray)
                Text(if (logged) name.orEmpty().ifBlank { "YouTube Music" } else stringResource(Res.string.guest),
                    style = typo().headlineMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { nav.navigate(SettingsDestination) }) {
                Icon(SimpIcons.Settings, stringResource(Res.string.settings), tint = Color.White)
            }
        }
        if (!logged) ProfileRow(SimpIcons.Person, stringResource(Res.string.log_in)) { nav.navigate(LoginDestination) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhoneSettingsCard(stringResource(Res.string.phone_audio_lab), SimpIcons.GraphicEq, Modifier.weight(1f)) {
                nav.navigate(AudioLabDestination)
            }
            PhoneSettingsCard(stringResource(Res.string.now_playing_style), SimpIcons.Tune, Modifier.weight(1f)) {
                editor = true
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhoneSettingsCard(stringResource(Res.string.mix), SimpIcons.Sensors, Modifier.weight(1f)) {
                if (logged) nav.navigate(MixForYouDestination) else nav.navigate(LoginDestination)
            }
            PhoneSettingsCard(stringResource(Res.string.settings), SimpIcons.Settings, Modifier.weight(1f)) {
                nav.navigate(SettingsDestination)
            }
        }
        val analytics = tracking == DataStoreManager.TRUE
        ProfileRow(SimpIcons.AutoGraph, stringResource(Res.string.analytics), if (analytics) null else stringResource(Res.string.local_tracking_title)) {
            if (analytics) nav.navigate(AnalyticsDestination) else nav.navigate(SettingsDestination)
        }
        ProfileRow(SimpIcons.Notifications, stringResource(Res.string.notification)) { nav.navigate(NotificationDestination) }
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, label: String, detail: String? = null, featured: Boolean = false, tap: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().glassPress().clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(if (featured) Color(0xFF303032) else Color(0xFF1C1C1E), Color(0xFF131316))))
            .clickable(onClick = tap).padding(horizontal = 18.dp, vertical = if (featured) 28.dp else 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!featured) Icon(icon, null, tint = Color.White)
        Column(Modifier.weight(1f)) {
            Text(label, style = if (featured) typo().headlineMedium else typo().titleMedium, color = Color.White)
            if (detail != null) Text(detail, style = typo().bodySmall, color = Color.LightGray)
        }
        if (featured) {
            Icon(icon, null, Modifier.size(66.dp), tint = Color.White.copy(alpha = 0.5f))
        } else {
            Icon(SimpIcons.ArrowForwardIos, null, modifier = Modifier.size(16.dp), tint = Color.LightGray)
        }
    }
}

@Composable
internal fun AudioLab(nav: NavController) {
    val store = koinInject<DataStoreManager>()
    val quality by store.quality.collectAsStateWithLifecycle("")
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(bottom = LocalDockHeight.current).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(onClick = { nav.popBackStack() }) {
            Icon(SimpIcons.ArrowBackIosNew, stringResource(Res.string.phone_collapse), tint = Color.White)
        }
        Text(
            stringResource(Res.string.phone_audio_lab),
            modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 26.dp),
            style = typo().displaySmall, fontWeight = FontWeight.Bold, color = Color.White,
        )
        ProfileRow(SimpIcons.Headphones, stringResource(Res.string.audio_quality), QUALITY.normalize(quality), true) { expanded = !expanded }
        AnimatedVisibility(expanded) {
            Column {
                QUALITY.items.forEach { option ->
                    val value = option.toString()
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            scope.launch { store.setQuality(value) }
                            expanded = false
                        }.padding(14.dp),
                    ) {
                        Text(value, Modifier.weight(1f), color = Color.White)
                        if (QUALITY.normalize(quality) == value) Icon(SimpIcons.Check, null, tint = Color.White)
                    }
                }
            }
        }
        Text(stringResource(Res.string.phone_sound), style = typo().titleMedium, color = Color.White)
        AudioControls()
    }
}
