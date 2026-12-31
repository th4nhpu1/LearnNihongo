package app.learnnihongo.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.MessageCard
import app.learnnihongo.ui.components.QuestionBlock
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.WordPanel
import app.learnnihongo.ui.components.isExplained
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.kanaSpace
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

class ReadingActions(
    val onClose: () -> Unit = {},
    val onChoose: (String, Int) -> Unit = { _, _ -> },
    val onCheck: () -> Unit = {},
    val onTranslation: () -> Unit = {},
    val onTap: (String, Int) -> Unit = { _, _ -> },
    val onCloseWord: () -> Unit = {},
    val onDetail: (String, String) -> Unit = { _, _ -> },
    val onAdd: (String) -> Unit = {},
    val onRestart: () -> Unit = {},
    val onPosition: (Int) -> Unit = {},
)

@Composable
fun ReadingRoute(container: AppContainer, lessonId: String, onClose: () -> Unit, onDetail: (String, String) -> Unit) {
    val model: ReadingViewModel = viewModel(
        key = "reading/$lessonId",
        factory = viewModelFactory {
            initializer {
                ReadingViewModel(
                    container.content, container.study, container.availability, container.settings,
                    createSavedStateHandle(), lessonId, container.sfx,
                )
            }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.READING.tint) { ui ->
        ReadingScreen(
            ui,
            ReadingActions(
                onClose = onClose,
                onChoose = model::choose,
                onCheck = model::check,
                onTranslation = model::toggleTranslation,
                onTap = model::tap,
                onCloseWord = model::close,
                onDetail = onDetail,
                onAdd = model::add,
                onRestart = model::restart,
                onPosition = model::position,
            ),
        )
    }
}

private val Ground = Skill.READING.tint

/** S13: the passage with tappable words, the translation on request and the questions. */
@Composable
fun ReadingScreen(ui: ReadingUi?, actions: ReadingActions) {
    if (ui == null) {
        Column(Modifier.fillMaxSize().background(Ground)) {
            TopBar(actions.onClose)
            MessageCard("Bài này chưa có phần đọc.", Modifier.padding(20.dp))
        }
        return
    }
    val attempt = ui.attempt
    val scroll = rememberScrollState()
    // Where each sentence starts inside the scrolled column.
    val tops = remember { mutableStateMapOf<Int, Int>() }
    var cardTop by remember { mutableIntStateOf(0) }
    var placed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!placed) {
            if (ui.position > 0 && !attempt.checked) {
                snapshotFlow { tops[ui.position] }.collectLatest { top ->
                    if (top != null && !placed) {
                        placed = true
                        scroll.scrollTo(cardTop + top)
                    }
                }
            }
            placed = true
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { if (scroll.isScrollInProgress) null else scroll.value }
            .drop(1)
            .distinctUntilChanged()
            .collectLatest { value ->
                if (value == null) return@collectLatest
                val sentence = tops.entries.filter { cardTop + it.value <= value + 1 }.maxOfOrNull { it.key } ?: 0
                actions.onPosition(sentence)
            }
    }
    // Results start at the top, where the score is.
    var wasChecked by rememberSaveable { mutableStateOf(attempt.checked) }
    LaunchedEffect(attempt.checked) {
        if (attempt.checked != wasChecked) {
            wasChecked = attempt.checked
            scroll.scrollTo(0)
        }
    }

    Column(Modifier.fillMaxSize().background(Ground)) {
        TopBar(actions.onClose)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (attempt.checked) Score(ui)
            Passage(ui, actions, tops) { cardTop = it }
            ui.questions.forEachIndexed { i, question ->
                QuestionBlock(i + 1, question, attempt) { actions.onChoose(question.id, it) }
            }
            if (attempt.checked) {
                Tapped(ui.tapped, actions.onAdd)
                AppButton("Đọc lại", actions.onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET, icon = AppIcon.REPLAY)
            } else if (attempt.chosen.isNotEmpty()) {
                AppButton("Làm lại từ đầu", actions.onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET, icon = AppIcon.REPLAY)
            }
        }
        FooterBar(Ground) {
            ui.popup?.let { WordPanel(it, actions.onCloseWord, actions.onDetail) }
            if (attempt.checked) {
                AppButton("Tiếp tục", actions.onClose, Modifier.fillMaxWidth())
            } else {
                AppButton("Kiểm tra", actions.onCheck, Modifier.fillMaxWidth(), enabled = attempt.canCheck)
            }
        }
    }
}

