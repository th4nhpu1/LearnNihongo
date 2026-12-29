package app.learnnihongo.debug

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.learnnihongo.LearnNihongoApp
import app.learnnihongo.MainActivity
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.core.lesson.LessonProgress
import app.learnnihongo.core.lesson.PartProgress
import app.learnnihongo.core.srs.ReviewOverview
import app.learnnihongo.data.InMemoryProgressRepository
import app.learnnihongo.ui.theme.LearnNihongoTheme

/**
 * Debug only: every component on one page, and sample data for the real screens.
 * `adb shell am start -n app.learnnihongo/.debug.GalleryActivity --es open due` seeds and opens the app.
 */
class GalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent.getStringExtra("open")?.let {
            open(due = it == "due")
            finish()
            return
        }
        setContent {
            LearnNihongoTheme {
                Gallery(onSeed = { open(due = true) }, onSeedRest = { open(due = false) })
            }
        }
    }

    /** Lesson 1 with two parts done, with or without cards to review; kept until the process ends. */
    private fun open(due: Boolean) {
        val container = (application as LearnNihongoApp).container
        val repository = InMemoryProgressRepository()
        container.progress = repository
        val done = listOf(LessonPart.VOCABULARY, LessonPart.GRAMMAR).associateWith { PartProgress(done = true) }
        val dueCount = if (due) 18 else 0
        repository.seed(
            mapOf("l01" to LessonProgress(done)),
            ReviewOverview(42, dueCount, 0, container.calendar.today().plusDays(1), 6, false),
        )
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }
}
