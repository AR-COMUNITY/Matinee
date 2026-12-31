package my.id.arifzyn.matinee.library

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import my.id.arifzyn.matinee.history.data.toPlayableItem
import my.id.arifzyn.matinee.library.data.MediaAccessChecker
import my.id.arifzyn.matinee.player.PlayerActivity

@Composable
fun LibraryRoute(onOpenFolder: (String) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val videoActions = rememberVideoActions()
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onAccessAnswered(
            canAskAgain = activity
                ?.shouldShowRequestPermissionRationale(MediaAccessChecker.readPermission) == true,
        )
    }
    LifecycleStartEffect(viewModel) {
        viewModel.checkAccess()
        onStopOrDispose { }
    }

    LibraryScreen(
        uiState = uiState,
        query = viewModel.query,
        videoActions = videoActions,
        actions = LibraryActions(
            onAskAccess = { permissions.launch(MediaAccessChecker.permissionsToRequest) },
            onOpenSettings = {
                activity?.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", activity.packageName, null),
                    ),
                )
            },
            onRetry = viewModel::retry,
            onSort = viewModel::setSort,
            onOpenSearch = viewModel::openSearch,
            onCloseSearch = viewModel::closeSearch,
            onOpenFolder = onOpenFolder,
            onResume = { watched ->
                // A video from the list also gets the list as its queue.
                val list = (uiState.content as? LibraryContent.Ready)?.videos.orEmpty()
                val video = list.find { it.uri.toString() == watched.id }
                if (video != null) {
                    videoActions.onPlay(video, list)
                } else {
                    activity?.startActivity(PlayerActivity.intent(activity, watched.toPlayableItem()))
                }
            },
        ),
    )
}
