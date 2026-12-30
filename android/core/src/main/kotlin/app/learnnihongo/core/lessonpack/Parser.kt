package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.WordClass

/**
 * Reads the lesson format of docs/soan-bai-moi.md: one item per line, fields split by "|", sections
 * opened by a line holding only their name. Keywords work with or without Vietnamese marks.
 */
internal class Parser(private val issues: Issues) {
    private enum class Section { HEADER, WORDS, KANJI, NAMES, GRAMMAR, READING, LISTENING, SPEAKING }

    private val source = Source()
    private var section = Section.HEADER
    private var point: GrammarBlock? = null

    fun parse(text: String): Source {
        if ('\uFFFD' in text) {
            issues.error(0, "Tệp có ký tự hỏng, có lẽ không phải UTF-8.", "Lưu lại tệp với mã hoá UTF-8 rồi nạp lại.")
        }
        nfc(text.removePrefix("\uFEFF")).split("\r\n", "\n", "\r").forEachIndexed { index, raw ->
            val line = raw.replace('｜', '|').replace('：', ':').trim()
            // Code fences appear when a lesson is copied from an AI assistant.
            if (line.isEmpty() || line.startsWith("//") || line.startsWith("```")) return@forEachIndexed
            read(index + 1, line)
        }
        return source
    }

    private fun read(n: Int, line: String) {
        if (header(n, line) || openSection(line)) return
        when (section) {
            Section.HEADER -> issues.error(
                n, "Không hiểu dòng này ở phần đầu tệp: “$line”.",
                "Đầu tệp chỉ có “Bài N: tên”, “Genki: …”, “Minna: …”, sau đó là các mục TỪ, CHỮ HÁN, NGỮ PHÁP…",
            )
            Section.WORDS -> word(n, line)
            Section.KANJI -> kanji(n, line)
            Section.NAMES -> name(n, line)
            Section.GRAMMAR -> grammar(n, line)
            Section.READING -> reading(n, line)
            Section.LISTENING -> listening(n, line)
            Section.SPEAKING -> sentence(n, line)?.let { source.phrases += it }
        }
    }

    private fun header(n: Int, line: String): Boolean {
        LESSON.matchEntire(line)?.let {
            if (source.numberLine > 0) {
                issues.error(n, "Mỗi tệp chỉ có một bài.", "Tách mỗi bài thành một tệp riêng.")
            }
            source.number = it.groupValues[1].toIntOrNull() ?: 0
            source.numberLine = n
            source.title = it.groupValues[2].trim()
            return true
        }
        CHAPTERS.matchEntire(line)?.let {
            val chapters = Regex("\\d+").findAll(it.groupValues[2]).mapNotNull { m -> m.value.toIntOrNull() }.toList()
            if (it.groupValues[1].lowercase() == "genki") source.genki = chapters else source.minna = chapters
            return true
        }
        return false
    }

    private fun openSection(line: String): Boolean {
        if ('|' in line) return false
        val bare = line.trimStart('#', '=', ' ').trimEnd('=', ' ')
        val name = fold(bare.substringBefore(':'))
        val rest = bare.substringAfter(':', "").trim()
        val found = SECTIONS[name] ?: return false
        // "nghĩa: …" and the like never start a line, but "Tên: …" could be a speaker.
        if (rest.isNotEmpty() && found != Section.READING && found != Section.LISTENING) return false
        section = found
        point = null
        if (found == Section.READING && rest.isNotEmpty()) source.readingTitle = rest
        if (found == Section.LISTENING && rest.isNotEmpty()) source.listeningTitle = rest
        return true
    }

    private fun fields(line: String): List<String> = line.split('|').map { it.trim() }

    /** "key: value" to (folded key, value), else null. */
    private fun keyed(field: String): Pair<String, String>? {
        val at = field.indexOf(':')
        if (at <= 0) return null
        return fold(field.substring(0, at)) to field.substring(at + 1).trim()
    }

    private fun list(value: String): List<String> = value.split(' ', '\u3000', ',', '、').filter { it.isNotEmpty() }

