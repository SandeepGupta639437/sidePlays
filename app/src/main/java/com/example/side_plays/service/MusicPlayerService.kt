package com.example.side_plays.service

import android.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.side_plays.MainActivity

class MusicPlayerService : Service() {

    private var exoPlayer: ExoPlayer? = null
    private var isPlayingState = false

    companion object {
        const val CHANNEL_ID = "sideplay_music_channel"
        const val NOTIFICATION_ID = 202
        const val ACTION_PLAY_PAUSE = "action_play_pause"
        const val ACTION_STOP = "action_stop"
        const val EXTRA_TRACK_TITLE = "extra_track_title"
        const val EXTRA_CHANNEL = "extra_channel"
        const val EXTRA_AUDIO_URL = "extra_audio_url"
        
        var currentTrackTitle = "Sideplay Background Player"
        var currentChannel = "YouTube Audio"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initializePlayer(null)
    }

    private fun initializePlayer(audioUrl: String?) {
        val streamUrl = audioUrl ?: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
        exoPlayer?.release()
        exoPlayer = ExoPlayer.Builder(this).build().apply {
            setMediaItem(MediaItem.fromUri(streamUrl))
            prepare()
            playWhenReady = true
            isPlayingState = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.getStringExtra(EXTRA_TRACK_TITLE)?.let {
            currentTrackTitle = it
        }
        intent?.getStringExtra(EXTRA_CHANNEL)?.let {
            currentChannel = it
        }
        intent?.getStringExtra(EXTRA_AUDIO_URL)?.let { audioUrl ->
            initializePlayer(audioUrl)
        }

        when (intent?.action) {
            ACTION_PLAY_PAUSE -> togglePlayPause()
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        startForeground(NOTIFICATION_ID, createNotification(isPlayingState))
        return START_STICKY
    }

    private fun togglePlayPause() {
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                isPlayingState = false
            } else {
                player.play()
                isPlayingState = true
            }
            updateNotification(isPlayingState)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Sideplay Background Music",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps audio playing after screen lock"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(isPlaying: Boolean): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseIntent = Intent(this, MusicPlayerService::class.java).setAction(ACTION_PLAY_PAUSE)
        val playPausePi = PendingIntent.getService(this, 1, playPauseIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val stopIntent = Intent(this, MusicPlayerService::class.java).setAction(ACTION_STOP)
        val stopPi = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val actionText = if (isPlaying) "Pause" else "Play"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(currentTrackTitle)
            .setContentText(currentChannel)
            .setSmallIcon(R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_media_play, actionText, playPausePi)
            .addAction(R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(isPlaying: Boolean) {
        val notification = createNotification(isPlaying)
        getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
