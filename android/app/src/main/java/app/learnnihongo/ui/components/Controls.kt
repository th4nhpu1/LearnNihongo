package app.learnnihongo.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.theme.LocalReducedMotion
import app.learnnihongo.ui.theme.Motion
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

/** White pill track; the selected part is filled. */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = Palette.Ink,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(Shapes.pill)
            .background(Palette.White)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .clip(Shapes.pill)
                    .background(if (active) selectedColor else Color.Transparent)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(index) })
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = Type.buttonCompact, color = if (active) Palette.White else Palette.Ink, textAlign = TextAlign.Center)
            }
        }
    }
}

/** A labelled switch; the whole row toggles it. */
@Composable
fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val knob by animateDpAsState(if (checked) 28.dp else 6.dp, Motion.spec(reduced, Motion.SELECTION), label = "knob")
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { stateDescription = if (checked) "Đang bật" else "Đang tắt" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f))
        Box(
            Modifier
                .size(56.dp, 34.dp)
                .clip(Shapes.pill)
                .background(if (checked) Palette.DeepGreen else Palette.White)
                .border(3.dp, if (checked) Palette.DeepGreen else Palette.Ink2, Shapes.pill),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .offset(x = knob)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (checked) Palette.White else Palette.Ink2),
            )
        }
    }
}

enum class ChoiceState { IDLE, SELECTED, CORRECT, WRONG }

/**
 * One answer. Never colour alone: a mark, and a word when the screen passes one in [stateWord]
 * ("Đã chọn", "Đáp án đúng", "Bạn chọn").
 */
@Composable
fun ChoiceRow(
    text: String,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stateWord: String? = null,
) = ChoiceRow(AnnotatedString(text), state, onClick, modifier, enabled, stateWord, Type.choice)

/** The same for text with Japanese in it. */
@Composable
fun ChoiceRow(
    text: AnnotatedString,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stateWord: String? = null,
    style: TextStyle = Type.choice,
) {
    val border = when (state) {
        ChoiceState.IDLE -> Palette.OutlineIdle
        ChoiceState.SELECTED -> Palette.Ink
        ChoiceState.CORRECT -> Palette.Correct
        ChoiceState.WRONG -> Palette.Wrong
    }
    val ground = when (state) {
        ChoiceState.IDLE -> Palette.White
        ChoiceState.SELECTED -> Palette.SelectedGround
        ChoiceState.CORRECT -> Palette.CorrectGround
        ChoiceState.WRONG -> Palette.WrongGround
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(Shapes.medium)
            .background(ground)
            .border(3.dp, border, Shapes.medium)
            .selectable(
                selected = state != ChoiceState.IDLE,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state == ChoiceState.IDLE) {
            Box(Modifier.size(30.dp).border(3.dp, Palette.OutlineStrong, CircleShape))
        } else {
            Box(Modifier.size(30.dp).clip(CircleShape).background(border), contentAlignment = Alignment.Center) {
                val icon = when (state) {
                    ChoiceState.CORRECT -> AppIcon.CHECK
                    ChoiceState.WRONG -> AppIcon.CROSS
                    else -> AppIcon.DOT
                }
                Icon(icon, size = 18.dp, tint = Palette.White, width = 3.2f)
            }
        }
        Text(text, Modifier.weight(1f), style = style)
        stateWord?.let { Text(it, style = Type.buttonCompact.copy(fontSize = Type.small.fontSize), color = border) }
    }
}

/** "Đúng" or "Chưa đúng" with an icon and one reason. Announced when it appears. */
@Composable
fun ResultMessage(correct: Boolean, reason: String, modifier: Modifier = Modifier) {
    val color = if (correct) Palette.Correct else Palette.Wrong
    Row(
        modifier
            .fillMaxWidth()
            .clip(Shapes.row)
            .background(if (correct) Palette.CorrectGround else Palette.WrongGround)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (correct) AppIcon.CHECK else AppIcon.CROSS, size = 22.dp, tint = color, width = 3f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (correct) "Đúng" else "Chưa đúng", style = Type.buttonCompact, color = color)
            Text(reason)
        }
    }
}

/** Yellow notice for limits, missing voice and estimates. No cat here. */
@Composable
fun WarningNotice(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(Shapes.row)
            .background(Palette.Warning)
            // Keeps the notice apart from a yellow ground.
            .border(3.dp, Palette.Ink, Shapes.row)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(AppIcon.WARN, size = 22.dp, width = 2.2f)
            Text(text, Modifier.weight(1f))
        }
        if (actionLabel != null) AppButton(actionLabel, onAction, kind = ButtonKind.SECONDARY)
    }
}

enum class AudioState { IDLE, PLAYING, UNAVAILABLE }

/** "Nghe" or "Nghe chậm". While playing it says "Đang phát", so no motion is needed to tell. */
@Composable
fun AudioButton(
    state: AudioState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    slow: Boolean = false,
    ground: Color = Palette.MintFold,
    iconOnly: Boolean = false,
) {
    val label = if (slow) "Nghe chậm" else "Nghe"
    val icon = if (slow) AppIcon.SLOW else AppIcon.SOUND
    val enabled = state != AudioState.UNAVAILABLE
    val shown = if (state == AudioState.PLAYING) "Đang phát" else label
    if (iconOnly) {
        RoundIconButton(
            if (state == AudioState.PLAYING) AppIcon.STOP else icon,
            shown,
            onClick,
            modifier,
            ground = ground,
            raised = false,
            enabled = enabled,
        )
        return
    }
    Row(
        modifier
            .heightIn(min = 52.dp)
            .pressable(enabled = enabled, pressedScale = 0.95f, onClick = onClick)
            .clip(Shapes.pill)
            .background(if (enabled) ground else Palette.Disabled)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (enabled) Palette.Ink else Palette.Ink2
        Icon(if (state == AudioState.PLAYING) AppIcon.STOP else icon, size = 22.dp, tint = tint)
        Text(shown, style = Type.buttonCompact, color = tint)
    }
}
