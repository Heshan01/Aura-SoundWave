package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.database.Playlist
import com.example.data.model.Song
import com.example.ui.components.EqualizerBandSlider
import com.example.ui.components.PresetListItem
import com.example.ui.components.SongListItem
import com.example.ui.components.formatDuration
import com.example.ui.components.glassmorphic
import com.example.ui.theme.AppleRed
import com.example.ui.viewmodel.EqualizerViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlayerViewModel

// ==========================================
// 1. ONBOARDING & PERMISSION SCREEN
// ==========================================
@Composable
fun PermissionScreen(
    onPermissionsGranted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val permissionsToRequest = mutableListOf<String>().apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.all { it.value }
        if (allGranted) {
            onPermissionsGranted()
        } else {
            Toast.makeText(context, "Permissions are required to scan local music.", Toast.LENGTH_LONG).show()
            // Even if denied, we can proceed to show Fallback streaming demo songs!
            onPermissionsGranted()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // iOS style System Icon circle
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(16.dp, CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFA233B), Color(0xFFFB5C74))
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = "Welcome to Aura",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "SoundWave requires access to your device's audio library to play your local offline tracks with custom physical equalizer configurations.",
                fontSize = 15.sp,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    launcher.launch(permissionsToRequest.toTypedArray())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "Continue",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ==========================================
// 2. HOME SCREEN (LISTEN NOW)
// ==========================================
@Composable
fun HomeScreen(
    playerViewModel: PlayerViewModel,
    onSongSelected: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val songs by playerViewModel.allSongs.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val currentPlayingSong by playerViewModel.currentSong.collectAsState()

    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 120.dp) // extra padding for player & tabs
    ) {
        Spacer(modifier = Modifier.height(54.dp))
        
        Text(
            text = "Listen Now",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Large Premium Horizontal Scroll Card
        Text(
            text = "FEATURED STATION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        
        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(220.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .clickable {
                    if (currentPlayingSong != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSongSelected(currentPlayingSong!!)
                    } else if (songs.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSongSelected(songs.first())
                    }
                }
        ) {
            val featuredImage = currentPlayingSong?.albumArtUri ?: if (songs.isNotEmpty()) songs[0].albumArtUri else "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=600"
            
            AsyncImage(
                model = featuredImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Text(
                    text = currentPlayingSong?.title ?: "Aura SoundWave Radio",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentPlayingSong?.artist ?: "A dynamic spatial acoustics experience.",
                    fontSize = 13.sp,
                    color = Color.LightGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Recently Played / Fallback Songs
        Text(
            text = "Recently Played",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(songs) { song ->
                Column(
                    modifier = Modifier
                        .width(130.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSongSelected(song)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = song.albumArtUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (currentPlayingSong?.id == song.id && isPlaying) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = song.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ==========================================
// 3. LIBRARY SCREEN
// ==========================================
@Composable
fun LibraryScreen(
    playerViewModel: PlayerViewModel,
    libraryViewModel: LibraryViewModel,
    onSongSelected: (Song) -> Unit,
    onPlaylistSelected: (Playlist) -> Unit,
    onShowEq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val songs by playerViewModel.allSongs.collectAsState()
    val playlists by libraryViewModel.playlists.collectAsState()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var selectedFilter by remember { mutableStateOf("Songs") }
    val filters = listOf("Songs", "Playlists", "Artists", "Albums")

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    // Long-press Context Menu state
    var selectedMenuSong by remember { mutableStateOf<Song?>(null) }
    var showContextMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 120.dp)
    ) {
        Spacer(modifier = Modifier.height(54.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Equalizer shortcut
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowEq()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "Equalizer Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Horizontal filter chip row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(filters) { filter ->
                val isSelected = filter == selectedFilter
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedFilter = filter
                    },
                    label = { Text(text = filter, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = Color.White.copy(alpha = 0.12f),
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Screen state based on selection
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedFilter) {
                "Songs" -> {
                    if (songs.isEmpty()) {
                        EmptyStateView(icon = Icons.Filled.MusicNote, text = "No local music scanned yet.")
                    } else {
                        LazyColumn {
                            items(songs) { song ->
                                SongListItem(
                                    song = song,
                                    onSongClick = { onSongSelected(song) },
                                    onMenuClick = {
                                        selectedMenuSong = song
                                        showContextMenu = true
                                    }
                                )
                            }
                        }
                    }
                }
                "Playlists" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Create Playlist Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showCreatePlaylistDialog = true
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "New Playlist...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (playlists.isEmpty()) {
                            EmptyStateView(icon = Icons.Filled.List, text = "Create a custom playlist to start.")
                        } else {
                            LazyColumn {
                                items(playlists) { playlist ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPlaylistSelected(playlist) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.QueueMusic,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column {
                                            Text(
                                                text = playlist.name,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "${libraryViewModel.getSongIdsFromPlaylist(playlist).size} songs",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "Artists" -> {
                    val groupedArtists = songs.groupBy { it.artist }.toSortedMap()
                    if (groupedArtists.isEmpty()) {
                        EmptyStateView(icon = Icons.Filled.Person, text = "No artist listings loaded.")
                    } else {
                        LazyColumn {
                            groupedArtists.forEach { (artist, artistSongs) ->
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (artistSongs.isNotEmpty()) onSongSelected(artistSongs.first())
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Column {
                                            Text(
                                                text = artist,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "${artistSongs.size} songs",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "Albums" -> {
                    val groupedAlbums = songs.groupBy { it.album }
                    if (groupedAlbums.isEmpty()) {
                        EmptyStateView(icon = Icons.Filled.Album, text = "No album listings loaded.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(groupedAlbums.keys.toList()) { albumName ->
                                val albumSongs = groupedAlbums[albumName] ?: emptyList()
                                val firstSong = albumSongs.firstOrNull()

                                Column(
                                    modifier = Modifier.clickable {
                                        if (firstSong != null) onSongSelected(firstSong)
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .shadow(8.dp, RoundedCornerShape(16.dp))
                                            .clip(RoundedCornerShape(16.dp))
                                    ) {
                                        AsyncImage(
                                            model = firstSong?.albumArtUri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = albumName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = firstSong?.artist ?: "Unknown Artist",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // iOS Context Menu popup for Song Options
    if (showContextMenu && selectedMenuSong != null) {
        AlertDialog(
            onDismissRequest = { showContextMenu = false },
            confirmButton = {},
            dismissButton = {},
            title = {
                Text(
                    text = selectedMenuSong!!.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Divider()
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Option Play Next
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                com.example.media.PlaybackManager.playNext(selectedMenuSong!!)
                                showContextMenu = false
                                Toast.makeText(context, "Added to Play Next", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Filled.QueuePlayNext, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "Play Next", fontSize = 15.sp)
                    }

                    // Add to custom playlist
                    if (playlists.isNotEmpty()) {
                        Text(
                            text = "Add to Playlist:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        playlists.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        libraryViewModel.addSongToPlaylist(p, selectedMenuSong!!.id)
                                        showContextMenu = false
                                        Toast.makeText(context, "Added to ${p.name}", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Filled.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = p.name, fontSize = 14.sp)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showContextMenu = false
                                    showCreatePlaylistDialog = true
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = "Create Playlist First", fontSize = 15.sp)
                        }
                    }
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Create Playlist dialog
    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(text = "New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist Name") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            libraryViewModel.createPlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ==========================================
// 4. PLAYLIST DETAIL SCREEN
// ==========================================
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    playerViewModel: PlayerViewModel,
    libraryViewModel: LibraryViewModel,
    onSongSelected: (Song) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val songs by playerViewModel.allSongs.collectAsState()
    val playlistSongs = libraryViewModel.getSongsInPlaylist(playlist, songs)
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 120.dp)
    ) {
        Spacer(modifier = Modifier.height(54.dp))

        // Header with back arrow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = playlist.name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Play/Shuffle Playlist actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = {
                    if (playlistSongs.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSongSelected(playlistSongs.first())
                    }
                },
                enabled = playlistSongs.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Play", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (playlistSongs.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        com.example.media.PlaybackManager.toggleShuffle()
                        onSongSelected(playlistSongs.random())
                    }
                },
                enabled = playlistSongs.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(imageVector = Icons.Filled.Shuffle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Shuffle", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (playlistSongs.isEmpty()) {
            EmptyStateView(icon = Icons.Filled.MusicOff, text = "Long press any song in Library to add to this playlist.")
        } else {
            LazyColumn {
                items(playlistSongs) { song ->
                    SongListItem(
                        song = song,
                        onSongClick = { onSongSelected(song) },
                        onMenuClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            libraryViewModel.removeSongFromPlaylist(playlist, song.id)
                        }
                    )
                }
            }
        }
    }
}

// ==========================================
// 5. SEARCH SCREEN
// ==========================================
@Composable
fun SearchScreen(
    playerViewModel: PlayerViewModel,
    onSongSelected: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val query by playerViewModel.searchQuery.collectAsState()
    val filteredSongs by playerViewModel.filteredSongs.collectAsState()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 120.dp)
    ) {
        Spacer(modifier = Modifier.height(54.dp))

        Text(
            text = "Search",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Search text box (Frosted glass styled)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .shadow(4.dp, RoundedCornerShape(14.dp))
                .glassmorphic(RoundedCornerShape(14.dp), backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { playerViewModel.setSearchQuery(it) },
                placeholder = { Text("Artists, Songs, Lyrics, More...", color = Color.Gray) },
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = "SearchIcon") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { playerViewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredSongs.isEmpty()) {
            EmptyStateView(icon = Icons.Filled.SearchOff, text = "No matching songs or artists found.")
        } else {
            LazyColumn {
                items(filteredSongs) { song ->
                    SongListItem(
                        song = song,
                        onSongClick = { onSongSelected(song) },
                        onMenuClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
            }
        }
    }
}

// ==========================================
// 6. EQUALIZER SCREEN
// ==========================================
@Composable
fun EqualizerScreen(
    equalizerViewModel: EqualizerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnabled by equalizerViewModel.isEqEnabled.collectAsState()
    val selectedPreset by equalizerViewModel.selectedPreset.collectAsState()
    val bandLevels by equalizerViewModel.bandLevels.collectAsState()
    val bassStrength by equalizerViewModel.bassStrength.collectAsState()
    val virtualizerStrength by equalizerViewModel.virtualizerStrength.collectAsState()

    val haptic = LocalHapticFeedback.current

    // Standard 5-band Equalizer Label values
    val bandsLabel = listOf("32 Hz", "64 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 120.dp)
    ) {
        Spacer(modifier = Modifier.height(54.dp))

        // Top Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Equalizer",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Master Enable/Disable Switch (iOS styling)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .glassmorphic(RoundedCornerShape(16.dp), backgroundColor = Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Equalizer Active",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        equalizerViewModel.setEqEnabled(it)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Equalizer bands container
        AnimatedVisibility(
            visible = isEnabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Label
                Text(
                    text = "PHYSICAL EQUALIZER BANDS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable frequency bands
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bandsLabel.forEachIndexed { index, label ->
                        val db = bandLevels.getOrNull(index) ?: 0f
                        EqualizerBandSlider(
                            bandName = label,
                            value = db,
                            onValueChange = { newValue ->
                                equalizerViewModel.updateBandLevel(index, newValue)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Bass Boost & Virtualizer sliders
                Text(
                    text = "SPATIAL ACOUSTICS & BOOSTS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .glassmorphic(RoundedCornerShape(16.dp), backgroundColor = Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Bass Boost
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Bass Boost", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                Text(text = "${(bassStrength * 100).toInt()}%", fontSize = 14.sp, color = Color.White)
                            }
                            Slider(
                                value = bassStrength,
                                onValueChange = { equalizerViewModel.updateBassStrength(it) }
                            )
                        }

                        // Virtualizer
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Spatializer / Virtualizer", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                Text(text = "${(virtualizerStrength * 100).toInt()}%", fontSize = 14.sp, color = Color.White)
                            }
                            Slider(
                                value = virtualizerStrength,
                                onValueChange = { equalizerViewModel.updateVirtualizerStrength(it) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        // EQ Preset selection list (Always visible)
        Text(
            text = "EQUALIZER PRESETS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .glassmorphic(RoundedCornerShape(16.dp), backgroundColor = Color.White.copy(alpha = 0.08f))
        ) {
            Column {
                equalizerViewModel.presets.forEachIndexed { index, preset ->
                    PresetListItem(
                        name = preset,
                        isSelected = selectedPreset == preset,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            equalizerViewModel.selectPreset(preset)
                        }
                    )
                    if (index < equalizerViewModel.presets.lastIndex) {
                        Divider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. NOW PLAYING SCREEN (FULL SCREEN COVER)
// ==========================================
@Composable
fun NowPlayingScreen(
    playerViewModel: PlayerViewModel,
    onDismiss: () -> Unit,
    onShowEq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSong by playerViewModel.currentSong.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val position by playerViewModel.playbackPosition.collectAsState()
    val duration by playerViewModel.duration.collectAsState()
    val volume by playerViewModel.volume.collectAsState()
    val shuffleEnabled by playerViewModel.shuffleEnabled.collectAsState()
    val repeatMode by playerViewModel.repeatMode.collectAsState()

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    if (currentSong == null) return

    val accentColor = AppleRed

    // Blurred dynamic cover layout mimicking Apple Music
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Blurred gradient backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f)
        ) {
            AsyncImage(
                model = currentSong!!.albumArtUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.4f)
            )
            // Blur effect
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.8f),
                                Color.Black
                            )
                        )
                    )
            )
        }

        // Full Screen controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Dismiss arrow indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Mini EQ preset indicator
                IconButton(onClick = onShowEq) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Equalizer",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Square bouncy Artwork Card
            Card(
                modifier = Modifier
                    .size(290.dp)
                    .shadow(24.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.DarkGray)
            ) {
                AsyncImage(
                    model = currentSong!!.albumArtUri,
                    contentDescription = "Now Playing Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Song Info (Title + Artist)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentSong!!.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentSong!!.artist,
                    fontSize = 17.sp,
                    color = Color.LightGray.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }

            // Progress Slider
            Column(modifier = Modifier.fillMaxWidth()) {
                val progressFloat = if (duration > 0) position.toFloat() / duration.toFloat() else 0f
                
                Slider(
                    value = progressFloat,
                    onValueChange = { newValue ->
                        val target = (newValue * duration).toLong()
                        playerViewModel.seekTo(target)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(position),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "-${formatDuration((duration - position).coerceAtLeast(0))}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // Playback controls row (iOS spring bouncy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    com.example.media.PlaybackManager.toggleShuffle()
                }) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) accentColor else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Previous
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    playerViewModel.previous()
                }) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Play / Pause circular large button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        playerViewModel.playPause()
                    },
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "PlayPause",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }

                // Next
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    playerViewModel.next()
                }) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                // Repeat
                IconButton(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    com.example.media.PlaybackManager.toggleRepeat()
                }) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != 0) accentColor else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Apple style volume bar (Thin rounded slider with speakers)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.VolumeMute,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
                
                Slider(
                    value = volume,
                    onValueChange = { com.example.media.PlaybackManager.setVolume(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                )

                Icon(
                    imageVector = Icons.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Bottom support button row (Airplay, Lyrics, List Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lyrics toggle placeholder
                var showLyrics by remember { mutableStateOf(false) }
                IconButton(onClick = {
                    showLyrics = !showLyrics
                    Toast.makeText(context, if (showLyrics) "Lyrics enabled" else "Lyrics closed", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(
                        imageVector = Icons.Filled.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (showLyrics) accentColor else Color.White.copy(alpha = 0.5f)
                    )
                }

                // Devices indicator placeholder
                IconButton(onClick = {
                    Toast.makeText(context, "AirPlay & Spatial Speaker enabled", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(
                        imageVector = Icons.Filled.Airplay,
                        contentDescription = "AirPlay Devices",
                        tint = Color.White.copy(alpha = 0.5f)
                    )
                }

                // Queue toggle popup
                var showQueueList by remember { mutableStateOf(false) }
                IconButton(onClick = { showQueueList = !showQueueList }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.List,
                        contentDescription = "Up Next Queue",
                        tint = if (showQueueList) accentColor else Color.White.copy(alpha = 0.5f)
                    )
                }

                // List Queue sheet
                if (showQueueList) {
                    val queueList by playerViewModel.queue.collectAsState()
                    AlertDialog(
                        onDismissRequest = { showQueueList = false },
                        confirmButton = {},
                        title = { Text("Up Next Queue", fontWeight = FontWeight.Bold) },
                        text = {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                            ) {
                                items(queueList) { qSong ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = qSong.albumArtUri,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(text = qSong.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text(text = qSong.artist, fontSize = 11.sp, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// STATIC HELPERS & EMPTY STATES
// ==========================================
@Composable
fun EmptyStateView(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = text,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }
}
