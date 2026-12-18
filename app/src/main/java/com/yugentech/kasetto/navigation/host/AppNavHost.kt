package com.yugentech.kasetto.navigation.host

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.yugentech.kasetto.navigation.navgraph.aboutGraph
import com.yugentech.kasetto.navigation.navgraph.mainGraph
import com.yugentech.kasetto.navigation.screen.AppScreen
import com.yugentech.kasetto.theme.viewmodel.ThemeViewModel

/** Every screen of the app under one NavHost, as Quill's, with Material shared-axis motion. */
@Composable
fun AppNavHost(
    themeViewModel: ThemeViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val transitions = rememberNavTransitions()

    NavHost(
        navController = navController,
        startDestination = AppScreen.Main.route,
        modifier = modifier,
        enterTransition = { transitions.enter(this) },
        exitTransition = { transitions.exit(this) },
        popEnterTransition = { transitions.popEnter(this) },
        popExitTransition = { transitions.popExit(this) },
    ) {
        mainGraph(navController, themeViewModel)
        aboutGraph(navController)
    }
}
