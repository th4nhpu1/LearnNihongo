package app.learnnihongo.ui.today

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.overview
import app.learnnihongo.data.currentLesson
import app.learnnihongo.ui.StudyViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class TodayState(
    val dueCount: Int,
    /** "ngày mai" or a date; null when no card is scheduled. */
    val nextReview: String?,
    val lessonId: String,
    val lessonTitle: String,
    val done: Int,
    val total: Int,
    val next: LessonPart?,
    /** The unfinished part that was last open, which "Học tiếp" goes straight into (UC03 5b). */
    val resume: LessonPart? = null,
    /** The number of the lesson that "Học tiếp" opens. */
    val lessonNumber: Int = 0,
)

fun todayState(
    content: Content,
    saved: Map<String, LessonProgress>,
    review: ReviewOverview,
    today: LocalDate,
    unavailable: Set<LessonPart> = emptySet(),
    lastOpened: LastOpened? = null,
): TodayState {
    val left = lastOpened?.part?.let { part ->
        content.lesson(lastOpened.lessonId)
            ?.let { overview(it, saved, unavailable) }
            ?.takeIf { part in it.shape.counted && !it.completed && !it.isDone(part) }
    }
    val current = left ?: currentLesson(content.lessons, saved, unavailable)
    val resume = lastOpened?.part?.takeIf { left != null }
    val nextReview = review.nextDue?.let {
        if (it == today.plusDays(1)) "ngày mai" else it.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }
    return TodayState(
        dueCount = review.dueCount,
        nextReview = nextReview,
        lessonId = current.lesson.id,
        lessonTitle = "Bài ${current.lesson.number}: ${current.lesson.title}",
        done = current.done,
        total = current.total,
        next = resume ?: current.next,
        resume = resume,
        lessonNumber = current.lesson.number,
    )
}

class TodayViewModel(container: AppContainer) : StudyViewModel<TodayState>(
    container,
    { content, p ->
        todayState(content, p.saved, p.review, container.calendar.today(), p.unavailable, p.lastOpened)
    },
)
