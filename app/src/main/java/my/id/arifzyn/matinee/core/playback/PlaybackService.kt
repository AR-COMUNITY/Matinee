package my.id.arifzyn.matinee.core.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.R

/** Owns the only ExoPlayer in the app. Everything else talks to it through a MediaController. */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var offlineVideos: OfflineVideos

    @Inject lateinit var subtitleTiming: SubtitleTiming

    @Inject lateinit var sleepTimer: SleepTimer

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var session: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(this).apply { setSmallIcon(R.drawable.ic_play) },
        )
        val player = createPlayer()
        session = MediaSession.Builder(this, player)
            .setCallback(OfflineFirst())
            .apply { openAppIntent()?.let(::setSessionActivity) }
            .build()
        scope.launch { sleepTimer.ended.collect { player.pause() } }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    @OptIn(UnstableApi::class)
    private fun createPlayer(): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(this, SubtitleRenderersFactory(this, subtitleTiming))
            .setMediaSourceFactory(ItemMediaSourceFactory(this, offlineVideos))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            // Background audio has to keep running while the screen is off.
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(SKIP_MS)
            .setSeekForwardIncrementMs(SKIP_MS)
            .build()
            .apply { addListener(LiveWindowRecovery(this)) }
    }

    private fun openAppIntent(): PendingIntent? =
        packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }

    /** Replaces links that were downloaded by their copy on the phone. */
    @OptIn(UnstableApi::class)
    private inner class OfflineFirst : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            // Only this app sends complete items. The default refuses everything else.
            if (mediaItems.any { it.localConfiguration == null }) {
                return super.onAddMediaItems(mediaSession, controller, mediaItems)
            }
            val result = SettableFuture.create<List<MediaItem>>()
            scope.launch {
                result.set(
                    mediaItems.map { item ->
                        val copy = item.localConfiguration?.let { offlineVideos.find(it.uri) }
                        if (copy == null) item else item.playing(copy)
                    },
                )
            }.invokeOnCompletion { if (it != null) result.cancel(false) }
            return result
        }
    }

    /** After a long pause a live stream has moved on. Jump back to the live edge. */
    private class LiveWindowRecovery(private val player: Player) : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player.seekToDefaultPosition()
                player.prepare()
            }
        }
    }

    private companion object {
        const val SKIP_MS = 10_000L
    }
}
