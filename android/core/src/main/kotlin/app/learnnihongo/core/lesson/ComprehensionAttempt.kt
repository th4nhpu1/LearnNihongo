package app.learnnihongo.core.lesson

data class ComprehensionQuestion(val id: String, val answer: Int)

/** One go at the questions of a reading (UC16) or listening (UC17). A retry is a new one. */
data class ComprehensionAttempt(
    val questions: List<ComprehensionQuestion>,
    val chosen: Map<String, Int> = emptyMap(),
    val checked: Boolean = false,
    /** Reading only: the translation was asked for before checking. */
    val sawTranslationEarly: Boolean = false,
    val tappedWords: List<String> = emptyList(),
) {
    init {
        require(questions.isNotEmpty())
    }

    val canCheck: Boolean get() = !checked && questions.all { it.id in chosen }

    /** Whether the reading's translation may show. */
    val translationVisible: Boolean get() = checked || sawTranslationEarly

    /** The listening transcript stays hidden until checking. */
    val transcriptVisible: Boolean get() = checked

    fun choose(questionId: String, option: Int): ComprehensionAttempt =
        if (checked || questions.none { it.id == questionId }) this
        else copy(chosen = chosen + (questionId to option))

    fun showTranslation(): ComprehensionAttempt = if (checked) this else copy(sawTranslationEarly = true)

    fun tapWord(vocabId: String): ComprehensionAttempt =
        if (vocabId in tappedWords) this else copy(tappedWords = tappedWords + vocabId)

    fun check(): ComprehensionAttempt = if (canCheck) copy(checked = true) else this

    fun isCorrect(questionId: String): Boolean = questions.any { it.id == questionId && chosen[it.id] == it.answer }

    val score: Score?
        get() = if (checked) Score(questions.count { isCorrect(it.id) }, questions.size) else null
}
