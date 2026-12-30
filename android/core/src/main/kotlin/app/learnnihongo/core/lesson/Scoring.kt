package app.learnnihongo.core.lesson

data class Score(val correct: Int, val total: Int) {
    init {
        require(total > 0 && correct in 0..total) { "bad score $correct/$total" }
    }

    /** Rounded down, so a failing score never displays as 70. */
    val percent: Int get() = correct * 100 / total
    val passed: Boolean get() = correct * 100 >= PASS_PERCENT * total

    companion object {
        const val PASS_PERCENT = 70
    }
}

object AnswerCheck {
    /** UC08 3a: any listed order, compared by tile text so identical tiles are interchangeable. */
    fun order(tileTexts: List<String>, chosen: List<Int>, answers: List<List<Int>>): Boolean {
        if (chosen.distinct().size != chosen.size || chosen.any { it !in tileTexts.indices }) return false
        val said = chosen.map { tileTexts[it] }
        return answers.any { answer -> answer.map { tileTexts[it] } == said }
    }

    fun particle(chosen: String, answers: List<String>): Boolean = chosen in answers

    fun choice(chosen: Int, answers: List<Int>): Boolean = chosen in answers
}
