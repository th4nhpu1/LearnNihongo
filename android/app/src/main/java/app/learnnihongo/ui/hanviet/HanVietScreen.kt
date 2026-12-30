package app.learnnihongo.ui.hanviet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.hanviet.KanjiEntry
import app.learnnihongo.core.hanviet.PatternExample
import app.learnnihongo.core.hanviet.PatternSummary
import app.learnnihongo.core.hanviet.SearchResult
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.hanviet.WordEntry
import app.learnnihongo.core.hanviet.WordFamily
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.MessageCard
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SegmentedControl
import app.learnnihongo.ui.components.VietnameseLocale
import app.learnnihongo.ui.components.cardShadow
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.japaneseText
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

class HanVietActions(
    val onQuery: (String) -> Unit = {},
    val onTab: (HanVietTab) -> Unit = {},
    val onPattern: (SoundPattern) -> Unit = {},
    val onGuess: () -> Unit = {},
    val onReveal: (String) -> Unit = {},
    /** Opens S06 for a word or kanji: lesson id, item id. */
    val onOpen: (String, String) -> Unit = { _, _ -> },
)

private val Ground = Palette.GroundHanViet

/** The pale row the design puts an example on. */
private val RowGround = androidx.compose.ui.graphics.Color(0xFFFFF0EC)

/** The heading, the search field and the tabs. */
private const val ITEMS_ABOVE_PATTERNS = 3

private fun upper(text: String) = text.uppercase(VietnameseLocale)

/**
 * S11 (UC10). [bottomBar] is the tab bar when S11 is a tab; [onBack] the way out when it was opened from
 * another screen.
 */
@Composable
fun HanVietScreen(
    ui: HanVietUi,
    actions: HanVietActions,
    onBack: (() -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    showFirst: SoundPattern? = null,
) {
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val list = rememberLazyListState()
    // A new search starts at the top; coming back from S06 keeps the place.
    var shown by rememberSaveable { mutableStateOf(ui.query to ui.tab.name) }
    LaunchedEffect(ui.query, ui.tab) {
        if (shown != ui.query to ui.tab.name) {
            shown = ui.query to ui.tab.name
            list.scrollToItem(0)
        }
    }
    // A link to a pattern further down brings it into view, once.
    var brought by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!brought && showFirst != null && showFirst.ordinal > 0) list.scrollToItem(ITEMS_ABOVE_PATTERNS + showFirst.ordinal)
        brought = true
    }
    val footer = ui.query.isBlank() && ui.tab == HanVietTab.PATTERNS && !typing
    val tabs = bottomBar.takeUnless { typing }
    Column(
        Modifier
            .fillMaxSize()
            .background(Ground)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .imePadding(),
    ) {
        // Pinned: a link may open the list further down, and the way out must stay in sight.
        if (onBack != null) {
            RoundIconButton(AppIcon.BACK, "Quay lại", onBack, Modifier.padding(start = 20.dp, top = 12.dp))
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("content"),
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "head") { Header() }
            item(key = "search") { SearchField(ui.query, actions.onQuery) }
            if (ui.query.isNotBlank()) {
                ui.result?.let { results(it, actions) }
            } else {
                item(key = "tabs") {
                    SegmentedControl(
                        HanVietTab.entries.map { it.label },
                        ui.tab.ordinal,
                        { actions.onTab(HanVietTab.entries[it]) },
                    )
                }
                when (ui.tab) {
                    HanVietTab.PATTERNS -> items(ui.patterns, key = { "p-${it.pattern.name}" }) { PatternCard(it, ui, actions) }
                    HanVietTab.FAMILIES -> families(ui.families, actions)
                    HanVietTab.FALSE_FRIENDS -> falseFriends(ui.falseFriends, actions)
                }
            }
        }
        // Without a tab bar below, the list or the footer must keep clear of the system bar.
        val bottom = if (tabs == null) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) else Modifier
        if (footer) {
            FooterBar(Ground, bottomInset = tabs == null) {
                AppButton(if (ui.guessing) "Hiện âm On" else "Thử đoán", actions.onGuess, Modifier.fillMaxWidth())
            }
        } else {
            Box(bottom)
        }
        tabs?.invoke()
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Hán Việt", style = Type.headline.copy(fontSize = 32.sp), modifier = Modifier.semantics { heading() })
        Text("Đoán âm On từ âm Hán Việt. Đây là xu hướng, có ngoại lệ.", style = Type.small)
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    // The field keeps its own text so that typing never waits for the search.
    var text by rememberSaveable { mutableStateOf(query) }
    val focus = LocalFocusManager.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(Shapes.pill)
            .background(Palette.White)
            .border(3.dp, Palette.Ink, Shapes.pill)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = text,
            onValueChange = {
                text = it
                onQuery(it)
            },
            modifier = Modifier.weight(1f).padding(vertical = 10.dp).semantics { contentDescription = "Tìm" },
            textStyle = Type.choice.copy(color = Palette.Ink),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text("Hán Việt, chữ, kana, nghĩa", style = Type.body, color = Palette.Ink2)
                    field()
                }
            },
        )
        if (text.isNotEmpty()) {
            RoundIconButton(AppIcon.CROSS, "Xoá ô tìm", { text = ""; onQuery("") }, raised = false)
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .cardShadow(Shapes.medium, 6.dp)
            .clip(Shapes.medium)
            .background(Palette.White)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** A yellow boxed marker, on the ending and on the kana it tends to give. */
@Composable
private fun Marker(text: String, modifier: Modifier = Modifier, style: androidx.compose.ui.text.TextStyle) {
    Box(
        modifier
            .clip(Shapes.small.copy(androidx.compose.foundation.shape.CornerSize(8.dp)))
            .background(Palette.Warning)
            .border(2.dp, Palette.Ink, Shapes.small.copy(androidx.compose.foundation.shape.CornerSize(8.dp)))
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = style, softWrap = false) }
}

