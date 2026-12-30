package app.learnnihongo.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.learnnihongo.ui.exam.ExamRoutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class TabsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController

    private fun start() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = Routes.TODAY) { TabRoutes.forEach { route -> composable(route) { Text(route) } } }
        }
        compose.waitForIdle()
    }

    private fun after(action: NavHostController.() -> Unit): String? {
        compose.runOnUiThread { nav.action() }
        compose.waitForIdle()
        return nav.currentDestination?.route
    }

    /** The return to a running exam opens Phòng thi without going through the tabs. */
    @Test
    fun `today opens from a tab that was not opened through the tabs`() {
        start()
        after { navigate(ExamRoutes.ROOM) }

        assertEquals(Routes.TODAY, after { openTab(0) })
        assertEquals(TabRoutes[1], after { openTab(1) })
        assertEquals(Routes.TODAY, after { openTab(0) })
    }

    @Test
    fun `tabs share one entry above today`() {
        start()
        after { openTab(2) }
        after { openTab(3) }

        assertEquals(Routes.TODAY, after { popBackStack() })
        assertEquals(TabRoutes[4], after { openTab(4) })
        assertEquals(Routes.TODAY, after { openTab(0) })
    }
}
