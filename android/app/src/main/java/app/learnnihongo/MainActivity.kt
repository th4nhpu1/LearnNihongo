package app.learnnihongo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.learnnihongo.ui.AppNavigation
import app.learnnihongo.ui.setup.FirstRun
import app.learnnihongo.ui.setup.SetupGate
import app.learnnihongo.ui.setup.setupDeps
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.widget.WidgetTarget
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    /** The screen a tap on the home screen widget asked for, until Hôm nay has opened it. */
    private val opened = MutableStateFlow<WidgetTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every ground so far is light, so the system bars keep dark icons.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val container = (application as LearnNihongoApp).container
        val setup = container.setupDeps()
        // Only on a fresh start: after a rotation the screen asked for is already open.
        if (savedInstanceState == null) opened.value = WidgetTarget.from(intent)
        setContent {
            LearnNihongoTheme {
                SetupGate(setup, firstRun = { done -> FirstRun(container, setup, done) }) {
                    AppNavigation(container, opened = opened)
                }
            }
        }
    }
}
