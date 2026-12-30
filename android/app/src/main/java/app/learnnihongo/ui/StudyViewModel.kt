package app.learnnihongo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LastOpened
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Everything S02 to S04 are drawn from. */
data class Progress(
    val saved: Map<String, LessonProgress>,
    val review: ReviewOverview,
    val unavailable: Set<LessonPart>,
    val lastOpened: LastOpened?,
)

/** Like [ContentViewModel], and also following what the phone cannot do and where the learner was. */
abstract class StudyViewModel<T>(container: AppContainer, map: (Content, Progress) -> T) : ViewModel() {
    val state: StateFlow<UiState<T>> =
        combine(
            container.content.changes.map { container.content.content() },
            combine(
                container.progress.lessons,
                container.progress.review,
                container.availability.unavailable,
                container.study.lastOpened,
                ::Progress,
            ),
        ) { content, progress ->
            content.fold(
                onSuccess = { UiState.Ready(map(it, progress)) },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}
