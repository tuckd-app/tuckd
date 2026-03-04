package app.tuckd

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import app.tuckd.navigation.NavGraph
import app.tuckd.ui.theme.TuckdTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TuckdTheme {
                TuckdApp(deepLinkIntent = intent)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
fun TuckdApp(deepLinkIntent: Intent? = null) {
    val navController = rememberNavController()
    NavGraph(
        navController = navController,
        deepLinkIntent = deepLinkIntent
    )
}
