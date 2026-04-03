package com.herta.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.herta.app.service.PlayerController
import com.herta.app.ui.navigation.HertaNavHost
import com.herta.app.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var playerController: PlayerController

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request highest available refresh rate (120Hz / 144Hz)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val display = display
            if (display != null) {
                window.attributes = window.attributes.also { params ->
                    params.preferredDisplayModeId = display.supportedModes
                        .maxByOrNull { it.refreshRate }
                        ?.modeId ?: 0
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            @Suppress("DEPRECATION")
            window.attributes = window.attributes.also {
                it.preferredRefreshRate = 120f
            }
        }

        setContent {
            HertaTheme {
                HertaApp(playerController = playerController)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        playerController.initController()
    }

    override fun onStop() {
        super.onStop()
        // Keep controller alive for background playback
    }

    override fun onDestroy() {
        super.onDestroy()
        // Only release if not playing
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HertaApp(playerController: PlayerController) {
    val navController = rememberNavController()

    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        listOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val permissionsState = rememberMultiplePermissionsState(permissions)

    if (!permissionsState.allPermissionsGranted) {
        PermissionScreen(onGrantClick = { permissionsState.launchMultiplePermissionRequest() })
    } else {
        HertaNavHost(navController = navController)
    }
}

@Composable
private fun PermissionScreen(onGrantClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "perm")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF12073A), DeepSpace))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(40.dp)
        ) {
            Icon(
                Icons.Default.MusicNote,
                null,
                tint = LavenderMist,
                modifier = Modifier
                    .size((80 * pulse).dp)
                    .background(LavenderMist.copy(alpha = 0.1f), androidx.compose.foundation.shape.CircleShape)
                    .padding(20.dp)
            )
            Spacer(Modifier.height(32.dp))
            Text(
                "Welcome to Herta",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = StarWhite
                )
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "To play your music, Herta needs permission to access your audio files.",
                style = MaterialTheme.typography.bodyLarge.copy(color = VioletGlow),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(40.dp))
            Button(
                onClick = onGrantClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = LavenderMist),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Icon(Icons.Default.MusicNote, null, tint = DeepSpace)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Grant Access",
                    color = DeepSpace,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}


