package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import app.learnnihongo.core.content.spokenText
import app.learnnihongo.core.speech.SpeechComparison
import app.learnnihongo.core.speech.speechTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verbs and adjectives written with “loại:” are recognised in their forms. */
class ConjugationTest {
    private val small = """
        Bài 1: Thử
        TỪ
        毎朝 | まいあさ | mỗi sáng
        六時 | ろくじ | sáu giờ
        おきる | thức dậy | viết: 起きる | loại: động 2
        日本 | にほん | Nhật Bản | đọc: に ほん
        行く | いく | đi | loại: động 1
        コーヒー | cà phê
        飲む | のむ | uống | loại: động 1
        この | này
        くつ | giày
        高い | たかい | đắt | loại: tính い
        NGỮ PHÁP
        * V ます | Làm gì
        giải thích: Thể lịch sự.
        毎朝六時におきます。 | Mỗi sáng tôi dậy lúc sáu giờ.
        日本へ行きました。 | Tôi đã đi Nhật.
        コーヒーを飲みませんか。 | Uống cà phê không?
        このくつは高くないです。 | Đôi giày này không đắt.
        このくつは高かったです。 | Đôi giày này đã đắt.
        điền: 日本へ(行きます)。 | 行きました 行きません | Tôi đi Nhật. | vì: ます.
        xếp: コーヒーを飲みます。 | Tôi uống cà phê. | vì: を.
        chọn: Tôi không uống. | *飲みません。 | 飲みました。 | vì: ません.
        ĐỌC: Một câu
        日本へ行きませんでした。 | Tôi đã không đi Nhật.
        hỏi: Đi không? | *Không | Có | câu 1 | vì: ませんでした.
        NGHE: Một câu
        cảnh: Chào hỏi.
        A: 行きましょう。 | Đi thôi.
        hỏi: Ai? | *A | B | câu 1 | vì: A.
        NÓI
        毎朝六時におきます。 | Mỗi sáng tôi dậy lúc sáu giờ.
    """.trimIndent()

    private fun compile(text: String) = Repo.compiler.compile(text, emptyContent())

    private val result by lazy { compile(small) }
    private val lesson by lazy { assertNotNull(result.issues.joinToString("\n"), result.lesson).let { result.lesson!! } }
    private val words by lazy { result.vocab.associateBy { it.id } }

    private fun List<Token>.texts() = map { it.t }

    @Test
    fun `whole sentences are split into forms`() {
        val examples = lesson.grammar.single().examples.map { it.ja.texts() }
        assertEquals(listOf("毎朝", "六時", "に", "おきます", "。"), examples[0])
        assertEquals(listOf("日本", "へ", "行きました", "。"), examples[1])
        assertEquals(listOf("コーヒー", "を", "飲みません", "か", "。"), examples[2])
        assertEquals(listOf("この", "くつ", "は", "高くない", "です", "。"), examples[3])
        assertEquals(listOf("この", "くつ", "は", "高かった", "です", "。"), examples[4])
        assertEquals(listOf("日本", "へ", "行きませんでした", "。"), lesson.reading.sentences.single().ja.texts())
        assertTrue(result.issues.toString(), result.issues.none { "chưa tách" in it.message || "chưa xuất hiện" in it.message })
    }

    @Test
    fun `a form token points at its word and names the form`() {
        val went = lesson.grammar.single().examples[1].ja[2]
        assertEquals(Token("行きました", vocab = "v-行く-いく", role = "Dạng ました", kana = "いきました"), went)
        val wake = lesson.grammar.single().examples[0].ja[3]
        assertEquals(Token("おきます", vocab = "v-おきる", role = "Dạng ます", spellings = listOf("起きます")), wake)
        assertEquals(WordClass.ICHIDAN, words.getValue("v-おきる").wordClass)
    }

    @Test
    fun `exercises work with forms`() {
        val blank = lesson.exercises.filterIsInstance<ParticleExercise>().single().ja.single { it.blank }
        assertEquals("行きます" to "v-行く-いく", blank.t to blank.vocab)
        val order = lesson.exercises.filterIsInstance<OrderExercise>().single()
        assertEquals("コーヒーを飲みます", order.answers.single().joinToString("") { order.tiles[it].t })
        val choice = lesson.exercises.filterIsInstance<ChoiceExercise>().single()
        assertEquals("飲みません。", choice.options[choice.answers.single()].spokenText())
    }

    @Test
    fun `speech in kanji matches a kana verb`() {
        val target = speechTokens(lesson.speaking.single().ja, words)
        assertTrue(SpeechComparison.compare(target, listOf("毎朝六時に起きます"))!!.allMatched)
        assertTrue(SpeechComparison.compare(target, listOf("まいあさろくじにおきます"))!!.allMatched)
    }

    @Test
    fun `an unaccented key and value with odd spacing`() {
        val plain = small.replace("loại: động 2", "loai:  dong2").replace("loại: tính い", "loai: tinh   い")
        assertEquals(result.vocab, compile(plain).vocab)
    }

