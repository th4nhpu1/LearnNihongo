package app.learnnihongo.ui.exam

import app.learnnihongo.core.exam.ReviewFilter
import app.learnnihongo.core.exam.SectionKind
import app.learnnihongo.device.Playback
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.study.settle
import app.learnnihongo.ui.study.until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ExamViewModelTest {
    private val world = ExamWorld()

    @After
    fun close() = world.close()

    @Test
    fun aFullExamWithoutAVoiceAsksFirstAndLeavesListeningOut() {
        world.speaker.voice.value = VoiceState.NO_VOICE
        val room = world.room()
        room.state.await { it.selected != null }
        room.start("n5-1", SectionKind.LISTENING)
        settle()
        assertNull(world.session())
        room.start("n5-1", null)
        val dialog = room.state.await { it.dialog != null }.dialog as RoomDialog.NoVoice
        assertNull(world.session())
        room.start("n5-1", null, dialog)
        assertEquals(ExamEvent.Session, room.events.next())
        assertTrue(world.session()!!.sections.last().leftOut)
    }

    @Test
    fun aSecondStartAsksBeforeItReplacesTheOpenExam() {
        val room = world.room()
        room.state.await { it.selected != null }
        room.start("n5-1", null)
        room.events.next()
        room.consumed()
        room.start("n5-1", SectionKind.VOCAB)
        val dialog = room.state.await { it.dialog != null }.dialog as RoomDialog.Replace
        assertNull(world.session()!!.single)
        room.start("n5-1", SectionKind.VOCAB, dialog)
        room.events.next()
        assertEquals(SectionKind.VOCAB, world.session()!!.single)
        assertTrue(world.session()!!.repeat)
    }

    @Test
    fun openingTheRoomReturnsToATimedSectionAndClosesOneThatRanOut() {
        world.read { world.store.start(world.n5, SectionKind.VOCAB, timed = true, voice = true, begin = true) }
        val room = world.room()
        room.resumed()
        assertEquals(ExamEvent.Session, room.events.next())
        room.consumed()
        world.millis = 21 * 60_000
        room.resumed()
        assertTrue(room.events.next() is ExamEvent.Result)
        assertNull(world.session())
    }

    @Test
    fun answersFlagsAndSubmittingThroughTheScreens() {
        world.read { world.store.start(world.n5, null, timed = true, voice = true, begin = true) }
        val model = world.sessionModel()
        assertEquals(1, model.question().number)
        model.choose(2)
        model.question { it.chosen == 2 }
        model.flag()
        model.question { it.flagged }
        model.show(3)
        model.question { it.number == 3 }
        model.ask(SessionDialog.SUBMIT)
        assertEquals(20, model.question().blank)
        model.submit()
        val pause = model.ui("break") { it.pause != null }.pause!!
        assertEquals(2, pause.number)
        assertEquals(SectionKind.GRAMMAR, pause.section)
    }

    @Test
    fun timeRunningOutOnScreenShowsTheNoticeThenTheResult() {
        world.read { world.store.start(world.n5, SectionKind.VOCAB, timed = true, voice = true, begin = true) }
        val model = world.sessionModel()
        model.question()
        world.millis = 20 * 60_000
        model.tick()
        val ui = model.ui("time up") { it.dialog == SessionDialog.TIME_UP && it.over }
        assertTrue(ui.question != null)
        assertNull(model.events.value)
        model.dismiss()
        assertTrue(model.events.next() is ExamEvent.Result)
    }

    @Test
    fun eachListeningItemPlaysOnceAndAgainOnlyAfterAnInterruption() {
        world.read { world.store.start(world.n5, SectionKind.LISTENING, timed = true, voice = true, begin = true) }
        val model = world.sessionModel()
        model.question()
        model.play()
        model.question("playing") { it.audio!!.phase == AudioPhase.PLAYING }
        world.speaker.playback.value = Playback()
        model.question("heard") { it.audio!!.phase == AudioPhase.HEARD }
        val spoken = world.speaker.spoken.size
        model.play()
        settle()
        assertEquals(spoken, world.speaker.spoken.size)

        model.show(2)
        model.question { it.number == 2 }
        model.play()
        model.question("playing") { it.audio!!.phase == AudioPhase.PLAYING }
        world.speaker.interrupt()
        model.question("interrupted") { it.audio!!.phase == AudioPhase.AGAIN }
        model.play()
        model.question("playing again") { it.audio!!.phase == AudioPhase.PLAYING }
        world.speaker.playback.value = Playback()
        model.question("heard twice") { it.audio!!.phase == AudioPhase.HEARD }

        model.show(3)
        model.question { it.number == 3 }
        model.play()
        model.question("playing") { it.audio!!.phase == AudioPhase.PLAYING }
        world.speaker.playback.value = Playback(line = 0, error = true)
        model.question("given back") { it.audio!!.phase == AudioPhase.READY && it.audio!!.failed }
    }

    /** The end of the sound or an interruption may come before the play is saved. */
    @Test
    fun whatTheVoiceReportsAtOnceIsNotLost() {
        world.read { world.store.start(world.n5, SectionKind.LISTENING, timed = true, voice = true, begin = true) }
        val model = world.sessionModel()
        model.question()
        model.play()
        model.play()
        assertEquals(1, world.speaker.spoken.size)
        world.speaker.interrupt()
        model.question("interrupted") { it.audio!!.phase == AudioPhase.AGAIN }

        model.show(2)
        model.question { it.number == 2 }
        model.play()
        world.speaker.playback.value = Playback()
        model.question("heard") { it.audio!!.phase == AudioPhase.HEARD }
    }

    @Test
    fun anItemThatWasPlayingWhenTheAppClosedCountsAsInterrupted() {
        world.read {
            world.store.start(world.n5, SectionKind.LISTENING, timed = true, voice = true, begin = true)
            val id = world.n5.questions(SectionKind.LISTENING).first().question.id
            world.store.update { s, now -> s.playStarted(id, now) }
        }
        val model = world.sessionModel()
        model.question("interrupted") { it.audio!!.phase == AudioPhase.AGAIN }
    }

    @Test
    fun listeningAloneWaitsWhileTheVolumeIsOff() {
        world.speaker.volumeZero.value = true
        val room = world.room()
        room.state.await { it.selected != null }
        room.start("n5-1", SectionKind.LISTENING)
        room.events.next()
        val model = world.sessionModel()
        assertTrue(model.ui("break") { it.pause != null }.pause!!.volumeZero)
        model.begin()
        settle()
        assertNull(world.session()!!.current.startedAt)
        world.speaker.volumeZero.value = false
        model.begin()
        model.question()
    }

    @Test
    fun aVoiceThatFailsDuringListeningLeavesItOutOfTheResult() {
        world.read { world.store.start(world.n5, null, timed = true, voice = true, begin = true) }
        world.read {
            world.store.update { s, now -> s.submit(now).start(now).submit(now).start(now) }
        }
        val model = world.sessionModel()
        model.question()
        world.speaker.voice.value = VoiceState.FAILED
        model.question("voice lost") { it.voiceLost }
        model.leaveOutListening()
        val id = (model.events.next() as ExamEvent.Result).attemptId
        assertTrue(world.read { world.store.attempt(id) }!!.attempt.incomplete)
    }

    @Test
    fun theResultFiltersQuestionsAndAddsAWordToReview() {
        val id = world.finished(listOf(3, 2, 1))
        val model = world.result(id)
        val all = model.state.await { it.items.isNotEmpty() }
        assertEquals("Ước tính: chưa đạt", all.headline)
        assertEquals(67, all.items.size)
        model.filter(ReviewFilter.WRONG)
        val wrong = model.state.await { it.filter == ReviewFilter.WRONG }
        assertEquals(3, wrong.items.size)
        val word = model.state.ready.let { model.filter(ReviewFilter.ALL); model.state.await { it.filter == ReviewFilter.ALL } }
            .items.first { it.words.isNotEmpty() }.words.first()
        model.addWord(word.cardId)
        until("added") { model.state.ready.items.flatMap { it.words }.first { it.cardId == word.cardId }.added }
    }
}
