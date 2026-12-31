package app.learnnihongo.ui.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.ChoiceExercise
import app.learnnihongo.core.content.Exercise
import app.learnnihongo.core.content.OrderExercise
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.lessonpack.PARTICLES
import app.learnnihongo.core.lesson.Score
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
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

data class ExerciseActions(
    val onClose: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onRestart: () -> Unit = {},
    val onPick: (Int) -> Unit = {},
    val onTile: (Int) -> Unit = {},
    val onCheck: () -> Unit = {},
    val onNext: () -> Unit = {},
    /** Says the right sentence, or stops it. */
    val onPlay: () -> Unit = {},
    val onGrammar: (String) -> Unit = {},
)

/** S09 (UC08). */
@Composable
fun ExerciseScreen(state: ExerciseState, actions: ExerciseActions) {
    when (state) {
        is ExerciseState.Resume -> Resume(state, actions)
        is ExerciseState.Question -> {
            // A new question starts at the top; coming back from the grammar keeps the place.
            val holder = rememberSaveableStateHolder()
            holder.SaveableStateProvider("${state.exercise.id}-${state.again}") { Question(state, actions) }
        }
        is ExerciseState.Result -> Result(state, actions)
    }
}

@Composable
private fun Heading(title: String, subtitle: String = Skill.EXERCISE.label) {
    Column {
        Text(title, style = Type.headline.copy(fontSize = 28.sp), modifier = Modifier.semantics { heading() })
        Text(subtitle, style = Type.small)
    }
}

@Composable
private fun Resume(state: ExerciseState.Resume, actions: ExerciseActions) {
    StudyScaffold(
        ground = Skill.EXERCISE.tint,
        top = { TopBar(actions.onClose) },
        footer = {
            AppButton("Làm tiếp", actions.onResume, Modifier.fillMaxWidth())
            AppButton("Làm lại từ đầu", actions.onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        },
    ) {
        Heading("Đang làm dở")
        KarutaCard(Skill.EXERCISE, Modifier.fillMaxWidth(), size = CardSize.HERO) {
            Text("${state.answered}/${state.total}", style = Type.display.copy(fontSize = 56.sp))
            Text("câu đã trả lời", textAlign = TextAlign.Center)
        }
    }
}

internal fun title(exercise: Exercise) = when (exercise) {
    // A blank may also take a verb, an adjective or a question word.
    is ParticleExercise -> if (exercise.options.all { it in PARTICLES }) "Điền trợ từ" else "Điền từ"
    is OrderExercise -> "Sắp xếp câu"
    is ChoiceExercise -> "Chọn câu đúng"
}

/** What to do, in Japanese, shown under [title]. */
internal fun japaneseTitle(exercise: Exercise) = when (exercise) {
    is ParticleExercise ->
        if (exercise.options.all { it in PARTICLES }) "＿＿に じょしを いれて ください。" else "＿＿に ことばを いれて ください。"
    is OrderExercise -> "ことばを ならべて、ぶんを つくって ください。"
    is ChoiceExercise -> "ただしい ぶんを えらんで ください。"
}

@Composable
private fun Question(state: ExerciseState.Question, actions: ExerciseActions) {
    val checked = state.answer.checked
    val panel = remember { BringIntoViewRequester() }
    LaunchedEffect(checked) {
        if (checked) {
            // Wait for the panel to be laid out, then make sure it can be seen.
            withFrameNanos {}
            panel.bringIntoView()
        }
    }
    StudyScaffold(
        ground = Skill.EXERCISE.tint,
        top = {
            TopBar(actions.onClose, count = "${state.number}/${state.total}") {
                PipRow(
                    pips(state.number, state.total),
                    "Câu ${state.number} trên ${state.total}",
                    color = Skill.EXERCISE.edge,
                )
            }
        },
        scroll = rememberScrollState(),
        footer = {
            if (checked) {
                AppButton("Tiếp tục", actions.onNext, Modifier.fillMaxWidth())
            } else {
                AppButton("Kiểm tra", actions.onCheck, Modifier.fillMaxWidth(), enabled = state.canCheck)
            }
        },
    ) {
        Heading(title(state.exercise), if (state.again) "Làm lại câu sai" else Skill.EXERCISE.label)
        Text(japaneseInline(japaneseTitle(state.exercise)), style = Type.smallStrong)
        Prompt(state, actions)
        when (state.exercise) {
            is ParticleExercise -> Particles(state, state.exercise, actions.onPick)
            is OrderExercise -> Tiles(state, actions.onTile)
            is ChoiceExercise -> Choices(state, state.exercise, actions.onPick)
        }
        Column(Modifier.bringIntoViewRequester(panel)) {
            if (checked) {
                Feedback(state, actions.onPlay) { actions.onGrammar(state.exercise.grammar) }
            } else {
                // Room for the panel, so that checking moves nothing above it.
                Column(Modifier.fillMaxWidth().heightIn(min = 140.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!state.alwaysFurigana) {
                        Text("Chạm vào chữ Hán để hiện cách đọc.", style = Type.small, textAlign = TextAlign.Center)
                    }
                    AppButton("Xem ngữ pháp", { actions.onGrammar(state.exercise.grammar) }, kind = ButtonKind.QUIET)
                }
            }
        }
    }
}

/** The Vietnamese sentence on its card, with the Japanese one when a particle is missing from it. */
@Composable
private fun Prompt(state: ExerciseState.Question, actions: ExerciseActions) {
    KarutaCard(Skill.EXERCISE, Modifier.fillMaxWidth(), size = CardSize.HERO, showKana = false) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { KanaBadge(Skill.EXERCISE, 36.dp) }
        Text(
            japaneseInline(state.exercise.vi),
            style = Type.headline.copy(fontSize = 22.sp),
            textAlign = TextAlign.Center,
        )
        val exercise = state.exercise
        if (exercise is ParticleExercise) {
            Spacer(Modifier.height(10.dp))
            val chosen = state.answer.picked.singleOrNull()?.let { exercise.options.getOrNull(it) }
            JapaneseSentence(
                state.words,
                fontSize = if (LocalDensity.current.fontScale > 1.15f) 23.sp else 28.sp,
                alwaysFurigana = state.alwaysFurigana,
                showHanViet = false,
                horizontalArrangement = Arrangement.Center,
                blank = { Blank(chosen, state.answer.checked, state.correct) },
            )
            // The sentence reads as one line to a screen reader; this says what is in the gap.
            Box(Modifier.size(1.dp).semantics { contentDescription = "Chỗ trống: ${chosen ?: "chưa chọn"}" })
        }
    }
}

