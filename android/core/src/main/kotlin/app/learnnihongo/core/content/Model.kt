package app.learnnihongo.core.content

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

/** One piece of a Japanese sentence. The spoken text is every [t] joined. */
@Serializable
data class Token(
    val t: String,
    val vocab: String? = null,
    val kind: String? = null,
    val role: String? = null,
    val kana: String? = null,
    val vi: String? = null,
    val blank: Boolean = false,
    /** Further ways a speech recogniser may write this token. Never shown. */
    val spellings: List<String> = emptyList(),
)

fun List<Token>.spokenText(): String = joinToString("") { it.t }

@Serializable
data class Lesson(
    val id: String,
    val number: Int,
    val title: String,
    val genki: List<Int> = emptyList(),
    val minna: List<Int> = emptyList(),
    val vocab: List<String>,
    val kanji: List<String>,
    val grammar: List<GrammarPoint>,
    val exercises: List<Exercise>,
    val reading: Reading,
    val listening: Listening,
    val speaking: List<Phrase>,
)

@Serializable
data class GrammarPoint(
    val id: String,
    val title: String,
    val meaning: String,
    val pattern: List<PatternPart>,
    val explanation: String,
    val extension: Boolean = false,
    val examples: List<Sentence>,
)

@Serializable
data class PatternPart(val text: String, val role: String? = null, val slot: Boolean = false)

/** A Japanese sentence with its Vietnamese meaning. */
@Serializable
data class Sentence(val ja: List<Token>, val vi: String)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface Exercise {
    val id: String
    val grammar: String
    val vi: String
    val explanation: String
}

/** Choose the particle for the one blank token. */
@Serializable
@SerialName("particle")
data class ParticleExercise(
    override val id: String,
    override val grammar: String,
    override val vi: String,
    val ja: List<Token>,
    val options: List<String>,
    val answers: List<String>,
    override val explanation: String,
) : Exercise

/** Put [tiles] in order; each answer is a list of tile indices. */
@Serializable
@SerialName("order")
data class OrderExercise(
    override val id: String,
    override val grammar: String,
    override val vi: String,
    val tiles: List<Token>,
    val answers: List<List<Int>>,
    override val explanation: String,
) : Exercise

/** Choose a whole sentence; [answers] are option indices. */
@Serializable
@SerialName("choice")
data class ChoiceExercise(
    override val id: String,
    override val grammar: String,
    override val vi: String,
    val options: List<List<Token>>,
    val answers: List<Int>,
    override val explanation: String,
) : Exercise

@Serializable
data class Question(
    val id: String,
    val vi: String,
    val options: List<String>,
    val answer: Int,
    val evidence: String,
    val explanation: String,
)

@Serializable
data class IdSentence(val id: String, val ja: List<Token>, val vi: String)

@Serializable
data class Reading(
    val id: String,
    val title: String,
    val sentences: List<IdSentence>,
    val questions: List<Question>,
)

@Serializable
data class Line(val id: String, val speaker: Int, val ja: List<Token>, val vi: String)

@Serializable
data class Listening(
    val id: String,
    val title: String,
    val situation: String,
    val speakers: List<String>,
    val lines: List<Line>,
    val questions: List<Question>,
)

@Serializable
data class Phrase(val id: String, val ja: List<Token>, val vi: String)

/** One kanji inside a vocabulary word, with its own reading and Hán Việt. */
@Serializable
data class WordKanji(val char: String, val kana: String? = null, val hv: String? = null)

@Serializable
data class FalseFriend(val assumed: String, val actual: String)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class Vocab(
    val id: String,
    val ja: String,
    val kana: String,
    val vi: String,
    /** Whole-word Hán Việt, only for Sino-Japanese compounds that read as one. */
    val hanviet: String? = null,
    val kanji: List<WordKanji> = emptyList(),
    val note: String? = null,
    val falseFriend: FalseFriend? = null,
    /** Further ways a speech recogniser may write the word, such as in kanji. Never shown. */
    val spellings: List<String> = emptyList(),
    /** Set for verbs and adjectives. Left out of the files when null. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val wordClass: WordClass? = null,
)

@Serializable
data class Kanji(
    val id: String,
    val char: String,
    val hv: List<String>,
    val vi: String,
    val on: List<String> = emptyList(),
    val kun: List<String> = emptyList(),
    val strokes: Int,
    val words: List<String> = emptyList(),
)

/** Everything bundled with the app. [strokes] maps a character to KanjiVG paths on a 109x109 box. */
data class Content(
    val lessons: List<Lesson>,
    val vocab: List<Vocab>,
    val kanji: List<Kanji>,
    val strokes: Map<String, List<String>>,
) {
    val vocabById: Map<String, Vocab> = vocab.associateBy { it.id }
    val kanjiById: Map<String, Kanji> = kanji.associateBy { it.id }
    val kanjiByChar: Map<String, Kanji> = kanji.associateBy { it.char }
    fun lesson(id: String): Lesson? = lessons.firstOrNull { it.id == id }
}
