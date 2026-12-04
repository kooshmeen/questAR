package ro.kooshmeen.questar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ro.kooshmeen.questar.ui.navigation.AppNavGraph
import ro.kooshmeen.questar.ui.theme.TreasureHuntTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TreasureHuntTheme {
                AppNavGraph()
            }
        }
    }
}
