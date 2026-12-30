package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.Content
import app.learnnihongo.core.content.Token
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.core.content.rubyWord
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

/** What a tapped word of a text shows (UC16 2). [detail] is the kind and id of its S06 page. */
data class WordInfo(
    val surface: String,
    val reading: String?,
    val hanViet: String?,
    val meaning: String,
    val detail: Pair<String, String>? = null,
    /** For a conjugated word: which form of which word it is. */
    val form: String? = null,
)

/** Particles and names show their role; other words without a meaning are not tappable. */
fun Token.isExplained(): Boolean = vocab != null || vi != null || role != null

fun wordInfo(token: Token, content: Content): WordInfo? {
    if (!token.isExplained()) return null
    val vocab = token.vocab?.let(content.vocabById::get)
    val ruby = rubyWord(token, content)
    // Whole-word Hán Việt for compounds that have one, else each kanji's own.
    val hanViet = vocab?.takeIf { it.ja == token.t }?.hanviet
        ?: ruby.chars.mapNotNull { it.hv }.joinToString(" ").ifEmpty { null }
    val kanji = token.t.singleOrNull()?.takeIf { it.isKanji() }?.let { content.kanjiByChar[it.toString()] }
    return WordInfo(
        surface = token.t,
        reading = ruby.reading,
        hanViet = hanViet,
        meaning = vocab?.vi ?: token.vi ?: token.role.orEmpty(),
        detail = when {
            vocab != null -> "word" to vocab.id
            kanji != null -> "kanji" to kanji.id
            else -> null
        },
        form = vocab?.takeIf { it.wordClass != null && it.ja != token.t }
            ?.let { word -> token.role?.let { "$it của ${word.ja}" } },
    )
}

/** The one popup for a tapped word; the next tap replaces it. Pinned above the action bar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordPanel(
    info: WordInfo,
    onClose: () -> Unit,
    onDetail: (kind: String, id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(Shapes.small)
            .background(Palette.White)
            .border(3.dp, Palette.Ink, Shapes.small)
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(info.surface, style = Type.japaneseSentence, modifier = Modifier.align(Alignment.CenterVertically))
                info.reading?.let {
                    Text(it, style = Type.furigana.copy(fontSize = 15.sp), color = Palette.Furigana, modifier = Modifier.align(Alignment.CenterVertically))
                }
                info.hanViet?.let {
                    Text(it.uppercase(VietnameseLocale), style = Type.smallStrong, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
            Text(japaneseInline(info.meaning))
            info.form?.let { Text(japaneseInline(it), style = Type.small) }
            info.detail?.let { (kind, id) ->
                Text(
                    "Xem chi tiết",
                    style = Type.buttonCompact.copy(textDecoration = TextDecoration.Underline),
                    modifier = Modifier
                        .pressable(radius = 8.dp) { onDetail(kind, id) }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 12.dp),
                )
            }
        }
        RoundIconButton(AppIcon.CLOSE, "Đóng nghĩa của từ", onClose, raised = false)
    }
}
