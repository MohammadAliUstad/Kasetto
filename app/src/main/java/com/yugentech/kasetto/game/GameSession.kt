package com.yugentech.kasetto.game

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.ShaderConfig
import com.yugentech.kasetto.BuildConfig
import com.yugentech.kasetto.GameSystem
import com.yugentech.kasetto.library.Cheat
import com.yugentech.kasetto.library.CheatStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The look of the picture. */
enum class ScreenFilter(val label: String, val shader: ShaderConfig) {
    SHARP("Sharp pixels", ShaderConfig.Sharp),
    SMOOTH("Smooth", ShaderConfig.Default),
    CRT("CRT TV", ShaderConfig.CRT),
    LCD("Handheld LCD", ShaderConfig.LCD),
    UPSCALE("Upscaled", ShaderConfig.CUT2());

    fun next(): ScreenFilter = entries[(ordinal + 1) % entries.size]
}

/**
 * Everything kept for one game while it runs: battery saves, save states, resuming where you left
 * off, fast-forward and rewind. The emulator calls block until the core's thread runs them, so
 * they're made off the main thread except where noted.
 */
class GameSession(
    context: Context,
    private val system: GameSystem,
    /** Names this game's saves and states, e.g. "Super Metroid (Japan, USA) (En,Ja)". */
    saveName: String,
    private val scope: CoroutineScope,
) {
    private val baseName = saveName
    private val savesDir = File(context.filesDir, "saves/${system.name}").apply { mkdirs() }
    private val statesDir = File(context.filesDir, "states/${system.name}").apply { mkdirs() }
    private val sramFile = File(savesDir, "$baseName.srm")
    private val prefs = context.getSharedPreferences("game", Context.MODE_PRIVATE)
    private val cheatStore = CheatStore(context)
    private lateinit var view: GLRetroView

    /** Hands over the view once it's built (it needs [initialSram] first). */
    fun attach(view: GLRetroView) {
        this.view = view
    }

    /** False while the game is paused, so rewind doesn't fill up with identical frames. */
    @Volatile var isRunning = true

    /** Set once the core has drawn its first frame; before that there's nothing to save. */
    @Volatile
    var isReady = false
        private set

    private var lastSram: ByteArray? = null

    /** Battery save to hand the core at start, so in-game saves survive between sessions. */
    fun initialSram(): ByteArray? =
        sramFile.takeIf { it.exists() }?.readBytes()?.also { lastSram = it }

    /**
     * Called on the first frame. Starts from the state in [slot] if one was asked for, otherwise
     * from the last "Save and exit" if there is one, and starts the background jobs. Returns true
     * when it picked up from somewhere.
     */
    suspend fun onFirstFrame(slot: Int? = null): Boolean {
        isReady = true
        applySettings()
        startSramAutosave()
        startRewindCapture()
        if (cheats.any { it.enabled }) applyCheats()
        if (slot != null) return loadState(slot)
        return resumeStateFile().takeIf { it.exists() }?.let { loadStateFile(it) } ?: false
    }

    // region Battery saves

    /** Writes the battery save if the game changed it. Safe to call from any thread. */
    fun flushSram() {
        if (!isReady) return
        runCatching {
                val sram = view.serializeSRAM()
                if (sram.isEmpty() || sram.contentEquals(lastSram)) return
                writeAtomically(sramFile, sram)
                lastSram = sram
            }
            .onFailure { Log.e(TAG, "Couldn't write the battery save", it) }
    }

    private fun startSramAutosave() {
        scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(SRAM_INTERVAL_MS)
                flushSram()
            }
        }
    }

    // endregion

    // region Save states

    /** When each manual slot (1-4) was saved, or null if empty. */
    fun slotSavedAt(slot: Int): Long? = slotFile(slot).takeIf { it.exists() }?.lastModified()

    /** Saves to [slot], with [picture] of the moment to know it by. */
    suspend fun saveState(slot: Int, picture: Bitmap?): Boolean {
        val saved = saveStateFile(slotFile(slot))
        if (saved) withContext(Dispatchers.IO) { savePicture(slot, picture) }
        return saved
    }

    /** The picture saved with [slot], if there is one. */
    fun slotPicture(slot: Int): File? = pictureFile(slot).takeIf { it.exists() }

    /** Keeps [picture] as how the game looked when it was last paused, for the library. */
    fun keepScreen(picture: Bitmap) {
        scope.launch(Dispatchers.IO) { writePicture(File(statesDir, "$baseName.screen.webp"), picture) }
    }

    private fun savePicture(slot: Int, picture: Bitmap?) = writePicture(pictureFile(slot), picture)

    @Suppress("DEPRECATION")
    private fun writePicture(file: File, picture: Bitmap?) {
        file.delete()
        if (picture == null) return
        val format =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
            else Bitmap.CompressFormat.WEBP
        runCatching { file.outputStream().use { picture.compress(format, 85, it) } }
            .onFailure { file.delete() }
    }

    private fun pictureFile(slot: Int) = File(statesDir, "$baseName.state$slot.webp")

    suspend fun loadState(slot: Int): Boolean =
        slotFile(slot).takeIf { it.exists() }?.let { loadStateFile(it) } ?: false

    /**
     * "Save and exit": a state the game picks up from the next time it starts. Only ever written
     * when the player asks; leaving the game any other way doesn't touch it, so it stays at the
     * last "Save and exit".
     */
    suspend fun saveResumeState(): Boolean = saveStateFile(resumeStateFile())

    private suspend fun saveStateFile(file: File): Boolean =
        withContext(Dispatchers.IO) {
            if (!isReady) return@withContext false
            runCatching {
                    val state = view.serializeState()
                    if (state.isEmpty()) return@runCatching false
                    writeAtomically(file, state)
                    true
                }
                .onFailure { Log.e(TAG, "Couldn't save state to ${file.name}", it) }
                .getOrDefault(false)
        }

    private suspend fun loadStateFile(file: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching { view.unserializeState(file.readBytes()) }
                .onFailure { Log.e(TAG, "Couldn't load state ${file.name}", it) }
                .getOrDefault(false)
                .also { if (it) rewind.clear() }
        }

    private fun slotFile(slot: Int) = File(statesDir, "$baseName.state$slot")

    private fun resumeStateFile() = File(statesDir, "$baseName.auto.state")

    // endregion

    // region Cheats

    /** This game's cheats, on and off. */
    var cheats: List<Cheat> = cheatStore.load(system, baseName)
        private set

    fun toggleCheat(index: Int) {
        cheats = cheats.mapIndexed { i, cheat -> if (i == index) cheat.copy(enabled = !cheat.enabled) else cheat }
        cheatStore.save(system, baseName, cheats)
        applyCheats()
    }

    private fun applyCheats() {
        if (!isReady) return
        val codes = cheats.filter { it.enabled }.map { it.code }
        scope.launch(Dispatchers.IO) {
            runCatching { view.setCheats(codes) }.onFailure { Log.e(TAG, "Couldn't apply the cheats", it) }
        }
    }

    // endregion

    // region Sound

    /** How loud games play, in percent, on top of the phone's own volume. */
    var volume: Int = prefs.getInt(KEY_VOLUME, 100).coerceIn(0, 100)
        private set

    fun changeVolume(percent: Int) {
        volume = percent.coerceIn(0, 100)
        prefs.edit { putInt(KEY_VOLUME, volume) }
        applyVolume()
    }

    private fun applyVolume() {
        view.audioEnabled = volume > 0
        // Loudness is heard on a curve, so half way along the scale sounds about half as loud
        view.audioVolume = (volume / 100f).let { it * it }
    }

    // endregion

    // region Speed: fast-forward and rewind

    /** The chosen speed (1x-4x), from the menu. */
    var speed: Int = 1
        private set

    private var fastForwardHeld = false
    private var rewindHeld = false
    private var rewindJob: Job? = null

    var isRewindEnabled: Boolean = prefs.getBoolean(KEY_REWIND, true)
        private set

    fun changeSpeed(to: Int) {
        speed = to.coerceIn(1, MAX_SPEED)
        applySpeed()
    }

    /** Held fast-forward (R2 or the touch button): at least [HOLD_SPEED]. */
    fun setFastForwardHeld(held: Boolean) {
        if (fastForwardHeld == held) return
        fastForwardHeld = held
        applySpeed()
    }

    private fun applySpeed() {
        view.frameSpeed = if (fastForwardHeld) maxOf(speed, HOLD_SPEED) else speed
    }

    fun toggleRewind() {
        isRewindEnabled = !isRewindEnabled
        prefs.edit { putBoolean(KEY_REWIND, isRewindEnabled) }
        if (!isRewindEnabled) rewind.clear()
    }

    /** Held rewind (L2 or the touch button): steps back through recent snapshots while held. */
    fun setRewindHeld(held: Boolean) {
        if (rewindHeld == held || !isRewindEnabled || !isReady) return
        rewindHeld = held
        rewindJob?.cancel()
        if (!held) {
            applyVolume()
            return
        }
        // Rewound audio is noise, so it's muted until the button is let go
        view.audioEnabled = false
        rewindJob =
            scope.launch(Dispatchers.IO) {
                while (isActive) {
                    val snapshot = rewind.pop() ?: break
                    runCatching { view.unserializeState(snapshot) }
                    delay(REWIND_PLAYBACK_MS)
                }
            }
    }

    private val rewind = RewindBuffer(REWIND_MAX_BYTES)
    private var captures = 0

    private fun startRewindCapture() {
        scope.launch(Dispatchers.IO) {
            // Snapshots of big states (PlayStation's are megabytes) are taken less often: each
            // one costs the core thread a copy and this one a compression
            var interval = REWIND_CAPTURE_MS
            while (isActive) {
                delay(interval)
                if (!isRewindEnabled || rewindHeld || !isRunning) continue
                // Taken between frames on the core's thread; only the snapshot itself is done
                // there, compressing happens here
                val snapshot = CompletableDeferred<Pair<ByteArray, Long>?>()
                view.queueEvent {
                    val start = System.nanoTime()
                    val state = runCatching { view.serializeState(useEmulationThread = false) }
                    snapshot.complete(state.getOrNull()?.let { it to System.nanoTime() - start })
                }
                val (state, coreNanos) = snapshot.await() ?: continue
                interval = if (state.size > BIG_STATE_BYTES) REWIND_CAPTURE_BIG_MS else REWIND_CAPTURE_MS
                val compressStart = System.nanoTime()
                rewind.push(state)
                if (BuildConfig.DEBUG && ++captures % 25 == 0) {
                    Log.d(
                        TAG,
                        "Rewind: state ${state.size / 1024} KB, core thread ${coreNanos / 1000} us, " +
                            "compress ${(System.nanoTime() - compressStart) / 1000} us, " +
                            "buffer ${rewind.sizeBytes / 1024} KB",
                    )
                }
            }
        }
    }

    // endregion

    // region Run-ahead

    /**
     * Frames run ahead to hide the game's own input lag: off, 1 or 2, per console. One frame
     * removes the lag most games have; more only helps games that react slowly by design.
     */
    var runAhead: Int =
        prefs.getInt(runAheadKey(), system.defaultRunAhead).coerceIn(0, MAX_RUN_AHEAD)
        private set

    fun cycleRunAhead() {
        runAhead = (runAhead + 1) % (MAX_RUN_AHEAD + 1)
        prefs.edit { putInt(runAheadKey(), runAhead) }
        view.runAheadFrames = runAhead
    }

    private fun runAheadKey() = "run_ahead_${system.name}"

    // endregion

    // region Screen filter

    var filter: ScreenFilter =
        ScreenFilter.entries.getOrNull(prefs.getInt(filterKey(), -1)) ?: defaultFilter()
        private set

    fun cycleFilter() {
        filter = filter.next()
        prefs.edit { putInt(filterKey(), filter.ordinal) }
        view.shader = filter.shader
    }

    private fun defaultFilter() = ScreenFilter.SHARP

    private fun filterKey() = "filter_${system.name}"

    // endregion

    private fun applySettings() {
        view.shader = filter.shader
        view.runAheadFrames = runAhead
        applyVolume()
        applySpeed()
    }

    private fun writeAtomically(file: File, bytes: ByteArray) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(file)) {
            file.delete()
            temp.renameTo(file)
        }
    }

    companion object {
        private const val TAG = "KasettoSession"
        private const val KEY_VOLUME = "volume"
        private const val KEY_REWIND = "rewind_enabled"
        private const val SRAM_INTERVAL_MS = 10_000L
        const val MAX_SPEED = 4
        private const val MAX_RUN_AHEAD = 2
        private const val HOLD_SPEED = 3
        private const val REWIND_CAPTURE_MS = 200L
        private const val REWIND_CAPTURE_BIG_MS = 500L
        private const val BIG_STATE_BYTES = 1024 * 1024
        private const val REWIND_PLAYBACK_MS = 66L
        // Compressed snapshots, so this holds roughly a minute even for GBA and SNES
        private const val REWIND_MAX_BYTES = 48L * 1024 * 1024
    }
}

