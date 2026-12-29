package app.learnnihongo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Radius {
    val small = 14.dp
    val row = 16.dp
    val medium = 18.dp
    val hero = 22.dp
    val pill = 28.dp
}

object Shapes {
    val small = RoundedCornerShape(Radius.small)
    val row = RoundedCornerShape(Radius.row)
    val medium = RoundedCornerShape(Radius.medium)
    val hero = RoundedCornerShape(Radius.hero)
    val pill = RoundedCornerShape(Radius.pill)
}

object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
}

/** Karuta card sizes: border, radius, kana circle, padding. */
enum class CardSize(val border: Dp, val radius: Dp, val kana: Dp, val padH: Dp, val padV: Dp) {
    HERO(12.dp, 22.dp, 54.dp, 12.dp, 20.dp),
    MEDIUM(8.dp, 18.dp, 40.dp, 10.dp, 14.dp),
    SMALL(5.dp, 14.dp, 30.dp, 8.dp, 10.dp),
}
