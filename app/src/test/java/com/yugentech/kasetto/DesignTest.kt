package com.yugentech.kasetto

import com.yugentech.kasetto.game.ItemKind
import com.yugentech.kasetto.game.MenuItem
import com.yugentech.kasetto.game.PictureFrame
import com.yugentech.kasetto.game.menuLines
import com.yugentech.kasetto.game.pictureAspect
import com.yugentech.kasetto.library.Game
import com.yugentech.kasetto.library.GameNames
import com.yugentech.kasetto.library.GameSource
import com.yugentech.kasetto.ui.components.nameSize
import com.yugentech.kasetto.ui.library.LibrarySort
import com.yugentech.kasetto.ui.library.consolesIn
import com.yugentech.kasetto.ui.library.libraryParts
import com.yugentech.theme.Tint
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTest {

    private fun game(name: String, system: GameSystem, playedAt: Long? = null, favourite: Boolean = false, addedAt: Long = 0) =
        Game(name, name, "$name.rom", system, GameSource.Local(File(name)), null, favourite, playedAt, addedAt)

    @Test
    fun `a game keeps its colour whatever tags its file has`() {
        assertEquals(GameNames.tint("Tetris (USA).gb"), GameNames.tint("Tetris (World) (Rev 1).gb"))
        val used = ('A'..'Z').map { Tint.forName("$it game") }.toSet()
        assertEquals(Tint.entries.toSet(), used)
    }

    @Test
    fun `names shrink to fit and never past their limits`() {
        assertEquals(74f, nameSize("Doom", 240f, 74f, 24f), 0f)
        val long = nameSize("The Legend of Zelda A Link to the Past", 240f, 74f, 24f)
        assertTrue(long in 24f..48.9f)
        // The longest word has to fit on a line of its own
        val word = nameSize("Castlevania Bloodlines", 240f, 74f, 10f)
        assertTrue(word * 0.54f * "Castlevania".length <= 240.5f)
    }

    @Test
    fun `the library divides by maker only when there is more than one`() {
        val now = 1_000_000_000_000L
        val mario = game("Mario", GameSystem.NES, playedAt = now, favourite = true)
        val sonic = game("Sonic", GameSystem.GENESIS)
        assertEquals(listOf("All", "Favourites", "Nintendo", "Sega", "Not started"), libraryParts(listOf(mario, sonic), now).map { it.label })
        assertEquals(listOf("All", "Favourites"), libraryParts(listOf(mario), now).map { it.label })
        assertEquals(emptyList<GameSystem>(), consolesIn(listOf(mario)))
    }

    @Test
    fun `sorting by time puts ties in alphabetical order`() {
        val games = listOf(game("c", GameSystem.NES), game("b", GameSystem.NES), game("a", GameSystem.NES))
        assertEquals(listOf("c", "a", "b"), LibrarySort.TIME.apply(games, mapOf("c" to 5L)).map { it.id })
    }

    @Test
    fun `menu cells pair up and everything else has its own line`() {
        fun item(kind: ItemKind) = MenuItem("", kind = kind)
        val items = listOf(item(ItemKind.RESUME), item(ItemKind.DIAL)) + List(4) { item(ItemKind.CELL) } + item(ItemKind.ROW)
        assertEquals(listOf(listOf(0), listOf(1), listOf(2, 3), listOf(4, 5), listOf(6)), menuLines(items))
    }

    @Test
    fun `the picture keeps its shape and stays on the screen`() {
        for (system in GameSystem.entries) {
            for ((width, height) in listOf(1008f to 2244f, 2244f to 1008f, 1080f to 1920f, 1600f to 2560f, 2560f to 1600f)) {
                val frame = PictureFrame.of(system.pictureAspect, width, height, density = 2.6f, cutoutTop = if (height > width) 100f else 0f)
                val picture = frame.picture
                assertEquals(system.pictureAspect, picture.width / picture.height, 0.01f)
                assertTrue(picture.left >= 0 && picture.top >= 0 && picture.right <= width && picture.bottom <= height)
                if (frame.upright) assertTrue(frame.surround.bottom < height * 0.5f)
            }
        }
    }
}
