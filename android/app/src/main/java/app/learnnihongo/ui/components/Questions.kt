package app.learnnihongo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.content.Question
import app.learnnihongo.core.lesson.ComprehensionAttempt
import app.learnnihongo.ui.theme.Type

/** One comprehension question of S13 or S14: choices, and after checking the marks and the reason. */
@Composable
fun QuestionBlock(number: Int, question: Question, attempt: ComprehensionAttempt, onChoose: (Int) -> Unit) {
    val chosen = attempt.chosen[question.id]
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Câu $number. ${question.vi}", style = Type.title, modifier = Modifier.semantics { heading() })
        question.options.forEachIndexed { index, option ->
            val picked = chosen == index
            val right = question.answer == index
            ChoiceRow(
                option,
                state = when {
                    !attempt.checked -> if (picked) ChoiceState.SELECTED else ChoiceState.IDLE
                    right -> ChoiceState.CORRECT
                    picked -> ChoiceState.WRONG
                    else -> ChoiceState.IDLE
                },
                onClick = { onChoose(index) },
                enabled = !attempt.checked,
                stateWord = when {
                    !attempt.checked -> null
                    picked -> "Bạn chọn"
                    right -> "Đáp án đúng"
                    else -> null
                },
            )
        }
        if (attempt.checked) AnswerPanel(attempt.isCorrect(question.id), question.explanation)
    }
}
