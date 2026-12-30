package app.learnnihongo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.ui.theme.Type

/** Each kanji is its own column; a run of kana stays together. */
private fun runs(chars: List<CharUnit>): List<CharUnit> {
    val out = mutableListOf<CharUnit>()
    chars.forEach { unit ->
        val last = out.lastOrNull()
        if (last != null && !unit.char.single().isKanji() && !last.char.last().isKanji()) {
            out[out.lastIndex] = CharUnit(last.char + unit.char)
        } else {
            out += unit
        }
    }
    return out
}

/**
 * A word on a card: every kanji with its own Hán Việt under it. A word too long for its line wraps between
 * characters instead of being cut.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordFace(
    chars: List<CharUnit>,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = Type.hanViet,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.Center) {
        runs(chars).forEach { unit ->
            Column(Modifier.padding(horizontal = 1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(unit.char, style = Type.japaneseHero.copy(fontSize = fontSize))
                unit.hv?.let {
                    Text(
                        it.uppercase(VietnameseLocale),
                        style = labelStyle,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
            }
        }
    }
}
