package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentValidator
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.FalseFriend
import app.learnnihongo.core.content.GrammarPoint
import app.learnnihongo.core.content.IdSentence
import app.learnnihongo.core.content.Kanji
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Line
import app.learnnihongo.core.content.Listening
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.PatternPart
import app.learnnihongo.core.content.Phrase
import app.learnnihongo.core.content.Question
import app.learnnihongo.core.content.Reading
import app.learnnihongo.core.content.Sentence
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import app.learnnihongo.core.content.WordKanji
import app.learnnihongo.core.content.fits
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.core.content.isPunctuation

/**
 * [lesson] is null when there are errors. [vocab], [kanji] and [strokes] hold only what the lesson adds;
 * [number] and [title] are filled in as far as the file says them.
 */
data class CompileResult(
    val number: Int,
    val title: String,
    val lesson: Lesson?,
    val vocab: List<Vocab>,
    val kanji: List<Kanji>,
    val strokes: Map<String, List<String>>,
    val issues: List<Issue>,
) {
    val errors: List<Issue> get() = issues.filter { it.severity == Severity.ERROR }
    val warnings: List<Issue> get() = issues.filter { it.severity == Severity.WARNING }

    /** [content] with this lesson added. Only for a result without errors. */
    fun addTo(content: Content): Content = content.plus(checkNotNull(lesson), vocab, kanji, strokes)
}

/**
 * Turns one lesson file into the app's content model. The result depends only on the file, the lessons
 * before it and the kanji data, so compiling again gives the same ids.
 */
class LessonCompiler(private val kanjiData: KanjiData) {
    fun compile(text: String, existing: Content): CompileResult {
        val issues = Issues()
        val source = Parser(issues).parse(text)
        return Compilation(source, existing, kanjiData, issues).run()
    }
}

/** Content with no lessons, for compiling lesson 1. */
fun emptyContent() = Content(emptyList(), emptyList(), emptyList(), emptyMap())

