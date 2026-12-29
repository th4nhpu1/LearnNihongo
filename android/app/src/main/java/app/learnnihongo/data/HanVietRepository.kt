package app.learnnihongo.data

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.hanviet.HanVietIndex
import app.learnnihongo.core.hanviet.parseJouyou
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Builds S11's index off the main thread, once for each content. [jouyou] opens kanjidata/jouyou.tsv. */
class HanVietRepository(
    private val content: ContentRepository,
    private val jouyou: () -> InputStream,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val mutex = Mutex()
    private var cached: Pair<Content, HanVietIndex>? = null

    suspend fun index(): Result<HanVietIndex> = mutex.withLock {
        val loaded = content.content().getOrElse { return Result.failure(it) }
        cached?.takeIf { it.first === loaded }?.let { return Result.success(it.second) }
        withContext(dispatcher) {
            try {
                val kanji = jouyou().bufferedReader(Charsets.UTF_8).useLines { parseJouyou(it) }
                Result.success(HanVietIndex(loaded, kanji).also { cached = loaded to it })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
