package com.maxrave.simpmusic.ui.screen.home

import com.maxrave.simpmusic.ui.component.rememberCoverOrigin
import androidx.compose.foundation.background
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import simpmusic.composeapp.generated.resources.transport_play
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.graphicsLayer
import com.maxrave.simpmusic.ui.component.LocalPhonePlayer
import com.maxrave.domain.data.model.home.Content
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import simpmusic.composeapp.generated.resources.phone_recent
import simpmusic.composeapp.generated.resources.your_library
import simpmusic.composeapp.generated.resources.liked_songs_count
import org.jetbrains.compose.resources.pluralStringResource
import kotlin.math.abs
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.home.HomeItem
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.AnalyticsRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.PlayerTools
import com.maxrave.simpmusic.ui.component.PlayerToolsSheet
import com.maxrave.simpmusic.ui.component.playRadio
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.icon.ArrowOutward
import com.maxrave.simpmusic.ui.icon.DownloadForOffline
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.GraphicEq
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Tune
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.ui.theme.GlassAccent
import com.maxrave.simpmusic.ui.theme.glassPress
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.smokedGlass
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.HomeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.audio
import simpmusic.composeapp.generated.resources.downloaded
import simpmusic.composeapp.generated.resources.favorite
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.now_playing_style
import simpmusic.composeapp.generated.resources.recently
import simpmusic.composeapp.generated.resources.spotlight
import simpmusic.composeapp.generated.resources.start_radio

@Composable
internal fun HomeSpotlight(
    shelves: List<HomeItem>,
    navController: NavController,
    viewModel: HomeViewModel,
    scrollOffset: () -> Int = { 0 },
) {
    // One pick per shelf first. Paging in more shelves must not reshuffle the current picks.
    val picks = remember(shelves) {
        shelves.asSequence()
            .mapNotNull { shelf ->
                shelf.contents.firstOrNull { it != null && !it.videoId.isNullOrBlank() && it.thumbnails.isNotEmpty() }
            }
            .distinctBy { it.videoId }
            .take(5)
            .toList()
    }
    val pager = rememberPagerState { picks.size }
    var menu by remember { mutableStateOf<SongEntity?>(null) }
    var tools by remember { mutableStateOf<PlayerTools?>(null) }
    menu?.let {
        NowPlayingBottomSheet(onDismiss = { menu = null }, song = it, navController = navController)
    }
    tools?.let { PlayerToolsSheet(it, picks.getOrNull(pager.currentPage)?.thumbnails?.lastOrNull()?.url) { tools = null } }

    if (LocalPhonePlayer.current != null) {
        val pool = remember(shelves) {
            shelves.asSequence().flatMap { it.contents.asSequence() }.filterNotNull()
                .filter { !it.videoId.isNullOrBlank() && it.thumbnails.isNotEmpty() }
                .distinctBy { it.videoId }.take(50).toList()
        }
        PhoneSpotlight(picks, pool, viewModel, navController, scrollOffset) { menu = it.toTrack().toSongEntity() }
        RecentlyPlayed(viewModel, navController)
        return
    }
    if (picks.isNotEmpty()) {
        val scope = rememberCoroutineScope()
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF121925))) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { index ->
                val song = picks[index]
                val artist = song.artists?.firstOrNull()
                val artistId = artist?.id?.takeIf { it.isNotBlank() }
                Box(Modifier.fillMaxWidth().heightIn(min = 282.dp), contentAlignment = Alignment.BottomStart) {
                    AsyncImage(
                        model = song.thumbnails.lastOrNull()?.url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.24f),
                                0.38f to Color.Black.copy(alpha = 0.58f),
                                1f to Color(0xFC080C13),
                            ),
                        ),
                    )
                    Column(Modifier.padding(start = 20.dp, top = 84.dp, end = 20.dp, bottom = 18.dp)) {
                        Text(stringResource(Res.string.spotlight), style = typo().labelLarge, color = GlassAccent)
                        Text(
                            song.title,
                            style = typo().headlineMedium,
                            fontSize = scaledSp(30),
                            lineHeight = scaledSp(34),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (artist != null) {
                            Row(
                                Modifier.heightIn(min = 40.dp).clickable(enabled = artistId != null) {
                                    artistId?.let { navController.navigate(ArtistDestination(it)) }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    artist.name, style = typo().bodyMedium, color = Color.White,
                                    modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                if (artistId != null) Icon(SimpIcons.ArrowOutward, null, Modifier.size(18.dp), tint = GlassAccent)
                            }
                        }
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpotlightAction(SimpIcons.PlayArrow, stringResource(Res.string.start_radio), highlight = true) {
                                song.playRadio(viewModel)
                            }
                            IconButton(onClick = { menu = song.toTrack().toSongEntity() }, modifier = Modifier.smokedGlass()) {
                                Icon(SimpIcons.MoreVert, stringResource(Res.string.more), tint = Color.White)
                            }
                        }
                    }
                }
            }
            if (picks.size > 1) {
                Row(Modifier.align(Alignment.TopEnd).padding(12.dp).smokedGlass().padding(horizontal = 4.dp)) {
                    repeat(picks.size) { page ->
                        val active = pager.currentPage == page
                        Box(
                            Modifier.size(28.dp).clickable(onClickLabel = picks[page].title) {
                                scope.launch { pager.animateScrollToPage(page) }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(if (active) 18.dp else 6.dp, 6.dp).background(if (active) GlassAccent else Color.Gray, CircleShape))
                        }
                    }
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SpotlightAction(SimpIcons.Favorite, stringResource(Res.string.favorite), highlight = true) {
            navController.navigate(LibraryDynamicPlaylistDestination(type = LibraryDynamicPlaylistType.Favorite.toStringParams()))
        }
        SpotlightAction(SimpIcons.DownloadForOffline, stringResource(Res.string.downloaded)) {
            navController.navigate(LibraryDynamicPlaylistDestination(type = LibraryDynamicPlaylistType.Downloaded.toStringParams()))
        }
        if (getPlatform() != Platform.iOS) {
            SpotlightAction(SimpIcons.GraphicEq, stringResource(Res.string.audio)) { tools = PlayerTools.Audio }
        }
        SpotlightAction(SimpIcons.Tune, stringResource(Res.string.now_playing_style)) { tools = PlayerTools.Style }
    }
    RecentlyPlayed(viewModel)
}

