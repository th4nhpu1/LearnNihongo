package app.learnnihongo.ui.today

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.currentLesson
import app.learnnihongo.ui.ContentViewModel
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
)

fun todayState(content: Content, saved: Map<String, LessonProgress>, review: ReviewOverview, today: LocalDate): TodayState {
    val current = currentLesson(content.lessons, saved)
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
        next = current.next,
    )
}

class TodayViewModel(container: AppContainer) : ContentViewModel<TodayState>(
    container,
    { content, saved, review -> todayState(content, saved, review, container.calendar.today()) },
)
