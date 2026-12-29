package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

/** "Đúng" or "Chưa đúng" with one reason, as S13 and S14 draw it; Japanese in [reason] gets the Japanese font. */
@Composable
fun AnswerPanel(correct: Boolean, reason: String, modifier: Modifier = Modifier) {
    val color = if (correct) Palette.Correct else Palette.Wrong
    Row(
        modifier
            .fillMaxWidth()
            .clip(Shapes.small)
            .background(Palette.White)
            .border(3.dp, color, Shapes.small)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (correct) AppIcon.CHECK else AppIcon.CROSS, size = 24.dp, tint = color, width = 3.2f)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (correct) "Đúng" else "Chưa đúng", style = Type.title, color = color)
            Text(japaneseInline(reason), style = Type.small)
        }
    }
}
