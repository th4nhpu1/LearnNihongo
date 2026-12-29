package app.learnnihongo.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.listening.ListeningRoute
import app.learnnihongo.ui.placeholder.DetailPlaceholder
import app.learnnihongo.ui.reading.ReadingRoute
import app.learnnihongo.ui.review.ReviewRoute
import app.learnnihongo.ui.speak.SpeakRoute
import app.learnnihongo.ui.write.WriteRoute

/** The entries of [Placeholder] that are built: S07, S08, S10, S13, S14. */
val StudyPlaceholders = setOf(
    Placeholder.REVIEW,
    Placeholder.WRITING,
    Placeholder.SPEAKING,
    Placeholder.READING,
    Placeholder.LISTENING,
)

fun NavGraphBuilder.studyScreens(container: AppContainer, nav: NavHostController) {
    fun close() {
        nav.popBackStack()
    }
    fun detail(kind: String, id: String) = nav.navigate(Routes.detail(kind, id))

    composable("${Placeholder.REVIEW.route}/{lessonId}") { entry ->
        ReviewRoute(
            container,
            entry.arguments?.getString("lessonId").orEmpty(),
            onClose = ::close,
            onDetail = ::detail,
            // Back from the next part returns to Hôm nay, not to the finished review.
            onPart = { part, lessonId ->
                nav.popBackStack()
                nav.navigate(Routes.part(part, lessonId))
            },
        )
    }
    composable(Routes.WRITE) { entry ->
        WriteRoute(
            container,
            entry.arguments?.getString("lessonId").orEmpty(),
            entry.arguments?.getString("char"),
            onClose = ::close,
        )
    }
    composable("${Placeholder.SPEAKING.route}/{lessonId}") { entry ->
        SpeakRoute(container, entry.arguments?.getString("lessonId").orEmpty(), onClose = ::close)
    }
    composable("${Placeholder.READING.route}/{lessonId}") { entry ->
        ReadingRoute(container, entry.arguments?.getString("lessonId").orEmpty(), onClose = ::close, onDetail = ::detail)
    }
    composable("${Placeholder.LISTENING.route}/{lessonId}") { entry ->
        ListeningRoute(container, entry.arguments?.getString("lessonId").orEmpty(), onClose = ::close, onDetail = ::detail)
    }
    // S06 replaces this entry.
    composable(Routes.DETAIL) { DetailPlaceholder(onClose = ::close) }
}