    private fun word(n: Int, line: String) {
        val all = fields(line)
        val positional = all.takeWhile { keyed(it)?.first !in WORD_KEYS }
        val kana: String
        val vi: String
        when {
            positional.size == 2 && positional[0].none { it.isHan() } -> {
                kana = positional[0]
                vi = positional[1]
            }
            positional.size == 3 -> {
                kana = positional[1].ifEmpty { positional[0].takeIf { ja -> ja.none { it.isHan() } }.orEmpty() }
                vi = positional[2]
            }
            else -> {
                issues.error(
                    n, "Dòng từ vựng cần dạng “chữ | cách đọc | nghĩa”: “$line”.",
                    "Ví dụ: 学生 | がくせい | sinh viên. Từ viết toàn kana có thể ghi: これ | cái này.",
                )
                return
            }
        }
        val word = WordLine(n, positional[0], kana, vi)
        all.drop(positional.size).forEach { field ->
            val (key, value) = keyed(field) ?: ("" to field)
            when (key) {
                "ghi chu" -> word.note = value
                "bay" -> {
                    val parts = value.split("->", "→")
                    if (parts.size == 2 && parts.all { it.isNotBlank() }) {
                        word.assumed = parts[0].trim()
                        word.actual = parts[1].trim()
                    } else {
                        issues.error(n, "Ghi chú bẫy cần dạng “bẫy: người Việt tưởng -> nghĩa thật”.")
                    }
                }
                "hv", "han viet" -> word.hanviet = value
                "viet" -> word.spellings = list(value)
                "doc" -> word.readings = list(value)
                "loai" -> {
                    val code = plain(value)
                    word.wordClass = WordClass.entries.firstOrNull { plain(it.code) == code }
                    if (word.wordClass == null) {
                        issues.error(
                            n, "Không hiểu “loại: $value” của từ ${word.ja}.",
                            "Chỉ dùng: ${WordClass.entries.joinToString { "loại: ${it.code}" }}.",
                        )
                    }
                }
                else -> issues.error(
                    n, "Không hiểu phần “$field” của từ ${word.ja}.",
                    "Sau nghĩa chỉ dùng: ghi chú: …, bẫy: … -> …, hv: …, viết: …, đọc: …, loại: …",
                )
            }
        }
        if (word.ja.isEmpty() || word.vi.isEmpty()) {
            issues.error(n, "Từ vựng thiếu chữ hoặc nghĩa.", "Ví dụ: 学生 | がくせい | sinh viên.")
            return
        }
        source.words += word
    }

    /** No marks and no spaces, so "dong1" is "động 1". */
    private fun plain(value: String) = fold(value.replace('\u3000', ' ')).replace(" ", "")

    private fun kanji(n: Int, line: String) {
        val all = fields(line)
        val positional = all.takeWhile { keyed(it)?.first !in KANJI_KEYS }
        if (positional.isEmpty() || positional[0].length != 1 || !positional[0][0].isHan() || positional.size > 3) {
            issues.error(
                n, "Dòng chữ Hán cần dạng “chữ | âm Hán Việt | nghĩa”: “$line”.",
                "Ví dụ: 学 | học | học. Mỗi dòng một chữ; âm Hán Việt và nghĩa có thể để trống.",
            )
            return
        }
        var hv = positional.getOrNull(1)?.ifEmpty { null }
        var vi = positional.getOrNull(2)?.ifEmpty { null }
        var on: List<String>? = null
        var kun: List<String>? = null
        all.drop(positional.size).forEach { field ->
            val (key, value) = keyed(field) ?: ("" to field)
            when (key) {
                "hv", "han viet" -> hv = value
                "nghia" -> vi = value
                "on" -> on = list(value).map(::hiragana)
                "kun" -> kun = list(value).map(::hiragana)
                else -> issues.error(n, "Không hiểu phần “$field” của chữ ${positional[0]}.", "Dùng: hv: …, nghĩa: …, on: …, kun: …")
            }
        }
        source.kanji += KanjiLine(n, positional[0], hv?.lowercase(), vi, on, kun)
    }

