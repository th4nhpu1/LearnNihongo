package app.learnnihongo.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.ParticleExercise
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.core.lesson.Score
import app.learnnihongo.core.strokes.CharacterPractice
import app.learnnihongo.core.strokes.KanjiVgPath
import app.learnnihongo.core.strokes.WritingMode
import app.learnnihongo.device.RecognizerStatus
import app.learnnihongo.device.VoiceState
import app.learnnihongo.ui.AudioUi
import app.learnnihongo.ui.detail.DetailActions
import app.learnnihongo.ui.detail.DetailScreen
import app.learnnihongo.ui.detail.DetailState
import app.learnnihongo.ui.detail.detail
import app.learnnihongo.ui.exercise.Answer
import app.learnnihongo.ui.exercise.ExerciseActions
import app.learnnihongo.ui.exercise.ExerciseScreen
import app.learnnihongo.ui.exercise.ExerciseState
import app.learnnihongo.ui.grammar.GrammarActions
import app.learnnihongo.ui.grammar.GrammarScreen
import app.learnnihongo.ui.grammar.GrammarState
import app.learnnihongo.ui.grammar.example
import app.learnnihongo.ui.setup.SetupActions
import app.learnnihongo.ui.setup.SetupScreen
import app.learnnihongo.ui.setup.SetupState
import app.learnnihongo.ui.sources.SourcesScreen
import app.learnnihongo.ui.theme.LearnNihongoTheme
import app.learnnihongo.ui.words.WordsActions
import app.learnnihongo.ui.words.WordsScreen
import app.learnnihongo.ui.words.WordsState
import app.learnnihongo.ui.words.kanjiCards
import app.learnnihongo.ui.words.vocabCards
import app.learnnihongo.ui.write.TraceBox
import app.learnnihongo.ui.write.WriteActions
import app.learnnihongo.ui.write.writeUi

/** The previews of S01, S05, S06, S09 and S15 show the bundled content itself. */
@Composable
private fun WithContent(screen: @Composable (Content) -> Unit) {
    val context = LocalContext.current
    val content = remember {
        ContentLoader { name ->
            runCatching { context.assets.open("content/$name").bufferedReader().use { it.readText() } }.getOrNull()
        }.load()
    }
    LearnNihongoTheme(reducedMotion = true) { screen(content) }
}

@Composable
private fun Words(kanji: Boolean, learned: Boolean = false, readings: Boolean = false, voice: VoiceState = VoiceState.READY) =
    WithContent {
        WordsScreen(
            WordsState(
                "l01", "Bài 1: Giới thiệu bản thân", kanji, vocabCards(it, "l01"), kanjiCards(it, "l01"),
                learned, learned, learned, 2, 8, readings, emptySet(), 0, AudioUi(voice),
            ),
            WordsActions(),
        )
    }

@PhonePreviews @Composable private fun WordsKanji() = Words(kanji = true)
@PhonePreviews @Composable private fun WordsVocab() = Words(kanji = false)
@PhonePreviews @Composable private fun WordsReadings() = Words(kanji = true, readings = true)
@PhonePreviews @Composable private fun WordsVocabReadings() = Words(kanji = false, readings = true)
@PhonePreviews @Composable private fun WordsLearned() = Words(kanji = true, learned = true)
@PhonePreviews @Composable private fun WordsNoVoice() = Words(kanji = false, voice = VoiceState.NO_VOICE)

@Composable
private fun Grammar(index: Int, furigana: Boolean = false, lookup: Boolean = false) = WithContent { content ->
    val points = content.lessons.first().grammar
    GrammarScreen(
        GrammarState(points, index, points[index].examples.map { example(content, it) }, lookup, furigana, AudioUi()),
        GrammarActions(),
    )
}

@PhonePreviews @Composable private fun GrammarFirst() = Grammar(0)
@PhonePreviews @Composable private fun GrammarFurigana() = Grammar(0, furigana = true)
@PhonePreviews @Composable private fun GrammarLast() = Grammar(4)
@PhonePreviews @Composable private fun GrammarLookup() = Grammar(3, lookup = true)

@Composable
private fun Word(id: String, added: Boolean = false) = WithContent { content ->
    DetailScreen(DetailState(detail(content, id), added), DetailActions()) { char ->
        val strokes = content.strokes.getValue(char).map(KanjiVgPath::parse)
        TraceBox(writeUi(content, char, CharacterPractice(strokes, WritingMode.TRACE), 0, 1, true), WriteActions())
    }
}

@PhonePreviews @Composable private fun DetailWord() = Word("v-gakusei", added = true)
@PhonePreviews @Composable private fun DetailFalseFriend() = Word("v-sensei")
@PhonePreviews @Composable private fun DetailKanji() = Word("k-先")

@Composable
private fun Particle(picked: List<Int>, checked: Boolean, furigana: Boolean = false) = WithContent { content ->
    val exercise = content.lessons.first().exercises.first() as ParticleExercise
    ExerciseScreen(
        ExerciseState.Question(
            exercise, 1, 12, false, exercise.ja.map { rubyWord(it, content) }, emptyList(), "",
            Answer(picked, checked), furigana,
        ),
        ExerciseActions(),
    )
}

@PhonePreviews @Composable private fun ExerciseIdle() = Particle(emptyList(), false)
@PhonePreviews @Composable private fun ExerciseSelected() = Particle(listOf(0), false)
@PhonePreviews @Composable private fun ExerciseCorrect() = Particle(listOf(0), true)
@PhonePreviews @Composable private fun ExerciseWrong() = Particle(listOf(2), true)
@PhonePreviews @Composable private fun ExerciseFurigana() = Particle(emptyList(), false, furigana = true)
@PhonePreviews @Composable private fun ExerciseResume() =
    LearnNihongoTheme { ExerciseScreen(ExerciseState.Resume(3, 12), ExerciseActions()) }

@PhonePreviews @Composable private fun ExercisePassed() =
    LearnNihongoTheme { ExerciseScreen(ExerciseState.Result(Score(11, 12), emptyList(), true), ExerciseActions()) }

@Composable
private fun Setup(voice: VoiceState, pack: RecognizerStatus, testing: Boolean = false) =
    LearnNihongoTheme(reducedMotion = true) { SetupScreen(SetupState(voice, testing, pack), SetupActions()) }

@PhonePreviews @Composable private fun SetupReady() = Setup(VoiceState.READY, RecognizerStatus.READY)
@PhonePreviews @Composable private fun SetupNoPack() = Setup(VoiceState.READY, RecognizerStatus.PACK_MISSING)
@PhonePreviews @Composable private fun SetupNoVoice() = Setup(VoiceState.NO_VOICE, RecognizerStatus.READY)
@PhonePreviews @Composable private fun SetupNothing() = Setup(VoiceState.NO_VOICE, RecognizerStatus.PACK_MISSING)
@PhonePreviews @Composable private fun SetupTesting() = Setup(VoiceState.READY, RecognizerStatus.READY, testing = true)

@PhonePreviews @Composable private fun Sources() = LearnNihongoTheme { SourcesScreen {} }
