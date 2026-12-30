package app.learnnihongo.core.srs

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyStreakTest {
    private val today = LocalDate.parse("2026-12-30")

    private fun days(vararg back: Long) = back.map { today.minusDays(it) }.toSet()

    @Test
    fun nothingStudied() = assertEquals(StudyStreak(0, false), StudyStreak.of(emptySet(), today))

    @Test
    fun countsBackFromToday() = assertEquals(StudyStreak(3, true), StudyStreak.of(days(0, 1, 2), today))

    @Test
    fun todayNotStudiedYetKeepsYesterdaysStreak() =
        assertEquals(StudyStreak(2, false), StudyStreak.of(days(1, 2), today))

    @Test
    fun aMissedDayStartsAgain() {
        assertEquals(StudyStreak(1, true), StudyStreak.of(days(0, 2, 3, 4), today))
        assertEquals(StudyStreak(0, false), StudyStreak.of(days(2, 3, 4), today))
    }

    @Test
    fun laterDaysAreIgnored() =
        assertEquals(StudyStreak(1, true), StudyStreak.of(days(0) + today.plusDays(1), today))

    @Test
    fun crossesMonthsAndYears() {
        val newYear = LocalDate.parse("2027-01-01")
        val studied = (0L..40L).map { newYear.minusDays(it) }.toSet()
        assertEquals(StudyStreak(41, true), StudyStreak.of(studied, newYear))
    }
}
