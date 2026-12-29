package app.learnnihongo.ui

import androidx.navigation.NavHostController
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

/** Opens the tab at [index]. The tabs share one back entry above Hôm nay. */
fun NavHostController.openTab(index: Int) {
    // Hôm nay is under every tab. Navigating to it with restoreState would bring back the tab just left
    // when that tab was not opened from here, as after the return to a running exam.
    if (index == 0) {
        popBackStack(Routes.TODAY, inclusive = false, saveState = true)
        return
    }
    navigate(TabRoutes[index]) {
        popUpTo(Routes.TODAY) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