@Composable
private fun Blank(text: String?, checked: Boolean, correct: Boolean) {
    val edge = when {
        !checked -> Palette.Ink
        correct -> Palette.Correct
        else -> Palette.Wrong
    }
    val ground = when {
        !checked -> if (text == null) Skill.EXERCISE.tint else Palette.White
        correct -> Palette.CorrectGround
        else -> Palette.WrongGround
    }
    Box(
        Modifier
            .padding(horizontal = 4.dp)
            .widthIn(min = 52.dp)
            .heightIn(min = 56.dp)
            .clip(Shapes.small)
            .background(ground)
            .then(
                if (text == null) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            Skill.EXERCISE.edge,
                            cornerRadius = CornerRadius(14.dp.toPx()),
                            style = Stroke(5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
                        )
                    }
                } else {
                    Modifier.border(3.dp, edge, Shapes.small)
                },
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val size = if (text.orEmpty().length > 6) 22.sp else 28.sp
        Text(japaneseText(text.orEmpty()), style = Type.japaneseSentence.copy(fontSize = size))
    }
}

/** How one option looks: never by colour alone. */
private data class Look(val edge: Color, val ground: Color, val word: String?, val icon: AppIcon?)

private fun look(index: Int, picked: Boolean, checked: Boolean, answer: Boolean, idle: Color): Look = when {
    !checked && picked -> Look(Palette.Ink, Skill.EXERCISE.tint, "Đã chọn", null)
    !checked -> Look(idle, Palette.White, null, null)
    answer && picked -> Look(Palette.Correct, Palette.CorrectGround, "Bạn chọn", AppIcon.CHECK)
    answer -> Look(Palette.Correct, Palette.CorrectGround, "Đáp án đúng", AppIcon.CHECK)
    picked -> Look(Palette.Wrong, Palette.WrongGround, "Bạn chọn", AppIcon.CROSS)
    else -> Look(Palette.OutlineIdle, Palette.White, null, null)
}

