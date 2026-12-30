package app.learnnihongo.core.exam

import app.learnnihongo.core.content.Vocab
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A bundled mock exam, as docs/exam-format.md describes it. */
@Serializable
data class Exam(
    val id: String,
    val level: ExamLevel,
    val title: String,
    val sections: List<ExamSection>,
    val words: List<Vocab> = emptyList(),
) {
    val wordsById: Map<String, Vocab> by lazy { words.associateBy { it.id } }

    fun section(kind: SectionKind): ExamSection = sections.first { it.kind == kind }

    /** The questions of a section in order. */
    fun questions(kind: SectionKind): List<ExamItem> =
        section(kind).groups.flatMap { group -> group.questions.map { group to it } }
            .mapIndexed { i, (group, question) -> ExamItem(i + 1, group, question) }
}

/** Levels with their published pass marks (UC18). */
@Serializable
enum class ExamLevel(val passTotal: Int) {
    N5(80),
    N4(90),
}

@Serializable
enum class SectionKind {
    @SerialName("vocab") VOCAB,
    @SerialName("grammar") GRAMMAR,
    @SerialName("listening") LISTENING,
}

@Serializable
data class ExamSection(val id: String, val kind: SectionKind, val minutes: Int, val groups: List<QuestionGroup>) {
    val questionCount: Int get() = groups.sumOf { it.questions.size }
}

@Serializable
enum class QuestionType {
    @SerialName("kanji-reading") KANJI_READING,
    @SerialName("orthography") ORTHOGRAPHY,
    @SerialName("context") CONTEXT,
    @SerialName("paraphrase") PARAPHRASE,
    @SerialName("usage") USAGE,
    @SerialName("grammar-form") GRAMMAR_FORM,
    @SerialName("composition") COMPOSITION,
    @SerialName("text-grammar") TEXT_GRAMMAR,
    @SerialName("reading-short") READING_SHORT,
    @SerialName("reading-mid") READING_MID,
    @SerialName("info-search") INFO_SEARCH,
    @SerialName("task") TASK,
    @SerialName("point") POINT,
    @SerialName("utterance") UTTERANCE,
    @SerialName("response") RESPONSE,
    ;

    /** The options are only spoken; the screen shows their numbers. */
    val spokenOptions: Boolean get() = this == UTTERANCE || this == RESPONSE

    /** What to do, in Japanese and in kana, the way JLPT papers say it; shown above the Vietnamese instruction. */
    val japaneseInstruction: String get() = when (this) {
        KANJI_READING -> "【　】の ことばは どう よみますか。"
        ORTHOGRAPHY -> "【　】の ことばは どう かきますか。"
        CONTEXT -> "＿＿に なにを いれますか。いちばん いい ものを えらんで ください。"
        PARAPHRASE -> "つぎの ぶんと だいたい おなじ いみの ぶんを えらんで ください。"
        USAGE -> "つぎの ことばの つかいかたで いちばん いい ものを えらんで ください。"
        GRAMMAR_FORM -> "＿＿に はいる ものを えらんで ください。"
        COMPOSITION -> "★に はいる ものは どれですか。"
        TEXT_GRAMMAR -> "ぶんしょうを よんで、［1］から［4］に はいる ものを えらんで ください。"
        READING_SHORT, READING_MID -> "ぶんしょうを よんで、しつもんに こたえて ください。"
        INFO_SEARCH -> "おしらせを よんで、しつもんに こたえて ください。"
        TASK -> "はなしを きいて、なにを するか えらんで ください。"
        POINT -> "しつもんを きいてから はなしを きいて、こたえを えらんで ください。"
        UTTERANCE -> "ばめんを よんで ください。なんと いいますか。"
        RESPONSE -> "ぶんを きいて、ただしい へんじを えらんで ください。"
    }
}

@Serializable
data class QuestionGroup(
    val id: String,
    val type: QuestionType,
    val instruction: String,
    val passage: List<String> = emptyList(),
    val questions: List<ExamQuestion>,
)

@Serializable
data class ExamQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val words: List<String> = emptyList(),
    val lesson: String? = null,
    val script: List<ScriptLine> = emptyList(),
    val ask: String = "",
)

/** [speaker]: 0 narrator, 1 woman, 2 man. */
@Serializable
data class ScriptLine(val speaker: Int, val ja: String, val vi: String)

/** A question with its group and its number inside the section, from 1. */
data class ExamItem(val number: Int, val group: QuestionGroup, val question: ExamQuestion) {
    val type: QuestionType get() = group.type

    /** What a listening item says, in order, as (speaker, text). Empty for other items. */
    fun spoken(): List<Pair<Int, String>> {
        val script = question.script.map { it.speaker to it.ja }
        if (script.isEmpty()) return emptyList()
        val ask = NARRATOR to question.ask
        val numbered = question.options.flatMapIndexed { i, option -> listOf(NARRATOR to "${i + 1}", NARRATOR to option) }
        return when (type) {
            QuestionType.TASK, QuestionType.POINT -> listOf(script.first(), ask) + script.drop(1) + ask
            QuestionType.UTTERANCE -> script + ask + numbered
            QuestionType.RESPONSE -> script + numbered
            else -> script
        }
    }

    private companion object {
        const val NARRATOR = 0
    }
}

object ExamLoader {
    private val json = Json { ignoreUnknownKeys = false }

    /** Throws [IllegalArgumentException] for text that is not an exam. */
    fun parse(text: String): Exam {
        val exam = json.decodeFromString<Exam>(text)
        require(exam.sections.map { it.kind } == SectionKind.entries) { "${exam.id}: needs the three sections in order" }
        exam.sections.forEach { section ->
            require(section.questionCount > 0) { "${section.id}: no questions" }
            section.groups.flatMap { it.questions }.forEach { q ->
                require(q.answer in q.options.indices) { "${q.id}: answer out of range" }
                require(q.words.all { it in exam.wordsById }) { "${q.id}: unknown word" }
            }
        }
        return exam
    }
}
