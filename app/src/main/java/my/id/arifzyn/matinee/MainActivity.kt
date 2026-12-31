package my.id.arifzyn.matinee

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import my.id.arifzyn.matinee.core.navigation.MatineeApp
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.download.data.DownloadRepository
import my.id.arifzyn.matinee.online.data.IncomingLink

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var incomingLink: IncomingLink

    @Inject lateinit var downloads: DownloadRepository

    private var showDownloads by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // The app is always dark, so system bar icons stay light in every system theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openFrom(intent)
        setContent {
            val sharedLink by incomingLink.url.collectAsStateWithLifecycle()
            MatineeTheme {
                MatineeApp(
                    sharedLink = sharedLink,
                    onSharedLinkTaken = incomingLink::taken,
                    showDownloads = showDownloads,
                    onDownloadsShown = { showDownloads = false },
                )
            }
        }
    }
    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { downloads.resumeUnfinished() }
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    private fun openFrom(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_DOWNLOADS, false)) showDownloads = true
    }

    companion object {
        private const val EXTRA_DOWNLOADS = "downloads"

        fun downloadsIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_DOWNLOADS, true)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
    }
}
