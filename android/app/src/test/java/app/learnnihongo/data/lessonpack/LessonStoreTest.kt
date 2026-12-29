package app.learnnihongo.data.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.ContentValidator
import app.learnnihongo.core.lessonpack.KanjiDataFile
import app.learnnihongo.core.lessonpack.keeping
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LessonStoreTest {
    @get:Rule
    val temporary = TemporaryFolder()

    /** As if the app shipped only lesson 1, so that lessons 2 and 3 can be added. */
    private val bundled: Content by lazy {
        val folder = File("src/main/assets/content")
        val all = ContentLoader { name -> File(folder, name).takeIf { it.isFile }?.readText() }.load()
        all.keeping(all.lessons.filter { it.number == 1 })
    }
    private val folder by lazy { File(temporary.root, "lessons") }
    private var changes = 0

    private fun store() = LessonStore(
        folder, { bundled }, KanjiDataFile { File("src/main/assets/kanjidata/jouyou.tsv").inputStream() },
        onChanged = { changes++ },
    )

    private fun source(number: Int) = File("../../lessons/bai-%02d.txt".format(number)).readText()

    private fun ids(store: LessonStore) = store.combine(bundled).content.lessons.map { it.id }

    @Test
    fun `a preview counts and saves nothing`() = runBlocking {
        val preview = store().preview(source(2))
        assertEquals(emptyList<Any>(), preview.errors)
        assertEquals(listOf(2, 12, 5, 8), listOf(preview.number, preview.exercises, preview.grammar, preview.kanji))
        assertTrue(preview.canInstall && !preview.replaces && !folder.exists())
    }

    @Test
    fun `an installed lesson is there after a restart`() = runBlocking {
        val store = store()
        assertEquals(LessonChange.Done(2), store.install(source(2)))
        assertEquals(LessonChange.Done(3), store.install(source(3)))
        assertEquals(2 to 2, changes to store.changes.value)
        assertEquals(listOf("l01", "l02", "l03"), ids(store()))
        assertEquals(emptyList<String>(), ContentValidator.validate(store().combine(bundled).content))
        assertEquals(source(2), store().source(2))
        assertTrue(store.prompt().contains("Bài 4:"))
    }

    @Test
    fun `replacing a lesson keeps the ids of what did not change`() = runBlocking {
        val store = store()
        store.install(source(2))
        val before = store.combine(bundled).content.lesson("l02")!!
        val corrected = source(2).replace("Đây là sách.", "Đây là quyển sách.")
        assertTrue(store.preview(corrected).replaces)
        assertEquals(LessonChange.Done(2), store.install(corrected))
        val after = store.combine(bundled).content.lesson("l02")!!
        assertEquals(before.vocab, after.vocab)
        assertEquals(before.exercises, after.exercises)
        assertEquals(before.grammar.map { it.id }, after.grammar.map { it.id })
        assertEquals("Đây là quyển sách.", after.grammar[0].examples[0].vi)
    }

    @Test
    fun `gaps, shipped numbers and broken texts are refused with a reason`() = runBlocking {
        val store = store()
        val gap = store.install(source(3)) as LessonChange.Refused
        assertTrue(gap.reasons.joinToString().contains("bài 2"))
        val shipped = store.install(source(1)) as LessonChange.Refused
        assertTrue(shipped.reasons.first().contains("có sẵn"))
        assertTrue(store.install("xin chào") is LessonChange.Refused)
        assertEquals(0, changes)
        assertEquals(listOf("l01"), ids(store))
    }

    @Test
    fun `a broken stored lesson is skipped and reported`() = runBlocking {
        val store = store()
        store.install(source(2))
        store.install(source(3))
        File(folder, "bai-02.txt").writeText("Bài 2: hỏng\nTỪ\n???")
        val library = store().combine(bundled)
        assertEquals(listOf("l01"), library.content.lessons.map { it.id })
        assertEquals(listOf(2, 3), library.broken.map { it.number })
        assertTrue(library.broken.all { it.problems.isNotEmpty() })
        // Bytes that are not text at all must not stop the app either.
        File(folder, "bai-03.txt").writeBytes(ByteArray(512) { it.toByte() })
        assertEquals(listOf(2, 3), store().combine(bundled).broken.map { it.number })
    }

    @Test
    fun `replacing a lesson that a later one builds on warns first`() = runBlocking {
        val store = store()
        store.install(source(2))
        store.install(source(3))
        // Lesson 3 teaches ここ itself; a lesson 2 that teaches it differently breaks it.
        val preview = store.preview(source(2).replace("TỪ\n", "TỪ\nここ | một nghĩa khác\n"))
        assertTrue(preview.canInstall)
        assertTrue(preview.warnings.any { it.message.contains("bài 3") })
    }

    @Test
    fun `only the last lesson can be removed`() = runBlocking {
        val store = store()
        store.install(source(2))
        store.install(source(3))
        assertTrue(store.remove(2) is LessonChange.Refused)
        assertTrue(store.remove(1) is LessonChange.Refused)
        assertEquals(LessonChange.Done(3), store.remove(3))
        assertNull(store.source(3))
        assertEquals(listOf("l01", "l02"), ids(store))
    }

    @Test
    fun `an unfinished write is ignored`() {
        folder.mkdirs()
        File(folder, "bai-02.txt.tmp").writeText("Bài 2: nửa chừng")
        assertEquals(emptyList<AddedLesson>(), store().combine(bundled).added)
    }
}
