package app.learnnihongo.core.hanviet

import app.learnnihongo.core.lessonpack.Repo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Against the content and the kanji data the app ships. */
class HanVietTest {
    private val jouyou = Repo.kanjiFile.useLines { parseJouyou(it) }
    private val content = Repo.bundled()
    private val index = HanVietIndex(content, jouyou)
    private val data = jouyou.associateBy { it.char }

    @Test
    fun `text is compared with or without marks`() {
        assertEquals("dai hoc", VietText.plain("  Đại  HỌC "))
        assertEquals(VietText.marked("hoà"), VietText.marked("hòa"))
        assertTrue(VietText.hasMarks("đông"))
        assertTrue(VietText.hasMarks("an da"  + "́"))
        assertFalse(VietText.hasMarks("Hoc Sinh"))
    }

    @Test
    fun `the whole jouyou list is read`() {
        assertEquals(2136, jouyou.size)
        assertEquals(listOf("học"), data.getValue("学").hv)
    }

    @Test
    fun `corrections only reorder or drop readings the data has`() {
        HanVietCorrections.preferred.forEach { (char, reading) ->
            val readings = data.getValue(char).hv
            assertTrue("$char $reading", reading in readings)
            assertEquals(reading, HanVietCorrections.apply(char, readings).first())
            assertEquals(readings.toSet(), HanVietCorrections.apply(char, readings).toSet())
        }
        HanVietCorrections.unusable.forEach { assertTrue(it, it in data) }
    }

    @Test
    fun `patterns read the end of the Hán Việt and of the on reading`() {
        assertEquals("ng", SoundPattern.ending("đông"))
        assertEquals("nh", SoundPattern.ending("sinh"))
        assertEquals("ch", SoundPattern.ending("thạch"))
        assertEquals("c", SoundPattern.ending("quốc"))
        assertNull(SoundPattern.ending("đại"))
        assertEquals("quố" to "c", SoundPattern.splitHanViet("quốc"))
        assertTrue(SoundPattern.NG_NH.matches("とう"))
        assertTrue(SoundPattern.NG_NH.matches("せい"))
        assertTrue(SoundPattern.NG_NH.matches("きょう"))
        assertFalse(SoundPattern.NG_NH.matches("すい"))
        assertFalse(SoundPattern.NG_NH.matches("かい"))
        assertFalse(SoundPattern.NG_NH.matches("う"))
        assertEquals("しゅ" to "つ", SoundPattern.T.split("しゅつ"))
    }

    @Test
    fun `every pattern counts the data and shows only what is in it`() {
        val taught = content.kanji.associateBy { it.char }
        index.patterns.forEach { summary ->
            val pattern = summary.pattern
            // Count again, independently of summarise().
            var fit = 0
            var against = 0
            jouyou.forEach { k ->
                val hv = taught[k.char]?.hv ?: HanVietCorrections.apply(k.char, k.hv)
                val main = hv.firstOrNull() ?: return@forEach
                if (!pattern.appliesTo(main) || k.on.isEmpty()) return@forEach
                if (k.on.any(pattern::matches)) fit++ else against++
            }
            println("$pattern ${summary.supporting} fit, ${summary.against} against: " +
                (summary.examples + summary.exceptions).joinToString { "${it.char} ${it.hanVietHead}${it.hanVietEnding} ${it.onHead}${it.onEnding}" })
            assertEquals(fit, summary.supporting)
            assertEquals(against, summary.against)
            assertTrue("a tendency", summary.supporting > summary.against * 5)
            assertEquals(3, summary.examples.size)
            summary.examples.forEach { e ->
                assertTrue(e.char, pattern.matches(e.onHead + e.onEnding))
                assertTrue(e.onHead + e.onEnding in data.getValue(e.char).on)
                assertTrue(e.hanVietHead + e.hanVietEnding in data.getValue(e.char).hv)
                assertTrue(e.hanVietEnding in pattern.endings)
            }
            summary.exceptions.forEach { e ->
                assertFalse(e.char, data.getValue(e.char).on.any(pattern::matches))
                assertEquals("", e.onEnding)
                assertTrue(e.hanVietHead + e.hanVietEnding in data.getValue(e.char).hv)
            }
        }
    }

    @Test
    fun `Hán Việt is found with and without marks`() {
        listOf("học", "hoc", "HỌC").forEach { typed ->
            val found = index.search(typed)
            assertEquals(typed, "学", found.kanji.first().char)
            assertTrue(found.words.any { it.text == "学生" })
        }
        assertTrue(index.search("hóc").kanji.isEmpty())
        assertEquals("学生", index.search("hoc sinh").words.first().text)
        assertEquals("大学", index.search("đại học").words.first().text)
    }

    @Test
    fun `words are found by kanji, kana and meaning`() {
        val byKanji = index.search("学")
        assertEquals("学", byKanji.kanji.single().char)
        val found = byKanji.words.map { it.text }.toSet()
        assertTrue(found.containsAll(listOf("学生", "大学", "大学生", "学校")))
        // Every word of the lessons written with the kanji, and nothing else, as later lessons add more.
        assertEquals(content.vocab.filter { "学" in it.ja }.map { it.ja }.toSet(), found)
        assertEquals(found, byKanji.families.single().words.map { it.text }.toSet())
        assertEquals(byKanji.words.size, byKanji.families.single().words.size)
        assertEquals("学生", index.search("学生").words.first().text)
        assertTrue(index.search("がくせい").words.any { it.text == "学生" })
        assertTrue(index.search("ガク").kanji.any { it.char == "学" })
        assertTrue(index.search("giáo viên").words.any { it.text == "先生" })
        assertTrue(index.search("giao vien").words.any { it.text == "先生" })
    }

    @Test
    fun `a kanji of no lesson is found and marked as not taught`() {
        val found = index.search("thạch")
        val stone = found.others.single { it.char == "石" }
        assertFalse(stone.taught)
        assertNull(stone.id)
        val many = index.search("kou".let { "こう" })
        assertEquals(20, many.others.size)
        assertTrue(many.otherCount > 20)
        assertTrue(index.search("zzz").isEmpty)
        assertTrue(index.search("   ").isEmpty)
    }

    @Test
    fun `word-level Hán Việt is only for words that read as one`() {
        val words = index.search("先").words
        assertTrue(words.single { it.text == "先生" }.wholeWord)
        assertEquals(content.vocab.count { it.falseFriend != null }, index.falseFriends.size)
        assertTrue(index.families.all { it.words.size >= 2 && it.words.all { w -> it.kanji.char in w.text } })
    }
}
