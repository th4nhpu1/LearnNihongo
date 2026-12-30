package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.content.Kanji
import app.learnnihongo.core.content.Lesson
import app.learnnihongo.core.content.Vocab
import java.io.File
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Writes a compiled lesson into a folder of bundled content, one new entry per line. Entries that did not
 * change are kept exactly as they were written.
 */
object AssetWriter {
    private val json = Json { encodeDefaults = false }

    /** Words and kanji say all their fields, empty ones too: the Python checks read them. */
    private val full = Json { encodeDefaults = true }

    fun load(folder: File): Content =
        if (!File(folder, "lesson01.json").isFile) {
            emptyContent()
        } else {
            ContentLoader { name -> File(folder, name).takeIf { it.isFile }?.readText() }.load()
        }

    /** The bundled content with the compiled lesson added or replaced. */
    fun merge(content: Content, result: CompileResult): Content =
        result.addTo(content.keeping(content.lessons.filter { it.number != result.number })).inLessonOrder()

    /**
     * Words and kanji in the order the lessons list them, and each kanji's words in the order of the words,
     * so that bundling an older lesson again moves nothing.
     */
    private fun Content.inLessonOrder(): Content {
        val words = lessons.flatMap { it.vocab }.distinct().mapNotNull { vocabById[it] }
        val taught = lessons.flatMap { it.kanji }.distinct().mapNotNull { kanjiById[it] }
            .map { k -> k.copy(words = words.filter { k.char in it.ja }.map { it.id }) }
        return Content(lessons, words, taught, strokes)
    }

    fun write(folder: File, content: Content, number: Int) {
        folder.mkdirs()
        val lesson = content.lessons.first { it.number == number }
        File(folder, "lesson%02d.json".format(number)).writeText(lessonText(lesson))
        list(File(folder, "vocab.json"), content.vocab, Vocab.serializer()) { it.id }
        list(File(folder, "kanji.json"), content.kanji, Kanji.serializer()) { it.id }
        strokes(File(folder, "strokes.json"), content)
    }

    private fun <T> list(file: File, items: List<T>, serializer: KSerializer<T>, id: (T) -> String) {
        val old = entries(file).associateBy { id(json.decodeFromString(serializer, it)) }
        val body = items.joinToString(",\n") { item ->
            val text = old[id(item)]?.takeIf { json.decodeFromString(serializer, it) == item }
            "  " + (text ?: spaced(full.encodeToJsonElement(serializer, item)))
        }
        file.writeText("[\n$body\n]\n")
    }

    private fun strokes(file: File, content: Content) {
        val old = entries(file).associateBy { it.substring(1, it.indexOf('"', 1)) }
        val body = content.kanji.map { it.char }.filter { it in content.strokes }.joinToString(",\n") { char ->
            "  " + (old[char] ?: "\"$char\": " + spaced(JsonArray(content.strokes.getValue(char).map(::JsonPrimitive))))
        }
        file.writeText("{\n$body\n}\n")
    }

    /** The elements of the list, or the "key": value pairs of the object, that the file holds, as written. */
    private fun entries(file: File): List<String> {
        if (!file.isFile) return emptyList()
        val text = file.readText()
        val out = mutableListOf<String>()
        var depth = 0
        var start = 0
        var quoted = false
        var i = 0
        fun take(end: Int) {
            text.substring(start, end).trim().takeIf { it.isNotEmpty() }?.let { out += it }
        }
        while (i < text.length) {
            val c = text[i]
            when {
                quoted -> if (c == '\\') i++ else if (c == '"') quoted = false
                c == '"' -> quoted = true
                c == '[' || c == '{' -> if (++depth == 1) start = i + 1
                c == ']' || c == '}' -> if (--depth == 0) take(i)
                c == ',' && depth == 1 -> {
                    take(i)
                    start = i + 1
                }
            }
            i++
        }
        return out
    }

    /** One line with a space after each comma and colon, as the files are written by hand. */
    private fun spaced(value: JsonElement): String = when (value) {
        is JsonObject -> value.entries.joinToString(", ", "{", "}") { "${JsonPrimitive(it.key)}: ${spaced(it.value)}" }
        is JsonArray -> value.joinToString(", ", "[", "]", transform = ::spaced)
        else -> value.toString()
    }

    /** Each element of a list on its own line, so that a change to one item is a change to one line. */
    private fun lessonText(lesson: Lesson): String {
        val tree = json.encodeToJsonElement(Lesson.serializer(), lesson).jsonObject
        fun array(value: JsonArray, indent: String) =
            value.joinToString(",\n", "[\n", "\n$indent]") { "$indent  ${spaced(it)}" }
        return tree.entries.joinToString(",\n", "{\n", "\n}\n") { (key, value) ->
            val text = when {
                value is JsonArray && key !in setOf("genki", "minna", "vocab", "kanji") -> array(value, "  ")
                value is JsonObject -> value.entries.joinToString(",\n", "{\n", "\n  }") { (k, v) ->
                    "    \"$k\": " + if (v is JsonArray && k != "speakers") array(v, "    ") else spaced(v)
                }
                else -> spaced(value)
            }
            "  \"$key\": $text"
        }
    }
}
