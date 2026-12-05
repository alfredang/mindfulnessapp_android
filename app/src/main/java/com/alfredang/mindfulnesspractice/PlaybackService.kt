package com.alfredang.mindfulnesspractice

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
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Media-playback foreground service: runs from Start until Stop (or the end of the session) so the
 * guided audio keeps going when the phone is locked or the app is in the background. Shows a quiet
 * notification (also on the lock screen) with Pause/Resume and Stop. All audio lives in
 * [PlayerEngine]; this only keeps the process in the foreground and mirrors its state.
 */
class PlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val engine = PlayerEngine.get(this)
        when (intent?.action) {
            ACTION_TOGGLE -> engine.togglePause()
            ACTION_STOP -> engine.stop()
        }
        if (!engine.isSessionActive) {
            stopSelfNow()
            return START_NOT_STICKY
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(engine),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (running === this) running = null
        super.onDestroy()
    }

    /** The user swiped the app away from Recents: end the session cleanly. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        PlayerEngine.get(this).stop()
        super.onTaskRemoved(rootIntent)
    }

    private fun refresh() {
        val engine = PlayerEngine.get(this)
        if (!engine.isSessionActive) { stopSelfNow(); return }
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(engine))
    }

    private fun stopSelfNow() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(engine: PlayerEngine): Notification {
        ensureChannel(this)
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val toggle = PendingIntent.getService(this, 1,
            Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 2,
            Intent(this, PlaybackService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setContentTitle(engine.sessionTitle)
            .setContentText(if (engine.isPlaying) "Session in progress" else "Paused")
            .setContentIntent(open)
            .setOngoing(engine.isPlaying)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                if (engine.isPlaying) R.drawable.ic_stat_pause else R.drawable.ic_stat_play,
                if (engine.isPlaying) "Pause" else "Resume", toggle)
            .addAction(R.drawable.ic_stat_stop, "Stop", stop)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "playback"
        private const val NOTIFICATION_ID = 7
        private const val ACTION_TOGGLE = "toggle"
        private const val ACTION_STOP = "stop"
        private var running: PlaybackService? = null

        /** Bring the service in line with the engine: start it, refresh it, or stop it. */
        fun sync(context: Context) {
            val engine = PlayerEngine.get(context)
            val service = running
            when {
                service != null -> service.refresh()
                engine.isSessionActive -> runCatching {
                    ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
                }
            }
        }

        private fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Meditation playback",
                    NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows the running session with pause and stop"
                    setShowBadge(false)
                })
            }
        }
    }
}
