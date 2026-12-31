package my.id.arifzyn.matinee.core.playback

import javax.inject.Inject
import javax.inject.Singleton

/**
 * The list the user last picked a video from. It stays in memory because a long list does not fit
 * in an Intent. After the system closes the app, the player continues with the current video only.
 */
@Singleton
class PlayQueue @Inject constructor() {
    var items: List<PlayableItem> = emptyList()
}
