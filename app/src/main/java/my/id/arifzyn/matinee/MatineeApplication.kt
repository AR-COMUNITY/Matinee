package my.id.arifzyn.matinee

import android.app.Application
import androidx.annotation.OptIn
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MatineeApplication : Application() {

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        // Media3 can put stream URLs in its messages, and those may contain tokens.
        Log.setLogLevel(Log.LOG_LEVEL_OFF)
    }
}
