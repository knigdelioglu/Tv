package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.MainActivity
import com.example.R

/**
 * Foreground mediaPlayback service that keeps TV audio and Radio streams alive
 * on Android Phones and Tablets when the app is backgrounded or the screen turns off,
 * exposing system media & lockscreen controls via Media3 MediaSession.
 */
@OptIn(UnstableApi::class)
class MediaPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        val controller = PlayerHostHolder.get(this)
        val openAppIntent = PendingIntent.getActivity(
            this,
            200,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession = MediaSession.Builder(this, controller.exoPlayer)
            .setId("canlitv_background_session")
            .setSessionActivity(openAppIntent)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val controller = PlayerHostHolder.get(this)

        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                controller.togglePlayPause()
                updateForegroundNotification(controller)
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                controller.onExternalNext?.invoke()
                updateForegroundNotification(controller)
                return START_NOT_STICKY
            }
            ACTION_PREVIOUS -> {
                controller.onExternalPrevious?.invoke()
                updateForegroundNotification(controller)
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                controller.stopPlayback()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        updateForegroundNotification(controller)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        val controller = PlayerHostHolder.peek()
        if (controller == null || !controller.state.value.isPlaying) {
            stopForegroundCompat()
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun updateForegroundNotification(controller: IptvPlayerController) {
        val notification = buildNotification(controller)
        try {
            val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                foregroundType,
            )
        } catch (_: Exception) {
            // Gracefully ignore ForegroundServiceStartNotAllowedException on restricted launches
        }
    }

    private fun buildNotification(controller: IptvPlayerController): Notification {
        val state = controller.state.value
        val title = state.activeTitle.ifBlank { getString(R.string.app_name) }
        val subtitle = state.activeSubtitle.ifBlank { "Canlı Yayın • Arka Plan Oynatma" }
        val isPlaying = state.isPlaying

        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            201,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prevPendingIntent = serviceActionPendingIntent(ACTION_PREVIOUS, 202)
        val playPausePendingIntent = serviceActionPendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 203)
        val nextPendingIntent = serviceActionPendingIntent(ACTION_NEXT, 204)
        val stopPendingIntent = serviceActionPendingIntent(ACTION_STOP, 205)

        val playPauseIcon = if (isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (isPlaying) "Duraklat" else "Oynat"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openAppPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "Önceki",
                    prevPendingIntent,
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    playPausePendingIntent,
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "Sonraki",
                    nextPendingIntent,
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Durdur",
                    stopPendingIntent,
                ).build()
            )

        mediaSession?.let { session ->
            builder.setStyle(
                MediaStyleNotificationHelper.MediaStyle(session)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }

        return builder.build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MediaPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Arka Plan Medya Oynatma",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Canlı TV sesi ve radyo yayınları için medya kontrolleri"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // Ignore if not currently in foreground
        }
    }

    companion object {
        private const val CHANNEL_ID = "tv_background_playback_channel"
        private const val NOTIFICATION_ID = 4102

        private const val ACTION_SYNC = "com.example.player.ACTION_SYNC"
        private const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.player.ACTION_TOGGLE_PLAY_PAUSE"
        private const val ACTION_NEXT = "com.example.player.ACTION_NEXT"
        private const val ACTION_PREVIOUS = "com.example.player.ACTION_PREVIOUS"
        private const val ACTION_STOP = "com.example.player.ACTION_STOP"

        fun sync(context: Context) {
            val intent = Intent(context.applicationContext, MediaPlaybackService::class.java)
                .setAction(ACTION_SYNC)
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (_: Exception) {
                // Ignore if system temporarily restricts background foreground-service start
            }
        }

        fun stop(context: Context) {
            try {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, MediaPlaybackService::class.java)
                )
            } catch (_: Exception) {
                // Ignore
            }
        }
    }
}
