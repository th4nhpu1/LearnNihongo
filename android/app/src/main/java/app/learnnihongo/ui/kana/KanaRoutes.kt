package app.learnnihongo.ui.kana

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.learnnihongo.data.AppContainer

object KanaRoutes {
    /** The kana refresher, opened from S01 or S03. */
    const val KANA = "kana"
}

fun NavGraphBuilder.kanaScreens(container: AppContainer, nav: NavHostController) {
    composable(KanaRoutes.KANA) {
        val model: KanaViewModel = viewModel(
            factory = viewModelFactory {
                initializer { KanaViewModel(container.speaker, createSavedStateHandle(), container.sfx) }
            },
        )
        val state by model.state.collectAsStateWithLifecycle()
        DisposableEffect(Unit) { onDispose { model.stopAudio() } }
        KanaScreen(
            state,
            KanaActions(
                onClose = { nav.popBackStack() },
                onScript = model::script,
                onGroup = model::toggle,
                onDirection = model::direction,
                onStart = model::start,
                onPick = model::pick,
                onCheck = model::check,
                onNext = model::next,
                onPlay = model::play,
                onRetry = model::retryMissed,
                onRestart = model::restart,
                onChoose = model::choose,
            ),
        )
    }
}
