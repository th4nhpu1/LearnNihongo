package app.learnnihongo.core.content

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Validates the content the app ships. Skipped while the files are not there yet. */
class BundledContentTest {
    // Gradle runs tests with the module folder as the working directory.
    private val folder = File("../app/src/main/assets/content")

    @Test
    fun `bundled content is valid`() {
        val required = listOf("lesson01.json", "vocab.json", "kanji.json", "strokes.json")
        val missing = required.filterNot { File(folder, it).isFile }
        if (missing.isNotEmpty()) println("SKIPPED: bundled content not found: $missing in ${folder.path}")
        assumeTrue("Bundled content not found: $missing", missing.isEmpty())
        val content = ContentLoader { name -> File(folder, name).takeIf { it.isFile }?.readText() }.load()
        assertEquals(emptyList<String>(), ContentValidator.validate(content))
    }
}
