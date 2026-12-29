package app.learnnihongo.ui.lessonimport

import androidx.lifecycle.SavedStateHandle
import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ImportViewModelTest {
    private val world = ImportWorld()

    @After
    fun close() = world.close()

    @Test
    fun aPreviewThenAnInstallAddsTheLessonAndClearsTheText() {
        val saved = SavedStateHandle()
        val model = world.model(saved)
        model.edit(world.source(2))
        model.preview()
        val preview = model.ui("preview") { it.preview != null }.preview!!
        assertEquals(2, preview.number)
        assertTrue(preview.canInstall && preview.words > 0 && preview.kanji > 0)
        model.install()
        val done = model.ui("installed") { it.installed == 2 && it.added.size == 1 }
        assertEquals("", done.text)
        assertNull(done.preview)
        assertEquals("", saved.get<String>("text"))
    }

    @Test
    fun errorsCarryLineNumbersAndStopTheInstall() {
        val model = world.model()
        model.picked(world.source(2).replace("Genki: ", "Genkii "))
        val preview = model.ui("errors") { it.preview != null }.preview!!
        assertFalse(preview.canInstall)
        assertTrue(preview.errors.any { it.line > 0 })
        model.install()
        assertTrue(model.state.value.added.isEmpty())
        model.correct()
        assertNull(model.state.value.preview)
        assertTrue(model.state.value.text.isNotEmpty())
    }

    @Test
    fun editingDropsThePreview() {
        val model = world.model()
        model.picked(world.source(2))
        model.ui("preview") { it.preview != null }
        model.edit("khác")
        assertNull(model.state.value.preview)
    }

    @Test
    fun onlyTheLastLessonCanBeRemovedAfterAQuestion() {
        val model = world.model()
        for (number in 2..3) {
            model.picked(world.source(number))
            model.ui("preview $number") { it.preview?.number == number }
            model.install()
            model.ui("installed $number") { it.installed == number && it.added.size == number - 1 }
        }
        val (second, third) = model.state.value.added
        assertFalse(model.state.value.canRemove(second))
        assertTrue(model.state.value.canRemove(third))

        model.askRemove(third)
        model.keep()
        assertNull(model.state.value.removing)
        assertEquals(2, model.state.value.added.size)

        model.askRemove(third)
        model.remove()
        val after = model.ui("removed") { it.added.size == 1 }
        assertTrue(after.canRemove(after.added.single()))
    }

    @Test
    fun aRefusedRemovalSaysWhy() {
        val model = world.model()
        for (number in 2..3) {
            model.picked(world.source(number))
            model.ui("preview $number") { it.preview?.number == number }
            model.install()
            model.ui("installed $number") { it.added.size == number - 1 }
        }
        model.askRemove(model.state.value.added.first())
        model.remove()
        val ui = model.ui("refused") { it.problems.isNotEmpty() }
        assertTrue(ui.problems.single().startsWith("Xoá bài 3 trước"))
        assertEquals(2, ui.added.size)
    }

    @Test
    fun theRequestForANewLessonNamesTheNextNumber() {
        val model = world.model()
        model.copyPrompt()
        assertTrue(model.ui("prompt") { it.toCopy != null }.toCopy!!.contains("Bài 2:"))
        model.promptCopied()
        assertTrue(model.state.value.copied)
        assertNull(model.state.value.toCopy)
    }

    @Test
    fun aFileThatCannotBeReadIsReported() {
        assertEquals("Bài 2: あ", readLessonText { ByteArrayInputStream("\uFEFFBài 2: あ".toByteArray()) })
        assertNull(readLessonText { ByteArrayInputStream(byteArrayOf(0x82.toByte(), 0xA0.toByte())) })
        assertNull(readLessonText { ByteArrayInputStream(ByteArray(500_000) { 'a'.code.toByte() }) })
        assertNull(readLessonText { throw IOException() })
        val model = world.model()
        model.picked(null)
        assertEquals(1, model.state.value.problems.size)
    }
}
