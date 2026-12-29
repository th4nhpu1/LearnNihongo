package app.learnnihongo.ui.study

import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonShape
import app.learnnihongo.core.srs.Direction
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.StrokeVerdict
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.data.LastOpened
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.device.FakeAvailability
import app.learnnihongo.device.FakeRecognizer
import app.learnnihongo.device.FakeRecorder
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Listening
import app.learnnihongo.device.Playback
import app.learnnihongo.device.RecorderState
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.listening.ListeningViewModel
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.review.ReviewBody
import app.learnnihongo.ui.review.ReviewViewModel
import app.learnnihongo.ui.speak.MicUse
import app.learnnihongo.ui.speak.SpeakViewModel
import app.learnnihongo.ui.write.WriteViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class StudyViewModelTest {
    private val world = StudyWorld()
    private val speaker = FakeSpeaker()
    private val shape = LessonShape.of(hasKanji = true)

    @After
    fun close() = world.close()

    private fun lesson() = world.read { world.study.lessons.now() }["l01"]

    // Review

    private fun learn(vararg ids: String) {
        world.read { ids.forEach { world.study.addToReview(it, ItemKind.WORD) } }
        world.clock.local = world.clock.local.plusDays(1)
    }

    private fun review(handle: SavedStateHandle = SavedStateHandle()): ReviewViewModel =
        ReviewViewModel(world.content, world.study, speaker, world.calendar, handle).also { world.observe(it.state) }

    private fun ReviewViewModel.card() = state.await("a card") { it.body is ReviewBody.Asking }.let { (it.body as ReviewBody.Asking).card }

    private fun log() = world.read { world.study.reviewState.now() }.session!!.log

    @Test
    fun `a second tap on the same card does not grade twice`() {
        learn("v-gakusei", "v-sensei")
        val model = review()
        val first = model.card()
        assertFalse(first.flipped)
        model.flip()
        model.state.await("flipped") { (it.body as ReviewBody.Asking).card.flipped }
        model.grade(Grade.DUOC, first.logSize)
        model.grade(Grade.DUOC, first.logSize)
        model.state.await("next") { it.done == 1 }
        settle()
        // Also a tap that arrives late, with the old card's log size.
        model.grade(Grade.QUEN, first.logSize)
        settle()
        assertEquals(1, log().size)
        val second = model.card()
        assertFalse("the next card starts on its front", second.flipped)
        assertNotEquals(first.serial, second.serial)
    }

    @Test
    fun `a forgotten card returns, undo shows its back and the summary counts it`() {
        learn("v-gakusei")
        val model = review()
        val card = model.card()
        assertEquals("giáo viên".isNotEmpty(), card.meaning.isNotEmpty())
        model.flip()
        model.grade(Grade.QUEN, 0)
        model.state.await("relearn") { (it.body as? ReviewBody.Asking)?.card?.logSize == 1 }
        assertEquals(1, model.card().intervals.getValue(Grade.DE))
        model.undo()
        val back = model.state.await("undone") { (it.body as? ReviewBody.Asking)?.card?.let { c -> c.logSize == 0 && c.flipped } == true }
        assertEquals(0, back.done)
        model.grade(Grade.QUEN, 0)
        model.state.await { (it.body as? ReviewBody.Asking)?.card?.logSize == 1 }
        model.flip()
        model.grade(Grade.DUOC, 1)
        val summary = model.state.await("summary") { it.body is ReviewBody.Summary }.body as ReviewBody.Summary
        assertEquals(1, summary.reviewed)
        assertEquals(1, summary.forgotten)
        assertEquals(0, summary.stillDue)
    }

    @Test
    fun `leaving and coming back resumes on the same card`() {
        learn("v-gakusei", "v-sensei")
        val handle = SavedStateHandle()
        val model = review(handle)
        model.card()
        model.flip()
        model.grade(Grade.DUOC, 0)
        val next = model.state.await { it.done == 1 }.body as ReviewBody.Asking
        assertEquals(next.card.serial, review().card().serial)
        model.flip()
        model.state.await { (it.body as ReviewBody.Asking).card.flipped }
        assertTrue("process death keeps the flip", review(handle).card().flipped)
    }

    @Test
    fun `more than fifty due cards allow another session, and an empty deck says so`() {
        val empty = review().state.await().body as ReviewBody.NothingDue
        assertFalse(empty.hasCards)
        learn(*Array(52) { "x-$it" })
        val model = review()
        repeat(50) { i ->
            model.state.await { (it.body as? ReviewBody.Asking)?.card?.logSize == i }
            model.flip()
            model.state.await { (it.body as? ReviewBody.Asking)?.card?.flipped == true }
            model.grade(Grade.DUOC, i)
        }
        val summary = model.state.await("summary") { it.body is ReviewBody.Summary }.body as ReviewBody.Summary
        assertEquals(2, summary.stillDue)
        model.another()
        assertEquals(2, model.state.await { it.body is ReviewBody.Asking }.total)
    }

    @Test
    fun `recall cards show the meaning first`() {
        learn("v-gakusei")
        world.read {
            world.study.startReview()
            world.study.grade(Grade.DE)
        }
        world.clock.local = world.clock.local.plusDays(10)
        val model = review()
        val cards = world.read { world.study.reviewState.now() }.cards.keys
        assertTrue(cards.any { it.direction == Direction.RECALL })
        val card = model.card()
        assertNotNull(card.meaning)
    }

    // Writing

    private fun write(char: String? = null, handle: SavedStateHandle = SavedStateHandle()) =
        WriteViewModel(world.content, world.study, FakeAvailability(), handle, "l01", char).also { world.observe(it.state) }

    private fun strokes(char: String): List<List<Point>> = bundled.strokes.getValue(char).map { KanjiVgPath.parse(it).points }

    private fun WriteViewModel.ui() = state.await("a character") { it != null }!!

    @Test
    fun `correct strokes finish the character and save it`() {
        val model = write("人")
        assertEquals(2, model.ui().practice.strokes.size)
        strokes("人").forEach(model::draw)
        assertTrue(model.ui().practice.isComplete)
        until("saved") { world.read { world.study.writtenCharacters.now() } == setOf("人") }
        val saved = world.read { world.study.writingResults("人").now() }.single()
        assertEquals(0, saved.mistakes)
        assertEquals(WritingMode.TRACE, saved.mode)
    }

    @Test
    fun `wrong strokes escalate, the fifth can be skipped and a hint is counted`() {
        val model = write("人")
        model.ui()
        val wrong = strokes("人")[0].reversed()
        model.draw(wrong)
        assertEquals(StrokeVerdict.WRONG_DIRECTION, model.ui().rejected?.verdict)
        model.touch()
        assertNull(model.ui().rejected)
        repeat(3) { model.draw(wrong) }
        assertFalse(model.ui().practice.canSkip)
        model.draw(wrong)
        assertTrue(model.ui().practice.canSkip)
        model.skip()
        assertEquals(1, model.ui().practice.doneStrokes)
        model.hint()
        model.draw(strokes("人")[1])
        val result = model.ui().practice.result!!
        assertEquals(5, result.mistakes)
        assertEquals(1, result.hintsUsed)
        assertEquals(1, result.skippedStrokes)
    }

    @Test
    fun `every lesson kanji in turn marks the part, and a finished one survives process death`() {
        val handle = SavedStateHandle()
        val model = write(handle = handle)
        val kanji = bundled.lesson("l01")!!.kanji.map { bundled.kanjiById.getValue(it).char }
        kanji.forEachIndexed { index, char ->
            val ui = model.state.await("kanji $char") { it?.char == char }!!
            assertEquals(index, ui.index)
            strokes(char).forEach(model::draw)
            assertTrue(char, model.ui().practice.isComplete)
            if (index == 0) {
                val restored = write(handle = SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) }))
                assertTrue(restored.ui().practice.isComplete)
            }
            model.next()
        }
        until("part done") { lesson()?.part(LessonPart.WRITING)?.done == true }
        assertEquals(LastOpened("l01", LessonPart.WRITING, kanji.lastIndex), world.read { world.study.lastOpened.now() })
    }

    // Speaking

    private val recognizer = FakeRecognizer()
    private val recorder = FakeRecorder()
    private var granted = true

    private fun speak(handle: SavedStateHandle = SavedStateHandle()) = SpeakViewModel(
        world.content, world.study, speaker, recognizer, recorder, FakeAvailability(), world.settings, handle, "l01",
    ) { granted }.also { world.observe(it.state) }

    private fun phrases() = world.read { world.study.speaking("l01").now() }

    @Test
    fun `recognised words are marked, three misses suggest recording and the summary lists them`() {
        val model = speak()
        model.state.await()
        model.use(MicUse.LISTEN)
        assertEquals(Listening.Hearing, recognizer.listening.value)
        recognizer.listening.value = Listening.Result(listOf("はじめまして"))
        val matched = model.state.await { it.match != null }
        assertTrue(matched.match!!.allMatched)
        model.next()
        repeat(3) {
            model.state.await { s -> s.index == 1 }
            model.use(MicUse.LISTEN)
            recognizer.listening.value = Listening.Result(listOf("はじめまして 私は"))
            until("miss ${it + 1}") { phrases()["p2"]?.practice?.mismatches == it + 1 }
        }
        val missed = model.state.await { it.suggestRecording }
        assertEquals(listOf("学生", "です"), missed.match!!.unrecognized.map { it.text })
        repeat(4) { model.next() }
        val summary = model.state.await { it.summary != null }.summary!!
        assertEquals(2, summary.attempted)
        assertEquals(1, summary.rows.size)
    }

    @Test
    fun `record and compare counts as an attempt and finishes the part`() {
        recognizer.status.value = RecognizerStatus.PACK_MISSING
        val model = speak()
        repeat(5) { i ->
            model.state.await { it.index == i && it.summary == null }
            model.use(MicUse.RECORD)
            assertEquals(RecorderState.Recording, recorder.state.value)
            model.stopRecording()
            model.assess(if (i == 0) SelfAssessment.NEEDS_PRACTICE else SelfAssessment.GOOD)
            until { phrases()["p${i + 1}"]?.assessment != null }
            model.next()
        }
        until("part done") { lesson()?.part(LessonPart.SPEAKING)?.done == true }
        assertEquals(RecorderState.Empty, recorder.state.value)
        assertEquals(1, model.state.await { it.summary != null }.summary!!.rows.size)
    }

    @Test
    fun `the microphone is asked for only when first needed, and a refusal is remembered`() {
        granted = false
        val model = speak()
        assertFalse(model.state.await().asking)
        model.use(MicUse.LISTEN)
        model.state.await { it.asking }
        assertEquals(Listening.Idle, recognizer.listening.value)
        model.allow()
        model.permissionResult(false)
        model.state.await { it.micRefused && !it.asking }
        assertTrue(world.read { world.settings.settings.now() }.microphoneRefused)
        // Granted later in the system settings.
        granted = true
        model.resumed()
        model.state.await { !it.micRefused }
        until { !world.read { world.settings.settings.now() }.microphoneRefused }
    }

    @Test
    fun `the background interrupts and leaving releases`() {
        val model = speak()
        model.state.await()
        model.use(MicUse.RECORD)
        model.backgrounded()
        assertTrue(recorder.state.value is RecorderState.Discarded)
        model.use(MicUse.LISTEN)
        model.backgrounded()
        assertTrue(recognizer.listening.value is Listening.Failed)
        assertTrue(phrases().isEmpty())
        model.use(MicUse.RECORD)
        model.leave()
        assertEquals(RecorderState.Empty, recorder.state.value)
        assertEquals(Listening.Idle, recognizer.listening.value)
    }

    // Reading

    private fun reading(handle: SavedStateHandle = SavedStateHandle()) =
        ReadingViewModel(world.content, world.study, FakeAvailability(), world.settings, handle, "l01").also { world.observe(it.state) }

    @Test
    fun `reading is checked only when every question is answered, then scores and resets`() {
        val model = reading()
        assertFalse(model.state.await()!!.attempt.canCheck)
        model.tap("s2", 0)
        val popup = model.state.await { it!!.popup != null }!!
        assertEquals("TƯ".lowercase(), popup.popup!!.hanViet)
        model.toggleTranslation()
        assertTrue(model.state.await { it!!.translation }!!.attempt.sawTranslationEarly)
        model.choose("q1", 0)
        model.choose("q2", 1)
        model.check()
        settle()
        assertFalse(model.state.await()!!.attempt.checked)
        model.position(3)
        model.choose("q3", 0)
        model.state.await { it!!.attempt.canCheck }
        // Leaving midway keeps the answers and the place.
        val resumed = reading().state.await { it!!.attempt.chosen.size == 3 }!!
        assertEquals(3, resumed.position)
        model.check()
        val checked = model.state.await { it!!.attempt.checked }!!
        assertEquals(2, checked.attempt.score!!.correct)
        assertEquals(listOf(1), checked.sentences.first { it.id == "s3" }.answers)
        assertFalse(lesson()!!.part(LessonPart.READING).done) // 2 of 3 is below 70 percent
        assertEquals("v-watashi", checked.tapped.single().id)
        model.add("v-watashi")
        model.state.await { it!!.tapped.single().added }
        model.restart()
        assertTrue(model.state.await { !it!!.attempt.checked && it.attempt.chosen.isEmpty() }!!.tapped.isEmpty())
        model.choose("q1", 0)
        model.choose("q2", 1)
        model.choose("q3", 2)
        model.state.await { it!!.attempt.canCheck }
        model.check()
        until("part done") { lesson()?.part(LessonPart.READING)?.done == true }
    }

    // Listening

    private fun listening(handle: SavedStateHandle = SavedStateHandle()) =
        ListeningViewModel(world.content, world.study, speaker, FakeAvailability(), world.settings, handle, "l01")
            .also { world.observe(it.state) }

    @Test
    fun `listening goes on from the interrupted line and starts over on return`() {
        val model = listening()
        model.state.await()
        model.toggle()
        model.state.await { it!!.playing && it.line == 0 }
        speaker.playback.value = Playback(playing = true, line = 3)
        model.state.await { it!!.line == 3 }
        speaker.interrupt()
        model.state.await { !it!!.playing && it.interrupted && it.line == 3 }
        model.toggle()
        model.state.await { it!!.playing && it.line == 3 }
        model.speed(Speed.SLOW)
        assertEquals(3, speaker.playback.value.line)
        model.fromStart()
        model.state.await { it!!.line == 0 }
        model.stop()
        assertNull(listening().state.await()!!.line)
    }

    @Test
    fun `no voice locks the part, and checking opens the transcript and scores`() {
        speaker.voice.value = VoiceState.NO_VOICE
        assertEquals(VoiceState.NO_VOICE, listening().state.await()!!.voice)
        speaker.voice.value = VoiceState.READY
        val model = listening()
        val start = model.state.await()!!
        assertFalse(start.attempt.transcriptVisible)
        start.questions.forEach { model.choose(it.id, it.answer) }
        model.state.await { it!!.attempt.canCheck }
        model.check()
        model.state.await { it!!.attempt.transcriptVisible }
        until("part done") { lesson()?.part(LessonPart.LISTENING)?.done == true }
        model.replay(2)
        model.state.await { it!!.replaying == 2 }
        model.restart()
        model.state.await { !it!!.attempt.checked }
    }
}
