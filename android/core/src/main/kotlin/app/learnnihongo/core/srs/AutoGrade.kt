package app.learnnihongo.core.srs

import app.learnnihongo.core.strokes.WritingResult

/** The most mistakes and hints together that still count as remembered. */
private const val SLIPS = 2

/** The grade of a word card: one of the choices was tapped. */
fun gradeOf(correct: Boolean): Grade = if (correct) Grade.DUOC else Grade.QUEN

/** The grade of a kanji card: the character was written from memory. */
fun gradeOf(result: WritingResult): Grade = when {
    result.skippedStrokes > 0 -> Grade.QUEN
    result.mistakes + result.hintsUsed == 0 -> Grade.DUOC
    result.mistakes + result.hintsUsed <= SLIPS -> Grade.KHO
    else -> Grade.QUEN
}
