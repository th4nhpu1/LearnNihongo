package app.learnnihongo.data

/** Lessons shown on the path as "Sắp có"; they have no content yet. */
data class UpcomingLesson(
    val number: Int,
    val glyph: String,
    val hanViet: String?,
    val title: String,
    val genki: Int,
    val minna: Int,
)

val UpcomingLessons = listOf(
    UpcomingLesson(2, "これ", null, "Cái này, cái đó", 2, 2),
    UpcomingLesson(3, "円", "VIÊN", "Địa điểm và giá tiền", 2, 3),
    UpcomingLesson(4, "時", "THỜI", "Giờ giấc hằng ngày", 3, 4),
    UpcomingLesson(5, "行", "HÀNH", "Đi đâu, bằng gì", 3, 5),
)
