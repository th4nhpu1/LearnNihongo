package app.learnnihongo.ui.lessonimport

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.learnnihongo.data.lessonpack.AddedLesson
import app.learnnihongo.data.lessonpack.LessonChange
import app.learnnihongo.data.lessonpack.LessonImporter
import app.learnnihongo.data.lessonpack.LessonPreview
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImportUi(
    val text: String = "",
    /** Of the current [text]; null while it is being written. */
    val preview: LessonPreview? = null,
    val added: List<AddedLesson> = emptyList(),
    val busy: Boolean = false,
    /** Why the last step did not happen. */
    val problems: List<String> = emptyList(),
    /** The lesson just installed. */
    val installed: Int? = null,
    /** Waiting for "Xoá bài" to be confirmed. */
    val removing: AddedLesson? = null,
    /** The request for an AI assistant, to be put on the clipboard by the screen. */
    val toCopy: String? = null,
    val copied: Boolean = false,
) {
    /** Broken files can always go; of the lessons that load only the last one. */
    fun canRemove(lesson: AddedLesson): Boolean =
        lesson.broken || lesson.number == added.filterNot { it.broken }.maxOfOrNull { it.number }
}

/** Larger than any lesson; the importer refuses long texts with its own message. */
private const val MAX_BYTES = 400_000

/** The text of a picked file, or null when it is not UTF-8 text, is too large or cannot be read. */
fun readLessonText(open: () -> InputStream?): String? = try {
    open()?.use { stream ->
        val bytes = stream.readNBytes(MAX_BYTES + 1)
        if (bytes.size > MAX_BYTES) {
            null
        } else {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
                .removePrefix("\uFEFF")
        }
    }
} catch (_: IOException) {
    null
} catch (_: CharacterCodingException) {
    null
} catch (_: SecurityException) {
    null
}

/** "Nạp bài mới". */
class ImportViewModel(
    private val importer: LessonImporter,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val ui = MutableStateFlow(ImportUi(text = saved[TEXT] ?: ""))
    val state: StateFlow<ImportUi> = ui.asStateFlow()

    init {
        viewModelScope.launch {
            importer.changes.collect {
                val added = importer.added()
                ui.update { it.copy(added = added) }
            }
        }
    }

    fun edit(text: String) {
        if (text == ui.value.text) return
        saved[TEXT] = text
        ui.update { it.copy(text = text, preview = null, problems = emptyList(), installed = null) }
    }

    /** A picked file is previewed at once; [text] is null when it could not be read. */
    fun picked(text: String?) {
        if (text == null) {
            ui.update { it.copy(problems = listOf("Không đọc được tệp. Cần tệp văn bản (.txt) mã UTF-8.")) }
            return
        }
        edit(text)
        preview()
    }

    fun preview() {
        val text = ui.value.text
        if (text.isBlank()) return
        once {
            val preview = importer.preview(text)
            // The text may have been edited while it was checked.
            ui.update { if (it.text == text) it.copy(preview = preview, problems = emptyList()) else it }
        }
    }

    /** Back from the preview to the text. */
    fun correct() = ui.update { it.copy(preview = null, problems = emptyList()) }

    fun install() {
        val preview = ui.value.preview?.takeIf { it.canInstall } ?: return
        once {
            when (val result = importer.install(preview.source)) {
                is LessonChange.Done -> {
                    saved[TEXT] = ""
                    ui.update { it.copy(text = "", preview = null, problems = emptyList(), installed = result.number) }
                }
                is LessonChange.Refused -> ui.update { it.copy(problems = result.reasons) }
            }
        }
    }

    fun askRemove(lesson: AddedLesson) = ui.update { it.copy(removing = lesson) }

    fun keep() = ui.update { it.copy(removing = null) }

    fun remove() {
        val lesson = ui.value.removing ?: return
        ui.update { it.copy(removing = null, installed = null) }
        once {
            val result = importer.remove(lesson.number)
            val problems = (result as? LessonChange.Refused)?.reasons.orEmpty()
            // A preview may say "replaces" or depend on the removed lesson.
            ui.update { it.copy(problems = problems, preview = null) }
        }
    }

    fun copyPrompt() = once {
        val prompt = importer.prompt()
        ui.update { it.copy(toCopy = prompt) }
    }

    fun promptCopied() = ui.update { it.copy(toCopy = null, copied = true) }

    private fun once(block: suspend () -> Unit) {
        if (ui.value.busy) return
        ui.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: IOException) {
                ui.update { it.copy(problems = listOf("Không làm được: ${e.message}")) }
            } finally {
                ui.update { it.copy(busy = false) }
            }
        }
    }

    private companion object {
        const val TEXT = "text"
    }
}
