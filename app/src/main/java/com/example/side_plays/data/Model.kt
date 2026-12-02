package com.example.side_plays.data

data class VideoTrack(
    val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val channel: String = ""
)

data class Playlist(
    val id: String = "",
    val name: String = "",
    val videos: List<VideoTrack> = emptyList(),
    val shareId: String? = null
)
