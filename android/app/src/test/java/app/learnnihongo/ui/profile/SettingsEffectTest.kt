package app.learnnihongo.ui.profile

import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.data.Settings
import app.learnnihongo.device.Speed
import app.learnnihongo.ui.ScreenAudio
import app.learnnihongo.ui.StudyFixture
import app.learnnihongo.ui.awaitReady
import app.learnnihongo.ui.words.WordsViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import app.learnnihongo.core.srs.StudyCalendar
import app.learnnihongo.data.db.RoomProgressRepository

/** The settings of S12 as the other screens see them. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class SettingsEffectTest {
    private val fixture = StudyFixture()
    private val lesson = fixture.content.lessons.first()

    @After
    fun close() = fixture.close()

    @Test
    fun aSessionHoldsAsManyCardsAsSetAndTheRestStayDue() = runBlocking {
        lesson.vocab.take(5).forEach { fixture.study.addToReview(it, ItemKind.WORD) }
        val later = RoomProgressRepository(
            fixture.db,
            StudyCalendar(Clock.fixed(Instant.parse("2026-03-12T12:00:00Z"), ZoneOffset.UTC), ZoneOffset.UTC),
        )
        var limit = 2
        later.sessionLimit = { limit }
        assertEquals(2, later.resumeOrStartReview().session!!.queue.size)
        limit = 4
        assertEquals(4, later.startReview().session!!.queue.size)
        assertEquals(5, later.review.first().dueCount)
    }

    @Test
    fun aButtonWithoutASpeedUsesTheSetOne() {
        val audio = ScreenAudio(fixture.speaker)
        audio.toggle("a", "はい")
        assertEquals(Speed.NORMAL, fixture.speaker.lastSpeed)
        audio.stop()
        fixture.speaker.preferredSpeed = Speed.SLOW
        audio.toggle("a", "はい")
        assertEquals(Speed.SLOW, fixture.speaker.lastSpeed)
    }

    @Test
    fun theWordListStartsWithTheReadingsAsSet() {
        fixture.settings.value = Settings(alwaysShowFurigana = true)
        val model = WordsViewModel(fixture.deps, lesson.id, false, SavedStateHandle())
        assertEquals(true, awaitReady(model.state).allReadings)
        model.setAllReadings(false)
        assertEquals(false, awaitReady(model.state) { !it.allReadings }.allReadings)
    }
}