/**
 * Recent save states, newest last, compressed (they shrink 5-10x), dropping the oldest once
 * [maxBytes] is reached.
 */
private class RewindBuffer(private val maxBytes: Long) {
    private val snapshots = ArrayDeque<ByteArray>()
    private var totalBytes = 0L

    val sizeBytes: Long
        @Synchronized get() = totalBytes

    @Synchronized
    fun push(state: ByteArray) {
        if (state.isEmpty()) return
        val packed = compress(state)
        snapshots.addLast(packed)
        totalBytes += packed.size
        while (totalBytes > maxBytes && snapshots.isNotEmpty()) {
            totalBytes -= snapshots.removeFirst().size
        }
    }

    @Synchronized
    fun pop(): ByteArray? {
        val packed = snapshots.removeLastOrNull() ?: return null
        totalBytes -= packed.size
        return decompress(packed)
    }

    @Synchronized
    fun clear() {
        snapshots.clear()
        totalBytes = 0
    }

    private fun compress(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_SPEED)
        deflater.setInput(data)
        deflater.finish()
        val out = ByteArrayOutputStream(data.size / 4)
        val buffer = ByteArray(16 * 1024)
        while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer))
        deflater.end()
        // Prefix the original size so decompressing can allocate exactly
        val size = data.size
        return byteArrayOf(
            (size ushr 24).toByte(),
            (size ushr 16).toByte(),
            (size ushr 8).toByte(),
            size.toByte(),
        ) + out.toByteArray()
    }

    private fun decompress(packed: ByteArray): ByteArray {
        val size =
            (packed[0].toInt() and 0xFF shl 24) or
                (packed[1].toInt() and 0xFF shl 16) or
                (packed[2].toInt() and 0xFF shl 8) or
                (packed[3].toInt() and 0xFF)
        val inflater = Inflater()
        inflater.setInput(packed, 4, packed.size - 4)
        val result = ByteArray(size)
        var offset = 0
        while (offset < size && !inflater.finished()) {
            offset += inflater.inflate(result, offset, size - offset)
        }
        inflater.end()
        return result
    }
}
