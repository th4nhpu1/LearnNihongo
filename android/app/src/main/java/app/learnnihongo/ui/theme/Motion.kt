package app.learnnihongo.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** Motion values from DESIGN.md, in milliseconds. */
object Motion {
    val Ease = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)

    const val FLIP = 700
    const val FLIP_FACE_SWAP = 200
    const val LAND = 300
    const val DEAL = 300
    const val GRADE_LEAVE = 260
    const val PARTICLE_LAND = 550
    const val SELECTION = 220
    const val PRESS = 150
    const val LEARNED_HOP = 450
    const val LEARNED_STAGGER = 40
    const val STROKE_MIN = 600
    const val STROKE_MAX = 950
    const val SOUND_BAR = 600
    const val REACH = 1600
    const val REACH_DELAY = 300

    /** A tween, or an instant change when animations are removed. */
    fun <T> spec(reduced: Boolean, millis: Int, delay: Int = 0): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(millis, delay, Ease)
}

/** True when the system's "Remove animations" setting is on (animator scale 0). */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
internal fun systemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun read() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var reduced by remember { mutableStateOf(read()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = read()
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
        )
        reduced = read()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}
