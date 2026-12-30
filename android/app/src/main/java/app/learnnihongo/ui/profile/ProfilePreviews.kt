package app.learnnihongo.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.learnnihongo.ui.MainTabs
import app.learnnihongo.data.Settings
import app.learnnihongo.data.backup.BackupSummary
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.exam.HistoryUi
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.theme.Skill

private val sample = ProfileUi(
    progress = ProgressUi(
        empty = false, due = 18, days = 5, cards = 42, lessonsCompleted = 0, lessons = 3,
        fresh = 10, learning = 32, known = 0,
        skills = listOf(
            SkillStat(Skill.GRAMMAR, "Ngữ pháp", "5/15", "mẫu câu"),
            SkillStat(Skill.EXERCISE, "Bài tập", "1/3", "Gần nhất 6/8"),
            SkillStat(Skill.READING, "Đọc", "0/3", "bài đọc"),
            SkillStat(Skill.LISTENING, "Nghe", "0/3", "bài nghe"),
            SkillStat(Skill.SPEAKING, "Nói", "0/15", "câu đã luyện"),
            SkillStat(Skill.WRITING, "Viết", "4/24", "chữ, 1 viết sạch"),
        ),
        history = listOf(HistoryRow(HistoryUi(1, "N5, toàn bài", "29/12/2026", "120/180", "ước tính"), true)),
    ),
    settings = Settings(),
    lessonId = "l01",
    lastBackup = "22/12/2026",
    backupOld = false,
    undoDate = null,
    voice = VoiceState.READY,
    recognition = RecognizerStatus.READY,
    phone = PhoneStatus(microphone = true, notifications = true),
)

private val nothing = sample.copy(
    progress = sample.progress.copy(empty = true, due = 0, days = 0, cards = 0, history = emptyList()),
    lastBackup = null,
)

@Composable
private fun Shown(ui: ProfileUi) = LearnNihongoTheme { ProfileScreen(ui, ProfileActions(), MainTabs, 4) }

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun Filled() = Shown(sample)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun Empty() = Shown(nothing)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun RestoreDialog() = Shown(
    sample.copy(
        dialog = ProfileDialog.Restore("22/12/2026", BackupSummary(0, 3, 30, 2), BackupSummary(0, 5, 42, 3)),
    ),
)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun Restored() = Shown(sample.copy(notice = Notice.RESTORED, undoDate = "30/12/2026"))

@Preview(widthDp = 360, heightDp = 740, fontScale = 1.5f)
@Composable
private fun NoVoiceLargeText() = Shown(
    sample.copy(voice = VoiceState.NO_VOICE, recognition = RecognizerStatus.PACK_MISSING, phone = PhoneStatus()),
)
