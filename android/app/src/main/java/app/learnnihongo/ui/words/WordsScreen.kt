package app.learnnihongo.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioButton
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.SwitchRow
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.VoiceNotice
import app.learnnihongo.ui.components.WordFace
import app.learnnihongo.ui.components.pips
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

data class WordsActions(
    val onClose: () -> Unit = {},
    val onTab: (Boolean) -> Unit = {},
    val onAllReadings: (Boolean) -> Unit = {},
    val onReveal: (String) -> Unit = {},
    val onOpen: (String) -> Unit = {},
    val onPlay: (WordCard) -> Unit = {},
    val onMark: () -> Unit = {},
    val onScrolled: (Int) -> Unit = {},
    val onSetup: () -> Unit = {},
)

/** S15: the lesson's words or kanji as a grid of karuta cards. */
@Composable
fun WordsScreen(state: WordsState, actions: WordsActions) {
    val skill = if (state.kanjiTab) Skill.KANJI else Skill.VOCAB
    Column(Modifier.fillMaxSize().background(skill.tint)) {
        TopBar(actions.onClose, count = "${state.done}/${state.total}") {
            PipRow(pips(state.done, state.total), "Đã xong ${state.done} trên ${state.total} phần")
        }
        // Each tab keeps its own place; after rotation or process death the list comes back to it.
        val list = rememberSaveable(state.kanjiTab, saver = LazyListState.Saver) { LazyListState(state.startAt) }
        LaunchedEffect(list) {
            snapshotFlow { list.firstVisibleItemIndex to list.isScrollInProgress }
                .collect { (index, moving) -> if (!moving) actions.onScrolled(index) }
        }
        val large = LocalDensity.current.fontScale > 1.15f
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("content"),
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("Danh sách từ", style = Type.headline, modifier = Modifier.semantics { heading() })
                    Text(state.lessonLine, style = Type.small)
                }
            }
            if (state.kanji.isNotEmpty()) item { Tabs(state, actions.onTab) }
            item {
                Box(Modifier.clip(Shapes.row).background(Palette.White).padding(start = 16.dp, end = 12.dp)) {
                    SwitchRow("Hiện cách đọc", state.allReadings, actions.onAllReadings)
                }
            }
            if (state.audio.unavailable) item { VoiceNotice(state.audio, actions.onSetup) }
            if (!state.allReadings) {
                val detail = if (state.kanjiTab) "xem chi tiết và tô chữ" else "xem chi tiết"
                item { Text("Chạm vào chữ để hiện cách đọc, chạm vào nghĩa để $detail.", style = Type.small) }
            }
            items(rows(state.cards, large), key = { it.first().id }) { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { card ->
                        Tile(state, card, skill, actions, Modifier.weight(1f).fillMaxHeight())
                    }
                    if (row.size == 1 && !row[0].takesRow(large)) Spacer(Modifier.weight(1f))
                }
            }
        }
        FooterBar(skill.tint) {
            if (state.learned) {
                Learned(skill, state.justMarked)
                AppButton("Về bài học", actions.onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            } else {
                Text(
                    "Các thẻ này vào lịch ôn từ ngày mai.",
                    Modifier.fillMaxWidth(),
                    style = Type.small,
                    textAlign = TextAlign.Center,
                )
                AppButton("Đánh dấu đã học", actions.onMark, Modifier.fillMaxWidth())
            }
        }
    }
}

/** With large text a long meaning needs the whole width too. */
private fun WordCard.takesRow(large: Boolean) = wide || (large && meaning.length > 12)

/** Two cards to a row; a long word takes a row of its own. */
private fun rows(cards: List<WordCard>, large: Boolean): List<List<WordCard>> {
    val out = mutableListOf<MutableList<WordCard>>()
    cards.forEach { card ->
        val last = out.lastOrNull()
        val joins = !card.takesRow(large) && last != null && last.size == 1 && !last[0].takesRow(large)
        if (joins) last!! += card else out += mutableListOf(card)
    }
    return out
}

