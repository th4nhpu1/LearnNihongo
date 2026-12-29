package app.learnnihongo.ui

import app.learnnihongo.ui.components.AppIcon
import app.learnnihongo.ui.components.TabItem
import app.learnnihongo.ui.exam.ExamRoutes
import app.learnnihongo.ui.hanviet.HanVietRoutes
import app.learnnihongo.ui.profile.ProfileRoutes

/** The tabs in the design's order (kit.NAV). */
val MainTabs = listOf(
    TabItem("Hôm nay", AppIcon.TODAY),
    TabItem("Lộ trình", AppIcon.PATH),
    TabItem("Phòng thi", AppIcon.EXAM),
    TabItem("Hán Việt", AppIcon.HANVIET),
    TabItem("Cá nhân", AppIcon.USER),
)

/** The route of each of [MainTabs]. */
val TabRoutes = listOf(Routes.TODAY, Routes.PATH, ExamRoutes.ROOM, HanVietRoutes.HANVIET, ProfileRoutes.PROFILE)
