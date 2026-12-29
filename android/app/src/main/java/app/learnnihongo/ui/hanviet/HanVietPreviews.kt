package app.learnnihongo.ui.hanviet

import androidx.compose.runtime.Composable
import app.learnnihongo.core.content.FalseFriend
import app.learnnihongo.core.hanviet.KanjiEntry
import app.learnnihongo.core.hanviet.PatternExample
import app.learnnihongo.core.hanviet.PatternSummary
import app.learnnihongo.core.hanviet.SearchResult
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.hanviet.WordEntry
import app.learnnihongo.core.hanviet.WordFamily
import app.learnnihongo.ui.preview.PhonePreviews
import app.learnnihongo.ui.theme.LearnNihongoTheme

// Sample values for drawing only; the app counts its own from the data.
private val word = WordEntry("v-gakusei", "学生", "がくせい", "sinh viên", "học sinh", true, null, "l01", 1)
private val trap = WordEntry(
    "v-sensei", "先生", "せんせい", "giáo viên", "tiên sinh", true,
    FalseFriend("ông, ngài", "giáo viên"), "l01", 1,
)
private val kanji = KanjiEntry("学", listOf("học"), listOf("がく"), listOf("まなぶ"), "học", 8, "k-学", "l01")
private val example = PatternExample("山", "sơ", "n", "さ", "ん", false)
private val patterns = SoundPattern.entries.map { PatternSummary(it, 10, 0, listOf(example), emptyList()) }
private val sample = HanVietUi(patterns, listOf(WordFamily(kanji, listOf(word))), listOf(trap))

@Composable
private fun Sample(ui: HanVietUi) = LearnNihongoTheme(reducedMotion = true) { HanVietScreen(ui, HanVietActions()) }

@PhonePreviews
@Composable
private fun PatternsPreview() = Sample(sample)

@PhonePreviews
@Composable
private fun ClosedPreview() = Sample(sample.copy(open = null))

@PhonePreviews
@Composable
private fun GuessingPreview() = Sample(sample.copy(guessing = true))

@PhonePreviews
@Composable
private fun FamiliesPreview() = Sample(sample.copy(tab = HanVietTab.FAMILIES))

@PhonePreviews
@Composable
private fun FalseFriendsPreview() = Sample(sample.copy(tab = HanVietTab.FALSE_FRIENDS))

@PhonePreviews
@Composable
private fun ResultsPreview() = Sample(
    sample.copy(query = "học", result = SearchResult(words = listOf(word), kanji = listOf(kanji))),
)

@PhonePreviews
@Composable
private fun NothingFoundPreview() = Sample(sample.copy(query = "zzz", result = SearchResult()))
