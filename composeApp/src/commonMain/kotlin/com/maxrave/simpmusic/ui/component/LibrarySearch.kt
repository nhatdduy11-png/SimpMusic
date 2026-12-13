package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.GlassAccent
import com.maxrave.simpmusic.ui.theme.smokedGlass
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibrarySidebarKind
import com.maxrave.simpmusic.viewModel.LibrarySidebarViewModel
import com.maxrave.simpmusic.viewModel.LibraryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.all
import simpmusic.composeapp.generated.resources.clear
import simpmusic.composeapp.generated.resources.no_results_found
import simpmusic.composeapp.generated.resources.search_in_your_library
import simpmusic.composeapp.generated.resources.songs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibrarySearch(navController: NavController, player: LibraryViewModel, playingId: String?) {
    var open by rememberSaveable { mutableStateOf(false) }
    val phone = LocalPhonePlayer.current != null
    val hint = stringResource(Res.string.search_in_your_library)
    Row(
        Modifier.padding(horizontal = if (phone) 24.dp else 10.dp, vertical = 4.dp).fillMaxWidth()
            .then(if (phone) Modifier.clip(CircleShape).background(Color(0xFF141416)) else Modifier.smokedGlass())
            .clickable { open = true }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!phone) Icon(SimpIcons.Search, null, tint = GlassAccent)
        Text(hint, style = typo().bodyMedium, color = if (phone) Color.Gray else Color.White)
    }
    if (open) LibraryResults(navController, player, playingId, "all") { open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryResults(
    navController: NavController,
    player: LibraryViewModel,
    playingId: String?,
    initialFilter: String,
    dismiss: () -> Unit,
) {
    val hint = stringResource(Res.string.search_in_your_library)

    // Read the saved collections and offline songs only when the search surface is open.
    val library = koinViewModel<LibrarySidebarViewModel>()
    val repository = koinInject<SongRepository>()
    LaunchedEffect(library) { library.refresh() }
    val saved by library.items.collectAsStateWithLifecycle()
    val queueId by library.playingQueueId.collectAsStateWithLifecycle()
    val tracks by remember(repository) {
        combine(repository.getLikedSongs(), repository.getDownloadedSongs()) { liked, downloaded ->
            (liked + downloaded.orEmpty()).distinctBy { it.videoId }
        }.flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(initialValue = null)
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var menu by remember { mutableStateOf<SongEntity?>(null) }
    val term = query.trim()
    val collections = remember(saved, term, filter) {
        saved.filter {
            (filter == "all" || filter == it.kind.name) &&
                (it.title.contains(term, true) || it.subtitle?.contains(term, true) == true)
        }
    }
    val songs = remember(tracks, term, filter) {
        if (filter == "all" || filter == "songs") {
            tracks.orEmpty().filter { song ->
                song.title.contains(term, true) || song.albumName?.contains(term, true) == true ||
                    song.artistName?.any { it.contains(term, true) } == true
            }
        } else {
            emptyList()
        }
    }
    ModalBottomSheet(
        onDismissRequest = { dismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        val focus = remember { FocusRequester() }
        val scroll = rememberLazyListState()
        LaunchedEffect(Unit) { if (initialFilter == "all") focus.requestFocus() }
        LaunchedEffect(term, filter) { scroll.scrollToItem(0) }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(hint, style = typo().bodyMedium) },
            leadingIcon = { Icon(SimpIcons.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(SimpIcons.Close, stringResource(Res.string.clear)) }
                }
            },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).focusRequester(focus),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val filters = listOf("all" to Res.string.all, "songs" to Res.string.songs) +
                LibrarySidebarKind.entries.map { it.name to it.chipLabel() }
            filters.forEach { (key, label) ->
                if (LocalPhonePlayer.current != null) Chip(text = stringResource(label), isSelected = filter == key) { filter = key }
                else FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(stringResource(label)) }, shape = CircleShape)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.78f), state = scroll) {
            if (collections.isEmpty() && songs.isEmpty()) {
                item {
                    if (tracks == null) {
                        CircularProgressIndicator(Modifier.padding(18.dp))
                    } else {
                        Text(stringResource(Res.string.no_results_found), Modifier.padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(collections, key = { it.key }) { item ->
                SavedLibraryRow(
                    item = item,
                    playing = item.queueId != null && item.queueId.removePrefix("VL") == queueId,
                    onClick = {
                        dismiss()
                        navController.navigate(item.destination)
                    },
                )
            }
            items(songs, key = { "song_" + it.videoId }) { song ->
                SongFullWidthItems(
                    songEntity = song,
                    isPlaying = playingId == song.videoId,
                    onMoreClickListener = { menu = song },
                    onClickListener = {
                        song.toTrack().playRadio(player)
                        dismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    menu?.let { song ->
        NowPlayingBottomSheet(onDismiss = { menu = null }, navController = navController, song = song, onNavigateToOtherScreen = { dismiss() })
    }
}
