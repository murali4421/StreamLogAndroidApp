package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.model.CaptureSource
import com.example.data.model.OttPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class OttMediaNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private var mediaSessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableMapOf<String, Pair<MediaController, MediaController.Callback>>()

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            syncControllers(controllers.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        OttCaptureCoordinator.setNotificationServiceConnected(true)
        OttCaptureCoordinator.refreshPermissionStates(this)

        val component = ComponentName(this, OttMediaNotificationListenerService::class.java)
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        mediaSessionManager = manager
        try {
            manager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            val current = manager?.getActiveSessions(component).orEmpty()
            syncControllers(current)
        } catch (_: SecurityException) {
            // Listener permission not yet active
        }

        try {
            activeNotifications?.forEach { processNotification(it) }
        } catch (_: Exception) {
        }

        startPlaybackTicker()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        tickerJob?.cancel()
        OttCaptureCoordinator.setNotificationServiceConnected(false)
        OttCaptureCoordinator.refreshPermissionStates(this)
        clearTrackedControllers()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null) {
            processNotification(sbn)
        }
    }

    private fun startPlaybackTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(5000L)
                val snapshot = trackedControllers.values.map { it.first }
                for (controller in snapshot) {
                    val state = controller.playbackState?.state
                    if (state == PlaybackState.STATE_PLAYING) {
                        extractFromMediaController(controller)
                    }
                }
            }
        }
    }

    private fun syncControllers(controllers: List<MediaController>) {
        val activePackages = controllers.map { it.packageName }.toSet()
        val removed = trackedControllers.keys.filter { it !in activePackages }
        for (pkg in removed) {
            trackedControllers.remove(pkg)?.let { (controller, cb) ->
                controller.unregisterCallback(cb)
            }
        }

        for (controller in controllers) {
            val isOttApp = OttPlatform.fromPackageName(controller.packageName) != null
            val isBrowser = OttPlatform.isBrowserPackage(controller.packageName)
            if (!isOttApp && !isBrowser) continue

            extractFromMediaController(controller)

            if (!trackedControllers.containsKey(controller.packageName)) {
                val callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        extractFromMediaController(controller)
                    }

                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        extractFromMediaController(controller)
                    }
                }
                controller.registerCallback(callback)
                trackedControllers[controller.packageName] = controller to callback
            }
        }
    }

    private fun clearTrackedControllers() {
        trackedControllers.values.forEach { (controller, cb) ->
            try {
                controller.unregisterCallback(cb)
            } catch (_: Exception) {
            }
        }
        trackedControllers.clear()
    }

    private fun extractFromMediaController(controller: MediaController) {
        val meta = controller.metadata ?: return
        val title = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: return
        val subtitle = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: ""

        val mediaUri = meta.getString(MediaMetadata.METADATA_KEY_MEDIA_URI).orEmpty()
        val artUri = meta.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            ?: ""

        val artBitmap = meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: findNotificationLargeBitmap(controller.packageName)

        val savedBitmapUri = if (artBitmap != null) {
            OttCaptureCoordinator.saveThumbnailBitmap(
                this,
                "${controller.packageName}|$title",
                artBitmap
            )
        } else {
            ""
        }

        val siteHintFromNotif = findNotificationSubText(controller.packageName)
        val platform = OttPlatform.fromPackageName(controller.packageName)
            ?: OttPlatform.detectFromText("$mediaUri $siteHintFromNotif $title $subtitle")

        val durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val totalSeconds = durationMs / 1000L

        val playback = controller.playbackState
        val rawPositionMs = playback?.position?.coerceAtLeast(0L) ?: 0L
        val livePositionMs = if (playback != null &&
            playback.state == PlaybackState.STATE_PLAYING &&
            playback.lastPositionUpdateTime > 0L
        ) {
            val delta = (SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime)
                .coerceAtLeast(0L)
            (rawPositionMs + (delta * playback.playbackSpeed).toLong())
                .let { pos -> if (durationMs > 0L) pos.coerceAtMost(durationMs) else pos }
        } else {
            rawPositionMs
        }
        val watchedSeconds = livePositionMs / 1000L

        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING ||
            playback?.state == PlaybackState.STATE_BUFFERING

        OttCaptureCoordinator.recordAutoCapture(
            context = this,
            event = CapturedWatchEvent(
                rawTitle = title,
                rawSubtitle = subtitle,
                platform = platform,
                sourcePackage = controller.packageName,
                sourceUrl = OttMetadataSanitizer.normalizeUrl(mediaUri),
                thumbnailUrl = savedBitmapUri.ifBlank { artUri },
                siteHint = siteHintFromNotif.ifBlank { subtitle },
                watchedSeconds = watchedSeconds,
                totalSeconds = totalSeconds,
                isPlaying = isPlaying,
                captureSource = CaptureSource.MEDIA_SESSION,
                notes = subtitle
            )
        )
    }

    private fun processNotification(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val knownPlatform = OttPlatform.fromPackageName(pkg)
        val isBrowser = OttPlatform.isBrowserPackage(pkg)
        if (knownPlatform == null && !isBrowser) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val hasMediaToken = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val isTransport = notification.category == Notification.CATEGORY_TRANSPORT || hasMediaToken

        val component = ComponentName(this, OttMediaNotificationListenerService::class.java)
        val matchingController = try {
            mediaSessionManager?.getActiveSessions(component)
                ?.firstOrNull { it.packageName == pkg }
        } catch (_: Exception) {
            null
        }
        if (matchingController?.metadata != null) {
            extractFromMediaController(matchingController)
            return
        }

        if (!isTransport) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        if (title.isBlank()) return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val resolvedPlatform = knownPlatform ?: OttPlatform.detectFromText("$title $text $subText")

        val bitmap = extractBitmapFromNotification(notification)
        val thumbUri = if (bitmap != null) {
            OttCaptureCoordinator.saveThumbnailBitmap(this, "$pkg|$title", bitmap)
        } else {
            ""
        }

        OttCaptureCoordinator.recordAutoCapture(
            context = this,
            event = CapturedWatchEvent(
                rawTitle = title,
                rawSubtitle = text.ifBlank { subText },
                platform = resolvedPlatform,
                sourcePackage = pkg,
                thumbnailUrl = thumbUri,
                siteHint = subText,
                isPlaying = true,
                captureSource = CaptureSource.NOTIFICATION,
                notes = subText.ifBlank { text }
            )
        )
    }

    private fun findNotificationSubText(packageName: String): String {
        return try {
            activeNotifications
                ?.firstOrNull { it.packageName == packageName }
                ?.notification?.extras
                ?.getCharSequence(Notification.EXTRA_SUB_TEXT)
                ?.toString()
                .orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun findNotificationLargeBitmap(packageName: String): Bitmap? {
        return try {
            val notif = activeNotifications
                ?.firstOrNull { it.packageName == packageName }
                ?.notification ?: return null
            extractBitmapFromNotification(notif)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractBitmapFromNotification(notification: Notification): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val icon = notification.getLargeIcon()
            if (icon != null) {
                val drawable = icon.loadDrawable(this)
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    return drawable.bitmap
                }
            }
        }
        @Suppress("DEPRECATION")
        return notification.extras?.getParcelable(Notification.EXTRA_LARGE_ICON)
    }
}
