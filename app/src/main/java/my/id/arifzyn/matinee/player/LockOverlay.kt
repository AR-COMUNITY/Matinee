package my.id.arifzyn.matinee.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import my.id.arifzyn.matinee.R
import my.id.arifzyn.matinee.core.components.SecondaryButton

/** Catches every touch. A tap, or back, shows the one button that ends the lock. */
@Composable
internal fun LockOverlay(onUnlock: () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    var taps by remember { mutableIntStateOf(0) }
    val timeout = LocalAccessibilityManager.current.hideDelay()
    fun show() {
        visible = true
        taps++
    }

    BackHandler(onBack = ::show)
    LaunchedEffect(taps) {
        delay(timeout)
        visible = false
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.player_show_unlock),
                onClick = ::show,
            ),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(ControlsFade),
            exit = fadeOut(ControlsFade),
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 28.dp),
        ) {
            SecondaryButton(text = stringResource(R.string.player_unlock), onClick = onUnlock)
        }
    }
}
