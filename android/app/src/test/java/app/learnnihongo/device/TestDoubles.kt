package app.learnnihongo.device

/** A main thread whose clock only moves when the test says so. */
class TestMain : MainThread {
    private class Task(val at: Long, val block: () -> Unit)

    private var now = 0L
    private val tasks = mutableListOf<Task>()

    override fun run(block: () -> Unit) = block()

    override fun after(millis: Long, block: () -> Unit): () -> Unit {
        val task = Task(now + millis, block)
        tasks += task
        return { tasks.remove(task) }
    }

    fun advance(millis: Long) {
        val end = now + millis
        while (true) {
            val task = tasks.filter { it.at <= end }.minByOrNull { it.at } ?: break
            tasks.remove(task)
            now = task.at
            task.block()
        }
        now = end
    }
}

class TestAudio : AudioSession {
    var granted = true
    var active = false
    override var isVolumeZero = false
    private var lost: (() -> Unit)? = null

    override fun begin(onInterrupted: () -> Unit): Boolean {
        if (!granted) return false
        active = true
        lost = onInterrupted
        return true
    }

    override fun end() {
        active = false
    }

    /** The callback of the last session, even an ended one: it may still arrive late. */
    fun interrupt() = lost!!.invoke()
}
