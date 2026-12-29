package app.learnnihongo.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.learnnihongo.core.lesson.LessonPart
import app.learnnihongo.data.LessonOverview
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.Cat
import app.learnnihongo.ui.components.CatPose
import app.learnnihongo.ui.components.FooterBar
import app.learnnihongo.ui.components.Icon
import app.learnnihongo.ui.components.KanaBadge
import app.learnnihongo.ui.components.KarutaCard
import app.learnnihongo.ui.components.PipRow
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.components.kanaSpace
import app.learnnihongo.ui.skill
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Type

private val learnParts = listOf(LessonPart.VOCABULARY, LessonPart.GRAMMAR, LessonPart.KANJI)
private val practiceParts =
    listOf(LessonPart.EXERCISES, LessonPart.READING, LessonPart.LISTENING, LessonPart.SPEAKING, LessonPart.WRITING)

/** S04: the lesson's parts as karuta cards: done, next, not started. */
@Composable
fun LessonScreen(state: LessonState, onBack: () -> Unit, onPart: (LessonPart) -> Unit) {
    val overview = state.overview
    val lesson = overview.lesson
    val next = overview.next
    Column(Modifier.fillMaxSize().background(Palette.GroundPath)) {
        TopBar(onBack, leaveIcon = AppIcon.BACK, leaveLabel = "Quay lại lộ trình")
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Bài ${lesson.number}: ${lesson.title}",
                    style = Type.headline.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    (lesson.genki.map { "Genki $it" } + lesson.minna.map { "Minna $it" }).joinToString(", "),
                    style = Type.small,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PipRow(
                        overview.parts.map(overview::isDone),
                        "Đã xong ${overview.done} trên ${overview.total} phần",
                        colors = overview.parts.map { it.skill.edge },
                    )
                    Text("${overview.done}/${overview.total} phần", style = Type.buttonCompact.copy(fontSize = 15.sp))
                }
            }
            Group("Học bài")
            Parts(state, learnParts.filter { it in overview.parts }, next, onPart)
            Group("Luyện tập")
            Parts(state, practiceParts.filter { it in overview.parts }, next, onPart)
        }
        FooterBar(Palette.GroundPath) {
            if (next != null) {
                AppButton("Học tiếp: ${next.skill.label}", { onPart(next) }, Modifier.fillMaxWidth())
            } else {
                AppButton("Về lộ trình", onBack, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY)
            }
        }
    }
}

@Composable
private fun Group(title: String) {
    Text(title, style = Type.title, modifier = Modifier.padding(top = 6.dp).semantics { heading() })
}

/** The next part takes a full row as a hero card; the exercise is a wide row; the rest go two by two. */
@Composable
private fun Parts(state: LessonState, parts: List<LessonPart>, next: LessonPart?, onPart: (LessonPart) -> Unit) {
    val rows = mutableListOf<List<LessonPart>>()
    var pair = mutableListOf<LessonPart>()
    parts.forEach { part ->
        if (part == next || part == LessonPart.EXERCISES) {
            if (pair.isNotEmpty()) rows += pair
            pair = mutableListOf()
            rows += listOf(part)
        } else {
            pair += part
            if (pair.size == 2) {
                rows += pair
                pair = mutableListOf()
            }
        }
    }
    if (pair.isNotEmpty()) rows += pair

    rows.forEach { row ->
        val single = row.singleOrNull()
        when {
            single != null && single == next -> NextPart(state, single) { onPart(single) }
            single == LessonPart.EXERCISES -> WidePart(state, single) { onPart(single) }
            else -> Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { part ->
                    PartCard(state, part, Modifier.weight(1f).fillMaxHeight()) { onPart(part) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PartStatus(overview: LessonOverview, part: LessonPart) {
    val done = overview.isDone(part)
    Row(
        Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (done) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(Palette.DeepGreen), Alignment.Center) {
                Icon(AppIcon.CHECK, size = 16.dp, tint = Palette.White, width = 3.2f)
            }
        }
        Text(
            when {
                done -> "Đã xong"
                overview.isBegun(part) -> "Đang học"
                else -> "Chưa học"
            },
            style = Type.smallStrong,
            color = if (done) Palette.DeepGreen else Palette.Ink2,
        )
    }
}

@Composable
private fun PartCard(state: LessonState, part: LessonPart, modifier: Modifier, onClick: () -> Unit) {
    val skill = part.skill
    val size = if (state.overview.isDone(part)) CardSize.MEDIUM else CardSize.SMALL
    // Small enough that "Ngữ pháp" fits on one line on a 360dp phone.
    val kana = 30.dp
    val padH = 6.dp
    KarutaCard(
        skill,
        modifier.heightIn(min = 120.dp),
        size = size,
        kanaSize = kana,
        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = padH, vertical = size.padV),
        onClick = onClick,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top,
    ) {
        // Keeps the title, and the line under it, clear of the kana circle.
        Box(Modifier.heightIn(min = kana).padding(end = kanaSpace(kana, padH)), Alignment.CenterStart) {
            Text(skill.label, style = Type.title.copy(lineHeight = 24.sp))
        }
        Text(japaneseInline(state.descriptions.getValue(part)), style = Type.small, color = Palette.Ink2)
        Spacer(Modifier.weight(1f))
        PartStatus(state.overview, part)
    }
}

@Composable
private fun WidePart(state: LessonState, part: LessonPart, onClick: () -> Unit) {
    val skill = part.skill
    KarutaCard(skill, Modifier.fillMaxWidth(), showKana = false, onClick = onClick, horizontalAlignment = Alignment.Start) {
        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(skill.label, style = Type.title.copy(lineHeight = 24.sp))
                Text(state.descriptions.getValue(part), style = Type.small, color = Palette.Ink2)
                PartStatus(state.overview, part)
            }
            Spacer(Modifier.width(12.dp))
            KanaBadge(skill, 40.dp)
        }
    }
}

@Composable
private fun NextPart(state: LessonState, part: LessonPart, onClick: () -> Unit) {
    val skill = part.skill
    KarutaCard(
        skill,
        Modifier.fillMaxWidth().heightIn(min = 164.dp),
        size = CardSize.HERO,
        onClick = onClick,
        horizontalAlignment = Alignment.Start,
        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val long = skill.label.length > 8
                Text(skill.label, style = Type.headline.copy(fontSize = if (long) 24.sp else 34.sp))
                Text(japaneseInline(state.descriptions.getValue(part)), color = Palette.Ink2)
                Text("Tiếp theo", style = Type.button, color = skill.text, modifier = Modifier.padding(top = 8.dp))
            }
            // Beside the kana circle, not under it.
            Cat(CatPose.READ, Modifier.width(78.dp), hidden = true)
            Spacer(Modifier.width(40.dp))
        }
    }
}
