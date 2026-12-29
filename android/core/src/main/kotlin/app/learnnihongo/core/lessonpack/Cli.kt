package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Content
import java.io.File
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.PrintStream
import kotlin.system.exitProcess

/**
 * The lesson compiler on the PC, run from android/:
 *
 *     ./gradlew :core:lesson --args="check lessons/bai-02.txt"
 *     ./gradlew :core:lesson --args="bundle lessons/bai-02.txt"
 *     ./gradlew :core:lesson --args="prompt 4"
 *
 * Paths are relative to the repository root. "check" and "prompt" may name further lesson files after
 * the first argument's, for lessons that are not bundled: check bai-05.txt lessons/bai-04.txt.
 */
fun main(args: Array<String>) {
    val out = PrintStream(FileOutputStream(FileDescriptor.out), true, "UTF-8")
    val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "android/app/src/main/assets").isDirectory }
        ?: fail(out, "Không tìm thấy thư mục dự án.")
    val assets = File(root, "android/app/src/main/assets")
    val folder = File(assets, "content")
    val compiler = LessonCompiler(KanjiDataFile { File(assets, "kanjidata/jouyou.tsv").inputStream() })

    fun read(path: String): String {
        val file = File(path).takeIf { it.isAbsolute } ?: File(root, path)
        if (!file.isFile) fail(out, "Không có tệp ${file.path}")
        return file.readText()
    }

    fun withSources(paths: List<String>): Content = paths.fold(AssetWriter.load(folder)) { content, path ->
        val result = compiler.compile(read(path), content)
        if (result.lesson == null) fail(out, "$path còn lỗi:\n" + result.errors.joinToString("\n"))
        AssetWriter.merge(content, result)
    }

    val command = args.getOrNull(0)
    when {
        command == "check" && args.size >= 2 -> {
            val result = compiler.compile(read(args[1]), withSources(args.drop(2)))
            report(out, result)
            exitProcess(if (result.lesson == null) 1 else 0)
        }
        command == "bundle" && args.size == 2 -> {
            val content = AssetWriter.load(folder)
            val result = compiler.compile(read(args[1]), content)
            report(out, result)
            if (result.lesson == null) exitProcess(1)
            val merged = AssetWriter.merge(content, result)
            AssetWriter.write(folder, merged, result.number)
            val later = AssetWriter.load(folder)
            val problems = app.learnnihongo.core.content.ContentValidator.validate(later)
            problems.forEach { out.println("LỖI sau khi ghi: $it") }
            out.println("Đã ghi bài ${result.number} vào ${folder.path}")
            if (problems.isNotEmpty()) exitProcess(1)
        }
        command == "prompt" -> {
            val content = withSources(args.drop(2))
            val number = args.getOrNull(1)?.toIntOrNull() ?: ((content.lessons.maxOfOrNull { it.number } ?: 0) + 1)
            // Written as a file too: a Windows console may garble Vietnamese that is redirected.
            val file = File(root, "lessons/yeu-cau-bai-%02d.txt".format(number))
            file.parentFile.mkdirs()
            file.writeText(LessonPrompt.build(content, number))
            out.println("Đã ghi câu lệnh vào ${file.path}")
        }
        else -> fail(out, "Lệnh: check <tệp> | bundle <tệp> | prompt [số bài]")
    }
}

private fun fail(out: PrintStream, message: String): Nothing {
    out.println(message)
    exitProcess(2)
}

private fun report(out: PrintStream, result: CompileResult) {
    result.issues.forEach { out.println(it) }
    val lesson = result.lesson
    if (lesson == null) {
        out.println("Bài ${result.number} còn ${result.errors.size} lỗi, ${result.warnings.size} lưu ý.")
    } else {
        out.println(
            "Bài ${lesson.number} “${lesson.title}”: ${lesson.vocab.size} từ (${result.vocab.size} mới), " +
                "${lesson.kanji.size} chữ Hán, ${lesson.grammar.size} điểm ngữ pháp, ${lesson.exercises.size} bài tập, " +
                "${lesson.reading.sentences.size} câu đọc, ${lesson.listening.lines.size} câu nghe, " +
                "${lesson.speaking.size} câu nói. ${result.warnings.size} lưu ý.",
        )
    }
}
