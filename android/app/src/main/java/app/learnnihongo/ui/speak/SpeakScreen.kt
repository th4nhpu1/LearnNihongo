package app.learnnihongo.ui.speak

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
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
import app.learnnihongo.core.speech.SpeechMatch
import app.learnnihongo.data.AppContainer
import app.learnnihongo.data.SelfAssessment
import app.learnnihongo.device.DeviceAvailability
import app.learnnihongo.device.Listening
import app.learnnihongo.device.RecognitionError
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.RecorderState
import app.learnnihongo.device.RecordingProblem
import app.learnnihongo.device.Speed
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.StateScreen
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioButton
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.MessageCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.kanaSpace
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

class SpeakActions(
    val onClose: () -> Unit = {},
    val onPlay: (Speed) -> Unit = {},
    val onMic: (MicUse) -> Unit = {},
    val onStopListening: () -> Unit = {},
    val onStopRecording: () -> Unit = {},
    val onPlayRecording: () -> Unit = {},
    val onAssess: (SelfAssessment) -> Unit = {},
    val onDownload: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onLater: () -> Unit = {},
    val onAppSettings: () -> Unit = {},
    val onInstallVoice: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onAgain: () -> Unit = {},
)

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // A phone without that settings page: nothing to open.
    }
}

@Composable
fun SpeakRoute(container: AppContainer, lessonId: String, onClose: () -> Unit, onSetup: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val model: SpeakViewModel = viewModel(
        key = "speak/$lessonId",
        factory = viewModelFactory {
            initializer {
                SpeakViewModel(
                    container.content, container.study, container.speaker,
                    container.newRecognizer(), container.newRecorder(),
                    container.availability, container.settings, createSavedStateHandle(), lessonId,
                    container.sfx,
                ) { DeviceAvailability.microphoneGranted(app) }
            }
        },
    )
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), model::permissionResult)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.resumed() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        // A rotation is not the background.
        if ((context as? Activity)?.isChangingConfigurations != true) model.backgrounded()
    }
    val state by model.state.collectAsStateWithLifecycle()
    StateScreen(state, Skill.SPEAKING.tint) { ui ->
        SpeakScreen(
            ui,
            SpeakActions(
                onClose = onClose,
                onPlay = model::play,
                onMic = model::use,
                onStopListening = model::stopListening,
                onStopRecording = model::stopRecording,
                onPlayRecording = model::playRecording,
                onAssess = model::assess,
                onDownload = model::download,
                onAllow = {
                    model.allow()
                    permission.launch(Manifest.permission.RECORD_AUDIO)
                },
                onLater = model::later,
                onAppSettings = {
                    context.open(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                },
                onInstallVoice = onSetup,
                onNext = model::next,
                onAgain = model::again,
            ),
        )
    }
}

private val Ground = Skill.SPEAKING.tint
private val Pink = Skill.SPEAKING.text
private const val PITCH_NOTE = "Chỉ so từ nhận ra được, không chấm cao độ."