    @Test
    fun `a wrong class is refused with its line`() {
        fun error(old: String, new: String) = compile(small.replace(old, new)).let {
            assertNull(it.lesson)
            it.errors.first { e -> "loại" in e.message }
        }
        val unknown = error("loại: động 2", "loại: động 4")
        assertEquals(5, unknown.line)
        assertTrue(unknown.toString(), "loại: động 1" in unknown.toString())
        assertEquals(5, error("loại: động 2", "loại: tính い").line)
        assertEquals(7, error("loại: động 1", "loại: động 3").line)
        assertEquals(5, error("loại: động 2", "loại:").line)
    }

    @Test
    fun `listing a word again with another class is an error`() {
        val first = compile(small).addTo(emptyContent())
        fun again(entry: String) =
            Repo.compiler.compile(small.replace("Bài 1", "Bài 2").replace("行く | いく | đi | loại: động 1", entry), first)
        assertTrue(again("行く | いく | đi | loại: động 2").errors.isNotEmpty())
        assertTrue(again("行く | いく | đi | loại: động 3").errors.isNotEmpty())
        val bare = again("行く | いく | đi")
        assertNotNull(bare.errors.joinToString("\n"), bare.lesson)
        assertEquals("v-行く-いく", bare.lesson!!.grammar.single().examples[1].ja[2].vocab)
    }

    private fun verb(ja: String, kana: String, wordClass: WordClass) =
        Vocab("v-$ja-$kana", ja, kana, "nghĩa", wordClass = wordClass)

    @Test
    fun `a form of two words is reported`() {
        val words = listOf(verb("きる", "きる", WordClass.ICHIDAN), verb("くる", "くる", WordClass.IRREGULAR))
        val result = Tokenizer(words, emptyList(), emptyList()).tokenize("きます。")
        val warning = result.ambiguous.single()
        assertTrue(warning, "きる" in warning && "くる" in warning)
        assertEquals("v-くる-くる", result.tokens[0].vocab)
        assertEquals(emptyList<String>(), Tokenizer(words, emptyList(), emptyList()).tokenize("きる。").ambiguous)
    }

    @Test
    fun `a taught word wins over a form and a form over an older gloss`() {
        val words = listOf(verb("する", "する", WordClass.IRREGULAR), Vocab("v-下-した", "下", "した", "dưới"), Vocab("v-した", "した", "した", "lưỡi"))
        val gloss = Token("します", kana = "します", vi = "cũ")
        val tokens = Tokenizer(words, emptyList(), listOf(gloss)).tokenize("した します でした").tokens
        assertEquals("v-した", tokens[0].vocab)
        assertEquals("v-する-する", tokens[1].vocab)
        assertNull(tokens[2].vocab)
    }

    @Test
    fun `the forms of later lessons`() {
        val tokenizer = Tokenizer(
            listOf(
                verb("見る", "みる", WordClass.ICHIDAN), verb("買う", "かう", WordClass.GODAN),
                verb("行く", "いく", WordClass.GODAN), verb("読む", "よむ", WordClass.GODAN),
            ),
            emptyList(), emptyList(),
        )
        fun split(text: String) = tokenizer.tokenize(text).tokens.map { it.t }
        assertEquals(listOf("見に", "行きます"), split("見に行きます"))
        assertEquals(listOf("買いに", "行ったら"), split("買いに行ったら"))
        assertEquals(listOf("見たり", "読んだり"), split("見たり読んだり"))
        assertEquals(listOf("読んだら"), split("読んだら"))
        assertEquals(listOf("見"), tokenizer.tokenize("見").unknown)
    }

    @Test
    fun `a noun and に is not read as a stem form`() {
        val words = listOf(verb("休む", "やすむ", WordClass.GODAN), Vocab("v-休み", "休み", "やすみ", "ngày nghỉ"))
        val tokens = Tokenizer(words, emptyList(), emptyList()).tokenize("休みに").tokens
        assertEquals(listOf("休み", "に"), tokens.map { it.t })
    }

    @Test
    fun `a form in brackets keeps its word`() {
        val tokenizer = Tokenizer(listOf(verb("行く", "いく", WordClass.GODAN)), emptyList(), emptyList())
        val token = tokenizer.tokenize("[行きます::đi đây]").tokens.single()
        assertEquals("v-行く-いく", token.vocab)
        assertEquals("đi đây", token.vi)
        assertEquals("いきます", token.kana)
    }

    @Test
    fun `the class is written only when set and the prompt shows it`() {
        val content = result.addTo(emptyContent())
        val folder = java.nio.file.Files.createTempDirectory("content").toFile()
        try {
            AssetWriter.write(folder, content, 1)
            val lines = folder.resolve("vocab.json").readLines()
            assertTrue(lines.single { "\"v-行く-いく\"" in it }.contains("\"wordClass\": \"godan\""))
            assertTrue(lines.single { "\"v-コーヒー\"" in it }.let { "wordClass" !in it })
            assertEquals(content.vocab, AssetWriter.load(folder).vocab)
        } finally {
            folder.deleteRecursively()
        }
        val prompt = LessonPrompt.build(content, 2)
        assertTrue("行く(いく) đi [động 1]; " in prompt)
        assertTrue("; コーヒー cà phê; " in prompt)
    }
}
