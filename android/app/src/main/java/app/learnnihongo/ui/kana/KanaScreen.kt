package app.learnnihongo.ui.kana

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.kana.AllKana
import app.learnnihongo.core.kana.Kana
import app.learnnihongo.core.kana.KanaDirection
import app.learnnihongo.core.kana.KanaGroup
import app.learnnihongo.core.kana.KanaQuiz
import app.learnnihongo.core.kana.KanaScript
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioButton
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.japaneseText
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

class KanaActions(
    val onClose: () -> Unit = {},
    val onScript: (KanaScript) -> Unit = {},
    val onGroup: (KanaGroup) -> Unit = {},
    val onDirection: (KanaDirection) -> Unit = {},
    val onStart: () -> Unit = {},
    val onPick: (Int) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPlay: (Kana) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onRestart: () -> Unit = {},
    val onChoose: () -> Unit = {},
)

/** The kana refresher (UC11), drawn like S09. */
@Composable
fun KanaScreen(state: KanaState, actions: KanaActions) {
    when (state) {
        is KanaState.Setup -> Setup(state, actions)
        // Each question starts at the top.
        is KanaState.Question -> key(state.number) { Question(state, actions) }
        is KanaState.Result -> Result(state, actions)
    }
}

private val Look = Skill.EXERCISE

@Composable
private fun Heading(title: String, subtitle: String) {
    Column {
        Text(title, style = Type.headline.copy(fontSize = 28.sp), modifier = Modifier.semantics { heading() })
        Text(subtitle, style = Type.small)
    }
}

private fun label(group: KanaGroup) = when (group) {
    KanaGroup.BASIC -> "Hàng cơ bản"
    KanaGroup.VOICED -> "Âm đục và bán đục"
    KanaGroup.COMBINED -> "Âm ghép"
}

private fun sample(group: KanaGroup, script: KanaScript) =
    AllKana.filter { it.group == group }.take(3).joinToString(" ") { it.text(script) }

@Composable
private fun Setup(state: KanaState.Setup, actions: KanaActions) {
    val count = KanaQuiz.pool(state.groups).size
    StudyScaffold(
        ground = Look.tint,
        top = { TopBar(actions.onClose) },
        footer = { AppButton("Bắt đầu", actions.onStart, Modifier.fillMaxWidth(), enabled = count > 0) },
    ) {
        Heading("Ôn kana", "Không tính vào bài học hay thẻ ôn.")
        SegmentedControl(
            listOf("Hiragana", "Katakana"),
            state.script.ordinal,
            { actions.onScript(KanaScript.entries[it]) },
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KanaGroup.entries.forEach { group ->
                val on = group in state.groups
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(Shapes.medium)
                        .background(if (on) Palette.SelectedGround else Palette.White)
                        .border(3.dp, if (on) Palette.Ink else Palette.OutlineIdle, Shapes.medium)
                        .toggleable(value = on, role = Role.Checkbox, onValueChange = { actions.onGroup(group) })
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(Shapes.small.copy(androidx.compose.foundation.shape.CornerSize(8.dp)))
                            .background(if (on) Palette.Ink else Palette.White)
                            .border(3.dp, if (on) Palette.Ink else Palette.OutlineStrong, Shapes.small.copy(androidx.compose.foundation.shape.CornerSize(8.dp))),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Icon(AppIcon.CHECK, size = 18.dp, tint = Palette.White, width = 3.2f) }
                    Column(Modifier.weight(1f)) {
                        Text(label(group), style = Type.choice)
                        Text(japaneseText(sample(group, state.script)), style = Type.japaneseSentence.copy(fontSize = 18.sp))
                    }
                    Text("${KanaQuiz.pool(setOf(group)).size} chữ", style = Type.small)
                }
            }
        }
        SegmentedControl(
            listOf("Kana → rōmaji", "Rōmaji → kana", "Cả hai"),
            state.direction.ordinal,
            { actions.onDirection(KanaDirection.entries[it]) },
        )
        Text(
            if (count == 0) "Chọn ít nhất một nhóm." else "${minOf(count, KanaQuiz.LENGTH)} câu trong $count chữ.",
            Modifier.fillMaxWidth(),
            style = Type.small,
            textAlign = TextAlign.Center,
        )
    }
}

/** Another kana of the quiz's script with the same sound, such as ぢ for じ. */
private fun twin(kana: Kana) = AllKana.firstOrNull { it.romaji == kana.romaji && it != kana }

@Composable
private fun Question(state: KanaState.Question, actions: KanaActions) {
    val question = state.question
    val panel = remember { BringIntoViewRequester() }
    LaunchedEffect(state.checked) {
        if (state.checked) {
            withFrameNanos {}
            panel.bringIntoView()
        }
    }
    StudyScaffold(
        ground = Look.tint,
        top = {
            TopBar(actions.onClose, count = "${state.number}/${state.total}") {
                PipRow(pips(state.number, state.total), "Câu ${state.number} trên ${state.total}", color = Look.edge)
            }
        },
        scroll = rememberScrollState(),
        footer = {
            if (state.checked) {
                AppButton("Tiếp tục", actions.onNext, Modifier.fillMaxWidth())
            } else {
                AppButton("Kiểm tra", actions.onCheck, Modifier.fillMaxWidth(), enabled = state.picked != null)
            }
        },
    ) {
        Heading(if (question.toRomaji) "Chọn rōmaji" else "Chọn kana", "Ôn kana")
        KarutaCard(Look, Modifier.fillMaxWidth(), size = CardSize.HERO, showKana = false) {
            val prompt = question.prompt(state.script)
            if (question.toRomaji) {
                Text(japaneseText(prompt), style = Type.japaneseHero.copy(fontSize = 80.sp), softWrap = false)
            } else {
                Text(prompt, style = Type.display.copy(fontSize = 56.sp), softWrap = false)
            }
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.indices.chunked(2).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { Option(state, it, Modifier.weight(1f).fillMaxHeight()) { actions.onPick(it) } }
                }
            }
        }
        Column(Modifier.bringIntoViewRequester(panel)) {
            if (state.checked) Feedback(state, actions)
        }
    }
}

