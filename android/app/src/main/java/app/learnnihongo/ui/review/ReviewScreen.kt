package app.learnnihongo.ui.review

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import app.learnnihongo.data.AppContainer
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.HanVietWord
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

class ReviewActions(
    val onClose: () -> Unit = {},
    val onFlip: () -> Unit = {},
    val onGrade: (Grade, Int) -> Unit = { _, _ -> },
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
                ReviewViewModel(container.content, container.study, container.speaker, container.calendar, createSavedStateHandle())
            }
        },
    )
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.VOCAB.tint) { ui ->
        ReviewScreen(
            ui,
            ReviewActions(
                onClose = onClose,
                onFlip = model::flip,
                onGrade = model::grade,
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

/** S10: one card owns the screen: flip, grade, next. */
@Composable
fun ReviewScreen(ui: ReviewUi, actions: ReviewActions) {
    Column(Modifier.fillMaxSize().background(Ground)) {
        val asking = ui.body !is ReviewBody.NothingDue
        TopBar(actions.onClose, count = if (asking) "${ui.done}/${ui.total}" else null) {
            if (asking && ui.total > 0) {
                PipRow(pips(ui.done * 8 / ui.total, 8), "Đã ôn ${ui.done} trên ${ui.total} thẻ")
            }
        }
        val body = Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
        when (ui.body) {
            is ReviewBody.Asking -> Asking(ui, ui.body.card, actions, body)
            is ReviewBody.Summary -> Summary(ui, ui.body, actions, body)
            is ReviewBody.NothingDue -> NothingDue(ui.body, actions, body)
        }
    }
}

@Composable
private fun Asking(ui: ReviewUi, card: CardUi, actions: ReviewActions, modifier: Modifier) {
    val reduced = LocalReducedMotion.current
    // Which way the graded card leaves.
    var leaving by remember { mutableStateOf<Grade?>(null) }
    Column(modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp, bottom = 12.dp, start = 4.dp, end = 4.dp)) {
            val left = ui.total - ui.done
            if (left > 2) Under(3f)
            if (left > 1) Under(-2.6f)
            AnimatedContent(
                targetState = card,
                contentKey = { it.serial },
                transitionSpec = {
                    if (reduced) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val enter = fadeIn(tween(Motion.DEAL, easing = Motion.Ease), 0.4f) +
                            scaleIn(tween(Motion.DEAL, easing = Motion.Ease), 0.95f) +
                            slideInVertically(tween(Motion.DEAL, easing = Motion.Ease)) { it / 30 }
                        val out = tween<androidx.compose.ui.unit.IntOffset>(Motion.GRADE_LEAVE, easing = Motion.EaseIn)
                        val exit = fadeOut(tween(Motion.GRADE_LEAVE, easing = Motion.EaseIn)) + when (leaving) {
                            Grade.QUEN -> slideOutHorizontally(out) { -it }
                            Grade.KHO -> slideOutVertically(out) { it }
                            Grade.DUOC -> slideOutVertically(out) { -it }
                            Grade.DE -> slideOutHorizontally(out) { it }
                            null -> slideOutVertically(out) { 0 }
                        }
                        (enter togetherWith exit).apply { targetContentZIndex = -1f }
                    }
                },
                label = "card",
                modifier = Modifier.fillMaxSize(),
            ) { shown -> FlipCard(shown, ui.voice, actions) }
        }
        if (card.flipped) {
            Grades(card) { grade ->
                leaving = grade
                actions.onGrade(grade, card.logSize)
            }
        } else {
            Box(Modifier.fillMaxWidth().heightIn(min = 76.dp), Alignment.Center) {
                AppButton("Lật thẻ", actions.onFlip, Modifier.fillMaxWidth())
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp), Alignment.Center) {
            if (ui.canUndo) {
                Undo {
                    leaving = null
                    actions.onUndo()
                }
            }
        }
    }
}

@Composable
private fun Undo(onClick: () -> Unit) {
    AppButton("Hoàn tác", onClick, kind = ButtonKind.QUIET, icon = AppIcon.UNDO)
}

@Composable
private fun Under(angle: Float) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = angle
                translationY = 4.dp.toPx()
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Palette.White)
            .border(10.dp, Skill.VOCAB.edge, RoundedCornerShape(22.dp)),
    )
}

@Composable
private fun FlipCard(card: CardUi, voice: Boolean, actions: ReviewActions) {
    val reduced = LocalReducedMotion.current
    val angle = remember { Animatable(if (card.flipped) 180f else 0f) }
    LaunchedEffect(card.flipped) {
        val target = if (card.flipped) 180f else 0f
        if (reduced) angle.snapTo(target) else angle.animateTo(target, tween(Motion.FLIP, easing = Motion.Ease))
    }
    val back by remember { androidx.compose.runtime.derivedStateOf { angle.value > 90f } }
    val kanji = card.kind == ItemKind.KANJI
    val skill = if (kanji) Skill.KANJI else Skill.VOCAB
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = if (angle.value > 90f) angle.value - 180f else angle.value
                cameraDistance = 16f * density
            }
            .cardShadow(shape)
            .clip(shape)
            .background(Palette.White)
            .border(10.dp, skill.edge, shape),
    ) {
        if (back) Back(card, voice, actions) else Front(card, actions.onFlip)
        KanaBadge(skill, 48.dp, Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp))
    }
}

