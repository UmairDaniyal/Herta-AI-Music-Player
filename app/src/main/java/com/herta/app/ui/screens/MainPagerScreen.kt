package com.herta.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.herta.app.ui.components.MiniPlayer
import com.herta.app.ui.navigation.Screen
import com.herta.app.ui.theme.*
import com.herta.app.viewmodel.MainViewModel
import kotlinx.coroutines.launch

/**
 * Wraps the 4 main tabs in a HorizontalPager so the user can swipe between them.
 * The NavController is still used for sub-screens (Player, PlaylistDetail, etc.)
 * Each tab screen receives [inPager]=true so they skip rendering their own bottom nav.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(navController: NavController, viewModel: MainViewModel = hiltViewModel()) {
    val playerState = viewModel.playerState.collectAsStateWithLifecycle().value
    val pagerState  = rememberPagerState(pageCount = { 4 })
    val scope       = rememberCoroutineScope()

    Scaffold(
        containerColor = DeepSpace,
        bottomBar = {
            Column {
                AnimatedVisibility(
                    visible = playerState.currentSong != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit  = slideOutVertically { it } + fadeOut()
                ) {
                    MiniPlayer(
                        playerState = playerState,
                        onPlayPause = viewModel::togglePlayPause,
                        onSkipNext  = viewModel::skipNext,
                        onClick     = { navController.navigate(Screen.Player.route) }
                    )
                }
                NavigationBar(containerColor = MidnightPurple, tonalElevation = 0.dp) {
                    listOf(
                        Icons.Default.Home         to "Home",
                        Icons.Default.LibraryMusic to "Library",
                        Icons.Default.Search       to "Search",
                        Icons.Default.AutoAwesome  to "AI",
                    ).forEachIndexed { page, (icon, label) ->
                        val selected = pagerState.currentPage == page
                        NavigationBarItem(
                            selected = selected,
                            onClick  = { scope.launch { pagerState.animateScrollToPage(page) } },
                            icon = {
                                Box(contentAlignment = Alignment.Center) {
                                    if (selected) Box(Modifier.size(34.dp).background(LavenderMist.copy(alpha = 0.15f), CircleShape))
                                    Icon(icon, label, modifier = Modifier.size(22.dp))
                                }
                            },
                            label = {
                                Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor   = LavenderMist, selectedTextColor   = LavenderMist,
                                unselectedIconColor = VioletGlow.copy(alpha = 0.6f),
                                unselectedTextColor = VioletGlow.copy(alpha = 0.6f),
                                indicatorColor      = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding),
            beyondViewportPageCount = 1,   // pre-load neighbors for instant feel
            userScrollEnabled = true
        ) { page ->
            when (page) {
                0 -> HomeScreen(navController = navController, viewModel = viewModel, inPager = true)
                1 -> LibraryScreen(navController = navController, viewModel = viewModel, inPager = true)
                2 -> SearchScreen(navController = navController, viewModel = viewModel, inPager = true)
                3 -> AiFeaturesScreen(navController = navController, viewModel = viewModel, inPager = true)
            }
        }
    }
}
