package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.content.RubyWord
import app.learnnihongo.core.content.isKanji
import app.learnnihongo.core.content.isPunctuation
import app.learnnihongo.ui.theme.Klee
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Type

private const val OPENING = "「『（("

/** Text for screen readers: the whole sentence, marked as Japanese so a Japanese voice reads it. */
fun japaneseText(text: String): AnnotatedString =
    AnnotatedString(text, SpanStyle(localeList = LocaleList("ja")))

/** Punctuation stays with its neighbour so that no line starts with "。" or ends with "「". */
internal fun wrapUnits(words: List<RubyWord>): List<IntRange> {
    val units = mutableListOf<IntRange>()
    var start = 0
    words.indices.forEach { i ->
        val next = words.getOrNull(i + 1)?.token
        val opens = words[i].text.all { it in OPENING }
        val staysWithNext = opens || (next != null && next.isPunctuation() && next.t.none { it in OPENING })
        if (!staysWithNext) {
            units += start..i
            start = i + 1
        }
    }
    if (start < words.size) units += start..words.lastIndex
    return units
}

/**
 * A Japanese sentence: Klee One, each kanji's Hán Việt centred under it, furigana above a word when it is
 * tapped. The furigana room is reserved so nothing moves, lines wrap between words, and labels are measured
 * in their real font so they never clip or touch.
 *
 * @param onWordClick when set, words that [isTappable] are tappable too and the caller handles the tap;
 * a screen reader gets one action per such word.
 * @param selected index of the word drawn highlighted.
 * @param blank drawn in place of the token marked blank.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JapaneseSentence(
    words: List<RubyWord>,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    showHanViet: Boolean = true,
    alwaysFurigana: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    onWordClick: ((index: Int) -> Unit)? = null,
    blank: (@Composable () -> Unit)? = null,
    isTappable: (RubyWord) -> Boolean = { it.token.vocab != null },
    selected: Int? = null,
) {
    // Indices of words whose furigana is showing, as text so it survives rotation and process death.
    var shown by rememberSaveable(words.joinToString("") { it.text }) { mutableStateOf("") }
    val open = shown.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    fun toggle(indices: Set<Int>) {
        shown = indices.joinToString(",")
    }

    val withReading = words.indices.filter { words[it].reading != null }.toSet()
    val hanVietRoom = showHanViet && words.any { it.hasHanViet }
    val spoken = words.joinToString("") { if (it.token.blank) "（　）" else it.text }

    FlowRow(
        modifier.clearAndSetSemantics {
            text = japaneseText(spoken)
            val actions = mutableListOf<CustomAccessibilityAction>()
            if (withReading.isNotEmpty() && !alwaysFurigana) {
                actions += CustomAccessibilityAction(if (open.isEmpty()) "Hiện cách đọc" else "Ẩn cách đọc") {
                    toggle(if (open.isEmpty()) withReading else emptySet())
                    true
                }
            }
            if (onWordClick != null) {
                words.forEachIndexed { index, word ->
                    if (isTappable(word)) {
                        actions += CustomAccessibilityAction("Xem ${word.text}") {
                            onWordClick(index)
                            true
                        }
                    }
                }
            }
            if (actions.isNotEmpty()) customActions = actions
        },
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        wrapUnits(words).forEach { unit ->
            FlowRow {
                unit.forEach { i ->
                    val word = words[i]
                    val clickWord: (() -> Unit)? = when {
                        onWordClick != null && isTappable(word) -> {
                            {
                                if (word.reading != null) toggle(if (i in open) open - i else open + i)
                                onWordClick(i)
                            }
                        }
                        word.reading != null && !alwaysFurigana -> {
                            { toggle(if (i in open) open - i else open + i) }
                        }
                        else -> null
                    }
                    if (word.token.blank && blank != null) {
                        WordColumn(
                            word, fontSize, withReading.isNotEmpty(), false, hanVietRoom,
                            tappable = false, onClick = null, replacement = blank,
                        )
                    } else {
                        WordColumn(
                            word, fontSize,
                            furiganaRoom = withReading.isNotEmpty(),
                            furiganaShown = alwaysFurigana || i in open,
                            hanVietRoom = hanVietRoom,
                            tappable = clickWord != null,
                            onClick = clickWord,
                            highlighted = i == selected,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordColumn(
    word: RubyWord,
    fontSize: TextUnit,
    furiganaRoom: Boolean,
    furiganaShown: Boolean,
    hanVietRoom: Boolean,
    tappable: Boolean,
    onClick: (() -> Unit)?,
    replacement: (@Composable () -> Unit)? = null,
    highlighted: Boolean = false,
) {
    val base = Type.japaneseSentence.copy(fontSize = fontSize)
    val label = if (fontSize.value >= 22f) Type.hanViet else Type.hanVietSmall
    Column(
        Modifier
            .then(
                // Compose widens the touch area of a small clickable to 48dp by itself.
                if (onClick != null) Modifier.pressable(pressedScale = 1f, radius = 6.dp, onClick = onClick) else Modifier,
            )
            .then(if (highlighted) Modifier.background(Palette.SelectedGround, RoundedCornerShape(6.dp)) else Modifier)
            .padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (furiganaRoom) {
            Text(
                word.reading ?: "　",
                style = Type.furigana,
                color = Palette.Furigana,
                softWrap = false,
                modifier = Modifier.alpha(if (furiganaShown && word.reading != null) 1f else 0f),
            )
        }
        if (replacement != null) {
            replacement()
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.Center) {
            segments(word.chars).forEach { segment ->
                val kanji = segment.first().char.single().isKanji()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        segment.joinToString("") { it.char },
                        style = base,
                        modifier = if (tappable && (kanji || word.reading == null)) Modifier.dottedUnderline() else Modifier,
                    )
                    if (hanVietRoom) {
                        val hv = segment.singleOrNull()?.hv
                        Text(
                            hv?.uppercase(VietnameseLocale) ?: " ",
                            style = label,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            // 2dp each side keeps neighbouring labels at least 4dp apart.
                            modifier = if (hv != null) Modifier.padding(horizontal = 2.dp) else Modifier,
                        )
                    }
                }
            }
        }
    }
}

/** Each kanji is its own column; a run of other characters stays together. */
private fun segments(chars: List<CharUnit>): List<List<CharUnit>> {
    val out = mutableListOf<MutableList<CharUnit>>()
    chars.forEach { unit ->
        val last = out.lastOrNull()
        if (last != null && !unit.char.single().isKanji() && !last.last().char.single().isKanji()) {
            last += unit
        } else {
            out += mutableListOf(unit)
        }
    }
    return out
}

