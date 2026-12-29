package app.learnnihongo.ui.grammar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.GrammarPoint
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.VoiceNotice
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.japaneseText
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

data class GrammarActions(
    val onClose: () -> Unit = {},
    val onMove: (Int) -> Unit = {},
    val onPlay: (Int) -> Unit = {},
    val onUnderstood: () -> Unit = {},
    val onSetup: () -> Unit = {},
)

/** S05: one grammar point at a time. Each keeps its own scroll position. */
@Composable
fun GrammarScreen(state: GrammarState, actions: GrammarActions) {
    val holder = rememberSaveableStateHolder()
    val position = "Điểm ${state.index + 1} trên ${state.points.size}"
    holder.SaveableStateProvider(state.index) {
        StudyScaffold(
            ground = Skill.GRAMMAR.tint,
            top = {
                TopBar(
                    actions.onClose,
                    leaveIcon = if (state.lookup) AppIcon.BACK else AppIcon.CLOSE,
                    leaveLabel = if (state.lookup) "Quay lại câu hỏi" else "Đóng",
                    count = "${state.index + 1}/${state.points.size}",
                ) { PipRow(pips(state.index + 1, state.points.size), position, color = Skill.GRAMMAR.edge) }
            },
            scroll = rememberScrollState(),
            footer = { Footer(state, actions) },
        ) {
            Hero(state.point)
            Text(japaneseInline(state.point.explanation))
            VoiceNotice(state.audio, actions.onSetup)
            if (!state.alwaysFurigana) Text("Chạm vào chữ Hán để hiện cách đọc.", style = Type.small)
            state.examples.forEachIndexed { i, example ->
                ExampleCard(state, i, example, actions.onPlay)
            }
        }
    }
}

@Composable
private fun Footer(state: GrammarState, actions: GrammarActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (state.index > 0) {
            RoundIconButton(AppIcon.BACK, "Điểm ngữ pháp trước", { actions.onMove(-1) })
        }
        val main = Modifier.weight(1f)
        when {
            !state.last -> AppButton("Tiếp tục", { actions.onMove(1) }, main)
            state.lookup -> AppButton("Quay lại câu hỏi", actions.onClose, main)
            else -> AppButton("Đã hiểu, làm bài tập", actions.onUnderstood, main)
        }
    }
    if (state.lookup && !state.last) {
        AppButton(
            "Quay lại câu hỏi",
            actions.onClose,
            Modifier.fillMaxWidth(),
            kind = ButtonKind.QUIET,
        )
    }
}

/** The pattern on the one card filled with the skill's colour, with the cat looking over it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(point: GrammarPoint) {
    Box {
        Column(
            Modifier
                .padding(top = 50.dp)
                .fillMaxWidth()
                .cardShadow(Shapes.hero)
                .clip(Shapes.hero)
                .background(Skill.GRAMMAR.edge)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (point.extension) "Ngữ pháp, mở rộng" else "Ngữ pháp",
                    style = Type.buttonCompact,
                    color = Palette.White,
                )
                // The one place the circle is inverted: white with a blue kana, on the blue card.
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Palette.White).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    val size = with(LocalDensity.current) { 22.dp.toSp() }
                    Text(
                        Skill.GRAMMAR.kana,
                        style = Type.japaneseSentence.copy(fontSize = size, lineHeight = size),
                        color = Skill.GRAMMAR.text,
                    )
                }
            }
            FlowRow(
                // Read as one heading, the whole pattern.
                modifier = Modifier.clearAndSetSemantics {
                    text = japaneseText(point.title)
                    heading()
                },
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                var slot = 0
                point.pattern.forEach { part ->
                    Column(Modifier.widthIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.heightIn(min = 62.dp), contentAlignment = Alignment.Center) {
                            if (part.slot) {
                                Box(
                                    Modifier
                                        .rotate(if (slot++ % 2 == 0) -4f else 3.5f)
                                        .widthIn(min = 58.dp)
                                        .clip(Shapes.small)
                                        .background(Palette.White)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(part.text, style = Type.display.copy(fontSize = 34.sp), color = Skill.GRAMMAR.text)
                                }
                            } else {
                                Text(
                                    japaneseText(part.text),
                                    style = Type.japaneseSentence.copy(fontSize = 28.sp),
                                    color = Palette.White,
                                )
                            }
                        }
                        part.role?.let {
                            Text(japaneseInline(it), style = Type.smallStrong, color = Palette.White)
                        }
                    }
                }
            }
            Text(
                point.meaning,
                style = Type.headline.copy(fontSize = 24.sp),
                color = Palette.White,
                textAlign = TextAlign.Center,
            )
        }
        Cat(CatPose.PEEK, Modifier.offset(x = 18.dp).width(74.dp), hidden = true)
    }
}

@Composable
private fun ExampleCard(state: GrammarState, index: Int, example: Example, onPlay: (Int) -> Unit) {
    Column(
        Modifier
            // Every other card sits a little to the right.
            .padding(start = if (index % 2 == 1) 12.dp else 0.dp, end = if (index % 2 == 1) 0.dp else 12.dp)
            .fillMaxWidth()
            .cardShadow(Shapes.medium, 8.dp)
            .clip(Shapes.medium)
            .background(Palette.White)
            .border(5.dp, Skill.GRAMMAR.edge, Shapes.medium)
            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
    ) {
        JapaneseSentence(example.words, alwaysFurigana = state.alwaysFurigana)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(example.meaning, Modifier.weight(1f))
            val audio = state.audio.state("${state.index}-$index")
            RoundIconButton(
                if (audio == AudioState.PLAYING) AppIcon.STOP else AppIcon.SOUND,
                if (audio == AudioState.PLAYING) "Đang phát" else "Nghe câu: ${example.meaning}",
                { onPlay(index) },
                ground = Skill.GRAMMAR.tint,
                tint = Skill.GRAMMAR.text,
                raised = false,
                enabled = audio != AudioState.UNAVAILABLE,
            )
        }
    }
}
