package com.yugentech.kasetto.navigation.screen

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Every screen in the app's navigation, as Quill's AppScreen. The game screen is its own activity. */
sealed class AppScreen(val route: String) {
    data object Main : AppScreen("main")

    /** A whole shelf, by its id (see ShelfIds): all games, favourites, a console... */
    data object Shelf : AppScreen("shelf") {
        const val ARG = "shelf"
        const val ROUTE = "shelf/{$ARG}"
        val arguments: List<NamedNavArgument> =
            listOf(navArgument(ARG) { type = NavType.StringType })

        fun createRoute(shelfId: String): String =
            "shelf/" + URLEncoder.encode(shelfId, StandardCharsets.UTF_8.toString())
    }

    data object About : AppScreen("about")
    data object MoreApps : AppScreen("more_apps")
}
