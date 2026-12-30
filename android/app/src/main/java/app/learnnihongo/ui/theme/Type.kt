@file:OptIn(ExperimentalTextApi::class)

package app.learnnihongo.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.learnnihongo.R

/** Headings and buttons. One variable file, so every weight has the same Vietnamese glyphs. */
val Baloo = FontFamily(
    Font(R.font.baloo2_variable, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.baloo2_variable, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

val BeVietnam = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

/** Japanese. Only one weight exists; always ask for SemiBold so nothing is faked. */
val Klee = FontFamily(Font(R.font.klee_one_semibold, FontWeight.SemiBold))

private val JapaneseLocale = LocaleList("ja")

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Float,
    lineHeight: Float,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    fontFeatureSettings = "tnum",
    color = androidx.compose.ui.graphics.Color.Unspecified,
)

/** Type roles from DESIGN.md. CSS px are read as sp. */
object Type {
    val display = style(Baloo, FontWeight.ExtraBold, 38f, 1.15f)
    val headline = style(Baloo, FontWeight.ExtraBold, 30f, 1.25f)
    val title = style(Baloo, FontWeight.Bold, 19f, 1.3f)
    val button = style(Baloo, FontWeight.ExtraBold, 19f, 1.2f)
    val buttonCompact = style(Baloo, FontWeight.ExtraBold, 16f, 1.2f)
    val body = style(BeVietnam, FontWeight.Medium, 15f, 1.45f)
    val bodyStrong = style(BeVietnam, FontWeight.Bold, 15f, 1.45f)
    val choice = style(BeVietnam, FontWeight.SemiBold, 16f, 1.4f)
    val small = style(BeVietnam, FontWeight.Medium, 13f, 1.45f)
    val smallStrong = style(BeVietnam, FontWeight.Bold, 13f, 1.4f)
    val caption = style(BeVietnam, FontWeight.Medium, 12f, 1.4f)
    val nav = style(BeVietnam, FontWeight.Medium, 11.5f, 1.3f)
    val navActive = style(BeVietnam, FontWeight.Bold, 11.5f, 1.3f)
    val hanViet = style(BeVietnam, FontWeight.Bold, 12f, 1.33f)
    val hanVietSmall = style(BeVietnam, FontWeight.Bold, 11f, 1.3f)
    val hanVietHero = style(Baloo, FontWeight.ExtraBold, 19f, 1.4f).copy(letterSpacing = 0.02.em)
    val japaneseSentence = style(Klee, FontWeight.SemiBold, 22f, 1.4f).copy(localeList = JapaneseLocale)
    val japaneseHero = style(Klee, FontWeight.SemiBold, 88f, 1.2f).copy(localeList = JapaneseLocale)
    val furigana = style(Klee, FontWeight.SemiBold, 12f, 1.17f).copy(localeList = JapaneseLocale)
}
