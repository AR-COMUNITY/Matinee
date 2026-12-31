package my.id.arifzyn.matinee.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerActivityTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun isOfferedForVideoFiles() {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse("content://files/1"), "video/x-matroska")
            .setPackage(context.packageName)

        val match = context.packageManager.resolveActivity(intent, 0)

        assertEquals(PlayerActivity::class.java.name, match?.activityInfo?.name)
    }

    @Test
    fun closesWhenThereIsNothingToPlay() {
        val activity = Robolectric.buildActivity(PlayerActivity::class.java, Intent()).setup().get()

        assertTrue(activity.isFinishing)
    }
}
