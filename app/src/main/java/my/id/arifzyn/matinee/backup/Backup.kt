package my.id.arifzyn.matinee.backup

import android.content.ActivityNotFoundException
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.library.data.MediaAccessChecker

/** What the settings screen can start. */
@Immutable
class BackupStarter(val onBackup: () -> Unit, val onRestore: () -> Unit)

/** Shows the dialogs, and connects them to Android's file picker and permission question. */
@Composable
fun rememberBackup(viewModel: BackupViewModel): BackupStarter {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val fileName = stringResource(R.string.backup_file_name, LocalDate.now().toString())
    val create = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
        viewModel::save,
    )
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), viewModel::open)
    val askAccess = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onAccessAnswered()
    }

    BackupDialogs(
        uiState = uiState,
        actions = BackupActions(
            onPassword = { password ->
                viewModel.setPassword(password)
                create.launchOr(fileName, viewModel::pickerMissing)
            },
            onUnlock = viewModel::unlock,
            onRestore = { needsAccess ->
                if (needsAccess) askAccess.launch(MediaAccessChecker.permissionsToRequest) else viewModel.restore()
            },
            onClose = viewModel::close,
        ),
    )
    return BackupStarter(
        onBackup = viewModel::startBackup,
        // Some storage apps do not know the type of the file, so every file can be picked.
        onRestore = { pick.launchOr(arrayOf("*/*"), viewModel::pickerMissing) },
    )
}

private fun <I> ManagedActivityResultLauncher<I, *>.launchOr(input: I, onMissing: () -> Unit) = try {
    launch(input)
} catch (_: ActivityNotFoundException) {
    onMissing()
}
