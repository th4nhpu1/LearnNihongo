package app.learnnihongo.ui.components

import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

data class DialogAction(val label: String, val onClick: () -> Unit)

/**
 * Stacked full-width actions, the primary first. [safe] names the action that changes nothing: focus and
 * screen-reader order start there. Back and a tap outside call [onDismiss]. No cat.
 */
@Composable
fun AppDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    primary: DialogAction,
    others: List<DialogAction> = emptyList(),
    safe: DialogAction = primary,
    /** Between the text and the buttons. */
    extra: @Composable () -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        SideEffect {
            // The scrim below is the design's colour; drop the window's own dimming.
            (view.parent as? DialogWindowProvider)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.Scrim)
                .clickable(interactionSource = null, indication = null, onClickLabel = "Đóng", onClick = onDismiss)
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            DialogCard(title, text, primary, others, safe, extra = extra)
        }
    }
}

@Composable
internal fun DialogCard(
    title: String,
    text: String,
    primary: DialogAction,
    others: List<DialogAction>,
    safe: DialogAction,
    modifier: Modifier = Modifier,
    extra: @Composable () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val reduced = LocalReducedMotion.current
    val land = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        land.animateTo(1f, Motion.spec(reduced, Motion.LAND))
    }
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = -8.dp.toPx() * (1 - land.value)
                rotationZ = -3f * (1 - land.value)
            }
            .clip(Shapes.hero)
            .background(Palette.White)
            // Taps on the card must not reach the scrim.
            .clickable(interactionSource = null, indication = null, onClick = {})
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp)
            .semantics {
                paneTitle = title
                isTraversalGroup = true
            },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = Type.title, modifier = Modifier.semantics { heading() })
        Text(text)
        extra()
        (listOf(primary) + others).forEachIndexed { index, action ->
            AppButton(
                action.label,
                action.onClick,
                Modifier
                    .fillMaxWidth()
                    .then(if (action == safe) Modifier.focusRequester(focus).semantics { traversalIndex = -1f } else Modifier),
                kind = if (index == 0) ButtonKind.PRIMARY else ButtonKind.SECONDARY,
            )
        }
    }
}
