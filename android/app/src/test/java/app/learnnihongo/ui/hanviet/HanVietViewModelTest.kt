package app.learnnihongo.ui.hanviet

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.data.ContentRepository
import app.learnnihongo.data.HanVietRepository
import app.learnnihongo.ui.study.await
import app.learnnihongo.ui.study.bundledJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class HanVietViewModelTest {
    private val assets = ApplicationProvider.getApplicationContext<Context>().assets
    private val repository =
        HanVietRepository(ContentRepository(::bundledJson), { assets.open("kanjidata/jouyou.tsv") })
    private val collectors = CoroutineScope(Dispatchers.Main)

    @After
    fun close() = collectors.cancel()

    private fun model(saved: SavedStateHandle = SavedStateHandle(), pattern: String? = null) =
        HanVietViewModel(repository, saved, pattern).also { model -> collectors.launch { model.state.collect {} } }

    @Test
    fun `the index is built once`() = runBlocking {
        assertSame(repository.index().getOrThrow(), repository.index().getOrThrow())
    }

    @Test
    fun `typing searches and clearing goes back to the tabs`() {
        val model = model()
        assertNull(model.state.await().result)
        model.search("hoc")
        assertEquals("学", model.state.await { it.result != null }.result!!.kanji.first().char)
        model.search("")
        model.state.await { it.query.isEmpty() && it.result == null }
    }

    @Test
    fun `one pattern is open, and guessing turns the readings down`() {
        val saved = SavedStateHandle()
        val model = model(saved)
        assertEquals(SoundPattern.N_M, model.state.await().open)
        model.toggle(SoundPattern.T)
        model.state.await { it.open == SoundPattern.T }
        model.guess()
        model.reveal("出")
        model.reveal("出")
        model.state.await { it.guessing && it.seen == setOf("出") }
        // The same choices after the process comes back.
        model(saved).state.await { it.open == SoundPattern.T && it.guessing && it.seen == setOf("出") }
        model.toggle(SoundPattern.T)
        model.state.await { it.open == null && it.seen.isEmpty() }
    }

    @Test
    fun `a link can open its own pattern`() {
        assertEquals(SoundPattern.NG_NH, model(pattern = "NG_NH").state.await().open)
        assertEquals(SoundPattern.N_M, model(pattern = "nothing").state.await().open)
    }
}
