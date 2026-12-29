package app.learnnihongo.core.content

import kotlinx.serialization.json.Json

class ContentException(val file: String, message: String, cause: Throwable? = null) :
    RuntimeException("$file: $message", cause)

/** Reads the bundled JSON. [read] returns the text of a file in the content folder, or null if absent. */
class ContentLoader(private val read: (String) -> String?) {
    private val json = Json { ignoreUnknownKeys = false }

    fun load(): Content {
        val lessons = generateSequence(1) { it + 1 }
            .map { "lesson%02d.json".format(it) }
            .map { name -> name to read(name) }
            .takeWhile { it.second != null }
            .map { (name, text) -> parse(name) { json.decodeFromString<Lesson>(text!!) } }
            .toList()
        if (lessons.isEmpty()) throw ContentException("lesson01.json", "file is missing")
        return Content(
            lessons = lessons,
            vocab = required("vocab.json") { json.decodeFromString<List<Vocab>>(it) },
            kanji = required("kanji.json") { json.decodeFromString<List<Kanji>>(it) },
            strokes = required("strokes.json") { json.decodeFromString<Map<String, List<String>>>(it) },
        )
    }

    private fun <T> required(name: String, decode: (String) -> T): T {
        val text = read(name) ?: throw ContentException(name, "file is missing")
        return parse(name) { decode(text) }
    }

    private fun <T> parse(name: String, block: () -> T): T =
        try {
            block()
        } catch (e: IllegalArgumentException) { // SerializationException is one
            throw ContentException(name, e.message ?: "invalid JSON", e)
        }
}
