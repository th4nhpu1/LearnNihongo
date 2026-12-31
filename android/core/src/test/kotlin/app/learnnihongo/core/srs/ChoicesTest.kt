package app.learnnihongo.core.srs

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Listening
import app.learnnihongo.core.content.Reading
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicesTest {
    private fun lesson(number: Int, words: List<String>) = Lesson(
        "l$number", number, "", vocab = words, kanji = emptyList(), grammar = emptyList(), exercises = emptyList(),
        reading = Reading("r", "", emptyList(), emptyList()),
        listening = Listening("h", "", "", emptyList(), emptyList(), emptyList()),
        speaking = emptyList(),
    )

    private fun word(id: String, vi: String, ja: String = id, kana: String = ja, wordClass: WordClass? = null) =
        Vocab(id = id, ja = ja, kana = kana, vi = vi, wordClass = wordClass)

    /** One lesson for each list of words; [loose] words belong to none. */
    private fun content(vararg lessons: List<Vocab>, loose: List<Vocab> = emptyList()) = Content(
        lessons.mapIndexed { i, words -> lesson(i + 1, words.map { it.id }) },
        lessons.toList().flatten() + loose,
        emptyList(),
        emptyMap(),
    )

    private fun ids(content: Content, asked: Vocab, seed: Long) = wordChoices(content, asked, seed).map { it.id }

    @Test fun `four choices hold the answer once and the same seed repeats them`() {
        val words = (1..12).map { word("w$it", "nghĩa $it") }
        val content = content(words)
        val first = ids(content, words[4], 7)
        assertEquals(4, first.distinct().size)
        assertEquals(1, first.count { it == "w5" })
        assertEquals(first, ids(content, words[4], 7))
        // Not always the same place, nor the same company.
        assertTrue((0L..20L).map { ids(content, words[4], it).indexOf("w5") }.distinct().size > 1)
        assertNotEquals(1, (0L..20L).map { ids(content, words[4], it).toSet() }.distinct().size)
    }

    @Test fun `a word that could also be right is never offered`() {
        val asked = word("gakusei", "sinh viên, học sinh", "学生", "がくせい")
        val traps = listOf(
            word("seito", "Học sinh; học trò"),
            word("daigakusei", "sinh viên (đại học)"),
            word("same-writing", "người học", ja = "学生", kana = "x"),
            word("same-reading", "học chế", ja = "学制", kana = "がくせい"),
        )
        val fine = (1..3).map { word("f$it", "khác $it") }
        val content = content(listOf(asked) + traps + fine)
        repeat(30) { seed ->
            assertEquals(setOf("gakusei", "f1", "f2", "f3"), ids(content, asked, seed.toLong()).toSet())
        }
    }

    @Test fun `two wrong choices never mean the same`() {
        val asked = word("a", "một")
        val words = listOf(asked, word("b", "to"), word("c", "to, lớn"), word("d", "lớn"), word("e", "xa"))
        repeat(30) { seed ->
            val got = wordChoices(content(words), asked, seed.toLong()).map { meanings(it.vi) }
            assertEquals(got.sumOf { it.size }, got.flatten().distinct().size)
        }
    }

    @Test fun `a comma inside brackets belongs to the note`() {
        assertEquals(setOf("mặc", "đi"), meanings("mặc (quần, váy), Đi (giày, tất)"))
        assertEquals(setOf("rõ", "giỏi", "thường hay"), meanings("rõ, giỏi;  thường  hay"))
    }

    @Test fun `the same class comes first, then the nearest lesson`() {
        val asked = word("v", "đi", wordClass = WordClass.GODAN)
        val near = listOf(word("v1", "ăn", wordClass = WordClass.GODAN), word("n1", "bàn"), word("n2", "ghế"), word("n3", "cửa"))
        val next = listOf(word("v2", "uống", wordClass = WordClass.GODAN))
        val far = (3..9).map { word("v$it", "việc $it", wordClass = WordClass.GODAN) }
        repeat(20) { seed ->
            val got = ids(content(listOf(asked) + near, next, far), asked, seed.toLong())
            assertTrue("$got", got.containsAll(listOf("v", "v1", "v2")))
            assertTrue("$got", got.none { it.startsWith("n") })
        }
        // Too few verbs: other words of the lesson fill up.
        assertEquals(4, ids(content(listOf(asked) + near), asked, 1).size)
    }

    @Test fun `words outside the lessons and tiny content still work`() {
        val asked = word("x", "mưa")
        val loose = listOf(asked) + (1..5).map { word("x$it", "lạ $it") }
        assertTrue(ids(content((1..5).map { word("w$it", "nghĩa $it") }, loose = loose), asked, 3).all { it.startsWith("x") })
        assertEquals(listOf("x"), ids(content(listOf(asked)), asked, 3))
    }

    @Test fun `every bundled word gets four different choices`() {
        val folder = File("../app/src/main/assets/content")
        fun json(name: String) = Json.parseToJsonElement(File(folder, name).readText())
        val vocab = json("vocab.json").jsonArray.map { it.jsonObject }.map { word ->
            fun text(key: String) = word.getValue(key).jsonPrimitive.content
            word(text("id"), text("vi"), text("ja"), text("kana"))
        }
        val lessons = folder.list()!!.filter { it.startsWith("lesson") }.sorted().mapIndexed { i, name ->
            lesson(i + 1, (json(name).jsonObject.getValue("vocab") as JsonArray).map { it.jsonPrimitive.content })
        }
        val content = Content(lessons, vocab, emptyList(), emptyMap())
        content.vocab.forEach { asked ->
            val choices = wordChoices(content, asked, asked.id.hashCode().toLong())
            assertEquals(asked.id, 4, choices.map { it.vi }.distinct().size)
            assertEquals(asked.id, 4, choices.map { it.ja }.distinct().size)
            assertEquals(asked.id, 1, choices.count { it.id == asked.id })
        }
    }
}
