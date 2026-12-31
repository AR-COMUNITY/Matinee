package my.id.arifzyn.matinee.library

import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.library.data.Video
import my.id.arifzyn.matinee.library.data.VideoDeleter
import my.id.arifzyn.matinee.player.PlayerActivity

class VideoActions(
    /** The IDs of the favorite videos. */
    val favorites: Set<Long> = emptySet(),
    /** Plays the video, with the list it is shown in as the queue. */
    val onPlay: (Video, List<Video>) -> Unit = { _, _ -> },
    val onShare: (Video) -> Unit = {},
    val onDetails: (Video) -> Unit = {},
    val onDelete: (Video) -> Unit = {},
    val onFavorite: (Video, Boolean) -> Unit = { _, _ -> },
)

/** Connects the row menu to the system, and shows the dialogs it needs. */
@Composable
fun rememberVideoActions(viewModel: VideoActionsViewModel = hiltViewModel()): VideoActions {
    val context = LocalContext.current
    val untitled = stringResource(R.string.library_untitled)
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var details by remember { mutableStateOf<Video?>(null) }
    var toDelete by remember { mutableStateOf<Video?>(null) }

    val systemDialog = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> viewModel.onAnswered(result.resultCode == Activity.RESULT_OK) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        viewModel::onAnswered,
    )

    LaunchedEffect(viewModel) {
        viewModel.deleteSteps.collect { step ->
            when (step) {
                is DeleteStep.ShowSystemDialog ->
                    systemDialog.launch(IntentSenderRequest.Builder(step.dialog).build())
                DeleteStep.AskPermission -> permission.launch(WRITE_EXTERNAL_STORAGE)
                DeleteStep.Failed ->
                    Toast.makeText(context, R.string.video_delete_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    details?.let { VideoDetailsDialog(video = it, onDismiss = { details = null }) }
    toDelete?.let { video ->
        DeleteDialog(
            video = video,
            onConfirm = {
                toDelete = null
                viewModel.delete(video)
            },
            onDismiss = { toDelete = null },
        )
    }

    return remember(viewModel, context, untitled, favorites) {
        VideoActions(
            favorites = favorites,
            onPlay = { video, list ->
                val item = viewModel.prepareToPlay(video, list, untitled)
                context.startActivity(PlayerActivity.intent(context, item))
            },
            onShare = { context.share(it) },
            onDetails = { details = it },
            onDelete = { if (VideoDeleter.systemConfirms) viewModel.delete(it) else toDelete = it },
            onFavorite = viewModel::setFavorite,
        )
    }
}

private fun Context.share(video: Video) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = video.mimeType
        putExtra(Intent.EXTRA_STREAM, video.uri)
        // The share sheet needs the clip to show a preview and to pass the read permission on.
        clipData = ClipData.newRawUri(null, video.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        // Only possible on devices without any share sheet.
    }
}
