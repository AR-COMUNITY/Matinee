package my.id.arifzyn.matinee.online

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.EmptyState
import my.id.arifzyn.matinee.core.components.ScreenTitle

@Composable
fun OnlineScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        ScreenTitle(text = stringResource(R.string.nav_online))
        EmptyState(
            icon = R.drawable.ic_link,
            title = stringResource(R.string.online_empty_title),
            message = stringResource(R.string.online_empty_message),
            modifier = Modifier.weight(1f),
        )
    }
}
