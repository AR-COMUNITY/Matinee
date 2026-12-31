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
import my.id.arifzyn.matinee.library.data.MediaAccessChecker

@Composable
fun LibraryRoute(onOpenFolder: (String) -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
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
        videoActions = rememberVideoActions(),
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
        ),
    )
}
