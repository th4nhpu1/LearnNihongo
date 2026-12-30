package app.learnnihongo.ui.setup

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.kana.KanaRoutes
import app.learnnihongo.ui.kana.kanaScreens
import app.learnnihongo.ui.profile.RestoreFromBackup
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.device.Recognizer
import app.learnnihongo.device.Speaker
import app.learnnihongo.ui.theme.Palette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** What S01 needs from [AppContainer]. */
class SetupDeps(
    val speaker: Speaker,
    val content: ContentRepository,
    val newRecognizer: () -> Recognizer,
    val done: Flow<Boolean>,
    val setDone: suspend () -> Unit,
)

fun AppContainer.setupDeps() = SetupDeps(
    speaker,
    content,
    ::newRecognizer,
    kotlinx.coroutines.flow.flow { settings.settings.collect { emit(it.setupDone) } },
) { settings.setSetupDone(true) }

@Composable
fun SetupRoute(
    deps: SetupDeps,
    first: Boolean,
    onDone: () -> Unit,
    onKana: () -> Unit = {},
    restore: @Composable () -> Unit = {},
) {
    val model: SetupViewModel = viewModel(
        key = "setup",
        factory = viewModelFactory {
            initializer { SetupViewModel(deps.speaker, deps.newRecognizer(), deps.content, first) }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var installFailed by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.check() }
    DisposableEffect(model) { onDispose { model.leave() } }
    SetupScreen(
        state,
        SetupActions(
            onDone = onDone,
            onTest = model::test,
            onRetryVoice = model::check,
            onInstallVoice = {
                try {
                    context.startActivity(model.installVoiceIntent())
                } catch (_: ActivityNotFoundException) {
                    installFailed = true
                }
            },
            onDownload = model::download,
            onKana = onKana,
        ),
        installFailed,
        restore,
    )
}

/** S01 before the app's own graph exists, with the kana refresher one step away (UC01 step 4). */
@Composable
fun FirstRun(container: AppContainer, deps: SetupDeps, onDone: () -> Unit) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = FIRST_SETUP) {
        composable(FIRST_SETUP) {
            SetupRoute(
                deps,
                first = true,
                onDone = onDone,
                onKana = { nav.navigate(KanaRoutes.KANA) },
                restore = { RestoreFromBackup(container) },
            )
        }
        kanaScreens(container, nav)
    }
}

private const val FIRST_SETUP = "first-setup"

/** Shows [firstRun] until S01 has been finished once, then [content]. */
@Composable
fun SetupGate(
    deps: SetupDeps,
    firstRun: @Composable (done: () -> Unit) -> Unit = { done -> SetupRoute(deps, first = true, onDone = done) },
    content: @Composable () -> Unit,
) {
    val done by remember(deps) { deps.done }.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    when (done) {
        null -> Box(Modifier.fillMaxSize().background(Palette.GroundToday))
        true -> content()
        false -> firstRun { scope.launch { deps.setDone() } }
    }
}
