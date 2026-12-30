package app.learnnihongo.core.lessonpack

enum class Severity { ERROR, WARNING }

/** One thing to tell the author, in Vietnamese. [line] is 1-based; 0 means the whole file. */
data class Issue(val severity: Severity, val line: Int, val message: String, val hint: String = "") {
    override fun toString(): String = buildString {
        append(if (severity == Severity.ERROR) "LỖI" else "Lưu ý")
        if (line > 0) append(" (dòng ").append(line).append(')')
        append(": ").append(message)
        if (hint.isNotEmpty()) append("\n    Cách sửa: ").append(hint)
    }
}

internal class Issues {
    private val found = mutableListOf<Issue>()

    fun error(line: Int, message: String, hint: String = "") {
        found += Issue(Severity.ERROR, line, message, hint)
    }

    fun warn(line: Int, message: String, hint: String = "") {
        found += Issue(Severity.WARNING, line, message, hint)
    }

    val hasErrors: Boolean get() = found.any { it.severity == Severity.ERROR }

    /** Errors first, then by line. */
    fun sorted(): List<Issue> = found.distinct().sortedWith(compareBy({ it.severity }, { it.line }))
}
