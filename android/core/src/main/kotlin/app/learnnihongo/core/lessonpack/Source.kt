package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.WordClass

/** A lesson file as written, before anything is looked up. Every item keeps its line for messages. */
internal data class Source(
    var number: Int = 0,
    var numberLine: Int = 0,
    var title: String = "",
    var genki: List<Int> = emptyList(),
    var minna: List<Int> = emptyList(),
    val words: MutableList<WordLine> = mutableListOf(),
    val kanji: MutableList<KanjiLine> = mutableListOf(),
    val names: MutableList<NameLine> = mutableListOf(),
    val grammar: MutableList<GrammarBlock> = mutableListOf(),
    var readingTitle: String = "",
    val reading: MutableList<SentenceLine> = mutableListOf(),
    val readingQuestions: MutableList<QuestionLine> = mutableListOf(),
    var listeningTitle: String = "",
    var situation: String = "",
    val dialogue: MutableList<DialogueLine> = mutableListOf(),
    val listeningQuestions: MutableList<QuestionLine> = mutableListOf(),
    val phrases: MutableList<SentenceLine> = mutableListOf(),
)

internal data class WordLine(
    val line: Int,
    val ja: String,
    val kana: String,
    val vi: String,
    var note: String? = null,
    var assumed: String? = null,
    var actual: String? = null,
    var hanviet: String? = null,
    var spellings: List<String> = emptyList(),
    /** Reading of each kanji, in order, when the author states it. */
    var readings: List<String> = emptyList(),
    var wordClass: WordClass? = null,
)

internal data class KanjiLine(
    val line: Int,
    val char: String,
    val hv: String? = null,
    val vi: String? = null,
    var on: List<String>? = null,
    var kun: List<String>? = null,
)

internal data class NameLine(
    val line: Int,
    val name: String,
    val kana: String?,
    val vi: String?,
    val spellings: List<String>,
)

internal data class SentenceLine(val line: Int, val ja: String, val vi: String)

internal data class DialogueLine(val line: Int, val speaker: String, val ja: String, val vi: String)

internal data class GrammarBlock(
    val line: Int,
    val title: String,
    val meaning: String,
    var pattern: String? = null,
    var patternLine: Int = 0,
    var explanation: String = "",
    var extension: Boolean = false,
    val examples: MutableList<SentenceLine> = mutableListOf(),
    val exercises: MutableList<ExerciseLine> = mutableListOf(),
)

internal sealed interface ExerciseLine {
    val line: Int
    val vi: String
    val explanation: String

    data class Particle(
        override val line: Int,
        /** The sentence with the answer in round brackets. */
        val ja: String,
        val options: List<String>,
        override val vi: String,
        override val explanation: String,
    ) : ExerciseLine

    data class Order(
        override val line: Int,
        /** The model order first, then other accepted orders. */
        val sentences: List<String>,
        override val vi: String,
        override val explanation: String,
    ) : ExerciseLine

    data class Choice(
        override val line: Int,
        override val vi: String,
        /** Text to right or wrong. */
        val options: List<Pair<String, Boolean>>,
        override val explanation: String,
    ) : ExerciseLine
}

internal data class QuestionLine(
    val line: Int,
    val vi: String,
    val options: List<Pair<String, Boolean>>,
    /** 1-based number of the sentence or line that holds the answer. */
    val evidence: Int?,
    val explanation: String,
)
