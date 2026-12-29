package app.learnnihongo.ui.listening

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.learnnihongo.data.AppContainer
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.MessageCard
import app.learnnihongo.ui.components.QuestionBlock
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.WordPanel
import app.learnnihongo.ui.components.isExplained
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import kotlinx.coroutines.delay

class ListeningActions(
    val onClose: () -> Unit = {},
    val onToggle: () -> Unit = {},
    val onFromStart: () -> Unit = {},
    val onSpeed: (Speed) -> Unit = {},
    val onReplay: (Int) -> Unit = {},
    val onChoose: (String, Int) -> Unit = { _, _ -> },
    val onCheck: () -> Unit = {},
    val onRestart: () -> Unit = {},
    val onTap: (String, Int) -> Unit = { _, _ -> },
    val onCloseWord: () -> Unit = {},
    val onDetail: (String, String) -> Unit = { _, _ -> },
    val onInstallVoice: () -> Unit = {},
    val onRetryVoice: () -> Unit = {},
)

@Composable
fun ListeningRoute(container: AppContainer, lessonId: String, onClose: () -> Unit, onDetail: (String, String) -> Unit) {
    val context = LocalContext.current
    val model: ListeningViewModel = viewModel(
        key = "listening/$lessonId",
        factory = viewModelFactory {
            initializer {
                ListeningViewModel(
                    container.content, container.study, container.speaker, container.availability,
                    container.settings, createSavedStateHandle(), lessonId,
                )
            }
        },
    )
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.resumed() }
    DisposableEffect(model) {
        onDispose { if ((context as? Activity)?.isChangingConfigurations != true) model.stop() }
    }
    // The volume keys do not report to the app, so look once a second.
    LaunchedEffect(model) {
        while (true) {
            delay(1_000)
            model.refreshVolume()
        }
    }
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.LISTENING.tint) { ui ->
        ListeningScreen(
            ui,
            ListeningActions(
                onClose = onClose,
                onToggle = model::toggle,
                onFromStart = model::fromStart,
                onSpeed = model::speed,
                onReplay = model::replay,
                onChoose = model::choose,
                onCheck = model::check,
                onRestart = model::restart,
                onTap = model::tap,
                onCloseWord = model::close,
                onDetail = { kind, id ->
                    model.stop()
                    onDetail(kind, id)
                },
                onInstallVoice = {
                    try {
                        context.startActivity(container.speaker.installVoiceIntent())
                    } catch (_: ActivityNotFoundException) {
                        // A phone without a voice installer.
                    }
                },
                onRetryVoice = model::retryVoice,
            ),
        )
    }
}

private val Ground = Skill.LISTENING.tint
private val Brown = Skill.LISTENING.text

/** S14: a big play button, the questions, then the transcript as two speakers' cards. */
@Composable
fun ListeningScreen(ui: ListeningUi?, actions: ListeningActions) {
    if (ui == null) {
        Column(Modifier.fillMaxSize().background(Ground)) {
            TopBar(actions.onClose)
            MessageCard("Bài này chưa có phần nghe.", Modifier.padding(20.dp))
        }
        return
    }
    val attempt = ui.attempt
    val noVoice = ui.voice == VoiceState.NO_VOICE || ui.voice == VoiceState.FAILED
    val scroll = rememberScrollState()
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
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column {
                Text("Nghe: ${ui.title}", style = Type.headline.copy(fontSize = Type.title.fontSize * 1.26f), modifier = Modifier.semantics { heading() })
                Text(ui.situation)
                Text("Người nói: ${ui.speakers.joinToString(", ")}", style = Type.small)
            }
            if (noVoice) {
                NoVoice(ui.voice, actions)
                return@Column
            }
            attempt.score?.let { score ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text("Đúng ${score.correct}/${score.total} câu", style = Type.headline, modifier = Modifier.semantics { heading() })
                    if (!score.passed) Text("Cần đúng từ 70% để xong phần này.")
                }
            }
            if (ui.volumeZero) WarningNotice("Âm lượng đang tắt. Tăng âm lượng để nghe.")
            Player(ui, actions)
            ui.questions.forEachIndexed { i, question ->
                QuestionBlock(i + 1, question, attempt) { actions.onChoose(question.id, it) }
            }
            if (!attempt.checked) {
                Text("Lời thoại hiện sau khi kiểm tra.", style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            } else {
                AppButton("Làm lại", actions.onRestart, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET, icon = AppIcon.REPLAY)
                Transcript(ui, actions)
            }
        }
        FooterBar(Ground) {
            ui.popup?.takeIf { attempt.checked && !noVoice }?.let { WordPanel(it, actions.onCloseWord, actions.onDetail) }
            when {
                noVoice -> AppButton("Về bài học", actions.onClose, Modifier.fillMaxWidth())
                attempt.checked -> AppButton("Tiếp tục", actions.onClose, Modifier.fillMaxWidth())
                else -> AppButton("Kiểm tra", actions.onCheck, Modifier.fillMaxWidth(), enabled = attempt.canCheck)
            }
        }
    }
}

