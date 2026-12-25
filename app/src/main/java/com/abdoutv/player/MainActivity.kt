package com.abdoutv.player

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = PrefsManager(this)
        applyOrientation(prefs.screenOrientation)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        AppLang.current = prefs.appLang

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var screen by remember {
                    mutableStateOf(if (prefs.serverUrl.isNotEmpty()) "player" else "login")
                }
                var sessionKey by remember { mutableIntStateOf(0) }

                when (screen) {
                    "login" -> LoginScreen(
                        prefs = prefs,
                        onLoginSuccess = {
                            sessionKey++
                            screen = "player"
                        }
                    )
                    "player" -> key(sessionKey) {
                        PlayerScreen(
                            prefs = prefs,
                            onSwitchServer = { sessionKey++ },
                            onLogoutAll = { screen = "login" }
                        )
                    }
                }
            }
        }
    }

    fun applyOrientation(mode: String) {
        requestedOrientation = when (mode) {
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
    }
}
