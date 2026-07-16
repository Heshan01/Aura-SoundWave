package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.database.Playlist
import com.example.data.model.Song
import com.example.media.PlaybackManager
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.MeshGradientBackground
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.EqualizerViewModel
import com.example.ui.viewmodel.LibraryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Direct early initialization of ExoPlayer singleton
        PlaybackManager.initPlayer(applicationContext)
        
        // Register custom Coil Fetcher to load embedded MP3 artwork correctly without errors
        val customImageLoader = ImageLoader.Builder(applicationContext)
            .components {
                add(com.example.media.AudioCoverFetcher.Factory(applicationContext))
            }
            .build()
        coil.Coil.setImageLoader(customImageLoader)
        
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            
            // ViewModels initialization
            val playerViewModel: PlayerViewModel = viewModel()
            val equalizerViewModel: EqualizerViewModel = viewModel()
            val libraryViewModel: LibraryViewModel = viewModel()

            // Handle Storage Permission Checks
            val initialPermissionState = remember {
                val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
                } else {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                }
                hasPermission
            }
            var permissionGranted by remember { mutableStateOf(initialPermissionState) }

            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0.dp)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // 1. Frosted Glass Backdrop / Aura 2.0 Mesh Gradient
                        MeshGradientBackground()
                        if (!permissionGranted) {
                            PermissionScreen(
                                onPermissionsGranted = {
                                    permissionGranted = true
                                    playerViewModel.loadSongs()
                                }
                            )
                        } else {
                            // Core Navigation tab State
                            var currentTab by remember { mutableStateOf("Home") }
                            var activePlaylist by remember { mutableStateOf<Playlist?>(null) }
                            var showEqualizer by remember { mutableStateOf(false) }

                            // Playback details state
                            val currentSong by playerViewModel.currentSong.collectAsState()
                            val isPlaying by playerViewModel.isPlaying.collectAsState()
                            val progress by playerViewModel.playbackPosition.collectAsState()
                            val duration by playerViewModel.duration.collectAsState()
                            val isPlayerExpanded by playerViewModel.isPlayerExpanded.collectAsState()

                            val progressFloat = if (duration > 0) progress.toFloat() / duration.toFloat() else 0f

                            // Back button handling: intercepts system back press to go back step-by-step
                            val anyBackActionActive = isPlayerExpanded || showEqualizer || activePlaylist != null || currentTab != "Home"
                            BackHandler(enabled = anyBackActionActive) {
                                when {
                                    isPlayerExpanded -> {
                                        playerViewModel.setPlayerExpanded(false)
                                    }
                                    showEqualizer -> {
                                        showEqualizer = false
                                    }
                                    activePlaylist != null -> {
                                        activePlaylist = null
                                    }
                                    currentTab != "Home" -> {
                                        currentTab = "Home"
                                    }
                                }
                            }

                            // Main tabs and detail screens
                            Box(modifier = Modifier.fillMaxSize()) {
                                when {
                                    showEqualizer -> {
                                        EqualizerScreen(
                                            equalizerViewModel = equalizerViewModel,
                                            onBack = { showEqualizer = false }
                                        )
                                    }
                                    activePlaylist != null -> {
                                        PlaylistDetailScreen(
                                            playlist = activePlaylist!!,
                                            playerViewModel = playerViewModel,
                                            libraryViewModel = libraryViewModel,
                                            onSongSelected = { song -> playerViewModel.playSong(song) },
                                            onBack = { activePlaylist = null }
                                        )
                                    }
                                    else -> {
                                        when (currentTab) {
                                            "Home" -> HomeScreen(
                                                playerViewModel = playerViewModel,
                                                onSongSelected = { song -> playerViewModel.playSong(song) }
                                            )
                                            "Library" -> LibraryScreen(
                                                playerViewModel = playerViewModel,
                                                libraryViewModel = libraryViewModel,
                                                onSongSelected = { song -> playerViewModel.playSong(song) },
                                                onPlaylistSelected = { playlist -> activePlaylist = playlist },
                                                onShowEq = { showEqualizer = true }
                                            )
                                            "Search" -> SearchScreen(
                                                playerViewModel = playerViewModel,
                                                onSongSelected = { song -> playerViewModel.playSong(song) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Persistent Bottom Controls: MiniPlayer and Translucent TabBar
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // MiniPlayer (only shows if song is active)
                                if (currentSong != null && !isPlayerExpanded) {
                                    MiniPlayerBar(
                                        song = currentSong,
                                        isPlaying = isPlaying,
                                        progress = progressFloat,
                                        onPlayPauseClick = { playerViewModel.playPause() },
                                        onBarClick = { playerViewModel.setPlayerExpanded(true) }
                                    )
                                }

                                // Custom bottom rounded glass bar
                                GlassBottomNavBar(
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    selectedTab = currentTab,
                                    onTabSelected = { tab ->
                                        // Reset deep navigations
                                        activePlaylist = null
                                        showEqualizer = false
                                        currentTab = tab
                                    },
                                    tabs = listOf(
                                        "Home" to Icons.Filled.Home,
                                        "Library" to Icons.Filled.LibraryMusic,
                                        "Search" to Icons.Filled.Search
                                    )
                                )
                            }

                            // Slide-up fullscreen NowPlaying screen
                            AnimatedVisibility(
                                visible = isPlayerExpanded,
                                enter = slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 300)),
                                exit = slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 300))
                            ) {
                                NowPlayingScreen(
                                    playerViewModel = playerViewModel,
                                    onDismiss = { playerViewModel.setPlayerExpanded(false) },
                                    onShowEq = {
                                        playerViewModel.setPlayerExpanded(false)
                                        showEqualizer = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
