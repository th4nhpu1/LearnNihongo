package app.learnnihongo.ui.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.srs.Grade
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.core.strokes.Point
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AnswerPanel
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.ChoiceRow
import app.learnnihongo.ui.components.ChoiceState
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.japaneseText
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import app.learnnihongo.ui.write.WriteUi
import app.learnnihongo.ui.write.WritingBox
import app.learnnihongo.ui.write.writeMessage
import kotlinx.coroutines.delay

class ReviewActions(
    val onClose: () -> Unit = {},
    /** The serial of the card, so that a late tap cannot answer the next one. */
    val onChoose: (serial: String, choice: String) -> Unit = { _, _ -> },
    val onTell: (serial: String, remembered: Boolean) -> Unit = { _, _ -> },
    val onTouch: () -> Unit = {},
    val onStroke: (List<Point>) -> Unit = {},
    val onHint: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onRewrite: () -> Unit = {},
    val onOrder: () -> Unit = {},
    val onOrderShown: (Int) -> Unit = {},
    val onNext: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onAnother: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onDetail: (kind: String, id: String) -> Unit = { _, _ -> },
    val onPart: (LessonPart, String) -> Unit = { _, _ -> },
)

@Composable
fun ReviewRoute(
    container: AppContainer,
    lessonId: String,
    onClose: () -> Unit,
    onDetail: (String, String) -> Unit,
    onPart: (LessonPart, String) -> Unit,
) {
    val model: ReviewViewModel = viewModel(
        key = "review/$lessonId",
        factory = viewModelFactory {
            initializer {
                ReviewViewModel(
                    container.content, container.study, container.speaker, container.calendar,
                    createSavedStateHandle(), container.sfx,
                )
            }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.VOCAB.tint) { ui ->
        ReviewScreen(
            ui,
            ReviewActions(
                onClose = onClose,
                onChoose = model::choose,
                onTell = model::tell,
                onTouch = model::touch,
                onStroke = model::draw,
                onHint = model::hint,
                onSkip = model::skip,
                onRewrite = model::rewrite,
                onOrder = model::showOrder,
                onOrderShown = model::orderShown,
                onNext = model::next,
                onUndo = model::undo,
                onAnother = model::another,
                onPlay = model::play,
                onDetail = { kind, id ->
                    model.stopAudio()
                    onDetail(kind, id)
                },
                onPart = onPart,
            ),
        )
    }
}

private val Ground = Skill.VOCAB.tint

/** How long a second tap on "Tiếp tục" is kept off what appears under the finger. */
private const val SETTLE = 400L

/** S10: one card owns the screen: answer, see the result, go on. */
@Composable
fun ReviewScreen(ui: ReviewUi, actions: ReviewActions) {
    val body = ui.body
    val view = (body as? ReviewBody.Asking)?.card?.let { "${it.serial}/${it.answer != null}" }.orEmpty()
    var taps by remember { mutableIntStateOf(0) }
    var settled by remember { mutableStateOf(true) }
    LaunchedEffect(view, taps) {
        if (!settled) {
            delay(SETTLE)
            settled = true
        }
    }
    val calm = ReviewActions(
        onClose = { if (settled) actions.onClose() },
        onChoose = { serial, choice -> if (settled) actions.onChoose(serial, choice) },
        onTell = { serial, remembered -> if (settled) actions.onTell(serial, remembered) },
        onTouch = actions.onTouch,
        onStroke = actions.onStroke,
        onHint = { if (settled) actions.onHint() },
        onSkip = { if (settled) actions.onSkip() },
        onRewrite = { if (settled) actions.onRewrite() },
        onOrder = actions.onOrder,
        onOrderShown = actions.onOrderShown,
        onNext = {
            settled = false
            taps++
            actions.onNext()
        },
        onUndo = actions.onUndo,
        onAnother = { if (settled) actions.onAnother() },
        onPlay = actions.onPlay,
        onDetail = actions.onDetail,
        onPart = { part, lesson -> if (settled) actions.onPart(part, lesson) },
    )
    Column(Modifier.fillMaxSize().background(Ground)) {
        val asking = body !is ReviewBody.NothingDue
        TopBar(actions.onClose, count = if (asking) "${ui.done}/${ui.total}" else null) {
            if (asking && ui.total > 0) {
                PipRow(pips(ui.done * 8 / ui.total, 8), "Đã ôn ${ui.done} trên ${ui.total} thẻ")
            }
        }
        val rest = Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
        when (body) {
            is ReviewBody.Asking -> Asking(ui, body.card, calm, rest)
            is ReviewBody.Summary -> Summary(ui, body, calm, rest)
            is ReviewBody.NothingDue -> NothingDue(body, calm, rest)
        }
    }
}

/** Plain holders: what they keep never has to redraw anything by itself. */
private class Kept(var card: CardUi)

private class Leaving(var grade: Grade? = null)

@Composable
private fun Asking(ui: ReviewUi, card: CardUi, actions: ReviewActions, modifier: Modifier) {
    val reduced = LocalReducedMotion.current
    // Which way the answered card leaves.
    val leaving = remember { Leaving() }
    SideEffect { card.answer?.let { leaving.grade = it.grade } }
    // Keyed by the showing of a card, so that a stroke or an answer changes it in place.
    AnimatedContent(
        targetState = card.serial,
        transitionSpec = {
            if (reduced) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val enter = fadeIn(tween(Motion.DEAL, easing = Motion.Ease), 0.4f) +
                    scaleIn(tween(Motion.DEAL, easing = Motion.Ease), 0.95f) +
                    slideInVertically(tween(Motion.DEAL, easing = Motion.Ease)) { it / 30 }
                val out = tween<IntOffset>(Motion.GRADE_LEAVE, easing = Motion.EaseIn)
                val exit = fadeOut(tween(Motion.GRADE_LEAVE, easing = Motion.EaseIn)) +
                    if (leaving.grade == Grade.QUEN) slideOutHorizontally(out) { -it } else slideOutVertically(out) { -it }
                (enter togetherWith exit).apply { targetContentZIndex = -1f }
            }
        },
        label = "card",
        modifier = modifier,
    ) { serial ->
        // The card that leaves keeps its last look.
        val kept = remember { Kept(card) }
        if (serial == card.serial) kept.card = card
        Card(kept.card, ui.total - ui.done, ui.voice, actions)
    }
}

