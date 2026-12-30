package app.learnnihongo.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.Token
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppDialog
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioButton
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.BlankSlot
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.CardFold
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.ChoiceRow
import app.learnnihongo.ui.components.ChoiceState
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.HanVietWord
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.ResultMessage
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.SwitchRow
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.preview.sampleSentence
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Gallery(onSeed: () -> Unit = {}, onSeedRest: () -> Unit = {}) {
    var tab by remember { mutableIntStateOf(0) }
    var switched by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Palette.GroundPath)) {
        Column(
            Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GalleryItems(switched, { switched = it }, { dialog = true }, onSeed, onSeedRest)
        }
        FooterBar(Palette.GroundPath, bottomInset = false) { AppButton("Thanh hành động", {}, Modifier.fillMaxWidth()) }
        TabBar(MainTabs, tab, { tab = it }, shadow = false)
    }
    if (dialog) {
        AppDialog(
            "Rời bài thi?",
            "Đồng hồ vẫn chạy khi bạn rời đi. Bỏ bài thi thì không lưu kết quả.",
            onDismiss = { dialog = false },
            primary = DialogAction("Làm tiếp") { dialog = false },
            others = listOf(DialogAction("Nộp phần thi") { dialog = false }, DialogAction("Bỏ bài thi") { dialog = false }),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryItems(
    switched: Boolean,
    onSwitch: (Boolean) -> Unit,
    onDialog: () -> Unit,
    onSeed: () -> Unit,
    onSeedRest: () -> Unit,
) {
    Text("Thư viện thành phần", style = Type.headline)
    AppButton("Mở app: 18 thẻ đến hạn", onSeed, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    AppButton("Mở app: hết thẻ", onSeedRest, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)

    Heading("Câu tiếng Nhật")
    KarutaCard(Skill.GRAMMAR, Modifier.fillMaxWidth(), showKana = false) {
        JapaneseSentence(sampleSentence, Modifier.fillMaxWidth())
        JapaneseSentence(sampleSentence, Modifier.fillMaxWidth(), alwaysFurigana = true)
        JapaneseSentence(sampleSentence, Modifier.fillMaxWidth(), fontSize = 30.sp)
        JapaneseSentence(
            listOf(sampleSentence.first(), RubyWord(Token("は", blank = true), listOf(CharUnit("は")), null)) +
                sampleSentence.drop(2),
            fontSize = 30.sp,
            blank = { BlankSlot() },
        )
    }

    Heading("Thẻ kỹ năng")
    Skill.entries.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { skill ->
                KarutaCard(skill, Modifier.weight(1f), onClick = {}) {
                    Text(skill.label, Modifier.padding(top = 36.dp), style = Type.title)
                }
            }
        }
    }
    KarutaCard(Skill.VOCAB, Modifier.fillMaxWidth(), size = CardSize.HERO, padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
        HanVietWord(listOf(CharUnit("学", "học"), CharUnit("生", "sinh")), Modifier.padding(16.dp))
        CardFold("Chạm để lật", Skill.VOCAB.edge)
    }
    KarutaCard(Skill.KANJI, Modifier.fillMaxWidth(), size = CardSize.MEDIUM) {
        HanVietWord(
            listOf(CharUnit("先", "tiên"), CharUnit("生", "sinh")),
            fontSize = 48.sp,
            labelStyle = Type.hanViet.copy(fontSize = 13.sp),
        )
    }

    Heading("Nút")
    AppButton("Nút chính", {}, Modifier.fillMaxWidth())
    AppButton("Nút phụ", {}, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcon.SOUND)
    AppButton("Nút nhẹ", {}, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    AppButton("Kiểm tra", {}, Modifier.fillMaxWidth(), enabled = false)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RoundIconButton(AppIcon.CLOSE, "Đóng", {})
        AudioButton(AudioState.IDLE, {})
        AudioButton(AudioState.IDLE, {}, slow = true)
        AudioButton(AudioState.PLAYING, {})
        AudioButton(AudioState.UNAVAILABLE, {})
        AudioButton(AudioState.IDLE, {}, iconOnly = true)
    }

    Heading("Thanh trên và tiến độ")
    TopBar({}, count = "2/8") { PipRow(pips(2, 8), "2 trên 8", pipWidth = 22.dp, pipHeight = 28.dp) }
    PipRow(pips(3, 8), "3 trên 8", colors = Skill.entries.map { it.edge })

    Heading("Chọn")
    SegmentedControl(listOf("Bình thường", "Nghe chậm"), 0, {})
    SwitchRow("Luôn hiện furigana", switched, onSwitch)
    ChoiceRow("Sinh viên", ChoiceState.IDLE, {})
    ChoiceRow("Giáo viên", ChoiceState.SELECTED, {}, stateWord = "Đã chọn")
    ChoiceRow("Sinh viên đại học người Việt Nam", ChoiceState.CORRECT, {}, stateWord = "Đáp án đúng")
    ChoiceRow("Nhân viên công ty", ChoiceState.WRONG, {}, stateWord = "Bạn chọn")

    Heading("Thông báo")
    ResultMessage(true, "は đánh dấu chủ đề của câu.")
    ResultMessage(false, "の nối hai danh từ, không đánh dấu chủ đề.")
    WarningNotice("Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài.", actionLabel = "Mở cài đặt")
    AppButton("Mở hộp thoại", onDialog, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)

    Heading("Mèo")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CatPose.entries.forEach { Cat(it, Modifier.width(150.dp)) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIcon.entries.forEach { Icon(it) }
    }
}

@Composable
private fun Heading(text: String) = Text(text, style = Type.title)
