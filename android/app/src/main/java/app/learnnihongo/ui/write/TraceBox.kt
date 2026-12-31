package app.learnnihongo.ui.write

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.ui.StudyDeps
import app.learnnihongo.ui.UiState
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.theme.Type

/** The box on a kanji's page (S06). Each kanji has its own model, so each keeps its own strokes. */
@Composable
fun TraceRoute(deps: StudyDeps, lessonId: String, char: String) {
    val model: WriteViewModel = viewModel(
        key = "trace/$lessonId/$char",
        factory = viewModelFactory {
            initializer {
                WriteViewModel(
                    deps.content, deps.study, deps.availability, createSavedStateHandle(), lessonId, char,
                    deps.sfx, traceOnly = true,
                )
            }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    // While loading, and without stroke data, the page is simply without the box.
    val ui = (state as? UiState.Ready)?.data ?: return
    TraceBox(
        ui,
        WriteActions(
            onTouch = model::touch,
            onStroke = model::draw,
            onOrderShown = model::orderShown,
            onOrder = model::showOrder,
            onRestart = model::restart,
            onSkip = model::skip,
        ),
    )
}

/** Tracing one kanji inside a scrolling page: the box, what to do now, and two tools. */
@Composable
fun TraceBox(ui: WriteUi, actions: WriteActions) {
    val practice = ui.practice
    val finished = practice.isComplete
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Tô theo mẫu", Modifier.fillMaxWidth().semantics { heading() }, style = Type.title)
        BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
            WritingBox(
                ui,
                // A touch in the box draws, so a thumb's width stays free on each side to scroll the page.
                size = minOf(maxWidth - 56.dp, 300.dp),
                description = if (finished) {
                    "Chữ đã tô xong"
                } else {
                    "Ô viết. Tô nét ${practice.doneStrokes + 1} trên ${practice.strokes.size}"
                },
                onTouch = actions.onTouch,
                onStroke = actions.onStroke,
                onOrderShown = actions.onOrderShown,
            )
        }
        Message(ui, done = if (finished) "Đã tô xong chữ này." else null)
        if (practice.canSkip) {
            AppButton("Bỏ qua nét này", actions.onSkip, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        }
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool("Xem thứ tự nét", Modifier.weight(1f), true, actions.onOrder)
            Tool("Viết lại chữ", Modifier.weight(1f), true, actions.onRestart)
        }
    }
}
