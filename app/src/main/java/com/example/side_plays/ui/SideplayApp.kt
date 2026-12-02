package com.example.side_plays.ui

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
fun SideplayApp() {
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
                            name = "My Favorites",
                            videos = listOf(
                                VideoTrack("t1", "Sfc3D_oZSew", "Aarzu (Video) - Asim Azhar", "iPop Superhits"),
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("sideplay.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E1E24)
                        ) {
                            Text(
                                text = "Firestore Synced",
                                color = Color(0xFF4ADE80),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        FirebaseAuth.getInstance().signOut()
                    }) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign Out", tint = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F0F11))
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF18181C),
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentVideo?.title ?: "No track selected",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isPlaying) "Playing (Screen Lock Safe)" else "Paused",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White
                            )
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
        containerColor = Color(0xFF0F0F11)
    ) { paddingValues ->
        Row(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Surface(
                modifier = Modifier.width(200.dp).fillMaxHeight(),
                color = Color(0xFF141417),
                border = BorderStroke(1.dp, Color(0xFF222226))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PLAYLISTS", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showNewPlaylistDialog = true }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "New Playlist", tint = Color.White)
                        }
                    }

                    Button(
                        onClick = { activePlaylistId = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activePlaylistId == null) Color(0xFFE50914) else Color(0xFF1E1E24)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("All Videos", fontSize = 13.sp)
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(playlists) { playlist ->
                            val isSelected = playlist.id == activePlaylistId
                            Button(
                                onClick = { activePlaylistId = playlist.id },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) Color(0xFFE50914) else Color(0xFF1E1E24)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(playlist.name, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tracks...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFE50914),
                        unfocusedBorderColor = Color(0xFF333338)
                    )
                )

                if (activePlaylist != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newVideoUrl,
                            onValueChange = { newVideoUrl = it },
                            placeholder = { Text("Paste YouTube URL or ID...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFE50914),
                                unfocusedBorderColor = Color(0xFF333338)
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
                        ) {
                            Text("Add")
                        }
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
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
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) Color(0xFF26262C) else Color(0xFF141417),
                            border = BorderStroke(1.dp, if (isCurrent) Color(0xFFE50914) else Color(0xFF222226))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        color = if (isCurrent) Color(0xFFE50914) else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = track.channel,
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                                Icon(
                                    imageVector = if (isCurrent && isPlaying) Icons.Default.VolumeUp else Icons.Default.PlayArrow,
                                    contentDescription = "Play",
                                    tint = if (isCurrent) Color(0xFFE50914) else Color.Gray
                                )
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
