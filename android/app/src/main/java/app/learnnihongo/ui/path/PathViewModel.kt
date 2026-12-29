package app.learnnihongo.ui.path

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.data.UpcomingLesson
import app.learnnihongo.data.UpcomingLessons
import app.learnnihongo.data.currentLesson
import app.learnnihongo.data.overview
import app.learnnihongo.ui.StudyViewModel

data class PathState(
    val lessons: List<LessonOverview>,
    val currentId: String,
    val upcoming: List<UpcomingLesson>,
)

fun pathState(
    content: Content,
    saved: Map<String, LessonProgress>,
    unavailable: Set<LessonPart> = emptySet(),
): PathState {
    val lessons = content.lessons.sortedBy { it.number }.map { overview(it, saved, unavailable) }
    val numbers = lessons.map { it.lesson.number }.toSet()
    return PathState(
        lessons = lessons,
        currentId = currentLesson(content.lessons, saved, unavailable).lesson.id,
        upcoming = UpcomingLessons.filterNot { it.number in numbers },
    )
}

class PathViewModel(container: AppContainer) :
    StudyViewModel<PathState>(container, { content, p -> pathState(content, p.saved, p.unavailable) })
