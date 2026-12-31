package my.id.arifzyn.matinee.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.ScreenTitle

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        ScreenTitle(text = stringResource(R.string.nav_video))
        EmptyState(
            icon = R.drawable.ic_square_play,
            title = stringResource(R.string.library_empty_title),
            message = stringResource(R.string.library_empty_message),
            modifier = Modifier.weight(1f),
        )
    }
}