/** One choice. Never colour alone: a mark and a word, as on S09. */
@Composable
private fun Option(state: KanaState.Question, index: Int, modifier: Modifier, onPick: () -> Unit) {
    val question = state.question
    val picked = state.picked == index
    val right = state.checked && question.answer == index
    val wrong = state.checked && picked && !right
    val edge: Color = when {
        right -> Palette.Correct
        wrong -> Palette.Wrong
        picked -> Palette.Ink
        state.checked -> Palette.OutlineIdle
        else -> Look.edge
    }
    val ground = when {
        right -> Palette.CorrectGround
        wrong -> Palette.WrongGround
        picked -> Look.tint
        else -> Palette.White
    }
    val word = when {
        !state.checked && picked -> "Đã chọn"
        picked -> "Bạn chọn"
        right -> "Đáp án đúng"
        else -> null
    }
    Column(
        modifier
            .heightIn(min = 96.dp)
            .cardShadow(Shapes.small, 6.dp)
            .clip(Shapes.small)
            .background(ground)
            .border(5.dp, edge, Shapes.small)
            .selectable(selected = picked, enabled = !state.checked, role = Role.RadioButton, onClick = onPick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val label = question.label(index, state.script)
        if (question.toRomaji) {
            Text(label, style = Type.display.copy(fontSize = 32.sp))
        } else {
            Text(japaneseText(label), style = Type.japaneseSentence.copy(fontSize = 40.sp))
        }
        if (right || wrong) Icon(if (right) AppIcon.CHECK else AppIcon.CROSS, size = 20.dp, tint = edge, width = 3.4f)
        word?.let { Text(it, style = Type.smallStrong.copy(fontSize = 12.sp), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun Feedback(state: KanaState.Question, actions: KanaActions) {
    val kana = state.question.kana
    val correct = state.picked == state.question.answer
    val color = if (correct) Palette.Correct else Palette.Wrong
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.hero)
            .background(if (correct) Palette.CorrectGround else Palette.WrongGround)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (correct) AppIcon.CHECK else AppIcon.CROSS, size = 24.dp, tint = color, width = 3.4f)
                Text(if (correct) "Đúng" else "Chưa đúng", style = Type.title.copy(fontSize = 22.sp), color = color)
            }
            Text(japaneseInline("${kana.text(state.script)} đọc là ${kana.romaji}."))
            twin(kana)?.let {
                Text(japaneseInline("${kana.text(state.script)} và ${it.text(state.script)} đọc giống nhau."), style = Type.small)
            }
        }
        // No Japanese voice, no button.
        if (!state.audio.unavailable) {
            AudioButton(state.audio.state(speakerKey(kana)), { actions.onPlay(kana) }, ground = Palette.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Result(state: KanaState.Result, actions: KanaActions) {
    val missed = state.missed
    StudyScaffold(
        ground = Look.tint,
        top = { TopBar(actions.onClose) },
        footer = {
            val wide = Modifier.fillMaxWidth()
            if (missed.isNotEmpty()) {
                AppButton("Ôn lại chữ sai", actions.onRetry, wide)
                AppButton("Làm lại", actions.onRestart, wide, kind = ButtonKind.SECONDARY)
            } else {
                AppButton("Làm lại", actions.onRestart, wide)
            }
            AppButton("Chọn nhóm khác", actions.onChoose, wide, kind = ButtonKind.QUIET)
        },
    ) {
        Heading("Kết quả", "Ôn kana")
        KarutaCard(Look, Modifier.fillMaxWidth(), size = CardSize.HERO, showKana = false) {
            Text("${state.correct}/${state.total}", style = Type.display.copy(fontSize = 56.sp))
            Text("câu đúng", textAlign = TextAlign.Center)
        }
        if (missed.isEmpty()) return@StudyScaffold
        Text("Nên xem lại", style = Type.title, modifier = Modifier.semantics { heading() })
        val voice = !state.audio.unavailable
        if (voice) Text("Chạm vào chữ để nghe.", style = Type.small)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val large = LocalDensity.current.fontScale > 1.15f
            missed.forEach { kana ->
                Column(
                    Modifier
                        .widthIn(min = if (large) 96.dp else 72.dp)
                        .then(
                            if (voice) {
                                Modifier.pressable(radius = 14.dp, onClickLabel = "Nghe") { actions.onPlay(kana) }
                            } else {
                                Modifier
                            },
                        )
                        .clip(Shapes.small)
                        .background(if (state.audio.playing == speakerKey(kana)) Palette.MintFold else Palette.White)
                        .border(3.dp, Look.edge, Shapes.small)
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(japaneseText(kana.text(state.script)), style = Type.japaneseSentence.copy(fontSize = 32.sp))
                    Text(kana.romaji, style = Type.smallStrong)
                }
            }
        }
    }
}
