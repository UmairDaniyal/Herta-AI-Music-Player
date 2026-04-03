package com.herta.app.ui.navigation

import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.runtime.Composable
import androidx.navigation.*
import androidx.navigation.compose.*
import com.herta.app.ui.screens.*
import com.herta.app.ui.screens.MainPagerScreen

sealed class Screen(val route: String) {
    object Home         : Screen("home")
    object Library      : Screen("library")
    object Search       : Screen("search")
    object Player       : Screen("player")
    object Playlists    : Screen("playlists")
    object AiFeatures   : Screen("ai_features")
    object MiscAudio    : Screen("misc_audio")
    object AiChat       : Screen("ai_chat")
    object Favorites    : Screen("favorites")
    object PlaylistDetail : Screen("playlist/{playlistId}") {
        fun createRoute(id: Long) = "playlist/$id"
    }
    object AlbumDetail : Screen("album/{albumName}") {
        fun createRoute(name: String) = "album/$name"
    }
    object ArtistDetail : Screen("artist/{artistName}") {
        fun createRoute(name: String) = "artist/$name"
    }
    object MoodPlayer : Screen("mood/{mood}") {
        fun createRoute(mood: String) = "mood/$mood"
    }
}

private val enterFade  = tween<Float>(280, easing = FastOutSlowInEasing)
private val exitFade   = tween<Float>(200, easing = FastOutLinearInEasing)
private val slideEasing = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)

@Composable
fun HertaNavHost(navController: NavHostController) {
    NavHost(
        navController    = navController,
        startDestination = Screen.Home.route,
        enterTransition  = { fadeIn(enterFade) + scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.96f) },
        exitTransition   = { fadeOut(exitFade) + scaleOut(tween(200), targetScale = 0.98f) },
        popEnterTransition  = { fadeIn(enterFade) + scaleIn(tween(280), initialScale = 0.96f) },
        popExitTransition   = { fadeOut(exitFade) + scaleOut(tween(200), targetScale = 0.98f) }
    ) {
        composable(Screen.Home.route)    { MainPagerScreen(navController) }
        // Library, Search, AI are accessed by swiping inside the pager
        // but keep routes so deep links and QuickAccess cards still work
        composable(Screen.Library.route)   { LibraryScreen(navController) }
        composable(Screen.Search.route)    { SearchScreen(navController) }
        composable(Screen.Favorites.route) { FavoritesScreen(navController) }

        composable(
            Screen.Player.route,
            enterTransition = { slideInVertically(tween(380, easing = slideEasing)) { it } + fadeIn(tween(300)) },
            exitTransition  = { slideOutVertically(tween(320, easing = slideEasing)) { it } + fadeOut(tween(250)) },
            popExitTransition = { slideOutVertically(tween(320, easing = slideEasing)) { it } + fadeOut(tween(250)) }
        ) { PlayerScreen(navController) }

        composable(Screen.Playlists.route)  { PlaylistsScreen(navController) }
        composable(Screen.AiFeatures.route) { AiFeaturesScreen(navController) }
        composable(Screen.MiscAudio.route)  { MiscAudioScreen(navController) }

        composable(
            Screen.AiChat.route,
            enterTransition = { slideInVertically(tween(380, easing = slideEasing)) { it } + fadeIn(tween(280)) },
            exitTransition  = { slideOutVertically(tween(320, easing = slideEasing)) { it } + fadeOut(tween(220)) }
        ) { AiChatScreen(navController) }

        composable(Screen.PlaylistDetail.route,
            arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
        ) { PlaylistDetailScreen(navController, it.arguments?.getLong("playlistId") ?: return@composable) }

        composable(Screen.AlbumDetail.route,
            arguments = listOf(navArgument("albumName") { type = NavType.StringType })
        ) { AlbumDetailScreen(navController, it.arguments?.getString("albumName") ?: return@composable) }

        composable(Screen.ArtistDetail.route,
            arguments = listOf(navArgument("artistName") { type = NavType.StringType })
        ) { ArtistDetailScreen(navController, it.arguments?.getString("artistName") ?: return@composable) }

        composable(Screen.MoodPlayer.route,
            arguments = listOf(navArgument("mood") { type = NavType.StringType })
        ) { MoodPlayerScreen(navController, it.arguments?.getString("mood") ?: return@composable) }
    }
}
