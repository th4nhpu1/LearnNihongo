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
import app.learnnihongo.device.FakeSoundEffects
import app.learnnihongo.device.FakeSpeaker
import app.learnnihongo.device.Listening
import app.learnnihongo.device.Playback
import app.learnnihongo.device.RecorderState
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.Sfx
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.listening.ListeningViewModel
import app.learnnihongo.ui.reading.ReadingViewModel
import app.learnnihongo.ui.review.Ask
import app.learnnihongo.ui.review.CardUi
import app.learnnihongo.ui.review.ReviewBody
import app.learnnihongo.ui.review.ReviewUi
import app.learnnihongo.ui.review.ReviewViewModel
import app.learnnihongo.ui.speak.MicUse
import app.learnnihongo.ui.speak.SpeakViewModel
import app.learnnihongo.ui.write.WriteViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    private fun learn(vararg ids: String, kind: ItemKind = ItemKind.WORD) {
        world.read { ids.forEach { world.study.addToReview(it, kind) } }
        world.clock.local = world.clock.local.plusDays(1)
    }

    private val sfx = FakeSoundEffects()

    private fun review(handle: SavedStateHandle = SavedStateHandle()): ReviewViewModel =
        ReviewViewModel(world.content, world.study, speaker, world.calendar, handle, sfx).also { world.observe(it.state) }

    /** What the handle holds after the process died. */
    private fun SavedStateHandle.restored() = SavedStateHandle(keys().associateWith { get<Any>(it) })

    private val ReviewUi.card: CardUi? get() = (body as? ReviewBody.Asking)?.card

    /** The card that waits for its answer. */
    private fun ReviewViewModel.asked(logSize: Int? = null): CardUi =
        state.await("a question") { it.card?.let { c -> c.answer == null && (logSize == null || c.logSize == logSize) } == true }.card!!

    private fun ReviewViewModel.answered(): CardUi = state.await("a saved answer") { it.card?.answer?.saved == true }.card!!

    private fun ReviewViewModel.summary() =
        state.await("summary") { it.body is ReviewBody.Summary }.body as ReviewBody.Summary

    private val CardUi.choices get() = (ask as Ask.Choose).choices
    private val CardUi.wrong get() = choices.first { it.id != detailId }.id

    private fun ReviewViewModel.right(card: CardUi = asked()) = choose(card.serial, card.detailId)

    private fun log() = world.read { world.study.reviewState.now() }.session!!.log

    @Test
    fun `a tapped choice is graded once, and the answer stays until going on`() {
        learn("v-gakusei", "v-sensei")
        val model = review()
        val first = model.asked()
        assertEquals("学生", first.word)
        assertEquals(4, first.choices.size)
        assertEquals(1, first.choices.count { it.text == first.meaning })
        model.right(first)
        model.choose(first.serial, first.wrong)
        val answered = model.answered()
        assertEquals(first.serial, answered.serial)
        assertEquals(first.choices, answered.choices)
        assertEquals(Grade.DUOC, answered.answer!!.grade)
        assertEquals(3, answered.answer!!.days)
        model.choose(first.serial, first.wrong)
        settle()
        assertEquals(listOf(Grade.DUOC), log().map { it.grade })
        model.next()
        model.next()
        val second = model.asked()
        assertNotEquals(first.serial, second.serial)
        // A tap that arrives late, meant for the card before.
        model.choose(first.serial, first.wrong)
        settle()
        assertEquals(1, log().size)
        assertEquals(listOf(Sfx.CORRECT, Sfx.NEXT), sfx.played)
    }

    @Test
    fun `a wrong choice returns the card, undo asks it again and the summary counts it`() {
        learn("v-gakusei")
        val model = review()
        val card = model.asked()
        model.choose(card.serial, card.wrong)
        val wrong = model.answered().answer!!
        assertFalse(wrong.correct)
        assertEquals(card.wrong, wrong.picked)
        assertNull("comes back in this session", wrong.days)
        assertFalse(wrong.last)
        model.undo()
        assertEquals(card, model.asked(0))
        assertEquals(0, log().size)
        model.choose(card.serial, card.wrong)
        model.answered()
        model.next()
        model.right(model.asked(1))
        val right = model.answered().answer!!
        assertEquals(1, right.days)
        assertTrue(right.last)
        model.next()
        val summary = model.summary()
        assertEquals(1, summary.reviewed)
        assertEquals(1, summary.forgotten)
        assertEquals(0, summary.stillDue)
        assertEquals(listOf(Sfx.WRONG, Sfx.WRONG, Sfx.NEXT, Sfx.CORRECT, Sfx.FINISH), sfx.played)
        model.undo()
        assertEquals("from the summary too", 1, model.asked().logSize)
    }

    @Test
    fun `leaving resumes on the next card, and process death keeps the answer on screen`() {
        learn("v-gakusei", "v-sensei")
        val handle = SavedStateHandle()
        val model = review(handle)
        val first = model.asked()
        model.choose(first.serial, first.wrong)
        val answered = model.answered()
        val restored = review(handle.restored())
        assertEquals(answered, restored.answered())
        restored.next()
        // Closed and opened again: the answered card is behind.
        assertEquals(restored.asked().serial, review().asked().serial)
        assertEquals(1, log().size)
    }

    @Test
    fun `more than fifty due cards allow another session, and an empty deck says so`() {
        val empty = review().state.await().body as ReviewBody.NothingDue
        assertFalse(empty.hasCards)
        // Items the content does not have can only be told, not chosen.
        learn(*Array(52) { "x-$it" })
        val model = review()
        repeat(50) { i ->
            val card = model.asked(i)
            assertEquals(Ask.Tell, card.ask)
            model.tell(card.serial, true)
            model.answered()
            model.next()
        }
        assertEquals(2, model.summary().stillDue)
        model.another()
        assertEquals(2, model.state.await { it.body is ReviewBody.Asking }.total)
    }

    @Test
    fun `recall cards ask for the Japanese`() {
        learn("v-gakusei")
        world.read {
            world.study.startReview()
            world.study.grade(Grade.DE)
        }
        world.clock.local = world.clock.local.plusDays(1)
        val model = review()
        val card = model.asked()
        assertEquals(Direction.RECALL, card.key.direction)
        assertTrue((card.ask as Ask.Choose).recall)
        assertEquals("学生", card.choices.single { it.id == card.detailId }.text)
    }

    private fun ReviewViewModel.write() = (state.await("a character") { it.card?.ask is Ask.Write }.card!!.ask as Ask.Write).ui

    @Test
    fun `a kanji written from memory grades itself and is saved`() {
        learn("k-人", kind = ItemKind.KANJI)
        val model = review()
        val card = model.asked()
        assertEquals(WritingMode.MEMORY, model.write().practice.mode)
        strokes("人").forEach(model::draw)
        val answer = model.answered().answer!!
        assertEquals(Grade.DUOC, answer.grade)
        assertTrue(model.write().practice.isComplete)
        until("saved") { world.read { world.study.writingResults("人").now() }.size == 1 }
        // Saying so is not enough for a kanji that can be written.
        model.undo()
        assertEquals(0, model.asked().let { (it.ask as Ask.Write).ui.practice.doneStrokes })
        model.tell(card.serial, true)
        settle()
        assertEquals(0, log().size)
        assertEquals(listOf(Sfx.CORRECT), sfx.played)
    }

    @Test
    fun `starting the character again keeps the slips, and a skipped stroke is forgotten`() {
        learn("k-人", kind = ItemKind.KANJI)
        val model = review()
        model.asked()
        val all = strokes("人")
        model.draw(all[0].reversed())
        model.hint()
        model.rewrite()
        all.forEach(model::draw)
        val hard = model.answered().answer!!
        assertEquals(Grade.KHO, hard.grade)
        assertEquals(1, hard.written!!.mistakes)
        assertEquals(1, hard.written!!.hintsUsed)
        model.undo()
        model.asked()
        repeat(5) { model.draw(all[0].reversed()) }
        model.skip()
        model.draw(all[1])
        assertEquals(Grade.QUEN, model.answered().answer!!.grade)
        assertEquals(listOf(Sfx.CORRECT, Sfx.WRONG), sfx.played)
    }

    @Test
    fun `a forgotten kanji plays its stroke order and comes back`() {
        learn("k-人", kind = ItemKind.KANJI)
        val model = review()
        val card = model.asked()
        // Not before the answer.
        model.showOrder()
        assertEquals(0, model.write().demo)
        model.tell(card.serial, false)
        assertEquals(Grade.QUEN, model.answered().answer!!.grade)
        val demo = model.write().demo
        assertNotEquals(0, demo)
        model.orderShown(demo)
        model.state.await("order shown") { (it.card?.ask as? Ask.Write)?.ui?.demo == 0 }
        model.next()
        assertEquals(1, model.asked().logSize)
        assertEquals(0, model.write().practice.doneStrokes)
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
        until("saved") { world.read { world.study.writingResults("人").now() }.isNotEmpty() }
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
            assertEquals(WritingMode.MEMORY, ui.practice.mode)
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
