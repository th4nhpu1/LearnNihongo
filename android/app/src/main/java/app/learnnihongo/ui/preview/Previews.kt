package app.learnnihongo.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.ui.Placeholder
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AudioButton
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.ChoiceRow
import app.learnnihongo.ui.components.ChoiceState
import app.learnnihongo.ui.components.DialogAction
import app.learnnihongo.ui.components.DialogCard
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.ResultMessage
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.SwitchRow
import app.learnnihongo.ui.components.TabBar
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.lesson.LessonScreen
import app.learnnihongo.ui.path.PathScreen
import app.learnnihongo.ui.placeholder.PlaceholderScreen
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type
import app.learnnihongo.ui.today.TodayScreen

@Preview(name = "M34", widthDp = 384, heightDp = 832, locale = "vi")
@Preview(name = "360", widthDp = 360, heightDp = 740, fontScale = 1.3f, locale = "vi")
annotation class PhonePreviews

@Composable
private fun Sample(content: @Composable () -> Unit) = LearnNihongoTheme(reducedMotion = true, content = content)

@Composable
private fun Stack(content: @Composable () -> Unit) = Sample {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@PhonePreviews
@Composable
private fun TodayDue() = Sample { TodayScreen(sampleTodayDue, {}, {}, {}) }

@PhonePreviews
@Composable
private fun TodayNothingDue() = Sample { TodayScreen(sampleTodayRest, {}, {}, {}) }

@PhonePreviews
@Composable
private fun Path() = Sample { PathScreen(samplePath, {}, {}) }

@PhonePreviews
@Composable
private fun Lesson() = Sample { LessonScreen(sampleLessonState(), {}, {}) }

@PhonePreviews
@Composable
private fun NotBuilt() = Sample { PlaceholderScreen(Placeholder.GRAMMAR, {}) }

@Preview(widthDp = 384)
@Composable
private fun CardAndButtons() = Stack {
    KarutaCard(Skill.READING, Modifier.fillMaxWidth()) { Text("Đọc", style = Type.title) }
    AppButton("Nút chính", {}, Modifier.fillMaxWidth())
    AppButton("Nút phụ", {}, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
    AppButton("Nút nhẹ", {}, Modifier.fillMaxWidth(), kind = ButtonKind.QUIET)
    AppButton("Kiểm tra", {}, Modifier.fillMaxWidth(), enabled = false)
    AudioButton(AudioState.IDLE, {}, slow = true)
}

@Preview(widthDp = 384)
@Composable
private fun Bars() = Sample {
    Column {
        TopBar({}, count = "2/8") { PipRow(pips(2, 8), "2 trên 8") }
        FooterBar(Palette.GroundPath, bottomInset = false) { AppButton("Học tiếp: Kanji", {}, Modifier.fillMaxWidth()) }
        TabBar(MainTabs, 0, {})
    }
}

@Preview(widthDp = 384)
@Composable
private fun Controls() = Stack {
    SegmentedControl(listOf("Bình thường", "Nghe chậm"), 0, {})
    SwitchRow("Hiện cách đọc", true, {})
    ChoiceRow("Sinh viên", ChoiceState.IDLE, {})
    ChoiceRow("Giáo viên", ChoiceState.CORRECT, {}, stateWord = "Đáp án đúng")
    ResultMessage(false, "の nối hai danh từ.")
    WarningNotice("Chưa có giọng đọc tiếng Nhật.", actionLabel = "Mở cài đặt")
}

@Preview(widthDp = 384)
@Composable
private fun DialogContent() = Stack {
    val stay = DialogAction("Làm tiếp") {}
    DialogCard("Rời bài thi?", "Đồng hồ vẫn chạy khi bạn rời đi.", stay, listOf(DialogAction("Bỏ bài thi") {}), stay)
}

@Preview(widthDp = 360, fontScale = 1.5f)
@Composable
private fun Sentence() = Stack { JapaneseSentence(sampleSentence, alwaysFurigana = true) }

@Preview(widthDp = 384)
@Composable
private fun Cats() = Stack { CatPose.entries.forEach { Cat(it, Modifier.width(120.dp)) } }
