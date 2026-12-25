package com.yugentech.kasetto

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.input.InputManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.yugentech.kasetto.game.ConsoleFace
import com.yugentech.kasetto.game.ControlsTheme
import com.yugentech.kasetto.game.Emulator
import com.yugentech.kasetto.game.GameLaunch
import com.yugentech.kasetto.game.GameMenu
import com.yugentech.kasetto.game.GameMenuActions
import com.yugentech.kasetto.game.GameMenuOverlay
import com.yugentech.kasetto.game.GameSession
import com.yugentech.kasetto.game.PictureFrame
import com.yugentech.kasetto.game.PlayOptions
import com.yugentech.kasetto.game.Rumbler
import com.yugentech.kasetto.game.TouchControls
import com.yugentech.kasetto.game.TouchMode
import com.yugentech.kasetto.game.pictureAspect
import com.yugentech.kasetto.input.ControllerProfiles
import com.yugentech.kasetto.input.PlayerSlots
import com.yugentech.kasetto.input.RetroButton
import com.yugentech.kasetto.input.connectedControllers
import com.yugentech.kasetto.input.isGameController
import com.yugentech.kasetto.input.physicalKeyName
import com.yugentech.kasetto.library.Cheat
import com.yugentech.kasetto.library.GameLibrary
import com.yugentech.kasetto.library.GameNames
import com.yugentech.kasetto.library.playTimeText
import com.yugentech.kasetto.settings.SettingsDataStore
import com.yugentech.kasetto.ui.components.NoticeHost
import com.yugentech.kasetto.ui.components.NoticeState
import com.yugentech.kasetto.ui.theme.KasettoTheme
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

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
    // Last stick/hat direction per controller while in the menu, so one push moves once
    private val menuStick = mutableMapOf<Int, Pair<Int, Int>>()
    private var captureTimeout: Job? = null

    // Discs in the game and which is in the drive (0-based), read once the core is running
    override var discCount = 0
        private set
    override var currentDisc = 0
        private set

    // Time actually played (not paused, not in the background), credited to the library game
    private var gameId: String? = null
    private var runningSince = 0L
    private var playedMs = 0L

    private var controllersConnected by mutableStateOf(false)

    // Messages while the game runs, in the app's own style along the top (the controls are below)
    private val notices = NoticeState()
    override var touchMode by mutableStateOf(TouchMode.AUTO)
        private set

    // How the on-screen controls look, shared with Settings
    private val settings: SettingsDataStore by inject()
    private var controlsTheme by mutableStateOf(ControlsTheme.Default)

    // Size, strength, direction and rumble, shared with Settings too
    override var playOptions by mutableStateOf(PlayOptions())
        private set

    private val rumbler by lazy { Rumbler(this) }

    // The game as it looked when the menu opened, for save states
    private var picture by mutableStateOf<Bitmap?>(null)

    // The camera cutout's height, which everything stays below when the phone's upright
    private var cutoutTop = 0

    // Where the picture sits; the case is drawn round it
    private var frame by mutableStateOf<PictureFrame?>(null)
    private lateinit var container: FrameLayout

    override var gameTitle = ""
        private set

    // Played before this session, by the library's count
    private var playedBefore = 0L

    override val playedText: String
        get() = playTimeText(playedBefore + playedMs)

    override val pausedPicture: Bitmap?
        get() = picture

    override val controlsThemeLabel: String
        get() = controlsTheme.label

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val launch = GameLaunch.from(intent)
        if (launch == null) {
            Toast.makeText(this, "Game file not found", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        system = launch.system
        gameId = launch.gameId
        val library = GameLibrary.get(this)
        val game = library.games.value.firstOrNull { it.id == launch.gameId }
        // The save's name is the file's without its extension, which the name rules expect
        val fallbackName = "${launch.saveName}.${system.extensions.first()}"
        gameTitle = game?.title ?: GameNames.title(fallbackName)
        val tint = game?.tint ?: GameNames.tint(fallbackName)
        playedBefore = library.sessions.value.filter { it.gameId == launch.gameId }.sumOf { it.durationMs }
        // Disc games: the files the core opens by name, straight from the user's folder
        val virtualFiles =
            if (launch.path == null) {
                runCatching { launch.openVirtualFiles(this) }
                    .onFailure { Log.e(TAG, "Couldn't open ${launch.saveName}", it) }
                    .getOrNull()
                    ?: run {
                        Toast.makeText(this, "Couldn't open the game's files", Toast.LENGTH_LONG)
                            .show()
                        finish()
                        return
                    }
            } else {
                emptyList()
            }

        hideSystemBars()
        pinRefreshRate()
        session = GameSession(this, system, launch.saveName, lifecycleScope)
        profiles = ControllerProfiles(this)
        menu = GameMenu(this, system)
        touchMode = TouchMode.entries[prefs().getInt(KEY_TOUCH_MODE, TouchMode.AUTO.ordinal)]
        lifecycleScope.launch {
            settings.controlsTheme.collect {
                controlsTheme = it
                menu.refresh()
            }
        }
        lifecycleScope.launch {
            settings.playOptions.collect {
                playOptions = it
                requestedOrientation = it.screen.orientation
                if (!it.rumble) rumbler.stop()
                menu.refresh()
            }
        }

        val data =
            GLRetroViewData(this).apply {
                // Loaded by name from the app's native library folder (src/main/jniLibs)
                coreFilePath = system.coreLibrary
                if (launch.path != null) gameFilePath = launch.path else gameVirtualFiles = virtualFiles
                systemDirectory = RomLibrary.systemDir(this@GameActivity).absolutePath
                savesDirectory = RomLibrary.savesDir(this@GameActivity).absolutePath
                shader = session.filter.shader
                // The game's battery save, so in-game saves carry over between sessions
                saveRAMState = session.initialSram()
                // The low-latency buffer is only ~4 frames, so any hitch longer than two frames
                // runs it dry and crackles. The default (~8 frames) adds ~30 ms but plays cleanly.
                preferLowLatencyAudio = false
                rumbleEventsEnabled = true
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
                    KasettoTheme(darkTheme = true, gameTint = tint) {
                        Box(Modifier.fillMaxSize()) {
                            val showTouch =
                                when (touchMode) {
                                    TouchMode.ALWAYS -> true
                                    TouchMode.OFF -> false
                                    TouchMode.AUTO -> !controllersConnected
                                }
                            val frame = frame
                            // With a controller and the phone on its side, just the game on black
                            if (frame != null && (showTouch || frame.upright)) ConsoleFace(frame)
                            if (frame != null && showTouch && !menu.isOpen) {
                                TouchControls(
                                    emulator = emulator,
                                    system = system,
                                    frame = frame,
                                    onMenu = { openMenu() },
                                    onFastForward = session::setFastForwardHeld,
                                    onRewind = session::setRewindHeld,
                                    theme = controlsTheme,
                                    options = playOptions,
                                )
                            }
                            GameMenuOverlay(menu, this@GameActivity)
                            NoticeHost(
                                state = notices,
                                fromTop = true,
                                modifier =
                                    Modifier.align(Alignment.TopCenter)
                                        .windowInsetsPadding(WindowInsets.safeDrawing)
                                        .padding(top = 12.dp),
                            )
                        }
                    }
                }
            }

        container =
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
        ViewCompat.setOnApplyWindowInsetsListener(container) { _, insets ->
            cutoutTop = insets.getInsets(WindowInsetsCompat.Type.displayCutout()).top
            placePicture()
            insets
        }
        container.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            // Turned or resized. Posted, as views can't be moved while they're being laid out
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) container.post(::placePicture)
        }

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
            // Plug in the console's own pad (the PlayStation's DualShock), between frames
            system.controllerType?.let { type ->
                retroView.queueEvent {
                    repeat(CONTROLLER_PORTS) { port -> retroView.setControllerType(port, type) }
                }
            }
            if (system.usesDiscs) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        discCount = retroView.getAvailableDisks()
                        currentDisc = retroView.getCurrentDisk()
                    }
                }
            }
            // A save state asked for from the game's page is only for this launch, not a restore of it
            val slot = launch.slot.takeIf { savedInstanceState == null }
            if (session.onFirstFrame(slot)) {
                notices.show(if (slot != null) "Started from slot $slot" else "Picked up where you left off")
            }
        }

        lifecycleScope.launch {
            retroView.getRumbleEvents().collect { event ->
                if (!playOptions.rumble || menu.isOpen) return@collect
                val device = slots.seated().getOrNull(event.port)
                // The phone stands in for player 1's controller when playing by touch
                val byTouch = event.port == 0 && device == null
                rumbler.play(device, event.strengthWeak, event.strengthStrong, usePhone = byTouch)
            }
        }

        lifecycleScope.launch {
            retroView.getGLRetroErrors().collect { code ->
                Log.e(TAG, "LibretroDroid error $code for ${launch.saveName}")
                Toast.makeText(this@GameActivity, errorMessage(code), Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::menu.isInitialized && !menu.isOpen) startPlayClock()
    }

    override fun onPause() {
        rumbler.stop()
        super.onPause()
    }

    /** Puts the emulator's view where [PictureFrame] says the picture goes. */
    private fun placePicture() {
        if (container.width == 0 || container.height == 0) return
        val next =
            PictureFrame.of(
                aspect = system.pictureAspect,
                width = container.width.toFloat(),
                height = container.height.toFloat(),
                density = resources.displayMetrics.density,
                cutoutTop = cutoutTop.toFloat(),
            )
        if (next == frame) return
        frame = next
        // A pixel over each edge, so no gap shows at the rounded corners' straight sides
        retroView.layoutParams =
            FrameLayout.LayoutParams(next.picture.width.roundToInt() + 2, next.picture.height.roundToInt() + 2, Gravity.TOP or Gravity.LEFT).apply {
                leftMargin = next.picture.left.roundToInt() - 1
                topMargin = next.picture.top.roundToInt() - 1
            }
    }

    override fun onStop() {
        // The game's own in-game save (battery save), before the core shuts down. The pick-up
        // state is only written by "Save and exit".
        if (::session.isInitialized) session.flushSram()
        stopPlayClock()
        gameId?.let { GameLibrary.get(this).recordPlay(it, playedMs) }
        playedMs = 0
        super.onStop()
    }

    private fun startPlayClock() {
        if (runningSince == 0L) runningSince = SystemClock.elapsedRealtime()
    }

    private fun stopPlayClock() {
        if (runningSince == 0L) return
        playedMs += SystemClock.elapsedRealtime() - runningSince
        runningSince = 0L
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
            menu.byController = true
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> menu.move(-1)
                KeyEvent.KEYCODE_DPAD_DOWN -> menu.move(1)
                KeyEvent.KEYCODE_DPAD_LEFT -> menu.nudge(-1)
                KeyEvent.KEYCODE_DPAD_RIGHT -> menu.nudge(1)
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
            button == RetroButton.L2 || button == RetroButton.R2 ->
                trigger(device, port, button, isDown)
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
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X).roundToInt()
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y).roundToInt()

        if (menu.capture != null) return true
        if (menu.isOpen) {
            val y = hatY.takeIf { it != 0 } ?: digital(stickY)
            val x = hatX.takeIf { it != 0 } ?: digital(stickX)
            val (lastX, lastY) = menuStick[device.id] ?: (0 to 0)
            if (x != 0 || y != 0) menu.byController = true
            if (y != lastY && y != 0) menu.move(y) else if (x != lastX && x != 0) menu.nudge(x)
            menuStick[device.id] = x to y
            return true
        }

        val port = slots.portFor(device) ?: return true
        // Analog triggers, on controllers that report them as axes rather than buttons
        axisTrigger(device, port, MotionEvent.AXIS_LTRIGGER, RetroButton.L2, event)
        axisTrigger(device, port, MotionEvent.AXIS_RTRIGGER, RetroButton.R2, event)

        // The D-pad, from the hat switch. On consoles without analog sticks the left stick drives
        // it too (when the hat is centred), since their games only know the D-pad. A DualShock
        // keeps its stick separate, as on the real pad.
        val stickIsDpad = system.controllerType == null
        val x = hatX.takeIf { it != 0 } ?: if (stickIsDpad) digital(stickX) else 0
        val y = hatY.takeIf { it != 0 } ?: if (stickIsDpad) digital(stickY) else 0
        emulator.dpad(port, x.toFloat(), y.toFloat())
        // Only consoles with analog sticks (the DualShock) get the sticks themselves
        if (!stickIsDpad) {
            emulator.leftStick(port, stickX, stickY)
            emulator.rightStick(
                port,
                event.getAxisValue(MotionEvent.AXIS_Z),
                event.getAxisValue(MotionEvent.AXIS_RZ),
            )
        }
        return true
    }

    /**
     * L2 and R2. Consoles without them use them as rewind and fast-forward. On consoles whose
     * games use them (PlayStation) they go to the game, and Select + L2/R2 is rewind and
     * fast-forward instead.
     */
    private fun trigger(device: InputDevice, port: Int, button: RetroButton, down: Boolean) {
        if (!down) {
            // Let go of whichever the press started
            setTriggerHotkey(button, false)
            emulator.press(port, button, false)
            return
        }
        val selectHeld = KeyEvent.KEYCODE_BUTTON_SELECT in heldKeys[device.id].orEmpty()
        if (!system.usesL2R2 || selectHeld) setTriggerHotkey(button, true)
        else emulator.press(port, button, true)
    }

    private fun setTriggerHotkey(button: RetroButton, held: Boolean) {
        if (button == RetroButton.L2) session.setRewindHeld(held) else session.setFastForwardHeld(held)
    }

    // Last analog trigger state per controller and axis, so only changes count as presses
    private val triggerDown = mutableMapOf<Pair<Int, Int>, Boolean>()

    private fun axisTrigger(
        device: InputDevice,
        port: Int,
        axis: Int,
        button: RetroButton,
        event: MotionEvent,
    ) {
        if (device.getMotionRange(axis) == null) return
        val down = event.getAxisValue(axis) > STICK_THRESHOLD
        val key = device.id to axis
        if (triggerDown[key] == down) return
        triggerDown[key] = down
        trigger(device, port, button, down)
    }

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
        notices.show("${device.name} connected as $who")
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
        menuStick.clear()
        menu.byController = controllersConnected
        session.setRewindHeld(false)
        session.setFastForwardHeld(false)
        session.isRunning = false
        stopPlayClock()
        rumbler.stop()
        takePicture()
        emulator.pause()
        menu.open(notice)
    }

    /** Copies the picture on screen, for the save state the player might be about to make. */
    private fun takePicture() {
        picture = null
        if (retroView.width == 0 || retroView.height == 0 || !retroView.holder.surface.isValid) return
        val target = Bitmap.createBitmap(PICTURE_WIDTH, PICTURE_WIDTH * retroView.height / retroView.width, Bitmap.Config.ARGB_8888)
        runCatching {
            PixelCopy.request(
                retroView,
                target,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        picture = target
                        session.keepScreen(target)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }
    }

    override fun resume() {
        captureTimeout?.cancel()
        menu.close()
        session.isRunning = true
        startPlayClock()
        emulator.resume()
    }

    override fun reset() {
        emulator.reset()
        resume()
    }

    override fun quit() = finish()

    override fun saveAndExit() {
        lifecycleScope.launch {
            if (session.saveResumeState()) finish()
            else menu.showNotice("Couldn't save, so the game is still open")
        }
    }

    override fun changeDisc(index: Int) {
        lifecycleScope.launch {
            val changed =
                withContext(Dispatchers.IO) {
                    runCatching {
                            retroView.changeDisk(index)
                            retroView.getCurrentDisk()
                        }
                        .onFailure { Log.e(TAG, "Couldn't change to disc ${index + 1}", it) }
                        .getOrNull()
                }
            if (changed == index) {
                currentDisc = index
                resume()
            } else {
                menu.showNotice("Couldn't change to disc ${index + 1}")
            }
        }
    }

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

    override fun cycleControlsTheme() {
        val next = ControlsTheme.entries[(controlsTheme.ordinal + 1) % ControlsTheme.entries.size]
        controlsTheme = next
        lifecycleScope.launch { settings.setControlsTheme(next) }
    }

    override fun saveState(slot: Int) {
        lifecycleScope.launch {
            val saved = session.saveState(slot, picture)
            menu.showNotice(if (saved) "Saved to slot $slot" else "Couldn't save")
        }
    }

    override fun loadState(slot: Int) {
        lifecycleScope.launch {
            if (session.loadState(slot)) resume() else menu.showNotice("Couldn't load slot $slot")
        }
    }

    override fun slotSavedAt(slot: Int): Long? = session.slotSavedAt(slot)

    override fun slotPicture(slot: Int): File? = session.slotPicture(slot)

    override fun updatePlayOptions(change: (PlayOptions) -> PlayOptions) {
        // Shown straight away; the saved value comes back the same
        playOptions = change(playOptions)
        menu.refresh()
        lifecycleScope.launch { settings.updatePlayOptions(change) }
    }

    override val cheats: List<Cheat>
        get() = session.cheats

    override fun toggleCheat(index: Int) = session.toggleCheat(index)

    override val volume: Int
        get() = session.volume

    override fun changeVolume(percent: Int) = session.changeVolume(percent)

    override val speed: Int
        get() = session.speed

    override fun changeSpeed(to: Int) = session.changeSpeed(to)

    override val filterLabel: String
        get() = session.filter.label

    override fun cycleFilter() = session.cycleFilter()

    override val runAheadLabel: String
        get() =
            when (session.runAhead) {
                0 -> "Off"
                1 -> "1 frame"
                else -> "${session.runAhead} frames"
            }

    override fun cycleRunAhead() = session.cycleRunAhead()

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
        private const val PICTURE_WIDTH = 640
        private const val STICK_THRESHOLD = 0.5f
        private const val CAPTURE_TIMEOUT_MS = 8_000L
        // Ports that get the console's own pad type (two, as on the consoles themselves)
        private const val CONTROLLER_PORTS = 2

        private val DPAD_KEYS =
            setOf(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_CENTER,
            )

        fun intent(context: Context, launch: GameLaunch): Intent =
            launch.writeTo(Intent(context, GameActivity::class.java))

        /** A single game file on disk (also how debug builds start a game from adb). */
        fun intent(context: Context, rom: File): Intent =
            Intent(context, GameActivity::class.java).putExtra(EXTRA_ROM_PATH, rom.absolutePath)
    }
}
