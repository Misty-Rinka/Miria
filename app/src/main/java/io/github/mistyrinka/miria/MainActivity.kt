package io.github.mistyrinka.miria

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat

class MainActivity : AppCompatActivity() {
    private var oauthCallback by mutableStateOf<Uri?>(null)
    private var darkTheme by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        applySystemBars(dark = false)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        oauthCallback = intent?.data?.takeIf { it.scheme == "miria" }
        setContent {
            MiriaApp(
                initialState = io.github.mistyrinka.miria.model.MiriaUiState(
                    messages = emptyList(),
                    demoModeEnabled = false
                ),
                onMoveTaskToBack = { moveTaskToBack(true) },
                oauthCallbackUri = oauthCallback,
                onOAuthCallbackConsumed = { oauthCallback = null },
                onDarkThemeChanged = { dark ->
                    if (dark != darkTheme) {
                        darkTheme = dark
                        applySystemBars(dark)
                    }
                }
            )
        }
    }

    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.takeIf { it.scheme == "miria" }?.let { oauthCallback = it }
    }
}
