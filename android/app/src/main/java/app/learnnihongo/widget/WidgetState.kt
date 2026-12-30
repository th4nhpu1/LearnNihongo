package app.learnnihongo.widget

import app.learnnihongo.core.srs.StudyStreak
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.today.TodayState

/** What the review card on the widget shows. */
enum class WidgetCard {
    /** Cards are due: the cat peeks over the card, which shows the count. */
    DUE,

    /** Nothing due today: the cat sleeps on the pile. */
    ALL_DONE,

    /** No card was ever queued: the cat sleeps too. */
    NO_CARDS,
}

/** Everything the 2x2 home screen widget draws. Built from the same state as Hôm nay. */
data class WidgetState(
    val streak: Int,
    /** The flame burns once today was studied, and is out before that. */
    val studiedToday: Boolean,
    val card: WidgetCard,
    val dueCount: Int,
    /** Large text on the card. */
    val cardTitle: String,
    /** Small text under it. */
    val cardLine: String,
    /** The line under the pile, "Bài 3, học tiếp: Kanji". */
    val lessonLine: String,
) {
    /** What a screen reader says for the whole widget. */
    val description: String
        get() = buildString {
            append("Chuỗi $streak ngày học")
            if (!studiedToday) append(", hôm nay chưa học")
            append(". ")
            append(if (card == WidgetCard.DUE) "$dueCount thẻ cần ôn" else "$cardTitle, $cardLine")
            append(". ")
            append(lessonLine)
            append(".")
        }
}

fun widgetState(today: TodayState, streak: StudyStreak): WidgetState {
    val card = when {
        today.dueCount > 0 -> WidgetCard.DUE
        today.nextReview != null -> WidgetCard.ALL_DONE
        else -> WidgetCard.NO_CARDS
    }
    val (title, line) = when (card) {
        WidgetCard.DUE -> today.dueCount.toString() to "thẻ cần ôn"
        WidgetCard.ALL_DONE -> "Hết thẻ" to "Ôn tiếp: ${today.nextReview}"
        WidgetCard.NO_CARDS -> "Chưa có thẻ" to "Học bài để có thẻ ôn"
    }
    val lesson = "Bài ${today.lessonNumber}"
    val part = today.next?.skill?.label
    return WidgetState(
        streak = streak.days,
        studiedToday = streak.studiedToday,
        card = card,
        dueCount = today.dueCount,
        cardTitle = title,
        cardLine = line,
        lessonLine = if (part != null) "$lesson, học tiếp: $part" else "$lesson đã xong",
    )
}
