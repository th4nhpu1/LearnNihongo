package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Kanji
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Vocab

/** Only what the lessons before [number] taught: what lesson [number] is compiled against. */
fun Content.before(number: Int): Content = keeping(lessons.filter { it.number < number })

/** This content reduced to [kept] and the words and kanji those lessons list. */
fun Content.keeping(kept: List<Lesson>): Content {
    val wordIds = kept.flatMapTo(HashSet()) { it.vocab }
    val kanjiIds = kept.flatMapTo(HashSet()) { it.kanji }
    val words = vocab.filter { it.id in wordIds }
    val taught = kanji.filter { it.id in kanjiIds }.map { k -> k.copy(words = k.words.filter { it in wordIds }) }
    return Content(kept, words, taught, strokes.filterKeys { char -> taught.any { it.char == char } })
}

/** Adds one lesson; an entry with an id that is already present replaces it in place. */
fun Content.plus(lesson: Lesson, words: List<Vocab>, taught: List<Kanji>, paths: Map<String, List<String>>): Content {
    val allWords = (vocab.associateBy { it.id } + words.associateBy { it.id }).values.toList()
    val allKanji = (kanji.associateBy { it.id } + taught.associateBy { it.id }).values.map { k ->
        val more = words.filter { k.char in it.ja }.map { it.id }
        if (more.isEmpty()) k else k.copy(words = (k.words + more).distinct())
    }
    return Content(
        (lessons.filterNot { it.id == lesson.id } + lesson).sortedBy { it.number },
        allWords,
        allKanji,
        strokes + paths,
    )
}
