package com.example.side_plays.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideplayApp(isDarkMode: Boolean, onToggleTheme: () -> Unit) {
    val context = LocalContext.current
    val user = FirebaseAuth.getInstance().currentUser
    val db = FirebaseFirestore.getInstance()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var currentVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var newVideoUrl by remember { mutableStateOf("") }
    var newPlaylistName by remember { mutableStateOf("") }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var isAddingVideo by remember { mutableStateOf(false) }
    var isAudioLoading by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0F1714) else Color(0xFFF4F7F5)
    val cardColor = if (isDarkMode) Color(0xFF16221D) else Color(0xFFFFFFFF)
    val textColor = if (isDarkMode) Color(0xFFFFFFFF) else Color(0xFF111827)
    val subTextColor = if (isDarkMode) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val accentColor = Color(0xFF3B6D55)
    val borderColor = if (isDarkMode) Color(0xFF22332B) else Color(0xFFE2E8F0)
    val inputBgColor = if (isDarkMode) Color(0xFF1E2D27) else Color(0xFFF0F4F2)
    val activeCardColor = if (isDarkMode) Color(0xFF233830) else Color(0xFFE2EFEA)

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

    suspend fun fetchYouTubeDetails(videoId: String): Pair<String, String> {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json")
                val connection = url.openConnection() as HttpURLConnection
                connection.connectTimeout = 4000
                connection.readTimeout = 4000
                if (connection.responseCode == 200) {
                    val json = connection.inputStream.bufferedReader().use { it.readText() }
                    val titleMatch = "\"title\":\"([^\"]+)\"".toRegex().find(json)
                    val authorMatch = "\"author_name\":\"([^\"]+)\"".toRegex().find(json)
                    val title = titleMatch?.groupValues?.get(1)?.replace("\\\"", "\"") ?: "YouTube Video ($videoId)"
                    val channel = authorMatch?.groupValues?.get(1)?.replace("\\\"", "\"") ?: "YouTube"
                    Pair(title, channel)
                } else {
                    Pair("YouTube Video ($videoId)", "YouTube")
                }
            } catch (e: Exception) {
                Pair("YouTube Video ($videoId)", "YouTube")
            }
        }
    }

    suspend fun fetchAudioStreamUrl(videoId: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL("https://pipedapi.kavin.rocks/streams/$videoId")
                val connection = url.openConnection() as HttpURLConnection
                connection.connectTimeout = 4000
                connection.readTimeout = 4000
                if (connection.responseCode == 200) {
                    val json = connection.inputStream.bufferedReader().use { it.readText() }
                    val audioUrlMatch = "\"url\":\"([^\"]+)\"".toRegex().findAll(json).map { it.groupValues[1] }.firstOrNull { it.contains("audio") || it.contains("googlevideo.com") }
                    audioUrlMatch
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = cardColor,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = accentColor, modifier = Modifier.size(36.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text("sideplay.", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = subTextColor)
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("YOUR LIBRARY", color = subTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showNewPlaylistDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New", fontSize = 12.sp)
                        }
                    }

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                        label = { Text("All videos (${allVideos.size})") },
                        selected = activePlaylistId == null,
                        onClick = {
                            activePlaylistId = null
                            scope.launch { drawerState.close() }
                        },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = activeCardColor,
                            unselectedContainerColor = Color.Transparent,
                            selectedTextColor = textColor,
                            unselectedTextColor = textColor
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(playlists) { playlist ->
                            val isSelected = playlist.id == activePlaylistId
                            NavigationDrawerItem(
                                icon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = accentColor) },
                                label = { Text(playlist.name, maxLines = 1) },
                                badge = { Text("${playlist.videos.size}", color = subTextColor, fontSize = 11.sp) },
                                selected = isSelected,
                                onClick = {
                                    activePlaylistId = playlist.id
                                    scope.launch { drawerState.close() }
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = activeCardColor,
                                    unselectedContainerColor = Color.Transparent,
                                    selectedTextColor = textColor,
                                    unselectedTextColor = textColor
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(user?.email ?: "Signed in", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text("Firestore Synced", color = Color(0xFF4ADE80), fontSize = 10.sp)
                        }
                        IconButton(onClick = { FirebaseAuth.getInstance().signOut() }) {
                            Icon(Icons.Default.Logout, contentDescription = "Sign out", tint = subTextColor)
                        }
                    }
                }
            }
        }
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = textColor)
                                }
                                Text(activePlaylist?.name ?: "All videos", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1)
                            }
                        },
                        actions = {
                            IconButton(onClick = onToggleTheme) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Default.WbSunny else Icons.Default.DarkMode,
                                    contentDescription = "Toggle Theme",
                                    tint = subTextColor
                                )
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
                        tonalElevation = 12.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = currentVideo?.title ?: "Select a track to play",
                                        color = textColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isPlaying) "Playing · Screen Lock Safe" else (currentVideo?.channel ?: "Sideplay Player"),
                                        color = subTextColor,
                                        fontSize = 12.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = {
                                            isPlaying = !isPlaying
                                            val intent = Intent(context, MusicPlayerService::class.java).apply {
                                                action = MusicPlayerService.ACTION_PLAY_PAUSE
                                            }
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                context.startForegroundService(intent)
                                            } else {
                                                context.startService(intent)
                                            }
                                        }
                                    ) {
                                        Surface(shape = CircleShape, color = accentColor, modifier = Modifier.size(46.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = "Play/Pause",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            isPlaying = false
                                            val intent = Intent(context, MusicPlayerService::class.java).apply {
                                                action = MusicPlayerService.ACTION_STOP
                                            }
                                            context.startService(intent)
                                        }
                                    ) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                },
                containerColor = bgColor
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (currentVideo != null) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text("NOW PLAYING", color = subTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(currentVideo!!.title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${currentVideo!!.videoId}"))
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Watch Video", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }

                                    Button(
                                        onClick = {
                                            if (!isAudioLoading) {
                                                isAudioLoading = true
                                                scope.launch {
                                                    val audioUrl = fetchAudioStreamUrl(currentVideo!!.videoId)
                                                    isPlaying = true
                                                    isAudioLoading = false
                                                    val intent = Intent(context, MusicPlayerService::class.java).apply {
                                                        action = MusicPlayerService.ACTION_PLAY_PAUSE
                                                        putExtra(MusicPlayerService.EXTRA_TRACK_TITLE, currentVideo!!.title)
                                                        putExtra(MusicPlayerService.EXTRA_CHANNEL, currentVideo!!.channel)
                                                        if (audioUrl != null) {
                                                            putExtra(MusicPlayerService.EXTRA_AUDIO_URL, audioUrl)
                                                        }
                                                    }
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                        context.startForegroundService(intent)
                                                    } else {
                                                        context.startService(intent)
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isAudioLoading,
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isAudioLoading) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                        } else {
                                            Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play Audio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activePlaylist != null) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Add to ${activePlaylist.name}", color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = newVideoUrl,
                                        onValueChange = { newVideoUrl = it },
                                        placeholder = { Text("Paste YouTube URL or Video ID", color = subTextColor) },
                                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = subTextColor) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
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
                                            if (input.isNotEmpty() && activePlaylist != null && user != null && !isAddingVideo) {
                                                isAddingVideo = true
                                                scope.launch {
                                                    val videoId = if (input.length == 11) input else input.substringAfter("v=").substringBefore("&").substringBefore("?")
                                                    val (title, channel) = fetchYouTubeDetails(videoId)
                                                    val newTrack = VideoTrack(
                                                        id = UUID.randomUUID().toString(),
                                                        videoId = if (videoId.length == 11) videoId else "Sfc3D_oZSew",
                                                        title = title,
                                                        channel = channel
                                                    )
                                                    val updatedVideos = activePlaylist.videos + newTrack
                                                    val updatedPlaylist = activePlaylist.copy(videos = updatedVideos)
                                                    playlists = playlists.map { if (it.id == updatedPlaylist.id) updatedPlaylist else it }
                                                    db.collection("users").document(user.uid).collection("playlists")
                                                        .document(updatedPlaylist.id).set(updatedPlaylist)
                                                    newVideoUrl = ""
                                                    isAddingVideo = false
                                                }
                                            }
                                        },
                                        enabled = !isAddingVideo,
                                        modifier = Modifier.height(56.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isAddingVideo) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text("Add", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tracks in queue...", color = subTextColor) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = subTextColor) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = cardColor,
                            unfocusedContainerColor = cardColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        LazyColumn(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(displayedVideos) { track ->
                                val isCurrent = track.videoId == currentVideo?.videoId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            currentVideo = track
                                            isPlaying = true
                                            MusicPlayerService.currentTrackTitle = track.title
                                            MusicPlayerService.currentChannel = track.channel

                                            scope.launch {
                                                val audioUrl = fetchAudioStreamUrl(track.videoId)
                                                val intent = Intent(context, MusicPlayerService::class.java).apply {
                                                    action = MusicPlayerService.ACTION_PLAY_PAUSE
                                                    putExtra(MusicPlayerService.EXTRA_TRACK_TITLE, track.title)
                                                    putExtra(MusicPlayerService.EXTRA_CHANNEL, track.channel)
                                                    if (audioUrl != null) {
                                                        putExtra(MusicPlayerService.EXTRA_AUDIO_URL, audioUrl)
                                                    }
                                                }
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                    context.startForegroundService(intent)
                                                } else {
                                                    context.startService(intent)
                                                }
                                            }
                                        },
                                    color = if (isCurrent) activeCardColor else inputBgColor,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCurrent) accentColor else borderColor,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isCurrent && isPlaying) Icons.Default.VolumeUp else Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (isCurrent) Color.White else subTextColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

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
                                                fontSize = 12.sp,
                                                maxLines = 1
                                            )
                                        }

                                        Text(
                                            text = String.format(Locale.getDefault(), "%02d", displayedVideos.indexOf(track) + 1),
                                            color = subTextColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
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
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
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
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                ) {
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