    private fun name(n: Int, line: String) {
        val all = fields(line)
        val positional = all.takeWhile { keyed(it)?.first != "viet" }
        val spellings = all.drop(positional.size).flatMap { field ->
            val (key, value) = keyed(field) ?: ("" to field)
            if (key == "viet") {
                list(value)
            } else {
                issues.error(n, "Không hiểu phần “$field” của tên.", "Dùng: tên | cách đọc | nghĩa | viết: …")
                emptyList()
            }
        }
        if (positional.isEmpty() || positional[0].isEmpty() || positional.size > 3) {
            issues.error(n, "Dòng tên riêng cần dạng “tên | cách đọc | nghĩa”.", "Tên viết bằng kana chỉ cần một mình tên đó.")
            return
        }
        source.names += NameLine(
            n, positional[0], positional.getOrNull(1)?.ifEmpty { null }, positional.getOrNull(2)?.ifEmpty { null }, spellings,
        )
    }

    private fun sentence(n: Int, line: String): SentenceLine? {
        val all = fields(line)
        if (all.size != 2 || all.any { it.isEmpty() }) {
            issues.error(n, "Câu cần dạng “câu tiếng Nhật | nghĩa tiếng Việt”: “$line”.", "Ví dụ: 学生です。 | Tôi là sinh viên.")
            return null
        }
        return SentenceLine(n, all[0], all[1])
    }

    private fun grammar(n: Int, line: String) {
        if (line.startsWith("*")) {
            val all = fields(line.removePrefix("*").trim())
            if (all.size != 2 || all.any { it.isEmpty() }) {
                issues.error(n, "Điểm ngữ pháp cần dạng “* tên mẫu | nghĩa”.", "Ví dụ: * A は B です | A là B")
                point = null
                return
            }
            point = GrammarBlock(n, all[0], all[1]).also { source.grammar += it }
            return
        }
        val current = point
        if (current == null) {
            issues.error(n, "Dòng này chưa thuộc điểm ngữ pháp nào.", "Mở mỗi điểm bằng một dòng “* A は B です | A là B”.")
            return
        }
        val key = keyed(line.substringBefore('|').trim())
        val body = line.substringAfter(':').trim()
        when (key?.first) {
            "mau" -> {
                current.pattern = body
                current.patternLine = n
            }
            "giai thich" -> current.explanation = listOf(current.explanation, body).filter { it.isNotEmpty() }.joinToString(" ")
            "dien" -> particle(n, body)?.let { current.exercises += it }
            "xep" -> order(n, body)?.let { current.exercises += it }
            "chon" -> choice(n, body)?.let { current.exercises += it }
            else -> if (fold(line) == "mo rong") {
                current.extension = true
            } else {
                sentence(n, line)?.let { current.examples += it }
            }
        }
    }

    /** Splits an exercise line into its plain fields and the explanation after "vì:". */
    private fun explained(n: Int, body: String): Pair<List<String>, Map<String, List<String>>> {
        val plain = mutableListOf<String>()
        val keys = mutableMapOf<String, MutableList<String>>()
        fields(body).forEach { field ->
            val pair = keyed(field)
            if (pair != null && pair.first in KEYS) keys.getOrPut(pair.first) { mutableListOf() } += pair.second
            else plain += field
        }
        if (keys["vi"]?.firstOrNull().isNullOrEmpty()) {
            issues.error(n, "Thiếu lời giải thích.", "Thêm “| vì: …” ở cuối dòng.")
        }
        return plain to keys
    }

    private fun Map<String, List<String>>.why(): String = get("vi")?.joinToString(" ").orEmpty()

    private fun particle(n: Int, body: String): ExerciseLine? {
        val (plain, keys) = explained(n, body)
        if (plain.size != 3 || plain.any { it.isEmpty() }) {
            issues.error(n, "Bài điền cần dạng “điền: câu có (đáp án) | các lựa chọn | nghĩa | vì: …”.", "Ví dụ: điền: 私(は)学生です。 | の も を | Tôi là sinh viên. | vì: …")
            return null
        }
        return ExerciseLine.Particle(n, plain[0], list(plain[1]), plain[2], keys.why())
    }

