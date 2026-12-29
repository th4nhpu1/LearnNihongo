package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

enum class ButtonKind { PRIMARY, SECONDARY, QUIET }

/** A pill at least 56dp high (48dp for quiet). Disabled buttons are grey and do not scale. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.PRIMARY,
    enabled: Boolean = true,
    icon: AppIcon? = null,
) {
    val content = when {
        !enabled -> Palette.Ink2
        kind == ButtonKind.PRIMARY -> Palette.White
        else -> Palette.Ink
    }
    val ground = when {
        kind == ButtonKind.QUIET -> Color.Transparent
        !enabled -> Palette.Disabled
        kind == ButtonKind.PRIMARY -> Palette.Cta
        else -> Palette.White
    }
    Row(
        modifier
            .heightIn(min = if (kind == ButtonKind.QUIET) 48.dp else 56.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(Shapes.pill)
            .background(ground)
            .then(
                if (kind == ButtonKind.SECONDARY && enabled) Modifier.border(3.dp, Palette.Ink, Shapes.pill) else Modifier,
            )
            .padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, size = 22.dp, tint = content, width = 2.2f)
        Text(
            text,
            color = content,
            textAlign = TextAlign.Center,
            style = if (kind == ButtonKind.QUIET) {
                Type.buttonCompact.copy(textDecoration = TextDecoration.Underline)
            } else {
                Type.button
            },
        )
    }
}

/** Round 48dp button on a ground. [label] is what a screen reader says. */
@Composable
fun RoundIconButton(
    icon: AppIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ground: Color = Palette.White,
    tint: Color = Palette.Ink,
    raised: Boolean = true,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(48.dp)
            .pressable(enabled = enabled, pressedScale = 0.95f, radius = 24.dp, onClick = onClick)
            .then(if (raised) Modifier.cardShadow(Shapes.pill, 6.dp) else Modifier)
            .clip(Shapes.pill)
            .background(if (enabled) ground else Palette.Disabled)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, tint = if (enabled) tint else Palette.Ink2)
    }
}
