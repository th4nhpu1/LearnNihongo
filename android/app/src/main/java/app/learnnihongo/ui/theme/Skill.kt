package app.learnnihongo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The eight skills. A skill colour never works alone: [edge], [kana] and [label] appear together.
 * [text] is the only skill colour used for words.
 */
enum class Skill(
    val label: String,
    val kana: String,
    val edge: Color,
    val tint: Color,
    val text: Color,
    /** Fill of the kana circle. */
    val badge: Color = edge,
) {
    VOCAB("Từ vựng", "ご", Color(0xFF1FA36B), Color(0xFFE2F6EC), Color(0xFF12663F)),
    GRAMMAR("Ngữ pháp", "ぶ", Color(0xFF2B6FE0), Color(0xFFE4EEFD), Color(0xFF1B4FA8)),
    KANJI("Kanji", "じ", Color(0xFFE8452F), Color(0xFFFDE7E3), Color(0xFFAE2D19)),
    EXERCISE("Bài tập ngữ pháp", "れ", Color(0xFF4B4FC4), Color(0xFFE8E9FA), Color(0xFF3A3DA3)),
    READING("Đọc", "よ", Color(0xFF8A4FD0), Color(0xFFF1E8FC), Color(0xFF6A34AD)),
    // White on #E57A00 is only 2.95:1, so the circle is darker.
    LISTENING("Nghe", "き", Color(0xFFE57A00), Color(0xFFFFEFD6), Color(0xFF8A4700), badge = Color(0xFFC76A00)),
    SPEAKING("Nói", "は", Color(0xFFD93A7C), Color(0xFFFCE6F0), Color(0xFFA81F5D)),
    WRITING("Viết", "か", Color(0xFF0B8C93), Color(0xFFDFF4F5), Color(0xFF06666B)),
}