private fun note(pattern: SoundPattern) = when (pattern) {
    SoundPattern.N_M -> "Thường kết thúc bằng ん."
    SoundPattern.C_CH -> "Thường thêm く hoặc き."
    SoundPattern.T -> "Thường thêm つ hoặc ち."
    SoundPattern.NG_NH -> "Thường là âm dài."
}

private fun counted(pattern: SoundPattern): String {
    val ends = pattern.endings.joinToString(", ") { "-$it" }
    val fits = when (pattern) {
        SoundPattern.NG_NH -> "là âm dài (う hoặc い)"
        else -> "kết thúc bằng ${pattern.kana.joinToString(" hoặc ")}"
    }
    return "Đếm trên chữ Hán thường dụng có âm Hán Việt tận cùng $ends. Chữ đúng khi có ít nhất một âm On $fits."
}

@Composable
private fun PatternCard(summary: PatternSummary, ui: HanVietUi, actions: HanVietActions) {
    val pattern = summary.pattern
    val open = ui.open == pattern
    Card(if (open) Modifier.border(4.dp, Palette.Ink, Shapes.medium) else Modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .pressable(radius = 14.dp) { actions.onPattern(pattern) }
                .semantics(mergeDescendants = true) { stateDescription = if (open) "Đang mở" else "Đang đóng" }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.widthIn(min = 96.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                pattern.endings.forEach { Marker("-$it", style = Type.title) }
            }
            Icon(AppIcon.NEXT, size = 22.dp, width = 3f)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                pattern.kana.forEach {
                    Box(
                        Modifier.size(40.dp).clip(Shapes.pill).background(Palette.Warning).border(2.dp, Palette.Ink, Shapes.pill),
                        contentAlignment = Alignment.Center,
                    ) { Text(japaneseText(it), style = Type.japaneseSentence) }
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Icon(AppIcon.DOWN, Modifier.rotate(if (open) 180f else 0f), width = 2.6f)
            }
        }
        if (!open) return@Card
        Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(japaneseInline(note(pattern)), style = Type.smallStrong)
            Text(
                "${summary.supporting} chữ đúng, ${summary.against} chữ ngoại lệ",
                style = Type.buttonCompact,
            )
            Text(japaneseInline(counted(pattern)), style = Type.caption, color = Palette.Ink2)
        }
        summary.examples.forEach { Example(it, ui, actions) }
        Text(
            "Ngoại lệ",
            style = Type.smallStrong,
            modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() },
        )
        if (summary.exceptions.isEmpty()) {
            Text("Chưa thấy ngoại lệ trong dữ liệu.", Modifier.padding(horizontal = 6.dp), style = Type.small)
        }
        summary.exceptions.forEach { Example(it, ui, actions) }
        Text("Âm Kun không đoán được theo cách này.", Modifier.padding(horizontal = 6.dp), style = Type.caption)
    }
}

