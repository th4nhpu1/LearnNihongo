package app.learnnihongo.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import app.learnnihongo.ui.components.AppButton
import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.ButtonKind
import app.learnnihongo.ui.components.StudyScaffold
import app.learnnihongo.ui.components.TopBar
import app.learnnihongo.ui.components.japaneseInline
import app.learnnihongo.ui.theme.Palette
import app.learnnihongo.ui.theme.Shapes
import app.learnnihongo.ui.theme.Type

private data class Source(val title: String, val text: List<String>, val links: List<Pair<String, String>> = emptyList())

// The wording of android/NOTICE.md, which the licences require the app to show.
private val sources = listOf(
    Source(
        "Nội dung bài học",
        listOf(
            "Bài học, câu ví dụ, bài tập, bài đọc, bài nghe và phần giải thích tiếng Việt là nội dung tự soạn cho " +
                "LearnNihongo, không sao chép từ Genki hay Minna no Nihongo. Nghĩa tiếng Việt của chữ Hán và việc " +
                "chọn cách đọc để dạy cũng do chúng tôi soạn. Phần dữ liệu lấy từ nguồn ngoài được ghi dưới đây.",
        ),
    ),
    Source(
        "Thứ tự nét chữ: KanjiVG",
        listOf(
            "Dữ liệu nét chữ lấy từ KanjiVG, bản quyền © 2009/2010/2011 Ulrich Apel, phát hành theo giấy phép " +
                "Creative Commons Attribution-Share Alike 3.0. Bản r20260714.",
            "Thay đổi: chỉ giữ dữ liệu đường nét (thuộc tính d) của các chữ trong bài, theo đúng thứ tự nét, ghi " +
                "thành strokes.json. Tệp này được chia sẻ theo cùng giấy phép CC BY-SA 3.0.",
        ),
        listOf(
            "Trang dự án" to "https://kanjivg.tagaini.net",
            "Mã nguồn" to "https://github.com/KanjiVG/kanjivg",
            "Giấy phép CC BY-SA 3.0" to "https://creativecommons.org/licenses/by-sa/3.0/",
        ),
    ),
    Source(
        "Số nét, cách đọc và âm Hán Việt: KANJIDIC2",
        listOf(
            "Ứng dụng này dùng tệp từ điển KANJIDIC2. Tệp này là tài sản của Electronic Dictionary Research and " +
                "Development Group (EDRDG) và được dùng theo giấy phép của EDRDG.",
            "This application uses the KANJIDIC2 dictionary file. This file is the property of the Electronic " +
                "Dictionary Research and Development Group, and is used in conformance with the Group's licence.",
            "Giấy phép: Creative Commons Attribution-ShareAlike 4.0. Phiên bản: database 2026-363, ngày 2026-12-29.",
            "Thay đổi: chỉ trích số nét, âm On, âm Kun và âm Hán Việt của các chữ trong bài; âm On đổi sang " +
                "hiragana, bỏ dấu phân tách okurigana. Phần trích trong kanji.json và vocab.json được chia sẻ theo " +
                "cùng giấy phép CC BY-SA 4.0.",
        ),
        listOf(
            "Dự án KANJIDIC" to "https://www.edrdg.org/wiki/index.php/KANJIDIC_Project",
            "Giấy phép của EDRDG" to "https://www.edrdg.org/edrdg/licence.html",
            "Giấy phép CC BY-SA 4.0" to "https://creativecommons.org/licenses/by-sa/4.0/",
        ),
    ),
    Source(
        "Phông chữ",
        listOf(
            "Ba phông được phát hành theo SIL Open Font License, phiên bản 1.1.",
            "Baloo 2: Copyright 2019 The Baloo 2 Project Authors",
            "Be Vietnam Pro: Copyright 2021 The Be Vietnam Pro Project Authors",
            "Klee One: Copyright 2020 The Klee Project Authors",
        ),
        listOf(
            "SIL Open Font License" to "https://openfontlicense.org",
            "Baloo 2" to "https://github.com/EkType/Baloo2",
            "Be Vietnam Pro" to "https://github.com/bettergui/BeVietnamPro",
            "Klee One" to "https://github.com/fontworks-fonts/Klee",
        ),
    ),
)

/** "Nguồn dữ liệu", reached from the bottom of S03. */
@Composable
fun SourcesScreen(onClose: () -> Unit) {
    StudyScaffold(
        ground = Palette.GroundPath,
        top = { TopBar(onClose, leaveIcon = AppIcon.BACK, leaveLabel = "Quay lại lộ trình") },
        footer = { AppButton("Về lộ trình", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.SECONDARY) },
    ) {
        Text("Nguồn dữ liệu", style = Type.headline, modifier = Modifier.semantics { heading() })
        sources.forEach { source ->
            Column(
                Modifier.fillMaxWidth().clip(Shapes.medium).background(Palette.White).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(source.title, style = Type.title, modifier = Modifier.semantics { heading() })
                source.text.forEach { Text(japaneseInline(it)) }
                source.links.forEach { (label, url) ->
                    // Opens in the phone's browser; the app itself has no network access.
                    Text(
                        buildAnnotatedString {
                            val style = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
                            withLink(LinkAnnotation.Url(url, style)) { append(label) }
                        },
                        style = Type.choice,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}
