package app.learnnihongo.data

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Loads the bundled content once. [read] returns a file of assets/content, or null if it is absent. */
class ContentRepository(
    private val read: (String) -> String?,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private var cached: Content? = null

    suspend fun content(): Result<Content> = mutex.withLock {
        cached?.let { return Result.success(it) }
        withContext(dispatcher) {
            try {
                Result.success(ContentLoader(read).load().also { cached = it })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
