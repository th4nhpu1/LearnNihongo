package app.learnnihongo.ui.hanviet

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.core.hanviet.HanVietIndex
import app.learnnihongo.core.hanviet.PatternSummary
import app.learnnihongo.core.hanviet.SearchResult
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.hanviet.WordEntry
import app.learnnihongo.core.hanviet.WordFamily
import app.learnnihongo.data.HanVietRepository
import app.learnnihongo.ui.UiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

enum class HanVietTab(val label: String) { PATTERNS("Quy tắc âm"), FAMILIES("Họ từ"), FALSE_FRIENDS("Dễ nhầm") }

data class HanVietUi(
    val patterns: List<PatternSummary> = emptyList(),
    val families: List<WordFamily> = emptyList(),
    val falseFriends: List<WordEntry> = emptyList(),
    val tab: HanVietTab = HanVietTab.PATTERNS,
    /** The pattern that is open, or null. */
    val open: SoundPattern? = SoundPattern.N_M,
    /** The readings are face down until tapped (UC10 step 3). */
    val guessing: Boolean = false,
    /** Kanji of the open pattern that were turned up. */
    val seen: Set<String> = emptySet(),
    val query: String = "",
    /** Null while nothing is typed, or before the first answer for what is typed. */
    val result: SearchResult? = null,
)

private data class Picks(val tab: HanVietTab, val open: SoundPattern?, val guessing: Boolean, val seen: Set<String>)

class HanVietViewModel(
    repository: HanVietRepository,
    private val saved: SavedStateHandle,
    startPattern: String? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val index = flow { emit(repository.index()) }

    private val picks = combine(
        saved.getStateFlow(TAB, HanVietTab.PATTERNS.name),
        saved.getStateFlow(OPEN, startPattern?.takeIf { name -> SoundPattern.entries.any { it.name == name } } ?: SoundPattern.N_M.name),
        saved.getStateFlow(GUESSING, false),
        saved.getStateFlow(SEEN, emptyList<String>().toTypedArray()),
    ) { tab, open, guessing, seen ->
        Picks(HanVietTab.valueOf(tab), SoundPattern.entries.firstOrNull { it.name == open }, guessing, seen.toSet())
    }

    private val typed = saved.getStateFlow(QUERY, "")

    /** A newer keystroke drops the search for the older one. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searched = combine(index, typed, ::Pair).mapLatest { (index, query) ->
        val result = index.getOrNull()?.takeIf { query.isNotBlank() }
            ?.let { found: HanVietIndex -> withContext(dispatcher) { found.search(query) } }
        Triple(index, query, result)
    }

    val state: StateFlow<UiState<HanVietUi>> =
        combine(searched, picks) { (index, query, result), picks ->
            index.fold(
                onSuccess = {
                    UiState.Ready(
                        HanVietUi(
                            it.patterns, it.families, it.falseFriends,
                            picks.tab, picks.open, picks.guessing, picks.seen, query, result,
                        ),
                    )
                },
                onFailure = { UiState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun search(query: String) {
        saved[QUERY] = query.take(MAX_QUERY)
    }

    fun tab(tab: HanVietTab) {
        saved[TAB] = tab.name
    }

    fun toggle(pattern: SoundPattern) {
        saved[OPEN] = if (saved.get<String>(OPEN) == pattern.name) "" else pattern.name
        saved[SEEN] = emptyList<String>().toTypedArray()
    }

    fun guess() {
        saved[GUESSING] = !(saved.get<Boolean>(GUESSING) ?: false)
        saved[SEEN] = emptyList<String>().toTypedArray()
    }

    fun reveal(char: String) {
        val seen = saved.get<Array<String>>(SEEN).orEmpty()
        if (char !in seen) saved[SEEN] = arrayOf(*seen, char)
    }

    private companion object {
        const val TAB = "tab"
        const val OPEN = "open"
        const val GUESSING = "guessing"
        const val SEEN = "seen"
        const val QUERY = "query"
        const val MAX_QUERY = 40
    }
}
