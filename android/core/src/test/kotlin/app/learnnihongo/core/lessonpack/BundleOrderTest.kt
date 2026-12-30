package app.learnnihongo.core.lessonpack

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The `bundle` command on a copy of the shipped content: bundling a lesson again changes no byte. */
class BundleOrderTest {
    @get:Rule
    val temp = TemporaryFolder()

    /** A checkout on Windows may hold CRLF; the repository and the writer use LF. */
    private fun texts(folder: File) = folder.listFiles().orEmpty().sortedBy { it.name }
        .associate { it.name to it.readText().replace("\r\n", "\n") }

    private fun bundleAgain(vararg numbers: Int) {
        val folder = temp.newFolder()
        Repo.content.listFiles().orEmpty().forEach { it.copyTo(File(folder, it.name)) }
        numbers.forEach { number ->
            val result = Repo.compiler.compile(Repo.source(number), AssetWriter.load(folder))
            assertEquals(emptyList<Issue>(), result.errors)
            AssetWriter.write(folder, AssetWriter.merge(AssetWriter.load(folder), result), number)
        }
        val before = texts(Repo.content)
        val after = texts(folder)
        assertEquals(before.keys, after.keys)
        before.forEach { (name, text) -> assertEquals("$name after bundling ${numbers.toList()}", text, after[name]) }
    }

    @Test
    fun `lessons 2 and then 3`() = bundleAgain(2, 3)

    @Test
    fun `only lesson 2, an older one`() = bundleAgain(2)

    @Test
    fun `lesson 3 and then 2`() = bundleAgain(3, 2)
}
