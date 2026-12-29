package app.learnnihongo.data.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.lessonpack.CompileResult
import app.learnnihongo.core.lessonpack.Issue
import app.learnnihongo.core.lessonpack.KanjiData
import app.learnnihongo.core.lessonpack.LessonCompiler
import app.learnnihongo.core.lessonpack.LessonPrompt
import app.learnnihongo.core.lessonpack.Severity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Added lessons are kept as the texts the learner gave, one file each, and compiled when content is
 * loaded. So a corrected earlier lesson reaches the later ones, and an app update that compiles better
 * needs no migration.
 *
 * @param folder filesDir/lessons; created on the first install.
 * @param bundled the content that ships with the app.
 * @param onChanged called after an install or removal, before [changes] moves.
 */
class LessonStore(
    private val folder: File,
    private val bundled: () -> Content,
    kanjiData: KanjiData,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onChanged: () -> Unit = {},
) : LessonImporter {
    private val compiler = LessonCompiler(kanjiData)
    private val lock = Any()
    private val revision = MutableStateFlow(0)
    override val changes: StateFlow<Int> = revision.asStateFlow()

    /** [base] with every added lesson that still compiles. A bad file is reported, never thrown. */
    fun combine(base: Content): LessonLibrary = synchronized(lock) {
        var content = base
        val shipped = base.lessons.map { it.number }.toSet()
        val added = files().map { (number, file) ->
            fun broken(title: String, problems: List<String>) = AddedLesson(number, title, problems)
            try {
                if (number in shipped) {
                    return@map broken("", listOf("Bài $number đã có sẵn trong ứng dụng nên tệp đã nạp không được dùng."))
                }
                val result = compiler.compile(read(file), content)
                when {
                    result.lesson == null -> broken(result.title, result.errors.map(Issue::toString))
                    result.number != number ->
                        broken(result.title, listOf("Tệp của bài $number lại ghi “Bài ${result.number}”."))
                    else -> {
                        content = result.addTo(content)
                        AddedLesson(number, result.title)
                    }
                }
            } catch (e: Exception) {
                broken("", listOf("Không đọc được tệp bài $number: ${e.message ?: e.javaClass.simpleName}"))
            }
        }
        LessonLibrary(content, added)
    }

    override suspend fun added(): List<AddedLesson> = io { combine(bundled()).added }

    override suspend fun preview(text: String): LessonPreview = io { check(text) }

    override suspend fun install(text: String): LessonChange = io {
        val number = synchronized(lock) {
            val preview = check(text)
            if (!preview.canInstall) return@io LessonChange.Refused(preview.errors.map(Issue::toString))
            try {
                write(file(preview.number), text)
            } catch (e: IOException) {
                return@io LessonChange.Refused(listOf("Không lưu được bài: ${e.message}"))
            }
            preview.number
        }
        changed(number)
    }

    override suspend fun remove(number: Int): LessonChange = io {
        synchronized(lock) {
            val added = combine(bundled()).added
            val lesson = added.firstOrNull { it.number == number }
                ?: return@io LessonChange.Refused(listOf("Không có bài $number nào đã nạp. Bài có sẵn không xoá được."))
            val last = added.filterNot { it.broken }.maxOfOrNull { it.number }
            if (!lesson.broken && number != last) {
                return@io LessonChange.Refused(listOf("Xoá bài $last trước: lộ trình không được thiếu bài ở giữa."))
            }
            if (!file(number).delete()) return@io LessonChange.Refused(listOf("Không xoá được tệp bài $number."))
        }
        changed(number)
    }

    override suspend fun source(number: Int): String? =
        io { synchronized(lock) { file(number).takeIf { it.isFile }?.let(::read) } }

    override suspend fun prompt(): String = io {
        val content = combine(bundled()).content
        LessonPrompt.build(content, (content.lessons.maxOfOrNull { it.number } ?: 0) + 1)
    }

    private fun check(text: String): LessonPreview {
        fun refused(message: String, hint: String = "") =
            LessonPreview(text, 0, "", errors = listOf(Issue(Severity.ERROR, 0, message, hint)))
        if (text.length > MAX_CHARS) return refused("Văn bản quá dài cho một bài.", "Mỗi tệp chỉ chứa một bài.")
        return try {
            val base = bundled()
            val library = combine(base) // takes the lock while it reads the files
            val result = compiler.compile(text, library.content)
            val number = result.number
            val errors = result.errors.toMutableList()
            val warnings = result.warnings.toMutableList()
            if (base.lessons.any { it.number == number }) {
                errors.add(
                    0,
                    Issue(
                        Severity.ERROR, 0, "Bài $number đã có sẵn trong ứng dụng, không thay được.",
                        "Đặt số bài tiếp theo: ${(library.content.lessons.maxOfOrNull { it.number } ?: 0) + 1}.",
                    ),
                )
            }
            val replaces = library.added.any { it.number == number }
            if (replaces && errors.isEmpty()) warnings += laterBreakage(library, result)
            preview(text, result, errors, warnings, replaces)
        } catch (e: Exception) {
            refused("Không kiểm tra được bài: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    /** The later lessons that load now but would not after [result] replaces an earlier one. */
    private fun laterBreakage(library: LessonLibrary, result: CompileResult): List<Issue> {
        var content = result.addTo(
            library.content.let { all -> all.copy(lessons = all.lessons.filter { it.number < result.number }) },
        )
        val out = mutableListOf<Issue>()
        library.added.filter { !it.broken && it.number > result.number }.forEach { later ->
            val next = compiler.compile(read(file(later.number)), content)
            if (next.lesson == null) {
                out += Issue(
                    Severity.WARNING, 0,
                    "Sau khi thay, bài ${later.number} sẽ không nạp được nữa: ${next.errors.first().message}",
                    "Sửa và nạp lại bài ${later.number}.",
                )
            } else {
                content = next.addTo(content)
            }
        }
        return out
    }

    private fun preview(
        text: String,
        result: CompileResult,
        errors: List<Issue>,
        warnings: List<Issue>,
        replaces: Boolean,
    ): LessonPreview {
        val lesson = result.lesson
        val preview = LessonPreview(text, result.number, result.title, errors = errors, warnings = warnings, replaces = replaces)
        if (lesson == null) return preview
        return preview.copy(
            words = lesson.vocab.size,
            newWords = result.vocab.size,
            kanji = lesson.kanji.size,
            grammar = lesson.grammar.size,
            exercises = lesson.exercises.size,
            readingSentences = lesson.reading.sentences.size,
            dialogueLines = lesson.listening.lines.size,
            phrases = lesson.speaking.size,
        )
    }

    private fun changed(number: Int): LessonChange {
        onChanged()
        revision.value++
        return LessonChange.Done(number)
    }

    private fun file(number: Int) = File(folder, "bai-%02d.txt".format(number))

    private fun files(): List<Pair<Int, File>> = folder.listFiles().orEmpty()
        .mapNotNull { file -> NAME.matchEntire(file.name)?.groupValues?.get(1)?.toIntOrNull()?.let { it to file } }
        .sortedBy { it.first }

    private fun read(file: File): String {
        if (file.length() > MAX_CHARS * 4L) throw IOException("tệp quá lớn")
        return file.readText()
    }

    /** The old file stays whole until the new one is on disk and takes its name. */
    private fun write(file: File, text: String) {
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("không tạo được thư mục bài học")
        val temporary = File(folder, file.name + ".tmp")
        try {
            FileOutputStream(temporary).use {
                it.write(text.toByteArray(Charsets.UTF_8))
                it.fd.sync()
            }
            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temporary.delete()
        }
    }

    private suspend inline fun <T> io(crossinline block: () -> T): T = withContext(dispatcher) { block() }

    private companion object {
        const val MAX_CHARS = 100_000
        val NAME = Regex("""bai-(\d+)\.txt""")
    }
}
