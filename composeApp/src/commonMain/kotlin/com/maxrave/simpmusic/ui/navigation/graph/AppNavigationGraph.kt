package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.tween
import com.maxrave.simpmusic.ui.component.LocalPhonePlayer
import com.maxrave.simpmusic.ui.navigation.destination.home.ProfileDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.AudioLabDestination
import com.maxrave.simpmusic.ui.screen.home.PhoneProfile
import com.maxrave.simpmusic.ui.screen.home.AudioLab
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.screen.home.HomeScreen
import com.maxrave.simpmusic.ui.screen.home.analytics.AnalyticsScreen
import com.maxrave.simpmusic.ui.screen.home.wrapped.WrappedScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryScreen
import com.maxrave.simpmusic.ui.screen.library.MixForYouScreen
import com.maxrave.simpmusic.ui.screen.other.SearchScreen
import com.maxrave.simpmusic.ui.screen.player.FullscreenPlayer

internal val LocalDockHeight = compositionLocalOf { 0.dp }

internal inline fun <reified T : Any> NavGraphBuilder.screen(
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        if (getPlatform() == Platform.Android) {
            // Predictive back scales the destination. Its background must move with it.
            if (LocalPhonePlayer.current != null) {
                val scrollBehind = T::class == HomeDestination::class || T::class == SearchDestination::class ||
                    T::class == LibraryDestination::class || T::class == ProfileDestination::class
                val clearance = if (scrollBehind) 0.dp else LocalDockHeight.current
                ForceDarkContent {
                    Box(Modifier.fillMaxSize().background(Color.Black).padding(bottom = clearance)) { content(entry) }
                }
            } else {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content(entry) }
            }
        } else {
            content(entry)
        }
    }
}

@Composable
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun AppNavigationGraph(
    innerPadding: PaddingValues,
    navController: NavHostController,
    startDestination: Any = HomeDestination,
    hideNavBar: () -> Unit = { },
    showNavBar: (shouldShowNowPlayingSheet: Boolean) -> Unit = { },
    showNowPlayingSheet: () -> Unit = {},
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    val phone = LocalPhonePlayer.current != null
    val pagePadding = if (phone) PaddingValues(top = innerPadding.calculateTopPadding()) else innerPadding
    NavHost(
        navController,
        startDestination = startDestination,
        enterTransition = {
            if (phone) fadeIn(tween(230)) + scaleIn(tween(320), initialScale = 0.965f) else fadeIn() + slideInHorizontally { -it }
        },
        exitTransition = {
            if (phone) fadeOut(tween(170)) + scaleOut(tween(260), targetScale = 0.96f) else fadeOut() + slideOutHorizontally { it }
        },
        popEnterTransition = {
            if (phone) fadeIn(tween(210)) + scaleIn(tween(280), initialScale = 0.96f) else fadeIn() + slideInHorizontally { -it }
        },
        popExitTransition = {
            if (phone) fadeOut(tween(190)) + slideOutHorizontally(tween(250)) { it / 6 } else fadeOut() + slideOutHorizontally { it }
        },
    ) {
        // Bottom bar destinations
        screen<ProfileDestination> {
            ForceDarkContent { PhoneProfile(navController) }
        }
        screen<AudioLabDestination> {
            ForceDarkContent { AudioLab(navController) }
        }
        screen<HomeDestination> {
            HomeScreen(
                onScrolling = onScrolling,
                navController = navController,
            )
        }
        screen<SearchDestination> {
            SearchScreen(
                navController = navController,
            )
        }
        screen<LibraryDestination> {
            LibraryScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while signed in to YouTube
        screen<MixForYouDestination> {
            MixForYouScreen(
                innerPadding = pagePadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while local tracking is enabled.
        // ForceDarkContent for the same reason as album/playlist/artist: the page background comes
        // from the artwork via toImmersiveBackground(), which always lands dark, so the light
        // theme's dark-on-light text and icons would be unreadable on it.
        screen<AnalyticsDestination> {
            ForceDarkContent {
                AnalyticsScreen(
                    navController = navController,
                    innerPadding = pagePadding,
                )
            }
        }
        // Reached only from the Analytics screen's entry banner, so it inherits that screen's
        // gate on local tracking. ForceDarkContent for a different reason than Analytics: the reel
        // is drawn on its own near-black ground whatever the user's theme is, because it is an
        // event and because every card is also a share image that has to survive leaving the app.
        screen<WrappedDestination> {
            ForceDarkContent {
                WrappedScreen(
                    navController = navController,
                    hideNavBar = hideNavBar,
                    // Deliberately not the fullscreen player's `showNavBar(true)` + open sheet:
                    // leaving the reel goes back to Analytics, and raising the Now Playing sheet
                    // over it would be a screen the user never asked for.
                    showNavBar = { showNavBar(false) },
                )
            }
        }
        screen<FullscreenDestination> {
            ForceDarkContent {
                FullscreenPlayer(
                    navController,
                    hideNavBar = hideNavBar,
                    showNavBar = {
                        showNavBar.invoke(true)
                        showNowPlayingSheet.invoke()
                    },
                )
            }
        }
        // Home screen graph
        homeScreenGraph(
            innerPadding = pagePadding,
            navController = navController,
        )
        // Library screen graph
        libraryScreenGraph(
            innerPadding = pagePadding,
            navController = navController,
        )
        // List screen graph
        listScreenGraph(
            innerPadding = pagePadding,
            navController = navController,
        )
        // Login screen graph
        loginScreenGraph(
            innerPadding = pagePadding,
            navController = navController,
            hideBottomBar = hideNavBar,
            showBottomBar = {
                showNavBar(false)
            },
        )
    }
}
