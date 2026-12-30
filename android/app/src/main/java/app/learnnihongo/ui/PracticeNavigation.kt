package app.learnnihongo.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.listening.ListeningRoute
import app.learnnihongo.ui.reading.ReadingRoute
import app.learnnihongo.ui.review.ReviewRoute
import app.learnnihongo.ui.speak.SpeakRoute
import app.learnnihongo.ui.write.WriteRoute

/** S07, S08, S10, S13 and S14. */
fun NavGraphBuilder.practiceScreens(container: AppContainer, nav: NavHostController) {
    fun close() {
        nav.popBackStack()
    }
    // S06 takes a word or kanji id and finds the item's lesson itself.
    fun detail(lessonId: String): (String, String) -> Unit = { _, id -> nav.navigate(Routes.word(lessonId, id)) }
    fun setup(lessonId: String): () -> Unit = { nav.navigate(Routes.setup(lessonId)) }

    composable(Routes.REVIEW) { entry ->
        val lessonId = entry.arguments?.getString("lessonId").orEmpty()
        ReviewRoute(
            container,
            lessonId,
            onClose = ::close,
            onDetail = detail(lessonId),
            // Back from the next part returns to Hôm nay, not to the finished review.
            onPart = { part, lessonId ->
                nav.popBackStack()
                nav.navigate(Routes.part(part, lessonId))
            },
        )
    }
    val char = navArgument("char") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    }
    composable(Routes.WRITE, listOf(char)) { entry ->
        WriteRoute(
            container,
            entry.arguments?.getString("lessonId").orEmpty(),
            entry.arguments?.getString("char"),
            onClose = ::close,
        )
    }
    composable(Routes.SPEAKING) { entry ->
        val lessonId = entry.arguments?.getString("lessonId").orEmpty()
        SpeakRoute(container, lessonId, onClose = ::close, onSetup = setup(lessonId))
    }
    composable(Routes.READING) { entry ->
        val lessonId = entry.arguments?.getString("lessonId").orEmpty()
        ReadingRoute(container, lessonId, onClose = ::close, onDetail = detail(lessonId))
    }
    composable(Routes.LISTENING) { entry ->
        val lessonId = entry.arguments?.getString("lessonId").orEmpty()
        ListeningRoute(container, lessonId, onClose = ::close, onDetail = detail(lessonId), onSetup = setup(lessonId))
    }
}
