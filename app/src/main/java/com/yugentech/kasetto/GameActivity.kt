package com.yugentech.kasetto

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import java.io.File
import kotlinx.coroutines.launch

/**
 * Runs one game full screen. LibretroDroid's [GLRetroView] does the emulation, video and audio,
 * and reads the controller itself while it has focus.
 */
class GameActivity : ComponentActivity() {

    private lateinit var retroView: GLRetroView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        if (romPath == null || !File(romPath).exists()) {
            Toast.makeText(this, "Game file not found", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        hideSystemBars()

        val data =
            GLRetroViewData(this).apply {
                // Loaded by name from the app's native library folder (src/main/jniLibs)
                coreFilePath = NES_CORE
                gameFilePath = romPath
                systemDirectory = RomLibrary.systemDir(this@GameActivity).absolutePath
                savesDirectory = RomLibrary.savesDir(this@GameActivity).absolutePath
                // Crisp pixels; CRT and LCD looks come in Phase 5
                shader = ShaderConfig.Sharp
                preferLowLatencyAudio = true
                rumbleEventsEnabled = false
            }

        retroView =
            GLRetroView(this, data).apply {
                // Focus is what routes controller buttons and sticks to the emulator
                isFocusable = true
                isFocusableInTouchMode = true
            }
        // GLRetroView starts and stops the core on this activity's lifecycle
        lifecycle.addObserver(retroView)

        val container =
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(
                    retroView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER,
                    ),
                )
            }
        setContentView(container)
        retroView.requestFocus()

        lifecycleScope.launch {
            retroView.getGLRetroErrors().collect { code ->
                Log.e(TAG, "LibretroDroid error $code for $romPath")
                Toast.makeText(this@GameActivity, errorMessage(code), Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
            if (::retroView.isInitialized) retroView.requestFocus()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun errorMessage(code: Int): String =
        when (code) {
            GLRetroView.ERROR_LOAD_LIBRARY -> "Couldn't load the NES emulator core"
            GLRetroView.ERROR_LOAD_GAME -> "This game file couldn't be loaded"
            GLRetroView.ERROR_GL_NOT_COMPATIBLE -> "This device's graphics aren't supported"
            else -> "The emulator stopped (error $code)"
        }

    companion object {
        private const val TAG = "KasettoGame"
        private const val EXTRA_ROM_PATH = "rom_path"
        private const val NES_CORE = "libfceumm_libretro_android.so"

        fun intent(context: Context, rom: File): Intent =
            Intent(context, GameActivity::class.java).putExtra(EXTRA_ROM_PATH, rom.absolutePath)
    }
}
