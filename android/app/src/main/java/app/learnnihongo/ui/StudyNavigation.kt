package app.learnnihongo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.ui.detail.DetailActions
import app.learnnihongo.ui.detail.DetailScreen
import app.learnnihongo.ui.detail.DetailViewModel
import app.learnnihongo.ui.exercise.ExerciseActions
import app.learnnihongo.ui.exercise.ExerciseScreen
import app.learnnihongo.ui.exercise.ExerciseViewModel
import app.learnnihongo.ui.grammar.GrammarActions
import app.learnnihongo.ui.grammar.GrammarScreen
import app.learnnihongo.ui.grammar.GrammarViewModel
import app.learnnihongo.ui.setup.SetupDeps
import app.learnnihongo.ui.setup.SetupRoute
import app.learnnihongo.ui.sources.SourcesScreen
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.words.WordsActions
import app.learnnihongo.ui.words.WordsScreen
import app.learnnihongo.ui.words.WordsViewModel

/** The placeholders that [studyScreens] replaces with real screens. */
val StudyScreens = setOf(
    Placeholder.SETUP,
    Placeholder.VOCAB_LIST,
    Placeholder.KANJI_LIST,
    Placeholder.GRAMMAR,
    Placeholder.WORD_DETAIL,
    Placeholder.EXERCISE,
)

private fun NavBackStackEntry.argument(name: String): String? = arguments?.getString(name)

private fun optional(name: String) = navArgument(name) {
    type = NavType.StringType
    nullable = true
    defaultValue = null
}

/** S01, S05, S06, S09, S15 and the data sources page. */
fun NavGraphBuilder.studyScreens(deps: StudyDeps, setup: SetupDeps, nav: NavHostController) {
    val back: () -> Unit = { nav.popBackStack() }

    fun openSetup(lessonId: String): () -> Unit = { nav.navigate(Routes.placeholder(Placeholder.SETUP, lessonId)) }

    composable("${Placeholder.SETUP.route}/{lessonId}") { SetupRoute(setup, first = false, onDone = back) }

    composable(Routes.SOURCES) { SourcesScreen(back) }

    listOf(Placeholder.VOCAB_LIST, Placeholder.KANJI_LIST).forEach { placeholder ->
        composable("${placeholder.route}/{lessonId}") { entry ->
            val lessonId = entry.argument("lessonId").orEmpty()
            val model: WordsViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        WordsViewModel(deps, lessonId, placeholder == Placeholder.KANJI_LIST, createSavedStateHandle())
                    }
                },
            )
            val state by model.state.collectAsStateWithLifecycle()
            Silence(model::stopAudio)
            StateScreen(state, Skill.VOCAB.tint) { data ->
                WordsScreen(
                    data,
                    WordsActions(
                        onClose = back,
                        onTab = model::selectTab,
                        onAllReadings = model::setAllReadings,
                        onReveal = model::toggleReading,
                        onOpen = { nav.navigate(Routes.word(lessonId, it)) },
                        onPlay = model::play,
                        onMark = model::markLearned,
                        onScrolled = model::scrolledTo,
                        onSetup = openSetup(lessonId),
                    ),
                )
            }
        }
    }

    composable(Routes.GRAMMAR, listOf(optional("point"))) { entry ->
        val lessonId = entry.argument("lessonId").orEmpty()
        val point = entry.argument("point")
        val model: GrammarViewModel = viewModel(
            factory = viewModelFactory {
                initializer { GrammarViewModel(deps, lessonId, point, createSavedStateHandle()) }
            },
        )
        val state by model.state.collectAsStateWithLifecycle()
        Silence(model::stopAudio)
        LaunchedEffect(model) {
            model.toExercises.collect {
                nav.navigate(Routes.part(LessonPart.EXERCISES, lessonId)) {
                    popUpTo(Routes.GRAMMAR) { inclusive = true }
                }
            }
        }
        StateScreen(state, Skill.GRAMMAR.tint) { data ->
            GrammarScreen(
                data,
                GrammarActions(
                    onClose = back,
                    onMove = model::move,
                    onPlay = model::play,
                    onUnderstood = model::understood,
                    onSetup = openSetup(lessonId),
                ),
            )
        }
    }

    composable(Routes.WORD, listOf(optional("itemId"))) { entry ->
        val lessonId = entry.argument("lessonId").orEmpty()
        val itemId = entry.argument("itemId").orEmpty()
        val model: DetailViewModel =
            viewModel(factory = viewModelFactory { initializer { DetailViewModel(deps, itemId) } })
        val state by model.state.collectAsStateWithLifecycle()
        Silence(model::stopAudio)
        StateScreen(state, Skill.VOCAB.tint) { data ->
            DetailScreen(
                data,
                DetailActions(
                    onClose = back,
                    onAdd = model::add,
                    onPlay = model::play,
                    onPlayExample = model::playExample,
                    onWrite = { nav.navigate(Routes.write(lessonId, it)) },
                    onOpen = { nav.navigate(Routes.word(lessonId, it)) },
                    onSetup = openSetup(lessonId),
                ),
            )
        }
    }

    composable("${Placeholder.EXERCISE.route}/{lessonId}") { entry ->
        val lessonId = entry.argument("lessonId").orEmpty()
        val model: ExerciseViewModel = viewModel(
            factory = viewModelFactory { initializer { ExerciseViewModel(deps, lessonId, createSavedStateHandle()) } },
        )
        val state by model.state.collectAsStateWithLifecycle()
        StateScreen(state, Skill.EXERCISE.tint) { data ->
            ExerciseScreen(
                data,
                ExerciseActions(
                    onClose = back,
                    onResume = model::resume,
                    onRestart = model::restart,
                    onPick = model::pick,
                    onTile = model::toggleTile,
                    onCheck = model::check,
                    onNext = model::next,
                    onGrammar = { nav.navigate(Routes.grammarPoint(lessonId, it)) },
                ),
            )
        }
    }
}

/** Stops the sound when the screen is left or covered. */
@Composable
private fun Silence(stop: () -> Unit) {
    DisposableEffect(Unit) { onDispose { stop() } }
}
