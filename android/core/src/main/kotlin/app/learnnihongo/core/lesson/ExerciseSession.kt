package app.learnnihongo.core.lesson

data class ExerciseQuestion(val id: String, val grammarId: String)

/** UC08. Save it after every answer; a restart is a new one. */
data class ExerciseSession(
    val questions: List<ExerciseQuestion>,
    val firstAnswers: Map<String, Boolean> = emptyMap(),
    val retried: Set<String> = emptySet(),
) {
    init {
        require(questions.isNotEmpty())
    }

    private val wrong: List<ExerciseQuestion> get() = questions.filter { firstAnswers[it.id] == false }

    val current: ExerciseQuestion?
        get() = questions.firstOrNull { it.id !in firstAnswers } ?: wrong.firstOrNull { it.id !in retried }

    val isRetry: Boolean get() = current?.let { it.id in firstAnswers } == true
    val isFinished: Boolean get() = current == null

    fun answer(correct: Boolean): ExerciseSession {
        val question = current ?: return this
        return if (question.id in firstAnswers) copy(retried = retried + question.id)
        else copy(firstAnswers = firstAnswers + (question.id to correct))
    }

    /** First answers only; null until finished. */
    val score: Score?
        get() = if (isFinished) Score(questions.size - wrong.size, questions.size) else null

    val grammarToRevisit: List<String> get() = wrong.map { it.grammarId }.distinct()
}
