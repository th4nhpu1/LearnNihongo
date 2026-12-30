package app.learnnihongo.core.strokes

/** Reads the path data of one KanjiVG stroke: M, L, C and S, absolute or relative. */
object KanjiVgPath {
    private val TOKEN = Regex("""[A-Za-z]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?""")
    private const val STEPS = 32

    fun parse(data: String): Stroke {
        val tokens = TOKEN.findAll(data).map { it.value }.toList()
        val points = mutableListOf<Point>()
        var i = 0
        var command = ' '
        var current = Point(0.0, 0.0)
        var lastControl: Point? = null

        fun number(): Double {
            require(i < tokens.size && !tokens[i][0].isLetter()) { "missing number in \"$data\"" }
            return tokens[i++].toDouble()
        }

        while (i < tokens.size) {
            if (tokens[i][0].isLetter()) {
                command = tokens[i++][0]
                require(command in "MmLlCcSs") { "unsupported command '$command' in \"$data\"" }
            }
            val origin = if (command.isLowerCase()) current else Point(0.0, 0.0)
            fun point() = Point(number(), number()) + origin
            when (command.uppercaseChar()) {
                'M' -> {
                    current = point()
                    points += current
                    lastControl = null
                    // Further pairs after a move are lines.
                    command = if (command == 'm') 'l' else 'L'
                }
                'L' -> {
                    current = point()
                    points += current
                    lastControl = null
                }
                'C', 'S' -> {
                    val c1 = if (command.uppercaseChar() == 'C') {
                        point()
                    } else {
                        lastControl?.let { current * 2.0 - it } ?: current
                    }
                    val c2 = point()
                    val end = point()
                    for (step in 1..STEPS) {
                        val t = step.toDouble() / STEPS
                        val u = 1 - t
                        points += current * (u * u * u) + c1 * (3 * u * u * t) +
                            c2 * (3 * u * t * t) + end * (t * t * t)
                    }
                    lastControl = c2
                    current = end
                }
                else -> throw IllegalArgumentException("path must start with a command: \"$data\"")
            }
        }
        return Stroke(points)
    }
}
