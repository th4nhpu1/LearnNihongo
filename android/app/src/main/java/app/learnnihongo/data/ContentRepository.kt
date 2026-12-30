package app.learnnihongo.data

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.Vocab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Loads the content once, and again after [invalidate]. [read] returns a file of assets/content, or null if
 * it is absent; [extend] adds the lessons added on the phone. [extraWords] are words from outside the
 * lessons (the mock exams) that review cards can also name.
 */
class ContentRepository(
    private val read: (String) -> String?,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val extraWords: () -> List<Vocab> = { emptyList() },
    private val extend: (Content) -> Content = { it },
) {
    private val mutex = Mutex()
    private val revision = MutableStateFlow(0)

    /** The last load and the revision it began at. It counts only while that is still the revision. */
    private var cached: Pair<Int, Content>? = null

    /** Goes up when the content has changed. */
    val changes: StateFlow<Int> = revision.asStateFlow()

    /** Safe from any thread. */
    fun invalidate() = revision.update { it + 1 }

    suspend fun content(): Result<Content> = mutex.withLock {
        val at = revision.value
        cached?.let { (loadedAt, content) -> if (loadedAt == at) return Result.success(content) }
        withContext(dispatcher) {
            try {
                Result.success(withExtraWords(ContentLoader(read).load()).also { cached = at to it })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * The extended content with the extra words added. A word that any lesson has by id, or that a bundled
     * lesson has by writing and reading, keeps the lesson's entry. An added lesson never hides an extra
     * word's id: a card saved under it would be lost.
     */
    private fun withExtraWords(bundled: Content): Content {
        val content = extend(bundled)
        val written = bundled.vocab.map { it.ja to it.kana }.toSet()
        val extra = runCatching(extraWords).getOrDefault(emptyList())
            .filter { it.id !in content.vocabById && (it.ja to it.kana) !in written }
        return if (extra.isEmpty()) content else content.copy(vocab = content.vocab + extra)
    }
}
