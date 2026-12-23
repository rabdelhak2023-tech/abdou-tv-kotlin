package com.abdoutv.player

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val prefs = PrefsManager(this)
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
                            onOpenSettings = { screen = "settings" }
                        )
                    }
                    "settings" -> SettingsScreen(
                        prefs = prefs,
                        onClose = {
                            sessionKey++
                            screen = "player"
                        },
                        onSwitchServer = {
                            sessionKey++
                            screen = "player"
                        },
                        onLogoutAll = { screen = "login" },
                        onOpenManage = { screen = "manage" },
                        onRefreshChannels = {
                            prefs.clearStreamCache()
                        }
                    )
                    "manage" -> ManageScreen(
                        prefs = prefs,
                        onClose = { screen = "settings" }
                    )
                }
            }
        }
    }
}
