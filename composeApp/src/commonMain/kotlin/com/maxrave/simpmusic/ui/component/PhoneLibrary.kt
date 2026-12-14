package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.eygraber.uri.toKmpUri
import com.maxrave.domain.repository.SongRepository
import com.maxrave.simpmusic.expect.ui.filePickerResult
import com.maxrave.simpmusic.ui.icon.*
import com.maxrave.simpmusic.ui.navigation.destination.home.ProfileDestination
import com.maxrave.simpmusic.ui.screen.home.ImportProgressDialog
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportViewModel
import com.maxrave.simpmusic.viewModel.LibrarySidebarKind
import com.maxrave.simpmusic.viewModel.LibrarySidebarViewModel
import com.maxrave.simpmusic.viewModel.LibraryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.*

@Composable
internal fun PhoneTitle(title: String, nav: NavController, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title, Modifier.weight(1f), color = Color.White, fontSize = 33.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-1.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        actions()
        IconButton(onClick = { nav.navigate(ProfileDestination) { launchSingleTop = true } }) {
            Box(Modifier.size(36.dp).background(Color(0xFF1A1A1D), CircleShape), contentAlignment = Alignment.Center) {
                Icon(SimpIcons.Person, stringResource(Res.string.phone_profile), Modifier.size(18.dp), tint = Color.LightGray)
            }
        }
    }
}

@Composable
internal fun PhoneLibrary(nav: NavController, player: LibraryViewModel, playingId: String?) {
    val library = koinViewModel<LibrarySidebarViewModel>()
    val saved by library.items.collectAsStateWithLifecycle()
    val repository = koinInject<SongRepository>()
    val tracks by remember(repository) {
        combine(repository.getLikedSongs(), repository.getDownloadedSongs()) { liked, downloaded ->
            (liked + downloaded.orEmpty()).distinctBy { it.videoId }
        }.flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(initialValue = null)
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    filter?.let { LibraryResults(nav, player, playingId, it) { filter = null } }
    val importer = koinViewModel<ImportViewModel>()
    val progress by importer.importState.collectAsStateWithLifecycle()
    val picker = filePickerResult { uri -> uri?.let { importer.import(it.toKmpUri()) } }
    val scope = rememberCoroutineScope()
    var showImport by rememberSaveable { mutableStateOf(true) }
    progress?.let { state ->
        ImportProgressDialog(state) {
            importer.dismiss()
            library.refresh()
        }
    }
    val groups = remember(saved) { saved.groupBy { it.kind } }
    val playlists = groups[LibrarySidebarKind.PLAYLIST].orEmpty()
    val albums = groups[LibrarySidebarKind.ALBUM].orEmpty()
    val artists = groups[LibrarySidebarKind.ARTIST].orEmpty()
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showImport) {
            Box(
                Modifier.fillMaxWidth().glassPress().clip(RoundedCornerShape(22.dp)).background(Color(0xFF151517))
                    .clickable { scope.launch { picker.launch() } },
            ) {
                Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        val symbols = listOf(SimpIcons.Headphones, SimpIcons.MusicNote, SimpIcons.Album, SimpIcons.PlayArrow, SimpIcons.PlaylistAdd)
                        val colors = listOf(0xFF26965E, 0xFFF04865, 0xFF050505, 0xFFDB242C, 0xFF5552A4)
                        symbols.forEachIndexed { index, icon ->
                            Box(Modifier.size(44.dp).background(Color(colors[index]), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Icon(icon, null, Modifier.size(28.dp), tint = Color.White)
                            }
                        }
                    }
                    Text(stringResource(Res.string.import_data), Modifier.padding(top = 18.dp),
                        style = typo().headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = { showImport = false }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(SimpIcons.Close, stringResource(Res.string.cancel),
                        Modifier.background(Color.Black, CircleShape).padding(3.dp).size(16.dp), tint = Color.White)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LibraryTile(stringResource(Res.string.songs), tracks?.size, tracks.orEmpty().take(3).mapNotNull { it.thumbnails }) {
                filter = "songs"
            }
            LibraryTile(stringResource(Res.string.playlists), playlists.size, playlists.take(3).mapNotNull { it.thumbnail }) {
                filter = LibrarySidebarKind.PLAYLIST.name
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LibraryTile(stringResource(Res.string.album), albums.size, albums.take(3).mapNotNull { it.thumbnail }) {
                filter = LibrarySidebarKind.ALBUM.name
            }
            LibraryTile(stringResource(Res.string.artists), artists.size, artists.take(3).mapNotNull { it.thumbnail }, round = true) {
                filter = LibrarySidebarKind.ARTIST.name
            }
        }
    }
}

@Composable
private fun RowScope.LibraryTile(title: String, count: Int?, covers: List<String>, round: Boolean = false, open: () -> Unit) {
    val surface = Color(0xFF141416)
    Box(
        Modifier.weight(1f).height(80.dp).glassPress().clip(RoundedCornerShape(16.dp))
            .background(surface).clickable(onClick = open),
    ) {
        SleeveFan(covers, 3, 40.dp, 16.dp, 9f, round, surface,
            Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp).size(74.dp, 44.dp))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, color = Color.White, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(count?.toString().orEmpty(), color = Color.Gray, fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold)
        }
    }
}
