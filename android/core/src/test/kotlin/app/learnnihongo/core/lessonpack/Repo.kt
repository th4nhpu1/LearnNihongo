package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.ContentLoader
import java.io.File

/** The real files of the repository; Gradle runs tests with the module folder as the working directory. */
object Repo {
    val content = File("../app/src/main/assets/content")
    val kanjiFile = File("../app/src/main/assets/kanjidata/jouyou.tsv")
    val kanjiData = KanjiDataFile { kanjiFile.inputStream() }
    val compiler = LessonCompiler(kanjiData)

    fun source(number: Int): String = File("../../lessons/bai-%02d.txt".format(number)).readText()

    fun bundled(): Content = ContentLoader { name -> File(content, name).takeIf { it.isFile }?.readText() }.load()
}
