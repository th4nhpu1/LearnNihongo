package app.learnnihongo.ui.kana

import androidx.compose.runtime.Composable
import app.learnnihongo.core.kana.KanaDirection
import app.learnnihongo.core.kana.KanaGroup
import app.learnnihongo.core.kana.KanaQuiz
import app.learnnihongo.core.kana.KanaScript
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.preview.PhonePreviews
import app.learnnihongo.ui.theme.LearnNihongoTheme

private val quiz = KanaQuiz.build(setOf(KanaGroup.BASIC), KanaDirection.TO_ROMAJI, seed = 1)

@Composable
private fun Sample(state: KanaState) = LearnNihongoTheme(reducedMotion = true) { KanaScreen(state, KanaActions()) }

@PhonePreviews
@Composable
private fun SetupPreview() =
    Sample(KanaState.Setup(KanaScript.HIRAGANA, setOf(KanaGroup.BASIC), KanaDirection.BOTH))

@PhonePreviews
@Composable
private fun QuestionPreview() =
    Sample(KanaState.Question(KanaScript.HIRAGANA, quiz[0], 1, quiz.size, null, false, AudioUi()))

@PhonePreviews
@Composable
private fun CheckedPreview() =
    Sample(KanaState.Question(KanaScript.KATAKANA, quiz[0], 1, quiz.size, (quiz[0].answer + 1) % 4, true, AudioUi()))

@PhonePreviews
@Composable
private fun ResultPreview() =
    Sample(KanaState.Result(KanaScript.HIRAGANA, 18, 20, quiz.take(2).map { it.kana }, AudioUi()))
