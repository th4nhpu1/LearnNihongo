package app.learnnihongo.core.exam

import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.Vocab
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** A word of an exam that a lesson also teaches is one item: one id, so one review card. */
class ExamWordsTest {
    private val assets = File("../app/src/main/assets")
    private val lessons = ContentLoader { name -> File(assets, "content/$name").takeIf { it.isFile }?.readText() }.load()
    private val exams = File(assets, "exams").listFiles { f -> f.extension == "json" }.orEmpty()
        .sortedBy { it.name }.map { ExamLoader.parse(it.readText()) }

    /** What must not differ between two entries with one id. The meaning may be worded differently. */
    private fun identity(word: Vocab) = listOf(word.ja, word.kana, word.hanviet, word.kanji)

    @Test
    fun `an exam word that a lesson teaches has the lesson's id and spelling`() {
        val byId = lessons.vocab.associateBy { it.id }
        val byWord = lessons.vocab.associateBy { it.ja to it.kana }
        val wrong = exams.flatMap { exam ->
            exam.words.mapNotNull { word ->
                val taught = byWord[word.ja to word.kana]
                val same = byId[word.id]
                when {
                    taught != null && taught.id != word.id -> "${exam.id}: ${word.id} should reuse ${taught.id}"
                    same != null && identity(same) != identity(word) -> "${exam.id}: ${word.id} differs from the lessons"
                    else -> null
                }
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    /** Review cards saved under a replaced id follow exam-aliases.json, so it must lead to a word. */
    @Test
    fun `every replaced id leads to a word and is gone from the exams`() {
        val file = File(assets, "exam-aliases.json")
        val aliases: Map<String, String> = if (file.isFile) Json.decodeFromString(file.readText()) else emptyMap()
        val used = exams.flatMap { exam -> exam.words.map { it.id } }.toSet()
        val known = used + lessons.vocabById.keys
        assertEquals(emptyList<String>(), aliases.filter { (old, new) -> old in known || new !in known }.keys.toList())
    }

    @Test
    fun `every exam gives one id the same word`() {
        val words = exams.flatMap { it.words }
        assertEquals(emptyList<String>(), words.groupBy { it.id }.filterValues { w -> w.map(::identity).distinct().size > 1 }.keys.toList())
    }
}
