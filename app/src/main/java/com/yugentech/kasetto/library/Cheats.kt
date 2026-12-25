package com.yugentech.kasetto.library

import android.content.Context
import com.yugentech.kasetto.GameSystem
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** One cheat: what the player calls it, and its Game Genie, GameShark or raw code. */
data class Cheat(val name: String, val code: String, val enabled: Boolean = true)

/** Each game's cheats, a small file per game named like its saves. */
class CheatStore(context: Context) {

    private val root = File(context.filesDir, "cheats")

    private fun file(system: GameSystem, saveName: String) = File(root, "${system.name}/$saveName.json")

    fun load(system: GameSystem, saveName: String): List<Cheat> =
        runCatching { decode(file(system, saveName).readText()) }.getOrDefault(emptyList())

    fun save(system: GameSystem, saveName: String, cheats: List<Cheat>) {
        val target = file(system, saveName)
        if (cheats.isEmpty()) {
            target.delete()
            return
        }
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, target.name + ".tmp")
        temp.writeText(encode(cheats))
        temp.renameTo(target)
    }

    companion object {
        /**
         * A code as the cores read it: the parts of a multi-line code joined with +, no stray
         * spaces. Null when there's nothing code-like in it.
         */
        fun normalize(input: String): String? {
            val parts =
                input.split('\n', '+', ',', ';')
                    .map { it.trim().uppercase().replace(Regex("\\s+"), " ") }
                    .filter { it.isNotEmpty() }
            val valid = parts.isNotEmpty() && parts.all { part -> part.length >= 5 && part.all { it in CODE_CHARS } }
            return if (valid) parts.joinToString("+") else null
        }

        private val CODE_CHARS = ('A'..'Z') + ('0'..'9') + listOf('-', ':', ' ', '?')

        fun encode(cheats: List<Cheat>): String =
            JSONArray(cheats.map { JSONObject().put("name", it.name).put("code", it.code).put("on", it.enabled) }).toString()

        fun decode(text: String): List<Cheat> {
            val array = JSONArray(text)
            return (0 until array.length()).map { i ->
                val c = array.getJSONObject(i)
                Cheat(c.getString("name"), c.getString("code"), c.optBoolean("on", true))
            }
        }
    }
}
