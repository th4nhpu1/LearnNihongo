package app.learnnihongo.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.core.hanviet.SoundPattern
import app.learnnihongo.core.srs.ItemKind
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.AudioState
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.JapaneseSentence
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.RoundIconButton
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.VoiceNotice
import app.learnnihongo.ui.components.WarningNotice
import app.learnnihongo.ui.components.WordFace
import app.learnnihongo.ui.components.VietnameseLocale
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.japaneseText
import app.learnnihongo.ui.components.kanaSpace
import app.learnnihongo.ui.components.pressable
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

data class DetailActions(
    val onClose: () -> Unit = {},
    val onAdd: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlayExample: () -> Unit = {},
    val onWrite: (String) -> Unit = {},
    val onOpen: (String) -> Unit = {},
    val onSetup: () -> Unit = {},
    val onPattern: (SoundPattern) -> Unit = {},
)

/** S06: one word or kanji (UC04). [tracing] is the box to trace a kanji in, for one that has stroke data. */
@Composable
fun DetailScreen(state: DetailState, actions: DetailActions, tracing: @Composable (char: String) -> Unit = {}) {
    val detail = state.detail
    val skill = if (detail?.kind == ItemKind.KANJI) Skill.KANJI else Skill.VOCAB
    StudyScaffold(
        ground = Skill.VOCAB.tint,
        top = { TopBar(actions.onClose, leaveIcon = AppIcon.BACK, leaveLabel = "Quay lại") },
        footer = {
            if (detail == null) {
                AppButton("Quay lại", actions.onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            } else {
                Footer(state, detail, actions)
            }
        },
    ) {
        if (detail == null) {
            WarningNotice("Không tìm thấy mục này trong nội dung bài học.")
            return@StudyScaffold
        }
        Hero(detail, skill)
        if (detail.kind == ItemKind.KANJI) detail.kanji.firstOrNull { it.writable }?.let { tracing(it.char) }
        VoiceNotice(state.audio, actions.onSetup)
        AddButton(state.added, actions.onAdd)
        detail.falseFriend?.let {
            WarningNotice("Dễ nhầm: ${detail.text} nghĩa là ${it.actual}. Không phải ${it.assumed}.")
        }
        if (detail.specialReading) Box { Text("Cách đọc đặc biệt, không suy ra từ cách đọc của từng chữ Hán.") }
        detail.note?.let { Box { Text(japaneseInline(it)) } }
        if (detail.kind == ItemKind.KANJI) {
            KanjiFacts(detail.kanji.first())
            if (detail.words.isNotEmpty()) Words(detail.words, actions.onOpen)
        } else if (detail.kanji.isNotEmpty()) {
            Text("Từng chữ Hán", style = Type.title, modifier = Modifier.semantics { heading() })
            if (detail.hanVietByCharacterOnly) {
                Text("Âm Hán Việt của từng chữ chỉ để gợi nhớ, không ghép thành một từ tiếng Việt.", style = Type.small)
            }
            // One below the other once there is no room for two readable columns.
            val perRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) 1 else 2
            detail.kanji.chunked(perRow).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { kanji ->
                        KanjiCard(
                            kanji,
                            // A single kanji is written from the footer.
                            writeHere = kanji.writable && detail.kanji.size > 1,
                            actions,
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (row.size < perRow) Spacer(Modifier.weight(1f))
                }
            }
        }
        val sounds = soundHints(detail)
        if (sounds.isNotEmpty()) Sounds(sounds, actions.onPattern)
        state.example?.let { Example(state, it, actions.onPlayExample) }
    }
}

@Composable
private fun Footer(state: DetailState, detail: Detail, actions: DetailActions) {
    val audio = state.audio.state(DetailViewModel.WORD)
    // A kanji's own page has the box to trace it in.
    val write = detail.kanji.singleOrNull()?.takeIf { it.writable && detail.kind != ItemKind.KANJI }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppButton(
            if (audio == AudioState.PLAYING) "Đang phát" else "Nghe",
            actions.onPlay,
            if (write == null) Modifier.fillMaxWidth() else Modifier,
            kind = ButtonKind.SECONDARY,
            enabled = audio != AudioState.UNAVAILABLE,
            icon = if (audio == AudioState.PLAYING) AppIcon.STOP else AppIcon.SOUND,
        )
        if (write != null) AppButton("Tập viết", { actions.onWrite(write.char) }, Modifier.weight(1f))
    }
}