@Composable
private fun RecentlyPlayed(viewModel: HomeViewModel, phoneNav: NavController? = null) {
    val store = koinInject<DataStoreManager>()
    val tracking by store.localTrackingEnabled.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    if (tracking != DataStoreManager.TRUE && phoneNav == null) return

    val history = koinInject<AnalyticsRepository>()
    val songs = koinInject<SongRepository>()
    val playingId by viewModel.nowPlayingVideoId.collectAsStateWithLifecycle()
    var recent by remember { mutableStateOf<List<SongEntity>>(emptyList()) }
    LaunchedEffect(playingId, tracking) {
        if (tracking != DataStoreManager.TRUE) {
            recent = emptyList()
            return@LaunchedEffect
        }
        val ids = history.getPlaybackEventsByOffset(offset = 0, limit = 32).first()
            .map { it.videoId }.distinct().take(10)
        recent = if (ids.isEmpty()) emptyList() else songs.getSongsByListVideoId(ids).first()
    }
    if (recent.isEmpty() && phoneNav == null) return
    val edge = if (phoneNav == null) 0.dp else 36.dp
    val tileSize = if (phoneNav == null) 112.dp else 136.dp
    Text(
        stringResource(when {
            phoneNav == null -> Res.string.recently
            recent.isEmpty() -> Res.string.your_library
            else -> Res.string.phone_recent
        }),
        modifier = Modifier.padding(horizontal = edge),
        style = if (phoneNav == null) typo().headlineMedium else typo().titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    LazyRow(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(if (phoneNav == null) 12.dp else 15.dp),
        contentPadding = PaddingValues(horizontal = edge),
    ) {
        if (phoneNav != null && recent.isEmpty()) {
            item(key = "liked") { FavoriteTile(phoneNav) }
            item(key = "saved") { FavoriteTile(phoneNav, downloaded = true) }
        }
        items(recent, key = { it.videoId }) { song ->
            Column(
                Modifier.width(tileSize).glassPress()
                    .clickable { song.toTrack().playRadio(viewModel) },
            ) {
                AsyncImage(
                    model = song.thumbnails,
                    fallback = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(tileSize).clip(RoundedCornerShape(if (phoneNav == null) 16.dp else 22.dp)),
                )
                Text(
                    song.title,
                    modifier = Modifier.padding(top = 6.dp),
                    style = typo().labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artistName.orEmpty().joinToString(", "),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SpotlightAction(icon: ImageVector, label: String, highlight: Boolean = false, onClick: () -> Unit) {
    val ink = if (highlight) Color(0xFF071928) else Color.White
    Row(
        Modifier.glassPress()
            .then(if (highlight) Modifier.clip(CircleShape).background(GlassAccent) else Modifier.smokedGlass())
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = ink)
        Text(label, style = typo().labelLarge, color = ink)
    }
}

@Composable
private fun PhoneSpotlight(
    picks: List<Content>,
    pool: List<Content>,
    viewModel: HomeViewModel,
    nav: NavController,
    scrollOffset: () -> Int,
    more: (Content) -> Unit,
) {
    if (picks.isEmpty()) {
        Box(Modifier.height(112.dp))
        return
    }
    val pager = rememberPagerState { picks.size }
    var rolling by remember { mutableStateOf(false) }
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    var manual by remember { mutableStateOf(false) }
    LaunchedEffect(dragging, pager.isScrollInProgress) {
        if (dragging) manual = true
        else if (!pager.isScrollInProgress) manual = false
    }
    val curve by animateFloatAsState(if (manual) 1f else 0f, tween(260), label = "hero wipe")
    val onTop = remember(scrollOffset) { androidx.compose.runtime.derivedStateOf { scrollOffset() == 0 } }
    LaunchedEffect(picks.size, dragging, onTop.value, rolling) {
        if (rolling || picks.size < 2 || dragging || !onTop.value) return@LaunchedEffect
        while (true) {
            delay(5500L)
            if (!pager.isScrollInProgress) {
                pager.animateScrollToPage(
                    (pager.currentPage + 1) % picks.size,
                    animationSpec = tween(1150, easing = CubicBezierEasing(0.32f, 0f, 0.15f, 1f)),
                )
            }
        }
    }
    val height = (getScreenSizeInfo().hDP * 0.6f).coerceIn(320f, 640f).dp
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val blur = isLyricsBlurSupported()
    HorizontalPager(state = pager, userScrollEnabled = !rolling, modifier = Modifier.fillMaxWidth().height(height)) { page ->
        val pick = picks[page]
        val artist = pick.artists?.firstOrNull { it.name.isNotBlank() }
        val artistId = artist?.id?.takeIf { it.isNotBlank() }
        val origin = rememberCoverOrigin(artistId)
        val image = pick.thumbnails.maxByOrNull { it.width * it.height }?.url
        // Keep both pages over the viewport. Their curved masks follow the finger in either direction.
        val offset = { (page - pager.currentPage - pager.currentPageOffsetFraction).coerceIn(-1f, 1f) }
        Box(Modifier.fillMaxSize().heroWipe(direction, offset) { curve }.background(Color.Black)) {
            Box(origin.modifier.fillMaxSize().graphicsLayer {
                val d = offset() * direction
                val collapse = (scrollOffset() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                translationX = d * size.width * 0.18f
                translationY = size.height * collapse * 0.24f
                scaleX = 1f + abs(d) * 0.36f + collapse * 0.12f
                scaleY = scaleX
                alpha = 1f - collapse * 0.75f
            }) {
                AsyncImage(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, error = rememberHolderPainter())
                if (blur) {
                    // One fixed blur layer. Animate the mask instead of rebuilding a blur kernel on each drag tick.
                    AsyncImage(
                        image, null,
                        Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                val strength = (abs(offset()) * 2f + scrollOffset() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val clear = Color.Black.copy(alpha = strength)
                                drawRect(Brush.verticalGradient(
                                    0f to Color.Black, 0.43f to clear, 0.5f to clear, 0.86f to Color.Black, 1f to Color.Black,
                                ), blendMode = BlendMode.DstIn)
                            }.blur(18.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color(0xCF000000), 0.33f to Color(0x33000000), 0.55f to Color(0x60000000),
                0.76f to Color(0xC8000000), 1f to Color.Black,
            )))
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 36.dp, vertical = 56.dp)
                    .graphicsLayer {
                        val d = offset()
                        translationX = d * direction * size.width * 0.6f
                        alpha = (1f - abs(d) * 1.9f).coerceIn(0f, 1f)
                    },
            ) {
                Text(
                    artist?.name ?: stringResource(Res.string.spotlight),
                    modifier = Modifier.clickable(enabled = artistId != null) {
                        if (artistId != null) {
                            origin.capture()
                            nav.navigate(ArtistDestination(artistId))
                        }
                    },
                    style = typo().titleMedium, color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pick.title, fontSize = scaledSp(25), lineHeight = scaledSp(29),
                    fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White,
                )
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.glassPress().clip(CircleShape).background(Color.White.copy(alpha = 0.68f))
                            .clickable { pick.playRadio(viewModel) }.height(34.dp).padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(SimpIcons.PlayArrow, null, Modifier.size(20.dp), tint = Color.Black)
                        Text(stringResource(Res.string.transport_play), style = typo().titleSmall, color = Color.Black)
                    }
                    if (pool.size >= 4 && page == pager.currentPage) {
                        RadioRoll(pool, rolling, { rolling = it }) { it.playRadio(viewModel) }
                    }
                    IconButton(onClick = { more(pick) }) {
                        Icon(SimpIcons.MoreVert, stringResource(Res.string.more), tint = Color.White)
                    }
                }
            }
        }
    }
}

// Based on the curved page transition in Mochy Music's HeroCarousel and PageWipe.
internal fun Modifier.heroWipe(direction: Float, offset: () -> Float, curve: () -> Float): Modifier =
    graphicsLayer {
        val distance = offset()
        translationX = -direction * distance * size.width
        alpha = if (abs(distance) >= 0.999f) 0f else 1f
        compositingStrategy = if (abs(distance) > 0.001f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()
        val d = offset()
        if (abs(d) > 0.001f && size.width > 0f) {
            val progress = if (d > 0f) 1f - d else -d
            val reach = size.width * 0.6f / curve().coerceIn(0.04f, 1f)
            val feather = size.width * 0.55f
            val far = kotlin.math.hypot(size.width + reach, size.height / 2f)
            val radius = reach + (far - reach + feather) * progress - if (d < 0f) feather * 0.25f else 0f
            val inner = ((radius - feather) / radius).coerceIn(0f, 1f)
            val center = Offset(if (direction > 0) size.width + reach else -reach, size.height / 2f)
            val mask = Brush.radialGradient(
                inner to Color.Black, (inner + (1f - inner) * 0.2f) to Color.Black.copy(alpha = 0.896f),
                (inner + (1f - inner) * 0.4f) to Color.Black.copy(alpha = 0.648f),
                (inner + (1f - inner) * 0.6f) to Color.Black.copy(alpha = 0.352f),
                (inner + (1f - inner) * 0.8f) to Color.Black.copy(alpha = 0.104f),
                1f to Color.Transparent, center = center, radius = radius,
            )
            drawRect(mask, blendMode = if (d > 0f) BlendMode.DstIn else BlendMode.DstOut)
        }
    }

@Composable
private fun FavoriteTile(nav: NavController, downloaded: Boolean = false) {
    val repo = koinInject<CommonRepository>()
    val overview by remember(repo) { repo.getLibraryOverview() }.collectAsStateWithLifecycle(null)
    val count = if (downloaded) overview?.downloaded?.count else overview?.favorite?.count
    val type = if (downloaded) LibraryDynamicPlaylistType.Downloaded else LibraryDynamicPlaylistType.Favorite
    Column(Modifier.width(112.dp).glassPress().clip(RoundedCornerShape(16.dp)).clickable {
        nav.navigate(LibraryDynamicPlaylistDestination(type = type.toStringParams()))
    }) {
        Box(
            Modifier.size(112.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(if (downloaded) listOf(Color(0xFF224740), Color(0xFF627A75))
                else listOf(Color(0xFF36394F), Color(0xFF5497C9)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (downloaded) SimpIcons.DownloadForOffline else SimpIcons.FavoriteBorder, null, Modifier.size(42.dp), tint = Color.White)
        }
        Text(stringResource(if (downloaded) Res.string.downloaded else Res.string.favorite), Modifier.padding(top = 6.dp),
            color = Color.White, style = typo().labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (count != null) Text(pluralStringResource(Res.plurals.liked_songs_count, count, count),
            style = typo().bodySmall, color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
