package app.learnnihongo.ui.lessonimport

import androidx.lifecycle.SavedStateHandle
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import app.learnnihongo.core.lessonpack.KanjiDataFile
import app.learnnihongo.core.lessonpack.keeping
import app.learnnihongo.data.lessonpack.LessonStore
import app.learnnihongo.ui.study.bundledJson
import app.learnnihongo.ui.study.until
import java.io.File
import java.nio.file.Files

/** The real importer, as if the app shipped only lesson 1. */
class ImportWorld {
    val bundled: Content = ContentLoader(::bundledJson).load().let { all -> all.keeping(all.lessons.filter { it.number == 1 }) }
    private val temporary = Files.createTempDirectory("lessons").toFile()
    val store = LessonStore(
        File(temporary, "lessons"), { bundled }, KanjiDataFile { File("src/main/assets/kanjidata/jouyou.tsv").inputStream() },
    )

    fun source(number: Int) = File("../../lessons/bai-%02d.txt".format(number)).readText()

    fun model(saved: SavedStateHandle = SavedStateHandle()) = ImportViewModel(store, saved)

    fun close() {
        temporary.deleteRecursively()
    }
}

fun ImportViewModel.ui(what: String = "import", predicate: (ImportUi) -> Boolean): ImportUi {
    until(what) { predicate(state.value) && !state.value.busy }
    return state.value
}
