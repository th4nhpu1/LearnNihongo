package app.learnnihongo.data

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.Vocab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Loads the bundled content once. [read] returns a file of assets/content, or null if it is absent.
 * [extraWords] are words from outside the lessons (the mock exams) that review cards can also name.
 */
class ContentRepository(
    private val read: (String) -> String?,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val extraWords: () -> List<Vocab> = { emptyList() },
) {
    private val mutex = Mutex()
    private var cached: Content? = null

    suspend fun content(): Result<Content> = mutex.withLock {
        cached?.let { return Result.success(it) }
        withContext(dispatcher) {
            try {
                Result.success(withExtraWords(ContentLoader(read).load()).also { cached = it })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /** A word the lessons already have, by id or by writing and reading, keeps the lessons' entry. */
    private fun withExtraWords(content: Content): Content {
        val written = content.vocab.map { it.ja to it.kana }.toSet()
        val extra = runCatching(extraWords).getOrDefault(emptyList())
            .filter { it.id !in content.vocabById && (it.ja to it.kana) !in written }
        return if (extra.isEmpty()) content else content.copy(vocab = content.vocab + extra)
    }
}
