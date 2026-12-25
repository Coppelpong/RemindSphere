package org.umn.group03_remindsphere

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.umn.group03_remindsphere.navigation.AppNavHost
import org.umn.group03_remindsphere.ui.theme.Group03_RemindSphereTheme
import kotlin.time.Duration.Companion.milliseconds
import org.osmdroid.config.Configuration as OsmConfiguration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        OsmConfiguration.getInstance().userAgentValue = "org.umn.group03_remindsphere"

        var keepSplashOnScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
        lifecycleScope.launch {
            delay(2000.milliseconds)
            keepSplashOnScreen = false
        }

        // 4. Tampilkan UI
        setContent {
            Group03_RemindSphereTheme {
                AppNavHost()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun Group03_RemindSphereThemePreview() {
    Group03_RemindSphereTheme {
        AppNavHost()
    }
}