/** One kanji: its Hán Việt with the ending boxed, then the on reading, face down while guessing. */
@Composable
private fun Example(example: PatternExample, ui: HanVietUi, actions: HanVietActions) {
    val hidden = ui.guessing && example.char !in ui.seen
    // With large text the reading goes under the Hán Việt, so that neither is cut off.
    val stacked = LocalDensity.current.fontScale > 1.15f
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(
                if (hidden) {
                    Modifier.pressable(radius = 14.dp, onClickLabel = "Xem âm On") { actions.onReveal(example.char) }
                } else {
                    Modifier
                },
            )
            .clip(Shapes.small)
            .background(RowGround)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.widthIn(min = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(japaneseText(example.char), style = Type.japaneseSentence.copy(fontSize = if (stacked) 28.sp else 34.sp))
            if (!example.taught) Text("chưa học", style = Type.caption.copy(fontSize = 11.sp), softWrap = false)
        }
        if (stacked) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HanVietEnd(example)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(AppIcon.NEXT, size = 20.dp, width = 3f)
                    OnFace(example, hidden, Modifier.weight(1f))
                }
            }
        } else {
            Box(Modifier.weight(1f)) { HanVietEnd(example) }
            Icon(AppIcon.NEXT, size = 20.dp, width = 3f)
            OnFace(example, hidden, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HanVietEnd(example: PatternExample) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(upper(example.hanVietHead), style = Type.title, softWrap = false)
        Marker(upper(example.hanVietEnding), Modifier.padding(start = 2.dp), Type.title)
    }
}

@Composable
private fun OnFace(example: PatternExample, hidden: Boolean, modifier: Modifier) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(Shapes.small)
            .background(if (hidden) Palette.Wrong else Palette.White)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (hidden) {
            Text("Chạm để xem", style = Type.buttonCompact, color = Palette.White, textAlign = TextAlign.Center)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(japaneseText(example.onHead), style = Type.japaneseSentence, softWrap = false)
                if (example.onEnding.isNotEmpty()) {
                    Marker(example.onEnding, Modifier.padding(start = 3.dp), Type.japaneseSentence)
                }
            }
        }
    }
}

private fun LazyListScope.families(families: List<WordFamily>, actions: HanVietActions) {
    if (families.isEmpty()) {
        item(key = "no-family") { MessageCard("Chưa có chữ Hán nào dùng trong hai từ trở lên.") }
    } else {
        item(key = "family-note") { Text("Các từ trong bài cùng viết bằng một chữ Hán.", style = Type.small) }
        items(families, key = { "f-${it.kanji.char}" }) { Family(it, actions) }
    }
}

private fun LazyListScope.falseFriends(words: List<WordEntry>, actions: HanVietActions) {
    if (words.isEmpty()) {
        item(key = "no-false") { MessageCard("Chưa có từ dễ nhầm trong các bài.") }
    } else {
        item(key = "false-note") { Text("Âm Hán Việt gợi nghĩa khác với nghĩa tiếng Nhật.", style = Type.small) }
        items(words, key = { "x-${it.id}" }) { FalseFriendCard(it, actions) }
    }
}