/** S08: listen to the phrase, say it, see which words were recognised; or record and compare. */
@Composable
fun SpeakScreen(ui: SpeakUi, actions: SpeakActions) {
    val summary = ui.summary
    Column(Modifier.fillMaxSize().background(Ground)) {
        val at = if (summary != null) ui.total else ui.index + 1
        TopBar(actions.onClose, count = "$at/${ui.total}") {
            PipRow(pips(at, ui.total), "Câu $at trên ${ui.total}", color = Skill.SPEAKING.edge, pipWidth = 26.dp)
        }
        if (summary != null) {
            Summary(summary, actions, Modifier.weight(1f))
            return@Column
        }
        val scroll = rememberScrollState()
        // A new phrase starts at the top. After a recording the self rating, or why there is none, comes into view.
        LaunchedEffect(ui.index) { scroll.scrollTo(0) }
        val ended = ui.recorder is RecorderState.Recorded || ui.recorder is RecorderState.Discarded
        LaunchedEffect(ended) { if (ended) scroll.scrollTo(scroll.maxValue) }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PhraseCard(ui, actions)
            val recognition = !ui.micRefused &&
                (ui.status == RecognizerStatus.READY || ui.status == RecognizerStatus.CHECKING)
            if (ui.micRefused) {
                MessageCard(
                    "Chưa được dùng micro nên chưa ghi âm và nhận dạng được. Vẫn đọc và nghe câu mẫu được.",
                    actionLabel = "Mở cài đặt",
                    onAction = actions.onAppSettings,
                )
            } else {
                if (recognition) {
                    // What was heard, or why nothing was, comes into view by itself.
                    val outcome = remember { BringIntoViewRequester() }
                    val failed = ui.listening is Listening.Failed
                    LaunchedEffect(ui.match, failed) {
                        if (ui.match != null || failed) {
                            withFrameNanos {}
                            outcome.bringIntoView()
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth().bringIntoViewRequester(outcome),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { Recognition(ui, actions) }
                } else {
                    NoPack(ui, actions)
                }
                Compare(ui, actions, main = !recognition)
            }
        }
        FooterBar(Ground) {
            AppButton(
                "Tiếp tục",
                actions.onNext,
                Modifier.fillMaxWidth(),
                kind = if (ui.hasAttempt) ButtonKind.PRIMARY else ButtonKind.SECONDARY,
            )
        }
    }
    if (ui.asking) {
        val later = DialogAction("Để sau", actions.onLater)
        AppDialog(
            "Cho phép dùng micro",
            "Phần Nói cần micro để nghe bạn nói và để ghi âm. Âm thanh không được giữ lại hay gửi ra khỏi máy.",
            onDismiss = actions.onLater,
            primary = DialogAction("Cho phép", actions.onAllow),
            others = listOf(later),
            safe = later,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhraseCard(ui: SpeakUi, actions: SpeakActions) {
    val size = CardSize.HERO
    KarutaCard(Skill.SPEAKING, Modifier.fillMaxWidth(), size = size, kanaSize = 44.dp, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(end = kanaSpace(44.dp, 12.dp)), Alignment.CenterStart) {
            Text("Nghe rồi nói theo", style = Type.title, modifier = Modifier.semantics { heading() })
        }
        JapaneseSentence(
            ui.words,
            Modifier.fillMaxWidth().padding(top = 8.dp),
            fontSize = 22.sp,
            alwaysFurigana = ui.alwaysFurigana,
            showHanViet = false,
            horizontalArrangement = Arrangement.Center,
        )
        Text(ui.vi, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        val available = ui.voice == VoiceState.READY || ui.voice == VoiceState.CHECKING
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(Speed.NORMAL, Speed.SLOW).forEach { speed ->
                AudioButton(
                    when {
                        !available -> AudioState.UNAVAILABLE
                        ui.playing == speed -> AudioState.PLAYING
                        else -> AudioState.IDLE
                    },
                    { actions.onPlay(speed) },
                    slow = speed == Speed.SLOW,
                    ground = Ground,
                )
            }
        }
        if (!available) {
            Text("Chưa có giọng đọc tiếng Nhật.", style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            AppButton("Mở cài đặt", actions.onInstallVoice, kind = ButtonKind.QUIET)
        }
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Type.small, color = Palette.Ink2, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

@Composable
private fun Mic(label: String, recording: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Box(
            Modifier
                .size(104.dp)
                .pressable(enabled = enabled, pressedScale = 0.95f, radius = 52.dp, onClick = onClick)
                .clip(CircleShape)
                .background(if (!enabled) Palette.Disabled else if (recording) Palette.Ink else Palette.Cta)
                .border(6.dp, if (recording) Skill.SPEAKING.edge else Palette.White, CircleShape)
                .semantics { contentDescription = label },
            Alignment.Center,
        ) {
            Icon(
                if (recording) AppIcon.STOP else AppIcon.MIC,
                size = 46.dp,
                tint = if (enabled) Palette.White else Palette.Ink2,
                width = 2.2f,
            )
        }
    }
}

@Composable
private fun Cue(text: String) {
    Text(
        text,
        style = Type.title,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Recognition(ui: SpeakUi, actions: SpeakActions) {
    val match = ui.match
    when (val listening = ui.listening) {
        Listening.Starting, Listening.Hearing, Listening.Processing -> {
            Mic("Dừng nghe", recording = true, enabled = listening != Listening.Processing, actions.onStopListening)
            Cue(
                when (listening) {
                    Listening.Starting -> "Đang chuẩn bị"
                    Listening.Hearing -> "Đang nghe. Bấm để dừng."
                    else -> "Đang xử lý"
                },
            )
        }
        is Listening.Failed -> {
            Mic("Nói lại", recording = false, enabled = true) { actions.onMic(MicUse.LISTEN) }
            Cue(
                when (listening.error) {
                    RecognitionError.NOTHING_HEARD -> "Không nghe rõ. Thử nói lại."
                    RecognitionError.BUSY -> "Micro đang bận. Thử lại, hoặc ghi âm và so sánh."
                    RecognitionError.INTERRUPTED -> "Đã dừng nghe. Lần này không tính."
                    RecognitionError.NO_PERMISSION -> "Chưa được dùng micro."
                    RecognitionError.OTHER -> "Chưa nhận dạng được. Thử lại, hoặc ghi âm và so sánh."
                },
            )
        }
        else -> if (match == null) {
            Mic("Bấm để nói", recording = false, enabled = ui.status == RecognizerStatus.READY) { actions.onMic(MicUse.LISTEN) }
            Cue(if (ui.status == RecognizerStatus.READY) "Bấm để nói" else "Đang kiểm tra nhận dạng giọng nói")
        } else {
            Result(match, actions)
        }
    }
    if (ui.suggestRecording) Note("Đã thử 3 lần. Có thể ghi âm và so sánh, hoặc sang câu tiếp theo.")
    if (match == null || ui.listening !is Listening.Result && ui.listening != Listening.Idle) Note(PITCH_NOTE)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Result(match: SpeechMatch, actions: SpeakActions) {
    val got = match.words.count { it.matched }
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.White).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Nhận ra $got/${match.words.size} từ",
            style = Type.title,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            match.words.forEach { word ->
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier
                        .heightIn(min = 36.dp)
                        .clip(shape)
                        .background(if (word.matched) Palette.CorrectGround else Palette.White)
                        .then(
                            if (word.matched) {
                                Modifier.border(2.dp, Palette.Correct, shape)
                            } else {
                                Modifier.drawBehind {
                                    drawRoundRect(
                                        Palette.Wrong,
                                        cornerRadius = CornerRadius(12.dp.toPx()),
                                        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
                                    )
                                }
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .semantics(mergeDescendants = true) {
                            if (word.matched) contentDescription = "Đã nhận ra ${word.text}"
                        },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = if (word.matched) Palette.Correct else Palette.Wrong
                    Icon(if (word.matched) AppIcon.CHECK else AppIcon.CROSS, size = 18.dp, tint = color, width = 3.2f)
                    Text(word.text, style = Type.japaneseSentence.copy(fontSize = 17.sp), color = if (word.matched) Palette.Ink else color)
                    if (!word.matched) Text("chưa nhận ra", style = Type.caption, color = color)
                }
            }
        }
        Text(japaneseInline("Đã nghe: ${match.heard}"), style = Type.small)
        AppButton("Nói lại", { actions.onMic(MicUse.LISTEN) }, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcon.MIC)
        Note(PITCH_NOTE)
    }
}

@Composable
private fun NoPack(ui: SpeakUi, actions: SpeakActions) {
    when (ui.status) {
        RecognizerStatus.PACK_MISSING -> MessageCard(
            (if (ui.download.failed) "Chưa tải được gói. " else "Chưa có gói nhận dạng tiếng Nhật. ") +
                "Vẫn ghi âm và nghe lại được.",
            actionLabel = if (ui.download.failed) "Thử tải lại" else "Tải gói nhận dạng",
            onAction = actions.onDownload,
        )
        RecognizerStatus.DOWNLOADING -> MessageCard(
            "Đang tải gói nhận dạng" + (ui.download.percent?.let { " $it%" } ?: "") + ". Vẫn ghi âm và nghe lại được.",
        )
        else -> MessageCard("Máy này chưa nhận dạng được tiếng Nhật ngoại tuyến. Vẫn ghi âm và nghe lại được.")
    }
}

/** Record and compare (UC07). With [main], recording is the main activity and takes the big microphone. */
@Composable
private fun Compare(ui: SpeakUi, actions: SpeakActions, main: Boolean) {
    val recording = ui.recorder == RecorderState.Recording
    val recorded = ui.recorder as? RecorderState.Recorded
    val voice = ui.voice == VoiceState.READY || ui.voice == VoiceState.CHECKING
    val toggle = { if (recording) actions.onStopRecording() else actions.onMic(MicUse.RECORD) }
    val label = if (recording) "Dừng ghi" else if (recorded != null) "Ghi lại" else "Ghi âm"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Ghi âm và so sánh", style = Type.title, modifier = Modifier.semantics { heading() })
        if (main) {
            Mic(label, recording, enabled = true, toggle)
            Cue(if (recording) "Đang ghi. Bấm để dừng." else if (recorded != null) "Bấm để ghi lại" else "Bấm để ghi âm")
        }
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!main) Choice(if (recording) AppIcon.STOP else AppIcon.MIC, label, recording, true, Modifier.weight(1f), toggle)
            Choice(AppIcon.SOUND, "Câu mẫu", ui.playing != null, voice, Modifier.weight(1f)) { actions.onPlay(Speed.NORMAL) }
            Choice(AppIcon.PLAY, "Bản của bạn", recorded?.playing == true, recorded != null, Modifier.weight(1f), actions.onPlayRecording)
        }
        Note(
            when (val state = ui.recorder) {
                RecorderState.Empty -> if (voice) "Ghi âm rồi nghe hai bản để so sánh." else "Chưa có giọng đọc nên chưa so sánh được. Vẫn nghe lại được bản của bạn."
                RecorderState.Recording -> "Đang ghi, tối đa 15 giây"
                is RecorderState.Recorded -> when {
                    state.playbackFailed -> "Chưa phát được bản ghi. Thử ghi lại."
                    state.playing -> "Đang phát bản của bạn"
                    voice -> "Đã ghi âm. Nghe hai bản để so sánh."
                    else -> "Chưa có giọng đọc nên chưa so sánh được. Vẫn nghe lại được bản của bạn."
                }
                is RecorderState.Discarded -> when (state.problem) {
                    RecordingProblem.SILENT -> "Không thu được tiếng. Ghi lại."
                    RecordingProblem.INTERRUPTED -> "Bản ghi bị gián đoạn. Ghi lại."
                    RecordingProblem.NO_PERMISSION -> "Chưa được dùng micro."
                    RecordingProblem.FAILED -> "Ghi âm không thành công. Ghi lại."
                }
            },
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (recorded != null) {
            SegmentedControl(
                listOf("Ổn", "Cần luyện thêm"),
                when (ui.assessment) {
                    SelfAssessment.GOOD -> 0
                    SelfAssessment.NEEDS_PRACTICE -> 1
                    null -> -1
                },
                { actions.onAssess(if (it == 0) SelfAssessment.GOOD else SelfAssessment.NEEDS_PRACTICE) },
                selectedColor = Pink,
            )
        }
    }
}

@Composable
private fun Choice(icon: AppIcon, label: String, active: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val color = if (!enabled) Palette.Ink2 else if (active) Palette.White else Palette.Ink
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 76.dp)
            .pressable(enabled = enabled, radius = 18.dp, role = Role.Button, onClick = onClick)
            .clip(shape)
            .background(if (!enabled) Ground else if (active) Pink else Palette.White)
            .border(3.dp, if (!enabled) Palette.OutlineStrong else if (active) Pink else Skill.SPEAKING.edge, shape)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, size = 26.dp, tint = color)
        Text(label, style = Type.smallStrong, color = color, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Summary(summary: SpeakSummary, actions: SpeakActions, modifier: Modifier) {
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Xong phần nói", style = Type.headline, modifier = Modifier.semantics { heading() })
            Text("Đã thử ${summary.attempted}/${summary.total} câu")
            if (summary.rows.isEmpty()) {
                // With nothing tried there is nothing to say about what needs practice.
                if (summary.attempted > 0) Text("Không có câu nào cần luyện lại.")
            } else {
                Text("Câu nên luyện lại", style = Type.title, modifier = Modifier.semantics { heading() })
                summary.rows.forEach { row ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(Shapes.medium)
                            .background(Palette.White)
                            .border(5.dp, Skill.SPEAKING.edge, Shapes.medium)
                            .padding(14.dp)
                            .semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(japaneseInline(row.text), style = Type.japaneseSentence.copy(fontSize = 20.sp))
                        Text(row.vi)
                        Text(row.note, style = Type.smallStrong, color = Pink)
                    }
                }
            }
            Text(PITCH_NOTE, style = Type.small, color = Palette.Ink2)
        }
        FooterBar(Ground) {
            AppButton("Về bài học", actions.onClose, Modifier.fillMaxWidth())
            AppButton("Luyện lại từ đầu", actions.onAgain, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
        }
    }
}
