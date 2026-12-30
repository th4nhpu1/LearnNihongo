package app.learnnihongo.core.lessonpack

import app.learnnihongo.core.content.Content

/**
 * The text to paste into an AI assistant so that it writes the next lesson: the format, the rules and
 * what has been taught, read from the content so that it cannot fall out of date.
 */
object LessonPrompt {
    fun build(content: Content, number: Int): String {
        val before = content.before(number)
        val listed = HashSet<String>()
        val words = before.lessons.sortedBy { it.number }.joinToString("\n") { lesson ->
            "Bài ${lesson.number}: " + lesson.vocab.filter(listed::add).mapNotNull(before.vocabById::get).joinToString("; ") {
                val kana = if (it.ja == it.kana) "" else "(${it.kana})"
                "${it.ja}$kana ${short(it.vi)}${it.wordClass?.let { c -> " [${c.code}]" }.orEmpty()}"
            }
        }
        val kanji = before.kanji.joinToString(" ") { it.char }
        val names = before.lessons.flatMap { it.allTokens() }.filter { it.kind == "name" }.map { it.t }.distinct()
        val grammar = before.lessons.sortedBy { it.number }.joinToString("\n") { lesson ->
            "Bài ${lesson.number} (${lesson.title}): " + lesson.grammar.joinToString("; ") { it.title }
        }
        // Lessons from 4 on are longer; LessonFilesTest and tools/validate.py hold the same limits.
        val size = if (number < 4) {
            "14 đến 20 từ mới, 5 đến 8 chữ Hán mới, 4 đến 5 điểm ngữ pháp, 12 bài tập"
        } else {
            "khoảng 25 từ mới (14 đến 30), 4 đến 12 chữ Hán mới, 4 đến 5 điểm ngữ pháp, 12 đến 14 bài tập"
        }
        return """
Hãy soạn bài $number cho một người Việt học tiếng Nhật, đúng định dạng dưới đây.
Chủ đề và giáo trình tương ứng của bài: (ghi vào đây, ví dụ “Giờ giấc hằng ngày”, Genki 3, Minna 4)

YÊU CẦU
- Câu tự viết, không chép từ Genki hay Minna no Nihongo.
- $size, bài đọc 5 đến 8 câu, bài nghe 6 đến 8 câu của hai người, mỗi bài 3 câu hỏi, 5 câu luyện nói.
- Chỉ dùng từ, chữ Hán và ngữ pháp đã dạy (liệt kê bên dưới) cùng với những gì bài này dạy.
- Động từ và tính từ ghi ở mục TỪ bằng dạng từ điển, kèm “loại:” (động 1, động 2, động 3, tính い, tính な). Trong câu chỉ dùng những dạng đã dạy hoặc bài này dạy.
- Từ có chữ Hán chưa dạy và không dạy ở bài này thì viết bằng kana, chữ Hán ghi sau “viết:”.
- Tiếng Việt ngắn gọn, trung tính, không đùa, không dấu chấm than. Phần tiếng Việt không dùng chữ Hán chưa dạy.
- Mỗi bài tập chỉ có đúng các đáp án đã đánh dấu. Kiểm tra từng lựa chọn sai: nếu nó cũng tạo thành câu đúng ngữ pháp và hợp nghĩa tiếng Việt thì đổi lựa chọn khác.
- Sau khi soạn, tự đọc lại như một giáo viên tiếng Nhật khó tính và sửa lỗi trước khi trả lời.
- Chỉ trả về nội dung tệp, không giải thích thêm.

ĐỊNH DẠNG
Bài $number: <tên bài>
Genki: <số chương>
Minna: <số bài>

TỪ
chữ | cách đọc | nghĩa
(từ toàn kana: chữ | nghĩa)
(thêm khi cần: | ghi chú: … | bẫy: người Việt tưởng -> nghĩa thật | hv: âm Hán Việt cả từ | viết: cách viết chữ Hán | đọc: cách đọc từng chữ)
(động từ, tính từ: thêm | loại: …, ví dụ: 行く | いく | đi | loại: động 1)

CHỮ HÁN
chữ | âm Hán Việt | nghĩa
(thêm khi cần: | on: … | kun: …)

TÊN
tên người mới, mỗi dòng một tên (tên chữ Hán: tên | cách đọc | nghĩa)

NGỮ PHÁP
* A は B です | A là B
mẫu: A(chủ đề) は(đọc “wa”) B(là gì) です(lịch sự)
giải thích: …
câu ví dụ tiếng Nhật | nghĩa          (3 dòng)
điền: 私(は)学生です。 | の も を | Tôi là sinh viên. | vì: …
xếp: 私はベトナム人です | Tôi là người Việt Nam. | vì: …      (thêm “| cũng: câu khác” nếu có trật tự khác cũng đúng)
chọn: Tôi không phải là giáo viên. | *câu đúng | câu sai | câu sai | vì: …

ĐỌC: <tên bài đọc>
câu tiếng Nhật | nghĩa
hỏi: câu hỏi? | *đáp án đúng | đáp án sai | đáp án sai | câu 3 | vì: …

NGHE: <tên bài nghe>
cảnh: tình huống
Tên: câu tiếng Nhật | nghĩa
hỏi: câu hỏi? | *đáp án đúng | đáp án sai | đáp án sai | câu 3 | vì: …

NÓI
câu tiếng Nhật | nghĩa

Câu tiếng Nhật viết bình thường, không cần tách từ; dạng chia của từ có “loại:” được tự nhận ra, です viết như thường. Dấu cách trong câu ép tách ở đó. Chữ chưa dạy chú giải ngay trong câu: [chữ:cách đọc:nghĩa].

ĐÃ DẠY
Ngữ pháp:
${grammar.ifEmpty { "- (chưa có)" }}
Chữ Hán: ${kanji.ifEmpty { "(chưa có)" }}
Tên đã dùng: ${names.joinToString(" ").ifEmpty { "(chưa có)" }}
Từ (không ghi lại ở mục TỪ; trong ngoặc tròn là cách đọc, nghĩa ghi tắt, trong ngoặc vuông là loại):
${words.ifEmpty { "- (chưa có)" }}
""".trimStart()
    }

    /** The first sense without its note: enough to know the word again. */
    private fun short(meaning: String) = meaning.replace(Regex("\\s*\\([^)]*\\)"), "").split(',', ';').first().trim()
}