private fun LazyListScope.results(result: SearchResult, actions: HanVietActions) {
    if (result.isEmpty) {
        item(key = "none") { MessageCard("Không tìm thấy. Thử âm Hán Việt, chữ Hán, kana hoặc nghĩa tiếng Việt.") }
        return
    }
    fun title(key: String, text: String) = item(key = key) {
        Text(text, style = Type.title, modifier = Modifier.semantics { heading() })
    }
    if (result.kanji.isNotEmpty()) {
        title("t-kanji", "Chữ Hán trong bài")
        items(result.kanji, key = { "k-${it.char}" }) { Card { KanjiRow(it, actions) } }
    }
    if (result.words.isNotEmpty()) {
        title("t-words", "Từ trong bài")
        items(result.words, key = { "w-${it.id}" }) { Card { WordRow(it, actions) } }
    }
    // A family whose words are all listed above would only repeat them.
    val families = result.families.filterNot { family -> result.words.containsAll(family.words) }
    if (families.isNotEmpty()) {
        title("t-families", "Họ từ")
        items(families, key = { "f-${it.kanji.char}" }) { Family(it, actions) }
    }
    if (result.otherCount > 0) {
        title("t-others", "Chữ chưa học (${result.otherCount})")
        items(result.others, key = { "o-${it.char}" }) { Card { KanjiRow(it, actions) } }
        if (result.otherCount > result.others.size) {
            item(key = "more") {
                Text("Đang hiện ${result.others.size}/${result.otherCount} chữ. Gõ thêm để thu hẹp.", style = Type.small)
            }
        }
    }
}

private fun Modifier.opens(lessonId: String?, id: String?, actions: HanVietActions): Modifier =
    if (lessonId == null || id == null) {
        this
    } else {
        pressable(radius = 14.dp, onClickLabel = "Xem chi tiết") { actions.onOpen(lessonId, id) }
    }

@Composable
private fun WordRow(word: WordEntry, actions: HanVietActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .opens(word.lessonId, word.id, actions)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(japaneseText(word.text), style = Type.japaneseSentence)
            if (word.kana != word.text) Text(japaneseText(word.kana), style = Type.furigana, color = Palette.Furigana)
            word.hanViet?.let {
                // A single kanji has nothing to be read character by character.
                val plain = word.wholeWord || word.text.length == 1
                Text(if (plain) upper(it) else "Từng chữ: ${upper(it)}", style = Type.hanViet)
            }
            Text(word.meaning, style = Type.body)
            Text(
                if (word.falseFriend != null) "Bài ${word.lesson} · Dễ nhầm" else "Bài ${word.lesson}",
                style = Type.caption,
                color = Palette.Ink2,
            )
        }
        Icon(AppIcon.NEXT, size = 20.dp)
    }
}

@Composable
private fun KanjiRow(kanji: KanjiEntry, actions: HanVietActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .opens(kanji.lessonId, kanji.id, actions)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(japaneseText(kanji.char), style = Type.japaneseSentence.copy(fontSize = 40.sp))
        Column(Modifier.weight(1f)) {
            if (kanji.hanViet.isNotEmpty()) Text(kanji.hanViet.joinToString(", ") { upper(it) }, style = Type.smallStrong)
            kanji.meaning?.let { Text(it, style = Type.body) }
            if (kanji.on.isNotEmpty()) Text(japaneseInline("On: ${kanji.on.joinToString("、")}"), style = Type.small)
            if (kanji.kun.isNotEmpty()) Text(japaneseInline("Kun: ${kanji.kun.joinToString("、")}"), style = Type.small)
            if (!kanji.taught) Text("Chưa học", style = Type.caption, color = Palette.Ink2)
        }
        if (kanji.taught) Icon(AppIcon.NEXT, size = 20.dp)
    }
}

@Composable
private fun Family(family: WordFamily, actions: HanVietActions) {
    Card {
        Box(Modifier.clip(Shapes.small).background(RowGround)) { KanjiRow(family.kanji, actions) }
        family.words.forEach { WordRow(it, actions) }
    }
}

@Composable
private fun FalseFriendCard(word: WordEntry, actions: HanVietActions) {
    val trap = word.falseFriend ?: return
    Card {
        WordRow(word, actions)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Shapes.small)
                .background(RowGround)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Dễ hiểu nhầm là", style = Type.smallStrong, color = Palette.Wrong)
            Text(japaneseInline(trap.assumed), style = Type.small)
            Text("Nghĩa trong tiếng Nhật", style = Type.smallStrong, color = Palette.Correct)
            Text(japaneseInline(trap.actual), style = Type.small)
        }
    }
}