@Composable
private fun Particles(state: ExerciseState.Question, exercise: ParticleExercise, onPick: (Int) -> Unit) {
    // Two to a row once the words under the particle would no longer fit in a narrow card. Options
    // that are whole words, such as verb forms, get half a row, or a row each in smaller letters.
    val scale = LocalDensity.current.fontScale
    val longest = exercise.options.maxOf { it.length }
    val columns = when {
        longest == 1 -> if (scale > 1.15f) 2 else 4
        longest * scale <= 3.2f -> 2
        else -> 1
    }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        exercise.options.indices.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { i ->
                    val picked = i in state.answer.picked
                    val look = look(i, picked, state.answer.checked, exercise.options[i] in exercise.answers, Skill.EXERCISE.edge)
                    val tilt = if (state.answer.picked.contains(i) || state.answer.checked || columns == 2) 0f
                    else if (columns == 1) 0f
                    else if (i % 2 == 0) -1.8f else 1.8f
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(
                                min = when (columns) {
                                    4 -> 148.dp
                                    2 -> 112.dp
                                    else -> 64.dp
                                },
                            )
                            .rotate(tilt)
                            .cardShadow(Shapes.small, 6.dp)
                            .clip(Shapes.small)
                            .background(look.ground)
                            .border(5.dp, look.edge, Shapes.small)
                            .selectable(
                                selected = picked,
                                enabled = !state.answer.checked,
                                role = Role.RadioButton,
                                onClick = { onPick(i) },
                            )
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            japaneseText(exercise.options[i]),
                            style = Type.japaneseSentence.copy(fontSize = if (columns == 1) 24.sp else 44.sp),
                            textAlign = TextAlign.Center,
                        )
                        look.icon?.let { Icon(it, size = 20.dp, tint = look.edge, width = 3.4f) }
                        look.word?.let { Text(it, style = Type.smallStrong.copy(fontSize = 12.sp), textAlign = TextAlign.Center) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tiles(state: ExerciseState.Question, onTile: (Int) -> Unit) {
    val picked = state.answer.picked
    val checked = state.answer.checked
    val edge = when {
        !checked -> Skill.EXERCISE.edge
        state.correct -> Palette.Correct
        else -> Palette.Wrong
    }
    // The answer line. An unseen copy of every tile holds its full height from the start.
    Box(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.medium)
            .background(Palette.White)
            .border(3.dp, edge, Shapes.medium)
            .padding(10.dp)
            .semantics { contentDescription = "Câu của bạn" },
    ) {
        FlowRow(
            Modifier.alpha(0f).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.words.forEach { Tile(it, state.alwaysFurigana, null, "") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            picked.forEach { i ->
                Tile(state.words[i], state.alwaysFurigana, if (checked) null else ({ onTile(i) }), "Bỏ ra khỏi câu")
            }
        }
    }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.words.forEachIndexed { i, word ->
            if (i in picked) {
                // Its place stays, so the other tiles do not move.
                Box(Modifier.clip(Shapes.small).background(Palette.Disabled)) {
                    Box(Modifier.alpha(0f).clearAndSetSemantics {}) { Tile(word, state.alwaysFurigana, null, "") }
                }
            } else {
                Tile(word, state.alwaysFurigana, if (checked) null else ({ onTile(i) }), "Thêm vào câu")
            }
        }
    }
}

/** A word to place. Tapping a word with kanji also shows its reading. */
@Composable
private fun Tile(word: RubyWord, alwaysFurigana: Boolean, onClick: (() -> Unit)?, label: String) {
    Box(
        Modifier
            .widthIn(min = 56.dp)
            .heightIn(min = 56.dp)
            .then(
                if (onClick != null) {
                    Modifier.pressable(radius = 14.dp, onClickLabel = label, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .clip(Shapes.small)
            .background(Palette.White)
            .border(3.dp, Skill.EXERCISE.edge, Shapes.small)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (alwaysFurigana && word.reading != null) {
                Text(word.reading.orEmpty(), style = Type.furigana, color = Palette.Furigana)
            }
            // Practice shows no Hán Việt, only the Japanese.
            Text(japaneseText(word.text), style = Type.japaneseSentence)
        }
    }
}

@Composable
private fun Choices(state: ExerciseState.Question, exercise: ChoiceExercise, onPick: (Int) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.sentences.forEachIndexed { i, sentence ->
            val picked = i in state.answer.picked
            val look = look(i, picked, state.answer.checked, i in exercise.answers, Palette.OutlineIdle)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(Shapes.medium)
                    .background(look.ground)
                    .border(3.dp, look.edge, Shapes.medium)
                    .selectable(
                        selected = picked,
                        enabled = !state.answer.checked,
                        role = Role.RadioButton,
                        onClick = { onPick(i) },
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(Shapes.pill)
                        .background(if (picked || look.icon != null) look.edge else Palette.White)
                        .border(3.dp, if (picked || look.icon != null) look.edge else Palette.OutlineStrong, Shapes.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = look.icon ?: AppIcon.DOT.takeIf { picked }
                    icon?.let { Icon(it, size = 18.dp, tint = Palette.White, width = 3.2f) }
                }
                Column(Modifier.weight(1f)) {
                    // Tapping a word chooses the sentence and shows the word's reading.
                    JapaneseSentence(
                        sentence,
                        fontSize = if (LocalDensity.current.fontScale > 1.15f) 18.sp else 21.sp,
                        alwaysFurigana = state.alwaysFurigana,
                        showHanViet = false,
                        onWordClick = if (state.answer.checked) null else { _ -> onPick(i) },
                    )
                    look.word?.let { Text(it, style = Type.smallStrong) }
                }
            }
        }
    }
}

@Composable
private fun Feedback(state: ExerciseState.Question, onPlay: () -> Unit, onGrammar: () -> Unit) {
    val correct = state.correct
    val color = if (correct) Palette.Correct else Palette.Wrong
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp)
            .clip(Shapes.hero)
            .background(if (correct) Palette.CorrectGround else Palette.WrongGround)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(if (correct) AppIcon.CHECK else AppIcon.CROSS, size = 24.dp, tint = color, width = 3.4f)
            Text(if (correct) "Đúng" else "Chưa đúng", Modifier.weight(1f), style = Type.title.copy(fontSize = 22.sp), color = color)
            if (correct) Cat(CatPose.HAPPY, Modifier.width(44.dp), hidden = true)
        }
        if (!correct && state.solution.isNotEmpty()) {
            Text("Đáp án đúng", style = Type.smallStrong)
            Text(japaneseText(state.solution), style = Type.japaneseSentence.copy(fontSize = 20.sp))
        }
        Text(japaneseInline(state.exercise.explanation))
        val audio = state.audio.state(ExerciseViewModel.SENTENCE)
        AppButton(
            if (audio == AudioState.PLAYING) "Đang phát" else "Nghe câu đúng",
            onPlay,
            Modifier.fillMaxWidth(),
            kind = ButtonKind.SECONDARY,
            enabled = audio != AudioState.UNAVAILABLE,
            icon = if (audio == AudioState.PLAYING) AppIcon.STOP else AppIcon.SOUND,
        )
        AppButton("Xem ngữ pháp", onGrammar, kind = ButtonKind.QUIET)
    }
}

