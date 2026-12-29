package app.learnnihongo.core.content

import java.text.Normalizer

/** Checks the rules the app relies on. Returns one line per problem; empty means the content is good. */
object ContentValidator {
    fun validate(content: Content): List<String> = Check(content).run()

    private class Check(private val content: Content) {
        private val problems = mutableListOf<String>()
        private val ids = mutableSetOf<String>()

        fun run(): List<String> {
            content.vocab.forEach(::vocab)
            content.kanji.forEach(::kanji)
            val taught = mutableSetOf<String>()
            content.lessons.sortedBy { it.number }.forEach { lesson ->
                lesson.kanji.forEach { id -> content.kanjiById[id]?.let { taught += it.char } }
                lesson(lesson, taught)
            }
            return problems
        }

        private fun report(where: String, what: String) {
            problems += "$where: $what"
        }

        private fun unique(id: String, scope: String = "") {
            if (!ids.add("$scope/$id")) report(id, "duplicate id")
        }

        private fun nfc(where: String, vararg texts: String?) {
            texts.filterNotNull().forEach {
                if (!Normalizer.isNormalized(it, Normalizer.Form.NFC)) report(where, "text is not NFC: $it")
            }
        }

        private fun vocab(v: Vocab) {
            unique(v.id)
            nfc(v.id, v.ja, v.kana, v.vi, v.hanviet, v.note, v.falseFriend?.assumed, v.falseFriend?.actual)
            spellings(v.id, v.spellings)
            v.kanji.forEach {
                if (it.char.length != 1 || it.char !in v.ja) report(v.id, "kanji '${it.char}' is not in ${v.ja}")
                nfc(v.id, it.hv)
            }
        }

        /** Only compared with what a recogniser heard, so untaught kanji are fine here. */
        private fun spellings(where: String, spellings: List<String>) {
            nfc(where, *spellings.toTypedArray())
            if (spellings.any { it.isBlank() }) report(where, "blank spelling")
        }

        private fun kanji(k: Kanji) {
            unique(k.id)
            nfc(k.id, k.vi, *k.hv.toTypedArray())
            if (k.char.length != 1) report(k.id, "char must be one character")
            if (k.hv.isEmpty()) report(k.id, "no Hán Việt")
            k.words.filter { it !in content.vocabById }.forEach { report(k.id, "unknown word $it") }
        }

        private fun lesson(lesson: Lesson, taught: Set<String>) {
            unique(lesson.id)
            nfc(lesson.id, lesson.title)
            lesson.vocab.filter { it !in content.vocabById }.forEach { report(lesson.id, "unknown vocab $it") }
            lesson.kanji.forEach { id ->
                val kanji = content.kanjiById[id]
                if (kanji == null) {
                    report(lesson.id, "unknown kanji $id")
                } else {
                    val strokes = content.strokes[kanji.char]
                    when {
                        strokes == null -> report(id, "no strokes for ${kanji.char}")
                        strokes.size != kanji.strokes ->
                            report(id, "${strokes.size} stroke paths, expected ${kanji.strokes}")
                    }
                }
            }
            val grammarIds = lesson.grammar.map { it.id }.toSet()
            lesson.grammar.forEach { g ->
                unique(g.id)
                nfc(g.id, g.title, g.meaning, g.explanation)
                g.examples.forEachIndexed { i, s -> sentence("${g.id} example ${i + 1}", s.ja, s.vi, taught) }
            }
            lesson.exercises.forEach { exercise(it, grammarIds, taught) }

            unique(lesson.reading.id)
            lesson.reading.sentences.forEach {
                unique(it.id, lesson.reading.id)
                sentence("${lesson.reading.id}/${it.id}", it.ja, it.vi, taught)
            }
            questions(lesson.reading.id, lesson.reading.questions, lesson.reading.sentences.map { it.id })

            val listening = lesson.listening
            unique(listening.id)
            nfc(listening.id, listening.title, listening.situation)
            listening.lines.forEach {
                unique(it.id, listening.id)
                if (it.speaker !in listening.speakers.indices) report("${listening.id}/${it.id}", "unknown speaker")
                sentence("${listening.id}/${it.id}", it.ja, it.vi, taught)
            }
            questions(listening.id, listening.questions, listening.lines.map { it.id })

            lesson.speaking.forEach {
                unique(it.id, lesson.id)
                sentence(it.id, it.ja, it.vi, taught)
            }
        }

        private fun questions(owner: String, questions: List<Question>, evidenceIds: List<String>) {
            questions.forEach { q ->
                val where = "$owner/${q.id}"
                unique(q.id, owner)
                nfc(where, q.vi, q.explanation, *q.options.toTypedArray())
                if (q.answer !in q.options.indices) report(where, "answer ${q.answer} is not an option")
                if (q.evidence !in evidenceIds) report(where, "unknown evidence ${q.evidence}")
            }
        }

        private fun exercise(e: Exercise, grammarIds: Set<String>, taught: Set<String>) {
            unique(e.id)
            nfc(e.id, e.vi, e.explanation)
            if (e.grammar !in grammarIds) report(e.id, "unknown grammar ${e.grammar}")
            when (e) {
                is ParticleExercise -> {
                    tokens(e.id, e.ja, taught)
                    if (e.ja.count { it.blank } != 1) report(e.id, "needs exactly one blank token")
                    if (e.answers.isEmpty()) report(e.id, "no answer")
                    e.answers.filter { it !in e.options }.forEach { report(e.id, "answer $it is not an option") }
                }
                is OrderExercise -> {
                    tokens(e.id, e.tiles, taught)
                    if (e.answers.isEmpty()) report(e.id, "no answer")
                    e.answers.filter { it.sorted() != e.tiles.indices.toList() }
                        .forEach { report(e.id, "answer $it does not use every tile once") }
                }
                is ChoiceExercise -> {
                    e.options.forEach { tokens(e.id, it, taught) }
                    if (e.answers.isEmpty()) report(e.id, "no answer")
                    e.answers.filter { it !in e.options.indices }.forEach { report(e.id, "answer $it is not an option") }
                }
            }
        }

        private fun sentence(where: String, ja: List<Token>, vi: String, taught: Set<String>) {
            if (ja.isEmpty()) report(where, "empty sentence")
            nfc(where, vi)
            tokens(where, ja, taught)
        }

        /** Every kanji shown is taught in this or an earlier lesson, or the token is glossed. */
        private fun tokens(where: String, tokens: List<Token>, taught: Set<String>) {
            tokens.forEach { token ->
                nfc(where, token.t, token.vi, token.role)
                spellings(where, token.spellings)
                if (token.t.isEmpty()) report(where, "empty token")
                if (token.vocab != null && token.vocab !in content.vocabById) {
                    report(where, "unknown vocab ${token.vocab}")
                }
                val glossed = token.vocab != null || token.kana != null
                token.t.filter { it.isKanji() && it != '々' }.forEach { c ->
                    if (!glossed && c.toString() !in taught) report(where, "kanji $c is neither taught nor glossed")
                }
            }
        }
    }
}
