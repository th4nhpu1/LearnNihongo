package app.learnnihongo.core.speech

/** What happened with one phrase on S08 (UC06, UC07). */
data class PhrasePractice(
    val attempted: Boolean = false,
    val mismatches: Int = 0,
    val hasUnrecognized: Boolean = false,
) {
    val suggestRecordAndCompare: Boolean get() = mismatches >= 3

    /** Pass the comparison result; null (nothing heard, error, interrupted) is not scored. */
    fun recognized(match: SpeechMatch?): PhrasePractice = when {
        match == null -> this
        match.allMatched -> copy(attempted = true, hasUnrecognized = false)
        else -> copy(attempted = true, mismatches = mismatches + 1, hasUnrecognized = true)
    }

    /** UC07 step 4: marking a recording counts as an attempt. */
    fun selfAssessed(): PhrasePractice = copy(attempted = true)
}