@Composable
private fun NoVoice(voice: VoiceState, actions: ListeningActions) {
    KarutaCard(Skill.LISTENING, Modifier.fillMaxWidth(), size = CardSize.MEDIUM) {
        Column(
            Modifier.padding(top = 36.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Palette.Warning).border(3.dp, Palette.Ink, CircleShape),
                Alignment.Center,
            ) { Icon(AppIcon.WARN, size = 40.dp, width = 2.6f) }
            Text("Chưa nghe được", style = Type.title, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(
                if (voice == VoiceState.FAILED) {
                    "Giọng đọc tiếng Nhật đang bị lỗi. Thử lại hoặc cài lại giọng đọc."
                } else {
                    "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài."
                },
                textAlign = TextAlign.Center,
            )
            AppButton("Mở cài đặt", actions.onInstallVoice, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            if (voice == VoiceState.FAILED) {
                AppButton("Thử lại", actions.onRetryVoice, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
            }
        }
    }
}

@Composable
private fun Player(ui: ListeningUi, actions: ListeningActions) {
    val compact = ui.attempt.checked
    val ready = ui.voice == VoiceState.READY
    val total = ui.lines.size
    val line = ui.line
    KarutaCard(
        Skill.LISTENING,
        Modifier.fillMaxWidth().semantics { contentDescription = "Trình phát" },
        size = CardSize.MEDIUM,
        showKana = false,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!compact) Cat(CatPose.HEADPHONES, Modifier.width(80.dp), hidden = true)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val size = if (compact) 64.dp else 88.dp
                Box(
                    Modifier
                        .size(size)
                        .pressable(enabled = ready, pressedScale = 0.95f, radius = size / 2, onClick = actions.onToggle)
                        .clip(CircleShape)
                        .background(if (ready) Brown else Palette.Disabled)
                        .semantics { contentDescription = if (ui.playing) "Dừng" else "Nghe" },
                    Alignment.Center,
                ) {
                    Icon(
                        if (ui.playing) AppIcon.STOP else AppIcon.PLAY,
                        size = size / 2,
                        tint = if (ready) Palette.White else Palette.Ink2,
                        width = 2.4f,
                    )
                }
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        when {
                            !ready -> "Đang tìm giọng đọc"
                            ui.playing -> "${ui.lines.getOrNull(line ?: 0)?.speaker} đang nói"
                            else -> "Hội thoại $total câu"
                        },
                        style = Type.title,
                    )
                    SoundBars(ui.playing)
                    Text(
                        when {
                            ui.failed -> "Chưa phát được. Bấm Nghe để thử lại."
                            ui.playing -> "Đang phát câu ${(line ?: 0) + 1}/$total"
                            line != null && ui.interrupted -> "Bị ngắt ở câu ${line + 1}/$total. Bấm Nghe để nghe tiếp."
                            line != null -> "Dừng ở câu ${line + 1}/$total. Bấm Nghe để nghe tiếp."
                            compact -> "Nghe lại để đối chiếu."
                            else -> "Có thể nghe nhiều lần."
                        },
                        style = Type.small,
                        color = Palette.Ink2,
                    )
                }
            }
            SegmentedControl(
                listOf("Bình thường", "Nghe chậm"),
                if (ui.speed == Speed.NORMAL) 0 else 1,
                { actions.onSpeed(if (it == 0) Speed.NORMAL else Speed.SLOW) },
            )
            AppButton("Nghe lại từ đầu", actions.onFromStart, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcon.REPLAY, enabled = ready)
        }
    }
}

