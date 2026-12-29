package app.learnnihongo.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.learnnihongo.ui.theme.LearnNihongoTheme

/** The new screens on a navigation graph of their own, above an empty start page. */
@Composable
fun StudyHarness(fixture: StudyFixture, start: String, nav: NavHostController = rememberNavController()) {
    LearnNihongoTheme(reducedMotion = true) {
        NavHost(nav, startDestination = "home") {
            composable("home") { Text("home") }
            composable(Routes.WRITE) { Text("write " + it.arguments?.getString("char")) }
            studyScreens(fixture.deps, fixture.setup, nav)
        }
        LaunchedEffect(Unit) { nav.navigate(start) }
    }
}
