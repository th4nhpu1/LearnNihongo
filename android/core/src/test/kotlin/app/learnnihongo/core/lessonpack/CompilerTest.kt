package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.spokenText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompilerTest {
    /** A small lesson 1; each test changes a line of it. */
    private val small = """
        Bài 1: Thử
        Genki: 1
        TỪ
        先生 | せんせい | giáo viên | hv: tiên sinh
        私 | わたし | tôi
        CHỮ HÁN
        私 | tư | tôi
        NGỮ PHÁP
        * A は B です | A là B
        giải thích: Câu lịch sự.
        私は先生です。 | Tôi là giáo viên.
        điền: 私(は)先生です。 | の を | Tôi là giáo viên. | vì: は đánh dấu chủ đề.
        xếp: 私は先生です。 | Tôi là giáo viên. | vì: Chủ đề đứng trước.
        chọn: Tôi là giáo viên. | *私は先生です。 | 私の先生です。 | vì: Cần は.
        ĐỌC: Một câu
        私は先生です。 | Tôi là giáo viên.
        hỏi: Ai? | *Giáo viên | Sinh viên | câu 1 | vì: 先生 là giáo viên.
        NGHE: Một câu
        cảnh: Chào hỏi.
        A: 私は先生です。 | Tôi là giáo viên.
        hỏi: Ai? | *Giáo viên | Sinh viên | câu 1 | vì: 先生 là giáo viên.
        NÓI
        先生です。 | Là giáo viên.
    """.trimIndent()

    private fun compile(text: String) = Repo.compiler.compile(text, emptyContent())

    private fun changed(old: String, new: String): CompileResult {
        assertTrue(old, old in small)
        return compile(small.replaceFirst(old, new))
    }

    private fun CompileResult.say() = issues.joinToString("\n")

    private fun assertError(result: CompileResult, part: String) {
        assertNull(result.lesson)
        assertTrue(result.say(), result.errors.any { part in it.message })
    }

    @Test
    fun `the small lesson compiles`() {
        val result = compile(small)
        assertNotNull(result.say(), result.lesson)
        val lesson = result.lesson!!
        assertEquals(listOf("tiên", "sinh"), result.vocab[0].kanji.map { it.hv })
        assertEquals(listOf("せん", "せい"), result.vocab[0].kanji.map { it.kana })
        assertEquals(7, result.kanji.single().strokes)
        assertEquals(7, result.strokes.getValue("私").size)
        assertEquals("私は先生です。", lesson.reading.sentences.single().ja.spokenText())
        assertEquals(listOf("私", "は", "先生", "です", "。"), lesson.reading.sentences.single().ja.map { it.t })
    }

    @Test
    fun `keywords work without Vietnamese marks and inside a code fence`() {
        val plain = small.replace("Bài 1", "Bai 1").replace("TỪ", "TU").replace("giải thích:", "giai thich:")
            .replace("điền:", "dien:").replace("xếp:", "xep:").replace("chọn:", "chon:").replace("hỏi:", "hoi:")
        assertEquals(compile(small).lesson, compile("```\n$plain\n```").lesson)
    }

    @Test
    fun `ids follow the Japanese, not the Vietnamese`() {
        val before = compile(small).lesson!!
        val after = changed("私は先生です。 | Tôi là giáo viên.\nhỏi", "私は先生です。 | Tôi làm giáo viên.\nhỏi").lesson!!
        assertEquals(before.reading.sentences.map { it.id }, after.reading.sentences.map { it.id })
        assertEquals(before.exercises.map { it.id }, after.exercises.map { it.id })
        val other = changed("先生です。 | Là giáo viên.", "私です。 | Là tôi.").lesson!!
        assertNotEquals(before.speaking[0].id, other.speaking[0].id)
        assertEquals(before.exercises.map { it.id }, other.exercises.map { it.id })
    }

    @Test
    fun `tiles are never given in the right order`() {
        val lesson = compile(small).lesson!!
        val order = lesson.exercises.filterIsInstance<OrderExercise>().single()
        assertNotEquals(listOf("私", "は", "先生", "です"), order.tiles.map { it.t })
        assertEquals("私は先生です", order.answers.single().joinToString("") { order.tiles[it].t })
        val particle = lesson.exercises.filterIsInstance<ParticleExercise>().single()
        assertEquals(setOf("は", "の", "を"), particle.options.toSet())
        assertEquals("は", particle.ja.single { it.blank }.t)
        val choice = lesson.exercises.filterIsInstance<ChoiceExercise>().single()
        assertEquals("私は先生です。", choice.options[choice.answers.single()].spokenText())
    }

    @Test
    fun `a number that skips is refused`() {
        assertError(changed("Bài 1", "Bài 4"), "nhảy số")
    }

    @Test
    fun `missing readings and Hán Việt are asked for, never made up`() {
        assertError(changed("先生 | せんせい | giáo viên", "先生 | giáo viên"), "chữ | cách đọc | nghĩa")
        assertError(changed("先生 | せんせい |", "先生 |  |"), "thiếu cách đọc")
        // No Vietnamese meaning for the kanji and no word to take it from.
        assertError(changed("CHỮ HÁN\n私 | tư | tôi", "CHỮ HÁN\n本"), "thiếu nghĩa")
    }

    @Test
    fun `a wrong option that is also right is an error`() {
        assertError(changed("| の を |", "| は |"), "ít nhất một lựa chọn sai")
        assertError(changed("*私は先生です。 | 私の先生です。", "*私は先生じゃありません。 | 私は先生ではありません。"), "giống nhau")
        assertError(changed("*Giáo viên | Sinh viên", "*Giáo viên | giáo viên"), "bị trùng")
    }

    @Test
    fun `an untaught kanji needs a gloss, and the line is named`() {
        val result = changed("先生です。 | Là giáo viên.", "猫です。 | Là con mèo.")
        assertError(result, "猫")
        assertEquals(small.lines().indexOfFirst { it.startsWith("先生です。") } + 1, result.errors.first().line)
        val glossed = changed("先生です。 | Là giáo viên.", "[猫:ねこ:con mèo]です。 | Là con mèo.")
        assertEquals(Token("猫", kana = "ねこ", vi = "con mèo"), glossed.lesson!!.speaking[0].ja[0])
    }

    @Test
    fun `an unknown word is reported and a space splits`() {
        val result = changed("先生です。 | Là giáo viên.", "ねこです。 | Là con mèo.")
        assertTrue(result.say(), result.warnings.any { "こ" in it.message })
        val split = changed("先生です。 | Là giáo viên.", "先 生です。 | Là giáo viên.")
        assertError(split, "chưa dạy")
    }

    @Test
    fun `a word taught before is reused, a different definition is refused`() {
        val first = compile(small)
        val content = first.addTo(emptyContent())
        fun second(word: String) = Repo.compiler.compile(
            small.replace("Bài 1", "Bài 2").replace("先生 | せんせい | giáo viên | hv: tiên sinh", word)
                .replace("CHỮ HÁN\n私 | tư | tôi\n", ""),
            content,
        )
        val same = second("先生 | せんせい | giáo viên")
        assertEquals(same.say(), emptyList<Any>(), same.vocab)
        assertEquals(first.lesson!!.vocab.toSet(), same.lesson!!.vocab.toSet())
        assertError(second("先生 | せんせい | thầy thuốc"), "khác")
    }

    @Test
    fun `a reading that cannot be shared out is left to the author`() {
        val data = Repo.kanjiData.lookup(setOf("日", "本", "今", "大", "学", "一", "人", "手", "紙"))
        fun split(ja: String, kana: String) = ReadingSplitter.split(ja, kana, data)
        assertEquals(ReadingSplitter.Result.Split(listOf("がく", "にん")), split("学人", "がくにん"))
        assertEquals(ReadingSplitter.Result.Split(listOf("て", "がみ")), split("手紙", "てがみ"))
        assertEquals(ReadingSplitter.Result.Split(listOf("に", "ほん"), guessed = 0), split("日本", "にほん"))
        assertEquals(ReadingSplitter.Result.Split(listOf("にっ", "ぽん"), guessed = null), split("日本", "にっぽん"))
        assertEquals(ReadingSplitter.Result.Whole, split("今日", "きょう"))
        assertEquals(ReadingSplitter.Result.Mismatch, split("大きい", "おおきな"))
    }
}
