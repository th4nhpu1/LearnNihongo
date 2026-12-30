package app.learnnihongo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.learnnihongo.core.content.CharUnit
import app.learnnihongo.ui.theme.CardSize
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Skill
import app.learnnihongo.ui.theme.Type

/** The skill's kana in a filled circle. Decorative: the skill's name says the same thing. */
@Composable
fun KanaBadge(skill: Skill, size: Dp, modifier: Modifier = Modifier) {
    val fontSize = with(LocalDensity.current) { (size * 0.56f).toSp() }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(skill.badge)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(skill.kana, color = Palette.White, style = Type.japaneseSentence.copy(fontSize = fontSize, lineHeight = fontSize))
    }
}

/**
 * A white card with the skill's thick border. With [showKana] the circle sits 8dp from the inner top right
 * corner; content that reaches that corner must leave [kanaSpace] free.
 */
@Composable
fun KarutaCard(
    skill: Skill,
    modifier: Modifier = Modifier,
    size: CardSize = CardSize.SMALL,
    showKana: Boolean = true,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    kanaSize: Dp = size.kana,
    edge: Color = skill.edge,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    verticalArrangement: Arrangement.Vertical = Arrangement.Center,
    padding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(size.padH, size.padV),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(size.radius)
    Box(
        modifier
            .then(
                if (onClick != null) {
                    Modifier.pressable(radius = size.radius, onClickLabel = onClickLabel, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .cardShadow(shape)
            .clip(shape)
            .background(Palette.White)
            .border(size.border, edge, shape),
        propagateMinConstraints = true,
    ) {
        Column(
            Modifier
                .padding(size.border)
                .padding(padding),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = verticalArrangement,
            content = content,
        )
        if (showKana) {
            Box(Modifier.matchParentSize().padding(size.border + 8.dp)) {
                KanaBadge(skill, kanaSize, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

/** Width to keep free at the top right of a card with a kana circle, beyond the card's own padding. */
fun kanaSpace(kanaSize: Dp, padH: Dp): Dp = (kanaSize + 8.dp + 4.dp - padH).coerceAtLeast(0.dp)

/** A word on a card: each character with its own Hán Việt under it. */
@Composable
fun HanVietWord(
    chars: List<CharUnit>,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = Type.japaneseHero.fontSize,
    labelStyle: androidx.compose.ui.text.TextStyle = Type.hanVietHero,
) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Top) {
        chars.forEach { unit ->
            Column(Modifier.padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(unit.char, style = Type.japaneseHero.copy(fontSize = fontSize), softWrap = false)
                unit.hv?.let {
                    Text(
                        it.uppercase(VietnameseLocale),
                        style = labelStyle,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 1.dp),
                    )
                }
            }
        }
    }
}

val VietnameseLocale: java.util.Locale = java.util.Locale.forLanguageTag("vi")

/** The mint flap with a curved top edge that covers the bottom of a hidden card. */
@Composable
fun CardFold(label: String, edge: Color, modifier: Modifier = Modifier) {
    val top = androidx.compose.foundation.shape.CornerSize(50)
    val bottom = androidx.compose.foundation.shape.CornerSize(10.dp)
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.MintFold)
            .border(4.dp, edge, shape)
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Type.smallStrong, color = Palette.DeepGreen)
    }
}
