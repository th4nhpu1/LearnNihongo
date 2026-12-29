package app.learnnihongo.ui.hanviet

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.Routes
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.theme.Palette

object HanVietRoutes {
    /** S11. "hanviet" opens it; with a pattern, that pattern is the open one (the link from S06). */
    const val HANVIET = "hanviet"
    const val PATTERN = "$HANVIET?pattern={pattern}"
    fun pattern(pattern: SoundPattern) = "$HANVIET?pattern=${Uri.encode(pattern.name)}"
}

/**
 * S11. Pass [bottomBar] when S11 is a tab; without it the screen has a back button. Opened at a pattern
 * (from S06) it is a look from that screen, so it has the back button and no tab bar either way.
 */
fun NavGraphBuilder.hanVietScreens(
    container: AppContainer,
    nav: NavHostController,
    bottomBar: (@Composable () -> Unit)? = null,
) {
    val pattern = navArgument("pattern") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    }
    composable(HanVietRoutes.PATTERN, listOf(pattern)) { entry ->
        val start = entry.arguments?.getString("pattern")
        val model: HanVietViewModel = viewModel(
            factory = viewModelFactory {
                initializer { HanVietViewModel(container.hanViet, createSavedStateHandle(), start) }
            },
        )
        val state by model.state.collectAsStateWithLifecycle()
        val bar = bottomBar.takeIf { start == null }
        StateScreen(state, Palette.GroundHanViet) { ui ->
            HanVietScreen(
                ui,
                HanVietActions(
                    onQuery = model::search,
                    onTab = model::tab,
                    onPattern = model::toggle,
                    onGuess = model::guess,
                    onReveal = model::reveal,
                    onOpen = { lessonId, id -> nav.navigate(Routes.word(lessonId, id)) },
                ),
                onBack = if (bar == null) ({ nav.popBackStack(); Unit }) else null,
                bottomBar = bar,
                showFirst = SoundPattern.entries.firstOrNull { it.name == start },
            )
        }
    }
}
