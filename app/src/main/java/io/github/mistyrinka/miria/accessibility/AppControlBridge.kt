package io.github.mistyrinka.miria.accessibility

import android.content.Context
import android.content.Intent
import android.provider.Settings
import io.github.mistyrinka.miria.core.model.ScreenSnapshot

interface AccessibilityController {
    fun readCurrentScreen(): ScreenSnapshot
    fun tapNode(elementId: Int): ScreenSnapshot
    fun typeIntoNode(elementId: Int, text: String): ScreenSnapshot
    fun scroll(direction: String): ScreenSnapshot
    fun globalAction(action: String): Boolean
    fun showOverlay(statusText: String, onStopRequested: () -> Unit)
    fun hideOverlay()
}

object AppControlBridge {
    @Volatile
    var controller: AccessibilityController? = null

    val isConnected: Boolean
        get() = controller != null

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