/** The whole face flips the card. It shows neither the reading nor Hán Việt. */
@Composable
private fun Front(card: CardUi, onFlip: () -> Unit) {
    val word = card.chars.joinToString("") { it.char }
    val label = when {
        card.recall -> "Lật thẻ. Nghĩa: ${card.meaning}. Từ tiếng Nhật là gì?"
        else -> "Lật thẻ $word"
    }
    Column(
        Modifier
            .fillMaxSize()
            .pressable(pressedScale = 1f, radius = 22.dp, onClick = onFlip)
            .testTag("front")
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), Alignment.Center) {
            if (card.recall) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(top = 56.dp).clearAndSetSemantics {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(card.meaning, style = Type.headline, textAlign = TextAlign.Center)
                    Text("Từ tiếng Nhật là gì?", color = Palette.Ink2, textAlign = TextAlign.Center)
                }
            } else {
                val size = with(LocalDensity.current) { fit(maxWidth, maxHeight, word.length, 112.dp).toSp() }
                Text(
                    word,
                    style = Type.japaneseHero.copy(fontSize = size),
                    softWrap = false,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
        Fold()
    }
}

/** A font size, in dp, that keeps [count] Japanese characters on one line. */
private fun fit(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, count: Int, max: androidx.compose.ui.unit.Dp) =
    minOf(max, width / (count.coerceAtLeast(1) * 1.05f), height * 0.6f)

/** The mint flap that covers the bottom of the hidden side. */
@Composable
private fun Fold() {
    Box(Modifier.fillMaxWidth().height(96.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val rise = 22.dp.toPx()
            val curve = Path().apply {
                moveTo(0f, rise)
                quadraticTo(size.width / 2, -rise, size.width, rise)
            }
            val fill = Path().apply {
                addPath(curve)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(fill, Palette.MintFold)
            drawPath(curve, Skill.VOCAB.edge, style = Stroke(3.dp.toPx()))
        }
        Icon(AppIcon.REPLAY, size = 34.dp, tint = Palette.DeepGreen, width = 2.4f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Back(card: CardUi, voice: Boolean, actions: ReviewActions) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val width = maxWidth
            val height = maxHeight
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 52.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                card.reading?.let {
                    Text(it, style = Type.japaneseSentence.copy(fontSize = 24.sp), textAlign = TextAlign.Center)
                }
                // Hán Việt labels can be wider than their kanji, so long words are smaller.
                val size = with(LocalDensity.current) { fit(width, height * 0.45f / 0.6f, card.chars.size, 88.dp).toSp() }
                val label = if (card.chars.size > 3) Type.hanViet else Type.hanVietHero
                HanVietWord(card.chars, fontSize = size, labelStyle = label)
                if (card.kind == ItemKind.KANJI) {
                    Readings("Âm On", card.on)
                    Readings("Âm Kun", card.kun)
                }
                Text(
                    japaneseInline(card.meaning),
                    style = Type.headline.copy(fontSize = 26.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            if (voice) {
                RoundIconButton(
                    AppIcon.SOUND,
                    "Nghe",
                    actions.onPlay,
                    ground = Palette.MintFold,
                    raised = false,
                )
            }
            Box(
                Modifier
                    .pressable { actions.onDetail(card.detailKind, card.detailId) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                Alignment.Center,
            ) {
                Text("Xem chi tiết", style = Type.buttonCompact.copy(textDecoration = TextDecoration.Underline))
            }
        }
    }
}

@Composable
private fun Readings(label: String, readings: List<String>) {
    if (readings.isEmpty()) return
    Text(japaneseInline("$label: ${readings.joinToString("、")}"), textAlign = TextAlign.Center)
}

@Composable
private fun Grades(card: CardUi, onGrade: (Grade) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .semantics { contentDescription = "Bạn nhớ thẻ này thế nào?" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            Triple(Grade.QUEN, "Quên", Skill.KANJI.edge),
            Triple(Grade.KHO, "Khó", Skill.LISTENING.edge),
            Triple(Grade.DUOC, "Được", Skill.VOCAB.edge),
            Triple(Grade.DE, "Dễ", Skill.GRAMMAR.edge),
        ).forEach { (grade, label, edge) ->
            val days = card.intervals.getValue(grade)
            val next = if (grade == Grade.QUEN) "trong phiên này" else "$days ngày"
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 76.dp)
                    .pressable(radius = 18.dp) { onGrade(grade) }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Palette.White)
                    .border(4.dp, edge, RoundedCornerShape(18.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(label, style = Type.button, maxLines = 1, softWrap = false)
                Text(next, style = Type.caption, textAlign = TextAlign.Center)
            }
        }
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
            if (ui.canUndo) Undo(actions.onUndo)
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
