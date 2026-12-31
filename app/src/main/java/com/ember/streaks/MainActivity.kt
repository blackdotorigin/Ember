package com.ember.streaks

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ember.streaks.ui.screen.StreaksScreen
import com.ember.streaks.ui.state.StreakViewModel
import com.ember.streaks.ui.theme.EmberTheme

class MainActivity : ComponentActivity() {

    private val viewModel: StreakViewModel by viewModels {
        StreakViewModel.Factory((application as EmberApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val barStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        setContent {
            EmberTheme {
                StreaksScreen(viewModel = viewModel)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        configureMaxRefreshRate()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefreshDay()
    }

    /**
     * Selects the highest supported refresh rate (e.g. 90Hz/120Hz/144Hz) matching
     * the display's current physical resolution so 3D tilts and particle bursts run
     * silky smooth without triggering a resolution switch.
     */
    private fun configureMaxRefreshRate() {
        runCatching {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val currentMode = activeDisplay?.mode ?: return@runCatching
            val bestMode = activeDisplay.supportedModes
                .filter { mode ->
                    mode.physicalWidth == currentMode.physicalWidth &&
                        mode.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return@runCatching

            if (bestMode.modeId != currentMode.modeId) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }
        }
    }
}
