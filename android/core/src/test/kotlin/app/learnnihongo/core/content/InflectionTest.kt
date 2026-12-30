package app.learnnihongo.core.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InflectionTest {
    private fun forms(written: String, kana: String, wordClass: WordClass) =
        inflect(written, kana, wordClass).associate { it.label.removePrefix("Dạng ") to it.written }

    @Test
    fun `every verb class and ending`() {
        // headword, reading, class, ます, て, た, ない
        val table = """
            かう かう v1 かいます かって かった かわない
            まつ まつ v1 まちます まって まった またない
            とる とる v1 とります とって とった とらない
            のむ のむ v1 のみます のんで のんだ のまない
            あそぶ あそぶ v1 あそびます あそんで あそんだ あそばない
            しぬ しぬ v1 しにます しんで しんだ しなない
            書く かく v1 書きます 書いて 書いた 書かない
            泳ぐ およぐ v1 泳ぎます 泳いで 泳いだ 泳がない
            話す はなす v1 話します 話して 話した 話さない
            帰る かえる v1 帰ります 帰って 帰った 帰らない
            行く いく v1 行きます 行って 行った 行かない
            いく いく v1 いきます いって いった いかない
            歩く あるく v1 歩きます 歩いて 歩いた 歩かない
            ある ある v1 あります あって あった ない
            食べる たべる v2 食べます 食べて 食べた 食べない
            みる みる v2 みます みて みた みない
            する する v3 します して した しない
            勉強する べんきょうする v3 勉強します 勉強して 勉強した 勉強しない
            来る くる v3 来ます 来て 来た 来ない
            くる くる v3 きます きて きた こない
        """.trimIndent().lines()
        val classes = mapOf("v1" to WordClass.GODAN, "v2" to WordClass.ICHIDAN, "v3" to WordClass.IRREGULAR)
        table.forEach { row ->
            val (written, kana, type, masu, rest) = row.split(' ', limit = 5)
            val (te, ta, nai) = rest.split(' ')
            val found = forms(written, kana, classes.getValue(type))
            assertEquals(row, listOf(masu, te, ta, nai), listOf("ます", "て", "た", "ない").map { found[it] })
        }
    }

    @Test
    fun `all forms of one verb`() {
        assertEquals(
            listOf(
                "のみます", "のみません", "のみました", "のみませんでした", "のみましょう",
                "のみたい", "のみたく", "のみたくて", "のみたくない", "のみたくなかった", "のみたかった",
                "のんで", "のんだ", "のんだり", "のんだら",
                "のまない", "のまなかった", "のまないで", "のまなければ", "のまなくて", "のみに", "のむ",
            ),
            inflect("のむ", "のむ", WordClass.GODAN).map { it.written },
        )
    }

    @Test
    fun `来る changes its reading under the same kanji`() {
        val kana = inflect("来る", "くる", WordClass.IRREGULAR).associate { it.written to it.kana }
        assertEquals("きます", kana["来ます"])
        assertEquals("こない", kana["来ない"])
        assertEquals("きて", kana["来て"])
        assertEquals("くる", kana["来る"])
    }

    @Test
    fun `ある keeps its polite forms and drops the stem only in the negative`() {
        val found = forms("ある", "ある", WordClass.GODAN)
        assertEquals("ありません", found["ません"])
        assertEquals("なかった", found["なかった"])
        assertFalse("あらない" in found.values)
    }

    @Test
    fun `adjectives`() {
        fun all(written: String, kana: String, type: WordClass) = inflect(written, kana, type).map { it.written }
        assertEquals(
            listOf("高く", "高くて", "高くない", "高くなかった", "高かった", "高かったり", "高かったら"),
            all("高い", "たかい", WordClass.I_ADJECTIVE),
        )
        assertEquals(
            listOf("よく", "よくて", "よくない", "よくなかった", "よかった", "よかったり", "よかったら"),
            all("いい", "いい", WordClass.I_ADJECTIVE),
        )
        assertEquals("かっこよくない", all("かっこいい", "かっこいい", WordClass.I_ADJECTIVE)[2])
        assertEquals("かわいくない", all("かわいい", "かわいい", WordClass.I_ADJECTIVE)[2])
        val good = inflect("良い", "いい", WordClass.I_ADJECTIVE)[2]
        assertEquals("良くない" to "よくない", good.written to good.kana)
        assertEquals(listOf("しずかな"), all("しずか", "しずか", WordClass.NA_ADJECTIVE))
    }

    @Test
    fun `a headword that does not fit its class`() {
        assertFalse(WordClass.GODAN.fits("学生", "がくせい"))
        assertFalse(WordClass.GODAN.fits("来る", "くる"))
        assertFalse(WordClass.ICHIDAN.fits("わかる", "わかる"))
        assertFalse(WordClass.ICHIDAN.fits("のむ", "のむ"))
        assertFalse(WordClass.IRREGULAR.fits("いく", "いく"))
        assertFalse(WordClass.IRREGULAR.fits("持ってくる", "もってくる"))
        assertFalse(WordClass.I_ADJECTIVE.fits("しずか", "しずか"))
        assertTrue(WordClass.ICHIDAN.fits("起きる", "おきる"))
        assertEquals(emptyList<Form>(), inflect("学生", "がくせい", WordClass.GODAN))
    }
}
