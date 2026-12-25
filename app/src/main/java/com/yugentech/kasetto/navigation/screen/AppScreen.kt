package com.yugentech.kasetto.navigation.screen

import android.net.Uri
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

/** Every screen in the app's navigation, as Quill's AppScreen. The game screen is its own activity. */
sealed class AppScreen(val route: String) {
    data object Main : AppScreen("main")

    /** One game's page, by the game's id. */
    data object Game : AppScreen("game") {
        const val ARG = "game"
        const val ROUTE = "game/{$ARG}"
        val arguments: List<NamedNavArgument> =
            listOf(navArgument(ARG) { type = NavType.StringType })

        // Ids are paths and URIs, so they're escaped whole
        fun createRoute(gameId: String): String = "game/" + Uri.encode(gameId)
    }

    data object About : AppScreen("about")
    data object MoreApps : AppScreen("more_apps")
}
