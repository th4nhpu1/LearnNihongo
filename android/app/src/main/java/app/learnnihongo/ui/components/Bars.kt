package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

/** The soft shadow on the top edge of a pinned bar. */
fun Modifier.pinnedEdge(color: Color = Palette.Shadow.copy(alpha = 0.18f)): Modifier = drawBehind {
    val height = 10.dp.toPx()
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, color), startY = -height, endY = 0f),
        topLeft = Offset(0f, -height),
        size = Size(size.width, height),
    )
}

/**
 * The pinned bar with the screen's main action, in the ground's own colour. Set [bottomInset] to false when
 * a tab bar sits below it (that bar takes the inset and only this one has the shadow).
 */
@Composable
fun FooterBar(
    ground: Color,
    modifier: Modifier = Modifier,
    bottomInset: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .pinnedEdge()
            .background(ground)
            .then(
                if (bottomInset) {
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                } else {
                    Modifier
                },
            )
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/**
 * Progress as small upright cards: one pip is one unit of [total]; a pip is filled when its unit is done.
 * [colors] gives each pip its own fill; otherwise [color]. Always show the figure next to them.
 */
@Composable
fun PipRow(
    done: List<Boolean>,
    description: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Correct,
    colors: List<Color>? = null,
    pipWidth: Dp = 16.dp,
    pipHeight: Dp = 22.dp,
) {
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        done.forEachIndexed { index, filled ->
            val shape = RoundedCornerShape(if (pipWidth > 18.dp) 5.dp else 4.dp)
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .size(pipWidth, pipHeight)
                    .clip(shape)
                    .background(if (filled) colors?.getOrNull(index) ?: color else Palette.White)
                    .border(2.dp, Palette.Ink, shape),
            )
        }
    }
}

fun pips(done: Int, total: Int): List<Boolean> = List(total) { it < done }

/** Close or back button on the left, progress in the middle, count on the right. */
@Composable
fun TopBar(
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    leaveIcon: AppIcon = AppIcon.CLOSE,
    leaveLabel: String = "Đóng",
    count: String? = null,
    progress: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(leaveIcon, leaveLabel, onLeave)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { progress() }
        Box(Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
            count?.let { Text(it, style = Type.buttonCompact, softWrap = false) }
        }
    }
}

data class TabItem(val label: String, val icon: AppIcon)

/**
 * White bar, 74dp plus the system inset. The active tab has a mint pill and a bold label. With five tabs and
 * a large font a label of two words takes two lines and the bar grows.
 */
@Composable
fun TabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, shadow: Boolean = true) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (shadow) Modifier.pinnedEdge() else Modifier)
            .background(Palette.White)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .heightIn(min = 74.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
    ) {
        items.forEachIndexed { index, item ->
            val active = index == selected
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                // From the top, so that the icons stay in one row when only some labels wrap.
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .size(56.dp, 30.dp)
                        .clip(Shapes.pill)
                        .background(if (active) Palette.MintFold else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Icon(item.icon) }
                Text(
                    item.label,
                    style = if (active) Type.navActive else Type.nav,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}