@Composable
private fun Hero(detail: Detail, skill: Skill) {
    KarutaCard(
        skill,
        Modifier.fillMaxWidth(),
        size = CardSize.HERO,
        padding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
    ) {
        val clear = kanaSpace(CardSize.HERO.kana, 12.dp)
        detail.reading?.let {
            Text(
                japaneseText(it),
                style = Type.japaneseSentence.copy(fontSize = 20.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = clear),
            )
        }
        val size = when (detail.text.length) {
            1 -> 92.sp
            2 -> 72.sp
            3 -> 56.sp
            4, 5 -> 40.sp
            else -> 30.sp
        }
        WordFace(
            detail.chars,
            size,
            // Without a line above it, the word itself must stay clear of the kana circle: a short one
            // between margins, a long one below it.
            when {
                detail.reading != null -> Modifier
                detail.text.length > 3 -> Modifier.padding(top = CardSize.HERO.kana)
                else -> Modifier.padding(horizontal = clear)
            },
            labelStyle = Type.hanVietHero,
        )
        Text(
            detail.meaning,
            style = Type.headline.copy(fontSize = 24.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp).semantics { heading() },
        )
        detail.hanViet?.let {
            Text("Hán Việt: ${it.lowercase(VietnameseLocale)}", style = Type.bodyStrong, textAlign = TextAlign.Center)
        }
        detail.grammar?.let { Text(japaneseInline(it), style = Type.small, textAlign = TextAlign.Center) }
        detail.lessons.forEach { Text(it, style = Type.small, color = Palette.Ink2, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun AddButton(added: Boolean, onAdd: () -> Unit) {
    if (!added) {
        AppButton("Thêm vào thẻ ôn", onAdd, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY, icon = AppIcon.PLUS)
    } else {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(Shapes.pill)
                .background(Palette.DeepGreen)
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.CHECK, size = 22.dp, tint = Palette.White, width = 3.2f)
            Text("Đã thêm vào thẻ ôn", style = Type.button, color = Palette.White, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Box(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(Shapes.row).background(Palette.White).padding(14.dp)) { content() }
}

@Composable
private fun Readings(label: String, readings: List<String>) {
    if (readings.isEmpty()) return
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = Type.caption, color = Skill.KANJI.text)
        Text(japaneseText(readings.joinToString("、")), style = Type.japaneseSentence.copy(fontSize = 17.sp))
    }
}

@Composable
private fun KanjiCard(kanji: KanjiInfo, writeHere: Boolean, actions: DetailActions, modifier: Modifier) {
    KarutaCard(
        Skill.KANJI,
        modifier,
        kanaSize = 28.dp,
        verticalArrangement = Arrangement.Top,
        onClick = kanji.id?.let { id -> { actions.onOpen(id) } },
        onClickLabel = "Xem chi tiết chữ ${kanji.char}",
    ) {
        WordFace(listOf(CharUnit(kanji.char, kanji.hanViet.firstOrNull())), 48.sp)
        Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            kanji.meaning?.let { Text(it, style = Type.smallStrong) }
            Readings("Âm On", kanji.on)
            Readings("Âm Kun", kanji.kun)
        }
        if (writeHere) {
            Spacer(Modifier.weight(1f))
            AppButton(
                "Tập viết",
                { actions.onWrite(kanji.char) },
                Modifier.fillMaxWidth().padding(top = 8.dp),
                kind = ButtonKind.SECONDARY,
            )
        }
    }
}

@Composable
private fun KanjiFacts(kanji: KanjiInfo) {
    Box {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (kanji.hanViet.size > 1) Text("Âm Hán Việt khác: ${kanji.hanViet.drop(1).joinToString(", ")}")
            Readings("Âm On", kanji.on)
            Readings("Âm Kun", kanji.kun)
            if (kanji.strokes > 0) Text("${kanji.strokes} nét", style = Type.small)
        }
    }
}

@Composable
private fun Words(words: List<WordRow>, onOpen: (String) -> Unit) {
    Text("Từ có chữ này", style = Type.title, modifier = Modifier.semantics { heading() })
    words.forEach { word ->
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .pressable(radius = 16.dp, onClickLabel = "Xem chi tiết") { onOpen(word.id) }
                .clip(Shapes.row)
                .background(Palette.White)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(japaneseText("${word.text}（${word.kana}）"), style = Type.japaneseSentence.copy(fontSize = 18.sp))
                Text(word.meaning, style = Type.small)
            }
            Icon(AppIcon.NEXT, Modifier.width(20.dp), size = 20.dp)
        }
    }
}

@Composable
private fun Sounds(hints: List<SoundHint>, onPattern: (SoundPattern) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Shapes.hero).background(Palette.GroundHanViet).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Quy luật âm", style = Type.title, modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() })
        hints.forEach { hint ->
            val gives = if (hint.pattern == SoundPattern.NG_NH) "âm dài" else hint.pattern.split(hint.on)!!.second
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .pressable(radius = 16.dp, onClickLabel = "Xem quy tắc") { onPattern(hint.pattern) }
                    .clip(Shapes.row)
                    .background(Palette.White)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(japaneseInline("Đuôi -${hint.ending} thường thành $gives"), Modifier.weight(1f), style = Type.small)
                Text(japaneseText(hint.on), style = Type.japaneseSentence.copy(fontSize = 16.sp))
                Icon(AppIcon.NEXT, size = 20.dp)
            }
        }
    }
}

@Composable
private fun Example(state: DetailState, example: app.learnnihongo.ui.grammar.Example, onPlay: () -> Unit) {
    Text("Ví dụ", style = Type.title, modifier = Modifier.semantics { heading() })
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            JapaneseSentence(example.words, alwaysFurigana = state.alwaysFurigana)
            Text(example.meaning)
        }
        val audio = state.audio.state(DetailViewModel.EXAMPLE)
        RoundIconButton(
            if (audio == AudioState.PLAYING) AppIcon.STOP else AppIcon.SOUND,
            if (audio == AudioState.PLAYING) "Đang phát" else "Nghe câu: ${example.meaning}",
            onPlay,
            enabled = audio != AudioState.UNAVAILABLE,
        )
    }
}
