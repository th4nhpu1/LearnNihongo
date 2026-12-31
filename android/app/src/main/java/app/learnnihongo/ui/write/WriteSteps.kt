package app.learnnihongo.ui.write

import app.learnnihongo.core.strokes.Point
import app.learnnihongo.core.strokes.StrokeVerdict

/*
 * What the writing box does to a [WriteUi], for every screen that has one. [demo] is a number that was
 * not used before on that screen.
 */

/** The finger is down: the rejected stroke clears and the stroke order stops. */
fun WriteUi.touched(): WriteUi = if (rejected != null || demo != 0) copy(rejected = null, demo = 0) else this

/** One drawn stroke, in box units, and what the checker made of it. The same [WriteUi] when it counts for nothing. */
fun WriteUi.drawn(points: List<Point>): Pair<WriteUi, StrokeVerdict> {
    if (practice.isComplete) return this to StrokeVerdict.IGNORED
    val (next, verdict) = practice.submit(points)
    val ui = when (verdict) {
        StrokeVerdict.IGNORED -> this
        StrokeVerdict.CORRECT -> copy(practice = next, rejected = null, demo = 0)
        else -> copy(practice = next, rejected = Rejected(points, verdict))
    }
    return ui to verdict
}

fun WriteUi.hinted(): WriteUi = copy(practice = practice.hint(), demo = 0)

fun WriteUi.orderRequested(demo: Int): WriteUi = copy(practice = practice.replayed(), demo = demo, rejected = null)

fun WriteUi.orderShown(shown: Int): WriteUi = if (demo == shown) copy(demo = 0) else this
