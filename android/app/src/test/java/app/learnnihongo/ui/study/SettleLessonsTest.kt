package app.learnnihongo.ui.study

import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.PartProgress
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.keepLessonsSettled
import app.learnnihongo.data.settleLessons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Refusing the microphone after everything else is done must still complete the lesson. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class SettleLessonsTest {
    private val world = StudyWorld()

    @After
    fun close() = world.close()

    @Test
    fun `a lesson completes when the only part left becomes impossible`() {
        val lessons = bundled.lessons
        val done = LessonPart.entries.filter { it != LessonPart.SPEAKING }.associateWith { PartProgress(done = true) }
        world.read {
            world.study.updateLesson("l01") { LessonProgress(parts = done) }
            world.study.settleLessons(lessons, world.study.lessons.now(), emptySet())
        }
        assertEquals(false, world.read { world.study.lessons.now() }.getValue("l01").completed)
        world.read { world.study.settleLessons(lessons, world.study.lessons.now(), setOf(LessonPart.SPEAKING)) }
        assertEquals(true, world.read { world.study.lessons.now() }.getValue("l01").completed)
    }

    @Test
    fun `progress and a lost part both settle the lessons while the app runs`() {
        val lost = MutableStateFlow(emptySet<LessonPart>())
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch { world.study.keepLessonsSettled(ContentRepository(::bundledJson), lost) }
        val done = LessonPart.entries.filter { it != LessonPart.SPEAKING }.associateWith { PartProgress(done = true) }
        world.read { world.study.updateLesson("l01") { LessonProgress(parts = done) } }
        settle()
        lost.value = setOf(LessonPart.SPEAKING)
        until("lesson 1 completes") { world.read { world.study.lessons.now() }.getValue("l01").completed }
        scope.cancel()
    }
}
