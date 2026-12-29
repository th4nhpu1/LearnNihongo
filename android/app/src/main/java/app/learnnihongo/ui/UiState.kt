package app.learnnihongo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.data.AppContainer
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.ui.components.WarningNotice
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    /** The bundled content could not be read. */
    data class Failed(val message: String) : UiState<Nothing>

    data class Ready<T>(val data: T) : UiState<T>
}

/** A view model whose state is [map] of the content and the saved progress. */
abstract class ContentViewModel<T>(
    container: AppContainer,
    map: (Content, Map<String, LessonProgress>, ReviewOverview) -> T,
) : ViewModel() {
    val state: StateFlow<UiState<T>> =
        combine(
            container.content.changes.map { container.content.content() },
            container.progress.lessons,
            container.progress.review,
        ) { content, lessons, review ->
            content.fold(
                onSuccess = { UiState.Ready(map(it, lessons, review)) },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}

/** Shows [content] once the state is ready; an empty ground while loading, a notice if loading failed. */
@Composable
fun <T> StateScreen(state: UiState<T>, ground: Color, content: @Composable (T) -> Unit) {
    if (state is UiState.Ready) {
        content(state.data)
        return
    }
    Box(Modifier.fillMaxSize().background(ground).safeDrawingPadding().padding(20.dp), Alignment.Center) {
        if (state is UiState.Failed) WarningNotice("Không đọc được nội dung bài học.\n${state.message}")
    }
}
