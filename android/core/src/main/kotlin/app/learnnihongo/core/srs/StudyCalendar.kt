package app.learnnihongo.core.srs

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** UC09: a study day starts at 04:00 local time. */
class StudyCalendar(private val clock: Clock, private val zone: () -> ZoneId) {
    constructor(clock: Clock, zone: ZoneId) : this(clock, { zone })

    // Wall-clock subtraction, not instant subtraction: on a daylight saving night the day must still turn at 04:00.
    // The zone is asked every time because the phone can change zone while the app is alive.
    fun today(): LocalDate =
        clock.instant().atZone(zone()).toLocalDateTime().minusHours(DAY_START_HOUR).toLocalDate()

    companion object {
        const val DAY_START_HOUR = 4L
    }
}