private fun Modifier.dottedUnderline(): Modifier = drawWithContent {
    drawContent()
    val y = size.height - 2.dp.toPx()
    drawLine(
        Palette.OutlineStrong,
        Offset(1.dp.toPx(), y),
        Offset(size.width, y),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 4.dp.toPx())),
    )
}

/** The dashed empty place in an exercise sentence. */
@Composable
fun BlankSlot(modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(horizontal = 4.dp)
            .size(48.dp, 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .drawBehind {
                drawRect(Palette.SelectedGround)
                drawRoundRect(
                    Palette.Ink,
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
                )
            },
    )
}

private fun Char.isJapanese(): Boolean =
    this in '\u3000'..'\u30FF' || isKanji() || this in '\uFF00'..'\uFF60'

/** Vietnamese text with Japanese inside it: the Japanese runs get Klee One and the Japanese locale. */
fun japaneseInline(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        val japanese = text[i].isJapanese()
        var end = i
        while (end < text.length && text[end].isJapanese() == japanese) end++
        if (japanese) {
            withStyle(SpanStyle(fontFamily = Klee, fontWeight = FontWeight.SemiBold, localeList = LocaleList("ja"))) {
                // Keeps a short word such as です on one line (U+2060, the word joiner).
                val run = text.substring(i, end)
                append(if (run.length <= 4) run.toList().joinToString("\u2060") else run)
            }
        } else {
            append(text.substring(i, end))
        }
        i = end
    }
}
