package com.yugentech.kasetto.navigation.navgraph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.yugentech.kasetto.navigation.screen.AppScreen
import com.yugentech.kasetto.ui.settings.AboutScreen
import com.yugentech.kasetto.ui.settings.MoreAppsScreen

/** About Kasetto and the sister apps, as Quill's aboutGraph. */
fun NavGraphBuilder.aboutGraph(navController: NavHostController) {
    composable(AppScreen.About.route) {
        AboutScreen(
            onBack = { navController.popBackStack() },
            onMoreApps = { navController.navigate(AppScreen.MoreApps.route) },
        )
    }

    composable(AppScreen.MoreApps.route) {
        MoreAppsScreen(onBack = { navController.popBackStack() })
    }
}
