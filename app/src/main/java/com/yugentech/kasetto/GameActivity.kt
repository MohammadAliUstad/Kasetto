package com.yugentech.kasetto

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.hardware.input.InputManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.yugentech.kasetto.game.Emulator
import com.yugentech.kasetto.game.GameMenu
import com.yugentech.kasetto.game.GameMenuActions
import com.yugentech.kasetto.game.GameMenuOverlay
import com.yugentech.kasetto.game.GameSession
import com.yugentech.kasetto.game.TouchControls
import com.yugentech.kasetto.game.TouchMode
import com.yugentech.kasetto.input.ControllerProfiles
import com.yugentech.kasetto.input.PlayerSlots
import com.yugentech.kasetto.input.RetroButton
import com.yugentech.kasetto.input.connectedControllers
import com.yugentech.kasetto.input.isGameController
import com.yugentech.kasetto.input.physicalKeyName
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Runs one game full screen. LibretroDroid's [GLRetroView] does the emulation, video and audio;
 * this screen owns input, so it can catch the menu hotkeys and apply each controller's mapping
 * before anything reaches the game.
 */
class GameActivity : ComponentActivity(), GameMenuActions, InputManager.InputDeviceListener {

    private lateinit var retroView: GLRetroView
    private lateinit var emulator: Emulator
    private lateinit var profiles: ControllerProfiles
    private lateinit var menu: GameMenu
    private lateinit var session: GameSession
    private lateinit var system: GameSystem

    private val slots = PlayerSlots(Emulator.MAX_PLAYERS)
    private val inputManager by lazy { getSystemService(InputManager::class.java) }

    // Physical keys each controller is holding, for the Select + Start menu combo
    private val heldKeys = mutableMapOf<Int, MutableSet<Int>>()
    // Last stick/hat direction per controller while in the menu, so one push moves one row
    private val menuStickY = mutableMapOf<Int, Int>()
    private var captureTimeout: Job? = null