private class Compilation(
    private val source: Source,
    existing: Content,
    private val kanjiData: KanjiData,
    private val issues: Issues,
) {
    private val number = source.number
    private val prefix = "l%02d".format(number)
    private val context = existing.before(number)

    private var data: Map<String, KanjiInfo> = emptyMap()
    private val newWords = mutableListOf<Vocab>()
    private val lessonWords = mutableListOf<Vocab>()
    private val wordLines = HashMap<String, Int>()
    private val newKanji = mutableListOf<Kanji>()
    private val taughtChars = context.kanji.mapTo(HashSet()) { it.char }
    private val usedWords = HashSet<String>()
    private val ids = HashSet<String>()
    private lateinit var tokenizer: Tokenizer

    fun run(): CompileResult {
        checkNumber()
        checkShape()
        data = kanjiData.lookup(
            buildSet {
                source.kanji.forEach { add(it.char) }
                source.words.forEach { w -> w.ja.filter { it.isKanji() }.forEach { add(it.toString()) } }
            },
        )
        source.kanji.forEach { line -> if (line.char !in context.kanjiByChar) taughtChars += line.char }
        source.words.forEach(::word)
        source.kanji.forEach(::kanji)
        tokenizer = Tokenizer(context.vocab + lessonWords, names(), glossed())

        val grammar = mutableListOf<GrammarPoint>()
        val exercises = mutableListOf<Exercise>()
        source.grammar.forEach { block ->
            val point = grammar(block)
            grammar += point
            block.exercises.forEach { line -> exercise(line, point.id)?.let { exercises += it } }
        }
        val reading = reading()
        val listening = listening()
        val speaking = source.phrases.map { Phrase(id("p", it.line, it.ja), say(it.line, it.ja), it.vi) }

        lessonWords.filter { it.id !in usedWords }.forEach {
            issues.warn(wordLines[it.id] ?: 0, "Từ ${it.ja} chưa xuất hiện trong câu nào.", "Thêm một ví dụ hoặc câu đọc có từ này.")
        }
        checkVietnamese()

        var lesson: Lesson? = Lesson(
            id = prefix,
            number = number,
            title = source.title,
            genki = source.genki,
            minna = source.minna,
            vocab = lessonWords.map { it.id }.distinct(),
            kanji = newKanji.map { it.id },
            grammar = grammar,
            exercises = exercises,
            reading = reading,
            listening = listening,
            speaking = speaking,
        )
        val strokes = newKanji.associate { it.char to data.getValue(it.char).paths }
        if (!issues.hasErrors) validate(lesson!!, strokes)
        if (issues.hasErrors) lesson = null
        return CompileResult(number, source.title, lesson, newWords, newKanji, strokes, issues.sorted())
    }

    private fun checkNumber() {
        if (source.numberLine == 0) {
            issues.error(0, "Thiếu dòng tên bài.", "Dòng đầu tệp: “Bài 2: Cái này, cái đó”.")
            return
        }
        val last = context.lessons.maxOfOrNull { it.number } ?: 0
        if (number < 1) {
            issues.error(source.numberLine, "Số bài phải từ 1 trở lên.")
        } else if (number != last + 1) {
            issues.error(
                source.numberLine,
                "Chưa có bài ${last + 1} nên chưa thêm được bài $number: lộ trình không được nhảy số.",
                "Đổi thành “Bài ${last + 1}” hoặc nạp bài ${last + 1} trước.",
            )
        }
    }

    private fun checkShape() {
        fun need(present: Boolean, what: String, hint: String) {
            if (!present) issues.error(0, "Bài thiếu $what.", hint)
        }
        need(source.words.isNotEmpty(), "từ vựng", "Thêm mục TỪ.")
        need(source.grammar.isNotEmpty(), "điểm ngữ pháp", "Thêm mục NGỮ PHÁP.")
        need(source.grammar.any { it.exercises.isNotEmpty() }, "bài tập", "Thêm các dòng “điền:”, “xếp:”, “chọn:” dưới điểm ngữ pháp.")
        need(source.reading.isNotEmpty(), "bài đọc", "Thêm mục “ĐỌC: tên bài”.")
        need(source.readingQuestions.isNotEmpty(), "câu hỏi bài đọc", "Thêm dòng “hỏi: …” trong mục ĐỌC.")
        need(source.dialogue.isNotEmpty(), "bài nghe", "Thêm mục “NGHE: tên bài”.")
        need(source.listeningQuestions.isNotEmpty(), "câu hỏi bài nghe", "Thêm dòng “hỏi: …” trong mục NGHE.")
        need(source.phrases.isNotEmpty(), "câu luyện nói", "Thêm mục NÓI.")
    }

    // Words

    private fun word(line: WordLine) {
        val ja = line.ja
        if (ja.any { it.isKanji() } && line.kana.isEmpty()) {
            issues.error(line.line, "Từ $ja thiếu cách đọc.", "Ghi “$ja | cách đọc bằng kana | nghĩa”.")
            return
        }
        if (line.kana.any { it.isKanji() }) {
            issues.error(line.line, "Cách đọc của $ja còn chữ Hán: ${line.kana}.", "Cách đọc chỉ viết bằng kana.")
            return
        }
        if (lessonWords.any { it.ja == ja && it.kana == line.kana }) {
            issues.error(line.line, "Từ $ja được ghi hai lần.", "Bỏ một dòng.")
            return
        }
        line.wordClass?.let { wordClass ->
            if (!wordClass.fits(ja, line.kana)) {
                issues.error(line.line, "Từ $ja không hợp với “loại: ${wordClass.code}”.", classHint(wordClass))
                return
            }
        }
        val kanji = wordKanji(line) ?: return
        val word = Vocab(
            id = if (ja == line.kana) "v-$ja" else "v-$ja-${line.kana}",
            ja = ja,
            kana = line.kana,
            vi = line.vi,
            hanviet = line.hanviet,
            kanji = kanji,
            note = line.note,
            falseFriend = line.assumed?.let { FalseFriend(it, line.actual!!) },
            spellings = line.spellings,
            wordClass = line.wordClass,
        )
        val old = context.vocab.lastOrNull { it.ja == ja && it.kana == line.kana }
        if (old != null) {
            reuse(line, old, word)
            return
        }
        context.vocab.firstOrNull { it.ja == ja }?.let {
            issues.warn(line.line, "Từ $ja đã dạy với cách đọc ${it.kana}; ${line.kana} được tính là một từ khác.")
        }
        val untaught = ja.filter { it.isKanji() && it != '々' && it.toString() !in taughtChars }
        if (untaught.isNotEmpty()) {
            issues.warn(
                line.line, "Từ $ja có chữ Hán chưa dạy: ${untaught.toList().joinToString(" ")}.",
                "Thêm chữ vào mục CHỮ HÁN, hoặc viết từ bằng kana (cột đầu) và ghi chữ Hán sau “viết:”.",
            )
        }
        wordLines[word.id] = line.line
        newWords += word
        lessonWords += word
    }

    /** A word listed again keeps its first definition; saying something else about it is an error. */
    private fun reuse(line: WordLine, old: Vocab, word: Vocab) {
        val differs = buildList {
            if (word.vi != old.vi) add("nghĩa (“${old.vi}”)")
            if (word.hanviet != null && word.hanviet != old.hanviet) add("Hán Việt")
            if (word.note != null && word.note != old.note) add("ghi chú")
            if (word.falseFriend != null && word.falseFriend != old.falseFriend) add("bẫy")
            if (word.wordClass != null && word.wordClass != old.wordClass) add("loại")
        }
        if (differs.isNotEmpty()) {
            issues.error(
                line.line, "Từ ${word.ja} đã dạy ở bài trước với ${differs.joinToString()} khác.",
                "Bỏ dòng này, hoặc ghi giống hệt bài trước.",
            )
            return
        }
        issues.warn(line.line, "Từ ${word.ja} đã dạy ở bài trước; dùng lại từ đó.")
        wordLines[old.id] = line.line
        usedWords += old.id
        lessonWords += old
    }

    private fun classHint(wordClass: WordClass) = when (wordClass) {
        WordClass.GODAN -> "Động từ nhóm 1 ghi dạng từ điển, tận cùng là う つ る む ぶ ぬ く ぐ hoặc す: 行く, のむ."
        WordClass.ICHIDAN -> "Động từ nhóm 2 ghi dạng từ điển, tận cùng là る sau một âm hàng i hoặc e: 食べる, みる."
        WordClass.IRREGULAR -> "Nhóm 3 chỉ có する, 来る (くる) và từ tận cùng bằng する."
        WordClass.I_ADJECTIVE -> "Tính từ い ghi dạng từ điển, tận cùng là い: 高い, やすい."
        WordClass.NA_ADJECTIVE -> "Tính từ な ghi không kèm な: しずか."
    }

    private fun wordKanji(line: WordLine): List<WordKanji>? {
        val ja = line.ja
        val chars = ja.filter { it.isKanji() }.map { it.toString() }
        if (line.readings.isNotEmpty() && line.readings.size != chars.size) {
            issues.error(line.line, "“đọc:” của $ja cần đúng ${chars.size} phần, mỗi chữ Hán một phần.")
            return null
        }
        val readings: List<String?> = if (line.readings.isNotEmpty()) {
            var i = 0
            val joined = ja.map { if (it.isKanji()) line.readings[i++] else it.toString() }.joinToString("")
            if (hiragana(joined) != hiragana(line.kana)) {
                issues.error(line.line, "“đọc:” của $ja ghép lại thành $joined, khác ${line.kana}.")
                return null
            }
            line.readings
        } else {
            when (val split = ReadingSplitter.split(ja, line.kana, data)) {
                is ReadingSplitter.Result.Split -> {
                    split.guessed?.let {
                        issues.warn(
                            line.line,
                            "Cách đọc “${split.kana[it]}” của chữ ${chars[it]} trong $ja không có trong dữ liệu; suy ra từ phần còn lại.",
                            "Kiểm tra lại; nếu sai thì thêm “| đọc: …” (mỗi chữ Hán một phần).",
                        )
                    }
                    split.kana
                }
                ReadingSplitter.Result.Mismatch -> {
                    issues.error(line.line, "Cách đọc ${line.kana} không khớp với các chữ kana trong $ja.", "Kiểm tra cột cách đọc.")
                    return null
                }
                ReadingSplitter.Result.Ambiguous -> {
                    issues.warn(line.line, "Không biết chia cách đọc ${line.kana} cho từng chữ của $ja.", "Thêm “| đọc: …”, mỗi chữ Hán một phần.")
                    chars.map { null }
                }
                ReadingSplitter.Result.Whole -> {
                    issues.warn(line.line, "$ja đọc đặc biệt (${line.kana}), không chia theo từng chữ.")
                    chars.map { null }
                }
            }
        }
        val whole = line.hanviet?.lowercase()?.split(' ')?.filter { it.isNotEmpty() }
        val syllables = whole?.takeIf { it.size == ja.length && chars.size == ja.length }
        if (whole != null && syllables == null) {
            issues.warn(
                line.line, "Hán Việt “${line.hanviet}” không khớp số chữ của $ja.",
                "“hv:” chỉ dùng cho từ toàn chữ Hán, mỗi chữ một âm.",
            )
        }
        return chars.mapIndexed { i, char ->
            var hv = syllables?.get(i)
            if (hv != null) {
                val known = data[char]?.hv.orEmpty()
                if (known.isNotEmpty() && hv !in known) {
                    issues.warn(line.line, "Âm Hán Việt “$hv” của chữ $char không có trong dữ liệu (có: ${known.joinToString()}).")
                }
            } else {
                hv = chosenHanViet(if (char == "々") chars.getOrElse(i - 1) { char } else char, line.line)
            }
            WordKanji(char, readings[i], hv)
        }
    }

    private fun chosenHanViet(char: String, line: Int): String? {
        source.kanji.firstOrNull { it.char == char }?.hv?.let { return it }
        context.kanjiByChar[char]?.hv?.firstOrNull()?.let { return it }
        val known = data[char]?.hv.orEmpty()
        if (known.isEmpty()) {
            issues.warn(line, "Không có âm Hán Việt cho chữ $char.", "Thêm chữ này vào mục CHỮ HÁN kèm âm Hán Việt.")
        } else if (known.size > 1) {
            issues.warn(
                line, "Chữ $char có nhiều âm Hán Việt (${known.joinToString()}); đã lấy “${known[0]}”.",
                "Nếu cần âm khác, ghi “hv: …” cho từ toàn chữ Hán hoặc ở mục CHỮ HÁN.",
            )
        }
        return known.firstOrNull()
    }

    // Kanji

    private fun kanji(line: KanjiLine) {
        val char = line.char
        if (char in context.kanjiByChar) {
            issues.warn(line.line, "Chữ $char đã dạy ở bài trước; không dạy lại.")
            return
        }
        if (newKanji.any { it.char == char }) {
            issues.error(line.line, "Chữ $char được ghi hai lần.", "Bỏ một dòng.")
            return
        }
        val info = data[char]
        if (info == null) {
            issues.error(line.line, "Không có dữ liệu nét cho chữ $char (chỉ có chữ Hán thường dụng).", "Bỏ chữ này khỏi mục CHỮ HÁN.")
            return
        }
        val hv = line.hv ?: info.hv.firstOrNull()
        if (hv == null) {
            issues.error(line.line, "Dữ liệu không có âm Hán Việt cho chữ $char.", "Ghi “$char | âm Hán Việt | nghĩa”.")
            return
        }
        if (line.hv != null && info.hv.isNotEmpty() && line.hv !in info.hv) {
            issues.warn(line.line, "Âm Hán Việt “${line.hv}” của chữ $char không có trong dữ liệu (có: ${info.hv.joinToString()}).")
        }
        if (line.hv == null && info.hv.size > 1) {
            issues.warn(
                line.line, "Chữ $char có nhiều âm Hán Việt (${info.hv.joinToString()}); đã lấy “$hv”.",
                "Ghi âm muốn dạy ở cột thứ hai.",
            )
        }
        val vi = line.vi ?: (lessonWords + context.vocab).firstOrNull { it.ja == char }?.vi
        if (vi == null) {
            issues.error(line.line, "Chữ $char thiếu nghĩa tiếng Việt.", "Ghi “$char | $hv | nghĩa”.")
            return
        }
        val used = (lessonWords + context.vocab).flatMap { w -> w.kanji.filter { it.char == char }.mapNotNull { it.kana } }
            .map(::hiragana)
        newKanji += Kanji(
            id = "k-$char",
            char = char,
            hv = (listOf(hv) + info.hv).distinct(),
            vi = vi,
            on = readings(line, line.on, info.on, used, "on"),
            kun = readings(line, line.kun, info.kun, used, "kun"),
            strokes = info.paths.size,
            words = (context.vocab + lessonWords).filter { char in it.ja }.map { it.id }.distinct(),
        )
    }

    /** The author's choice, checked against the data; else two readings, those the words use first. */
    private fun readings(line: KanjiLine, chosen: List<String>?, known: List<String>, used: List<String>, kind: String): List<String> {
        fun plain(r: String) = r.replace(".", "").replace("-", "")
        fun stem(r: String) = r.substringBefore('.').replace("-", "")
        if (chosen != null) {
            chosen.filter { c -> known.none { plain(it) == plain(c) || stem(it) == c } }.forEach {
                issues.error(
                    line.line, "Âm $kind “$it” của chữ ${line.char} không có trong dữ liệu.",
                    "Các âm $kind: ${known.map(::plain).distinct().joinToString(" ").ifEmpty { "(không có)" }}",
                )
            }
            return chosen.map(::plain)
        }
        return known.sortedBy { if (stem(it) in used || plain(it) in used) 0 else 1 }.map(::plain).distinct().take(2)
    }

    // Sentences

    private fun nameTokens(): List<Token> = context.lessons.flatMap { it.allTokens() }.filter { it.kind == "name" }
        .map { it.copy(blank = false) }

    private fun names(): List<Token> = nameTokens() + source.names.mapNotNull { n ->
        if (n.name.any { it.isKanji() } && (n.kana == null || n.vi == null)) {
            issues.error(n.line, "Tên ${n.name} viết bằng chữ Hán nên cần cách đọc và nghĩa.", "Ví dụ: 田中 | たなか | Tanaka (họ người Nhật)")
            return@mapNotNull null
        }
        Token(n.name, kind = "name", role = "tên người", kana = n.kana, vi = n.vi, spellings = n.spellings)
    }

    private fun glossed(): List<Token> = context.lessons.flatMap { it.allTokens() }
        .filter { it.vocab == null && it.kind == null && it.vi != null }
        .map { it.copy(blank = false) }

    private fun say(line: Int, text: String): List<Token> {
        val result = tokenizer.tokenize(text)
        result.problems.forEach { issues.error(line, it) }
        warnForms(line, result)
        result.unknown.forEach { chunk ->
            val han = chunk.filter { it.isKanji() && it != '々' && it.toString() !in taughtChars }
            if (han.isEmpty()) {
                issues.warn(
                    line, "Từ chưa dạy hoặc chưa tách được: “$chunk”.",
                    "Thêm vào mục TỪ (tên người thì mục TÊN), hoặc ghi ngay trong câu: [$chunk:cách đọc:nghĩa].",
                )
            }
        }
        result.tokens.forEach { token ->
            token.vocab?.let { usedWords += it }
            val glossed = token.vocab != null || token.kana != null
            val han = token.t.filter { it.isKanji() && it != '々' && it.toString() !in taughtChars }
            if (!glossed && han.isNotEmpty()) {
                issues.error(
                    line, "Chữ Hán ${han.toList().distinct().joinToString(" ")} trong “${token.t}” chưa dạy và chưa có chú giải.",
                    "Ghi [${token.t}:cách đọc:nghĩa] ngay trong câu, hoặc thêm từ vào mục TỪ.",
                )
            }
        }
        if (result.tokens.isEmpty()) issues.error(line, "Câu trống.")
        return result.tokens
    }

    /** Two words may share a form, such as きます of きる and くる; only one reading of it is kept. */
    private fun warnForms(line: Int, result: Tokenizer.Result) {
        result.ambiguous.forEach {
            issues.warn(line, it, "Kiểm tra từ được hiểu có đúng không; nếu sai thì đổi câu.")
        }
    }

    private fun id(kind: String, line: Int, vararg key: String, repeats: Boolean = false): String {
        val base = "$prefix-$kind" + shortHash(*key.map { it.filterNot(Char::isWhitespace) }.toTypedArray())
        var id = base
        var n = 2
        while (!ids.add(id)) {
            if (!repeats) issues.warn(line, "Mục này trùng nội dung với một mục ở trên.", "Sửa hoặc bỏ bớt một dòng.")
            id = "$base-${n++}"
        }
        return id
    }

    private fun grammar(block: GrammarBlock): GrammarPoint {
        if (block.explanation.isEmpty()) issues.error(block.line, "Điểm “${block.title}” thiếu dòng “giải thích:”.")
        if (block.examples.isEmpty()) issues.warn(block.line, "Điểm “${block.title}” chưa có câu ví dụ.")
        if (block.exercises.isEmpty()) issues.warn(block.line, "Điểm “${block.title}” chưa có bài tập.")
        val pattern = PART.findAll(block.pattern ?: block.title).map {
            val text = it.groupValues[1]
            PatternPart(text, it.groupValues[2].ifEmpty { null }, slot = SLOT.matches(text))
        }.toList()
        return GrammarPoint(
            id = id("g", block.line, block.title),
            title = block.title,
            meaning = block.meaning,
            pattern = pattern,
            explanation = block.explanation,
            extension = block.extension,
            examples = block.examples.map { Sentence(say(it.line, it.ja), it.vi) },
        )
    }

    // Exercises

    private fun exercise(line: ExerciseLine, grammar: String): Exercise? = when (line) {
        is ExerciseLine.Particle -> particle(line, grammar)
        is ExerciseLine.Order -> order(line, grammar)
        is ExerciseLine.Choice -> choice(line, grammar)
    }

    /** じゃ and では say the same, so one cannot be right and the other wrong. */
    private fun same(text: String) = text.filterNot { it in Tokenizer.PUNCTUATION || it.isWhitespace() }.replace("では", "じゃ")

    private fun particle(line: ExerciseLine.Particle, grammar: String): Exercise? {
        val blanks = BLANK.findAll(line.ja).toList()
        if (blanks.size != 1) {
            issues.error(line.line, "Bài điền cần đúng một chỗ trống, ghi đáp án trong ngoặc: 私(は)学生です。")
            return null
        }
        val blank = blanks[0]
        val answers = blank.groupValues[1].split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (answers.isEmpty()) {
            issues.error(line.line, "Chỗ trống chưa có đáp án.")
            return null
        }
        val listed = line.options
        if (listed.distinct().size != listed.size) issues.error(line.line, "Các lựa chọn bị trùng nhau.")
        val distractors = listed.filter { it !in answers }
        if (distractors.isEmpty()) {
            issues.error(line.line, "Bài điền cần ít nhất một lựa chọn sai.")
            return null
        }
        distractors.filter { d -> answers.any { same(it) == same(d) } }.forEach {
            issues.error(line.line, "Lựa chọn sai “$it” cũng chính là đáp án.", "Đổi lựa chọn đó.")
        }
        fun half(text: String) = if (text.isBlank()) emptyList() else say(line.line, text)
        val answer = tokenizer.tokenize(answers[0])
        warnForms(line.line, answer)
        val word = answer.tokens.singleOrNull() ?: Token(answers[0])
        word.vocab?.let { usedWords += it }
        val ja = half(line.ja.substring(0, blank.range.first)) + word.copy(blank = true) +
            half(line.ja.substring(blank.range.last + 1))
        val id = id("e", line.line, "particle", line.ja)
        return ParticleExercise(
            id, grammar, line.vi, ja, (answers + distractors).distinct().shuffledBy(id), answers, line.explanation,
        )
    }

    private fun order(line: ExerciseLine.Order, grammar: String): Exercise? {
        val sentences = line.sentences.map { s -> say(line.line, s).filterNot { it.isPunctuation() } }
        val model = sentences[0]
        if (model.size < 2) {
            issues.error(line.line, "Câu xếp cần ít nhất hai mảnh.", "Dùng dấu cách trong câu để tách mảnh.")
            return null
        }
        val texts = sentences.map { s -> s.map { it.t } }
        if (texts.any { it.sorted() != texts[0].sorted() }) {
            issues.error(
                line.line, "Câu sau “cũng:” không dùng đúng các mảnh của câu mẫu (${texts[0].joinToString(" / ")}).",
                "Chỉ được đổi thứ tự các mảnh.",
            )
            return null
        }
        val id = id("e", line.line, "order", line.sentences[0])
        var tiles = model.shuffledBy(id)
        var tries = 0
        while (tiles.map { it.t } in texts && tries < 50) tiles = model.shuffledBy("$id/${++tries}")
        val answers = texts.distinct().map { order ->
            val free = tiles.indices.toMutableList()
            order.map { text -> free.first { tiles[it].t == text }.also { free.remove(it) } }
        }
        return OrderExercise(id, grammar, line.vi, tiles, answers, line.explanation)
    }

    private fun choice(line: ExerciseLine.Choice, grammar: String): Exercise? {
        val right = line.options.filter { it.second }.map { it.first }
        if (right.isEmpty() || right.size == line.options.size) {
            issues.error(line.line, "Đánh dấu * trước câu đúng; phải có cả câu đúng và câu sai.")
            return null
        }
        if (line.options.map { same(it.first) }.distinct().size != line.options.size) {
            issues.error(line.line, "Có hai lựa chọn giống nhau (じゃ và では tính là một).", "Lựa chọn sai không được trùng đáp án.")
        }
        val id = id("e", line.line, "choice", line.vi, right.joinToString())
        val shuffled = line.options.shuffledBy(id)
        return ChoiceExercise(
            id, grammar, line.vi,
            shuffled.map { say(line.line, it.first) },
            shuffled.indices.filter { shuffled[it].second },
            line.explanation,
        )
    }

    // Reading and listening

    private fun questions(scope: String, lines: List<QuestionLine>, evidence: List<String>): List<Question> = lines.mapNotNull { q ->
        val id = id("q", q.line, scope, q.vi, q.options.filter { it.second }.joinToString { it.first })
        if (q.options.count { it.second } != 1) {
            issues.error(q.line, "Mỗi câu hỏi cần đúng một đáp án có dấu *.")
            return@mapNotNull null
        }
        if (q.options.map { same(it.first).lowercase() }.distinct().size != q.options.size) {
            issues.error(q.line, "Các đáp án của câu hỏi bị trùng.", "Đáp án sai không được trùng đáp án đúng.")
        }
        val at = q.evidence
        if (at == null || at !in 1..evidence.size) {
            issues.error(q.line, "Thiếu hoặc sai số câu chứa đáp án.", "Thêm “| câu 3 |” (từ 1 đến ${evidence.size}).")
            return@mapNotNull null
        }
        val shuffled = q.options.shuffledBy(id)
        Question(id, q.vi, shuffled.map { it.first }, shuffled.indexOfFirst { it.second }, evidence[at - 1], q.explanation)
    }

    private fun reading(): Reading {
        val sentences = source.reading.map { IdSentence(id("s", it.line, it.ja), say(it.line, it.ja), it.vi) }
        if (source.readingTitle.isEmpty() && sentences.isNotEmpty()) {
            issues.error(source.reading[0].line, "Bài đọc thiếu tên.", "Mở mục bằng “ĐỌC: tên bài”.")
        }
        return Reading(
            "r%02d".format(number), source.readingTitle, sentences,
            questions("r", source.readingQuestions, sentences.map { it.id }),
        )
    }

    private fun listening(): Listening {
        val speakers = source.dialogue.map { it.speaker }.distinct()
        if (speakers.size > 2) issues.warn(source.dialogue[0].line, "Bài nghe có hơn hai người nói; giọng đọc khó phân biệt.")
        val lines = source.dialogue.map {
            Line(id("l", it.line, it.speaker, it.ja, repeats = true), speakers.indexOf(it.speaker), say(it.line, it.ja), it.vi)
        }
        if (lines.isNotEmpty()) {
            val first = source.dialogue[0].line
            if (source.listeningTitle.isEmpty()) issues.error(first, "Bài nghe thiếu tên.", "Mở mục bằng “NGHE: tên bài”.")
            if (source.situation.isEmpty()) issues.error(first, "Bài nghe thiếu tình huống.", "Thêm dòng “cảnh: …”.")
        }
        return Listening(
            "h%02d".format(number), source.listeningTitle, source.situation, speakers, lines,
            questions("h", source.listeningQuestions, lines.map { it.id }),
        )
    }

    // Checks

    /** Kanji shown inside Vietnamese text cannot be tapped, so it should be known already. */
    private fun checkVietnamese() {
        val known = taughtChars + source.names.flatMap { n -> n.name.map { it.toString() } }
        fun check(line: Int, vararg texts: String?) {
            val han = texts.filterNotNull().joinToString("").filter { it.isKanji() && it != '々' && it.toString() !in known }
            if (han.isNotEmpty()) {
                issues.warn(line, "Phần tiếng Việt có chữ Hán chưa dạy: ${han.toList().distinct().joinToString(" ")}.", "Viết bằng kana.")
            }
        }
        source.words.forEach { check(it.line, it.vi, it.note, it.actual) }
        source.kanji.forEach { check(it.line, it.vi) }
        source.grammar.forEach { g ->
            check(g.line, g.title, g.meaning, g.explanation)
            g.examples.forEach { check(it.line, it.vi) }
            g.exercises.forEach { check(it.line, it.vi, it.explanation) }
        }
        (source.readingQuestions + source.listeningQuestions).forEach { q ->
            check(q.line, q.vi, q.explanation, q.options.joinToString { it.first })
        }
    }

    private fun validate(lesson: Lesson, strokes: Map<String, List<String>>) {
        val before = ContentValidator.validate(context).toSet()
        val after = ContentValidator.validate(context.plus(lesson, newWords, newKanji, strokes))
        after.filterNot { it in before }.forEach {
            issues.error(0, "Kiểm tra nội dung không qua: $it", "Xem lại mục có mã này.")
        }
    }

    private companion object {
        val PART = Regex("""([^\s(（]+)(?:\s*[(（]([^)）]*)[)）])?""")
        val SLOT = Regex("[A-Z][0-9]?")
        val BLANK = Regex("""[(（]([^()（）]*)[)）]""")
    }
}

internal fun Lesson.allTokens(): List<Token> = buildList {
    grammar.forEach { g -> g.examples.forEach { addAll(it.ja) } }
    exercises.forEach { e ->
        when (e) {
            is ParticleExercise -> addAll(e.ja)
            is OrderExercise -> addAll(e.tiles)
            is ChoiceExercise -> e.options.forEach { addAll(it) }
        }
    }
    reading.sentences.forEach { addAll(it.ja) }
    listening.lines.forEach { addAll(it.ja) }
    speaking.forEach { addAll(it.ja) }
}
