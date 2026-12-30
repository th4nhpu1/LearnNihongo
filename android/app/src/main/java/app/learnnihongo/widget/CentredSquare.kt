package app.learnnihongo.widget

/** The square the widget's picture takes in a cell, in dp: its side and the margin left on each side of it. */
data class CentredSquare(val side: Float, val padX: Float, val padY: Float)

/**
 * The largest square centred in a [width] by [height] cell. When the launcher gives no size (zero) there is no
 * margin, and the side is the size that is known, or else [defaultSide].
 */
fun centredSquare(width: Int, height: Int, defaultSide: Float): CentredSquare {
    if (width <= 0 || height <= 0) {
        val known = maxOf(width, height)
        return CentredSquare(if (known > 0) known.toFloat() else defaultSide, 0f, 0f)
    }
    val side = minOf(width, height)
    return CentredSquare(side.toFloat(), (width - side) / 2f, (height - side) / 2f)
}
