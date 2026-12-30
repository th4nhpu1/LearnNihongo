package app.learnnihongo.ui.exam

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.Routes
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

object ExamRoutes {
    /** S16, the "Phòng thi" tab. */
    const val ROOM = "exam"

    /** S17 and the break screens. */
    const val SESSION = "exam/session"

    /** S18. */
    const val RESULT = "exam/result/{attemptId}"
    fun result(attemptId: Long) = "exam/result/$attemptId"
}

/**
 * S16 to S18. [onTab] is called with the index in MainTabs of another tab.
 */
fun NavGraphBuilder.examScreens(container: AppContainer, nav: NavHostController, onTab: (Int) -> Unit) {
    fun toSession() = nav.navigate(ExamRoutes.SESSION) { launchSingleTop = true }

    /** The session screen, if any, leaves the back stack with the change. */
    fun toResult(id: Long) = nav.navigate(ExamRoutes.result(id)) {
        popUpTo(ExamRoutes.SESSION) { inclusive = true }
        launchSingleTop = true
    }
    composable(ExamRoutes.ROOM) { ExamRoomRoute(container, onTab, ::toSession, ::toResult) }
    composable(ExamRoutes.SESSION) { ExamSessionRoute(container, onLeave = { nav.popBackStack() }, onResult = ::toResult) }
    composable(ExamRoutes.RESULT) { entry ->
        val id = entry.arguments?.getString("attemptId")?.toLongOrNull() ?: -1
        ExamResultRoute(
            container,
            id,
            onClose = { nav.popBackStack() },
            onLesson = { nav.navigate(Routes.lesson(it)) },
        )
    }
}

/**
 * Put next to the NavHost: after a start of the app, goes straight back to a timed section that is still
 * running, or whose time ran out while away (UC18 clock rule). The rest of the app is not reached first.
 * [onResume] is called just before going back to it.
 */
@Composable
fun ExamResumeEffect(container: AppContainer, nav: NavHostController, onResume: () -> Unit = {}) {
    LaunchedEffect(Unit) {
        val session = container.examStore.session.first() ?: return@LaunchedEffect
        val current = nav.currentDestination?.route
        if (session.timed && session.current.startedAt != null && current != ExamRoutes.SESSION) {
            onResume()
            nav.navigate(ExamRoutes.ROOM) { launchSingleTop = true }
            // S16 applies the clock and moves on to the question or the result.
        }
    }
}

private fun installVoice(context: Context, container: AppContainer) {
    try {
        context.startActivity(container.speaker.installVoiceIntent())
    } catch (_: ActivityNotFoundException) {
        // A phone without a voice installer.
    }
}

@Composable
private fun ExamRoomRoute(container: AppContainer, onTab: (Int) -> Unit, onSession: () -> Unit, onResult: (Long) -> Unit) {
    val context = LocalContext.current
    val model: ExamRoomViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ExamRoomViewModel(container.exams, container.examStore, container.speaker, createSavedStateHandle())
            }
        },
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.resumed() }
    val event by model.events.collectAsStateWithLifecycle()
    LaunchedEffect(event) {
        when (val go = event ?: return@LaunchedEffect) {
            ExamEvent.Session -> onSession()
            is ExamEvent.Result -> onResult(go.attemptId)
            ExamEvent.Leave -> Unit
        }
        model.consumed()
    }
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Indigo) { ui ->
        ExamRoomScreen(
            ui,
            RoomActions(
                onTab = { if (it != 2) onTab(it) },
                onLevel = model::level,
                onSelect = model::select,
                onTimed = model::timed,
                onStart = model::start,
                onContinue = model::continueExam,
                onAbandon = model::abandon,
                onHistory = onResult,
                onDismiss = model::dismiss,
                onInstallVoice = { installVoice(context, container) },
            ),
        )
    }
}

@Composable
private fun ExamSessionRoute(container: AppContainer, onLeave: () -> Unit, onResult: (Long) -> Unit) {
    val context = LocalContext.current
    val model: ExamSessionViewModel = viewModel(
        factory = viewModelFactory {
            initializer { ExamSessionViewModel(container.exams, container.examStore, container.speaker) }
        },
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.resumed() }
    DisposableEffect(model) {
        onDispose { if ((context as? Activity)?.isChangingConfigurations != true) container.speaker.stop() }
    }
    // The volume keys do not report to the app, so look once a second.
    LaunchedEffect(model) {
        while (true) {
            delay(1_000)
            model.refreshVolume()
        }
    }
    val event by model.events.collectAsStateWithLifecycle()
    LaunchedEffect(event) {
        when (val go = event ?: return@LaunchedEffect) {
            ExamEvent.Leave -> onLeave()
            is ExamEvent.Result -> onResult(go.attemptId)
            ExamEvent.Session -> Unit
        }
        model.consumed()
    }
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Palette.White) { ui ->
        // Back never leaves a running section without asking (UC18 6b).
        BackHandler { if (ui.question != null) model.ask(SessionDialog.LEAVE) else onLeave() }
        ExamSessionScreen(
            ui,
            SessionActions(
                onClose = onLeave,
                onBegin = model::begin,
                onChoose = model::choose,
                onFlag = model::flag,
                onShow = model::show,
                onPlay = model::play,
                onAsk = model::ask,
                onDismiss = model::dismiss,
                onSubmit = model::submit,
                onAbandon = model::abandon,
                onLater = model::leave,
                onLeaveOut = model::leaveOutListening,
                onRetryVoice = model::retryVoice,
                onInstallVoice = { installVoice(context, container) },
            ),
        )
    }
}

@Composable
private fun ExamResultRoute(container: AppContainer, attemptId: Long, onClose: () -> Unit, onLesson: (String) -> Unit) {
    val model: ExamResultViewModel = viewModel(
        key = "exam-result/$attemptId",
        factory = viewModelFactory {
            initializer {
                ExamResultViewModel(
                    container.exams, container.examStore, container.content, container.study, container.speaker,
                    createSavedStateHandle(), attemptId,
                )
            }
        },
    )
    DisposableEffect(model) { onDispose { model.stop() } }
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Indigo) { ui ->
        ExamResultScreen(
            ui,
            ResultActions(
                onClose = onClose,
                onFilter = model::filter,
                onAddWord = model::addWord,
                onLesson = onLesson,
                onReplay = model::replay,
            ),
        )
    }
}