@Composable
private fun Card(card: CardUi, left: Int, voice: Boolean, actions: ReviewActions) {
    val answer = card.answer
    val ask = card.ask
    if (ask is Ask.Write && answer == null) {
        WriteQuestion(card, ask.ui, actions)
        return
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (ask) {
                is Ask.Choose -> {
                    Question(card, left, ask.recall)
                    Choices(card, ask, actions)
                }
                is Ask.Write -> {
                    KanjiPrompt(card)
                    WritingBox(
                        ask.ui,
                        size = 200.dp,
                        description = "Chữ ${card.word}",
                        onTouch = {},
                        onStroke = {},
                        onOrderShown = actions.onOrderShown,
                    )
                }
                Ask.Tell -> {
                    Question(card, left, recall = false)
                    if (answer != null && card.kind == ItemKind.KANJI) KanjiPrompt(card)
                }
            }
            if (answer != null) Result(card, answer, voice, actions)
        }
        if (answer != null) {
            FooterBar(Ground) { AppButton("Tiếp tục", actions.onNext, Modifier.fillMaxWidth()) }
        } else if (ask == Ask.Tell) {
            FooterBar(Ground) {
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton(
                        "Không nhớ",
                        { actions.onTell(card.serial, false) },
                        Modifier.weight(1f).fillMaxHeight(),
                        kind = ButtonKind.SECONDARY,
                    )
                    AppButton("Nhớ", { actions.onTell(card.serial, true) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

/** A card of the pile that waits under the one being asked. */
@Composable
private fun BoxScope.Under(angle: Float) {
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer {
                rotationZ = angle
                translationY = 4.dp.toPx()
            }
            .clip(Shapes.medium)
            .background(Palette.White)
            .border(8.dp, Skill.VOCAB.edge, Shapes.medium),
    )
}

/** The word, or its meaning when [recall]. It shows neither the reading nor Hán Việt. */
@Composable
private fun Question(card: CardUi, left: Int, recall: Boolean) {
    val skill = if (card.kind == ItemKind.KANJI) Skill.KANJI else Skill.VOCAB
    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        if (left > 2) Under(1.6f)
        if (left > 1) Under(-1.4f)
        KarutaCard(skill, Modifier.fillMaxWidth(), size = CardSize.MEDIUM, showKana = false) {
            KanaBadge(skill, 36.dp, Modifier.align(Alignment.End))
            if (recall) {
                Text(
                    japaneseInline(card.meaning),
                    style = Type.headline.copy(fontSize = 26.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
                    // Keeps the word on one line.
                    val fit = minOf(72.dp, maxWidth / (card.word.length.coerceAtLeast(1) * 1.05f))
                    Text(
                        japaneseText(card.word),
                        style = Type.japaneseHero.copy(fontSize = with(LocalDensity.current) { fit.toSp() }),
                        softWrap = false,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            Text(
                when {
                    card.ask == Ask.Tell -> "Bạn có nhớ nghĩa và cách đọc không?"
                    recall -> "Từ tiếng Nhật là gì?"
                    else -> "Từ này nghĩa là gì?"
                },
                color = Palette.Ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun Choices(card: CardUi, ask: Ask.Choose, actions: ReviewActions) {
    val answer = card.answer
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ask.choices.forEach { choice ->
            val right = choice.id == card.detailId
            val picked = choice.id == answer?.picked
            ChoiceRow(
                if (ask.recall) japaneseText(choice.text) else japaneseInline(choice.text),
                state = when {
                    answer == null -> ChoiceState.IDLE
                    right -> ChoiceState.CORRECT
                    picked -> ChoiceState.WRONG
                    else -> ChoiceState.IDLE
                },
                onClick = { actions.onChoose(card.serial, choice.id) },
                enabled = answer == null,
                stateWord = when {
                    picked -> "Bạn chọn"
                    answer != null && right -> "Đáp án đúng"
                    else -> null
                },
                style = if (ask.recall) Type.japaneseSentence else Type.choice,
            )
        }
    }
}

private val Meaning = Type.headline.copy(fontSize = 26.sp)

/** What the kanji means and how it is read, never its Hán Việt. */
@Composable
private fun KanjiPrompt(card: CardUi) {
    Column(Modifier.fillMaxWidth()) {
        Text(japaneseInline(card.meaning), style = Meaning, modifier = Modifier.semantics { heading() })
        Readings("Âm On", card.on)
        Readings("Âm Kun", card.kun)
    }
}

@Composable
private fun Readings(label: String, readings: List<String>) {
    if (readings.isEmpty()) return
    Text(japaneseInline("$label: ${readings.joinToString("、")}"), style = Type.body)
}

/**
 * The kanji, to be written from memory. Nothing here scrolls or changes size between strokes: the box takes
 * what the buttons, the message and the meaning leave, and only the meaning scrolls when text is very large.
 */
@Composable
private fun WriteQuestion(card: CardUi, write: WriteUi, actions: ReviewActions) {
    val practice = write.practice
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            val density = LocalDensity.current
            fun height(style: TextStyle, lines: Int): Dp = with(density) { (style.fontSize * (style.lineHeight.value * lines)).toDp() }
            val lines = if (density.fontScale > 1.15f) 3 else 2
            val free = maxHeight - height(Type.small, lines) - 16.dp
            val prompt = height(Meaning, 1) + height(Type.body, 2)
            val box = minOf(maxWidth, 340.dp, maxOf(200.dp, free - prompt)).coerceAtMost(free).coerceAtLeast(120.dp)
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) { KanjiPrompt(card) }
                WritingBox(
                    write,
                    size = box,
                    description = "Ô viết. Viết nét ${practice.doneStrokes + 1} trên ${practice.strokes.size}",
                    onTouch = actions.onTouch,
                    onStroke = actions.onStroke,
                    onOrderShown = actions.onOrderShown,
                )
                val bad = write.rejected != null
                val color = if (bad) Palette.Wrong else Palette.Ink
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (bad) AppIcon.WARN else AppIcon.PEN, size = 18.dp, tint = color)
                    Text(
                        writeMessage(write),
                        style = Type.small,
                        color = color,
                        minLines = lines,
                        maxLines = lines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
        FooterBar(Ground) {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The skip offer takes the place of the hint, which the box shows by itself by then.
                if (practice.canSkip) {
                    Tool("Bỏ qua nét này", Modifier.weight(1f), onClick = actions.onSkip)
                } else {
                    Tool("Gợi ý", Modifier.weight(1f), enabled = !practice.isHintShown, onClick = actions.onHint)
                }
                Tool("Viết lại chữ", Modifier.weight(1f), onClick = actions.onRewrite)
                Tool("Không nhớ", Modifier.weight(1f)) { actions.onTell(card.serial, false) }
            }
        }
    }
}

/** A compact secondary button: three fit side by side, as on S07. */
@Composable
private fun Tool(label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxHeight()
            .heightIn(min = 56.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(Shapes.pill)
            .background(if (enabled) Palette.White else Palette.Disabled)
            .then(if (enabled) Modifier.border(2.dp, Palette.Ink, Shapes.pill) else Modifier)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        Alignment.Center,
    ) {
        Text(
            label,
            style = Type.buttonCompact.copy(fontSize = 15.sp),
            color = if (enabled) Palette.Ink else Palette.Ink2,
            textAlign = TextAlign.Center,
        )
    }
}

/** One line on the answer itself and one on when the card comes back. */
internal fun resultText(card: CardUi, answer: AnswerUi): String {
    val written = answer.written
    val what = when {
        card.ask is Ask.Write && written == null -> "Chưa nhớ cách viết."
        written != null -> listOf(
            "lần sai" to written.mistakes,
            "gợi ý" to written.hintsUsed,
            "nét bỏ qua" to written.skippedStrokes,
        ).filter { it.second > 0 }
            .joinToString(", ") { (label, count) -> "$count $label" }
            .let { if (it.isEmpty()) "Viết đúng từ trí nhớ." else "$it." }
        card.meaning.isEmpty() -> null
        else -> card.word + card.reading?.let { " ($it)" }.orEmpty() + ": ${card.meaning}."
    }
    val next = answer.days?.let { "Ôn lại sau $it ngày." } ?: "Gặp lại trong phiên này."
    return listOfNotNull(what, next).joinToString("\n")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Result(card: CardUi, answer: AnswerUi, voice: Boolean, actions: ReviewActions) {
    val panel = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        // Wait for the panel to be laid out, then make sure it can be seen.
        withFrameNanos {}
        panel.bringIntoView()
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(panel), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnswerPanel(answer.correct, resultText(card, answer))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.Center,
        ) {
            if (voice) RoundIconButton(AppIcon.SOUND, "Nghe", actions.onPlay, ground = Palette.MintFold, raised = false)
            if (card.ask is Ask.Write) Link("Xem thứ tự nét", actions.onOrder)
            Link("Xem chi tiết", { actions.onDetail(card.detailKind, card.detailId) })
            Link("Hoàn tác", actions.onUndo, AppIcon.UNDO)
        }
    }
}

/** A quiet button with less air around it, so that several share a line. */
@Composable
private fun Link(label: String, onClick: () -> Unit, icon: AppIcon? = null) {
    Row(
        Modifier.pressable(onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, size = 20.dp, tint = Palette.Ink, width = 2.2f) }
        Text(label, style = Type.buttonCompact.copy(textDecoration = TextDecoration.Underline))
    }
}

@Composable
private fun Summary(ui: ReviewUi, body: ReviewBody.Summary, actions: ReviewActions, modifier: Modifier) {
    Column(modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Cat(CatPose.HAPPY, Modifier.width(150.dp), hidden = true)
            Text("Xong phiên ôn", style = Type.headline, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(body.reviewed, "Đã ôn", Skill.VOCAB, Modifier.weight(1f))
                Tile(body.forgotten, "Quên", Skill.KANJI, Modifier.weight(1f))
                Tile(body.stillDue, "Còn lại", Skill.GRAMMAR, Modifier.weight(1f))
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (body.stillDue > 0) {
                AppButton("Ôn tiếp ${body.stillDue} thẻ", actions.onAnother, Modifier.fillMaxWidth())
                AppButton("Về Hôm nay", actions.onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            } else {
                AppButton("Về Hôm nay", actions.onClose, Modifier.fillMaxWidth())
                body.nextPart?.let { part ->
                    AppButton(
                        "Học tiếp: ${part.skill.label}",
                        { actions.onPart(part, body.lessonId) },
                        Modifier.fillMaxWidth(),
                        kind = ButtonKind.SECONDARY,
                    )
                }
            }
            if (ui.canUndo) AppButton("Hoàn tác", actions.onUndo, kind = ButtonKind.QUIET, icon = AppIcon.UNDO)
        }
    }
}

@Composable
private fun Tile(number: Int, label: String, skill: Skill, modifier: Modifier) {
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 104.dp)
            .cardShadow(RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.White)
            .border(6.dp, skill.edge, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("$number", style = Type.display.copy(fontSize = 34.sp))
        Text(label, style = Type.small, textAlign = TextAlign.Center)
    }
}

@Composable
private fun NothingDue(body: ReviewBody.NothingDue, actions: ReviewActions, modifier: Modifier) {
    Column(modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Cat(CatPose.SLEEP, Modifier.width(220.dp), hidden = true)
            Text(
                if (body.hasCards) "Hết thẻ đến hạn" else "Chưa có thẻ ôn",
                style = Type.headline,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                when {
                    !body.hasCards -> "Học từ vựng hoặc kanji của bài 1 để có thẻ ôn."
                    body.nextDue != null -> "Lần ôn tiếp theo: ${body.nextDue} (${body.nextCount} thẻ)"
                    else -> "Có thể học tiếp trên lộ trình."
                },
                textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)) {
            AppButton("Về Hôm nay", actions.onClose, Modifier.fillMaxWidth())
        }
    }
}
