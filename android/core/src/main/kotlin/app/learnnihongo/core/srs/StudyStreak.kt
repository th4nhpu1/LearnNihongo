package app.learnnihongo.core.srs

import java.time.LocalDate

/**
 * Study days in a row. [days] counts back from today when today was studied, else from yesterday, so a
 * streak is not lost before the day is over. A missed day starts the count again from 0 and nothing more.
 */
data class StudyStreak(val days: Int, val studiedToday: Boolean) {
    companion object {
        /** [studied] are study days (starting at 04:00, as [StudyCalendar] counts them). */
        fun of(studied: Set<LocalDate>, today: LocalDate): StudyStreak {
            val studiedToday = today in studied
            var day = if (studiedToday) today else today.minusDays(1)
            var count = 0
            while (day in studied) {
                count++
                day = day.minusDays(1)
            }
            return StudyStreak(count, studiedToday)
        }
    }
}
