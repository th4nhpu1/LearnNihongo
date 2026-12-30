package app.learnnihongo.ui

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.content.WordClass
import app.learnnihongo.ui.components.wordInfo
import app.learnnihongo.ui.detail.wordDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordFormTest {
    private val go = Vocab("v-行く-いく", "行く", "いく", "đi", wordClass = WordClass.GODAN)
    private val come = Vocab("v-来る-くる", "来る", "くる", "đến", wordClass = WordClass.IRREGULAR)
    private val quiet = Vocab("v-しずか", "しずか", "しずか", "yên tĩnh", wordClass = WordClass.NA_ADJECTIVE)
    private val book = Vocab("v-本-ほん", "本", "ほん", "sách")
    private val content = Content(emptyList(), listOf(go, come, quiet, book), emptyList(), emptyMap())

    @Test
    fun `the popup of a form names the form and its word`() {
        val info = wordInfo(Token("行きます", vocab = go.id, role = "Dạng ます", kana = "いきます"), content)!!
        assertEquals("行きます", info.surface)
        assertEquals("いきます", info.reading)
        assertEquals("đi", info.meaning)
        assertEquals("Dạng ます của 行く", info.form)
        assertEquals("word" to go.id, info.detail)
        assertNull(wordInfo(Token("行く", vocab = go.id), content)!!.form)
    }

    @Test
    fun `the detail page shows the class and the polite form`() {
        assertEquals("Động từ nhóm 1 · thể ます: 行きます（いきます）", wordDetail(content, go).grammar)
        assertEquals("Động từ nhóm 3 · thể ます: 来ます（きます）", wordDetail(content, come).grammar)
        assertEquals("Tính từ な", wordDetail(content, quiet).grammar)
        assertNull(wordDetail(content, book).grammar)
    }
}
