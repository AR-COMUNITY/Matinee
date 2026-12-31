package my.id.arifzyn.matinee.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import my.id.arifzyn.matinee.R

enum class TopLevelDestination(
    val route: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    Video("video", R.string.nav_video, R.drawable.ic_square_play),
    Online("online", R.string.nav_online, R.drawable.ic_link),
    Settings("settings", R.string.nav_settings, R.drawable.ic_settings_2),
}
