package app.learnnihongo.data

import app.learnnihongo.ui.study.bundledJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ContentRepositoryTest {
    /** A lesson is added while the content is loading: that load must not be kept. */
    @Test
    fun `a change during a load is seen by the next read`() = runBlocking {
        var added = 0
        var loads = 0
        lateinit var repository: ContentRepository
        repository = ContentRepository(::bundledJson, Dispatchers.Unconfined, extend = { content ->
            val seen = added
            if (++loads == 1) {
                added = 1
                repository.invalidate()
            }
            content.copy(vocab = content.vocab.take(seen + 1))
        })

        assertEquals(1, repository.content().getOrThrow().vocab.size)
        assertEquals(2, repository.content().getOrThrow().vocab.size)
        assertEquals(2, repository.content().getOrThrow().vocab.size)
        assertEquals("unchanged content is read once", 2, loads)
        assertEquals(1, repository.changes.value)
    }
}