@Composable
private fun Result(state: ExerciseState.Result, actions: ExerciseActions) {
    val score: Score = state.score
    StudyScaffold(
        ground = Skill.EXERCISE.tint,
        top = { TopBar(actions.onClose) },
        footer = {
            val wide = Modifier.fillMaxWidth()
            if (score.passed) {
                AppButton("Về bài học", actions.onClose, wide)
                AppButton("Làm lại", actions.onRestart, wide, kind = ButtonKind.SECONDARY)
            } else {
                AppButton("Làm lại", actions.onRestart, wide)
                AppButton("Về bài học", actions.onClose, wide, kind = ButtonKind.SECONDARY)
            }
        },
    ) {
        Heading("Kết quả")
        KarutaCard(Skill.EXERCISE, Modifier.fillMaxWidth(), size = CardSize.HERO) {
            if (score.passed) Cat(CatPose.HAPPY, Modifier.width(96.dp).padding(bottom = 8.dp), hidden = true)
            Text("${score.correct}/${score.total}", style = Type.display.copy(fontSize = 56.sp))
            Text("câu đúng ngay lần đầu, ${score.percent}%", textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    score.passed -> "Phần này đã xong."
                    state.partDone -> "Lần này chưa đạt ${Score.PASS_PERCENT}%. Phần này vẫn đã xong."
                    else -> "Cần đúng từ ${Score.PASS_PERCENT}% để xong phần này."
                },
                style = Type.bodyStrong,
                textAlign = TextAlign.Center,
            )
        }
        if (state.revisit.isNotEmpty()) {
            Text("Nên xem lại", style = Type.title, modifier = Modifier.semantics { heading() })
            state.revisit.forEach { (id, title) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .pressable(radius = 16.dp, onClickLabel = "Xem ngữ pháp") { actions.onGrammar(id) }
                        .clip(Shapes.row)
                        .background(Palette.White)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(japaneseInline(title), Modifier.weight(1f), style = Type.choice)
                    Icon(AppIcon.NEXT, size = 20.dp)
                }
            }
        }
    }
}
