package com.example.side_plays.ui

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.side_plays.data.Playlist
import com.example.side_plays.data.VideoTrack
import com.example.side_plays.service.MusicPlayerService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideplayApp(isDarkMode: Boolean, onToggleTheme: () -> Unit) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    val db = FirebaseFirestore.getInstance()

    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var currentVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var newVideoUrl by remember { mutableStateOf("") }
    var newPlaylistName by remember { mutableStateOf("") }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0E1512) else Color(0xFFF3F6F4)
    val cardColor = if (isDarkMode) Color(0xFF15201C) else Color(0xFFFFFFFF)
    val textColor = if (isDarkMode) Color(0xFFFFFFFF) else Color(0xFF111827)
    val subTextColor = if (isDarkMode) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val accentColor = Color(0xFF2E5240)
    val borderColor = if (isDarkMode) Color(0xFF22332B) else Color(0xFFE2E8F0)
    val inputBgColor = if (isDarkMode) Color(0xFF1A2A23) else Color(0xFFF9FAFB)
    val activeCardColor = if (isDarkMode) Color(0xFF1E332B) else Color(0xFFE8F0EC)

    LaunchedEffect(user?.uid) {
        if (user != null) {
            db.collection("users").document(user.uid).collection("playlists")
                .get()
                .addOnSuccessListener { snapshot ->
                    val loaded = snapshot.documents.map { doc ->
                        Playlist(
                            id = doc.id,
                            name = doc.getString("name") ?: "Playlist",
                            videos = (doc.get("videos") as? List<Map<String, Any>>)?.map {
                                VideoTrack(
                                    id = it["id"] as? String ?: "",
                                    videoId = it["videoId"] as? String ?: "",
                                    title = it["title"] as? String ?: "YouTube video",
                                    channel = it["channel"] as? String ?: "YouTube"
                                )
                            } ?: emptyList()
                        )
                    }
                    if (loaded.isNotEmpty()) {
                        playlists = loaded
                        activePlaylistId = loaded[0].id
                    } else {
                        val defaultPlaylist = Playlist(
                            id = "playlist-focus",
                            name = "First playlist",
                            videos = listOf(
                                VideoTrack("t1", "Sfc3D_oZSew", "Maan Panu - I Met Her Again", "Maan Panu"),
                                VideoTrack("t2", "AbkEmIgJMcU", "Pal Pal with Talwiinder", "AFUSIC")
                            )
                        )
                        playlists = listOf(defaultPlaylist)
                        activePlaylistId = defaultPlaylist.id
                        db.collection("users").document(user.uid).collection("playlists")
                            .document(defaultPlaylist.id).set(defaultPlaylist)
                    }
                }
        }
    }

    val activePlaylist = playlists.find { it.id == activePlaylistId }
    val allVideos = playlists.flatMap { it.videos }
    val displayedVideos = (activePlaylist?.videos ?: allVideos).filter {
        it.title.contains(searchQuery, ignoreCase = true) || it.channel.contains(searchQuery, ignoreCase = true)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text("sideplay.", color = textColor, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = inputBgColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(Color(0xFF4ADE80), RoundedCornerShape(3.dp)))
                                Text("FIRESTORE ACTIVE", color = subTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.WbSunny else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = subTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(user?.email ?: "", color = subTextColor, fontSize = 12.sp)
                        IconButton(onClick = { FirebaseAuth.getInstance().signOut() }) {
                            Icon(Icons.Default.Logout, contentDescription = "Sign Out", tint = subTextColor, modifier = Modifier.size(18.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardColor)
                )
            },
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cardColor,
                    border = BorderStroke(1.dp, borderColor),
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentVideo?.title ?: "Nothing playing yet",
                                color = textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = if (isPlaying) "Playing · Screen Lock Safe Foreground Service" else "Pick something from your queue to begin.",
                                color = subTextColor,
                                fontSize = 11.sp
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconButton(onClick = {
                                isPlaying = !isPlaying
                                val intent = Intent(context, MusicPlayerService::class.java).apply {
                                    action = MusicPlayerService.ACTION_PLAY_PAUSE
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    context.startForegroundService(intent)
                                } else {
                                    context.startService(intent)
                                }
                            }) {
                                Surface(shape = RoundedCornerShape(24.dp), color = accentColor, modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = {
                                isPlaying = false
                                val intent = Intent(context, MusicPlayerService::class.java).apply {
                                    action = MusicPlayerService.ACTION_STOP
                                }
                                context.startService(intent)
                            }) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.Red)
                            }
                        }
                    }
                }
            },
            containerColor = bgColor
        ) { paddingValues ->
            Row(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                Surface(
                    modifier = Modifier.width(260.dp).fillMaxHeight(),
                    color = cardColor,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("YOUR LIBRARY", color = subTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("Playlists", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { showNewPlaylistDialog = true },
                                modifier = Modifier.size(32.dp).background(inputBgColor, RoundedCornerShape(8.dp))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "New Playlist", tint = textColor, modifier = Modifier.size(18.dp))
                            }
                        }

                        Button(
                            onClick = { activePlaylistId = null },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activePlaylistId == null) activeCardColor else Color.Transparent,
                                contentColor = textColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("All videos", fontSize = 13.sp)
                            }
                        }

                        Text("COLLECTIONS", color = subTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(playlists) { playlist ->
                                val isSelected = playlist.id == activePlaylistId
                                Button(
                                    onClick = { activePlaylistId = playlist.id },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) activeCardColor else Color.Transparent,
                                        contentColor = textColor
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentColor)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(playlist.name, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                        Text("${playlist.videos.size}", color = subTextColor, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accentColor,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = activePlaylist?.name ?: "All videos queue",
                                        color = textColor,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "A hand-picked queue, in exactly your order.",
                                        color = subTextColor,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (activePlaylist != null) {
                            OutlinedTextField(
                                value = newVideoUrl,
                                onValueChange = { newVideoUrl = it },
                                placeholder = { Text("Paste a YouTube link to add a video", color = subTextColor) },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = subTextColor, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = borderColor,
                                    focusedContainerColor = inputBgColor,
                                    unfocusedContainerColor = inputBgColor,
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor
                                )
                            )
                            Button(
                                onClick = {
                                    val input = newVideoUrl.trim()
                                    if (input.isNotEmpty() && activePlaylist != null && user != null) {
                                        val videoId = if (input.length == 11) input else input.substringAfter("v=").substringBefore("&")
                                        val newTrack = VideoTrack(
                                            id = UUID.randomUUID().toString(),
                                            videoId = if (videoId.length == 11) videoId else "Sfc3D_oZSew",
                                            title = "YouTube Video ($videoId)",
                                            channel = "YouTube"
                                        )
                                        val updatedVideos = activePlaylist.videos + newTrack
                                        val updatedPlaylist = activePlaylist.copy(videos = updatedVideos)
                                        playlists = playlists.map { if (it.id == updatedPlaylist.id) updatedPlaylist else it }
                                        db.collection("users").document(user.uid).collection("playlists")
                                            .document(updatedPlaylist.id).set(updatedPlaylist)
                                        newVideoUrl = ""
                                    }
                                },
                                modifier = Modifier.height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Add video", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Find a video...", color = subTextColor) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subTextColor, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = inputBgColor,
                            unfocusedContainerColor = inputBgColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        LazyColumn(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(displayedVideos) { track ->
                                val isCurrent = track.videoId == currentVideo?.videoId
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        currentVideo = track
                                        isPlaying = true
                                        MusicPlayerService.currentTrackTitle = track.title
                                        MusicPlayerService.currentChannel = track.channel
                                        val intent = Intent(context, MusicPlayerService::class.java).apply {
                                            action = MusicPlayerService.ACTION_PLAY_PAUSE
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            context.startForegroundService(intent)
                                        } else {
                                            context.startService(intent)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) activeCardColor else inputBgColor,
                                    border = BorderStroke(1.dp, if (isCurrent) accentColor else borderColor)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Icon(Icons.Default.DragIndicator, contentDescription = null, tint = subTextColor, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = String.format("%02d", displayedVideos.indexOf(track) + 1),
                                            color = if (isCurrent) accentColor else subTextColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                color = if (isCurrent) accentColor else textColor,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = track.channel,
                                                color = subTextColor,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isCurrent && isPlaying) Icons.Default.VolumeUp else Icons.Default.PlayArrow,
                                            contentDescription = "Play",
                                            tint = if (isCurrent) accentColor else subTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            title = { Text("Create New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Playlist Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank() && user != null) {
                        val newPlaylist = Playlist(
                            id = "playlist-" + System.currentTimeMillis(),
                            name = newPlaylistName.trim(),
                            videos = emptyList()
                        )
                        playlists = playlists + newPlaylist
                        activePlaylistId = newPlaylist.id
                        db.collection("users").document(user.uid).collection("playlists")
                            .document(newPlaylist.id).set(newPlaylist)
                        newPlaylistName = ""
                        showNewPlaylistDialog = false
                    }
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
