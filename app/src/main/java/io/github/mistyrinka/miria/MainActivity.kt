package io.github.mistyrinka.miria

import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import io.github.mistyrinka.miria.data.MiriaCrashHandler
import io.github.mistyrinka.miria.data.StartupThemePreferences
import io.github.mistyrinka.miria.data.ThemeMode
import io.github.mistyrinka.miria.proactive.MiriaForegroundTracker

internal fun actualSystemIsDark(): Boolean =
    (Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

private fun startupColor(dark: Boolean): Int =
    Color.parseColor(if (dark) "#0E1016" else "#F7F8FC")

class MainActivity : AppCompatActivity() {
    private var oauthCallback by mutableStateOf<Uri?>(null)
    private var chatDeepLink by mutableStateOf<Uri?>(null)
    private var darkTheme by mutableStateOf(false)
    private var splashMode: ThemeMode? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        MiriaCrashHandler.install(applicationContext, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
        val startup = StartupThemePreferences(this)
        val initialThemeMode = if (startup.hasValue()) startup.read() else ThemeMode.FOLLOW_SYSTEM
        AppCompatDelegate.setDefaultNightMode(
            when (initialThemeMode) {
                ThemeMode.FOLLOW_SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
        darkTheme = initialThemeMode.isDark(actualSystemIsDark())
        window.setBackgroundDrawable(ColorDrawable(startupColor(darkTheme)))

        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        applySystemBars(dark = darkTheme)
        window.setBackgroundDrawable(ColorDrawable(startupColor(darkTheme)))
        applySplashTheme(initialThemeMode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView -> splashView.remove() }
        }
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.Q until 35) {
            runCatching {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
                @Suppress("DEPRECATION")
                window.isNavigationBarContrastEnforced = false
            }
        }
        handleIncomingUri(intent?.data)
        setContent {
            MiriaApp(
                showStartupSplash = true,
                initialState = io.github.mistyrinka.miria.model.MiriaUiState(
                    messages = emptyList(),
                    demoModeEnabled = false
                ),
                initialThemeMode = initialThemeMode,
                onThemeModeChanged = { mode -> applySplashTheme(mode) },
                onMoveTaskToBack = { moveTaskToBack(true) },
                oauthCallbackUri = oauthCallback,
                onOAuthCallbackConsumed = { oauthCallback = null },
                chatDeepLinkUri = chatDeepLink,
                onChatDeepLinkConsumed = { chatDeepLink = null },
                onDarkThemeChanged = { dark ->
                    if (dark != darkTheme) {
                        darkTheme = dark
                        window.setBackgroundDrawable(ColorDrawable(startupColor(dark)))
                        applySystemBars(dark)
                    }
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        MiriaForegroundTracker.setForeground(true)
    }

    override fun onPause() {
        MiriaForegroundTracker.setForeground(false)
        super.onPause()
    }

    private fun handleIncomingUri(uri: Uri?) {
        if (uri == null || uri.scheme != "miria") return
        when (uri.host) {
            "oauth" -> oauthCallback = uri
            "chat" -> chatDeepLink = uri
        }
    }

    private fun applySplashTheme(mode: ThemeMode) {
        if (splashMode == mode) return
        splashMode = mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setSplashScreenTheme(
                when (mode) {
                    ThemeMode.FOLLOW_SYSTEM -> R.style.Theme_Miria
                    ThemeMode.LIGHT -> R.style.Theme_Miria_StartupLight
                    ThemeMode.DARK -> R.style.Theme_Miria_StartupDark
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
        handleIncomingUri(intent.data)
    }
}