    private fun order(n: Int, body: String): ExerciseLine? {
        val (plain, keys) = explained(n, body)
        if (plain.size != 2 || plain.any { it.isEmpty() }) {
            issues.error(n, "Bài xếp câu cần dạng “xếp: câu đúng | nghĩa | vì: …”.", "Thêm “| cũng: câu khác” nếu có trật tự khác cũng đúng.")
            return null
        }
        return ExerciseLine.Order(n, listOf(plain[0]) + keys["cung"].orEmpty(), plain[1], keys.why())
    }

    private fun options(fields: List<String>): List<Pair<String, Boolean>> =
        fields.map { if (it.startsWith("*")) it.drop(1).trim() to true else it to false }

    private fun choice(n: Int, body: String): ExerciseLine? {
        val (plain, keys) = explained(n, body)
        if (plain.size < 3 || plain.any { it.isEmpty() || it == "*" }) {
            issues.error(n, "Bài chọn câu cần dạng “chọn: nghĩa | *câu đúng | câu sai | câu sai | vì: …”.")
            return null
        }
        return ExerciseLine.Choice(n, plain[0], options(plain.drop(1)), keys.why())
    }

    private fun question(n: Int, line: String): QuestionLine? {
        val (plain, keys) = explained(n, line.substringAfter(':').trim())
        var evidence = keys["cau"]?.firstOrNull()?.toIntOrNull()
        val rest = plain.filterNot { field ->
            val match = EVIDENCE.matchEntire(fold(field))
            if (match != null) evidence = match.groupValues[1].toIntOrNull()
            match != null
        }
        if (rest.size < 3 || rest.any { it.isEmpty() || it == "*" }) {
            issues.error(n, "Câu hỏi cần dạng “hỏi: câu hỏi | *đáp án đúng | đáp án sai | câu 3 | vì: …”.")
            return null
        }
        return QuestionLine(n, rest[0], options(rest.drop(1)), evidence, keys.why())
    }

    private fun isQuestion(line: String) = keyed(line.substringBefore('|'))?.first == "hoi"

    private fun reading(n: Int, line: String) {
        if (isQuestion(line)) {
            question(n, line)?.let { source.readingQuestions += it }
        } else {
            sentence(n, line)?.let { source.reading += it }
        }
    }

    private fun listening(n: Int, line: String) {
        if (isQuestion(line)) {
            question(n, line)?.let { source.listeningQuestions += it }
            return
        }
        val key = keyed(line.substringBefore('|'))
        if (key == null) {
            issues.error(n, "Câu thoại cần dạng “Tên: câu tiếng Nhật | nghĩa”: “$line”.")
            return
        }
        if (key.first == "canh" && '|' !in line) {
            source.situation = key.second
            return
        }
        val speaker = line.substringBefore(':').trim()
        sentence(n, line.substringAfter(':').trim())?.let { source.dialogue += DialogueLine(n, speaker, it.ja, it.vi) }
    }

    private fun Char.isHan(): Boolean = this in '\u3400'..'\u4DBF' || this in '\u4E00'..'\u9FFF' || this == '々'

    private companion object {
        val LESSON = Regex("""(?i)^#*\s*(?:bài|bai)\s+(\d+)\s*[:.\-–]\s*(.+)$""")
        val CHAPTERS = Regex("""(?i)^(genki|minna)\s*[:=]?\s*([\d ,]+)$""")
        val EVIDENCE = Regex("""cau (\d+)""")
        val KEYS = setOf("vi", "cung", "cau")
        val WORD_KEYS = setOf("ghi chu", "bay", "hv", "han viet", "viet", "doc", "loai")
        val KANJI_KEYS = setOf("hv", "han viet", "nghia", "on", "kun")
        val SECTIONS = mapOf(
            "tu" to Section.WORDS, "tu vung" to Section.WORDS,
            "chu han" to Section.KANJI, "kanji" to Section.KANJI,
            "ten" to Section.NAMES, "ten rieng" to Section.NAMES,
            "ngu phap" to Section.GRAMMAR,
            "doc" to Section.READING,
            "nghe" to Section.LISTENING,
            "noi" to Section.SPEAKING,
        )
    }
}