@Composable
private fun Tabs(state: WordsState, onTab: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(Shapes.pill)
            .background(Palette.White)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(Skill.VOCAB to state.vocabDone, Skill.KANJI to state.kanjiDone).forEach { (skill, done) ->
            val kanji = skill == Skill.KANJI
            val active = kanji == state.kanjiTab
            val content = if (active) Palette.White else Palette.Ink
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .clip(Shapes.pill)
                    .background(if (active) skill.text else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab, onClick = { onTab(kanji) })
                    .semantics { if (done) stateDescription = "Đã học" }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KanaBadge(skill, 28.dp)
                Text(skill.label, style = Type.buttonCompact, color = content, textAlign = TextAlign.Center)
                if (done) Icon(AppIcon.CHECK, size = 18.dp, tint = content, width = 3.2f)
            }
        }
    }
}

@Composable
private fun Tile(state: WordsState, card: WordCard, skill: Skill, actions: WordsActions, modifier: Modifier) {
    val shown = state.readingShown(card)
    KarutaCard(
        skill,
        modifier,
        size = CardSize.SMALL,
        kanaSize = 28.dp,
        padding = PaddingValues(0.dp),
        verticalArrangement = Arrangement.Top,
        onClick = { actions.onOpen(card.id) },
        onClickLabel = "Xem chi tiết",
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                // Clear of the kana circle.
                .padding(start = 4.dp, end = 4.dp, top = if (card.chars.size > 1) 26.dp else 8.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                Modifier
                    .widthIn(min = 64.dp)
                    .then(
                        if (card.hasReading) {
                            Modifier.pressable(
                                radius = 10.dp,
                                onClickLabel = if (shown) "Ẩn cách đọc" else "Hiện cách đọc",
                            ) { actions.onReveal(card.id) }
                        } else {
                            Modifier
                        },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                card.reading?.let {
                    Text(
                        it,
                        style = Type.furigana.copy(fontSize = 13.sp),
                        color = Palette.Ink2,
                        // The room is kept, so showing it moves nothing.
                        modifier = if (shown) Modifier else Modifier.clearAndSetSemantics {}.then(Invisible),
                    )
                }
                val size = when {
                    state.kanjiTab -> 48.sp
                    card.text.length > 5 -> 24.sp
                    else -> 30.sp
                }
                WordFace(card.chars, size)
            }
            if (shown && (card.on.isNotEmpty() || card.kun.isNotEmpty())) {
                if (card.on.isNotEmpty()) OnKun("Âm On", card.on)
                if (card.kun.isNotEmpty()) OnKun("Âm Kun", card.kun)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, bottom = 4.dp).heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(card.meaning, Modifier.weight(1f), style = Type.smallStrong)
            val audio = state.audio.state(card.id)
            RoundIconButton(
                if (audio == AudioState.PLAYING) AppIcon.STOP else AppIcon.SOUND,
                if (audio == AudioState.PLAYING) "Đang phát" else "Nghe ${card.text}",
                { actions.onPlay(card) },
                ground = skill.tint,
                tint = skill.text,
                raised = false,
                enabled = audio != AudioState.UNAVAILABLE,
            )
        }
    }
}

private val Invisible = Modifier.alpha(0f)

@Composable
private fun OnKun(label: String, readings: List<String>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = Type.caption, color = Skill.KANJI.text)
        Text(readings.joinToString("、"), style = Type.furigana.copy(fontSize = 13.sp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Learned(skill: Skill, justMarked: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(Shapes.medium)
            .background(Palette.DeepGreen)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Cat(CatPose.HAPPY, Modifier.width(48.dp), hidden = true)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(AppIcon.CHECK, size = 22.dp, tint = Palette.White, width = 3.2f)
                Text("${skill.label} đã học", style = Type.title, color = Palette.White)
            }
            if (justMarked) Text("Các thẻ này vào lịch ôn từ ngày mai.", style = Type.small, color = Palette.White)
        }
    }
}
