package com.ricklou.mpv.watch.ui.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.ricklou.mpv.watch.R

/**
 * "Listen" (background playback) foreground service.
 *
 * Closed-source parity: clicking the headset button enters a listen mode that keeps
 * playing while backgrounded / screen-locked. It shows an app-level notification
 * (NOT a system media session) with the media title and five action buttons:
 * previous / play-pause / next / close / back-to-video. Tapping the MPV icon
 * returns to the video player.
 */
class ListenPlaybackService : Service() {

  private var mediaTitle: String = ""
  private var paused: Boolean = false

  override fun onBind(intent: Intent): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    intent?.getStringExtra(EXTRA_TITLE)?.let { mediaTitle = it }
    intent?.getBooleanExtra(EXTRA_PAUSED, false)?.let { paused = it }
    startForeground(NOTIFICATION_ID, buildNotification())

    // Notification control buttons arrive here directly (never to the activity).
    when (intent?.action) {
      ACTION_LISTEN_PLAY_PAUSE,
      ACTION_LISTEN_PREV,
      ACTION_LISTEN_NEXT -> {
        PlayerActivity.instance?.handleListenControlAction(intent.action!!)
        return START_STICKY
      }
      ACTION_LISTEN_STOP -> {
        // "Stop" fully closes the player (foreground or background alike): stop
        // playback, exit the player UI, then stop this foreground service.
        // It does NOT touch the persistent listen-mode switch — only the headset
        // button toggles that (closed-source parity).
        PlayerActivity.instance?.handleListenStopAction()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
    }
    return START_STICKY
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.listen_playback_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      channel.description = getString(R.string.listen_playback_channel_desc)
      (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        .createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val title = mediaTitle.ifBlank { getString(R.string.listen_playback_default_title) }

    // Tapping the MPV icon / notification body returns to the video player.
    val returnToVideoIntent =
      Intent(this, PlayerActivity::class.java).apply {
        action = ACTION_LISTEN_RETURN
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val returnPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        returnToVideoIntent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    // Control buttons are delivered to THIS service (so tapping them never
    // yanks the video player to the foreground); the service forwards them to a
    // live PlayerActivity when one exists.
    val prevIntent =
      Intent(this, ListenPlaybackService::class.java).apply { action = ACTION_LISTEN_PREV }
    val playPauseIntent =
      Intent(this, ListenPlaybackService::class.java).apply { action = ACTION_LISTEN_PLAY_PAUSE }
    val nextIntent =
      Intent(this, ListenPlaybackService::class.java).apply { action = ACTION_LISTEN_NEXT }
    val stopIntent =
      Intent(this, ListenPlaybackService::class.java).apply { action = ACTION_LISTEN_STOP }

    val prevPending =
      PendingIntent.getService(this, 1, prevIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val playPausePending =
      PendingIntent.getService(this, 2, playPauseIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val nextPending =
      PendingIntent.getService(this, 3, nextIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val stopPending =
      PendingIntent.getService(this, 4, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    // Custom layout with five plain TEXT buttons (no system media controls,
    // no icon-only actions — closed-source parity).
    val remoteViews = RemoteViews(packageName, R.layout.listen_playback_notification)
    remoteViews.setTextViewText(R.id.lp_title, title)
    remoteViews.setTextViewText(R.id.lp_subtitle, getString(R.string.listen_playback_content_text))
    remoteViews.setTextViewText(R.id.lp_btn_prev, getString(R.string.listen_playback_prev))
    remoteViews.setTextViewText(
      R.id.lp_btn_play,
      getString(if (paused) R.string.listen_playback_play else R.string.listen_playback_pause),
    )
    remoteViews.setTextViewText(R.id.lp_btn_next, getString(R.string.listen_playback_next))
    remoteViews.setTextViewText(R.id.lp_btn_stop, getString(R.string.listen_playback_close))
    remoteViews.setTextViewText(R.id.lp_btn_return, getString(R.string.listen_playback_return))
    remoteViews.setOnClickPendingIntent(R.id.lp_btn_prev, prevPending)
    remoteViews.setOnClickPendingIntent(R.id.lp_btn_play, playPausePending)
    remoteViews.setOnClickPendingIntent(R.id.lp_btn_next, nextPending)
    remoteViews.setOnClickPendingIntent(R.id.lp_btn_stop, stopPending)
    remoteViews.setOnClickPendingIntent(R.id.lp_btn_return, returnPendingIntent)

    return NotificationCompat
      .Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(getString(R.string.listen_playback_content_text))
      .setContentIntent(returnPendingIntent)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOnlyAlertOnce(true)
      .setOngoing(true)
      .setCustomContentView(remoteViews)
      .setCustomBigContentView(remoteViews)
      .build()
  }

  private fun updateNotification() {
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
      .notify(NOTIFICATION_ID, buildNotification())
  }

  /** Updates the notification with a new title / paused state (called via startService). */
  companion object {
    const val ACTION_LISTEN_PLAY_PAUSE = "com.ricklou.mpv.watch.action.LISTEN_PLAY_PAUSE"
    const val ACTION_LISTEN_PREV = "com.ricklou.mpv.watch.action.LISTEN_PREV"
    const val ACTION_LISTEN_NEXT = "com.ricklou.mpv.watch.action.LISTEN_NEXT"
    const val ACTION_LISTEN_STOP = "com.ricklou.mpv.watch.action.LISTEN_STOP"
    const val ACTION_LISTEN_RETURN = "com.ricklou.mpv.watch.action.LISTEN_RETURN"

    private const val CHANNEL_ID = "listen_playback"
    private const val NOTIFICATION_ID = 0x4C495354 // "LIST"

    private const val EXTRA_TITLE = "media_title"
    private const val EXTRA_PAUSED = "paused"

    /** Updates the notification shown by the service. */
    fun update(context: Context, title: String, paused: Boolean) {
      try {
        val intent =
          Intent(context, ListenPlaybackService::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_PAUSED, paused)
          }
        context.startService(intent)
      } catch (e: Exception) {
        // Service not started yet — ignore.
      }
    }
  }
}
