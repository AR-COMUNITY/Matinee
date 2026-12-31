package my.id.arifzyn.matinee

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import my.id.arifzyn.matinee.core.navigation.MatineeApp
import my.id.arifzyn.matinee.core.theme.MatineeTheme
import my.id.arifzyn.matinee.online.data.IncomingLink

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var incomingLink: IncomingLink

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // The app is always dark, so system bar icons stay light in every system theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val sharedLink by incomingLink.url.collectAsStateWithLifecycle()
            MatineeTheme {
                MatineeApp(sharedLink = sharedLink, onSharedLinkTaken = incomingLink::taken)
            }
        }
    }
}
