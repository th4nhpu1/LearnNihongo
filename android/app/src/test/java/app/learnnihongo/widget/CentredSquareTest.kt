package app.learnnihongo.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class CentredSquareTest {
    @Test
    fun squareCellHasNoMargin() {
        assertEquals(CentredSquare(160f, 0f, 0f), centredSquare(160, 160, 170f))
    }

    @Test
    fun tallCellHasMarginsAboveAndBelow() {
        assertEquals(CentredSquare(150f, 0f, 25.5f), centredSquare(150, 201, 170f))
    }

    @Test
    fun wideCellHasMarginsAtTheSides() {
        assertEquals(CentredSquare(120f, 40f, 0f), centredSquare(200, 120, 170f))
    }

    @Test
    fun missingSizesLeaveNoMargin() {
        assertEquals(CentredSquare(170f, 0f, 0f), centredSquare(0, 0, 170f))
        assertEquals(CentredSquare(140f, 0f, 0f), centredSquare(140, 0, 170f))
        assertEquals(CentredSquare(130f, 0f, 0f), centredSquare(0, 130, 170f))
    }
}
