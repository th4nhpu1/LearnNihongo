package app.learnnihongo.data

import android.content.res.AssetManager
import app.learnnihongo.core.content.Vocab
import app.learnnihongo.core.exam.Exam
import app.learnnihongo.core.exam.ExamLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The mock exams of assets/exams, read once. */
class ExamCatalog(
    private val read: () -> List<Exam>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val all by lazy { read().sortedWith(compareByDescending<Exam> { it.level.name }.thenBy { it.id }) }

    /** N5 before N4. */
    suspend fun exams(): List<Exam> = withContext(dispatcher) { all }

    suspend fun exam(id: String): Exam? = exams().firstOrNull { it.id == id }

    /** Every word of every exam. Blocks while the files are read. */
    fun words(): List<Vocab> = all.flatMap { it.words }.distinctBy { it.id }

    companion object {
        fun fromAssets(assets: AssetManager) = ExamCatalog({
            assets.list("exams").orEmpty().filter { it.endsWith(".json") }.map { name ->
                ExamLoader.parse(assets.open("exams/$name").bufferedReader().use { it.readText() })
            }
        })
    }
}
