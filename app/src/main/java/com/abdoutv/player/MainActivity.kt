package com.abdoutv.player

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = PrefsManager(this)
        val lastCrash = getSharedPreferences("crash_log", MODE_PRIVATE).getString("trace", null)

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            val trace = throwable.stackTraceToString().take(1800)
            getSharedPreferences("crash_log", MODE_PRIVATE).edit().putString("trace", trace).commit()
            android.os.Process.killProcess(android.os.Process.myPid())
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        AppLang.current = prefs.appLang

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var crashText by remember { mutableStateOf(lastCrash) }

                if (crashText != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1A0000))
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Button(onClick = {
                            getSharedPreferences("crash_log", MODE_PRIVATE).edit().remove("trace").apply()
                            crashText = null
                        }) {
                            Text("مسح الرسالة ومحاولة التشغيل")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = crashText ?: "", color = Color.White, fontSize = 13.sp)
                    }
                } else {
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
    }
}