@Composable
private fun Score(ui: ReadingUi) {
    val score = ui.attempt.score ?: return
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text("Đúng ${score.correct}/${score.total} câu", style = Type.headline, modifier = Modifier.semantics { heading() })
        if (!score.passed) Text("Cần đúng từ 70% để xong phần này.")
        if (ui.attempt.sawTranslationEarly) Text("Đã xem bản dịch trước khi kiểm tra.", style = Type.small)
    }
}

@Composable
private fun Passage(ui: ReadingUi, actions: ReadingActions, tops: MutableMap<Int, Int>, onTop: (Int) -> Unit) {
    KarutaCard(
        Skill.READING,
        Modifier.fillMaxWidth().onGloballyPositioned { onTop(it.positionInParent().y.toInt()) },
        size = CardSize.HERO,
        kanaSize = 44.dp,
        padding = androidx.compose.foundation.layout.PaddingValues(8.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(end = kanaSpace(44.dp, 8.dp)), Alignment.CenterStart) {
            Text("Đọc: ${ui.title}", style = Type.title, modifier = Modifier.semantics { heading() })
        }
        ui.sentences.forEachIndexed { i, sentence ->
            val key = ui.attempt.checked && sentence.answers.isNotEmpty()
            Column(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { tops[i] = it.positionInParent().y.toInt() }
                    .padding(top = 6.dp)
                    .then(
                        if (key) {
                            Modifier.clip(Shapes.small).background(Palette.CorrectGround).drawBehind {
                                drawRoundRect(
                                    Palette.Correct,
                                    cornerRadius = CornerRadius(14.dp.toPx()),
                                    style = Stroke(5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
                                )
                            }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                JapaneseSentence(
                    sentence.words,
                    fontSize = 19.sp,
                    alwaysFurigana = ui.alwaysFurigana,
                    showHanViet = false,
                    onWordClick = { actions.onTap(sentence.id, it) },
                    isTappable = { it.token.isExplained() },
                    selected = ui.selected?.takeIf { it.substringBefore(':') == sentence.id }?.substringAfter(':')?.toInt(),
                )
                if (key) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcon.FLAG, size = 14.dp, tint = Palette.Correct, width = 2.6f)
                        Text(
                            "Câu trả lời nằm ở đây (câu ${sentence.answers.joinToString(", ")})",
                            style = Type.smallStrong,
                            color = Palette.Correct,
                        )
                    }
                }
            }
        }
        if (ui.glosses.isNotEmpty()) {
            Text("Từ mới", style = Type.smallStrong, modifier = Modifier.padding(top = 8.dp, start = 6.dp))
            ui.glosses.forEach {
                Text(
                    japaneseInline(it.ja + (it.kana?.let { kana -> "（$kana）" } ?: "") + ": " + it.vi),
                    style = Type.small,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
        Text(
            "Chạm vào từ gạch chân để xem cách đọc và nghĩa.",
            style = Type.small,
            color = Palette.Ink2,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .pressable(radius = 14.dp, onClick = actions.onTranslation)
                .heightIn(min = 48.dp),
            Alignment.Center,
        ) {
            Text(
                if (ui.translation) "Ẩn bản dịch" else "Xem bản dịch",
                style = Type.buttonCompact.copy(textDecoration = TextDecoration.Underline),
            )
        }
        if (ui.translation) {
            Text(ui.sentences.joinToString(" ") { it.vi }, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun Tapped(words: List<TappedWord>, onAdd: (String) -> Unit) {
    if (words.isEmpty()) return
    Text("Từ đã chạm", style = Type.title, modifier = Modifier.semantics { heading() })
    words.forEach { word ->
        Column(
            Modifier.fillMaxWidth().clip(Shapes.small).background(Palette.White).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(japaneseInline(word.ja + if (word.kana != word.ja) "（${word.kana}）" else ""))
            Text(word.vi)
            if (word.added) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcon.CHECK, size = 18.dp, tint = Palette.Correct, width = 3f)
                    Text("Đã thêm vào thẻ ôn", style = Type.smallStrong, color = Palette.Correct)
                }
            } else {
                AppButton("Thêm vào thẻ ôn", { onAdd(word.id) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcon.PLUS)
            }
        }
    }
}
