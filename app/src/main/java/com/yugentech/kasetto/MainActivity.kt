package com.yugentech.kasetto

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yugentech.kasetto.library.GameLibrary
import com.yugentech.kasetto.navigation.host.AppNavHost
import com.yugentech.kasetto.theme.viewmodel.ThemeViewModel
import com.yugentech.kasetto.ui.LocalTuning
import com.yugentech.kasetto.ui.rememberTuning
import com.yugentech.theme.KasettoTheme
import com.yugentech.theme.ThemeRevealHost
import com.yugentech.theme.builder.isDarkTheme
import java.io.File
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * The one activity for the library, built as Quill's MainActivity: the splash, edge to edge with
 * bars that follow the app's mode, then the theme, the theme reveal and every screen's NavHost.
 * The game screen is its own activity (GameActivity).
 */
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // On launch, hold the splash until the saved look is read (so the first frame is in the
        // right colours) and long enough for the cartridge to seat. Not on a rotation or restore.
        if (savedInstanceState == null) {
            val shownAt = SystemClock.elapsedRealtime()
            splashScreen.setKeepOnScreenCondition {
                !themeViewModel.isLoaded.value ||
                    SystemClock.elapsedRealtime() - shownAt < SPLASH_MIN_MS
            }
            launchDebugRom(intent)
            openGameFrom(intent)
        }

        enableEdgeToEdge()

        setContent {
            val themeConfiguration by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()
            val hapticsEnabled by themeViewModel.hapticsEnabled.collectAsStateWithLifecycle()
            val darkTheme = isDarkTheme(themeConfiguration)

            // The bars' icons follow the app's mode, not the phone's
            DisposableEffect(darkTheme) {
                val bars =
                    if (darkTheme) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }

            val tuning = rememberTuning()
            KasettoTheme(
                themeConfiguration = themeConfiguration,
                hapticsEnabled = hapticsEnabled,
                gameTint = tuning.tint,
            ) {
                ThemeRevealHost {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        CompositionLocalProvider(LocalTuning provides tuning) {
                            AppNavHost(themeViewModel = themeViewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        launchDebugRom(intent)
        openGameFrom(intent)
    }

    /** "Open with Kasetto" from a file manager: the library copies the game in. */
    private fun openGameFrom(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) intent.data?.let(GameLibrary.get(this)::openFrom)
    }

    /**
     * Debug only: `adb shell am start -n <app>/com.yugentech.kasetto.MainActivity --es rom <file
     * name in roms/>` jumps straight into a game, so it can be tested without the picker. Handled
     * on a fresh start and when the library is already open.
     */
    private fun launchDebugRom(intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        intent?.getStringExtra("rom")?.let { name ->
            val rom = File(RomLibrary.romsDir(this), name)
            if (rom.exists()) startActivity(GameActivity.intent(this, rom))
        }
    }

    /**
     * The library is driven with a gamepad too. Compose clicks the focused item on DPAD_CENTER but
     * not reliably on the gamepad's A, so A and START act as DPAD_CENTER and B as Back.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val mapped =
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_BUTTON_START -> KeyEvent.KEYCODE_DPAD_CENTER
                KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BACK
                else -> return super.dispatchKeyEvent(event)
            }
        return super.dispatchKeyEvent(
            KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                mapped,
                event.repeatCount,
                event.metaState,
                event.deviceId,
                event.scanCode,
                event.flags,
                event.source,
            )
        )
    }

    private companion object {
        const val SPLASH_MIN_MS = 1000L
    }
}