/** Move only while playing; the words beside them say the same. */
@Composable
private fun SoundBars(playing: Boolean) {
    val moving = playing && !LocalReducedMotion.current
    val heights = listOf(16, 30, 22, 32, 18, 26)
    Row(
        Modifier.height(32.dp).clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        heights.forEachIndexed { i, height ->
            val scale = if (moving) {
                val transition = rememberInfiniteTransition(label = "bars")
                transition.animateFloat(
                    0.35f, 1f,
                    infiniteRepeatable(tween(Motion.SOUND_BAR, delayMillis = i * 60), RepeatMode.Reverse),
                    label = "bar",
                ).value
            } else {
                1f
            }
            val shown = if (playing) height * scale else 6f
            Box(Modifier.size(6.dp, shown.dp).clip(RoundedCornerShape(3.dp)).background(Brown))
        }
    }
}

@Composable
private fun Transcript(ui: ListeningUi, actions: ListeningActions) {
    Text("Lời thoại", style = Type.title, modifier = Modifier.semantics { heading() })
    ui.lines.forEachIndexed { index, line ->
        val right = line.side != 0
        val on = ui.replaying == index || (ui.playing && ui.line == index)
        val key = line.answers.isNotEmpty()
        val shape = RoundedCornerShape(18.dp, 18.dp, if (right) 4.dp else 18.dp, if (right) 18.dp else 4.dp)
        Box(Modifier.fillMaxWidth(), if (right) Alignment.CenterEnd else Alignment.CenterStart) {
            Column(
                Modifier
                    .fillMaxWidth(0.94f)
                    .clip(shape)
                    .background(if (on) androidx.compose.ui.graphics.Color(0xFFFFDDAA) else Palette.White)
                    .then(
                        if (key) {
                            Modifier.drawBehind {
                                drawRoundRect(
                                    Palette.Correct,
                                    cornerRadius = CornerRadius(18.dp.toPx()),
                                    style = Stroke(10.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
                                )
                            }
                        } else {
                            Modifier.border(5.dp, if (right) Skill.LISTENING.edge else Palette.Ink, shape)
                        },
                    )
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(line.speaker, style = Type.buttonCompact, modifier = Modifier.weight(1f))
                    val replaying = ui.replaying == index
                    RoundIconButton(
                        if (replaying) AppIcon.STOP else AppIcon.SOUND,
                        if (replaying) "Dừng câu của ${line.speaker}" else "Nghe lại câu ${index + 1} của ${line.speaker}",
                        { actions.onReplay(index) },
                        ground = if (replaying) Brown else Ground,
                        tint = if (replaying) Palette.White else Palette.Ink,
                        raised = false,
                        enabled = ui.voice == VoiceState.READY,
                    )
                }
                JapaneseSentence(
                    line.words,
                    fontSize = 19.sp,
                    alwaysFurigana = ui.alwaysFurigana,
                    onWordClick = { actions.onTap(line.id, it) },
                    isTappable = { it.token.isExplained() },
                    selected = ui.selected?.takeIf { it.substringBefore(':') == line.id }?.substringAfter(':')?.toInt(),
                )
                Text(line.vi, style = Type.small)
                if (key) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(AppIcon.FLAG, size = 14.dp, tint = Palette.Correct, width = 2.6f)
                        Text("Câu trả lời nằm ở đây (câu ${line.answers.joinToString(", ")})", style = Type.smallStrong, color = Palette.Correct)
                    }
                }
            }
        }
    }
    if (ui.glosses.isNotEmpty()) {
        Text("Từ mới", style = Type.title, modifier = Modifier.semantics { heading() })
        ui.glosses.forEach { (ja, vi) -> Text(japaneseInline("$ja: $vi")) }
    }
}
