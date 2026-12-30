package app.learnnihongo.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.hanviet.hanVietScreens
import app.learnnihongo.ui.kana.KanaRoutes
import app.learnnihongo.ui.kana.kanaScreens
import app.learnnihongo.ui.exam.ExamResumeEffect
import app.learnnihongo.ui.exam.examScreens
import app.learnnihongo.ui.lesson.LessonScreen
import app.learnnihongo.ui.lesson.LessonViewModel
import app.learnnihongo.ui.lessonimport.ImportRoute
import app.learnnihongo.ui.path.PathScreen
import app.learnnihongo.ui.path.PathViewModel
import app.learnnihongo.ui.profile.RestoreFromBackup
import app.learnnihongo.ui.profile.profileScreens
import app.learnnihongo.ui.setup.setupDeps
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.today.TodayScreen
import app.learnnihongo.ui.today.TodayViewModel
import app.learnnihongo.widget.WidgetTarget
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun AppNavigation(
    container: AppContainer,
    nav: NavHostController = rememberNavController(),
    /** Set by a tap on the home screen widget; Hôm nay opens it once and clears it. */
    opened: MutableStateFlow<WidgetTarget?>? = null,
) {
    val reduced = LocalReducedMotion.current
    val enter: EnterTransition =
        if (reduced) EnterTransition.None else fadeIn(tween(Motion.SELECTION, easing = Motion.Ease))
    val exit: ExitTransition =
        if (reduced) ExitTransition.None else fadeOut(tween(Motion.SELECTION, easing = Motion.Ease))

    fun openTab(index: Int) = nav.openTab(index)

    NavHost(
        nav,
        startDestination = Routes.TODAY,
        enterTransition = { enter },
        exitTransition = { exit },
        popEnterTransition = { enter },
        popExitTransition = { exit },
    ) {
        composable(Routes.TODAY) {
            val model: TodayViewModel = viewModel(factory = viewModelFactory { initializer { TodayViewModel(container) } })
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Palette.GroundToday) { data ->
                val review: () -> Unit = { nav.navigate(Routes.review(data.lessonId)) }
                val continueLesson: () -> Unit = {
                    nav.navigate(Routes.lesson(data.lessonId))
                    // UC03 5b: straight back into the part that was left, with S04 behind it.
                    data.resume?.let { nav.navigate(Routes.part(it, data.lessonId)) }
                }
                val target = opened?.collectAsStateWithLifecycle()?.value
                LaunchedEffect(target) {
                    when (target) {
                        WidgetTarget.REVIEW -> if (data.dueCount > 0) review()
                        WidgetTarget.LESSON -> continueLesson()
                        WidgetTarget.TODAY, null -> Unit
                    }
                    if (target != null) opened?.value = null
                }
                TodayScreen(
                    data,
                    onReview = review,
                    onContinue = continueLesson,
                    onTab = { if (it != 0) openTab(it) },
                )
            }
        }
        composable(Routes.PATH) {
            val model: PathViewModel = viewModel(factory = viewModelFactory { initializer { PathViewModel(container) } })
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Palette.GroundPath) { data ->
                PathScreen(
                    data,
                    onLesson = { nav.navigate(Routes.lesson(it)) },
                    onTab = { if (it != 1) openTab(it) },
                    onSources = { nav.navigate(Routes.SOURCES) },
                    onImport = { nav.navigate(Routes.IMPORT) },
                    onKana = { nav.navigate(KanaRoutes.KANA) },
                )
            }
        }
        composable(Routes.IMPORT) { ImportRoute(container.lessons, onClose = { nav.popBackStack() }) }
        composable(Routes.LESSON) { entry ->
            val lessonId = entry.arguments?.getString("lessonId").orEmpty()
            val model: LessonViewModel =
                viewModel(factory = viewModelFactory { initializer { LessonViewModel(container, lessonId) } })
            val state by model.state.collectAsStateWithLifecycle()
            StateScreen(state, Palette.GroundPath) { data ->
                if (data != null) {
                    LessonScreen(
                        data,
                        onBack = { nav.popBackStack() },
                        onPart = { nav.navigate(Routes.part(it, lessonId)) },
                    )
                }
            }
        }
        learnScreens(container.studyDeps(), container.setupDeps(), nav) { RestoreFromBackup(container) }
        practiceScreens(container, nav)
        examScreens(container, nav, ::openTab)
        hanVietScreens(container, nav, bottomBar = { TabBar(MainTabs, 3, { if (it != 3) openTab(it) }) })
        kanaScreens(container, nav)
        profileScreens(container, nav, ::openTab)
    }
    // A running exam comes first: what the widget asked for is dropped, not opened on a later visit to Hôm nay.
    ExamResumeEffect(container, nav, onResume = { opened?.value = null })
}
