package app.learnnihongo.widget

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every state of the widget into build/screens/widget, to be checked by eye against the approved design. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetPainterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val due = WidgetState(7, true, WidgetCard.DUE, 18, "18", "thẻ cần ôn", "Bài 3, học tiếp: Kanji")
    private val states = mapOf(
        "due" to due,
        "due-not-studied" to due.copy(studiedToday = false),
        "all-done-not-studied" to due.copy(
            studiedToday = false, card = WidgetCard.ALL_DONE, dueCount = 0,
            cardTitle = "Hết thẻ", cardLine = "Ôn tiếp: ngày mai",
        ),
        "no-cards" to due.copy(
            streak = 0, studiedToday = false, card = WidgetCard.NO_CARDS, dueCount = 0,
            cardTitle = "Chưa có thẻ", cardLine = "Học bài để có thẻ ôn", lessonLine = "Bài 1, học tiếp: Từ vựng",
        ),
        "long-texts" to due.copy(streak = 365, dueCount = 1234, cardTitle = "1234", lessonLine = "Bài 28, học tiếp: Bài tập ngữ pháp"),
        "empty" to null,
    )

    @Test
    fun drawsEveryState() {
        val dir = File("build/screens/widget").apply { mkdirs() }
        states.forEach { (name, state) ->
            val image = WidgetPainter.paint(context, state, 510)
            assertEquals(510, image.width)
            assertEquals(510, image.height)
            // The rounded corner stays see-through; the middle is drawn.
            assertEquals(0, Color.alpha(image.getPixel(0, 0)))
            assertEquals(255, Color.alpha(image.getPixel(255, 255)))
            File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun targetComesFromTheIntent() {
        val intent = Intent().putExtra(WidgetTarget.EXTRA, "REVIEW")
        assertEquals(WidgetTarget.REVIEW, WidgetTarget.from(intent))
        assertNull(WidgetTarget.from(Intent().putExtra(WidgetTarget.EXTRA, "SOMEWHERE")))
        assertNull(WidgetTarget.from(Intent()))
        assertNull(WidgetTarget.from(null))
    }
}
