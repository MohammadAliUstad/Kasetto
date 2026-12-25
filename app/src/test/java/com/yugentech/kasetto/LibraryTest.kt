package com.yugentech.kasetto

import com.yugentech.kasetto.library.Archives
import com.yugentech.kasetto.library.Bios
import com.yugentech.kasetto.library.Cheat
import com.yugentech.kasetto.library.CheatStore
import com.yugentech.kasetto.library.DiscGames
import com.yugentech.kasetto.library.GameNames
import com.yugentech.kasetto.library.PlaySession
import com.yugentech.kasetto.library.PlayStats
import com.yugentech.kasetto.library.RomSniffer
import com.yugentech.kasetto.library.playTimeText
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {

    private fun genesisRom() =
        ByteArray(1024).also { "SEGA MEGA DRIVE ".toByteArray().copyInto(it, destinationOffset = 0x100) }

    private fun zip(vararg files: Pair<String, ByteArray>): ByteArray =
        ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                files.forEach { (name, bytes) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
        }.toByteArray()

    @Test
    fun titlesLoseTheirTagsAndTrailingArticle() {
        assertEquals("The Legend of Zelda", GameNames.title("Legend of Zelda, The (USA) [!].nes"))
        assertEquals("The Legend of Zelda - A Link", GameNames.title("Legend of Zelda, The - A Link (Europe).sfc"))
        assertEquals("(USA).nes", GameNames.title("(USA).nes"))
    }

    @Test
    fun aBinIsAGenesisGameOnlyWithItsHeader() {
        assertEquals(GameSystem.GENESIS, RomSniffer.system("Game.bin", 1024) { ByteArrayInputStream(genesisRom()) })
        assertNull(RomSniffer.system("Track 01.bin", 1024) { ByteArrayInputStream(ByteArray(1024)) })
        assertNull(RomSniffer.system("Short.bin", 10) { ByteArrayInputStream(ByteArray(10)) })
        assertNull(RomSniffer.system("Big.bin", 600L shl 20) { error("must not be opened") })
        assertNull(RomSniffer.system("Game.txt", 1024) { ByteArrayInputStream(genesisRom()) })
    }

    @Test
    fun zipsAreSearchedPastOtherFiles() {
        val nes = zip("readme.txt" to ByteArray(4), "Game.nes" to ByteArray(4))
        assertEquals("Game.nes" to GameSystem.NES, Archives.gameIn { ByteArrayInputStream(nes) })
        val genesis = zip("notes.bin" to ByteArray(2000), "Game.bin" to genesisRom())
        assertEquals("Game.bin" to GameSystem.GENESIS, Archives.gameIn { ByteArrayInputStream(genesis) })
        assertNull(Archives.gameIn { ByteArrayInputStream(zip("a.txt" to ByteArray(1))) })
    }

    @Test
    fun discsShareAName() {
        assertEquals(2, DiscGames.discNumber("Final Fantasy VII (USA) (Disc 2).chd"))
        assertEquals("Final Fantasy VII (USA)", DiscGames.groupName("Final Fantasy VII (USA) (Disc 2).chd"))
        assertEquals(listOf("a b.bin", "c.bin"), DiscGames.cueTracks("FILE \"a b.bin\" BINARY\n  TRACK 01\nFILE c.bin BINARY"))
        assertEquals(listOf("d1.chd", "d2.chd"), DiscGames.playlistEntries("#EXTM3U\nd1.chd\r\n\nd2.chd\n"))
    }

    @Test
    fun biosFilesAreKnownByNameAndSize() {
        assertEquals(Bios.PLAYSTATION, Bios.ofName("SCPH5501.BIN"))
        assertEquals(Bios.FAMICOM_DISK, Bios.ofName("disksys.rom"))
        assertNull(Bios.ofName("Sonic.bin"))
        assertTrue(Bios.PLAYSTATION.isRightSize(512L * 1024))
        assertFalse(Bios.PLAYSTATION.isRightSize(100))
    }

    @Test
    fun cheatCodesAreTidied() {
        assertEquals("SXIOPO", CheatStore.normalize(" sxiopo "))
        assertEquals("8009C6E4 03E7+8009C6E8 0001", CheatStore.normalize("8009C6E4  03E7\n8009c6e8 0001\n"))
        assertNull(CheatStore.normalize("  "))
        assertNull(CheatStore.normalize("lives = 9!"))
        val cheats = listOf(Cheat("Lives", "SXIOPO"), Cheat("Time \"off\"", "AAAA-BBBB", enabled = false))
        assertEquals(cheats, CheatStore.decode(CheatStore.encode(cheats)))
    }

    @Test
    fun streaksCountDaysInARow() {
        val today = LocalDate.of(2026, 12, 24) // a Thursday
        fun session(daysAgo: Long) =
            PlaySession("g", today.minusDays(daysAgo).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), 60_000)
        val stats = PlayStats.of(listOf(session(1), session(2), session(5), session(6), session(7)), emptyList(), today, ZoneOffset.UTC)
        assertEquals(2, stats.currentStreak)
        assertEquals(3, stats.bestStreak)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY), stats.playedDays)
        assertEquals("2 h 5 m", playTimeText(125 * 60_000L))
    }
}
