package my.id.arifzyn.matinee.player

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.getSystemService
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import java.lang.ref.WeakReference
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.playback.PlayableItem
import my.id.arifzyn.matinee.core.playback.toBundle
import my.id.arifzyn.matinee.core.playback.toPlayableItem
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.player.subtitle.SubtitleLayer

/**
 * The player has its own activity so that rotation and hidden system bars never affect the rest of
 * the app, and so that back returns to the file manager after "open with".
 */
@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()
    private lateinit var pictureInPicture: PictureInPicture

    private val pickSubtitle = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pictureInPicture.isPaused = false
        viewModel.onSubtitlePicked(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        hideSystemBars()
        pictureInPicture = PictureInPicture(this)
        closeSmallPlayer()
        val levels = SystemPlayerLevels(this)
        if (!viewModel.isOpen) openFrom(intent)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val player by viewModel.player.collectAsStateWithLifecycle()
            val aspectRatio = uiState.playback.videoAspectRatio
            val enterOnLeave = uiState.settings.autoPictureInPicture && uiState.playback.playRequested
            LaunchedEffect(aspectRatio) { aspectRatio?.let(::matchOrientation) }
            LaunchedEffect(aspectRatio, enterOnLeave) { pictureInPicture.update(aspectRatio, enterOnLeave) }
            LaunchedEffect(Unit) { viewModel.subtitleFailed.collect { toast(R.string.subtitle_failed) } }

            MatineeTheme {
                PlayerScreen(
                    uiState = uiState,
                    actions = PlayerActions(
                        onBack = ::finish,
                        onTogglePlay = viewModel::togglePlay,
                        onPrevious = viewModel::previous,
                        onNext = viewModel::next,
                        onSkipBack = viewModel::skipBack,
                        onSkipForward = viewModel::skipForward,
                        onSeek = viewModel::seekTo,
                        onRetry = viewModel::retry,
                        onSpeed = viewModel::setSpeed,
                        onPictureInPicture = ::enterPictureInPicture,
                        onSelectQuality = viewModel::selectQuality,
                        onSelectAudio = viewModel::selectAudio,
                        onSelectSubtitle = viewModel::selectSubtitle,
                        onUseSubtitleFile = viewModel::useSubtitleFile,
                        onPickSubtitle = ::openSubtitlePicker,
                        onSubtitleSize = viewModel::setSubtitleSize,
                        onSubtitlePosition = viewModel::setSubtitlePosition,
                        onSubtitleOffset = viewModel::setSubtitleOffset,
                        onSleepTimer = viewModel::setSleepTimer,
                        onStartOver = viewModel::startOver,
                        onResumeNoticeShown = viewModel::onResumeNoticeShown,
                    ),
                    levels = levels,
                    canUsePictureInPicture = pictureInPicture.isSupported,
                    inPictureInPicture = pictureInPicture.isActive,
                    video = { layout ->
                        VideoSurface(player = player, fitMode = layout.fitMode) {
                            SubtitleLayer(
                                player = player,
                                file = uiState.subtitleFile?.takeIf { it.active }?.file,
                                offsetMs = uiState.subtitleOffsetMs,
                                settings = uiState.settings,
                                aspectRatio = aspectRatio.takeIf { layout.fitMode == FitMode.Fit },
                                coveredHeight = layout.coveredHeight,
                                small = pictureInPicture.isActive,
                            )
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.onNewRequest()
        openFrom(intent)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onStart()
    }

    override fun onStop() {
        // The small window was closed. With the screen off it only stops for a while.
        val closed = pictureInPicture.isActive && getSystemService<PowerManager>()?.isInteractive == true
        viewModel.onStop()
        super.onStop()
        if (closed) finish()
    }

    override fun onDestroy() {
        if (smallPlayer?.get() === this) smallPlayer = null
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        pictureInPicture.onUserLeaveHint()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pictureInPicture.isActive = isInPictureInPictureMode
        smallPlayer = if (isInPictureInPictureMode) WeakReference(this) else null
        // Some versions report the end of the window only after the player has stopped.
        val returned = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (!isInPictureInPictureMode && !returned) finish()
    }

    private fun enterPictureInPicture() {
        if (!pictureInPicture.enter()) toast(R.string.player_pip_failed)
    }

    private fun openSubtitlePicker() {
        viewModel.onPickingSubtitle()
        pictureInPicture.isPaused = true
        try {
            // File managers rarely know the types of subtitles, so the content is checked instead.
            pickSubtitle.launch(arrayOf("*/*"))
        } catch (_: ActivityNotFoundException) {
            pictureInPicture.isPaused = false
            viewModel.onSubtitlePicked(null)
            toast(R.string.subtitle_no_picker)
        }
    }

    /** The small window has its own task, so another video would open next to it. */
    private fun closeSmallPlayer() {
        val other = smallPlayer?.get()?.takeIf { it !== this } ?: return
        other.viewModel.onReplaced()
        other.finish()
        smallPlayer = null
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun openFrom(intent: Intent) {
        val uri = intent.data
        val item = intent.getBundleExtra(EXTRA_ITEM)?.toPlayableItem()
        when {
            intent.action == Intent.ACTION_VIEW && uri != null -> viewModel.openExternal(uri)
            item != null -> viewModel.open(item)
            else -> finish()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun matchOrientation(aspectRatio: Float) {
        requestedOrientation = when {
            aspectRatio > 1f -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            aspectRatio < 1f -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    companion object {
        private const val EXTRA_ITEM = "item"

        /** The player that is in the small window right now. */
        private var smallPlayer: WeakReference<PlayerActivity>? = null

        fun intent(context: Context, item: PlayableItem): Intent =
            Intent(context, PlayerActivity::class.java).putExtra(EXTRA_ITEM, item.toBundle())
    }
}