    private var controllersConnected by mutableStateOf(false)
    override var touchMode by mutableStateOf(TouchMode.AUTO)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        val rom = romPath?.let(::File)?.takeIf { it.exists() }
        if (rom == null) {
            Toast.makeText(this, "Game file not found", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        system = GameSystem.of(rom) ?: run {
            Toast.makeText(this, "Kasetto can't play .${rom.extension} files", Toast.LENGTH_LONG)
                .show()
            finish()
            return
        }

        hideSystemBars()
        pinRefreshRate()
        session = GameSession(this, system, rom, lifecycleScope)
        profiles = ControllerProfiles(this)
        menu = GameMenu(this, system)
        touchMode = TouchMode.entries[prefs().getInt(KEY_TOUCH_MODE, TouchMode.AUTO.ordinal)]

        val data =
            GLRetroViewData(this).apply {
                // Loaded by name from the app's native library folder (src/main/jniLibs)
                coreFilePath = system.coreLibrary
                gameFilePath = rom.absolutePath
                systemDirectory = RomLibrary.systemDir(this@GameActivity).absolutePath
                savesDirectory = RomLibrary.savesDir(this@GameActivity).absolutePath
                shader = session.filter.shader
                // The game's battery save, so in-game saves carry over between sessions
                saveRAMState = session.initialSram()
                // The low-latency buffer is only ~4 frames, so any hitch longer than two frames
                // runs it dry and crackles. The default (~8 frames) adds ~30 ms but plays cleanly.
                preferLowLatencyAudio = false
                rumbleEventsEnabled = false
            }

        // Not focusable: input goes through this activity, never straight to the view
        retroView = GLRetroView(this, data).apply { isFocusable = false }
        emulator = Emulator(retroView)
        session.attach(retroView)
        // GLRetroView starts, pauses and stops the core on this activity's lifecycle
        lifecycle.addObserver(retroView)
        // Added after it, so this runs after LibretroDroid resumes the game on return to the app
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) = emulator.reapplyPauseAfterForeground()
            }
        )

        val overlay =
            ComposeView(this).apply {
                setContent {
                    com.yugentech.kasetto.ui.theme.KasettoTheme(darkTheme = true) {
                        Box(Modifier.fillMaxSize()) {
                            val showTouch =
                                when (touchMode) {
                                    TouchMode.ALWAYS -> true
                                    TouchMode.OFF -> false
                                    TouchMode.AUTO -> !controllersConnected
                                }
                            if (showTouch && !menu.isOpen) {
                                TouchControls(
                                    emulator = emulator,
                                    system = system,
                                    onMenu = { openMenu() },
                                )
                            }
                            GameMenuOverlay(menu)
                        }
                    }
                }
            }

        val container =
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(
                    retroView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER,
                    ),
                )
                addView(
                    overlay,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        setContentView(container)

        connectedControllers().forEach { slots.seat(it) }
        controllersConnected = connectedControllers().isNotEmpty()
        inputManager.registerInputDeviceListener(this, Handler(Looper.getMainLooper()))

        // The back gesture opens the menu rather than dropping straight out of the game
        onBackPressedDispatcher.addCallback(this) {
            if (menu.isOpen) menu.back() else openMenu()
        }

        // Give up on a remap if no button comes within a few seconds
        lifecycleScope.launch {
            snapshotFlow { menu.capture }
                .collect { capture ->
                    if (capture != null) startCaptureTimeout() else captureTimeout?.cancel()
                }
        }

        // Once the core is running: pick up where the player left off last time
        lifecycleScope.launch {
            retroView.getGLRetroEvents().filterIsInstance<GLRetroView.GLRetroEvents.FrameRendered>().first()
            if (session.onFirstFrame()) {
                Toast.makeText(this@GameActivity, "Picked up where you left off", Toast.LENGTH_SHORT)
                    .show()
            }
        }

        lifecycleScope.launch {
            retroView.getGLRetroErrors().collect { code ->
                Log.e(TAG, "LibretroDroid error $code for $romPath")
                Toast.makeText(this@GameActivity, errorMessage(code), Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onStop() {
        // Before the core shuts down; also covers quitting from the menu
        if (::session.isInitialized) session.saveOnExit()
        super.onStop()
    }

    override fun onDestroy() {
        if (::emulator.isInitialized) inputManager.unregisterInputDeviceListener(this)
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    // region Controller input

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val device = event.device
        if (::emulator.isInitialized && device != null && device.isGameController()) {
            if (handleControllerKey(device, event)) return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleControllerKey(device: InputDevice, event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val isDown = event.action == KeyEvent.ACTION_DOWN

        // Waiting for a button to remap: take the next press from that controller
        menu.capture?.let { capture ->
            if (isDown && event.repeatCount == 0 && device.id == capture.deviceId) {
                if (keyCode != KeyEvent.KEYCODE_BUTTON_MODE && keyCode !in DPAD_KEYS) {
                    profiles.remap(device.descriptor, keyCode, capture.button)
                    captureTimeout?.cancel()
                    menu.finishCapture()
                }
            }
            return true
        }

        if (menu.isOpen) {
            if (!isDown) return true
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> menu.move(-1)
                KeyEvent.KEYCODE_DPAD_DOWN -> menu.move(1)
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER -> if (event.repeatCount == 0) menu.confirm()
                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> if (event.repeatCount == 0) menu.back()
                KeyEvent.KEYCODE_BUTTON_MODE -> if (event.repeatCount == 0) resume()
            }
            return true
        }

        // In game. Held keys repeat; the game only needs the first press and the release.
        if (event.repeatCount > 0) return true
        val held = heldKeys.getOrPut(device.id) { mutableSetOf() }
        if (isDown) held += keyCode else held -= keyCode

        if (isDown && keyCode == KeyEvent.KEYCODE_BUTTON_MODE) {
            openMenu()
            return true
        }
        if (
            isDown &&
                KeyEvent.KEYCODE_BUTTON_SELECT in held &&
                KeyEvent.KEYCODE_BUTTON_START in held
        ) {
            openMenu()
            return true
        }

        val port = slots.portFor(device) ?: return true
        val button = profiles.mappingFor(device.descriptor)[keyCode]
        when {
            // None of the consoles have L2/R2, so they're rewind and fast-forward
            button == RetroButton.L2 && !systemHas(button) -> session.setRewindHeld(isDown)
            button == RetroButton.R2 && !systemHas(button) -> session.setFastForwardHeld(isDown)
            button != null -> emulator.press(port, button, isDown)
            // A controller Back button that isn't mapped to anything opens the menu
            isDown && keyCode == KeyEvent.KEYCODE_BACK -> openMenu()
        }
        return true
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val device = event.device
        if (
            !::emulator.isInitialized ||
                device == null ||
                !device.isGameController() ||
                event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK ||
                event.action != MotionEvent.ACTION_MOVE
        ) {
            return super.dispatchGenericMotionEvent(event)
        }

        val stickX = event.getAxisValue(MotionEvent.AXIS_X)
        val stickY = event.getAxisValue(MotionEvent.AXIS_Y)
        // The D-pad, from the hat switch, or from the left stick when the hat is centred:
        // NES games only know the D-pad, so the stick drives it too
        val x =
            event.getAxisValue(MotionEvent.AXIS_HAT_X).roundToInt().takeIf { it != 0 }
                ?: digital(stickX)
        val y =
            event.getAxisValue(MotionEvent.AXIS_HAT_Y).roundToInt().takeIf { it != 0 }
                ?: digital(stickY)

        if (menu.capture != null) return true
        if (menu.isOpen) {
            val last = menuStickY[device.id] ?: 0
            if (y != last && y != 0) menu.move(y)
            menuStickY[device.id] = y
            return true
        }

        val port = slots.portFor(device) ?: return true
        // Analog triggers, on controllers that report them as axes rather than buttons
        if (device.getMotionRange(MotionEvent.AXIS_LTRIGGER) != null) {
            session.setRewindHeld(event.getAxisValue(MotionEvent.AXIS_LTRIGGER) > STICK_THRESHOLD)
        }
        if (device.getMotionRange(MotionEvent.AXIS_RTRIGGER) != null) {
            session.setFastForwardHeld(event.getAxisValue(MotionEvent.AXIS_RTRIGGER) > STICK_THRESHOLD)
        }
        emulator.dpad(port, x.toFloat(), y.toFloat())
        emulator.leftStick(port, stickX, stickY)
        emulator.rightStick(
            port,
            event.getAxisValue(MotionEvent.AXIS_Z),
            event.getAxisValue(MotionEvent.AXIS_RZ),
        )
        return true
    }

    private fun systemHas(button: RetroButton) = system.buttons.any { it.retro == button }

    private fun digital(axis: Float): Int =
        when {
            axis > STICK_THRESHOLD -> 1
            axis < -STICK_THRESHOLD -> -1
            else -> 0
        }

    // endregion

    // region Controllers coming and going

    override fun onInputDeviceAdded(deviceId: Int) {
        val device = InputDevice.getDevice(deviceId)?.takeIf { it.isGameController() } ?: return
        val port = slots.seat(device)
        controllersConnected = true
        val who = port?.let { "Player ${it + 1}" } ?: "spectator (4 players already)"
        Toast.makeText(this, "${device.name} connected as $who", Toast.LENGTH_SHORT).show()
        menu.refresh()
    }

    override fun onInputDeviceRemoved(deviceId: Int) {
        heldKeys.remove(deviceId)
        val port = slots.remove(deviceId)
        controllersConnected = connectedControllers().isNotEmpty()
        if (port != null) {
            emulator.releaseAll(port)
            if (!menu.isOpen) openMenu("Player ${port + 1}'s controller disconnected")
        }
        menu.refresh()
    }

    override fun onInputDeviceChanged(deviceId: Int) = menu.refresh()

    // endregion

    // region Menu

    private fun openMenu(notice: String? = null) {
        if (menu.isOpen) return
        heldKeys.clear()
        menuStickY.clear()
        session.setRewindHeld(false)
        session.setFastForwardHeld(false)
        session.isRunning = false
        emulator.pause()
        menu.open(notice)
    }

    override fun resume() {
        captureTimeout?.cancel()
        menu.close()
        session.isRunning = true
        emulator.resume()
    }

    override fun reset() {
        emulator.reset()
        resume()
    }

    override fun quit() = finish()

    override fun controllers(): List<InputDevice> = connectedControllers()

    override fun seatedPlayers(): List<InputDevice?> = slots.seated()

    override fun swapPlayers() {
        emulator.releaseEveryone()
        slots.swap(0, 1)
    }

    override fun keyLabel(device: InputDevice, button: RetroButton): String =
        profiles.keyFor(device.descriptor, button)?.let(::physicalKeyName) ?: "Not set"

    override fun resetButtons(device: InputDevice) = profiles.reset(device.descriptor)

    override fun cycleTouchMode() {
        touchMode = touchMode.next()
        prefs().edit { putInt(KEY_TOUCH_MODE, touchMode.ordinal) }
    }

    override fun saveState(slot: Int) {
        lifecycleScope.launch {
            val saved = session.saveState(slot)
            menu.showNotice(if (saved) "Saved to slot $slot" else "Couldn't save")
        }
    }

    override fun loadState(slot: Int) {
        lifecycleScope.launch {
            if (session.loadState(slot)) resume() else menu.showNotice("Couldn't load slot $slot")
        }
    }

    override fun slotSavedAt(slot: Int): Long? = session.slotSavedAt(slot)

    override val speedLabel: String
        get() = "${session.speed}x"

    override fun cycleSpeed() = session.cycleSpeed()

    override val filterLabel: String
        get() = session.filter.label

    override fun cycleFilter() = session.cycleFilter()

    override val rewindEnabled: Boolean
        get() = session.isRewindEnabled

    override fun toggleRewind() = session.toggleRewind()

    private fun startCaptureTimeout() {
        captureTimeout?.cancel()
        captureTimeout =
            lifecycleScope.launch {
                delay(CAPTURE_TIMEOUT_MS)
                if (menu.capture != null) menu.cancelCapture("No button pressed")
            }
    }

    // endregion

    private fun prefs() = getSharedPreferences("game", Context.MODE_PRIVATE)

    /**
     * Locks the screen to the refresh rate closest to 60 Hz while playing. LibretroDroid reads the
     * refresh rate once at start and paces the game by it, so on phones that switch between 60 and
     * 120 Hz on their own (Pixel "Smooth Display") the game would run at double speed whenever the
     * screen went to 120 Hz, and the audio buffer would overflow.
     */
    private fun pinRefreshRate() {
        @Suppress("DEPRECATION") val display = windowManager.defaultDisplay
        val current = display.mode
        val best =
            display.supportedModes
                .filter {
                    it.physicalWidth == current.physicalWidth &&
                        it.physicalHeight == current.physicalHeight
                }
                .minByOrNull { kotlin.math.abs(it.refreshRate - 60f) } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
        Log.i(TAG, "Display mode ${best.modeId} at ${best.refreshRate} Hz")
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun errorMessage(code: Int): String =
        when (code) {
            GLRetroView.ERROR_LOAD_LIBRARY -> "Couldn't load the emulator core"
            GLRetroView.ERROR_LOAD_GAME -> "This game file couldn't be loaded"
            GLRetroView.ERROR_GL_NOT_COMPATIBLE -> "This device's graphics aren't supported"
            else -> "The emulator stopped (error $code)"
        }

    companion object {
        private const val TAG = "KasettoGame"
        private const val EXTRA_ROM_PATH = "rom_path"
        private const val KEY_TOUCH_MODE = "touch_mode"
        private const val STICK_THRESHOLD = 0.5f
        private const val CAPTURE_TIMEOUT_MS = 8_000L

        private val DPAD_KEYS =
            setOf(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER,
            )

        fun intent(context: Context, rom: File): Intent =
            Intent(context, GameActivity::class.java).putExtra(EXTRA_ROM_PATH, rom.absolutePath)
    }
}
