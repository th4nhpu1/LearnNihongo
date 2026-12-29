package app.learnnihongo.ui

import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.exam.ExamRoutes

/**
 * Only the tabs that work, in the design's order (kit.NAV). Hán Việt and then Cá nhân are added at the end,
 * here and in [TabRoutes], when their screens exist.
 */
val MainTabs = listOf(
    TabItem("Hôm nay", AppIcon.TODAY),
    TabItem("Lộ trình", AppIcon.PATH),
    TabItem("Phòng thi", AppIcon.EXAM),
)

/** The route of each of [MainTabs]. */
val TabRoutes = listOf(Routes.TODAY, Routes.PATH, ExamRoutes.ROOM)
