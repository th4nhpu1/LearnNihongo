package app.learnnihongo.ui

import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.exam.ExamRoutes
import app.learnnihongo.ui.hanviet.HanVietRoutes

/**
 * Only the tabs that work, in the design's order (kit.NAV). Cá nhân is added at the end, here and in
 * [TabRoutes], when its screen exists.
 */
val MainTabs = listOf(
    TabItem("Hôm nay", AppIcon.TODAY),
    TabItem("Lộ trình", AppIcon.PATH),
    TabItem("Phòng thi", AppIcon.EXAM),
    TabItem("Hán Việt", AppIcon.HANVIET),
)

/** The route of each of [MainTabs]. */
val TabRoutes = listOf(Routes.TODAY, Routes.PATH, ExamRoutes.ROOM, HanVietRoutes.HANVIET)
