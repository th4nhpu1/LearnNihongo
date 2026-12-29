package app.learnnihongo.ui.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

/** The tabs as S16 shows them; MainTabs gets "Phòng thi" when the tab is connected. */
val ExamTabs = listOf(
    TabItem("Hôm nay", AppIcon.TODAY),
    TabItem("Lộ trình", AppIcon.PATH),
    TabItem("Phòng thi", AppIcon.EXAM),
)

val Indigo = Palette.GroundExam

/** Secondary text on the indigo ground. */
val OnIndigoSoft = Color(0xFFDCE0F8)

/** Large text: rows of three or two no longer fit side by side. */
@Composable
internal fun largeText(): Boolean = LocalDensity.current.fontScale > 1.15f

/** The quiet zone's button: indigo, no motion beyond the press (S17). */
@Composable
internal fun IndigoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    icon: AppIcon? = null,
) {
    val content = when {
        !enabled -> Palette.Ink2
        filled -> Palette.White
        else -> Indigo
    }
    Row(
        modifier
            .heightIn(min = 56.dp)
            .pressable(enabled = enabled, pressedScale = 1f, ring = Indigo, onClick = onClick)
            .clip(Shapes.pill)
            .background(if (filled && enabled) Indigo else Palette.White)
            .border(3.dp, if (enabled) Indigo else Palette.OutlineIdle, Shapes.pill)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, size = 22.dp, tint = content, width = 2.4f)
        Text(text, color = content, style = Type.button.copy(fontSize = Type.buttonCompact.fontSize), textAlign = TextAlign.Center)
    }
}

/** Yellow notice without the border, on the indigo ground. */
@Composable
internal fun ExamNotice(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(Shapes.row).background(Palette.Warning).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(AppIcon.WARN, size = 24.dp, tint = Palette.Ink, width = 2.4f)
        Text(japaneseInline(text), Modifier.weight(1f), style = Type.bodyStrong, color = Palette.Ink)
    }
}

/** A passage or notice to read, one paragraph or line per item. */
@Composable
internal fun Passage(lines: List<String>, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(
        modifier
            .fillMaxWidth()
            .clip(Shapes.small)
            .border(2.dp, Palette.OutlineIdle, Shapes.small)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        lines.forEach { Text(it, style = Type.japaneseSentence.copy(fontSize = Type.title.fontSize * 0.95f, lineHeight = Type.japaneseSentence.lineHeight * 1.15f), color = Palette.Ink) }
    }
}

/** A line must not break inside a blank "＿＿". */
internal fun keepBlanks(text: String): String = text.replace("＿＿", "＿\u2060＿")

@Composable
internal fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), Alignment.Center) { content() }
}
