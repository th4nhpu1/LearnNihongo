package app.learnnihongo.ui

import java.awt.Font
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** Vietnamese stacked marks (sẽ, ngữ, Việt) must come from the font itself, not from a fallback. */
class FontCoverageTest {
    private val vietnamese: String = buildString {
        append("aăâbcdđeêghiklmnoôơpqrstuưvxy")
        append("àảãáạằẳẵắặầẩẫấậèẻẽéẹềểễếệìỉĩíị")
        append("òỏõóọồổỗốộờởỡớợùủũúụừửữứựỳỷỹýỵ")
    }.let { it + it.uppercase() }

    @Test
    fun `every Vietnamese letter is in every Vietnamese-capable font file`() {
        val files = File("src/main/res/font").listFiles().orEmpty().filterNot { it.name.startsWith("klee") }
        assertEquals("Baloo 2 and four Be Vietnam Pro weights", 5, files.size)
        files.forEach { file ->
            val font = Font.createFont(Font.TRUETYPE_FONT, file)
            val missing = vietnamese.filterNot { font.canDisplay(it) }
            assertEquals("${file.name} lacks", "", missing)
        }
    }

    @Test
    fun `the Japanese font has kana and the kanji the screens draw`() {
        val font = Font.createFont(Font.TRUETYPE_FONT, File("src/main/res/font/klee_one_semibold.ttf"))
        assertEquals(-1, font.canDisplayUpTo("あアがくせい学生人円時行私先田中。、"))
    }
}
